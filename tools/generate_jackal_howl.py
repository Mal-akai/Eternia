"""The dust jackal's warning howl: original and procedural, no recordings. Run from the repo root (numpy, scipy, ffmpeg)."""
import subprocess, tempfile
from pathlib import Path
import numpy as np
from scipy import signal
from scipy.io import wavfile
SR = 48000; RNG = np.random.default_rng(7)
OUT = Path('src/main/resources/assets/eternia/sounds/creature/dust_jackal_howl.ogg')

def voice(points, seconds, loud, wobble=0.):
    """A throat: harmonics of a gliding pitch, shaped by two resonances that open with the mouth, with breath on top."""
    t = np.arange(int(SR * seconds)) / SR
    f = np.exp(np.interp(t, [p[0] for p in points], np.log([p[1] for p in points])))
    drift = signal.sosfiltfilt(signal.butter(2, 9, 'low', fs=SR, output='sos'), RNG.standard_normal(len(t))); drift /= abs(drift).max()
    f = f * (1 + .012 * drift + wobble * np.sin(2 * np.pi * 5.6 * t) * np.clip((t - .7) / .5, 0, 1))
    ph = 2 * np.pi * np.cumsum(f) / SR; y = np.zeros_like(t); amp = np.interp(t, [p[0] for p in loud], [p[1] for p in loud])
    for n in range(1, 13):
        h = f * n; shape = np.exp(-((h - 760) / 420) ** 2) + .5 * np.exp(-((h - 1650) / 520) ** 2) + .07
        y += np.sin(ph * n + n) * shape / n ** .55 * (.55 + .45 * amp)
    breath = signal.sosfilt(signal.butter(2, [500, 2600], 'band', fs=SR, output='sos'), RNG.standard_normal(len(t)))
    return (y + .10 * breath) * amp

y = np.zeros(int(SR * 4.2))
def put(s, at): i = int(at * SR); y[i:i + len(s)] += s
put(voice([(0, 330), (.35, 560), (.8, 690), (1.7, 670), (2.3, 520), (2.55, 400)], 2.55, [(0, 0), (.12, .5), (.6, 1), (1.7, .9), (2.5, 0), (2.55, 0)], .016), 0)
for i, at in enumerate((2.35, 2.58, 2.79)):          # and three yips, the start of a laugh
    p = 1 + .1 * i; put(voice([(0, 560 * p), (.06, 940 * p), (.16, 620 * p)], .17, [(0, 0), (.03, .8), (.09, .7), (.16, 0), (.17, 0)]), at)
wet = y.copy()
for d, g in ((.11, .26), (.19, .2), (.31, .16), (.47, .12), (.68, .08), (.93, .05)): k = int(d * SR); wet[k:] += g * y[:-k]   # canyon walls
wet = signal.sosfilt(signal.butter(2, [160, 6500], 'band', fs=SR, output='sos'), wet); wet[-SR // 4:] *= np.linspace(1, 0, SR // 4)
OUT.parent.mkdir(parents=True, exist_ok=True)
with tempfile.TemporaryDirectory() as d:
    wavfile.write(d + '/h.wav', SR, (wet / abs(wet).max() * .8 * 32767).astype(np.int16))
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', d + '/h.wav', '-c:a', 'libvorbis', '-q:a', '4', '-map_metadata', '-1', '-fflags', '+bitexact', str(OUT)], check=True)
