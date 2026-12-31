#!/usr/bin/env bash
# Run only in the disposable CI checkout. Never touch the smoke world or a user save.
set -euo pipefail
mkdir -p run
test ! -e run/veyr-cast-ci
test ! -e run/veyr-cast-ci-uuids.txt
printf 'eula=true\n' > run/eula.txt
cp run/server.properties run/server.properties.smoke
trap 'mv run/server.properties.smoke run/server.properties' EXIT
printf 'online-mode=false\nlevel-name=veyr-cast-ci\nlevel-seed=veyr-cast-ci\nspawn-protection=0\nview-distance=4\nsimulation-distance=4\npause-when-empty-seconds=-1\n' > run/server.properties
for pass in fresh restart; do
  timeout --signal=TERM 900 ./gradlew runServer -PveyrCast --no-daemon > "veyr-cast-$pass.log" 2>&1 || { tail -80 "veyr-cast-$pass.log"; exit 1; }
  grep "Eternia cast $pass OK: 33 unique named citizens" "veyr-cast-$pass.log"
done
