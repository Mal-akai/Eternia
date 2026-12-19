package eternia.artisans;

enum Formula {
    EMBER("Ember","Fire","Project",20,40,0xfffd9050),
    TIDE("Deep Breath","Water","Envelop",20,200,0xff5bc4ef),
    STONE("Stone Skin","Earth","Bind",35,400,0xffe8b06e),
    GALE("Tailwind","Air","Propel",15,140,0xff97efc9),
    LAMP("Far Sight","Light","Reveal",30,300,0xffffe09a),
    FROST("Rime","Ice","Arrest",24,100,0xff92d8ff),
    CHORD("Resonance","Sound","Pulse",18,60,0xffdfafff);
    final String title,element,command;
    final int cost,delay,color;
    Formula(String title,String element,String command,int cost,int delay,int color){
        this.title=title;this.element=element;this.command=command;
        this.cost=cost;this.delay=delay;this.color=color;
    }
    int bit(){return 1<<ordinal();}
    static Formula next(int mask,int selected){
        var all=values();
        for(int i=1;i<=all.length;i++){
            var f=all[Math.floorMod(selected+i,all.length)];
            if((mask&f.bit())!=0)return f;
        }
        return null;
    }
    static int inkFor(int level){return 1+(level-1)/2;}
    static int rank(int casts){return casts>=60?3:casts>=15?2:1;}
}
