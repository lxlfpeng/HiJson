#!/usr/bin/env bash
set -euo pipefail

version=${1:?Specify a version, for example 2.3.1}
platform=${2:?Specify macOS-arm64, macOS-x64, Windows-x64 or Linux-x64}
jpackage_version=$(jpackage --version | tr -d '\r')
if [[ ! "$jpackage_version" =~ ^21([.+-]|$) ]]; then
  echo "HiJson requires jpackage from JDK 21 (found $jpackage_version)." >&2
  exit 1
fi

output=target/packages
mkdir -p "$output"
stage=$(mktemp -d target/packaging.XXXXXXXX)
trap 'rm -rf -- "$stage"' EXIT
mkdir "$stage/input" "$stage/image"
cp target/HiJson.jar "$stage/input/"
java -Djava.awt.headless=true -cp "$stage/input/HiJson.jar" scripts/ExportIcons.java "$stage/icons" "$platform"
name="HiJson-$version-$platform"
args=(--name HiJson --vendor lxlfpeng --description "JSON Editor & Viewer" --app-version "$version" --input "$stage/input" --main-jar HiJson.jar
      --add-modules java.base,java.compiler,java.desktop,java.sql,jdk.unsupported,jdk.charsets,jdk.localedata
      --jlink-options "--strip-native-commands --strip-debug --no-man-pages --no-header-files --include-locales=en,zh"
      --main-class dev.lxlfpeng.hijson.MainApp --java-options "-Xms32m" --dest "$stage/image")

case "$platform" in
  macOS-arm64|macOS-x64)
    [[ "$platform:$(uname -m)" == macOS-arm64:arm64 || "$platform:$(uname -m)" == macOS-x64:x86_64 ]]
    jpackage "${args[@]}" --type app-image --mac-package-identifier dev.lxlfpeng.hijson --icon "$stage/icons/hijson.icns"
    codesign --verify --deep --strict "$stage/image/HiJson.app"
    ln -s /Applications "$stage/image/Applications"
    hdiutil create -volname HiJson -srcfolder "$stage/image" -ov -format UDZO "$output/$name.dmg"
    hdiutil verify "$output/$name.dmg"
    ;;
  Windows-x64)
    if [[ -n "${WIX:-}" ]]; then export PATH="$(cygpath -u "$WIX")/bin:$PATH"; fi
    jpackage "${args[@]}" --type exe --icon "$stage/icons/hijson.ico" --win-menu --win-shortcut --win-dir-chooser \
      --win-upgrade-uuid 186be43a-e8fd-46eb-b2b0-253c1bc40302
    mv "$stage/image/HiJson-$version.exe" "$output/$name.exe"
    ;;
  Linux-x64)
    jpackage "${args[@]}" --type app-image --icon "$stage/icons/hijson.png"
    test -x "$stage/image/HiJson/bin/HiJson"
    tar -czf "$output/$name.tar.gz" -C "$stage/image" HiJson
    ;;
  *) echo "Unknown platform: $platform" >&2; exit 1 ;;
esac
