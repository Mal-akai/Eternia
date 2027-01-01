# Creature discovery and the Codex's two halves

Requested by GOD/Noxys, 1 Jan 2027. The Codex (key J) has two tabs: **Player** is everything about yourself, **Library** everything about the world. Which section is in which half: `ORDER` in `eternia.codex.Codex`.

## Discovery

| Rule | Value |
| --- | --- |
| What counts | Looking at a creature in plain sight, or defeating it |
| How near | 16 blocks, plus 4 for each block of its size, 48 at most |
| Hidden ones | Mimics that look like a box, dust jackals in their dust and invisible creatures don't count until they show themselves |
| What a player sees of the others | A black shape, "? ? ?", and where to look for it |
| What is kept | Pages and the number beaten: through death and leaving. A new character starts over |
| Testing | Playtest menu, or `/playtest discover` and `/playtest undiscover` |

*Provisional (Claude's choices):* the distances, that one look is enough for the whole page, and the hint where to look.

## Adding a creature

- **Bosses** (`BossSpec`), **mimics** and creatures in `creatures.json` get their page, card and picture by themselves.
- **Mythical beasts** have an entry in `eternia.codex.Bestiary`.
- **Anything else** gets a line in `src/main/resources/wild_notes.txt`: `id|name|section|health|damage|home|mood|text`. Leave health empty and write `*` for damage to take the creature's own numbers.
- The launch test fails when a creature that is not in Minecraft's MISC group has no page. `DISCOVERY_ONLY=1 ./gradlew runServer -Psmoke` runs only that, in under a minute.
- Pictures (`Portrait`) are the creature's own model. Eternia's models are measured and always fit. A Minecraft creature that reaches far past its hit box needs a line in `BOXES`.
