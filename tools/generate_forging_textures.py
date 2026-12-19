"""Original 32 px Eternia forging icons; deterministic palette/hand-authored pixel polygons.
Run from repo root: python tools/generate_forging_textures.py
Requires Pillow. No imported artwork.
"""
from pathlib import Path
from PIL import Image, ImageDraw
import sys

DEST=Path(sys.argv[1]) if len(sys.argv)>1 else Path("src/main/resources/assets/eternia/textures/item/forging")
DEST.mkdir(parents=True,exist_ok=True)
# outline, shadow, body, facet, glint; high-contrast muted dark metal & illuminated cuts.
PALETTES={
    "magisteel_ingot":("#161b26","#344956","#73929e","#a9d5d5","#e3fff2"),
    "pure_magisteel_ingot":("#0c242b","#29636e","#69a5a8","#a5e6dc","#effff2"),
    "orichalcum_ingot":("#2b1a17","#815034","#c79954","#f6d487","#fff2bb"),
    "adamantite_ingot":("#1b1928","#48405d","#8d7ea9","#d0bbf0","#f8efff"),
    "hihiirokane_ingot":("#352020","#9d5839","#de8d42","#ffd889","#fff3c1")
}
def canvas(): return Image.new("RGBA",(32,32),(0,0,0,0))
def ingot(name,p):
    im=canvas();d=ImageDraw.Draw(im);o,s,b,f,g=p
    d.polygon([(3,19),(9,10),(11,8),(24,8),(29,17),(29,23),(22,26),(4,24),(2,22)],fill=o)
    d.polygon([(4,19),(10,10),(23,10),(27,17),(20,21),(5,21)],fill=b)
    d.polygon([(5,21),(20,21),(27,17),(27,22),(21,24),(5,23)],fill=s)
    d.polygon([(10,10),(23,10),(25,14),(20,17),(7,17)],fill=f)
    d.polygon([(8,17),(20,17),(25,14),(27,17),(20,20),(5,20)],fill=b)
    d.line([(7,16),(10,11),(21,11)],fill=g,width=1)
    d.line([(6,22),(20,22),(26,19)],fill=f,width=1)
    # An engraved diamond hallmark distinguishes refined ingots.
    if name!="magisteel_ingot":
        d.polygon([(16,12),(19,15),(16,18),(13,15)],fill=s)
        d.line([(16,13),(17,15),(16,17),(15,15),(16,13)],fill=g)
    im.save(DEST/(name+".png"))
for k,p in PALETTES.items(): ingot(k,p)
im=canvas();d=ImageDraw.Draw(im)
d.line([(7,25),(20,12)],fill="#1b1720",width=7)
d.line([(8,24),(18,14)],fill="#573626",width=4)
for i in range(4): d.line([(9+2*i,24-2*i),(6+2*i,21-2*i)],fill="#bc855c",width=1)
d.polygon([(12,10),(15,8),(23,16),(21,19)],fill="#211d25")
d.polygon([(13,10),(15,10),(21,16),(20,17)],fill="#dbb76f")
d.polygon([(5,25),(8,22),(11,25),(8,28)],fill="#c7a15f")
im.save(DEST/"relic_hilt.png")
def blade(name,p):
    im=canvas();d=ImageDraw.Draw(im);o,s,b,f,g=p
    # Horizontal facets taper into a diagonal edge, separate guard and grip.
    d.polygon([(5,27),(2,24),(8,17),(11,19),(18,10),(27,2),(30,2),(30,5),(22,15),(14,23),(16,25),(13,28),(10,25),(7,28)],fill=o)
    d.polygon([(12,19),(21,8),(28,3),(27,8),(20,16),(14,22)],fill=b)
    d.polygon([(13,19),(22,8),(28,3),(25,9),(14,20)],fill=f)
    d.line([(14,18),(23,8),(28,3)],fill=g,width=1)
    d.line([(16,21),(21,16),(27,8)],fill=s,width=1)
    d.polygon([(7,17),(9,16),(17,24),(15,26),(13,25),(6,19)],fill="#a17748")
    d.line([(8,17),(15,24)],fill="#ffdfa0",width=1)
    d.line([(5,25),(10,20)],fill="#704638",width=3)
    d.line([(5,24),(9,20)],fill="#bc885d",width=1)
    d.polygon([(3,24),(6,25),(8,28),(5,30),(2,27)],fill="#d8b272")
    d.point((5,26),fill="#fff3c1")
    im.save(DEST/(name+".png"))
blade("adamantite_blade",PALETTES["adamantite_ingot"])
blade("hihiirokane_blade",PALETTES["hihiirokane_ingot"])
