\getenv database_name POSTGRES_DB
\getenv postgres_password POSTGRES_PASSWORD
\getenv cinelog_app_password CINELOG_APP_PASSWORD
\getenv cinelog_migrator_password CINELOG_MIGRATOR_PASSWORD
\getenv legacy_postgres_user LEGACY_POSTGRES_USER

SELECT format(
    'CREATE ROLE postgres WITH LOGIN SUPERUSER CREATEDB CREATEROLE REPLICATION BYPASSRLS PASSWORD %L',
    :'postgres_password'
)
WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'postgres')
\gexec

ALTER ROLE postgres WITH
    LOGIN PASSWORD :'postgres_password'
    SUPERUSER CREATEDB CREATEROLE REPLICATION BYPASSRLS;

SELECT format('ALTER DATABASE %I OWNER TO postgres', :'database_name')
\gexec

SELECT format(
    'CREATE ROLE cinelog_migrator WITH LOGIN PASSWORD %L NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS NOINHERIT',
    :'cinelog_migrator_password'
)
WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'cinelog_migrator')
\gexec

ALTER ROLE cinelog_migrator WITH
    LOGIN PASSWORD :'cinelog_migrator_password'
    NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS NOINHERIT;

SELECT format(
    'CREATE ROLE cinelog_app WITH LOGIN PASSWORD %L NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS NOINHERIT',
    :'cinelog_app_password'
)
WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'cinelog_app')
\gexec

ALTER ROLE cinelog_app WITH
    LOGIN PASSWORD :'cinelog_app_password'
    NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS NOINHERIT;

DO $$
DECLARE
    membership record;
BEGIN
    FOR membership IN
        SELECT member.rolname AS member_name, granted.rolname AS granted_name
        FROM pg_auth_members role_membership
        JOIN pg_roles member ON member.oid = role_membership.member
        JOIN pg_roles granted ON granted.oid = role_membership.roleid
        WHERE member.rolname IN ('cinelog_app', 'cinelog_migrator')
    LOOP
        EXECUTE format('REVOKE %I FROM %I', membership.granted_name, membership.member_name);
    END LOOP;
END
$$;

GRANT CONNECT ON DATABASE :"database_name" TO cinelog_migrator, cinelog_app;
REVOKE CREATE ON DATABASE :"database_name" FROM PUBLIC, cinelog_app;
REVOKE CREATE ON SCHEMA public FROM PUBLIC, cinelog_app;
ALTER SCHEMA public OWNER TO cinelog_migrator;
GRANT USAGE, CREATE ON SCHEMA public TO cinelog_migrator;
GRANT USAGE ON SCHEMA public TO cinelog_app;

DO $$
DECLARE
    app_object record;
BEGIN
    FOR app_object IN
        SELECT relation.relname, relation.relkind
        FROM pg_class relation
        JOIN pg_namespace namespace ON namespace.oid = relation.relnamespace
        WHERE namespace.nspname = 'public'
          AND (
              relation.relkind IN ('r', 'p')
              OR (
                  relation.relkind = 'S'
                  AND NOT EXISTS (
                      SELECT 1
                      FROM pg_depend dependency
                      WHERE dependency.classid = 'pg_class'::regclass
                        AND dependency.objid = relation.oid
                        AND dependency.refclassid = 'pg_class'::regclass
                        AND dependency.deptype IN ('a', 'i')
                  )
              )
          )
    LOOP
        IF app_object.relkind = 'S' THEN
            EXECUTE format('ALTER SEQUENCE public.%I OWNER TO cinelog_migrator', app_object.relname);
        ELSE
            EXECUTE format('ALTER TABLE public.%I OWNER TO cinelog_migrator', app_object.relname);
        END IF;
    END LOOP;
END
$$;

REVOKE ALL PRIVILEGES ON ALL TABLES IN SCHEMA public FROM PUBLIC;
REVOKE ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public FROM PUBLIC;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO cinelog_app;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO cinelog_app;

ALTER DEFAULT PRIVILEGES FOR ROLE cinelog_migrator
    REVOKE ALL ON TABLES FROM PUBLIC;
ALTER DEFAULT PRIVILEGES FOR ROLE cinelog_migrator
    REVOKE ALL ON SEQUENCES FROM PUBLIC;
ALTER DEFAULT PRIVILEGES FOR ROLE cinelog_migrator IN SCHEMA public
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO cinelog_app;
ALTER DEFAULT PRIVILEGES FOR ROLE cinelog_migrator IN SCHEMA public
    GRANT USAGE, SELECT ON SEQUENCES TO cinelog_app;

DO $$
BEGIN
    IF to_regclass('public.flyway_schema_history') IS NOT NULL THEN
        REVOKE ALL PRIVILEGES ON TABLE public.flyway_schema_history FROM cinelog_app;
    END IF;
END
$$;

SELECT format(
    'ALTER ROLE %I WITH NOLOGIN',
    :'legacy_postgres_user'
)
WHERE :'legacy_postgres_user' <> ''
  AND :'legacy_postgres_user' <> 'postgres'
  AND EXISTS (SELECT 1 FROM pg_roles WHERE rolname = :'legacy_postgres_user')
\gexec
