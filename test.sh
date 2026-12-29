#!/usr/bin/env bash
# Builds, checks the rules and draws build/preview.png.
set -euo pipefail
cd "$(dirname "$0")"
./build.sh --no-install
jdk=${JAVA_HOME:-$(dirname "$(dirname "$(readlink -f "$(command -v javac || ls -d /nix/store/*-openjdk-21*/bin/javac | head -1)")")")}
cp=build/classes:$(ls -v -r ~/.runelite/repository2/*.jar | tr '\n' ':')
mkdir -p build/test
"$jdk/bin/javac" -proc:none -nowarn -cp "$cp" -d build/test dev/betterbuffs/Check.java
"$jdk/bin/java" -Djava.awt.headless=true -Duser.home="$PWD/build/home" -cp "build/test:$cp" betterbuffs.Check build/preview.png
