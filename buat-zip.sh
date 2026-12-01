#!/usr/bin/env bash
# ============================================================
#  Membuat ATLAS.zip dari isi folder ini (macOS / Linux)
#  Jalankan:  bash buat-zip.sh
# ============================================================
set -e

DIR="$(cd "$(dirname "$0")" && pwd)"
OUT="$(dirname "$DIR")/ATLAS.zip"

rm -f "$OUT"
(
  cd "$DIR"
  zip -r "$OUT" . \
    -x ".gradle/*" -x "*/build/*" -x ".idea/*" -x ".DS_Store"
)

echo ""
echo "Selesai: $OUT"
