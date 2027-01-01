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

# ---------------------------------------------------------------- shared colours, dark to light
IVORY = ramp('4a3420 7a5a38 a98658 d0b181 ead6ab faf0d2')
CLAW = ramp('17120f 2b221c 43372d 63523f 8a7558 b39d78')
MOSS = ramp('18240f 26391a 385225 4f6e30 6c8d3f 8fae55 b7cc79')
NOSE = ramp('0d0a0b 1b1516 2c2324 453738 665354')

# ---------------------------------------------------------------- moves
def clip(length, loop, tracks, step=.1):
    """tracks: (bone, channel) -> fn(t) giving x, y, z. {s} drives both sides, the right one mirrored."""
    out = {}; n = max(1, round(length / step))
    for (name, channel), fn in tracks.items():
        for s, m in ((('l', 1), ('r', -1)) if '{s}' in name else (('', 1),)):
            keys = {}
            for i in range(n + 1):
                t = i * length / n; x, y, z = fn(0. if loop and i == n else t)
                if m < 0 and channel != 'scale': x, y, z = (x, -y, -z) if channel == 'rotation' else (-x, y, z)
                keys[f'{round(t, 3):g}'] = [round(x, 2) + 0., round(y, 2) + 0., round(z, 2) + 0.]
            out.setdefault(name.format(s=s), {})[channel] = keys
    return {'loop': loop, 'animation_length': length, 'bones': out}
def hump(t, a, peak, b):
    """0 at a, 1 at peak, 0 at b, soft at both ends."""
    x = (t - a) / (peak - a) if t < peak else (b - t) / (b - peak); x = max(0, min(1, x)); return x * x * (3 - 2 * x)
R, P = 'rotation', 'position'
S, C = math.sin, math.cos

def beast_moves(stride=26, pace=.8, lift=34, breath=3., tail=(), sway=8, ears=0, head_low=0, extra=None, blow=1.):
    """Four legs with knees: the lower leg folds while the leg swings forward, the back rolls and the tail follows late."""
    w, u = math.tau / pace, math.tau / breath; walk, idle = {}, {}
    for leg, off in (('leg_fl', 0), ('leg_br', .08), ('leg_fr', .5), ('leg_bl', .58)):
        ph = off * math.tau
        walk[leg, R] = lambda t, ph=ph: (stride * S(w * t + ph), 0, 0)
        walk[leg + '_low', R] = lambda t, ph=ph: (lift * max(0, -C(w * t + ph)), 0, 0)
        walk[leg + '_paw', R] = lambda t, ph=ph: (-stride * .55 * S(w * t + ph) + 8 * max(0, -C(w * t + ph)), 0, 0)
    walk['body', P] = lambda t: (0, .55 * S(2 * w * t), 0); walk['body', R] = lambda t: (.9 * S(2 * w * t + 1), 0, 1.6 * S(w * t))
    walk['head', R] = lambda t: (head_low + 2.5 * S(2 * w * t + 2), 1.5 * S(w * t), 0)
    idle['body', P] = lambda t: (0, .22 * S(u * t), 0); idle['head', R] = lambda t: (head_low * .4 + 2.2 * S(u * t - .6), 4 * S(u * t * 1), 0)
    for i, b in enumerate(tail):
        walk[b, R] = lambda t, i=i: (2 * S(2 * w * t - i), sway * S(w * t - i * .8), 0); idle[b, R] = lambda t, i=i: (1.5 * S(u * t - i * .5), sway * .8 * S(u * t - i * .7), 0)
    if ears:
        walk['ear_{s}', R] = lambda t: (ears * .5 * S(2 * w * t), 0, 0); idle['ear_{s}', R] = lambda t: (0, 0, ears * hump(t, breath * .55, breath * .62, breath * .72))
    strike = {('head', R): lambda t: (-20 * blow * hump(t, 0, .18, .34) + 20 * blow * hump(t, .2, .36, .6), 0, 0), ('head', P): lambda t: (0, 0, -2.2 * hump(t, .15, .36, .6)),
              ('jaw', R): lambda t: (30 * hump(t, .05, .26, .42), 0, 0), ('body', R): lambda t: (-4 * hump(t, 0, .18, .36) + 5 * hump(t, .2, .38, .6), 0, 0), ('body', P): lambda t: (0, 0, -1.8 * hump(t, .15, .36, .6))}
    moves = {'idle': (breath, True, idle), 'walk': (pace, True, walk), 'attack': (.6, False, strike)}
    for k, v in (extra or {}).items(): moves[k][2].update(v)
    return {k: clip(l, loop, tr, .05 if k == 'attack' else pace / 10 if k == 'walk' else .15) for k, (l, loop, tr) in moves.items()}

