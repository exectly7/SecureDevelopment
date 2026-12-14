#!/usr/bin/env bash
set -euo pipefail
out=$1
image=$2
docker save "$image" -o "$out/app.tar"
trivy() {
    docker run --rm -v dedus-ek3-trivy:/root/.cache/trivy \
        -v "$out:/scan:ro" -v "$PWD/client/package-lock.json:/client/package-lock.json:ro" \
        -v "$PWD/client/package.json:/client/package.json:ro" aquasec/trivy:0.69.3 "$@"
}
for target in client server; do
    args=(fs --include-dev-deps /client)
    if [[ $target == server ]]; then
        args=(image --input /scan/app.tar)
    fi
    trivy "${args[@]}" --skip-version-check --offline-scan --no-progress --scanners vuln --list-all-pkgs --format json > "$out/$target.json"
    trivy convert --format cyclonedx "/scan/$target.json" > "$out/$target.cdx.json"
    gzip -n "$out/$target.json" "$out/$target.cdx.json"
done
rm "$out/app.tar"
