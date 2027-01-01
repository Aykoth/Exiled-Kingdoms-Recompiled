#!/usr/bin/env bash
# usage: build-host-native.sh [desktop]   desktop: a real window and controller, for the Steam Deck, in host-native/desktop.
# Host copy of the native bridge, using a host-created SDL window instead of the adopted PS5 context.
set -euo pipefail
cd "$(dirname "$0")"
. ../config.sh
J=$JDK17
mkdir -p host-native/src; cp extra_gl.inc batch.inc audio.inc matrix.inc minimp3.h art-sample.inc hd.inc host-native/src/
sed 's|#include "borrowed_bridge.cpp"|#include "host_bridge.cpp"|' dispatch.cpp > host-native/src/dispatch.cpp
sed -E 's/proc<(PFN[A-Z0-9]+)>\(("gl[A-Za-z0-9]+")\)/JEK_GL(\1,\2)/g;s/^void assert_owner\(\) \{/#define JEK_GL(T,name) ([]()->T{static const T fn=proc<T>(name);return fn;}())\nvoid assert_owner() {/' host-test/bridge-host.cpp > host-native/src/host_bridge.cpp
out=host-native;flags=(-DJEK_ART_SAMPLE=1)
if [ "${1:-}" = desktop ]; then out=host-native/desktop;flags=(-DJEK_DESKTOP=1 -static-libstdc++ -static-libgcc);mkdir -p $out;fi
rm -f $out/libjekglbridge.so
c++ -std=c++17 -Wall -Wextra -Werror -O2 -fPIC -shared -DSDL_MAIN_HANDLED=1 "${flags[@]}" $(pkg-config --cflags sdl2) -I"$J/include" -I"$J/include/linux" host-native/src/dispatch.cpp -o $out/libjekglbridge.so $(pkg-config --libs sdl2)
# libGDX's picture and buffer code for Linux, from the same sources as on the PS5
if [ ! -f host-native/libgdx64.so ]; then
  g=$PS5_WORK/third_party/libgdx-1.9.12/gdx/jni;o=$(mktemp -d)
  f=(-O2 -fPIC -w -ffunction-sections -fdata-sections "-ffile-prefix-map=$PWD=port" "-ffile-prefix-map=$PS5_WORK=." -I"$J/include" -I"$J/include/linux" -Inative-image -I"$g" -I"$g/etc1")
  cc -std=c11 "${f[@]}" -DNOJNI -c native-image/gdx2d.c -o "$o/gdx2d.o"
  n=0;for c in native-image/com.badlogic.gdx.graphics.g2d.Gdx2DPixmap.cpp "$g"/com.badlogic.gdx.{graphics.glutils.ETC1,math.Matrix4,utils.BufferUtils}.cpp "$g/etc1/etc1_utils.cpp";do n=$((n+1));c++ -std=c++17 -fno-exceptions -fno-rtti "${f[@]}" -c "$c" -o "$o/$n.o";done
  echo 'void jek055_image_alloc_note(){}' | cc -xc "${f[@]}" -c - -o "$o/note.o" # only the PS5 program writes this note
  c++ -shared -static-libstdc++ -static-libgcc -Wl,--gc-sections -Wl,--no-undefined "$o"/*.o -o host-native/libgdx64.so;rm -r "$o"
fi
