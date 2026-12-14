#!/usr/bin/env bash
set -euo pipefail
net=$(docker network create "dedus-ek3-$$")
db= app=
cleanup() {
  if [ -n "$app" ]; then docker stop "$app" >/dev/null || true; fi
  if [ -n "$db" ]; then docker stop "$db" >/dev/null || true; fi
  docker network rm "$net" >/dev/null
}
trap cleanup EXIT
export POSTGRES_PASSWORD="$(openssl rand -hex 24)"
db=$(docker run --rm -d --network "$net" --network-alias db -e POSTGRES_PASSWORD postgres:17-alpine)
export DB_PASSWORD="$POSTGRES_PASSWORD" JWT_SECRET="$(openssl rand -base64 32)"
app=$(docker run --rm -d --network "$net" -p 127.0.0.1::8080 -e DB_HOST=db -e DB_PORT=5432 -e DB_NAME=postgres -e DB_USERNAME=postgres -e DB_PASSWORD -e JPA_DDL_AUTO=update -e JWT_SECRET -e JWT_EXPIRATION_SECONDS=900 "$1")
port=$(docker port "$app" 8080/tcp | cut -d: -f2)
for i in $(seq 1 90); do
 if curl --noproxy "*" --max-time 2 -sf "http://127.0.0.1:$port/api/auth/ping" >/dev/null; then break; fi
 sleep 1
done
docker inspect --format 'image={{.Image}} user={{.Config.User}}' "$app"
docker inspect --format 'postgres={{.Image}}' "$db"
docker exec "$db" postgres --version

export TEST_PASSWORD="$(openssl rand -hex 16)"
docker exec -i "$db" psql -q -U postgres -v ON_ERROR_STOP=1 <<SQL
CREATE EXTENSION pgcrypto;
INSERT INTO users (id,email,email_verified,password_hash)
SELECT id, id || '@example.test', true, crypt('$TEST_PASSWORD', gen_salt('bf', 6))
FROM generate_series(101,105) AS id;
INSERT INTO user_roles (user_id,role) VALUES
(101,'CLIENT'), (102,'CLIENT'), (103,'ADMIN'), (104,'ENGINEER'), (105,'SUPERUSER');
SQL
python3 scripts/ek3/dast.py "$port"
