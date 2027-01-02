package eternia.forging;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import static eternia.forging.Smithing.*;

/** Dedicated launch test. Uses isolated inventories and a detached ledger. */
public final class WorkshopTest {
    private static void check(boolean ok,String msg){if(!ok)throw new IllegalStateException("Smithing: "+msg);}
    /** Launch-test picture: four forged suits, the workshop and a fallen star. */
    public static void display(net.minecraft.server.level.ServerPlayer p){
        var world=p.level();
        var at=p.blockPosition();
        String[] metals={"0000","3333","5555","6666","7777","8888"};
        for(int i=0;i<metals.length;i++){
            var stand=new net.minecraft.world.entity.decoration.ArmorStand(world,at.getX()-3.5+i*1.6,at.getY(),at.getZ()-3.5);
            stand.setNoGravity(true);stand.setShowArms(true);
            for(int tool=0;tool<TOOLS.length;tool++){
                if(tool>=7||tool<3&&tool!=i%3)continue;
                var plan=Plan.parse(tool+metals[i]+"00");
                stand.setItemSlot(Heritage.slot(plan),Smithy.product(plan,85,"Test",plan.alloy()));
            }
            world.addFreshEntity(stand);
        }
        int n=0;
        for(var item:Stations.ITEMS_BY_ID.values())
            world.setBlock(at.offset(n%6*2-5,n++/6*2,-7),item.get().getBlock().defaultBlockState(),2);
    }
    private static void swingNewForms(ServerLevel world){
        var y=world.getMaxY()-36;
        var a=eternia.dev.Mock.join(world,"forger",8.5,y,6.5);
        var b=eternia.dev.Mock.join(world,"forge_target",8.5,y,8.5);
        try{
            b.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40);
            for(int form:new int[]{7,8}){
                var weapon=Smithy.product(Plan.parse(form+"888800"),85,"Test","Nth Metal");
                a.setItemSlot(EquipmentSlot.MAINHAND,weapon);
                var at=a.position();
                for(int i=0;i<30;i++){eternia.world.Exposure.set(a,0);a.doTick();a.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);}
                a.setPos(at);a.setYRot(0);a.setOnGround(true);a.fallDistance=0;
                b.setHealth(b.getMaxHealth());b.damageCooldownTime=0;b.setInvulnerableTime(0);
                float had=b.getHealth();a.attack(b);float damage=had-b.getHealth();
                check(damage>0&&damage<=b.getMaxHealth()*.45f+.01f,"actual "+TOOLS[form]+" duel hit: "+damage);
            }
        }finally{eternia.dev.Mock.leave(b);eternia.dev.Mock.leave(a);}
    }
    public static String test(ServerLevel world){
        var recipes=world.getServer().getRecipeManager();
        for(String key:Stations.ITEMS_BY_ID.keySet())
            check(recipes.byKey(ResourceKey.create(Registries.RECIPE,Smithy.id("workshop/"+key))).isPresent(),key);
        var in=new SimpleContainer(9);var out=new SimpleContainer(1);
        var ledger=new Heritage();
        in.setItem(0,new ItemStack(Items.RAW_IRON,10));
        in.setItem(1,new ItemStack(Items.COAL,2));
        out.setItem(0,new ItemStack(Items.IRON_INGOT,63));
        check(!Stations.cycle(in,out,false,ledger)&&in.getItem(0).getCount()==10&&in.getItem(1).getCount()==2,"overflow");
        out.clearContent();
        check(Stations.cycle(in,out,false,ledger)&&out.getItem(0).getCount()==8,"batch");
        check(Stations.cycle(in,out,false,ledger)&&out.getItem(0).getCount()==10&&in.isEmpty(),"remainder");
        for(int i=0;i<TOOLS.length;i++){
            var plan=Plan.parse(i+"000000");var sheet=new ItemStack(Items.PAPER);
            var d=new CompoundTag();d.putString("pattern",plan.code());sheet.set(DataComponents.CUSTOM_DATA,CustomData.of(d));
            in.setItem(0,sheet);in.setItem(1,new ItemStack(Items.COAL));in.setItem(2,new ItemStack(Items.IRON_INGOT,5));
            out.clearContent();
            check(!Stations.cycle(in,out,true,ledger)&&in.getItem(2).getCount()==5,"missing grip");
            in.setItem(3,new ItemStack(Items.OAK_PLANKS));
            check(Stations.cycle(in,out,true,ledger)&&!in.getItem(0).isEmpty()&&in.getItem(2).isEmpty(),"press");
            var item=out.getItem(0);
            check(plan.equals(Heritage.plan(item))&&item.getMaxDamage()==plan.life(60),"component round trip");
            if(i>=3&&i<=6)check(item.has(DataComponents.EQUIPPABLE)&&!item.has(DataComponents.DYED_COLOR),"solid iron wearable");
            else{
                var stats=item.get(DataComponents.ATTRIBUTE_MODIFIERS);
                for(String code:new String[]{i+"000000",i+"666662"}){
                    var p=Plan.parse(code);
                    var m=Smithy.product(p,85,"Test","Test").get(DataComponents.ATTRIBUTE_MODIFIERS);
                    double hit=m.compute(Attributes.ATTACK_DAMAGE,1,EquipmentSlot.MAINHAND),swing=m.compute(Attributes.ATTACK_SPEED,4,EquipmentSlot.MAINHAND);
                    check(Math.abs(hit-p.hit(85))<.01&&Math.abs(swing-p.swing())<.01,"the screen promises "+p.hit(85)+"/"+p.swing()+" but the item has "+hit+"/"+swing);
                }
            }
            String serial=Heritage.read(item).getStringOr("smithId","");
            check(ledger.redeem(serial)&&!ledger.redeem(serial),"one salvage per item");
        }
        var smith=net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(world);
        String[] looks={"iron","copper","gold","mythril","pure_mythril","star_metal","adamantite","aetherium","nth_metal"};
        for(int m=0;m<looks.length;m++)for(int i=3;i<=6;i++){
            var p=Plan.parse(i+String.valueOf(m).repeat(4)+"00");
            var suit=Smithy.product(p,85,"Test",looks[m]);var slot=Heritage.slot(p);
            check(Smithy.id(looks[m]+"_"+TOOLS[i].toLowerCase(java.util.Locale.ROOT)).equals(suit.get(DataComponents.ITEM_MODEL)),"solid plate visual "+p.code());
            var previous=smith.getItemBySlot(slot);smith.setItemSlot(slot,suit);
            check(ItemStack.isSameItemSameComponents(smith.getItemBySlot(slot),suit)&&suit.has(DataComponents.EQUIPPABLE),"worn solid plate "+p.code());
            smith.setItemSlot(slot,previous);
        }
        for(int blade=0;blade<looks.length;blade++)for(int guard=0;guard<looks.length;guard++){
            var sword=Smithy.product(Plan.parse("0"+String.valueOf(blade).repeat(4)+guard+"1"),85,"Test",looks[blade]).get(DataComponents.CUSTOM_MODEL_DATA);
            check(looks[blade].equals(sword.getString(0))&&looks[guard].equals(sword.getString(1))&&sword.colors().size()==3,"sword parts "+looks[blade]+" and "+looks[guard]);
        }
        check("alloy".equals(Smithy.product(Plan.parse("0035500"),85,"Test","Alloy").get(DataComponents.CUSTOM_MODEL_DATA).getString(0)),"a mixed blade has no metal look of its own");
        var mixed=Smithy.product(Plan.parse("4035500"),85,"Test","Alloy");
        check(mixed.has(DataComponents.DYED_COLOR)&&Smithy.id("forged_chestplate").equals(mixed.get(DataComponents.ITEM_MODEL)),"mixed alloy keeps dyed visual");
        var mode=smith.gameMode.getGameModeForPlayer();
        smith.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var blade=Smithy.product(Plan.parse("0000000"),60,"Test","Iron");
        int life=blade.getMaxDamage();
        // An older item: growth in custom data, and as the last line of its description.
        var old=Heritage.read(blade);old.putInt("growth",99);blade.set(DataComponents.CUSTOM_DATA,CustomData.of(old));
        var lines=new java.util.ArrayList<>(blade.get(DataComponents.LORE).lines());int before=lines.size();
        lines.add(Heritage.progress(99));blade.set(DataComponents.LORE,new net.minecraft.world.item.component.ItemLore(lines));
        Heritage.grow(smith,blade,EquipmentSlot.MAINHAND,5);
        Heritage.grow(smith,blade,EquipmentSlot.MAINHAND,5);
        // Older gear picks up today's numbers and keeps its growth.
        var weak=Heritage.read(blade);weak.remove("forgeRev");blade.set(DataComponents.CUSTOM_DATA,CustomData.of(weak));
        blade.set(DataComponents.ATTRIBUTE_MODIFIERS,new ItemStack(Items.IRON_SWORD).get(DataComponents.ATTRIBUTE_MODIFIERS));
        var iron=Heritage.plan(blade);
        Smithy.refresh(blade,iron);
        double now=blade.get(DataComponents.ATTRIBUTE_MODIFIERS).compute(Attributes.ATTACK_DAMAGE,1,EquipmentSlot.MAINHAND);
        check(Math.abs(now-iron.hit(60,1))<.01,"an older blade has "+now+" damage after the refresh");
        check(Smithy.honest(100,110)&&Smithy.honest(100,300)&&!Smithy.honest(200,100)&&!Smithy.honest(0,900),"forging clock");
        // The metals' gifts, and the step through a wall.
        var hand=smith.getMainHandItem();
        smith.setItemSlot(EquipmentSlot.MAINHAND,Smithy.product(Plan.parse("0888800"),60,"Test","Nth Metal"));
        check(Metals.pieces(smith,Metal.NTH)==1&&smith.getMainHandItem().has(DataComponents.UNBREAKABLE),"Nth blade");
        // Registry blades (including old-world stacks) actually advertise the lore damage.
        for(var id:new String[]{"eternia:hihiirokane_blade","eternia:adamantite_blade","eternia:magisteel_sword","eternia:orichalcum_sword"}){
            var item=new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(id)));
            var p=Metals.metalPlan(item);
            check(p!=null&&Math.abs(item.get(DataComponents.ATTRIBUTE_MODIFIERS).compute(Attributes.ATTACK_DAMAGE,1,EquipmentSlot.MAINHAND)-p.hit(60))<.01,id+" damage: "+item.get(DataComponents.ATTRIBUTE_MODIFIERS).compute(Attributes.ATTACK_DAMAGE,1,EquipmentSlot.MAINHAND));
            check(Heritage.plan(item)==null,"legacy shortcut cannot produce a salvage receipt");
        }
        check(new ItemStack(Forging.HIIHIIROKANE_BLADE.get()).has(DataComponents.UNBREAKABLE),"legacy Nth durability");
        check(Metals.swallowed(20,5,true)==4&&Metals.swallowed(20,5,false)==8&&Metals.duelDamage(100,20)==9,"duel and absorption caps");
        var socket=Smithy.product(Plan.parse("0888800"),85,"Test","Nth Metal");
        var gem=new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse("eternia_artisans:gem")),2);
        var gemTag=new CompoundTag();gemTag.putInt("tier",3);gemTag.putInt("quality",8500);gemTag.putInt("mp",500);
        gem.set(DataComponents.CUSTOM_DATA,CustomData.of(gemTag));
        check(Inlays.install(socket,gem,false).isEmpty()&&gem.getCount()==1,"socket consumes one gem");
        check(!Inlays.install(socket,gem,false).isEmpty()&&gem.getCount()==1,"repeat gem refused");
        for(String id:new String[]{"eternia_dragonkind:inferno_claw","eternia:pyre_antler_horn"}){
            var part=new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(id)));
            check(Inlays.install(socket,part,false).isEmpty()&&part.isEmpty(),"socket part "+id);
        }
        var installed=socket.get(DataComponents.ATTRIBUTE_MODIFIERS);
        var saved=Heritage.read(socket); saved.putInt("forgeRev",0); socket.set(DataComponents.CUSTOM_DATA,CustomData.of(saved));
        Smithy.refresh(socket,Heritage.plan(socket));Smithy.refresh(socket,Heritage.plan(socket));
        check(installed.equals(socket.get(DataComponents.ATTRIBUTE_MODIFIERS)),"inlay refresh is idempotent");
        var ops=world.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
        socket=ItemStack.CODEC.parse(ops,ItemStack.CODEC.encodeStart(ops,socket).getOrThrow()).getOrThrow();
        check(installed.equals(socket.get(DataComponents.ATTRIBUTE_MODIFIERS))&&!Inlays.install(socket,gem,false).isEmpty(),"inlay survives saved-item reload");
        var plate=Smithy.product(Plan.parse("4666600"),85,"Test","Adamantite");
        for(String id:new String[]{"eternia_dragonkind:inferno_scale","eternia:barkmaul_hide"}){
            var part=new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(id)));
            check(Inlays.install(plate,part,false).isEmpty()&&part.isEmpty(),"armour socket "+id);
        }
        // A boss's trophy takes the place of a hunter's, a weaker boss's doesn't, and its words are there once.
        for(String[] c:new String[][]{{"eternia:toll_box","0"},{"eternia:dented_crown","1"},{"eternia:graduation_cap","0"}}){
            var part=new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(c[0])));
            Inlays.install(socket,part,false);check(part.getCount()==Integer.parseInt(c[1]),"trophy "+c[0]+" left "+part.getCount());
        }
        check(socket.get(DataComponents.LORE).lines().stream().filter(x->x.getString().startsWith("Boss trophy:")).count()==2&&socket.get(DataComponents.LORE).lines().stream().noneMatch(x->x.getString().startsWith("Apex")),"trophy lines "+socket.get(DataComponents.LORE).lines());
        var horn=new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse("eternia:tarrasque_plate")));
        check(Inlays.install(plate,horn,false).isEmpty()&&horn.isEmpty(),"boss plating");
        smith.setItemSlot(EquipmentSlot.MAINHAND,socket);
        check(Math.abs(Inlays.magic(smith)-.05)<.001,"gem magic");
        smith.setItemSlot(EquipmentSlot.MAINHAND,Smithy.product(Plan.parse("0888800"),60,"Test","Nth Metal"));
        var room=new net.minecraft.core.BlockPos(4,300,4);
        world.getChunkAt(room);world.getChunkAt(room.south(12));
        smith.snapTo(4.5,300,4.5,0,0);
        for(int thick:new int[]{0,2,9}){
            for(int z=0;z<9;z++)for(int y=0;y<2;y++)world.setBlock(room.offset(0,y,2+z),(z<thick?Blocks.STONE:Blocks.AIR).defaultBlockState(),2);
            var to=Metals.beyond(smith);
            check(thick==2?to!=null&&to.z>=8.3&&to.z<9.5:to==null,"phasing through "+thick+" blocks led to "+to);
        }
        for(int z=0;z<9;z++)for(int y=0;y<2;y++)world.setBlock(room.offset(0,y,2+z),Blocks.AIR.defaultBlockState(),2);
        smith.setItemSlot(EquipmentSlot.MAINHAND,Smithy.product(Plan.parse("0777700"),60,"Test","Aetherium"));
        check(Math.abs(Metals.magic(smith)-1.08)<.001,"Aetherium magic");
        smith.setItemSlot(EquipmentSlot.MAINHAND,Smithy.product(Plan.parse("3777700"),60,"Test","Aetherium"));
        check(Metals.magic(smith)==1,"a helmet in the hand gives nothing");
        smith.setItemSlot(EquipmentSlot.MAINHAND,hand);
        smith.setGameMode(mode);
        check(Heritage.growth(blade).xp()==104&&!Heritage.read(blade).contains("growth")&&blade.get(DataComponents.LORE).lines().size()==before
            &&blade.getMaxDamage()==life+50,"older growth is carried over once: "+Heritage.growth(blade)+" "+blade.getMaxDamage());
        check(Heritage.GROWTH.get().ignoreSwapAnimation(),"growth makes the held item dip");
        check(Heritage.rank(99)==0&&Heritage.rank(100)==1&&Heritage.rank(500)==2&&Heritage.rank(2000)==3,"growth");
        var at=new net.minecraft.core.BlockPos(4,300,4);
        world.getChunkAt(at);
        String[] stars=new String[4];
        for(int i=0;i<4;i++){
            var block=new net.minecraft.world.level.block.Block[]{Blocks.AIR,Blocks.SHORT_GRASS,Blocks.POPPY,Blocks.AIR}[i];
            world.setBlock(at.below(),Blocks.GRASS_BLOCK.defaultBlockState(),2);
            world.setBlock(at,block.defaultBlockState(),2);
            world.setBlock(at.east(2),(i==3?Blocks.OAK_PLANKS:Blocks.AIR).defaultBlockState(),2);
            stars[i]=String.valueOf(Starfall.safe(world,at));
        }
        for(var p:new net.minecraft.core.BlockPos[]{at,at.below(),at.east(2)})world.setBlock(p,Blocks.AIR.defaultBlockState(),2);
        check(String.join(" ",stars).equals("true true false false"),"stars land on open ground and grass, not on flowers or beside a house: "+String.join(" ",stars));
        swingNewForms(world);
        return "workshop OK: 11 recipes, 9 patterns, actual dagger and warhammer duel hits, inventory conservation, salvage receipts, older gear, metal gifts and phasing";
    }
}
