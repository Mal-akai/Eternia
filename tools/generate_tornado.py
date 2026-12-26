#!/usr/bin/env python3
"""Draws the wind of the tornado and the dust devil (eternia.vfx.SkyFx): four 64x64 tiles in one 128x128 picture.

  top left      dense wind for the inner layers      top right     torn wisps for the outer layers
  bottom left   four clods of dust for the foot       bottom right  the turning cloud it hangs from,
                                                              rim first

The wind and the cloud repeat sideways, the wind upwards too. It is grey: the game colours it. Few tones and hard pixels.
"""
import math
import random
from pathlib import Path
from PIL import Image

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/eternia/textures/fx/tornado.png"
S = 64
TONES = (132, 160, 190, 222, 250)
rng = random.Random(7)


def tile(fill=(0, 0)):
    return [[list(fill) for _ in range(S)] for _ in range(S)]


def streak(t, x, y, length, thick, tone, alpha):
    """A gust: it climbs one pixel in four and is thickest in the middle."""
    for i in range(length):
        w = max(1, round(thick * math.sin(math.pi * (i + .5) / length)))
        for k in range(w):
            t[(y - i // 4 + k) % S][(x + i) % S] = [tone, alpha]


def dense():
    t = tile((TONES[1], 255))
    for tone, many, thick in ((0, 26, 4), (2, 26, 3), (3, 16, 2), (0, 10, 2), (4, 7, 1)):
        for _ in range(many):
            streak(t, rng.randrange(S), rng.randrange(S), rng.randrange(14, 40), thick, TONES[tone], 255)
    return t


def wisps():
    t = tile()
    for tone, many, thick, alpha in ((1, 15, 5, 110), (2, 14, 4, 170), (3, 12, 2, 215), (4, 7, 1, 255)):
        for _ in range(many):
            streak(t, rng.randrange(S), rng.randrange(S), rng.randrange(16, 44), thick, TONES[tone], alpha)
    return t


def noise(seed):
    """Smooth noise from 0 to 1 that repeats every tile, coarse shapes first."""
    dice = random.Random(seed)
    grids = [(n, [[dice.random() for _ in range(n)] for _ in range(n)], w) for n, w in ((4, .5), (8, .3), (16, .2))]

    def at(x, y):
        total = 0
        for n, g, w in grids:
            fx, fy = x / S * n, y / S * n
            x0, y0 = int(fx // 1), int(fy // 1)
            a, b = fx - x0, fy - y0
            a, b = a * a * (3 - 2 * a), b * b * (3 - 2 * b)
            top = g[y0 % n][x0 % n] * (1 - a) + g[y0 % n][(x0 + 1) % n] * a
            low = g[(y0 + 1) % n][x0 % n] * (1 - a) + g[(y0 + 1) % n][(x0 + 1) % n] * a
            total += w * (top * (1 - b) + low * b)
        return total
    return at


def billows(seed, start, full):
    """Rolling cloud: ragged and torn above row `start`, closed below row `full`, lit from the upper left."""
    t, at = tile(), noise(seed)
    for y in range(S):
        for x in range(S):
            need = 1 - max(0., min(1., (y - start) / (full - start)))
            body = at(x, y) - (.22 + .6 * need)
            if body < 0:
                continue
            slope = (at(x, y) - at(x - 3, y - 4)) * 4.5
            tone = max(0, min(4, int(2.4 + slope * 2.2 + (.6 if body < .05 else 0))))
            t[y][x] = [TONES[tone], 255]
    return t


def puffs():
    """Four clods of dust, each a ragged ball lit from the upper left."""
    t = tile()
    for n in range(4):
        at, ox, oy = noise(20 + n), n % 2 * 32, n // 2 * 32
        for y in range(32):
            for x in range(32):
                dx, dy = (x - 15.5) / 15.5, (y - 15.5) / 15.5
                body = 1.12 - math.hypot(dx, dy * 1.1) - 1.15 * (at(x * 2, y * 2) - .32)
                if body < 0 or x in (0, 31) or y in (0, 31):
                    continue
                slope = at(x * 2, y * 2) - at(x * 2 - 5, y * 2 - 7)
                tone = max(0, min(4, int(2.5 - dy * 1.3 - dx * .7 + slope * 5)))
                t[oy + y][ox + x] = [TONES[tone], 255]
    return t


def main():
    im = Image.new("RGBA", (S * 2, S * 2))
    for n, t in enumerate((dense(), wisps(), puffs(), billows(11, -14, 24))):
        for y in range(S):
            for x in range(S):
                tone, alpha = t[y][x]
                im.putpixel((x + n % 2 * S, y + n // 2 * S), (tone, tone, tone, alpha))
    OUT.parent.mkdir(parents=True, exist_ok=True)
    im.save(OUT)


if __name__ == "__main__":
    main()
