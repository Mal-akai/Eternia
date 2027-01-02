#!/usr/bin/env bash
# Launches Minecraft with Eternia and fails if it crashes or never reaches the expected point.
#   server: boots a dedicated server; Eternia's smoke hook summons the Rig Test creature.
#   client: makes a world with the server, opens it in a client on a virtual screen, and requires
#           the model renderer to report that it drew the creature.
#   client-1, client-2: the two halves of the client's tour, which GitHub runs at the same time.
# The game closes itself when its tests are over; the time limits only catch one that hangs.
# Usage: smoke.sh server|client|client-1|client-2 [seconds the client may take]
set -u
side=$1; limit=${2:-1080}
export SMOKE_STOP=1
half=94   # the client step (eternia.dev.SmokeClient, counted with the 5 White Room pages) where the second half begins
part() { [ "$side" = client ] || [ "$side" = "client-$1" ]; }   # does this run include that half?
mkdir -p run
echo "eula=true" > run/eula.txt   # CI-only test environment; the developer owns Minecraft.
# The launch tests all run inside one tick. On a slow machine that passes Minecraft's 60 s limit, which then stops the server.
# Three minutes still catches a real hang.
printf 'online-mode=false\nlevel-seed=eternia\nspawn-protection=0\nmax-tick-time=180000\n' > run/server.properties

