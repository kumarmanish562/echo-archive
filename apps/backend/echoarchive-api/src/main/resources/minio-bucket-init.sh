#!/bin/bash
# MinIO bucket initialization script for EchoArchive

set -e

# Wait for MinIO to be ready
echo "Waiting for MinIO to be available..."
for i in {1..30}; do
    if curl -s http://minio:9000/minio/health/live > /dev/null 2>&1; then
        echo "MinIO is available"
        break
    fi
    echo "Waiting for MinIO... ($i/30)"
    sleep 1
done

# Set up MinIO client
export MC_HOST_myminio="http://minioadmin:minioadmin@minio:9000"

# Create bucket if it doesn't exist
echo "Creating echoarchive-media bucket..."
mc ls myminio/echoarchive-media > /dev/null 2>&1 || mc mb myminio/echoarchive-media

# Set bucket policy to public for testing (change for production)
echo "Setting bucket policy..."
mc policy set public myminio/echoarchive-media

echo "MinIO initialization complete"
