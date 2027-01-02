"""Sets every ability, skill and spell glyph on the dark eight-sided plate with a rim in its own colour.

The bare 16px glyphs live in tools/icon_glyphs/; the game's textures are made from them, 20px a tile:
    python3 tools/icon_plates.py
"""
import colorsys
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
GLYPHS, GUI = ROOT / 'tools/icon_glyphs', ROOT / 'src/main/resources/assets/eternia/textures/gui'
G, P, CUT = 16, 20, 4                                                     # glyph, plate, cut corner
CREST = {(234, 194, 124)}                                                 # the old gold corners of ability tiles

def mix(a, b, k): return tuple(round(x + (y - x) * k) for x, y in zip(a, b))
def edge(x, y):
    """How many pixels a point lies inside the plate, below 0 when outside."""
    q = P - 1; return min(x, y, q - x, q - y, x + y - CUT, q - x + y - CUT, x + q - y - CUT, q - x + q - y - CUT)

def hue(tile):
    """The glyph's main colour: its pixels weighed by how colourful and bright they are."""
    s = [0., 0., 0.]; w = 0.
    for r, g, b, a in tile.get_flattened_data():
        if a < 128: continue
        _, sat, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255); k = (.04 + sat) * max(0, v - .3); w += k; s = [p + c * k for p, c in zip(s, (r, g, b))]
    if not w: return 120, 130, 140
    h, sat, _ = colorsys.rgb_to_hsv(*(c / w / 255 for c in s)); return tuple(round(c * 255) for c in colorsys.hsv_to_rgb(h, min(.62, sat), .72))

def uncrest(tile):
    """Ability tiles had gold corner marks to set them apart; on the plate they would run into the rim."""
    t = tile.copy(); px = t.load()
    if all(px[c][:3] in CREST for c in ((0, 0), (15, 0), (0, 15), (15, 15))):
        for x0 in (0, 12):
            for y0 in (0, 12):
                for x in range(4):
                    for y in range(4): px[x0 + x, y0 + y] = (0, 0, 0, 0)
    return t

def plate(tile):
    tile = uncrest(tile); out = Image.new('RGBA', (P, P))
    if not tile.getbbox(): return out
    return under(out, hue(tile), tile)

def under(out, c, tile):
    px = out.load(); night = (20, 32, 42)
    for y in range(P):
        for x in range(P):
            e = edge(x, y)
            if e < 0: continue
            light = 1 - (x + y) / (2 * P - 2)                                       # lit from the top left
            if e == 0: rgb = mix(mix(c, (8, 10, 16), .42), c, .45 * light)
            elif e == 1: rgb = mix((9, 14, 20), c, .10 + .16 * (1 - light))
            else: rgb = mix(night, c, .20 * max(0, 1 - reach(x, y) / 10))
            px[x, y] = (*rgb, 255)
    out.alpha_composite(tile, ((P - G) // 2, (P - G) // 2)); return out

def reach(x, y): return ((x - 9.5) ** 2 + (y - 9.5) ** 2) ** .5

def build(name, to=None):
    src = Image.open(GLYPHS / f'{name}.png').convert('RGBA'); cols, rows = src.width // G, src.height // G; out = Image.new('RGBA', (cols * P, rows * P))
    for r in range(rows):
        for c in range(cols): out.paste(plate(src.crop((c * G, r * G, c * G + G, r * G + G))), (c * P, r * P))
    out.save(GUI / (to or f'{name}.png'), optimize=True); return cols * rows

def bare():
    """Empty plates for skills nobody has drawn yet: gold, Stamina, Mana, Tao and locked."""
    out = Image.new('RGBA', (P * 5, P))
    for i, c in enumerate(((184, 146, 84), (184, 136, 70), (104, 126, 184), (70, 165, 155), (96, 92, 92))): out.paste(under(Image.new('RGBA', (P, P)), c, Image.new('RGBA', (G, G))), (i * P, 0))
    out.save(GUI / 'bare_plates.png', optimize=True)

if __name__ == '__main__':
    n = sum(build(k) for k in ('ability_atlas', 'law_atlas', 'third_law_atlas', 'cataclysm_atlas', 'fourth_law_atlas', 'last_law_atlas', 'lordship_atlas', 'skill_atlas')); n += sum(build(f.stem, f'spell/{f.name}') for f in sorted(GLYPHS.glob('spell_*.png'))); n += sum(build(f.stem) for f in sorted(GLYPHS.glob('skill_batch_*.png'))); bare(); print(n, 'icons on plates')