def legs(a, front, back):
    """Bones for four legs with knee and paw: front, back = (hip, knee, ankle)."""
    for end, (hip, knee, ankle) in (('f', front), ('b', back)):
        n = 'leg_' + end + '{s}'; a.bone(n, 'body', hip); a.bone(n + '_low', n, knee); a.bone(n + '_paw', n + '_low', ankle)


def crawl_moves(chain, amp=5, grow=2, pace=1., breath=3., lag=.8, feet=(), step=24, extra=None):
    """A wave that runs down the body, for fish, lizards and serpents. feet: (bone, phase 0..1, side)."""
    w, u = math.tau / pace, math.tau / breath; walk, idle = {}, {}
    for i, b in enumerate(chain): walk[b, R] = lambda t, i=i: (0, (amp + grow * i) * S(w * t - i * lag), 0); idle[b, R] = lambda t, i=i: (0, (amp + grow * i) * .3 * S(u * t - i * lag), 0)
    walk['head', R] = lambda t: (0, amp * .8 * S(w * t + 1), 0); idle['head', R] = lambda t: (2 * S(u * t), 3 * S(u * t + 1), 0); idle['jaw', R] = lambda t: (3 + 3 * S(u * t), 0, 0)
    for b, ph, m in feet: walk[b, R] = lambda t, ph=ph * math.tau, m=m: (0, step * S(w * t + ph), m * step * .5 * max(0, -C(w * t + ph)))
    strike = {('head', R): lambda t: (-16 * hump(t, 0, .18, .34) + 12 * hump(t, .2, .36, .6), 0, 0), ('head', P): lambda t: (0, 0, -2.5 * hump(t, .12, .34, .6)), ('jaw', R): lambda t: (32 * hump(t, .02, .24, .42), 0, 0)}
    moves = {'idle': (breath, True, idle), 'walk': (pace, True, walk), 'attack': (.6, False, strike)}
    for k, v in (extra or {}).items(): moves[k][2].update(v)
    return {k: clip(l, loop, tr, .05 if k == 'attack' else l / 10 if k == 'walk' else .15) for k, (l, loop, tr) in moves.items()}

# ---------------------------------------------------------------- shared parts
def limbs(a, front, back, mats, paw, claws=3, claw='claw', wide=1.25, long=.62):
    """Four jointed legs. front, back = (hip, knee, ankle, thickness above, thickness below); mats = above, below, foot; paw = width, height, length."""
    legs(a, front[:3], back[:3])
    for end, (hip, knee, ankle, w0, w1) in (('f', front), ('b', back)):
        n = 'leg_' + end + '{s}'; w, h, l = paw; x, y, z = ankle
        a.leg(n, (hip[0], hip[1] + w0 * .2, hip[2]), knee, w0, w0 * wide, mats[0]); a.leg(n + '_low', knee, (x, h * .7, z), w1, w1 * 1.15, mats[1], t=-.2)
        a.box(n + '_paw', [x - w / 2, 0, z - l * long], [w, h, l], mats[2], t=-.2)
        for i in range(claws):
            a.horn(n + '_paw', arc((x + (i - (claws - 1) / 2) * w / max(1, claws) * 1.05, h * .55, z - l * long + .3), (0, .1, -1), (0, -.7, -.7), 2, w * .24), w * .26, w * .14, claw)
def eyes(a, bone, x, y, z, size=1.6, mat='eye', socket='nose', yaw=-10):
    """An eye on each side of a head whose half width is x, in a dark socket."""
    a.box(bone, [x - 1.1, y, z], [1.5, size, size], mat, [0, yaw, 0], both=True, slit=0 if size < 2.5 else 1); m = .25 if size < 1.6 else .5; a.box(bone, [x - 1.1, y - m, z - .2], [1.2, size + 2 * m, size + .2 + m], socket, [0, yaw, 0], both=True)