show() { grep -E "Mod List|Eternia [0-9]|Done \(|Eternia smoke|FATAL|ERROR|Exception|Caused by|crash report|blocks.png-atlas|Using graphics backend|integrated|quick|Quick|ignored arguments|Setting user|Loading|Preparing|joined|logged in|Saving|Stopping|Screen" "$1" | grep -v DEBUG | grep -v "Eternia smoke" | cut -c1-220 | head -60; echo "--- Eternia test lines"; grep -E "Eternia smoke|Eternia UI step" "$1" | cut -c1-240; }
fail() { echo "SMOKE $side FAILED: $1"; grep -v "ALSA lib" "$2" | tail -80 | cut -c1-220; exit 1; }
check_crash() {
  if [ -n "$(ls run/crash-reports 2>/dev/null)" ]; then echo "CRASH REPORT:"; cat run/crash-reports/* | head -150; exit 1; fi
  if grep -q "FATAL\|ModLoadingException\|Failed to start the minecraft server\|Exception in thread \"main\"" "$1"; then fail "fatal error in log" "$1"; fi
}

timeout --signal=TERM 420 ./gradlew runServer -Psmoke --no-daemon > smoke-server.log 2>&1
echo "--- server (exit $?; 124 = still running at the deadline)"; show smoke-server.log
check_crash smoke-server.log
grep -q "Eternia smoke: daily OK" smoke-server.log || fail "daily satchel: $(grep -o "daily FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: loot OK" smoke-server.log || fail "loot tables: $(grep -o "loot FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Done (" smoke-server.log || fail "server did not finish starting" smoke-server.log
grep -q "Eternia smoke: material connections OK" smoke-server.log || fail "material connections: $(grep -o "material connections FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: hunts OK" smoke-server.log || fail "monster parts, recipes or bounties failed: $(grep -o "hunts FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: instant fun OK" smoke-server.log || fail "instant fun: $(grep -o "instant fun FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: guide OK" smoke-server.log || fail "beginner guide: $(grep -o "guide FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: discovery OK" smoke-server.log || fail "creature discovery: $(grep -o "discovery FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: nature OK" smoke-server.log || fail "native flora and regional soil" smoke-server.log
grep -q "Eternia smoke: workshop OK" smoke-server.log || fail "smithing and automation" smoke-server.log
grep -q "Eternia smoke: science OK" smoke-server.log || fail "mana physics or research: $(grep -o "Science: .*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: dragon builds OK" smoke-server.log || fail "dragon builds: $(grep -o "dragon builds FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: wild dragons and lairs OK" smoke-server.log || fail "wild dragons and lairs: $(grep -o "wild dragons and lairs FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: mythical beasts OK" smoke-server.log || fail "mythical beasts: $(grep -o "mythical beasts FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: boss ladder OK" smoke-server.log || fail "levels of the bosses: $(grep -o "boss ladder FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: deep bosses OK" smoke-server.log || fail "bosses of the caves, the Nether and the End: $(grep -o "deep bosses FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: sea bosses OK" smoke-server.log || fail "bosses of sea and ice: $(grep -o "FAILED: .*" <(grep "Eternia smoke: sea bosses" smoke-server.log) | head -1)" smoke-server.log
# One long line for every boss, the land and the sky: any of them can fail in the middle of it.
grep "Eternia smoke: bosses OK" smoke-server.log | grep -qv FAILED || fail "bosses: $(grep "Eternia smoke: bosses" smoke-server.log | grep -oE ".{0,40}FAILED.{0,300}" | head -1)" smoke-server.log
grep -q "Eternia smoke: boss spoils OK" smoke-server.log || fail "what the loot of bosses is good for: $(grep -o "boss spoils FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: dust jackals OK" smoke-server.log || fail "dust jackals: $(grep -o "dust jackals FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: characters OK" smoke-server.log || fail "characters made at the mirror: $(grep -o "characters FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: families OK" smoke-server.log || fail "marriage, children and heirs: $(grep -o "families FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: villagers OK" smoke-server.log || fail "villagers as people: $(grep -o "villagers FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: people OK" smoke-server.log || fail "people of Veyr: $(grep -o "people FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: margin OK" smoke-server.log || fail "margin" smoke-server.log
grep -q "Eternia smoke: story OK" smoke-server.log || fail "the stories: $(grep -o "story FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: ordel OK" smoke-server.log || fail "the city Ordel: $(grep -o "ordel FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: thessa OK" smoke-server.log || fail "the city Thessa: $(grep -o "thessa FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: land OK" smoke-server.log || fail "machines and rites that change the land: $(grep -o "land FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: statues OK" smoke-server.log || fail "statues of heroes: $(grep -o "statues FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: keldran OK" smoke-server.log || fail "the city Keldran: $(grep -o "keldran FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: harth OK" smoke-server.log || fail "the city Harth: $(grep -o "harth FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: serevan OK" smoke-server.log || fail "the city Serevan: $(grep -o "serevan FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: settlements OK" smoke-server.log || fail "settlements of players: $(grep -o "settlements FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: great houses OK" smoke-server.log || fail "citizens and Great Houses: $(grep -o "great houses FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: mimics OK" smoke-server.log || fail "mimics: $(grep -o "mimics FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: living souls OK" smoke-server.log || fail "living souls: $(grep -o "living souls FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: undead forms OK" smoke-server.log || fail "undead forms: $(grep -o "undead forms FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: fourth laws OK" smoke-server.log || fail "fourth native laws: $(grep -o "fourth laws FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: last laws OK" smoke-server.log || fail "last native laws: $(grep -o "last laws FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: abilities and the world OK" smoke-server.log || fail "abilities that act on the world: $(grep -o "abilities and the world FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: ability buffs OK" smoke-server.log || fail "passive buffs of abilities: $(grep -o "ability buffs FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: damage and duels OK" smoke-server.log || fail "damage and fights between players: $(grep -o "damage and duels FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: messages OK" smoke-server.log || fail "messages: $(grep -o "messages FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: ascension OK" smoke-server.log || fail "outgrowing Systemus: $(grep -o "ascension FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: dragon form OK" smoke-server.log || fail "dragon form: $(grep -o "dragon form FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: dragonkind OK" smoke-server.log || fail "dragonkind births: $(grep -o "dragonkind FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: beastkind OK" smoke-server.log || fail "beastkind births: $(grep -o "beastkind FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: humankind OK" smoke-server.log || fail "humankind births: $(grep -o "humankind FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: demonkind OK" smoke-server.log || fail "demonkind: $(grep -o "demonkind FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: bodies OK" smoke-server.log || fail "bodies of dead players: $(grep -o "bodies FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: soulbinding OK" smoke-server.log || fail "soulbinding: $(grep -o "soulbinding FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: hearts kept OK" smoke-server.log || fail "health after coming back: $(grep -o "hearts kept FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: admin tools OK" smoke-server.log || fail "admin panel: $(grep -o "admin tools FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: story tools OK" smoke-server.log || fail "characters and quests made in the admin panel: $(grep -o "story tools FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: playtest tools OK" smoke-server.log || fail "playtest menu: $(grep -o "playtest tools FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: guards and duels OK" smoke-server.log || fail "guards and duels: $(grep -o "guards and duels FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: player fights OK" smoke-server.log || fail "fights between players: $(grep -o "player fights FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: tribes OK" smoke-server.log || fail "piglin and hoglin instincts: $(grep -o "tribes FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: common folk OK" smoke-server.log || fail "villagers: $(grep -o "common folk FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: disasters reshape the land OK" smoke-server.log || fail "disasters: $(grep -o "disasters reshape the land FAILED.*" smoke-server.log | head -1)" smoke-server.log
grep "Eternia smoke: sites:" smoke-server.log | grep -qv FAILED || fail "dungeon stairs or spawners: $(grep -o "sites:.*" smoke-server.log | head -1)" smoke-server.log
grep -q "Eternia smoke: server tests finished" smoke-server.log || fail "the server tests never finished" smoke-server.log
grep -q "Eternia smoke: summoned rig_test" smoke-server.log || fail "Rig Test was not summoned" smoke-server.log
[ "$side" = server ] && { echo "SMOKE server OK"; exit 0; }

mkdir -p run/saves && rm -rf run/saves/smoke && cp -r run/world run/saves/smoke
# Skip first-launch screens that would wait for a click (accessibility onboarding, narrator, tutorials).
printf 'onboardAccessibility:false\nnarrator:0\ntutorialStep:none\nskipMultiplayerWarning:true\njoinedFirstServer:true\nsoundDevice:""\nrenderDistance:4\nsimulationDistance:5\nmaxFps:30\n' > run/options.txt
# Own virtual screen so we can take screenshots of it.
Xvfb :99 -screen 0 1280x720x24 +extension GLX +render -noreset >/dev/null 2>&1 &
export DISPLAY=:99
mkdir -p screens
( for i in $(seq -w 1 40); do sleep 20; import -display :99 -window root "screens/shot-$side-$i.png" 2>/dev/null; done ) &
shooter=$!
# UI test: the client script (eternia.dev.SmokeClient) logs "Eternia UI step NAME"; screenshot each step.
ui() {
  touch smoke-client.log
  tail -n +1 -F smoke-client.log 2>/dev/null | while read -r line; do
    case "$line" in *"Eternia UI step "*)
      name=$(echo "$line" | sed -E 's/.*Eternia UI step ([^ ]+).*/\1/'); sleep 1.5
      import -display :99 -window root "screens/ui-$name.png" 2>/dev/null; echo "UI: $line" | cut -c1-200;;
    esac
  done
}
ui > ui.log 2>&1 &
uidriver=$!
case $side in
  client-1) export JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:-} -Deternia.smoke.until=$half";;
  client-2) export JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:-} -Deternia.smoke.step=$half";;
