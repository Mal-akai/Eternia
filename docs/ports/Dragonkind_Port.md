# Dragonkind → Eternia 26.3 port: status and plan

Branch `claude/dragonkind-port`. Backlog: #3, P1 Dragonkind track. Crosswalk: #12.

## Where it stands (19 Dec 2026)
- **Compiles and launches.** Dragonkind V0.55's code runs inside Eternia as a module (no separate `@Mod`; started from `eternia.Eternia`; registry namespace `eternia_dragonkind` kept). The dedicated-server and client launch tests pass, and the launch test now spawns a live Dragonkind dragon.
- **No third-party art.** Models, animations, skins, sounds and gear sprites stay out (Saint's Dragons, Excalibur, Gator, ArmorsN, BetterVanilla). Stand-ins:
  - every dragon uses the original placeholder dragon model (`eternia:graybox_dragon`) through Eternia's model engine;
  - items borrow a matching vanilla look by reference (netherite gear, elytra, heart of the sea…), see `assets/eternia_dragonkind/items/`;
  - dragon armour looks like vanilla netherite (heavy) or diamond (light) when worn.
- Own data brought over: species stats (`defaults/*.json`), field guide text, English names, damage types, recipes (converted to the 26.3 format) and tags (entries marked optional).

## How Tensura was replaced (crosswalk #12 rows: EP/appraisal, magicule pool, resist skills, status effects)
New shared package `eternia.power`, for every creature, race, weapon, spell and ability, not just dragons:
| Tensura | Eternia (provisional) |
|---|---|
| magicule / aura / spiritual health | `Vitals`: Mana / Stamina / Spirit, maxima from `Stats` attributes |
| crit chance, dodge negation | `Stats.CRIT_CHANCE`, `Stats.ACCURACY` (plus `DODGE`, `CRIT_DAMAGE`) |
| damage-source element and bypass flags | `Hit` tag on any `DamageSource` (element, resist/barrier bypass, undodgeable, spiritual, order) |
| resist skills (nullification) | `Resistances` per element (resist / nullify), applied to all damage |
| spiritual hurt event | `SpiritDamageEvent` + `Power.hurtSpirit` |
| effects: fear, paralysis, black burn, fatal poison, magicule poison/regeneration, magic/physical barrier, strengthen | `Status`: native Eternia effects with the same roles |
Mana now pays for the greatsword casts (was magicule). EP appraisal → `Vitals.appraisal()` (Mana + Stamina), used only by dragon AI.

## Other 26.3 changes made
- Gear is item properties now (no `ArmorItem`/`SwordItem`/`Tiers`/`ElytraItem`): `Kit.armor`, `Kit.melee`; wings are a glider in the chest slot.
- Items and blocks register with their IDs (`DeferredRegister.Items`, `setId`).
- Saving uses 26.3 value streams; the old NBT layout is kept inside one `Dragonkind` tag.
- Vanilla-style knockback helper (`Kit.knock`), server-side damage helper (`Kit.hurt`).

## Set aside for now (code kept in history, nothing deleted silently)
1. ~~Wing drawing on players and trail ribbons~~ **Done** (24 Dec 2026): `WingLayer` draws the `WingRig` mesh as a player render layer with `textures/entity/dragon_gear/{affinity}_rig.png`, and `WingEffects` draws the trails. `WingTail` adds each set's tail (`{affinity}_tail.png`). Players and mannequins get the full wings; armour stands and mobs keep the vanilla glider shape. Wing power effects, ground cracks and Ascension visuals are drawn by `ImpactView` since 25 Dec 2026 (`AuraFX` for light and psychic); their sounds are vanilla ones, listed in `assets/eternia_dragonkind/sounds.json`.
2. ~~Dragon breath beam visual~~ Done 25 Dec 2026, redrawn from scratch: `BreathView` and `eternia.vfx.BreathDraw`.
3. **Egg tint colours** and the **dragon shield blocking pose**: now item-model data in 26.3.
4. **Back slot for wings** (was Curios): wings go in the chest slot until native accessory slots exist.
5. ~~Four flight mixins~~ No longer needed: `FlightBank` is done through NeoForge's render state event in `WingLayer`; the three glide hooks only served the back slot (item 4).
6. **Axe stripping and sickle tilling** (were behaviours of the removed tool classes).
7. AI reading of players' healer/shield skills waits for the shared ability engine.

## Next
1. Light and Darkness dragons first (Noxys, 19 Dec): breath, tail and Soul Devouring on the shared `Extraction` policy.
2. Strike timing through `eternia.model.Strike`.
3. The set-aside visuals above, with original art.
