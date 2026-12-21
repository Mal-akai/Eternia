"""Original procedural Eternia sound effects; no external recordings or melodies.

Run from repo root with Python/numpy/scipy and ffmpeg (libvorbis).
All sounds are mono 48 kHz to permit positional playback. The quiet ambience
is a designed periodic loop; the remaining assets have soft endpoints.
"""
from pathlib import Path
import hashlib
import json
import subprocess
import tempfile
import numpy as np
from scipy import signal
from scipy.io import wavfile

SR = 48000
ROOT = Path("src/main/resources/assets/eternia")
OUT = ROOT / "sounds"
PRNG = np.random.default_rng(0)

def grid(seconds):
    return np.arange(round(SR * seconds), dtype=np.float64) / SR

def soft(t, a=.015, r=.08):
    return np.sin(np.pi/2*np.minimum(1,t/max(a,1e-5)))**2 * np.sin(np.pi/2*np.minimum(1,(t[-1]-t)/max(r,1e-5)))**2

def osc(t, f0, f1=None):
    f1 = f0 if f1 is None else f1
    phase = 2*np.pi*(f0*t+(f1-f0)*t*t/(2*max(t[-1],1/SR)))
    return np.sin(phase)

def noise(t, low, high):
    raw=PRNG.standard_normal(len(t))
    if low:
        sos=signal.butter(3,[low,high],btype="bandpass",fs=SR,output="sos")
    else:
        sos=signal.butter(3,high,btype="lowpass",fs=SR,output="sos")
    return signal.sosfilt(sos,raw)

def modal(t,f,decay=.3,attack=.008):
    # Soft bronze/glass body: realistic inharmonic, rapidly decaying modes.
    y=sum(amp*osc(t,f*ratio)*np.exp(-t/(decay*d)) for ratio,amp,d in
          [(1,1,1),(2.013,.23,.62),(2.76,.12,.51),(4.09,.085,.24),(5.43,.035,.19)])
    return y*soft(t,attack,.07)

def shifted(dst, src, delay, gain=1):
    i=round(delay*SR)
    if i < len(dst):
        n=min(len(src),len(dst)-i)
        dst[i:i+n]+=src[:n]*gain
    return dst

def reflections(y, amount=.22):
    dry=y.copy()
    for delay,gain in [(0.037,.34),(0.061,.24),(0.109,.19),(0.181,.14),(0.263,.095),(0.379,.06)]:
        shifted(y,dry,delay,amount*gain)
    return y

def chime(seconds, notes, decay=.29, bright=1):
    t=grid(seconds); y=np.zeros_like(t)
    for delay,f,gain in notes:
        nt=grid(max(.03,seconds-delay))
        shifted(y,modal(nt,f,decay)*gain,delay)
    y+=.014*bright*noise(t,1900,6600)*np.exp(-t*22)*soft(t,.008,.12)
    return reflections(y,.33)*soft(t,.004,.10)

def ripple(variant):
    t=grid(.66+.055*variant)
    # Small transient plus descending/rebounding water cavity resonances.
    f=450+variant*58
    y=.36*osc(t,f,f*.55)*np.exp(-t*12)
    y+=.19*osc(t,f*1.61,f*.83)*np.exp(-t*17)
    y+=.46*noise(t,750,6200)*np.exp(-t*13)
    y*=soft(t,.006,.12)
    shifted(y, .12*osc(grid(.25),f*.61,f*.47)*np.exp(-grid(.25)*15)*soft(grid(.25),.012,.08),.105)
    return reflections(y,.16)

def ambience():
    # All frequencies are whole multiples of 1/16 Hz, and amplitude modulation
    # is periodic, so the waveform returns to precisely the same phase.
    t=grid(16); period=16
    y=np.zeros_like(t)
    for f,a,n,phase in [(55,.62,1,0),(82.5,.22,2,.9),(110,.12,3,1.8),(165,.10,2,.5),(220,.055,1,2.7),(293.625,.014,3,1.2)]:
        y+=a*np.sin(2*np.pi*f*t+phase)*(.72+.28*np.cos(2*np.pi*n*t/period+phase))
    # A quiet periodic watery shimmer, with integer-frequency bins.
    for k in range(24,64):
        f=(k*15+int(PRNG.integers(0,15)))/period
        y+=.0018*np.cos(2*np.pi*f*t+PRNG.uniform(0,2*np.pi))
    return y

