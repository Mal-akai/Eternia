#!/usr/bin/env python3
"""Food and loot icons made from openly licensed pixel art.

Source: "Unused Textures" by Malcolm Riley, https://github.com/malcolmriley/unused-textures, CC BY 4.0. The pictures used are in
tools/art_sources/unused-textures. We change them: new colours, plum edges, and light from the top left. Credit: docs/CREDITS.md.

The look was chosen by the owner on 2 Jan 2027. Run: python3 tools/open_art.py (needs Pillow). A new icon is one line in ITEMS."""
import colorsys
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
SOURCE = ROOT / 'tools/art_sources/unused-textures'
OUT = ROOT / 'src/main/resources/assets/eternia/textures/item'
PLUM, CREAM = (42, 14, 48), (255, 244, 212)

# item: (source picture, what to recolour, hue 0 to 360, saturation, brightness). 'liquid' is the red of a potion, 'all' the whole picture.
ITEMS = {
    'azurebloom_essence': ('alchemy_potion_1', 'liquid', 212, 1, 1.15), 'bitterleaf_salve': ('alchemy_potion_14', 'liquid', 82, .9, 1),
    'cloudthistle_tea': ('alchemy_potion_9', 'liquid', 200, .45, 1.45), 'dawnlotus_draught': ('alchemy_potion_22', 'liquid', 335, .75, 1.35),
    'emberbloom_infusion': ('alchemy_potion_21', 'liquid', 22, 1.05, 1.35), 'ironroot_broth': ('alchemy_potion_11', 'liquid', 28, .8, .95),
    'moonwort_tea': ('alchemy_potion_23', 'liquid', 272, .75, 1.2), 'silverfern_salve': ('alchemy_potion_5', 'liquid', 155, .4, 1.2),
    'soulclover_elixir': ('alchemy_potion_24', 'liquid', 172, .95, 1.2), 'swiftmint_tea': ('alchemy_potion_20', 'liquid', 140, .9, 1.15),
    'frostbell_tonic': ('alchemy_potion_2', 'liquid', 192, .8, 1.35), 'rainreed_draught': ('alchemy_potion_19', 'liquid', 160, 1, .9),
    'sunpetal_remedy': ('alchemy_potion_7', 'liquid', 42, 1.05, 1.4), 'vesper_draught': ('alchemy_potion_10', 'liquid', 285, 1, 1.1),
    'hunting/resin_draught': ('alchemy_potion_6', 'liquid', 352, 1.05, 1.15), 'hunting/stoneward_tonic': ('alchemy_potion_16', 'liquid', 80, .3, 1.1),
    'hunting/warden_resin': ('alchemy_potion_3', 'liquid', 112, 1, 1.1),
    'hunting/barkmaul_hide': ('mobdrop_hide_mule', None, 0, 1, 1), 'hunting/rakefox_pelt': ('mobdrop_hide_wolf', None, 0, 1, 1),
}


def light(c): return (.3 * c[0] + .59 * c[1] + .11 * c[2]) / 255
def mix(a, b, k): return [p + (q - p) * k for p, q in zip(a, b)]


def recolour(image, what, hue, saturation, brightness):
    """Turns the chosen part to another colour and keeps its light and dark."""
    if what is None: return image
    px = image.load()
    for y in range(16):
        for x in range(16):
            r, g, b, a = px[x, y]
            h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            # The liquid is everything from violet to red below the cork. The cork is brown and the glass blue, so both stay.
            if what == 'all' or (s > .2 and (h > .78 or h < .03) and y > 3):
                new = colorsys.hsv_to_rgb(hue / 360, min(1, s * saturation), min(1, v * brightness))
                px[x, y] = tuple(round(c * 255) for c in new) + (a,)
    return image


def grade(image):
    """More contrast, a little more colour, and an edge that leans to plum."""
    px, out = image.load(), image.copy()
    inside = lambda x, y: 0 <= x < 16 and 0 <= y < 16 and px[x, y][3] >= 40
    lights = sorted(light(px[x, y]) for x in range(16) for y in range(16) if px[x, y][3] > 100)
    low, high = lights[len(lights) // 20], lights[-max(1, len(lights) // 30)]
    for y in range(16):
        for x in range(16):
            if not inside(x, y): continue
            c = px[x, y]
            level = max(0, min(1, (light(c) - low) / (high - low + .01)))
            h, s, v = colorsys.rgb_to_hsv(*(k / 255 for k in c[:3]))
            r = [k * 255 for k in colorsys.hsv_to_rgb(h, min(1, s * (1.12 - .15 * level)), min(1, v * (1.02 + .28 * level) + .05))]
            edge = not all(inside(*q) for q in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)))
            r = mix(mix(r, PLUM, (1 - level) ** 2 * .16 + (.34 if edge else 0)), CREAM, max(0, level - .75) * .7)
            out.putpixel((x, y), tuple(round(k) for k in r) + (c[3],))
    return out


def shade(image):
    """Light from the top left, in hard bands that follow the silhouette. Flat pictures get the most, well shaded ones the least."""
    px, out = image.load(), image.copy()
    inside = lambda x, y: 0 <= x < 16 and 0 <= y < 16 and px[x, y][3] >= 100
    body = {(x, y) for x in range(16) for y in range(16) if inside(x, y) and all(inside(*q) for q in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)))}
    if not body: return image
    lights = [light(px[p]) for p in body]
    mean = sum(lights) / len(lights)
    spread = (sum((v - mean) ** 2 for v in lights) / len(lights)) ** .5
    amount = max(.35, min(1., 1.25 - spread * 3.6))

    def run(x, y, step):
        n = 0
        while inside(x + step, y + step): x, y, n = x + step, y + step, n + 1
        return n
    for y in range(16):
        for x in range(16):
            c = px[x, y]
            if c[3] < 40: continue
            a, b = run(x, y, -1), run(x, y, 1)
            s = (b - a) / (a + b) if a + b else 0
            band = -2 if s < -.66 else -1 if s < -.15 else 0 if s < .3 else 1 if s < .75 else 2
            r = [v * (1 + (light(c) - mean) * .9 * amount * (min(1, (1 - light(c)) * 3) if light(c) > mean else 1)) for v in c[:3]]
            edge, room = (x, y) not in body, min(1, (1 - light(c)) * 3)        # almost white already: leave it its detail
            if band > 0 and not edge: r = mix([v * (1 + .16 * band * amount * room) for v in r], CREAM, .1 * band * amount * room)
            if band < 0: r = mix([v * (1 + .17 * band * amount) for v in r], PLUM, -.13 * band * amount)
            if edge: r = mix(r, PLUM, (.5 if s < 0 else .22) * min(1, amount + .2))
            out.putpixel((x, y), tuple(round(max(0, min(255, k))) for k in r) + (c[3],))
    return out


def icon(source, what=None, hue=0, saturation=1, brightness=1):
    image = Image.open(SOURCE / f'{source}.png').convert('RGBA')
    assert image.size == (16, 16), source
    return shade(grade(recolour(image, what, hue, saturation, brightness)))


if __name__ == '__main__':
    for name, look in ITEMS.items(): icon(*look).save(OUT / f'{name}.png')
    print(len(ITEMS), 'icons')
