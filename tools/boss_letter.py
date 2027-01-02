"""The Strongly Worded Letter, which calls a boss: its picture, name and two recipes. Original art. How it works: docs/BOSSES.md."""
import json
from boss_kit import ASSETS, DATA, Icon, write
from sculpt import ramp

ID = 'strongly_worded_letter'
PAPER = ramp('6e5c40 94805a b8a47a d8c89c ecdfbc faf4e0'); RED = ramp('44080c 74121a a8202a d43c40 ee6c66 fbaaa0')
CHAR = ramp('140c0a 2a1a14 4a2c1c 744426 a8622e d88a3c'); FIRE = ramp('8e2c0c c8500f f08a24 fbbf4a fde68a fffbe0'); INK = ramp('0c0a14 1a1626 2c2640 463e60')

def icon():
    """An angry envelope: its flap is a frown over two glowing eyes, the seal is its nose, and one corner burns."""
    a = Icon(); a.poly([(2, 9), (30, 9), (30, 28), (2, 28)], PAPER, bulge=2, contrast=3, t=-.3, grain=.5)
    a.limb([(3, 27), (11, 20)], .8, PAPER, t=-2, edge=0); a.limb([(29, 27), (21, 20)], .8, PAPER, t=-2, edge=0)
    for s in (-1, 1): a.poly([(16 + s * 3, 18.6), (16 + s * 11, 13), (16 + s * 11.6, 18), (16 + s * 7, 21)], INK, bulge=1, edge=0); a.ball(16 + s * 7.6, 17.8, 1.7, 1.7, FIRE, edge=0, t=.8)
    a.poly([(1.6, 8), (30.4, 8), (30, 11.4), (18, 20.4), (14, 20.4), (2, 11.4)], PAPER, bulge=3, contrast=4, t=.4)
    a.ball(16, 20, 4, 4, RED, contrast=4.6); a.poly([(14.4, 18.4), (17.8, 18.4), (17.4, 21.6), (14.8, 21.6)], RED, bulge=.6, t=1, edge=0)
    a.poly([(23, 8), (31, 6), (31, 15), (28.4, 12.4), (26.6, 12.6), (25.4, 9.8)], CHAR, bulge=1.4)
    a.poly([(24, 8.6), (23.4, 4.6), (26, 6), (27, .6), (29.4, 5), (31.4, 3.4), (31, 10), (28, 9.4)], FIRE, bulge=2.4, contrast=4.4, edge=0)
    return a

def main():
    icon().image().save(ASSETS / f'textures/item/boss/{ID}.png', optimize=True)
    write(ASSETS / f'items/{ID}.json', {'model': {'type': 'minecraft:model', 'model': f'eternia:item/{ID}'}}); write(ASSETS / f'models/item/{ID}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'eternia:item/boss/{ID}'}})
    lang = ASSETS / 'lang/en_us.json'; words = json.loads(lang.read_text()); words[f'item.eternia.{ID}'] = 'Strongly Worded Letter'; lang.write_text(json.dumps(words, indent=2, ensure_ascii=False) + '\n')
    part = {'neoforge:ingredient_type': 'neoforge:compound', 'children': [{'neoforge:ingredient_type': 'eternia:boss_part', 'tier': n} for n in range(1, 6)]}
    for name, price, count in ((ID, 'minecraft:diamond', 1), (ID + '_from_loot', part, 2)):   # the first needs no boss at all
        write(DATA / f'recipe/boss/{name}.json', {'type': 'minecraft:crafting_shapeless', 'ingredients': ['minecraft:paper', 'minecraft:feather', 'minecraft:ink_sac', price], 'result': {'id': f'eternia:{ID}', 'count': count}})

if __name__ == '__main__': main()
