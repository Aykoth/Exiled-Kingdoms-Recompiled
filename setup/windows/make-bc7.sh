#!/usr/bin/env bash
# Makes setup/bc7.dll on Linux with clang and lld; nothing of Microsoft is needed.
set -euo pipefail; cd "$(dirname "$0")"; t=$(mktemp -d); trap 'rm -rf "$t"' EXIT
c=(clang --target=x86_64-pc-windows-msvc -ffreestanding)
"${c[@]}" -O3 -msse4.1 -fno-math-errno -ffinite-math-only -fno-signed-zeros -Iinc -c ../bc7.c -o "$t/bc7.obj"
"${c[@]}" -O1 -fno-builtin -c bc7-runtime.c -o "$t/rt.obj"
lld-link /dll /nodefaultlib /entry:_DllMainCRTStartup /export:encode /Brepro /out:../bc7.dll "$t/bc7.obj" "$t/rt.obj"
