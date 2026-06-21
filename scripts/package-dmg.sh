#!/usr/bin/env sh
set -eu

# Construit un installeur .dmg macOS autonome (JRE embarqué) à partir des
# sources. Le DMG contient « Skript IDE.app » signé en ad-hoc.

PROJECT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
OUTPUT_DIR="$PROJECT_DIR/out/main"
JAR_PATH="$PROJECT_DIR/out/skript-ide.jar"
NATIVE_LIBRARY="$PROJECT_DIR/out/libskriptide_macos.dylib"
MACOS_ICON="$PROJECT_DIR/out/Skript IDE.icns"
DIST_DIR="$PROJECT_DIR/dist"
JAVA_HOME=$(/usr/libexec/java_home)
APP_VERSION="${1:-1.0.0}"

cd "$PROJECT_DIR"

# 1. Compilation
rm -rf "$OUTPUT_DIR"
mkdir -p "$OUTPUT_DIR" "$PROJECT_DIR/out"
find src/main/java -name '*.java' -print \
  | xargs javac -encoding UTF-8 -d "$OUTPUT_DIR"
cp logo.png "$OUTPUT_DIR/logo.png"

# 2. Jar exécutable
jar --create \
  --file "$JAR_PATH" \
  --main-class fr.abdelnaim.skriptide.Main \
  -C "$OUTPUT_DIR" .

# 3. Bibliothèque native macOS (intégration Dock / menus)
clang \
  -dynamiclib \
  -framework Cocoa \
  -I"$JAVA_HOME/include" \
  -I"$JAVA_HOME/include/darwin" \
  native/macos/MacOsIntegration.m \
  -o "$NATIVE_LIBRARY"

# 4. Icône .icns
ICONSET_DIR="$PROJECT_DIR/out/SkriptIDE.iconset"
rm -rf "$ICONSET_DIR"
mkdir -p "$ICONSET_DIR"
for size in 16 32 128 256 512; do
  double_size=$((size * 2))
  sips -z "$size" "$size" logo.png \
    --out "$ICONSET_DIR/icon_${size}x${size}.png" >/dev/null
  sips -z "$double_size" "$double_size" logo.png \
    --out "$ICONSET_DIR/icon_${size}x${size}@2x.png" >/dev/null
done
iconutil -c icns "$ICONSET_DIR" -o "$MACOS_ICON"
rm -rf "$ICONSET_DIR"

# 5. Construction du DMG via jpackage
TEMP_DIR=$(mktemp -d "${TMPDIR:-/tmp}/skript-ide-dmg.XXXXXX")
trap 'rm -rf "$TEMP_DIR"' EXIT
mkdir -p "$TEMP_DIR/input"
cp "$JAR_PATH" "$TEMP_DIR/input/skript-ide.jar"
cp "$NATIVE_LIBRARY" "$TEMP_DIR/input/libskriptide_macos.dylib"

rm -rf "$DIST_DIR"
mkdir -p "$DIST_DIR"

jpackage \
  --type dmg \
  --input "$TEMP_DIR/input" \
  --main-jar skript-ide.jar \
  --main-class fr.abdelnaim.skriptide.Main \
  --dest "$DIST_DIR" \
  --name "Skript IDE" \
  --app-version "$APP_VERSION" \
  --vendor "Skript IDE" \
  --icon "$MACOS_ICON" \
  --mac-package-identifier "fr.abdelnaim.skriptide"

echo "DMG créé dans : $DIST_DIR"
ls -la "$DIST_DIR"
