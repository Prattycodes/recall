\set ON_ERROR_STOP on

BEGIN;
SET LOCAL search_path = pg_catalog;
SET LOCAL password_encryption = 'scram-sha-256';

-- Roles are cluster-wide. Only use dedicated Recall logins on this local cluster.
DO $check$
BEGIN
    IF current_database() <> 'recall' OR current_user <> 'postgres' THEN
        RAISE EXCEPTION 'Connect to database recall as postgres';
    END IF;

    IF EXISTS (
        SELECT FROM pg_roles r
        WHERE r.rolname IN ('recall_migrator', 'recall_user')
          AND (r.rolsuper OR EXISTS (SELECT FROM pg_auth_members WHERE member = r.oid))
    ) THEN
        RAISE EXCEPTION 'Review existing superuser or role memberships before provisioning';
    END IF;
END;
$check$;

SELECT NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'recall_migrator') AS new_migrator,
       NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'recall_user') AS new_user
\gset

\if :new_migrator
    CREATE ROLE recall_migrator;
    \password recall_migrator
\endif
\if :new_user
    CREATE ROLE recall_user;
    \password recall_user
\endif

ALTER ROLE recall_migrator LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS;
ALTER ROLE recall_user LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS;

-- TEMPORARY is normally inherited from PUBLIC. Limit this change to recall.
REVOKE TEMPORARY ON DATABASE recall FROM PUBLIC;
REVOKE CREATE, TEMPORARY ON DATABASE recall FROM recall_user;
GRANT CONNECT ON DATABASE recall TO recall_user, recall_migrator;
GRANT TEMPORARY ON DATABASE recall TO recall_migrator;

CREATE SCHEMA IF NOT EXISTS recall_app AUTHORIZATION recall_migrator;
CREATE SCHEMA IF NOT EXISTS recall_history AUTHORIZATION recall_migrator;

-- IF NOT EXISTS leaves existing owners untouched. Check before changing grants.
DO $ownership$
DECLARE
    unexpected_schema name;
BEGIN
    SELECT nspname INTO unexpected_schema
    FROM pg_namespace
    WHERE nspname IN ('recall_app', 'recall_history')
      AND nspowner <> 'recall_migrator'::regrole
    LIMIT 1;

    IF FOUND THEN
        RAISE EXCEPTION 'Schema % must be owned by recall_migrator. Review its owner before retrying',
            unexpected_schema;
    END IF;
END;
$ownership$;

REVOKE ALL ON SCHEMA recall_app, recall_history FROM PUBLIC, recall_user;
GRANT USAGE ON SCHEMA recall_app TO recall_user;

ALTER ROLE recall_user IN DATABASE recall SET search_path = recall_app;
ALTER ROLE recall_migrator IN DATABASE recall SET search_path = recall_app;

-- Stop on unexpected access instead of changing other schemas or global defaults.
DO $check$
BEGIN
    IF EXISTS (
        SELECT FROM pg_authid
        WHERE rolname IN ('recall_user', 'recall_migrator') AND rolpassword IS NULL
    ) THEN
        RAISE EXCEPTION 'Both logins need non-empty passwords';
    END IF;

    IF EXISTS (
        SELECT FROM pg_class
        WHERE relnamespace = 'recall_app'::regnamespace AND relkind IN ('r', 'p', 'v', 'm', 'f', 'S')
          AND relowner <> 'recall_migrator'::regrole
    ) THEN
        RAISE EXCEPTION 'Review existing recall_app objects owned by other roles';
    END IF;

    IF has_schema_privilege('recall_user', 'recall_history', 'USAGE')
       OR has_schema_privilege('recall_user', 'recall_history', 'CREATE') THEN
        RAISE EXCEPTION 'recall_user must have no access to recall_history';
    END IF;

    IF has_database_privilege('recall_user', 'recall', 'CREATE, TEMPORARY')
       OR EXISTS (SELECT FROM pg_namespace WHERE has_schema_privilege('recall_user', oid, 'CREATE'))
       OR EXISTS (
           SELECT FROM pg_shdepend
           WHERE refclassid = 'pg_authid'::regclass AND refobjid = 'recall_user'::regrole
             AND deptype = 'o' AND dbid IN (0, (SELECT oid FROM pg_database WHERE datname = 'recall'))
       ) THEN
        RAISE EXCEPTION 'Review recall_user ownership or effective CREATE/TEMPORARY privileges';
    END IF;

    IF EXISTS (
        SELECT FROM pg_default_acl d CROSS JOIN LATERAL aclexplode(d.defaclacl) a
        WHERE d.defaclrole = 'recall_migrator'::regrole AND d.defaclnamespace = 0
          AND d.defaclobjtype IN ('r', 'S') AND a.grantee IN (0, 'recall_user'::regrole::oid)
    ) THEN
        RAISE EXCEPTION 'Review global default grants to PUBLIC or recall_user for migrator objects';
    END IF;
END;
$check$;

-- Existing application objects. USAGE allows nextval and currval, without setval.
REVOKE ALL ON ALL TABLES IN SCHEMA recall_app FROM PUBLIC, recall_user;
REVOKE ALL ON ALL SEQUENCES IN SCHEMA recall_app FROM PUBLIC, recall_user;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA recall_app TO recall_user;
GRANT USAGE ON ALL SEQUENCES IN SCHEMA recall_app TO recall_user;

-- Defensive cleanup if a previous Flyway run used the application schema.
DO $history$
BEGIN
    IF to_regclass('recall_app.flyway_schema_history') IS NOT NULL THEN
        REVOKE ALL ON TABLE recall_app.flyway_schema_history FROM PUBLIC, recall_user;
    END IF;
END;
$history$;

-- Defaults apply only to objects created as recall_migrator in this schema.
ALTER DEFAULT PRIVILEGES FOR ROLE recall_migrator IN SCHEMA recall_app
    REVOKE ALL ON TABLES FROM PUBLIC, recall_user;
ALTER DEFAULT PRIVILEGES FOR ROLE recall_migrator IN SCHEMA recall_app
    REVOKE ALL ON SEQUENCES FROM PUBLIC, recall_user;
ALTER DEFAULT PRIVILEGES FOR ROLE recall_migrator IN SCHEMA recall_app
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO recall_user;
ALTER DEFAULT PRIVILEGES FOR ROLE recall_migrator IN SCHEMA recall_app
    GRANT USAGE ON SEQUENCES TO recall_user;

-- Flyway creates its own history table. Keep existing and future metadata private.
REVOKE ALL ON ALL TABLES IN SCHEMA recall_history FROM PUBLIC, recall_user;
REVOKE ALL ON ALL SEQUENCES IN SCHEMA recall_history FROM PUBLIC, recall_user;
ALTER DEFAULT PRIVILEGES FOR ROLE recall_migrator IN SCHEMA recall_history
    REVOKE ALL ON TABLES FROM PUBLIC, recall_user;
ALTER DEFAULT PRIVILEGES FOR ROLE recall_migrator IN SCHEMA recall_history
    REVOKE ALL ON SEQUENCES FROM PUBLIC, recall_user;

COMMIT;
