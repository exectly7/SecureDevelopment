#!/bin/sh
set -eu
cd "$(dirname "$0")"

# create-drop допустим только на отдельной тестовой базе.
export POSTGRES_PASSWORD="$(openssl rand -hex 24)"
db=$(docker run --rm -d -e POSTGRES_PASSWORD -p 127.0.0.1::5432 postgres:17-alpine)
trap 'docker stop "$db" >/dev/null' EXIT

export DB_HOST=127.0.0.1 DB_NAME=postgres DB_USERNAME=postgres DB_PASSWORD="$POSTGRES_PASSWORD"
export DB_PORT="$(docker port "$db" 5432/tcp | cut -d: -f2)"
export JPA_DDL_AUTO=create-drop JWT_SECRET="$(openssl rand -base64 32)" JWT_EXPIRATION_SECONDS=3600

for attempt in $(seq 1 30); do
    if docker exec "$db" pg_isready -h 127.0.0.1 -U postgres -q; then
        ./gradlew --no-daemon test --rerun-tasks "$@"
        exit 0
    fi
    sleep 1
done
echo "PostgreSQL не запустился за 30 секунд" >&2
exit 1