def air(t, f0=100, f1=3400, attack=.08, release=.16):
    # Crossfaded filtered bands produce the impression of movement, not harsh static.
    w=np.linspace(0,1,len(t))
    return ((1-w)*noise(t,90,1100)+w*noise(t,650,min(f1,8500)))*soft(t,attack,release)

def sweep(seconds,start,end,brightness=1,down=False):
    t=grid(seconds)
    y=.47*osc(t,start,end)+.12*osc(t,start*2.006,end*2.006)+.045*osc(t,start*3.01,end*3.01)
    y*=soft(t,.11,.24)
    y+=.17*brightness*air(t,attack=.18,release=.24)
    return reflections(y,.33)*soft(t,.02,.1)

def physical(variant=0,impact=False):
    t=grid(.5+.04*variant)
    y=.47*air(t,f1=4400,attack=.045,release=.22)
    th=grid(.19)
    bump=.55*osc(th,145+12*variant,42)*np.exp(-th*25)*soft(th,.003,.045)
    bump+=.23*noise(th,80,900)*np.exp(-th*19)*soft(th,.003,.035)
    shifted(y,bump,.14 if impact else .04)
    return y*soft(t,.004,.12)

def magika_charge():
    t=grid(.95)
    y=sweep(.95,180,490,.45)
    y+=.15*osc(t,360,980)*(0.5+.5*np.sin(2*np.pi*(2*t+2.6*t*t)))*soft(t,.14,.17)
    return y

def magika_cast():
    t=grid(.68)
    y=.56*sweep(.68,540,190,.8)
    y+=.22*noise(t,1600,5600)*np.exp(-t*9)*soft(t,.013,.15)
    shifted(y,modal(grid(.34),660,.13),.015,.13)
    return y*soft(t,.006,.09)

def tao_charge():
    t=grid(1.1)
    # Tao has a deep, internal, pressure-like character instead of a circuit chime.
    y=.55*osc(t,88,155)+.18*osc(t,176,310)
    y*=soft(t,.25,.23)*(.75+.25*np.sin(2*np.pi*5*t))
    y+=.12*noise(t,80,550)*soft(t,.12,.22)
    return reflections(y,.24)

def tao_release():
    t=grid(.9)
    y=.7*osc(t,168,52)*np.exp(-t*4.1)*soft(t,.025,.18)
    y+=.32*noise(t,120,1800)*np.exp(-t*5)*soft(t,.018,.17)
    y+=.09*osc(t,336,120)*np.exp(-t*4)*soft(t,.02,.13)
    return reflections(y,.25)

def shield():
    t=grid(.82)
    y=.42*osc(t,124,195)*soft(t,.08,.35)
    y+=.17*noise(t,300,1800)*np.exp(-t*5)*soft(t,.045,.14)
    shifted(y,chime(.6,[(0,415,.28),(.065,622,.14)],.21),.06)
    return reflections(y,.20)*soft(t,.015,.12)

def heal():
    return chime(1.35,[(0,293.66,.46),(.12,440,.27),(.32,587.33,.22)],.38,.4)

def fire():
    t=grid(.71)
    y=.72*noise(t,100,2200)*soft(t,.025,.28)*np.exp(-t*2.6)
    y+=.18*noise(t,2200,5700)*np.exp(-t*7)*soft(t,.012,.11)
    for i in range(5):
        q=grid(.045); shifted(y,noise(q,1100,4500)*soft(q,.002,.03)*np.exp(-q*66),.03+i*.071,.075)
    return y*soft(t,.01,.12)

def frost():
    t=grid(.72); y=.09*noise(t,700,3500)*soft(t,.015,.23)
    for i in range(6):
        q=grid(.22)
        z=.19*modal(q,float(PRNG.uniform(760,1850)),.08)+.10*noise(q,2500,7100)*np.exp(-q*49)*soft(q,.002,.045)
        shifted(y,z,.025*i)
    return reflections(y,.25)*soft(t,.004,.12)

