#!/usr/bin/env bash
#
# fetch-filters.sh — download uBO/EasyList filter assets, verify them, and
# bundle them into :core:adblock.
#
#   ./scripts/fetch-filters.sh            Download + verify against the committed
#                                         manifest. Fails if upstream changed.
#   ./scripts/fetch-filters.sh --update   Download + rewrite the manifest (use
#                                         only when intentionally refreshing).
#   ./scripts/fetch-filters.sh --verify   Offline: verify existing assets against
#                                         the committed manifest.
#
# Filter lists are GPL-3.0 data assets. We ship the rule text unchanged, keep
# upstream license headers, and never link upstream source code.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DEST="$ROOT/core/adblock/src/main/assets/filters"
LICENSE_DIR="$DEST/licenses"
MANIFEST="$DEST/manifest.json"
PROVENANCE="$DEST/PROVENANCE.md"
UA_REF="${UASSETS_REF:-master}"

MODE="verify-latest"
case "${1:-}" in
  --update) MODE="update" ;;
  --verify) MODE="verify-only" ;;
  "") ;;
  -h|--help)
    sed -n '2,30p' "$0"
    exit 0
    ;;
  *)
    echo "unknown option: $1" >&2
    exit 2
    ;;
esac

command -v curl >/dev/null || { echo "curl is required" >&2; exit 1; }
command -v python3 >/dev/null || { echo "python3 is required" >&2; exit 1; }

mkdir -p "$DEST" "$LICENSE_DIR"

# id|title|category|license|enabledByDefault|comma-separated urls
LISTS=(
  "easylist|EasyList|ads|GPL-3.0|true|https://easylist.to/easylist/easylist.txt"
  "easyprivacy|EasyPrivacy|privacy|GPL-3.0|true|https://easylist.to/easylist/easyprivacy.txt"
  "ublock-filters|uBlock filters|ads|GPL-3.0|true|https://cdn.jsdelivr.net/gh/uBlockOrigin/uAssets@${UA_REF}/filters/filters.txt"
  "ublock-badware|uBlock badware risks|security|GPL-3.0|true|https://cdn.jsdelivr.net/gh/uBlockOrigin/uAssets@${UA_REF}/filters/badware.txt"
  "ublock-privacy|uBlock privacy|privacy|GPL-3.0|true|https://cdn.jsdelivr.net/gh/uBlockOrigin/uAssets@${UA_REF}/filters/privacy.txt"
  "ublock-unbreak|uBlock unbreak|unbreak|GPL-3.0|true|https://cdn.jsdelivr.net/gh/uBlockOrigin/uAssets@${UA_REF}/filters/unbreak.txt"
  "ublock-quick-fixes|uBlock quick fixes|ads|GPL-3.0|true|https://cdn.jsdelivr.net/gh/uBlockOrigin/uAssets@${UA_REF}/filters/quick-fixes.txt"
  "ublock-annoyances|uBlock annoyances|annoyances|GPL-3.0|false|https://cdn.jsdelivr.net/gh/uBlockOrigin/uAssets@${UA_REF}/filters/annoyances-cookies.txt,https://cdn.jsdelivr.net/gh/uBlockOrigin/uAssets@${UA_REF}/filters/annoyances-others.txt"
)

download() {
  local url="$1"
  local out="$2"
  curl --fail --location --silent --show-error \
    --retry 3 --retry-delay 2 --connect-timeout 20 --max-time 180 \
    --user-agent "Pectin-FilterFetcher/1.0" \
    "$url" -o "$out"
}

sha256_of() {
  if command -v sha256sum >/dev/null; then
    sha256sum "$1" | awk '{print $1}'
  else
    shasum -a 256 "$1" | awk '{print $1}'
  fi
}

verify_against_manifest() {
  python3 - "$MANIFEST" "$DEST" <<'PY'
import hashlib, json, os, sys
manifest_path, dest = sys.argv[1], sys.argv[2]
with open(manifest_path, encoding="utf-8") as fh:
    manifest = json.load(fh)
errors = []
for entry in manifest["lists"]:
    path = os.path.join(dest, os.path.basename(entry["assetPath"]))
    if not os.path.exists(path):
        errors.append(f"missing asset: {entry['assetPath']}")
        continue
    digest = hashlib.sha256(open(path, "rb").read()).hexdigest()
    if digest != entry["sha256"]:
        errors.append(
            f"{entry['id']}: sha256 mismatch (manifest {entry['sha256'][:12]}…, file {digest[:12]}…)"
        )
if errors:
    print("filter asset verification FAILED:", file=sys.stderr)
    for err in errors:
        print("  - " + err, file=sys.stderr)
    sys.exit(1)
print(f"filter assets OK ({len(manifest['lists'])} lists)")
PY
}

