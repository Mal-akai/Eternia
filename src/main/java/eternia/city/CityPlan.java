package eternia.city;

/** Immutable, seed-independent layout. The origin is the surviving Tower to Heaven. */
public final class CityPlan {
    private CityPlan(){}
    public static final int MIN=-96, MAX=95, SIDE=192, TILES=SIDE/16, LOTS=TILES*TILES, COLUMNS=SIDE*SIDE;
    public enum Lot { PLAZA, GUILD, MARKET, GRIBBLE, BANK, FORGE, LIBRARY, FARM, PARK, HOT_SPRING, TRAINING, HOME, VILLA, GARDEN, HARBOR, THEATRE, AQUARIUM, GUILD_YARD, INN, BAKERY, INFIRMARY }
    public static boolean inside(int x,int z){return x>=MIN&&x<=MAX&&z>=MIN&&z<=MAX;}
    public static int x(int column){return MIN+((column/256)%TILES)*16+column%16;}
    public static int z(int column){return MIN+(column/(256*TILES))*16+(column/16)%16;}
    public static int local(int n){return Math.floorMod(n,16);}
    public static Lot lot(int x,int z){
        int a=Math.floorDiv(x,16),b=Math.floorDiv(z,16);
        if(a>=-1&&a<=0&&b>=-1&&b<=0)return Lot.PLAZA;
        if(a==-2&&b==-1)return Lot.GUILD;
        if(a==-2&&b==-2)return Lot.GUILD_YARD;
        if(a==-2&&b==1)return Lot.INN;
        if(a==1&&b==-2)return Lot.BAKERY;
        if(a==1&&b==1)return Lot.INFIRMARY;
        if(a==1&&b==-1)return Lot.MARKET;
        if(a==1&&b==0)return Lot.GRIBBLE;
        if(a==-2&&b==0)return Lot.BANK;
        if(a==0&&b==1)return Lot.FORGE;
        if(a==-1&&b==1)return Lot.LIBRARY;
        if(a==0&&b==-2)return Lot.HOT_SPRING;
        if(a==-1&&b==-2)return Lot.TRAINING;
        if(a==5&&b==3)return Lot.AQUARIUM;
        if(a==5&&b>=-3&&b<=2)return Lot.HARBOR;
        if(a==-5&&b==-2)return Lot.THEATRE;
        if(a < -4||a > 3||b < -4||b > 3){
            if((a+b)%4==0)return Lot.GARDEN;
            if(a<=-5&&(b%2==0))return Lot.VILLA;
            if((b==-6||b==5)&&a%3==0)return Lot.FARM;
            return Lot.HOME;
        }
        if(b==3||b==-4)return (a&1)==0?Lot.FARM:Lot.PARK;
        if((a+b)%5==0)return Lot.PARK;
        return Lot.HOME;
    }
    /** Deterministic variety: a different silhouette and plaster palette per plot. */
    public static int homeStyle(int x,int z){return Math.floorMod(Math.floorDiv(x,16)*17+Math.floorDiv(z,16)*31,4);}
    public static boolean twoStoreys(int x,int z){return lot(x,z)==Lot.INN||lot(x,z)==Lot.VILLA||lot(x,z)==Lot.HOME&&(homeStyle(x,z)==1||homeStyle(x,z)==3);}
    public static String plaster(int x,int z){return switch(homeStyle(x,z)){case 1->"ochre_plaster";case 2->"rose_plaster";case 3->"sage_plaster";default->"ivory_plaster";};}
    public static boolean road(int x,int z){int a=local(x),b=local(z);return a<2||a>13||b<2||b>13;}
    /** West terraces rise toward the forest; the eastern waterfront descends to the basin.
     *  Every transition lies entirely within the four-wide road between building plots. */
    public static int grade(int x,int z){
        if(x<-82)return 6;
        if(x<-78)return 6-Math.min(3,x+82);
        if(x<-66)return 3;
        if(x<-62)return 3-Math.min(3,x+66);
        if(x<62)return 0;
        if(x<66)return -Math.min(3,x-61);
        if(x<78)return -3;
        if(x<82)return -3-Math.min(3,x-77);
        return -6;
    }
    public static boolean house(Lot l){return l==Lot.HOME||l==Lot.VILLA;}
    public static boolean water(int x,int z){return lot(x,z)==Lot.HARBOR&&x>=83&&x<=93&&z>=-46&&z<=45;}
    public static boolean pier(int x,int z){return water(x,z)&&(local(z)==7||local(z)==8||local(z)==9)&&x<=91;}
    /** Archival undercroft and staircase beneath the core library district. */
    public static boolean archive(int x,int z){return x>=-29&&x<=-3&&z>=18&&z<=38;}
    public static boolean grotto(int x,int z){return x>=-2&&x<=28&&z>=18&&z<=38;}
    public static boolean undercity(int x,int z){return archive(x,z)||grotto(x,z);}
    public static boolean stair(int x,int z){return x>=-6&&x<=-5&&z>=21&&z<=32;}
    public static int stairDepth(int z){return z-20;}
    public static boolean gate(int x,int z){return Math.abs(x)<=3||Math.abs(z)<=3;}
    public static boolean tower(int x,int z){return Math.abs(x)<=3&&Math.abs(z)<=3;}
    public static boolean warm(int x,int z){return (long)x*x+(long)z*z<=140L*140;}
    public static float warmth(int x,int z){double d=Math.hypot(x,z);return (float)Math.max(0,1-d/260);}
    public static String test(){
        if(!inside(0,0)||inside(96,0)||inside(0,-97)||x(0)!=MIN||z(0)!=MIN||x(COLUMNS-1)!=MAX||z(COLUMNS-1)!=MAX)throw new AssertionError("city bounds");
        boolean[] seen=new boolean[COLUMNS];
        for(int i=0;i<COLUMNS;i++){
            int x=x(i),z=z(i);
            if(!inside(x,z)||seen[(z-MIN)*SIDE+x-MIN])throw new AssertionError("column coverage");
            seen[(z-MIN)*SIDE+x-MIN]=true;
        }
        java.util.EnumMap<Lot,Integer> count=new java.util.EnumMap<>(Lot.class);
        for(int a=-TILES/2;a<TILES/2;a++)for(int b=-TILES/2;b<TILES/2;b++)count.merge(lot(a*16,b*16),1,Integer::sum);
        for(Lot l:new Lot[]{Lot.GUILD,Lot.MARKET,Lot.GRIBBLE,Lot.BANK,Lot.FORGE,Lot.LIBRARY,Lot.HOT_SPRING,Lot.TRAINING,Lot.GUILD_YARD,Lot.INN,Lot.BAKERY,Lot.INFIRMARY})if(count.getOrDefault(l,0)!=1)throw new AssertionError(l);
        if(!tower(0,0)||tower(0,-8)||!inside(0,-8)||warmth(0,0)!=1||warmth(300,0)!=0||warmth(100,0)>=warmth(0,0))throw new AssertionError("tower/arrival/climate");
        var styles=new java.util.HashSet<String>();int tall=0;
        for(int a=-TILES/2;a<TILES/2;a++)for(int b=-TILES/2;b<TILES/2;b++)if(house(lot(a*16,b*16))){styles.add(plaster(a*16,b*16));if(twoStoreys(a*16,b*16))tall++;}
        if(styles.size()!=4||tall==0||tall==count.get(Lot.HOME)+count.getOrDefault(Lot.VILLA,0))throw new AssertionError("architecture variety");
        int wet=0,bridges=0;
        for(int i=0;i<COLUMNS;i++){
            int x=x(i),z=z(i);
            if(x<MAX&&Math.abs(grade(x,z)-grade(x+1,z))>1)throw new AssertionError("steep street");
            if(!road(x,z)&&grade(x,z)!=grade(Math.floorDiv(x,16)*16+8,z))throw new AssertionError("uneven lot");
            if(water(x,z)){wet++;if(grade(x,z)!=-6)throw new AssertionError("basin height");}
            if(pier(x,z))bridges++;
        }
        if(wet<800||bridges<100||count.getOrDefault(Lot.THEATRE,0)!=1||count.getOrDefault(Lot.AQUARIUM,0)!=1)throw new AssertionError("waterfront/theatre");
        if(lot(-24,-24)!=Lot.GUILD_YARD||lot(-24,24)!=Lot.INN||lot(24,-24)!=Lot.BAKERY||lot(24,24)!=Lot.INFIRMARY||!twoStoreys(-24,24))throw new AssertionError("civic quarter");
        if(!archive(-6,32)||stairDepth(21)!=1||stairDepth(32)!=12||!stair(-5,21))throw new AssertionError("archive access");
        return "capital layout OK "+count+"; "+tall+" two-storey homes";
    }
    public static void main(String[] ignored){System.out.println(test());}
}
