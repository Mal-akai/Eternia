"""Element barrier surfaces for the universal effect rules (GOD/Noxys, 22 Dec 2026).

One greyscale texture per element: brightness is glow (drawn additively and tinted with the element's colour in
game), seamless around the sphere. Each surface shows what the element is: fire licks upward, ice is faceted, stone is
plated, sound pulses in rings like sculk, gravity bends space into wells. Original procedural art, no source images.
Run: python3 tools/generate_barriers.py
"""
import numpy as np
from PIL import Image
import os

W, H = 512, 256
OUT = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/assets/eternia/textures/fx")
rng = np.random.default_rng(1222)
x = np.linspace(0, 1, W, endpoint=False)[None, :].repeat(H, 0)
y = np.linspace(0, 1, H)[:, None].repeat(W, 1)


def fbm(octaves=5, fx=3, fy=2, seed=0, warp=0.0):
    """Seamless in x (integer x frequencies), smooth in y."""
    r = np.random.default_rng(seed)
    out = np.zeros((H, W))
    amp = 1.0
    for o in range(octaves):
        kx, ky = fx * 2 ** o, fy * 2 ** o
        for _ in range(3):
            px, py, a = r.uniform(0, 2 * np.pi, 3)
            dx = int(max(1, round(kx * r.uniform(.7, 1.3))))
            out += amp * np.sin(2 * np.pi * (dx * x) + px + warp * np.sin(2 * np.pi * y * ky + a)) * np.cos(2 * np.pi * ky * y * r.uniform(.7, 1.3) + py)
        amp *= .5
    out -= out.min(); out /= out.max()
    return out


def voronoi(n, seed, stretch=1.0):
    r = np.random.default_rng(seed)
    pts = r.uniform(0, 1, (n, 2))
    d1 = np.full((H, W), 9.0); d2 = np.full((H, W), 9.0)
    for px, py in pts:
        for off in (-1, 0, 1):
            dx = x - (px + off); dy = (y - py) * stretch * H / W
            d = np.sqrt(dx * dx + dy * dy)
            d2 = np.where(d < d1, d1, np.minimum(d2, d)); d1 = np.minimum(d1, d)
    return d1, d2


def save(name, v):
    """Glow lives in the alpha channel, so dark parts of the pattern are clear and the bright parts shine in the
    element's colour. Darkness is the exception: its smoke is dark itself and stays partly opaque."""
    v = np.clip(v, 0, 1)
    if name == "darkness":
        rgb = (v * 255).astype(np.uint8); alpha = ((.45 + .55 * v) * 255).astype(np.uint8)
    else:
        rgb = np.full(v.shape, 255, np.uint8); alpha = (np.clip(v * 1.15, 0, 1) * 255).astype(np.uint8)
    Image.fromarray(np.dstack([rgb, rgb, rgb, alpha]), "RGBA").save(os.path.join(OUT, f"barrier_{name}.png"))


def lines(strength, width):
    return np.exp(-(strength / width) ** 2)


def main():
    os.makedirs(OUT, exist_ok=True)
    # Light: a woven lattice of radiant threads.
    a = np.abs(np.sin(np.pi * (x * 24 + y * 12))); b = np.abs(np.sin(np.pi * (x * 24 - y * 12)))
    save("light", .18 + .55 * lines(a, .08) + .55 * lines(b, .08) + .15 * fbm(3, 2, 1, 1))
    # Darkness: drifting smoke and void, a dim surface with thin pale edges.
    n = fbm(6, 3, 2, 2, warp=1.5)
    save("darkness", .1 + .5 * lines(n - .55, .05) + .25 * n ** 3)
    # Fire: tongues licking upward, hottest at the base.
    n = fbm(5, 6, 1, 3, warp=2.5)
    tongues = np.clip((n * 1.4 - (1 - y) * .9), 0, 1)
    save("fire", .1 + .9 * tongues ** 1.4)
    # Ice: faceted crystal with bright edges and clear faces.
    d1, d2 = voronoi(70, 4)
    edge = lines(d2 - d1, .006)
    save("ice", .2 + .7 * edge + .25 * (d1 / d1.max()))
    # Earth: heavy stone plates split by dark seams.
    d1, d2 = voronoi(34, 5)
    seam = 1 - lines(d2 - d1, .012)
    save("earth", (.35 + .35 * fbm(4, 8, 4, 6)) * seam)
    # Air: fast streaks wrapping around.
    s = np.abs(np.sin(2 * np.pi * (x * 6 + y * 3 + .15 * fbm(3, 2, 2, 7))))
    save("air", .08 + .65 * lines(s, .12) * fbm(3, 3, 1, 8))
    # Lightning: a cage of branching arcs.
    n = fbm(4, 2, 1, 9, warp=4)
    m = fbm(3, 5, 3, 21, warp=2)
    save("lightning", .05 + .95 * lines(n - .5, .008) + .3 * lines(n - .5, .03) + .5 * lines(m - .5, .006))
    # Water: moving caustic light.
    c = np.abs(np.sin(2 * np.pi * (x * 5 + .4 * fbm(3, 2, 2, 10))) + np.sin(2 * np.pi * (y * 4 + .4 * fbm(3, 2, 2, 11))))
    save("water", .25 + .6 * lines(c - 1.0, .25) + .15 * fbm(3, 3, 2, 12))
    # Sound / thunder: concentric pulse rings like sculk.
    ring = np.abs(np.sin(2 * np.pi * (y * 14 + .08 * np.sin(2 * np.pi * x * 6))))
    save("sound", .12 + .85 * lines(ring, .45) * (.6 + .4 * fbm(3, 4, 2, 13)))
    # Physical: a faint plain shell, no element.
    save("physical", .15 + .25 * lines(np.abs(np.sin(2 * np.pi * y * 3)), .3))
    # Acid: corrosive film running with drips.
    drip = np.clip(fbm(4, 20, 1, 14) * 1.6 - .7 - (1 - y) * .2, 0, 1)
    save("acid", .2 + .3 * fbm(4, 4, 2, 15) + .7 * drip)
    # Psychic: shimmering interference rings.
    p1 = np.sin(2 * np.pi * 18 * np.hypot(np.sin(np.pi * x) * .5, y - .3))
    p2 = np.sin(2 * np.pi * 18 * np.hypot(np.sin(np.pi * (x + .5)) * .5, y - .7))
    save("psychic", .15 + .5 * lines(p1 + p2, .5))
    # Poison: heavy mist with bubbles.
    d1, _ = voronoi(90, 16)
    bubbles = lines(d1 - .018, .004)
    save("poison", .15 + .55 * fbm(5, 3, 2, 17, warp=1.0) ** 2 + .5 * bubbles)
    # Space: a field of stars over a faint nebula.
    stars = (rng.random((H, W)) > .996) * rng.uniform(.5, 1, (H, W))
    stars = np.maximum(stars, np.roll(stars, 1, 1) * .6)
    save("space", .15 + .5 * fbm(5, 2, 1, 18, warp=2) ** 2 + stars)
    # Gravity: wells that bend the surface into rings.
    g = np.sin(2 * np.pi * (10 * np.hypot(np.sin(np.pi * x * 2) * .5, y - .5) + .6 * np.sin(2 * np.pi * x * 2)))
    save("gravity", .12 + .6 * lines(g, .35))
    # Healing: soft rising motes and gentle light.
    d1, _ = voronoi(60, 19, stretch=.5)
    save("healing", .3 + .25 * fbm(3, 2, 2, 20) + .5 * lines(d1, .02))


if __name__ == "__main__":
    main()
