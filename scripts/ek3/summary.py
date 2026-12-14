import gzip
import json
import sys
from collections import Counter
from pathlib import Path

out = Path(sys.argv[1])
image, layers = (out / "version.txt").read_text().splitlines()[-1].split(" ", 1)
if not (out / "dast.txt").read_text().startswith("image=" + image + " "):
    sys.exit("Unexpected DAST image")

sast = json.loads((out / "sast.json").read_text())
if sast["errors"] or not sast["paths"]["scanned"]:
    sys.exit("Incomplete Semgrep scan")
print("Semgrep", sast["version"], "files", len(sast["paths"]["scanned"]), "findings", len(sast["results"]))
for scope in ("dir", "git"):
    matches = json.loads((out / f"secrets-{scope}.json").read_text())
    print("Gitleaks", scope, "matches", len(matches))

for target in ("client", "server"):
    report = json.load(gzip.open(out / f"{target}.json.gz"))
    bom = json.load(gzip.open(out / f"{target}.cdx.json.gz"))
    print(target, bom["bomFormat"], "components", len(bom["components"]))
    if target == "server":
        if report["Metadata"]["DiffIDs"] != json.loads(layers):
            sys.exit("Unexpected image layers")
        print("Trivy image config", report["Metadata"]["ImageID"], "layers match Docker")
    types = {r["Type"] for r in report["Results"] if r.get("Packages")}
    required = {"npm"} if target == "client" else {"ubuntu", "jar"}
    if not required <= types or not bom["components"]:
        sys.exit("Missing components")
    for result in report["Results"]:
        findings = result.get("Vulnerabilities", [])
        print(result["Type"], len(result.get("Packages", [])), "packages", dict(Counter(v["Severity"] for v in findings)))
        for v in findings:
            if v["Severity"] in ("CRITICAL", "HIGH"):
                print(v["Severity"], v["VulnerabilityID"], v["PkgName"], v["InstalledVersion"])
