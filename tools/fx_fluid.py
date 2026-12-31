"""A small 2D fluid, for painting fire, explosions, smoke and water as moving pictures. Used by generate_fx_art.py."""
import numpy as np
from scipy.fft import dctn, idctn
from scipy.ndimage import map_coordinates, gaussian_filter


class Fluid:
    """Cells of size 1; y runs downward, as in a picture. Walls all round."""

    def __init__(self, h, w, wind=0.):
        self.h, self.w, self.wind = h, w, wind   # wind: everything also drifts by this much a step (down is positive)
        self.y, self.x = np.mgrid[0:h, 0:w].astype(np.float32)
        self.u = np.zeros((h, w), np.float32); self.v = np.zeros((h, w), np.float32)
        ky, kx = np.arange(h)[:, None], np.arange(w)[None, :]
        lap = 2 * np.cos(np.pi * ky / h) + 2 * np.cos(np.pi * kx / w) - 4
        lap[0, 0] = 1; self.lap = lap.astype(np.float32)

    def carry(self, f, dt, order=1):
        """f moved along with the flow. Two steps back in time (midpoint), so curls stay round."""
        mx, my = self.x - .5 * dt * self.u, self.y - .5 * dt * (self.v + self.wind)
        um = map_coordinates(self.u, (my, mx), order=1, mode='nearest'); vm = map_coordinates(self.v, (my, mx), order=1, mode='nearest')
        return map_coordinates(f, (self.y - dt * (vm + self.wind), self.x - dt * um), order=order, mode='nearest')

    def step(self, dt, fy=0., fx=0., curl=0., drag=0., swell=None):
        """One step: carried, pushed (fx, fy), curls sharpened, then made to keep its volume (or to swell)."""
        u, v = self.carry(self.u, dt), self.carry(self.v, dt)
        u += dt * fx; v += dt * fy
        if curl:
            wz = np.gradient(v, axis=1) - np.gradient(u, axis=0); m = np.abs(wz)
            gy, gx = np.gradient(gaussian_filter(m, 1)); n = np.sqrt(gx * gx + gy * gy) + 1e-4
            u += dt * curl * gy / n * wz; v -= dt * curl * gx / n * wz
        k = 1 - drag * dt; u *= k; v *= k
        div = np.zeros_like(u); div[:, 1:-1] = .5 * (u[:, 2:] - u[:, :-2]); div[1:-1] += .5 * (v[2:] - v[:-2])
        if swell is not None: div = div - swell
        p = idctn(dctn(div, norm='ortho') / self.lap, norm='ortho')
        u[:, 1:-1] -= .5 * (p[:, 2:] - p[:, :-2]); v[1:-1] -= .5 * (p[2:] - p[:-2])
        self.u, self.v = u.astype(np.float32), v.astype(np.float32)


def noise(h, w, cell, rng, octaves=4):
    out = np.zeros((h, w), np.float32); amp = 1.
    for _ in range(octaves):
        g = rng.standard_normal((int(h / cell) + 4, int(w / cell) + 4))
        y, x = np.mgrid[0:h, 0:w] / cell
        out += amp * map_coordinates(g, (y + 1, x + 1), order=3, mode='nearest'); cell = max(1.5, cell / 2); amp *= .5
    return out / 1.3
