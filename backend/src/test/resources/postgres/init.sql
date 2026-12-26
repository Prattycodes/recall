-- Runs only during first initialization of the disposable PostgreSQL container.
\getenv runtime_password TEST_RUNTIME_PASSWORD
\getenv migrator_password TEST_MIGRATOR_PASSWORD

CREATE ROLE recall_user LOGIN PASSWORD :'runtime_password';
CREATE ROLE recall_migrator LOGIN PASSWORD :'migrator_password';
REVOKE TEMPORARY ON DATABASE recall_test FROM PUBLIC;
GRANT TEMPORARY ON DATABASE recall_test TO recall_migrator;

CREATE SCHEMA recall_app AUTHORIZATION recall_migrator;
CREATE SCHEMA recall_history AUTHORIZATION recall_migrator;
REVOKE ALL ON SCHEMA recall_app, recall_history FROM PUBLIC;
GRANT USAGE ON SCHEMA recall_app TO recall_user;

ALTER ROLE recall_user IN DATABASE recall_test SET search_path = recall_app;
ALTER ROLE recall_migrator IN DATABASE recall_test SET search_path = recall_app;
ALTER DEFAULT PRIVILEGES FOR ROLE recall_migrator IN SCHEMA recall_app
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO recall_user;
ALTER DEFAULT PRIVILEGES FOR ROLE recall_migrator IN SCHEMA recall_app
    GRANT USAGE ON SEQUENCES TO recall_user;
