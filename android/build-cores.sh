#!/bin/bash
# Builds one emulator library per machine and puts them where the app expects them.
# Usage: ANDROID_NDK=/path/to/ndk ./build-cores.sh [abi] [machine...]
set -e
here=$(cd "$(dirname "$0")" && pwd)
abi=${1:-arm64-v8a}; shift || true
machines=${*:-x64sc x64 x128 xvic xpet xplus4 xcbm2 xcbm5x0 x64dtv xscpu64}
out=$here/app/src/main/jniLibs/$abi
mkdir -p "$out" "$here/.cores"
for m in $machines; do
    work=$here/.cores/$m
    # -O3 instead of the default -Ofast: VICE relies on INFINITY, which -Ofast breaks.
    "$ANDROID_NDK/ndk-build" -C "$here/../jni" -j"$(nproc)" EMUTYPE="$m" \
        APP_ABI="$abi" APP_PLATFORM=android-30 \
        APP_CFLAGS="-O3 -Wno-error=format-security" \
        NDK_OUT="$work/obj" NDK_LIBS_OUT="$work/lib" >"$here/.cores/$m.$abi.log" 2>&1 \
        || { tail -20 "$here/.cores/$m.$abi.log"; exit 1; }
    cp "$work/lib/$abi/libretro.so" "$out/libvice_$m.so"
    echo "built $m ($abi)"
done
