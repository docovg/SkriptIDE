#!/usr/bin/env sh
set -eu

PROJECT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
OUTPUT_DIR="$PROJECT_DIR/out/main"

cd "$PROJECT_DIR"

if [ "$(uname -s)" = "Darwin" ]; then
  exec "$PROJECT_DIR/scripts/run-macos.sh" "$@"
fi

rm -rf "$OUTPUT_DIR"
mkdir -p "$OUTPUT_DIR"

find src/main/java -name '*.java' -print \
  | xargs javac -encoding UTF-8 -d "$OUTPUT_DIR"
cp logo.png "$OUTPUT_DIR/logo.png"

java -cp "$OUTPUT_DIR" fr.abdelnaim.skriptide.Main "$@"
