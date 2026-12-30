#!/usr/bin/env bash
# Builds better-buffs.jar against the RuneLite that's installed and puts it where RuneLite loads its own plugins from.
# ./build.sh --no-install only builds.
set -euo pipefail
cd "$(dirname "$0")"
jdk=${JAVA_HOME:-$(dirname "$(dirname "$(readlink -f "$(command -v javac || ls -d /nix/store/*-openjdk-21*/bin/javac | head -1)")")")}
repo=~/.runelite/repository2
# The newest of each RuneLite jar comes first; older ones may still lie around
cp=$(ls -v -r "$repo"/*.jar | tr '\n' ':')
# The API that RuneLite ships leaves out its lists of ids; the full one has them, for the compiler only
v=$(basename "$(ls -v "$repo"/client-*.jar | tail -1)" .jar); v=${v#client-}
api=${XDG_CACHE_HOME:-$HOME/.cache}/better-buffs/runelite-api-$v.jar
if [[ ! -f $api ]]; then
  mkdir -p "${api%/*}"
  curl -fsS -o "$api.part" "https://repo.runelite.net/net/runelite/runelite-api/$v/runelite-api-$v.jar"
  mv "$api.part" "$api"
fi
cp=$api:$cp
python3 gen-config.py
rm -rf build && mkdir -p build/classes
"$jdk/bin/javac" --release 11 -proc:none -Xlint:all,-options,-processing,-classfile,-serial -cp "$cp" -d build/classes src/main/java/betterbuffs/*.java
"$jdk/bin/jar" --create --file build/better-buffs.jar -C build/classes .
if [[ ${1:-} != --no-install ]]; then
  install -Dm644 build/better-buffs.jar ~/.runelite/sideloaded-plugins/better-buffs.jar
  echo "Installed. Restart RuneLite in developer mode to load it."
fi
