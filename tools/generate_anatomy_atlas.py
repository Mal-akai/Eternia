#!/usr/bin/env python3
"""Character screen anatomy atlas (112x144 per frame, 7 frames): frame 0 is the body, frames 1-6 are the highlight
overlays for head, torso, right arm, left arm, right leg, left leg (anatomical sides: the viewer's left is the
figure's right). Redrawn 21 Dec 2026 (Noxys: "the body looks a little off"): human proportions (a head about one
seventh of the height), rounded volumes lit from the top left, muscle groups as soft grooves, Excalibur-style warm
palette. The click regions in AnatomyArt.MUSCLES stay as they were; they are a little larger than the drawing."""
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw
from scipy import ndimage

root = Path(__file__).resolve().parents[1] / "src/main/resources/assets/eternia/textures/gui"
W, H = 112, 144
CX = 56

def blank(): return Image.new("L", (W, H), 0)

def capsule(d, a, b, ra, rb, steps=24):
    for i in range(steps + 1):
        t = i / steps
        x, y, r = a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, ra + (rb - ra) * t
        d.ellipse([x - r, y - r, x + r, y + r], fill=255)

def mirror(points): return [(W - x, y) for x, y in points]

parts = [blank() for _ in range(6)]
D = [ImageDraw.Draw(p) for p in parts]

# 0 head and neck
D[0].ellipse([CX - 9, 4, CX + 9, 26], fill=255)                       # skull
D[0].polygon([(CX - 8, 17), (CX + 8, 17), (CX + 6, 27), (CX, 30), (CX - 6, 27)], fill=255)   # jaw and chin
D[0].polygon([(CX - 5, 26), (CX + 5, 26), (CX + 6, 35), (CX - 6, 35)], fill=255)              # neck
# 1 torso: trapezius slope, broad chest, lats tapering to the waist, hips
torso = [(CX - 6, 31), (CX - 13, 33), (CX - 18, 35), (CX - 21, 39), (CX - 22, 46), (CX - 20, 58), (CX - 15, 70), (CX - 14, 77),
         (CX - 13, 86), (CX, 89), (CX + 13, 86), (CX + 14, 77), (CX + 15, 70), (CX + 20, 58), (CX + 22, 46),
         (CX + 21, 39), (CX + 18, 35), (CX + 13, 33), (CX + 6, 31)]
D[1].polygon(torso, fill=255)
# 2 right arm (viewer's left), 3 left arm
for idx, sx in ((2, -1), (3, 1)):
    def p(x, y): return (CX + sx * x, y)
    capsule(D[idx], p(21, 40), p(24, 47), 6.2, 5.8)        # deltoid
    capsule(D[idx], p(25, 45), p(28, 66), 6.4, 4.8)        # upper arm
    capsule(D[idx], p(28, 66), p(33, 90), 5.1, 3.2)        # forearm
    D[idx].ellipse([CX + sx * 34 - 3.2, 89, CX + sx * 34 + 3.2, 100], fill=255)   # hand
# 4 right leg (viewer's left), 5 left leg
for idx, sx in ((4, -1), (5, 1)):
    def p(x, y): return (CX + sx * x, y)
    capsule(D[idx], p(8, 86), p(9, 100), 8.4, 7.0)         # upper thigh
    capsule(D[idx], p(9, 100), p(10, 112), 7.0, 4.8)       # lower thigh to the knee
    capsule(D[idx], p(10, 112), p(10.5, 121), 4.8, 5.2)    # calf
    capsule(D[idx], p(10.5, 121), p(11, 135), 5.2, 2.8)    # shin to the ankle
    D[idx].polygon([p(8, 134), p(14, 134), p(16, 139), p(15, 142), p(5, 142), p(6, 138)], fill=255)   # foot

masks = [np.array(p) > 0 for p in parts]
# Torso over arms at the shoulders, head over torso: later in this list wins.
order = [4, 5, 2, 3, 1, 0]
owner = np.full((H, W), -1)
for i in order: owner[masks[i]] = i
body = owner >= 0

# Volume: rounded height per part from the distance to its edge, lit from the top left.
height = np.zeros((H, W))
for i in range(6):
    m = owner == i
    if not m.any(): continue
    dist = ndimage.distance_transform_edt(m)
    h = np.sqrt(np.clip(dist / max(1.0, dist.max() * 0.85), 0, 1))
    height[m] = h[m]
