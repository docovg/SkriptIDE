#!/usr/bin/env sh
set -eu

PROJECT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
OUTPUT_DIR="$PROJECT_DIR/out/test"

cd "$PROJECT_DIR"
rm -rf "$OUTPUT_DIR"
mkdir -p "$OUTPUT_DIR"

find src/main/java src/test/java -name '*.java' -print \
  | xargs javac -encoding UTF-8 -d "$OUTPUT_DIR"
cp logo.png "$OUTPUT_DIR/logo.png"

java -Djava.awt.headless=true -cp "$OUTPUT_DIR" fr.abdelnaim.skriptide.TestSuite