def lightning():
    t=grid(.61)
    y=.48*noise(t,150,5600)*np.exp(-t*8)*soft(t,.003,.13)
    y*=.72+.28*np.sin(2*np.pi*62*t)
    y+=.38*osc(t,160,63)*np.exp(-t*14)*soft(t,.005,.10)
    shifted(y,noise(grid(.13),1400,7000)*soft(grid(.13),.003,.05),.088,.14)
    return y*soft(t,.003,.12)

def resonance():
    t=grid(.95)
    beat=.45*osc(t,195.99)+.31*osc(t,201.5)+.16*osc(t,391.98)
    y=beat*soft(t,.09,.25)*(0.67+.33*np.exp(-t*3))
    return reflections(y,.35)

def absorb():
    t=grid(.9)
    y=.64*osc(t,440,90)*soft(t,.12,.25)
    y+=.34*air(t,f1=2400,attack=.22,release=.19)
    return reflections(y,.18)

def ascend(start):
    t=grid(3.25 if start else 3.55)
    y=np.zeros_like(t)
    if start:
        y+=.43*osc(t,55,82.5)*soft(t,.50,.43)
        y+=.16*osc(t,110,165)*soft(t,.8,.38)
        y+=.08*air(t,f1=2800,attack=.95,release=.5)
        for delay,f,gain in [(0.77,220,.28),(1.52,293.66,.26),(2.18,440,.23)]:
            shifted(y,modal(grid(t[-1]-delay),f,.5),delay,gain)
    else:
        for delay,f,gain in [(0,146.83,.54),(.13,220,.38),(.29,293.66,.33),(.52,440,.21),(.94,587.33,.16)]:
            shifted(y,modal(grid(t[-1]-delay),f,.85),delay,gain)
        y+=.11*osc(t,73.415)*soft(t,.09,.9)*np.exp(-t*.6)
    return reflections(y,.42)*soft(t,.035,.25)

# Each group is a semantic event, not interchangeable random casts.
# Variants are only used for repeated instances of the same sound.
EVENTS=[
 ("white_room.ambience",[("white_room/ambience",ambience)],-32,True,""),
 ("white_room.ripple",[(f"white_room/ripple_{i+1}",lambda i=i:ripple(i)) for i in range(3)],-25,False,"Water ripples"),
 ("white_room.approach",[("white_room/approach",lambda:chime(1.6,[(0,146.83,.4),(.19,220,.24),(.43,293.66,.17)],.48,.3))],-27,False,"A distant chime"),
 ("white_room.wish_select",[("white_room/wish_select",lambda:chime(.48,[(0,440,.52),(.055,660,.18)],.12,.6))],-25,False,"Wish selected"),
 ("white_room.wish_confirm",[("white_room/wish_confirm",lambda:chime(1.65,[(0,220,.48),(.085,293.66,.33),(.27,440,.28)],.45,.45))],-24,False,"Wish confirmed"),
 ("white_room.wish_reroll",[("white_room/wish_reroll",lambda:sweep(1.25,340,174,.35))],-26,False,"Wish reconsidered"),
 ("codex.open",[("codex/open",lambda:chime(.75,[(0,220,.34),(.025,440,.29)],.21,.2))],-28,False,"Codex opens"),
 ("codex.select",[("codex/select",lambda:chime(.24,[(0,392,.56)],.075,.4))],-29,False,"Selection"),
 ("codex.denied",[("codex/denied",lambda:chime(.34,[(0,164.81,.36),(.075,138.59,.32)],.09,.2))],-28,False,"Action unavailable"),
 ("progress.point_spend",[("progress/point_spend",lambda:chime(.52,[(0,293.66,.45),(.09,440,.25)],.145,.5))],-25,False,"Point invested"),
 ("progress.skill_unlock",[("progress/skill_unlock",lambda:chime(1.32,[(0,293.66,.44),(.12,440,.35),(.26,587.33,.22)],.36,.6))],-23,False,"Skill unlocked"),
 ("progress.skill_mastery",[("progress/skill_mastery",lambda:chime(1.82,[(0,220,.32),(.10,293.66,.34),(.25,440,.26),(.44,587.33,.20)],.52,.5))],-23,False,"Ability grows"),
 ("ability.toggle_on",[("ability/toggle_on",lambda:chime(.44,[(0,293.66,.45),(.075,440,.19)],.14,.3))],-26,False,"Sustained skill enabled"),
 ("ability.toggle_off",[("ability/toggle_off",lambda:chime(.43,[(0,293.66,.30),(.075,195.99,.39)],.13,.3))],-26,False,"Sustained skill disabled"),
 ("ability.physical_cast",[(f"ability/physical_cast_{i+1}",lambda i=i:physical(i)) for i in range(2)],-22,False,"Physical technique"),
 ("ability.physical_impact",[("ability/physical_impact",lambda:physical(2,True))],-20,False,"Physical impact"),
 ("ability.magika_charge",[("ability/magika_charge",magika_charge)],-24,False,"Magikas gather"),
 ("ability.magika_cast",[("ability/magika_cast",magika_cast)],-22,False,"Magika released"),
 ("ability.tao_charge",[("ability/tao_charge",tao_charge)],-23,False,"Tao gathers"),
 ("ability.tao_cast",[("ability/tao_cast",tao_release)],-21,False,"Tao released"),
 ("effect.barrier",[("effect/barrier",shield)],-23,False,"Barrier forms"),
 ("effect.heal",[("effect/heal",heal)],-25,False,"Healing energy"),
 ("effect.fire",[("effect/fire",fire)],-22,False,"Flame surges"),
 ("effect.frost",[("effect/frost",frost)],-23,False,"Frost cracks"),
 ("effect.lightning",[("effect/lightning",lightning)],-21,False,"Electrical discharge"),
 ("effect.resonance",[("effect/resonance",resonance)],-23,False,"Resonance pulses"),
 ("effect.absorb",[("effect/absorb",absorb)],-24,False,"Energy absorbed"),
 ("ascension.begin",[("ascension/begin",lambda:ascend(True))],-23,False,"Energy gathers"),
 ("ascension.complete",[("ascension/complete",lambda:ascend(False))],-22,False,"Ascension"),
]

