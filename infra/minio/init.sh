#!/bin/sh
set -eu

: "${S3_ACCESS_KEY:?Set S3_ACCESS_KEY in .env}"
: "${S3_SECRET_KEY:?Set S3_SECRET_KEY in .env}"
if [ "$S3_ACCESS_KEY" = "$MINIO_ROOT_USER" ] || [ "$S3_SECRET_KEY" = "$MINIO_ROOT_PASSWORD" ]; then
    echo "Use separate credentials for the application" >&2
    exit 1
fi

case "$S3_BUCKET" in
    ""|*[!a-z0-9.-]*) echo "Invalid S3_BUCKET" >&2; exit 1 ;;
esac

mc alias set local http://minio:9000 "$MINIO_ROOT_USER" "$MINIO_ROOT_PASSWORD"
mc mb --ignore-existing "local/$S3_BUCKET"
mc anonymous set none "local/$S3_BUCKET"

cat > /tmp/photos.json <<POLICY
{
    "Version": "2012-10-17",
    "Statement": [{
        "Effect": "Allow",
        "Action": ["s3:GetObject", "s3:PutObject", "s3:DeleteObject"],
        "Resource": ["arn:aws:s3:::$S3_BUCKET/intake/*"]
    }]
}
POLICY

mc admin policy create local dedus-photos /tmp/photos.json
mc admin user add local "$S3_ACCESS_KEY" "$S3_SECRET_KEY"
mc admin policy attach local dedus-photos --user "$S3_ACCESS_KEY"
