-- EchoArchive Database Schema Initialization
-- Creates schemas and users for EchoArchive application

-- Create application user if not exists
DO $$
BEGIN
    IF NOT EXISTS (SELECT FROM pg_catalog.pg_roles WHERE rolname = 'echoarchive_app') THEN
        CREATE ROLE echoarchive_app WITH LOGIN PASSWORD 'echoarchive_password';
    END IF;
END $$;

-- Create schemas
CREATE SCHEMA IF NOT EXISTS user_schema AUTHORIZATION echoarchive_app;
CREATE SCHEMA IF NOT EXISTS organization_schema AUTHORIZATION echoarchive_app;
CREATE SCHEMA IF NOT EXISTS collection_schema AUTHORIZATION echoarchive_app;
CREATE SCHEMA IF NOT EXISTS record_schema AUTHORIZATION echoarchive_app;
CREATE SCHEMA IF NOT EXISTS media_schema AUTHORIZATION echoarchive_app;
CREATE SCHEMA IF NOT EXISTS search_schema AUTHORIZATION echoarchive_app;
CREATE SCHEMA IF NOT EXISTS access_schema AUTHORIZATION echoarchive_app;
CREATE SCHEMA IF NOT EXISTS audit_schema AUTHORIZATION echoarchive_app;
CREATE SCHEMA IF NOT EXISTS notification_schema AUTHORIZATION echoarchive_app;

-- Grant permissions
GRANT ALL PRIVILEGES ON SCHEMA user_schema TO echoarchive_app;
GRANT ALL PRIVILEGES ON SCHEMA organization_schema TO echoarchive_app;
GRANT ALL PRIVILEGES ON SCHEMA collection_schema TO echoarchive_app;
GRANT ALL PRIVILEGES ON SCHEMA record_schema TO echoarchive_app;
GRANT ALL PRIVILEGES ON SCHEMA media_schema TO echoarchive_app;
GRANT ALL PRIVILEGES ON SCHEMA search_schema TO echoarchive_app;
GRANT ALL PRIVILEGES ON SCHEMA access_schema TO echoarchive_app;
GRANT ALL PRIVILEGES ON SCHEMA audit_schema TO echoarchive_app;
GRANT ALL PRIVILEGES ON SCHEMA notification_schema TO echoarchive_app;

-- Grant database privileges
GRANT CREATE ON SCHEMA user_schema TO echoarchive_app;
GRANT CREATE ON SCHEMA organization_schema TO echoarchive_app;
GRANT CREATE ON SCHEMA collection_schema TO echoarchive_app;
GRANT CREATE ON SCHEMA record_schema TO echoarchive_app;
GRANT CREATE ON SCHEMA media_schema TO echoarchive_app;
GRANT CREATE ON SCHEMA search_schema TO echoarchive_app;
GRANT CREATE ON SCHEMA access_schema TO echoarchive_app;
GRANT CREATE ON SCHEMA audit_schema TO echoarchive_app;
GRANT CREATE ON SCHEMA notification_schema TO echoarchive_app;