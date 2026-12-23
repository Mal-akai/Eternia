# Universal effect rules

GOD/Noxys, 22 Dec 2026: "every effect is realistic and lore accurate". An effect never chooses its own colour or look. It takes them from its element. Code: `eternia.power.Vfx.Theme` (the signatures) and `Vfx.resolve` (which element a power really shows). Barrier surfaces: `tools/generate_barriers.py`.

When canon is silent, default to what Dungeons & Dragons does (GOD, 22 Dec), because most systems had to adapt to it.

## Colours

| Element | Colour | Status | Look and barrier |
|---|---|---|---|
| Poison | dark purple | **canon** | mist and bubbles |
| Gravity | light purple | **canon** | wells that bend the surface into rings. A pushing and pulling force. |
| Space | deep navy, starlight edges | provisional | stars over a faint nebula. **Canon:** Space is above Gravity. |
| Lightning | blue | **canon** | branching arc cage |
| Lightning (divine) | yellow | **canon** (yellow is the stronger, divine form) | same arcs. Used for Legendary rarity and above, or "divine/holy" powers. |
| Thunder | (shown as Sound) | **canon:** thunder is sound | sculk pulse rings |
| Sound | sculk teal like the Warden (or white) | **canon** | pulse rings |
| Acid | acid green | **canon** | corrosive film with drips |
| Psychic | pink | **canon** | interference rings |
| Healing | very light green | **canon** | soft rising motes |
| Physical | grey | **canon** | faint plain shell, no element |
| Light | white-gold | provisional | woven lattice of light |
| Darkness | black smoke, pale grey edges | provisional | drifting smoke and void. Never violet (violet means Poison or Gravity). |
| Fire | orange-red, yellow core | provisional | tongues licking upward |
| Air | pale silver-white | provisional | wrapping streaks |
| Earth | brown, amber | provisional | stone plates split by dark seams |
| Water | deep blue | provisional | caustic light |
| Ice | pale cyan | provisional | faceted crystal |

## Tao is an energy, not a colour

Tao is a superior energy that comes in many colours. A Tao effect is drawn in the caster's affinity (a Fire Tao user's Tao is fire, and so on). Tier chart (canon, highest first):

- Xth Energy (6th Dimensional Energy)
- Nth Energy (Absolute Light = positive, Absolute Darkness = negative)
- Abel's Commandments (Prismagika Blessings with Tao)
- Tao Energy (Primordial Light / Primordial Darkness)
- Tao (Garden)
- Tao (Sub Elements)
- Tao (Light/Darkness)
- Tao (5 elements)
- Quantum Energy (Binary)
- Divine Light / Demonic Darkness
- Creation/Destruction magic
- "Pure" Magic
- Light/Dark magic
- Elemental magic
- No magic

The energy tiers do not have their own visuals yet.

## How an effect's element is decided

1. Physical skills are grey.
2. Healing is always healing green, whatever its element label.
3. The power's own name and description refine a rough label:
   - poison, acid, psychic, gravity and space words pick those elements;
   - thunder, roar, boom and sonic are Sound.
4. The old "Nature" label becomes Earth.
5. Tao takes the caster's affinity.
6. Lightning becomes divine yellow at Legendary rarity and above.
7. Only The One's authored legendary scenes keep their hand-picked colours.
