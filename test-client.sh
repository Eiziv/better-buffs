#!/usr/bin/env bash
# Tries the plugin in a real RuneLite with a throwaway profile, on an invisible screen. Never signs in. Stops when the test has its answer.
set -euo pipefail
cd "$(dirname "$0")"
./build.sh --no-install
jdk=${JAVA_HOME:-$(dirname "$(dirname "$(readlink -f "$(command -v javac || ls -d /nix/store/*-openjdk-21*/bin/javac | head -1)")")")}
repo=~/.runelite/repository2
newest=$(ls -v "$repo"/client-*.jar | tail -1); v=${newest##*/client-}; v=${v%.jar}
cp=$(ls "$repo"/*.jar | grep -vE '/(client|injected-client|runelite-api)-' | tr '\n' ':')$newest:$repo/injected-client-$v.jar:$(ls "$repo"/runelite-api-"$v"*.jar | tr '\n' ':')
home=$PWD/build/client-home; rm -rf "$home" build/selftest; mkdir -p "$home/.runelite/sideloaded-plugins" build/selftest
cp -r build/classes/. build/selftest
"$jdk/bin/javac" --release 11 -proc:none -nowarn -cp "build/classes:$cp" -d build/selftest dev/betterbuffs/SelfTestPlugin.java 2>&1 | grep -v '^warning\|^Note\|^[0-9]* warning' || true
"$jdk/bin/jar" --create --file "$home/.runelite/sideloaded-plugins/better-buffs.jar" -C build/selftest .
# Other plugins to load next to it
for jar in "$@"; do cp "$jar" "$home/.runelite/sideloaded-plugins/"; done
cp -r --reflink=auto ~/.runelite/jagexcache "$home/.runelite/"
env -u JX_SESSION_ID -u JX_CHARACTER_ID -u JX_DISPLAY_NAME HOME="$home" timeout 45 gamescope --backend headless -W 1280 -H 800 -- \
  env -u WAYLAND_DISPLAY "$jdk/bin/java" -Duser.home="$home" -ea:net.runelite.client.RuneLite -Xmx768m \
  --add-opens=java.base/java.net=ALL-UNNAMED --add-opens=java.base/java.io=ALL-UNNAMED \
  -cp "$cp" net.runelite.client.RuneLite --developer-mode > build/client.log 2>&1 &
run=$!
trap 'rm -rf "$home/.runelite/jagexcache"' EXIT
# The test quits by itself; if it couldn't even load, there's nothing to wait for
while kill -0 $run 2>/dev/null; do
  grep -aqE 'instantiating plugin class betterbuffs|SELFTEST (all|[0-9]+ failed)' build/client.log && { sleep 1; kill $run 2>/dev/null || true; break; }
  sleep .3
done
wait $run 2>/dev/null || true
grep -a -A12 'SELFTEST\|betterbuffs.*Exception' build/client.log | grep -a 'SELFTEST\|xception\|at betterbuffs' || { echo "no answer, see build/client.log"; exit 1; }
grep -aq 'SELFTEST all passed' build/client.log
