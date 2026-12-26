"""Paints the small loose pieces that the armour models share: single feathers, leaves, shards, panels and spikes."""


def box(put, x, y, front, side, top=None):
    """Every face of a box in the usual layout. `front` and `side` are its rows from top to bottom; a dot leaves a hole."""
    front, side = front.split(), side.split()
    w, d = len(front[0]), len(side[0])
    for at, face in ((x, [r[::-1] for r in side]), (x + d, front), (x + d + w, side), (x + 2 * d + w, [r[::-1] for r in front])):
        put(at, y + d, " ".join(face))
    put(x + d, y, " ".join([(top or front[0]) + front[-1]] * d))


def blade(put, x, y, side):
    """A plate one pixel thick that faces sideways, such as a feather on a shoulder."""
    box(put, x, y, " ".join(r[0] for r in side.split()), side, side.split()[0][1])


def panel(put, x, y, front):
    """A plate one pixel thick that faces forwards."""
    box(put, x, y, front, " ".join(r[0] for r in front.split()))