esac
LIBGL_ALWAYS_SOFTWARE=1 timeout --signal=TERM "$limit" ./gradlew runClient -Psmoke --no-daemon > smoke-client.log 2>&1
code=$?
[ "$side" = client ] || cp smoke-client.log "smoke-$side.log"   # both halves end up on one page
kill $shooter $uidriver 2>/dev/null
echo "--- UI driver"; cat ui.log 2>/dev/null
echo "--- client run arguments"; grep -i "quickplay" build/moddev/clientRunProgramArgs.txt || echo "(no quickPlay argument found)"
echo "--- client (exit $code)"; show smoke-client.log
check_crash smoke-client.log
grep -q "\-atlas" smoke-client.log || fail "client never loaded textures (graphics did not start)" smoke-client.log
grep -q "Eternia UI step done" smoke-client.log || fail "the client never finished its tour (exit $code; 124 = out of time)" smoke-client.log
grep -q "Unable to bake .*'eternia" smoke-client.log && fail "a model of ours is broken and shows as a purple block: $(grep -o "Unable to bake .*'eternia.*" smoke-client.log | head -1)" smoke-client.log
# Tests that run when the player joins: in both halves.
grep -q "Eternia smoke: enchantment visuals OK" smoke-client.log || fail "enchantment visuals: $(grep -o "enchantment visuals FAILED.*" smoke-client.log | head -1)" smoke-client.log
grep -q "Eternia smoke: effect colours OK" smoke-client.log || fail "effect colours: $(grep -o "effect colours FAILED.*" smoke-client.log | head -1)" smoke-client.log
grep -q "Eternia smoke: enchanting table OK" smoke-client.log || fail "enchanting table: $(grep -o "enchanting table FAILED.*" smoke-client.log | head -1)" smoke-client.log
grep -q "Eternia smoke: skill weather OK" smoke-client.log || fail "skill weather: $(grep -o "skill weather FAILED.*" smoke-client.log | head -1)" smoke-client.log
grep "Eternia smoke: keys:" smoke-client.log | grep -qv FAILED || fail "dungeon keys, stairs or monsters: $(grep -o "keys:.*" smoke-client.log | head -1)" smoke-client.log
grep -q "Eternia smoke: mastery ok" smoke-client.log || fail "skill mastery test failed" smoke-client.log
grep -q "Eternia smoke: undead players OK" smoke-client.log || fail "undead players: $(grep -o "undead players FAILED.*" smoke-client.log | head -1)" smoke-client.log
grep -q "natural ground OK" smoke-client.log || fail "quakes no longer know natural ground from built blocks" smoke-client.log
grep -q "Eternia smoke: glory shop OK" smoke-client.log || fail "glory shop: $(grep -o "glory shop FAILED.*" smoke-client.log | head -1)" smoke-client.log
grep -q "gift themes OK" smoke-client.log || fail "the three abilities of a roll do not belong together" smoke-client.log
grep -q "Eternia smoke: race wheel OK" smoke-client.log || fail "race wheel: $(grep -o "race wheel FAILED.*" smoke-client.log | head -1)" smoke-client.log
grep -q "Eternia smoke: race reroll OK" smoke-client.log || fail "the paid race reroll" smoke-client.log
grep -q "Eternia smoke: backgrounds OK" smoke-client.log || fail "backgrounds: $(grep -o "backgrounds FAILED.*" smoke-client.log | head -1)" smoke-client.log
grep -q "Eternia smoke: earning points OK" smoke-client.log || fail "earning points: $(grep -o "earning points FAILED.*" smoke-client.log | head -1)" smoke-client.log
grep -q "Eternia smoke: births OK" smoke-client.log || fail "elves and halflings: $(grep -o "births FAILED.*" smoke-client.log | head -1)" smoke-client.log
grep -q "Eternia smoke: spells OK" smoke-client.log || fail "spells: $(grep -o "spells FAILED.*" smoke-client.log | head -1)" smoke-client.log
grep -q "Eternia smoke: dragon blood OK" smoke-client.log || fail "dragon hearts: $(grep -o "dragon blood FAILED.*" smoke-client.log | head -1)" smoke-client.log
grep -q "Eternia smoke: vampire OK" smoke-client.log || fail "vampire: $(grep -o "vampire FAILED.*" smoke-client.log | head -1)" smoke-client.log
grep -q "Eternia smoke: wing landings: passed" smoke-client.log || fail "wing fall and crash damage test did not pass" <(grep "Eternia smoke: wing landings" smoke-client.log)
grep -q "Eternia smoke: dragon breath OK" smoke-client.log || fail "dragon breath: $(grep -o "dragon breath FAILED.*" smoke-client.log | head -1)" smoke-client.log
grep -q "Eternia smoke: half-dragon breath drawn once: true" smoke-client.log || fail "half-dragon breath effect was not made" smoke-client.log
grep -q "Eternia smoke: drew a dragon breath" smoke-client.log || fail "dragon breath was never drawn" smoke-client.log
grep -q "Eternia smoke: wing auras: passed" smoke-client.log || fail "light and psychic wing test did not pass" <(grep "Eternia smoke: wing auras" smoke-client.log)
grep -q "Eternia smoke: drew a wing power" smoke-client.log || fail "wing powers were never drawn" smoke-client.log
grep -q "Eternia smoke: mythic: passed" smoke-client.log || fail "Mythic ability test did not pass" <(grep "Eternia smoke: mythic" smoke-client.log)
grep -q "Eternia smoke: birth roll passed" smoke-client.log || fail "birth roll test did not pass" <(grep "Eternia smoke: birth roll" smoke-client.log)
grep -q "Eternia smoke: builds: passed" smoke-client.log || fail "battery and weakness test did not pass" <(grep "Eternia smoke: builds" smoke-client.log)
grep -q "Eternia smoke: uniques: passed" smoke-client.log || fail "Unique ability test did not pass" <(grep "Eternia smoke: uniques" smoke-client.log)
grep -q "Eternia smoke: swordplay: .*OK" smoke-client.log || fail "sword moves: $(grep -o "swordplay: FAILED.*" smoke-client.log | head -1)" smoke-client.log
# The tour, first half: a new check goes with the half that has its step.
if part 1; then
  # The One must stand in front of the White Room's sky even when the sky arrived later: his dark leg, not pale sky (78), is here.
  leg=$(convert screens/ui-16-the-one-close.png -crop 16x16+575+430 +repage -colorspace Gray -format '%[fx:int(100*mean)]' info: 2>/dev/null)
  [ "${leg:-100}" -lt 50 ] || fail "The One is invisible in the White Room (brightness ${leg:-no picture})" smoke-client.log
  grep -q "Eternia smoke: drew eternia:textures/entity/rig_test" smoke-client.log || fail "model renderer never drew the Rig Test creature" smoke-client.log
  grep -q "Eternia smoke: appearance OK" smoke-client.log || fail "the Appearance menu did not save a choice" smoke-client.log
  grep -q "Eternia smoke: ascension tab OK" smoke-client.log || fail "the Soul page's Ascension tab ignores clicks" smoke-client.log
  grep -q "Eternia smoke: skill glyphs OK" smoke-client.log || fail "new skill glyph IDs or atlas missing" smoke-client.log
  grep -q "Eternia smoke: skill tabs OK" smoke-client.log || fail "the Ability, Tao and Physical tabs ignore clicks" smoke-client.log
  grep -q "Eternia smoke: soul tree cards OK" smoke-client.log || fail "soul tree: $(grep -o "soul tree cards FAILED.*" smoke-client.log | head -1)" smoke-client.log
  grep "Eternia smoke: discovery page" smoke-client.log | grep -q ", 0 missing" || fail "creature pages: $(grep -o "Eternia smoke: discovery page.*" smoke-client.log | head -1)" smoke-client.log
  grep "Eternia smoke: discovery page" smoke-client.log | grep -q "showing a secret" || fail "a creature nobody met shows its page, or its card ignores clicks" smoke-client.log
  grep -q "No portrait of" smoke-client.log && fail "a creature has no picture in the Codex: $(grep -o "No portrait of.*" smoke-client.log | head -1)" smoke-client.log
  grep -q "Eternia smoke: guide tab Help OK" smoke-client.log || fail "the beginner guide's tabs ignore clicks" smoke-client.log
  grep -q "Eternia smoke: drew eternia:textures/entity/graybox_dragon" smoke-client.log || fail "model renderer never drew the placeholder dragon" smoke-client.log
  grep -q "Eternia smoke: drew worn wings" smoke-client.log || fail "worn Dragonkind wings were never drawn" smoke-client.log
  grep -q "Eternia smoke: bounty board first notice accepted=true" smoke-client.log || fail "a bounty could not be accepted on the board screen" smoke-client.log