if [[ "$MODE" == "verify-only" ]]; then
  [[ -f "$MANIFEST" ]] || { echo "manifest missing: $MANIFEST" >&2; exit 1; }
  verify_against_manifest
  du -ch "$DEST"/*.txt | tail -1
  exit 0
fi

TMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TMP_DIR"' EXIT

echo "==> downloading ${#LISTS[@]} filter lists (ref: $UA_REF)"
for spec in "${LISTS[@]}"; do
  IFS='|' read -r id _title _category _license _enabled urls <<<"$spec"
  echo "  - $id"
  : >"$TMP_DIR/$id.txt"
  IFS=',' read -ra url_array <<<"$urls"
  for url in "${url_array[@]}"; do
    download "$url" "$TMP_DIR/$id.part"
    # A list shorter than 4 KiB is almost certainly an error page, not a list.
    bytes="$(wc -c <"$TMP_DIR/$id.part")"
    if (( bytes < 4096 )); then
      echo "downloaded $id part is suspiciously small ($bytes bytes): $url" >&2
      exit 1
    fi
    {
      echo "! Pectin composite source: $url"
      cat "$TMP_DIR/$id.part"
      echo
    } >>"$TMP_DIR/$id.txt"
  done
done

# Upstream uBO license (GPL-3.0). EasyList/easyprivacy license headers are
# captured from the first lines of each downloaded list.
if [[ ! -f "$LICENSE_DIR/uBlockOrigin-LICENSE.txt" ]]; then
  download "https://cdn.jsdelivr.net/gh/uBlockOrigin/uAssets@${UA_REF}/LICENSE" \
    "$LICENSE_DIR/uBlockOrigin-LICENSE.txt" || true
fi

if [[ "$MODE" == "verify-latest" && -f "$MANIFEST" ]]; then
  # Compare fresh downloads against the committed manifest before replacing.
  python3 - "$MANIFEST" "$TMP_DIR" <<'PY'
import hashlib, json, os, sys
manifest = json.load(open(sys.argv[1], encoding="utf-8"))
tmp = sys.argv[2]
errors = []
for entry in manifest["lists"]:
    path = os.path.join(tmp, entry["id"] + ".txt")
    if not os.path.exists(path):
        errors.append(f"missing download: {entry['id']}")
        continue
    digest = hashlib.sha256(open(path, "rb").read()).hexdigest()
    if digest != entry["sha256"]:
        errors.append(f"{entry['id']}: upstream changed (manifest {entry['sha256'][:12]}…, download {digest[:12]}…)")
if errors:
    print("upstream filter lists differ from the committed manifest:", file=sys.stderr)
    for err in errors:
        print("  - " + err, file=sys.stderr)
    print("Re-run with --update only after reviewing the change.", file=sys.stderr)
    sys.exit(1)
print("upstream lists match the committed manifest")
PY
fi

echo "==> installing assets"
for spec in "${LISTS[@]}"; do
  IFS='|' read -r id title category license enabled urls <<<"$spec"
  cp "$TMP_DIR/$id.txt" "$DEST/$id.txt"
  {
    echo "Sources:"
    IFS=',' read -ra url_array <<<"$urls"
    for url in "${url_array[@]}"; do echo "  - $url"; done
    echo "Retrieved: $(date -u +%Y-%m-%dT%H:%M:%SZ)"
    echo "License: $license (filter list used as a data asset)"
    echo "----- upstream header -----"
    head -n 30 "$TMP_DIR/$id.txt"
  } >"$LICENSE_DIR/$id.LICENSE.txt"
done

if [[ "$MODE" == "update" || ! -f "$MANIFEST" ]]; then
  echo "==> writing manifest"
  python3 - "$DEST" "$MANIFEST" "${LISTS[@]}" <<'PY'
import datetime, hashlib, json, os, sys
dest, manifest_path = sys.argv[1], sys.argv[2]
specs = sys.argv[3:]
lists = []
for spec in specs:
    ident, title, category, license_name, enabled, urls = spec.split("|", 5)
    path = os.path.join(dest, ident + ".txt")
    data = open(path, "rb").read()
    lists.append({
        "id": ident,
        "title": title,
        "category": category,
        "sourceUrls": [u for u in urls.split(",") if u],
        "assetPath": "filters/" + ident + ".txt",
        "sha256": hashlib.sha256(data).hexdigest(),
        "bytes": len(data),
        "license": license_name,
        "enabledByDefault": enabled == "true",
    })
manifest = {
    "schemaVersion": 1,
    "generatedAt": datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
    "lists": lists,
}
with open(manifest_path, "w", encoding="utf-8") as fh:
    json.dump(manifest, fh, indent=2, ensure_ascii=False)
    fh.write("\n")
print(f"wrote {manifest_path} ({len(lists)} lists)")
PY
fi

echo "==> writing provenance"
python3 - "$MANIFEST" "$PROVENANCE" <<'PY'
import json, sys
manifest = json.load(open(sys.argv[1], encoding="utf-8"))
rows = ["# Filter rule provenance", "",
        "Generated by `scripts/fetch-filters.sh`. Rule text is shipped unchanged as a data",
        "asset; upstream licenses are included in `licenses/`.", "",
        "| List | Category | License | Bytes | Enabled by default | Source |",
        "| --- | --- | --- | ---: | --- | --- |"]
total = 0
for e in manifest["lists"]:
    total += e["bytes"]
    rows.append(
        f"| {e['title']} (`{e['id']}`) | {e['category']} | {e['license']} | "
        f"{e['bytes']:,} | {'yes' if e['enabledByDefault'] else 'no'} | "
        f"{'<br>'.join(f'<{u}>' for u in e['sourceUrls'])} |"
    )
rows += ["", f"**Total raw rule text: {total:,} bytes ({total / 1024 / 1024:.2f} MiB).**",
         f"Manifest generated at {manifest['generatedAt']}.", ""]
open(sys.argv[2], "w", encoding="utf-8").write("\n".join(rows))
print(f"wrote {sys.argv[2]}, total {total / 1024 / 1024:.2f} MiB")
PY

if [[ -f "$MANIFEST" ]]; then
  verify_against_manifest
fi

echo "==> done"
du -sh "$DEST"
