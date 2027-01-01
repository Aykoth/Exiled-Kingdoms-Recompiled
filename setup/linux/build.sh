#!/usr/bin/env bash
# usage: build.sh PYTHON AI_FOLDER APPIMAGETOOL DECK_PACKAGE.tar.gz OUT.AppImage
# PYTHON: a venv's python with PyInstaller, PyQt6, numpy and pillow in the versions of windows/requirements.lock. With a
# python-build-standalone one the result also runs on older systems. AI_FOLDER: realesrgan-ncnn-vulkan for Linux (v0.2.5.0 of
# xinntao/Real-ESRGAN). DECK_PACKAGE: made by deck/build.sh.
set -euo pipefail
[ ! -e "$5" ] || { echo "exists: $5"; exit 1; }
S=$(cd "$(dirname "$0")/.." && pwd); O=$(realpath "$(dirname "$5")"); W=$(mktemp -d -p "$O"); trap 'rm -rf "$W"' EXIT; N=Exiled-Kingdoms-Recompiled-Setup
cp -r "$S" "$W/setup"; cp -r "$S/../port/art" "$W/art"; rm -rf "$W/setup/deck"; mkdir "$W/setup/deck"; cp "$4" "$W/setup/deck/package.tar.gz"
"$1" "$W/art/steam-art.py" "$W/setup/deck"
cc -O3 -msse4.1 -ffp-contract=off -shared -fPIC -o "$W/setup/bc7.so" "$S/bc7.c" -lm
(cd "$W"; "$1" -B -m unittest discover -s setup/tests; EK_AI=$(realpath "$2") "$1" -m PyInstaller --noconfirm --distpath "$W/dist" --workpath "$W/work" setup/windows/setup.spec) > "$5.log" 2>&1 || { tail -20 "$5.log"; exit 1; }
A=$W/dist/$N; cp "$W/art/icon0.png" "$A/$N.png"; chmod 755 "$A/_internal/ai/realesrgan-ncnn-vulkan"
rm -f "$A"/_internal/lib{stdc++,gcc_s,gomp,vulkan}.so*                   # the system's own are newer and fit its graphics driver
printf '%s\n' '[Desktop Entry]' Type=Application 'Name=Exiled Kingdoms Recompiled Setup' Exec=AppRun Icon=$N Terminal=false 'Categories=Game;' > "$A/$N.desktop"
printf '%s\n' '#!/usr/bin/env bash' "exec \"\$(dirname \"\$(readlink -f \"\$0\")\")/$N\" \"\$@\"" > "$A/AppRun"; chmod 755 "$A/AppRun"
ARCH=x86_64 "$3" --appimage-extract-and-run "$A" "$5" >> "$5.log" 2>&1 || { tail "$5.log"; exit 1; }
echo "newest system library needed:"; find "$A" -type f \( -name '*.so*' -o -perm -u+x \) -exec sh -c 'objdump -T "$1" 2>/dev/null | grep -o "GLIBC_2[.][0-9]*" | sort -uV | tail -1 | tr "\n" " "; echo "${1##*/}"' _ {} \; | grep ^GLIBC | sort -V | tail -4
ls -l "$5"; sha256sum "$5"