height = ndimage.gaussian_filter(height, 0.6) * body
gy, gx = np.gradient(height)
n = np.dstack([-gx * 9, -gy * 9, np.ones_like(height)])
n /= np.linalg.norm(n, axis=2, keepdims=True)
L = np.array([-0.55, -0.6, 0.58]); L /= np.linalg.norm(L)
shade = 0.15 + 0.85 * np.clip((n * L).sum(axis=2), 0, 1)

# Muscle grooves (darken) and highlights (lighten), drawn per side where useful.
groove = Image.new("L", (W, H), 0); g = ImageDraw.Draw(groove)
light = Image.new("L", (W, H), 0); l = ImageDraw.Draw(light)
def both(draw, pts, w=1):
    draw.line(pts, fill=255, width=w); draw.line(mirror(pts), fill=255, width=w)
g.line([(CX, 36), (CX, 84)], fill=255)                                     # linea alba
both(g, [(CX - 1, 47), (CX - 8, 50), (CX - 16, 48), (CX - 21, 43)])         # under the pectorals
for y in (56, 63, 70): both(g, [(CX - 1, y), (CX - 7, y + 1)])              # abdominal blocks
both(g, [(CX - 9, 55), (CX - 10, 66), (CX - 12, 78), (CX - 9, 86)])         # obliques
both(g, [(CX - 4, 82), (CX - 9, 87)])                                       # inguinal line
both(g, [(CX - 19, 39), (CX - 22, 48)])                                     # deltoid front
both(g, [(CX - 26, 50), (CX - 27, 62)])                                     # biceps / triceps
both(g, [(CX - 29, 70), (CX - 31, 82)])                                     # forearm
both(g, [(CX - 6, 92), (CX - 9, 104)])                                      # inner quad
both(g, [(CX - 12, 92), (CX - 12, 106)])                                    # outer quad
both(g, [(CX - 9, 109), (CX - 12, 111)])                                    # knee
both(g, [(CX - 10, 118), (CX - 11, 128)])                                   # shin
both(g, [(CX - 4, 17), (CX - 3, 18)])                                       # eye sockets
g.line([(CX - 2, 25), (CX + 2, 25)], fill=255)                              # mouth
both(l, [(CX - 4, 39), (CX - 13, 39), (CX - 18, 42)])                       # top of the pectorals
both(l, [(CX - 22, 38), (CX - 24, 42)])                                     # shoulder cap
both(l, [(CX - 24, 52), (CX - 25, 58)])                                     # biceps
both(l, [(CX - 7, 91), (CX - 7, 99)])                                       # quad
both(l, [(CX - 5, 8), (CX - 2, 6)])                                         # brow
G = (np.array(groove) > 0) & body
Lh = (np.array(light) > 0) & body

ramp = np.array([[0x2a, 0x1a, 0x20], [0x4a, 0x2c, 0x30], [0x6e, 0x40, 0x3c], [0x93, 0x58, 0x48],
                 [0xb2, 0x72, 0x56], [0xcc, 0x90, 0x6a], [0xe2, 0xb2, 0x86]], dtype=float)
level = np.clip(shade * 8.0 - 2.2, 0, 6)
level[G] -= 1.4
level[Lh] += 0.9
idx = np.clip(np.round(level), 1, 6).astype(int)
rgb = ramp[idx]

# Outline: dark on the silhouette; a softer line where two parts meet.
edge_out = body & ~ndimage.binary_erosion(body)
seams = np.zeros_like(body)
for i in range(6):
    m = owner == i
    seams |= m & ~ndimage.binary_erosion(m) & ~edge_out
rgb[seams] = ramp[2]
rgb[edge_out] = ramp[0]
# A thin warm rim where light catches the top-left edges, so the figure stands out on the dark panel.
up_left = body & ~np.roll(np.roll(body, 1, axis=0), 1, axis=1)
rgb[up_left & ~edge_out] = ramp[6]

img = np.zeros((H, W, 4), dtype=np.uint8)
img[..., :3] = rgb.astype(np.uint8)
img[..., 3] = np.where(body, 255, 0)
im = Image.fromarray(img, "RGBA")

atlas = Image.new("RGBA", (W * 7, H))
atlas.alpha_composite(im, (0, 0))
for i in range(6):
    m = owner == i
    ov = np.zeros((H, W, 4), dtype=np.uint8)
    ov[m] = (234, 194, 124, 34)
    rim = m & ~ndimage.binary_erosion(m)
    ov[rim] = (252, 211, 135, 235)
    atlas.alpha_composite(Image.fromarray(ov, "RGBA"), ((i + 1) * W, 0))
atlas.save(root / "anatomy_atlas.png")
print("anatomy atlas written")
