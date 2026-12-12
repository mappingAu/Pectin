#!/usr/bin/env bash
#
# fetch-fonts.sh — generate Pectin's bundled Google Sans Flex instances.
#
# The upstream variable font is SIL Open Font License 1.1. We create two
# optical-size families:
#   * google_sans_display_*  (opsz 48) — display / headline
#   * google_sans_text_*     (opsz 14) — title / body / label
# and subset them to Latin to keep the APK small. Web page content is never
# affected by these files; WebView keeps the site's own fonts.
#
# Requires Python 3 + fonttools (`python3 -m pip install --user fonttools`).
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DEST="$ROOT/core/designsystem/src/main/res/font"
ASSET_DIR="$ROOT/core/designsystem/src/main/assets/fonts"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

FONT_URL="https://cdn.jsdelivr.net/gh/google/fonts@main/ofl/googlesansflex/GoogleSansFlex%5BROND,opsz,slnt,wdth,wght%5D.ttf"
OFL_URL="https://cdn.jsdelivr.net/gh/google/fonts@main/ofl/googlesansflex/OFL.txt"
FONT_SHA256="a9ac770798857d5e8ac593ced42b22e40a7c08cec98319f92b0eccc2783a77ba"
OFL_SHA256="fc13d69f63e36d284b6e383d4d1463d8ad404f0aa065e57cf961252d51063137"

command -v python3 >/dev/null || { echo "python3 is required" >&2; exit 1; }
python3 -c "import fontTools" 2>/dev/null || {
  echo "fonttools is required: python3 -m pip install --user fonttools" >&2
  exit 1
}

mkdir -p "$DEST" "$ASSET_DIR"

echo "==> downloading Google Sans Flex variable font"
curl --fail --location --silent --show-error --retry 3 \
  --connect-timeout 20 --max-time 180 "$FONT_URL" -o "$WORK/GoogleSansFlex.ttf"
curl --fail --location --silent --show-error --retry 3 \
  --connect-timeout 20 --max-time 60 "$OFL_URL" -o "$WORK/OFL.txt"

actual_font="$(sha256sum "$WORK/GoogleSansFlex.ttf" | awk '{print $1}')"
actual_ofl="$(sha256sum "$WORK/OFL.txt" | awk '{print $1}')"
[[ "$actual_font" == "$FONT_SHA256" ]] || {
  echo "upstream Google Sans Flex changed: $actual_font" >&2
  echo "review the license/design and update FONT_SHA256 only after review" >&2
  exit 1
}
[[ "$actual_ofl" == "$OFL_SHA256" ]] || {
  echo "upstream OFL.txt changed: $actual_ofl" >&2
  exit 1
}

# Subset the variable font first (Latin + common punctuation). Instancing after
# subsetting keeps the per-weight work small.
python3 -m fontTools.subset "$WORK/GoogleSansFlex.ttf" \
  --unicodes="U+0020-007E,U+00A0-00FF,U+2013-2014,U+2018-201D,U+2026,U+2039-203A,U+20AC" \
  --layout-features='kern,liga,clig,calt,mark,mkmk' \
  --no-hinting \
  --output-file="$WORK/GoogleSansFlex-Latin.ttf"

echo "==> instancing display (opsz 48) and text (opsz 14)"
for weight in 400 500 600 700; do
  case "$weight" in
    400) name=regular ;;
    500) name=medium ;;
    600) name=semibold ;;
    700) name=bold ;;
  esac
  python3 -m fontTools.varLib.instancer "$WORK/GoogleSansFlex-Latin.ttf" \
    opsz=48 "wght=$weight" --output="$WORK/display-$name.ttf" >/dev/null
  python3 -m fontTools.varLib.instancer "$WORK/GoogleSansFlex-Latin.ttf" \
    opsz=14 "wght=$weight" --output="$WORK/text-$name.ttf" >/dev/null
  cp "$WORK/display-$name.ttf" "$DEST/google_sans_display_$name.ttf"
  cp "$WORK/text-$name.ttf" "$DEST/google_sans_text_$name.ttf"
done

cp "$WORK/OFL.txt" "$ASSET_DIR/OFL-GoogleSansFlex.txt"

echo "==> done"
du -sh "$DEST"
ls "$DEST" | sed 's/^/  /'
