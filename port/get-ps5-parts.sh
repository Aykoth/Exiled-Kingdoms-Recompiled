#!/usr/bin/env bash
# Fetch and build everything build-ps5.sh needs except the graphics SDK (PS5_GRAPHICS): about 2 GB of downloads.
# usage: get-ps5-parts.sh NEW_FOLDER   then set PS5_WORK=NEW_FOLDER and ZLIB_SOURCE=NEW_FOLDER/third_party/zlib-1.3.2 in config.sh
# Needs: git, curl, unzip, python 3.12 or later, autoconf, GNU make also reachable as "gmake", clang++, zlib headers, LLVM 21, a Java 17 JDK.
set -euo pipefail
cd "$(dirname "$0")"; HERE=$PWD; . ../config.sh
W=$(realpath -m "$1"); mkdir -p "$W/third_party"; cd "$W"
D=$W/ps5-java25-homebrew/Development; export LLVM_HOME LLVM_CONFIG=$LLVM_HOME/bin/llvm-config PATH="$LLVM_HOME/bin:$PATH"
get() { [ -f "$2" ] || { curl -fsSL --retry 3 -o "$2.part" "$1"; mv "$2.part" "$2"; }; echo "$3  $2" | sha256sum -c --quiet; }
# Java for the console: the port, with this project's changes
if [ ! -d ps5-java25-homebrew ]; then
  git clone -q https://github.com/mateo-cogeanu/ps5-java25-homebrew.git ps5-java25-homebrew.part
  git -C ps5-java25-homebrew.part checkout -q --detach bc5c1e2
  git -C ps5-java25-homebrew.part apply "$HERE/../patches/ps5-java25-homebrew.patch"
  mv ps5-java25-homebrew.part ps5-java25-homebrew
fi
mkdir -p "$D/.tools" "$D/build/native/host"
# PS5 payload SDK, and the program that turns a linked file into a PS5 program
if [ ! -d "$D/.tools/native-sdk/ps5-payload-sdk" ]; then
  get https://github.com/ps5-payload-dev/sdk/releases/download/v0.42/ps5-payload-sdk.zip "$D/.tools/native-sdk.zip" 8cfbc7cd5811e719eb4f0c47eea668d3dc7b40bc8ab11c4a5031d40c23ec02da
  unzip -q "$D/.tools/native-sdk.zip" -d "$D/.tools/native-sdk"; chmod 755 "$D"/.tools/native-sdk/ps5-payload-sdk/bin/*
fi
if [ ! -d "$D/.tools/native-app" ]; then
  git clone -q https://github.com/BlackBearRevived/ps5-native-app-boilerplate.git "$D/.tools/native-app.part"
  git -C "$D/.tools/native-app.part" checkout -q --detach 1b8dc0181f8cbfefdea43985cdc84967f5500ee1; mv "$D/.tools/native-app.part" "$D/.tools/native-app"
fi
N=$D/.tools/native-app/tooling/native; B=$D/build/native; CC=(clang++ -std=c++20 -O2 -Wall -Wextra -Werror)
[ -x $B/host/ps5-native-tool ] || "${CC[@]}" $N/{native_app_builder,self_container,elf_object,sce_module_writer}.cpp -lz -o $B/host/ps5-native-tool
[ -x $B/host/libc-builder ] || "${CC[@]}" $N/libc_builder.cpp -o $B/host/libc-builder
$B/host/libc-builder $N/runtime/api-surface.txt $N/runtime/imports.txt $B/libc.raw.elf
$B/host/ps5-native-tool self --sign --in $B/libc.raw.elf --out $B/libc.prx
echo "e6ff45d16adf687855cc3b33b0c8a4132b6504360b221e0a34c7e99fb3ba0036  $B/libc.prx" | sha256sum -c --quiet
# libGDX's native sources and zlib
[ -d third_party/libgdx-1.9.12 ] || { git clone -q --depth 1 --branch gdx-parent-1.9.12 https://github.com/libgdx/libgdx.git third_party/libgdx.part; mv third_party/libgdx.part third_party/libgdx-1.9.12; }
get https://github.com/madler/zlib/releases/download/v1.3.2/zlib-1.3.2.tar.gz third_party/zlib-1.3.2.tar.gz bb329a0a2cd0274d05519d61c667c062e06990d72e125ee2dfa8de64f0119d16
[ -d third_party/zlib-1.3.2 ] || tar -xzf third_party/zlib-1.3.2.tar.gz -C third_party
# OpenJDK 17 for the console
[ -d "$D/build/java-lts/17/boot-image" ] || (cd "$D"; python3 tools/java_lts.py --major 17 --fetch-deps --configure --build --image --boot-jdk "$JDK17" --llvm-home "$LLVM_HOME")
echo "ready. In config.sh: PS5_WORK=$W and ZLIB_SOURCE=$W/third_party/zlib-1.3.2"
