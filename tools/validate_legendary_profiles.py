#!/usr/bin/env python3
"""Check legendary profile data against the actual registry and cast/geometry vocabulary."""
import json
from pathlib import Path
from collections import Counter
ROOT=Path(__file__).resolve().parents[1]
REG=ROOT/"src/main/resources/eternia/registry"
words={w["key"]:w for w in json.loads((REG/"words.json").read_text())}
profiles=json.loads((REG/"legendary_profiles.json").read_text())["profiles"]
targets={"self","aimed","area","cone","allies","aimed_area"}
themes={"FIRE","ICE","LIGHTNING","WATER","EARTH","WIND","LIGHT","DARK","SOUND","TAO","PHYSICAL","NATURE"}
elements={"NONE","FIRE","WATER","ICE","WIND","EARTH","LIGHTNING","LIGHT","DARKNESS","SOUND","SPACE"}
ops={"damage","effect","self","push","fire","heal","selfheal","dash","blink","stamina","cleanse","shield","forget","gather","lift","freeze"}
native={"tao_in","tao_out","health_in","health_out","break_barrier","break_effects","appraise","fire_extend","fire_intensify","fire_quench","fire_spread"}
shapes={"CIRCLE","SPHERE","RING","PILLAR","BEAM","FLASH","DOME","SKY","MIRROR","WHITE_SKY","WHITE_MIRROR","WHITE_RING","THE_ONE"}
anchors={"caster","target","beam","reverse_beam","ahead"}
ids=set();groups=set();counts=Counter()
for key,p in profiles.items():
    assert p["sourceWord"] in words, (key,"unknown source Word")
    assert not words[p["sourceWord"]].get("rollable"), (key,"historical Word is in normal roll pool")
    assert p["visibility"]=="OPERATOR_PLAYTEST_ONLY", key
    for pack in p["packages"]:
        assert pack["id"] not in groups, pack["id"]
        groups.add(pack["id"])
        assert len(pack["skills"])>=3, pack["id"]
        for s in pack["skills"]:
            sid=s["id"]
            assert sid not in ids and sid.startswith("legend_"+key+"_"), sid
            ids.add(sid); counts[key]+=1
            assert s["status"]=="prototype" and s["target"] in targets and s["theme"] in themes, sid
            assert 0<=s["range"]<=48 and 0<=s["radius"]<=48, sid
            if "native" in s:
                assert s["native"] in native and s["target"]=="aimed" and not s["do"], sid
            else:
                assert s["do"], sid
                for op in s["do"]:
                    assert op[0] in ops, (sid,op)
                    if op[0]=="damage": assert op[2] in elements and s["target"] not in {"self","allies"}, (sid,op)
                    if op[0] in {"effect","self"}: assert op[1].startswith("minecraft:") and op[2]>0, (sid,op)
            assert s["visuals"], sid
            for v in s["visuals"]:
                assert v["kind"] in shapes and v["anchor"] in anchors and len(v["color"])==7 and v["color"].startswith("#"), (sid,v)
                int(v["color"][1:],16)
                assert 0.1<=v["size"]<=32 and 5<=v["life"]<=80 and 0<=v["length"]<=48, (sid,v)
print(f"{len(profiles)} isolated profiles; {len(groups)} ability families; {len(ids)} unique skills; {sum(len(s['visuals']) for p in profiles.values() for a in p['packages'] for s in a['skills'])} visual layers.")
print(" ".join(f"{k}:{n}" for k,n in counts.items()))