def spider_legs(a, body, spots, reach, knee, w, mats, spike=None):
    """Arched legs. spots: (name, x, y, z, aim -1 forward .. 1 back, phase). Returns the feet for crawl_moves."""
    feet = []
    for n, x, y, z, aim, ph in spots:
        k = (x + reach * .5, knee, z + reach * .45 * aim); m = (x + reach * .85, knee * .45, z + reach * .8 * aim); f = (x + reach, .3, z + reach * 1.05 * aim)
        a.bone(n, body, (x, y, z)); a.bone(n + '_low', n, k); a.bar(n, (x, y, z), k, w, w, mats[0], .5); a.bar(n, (x, y, z), k, w * 1.4, w * .7, mats[0], .1, t=.4); a.horn(n + '_low', [k, m, f], w * .95, w * .5, mats[1])
        if spike: a.horn(n + '_low', arc(k, (.6, 1, aim * .4), (.4, 1, aim), 2, w * .8), w * .6, w * .3, spike)
        feet += [(n.format(s='l'), ph, 1), (n.format(s='r'), ph + .5, -1)]
    return feet
def biped_moves(stride=26, pace=1., breath=3., arms=20, lean=4, extra=None):
    """Two legs and two arms: arm_{s}, arm_{s}_low, leg_{s}, leg_{s}_low, body, head. It strikes with both arms."""
    w, u = math.tau / pace, math.tau / breath; walk, idle = {}, {}
    for s, ph, m in (('l', 0, 1), ('r', math.pi, -1)):
        walk['leg_' + s, R] = lambda t, ph=ph: (stride * S(w * t + ph), 0, 0); walk['leg_' + s + '_low', R] = lambda t, ph=ph: (stride * 1.2 * max(0, -C(w * t + ph)), 0, 0)
        walk['arm_' + s, R] = lambda t, ph=ph: (-arms * S(w * t + ph), 0, 0); walk['arm_' + s + '_low', R] = lambda t, ph=ph: (-arms * .5 - arms * .4 * S(w * t + ph), 0, 0)
        idle['arm_' + s, R] = lambda t, m=m: (2 * S(u * t), 0, m * (2 + 2 * S(u * t))); idle['arm_' + s + '_low', R] = lambda t: (-6 - 3 * S(u * t), 0, 0)
    walk['body', R] = lambda t: (lean + S(2 * w * t), 4 * S(w * t), 0); walk['body', P] = lambda t: (0, .6 * S(2 * w * t), 0); walk['head', R] = lambda t: (-lean, -3 * S(w * t), 0)
    idle['body', R] = lambda t: (1.2 * S(u * t), 0, 0); idle['head', R] = lambda t: (1.5 * S(u * t + 1), 5 * S(u * t), 0)
    strike = {('arm_{s}', R): lambda t: (-150 * hump(t, 0, .22, .42) + 10 * hump(t, .3, .42, .6), 0, 10 * hump(t, 0, .22, .4)), ('arm_{s}_low', R): lambda t: (-30 * hump(t, 0, .18, .34), 0, 0),
              ('body', R): lambda t: (-12 * hump(t, 0, .2, .36) + 22 * hump(t, .22, .4, .6), 0, 0), ('head', R): lambda t: (8 * hump(t, 0, .2, .4), 0, 0)}
    moves = {'idle': (breath, True, idle), 'walk': (pace, True, walk), 'attack': (.6, False, strike)}
    for k, v in (extra or {}).items(): moves[k][2].update(v)
    return {k: clip(l, loop, tr, .05 if k == 'attack' else l / 10 if k == 'walk' else .15) for k, (l, loop, tr) in moves.items()}
