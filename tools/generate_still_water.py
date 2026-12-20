#!/usr/bin/env python3
"""Original animated texture for the White Room's thin water (eternia:still_water): pale, nearly white water with slow
moving light bands. 16 frames of 16x16, stacked vertically, with a .mcmeta for the animation."""
import math, os
from PIL import Image
N, S = 16, 16
img = Image.new("RGBA", (S, S * N))
for f in range(N):
    t = f / N * 2 * math.pi
    for y in range(S):
        for x in range(S):
            w = math.sin((x + y * 0.6) * 0.55 + t) * 0.5 + math.sin((x * 0.4 - y) * 0.7 - t * 1.3) * 0.5
            light = 0.5 + 0.5 * w
            r = int(226 + 22 * light); g = int(236 + 17 * light); b = int(246 + 9 * light)
            a = int(150 + 70 * light)
            img.putpixel((x, f * S + y), (min(r, 255), min(g, 255), min(b, 255), a))
out = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "eternia", "textures", "block")
img.save(os.path.join(out, "still_water.png"))
with open(os.path.join(out, "still_water.png.mcmeta"), "w") as fh:
    fh.write('{"animation": {"frametime": 4, "interpolate": true}}\n')
print("ok")
