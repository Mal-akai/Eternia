"""Sculpting kit for creature models: rounded bodies, plates, fur, bark, leaves, claws and their paint.

A creature is a Sculpt: bones, then shapes hung on them. Every face of every box is painted for its material and for the way
it faces, so light sits on top, shade underneath and an edge catches the light. One model pixel is one texture pixel.
Directions: +y up, the creature faces -z, +x is its left. A bone name with {s} makes a left and a right one; so does a shape
on such a bone. All art here is original. Used by tools/creature_models.py.
"""
import math
from PIL import Image

FACES = ('north', 'east', 'south', 'west', 'up', 'down')
NORMAL = {'north': (0, 0, -1), 'east': (1, 0, 0), 'south': (0, 0, 1), 'west': (-1, 0, 0), 'up': (0, 1, 0), 'down': (0, -1, 0)}

def ramp(line): return [tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,) for h in line.split()]
def lerp(a, b, t): return [a[k] + (b[k] - a[k]) * t for k in range(len(a))]
def rnd(*k):
    """0..1, the same every time for the same numbers."""
    n = 2166136261
    for v in k: n = ((n ^ (int(v) & 0xffffffff)) * 16777619) & 0xffffffff
    n ^= n >> 13; n = n * 1540483477 & 0xffffffff
    return ((n ^ n >> 15) & 0xffff) / 65536
def arc(p, start, end, n, step):
    """Points of a curve leaving p along start and bending toward end; step may shrink through a function."""
    out = [list(p)]
    for i in range(n):
        d = lerp(start, end, i / max(1, n - 1)); l = math.hypot(*d) or 1
        out.append([out[-1][k] + d[k] / l * (step(i) if callable(step) else step) for k in range(3)])
    return out

def turn(rot, v):
    """A direction turned by a cube's rotation, the way the game's model reader does it."""
    a, b, c = -math.radians(rot[0]), -math.radians(rot[1]), math.radians(rot[2]); x, y, z = -v[0], v[1], v[2]
    y, z = y * math.cos(a) - z * math.sin(a), y * math.sin(a) + z * math.cos(a)
    x, z = x * math.cos(b) + z * math.sin(b), -x * math.sin(b) + z * math.cos(b)
    x, y = x * math.cos(c) - y * math.sin(c), x * math.sin(c) + y * math.cos(c)
    return -x, y, z

