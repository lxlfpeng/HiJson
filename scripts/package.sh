#!/usr/bin/env bash
set -euo pipefail

version=${1:?Specify a version, for example 2.2.1}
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
name="HiJson-$version-$platform"
args=(--name HiJson --app-version "$version" --input "$stage/input" --main-jar HiJson.jar
      --main-class hi.chyl.json.MainApp --java-options "-Xms32m" --dest "$stage/image")

case "$platform" in
  macOS-arm64|macOS-x64)
    [[ "$platform:$(uname -m)" == macOS-arm64:arm64 || "$platform:$(uname -m)" == macOS-x64:x86_64 ]]
    jpackage "${args[@]}" --type app-image --mac-package-identifier hi.chyl.json --icon scripts/icons/hijson.icns
    codesign --verify --deep --strict "$stage/image/HiJson.app"
    ln -s /Applications "$stage/image/Applications"
    hdiutil create -volname HiJson -srcfolder "$stage/image" -ov -format UDZO "$output/$name.dmg"
    hdiutil verify "$output/$name.dmg"
    ;;
  Windows-x64)
    if [[ -n "${WIX:-}" ]]; then export PATH="$(cygpath -u "$WIX")/bin:$PATH"; fi
    jpackage "${args[@]}" --type exe --win-menu --win-shortcut --win-dir-chooser \
      --win-upgrade-uuid a3575a0e-7cd4-4ab9-a62a-0053b56e9847
    mv "$stage/image/HiJson-$version.exe" "$output/$name.exe"
    ;;
  Linux-x64)
    jpackage "${args[@]}" --type app-image
    test -x "$stage/image/HiJson/bin/HiJson"
    tar -czf "$output/$name.tar.gz" -C "$stage/image" HiJson
    ;;
  *) echo "Unknown platform: $platform" >&2; exit 1 ;;
esac
