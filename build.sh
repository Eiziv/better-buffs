#!/usr/bin/env bash
# Builds better-buffs.jar against the RuneLite that's installed and puts it where RuneLite loads its own plugins from.
# ./build.sh --no-install only builds.
set -euo pipefail
cd "$(dirname "$0")"
jdk=${JAVA_HOME:-$(dirname "$(dirname "$(readlink -f "$(command -v javac || ls -d /nix/store/*-openjdk-21*/bin/javac | head -1)")")")}
repo=~/.runelite/repository2
# The newest of each RuneLite jar comes first; older ones may still lie around
cp=$(ls -v -r "$repo"/*.jar | tr '\n' ':')
python3 gen-config.py
rm -rf build && mkdir -p build/classes
"$jdk/bin/javac" --release 11 -proc:none -Xlint:all,-options,-processing,-classfile,-serial -cp "$cp" -d build/classes src/main/java/betterbuffs/*.java
"$jdk/bin/jar" --create --file build/better-buffs.jar -C build/classes .
if [[ ${1:-} != --no-install ]]; then
  install -Dm644 build/better-buffs.jar ~/.runelite/sideloaded-plugins/better-buffs.jar
  echo "Installed. Restart RuneLite in developer mode to load it."
fi
