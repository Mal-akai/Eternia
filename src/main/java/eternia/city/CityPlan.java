package eternia.city;

/** Immutable, seed-independent layout of Veyr. The origin is the surviving Tower to Heaven.
 *  North: the palace on its terrace, noble manors on both sides. Centre: guild, bank, shops and stalls round the plaza.
 *  West: homes. East: harbour. South: farms and leisure. City walls all round, with gates west, south and east. */
public final class CityPlan {
    private CityPlan(){}
    /** The walls' outer face. */
    public static final int MIN=-128, MAX=127;
    /** The ground is shaped this much further out, so that every gate can be walked through whatever the land looks like. */
    public static final int SKIRT=16, FIRST=MIN-SKIRT, SIDE=MAX+1+SKIRT-FIRST, TILES=SIDE/16, LOTS=TILES*TILES, COLUMNS=SIDE*SIDE;
    public enum Lot { PLAZA, GUILD, MARKET, GRIBBLE, BANK, FORGE, LIBRARY, FARM, PARK, HOT_SPRING, TRAINING, HOME, GARDEN, HARBOR, THEATRE, AQUARIUM, GUILD_YARD, INN, BAKERY, INFIRMARY,
        PALACE, ROYAL_GARDEN, MANOR, AVENUE, SHOP, STALLS, GREEN, WAREHOUSE, WINDMILL, STABLE, WALL, GATEHOUSE, OUTSIDE }
    public enum Shop { TAILOR, JEWELER, BOOKS, ARMS, FLORIST, FISH, POTTER, BUTCHER, MAPS, TOYS, TEA, LAMPS }
    public static boolean inside(int x,int z){return x>=MIN&&x<=MAX&&z>=MIN&&z<=MAX;}
    public static int x(int column){return FIRST+((column/256)%TILES)*16+column%16;}
    public static int z(int column){return FIRST+(column/(256*TILES))*16+(column/16)%16;}
    public static int local(int n){return Math.floorMod(n,16);}
    /** How far inside the walls' outer face a column lies. Negative outside. */
    public static int depth(int x,int z){return Math.min(Math.min(x-MIN,MAX-x),Math.min(z-MIN,MAX-z));}
    public static Lot lot(int x,int z){
        if(!inside(x,z))return Lot.OUTSIDE;
        int a=Math.floorDiv(x,16),b=Math.floorDiv(z,16);
        if(a==-8||a==7||b==-8||b==7)return (a==-8||a==7)&&(b==-1||b==0)||b==7&&(a==-1||a==0)?Lot.GATEHOUSE:Lot.WALL;
        if(b<=-4)return a<-3||a>2?Lot.MANOR:b<=-6?Lot.PALACE:Lot.ROYAL_GARDEN;
        if(a<-3)return b==-1&&a==-6||b==4&&a==-5?Lot.GREEN:b==2&&a==-6||b==6&&a==-4?Lot.PARK:b==5&&a==-7?Lot.GARDEN:Lot.HOME;
        if(a>4&&b<3)return Lot.HARBOR;
        if(a>2)return switch(b){
            case -3->a==3?Lot.GARDEN:Lot.WAREHOUSE;
            case -2->a==3?Lot.PARK:Lot.WAREHOUSE;
            case -1->a==3?Lot.GARDEN:Lot.WAREHOUSE;
            case 0->a==3?Lot.AQUARIUM:Lot.WAREHOUSE;
            case 1->a==3?Lot.GARDEN:Lot.PARK;
            case 2->a==3?Lot.PARK:Lot.WAREHOUSE;
            default->(a+b)%2==0?Lot.FARM:(a+b)%3==0?Lot.GARDEN:Lot.PARK;
        };
        return switch(b){
            case -3->a==-1||a==0?Lot.AVENUE:Lot.SHOP;
            case -2->a==-2?Lot.GUILD_YARD:a==-1||a==0?Lot.STALLS:a==1?Lot.BAKERY:Lot.SHOP;
            case -1->a==-2?Lot.GUILD:a==-1||a==0?Lot.PLAZA:a==1?Lot.MARKET:Lot.STALLS;
            case 0->a==-2?Lot.BANK:a==-1||a==0?Lot.PLAZA:a==1?Lot.GRIBBLE:Lot.STALLS;
            case 1->a==-2?Lot.INN:a==-1?Lot.LIBRARY:a==0?Lot.FORGE:a==1?Lot.INFIRMARY:Lot.SHOP;
            case 2->a==-1||a==0?Lot.STALLS:Lot.SHOP;
            case 3->a==-3?Lot.TRAINING:a==-2?Lot.THEATRE:a==1?Lot.HOT_SPRING:a==2?Lot.GARDEN:Lot.PARK;
            case 6->a==-1||a==0?Lot.STABLE:Lot.FARM;
            default->a==2&&b==5?Lot.WINDMILL:(a+b)%3==0?Lot.GARDEN:Lot.FARM;
        };
    }
    /** What a SHOP plot sells. Null elsewhere. */
    public static Shop shop(int x,int z){
        if(lot(x,z)!=Lot.SHOP)return null;
        int a=Math.floorDiv(x,16),b=Math.floorDiv(z,16),row=b==-3?0:b==-2?1:b==1?2:3;
        return Shop.values()[switch(row){case 0->a<0?a+3:a+1;case 1->a<0?4:5;case 2->a<0?6:7;default->8+(a<0?a+3:a+1);}];
    }
    /** Quarter turns clockwise of a building whose front would otherwise look north. Fronts look at the street or square they serve. */
    public static int turn(int x,int z){
        int a=Math.floorDiv(x,16),b=Math.floorDiv(z,16);
        return switch(lot(x,z)){
            case GUILD,BANK->1;
            case MARKET,GRIBBLE,WAREHOUSE->a==1?3:1;
            case HOME->Math.floorMod(b,2)==0?2:0;                      // two rows share a street, gardens back to back
            case SHOP->a==-3?1:a==2?3:b<0?2:0;
            case BAKERY,MANOR,PALACE->2;
            default->0;
        };
    }
    /** Plot-local coordinates before turning: b=0 is the front edge, a runs along it. */
    public static int across(int x,int z){int i=local(x),j=local(z);return switch(turn(x,z)){case 1->j;case 2->15-i;case 3->15-j;default->i;};}
    public static int along(int x,int z){int i=local(x),j=local(z);return switch(turn(x,z)){case 1->15-i;case 2->15-j;case 3->i;default->j;};}
    /** World x and z of a plot-local spot (a,b) on the plot that holds x,z. */
    public static int[] at(int x,int z,int a,int b){
        int ox=Math.floorDiv(x,16)*16,oz=Math.floorDiv(z,16)*16;
        return switch(turn(x,z)){case 1->new int[]{ox+15-b,oz+a};case 2->new int[]{ox+15-a,oz+15-b};case 3->new int[]{ox+b,oz+15-a};default->new int[]{ox+a,oz+b};};
    }
    /** The street tile in front of the door of whatever stands here: {x,z}. */
    public static int[] door(int x,int z){
        if(lot(x,z)==Lot.PALACE)return new int[]{0,-78};
        if(lot(x,z)==Lot.MANOR){int[] m=manor(x,z);return new int[]{m[0]+15,m[1]+30};}
        return at(x,z,7,1);
    }
    /** Where the person who works or lives here stands: {x,z}. Always free of furniture. */
    public static int[] station(int x,int z){
        return switch(lot(x,z)){
            case PALACE->new int[]{4,-101};
            case MANOR->{int[] m=manor(x,z);yield new int[]{m[0]+15,m[1]+12};}
            case FARM->at(x,z,3,3);
            case THEATRE->at(x,z,8,12);
            case SHOP->at(x,z,7,10);
            case STALLS->at(x,z,4,5);
            case GREEN,PARK->at(x,z,4,7);
            default->at(x,z,8,8);
        };
    }
    /** Inside STALLS, where the four sellers stand: {x,z} each. */
    public static int[][] stalls(int x,int z){return new int[][]{at(x,z,4,5),at(x,z,11,5),at(x,z,4,12),at(x,z,11,12)};}
    /** Sentry posts {x,z}: the three city gates, the palace gate and the palace steps. */
    public static final int[][] POSTS={{-119,-5},{-119,4},{118,-5},{118,4},{-6,118},{5,118},{-6,-52},{5,-52},{-7,-83},{6,-83}};
    /** North-west corner {x,z} of the 32x32 estate that holds this column. */
    public static int[] manor(int x,int z){return new int[]{Math.floorDiv(x-16,32)*32+16,Math.floorDiv(z-16,32)*32+16};}
    /** The Great House that has the estate which holds this column: Bastion and Measure beside the Crown, Hearth and Horizon next to the streets they serve. Ids are those of cast.json. */
    public static String court(int x,int z){
        int[] m=manor(x,z);boolean west=m[0]<0,inner=west?m[0]>=-80:m[0]<80,north=m[1]<-80;
        return north?inner?west?"bastion":"measure":west?"lantern":"arch":inner?west?"hearth":"anvil":west?"mercy":"horizon";
    }
    /** One plot of every building, for things that exist once per building: false on the other plots of the palace and the manors. */
    public static boolean anchor(int x,int z){
        int a=Math.floorDiv(x,16),b=Math.floorDiv(z,16);
        return switch(lot(x,z)){case PALACE->a==0&&b==-7;case MANOR->{int[] m=manor(x,z);yield a*16==m[0]&&b*16==m[1];}case ROYAL_GARDEN->a==0&&b==-5;default->true;};
    }
    /** Deterministic variety: a different silhouette and plaster palette per plot. */
    public static int homeStyle(int x,int z){return Math.floorMod(Math.floorDiv(x,16)*17+Math.floorDiv(z,16)*31,4);}
    public static boolean twoStoreys(int x,int z){return lot(x,z)==Lot.INN||lot(x,z)==Lot.MANOR||lot(x,z)==Lot.HOME&&(homeStyle(x,z)==1||homeStyle(x,z)==3);}
    public static String plaster(int x,int z){return switch(homeStyle(x,z)){case 1->"ochre_plaster";case 2->"rose_plaster";case 3->"sage_plaster";default->"ivory_plaster";};}
    public static boolean road(int x,int z){
        return switch(lot(x,z)){
            case OUTSIDE->false;
            case WALL,GATEHOUSE->depth(x,z)>=8||gate(x,z);
            case PALACE,ROYAL_GARDEN->x<-46||x>45||z<-110||z>-51;
            case HARBOR->x<82||x>109||(z<-46||z>45||z>=-2&&z<=1);
            case MANOR->{int p=Math.floorMod(x-16,32),q=Math.floorMod(z-16,32);yield p<2||p>29||q<2||q>29;}
            default->{int a=local(x),b=local(z);yield a<2||a>13||b<2||b>13;}
        };
    }
    /** Two terraces climb north to the palace, one climbs west to the hillside homes, the harbour lies lower.
     *  Every transition lies entirely within the four-wide road between building plots. */
    public static int grade(int x,int z){
        x=Math.clamp(x,MIN,MAX);z=Math.clamp(z,MIN,MAX);
        return Math.clamp(-46-z,0,3)+Math.clamp(-78-z,0,3)+Math.clamp(-78-x,0,3)-Math.clamp(x-77,0,3);
    }
    public static boolean house(Lot l){return l==Lot.HOME||l==Lot.MANOR;}
    /** The basin, cut in two by the causeway to the east gate. */
    public static boolean water(int x,int z){return lot(x,z)==Lot.HARBOR&&x>=84&&x<=108&&z>=-45&&z<=44&&(z<-5||z>4);}
    public static boolean pier(int x,int z){return water(x,z)&&x<=101&&(Math.abs(z+24)<=1||Math.abs(z-23)<=1);}
    /** Archival undercroft and staircase beneath the core library district. */
    public static boolean archive(int x,int z){return x>=-29&&x<=-3&&z>=18&&z<=38;}
    public static boolean grotto(int x,int z){return x>=-2&&x<=28&&z>=18&&z<=38;}
    public static boolean undercity(int x,int z){return archive(x,z)||grotto(x,z);}
    public static boolean stair(int x,int z){return x>=-6&&x<=-5&&z>=21&&z<=32;}
    public static int stairDepth(int z){return z-20;}
    /** The Quiet Door at the west end of the archive (docs/STORY.md), and the free floor in front of it. */
    public static boolean quietDoor(int x,int z){return x==-29&&z>=26&&z<=30;}
    public static boolean quietStep(int x,int z){return x>=-28&&x<=-25&&z>=25&&z<=31;}
    /** The openings through the city wall. */
    public static boolean gate(int x,int z){return z>=-4&&z<=3&&(x<-112||x>111)||x>=-4&&x<=3&&z>111;}
    public static boolean tower(int x,int z){return Math.abs(x)<=3&&Math.abs(z)<=3;}
    public static boolean warm(int x,int z){return (long)x*x+(long)z*z<=140L*140;}
    /** The city's warmth lifts cold air up to a mild day and never adds heat: spring in the plaza used to give everyone heatstroke. */
    public static float mild(float t,int x,int z){float up=Math.max(t,Math.min(.8f,t+1.4f*warmth(x,z)));return warm(x,z)?Math.max(.8f,up):up;}
    public static float warmth(int x,int z){double d=Math.hypot(x,z);return (float)Math.max(0,1-d/260);}
    /** The first Veyr (0.12 to 0.22), still standing in worlds that were made with it. */
    public static final class First {
        private First(){}
        public static final int MIN=-96, MAX=95;
        public static boolean inside(int x,int z){return x>=MIN&&x<=MAX&&z>=MIN&&z<=MAX;}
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
    }
    public static String test(){
        if(!inside(0,0)||inside(MAX+1,0)||inside(0,MIN-1)||x(0)!=FIRST||z(0)!=FIRST||x(COLUMNS-1)!=MAX+SKIRT||z(COLUMNS-1)!=MAX+SKIRT)throw new AssertionError("city bounds");
        boolean[] seen=new boolean[COLUMNS];
        for(int i=0;i<COLUMNS;i++){
            int x=x(i),z=z(i),k=(z-FIRST)*SIDE+x-FIRST;
            if(k<0||k>=COLUMNS||seen[k])throw new AssertionError("column coverage");
            seen[k]=true;
        }
        var count=new java.util.EnumMap<Lot,Integer>(Lot.class);
        var styles=new java.util.HashSet<String>();var shops=java.util.EnumSet.noneOf(Shop.class);int tall=0;
        for(int a=-8;a<8;a++)for(int b=-8;b<8;b++){
            int x=a*16,z=b*16;var l=lot(x,z);count.merge(l,1,Integer::sum);
            if(l==Lot.HOME){styles.add(plaster(x,z));if(twoStoreys(x,z))tall++;if(a>-4)throw new AssertionError("homes belong in the west");}
            if(l==Lot.SHOP&&!shops.add(shop(x,z)))throw new AssertionError("two shops of a kind");
            for(int i=0;i<16;i++)for(int j=0;j<16;j++){int[] w=at(x,z,across(x+i,z+j),along(x+i,z+j));if(w[0]!=x+i||w[1]!=z+j)throw new AssertionError("turned plot "+l);}
            if(house(l)||l==Lot.SHOP||l==Lot.GUILD){int[] d=door(x,z);if(!road(d[0],d[1]))throw new AssertionError("door of "+l+" at "+x+","+z+" has no street");}
        }
        for(Lot l:new Lot[]{Lot.GUILD,Lot.MARKET,Lot.GRIBBLE,Lot.BANK,Lot.FORGE,Lot.LIBRARY,Lot.HOT_SPRING,Lot.TRAINING,Lot.GUILD_YARD,Lot.INN,Lot.BAKERY,Lot.INFIRMARY,Lot.THEATRE,Lot.AQUARIUM,Lot.WINDMILL})if(count.getOrDefault(l,0)!=1)throw new AssertionError(l);
        if(count.get(Lot.PALACE)!=12||count.get(Lot.MANOR)!=32||count.get(Lot.GATEHOUSE)!=6||shops.size()!=Shop.values().length)throw new AssertionError("quarters "+count);
        if(styles.size()!=4||tall==0||tall==count.get(Lot.HOME))throw new AssertionError("architecture variety");
        if(!tower(0,0)||tower(0,-8)||warmth(0,0)!=1||warmth(300,0)!=0||warmth(100,0)>=warmth(0,0))throw new AssertionError("tower/arrival/climate");
        if(mild(-.5f,0,0)<.8f||mild(.95f,0,0)!=.95f||mild(-.5f,2000,0)!=-.5f)throw new AssertionError("Veyr is warm, never hotter than its land");
        int wet=0,bridges=0;
        for(int i=0;i<COLUMNS;i++){
            int x=x(i),z=z(i);
            if(Math.abs(grade(x,z)-grade(x+1,z))>1||Math.abs(grade(x,z)-grade(x,z+1))>1)throw new AssertionError("steep street");
            var l=lot(x,z);
            if(l!=Lot.WALL&&l!=Lot.OUTSIDE&&l!=Lot.PALACE&&l!=Lot.ROYAL_GARDEN&&!road(x,z)&&grade(x,z)!=grade(Math.floorDiv(x,16)*16+8,Math.floorDiv(z,16)*16+8))throw new AssertionError("uneven lot "+x+","+z);
            if(water(x,z)){wet++;if(grade(x,z)!=-3)throw new AssertionError("basin height");}
            if(pier(x,z))bridges++;
        }
        if(wet<800||bridges<100)throw new AssertionError("waterfront");
        // Everyone must be able to walk from the plaza to every gate and door by street.
        var street=new java.util.HashSet<Long>();var next=new java.util.ArrayDeque<int[]>();next.add(new int[]{0,-8});
        while(!next.isEmpty()){
            int[] c=next.poll();
            if(!inside(c[0],c[1])||!(road(c[0],c[1])||lot(c[0],c[1])==Lot.PLAZA)||!street.add((long)c[0]<<32|c[1]&0xffffffffL))continue;
            for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}})next.add(new int[]{c[0]+d[0],c[1]+d[1]});
        }
        for(int[] g:new int[][]{{MIN,0},{MAX,0},{0,MAX}})if(!street.contains((long)g[0]<<32|g[1]&0xffffffffL))throw new AssertionError("gate cut off");
        for(int a=-7;a<7;a++)for(int b=-7;b<7;b++)if(house(lot(a*16,b*16))){int[] d=door(a*16,b*16);if(!street.contains((long)d[0]<<32|d[1]&0xffffffffL))throw new AssertionError("home cut off");}
        if(!archive(-6,32)||stairDepth(21)!=1||stairDepth(32)!=12||!stair(-5,21))throw new AssertionError("archive access");
        return "capital layout OK "+count+"; "+tall+" two-storey homes";
    }
    public static void main(String[] ignored){System.out.println(test());}
}
