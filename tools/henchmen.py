"""Writes the eight henchmen of the bosses: models, paint, moves, names and a tag. python3 tools/henchmen.py. How they work: docs/BOSSES.md."""
from boss_kit import DATA, RES, Group, write
import henchmen_models as M

NAMES = dict(bouncer='Bouncer', paparazzo='Paparazzo', roadie='Roadie', lifeguard='Lifeguard', ice_breaker='Ice Breaker', understudy='Understudy', pit_boss='Pit Boss', stage_hand='Stage Hand')
def main():
    g = Group('henchmen')
    for id, build in M.ALL.items(): g.model('hench_' + id, build, ('idle', 'walk', 'strike', 'down', 'death', *(('trick',) if id != 'pit_boss' else tuple(f'roll{n}' for n in range(1, 7)))))
    write(RES / 'assets/eternia_henchmen/lang/en_us.json', {f'entity.eternia.hench_{k}': v for k, v in NAMES.items()})
    write(DATA / 'tags/entity_type/henchmen.json', {'replace': False, 'values': [f'eternia:hench_{k}' for k in NAMES]})

if __name__ == '__main__': main()
