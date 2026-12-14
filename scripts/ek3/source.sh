#!/usr/bin/env bash
set -euo pipefail
out=$1
mkdir "$out/source"
git ls-files -co --exclude-standard -z -- . ':!docs/ek3/reports' | tar --null -T - -cf - | tar -xf - -C "$out/source"

docker run --rm --network none -v "$out/source:/src:ro" -w /src semgrep/semgrep:1.136.0 \
    semgrep scan --metrics=off --disable-version-check --no-git-ignore --jobs 2 \
    --config scripts/ek3/rules.yml --json client/src server/dedus/src/main > "$out/sast.json"

mkdir "$out/source/.git"
for scope in dir git; do
    docker run --rm --network none -v "$out:/output" -v "$out/source:/repo:ro" -v "$PWD/.git:/repo/.git:ro" -w /repo \
        -e GIT_CONFIG_COUNT=1 -e GIT_CONFIG_KEY_0=safe.directory -e GIT_CONFIG_VALUE_0=/repo \
        zricethezav/gitleaks:v8.24.3 "$scope" --redact=100 --exit-code 0 --report-format json \
        --report-path "/output/raw-$scope.json"
    python3 -c '
import json, sys
keys = ["RuleID", "File", "StartLine", "EndLine", "Commit"]
json.dump([{k: row[k] for k in keys} for row in json.load(sys.stdin)], sys.stdout, indent=2)
' < "$out/raw-$scope.json" > "$out/secrets-$scope.json"
done
