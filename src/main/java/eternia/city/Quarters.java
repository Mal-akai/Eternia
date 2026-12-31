package eternia.city;

import eternia.building.Building;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;

/** Everything in Veyr that is larger or stranger than one house: walls, palace, manors, streets, market, harbour.
 *  Like the rest of the city it is drawn one column at a time, so each method decides from its coordinates alone what stands there. */
final class Quarters {
    private Quarters(){}
    private static final int FLAGS=Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE|Block.UPDATE_SKIP_ON_PLACE;
    private static final Direction N=Direction.NORTH,E=Direction.EAST,S=Direction.SOUTH,W=Direction.WEST;

    /** One column of the city. X and Z are city coordinates, height 0 is the street. */
    static final class Pen {
        final ServerLevel l; final int wx,y,wz,X,Z; private final int turn;
        Pen(ServerLevel l,int wx,int y,int wz,int X,int Z){this.l=l;this.wx=wx;this.y=y;this.wz=wz;this.X=X;this.Z=Z;turn=CityPlan.turn(X,Z);}
        Direction dir(Direction d){for(int i=0;i<turn;i++)d=d.getClockWise();return d;}
        void put(int h,BlockState s){l.setBlock(new BlockPos(wx,y+h,wz),s,FLAGS);}
        void put(int h,Block b){put(h,b.defaultBlockState());}
        void put(int h,String id){put(h,Building.block(id));}
        void put(int h,String id,Direction d){put(h,Building.facing(id,d));}
        void put(int h,Block b,Direction d){put(h,b.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,d));}
        void fill(int from,int to,String id){for(int h=from;h<=to;h++)put(h,id);}
        void fill(int from,int to,Block b){for(int h=from;h<=to;h++)put(h,b);}
        void leaves(int h,Block b){put(h,b.defaultBlockState().setValue(LeavesBlock.PERSISTENT,true));}
        void plaque(int h,Direction face,String... lines){
            put(h,Blocks.SPRUCE_WALL_SIGN,face);
            if(l.getBlockEntity(new BlockPos(wx,y+h,wz)) instanceof net.minecraft.world.level.block.entity.SignBlockEntity sign){
                java.util.List<net.minecraft.network.chat.Component> messages=new java.util.ArrayList<>();
                for(int n=0;n<4;n++)messages.add(net.minecraft.network.chat.Component.literal(n<lines.length?lines[n]:""));
                var text=new net.minecraft.world.level.block.entity.SignText(messages,messages,net.minecraft.world.item.DyeColor.BLACK,false);
                sign.setText(text,net.minecraft.world.level.block.entity.SignTextSlot.FRONT);sign.setWaxed(true);sign.setChanged();
            }
        }
        void plant(int h,String id){Capital.plant(l,wx,y+h,wz,id);}
        void bed(int h,String color,boolean head,Direction towards){Capital.bed(l,wx,y+h,wz,color,head,towards);}
        int hash(int n){return Math.floorMod(X*73856093^Z*19349663,n);}
        /** The same for a whole 16x16 plot. */
        int plot(int n){return Math.floorMod(Math.floorDiv(X,16)*17+Math.floorDiv(Z,16)*31,n);}
    }

    /** @return true if the column is finished; false leaves a plain house, park or public building to Capital. */
    static boolean draw(Pen p,CityPlan.Lot lot,boolean road){
        if(lot==CityPlan.Lot.PLAZA)return false;
        if(lot==CityPlan.Lot.WALL||lot==CityPlan.Lot.GATEHOUSE){wall(p,road);return true;}
        if(road){street(p,lot);return true;}
        switch(lot){
            case PALACE,ROYAL_GARDEN->royal(p);
            case MANOR->manor(p);
            case AVENUE->avenue(p);
            case STALLS->stalls(p);
            case GREEN->green(p);
            case HARBOR->harbor(p);
            case STABLE->stable(p);
            case WINDMILL->windmill(p);
            default->{return false;}
        }
        return true;
    }

    // ---- land outside -------------------------------------------------------------------------------------------

    static boolean ground(ServerLevel l,BlockPos at){var s=l.getBlockState(at);return !s.is(BlockTags.LEAVES)&&!s.is(BlockTags.LOGS)&&s.isCollisionShapeFullBlock(l,at);}
    /** Lets the land outside climb or fall one block per step from the foot of the walls, so no gate opens onto a cliff. */
    static void outskirts(Pen p){
        int d=-CityPlan.depth(p.X,p.Z),room=d-1;
        var at=new BlockPos.MutableBlockPos();
        int surface=p.l.getHeight(Heightmap.Types.WORLD_SURFACE,p.wx,p.wz),ground=p.l.getHeight(Heightmap.Types.OCEAN_FLOOR,p.wx,p.wz)-1;
        while(ground>p.l.getMinY()&&!ground(p.l,at.set(p.wx,ground,p.wz)))ground--;
        boolean path=p.Z>=-4&&p.Z<=3||p.X>=-4&&p.X<=3&&p.Z>0;
        int top=Math.clamp(ground,p.y-room,p.y+room);
        boolean open=p.Z>=-10&&p.Z<=9||p.X>=-10&&p.X<=9&&p.Z>0;               // no trees right before a gate
        if(top<ground||open){
            for(int h=top+1;h<surface;h++)if(!p.l.getBlockState(at.set(p.wx,h,p.wz)).is(Blocks.WATER)||top<ground)p.put(h-p.y,Blocks.AIR);
        }
        for(int h=ground+1;h<top;h++)p.put(h-p.y,h<top-3?Blocks.STONE:Blocks.DIRT);
        boolean wet=p.l.getBlockState(at.set(p.wx,top+1,p.wz)).is(Blocks.WATER);
        if(path)p.put(top-p.y,p.hash(5)==0?Blocks.COBBLESTONE:Blocks.GRAVEL);
        else if(top!=ground)p.put(top-p.y,wet?Blocks.SAND:Blocks.GRASS_BLOCK);
        if(path&&!wet&&(p.X==-4||p.X==3||p.Z==-4||p.Z==3)&&d%6==3){p.put(top-p.y+1,"bronze_lamp_post");p.put(top-p.y+2,"bronze_street_lamp");}
    }

    // ---- walls --------------------------------------------------------------------------------------------------

    static final int WALK=10;
    /** Mirrored city coordinate: 0 beside the middle line on both sides, 127 at the walls' outer face. */
    private static int mirror(int v){return v<0?-1-v:v;}
    private static void wall(Pen p,boolean road){
        int u=mirror(p.X),w=mirror(p.Z),depth=127-Math.max(u,w),along=Math.min(u,w);
        boolean northSouth=w>=u;                                             // this stretch looks north or south
        Direction in=northSouth?(p.Z<0?S:N):(p.X<0?E:W),side=northSouth?(p.X<0?E:W):(p.Z<0?S:N);   // side: towards the middle of the stretch
        boolean gated=!(northSouth&&p.Z<0);
        if(u>=117&&w>=117){tower(p,u-117,w-117,10,15,true,p.Z<0?S:N,p.X<0?E:W);return;}
        if(gated&&along>=4&&along<=12&&depth<=8){tower(p,along-4,depth,8,19,false,in,side);return;}
        for(int c=32;c<=96;c+=32)if(Math.abs(along-c)<=4&&depth<=8){tower(p,along-c+4,depth,8,15,false,in,side);return;}
        boolean gate=gated&&along<=3&&depth<=7;
        if(depth<=5&&(depth>0||gate)||gate&&depth<=7){
            p.put(0,gate?"veyr_mosaic":"veyr_ashlar");
            int arch=along==3?6:7;
            for(int h=gate?arch:1;h<=WALK;h++)p.put(h,h==WALK&&depth>=2&&depth<=4?"veyr_limestone":h==WALK-1&&!gate?"veyr_frieze":h<=3||h==WALK||p.hash(7)==0?"veyr_ashlar":"veyr_limestone");
            if(gate&&depth==2)for(int h=5;h<arch;h++)p.put(h,"bronze_railing",in);
            if(depth==(gate?0:1)){p.put(WALK+1,"veyr_ashlar");if(along%4<2)p.put(WALK+2,"veyr_limestone");if(gate)p.put(WALK+1,"gilded_marble");}
            if(depth==(gate?7:5))p.put(WALK+1,"limestone_balustrade",in);
            if(depth>=2&&depth<=4)step(p,WALK+1);
            return;
        }
        if(depth==0){                                                         // battered foot and buttresses
            p.put(0,"veyr_ashlar");
            p.fill(1,along%8==4?WALK-2:2,"veyr_ashlar");
            if(along%8==4)p.put(WALK-1,"limestone_cornice",in.getOpposite());
            return;
        }
        if(road){
            p.put(0,depth==8||p.hash(4)==0?"veyr_limestone":"veyr_ashlar");
            if(depth==8&&along==14&&gated)lamp(p,1);
            if(depth==11&&along<=9)p.put(0,"veyr_mosaic");
            step(p,1);
            return;
        }
        // A garden strip at the foot of the wall.
        p.put(0,Blocks.GRASS_BLOCK);
        if(gated&&along<16)return;
        if(depth==6){
            if(along%8==4){p.put(1,"limestone_column_base");p.fill(2,WALK-2,"limestone_column");p.put(WALK-1,"limestone_column_capital");}
            else if(along%8==0&&along%32!=0)p.put(6,"harbor_banner",in);
            else if(p.hash(3)!=0)p.plant(1,Capital.gardenPlant(p.X,p.Z));
        }else switch(along%16){
            case 0->lamp(p,1);
            case 4->p.put(1,"cedar_bench",in);
            case 8->cypress(p,6);
            case 12->{p.put(1,"stone_planter");p.plant(2,"hibiscus");}
            default->{if(p.hash(3)==0)p.plant(1,Capital.gardenPlant(p.X,p.Z));}
        }
    }
    /** A hollow square tower: a door to the street, a ladder to the walkway, and openings where the walkway passes through.
     *  i runs along the wall and j inwards. At a corner both run outwards instead. */
    private static void tower(Pen p,int i,int j,int size,int height,boolean corner,Direction in,Direction side){
        p.put(0,"veyr_ashlar");
        boolean shell=i==0||j==0||i==size||j==size;
        int mid=size/2;
        for(int h=1;h<=height;h++){
            if(!shell){if(h==WALK||h==height)p.put(h,"veyr_limestone");continue;}
            boolean door=(corner?i==0&&j==2:j==size&&i==mid)&&h<=2;
            boolean pass=h>WALK&&h<=WALK+3&&(corner?(i==0&&j>=6&&j<=8||j==0&&i>=6&&i<=8):(i==0||i==size)&&j>=2&&j<=4);
            boolean slit=(i==mid||j==mid)&&(h==5||h==6||h==WALK+2||h==WALK+3);
            if(door||pass)continue;
            boolean edge=(i==0||i==size)&&(j==0||j==size);
            if(slit){p.put(h,Blocks.GLASS);continue;}
            p.put(h,h==WALK||h==height-1?"veyr_frieze":h<=3||edge||p.hash(9)==h%9?"veyr_ashlar":"veyr_limestone");
        }
        // ladder against the outer face, from the floor through the walkway
        boolean ladder=corner?i==mid&&j==size-1:i==mid&&j==1;
        if(ladder)for(int h=1;h<=WALK;h++)p.put(h,Blocks.LADDER,in);
        if(!shell&&(i==1||i==size-1)&&j==size-1&&!corner){p.put(1,"harbor_barrels",in);p.put(WALK+1,"bronze_brazier");}
        if(!shell&&i==mid&&j==mid)p.put(WALK-1,"bronze_pendant");
        // roof: overhanging crown and a steep tiled cap
        int d=Math.min(Math.min(i,size-i),Math.min(j,size-j));
        if(shell)p.put(height+1,"veyr_ashlar");
        if(d<=size/2){
            int h=height+1+d*2;
            if(d>0)p.fill(h-1,h,"azure_roof_tile");
            else p.put(h+1,((i+j)&1)==0?"veyr_limestone":"limestone_balustrade");
            if(d==size/2){p.put(h+1,"gilded_marble");p.put(h+2,"bronze_pole");p.put(h+3,"royal_banner",in);}
        }
    }
    private static void cypress(Pen p,int height){
        p.put(0,Blocks.GRASS_BLOCK);p.put(1,Blocks.SPRUCE_LOG);
        for(int h=2;h<=height;h++)p.leaves(h,Blocks.SPRUCE_LEAVES);
    }
    private static void lamp(Pen p,int h){p.put(h,"bronze_lamp_post");p.put(h+1,"bronze_pole");p.put(h+2,"bronze_street_lamp");}

    // ---- streets ------------------------------------------------------------------------------------------------

    /** Where the city climbs a terrace, a stair replaces the jump. True if this column is one. */
    static boolean step(Pen p,int h){
        int g=CityPlan.grade(p.X,p.Z);
        for(Direction d:new Direction[]{N,S,E,W})if(CityPlan.grade(p.X+d.getStepX(),p.Z+d.getStepZ())==g+1){p.put(h,Blocks.SMOOTH_SANDSTONE_STAIRS,d);return true;}
        return false;
    }
    private static void street(Pen p,CityPlan.Lot lot){
        int i=CityPlan.local(p.X),j=CityPlan.local(p.Z),r=p.hash(12);
        boolean main=p.X>=-2&&p.X<=1||p.Z>=-2&&p.Z<=1;
        switch(lot){
            case PALACE,ROYAL_GARDEN,MANOR->p.put(0,r<2?"veyr_limestone":r<3?"gilded_marble":"royal_marble");
            case HOME,GREEN->p.put(0,main?Building.block("veyr_ashlar"):r<6?Blocks.MUD_BRICKS:r<9?Blocks.BRICKS:Building.block("veyr_ashlar"));
            case FARM,STABLE,WINDMILL->p.put(0,main?Building.block("veyr_ashlar"):r<7?Blocks.PACKED_MUD:r<10?Blocks.GRAVEL:Blocks.MUD_BRICKS);
            case HARBOR,WAREHOUSE->p.put(0,r<4?Blocks.SMOOTH_SANDSTONE:Building.block("veyr_ashlar"));
            default->p.put(0,main&&(p.X+p.Z&3)==0?"veyr_mosaic":r<4?"veyr_limestone":"veyr_ashlar");
        }
        if(step(p,1))return;
        if(CityPlan.lot(p.X,p.Z)==CityPlan.Lot.HOME&&washing(p))return;
        if((i==1||i==14)&&(j==1||j==14)){if(i==1&&j==1||i==14&&j==14)lamp(p,1);return;}
        // Furniture stands on the outer lanes, never in front of a door, so the middle of every street stays clear.
        boolean northSouth=(i==1||i==14)&&(j==4||j==11),eastWest=(j==1||j==14)&&(i==4||i==11);
        if(!northSouth&&!eastWest)return;
        Direction in=northSouth?(i==1?W:E):(j==1?N:S);                    // towards the middle of the street
        int k=Math.floorMod(p.X*7+p.Z*13,6);
        switch(lot){
            case MANOR,PALACE,ROYAL_GARDEN->{if(k<3){p.put(1,"trimmed_hedge");if(k==0)p.put(2,"trimmed_hedge");}else if(k<5){p.put(1,"stone_planter");p.plant(2,k==3?"young_cypress":"white_jasmine");}}
            case HOME,GREEN->{
                if(k==0)p.put(1,"cedar_bench",in);
                else if(k==1){p.put(1,"ceramic_flower_box",in);p.plant(2,"lavender");}
                else if(k==2)p.put(1,"clay_amphora");
                else if(k==3){p.put(1,"stone_planter");p.plant(2,"bougainvillea");}
            }
            case HARBOR,WAREHOUSE->{if(k<2)p.put(1,"harbor_barrels",in);else if(k==2)p.put(1,"fish_crate");}
            case FARM,STABLE,WINDMILL->{if(k==0)p.put(1,Blocks.HAY_BLOCK);else if(k==1)p.put(1,"garden_crate");}
            default->{
                if(k==0)p.put(1,"cedar_bench",in);
                else if(k<3){p.put(1,"stone_planter");p.plant(2,k==1?"hibiscus":"olive_shrub");}
                else if(k==3)p.put(1,p.hash(2)==0?"apple_crate":"garden_crate");
            }
        }
    }
    /** Clothes drying on a line between two low houses. */
    private static boolean washing(Pen p){
        if(CityPlan.local(p.Z)!=8)return false;
        int i=CityPlan.local(p.X),west=i<2?p.X-16:p.X,east=i<2?p.X:p.X+16;
        if(i>=2&&i<14||CityPlan.lot(west,p.Z)!=CityPlan.Lot.HOME||CityPlan.lot(east,p.Z)!=CityPlan.Lot.HOME||CityPlan.twoStoreys(west,p.Z)||CityPlan.twoStoreys(east,p.Z)||CityPlan.grade(west,p.Z)!=CityPlan.grade(east,p.Z))return false;
        p.put(4,"washing_line",N);return true;
    }

    // ---- centre -------------------------------------------------------------------------------------------------

    static void plaza(Pen p){
        int u=mirror(p.X),w=mirror(p.Z);double r=Math.hypot(p.X,p.Z);
        if(r>=5&&r<6.2)p.put(0,"gilded_marble");else if(u<=1||w<=1)p.put(0,"veyr_limestone");
        if(u==14&&w==14){lamp(p,1);return;}
        if(u==9&&w==9){p.put(1,"royal_marble");p.put(2,"marble_knight_base",p.Z<0?N:S);p.put(3,"marble_knight",p.Z<0?N:S);return;}
        if(Math.max(Math.abs(u-9),Math.abs(w-9))==1){p.put(1,"trimmed_hedge");return;}
        if(u==13&&(w==5||w==11)||w==13&&(u==5||u==11)){p.put(1,"stone_planter");p.plant(2,w==5||u==5?"young_cypress":"hibiscus");return;}
        if(u==13&&w>=7&&w<=9)p.put(1,"cedar_bench",p.X<0?E:W);
        if(w==13&&u>=7&&u<=9)p.put(1,"cedar_bench",p.Z<0?S:N);
        if(u==4&&w==4){p.put(1,"gilded_marble");p.put(2,"bronze_brazier");}
    }
    /** From the plaza to the palace gate: knights, hedges and flower beds. */
    private static void avenue(Pen p){
        int u=mirror(p.X),j=CityPlan.local(p.Z);
        p.put(0,u<=5?(u==5?"gilded_marble":"royal_marble"):"veyr_limestone");
        if(u==8&&(j==4||j==11)){p.put(1,"royal_marble");p.put(2,"marble_knight_base",p.X<0?E:W);p.put(3,"marble_knight",p.X<0?E:W);return;}
        if(u==7&&j==8){lamp(p,1);return;}
        if(u<9)return;
        boolean rim=u==9||u==13||j==2||j==13;
        if(rim){p.put(0,Blocks.GRASS_BLOCK);p.put(1,"trimmed_hedge");}
        else if(u==11&&(j==5||j==10))cypress(p,7);
        else{p.put(0,Blocks.GRASS_BLOCK);p.plant(1,j<8?"lavender":"white_jasmine");}
    }
    private static final String[] AWNINGS={"striped_awning","crimson_awning","golden_awning","green_awning"},CRATES={"apple_crate","garden_crate","bread_crate","fish_crate"};
    /** Four market stalls round a small square. */
    private static void stalls(Pen p){
        int i=CityPlan.local(p.X),j=CityPlan.local(p.Z);
        boolean aisle=p.X>=-5&&p.X<=4;                                       // the avenue runs on through the middle of the northern and southern markets
        p.put(0,(i+j)%5==0?"veyr_mosaic":"veyr_ashlar");
        int a=i<8?i-2:i-9,b=j<8?j-3:j-10;
        if((i==7||i==8)&&j==8&&!aisle){if(i==7)lamp(p,1);else{p.put(1,"stone_planter");p.plant(2,"hibiscus");}return;}
        if(a<0||a>4||b<0||b>3)return;
        int kind=Math.floorMod(p.plot(16)+(i<8?0:1)+(j<8?0:2),4);
        p.put(4,AWNINGS[kind],b<2?N:S);
        if((a==0||a==4)&&(b==0||b==3))p.fill(1,3,Blocks.SPRUCE_FENCE);
        else if(b==0){p.put(1,"cedar_counter",N);p.put(2,a==2?"clay_amphora":CRATES[(kind+a)%4]);}
        else if(b==3&&a!=2)p.put(1,CRATES[(kind+a)%4]);
        if(a==2&&b==1)p.put(3,"bronze_pendant");
    }
    /** Shop goods, signs over the doors and the small things on and round ordinary buildings. a and b as CityPlan.across and along. */
    static void trim(Pen p,CityPlan.Lot lot,int a,int b,boolean tall,int top){
        Direction front=p.dir(N);
        if(lot==CityPlan.Lot.HOME){
            if(b==3&&(a==4||a==11)&&!tall){p.put(1,"ceramic_flower_box",front);p.plant(2,p.plot(2)==0?"bougainvillea":"lavender");}
            if(a==11&&b==11)for(int h=top;h<=top+4;h++)p.put(h,h==top+4?Building.block("clay_amphora"):Blocks.BRICKS);
            if(b==14||b==1)return;
        }
        if(lot==CityPlan.Lot.WAREHOUSE){
            if(b==3&&(a==5||a==10))p.put(3,"harbor_banner",front);
            if((a==4||a==11)&&b>=5&&b<=11&&b!=8||b==11&&a>=5&&a<=10){
                int k=p.hash(5);p.put(1,k<3?"harbor_barrels":CRATES[k==3?3:1]);
                if(k<2&&b==11)p.put(2,k==0?"harbor_barrels":"fish_crate");
            }
        }
        if(lot!=CityPlan.Lot.SHOP)return;
        var kind=CityPlan.shop(p.X,p.Z);
        if(b==3&&a>=4&&a<=11)p.put(4,AWNINGS[kind.ordinal()%4],front);
        if(b==3&&(a==4||a==11)){p.put(1,"stone_planter");p.plant(2,"olive_shrub");}
        if(b==8&&a>=5&&a<=9)p.put(1,"cedar_counter",front);
        if(b==8&&a==6)p.put(2,switch(kind){case BOOKS,MAPS->"stacked_books";case FISH->"fish_crate";case BUTCHER->"bread_crate";default->"clay_amphora";});
        Object[] goods=switch(kind){
            case TAILOR->new Object[]{Blocks.LOOM,wool("red"),wool("white"),wool("cyan")};
            case JEWELER->new Object[]{Blocks.AMETHYST_BLOCK,"gilded_marble","cedar_counter",Blocks.AMETHYST_BLOCK};
            case BOOKS->new Object[]{Blocks.BOOKSHELF,Blocks.BOOKSHELF,"cedar_table",Blocks.BOOKSHELF};
            case ARMS->new Object[]{Blocks.GRINDSTONE,Blocks.TARGET,Blocks.SMITHING_TABLE,Blocks.HAY_BLOCK};
            case FLORIST->new Object[]{"stone_planter","stone_planter","stone_planter","stone_planter"};
            case FISH->new Object[]{"fish_crate","fish_crate","harbor_barrels","fish_crate"};
            case POTTER->new Object[]{"clay_amphora","cedar_table","clay_amphora","clay_amphora"};
            case BUTCHER->new Object[]{Blocks.SMOKER,"bread_crate",Blocks.HAY_BLOCK,"apple_crate"};
            case MAPS->new Object[]{Blocks.CARTOGRAPHY_TABLE,Blocks.BOOKSHELF,"cedar_table","harbor_barrels"};
            case TOYS->new Object[]{Blocks.NOTE_BLOCK,wool("yellow"),wool("lime"),wool("red")};
            case TEA->new Object[]{"cedar_counter","clay_amphora","garden_crate","cedar_counter"};
            case LAMPS->new Object[]{"bronze_brazier","cedar_table","bronze_brazier","cedar_table"};
        };
        boolean back=b==11&&a>=4&&a<=11,sides=(a==4||a==11)&&(b==6||b==9);
        if(back||sides){
            Object g=goods[back?a%4:b==6?1:2];
            if(g instanceof String id)p.put(1,TURNING.contains(id)?Building.facing(id,front):Building.block(id).defaultBlockState());else p.put(1,(Block)g);
            if(kind==CityPlan.Shop.FLORIST)p.plant(2,Capital.gardenPlant(p.X,p.Z));
            if("cedar_table".equals(g))p.put(2,kind==CityPlan.Shop.LAMPS?"bronze_street_lamp":kind==CityPlan.Shop.POTTER?"clay_amphora":"stacked_books");
            else if(kind==CityPlan.Shop.TAILOR&&a%4>0&&back)p.put(2,wool(a%2==0?"yellow":"light_blue"));
        }
        if(kind==CityPlan.Shop.LAMPS&&b==6&&(a==6||a==9))p.put(5,"bronze_pendant");
    }
    private static final java.util.Set<String> TURNING=java.util.Set.of("cedar_counter","harbor_barrels");
    /** The names of dyed blocks have changed between versions, so they are looked up. */
    private static Block wool(String color){
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(net.minecraft.resources.Identifier.fromNamespaceAndPath("minecraft",color+"_wool")).orElse(Building.block("ivory_plaster"));
    }

    // ---- homes, farms and harbour -------------------------------------------------------------------------------

    /** A village green: a roofed well, a shade tree, benches and washing. */
    private static void green(Pen p){
        int i=CityPlan.local(p.X),j=CityPlan.local(p.Z);
        p.put(0,Blocks.GRASS_BLOCK);
        if(i>=5&&i<=10&&j>=5&&j<=10){
            p.put(0,"veyr_ashlar");
            boolean rim=i==6||i==9||j==6||j==9;
            if(i>=6&&i<=9&&j>=6&&j<=9){
                if(rim){p.put(1,"veyr_ashlar");if((i==6||i==9)&&(j==6||j==9)){p.fill(2,3,Blocks.SPRUCE_FENCE);}}
                else{p.put(-1,Blocks.STONE);p.put(0,Blocks.WATER);}
                p.put(4,"terracotta_roof_slope",i<8?E:W);if(i==7||i==8)p.put(5,"terracotta_roof_ridge",N);
            }
            return;
        }
        int dx=i-12,dz=j-3;
        if(dx==0&&dz==0)p.fill(1,5,Blocks.OAK_LOG);
        for(int h=4;h<=7;h++)if(dx*dx+dz*dz<=(h<6?5:h==6?2:1)&&(dx!=0||dz!=0||h>5))p.leaves(h,Blocks.OAK_LEAVES);
        if(j==13&&(i==3||i==9))p.fill(1,2,Blocks.SPRUCE_FENCE);
        else if(j==13&&i>3&&i<9)p.put(2,"washing_line",N);
        else if(i==3&&(j==5||j==9))p.put(1,"cedar_bench",E);
        else if(i==12&&(j==8||j==10))p.put(1,"cedar_bench",W);
        else if(i==4&&j==3||i==12&&j==13){p.put(1,"stone_planter");p.plant(2,"bougainvillea");}
        else if(i==8&&j==2)p.put(1,"apple_crate");
        else if((i==5||i==10)&&(j==3||j==12)||p.hash(9)==0&&dx*dx+dz*dz>4&&i>4)p.plant(1,Capital.gardenPlant(p.X,p.Z));
    }
    static void scarecrow(Pen p){p.fill(1,2,Blocks.SPRUCE_FENCE);p.put(3,Blocks.HAY_BLOCK);p.put(4,Blocks.CARVED_PUMPKIN,S);}
    /** The edge of a field: fence posts, hay, crates and flowers. a and b are plain plot coordinates here. */
    static void farmyard(Pen p,int a,int b){
        if((a==3||a==12)&&(b==3||b==12))return;                              // farmers stand here
        if(a==2||a==13||b==2||b==13){if((a+b)%4==0)p.plant(1,Capital.gardenPlant(p.X,p.Z));return;}
        if(b==12&&a>=5&&a<=7){p.put(1,Blocks.HAY_BLOCK);if(a==6)p.put(2,Blocks.HAY_BLOCK);}
        else if(b==12&&(a==9||a==10))p.put(1,a==9?"garden_crate":"bread_crate");
        else if(b==3&&a==8)p.put(1,"harbor_barrels",N);
        else if(a==12&&(b==6||b==9))p.put(1,Blocks.PUMPKIN);
    }
    /** The carters' yard inside the south gate. */
    private static void stable(Pen p){
        int i=CityPlan.local(p.X),j=CityPlan.local(p.Z);
        p.put(0,p.hash(3)==0?Blocks.COARSE_DIRT:Blocks.PACKED_MUD);
        if(j>=7&&j<=12&&i>=3&&i<=12){
            boolean post=(j==7||j==12)&&(i==3||i==6||i==9||i==12);
            if(post)p.fill(1,3,Blocks.STRIPPED_SPRUCE_LOG);
            else if(j==12)p.fill(1,3,Blocks.SPRUCE_PLANKS);
            else if(j==11&&i%3!=0)p.put(1,p.hash(2)==0?"garden_crate":"bread_crate");
            else if((i==6||i==9)&&j>7)p.put(1,Blocks.SPRUCE_FENCE);
            else if(j==10&&(i==5||i==10))p.put(1,Blocks.HAY_BLOCK);
        }
        if(j>=6&&j<=13&&i>=2&&i<=13){int d=Math.min(j-6,13-j);if(d%2==0)p.put(4+d/2,"terracotta_roof_slope",j<10?S:N);else p.put(4+d/2,"terracotta_roof_tile");}
        // a loaded cart
        if(j>=3&&j<=4&&i>=5&&i<=8){p.put(1,Blocks.SPRUCE_SLAB);p.put(2,CRATES[(i+j)%4]);}
        if((i==5||i==8)&&(j==2||j==5))p.put(1,Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.OPEN,true).setValue(BlockStateProperties.HORIZONTAL_FACING,j==2?N:S));
    }
    private static void windmill(Pen p){
        int i=CityPlan.local(p.X),j=CityPlan.local(p.Z);double r=Math.hypot(i-8,j-8);
        p.put(0,Blocks.GRASS_BLOCK);
        if(r<=4.6){
            p.put(0,"veyr_limestone");
            for(int h=1;h<=15;h++){
                double out=h<6?4.6:h<11?4.1:3.6;
                if(r>out||r<=out-1){if(r<=out-1&&(h==6||h==11))p.put(h,Blocks.SPRUCE_PLANKS);continue;}
                if(j<8&&(i==8||i==7)&&h<=2)continue;
                boolean window=(i==8||j==8)&&(h==8||h==9)&&!(i==8&&j<8);
                p.put(h,window?Blocks.GLASS:h<=2?Building.block("veyr_ashlar"):h==6||h==11?Blocks.STRIPPED_SPRUCE_LOG:Building.block("ivory_plaster"));
            }
            for(int k=0;k<=4;k++)if(r<=4.6-k)p.put(16+k,"terracotta_roof_tile");
            if(r>2.5&&r<3.6&&j>9)p.put(1,p.hash(2)==0?Building.block("bread_crate"):Blocks.HAY_BLOCK);
            if(i==8&&j==9)p.put(1,Blocks.STONECUTTER);
        }
        if(i==8&&(j==3||j==4))p.put(13,Blocks.STRIPPED_SPRUCE_LOG);
        if(j==2)for(int h=6;h<=20;h++){                                      // four canvas sails, off the ground
            int dx=i-8,dh=h-13,m=Math.max(Math.abs(dx),Math.abs(dh));
            if(m>6)continue;
            if(dx==0||dh==0)p.put(h,Blocks.SPRUCE_PLANKS);
            else if(m>1&&(dx==1&&dh>0||dh==-1&&dx>0||dx==-1&&dh<0||dh==1&&dx<0))p.put(h,wool("white"));
        }
        if(r>5.5&&j>3&&(i+j)%4==0)p.plant(1,Capital.gardenPlant(p.X,p.Z));
        if(j==13&&(i==4||i==11))p.put(1,Blocks.HAY_BLOCK);
    }
    private static void harbor(Pen p){
        int x=p.X,z=p.Z;
        if(CityPlan.water(x,z)){
            p.put(-4,Blocks.SMOOTH_BASALT);
            for(int h=-3;h<=0;h++)p.put(h,Blocks.WATER);
            if(CityPlan.pier(x,z)){
                p.put(1,Blocks.SPRUCE_PLANKS);
                boolean edge=z!=-24&&z!=23;
                if(edge&&(x-84)%6==0){p.fill(-3,0,Blocks.STRIPPED_SPRUCE_LOG);if((x-84)%12==0)lampShort(p,2);else p.put(2,"harbor_barrels",W);}
                if(x==101&&!edge)p.put(2,"cedar_bench",W);
            }else{ship(p,x-95,z+35,9,true);ship(p,x-94,z-33,7,false);rowboat(p,x-89,z+13);rowboat(p,x-104,z-11);rowboat(p,x-88,z-39);}
            return;
        }
        for(int h=-4;h<=0;h++)p.put(h,"veyr_ashlar");
        boolean causeway=z>=-5&&z<=4;
        if(causeway&&(z==-5||z==4)&&x>=84&&x<=108){if((x-84)%8==4){p.put(1,"veyr_limestone");p.put(2,"bronze_street_lamp");}else p.put(1,"limestone_balustrade",z==4?S:N);return;}
        if(causeway)return;
        if(x==83||x==109||z==-46||z==45){if((x+z)%3!=0)p.put(1,"limestone_balustrade",x==83?E:x==109?W:z<0?S:N);
            if(x==83&&Math.abs(z+24)<=1||x==83&&Math.abs(z-23)<=1)p.put(1,Blocks.SPRUCE_PLANKS);return;}
        if(x==82){if(Math.abs(z+24)<=1||Math.abs(z-23)<=1)p.put(1,Blocks.SMOOTH_SANDSTONE_STAIRS,E);else if(p.hash(4)==0){if(p.hash(3)==0)p.put(1,"fish_crate");else p.put(1,"harbor_barrels",E);}}
    }
    private static void lampShort(Pen p,int h){p.put(h,"bronze_lamp_post");p.put(h+1,"bronze_street_lamp");}
    /** A moored trading ship, bow east. s runs along the keel from -half to +half, t across. */
    private static void ship(Pen p,int s,int t,int half,boolean big){
        if(Math.abs(s)>half+2)return;
        double beam=(big?3.5:2.6)*Math.sqrt(Math.max(0,1-Math.pow(Math.max(0,s+half*.35)/(half*1.35+1),2)));
        if(s<-half)return;
        int m=Math.abs(t);
        // sails are wider than the hull
        for(int mast:big?new int[]{-3,4}:new int[]{0}){
            int tall=big?14:10;
            if(s==mast&&t==0){p.fill(1,tall,Blocks.STRIPPED_SPRUCE_LOG);p.put(tall+1,big?"royal_banner":"harbor_banner",W);}
            if(s==mast+1&&m<=(big?4:3))for(int h=5;h<tall;h++)if(h!=9||!big)p.put(h,h==5||h==tall-1?Blocks.SPRUCE_PLANKS:h%4==0&&big?wool("red"):wool("white"));
        }
        if(s==half+1&&t==0)p.fill(2,2,Blocks.SPRUCE_PLANKS);
        if(s==half+2&&t==0)p.put(3,Blocks.SPRUCE_FENCE);
        if(m>beam)return;
        boolean rim=m+1>beam||s==-half||s==half;
        p.put(-1,Blocks.DARK_OAK_PLANKS);
        p.put(0,Blocks.DARK_OAK_PLANKS);
        p.put(1,rim?Blocks.DARK_OAK_PLANKS:Blocks.SPRUCE_PLANKS);
        boolean castle=big&&s<=-half+4;
        if(castle){p.put(2,Blocks.SPRUCE_PLANKS);p.put(3,Blocks.SPRUCE_PLANKS);if(rim)p.put(4,Blocks.SPRUCE_FENCE);if(s==-half&&t==0)p.put(5,"bronze_street_lamp");}
        else if(rim)p.put(2,Blocks.SPRUCE_PLANKS);
        else if(m==1&&(s==1||s==-1||s==half-3))p.put(2,s==1?"harbor_barrels":CRATES[Math.floorMod(s,4)]);
    }
    private static void rowboat(Pen p,int s,int t){
        if(Math.abs(s)>2||Math.abs(t)>1)return;
        boolean rim=Math.abs(t)==1||Math.abs(s)==2;
        if(Math.abs(t)==1&&Math.abs(s)==2)return;
        p.put(0,Blocks.SPRUCE_PLANKS);if(rim)p.put(1,Blocks.SPRUCE_SLAB);
    }

    // ---- noble manors -------------------------------------------------------------------------------------------

    private static void hedge(Pen p,int height){p.put(0,Blocks.GRASS_BLOCK);p.fill(1,height,"trimmed_hedge");}
    /** One 32x32 estate: a hedge, a formal front garden and a two-storey house that looks south towards the city. */
    private static void manor(Pen p){
        int[] m=CityPlan.manor(p.X,p.Z);int i=p.X-m[0],q=p.Z-m[1],v=i<16?15-i:i-16;
        boolean bastion=CityPlan.court(p.X,p.Z).equals("bastion");
        int style=Math.floorMod(m[0]/32*3+m[1]/32*5,4);
        String plaster=switch(style){case 1->"rose_plaster";case 2->"sage_plaster";case 3->"ochre_plaster";default->"ivory_plaster";};
        p.put(0,Blocks.GRASS_BLOCK);
        if(i==2||i==29||q==2||q==29){
            if(q==29&&v==0){p.put(0,"royal_marble");return;}
            if(q==29&&v==1){p.put(1,"royal_marble");p.put(2,"royal_marble");p.put(3,"gilded_marble");p.put(4,"bronze_street_lamp");return;}
            if(q==29){p.put(1,"royal_marble");p.put(2,"bronze_railing",S);return;}
            hedge(p,2);return;
        }
        if(v<=10&&q>=3&&q<=19){manorHouse(p,i,q,v,bastion?"ivory_plaster":plaster,bastion);if(v<=9&&(q>=4&&q<=16||v<=6&&q>=17))return;}
        if(q>=17){
            if(v==0||q==20&&v<=11){p.put(0,v==0?"royal_marble":"veyr_limestone");if(q==20&&v==3){p.put(1,"stone_planter");p.plant(2,"young_cypress");}return;}
            if(v==1&&(q==22||q==27)){lampShort(p,1);return;}
            if(v>=3&&v<=11&&q>=21&&q<=27){                                   // parterre
                int d=Math.max(Math.abs(v-7),Math.abs(q-24));
                if(v==7&&q==24){
                    if(style%2==0){p.put(1,"gilded_marble");p.put(2,"marble_knight_base",S);p.put(3,"marble_knight",S);}
                    else{p.put(0,"veyr_mosaic");p.put(1,"limestone_fountain_basin");}
                }else if(Math.abs(v-7)==4&&d==4||Math.abs(q-24)==3)hedge(p,1);
                else if(d==1)p.put(0,"veyr_limestone");
                else if((v+q)%2==0)p.plant(1,style<2?"lavender":"hibiscus");
                else p.plant(1,"white_jasmine");
                return;
            }
        }
        if(v==12&&(q==6||q==12||q==18||q==24)){cypress(p,7);return;}
        if(v==11&&q==9)p.put(1,"cedar_bench",i<16?W:E);
        else if(p.hash(4)==0)p.plant(1,Capital.gardenPlant(p.X,p.Z));
    }
    private static void manorHouse(Pen p,int i,int q,int v,String plaster,boolean bastion){
        final int top=11;
        Direction out=i<16?W:E;
        boolean body=v<=8&&q>=4&&q<=16;
        if(body){
            boolean wall=v==8||q==4||q==16;
            if(bastion&&!wall)p.put(0,(i+q)%5==0?Blocks.POLISHED_ANDESITE:Blocks.SMOOTH_STONE);
            else p.put(0,wall?"veyr_ashlar":(i+q)%2==0?"royal_marble":"veyr_mosaic");
            boolean stairs=i==8&&q>=10&&q<=15;
            if(!wall){
                if(!(i==8&&q>=11)){if(bastion)p.put(6,Blocks.SMOOTH_STONE);else p.put(6,"veyr_limestone");}
                if(stairs){int h=16-q;for(int f=1;f<h;f++)p.put(f,"veyr_ashlar");p.put(h,Blocks.SMOOTH_SANDSTONE_STAIRS,N);}
                if(i==9&&q>=12&&q<=15)p.put(7,"bronze_railing",E);
                p.put(top,"ivory_plaster");
                if(bastion)bastionRooms(p,i,q,v);else manorRooms(p,i,q,v);
            }else for(int h=1;h<=top;h++){
                boolean door=q==16&&v==0&&(h<=3||h>=7&&h<=9);
                if(door)continue;
                boolean window=(h==2||h==3||h==8||h==9)&&(v==8?q==7||q==10||q==13:v==3||v==6);
                boolean quoin=v==8&&(q==4||q==16);
                p.put(h,h==1||bastion&&h==7?"veyr_ashlar":h==6||h==top?"veyr_frieze":quoin?"royal_marble":plaster);
                if(window)p.put(h,Blocks.GLASS);
            }
        }
        if(q>=17&&q<=19&&v<=5){                                               // portico with a balcony on top
            p.put(0,"royal_marble");
            if(q==19&&(v==2||v==5)){p.put(1,"limestone_column_base");p.fill(2,4,"limestone_column");p.put(5,"limestone_column_capital");}
            p.put(6,"royal_marble");
            if(q==19||v==5)p.put(7,"limestone_balustrade",q==19?S:out);
            if(q==17&&v==3){p.put(1,"stone_planter");p.plant(2,"olive_shrub");}
            if(q==18&&v==0)p.put(5,"bronze_pendant");
        }
        if(q==17&&v==7)p.put(4,bastion?"house_bastion_banner":"noble_banner",S);
        if(bastion&&q==17&&v==1){
            p.put(4,"house_bastion_crest",S);
            if(i==14)p.plaque(3,S,"HOUSE BASTION","Public watch","Duty & service");
        }
        if(v<=9&&q>=3&&q<=17){                                                // azure hipped roof
            int side=9-v,d=Math.min(side,Math.min(q-3,17-q)),h=top+1+d/2;
            Direction up=side<=Math.min(q-3,17-q)?(i<16?E:W):q<10?S:N;
            if(d==7)p.put(h,"gilded_marble");
            else if(d%2==0)p.put(h,"azure_roof_slope",up);else p.put(h,"azure_roof_tile");
            if(v==6&&q==8&&i>16)for(int c=h;c<=top+6;c++)p.put(c,c==top+6?Building.block("clay_amphora"):Blocks.BRICKS);
        }
    }
    private static void manorRooms(Pen p,int i,int q,int v){
        // ground floor: hall in the middle, dining to the east, library to the north-west
        if(v==0&&q>=8)p.put(1,"royal_carpet",N);
        if((v==4)&&(q==7||q==13)&&i>8)p.put(5,"bronze_pendant");
        if(q==5&&v>=2&&v<=5)p.fill(1,3,Blocks.BOOKSHELF);
        if(q==5&&v<=1)p.put(1,"ivory_settee",N);
        if(i>=19&&i<=21&&(q==9||q==10)){p.put(1,"cedar_table");if((i+q)%2==0)p.put(2,q==9?"clay_amphora":"stacked_books");}
        if(i>=19&&i<=21&&(q==8||q==11))p.put(1,"cedar_stool");
        if(i==23&&(q==6||q==14)||i==10&&q==14){p.put(1,"stone_planter");p.plant(2,"monstera");}
        if(i==11&&(q==8||q==9))p.put(1,"ivory_settee",W);
        // upstairs: two bedrooms and a sitting room before the balcony
        if((i==10||i==21)&&(q==5||q==6))p.bed(7,i==10?"red":"white",q==5,N);
        if((i==11||i==20)&&q==5)p.put(7,Blocks.BOOKSHELF);
        if((i==12||i==19)&&(q>=5&&q<=9)&&q!=8)p.fill(7,9,"cedar_trellis");
        if(v<=1&&q>=8&&q<=12)p.put(7,"woven_rug");
        if(i==22&&(q==11||q==12))p.put(7,"ivory_settee",E);
        if(i==22&&q==14){p.put(7,"stone_planter");p.plant(8,"parlor_palm");}
        if(v==4&&q==8)p.put(10,"bronze_pendant");
    }

    /** Public service hall. Ground: watch and training; upstairs: planning and rest. */
    private static void bastionRooms(Pen p,int i,int q,int v){
        if(v==0&&q>=8)p.put(1,"woven_rug");
        if(q==5&&i==13){p.put(1,"cedar_counter",S);p.put(2,"stacked_books");p.put(3,"civic_noticeboard",S);}
        if(q==5&&i==16){p.put(1,"memorial_plinth");p.put(2,"house_bastion_crest",S);p.plaque(3,S,"The Watch","Remember those","who kept us safe");}
        if(q==5&&i==18){p.put(1,"cartographers_table",S);p.put(3,"civic_noticeboard",S);}
        if(q==5&&i==20){p.put(1,"cedar_drawer_cabinet",S);p.put(2,"folded_linen");}
        if(q==7&&i==22){p.put(1,"bastion_weapon_display",W);p.put(2,"bastion_weapon_display",W);}
        if(q==9&&i==22){p.put(1,"smith_tool_rack",W);p.put(2,"smith_tool_rack",W);}
        if(q==11&&i==22)p.put(1,Blocks.TARGET);
        if(q==13&&i==22){p.put(1,"cedar_counter",W);p.put(2,"folded_linen");}
        if(q==9&&i==12)p.put(1,"writing_desk",E);
        if(q==10&&i==12)p.put(1,"council_chair",E);
        if(q==14&&i==10)p.put(1,"cedar_bench",S);
        if(q==14&&i==20)p.put(1,"cedar_bench",S);
        if(q==8&&(i==11||i==20))p.put(5,"royal_chandelier");
        if(q==5&&(i==11||i==12))p.put(7,"cedar_wardrobe",S);
        if((i==10||i==13)&&(q==6||q==7))p.bed(7,"white",q==6,N);
        if(q==9&&i==11)p.put(7,"porcelain_washstand",S);
        if(q==5&&i==19)p.put(7,"writing_desk",S);
        if(q==5&&i==22)p.put(7,"cedar_drawer_cabinet",S);
        if(q>=9&&q<=11&&i==20)p.put(7,"cedar_table");
        if(q==10&&i==20)p.put(8,"stacked_books");
        if(q>=9&&q<=11&&(i==19||i==21))p.put(7,"council_chair",i==19?E:W);
        if(q==8&&(i==11||i==20))p.put(10,"royal_chandelier");
        if(v<=1&&q>=8&&q<=12)p.put(7,"woven_rug");
    }

    // ---- palace -------------------------------------------------------------------------------------------------

    private static void royal(Pen p){
        int x=p.X,z=p.Z,u=mirror(x);Direction in=x<0?E:W;
        p.put(0,Blocks.GRASS_BLOCK);
        if(u==45||z==-51||z==-110){                                           // the royal fence
            if(z==-51&&u<=3){p.put(0,u==3?"gilded_marble":"royal_marble");return;}
            Direction look=u==45?in:z==-51?S:N;
            p.put(0,"royal_marble");p.put(1,"royal_marble");
            if(z==-51&&u==4){p.fill(2,5,"royal_marble");p.put(6,"gilded_marble");p.put(7,"bronze_street_lamp");}
            else if((u==45?Math.floorMod(z,8)==0:u%8==4)||u==45&&z==-51){p.put(2,"royal_marble");p.put(3,"gilded_marble");p.put(4,"bronze_street_lamp");}
            else p.put(2,"bronze_railing",look);
            return;
        }
        if(z==-52&&u==4){p.put(4,"royal_banner",N);}
        if(z>=-82&&z<=-79){                                                   // the terrace between lower garden and palace
            if(u<=9){p.put(0,"royal_marble");if(!step(p,1)&&z==-79&&u==9)p.put(0,"gilded_marble");}
            else if(u==10){p.put(0,"royal_marble");p.put(1,"royal_marble");p.put(2,z==-82||z==-79?"bronze_street_lamp":"gilded_marble");}
            else hedge(p,1);
            return;
        }
        if(z>-79){lowerGarden(p,u,in);return;}
        palace(p,u,in);
    }
    private static void lowerGarden(Pen p,int u,Direction in){
        int z=p.Z;double r=Math.hypot(u+.5,z+65);
        if(r<=10.5){
            p.put(0,"royal_marble");
            if(r<=6.6){
                boolean rim=r>5.6;
                p.put(0,"veyr_mosaic");
                if(rim)p.put(1,"royal_marble");
                else if(r<=1.2){p.fill(1,4,"royal_marble");p.put(5,"gilded_marble");if(u==0)p.put(6,"bronze_street_lamp");}
                else if(r<=2.7){p.put(1,"royal_marble");p.put(2,"royal_marble");p.put(3,r>1.9?Building.block("gilded_marble"):Blocks.SEA_LANTERN);}
                else p.put(1,Blocks.WATER);
            }else if(r>9.5&&u>4)p.put(1,"trimmed_hedge");
            return;
        }
        if(u<=4){p.put(0,u==4?"gilded_marble":"royal_marble");return;}
        if(u==5){if(Math.floorMod(z,6)==0)lamp(p,1);else p.put(1,"trimmed_hedge");return;}
        int c=(u-6)%13,d=Math.floorMod(z+78,13),cell=(u-6)/13+3*Math.floorDiv(z+78,13);
        if(c==0||d==0||u==44){p.put(0,"veyr_limestone");if(c==0&&d==0)lamp(p,1);else if((c==6||c==7)&&d==0)p.put(1,"cedar_bench",S);return;}
        if(c==1||c==12||d==1||d==12){if(c==6||c==7||d==6||d==7)p.put(0,"veyr_limestone");else hedge(p,1);return;}
        if((c==2||c==11)&&(d==2||d==11)){cypress(p,7);return;}
        int m=Math.max(Math.abs(c*2-13),Math.abs(d*2-13));
        if(m==1){p.put(0,"royal_marble");
            if(c==6&&d==6){p.put(1,"gilded_marble");p.put(2,"marble_knight_base",S);p.put(3,"marble_knight",S);}
            else p.put(1,"trimmed_hedge");
            return;
        }
        if(m==3||c==6||c==7||d==6||d==7){p.put(0,"veyr_limestone");return;}
        if(m==5||m==7&&(c+d)%2==0)p.plant(1,switch(Math.floorMod(cell,3)){case 0->"lavender";case 1->"hibiscus";default->"white_jasmine";});
    }
    private static final int HALL=16,WING=11,SPIRE=21;
    private static void palace(Pen p,int u,Direction in){
        int x=p.X,z=p.Z;Direction out=in.getOpposite();
        double r=Math.hypot(u-37,z+98);
        // end towers
        if(r<=6.5&&u>=31){
            p.put(0,"royal_marble");
            boolean shell=r>4.6&&r<=5.6,door=u<=33&&(z==-98||z==-97);
            if(r<=5.6)for(int h=1;h<=SPIRE;h++){
                if(!shell){if(h%7==0)p.put(h,"royal_marble");continue;}
                if(door&&h<=3)continue;
                boolean window=(Math.abs(z+98)==0||u==37)&&(h%7==3||h%7==4);
                p.put(h,window?Blocks.GLASS:Building.block(h%7==0?"gilded_marble":"royal_marble"));
            }
            if(r<=4.6){
                if(r>3.4&&!door&&z<-98)p.fill(1,3,Blocks.BOOKSHELF);
                else if(u==37&&z==-98){p.put(1,"cedar_table");p.put(2,"stacked_books");p.put(6,"bronze_pendant");}
                else if(u==38&&z==-96)p.put(1,"ivory_settee",N);
            }
            for(int k=0;k<=8;k++)if(r<=6.5-k*.78&&r>6.5-(k+1)*.78-.8)p.fill(SPIRE+1+k*2-(k==0?0:1),SPIRE+1+k*2,"azure_roof_tile");
            if(u==37&&z==-98){p.put(SPIRE+18,"gilded_marble");p.put(SPIRE+19,"bronze_pole");p.put(SPIRE+20,"royal_banner",S);}
            return;
        }
        boolean central=u<=13&&z>=-108&&z<=-86,wing=u>=14&&u<=31&&z>=-106&&z<=-90;
        if(central){
            boolean wall=u==13||z==-108||z==-86;
            p.put(0,wall?"royal_marble":(x+z&1)==0?"royal_marble":"veyr_mosaic");
            if(wall)for(int h=1;h<=HALL;h++){
                if(z==-86&&u<=1&&h<=5)continue;                              // the great doorway
                if(u==13&&(z==-98||z==-97)&&h<=3)continue;                   // to the wings
                boolean window=z==-86&&(u==5||u==6||u==9||u==10)&&(h>=3&&h<=7||h>=11&&h<=14)||u==13&&Math.floorMod(z,5)<2&&h>=12&&h<=14&&z>-107;
                p.put(h,window?Blocks.GLASS:Building.block(h==1||h==9||h==HALL?"gilded_marble":"royal_marble"));
            }else{
                p.put(HALL-1,"ivory_plaster");throne(p,u);
            }
        }else if(wing){
            boolean wall=u==31||z==-106||z==-90;
            p.put(0,wall?"royal_marble":(x+z)%3==0?"veyr_mosaic":"royal_marble");
            if(wall)for(int h=1;h<=WING;h++){
                if(u==31&&(z==-98||z==-97)&&h<=3)continue;
                boolean window=z!=-98&&(u==31?false:u%4==1||u%4==2)&&(h>=2&&h<=4||h>=8&&h<=9);
                p.put(h,window?Blocks.GLASS:Building.block(h==1||h==6||h==WING?"gilded_marble":"royal_marble"));
            }else{
                boolean hole=z==-91&&u>=15&&u<=19;
                if(!hole)p.put(6,"royal_marble");
                p.put(WING,"ivory_plaster");
                if(z==-91&&u>=15&&u<=20){int h=u-14;for(int f=1;f<h;f++)p.put(f,"royal_marble");p.put(h,Blocks.SMOOTH_SANDSTONE_STAIRS,out);}
                if(z==-92&&u>=15&&u<=19)p.put(7,"bronze_railing",N);
                if(x<0)banquet(p,u);else council(p,u);
                if(x<0)royalRooms(p,u);else gallery(p,u);
            }
        }else{                                                                // lawns round the palace
            if(z>=-85&&u<=13){portico(p,u);}
            else if(z==-83&&u<=30||u>=14&&u<=15&&z>-90)p.put(0,"veyr_limestone");
            else if((z==-88||z==-86)&&u>=17&&u<=29){if(u%4==1)cypress(p,5);else hedge(p,1);}
            else if(z==-87&&u>=17&&u<=29)p.plant(1,"lavender");
            else if(u>=42&&Math.floorMod(z,5)==0&&u==43)cypress(p,8);
            else if(z<=-108&&u>16&&u%6==0)cypress(p,8);
            else if(p.hash(5)==0)p.plant(1,Capital.gardenPlant(x,z));
            if(z==-89&&u>=17&&u<=29&&u%4==3)p.put(5,"royal_banner",S);
        }
        // roofs
        if(u<=14&&z>=-109&&z<=-85){
            int side=14-u,deep=Math.min(z+109,-85-z),d=Math.min(side,deep),h=HALL+1+d/2;
            if(d>=11)p.put(h-1,"gilded_marble");
            else if(d%2==0)p.put(h,"azure_roof_slope",side<=deep?in:z<-97?S:N);else p.put(h,"azure_roof_tile");
            if(u==0&&z==-97){p.fill(h,h+4,"royal_marble");p.put(h+5,"gilded_marble");p.put(h+6,"bronze_street_lamp");p.put(h+7,"bronze_pole");p.put(h+8,"royal_banner",S);}
        }else if(u>=15&&u<=31&&z>=-107&&z<=-89){
            int deep=Math.min(z+107,-89-z),h=WING+1+deep/2;
            if(deep==9)p.put(h,"gilded_marble");
            else if(deep%2==0)p.put(h,"azure_roof_slope",z<-98?S:N);else p.put(h,"azure_roof_tile");
        }
    }
    /** Columns two storeys high under a triangular gable. */
    private static void portico(Pen p,int u){
        int z=p.Z;p.put(0,"royal_marble");
        if(z==-84&&(u==3||u==7||u==11)){p.put(1,"limestone_column_base");p.fill(2,9,"limestone_column");p.put(10,"limestone_column_capital");}
        if(z==-85&&(u==5||u==9))p.put(7,"royal_banner",S);
        if(z<=-84&&u<=12){
            p.put(11,"gilded_marble");
            int peak=12+(12-u)/2;
            if(z==-84)p.fill(12,peak,"royal_marble");
            if(z==-84&&u==0){p.put(14,"gilded_marble");p.put(15,"gilded_marble");}
            if((12-u)%2==0)p.put(peak+1,"azure_roof_slope",p.X<0?E:W);else p.put(peak+1,"azure_roof_tile");
        }
        if(z==-83&&u==12)p.put(1,"bronze_brazier");
        if(z==-85&&u==2){p.put(1,"stone_planter");p.plant(2,"young_cypress");}
    }
    private static void throne(Pen p,int u){
        int z=p.Z;Direction in=p.X<0?E:W;
        boolean dais=z<=-104&&u<=6;
        if(dais){
            p.put(1,z<=-105&&u<=4?"royal_marble":"gilded_marble");
            if(z<=-105&&u<=3)p.put(2,"gilded_marble");
            if(z==-104&&u<=1)p.put(2,Blocks.SMOOTH_SANDSTONE_STAIRS,N);
            if(z==-106&&u==0)p.put(3,"royal_throne",S);
            if(z==-107&&(u==1||u==3||u==5)){p.put(6,"royal_banner",S);p.put(5,"royal_banner",S);}
            if(z==-105&&u==3)p.put(3,"bronze_brazier");
            if(z==-107&&u==6){p.put(2,"stone_planter");p.plant(3,"monstera");}
            return;
        }
        if(z==-103&&u<=1){p.put(1,Blocks.SMOOTH_SANDSTONE_STAIRS,N);return;}
        if(u<=1)p.put(1,"royal_carpet",N);
        if(u==7&&Math.floorMod(z,4)==0){p.put(1,"limestone_column_base");p.fill(2,HALL-3,"limestone_column");p.put(HALL-2,"limestone_column_capital");}
        if(u==0&&(z==-91||z==-96||z==-101)){p.fill(HALL-4,HALL-2,"bronze_pole");p.put(HALL-5,"royal_chandelier");}
        if(u==12&&(z==-103||z==-93||z==-89)){p.put(1,"royal_marble");p.put(2,"marble_knight_base",in);p.put(3,"marble_knight",in);}
        if(u==12&&(z==-101||z==-91||z==-95))p.put(5,"royal_banner",in);
        if(u==10&&z==-87||u==4&&z==-87){p.put(1,"stone_planter");p.plant(2,"young_cypress");}
        if(u==9&&(z==-90||z==-94))p.put(1,"cedar_bench",in);
        if(p.X==5&&z==-89){p.put(1,"charter_lectern",S);p.put(2,"civic_noticeboard",S);}
        if(p.X==-6&&z==-89){p.put(1,"writing_desk",S);p.put(3,"civic_noticeboard",S);}
        if(p.X==5&&z==-101)p.put(1,"writing_desk",W); // Oswin's established station is 4,-101.
        if(p.X==12&&z==-87)p.plaque(3,N,"FREE CROWN","Public petitions","Council & gallery","through east wing");
        if(p.X==-13&&z==-87)p.plaque(3,N,"RECEPTION","Ask the Seneschal","Charter open","to all citizens");
    }
    /** West wing, below: the long table. */
    private static void banquet(Pen p,int u){
        int z=p.Z;
        if(u>=17&&u<=28&&(z==-102||z==-101)){p.put(1,"cedar_table");int k=Math.floorMod(u+z,5);if(k!=0)p.put(2,switch(k){case 1->"ceramic_plate_stack";case 2->"bread_crate";case 3->"clay_amphora";default->"wicker_basket";});}
        if(u>=17&&u<=28&&(z==-103||z==-100))p.put(1,"cedar_bench",z==-103?S:N);
        if((u==16||u==29)&&(z==-105||z==-94)){p.put(1,"stone_planter");p.plant(2,"parlor_palm");}
        if((u==19||u==26)&&(z==-101||z==-95))p.put(5,"royal_chandelier");
        if(u>=23&&u<=28&&z==-91){p.put(1,"cedar_counter",N);p.put(2,switch(u){case 23->"cutting_board";case 24->"copper_cookpot";case 25->"copper_pan";case 26->"ceramic_plate_stack";case 27->"spice_jar_tray";default->"wicker_basket";});if(u==24||u==26)p.put(4,"kitchen_pot_rack",N);}
    }
    /** East wing, below: council table and archive. */
    private static void council(Pen p,int u){
        int z=p.Z;
        if(z==-105&&u>=16)p.fill(1,3,Blocks.BOOKSHELF);
        if(u>=20&&u<=26&&z>=-103&&z<=-101){p.put(1,"cedar_table");if((u+z)%4==0)p.put(2,"stacked_books");}
        if(u>=20&&u<=26&&u%2==0&&(z==-104||z==-100)){
            p.put(1,"council_chair",z==-104?S:N);
        }
        if(z==-105&&u>=20&&u<=26&&u%2==0)p.put(4,"house_"+new String[]{"bastion","lantern","mercy","hearth"}[(u-20)/2]+"_crest",S);
        if(z==-91&&u>=23&&u<=29&&u%2==1)p.put(4,"house_"+new String[]{"measure","arch","anvil","horizon"}[(u-23)/2]+"_crest",N);
        if(u==17&&z==-101)p.put(1,"charter_lectern",E);
        if(u==28&&z==-102)p.put(1,"council_chair",W);
        if(u==29&&z==-95){p.put(1,"writing_desk",W);p.put(3,"civic_noticeboard",W);}
        // Civic hearing and record desks beside, not on, the established court stations.
        if(u==24&&z==-98)p.put(1,"writing_desk",W);
        if(u==18&&z==-95)p.put(1,"writing_desk",W);
        if(u==29&&z==-99)p.put(1,"cedar_drawer_cabinet",W);
        if((u==19||u==26)&&(z==-102||z==-95))p.put(5,"royal_chandelier");
        if(u>=23&&u<=28&&z==-91)p.fill(1,2,Blocks.BOOKSHELF);
    }
    /** West wing, above: the royal chambers. */
    private static void royalRooms(Pen p,int u){
        int z=p.Z;
        if((u==25||u==26)&&(z==-105||z==-104))p.bed(7,"red",z==-105,N);
        if((u==24||u==27)&&z==-105){p.put(7,"cedar_counter",S);p.put(8,"bronze_street_lamp");}
        if(u>=23&&u<=28&&z>=-103&&z<=-100)p.put(7,"royal_carpet",N);
        if(u==21&&z<=-99)p.fill(7,9,z%2==0?"cedar_trellis":"royal_marble");
        if(u==29&&z==-105)p.put(7,"cedar_wardrobe",S);
        if(u==22&&z==-105)p.put(7,"writing_desk",S);
        if(u==29&&z==-103){p.put(7,"porcelain_washstand",E);p.put(8,"bronze_wall_mirror",E);}
        if(u==28&&z==-99)p.put(7,"linen_privacy_screen",N);
        if(u==23&&z==-105)p.put(7,"cedar_drawer_cabinet",S);
        if(u==29&&(z==-97||z==-96))p.put(7,"ivory_settee",p.X<0?W:E);
        if((u==18||u==26)&&z==-98)p.put(10,"bronze_pendant");
        if((u==17||u==29)&&z==-93||u==16&&z==-105){p.put(7,"stone_planter");p.plant(8,"white_jasmine");}
        if(u==18&&z==-103)p.put(7,"cartographers_table",S);
    }
    /** East wing, above: a gallery of statues. */
    private static void gallery(Pen p,int u){
        int z=p.Z;
        if(z==-105&&(u==16||u==19||u==22||u==25||u==28)){
            p.put(7,"memorial_plinth");
            switch(u){
                case 16->{p.put(8,"wicker_basket");p.plaque(9,S,"Evara","The founding","Sewing basket");}
                case 19->{p.put(8,"cartographers_table",S);p.plaque(9,S,"Dessa","Roads & bridges","The road survey");}
                case 22->{p.put(8,"merchant_balance",S);p.plaque(9,S,"Belis","Fair measure","Commercial scales");}
                case 25->{p.put(8,"ceremonial_display_case");p.plaque(9,S,"Marek","Winter relief","The relief ledger");}
                case 28->p.plaque(9,S,"Ilyan","History is still","being written.");
            }
        }
        if(u>=15&&u<=30&&(z==-98||z==-97))p.put(7,"royal_carpet",E);
        if(z==-92&&(u==23||u==27))p.put(7,"ivory_settee",N);
        if((u==19||u==27)&&z==-98)p.put(10,"bronze_pendant");
        if((u==21||u==29)&&z==-92){p.put(7,"stone_planter");p.plant(8,"monstera");}
    }
}
