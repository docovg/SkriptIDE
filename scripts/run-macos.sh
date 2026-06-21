#!/usr/bin/env sh
set -eu

PROJECT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
OUTPUT_DIR="$PROJECT_DIR/out/main"
PACKAGE_DIR="$PROJECT_DIR/out/macos"
APP_PATH="$PACKAGE_DIR/Skript IDE.app"
JAR_PATH="$PROJECT_DIR/out/skript-ide.jar"
NATIVE_LIBRARY="$PROJECT_DIR/out/libskriptide_macos.dylib"
MACOS_ICON="$PROJECT_DIR/out/Skript IDE.icns"
JAVA_HOME=$(/usr/libexec/java_home)

cd "$PROJECT_DIR"
rm -rf "$OUTPUT_DIR"
mkdir -p "$OUTPUT_DIR" "$PROJECT_DIR/out"

find src/main/java -name '*.java' -print \
  | xargs javac -encoding UTF-8 -d "$OUTPUT_DIR"
cp logo.png "$OUTPUT_DIR/logo.png"

jar --create \
  --file "$JAR_PATH" \
  --main-class fr.abdelnaim.skriptide.Main \
  -C "$OUTPUT_DIR" .

clang \
  -dynamiclib \
  -framework Cocoa \
  -I"$JAVA_HOME/include" \
  -I"$JAVA_HOME/include/darwin" \
  native/macos/MacOsIntegration.m \
  -o "$NATIVE_LIBRARY"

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

TEMP_DIR=$(mktemp -d "${TMPDIR:-/tmp}/skript-ide.XXXXXX")
TEMP_APP="$TEMP_DIR/Skript IDE.app"
trap 'rm -rf "$TEMP_DIR"' EXIT

CURRENT_MAIN_CLASS=""
if [ -f "$APP_PATH/Contents/app/Skript IDE.cfg" ]; then
  CURRENT_MAIN_CLASS=$(sed -n 's/^app.mainclass=//p' \
    "$APP_PATH/Contents/app/Skript IDE.cfg")
fi

if [ ! -d "$APP_PATH" ] \
  || [ "$CURRENT_MAIN_CLASS" != "fr.abdelnaim.skriptide.Main" ]; then
  mkdir -p "$TEMP_DIR/input" "$TEMP_DIR/app"
  cp "$JAR_PATH" "$TEMP_DIR/input/skript-ide.jar"

  jpackage \
    --type app-image \
    --input "$TEMP_DIR/input" \
    --main-jar skript-ide.jar \
    --main-class fr.abdelnaim.skriptide.Main \
    --dest "$TEMP_DIR/app" \
    --name "Skript IDE" \
    --app-version "1.0.0" \
    --vendor "Skript IDE" \
    --mac-package-identifier "fr.abdelnaim.skriptide"

  mv "$TEMP_DIR/app/Skript IDE.app" "$TEMP_APP"
else
  ditto "$APP_PATH" "$TEMP_APP"
fi

plutil -replace CFBundleDevelopmentRegion \
  -string "fr" \
  "$TEMP_APP/Contents/Info.plist"
plutil -replace CFBundleLocalizations \
  -json '["fr"]' \
  "$TEMP_APP/Contents/Info.plist"

cp "$JAR_PATH" "$TEMP_APP/Contents/app/skript-ide.jar"
cp "$NATIVE_LIBRARY" "$TEMP_APP/Contents/app/libskriptide_macos.dylib"
cp "$MACOS_ICON" "$TEMP_APP/Contents/Resources/Skript IDE.icns"
xattr -cr "$TEMP_APP"
codesign --force --deep --sign - "$TEMP_APP" >/dev/null

rm -rf "$PACKAGE_DIR"
mkdir -p "$PACKAGE_DIR"
ditto "$TEMP_APP" "$APP_PATH"

# Passer par Launch Services est indispensable : lancer directement le
# binaire interne affiche l'icône générique "exec" dans le Dock. Sans -n,
# macOS évite aussi de créer plusieurs instances concurrentes de l'IDE.
exec open -W "$APP_PATH"