class Sculpt:
    """materials: name -> (kind, ramp from dark to light)."""
    def __init__(self, materials): self.bones, self.by, self.boxes, self.materials = [], {}, [], materials

    def bone(self, name, parent=None, pivot=(0, 0, 0)):
        for s, m in ((('l', 1), ('r', -1)) if '{s}' in name else (('', 1),)):
            b = {'name': name.format(s=s), 'pivot': [pivot[0] * m, pivot[1], pivot[2]]}
            if parent: b['parent'] = parent.format(s=s)
            self.bones.append(b); self.by[b['name']] = b

    def box(self, bone, o, s, mat, rot=(0, 0, 0), piv=None, faces=FACES, both=False, **info):
        """info: t = lighter or darker, edge = how hard the rim is lit, end = 0..1 along a tapering shape."""
        piv = piv or [o[i] + s[i] / 2 for i in range(3)]
        for side, m in ((('l', 1), ('r', -1)) if both or '{s}' in bone else (('', 1),)):
            oo = o if m > 0 else (-o[0] - s[0], o[1], o[2]); r = [rot[0], rot[1] * m, rot[2] * m]
            f = faces if m > 0 else tuple({'east': 'west', 'west': 'east'}.get(x, x) for x in faces)
            c = {'origin': [round(v, 2) for v in oo], 'size': [round(v, 2) for v in s]}
            if any(r): c.update(rotation=[round(v, 2) for v in r], pivot=[round(piv[0] * m, 2), round(piv[1], 2), round(piv[2], 2)])
            self.by[bone.format(s=side)].setdefault('cubes', []).append(c); self.boxes.append((c, mat, f, info))

    def bar(self, bone, p, q, w, h, mat, extra=0, roll=0, **info):
        """A box lying from p to q, for bodies, necks, tails and horns."""
        d = [q[i] - p[i] for i in range(3)]; l = math.hypot(*d) or .01
        self.box(bone, [p[0] - w / 2, p[1] - h / 2, p[2] - l - extra], [w, h, l + 2 * extra], mat,
                 [math.degrees(math.asin(max(-1, min(1, -d[1] / l)))), math.degrees(math.atan2(-d[0], -d[2])), roll], p, **info)
    def post(self, bone, p, q, w, d, mat, extra=0, **info):
        """A box standing from p down to q, for legs and trunks: its front stays the front."""
        v = [q[i] - p[i] for i in range(3)]; l = math.hypot(*v) or .01
        self.box(bone, [p[0] - w / 2, p[1] - l - extra, p[2] - d / 2], [w, l + 2 * extra, d], mat,
                 [math.degrees(math.asin(max(-1, min(1, v[2] / l)))), 0, math.degrees(math.atan2(-v[0], -v[1]))], p, **info)
    def round(self, fn, bone, p, q, w, h, mat, extra=1.5, **info):
        """Three crossing boxes, so no corner is square."""
        fn(bone, p, q, w * .66, h, mat, extra, **info); fn(bone, p, q, w, h * .62, mat, extra - .5, **info); fn(bone, p, q, w * .86, h * .84, mat, extra - .25, **info)
    def body(self, bone, pts, mat, **info):
        """A rounded body through points (x, y, z, width, height)."""
        for a, b in zip(pts, pts[1:]): self.round(self.bar, bone, a[:3], b[:3], (a[3] + b[3]) / 2, (a[4] + b[4]) / 2, mat, **info)
    def leg(self, bone, p, q, w, d, mat, extra=1, **info): self.round(self.post, bone, p, q, w, d, mat, extra, **info)
    def horn(self, bone, pts, w0, w1, mat, flat=1, **info):
        """A tapering curve: claws, tusks, horns, thorns, twigs."""
        n = len(pts) - 1
        for i in range(n):
            w = w0 + (w1 - w0) * i / max(1, n - 1)
            self.bar(bone, pts[i], pts[i + 1], w, w * flat, mat, min(.35, w * .15), end=round((i + .5) / n, 2), **info)
    def fringe(self, bone, x, y, z0, z1, length, mat, flare=12, **info):
        """Hair, moss or roots hanging along both flanks, cut to uneven ends."""
        self.box(bone, [x - .15, y - length, z0], [.3, length, z1 - z0], mat, [0, 0, -flare], [x, y, z0], ('east', 'west'), both=True, cut=1, **info)
    def lock(self, bone, p, w, length, mat, rot=(0, 0, 0), **info):
        """One flat lock hanging from p, seen from the front and the back."""
        self.box(bone, [p[0] - w / 2, p[1] - length, p[2] - .15], [w, length, .3], mat, rot, p, ('north', 'south'), cut=1, **info)
    def leaves(self, bone, o, s, mat, rot=(0, 0, 0), t=0):
        """A clump of leaves: a dark heart inside a ragged shell."""
        self.box(bone, [o[k] + 1.2 for k in range(3)], [s[k] - 2.4 for k in range(3)], mat, rot, [o[i] + s[i] / 2 for i in range(3)], t=t - 1.7)
        self.box(bone, o, s, mat, rot, ragged=1, t=t)

    # ------------------------------------------------------------ paint
    def paint(self, w, h, mat, light, info, seed):
        kind, tones = self.materials[mat]; img = Image.new('RGBA', (w, h)); glow = Image.new('RGBA', (w, h)); top = len(tones) - 1
        edge = info.get('edge', 1 if kind in ('plate', 'bark', 'horn') else .35); end = info.get('end'); base = top / 2 + light + info.get('t', 0)
        for j in range(h):
            down = (j + .5) / h
            for i in range(w):
                side = (i + .5) / w; v = base + (.5 - down) * .9; a, b, n = (j, i, h) if h >= w else (i, j, w)        # a runs along the longer side
                if info.get('cut'):                              # uneven tips, three to five pixels wide
                    lock = i // 4; k = i % 4; tip = h * (.68 + .32 * rnd(lock, seed, 3)) - abs(k - 1.5) * 1.3
                    if j > tip: continue
                    v = base - .7 + 1.7 * j / max(1, tip) + (.35, .15, -.1, -.6)[k] + (rnd(lock, seed) - .5) * .7
                elif info.get('ragged') and (i in (0, w - 1) or j in (0, h - 1)) and rnd(i // 2, j // 2, seed, 9) < .45: continue
                elif kind == 'fur':                              # overlapping locks, each lighter toward its tip
                    lock = (i + seed) // 4; k = (i + seed) % 4; phase = (j + int(rnd(lock, 5) * 8)) % 8
                    v += (phase / 7 - .5) * 1.5 + (.25, .15, 0, -.55)[k] + (rnd(lock, (j + int(rnd(lock, 5) * 8)) // 8) - .5) * .5
                elif kind == 'bark':                             # ridges that wander along the grain, split by deep grooves
                    x = b + 1.4 * math.sin(a * .21 + seed * 1.7) + .7 * math.sin(a * .09 + seed); k = x % 5; ridge = int(x // 5)
                    v += -1.35 if k < 1 else .7 if k < 2 else .15 if k < 4 else -.35
                    if (a + int(rnd(ridge, seed) * 9)) % 9 == 0: v -= .5
                    v += (rnd(ridge, seed, 2) - .5) * .7
                elif kind == 'scale':                            # staggered scales with a lit top and a shaded gap
                    row = j // 3; k = (i + row % 2 * 2) % 4; m = j % 3
                    v += (.45 if m == 0 and k in (1, 2) else -.55 if m == 2 or k == 0 else .1) + (rnd((i + row % 2 * 2) // 4, row, seed) - .5) * .45
                elif kind == 'leaf':
                    x, y = i + (j // 3 % 2), j; v += (rnd(x // 3, y // 3, seed) - .45) * 2.1 + (.5 if y % 3 == 0 else -.35 if y % 3 == 2 else 0)
                elif kind == 'plate': v += (.5 - down) * .7 + (-.35 if j % 5 == 4 else 0) + (rnd(i // 5, j // 5, seed) - .5) * .35
                elif kind == 'web':                              # skin stretched between dark rays
                    ray = abs((i / max(1, w) * info.get('rays', 3) + .5) % 1 - .5) * w / info.get('rays', 3); v = base + 1.6 * (.6 - down) - (1.5 if ray > w / info.get('rays', 3) / 2 - .7 else 0)
                elif kind == 'eye':
                    slit = info.get('slit', 1) and w > 2 and abs(i - (w - 1) / 2) < .6; v = 0 if slit else top - (0 if j == 0 and h > 2 else 2 if j == h - 1 else 1)
                    glow.putpixel((i, j), tones[round(v)]) if not slit else None
                elif kind == 'glow':
                    v = base + 1.3 * (.5 - abs(side - .5)) + (rnd(i // 2, j // 2, seed) - .5) * .6; glow.putpixel((i, j), tones[max(0, min(top, round(v)))])
                elif kind == 'ring':                             # a sawn or broken end of wood
                    r = math.hypot(side - .5, down - .5) * max(w, h); v += .7 if int(r + rnd(seed) * 2) % 3 else -.8
                if end is not None: v += (end - .5) * 2.4 + (-.6 if kind == 'horn' and a % 4 == 3 else 0)
                if kind not in ('eye', 'glow', 'web', 'leaf') and not info.get('cut') and min(w, h) > 2:
                    v += edge * (1.1 if j == 0 else -1 if j == h - 1 else .45 if i == 0 else -.45 if i == w - 1 else 0)
                img.putpixel((i, j), tones[max(0, min(top, round(v)))])
        return img, glow

    def sheet(self):
        """Paints every different face once. Returns the texture and what shines in the dark (None if nothing does)."""
        jobs, spots = {}, {}
        for n, (c, mat, faces, info) in enumerate(self.boxes):
            sx, sy, sz = c['size']; c['uv'] = {}
            for face, (fw, fh) in zip(FACES, ((sx, sy), (sz, sy), (sx, sy), (sz, sy), (sx, sz), (sx, sz))):
                if face not in faces: continue
                w, h = max(1, math.ceil(fw - .3)), max(1, math.ceil(fh - .3)); nx, ny, nz = turn(c.get('rotation', (0, 0, 0)), NORMAL[face])
                light = round((ny * (.8 if ny > 0 else 1.2) - nz * .2) * 2) / 2
                key = (mat, w, h, light, n % 4 if w * h > 12 else 0, tuple(sorted(info.items()))); jobs[key] = info; spots.setdefault(key, []).append((c, face))
        order = sorted(jobs, key=lambda k: (-k[2], -k[1], str(k))); size = 128
        while True:                                              # the smallest square sheet that holds them all
            x = y = 0; shelf = 0; at = {}
            for key in order:
                if x + key[1] > size: x, y, shelf = 0, y + shelf, 0
                if x + key[1] > size or y + key[2] > size: break
                at[key] = (x, y); x += key[1]; shelf = max(shelf, key[2])
            if len(at) == len(order): break
            size *= 2
        atlas, shine, lit = Image.new('RGBA', (size, size)), Image.new('RGBA', (size, size)), False
        for key in order:
            mat, w, h, light, seed, _ = key; img, glow = self.paint(w, h, mat, light, jobs[key], seed); atlas.paste(img, at[key]); shine.paste(glow, at[key]); lit |= glow.getbbox() is not None
            for c, f in spots[key]: c['uv'][f] = {'uv': list(at[key]), 'uv_size': [w, h]}
        return atlas, shine if lit else None
