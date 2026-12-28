#!/bin/sh
# Runs inside the iDroid macOS guest (bind-mounted at /work/workspace).
# Usage: build-macos-guest.sh [version_name] [version_code] [release_tag]
set -eu

VERSION_NAME="${1:-}"
VERSION_CODE="${2:-}"
RELEASE_TAG="${3:-}"

sw_vers
xcodebuild -version

if [ -x /usr/libexec/java_home ] && /usr/libexec/java_home >/dev/null 2>&1; then
  JAVA_HOME="$(/usr/libexec/java_home)"
else
  echo "No system JDK in guest; downloading Temurin 25 for macOS arm64"
  curl -fL --retry 3 -o /tmp/jdk25.tar.gz \
    "https://api.adoptium.net/v3/binary/latest/25/ga/mac/aarch64/jdk/hotspot/normal/eclipse"
  mkdir -p /tmp/jdk25 /Library/Java/JavaVirtualMachines
  tar -xzf /tmp/jdk25.tar.gz -C /tmp/jdk25
  jdk_dir="$(find /tmp/jdk25 -mindepth 1 -maxdepth 1 -type d -name 'jdk-*' | head -n 1)"
  if [ -z "$jdk_dir" ]; then
    echo "Downloaded JDK directory not found" >&2
    exit 1
  fi
  rm -rf /Library/Java/JavaVirtualMachines/temurin-25.jdk
  mv "$jdk_dir" /Library/Java/JavaVirtualMachines/temurin-25.jdk
  JAVA_HOME=/Library/Java/JavaVirtualMachines/temurin-25.jdk/Contents/Home
fi
export JAVA_HOME
"$JAVA_HOME/bin/java" -version

set -- \
  -project OpenCodeGoStatus.xcodeproj \
  -scheme OpenCodeGoStatus \
  -configuration Release \
  -derivedDataPath build/DerivedData
if [ -n "$VERSION_NAME" ]; then
  set -- "$@" MARKETING_VERSION="$VERSION_NAME"
fi
if [ -n "$VERSION_CODE" ]; then
  set -- "$@" CURRENT_PROJECT_VERSION="$VERSION_CODE"
fi
set -- "$@" CODE_SIGNING_ALLOWED=NO build

xcodebuild "$@"

if [ -n "$RELEASE_TAG" ]; then
  ditto -c -k --keepParent \
    build/DerivedData/Build/Products/Release/OpenCodeGoStatus.app \
    "build/OpenCodeGoStatus-macOS-${RELEASE_TAG}.zip"
fi