def normalize(y, db):
    y=np.asarray(y,dtype=float)
    assert np.isfinite(y).all()
    y-=np.mean(y)
    # RMS target and -4 dBFS peak headroom; no hard limiter/flat-topping.
    y*=10**(db/20)/(np.sqrt(np.mean(y*y))+1e-12)
    peak=np.max(np.abs(y))
    y*=min(1,10**(-4/20)/(peak+1e-12))
    return y

def write_ogg(path, y):
    path.parent.mkdir(parents=True,exist_ok=True)
    with tempfile.TemporaryDirectory() as td:
        wav=Path(td)/"input.wav"
        wavfile.write(wav,SR,np.round(y*32767).astype(np.int16))
        subprocess.run(["ffmpeg","-hide_banner","-loglevel","error","-y","-i",str(wav),"-map_metadata","-1","-fflags","+bitexact","-flags:a","+bitexact","-c:a","libvorbis","-q:a","4",str(path)],check=True)

def main():
    global PRNG
    manifest={}; subtitles={}
    for event,variants,db,loop,caption in EVENTS:
        items=[]
        for path,make in variants:
            PRNG=np.random.default_rng(int.from_bytes(hashlib.sha256(path.encode()).digest()[:8],"big"))
            y=normalize(make(),db)
            if not loop:
                y*=soft(grid(len(y)/SR),.003,.022)
            write_ogg(OUT/(path+".ogg"),y)
            item={"name":"eternia:"+path}
            if loop:item["stream"]=True
            items.append(item)
        manifest[event]={"sounds":items}
        if caption:
            key="subtitles.eternia."+event
            manifest[event]["subtitle"]=key; subtitles[key]=caption
    (ROOT/"sounds.json").write_text(json.dumps(manifest,indent=2,ensure_ascii=False)+"\n")
    # Do not replace existing localization. Only merge our additive subtitle keys.
    lang=ROOT/"lang/en_us.json"
    original=json.loads(lang.read_text())
    for key,value in subtitles.items():
        if key in original and original[key]!=value:
            raise ValueError("Subtitle conflict: "+key)
        original[key]=value
    lang.write_text(json.dumps(original,indent=2,ensure_ascii=False)+"\n")
    print(f"Generated {len(manifest)} events / {sum(len(v['sounds']) for v in manifest.values())} original Ogg Vorbis assets")

if __name__=="__main__":
    main()
