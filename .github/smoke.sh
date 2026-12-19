#!/usr/bin/env bash
# Launches Minecraft with Eternia and fails if it crashes or never reaches the expected point.
#   server: boots a dedicated server; Eternia's smoke hook summons the Rig Test creature.
#   client: makes a world with the server, opens it in a client on a virtual screen, and requires
#           the model renderer to report that it drew the creature.
# Usage: smoke.sh server|client <seconds>
set -u
side=$1; limit=$2
mkdir -p run
echo "eula=true" > run/eula.txt   # CI-only test environment; the developer owns Minecraft.
printf 'online-mode=false\nlevel-seed=eternia\nspawn-protection=0\n' > run/server.properties

show() { grep -E "Mod List|Eternia [0-9]|Done \(|Eternia smoke|FATAL|ERROR|Exception|Caused by|crash report|blocks.png-atlas|Using graphics backend|integrated|quick|Quick|ignored arguments|Setting user|Loading|Preparing|joined|logged in|Saving|Stopping|Screen" "$1" | grep -v DEBUG | cut -c1-220 | head -60; }
fail() { echo "SMOKE $side FAILED: $1"; grep -v "ALSA lib" "$2" | tail -80 | cut -c1-220; exit 1; }
check_crash() {
  if [ -n "$(ls run/crash-reports 2>/dev/null)" ]; then echo "CRASH REPORT:"; cat run/crash-reports/* | head -150; exit 1; fi
  if grep -q "FATAL\|ModLoadingException\|Failed to start the minecraft server\|Exception in thread \"main\"" "$1"; then fail "fatal error in log" "$1"; fi
}

timeout --signal=TERM 240 ./gradlew runServer -Psmoke --no-daemon > smoke-server.log 2>&1
echo "--- server (exit $?; 124 = still running at the deadline, as intended)"; show smoke-server.log
check_crash smoke-server.log
grep -q "Done (" smoke-server.log || fail "server did not finish starting" smoke-server.log
grep -q "Eternia smoke: summoned rig_test" smoke-server.log || fail "Rig Test was not summoned" smoke-server.log
[ "$side" = server ] && { echo "SMOKE server OK"; exit 0; }

mkdir -p run/saves && rm -rf run/saves/smoke && cp -r run/world run/saves/smoke
# Skip first-launch screens that would wait for a click (accessibility onboarding, narrator, tutorials).
printf 'onboardAccessibility:false\nnarrator:0\ntutorialStep:none\nskipMultiplayerWarning:true\njoinedFirstServer:true\nsoundDevice:""\nrenderDistance:4\nsimulationDistance:5\nmaxFps:30\n' > run/options.txt
# Own virtual screen so we can take screenshots of it.
Xvfb :99 -screen 0 1280x720x24 +extension GLX +render -noreset >/dev/null 2>&1 &
export DISPLAY=:99
mkdir -p screens
( for i in $(seq -w 1 40); do sleep 20; import -display :99 -window root "screens/shot-$i.png" 2>/dev/null; done ) &
shooter=$!
# Real-input UI test: presses keys and clicks like a player would, screenshotting each step (ui-*.png).
ui() {
  for i in $(seq 1 120); do grep -q "Eternia smoke: placed creatures" smoke-client.log 2>/dev/null && break; sleep 2; done
  sleep 25
  xwininfo -root -tree | grep -E "[0-9]+x[0-9]+\+" | head -20 | sed 's/^/UI tree: /'
  # The game window: the largest window smaller than the screen.
  win=$(xwininfo -root -tree | python3 -c "
import re,sys
best=(0,'')
for l in sys.stdin:
    m=re.search(r'(0x[0-9a-f]+).*?(\\d+)x(\\d+)\\+',l)
    if m and int(m.group(2))<1280 and int(m.group(2))*int(m.group(3))>best[0]: best=(int(m.group(2))*int(m.group(3)),m.group(1))
print(best[1])")
  [ -z "$win" ] && { echo "UI: no window"; return; }
  xdotool windowactivate "$win" 2>/dev/null; xdotool windowfocus "$win" 2>/dev/null
  eval "$(xdotool getwindowgeometry --shell "$win")"
  # Minecraft's automatic GUI scale: the largest s with width/s >= 320 and height/s >= 240.
  scale=$(python3 -c "w,h=$WIDTH,$HEIGHT;s=1
while w//(s+1)>=320 and h//(s+1)>=240: s+=1
print(s)")
  gw=$(( (WIDTH + scale - 1) / scale )); gh=$(( (HEIGHT + scale - 1) / scale ))
  echo "UI: window ${WIDTH}x${HEIGHT} at $X,$Y gui scale $scale (${gw}x${gh})"
  shot() { sleep 2; import -display :99 -window root "screens/ui-$1.png" 2>/dev/null; echo "UI: shot $1"; }
  # XTEST input (like a real keyboard and mouse), not synthetic window events, which games may ignore.
  click() { xdotool mousemove $(( X + $1 * scale )) $(( Y + $2 * scale )); sleep 0.3; xdotool mousedown 1; sleep 0.15; xdotool mouseup 1; sleep 1; }
  key() { xdotool keydown "$1"; sleep 0.15; xdotool keyup "$1"; sleep 1.5; }
  shot 01-world
  # Character screen (J): click each tab. Layout from CharacterScreen: 358x230 panel centred, tabs at y 24.
  key j; shot 02-character
  cs=$(python3 -c "print(min(1,($gw-8)/358,($gh-8)/230))")
  for t in 1 2 3 0; do
    tx=$(python3 -c "print(int(($gw-358*$cs)/2+(10+$t*84+41)*$cs))"); ty=$(python3 -c "print(int(($gh-230*$cs)/2+33*$cs))")
    click "$tx" "$ty"; shot "03-character-tab$t"
  done
  key Escape
  # Skill tree (K): click Vigor II (column 0, row 1), which needs Vigor I (bought by the smoke hook).
  key k; shot 04-tree
  cw=$(( (gw - 60) / 8 )); [ $cw -lt 30 ] && cw=30; ch=$(( (gh - 100) / 4 )); [ $ch -lt 32 ] && ch=32
  vx=$(( 30 + (cw - 22) / 2 + 11 )); vy=$(( 44 + ch + (ch - 22) / 2 + 11 ))
  xdotool mousemove $(( X + vx * scale )) $(( Y + vy * scale )); shot 05-tree-hover
  click "$vx" "$vy"; shot 06-tree-bought
  key Escape
}
ui > ui.log 2>&1 &
uidriver=$!
LIBGL_ALWAYS_SOFTWARE=1 timeout --signal=TERM "$limit" ./gradlew runClient -Psmoke --no-daemon > smoke-client.log 2>&1
code=$?
kill $shooter $uidriver 2>/dev/null
echo "--- UI driver"; cat ui.log 2>/dev/null
echo "--- client run arguments"; grep -i "quickplay" build/moddev/clientRunProgramArgs.txt || echo "(no quickPlay argument found)"
echo "--- client (exit $code)"; show smoke-client.log
check_crash smoke-client.log
grep -q "\-atlas" smoke-client.log || fail "client never loaded textures (graphics did not start)" smoke-client.log
grep -q "Eternia smoke: drew eternia:textures/entity/rig_test" smoke-client.log || fail "model renderer never drew the Rig Test creature" smoke-client.log
grep -q "Eternia smoke: drew eternia:textures/entity/graybox_dragon" smoke-client.log || fail "model renderer never drew the placeholder dragon" smoke-client.log
[ "$code" -eq 124 ] || fail "client exited early" smoke-client.log
echo "SMOKE client OK"
