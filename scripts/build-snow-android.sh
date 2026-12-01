#!/usr/bin/env bash
# Builds the snow physics (snow/, shared with the desktop app) for Android
# and puts libtobevpn_snow.so into app/src/main/jniLibs/<abi>/, where it is
# committed: the app build itself needs no Rust toolchain.
#   rustup target add aarch64-linux-android armv7-linux-androideabi x86_64-linux-android i686-linux-android
set -euo pipefail
cd "$(dirname "$0")/.."
NDK="${ANDROID_NDK_HOME:-$(ls -d "$HOME"/Android/Sdk/ndk/* | sort -V | tail -1)}"
BIN="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin"
API=29
build() {
  local target=$1 abi=$2 clang=$3
  local var="CARGO_TARGET_$(echo "$target" | tr 'a-z-' 'A-Z_')_LINKER"
  env "$var=$BIN/$clang" cargo build --manifest-path snow/Cargo.toml --release --target "$target"
  mkdir -p "app/src/main/jniLibs/$abi"
  cp "snow/target/$target/release/libtobevpn_snow.so" "app/src/main/jniLibs/$abi/"
}
build aarch64-linux-android arm64-v8a "aarch64-linux-android$API-clang"
build armv7-linux-androideabi armeabi-v7a "armv7a-linux-androideabi$API-clang"
build x86_64-linux-android x86_64 "x86_64-linux-android$API-clang"
build i686-linux-android x86 "i686-linux-android$API-clang"
ls -la app/src/main/jniLibs/*/libtobevpn_snow.so
