#!/usr/bin/env bash
# usage: build.sh OUT_DIR   makes OUT_DIR/Exiled-Kingdoms-Recompiled-Windows and its .zip, on Linux.
# config.sh: JDK17_DECK (Temurin 17 for Linux), JDK17_WINDOWS (the same version for Windows), ZIG (the zig program), SDL2_WINDOWS (x86_64-w64-mingw32 of SDL2-devel-mingw).
set -euo pipefail
cd "$(dirname "$0")"; . ../config.sh; D=$1/Exiled-Kingdoms-Recompiled-Windows; [ ! -e "$D" ] || { echo "exists: $D"; exit 1; }
../port/build-java.sh; ../port/build-host-native.sh desktop # also writes the sources used below
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT; mkdir -p "$D" "$T/start" "$T/port" "$T/o"; P=$PWD/../port
t=(-target x86_64-windows-gnu -O2 -s "-ffile-prefix-map=$P=port" "-ffile-prefix-map=$PS5_WORK=." "-ffile-prefix-map=$HOME=." -I"$JDK17_WINDOWS/include" -I"$JDK17_WINDOWS/include/win32")
"$ZIG" c++ "${t[@]}" -std=c++17 -Wall -shared -DSDL_MAIN_HANDLED=1 -DJEK_DESKTOP=1 -D_FILE_OFFSET_BITS=64 -I"$SDL2_WINDOWS/include/SDL2" -I"$SDL2_WINDOWS/include" -I. "$P/host-native/src/dispatch.cpp" -o "$D/jekglbridge.dll" "$SDL2_WINDOWS/lib/libSDL2.dll.a"
g=$PS5_WORK/third_party/libgdx-1.9.12/gdx/jni;f=("${t[@]}" -w -I"$P/native-image" -I"$g" -I"$g/etc1")
"$ZIG" cc -std=c11 "${f[@]}" -DNOJNI -c "$P/native-image/gdx2d.c" -o "$T/o/gdx2d.o"
n=0;for c in "$P/native-image/com.badlogic.gdx.graphics.g2d.Gdx2DPixmap.cpp" "$g"/com.badlogic.gdx.{graphics.glutils.ETC1,math.Matrix4,utils.BufferUtils}.cpp "$g/etc1/etc1_utils.cpp";do n=$((n+1));"$ZIG" c++ -std=c++17 -fno-exceptions -fno-rtti "${f[@]}" -c "$c" -o "$T/o/$n.o";done
echo 'void jek055_image_alloc_note(void){}' > "$T/note.c";"$ZIG" cc "${t[@]}" -c "$T/note.c" -o "$T/o/note.o"
"$ZIG" c++ "${t[@]}" -shared "$T"/o/*.o -o "$D/gdx64.dll"
"$ZIG" rc launcher.rc "$T/launcher.res";"$ZIG" cc "${t[@]}" -municode -Wl,--subsystem,windows launcher.c "$T/launcher.res" -o "$D/Exiled Kingdoms Recompiled.exe" -luser32
"$JDK17_DECK/bin/jlink" --module-path "$JDK17_WINDOWS/jmods" --add-modules java.base,java.desktop,java.logging,java.management,java.naming,java.sql,java.xml,jdk.unsupported,jdk.crypto.ec --strip-java-debug-attributes --no-header-files --no-man-pages --compress=2 --output "$D/java"
"$JDK17_DECK/bin/javac" --release 17 -d "$T/start" ../deck/Start.java; "$JDK17_DECK/bin/jar" --create --file "$D/start.jar" -C "$T/start" .
cp -r ../port/adapter-classes/. "$T/port"; "$JDK17_DECK/bin/javac" --release 17 -d "$T/port" ../deck/HelloLts.java; "$JDK17_DECK/bin/jar" --create --file "$D/port.jar" -C "$T/port" .
cp "$SDL2_WINDOWS/bin/SDL2.dll" "$D/"; sed 's/$/\r/' README.txt > "$D/README.txt"; cp -r ../licenses "$D/licenses"; cp ../port/art/Cinzel-OFL.txt ../LICENSE "$D/licenses/"
find "$D" -name '*.pdb' -o -name '*.lib' -delete
! find "$D" -iname 'exiledkingdoms*' -o -name '*.sav' -o -name '*.pak' | grep .
(cd "$1"; rm -f Exiled-Kingdoms-Recompiled-Windows.zip; python3 - <<'P'
import os,zipfile
r='Exiled-Kingdoms-Recompiled-Windows'
with zipfile.ZipFile(r+'.zip','w',zipfile.ZIP_DEFLATED,compresslevel=9) as z:
    for d,_,f in sorted(os.walk(r)):
        for n in sorted(f):z.write(os.path.join(d,n))
P
); du -sh "$D" "$D.zip"; sha256sum "$D.zip"
