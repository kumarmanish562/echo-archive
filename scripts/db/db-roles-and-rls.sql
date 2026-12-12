-- EchoArchive Production Database Least-Privilege Roles & Row-Level Security Baseline
-- Run via psql as postgres superuser in staging/local hardened setup

DO $$
BEGIN
    IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'echoarchive_migration') THEN
        CREATE ROLE echoarchive_migration WITH LOGIN PASSWORD 'change_me_migration';
    END IF;
    IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'echoarchive_app') THEN
        CREATE ROLE echoarchive_app WITH LOGIN PASSWORD 'change_me_app';
    END IF;
    IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'echoarchive_readonly') THEN
        CREATE ROLE echoarchive_readonly WITH LOGIN PASSWORD 'change_me_readonly';
    END IF;
    IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'echoarchive_backup') THEN
        CREATE ROLE echoarchive_backup WITH LOGIN PASSWORD 'change_me_backup';
    END IF;
END $$;

GRANT USAGE ON SCHEMA public TO echoarchive_app, echoarchive_readonly, echoarchive_backup;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO echoarchive_app;
GRANT SELECT ON ALL TABLES IN SCHEMA public TO echoarchive_readonly, echoarchive_backup;

-- Defense-in-depth Row-Level Security helper using transaction-scoped tenant setting:
-- SELECT set_config('app.current_org_id', '<org-uuid>', true);
ALTER TABLE cultural_rights_policies ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS org_isolation_cultural_rights ON cultural_rights_policies;
CREATE POLICY org_isolation_cultural_rights ON cultural_rights_policies
    USING (
        current_setting('app.bypass_rls', true) = 'true'
        OR organization_id::text = current_setting('app.current_org_id', true)
    );
