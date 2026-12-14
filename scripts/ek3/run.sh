#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
mkdir -p build
out=$(mktemp -d "$PWD/build/ek3.XXXXXXXX")
trap 'rm -rf "$out"' EXIT
reports=docs/ek3/reports
image=dedus-app:ek3-check

{
    date -u +%FT%TZ
    git rev-parse HEAD
    git status --short -- client server/dedus infra Dockerfile compose.yaml scripts/ek3 .github
    git ls-files -co --exclude-standard -z -- client server/dedus infra Dockerfile compose.yaml \
        .dockerignore .env.example scripts/ek3 .github | LC_ALL=C sort -z | xargs -0 sha256sum | sha256sum
} > "$out/version.txt"

docker build --provenance=false -t "$image" .
docker image inspect "$image" --format '{{.Id}} {{json .RootFS.Layers}}' >> "$out/version.txt"
bash scripts/ek3/source.sh "$out"
bash scripts/ek3/components.sh "$out" "$image"
bash scripts/ek3/dast.sh "$image" | tee "$out/dast.txt"
python3 scripts/ek3/summary.py "$out" | tee "$out/summary.txt"

mkdir -p "$reports"
cp "$out"/*.txt "$out"/*.gz "$out"/sast.json "$out"/secrets-*.json "$reports/"
echo "Reports: $reports"
