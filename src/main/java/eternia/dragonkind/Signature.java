package eternia.dragonkind;

/** Combat choices are independent of art aliases and use the configured breath power. */
enum Signature {
    PYRE("fire",4,1.35f), ECLIPSE("decay",5,.82f), WHITEOUT("frost",4,.88f),
    CYCLONE("gust",6,.8f), DAWN("radiance",5,.95f), FAULT("quake",5,1.2f),
    UNDERTOW("water",6,.9f), ARC("lightning",6,1.16f), CLAP("thunder",5,1.15f),
    ETCH("acid",4,.92f), MIRAGE("psychic",5,.78f), BLOOM("poison",5,.84f);
    final String power;
    final int radius;
    final float strength;
    Signature(String power,int radius,float strength){
        this.power=power;this.radius=radius;this.strength=strength;
    }
    static Signature of(String power){
        for(var ability:values())if(ability.power.equals(power))return ability;
        throw new IllegalArgumentException(power);
    }
    int interval(int age,boolean desperate){return (desperate?160:300)-age*20;}
    boolean ready(double distance,boolean grouped,boolean vulnerable,boolean airborne,boolean wounded){
        if(distance>32)return false;
        return grouped||switch(this){
            case PYRE,WHITEOUT,ETCH,BLOOM -> distance<16||vulnerable;
            case CYCLONE,CLAP -> distance<=10;
            case FAULT,UNDERTOW -> airborne||distance<14;
            case DAWN,ECLIPSE -> wounded||distance<18;
            case ARC,MIRAGE -> distance>6||vulnerable;
        };
    }
}
