#!/usr/bin/env bash
# Compile the native part and link/sign the PS5 program: ps5-build/eboot.bin. See docs/BUILD.md for what has to be there first.
set -euo pipefail
cd "$(dirname "$0")"; set -a; . ../config.sh; set +a
S=$PWD; W=$S/ps5-build; N=$S/native-build; R=$S/ps5-prepared; G=$PS5_GRAPHICS; L=$LLVM_HOME/bin
D=$PS5_WORK/ps5-java25-homebrew/Development; SDK=$D/.tools/native-sdk/ps5-payload-sdk
JNI=$D/.tools/java17/openjdk/build/ps5-bootstrap/support/modules_include/java.base
export LLVM_CONFIG=$L/llvm-config
[ -f "$R/layout.ld" ] || python3 prepare-ps5.py "$R"
mkdir -p "$W" "$N/box2d"
MAP="-ffile-prefix-map=$PS5_WORK=. -ffile-prefix-map=$S=port" # no folder names of this PC in the program
CXX=($L/clang++ -target x86_64-sie-ps5 -fvisibility-nodllstorageclass=default -isysroot $SDK -isystem $SDK/target/include/c++/v1 -isystem $SDK/target/include -O2 -fno-stack-protector -fno-plt -femulated-tls -ffunction-sections -fdata-sections $MAP)
"${CXX[@]}" -std=c++20 -fno-exceptions -fno-rtti -Wall -Wextra -Werror -I$JNI -I$JNI/freebsd -I$G/sdl2/include/SDL2 -I$G/gl/include -I$R/include -I$ZLIB_SOURCE -c startup.cpp -o "$W/main.o"
$SDK/bin/prospero-clang++ -std=c++17 -O2 -fPIC -ffunction-sections -fdata-sections -Wall -Wextra -Werror -DSDL_MAIN_HANDLED=1 -DJEK_PS5_TARGET=1 $MAP -I$G/sdl2/include/SDL2 -I$G/gl/include -I$JNI -I$JNI/freebsd -c dispatch.cpp -o "$N/dispatch-ps5.o"
B=$PS5_WORK/third_party/libgdx-1.9.12/extensions/gdx-box2d/gdx-box2d/jni
objects=()
while IFS= read -r f; do
  o="$N/box2d/$(echo "${f#$B/}" | tr '/ ' '__').o"
  "${CXX[@]}" -std=c++17 -fno-exceptions -fno-rtti -w -I$B -I$JNI -I$JNI/freebsd -c "$f" -o "$o"; objects+=("$o")
done < <(find $B -name '*.cpp' | sort)
$L/ld.lld -r "${objects[@]}" -o "$N/box2d-ps5.o"
if $L/llvm-readelf -SW "$N/box2d-ps5.o" | grep -qE '\.(init_array|ctors)'; then echo "Box2D has constructors" >&2; exit 1; fi
python3 -I make-table.py "$R/resident/builtin-libraries.cpp" "$R/libgdx2d-ps5.o" "$N" $L/llvm-nm
"${CXX[@]}" -std=c++20 -fno-exceptions -fno-rtti -c "$N/builtin-libraries.cpp" -o "$N/builtin-libraries.o"
T=$SDK/target/lib; link=()
for f in malloc calloc realloc free posix_memalign malloc_usable_size pthread_create pthread_join; do link+=(--wrap=$f); done
for f in __cxa_thread_atexit_impl collector_func_load kernel_mprotect ps5_lts_observe_worker_stack; do link+=(--defsym=$f=0); done
link+=($R/jek058_heap.o $R/heap_size.o -L$T)
for f in jvm java zip jimage net nio verify; do link+=($R/resident/embedded-$f.o); done
link+=($R/libgdx2d-ps5.o $N/dispatch-ps5.o $N/builtin-libraries.o $N/box2d-ps5.o $R/libminizip.a $R/libz.a $R/emutls-adapter/backend.o
  $G/sdl2/lib/libSDL2.a -L$G/gl/lib $G/gl/lib/libPS5OpenGLCore33.a $R/native-libc.a $T/libpthread.a $T/libc++.a $T/libc++abi.a $T/libunwind.a)
bash $SDK/bin/prospero-lld -T $R/layout.ld --eh-frame-hdr --version-script $D/.tools/native-app/tooling/native/app-symbols.map -e _start -o $W/llvm-pie.elf $W/main.o $R/crt.o $R/cpp_runtime.o "${link[@]}" --as-needed $G/gl/lib/libSceAgc.so $G/gl/lib/libSceAgcDriver.so $T/*.so
T2=$D/build/native/host/ps5-native-tool
$T2 link --in $W/llvm-pie.elf --out $W/eboot.elf --stub-dir $T --stub $G/gl/lib/libSceAgc.so --stub $G/gl/lib/libSceAgcDriver.so --module-sdk 0x02000009 --companion-sdk 0x08050001 --file-name eboot.elf
$T2 self --sign --in $W/eboot.elf --out $W/eboot.bin --magic 0x1D3D154F
$T2 self --inspect --file $W/eboot.bin | tail -5
sha256sum $W/eboot.elf $W/eboot.bin
