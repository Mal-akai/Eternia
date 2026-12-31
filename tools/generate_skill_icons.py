"""Draws the skills listed in tools/skill_icons/icons.txt: bare glyphs, their plates and the list the game reads.
    python3 tools/generate_skill_icons.py            (needs numpy and Pillow)
To draw a new skill add a line to icons.txt; the things to build from are in motifs.py, the light and the colours in relief.py.
"""
import sys
from pathlib import Path
from PIL import Image
ROOT = Path(__file__).resolve().parents[1]
sys.path[:0] = [str(ROOT / 'tools/skill_icons'), str(ROOT / 'tools')]
import icon_plates
from relief import icon, N

COLS = 20
lines = [l.split(' ', 1) for l in (ROOT / 'tools/skill_icons/icons.txt').read_text().splitlines() if l.strip() and l[0] != '#']
ids = [k for k, _ in lines]
assert len(set(ids)) == len(ids), 'a skill is listed twice'
out = Image.new('RGBA', (COLS * N, -(-len(ids) // COLS) * N)); seen = {}
for i, (k, spec) in enumerate(lines):
    tile = icon(spec); other = seen.setdefault(tile.tobytes(), k)
    assert other == k, f'{k} looks exactly like {other}'
    out.paste(tile, (i % COLS * N, i // COLS * N))
out.save(ROOT / 'tools/icon_glyphs/skill_atlas.png', optimize=True)
icon_plates.build('skill_atlas')
(ROOT / 'src/main/resources/eternia/registry/skill_icons.txt').write_text('\n'.join(ids) + '\n')
print(len(ids), 'skill icons')
