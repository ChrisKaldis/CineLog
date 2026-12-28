DO $$
DECLARE
    postgres_password text := 'REPLACE_WITH_POSTGRES_PASSWORD';
    migrator_password text := 'REPLACE_WITH_CINELOG_MIGRATOR_PASSWORD';
    app_password text := 'REPLACE_WITH_CINELOG_APP_PASSWORD';
    legacy_admin text := 'REPLACE_WITH_OLD_POSTGRES_USER';
    membership record;
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'postgres') THEN
        EXECUTE format(
            'ALTER ROLE postgres WITH LOGIN SUPERUSER CREATEDB CREATEROLE REPLICATION BYPASSRLS PASSWORD %L',
            postgres_password
        );
    ELSE
        EXECUTE format(
            'CREATE ROLE postgres WITH LOGIN SUPERUSER CREATEDB CREATEROLE REPLICATION BYPASSRLS PASSWORD %L',
            postgres_password
        );
    END IF;

    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'cinelog_migrator') THEN
        EXECUTE format(
            'ALTER ROLE cinelog_migrator WITH LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS NOINHERIT PASSWORD %L',
            migrator_password
        );
    ELSE
        EXECUTE format(
            'CREATE ROLE cinelog_migrator WITH LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS NOINHERIT PASSWORD %L',
            migrator_password
        );
    END IF;

    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'cinelog_app') THEN
        EXECUTE format(
            'ALTER ROLE cinelog_app WITH LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS NOINHERIT PASSWORD %L',
            app_password
        );
    ELSE
        EXECUTE format(
            'CREATE ROLE cinelog_app WITH LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS NOINHERIT PASSWORD %L',
            app_password
        );
    END IF;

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

ALTER DATABASE cinelog OWNER TO postgres;

DO $$
DECLARE
    app_object record;
    membership record;
    legacy_admin text := 'REPLACE_WITH_OLD_POSTGRES_USER';
BEGIN
    EXECUTE format(
        'GRANT CONNECT ON DATABASE %I TO cinelog_migrator, cinelog_app',
        current_database()
    );
    EXECUTE format(
        'REVOKE CREATE ON DATABASE %I FROM PUBLIC, cinelog_app',
        current_database()
    );

    REVOKE CREATE ON SCHEMA public FROM PUBLIC, cinelog_app;
    ALTER SCHEMA public OWNER TO cinelog_migrator;
    GRANT USAGE, CREATE ON SCHEMA public TO cinelog_migrator;
    GRANT USAGE ON SCHEMA public TO cinelog_app;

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

    IF to_regclass('public.flyway_schema_history') IS NOT NULL THEN
        REVOKE ALL PRIVILEGES ON TABLE public.flyway_schema_history FROM cinelog_app;
    END IF;

    FOR membership IN
        SELECT role.rolname
        FROM pg_roles role
        WHERE role.rolname = legacy_admin
          AND role.rolname <> 'postgres'
    LOOP
        EXECUTE format('ALTER ROLE %I WITH NOLOGIN', membership.rolname);
    END LOOP;
END
$$;
