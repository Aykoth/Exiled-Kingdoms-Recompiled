#!/usr/bin/env bash
# usage: build.sh OUT_DIR   makes OUT_DIR/Exiled-Kingdoms-Recompiled-Deck and its .tar.gz. Needs JDK17_DECK in config.sh (Temurin 17, so that it runs on SteamOS).
set -euo pipefail
cd "$(dirname "$0")"; . ../config.sh; D=$1/Exiled-Kingdoms-Recompiled-Deck; [ ! -e "$D" ] || { echo "exists: $D"; exit 1; }
../port/build-java.sh; ../port/build-host-native.sh desktop
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT; mkdir -p "$D" "$T/start" "$T/port"
"$JDK17_DECK/bin/jlink" --add-modules java.base,java.desktop,java.logging,java.management,java.naming,java.sql,java.xml,jdk.unsupported,jdk.crypto.ec --strip-debug --no-header-files --no-man-pages --compress=2 --output "$D/java"
"$JDK17_DECK/bin/javac" --release 17 -d "$T/start" Start.java; "$JDK17_DECK/bin/jar" --create --file "$D/start.jar" -C "$T/start" .
cp -r ../port/adapter-classes/. "$T/port"; "$JDK17_DECK/bin/javac" --release 17 -d "$T/port" HelloLts.java; "$JDK17_DECK/bin/jar" --create --file "$D/port.jar" -C "$T/port" .
cp ../port/host-native/desktop/libjekglbridge.so ../port/host-native/libgdx64.so exiled-kingdoms.sh README.txt ../port/art/icon0.png "$D/"; cp -r ../licenses "$D/licenses"; cp ../port/art/Cinzel-OFL.txt ../LICENSE "$D/licenses/"; chmod +x "$D/exiled-kingdoms.sh"
! find "$D" -name '*.exe' -o -name '*.sav' -o -name '*.pak' | grep .
tar -C "$1" --owner=0 --group=0 --numeric-owner -czf "$D.tar.gz" "$(basename "$D")"; du -sh "$D" "$D.tar.gz"; sha256sum "$D.tar.gz"
