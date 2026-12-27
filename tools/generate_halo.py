"""Draws the halo texture: a pale bar with a bright edge, tinted in the game with the colour of the Virtue or Sin."""
from pathlib import Path
from PIL import Image

img = Image.new("RGBA", (16, 16), (225, 225, 225, 255))
for x in range(16):
    for y in range(16):
        v = 255 if y in (0, 1) else 232 if (x * 5 + y * 3) % 7 else 205
        img.putpixel((x, y), (v, v, v, 255))
img.save(Path(__file__).parent.parent / "src/main/resources/assets/eternia/textures/entity/halo.png")
