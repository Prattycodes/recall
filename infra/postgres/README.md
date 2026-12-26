# Local PostgreSQL provisioning

Use the existing Compose service and initialized `recall` database. Run as `postgres` from an interactive PowerShell terminal. The container supplies `psql`. Confirm that both role names are dedicated to Recall because roles are cluster-wide.

## First run and reruns

```powershell
Set-Location 'D:\Development\recall\infra'
$remote = docker compose exec -T postgres mktemp /tmp/recall-provision.XXXXXXXX
if ($LASTEXITCODE -ne 0 -or $remote -cnotmatch '^/tmp/recall-provision\.[a-zA-Z0-9]{8}$') {
    throw 'Could not allocate the temporary SQL file'
}
try {
    docker compose cp .\postgres\provision.sql "postgres:$remote"
    if ($LASTEXITCODE -ne 0) { throw 'Could not copy provision.sql' }
    docker compose exec postgres psql -X -h 127.0.0.1 -U postgres -d recall -W -f $remote
    if ($LASTEXITCODE -ne 0) { throw 'Provisioning failed. Review the error before retrying.' }
} finally {
    docker compose exec -T postgres rm -f -- $remote
}
```

Enter the existing administrator password at the connection prompt. For each new role, enter and confirm a distinct password at the hidden `\password` prompts, migrator first. Save them in a password manager. Keep passwords out of SQL, shell arguments and Git.

Look for `COMMIT`. To rerun against the same volume, repeat the block. Existing role passwords are preserved. The script stops on errors and an uncommitted transaction rolls back when psql exits. Review any reported privilege conflicts before retrying. An existing passwordless login requires separate administrator review.

## Access boundaries

Provisioning creates both schemas with `recall_migrator` as owner. On reruns, an unexpected owner of either schema aborts the transaction. Review the ownership conflict before retrying. The script never transfers ownership.

| Schema | Purpose | Effective access for `recall_user` |
| --- | --- | --- |
| `recall_app` | Application tables and sequences created by `recall_migrator` | Schema usage, row reads and writes, and sequence usage. No object creation. |
| `recall_history` | Flyway metadata | No schema usage or creation. No table or sequence grants from migrator defaults. |

- Both logins default to `recall_app` in this database. The script restricts `PUBLIC` on both schemas and reconciles table and sequence grants on reruns.
- Removing `TEMPORARY` from `PUBLIC` affects every login relying on that grant in `recall`. The migrator retains it. Other databases and the `public` schema keep their grants.

## Future Flyway configuration

Run Flyway as `recall_migrator` with `recall_history` as its default schema. Flyway will create `recall_history.flyway_schema_history` itself. Every migration must explicitly qualify application objects with `recall_app` so they receive the application grants.

## Read-only verification

```powershell
Set-Location 'D:\Development\recall\infra'
docker compose exec postgres psql -X -h 127.0.0.1 -U postgres -d recall -W
```

Run these queries in psql and exit with `\q`.

```sql
SELECT rolname, rolcanlogin, rolsuper, rolcreatedb, rolcreaterole, rolreplication, rolbypassrls
FROM pg_roles
WHERE rolname IN ('recall_migrator', 'recall_user');

SELECT nspname, pg_get_userbyid(nspowner) AS schema_owner
FROM pg_namespace
WHERE nspname IN ('recall_app', 'recall_history')
ORDER BY nspname;

SELECT rolname,
       has_database_privilege(oid, 'recall', 'CONNECT') AS can_connect,
       has_database_privilege(oid, 'recall', 'CREATE') AS create_schema,
       has_database_privilege(oid, 'recall', 'TEMP') AS create_temp
FROM pg_roles WHERE rolname IN ('recall_migrator', 'recall_user');

SELECT r.rolname, n.nspname,
       has_schema_privilege(r.oid, n.oid, 'USAGE') AS use_schema,
       has_schema_privilege(r.oid, n.oid, 'CREATE') AS create_object
FROM pg_roles r CROSS JOIN pg_namespace n
WHERE r.rolname IN ('recall_migrator', 'recall_user')
  AND n.nspname IN ('recall_app', 'recall_history')
ORDER BY r.rolname, n.nspname;

SELECT n.nspname,
       CASE WHEN a.grantee = 0 THEN 'PUBLIC' ELSE pg_get_userbyid(a.grantee) END AS grantee,
       d.defaclobjtype AS kind, a.privilege_type, a.is_grantable
FROM pg_default_acl d
JOIN pg_namespace n ON n.oid = d.defaclnamespace
CROSS JOIN LATERAL aclexplode(d.defaclacl) a
WHERE d.defaclrole = 'recall_migrator'::regrole
  AND n.nspname IN ('recall_app', 'recall_history')
  AND d.defaclobjtype IN ('r', 'S')
  AND a.grantee IN (0, 'recall_user'::regrole::oid)
ORDER BY 1, 2, 3, 4;

SELECT relname,
       has_table_privilege('recall_user', oid, 'SELECT') AS can_read,
       has_table_privilege('recall_user', oid, 'INSERT') AS can_insert,
       has_table_privilege('recall_user', oid, 'UPDATE') AS can_update,
       has_table_privilege('recall_user', oid, 'DELETE') AS can_delete
FROM pg_class
WHERE relnamespace = 'recall_app'::regnamespace AND relkind IN ('r', 'p');

SELECT relname,
       has_sequence_privilege('recall_user', oid, 'USAGE') AS can_use,
       has_sequence_privilege('recall_user', oid, 'UPDATE') AS can_set
FROM pg_class
WHERE relnamespace = 'recall_app'::regnamespace AND relkind = 'S';
```

Expect only the login flag to be true for both roles. Both schemas should list `recall_migrator` as owner. Both roles can connect and only the migrator should be able to create temporary tables.

| Role | Schema | USAGE | CREATE |
| --- | --- | --- | --- |
| `recall_migrator` | `recall_app` | Yes | Yes |
| `recall_migrator` | `recall_history` | Yes | Yes |
| `recall_user` | `recall_app` | Yes | No |
| `recall_user` | `recall_history` | No | No |

Expect five default grants for `recall_user` in `recall_app` only, covering four table operations (`r`) and sequence usage (`S`), all without grant options. Expect no rows for `recall_history` or `PUBLIC`. The last two queries return no rows before migrations. Application tables should allow all four operations and sequences should allow usage only.
