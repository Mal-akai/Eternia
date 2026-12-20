package eternia.dragonkind;

enum Ascension {
    SUN("inferno","Falling Sun",Signature.PYRE,40,0xff6926,"pyro/flame_beam_impact"),
    WINTER("glacial","Winter Crown",Signature.WHITEOUT,36,0x92faff,"arbiter/seal_shatter"),
    MOUNTAIN("earth","Worldbreaker",Signature.FAULT,38,0xffb657,"graviton/mass_land"),
    SKY("tempest","Sky Prison",Signature.CYCLONE,38,0x72ffde,"graviton/weightless_cast"),
    GRACE("light","Dawn of Avalon",Signature.DAWN,48,0xffed96,"celestial/constellation_finisher"),
    NIGHT("withered","Black Horizon",Signature.ECLIPSE,32,0xad65ff,"graviton/horizon_collapse"),
    TIDE("water","Abyssal Tide",Signature.UNDERTOW,36,0x43cdff,"graviton/sheet_release"),
    BOLT("lightning","Heaven's Lance",Signature.ARC,44,0xfff773,"stormcaller/tesla_ignite"),
    ROAR("thunder","King's Roar",Signature.CLAP,48,0xc3b6ff,"arbiter/court_collapse"),
    VENOM("acid","Vitriol Rain",Signature.ETCH,36,0xbfff38,"graviton/dense_release"),
    MIND("psychic","Still World",Signature.MIRAGE,32,0xff77e5,"chrono/stasis_key_release"),
    PLAGUE("poison","Deathbloom",Signature.BLOOM,40,0x5bee72,"graviton/well_open");

    final String id,name,sound;
    final Signature art;
    final int radius,color;
    Ascension(String id,String name,Signature art,int radius,int color,String sound){
        this.id=id;this.name=name;this.art=art;this.radius=radius;this.color=color;this.sound=sound;
    }
    static Ascension of(String id){
        for(var a:values())if(a.id.equals(id))return a;
        return null;
    }
    static final int WINDUP=24,DELAY=14,COOLDOWN=320;
    static final class Cast {
        int hold,remaining;
        boolean released=true;
        // 1 gathers, 2 releases, 3 resolves the second strike.
        int tick(boolean gesture,boolean ready){
            if(!gesture){hold=0;released=true;}
            if(remaining>0)return --remaining==0?3:0;
            if(!ready||!gesture||!released)return 0;
            if(++hold<WINDUP)return 1;
            released=false;remaining=DELAY;hold=0;return 2;
        }
    }
}
