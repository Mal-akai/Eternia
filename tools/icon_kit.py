"""Small kit for 32x32 item pictures: shapes laid over each other, each lit from the top left in the tones of its ramp.

An icon is an Icon; add shapes from back to front. Coordinates run from 0 to 16, so one is two pixels. All art is original.
"""
import math
import numpy as np
from PIL import Image, ImageDraw
from sculpt import ramp, rnd
N, K, G = 32, 8, 2

class Icon:
    def __init__(self): self.img = np.zeros((N, N, 4), np.uint8); self.glow = np.zeros((N, N), bool)
    def _mask(self, draw):
        m = Image.new('L', (16 * K, 16 * K)); draw(ImageDraw.Draw(m)); return np.asarray(m.resize((N, N), Image.BOX)) / 255
    def lay(self, draw, tones, edge=None, t=0., round_=4.2, grain=.5, seed=1, cut=.5, rim=True):
        """draw(d, k) paints white on a k times larger sheet. edge: the outline colour, None takes the darkest tone. round_: how far in the surface bends."""
        m = self._mask(lambda d: draw(d, K)); on = m >= cut; top = len(tones) - 1
        pad = np.pad(on, 1); inner = on & pad[:-2, 1:-1] & pad[2:, 1:-1] & pad[1:-1, :-2] & pad[1:-1, 2:]
        q = np.pad(inner, 1); near = np.zeros((N, N), bool)          # thin parts have no inside: they stay lit instead of turning into outline
        for dy in (0, 1, 2):
            for dx in (0, 1, 2): near |= q[dy:dy + N, dx:dx + N]
        depth = np.zeros((N, N)); cur = on.copy()
        for _ in range(9):
            depth += cur; p = np.pad(cur, 1); cur = cur & p[:-2, 1:-1] & p[2:, 1:-1] & p[1:-1, :-2] & p[1:-1, 2:]
        h = np.minimum(depth, round_ + 1); gy, gx = np.gradient(np.pad(h, 1, mode='edge')); gy, gx = gy[1:-1, 1:-1], gx[1:-1, 1:-1]
        ys, xs = np.nonzero(on); cx, cy = (xs.mean(), ys.mean()) if len(xs) else (8, 8); far = max(1, np.hypot(xs - cx, ys - cy).max()) if len(xs) else 1
        for y, x in zip(ys, xs):
            if rim and not inner[y, x] and near[y, x]: c = edge or tones[0]
            else:
                v = top * .55 + t + (gy[y, x] + gx[y, x]) * 1.25 - ((x - cx) + (y - cy)) / far * 1.15 + (rnd(x // 2, y // 2, seed) - .5) * grain * 1.6 + (rnd(x, y, seed, 5) - .5) * grain * .6
                c = tones[max(1 if rim else 0, min(top, round(v)))]
            self.img[y, x] = c
        return self
    # shapes
    def poly(self, pts, tones, **k): return self.lay(lambda d, s: d.polygon([(x * s, y * s) for x, y in pts], fill=255), tones, **k)
    def oval(self, x0, y0, x1, y1, tones, **k): return self.lay(lambda d, s: d.ellipse([x0 * s, y0 * s, x1 * s, y1 * s], fill=255), tones, **k)
    def path(self, pts, w, tones, **k):
        def draw(d, s):
            n = len(pts)
            for i, (p, q) in enumerate(zip(pts, pts[1:])):
                for j in range(13):
                    f = j / 12; r = (w(((i + f) / (n - 1))) if callable(w) else w) * s / 2; x, y = (p[0] + (q[0] - p[0]) * f) * s, (p[1] + (q[1] - p[1]) * f) * s; d.ellipse([x - r, y - r, x + r, y + r], fill=255)
        return self.lay(draw, tones, **k)
    def hoop(self, x0, y0, x1, y1, w, tones, **k): return self.lay(lambda d, s: (d.ellipse([x0 * s, y0 * s, x1 * s, y1 * s], fill=255), d.ellipse([(x0 + w) * s, (y0 + w) * s, (x1 - w) * s, (y1 - w) * s], fill=0)), tones, **k)
    def dots(self, c, *pts):
        """Small lit studs, two pixels wide, darker at the lower right."""
        c = tuple(c)[:3]; low = tuple(int(v * .72) for v in c); a = 255
        for x, y in pts:
            for dy in (0, 1):
                for dx in (0, 1): self.img[y * 2 + dy, x * 2 + dx] = (*(low if dx and dy else c), a)
        return self
    def image(self): return Image.fromarray(self.img)
    def save(self, path): path.parent.mkdir(parents=True, exist_ok=True); Image.fromarray(self.img).save(path, optimize=True)
def star(cx, cy, r0, r1, n, turn=0): return [(cx + (r1 if i % 2 == 0 else r0) * math.sin(turn + i * math.pi / n), cy - (r1 if i % 2 == 0 else r0) * math.cos(turn + i * math.pi / n)) for i in range(2 * n)]
