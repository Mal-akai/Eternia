"""Static regression guard for the first 18 native-law paths."""
import json
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
data=json.loads((ROOT/'src/main/resources/eternia/registry/gift_paths.json').read_text())
paths=data['paths']
assert len(paths)==len({p['id'] for p in paths})==300
native=[p for p in paths if isinstance(p['skills'][0],dict)]
batch2={'path_push_mythic','path_pull_mythic','path_lift_mythic','path_hasten_mythic','path_gather_mythic','path_push_transcendent','path_pull_transcendent','path_lift_transcendent','path_sever_transcendent','path_hasten_transcendent'}
assert batch2 <= {p['id'] for p in native}
assert all(len(p['skills'])==5 and all(s.get('native') and s['id']==p['id']+'_'+str(i+1) and s['cost']>0 and s['cd']>0 for i,s in enumerate(p['skills'])) for p in native)
assert len(native)>=18
assert all(p['id'].endswith(('_mythic','_transcendent')) for p in native)
source=(ROOT/'src/main/java/eternia/unique/NextLaws.java').read_text()
assert all('"'+path+'"' in source for path in batch2)
print(f'{len(paths)} paths; {len(native)} native, {sum(len(p["skills"]) for p in native)} native skills')
rated=json.loads((ROOT/'src/main/resources/eternia/registry/power_rarities.json').read_text())['skills']
unrated=[s['id'] for p in paths for s in p['skills'] if isinstance(s,dict) and s['id'] not in rated]
assert not unrated,('no rarity in power_rarities.json',unrated)
