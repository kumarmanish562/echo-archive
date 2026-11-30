-- EchoArchive PostgreSQL Extensions
-- This script creates required extensions for EchoArchive

-- PostGIS extension for geographic data
CREATE EXTENSION IF NOT EXISTS postgis;

-- pgvector extension for vector similarity search
CREATE EXTENSION IF NOT EXISTS vector;

-- Enable required extensions
SELECT PostGIS_Full_Version();
SELECT vector_version();