def fly_moves(amp=32, pace=.8, glide=1.6, tail=(), bob=.8, dive=18, extra=None):
    """Wings on wing_{s} and wing_{s}_tip (the tip lags behind), feet tucked while it moves."""
    w, u = math.tau / pace, math.tau / glide; walk, idle = {}, {}
    for d, v, k in ((walk, w, 1), (idle, u, .8)):
        d['wing_{s}', R] = lambda t, v=v, k=k: (0, 0, -6 - amp * k * S(v * t)); d['wing_{s}_tip', R] = lambda t, v=v, k=k: (0, 0, -amp * .7 * k * S(v * t - 1)); d['body', P] = lambda t, v=v: (0, -bob * C(v * t), 0)
        for i, b in enumerate(tail): d[b, R] = lambda t, v=v, i=i: (5 * S(v * t - 1 - i * .7), 0, 0)
    walk['body', R] = lambda t: (6 + 2 * S(w * t), 0, 0); walk['foot_{s}', R] = lambda t: (55, 0, 0); walk['head', R] = lambda t: (-5, 0, 0); idle['head', R] = lambda t: (3 * S(u * t), 6 * S(u * t), 0); idle['foot_{s}', R] = lambda t: (10 + 5 * S(u * t), 0, 0)
    strike = {('body', R): lambda t: (-dive * hump(t, 0, .18, .34) + dive * hump(t, .2, .38, .6), 0, 0), ('wing_{s}', R): lambda t: (0, 0, -60 * hump(t, 0, .2, .36) + 24 * hump(t, .24, .4, .6)), ('jaw', R): lambda t: (30 * hump(t, .02, .24, .42), 0, 0), ('foot_{s}', R): lambda t: (-40 * hump(t, .1, .34, .6), 0, 0), ('head', R): lambda t: (10 * hump(t, .2, .38, .6), 0, 0)}
    moves = {'idle': (glide, True, idle), 'walk': (pace, True, walk), 'attack': (.6, False, strike)}
    for k, v in (extra or {}).items(): moves[k][2].update(v)
    return {k: clip(l, loop, tr, .05 if k == 'attack' else l / 10) for k, (l, loop, tr) in moves.items()}
def feathers(a, shoulder, wrist, tip, chord, mats, thick=2, n=4, m=5):
    """A bird's wing in three layers. mats = arm, coverts, long feathers, tips of the long feathers (or None)."""
    arm, cover, long, end = mats; a.bone('wing_{s}', 'body', shoulder); a.bone('wing_{s}_tip', 'wing_{s}', wrist)
    a.bar('wing_{s}', shoulder, wrist, thick, thick, arm, .4); a.bar('wing_{s}_tip', wrist, tip, thick * .8, thick * .8, arm, .3)
    for b, p, q, k, l0, l1, f0, f1 in (('wing_{s}', shoulder, wrist, n, chord * .8, chord, 0, 6), ('wing_{s}_tip', wrist, tip, m, chord, chord * .72, 12, 62)):
        w = math.dist(p, q) / k + .7
        for i in range(k):
            t = i / max(1, k - 1); x, y, z = lerp(p, q, (i + .5) / k); l = l0 + (l1 - l0) * t; r = f0 + (f1 - f0) * t; o = lambda s, dy, h: ([x - w / 2, y - dy, z], [w, h, s])
            a.box(b, *o(l, .3 + .12 * (i % 2), .35), long, [0, r, 0], [x, y, z], t=-.3 + .3 * (i % 2))
            if end: a.box(b, [x - w / 2 - .02, y - .36 - .12 * (i % 2), z + l * .76], [w + .04, .5, l * .27], end, [0, r, 0], [x, y, z])
            a.box(b, *o(l * .62, -.1 - .1 * (i % 2), .4), cover, [2, r, 0], [x, y, z], t=.1 + .3 * (i % 2)); a.box(b, *o(l * .34, -.5 - .1 * (i % 2), .5), arm, [3, r, 0], [x, y, z], t=.4)
def sails(a, shoulder, wrist, tip, chord, arm, web, rays=3, thick=1.2, droop=0):
    """Wings of thin skin: an arm, stiff rays and a sheet between them."""
    a.bone('wing_{s}', 'body', shoulder); a.bone('wing_{s}_tip', 'wing_{s}', wrist); a.bar('wing_{s}', shoulder, wrist, thick, thick, arm, .2); a.bar('wing_{s}_tip', wrist, tip, thick * .8, thick * .8, arm, .2)
    for b, p, q, l in (('wing_{s}', shoulder, wrist, chord), ('wing_{s}_tip', wrist, tip, chord * .8)):
        n = 3; w = (q[0] - p[0]) / n
        for i in range(n):
            x, y, z = lerp(p, q, i / n); ll = l * (1 - (.3 * i / n if b.endswith('tip') else 0)) * (.86 if i % 2 else 1); r = (6 + 9 * i) if b.endswith('tip') else 2 * i
            a.box(b, [x, y - .15, z], [w + .2, .3, ll], web, [droop, r, 0], [x, y, z], rays=max(1, rays)); a.bar(b, (x, y, z), (x, y - ll * math.sin(math.radians(droop)), z + ll * 1.04), thick * .45, thick * .45, arm) if i == 0 else None