fi
# The tour, second half.
if part 2; then
  grep -q "Eternia smoke: enchanting by hand OK" smoke-client.log || fail "a traced pattern did not enchant the item on the screen" smoke-client.log
  grep -q "Eternia smoke: playtest menu OK" smoke-client.log || fail "the playtest menu did not open with its key" smoke-client.log
  grep -q "Eternia smoke: playtest button OK" smoke-client.log || fail "a playtest button did nothing" smoke-client.log
  grep -q "Eternia smoke: admin panel OK" smoke-client.log || fail "the admin panel did not open with its key" smoke-client.log
  grep -q "Eternia smoke: science after Study .*studying f1" smoke-client.log || fail "the Study button on the Science page: $(grep -o "science after.*" smoke-client.log | head -1)" smoke-client.log
  grep -q "Eternia smoke: hoist OK" smoke-client.log || fail "riding the hoist: $(grep -o "hoist FAILED.*" smoke-client.log | head -1)" smoke-client.log
  grep -q "Eternia smoke: airship OK" smoke-client.log || fail "flying the airship: $(grep -o "airship FAILED.*" smoke-client.log | head -1)" smoke-client.log
  grep -q "Eternia smoke: car OK" smoke-client.log || fail "driving the car: $(grep -o "car FAILED.*" smoke-client.log | head -1)" smoke-client.log
  grep -q "Eternia smoke: jet OK" smoke-client.log || fail "the Exo-Suit's jet: $(grep -o "jet FAILED.*" smoke-client.log | head -1)" smoke-client.log
  grep -q "Eternia smoke: soul record OK" smoke-client.log || fail "opening a Soul Record" smoke-client.log
  [ "$(grep -c "Eternia smoke: mana void OK" smoke-client.log)" -ge 2 ] || fail "what a Neutrino Bomb leaves: $(grep -o "mana void FAILED.*" smoke-client.log | head -1)" smoke-client.log
fi
echo "SMOKE $side OK"
