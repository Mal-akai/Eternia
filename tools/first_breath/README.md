# First Breath • review notes for Claude

This patch is for Eternia 26.3, against claude/progression at 49690e8. Apply once on a fresh review branch. The three new bodies are gameplay choices in the White Room. Each still uses the normal player renderer. There is no forced player skin, full dragon rig, simulated ageing, energy death or automatic evolution here.

## Lore and proposed tuning

Eternia_Foundations.md describes human adaptability, the easier human path toward True Soul, earlier predation by dragons and demons, and inherited traits separate from final evolutions. Keep the Word hidden. A newborn can choose a gift from the current offers and any shared memory. No forced elemental affinity, second Word, inherited divinity or settlement is assumed. The dragon is young. The ability to glide briefly does not confer adult flight. No future political role or ruler is required for Demonkind. The sun and Systemus fit the existing White Room setting.

Names, vignettes, trait ranks, techniques and cooldowns below are original playtest proposals. They do not settle chronology or imply that innate body traits are a second Systemus gift.

| Body | Always-on natural rank | Active technique | First lesson scroll choices | Completion scroll |
|---|---|---|---|---|
| Humankind | Perception | Make Do grants haste and speed | Stand Together, Pearl Diver, Quarry Rhythm | Bell Ringer |
| Demonkind | Speed | Borrowed Shadow blinds and outlines creatures ahead | Foxfire Trail, Smoke Screen, Rime Trap | Switchback |
| Dragonkind | Armor | First Downbeat launches and slows descent | Catch the Wind, Thunderclap, Tuck and Roll | Kiln Walk |

Each body receives a natural rank plus the shared memory rank. Matching ranks stack. They use the existing body ledger. The active is learned independently and excluded from scroll generation and learning. A new soul earns one additional scroll by successfully casting its birth technique, first gift cast and selected lesson technique in any order. Players can craft a replacement lesson scroll. The three-bit mask persists in the journal. Old saves with no firstLesson remain outside the quest. No forced reset or silent retrofit.

## Integration

1. Review the diff and use git apply --check FirstBreath.patch, then git apply FirstBreath.patch. Check the changelist before committing with your configured no-reply address. Ship matching client and server builds. CreationChoice keeps its packet shape, but the background field carries the kind, answer index, memory and remaining rerolls. Old clients cannot seal a new character against this server. The old smoke-test helper still defaults to human.
2. Keep the arrival hooks from main. Compare Creation, WhiteRoomScreen, Progress and en_us when updating those files. Preserve the successful-cast hook after Packages.used. Do not run older art exporters over this batch.
3. The prepared files require no generator at runtime. For regeneration use Node with pngjs and @napi-rs/canvas, Python 3 and JDK 21+ for checks. Run node tools/first_breath/inspect.cjs preview.png, python3 tools/first_breath/scrolls.py and python3 tools/first_breath/check.py in that order. The inspector regenerates the assets before checking them. The preview is a software projection, not a game capture.
4. The asset-only pack goes above other packs. It previews the held shapes and a generic sealed scroll on older builds. Existing skill stacks keep their stored names and identifiers. New model selection and new recipes require the source build. No third-party texture pixels, mod code or book assets are bundled.

## In-game test gate

- Build with the project's Gradle toolchain. Run a clean dedicated server and a client with and without Dreams Menu. Test the six screens at GUI scales 1–3. Verify Back, unanswered choices, changing kind after answering, rerolling, reconnecting and sealing twice. A stale response should never grant items.
- Check all three rank totals including duplicate memory ranks. Learn a scroll with a full inventory, attempt a duplicate, and try an innate ID on a fabricated scroll. Check loot, crafting, creative tab, old saved books and the actual item_model component on this version.
- Test empty loadout slots, kill and relog between lessons, then complete the lesson more than once. Verify a single reward. Ally effects include nearby players regardless of team. Blindness is chiefly a player effect. Test reach, cast timing, fuel and movement with the active combat changes.
- Inspect both hands, frames, ground drops and GUI. Check scythe clearance and spear grip, inspect transparent edges under shaders, and profile large piles of dropped models.

The isolated checks exercise geometry, data references, Java syntax, seal parsing and reward transitions. They do not substitute for a Minecraft build or multiplayer playtest.
