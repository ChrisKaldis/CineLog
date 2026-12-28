CREATE ROLE cinelog_migrator LOGIN PASSWORD 'test-migrator-password';
CREATE ROLE cinelog_app LOGIN PASSWORD 'test-app-password';

GRANT CONNECT ON DATABASE cinelog_test TO cinelog_migrator, cinelog_app;
ALTER SCHEMA public OWNER TO cinelog_migrator;
GRANT USAGE, CREATE ON SCHEMA public TO cinelog_migrator;
GRANT USAGE ON SCHEMA public TO cinelog_app;

ALTER DEFAULT PRIVILEGES FOR ROLE cinelog_migrator IN SCHEMA public
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO cinelog_app;
ALTER DEFAULT PRIVILEGES FOR ROLE cinelog_migrator IN SCHEMA public
    GRANT USAGE, SELECT ON SEQUENCES TO cinelog_app;
