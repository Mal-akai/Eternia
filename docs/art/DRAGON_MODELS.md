# Dragon bodies: builds and elements

A dragon's **build** decides its size, shape and strengths. Its **element** decides its colours, skin and the features it evolved for the place it lives. Four builds times twelve elements make 48 looks. All art is original.

| Build | Shape | Good at | Share of dragons |
| --- | --- | --- | --- |
| Tank | Fat, bulky, armoured, club tail | Takes 1.6 times the damage to kill, but slow | 30% |
| Blitzer | Thin and lean | 35% faster, shorter pauses between attacks, easier to kill | 30% |
| Reaver | Normal size, fit | 30% stronger attacks | 30% |
| Powerhouse | Very big, an alpha | Tough and strong, no weakness | 10% |

The numbers are a first draft in `eternia.dragonkind.Body`. Toughness divides damage because grown dragons already sit at Minecraft's limits of 1,024 health and 30 armor.

| Element | Lives in | Adapted with |
| --- | --- | --- |
| Fire | Ground it melted | Slag plates, molten cracks |
| Ice | Glaciers | Fur, snow feet, ice shards |
| Light | Peaks above the clouds | Feathers, gilded plates, sun halo |
| Darkness | Crypts, deep dark | Bone outside its hide, torn wings |
| Air | Jet stream | Smooth skin, whiskers, streamers |
| Earth | Old forest | Bark, moss, leafy antlers |
| Lightning | Storm-struck plains | Zigzag horns, lightning rods, forked tail |
| Water | Open sea | Fins, gills, webbed feet, fluke, lure |
| Thunder | Storm clouds | Cloud mane, ram horns, drum tail |
| Acid | Caustic swamp | Pitted skin, slime sacs |
| Psychic | Crystal caves | Crystal horns, third eye, floating shards |
| Poison | Jungle | Snake scales, cobra hood, scorpion tail |

## How it works
- `Body` rolls a build for each new dragon and saves it as `DKBody`. Dragons from older worlds get one the first time they load.
- Eggs usually take after one parent. Powerhouses don't breed true.
- `DragonArt` finds the model and textures. Every body shares the skeleton and moves of `graybox_dragon`, so attacks and hit zones keep working. Custom species without art use that placeholder.
- `/dragonkind summon <species> <stage> [build]` makes one.

## Changing the art
Run `python3 tools/generate_dragon_builds.py` (needs Pillow), or name elements to redraw only those: `python3 tools/generate_dragon_builds.py water ice`. Edit `BUILDS` for bodies, `ELEMENTS` for colours and `HABITATS` for skin and features. The server launch test checks all 48 looks.
