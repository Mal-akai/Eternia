"""Small helpers for the moves and models in bosses_deep.py and bosses_deep_more.py."""
import math
from sculpt import clip
S, C, TAU, Z = math.sin, math.cos, math.tau, 'scale'
def ease(t, a, b): x = max(0, min(1, (t - a) / (b - a))); return x * x * (3 - 2 * x)
def hold(t, a, b, c, d): return ease(t, a, b) * (1 - ease(t, c, d))
def act(length, tracks, step=.05): return clip(length, False, tracks, step)
def shown(bones, worn):
    """A still pose over the body that hides every one of these bones that is not worn."""
    return clip(1, True, {(b, Z): (lambda v: lambda t: (v, v, v))(1 if b in worn else .001) for b in bones}, 1)
def ring(a, bone, c, r, w, mat, n=12, axis='y', gap=(), **info):
    """A hoop of n bars round c. gap: the pieces left out."""
    at = lambda g: (c[0] + r * S(g), c[1], c[2] + r * C(g)) if axis == 'y' else (c[0] + r * S(g), c[1] + r * C(g), c[2]) if axis == 'z' else (c[0], c[1] + r * S(g), c[2] + r * C(g))
    for i in range(n):
        if i not in gap: a.bar(bone, at(i * TAU / n), at((i + 1) * TAU / n), w, w, mat, w * .2, **info)
