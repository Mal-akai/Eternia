package eternia.artisans;

import java.util.*;
import com.google.gson.JsonObject;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.stats.Stats;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import static eternia.artisans.Artisans.*;

/**
 * The one enchanting system: gear, books and paper on the enchanting table, magic ink in place of lapis, and a pattern
 * traced by hand in place of the lottery. The ink's quality sets the level written and which enchantments are open.
 * The table's list is worked out here for both sides, so the server can check what the screen offered.
 */
public final class Enchanting {
    private Enchanting(){}
    static final int COST=20, TREASURE=2;
    /** Chance that writing leaves the ink unused, by Craft rank. */
    private static final double[] THRIFT={0,.25,.5};

    private record Info(int ink,int mark,String does,boolean past){}
    private static final Map<String,Info> INFO=load();
    private static Map<String,Info> load(){
        var out=new HashMap<String,Info>();
        for(var e:eternia.word.SpecPowers.readPublic("/eternia/registry/enchanting.json").getAsJsonObject("enchantments").entrySet()){
            JsonObject o=e.getValue().getAsJsonObject();
            out.put(e.getKey(),new Info(o.get("ink").getAsInt(),o.get("mark").getAsInt(),o.get("does").getAsString(),!o.has("past")||o.get("past").getAsBoolean()));
        }
        return Map.copyOf(out);
    }
    private static Info info(Holder<Enchantment> h){
        String id=id(h);var known=INFO.get(id);
        return known!=null?known:new Info(h.value().getMaxLevel()==1?TREASURE:0,Math.floorMod(id.hashCode(),Glyph.lines.length),"",true);
    }
    private static String id(Holder<Enchantment> h){return h.unwrapKey().orElseThrow().identifier().toString();}

    /** One line of the table's list. locked says what is missing, or is null when it can be written now. */
    record Row(String key,Component name,String does,int mark,int mana,Component locked){}

    /** The level this ink writes: one per quality up to the enchantment's maximum, then Mythic goes one past it and Transcendent two. */
    static int level(Holder<Enchantment> h,int ink){
        var info=info(h);int max=h.value().getMaxLevel();
        if(ink<info.ink)return 0;
        return ink>=5&&max>1?info.past?max+ink-4:max:Math.min(ink+1,max);
    }
    // Amplification belongs to the finished item. Never bypass ink requirements or amplify binary effects.
    static int writeLevel(ItemStack item,Holder<Enchantment> h,int ink){
        int base=level(h,ink);
        return base==0||h.value().getMaxLevel()==1?base:base+Math.clamp(tag(item).getIntOr("runicBoost",0),0,2);
    }
    static List<String> about(int ink){
        var out=new ArrayList<String>();
        String[] roman={"I","II","III","IV","V"};
        out.add(ink<5?"Enchants up to **level "+roman[ink]+"**":"Enchants **"+(ink==5?"1 level":"2 levels")+" past the maximum**");
        String[] opens={null,"Opens **Fortune**, **Looting** and **Fire Aspect**","Opens **Silk Touch** and **Infinity**","Opens **Swift Sneak** and **Wind Burst**","Opens **Mending**",null,null};
        if(opens[ink]!=null)out.add(opens[ink]);
        out.add("Use it at an **enchanting table**");
        if(ink==0)out.add("Craft it with **crystal dust** for better ink");
        return out;
    }

    static boolean accepts(ItemStack item){
        return item.is(Items.PAPER)||item.is(Items.BOOK)||item.is(Runes.BOOKLET.get())||EnchantmentHelper.canStoreEnchantments(item);
    }
    /** Everything this item could still take, writable lines first. ink is -1 while the ink slot is empty. */
    static List<Row> rows(HolderLookup.Provider registries,ItemStack item,int ink,boolean monarch){
        if(item.isEmpty()||!accepts(item))return List.of();
        var open=new ArrayList<Row>();var closed=new TreeMap<Integer,List<Row>>();
        boolean book=item.is(Items.BOOK),spells=book||item.is(Items.PAPER)||item.is(Runes.BOOKLET.get());
        if(!spells||book){
            var now=EnchantmentHelper.getEnchantmentsForCrafting(item);
            var all=registries.lookupOrThrow(Registries.ENCHANTMENT).listElements().filter(h->!h.is(EnchantmentTags.CURSE))
                .sorted(Comparator.comparing((Holder.Reference<Enchantment> h)->id(h))).toList();
            for(var h:all){
                if(!book&&!item.is(Items.ENCHANTED_BOOK)&&!item.supportsEnchantment(h))continue;
                int have=now.getLevel(h),better=0;
                while(better<Ink.ALL.size()&&writeLevel(item,h,better)<=have)better++;
                if(better==Ink.ALL.size())continue; // nothing left to gain
                int write=writeLevel(item,h,ink);boolean ready=write>have;
                Component locked=null;int order=0;
                var clash=now.keySet().stream().filter(o->!o.equals(h)&&!Enchantment.areCompatible(h,o)).findFirst();
                if(clash.isPresent()){locked=Component.literal("Clashes with ").append(clash.get().value().description());order=99;}
                else if(!ready){locked=Component.literal("Needs ").append(Ink.label(better));order=better;}
                var info=info(h);
                var row=new Row(id(h),name(h,ready?write:writeLevel(item,h,better)),info.does,info.mark,COST,locked);
                if(locked==null)open.add(row);else closed.computeIfAbsent(order,k->new ArrayList<>()).add(row);
            }
            if(!book&&!item.is(Items.ENCHANTED_BOOK)&&!tag(item).contains("bladeSeal")
                &&item.supportsEnchantment(registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FIRE_ASPECT)))
                for(var f:List.of(Formula.EMBER,Formula.FROST)){
                    if(!WordRegistry.spellEnabled(f))continue;
                    boolean fire=f==Formula.EMBER;
                    magic(open,closed,ink,monarch,new Row("charge:"+f,Component.literal(fire?"Flame Charge":"Frost Charge"),
                        "Your next **4 hits** "+(fire?"set enemies **on fire**.":"**slow** enemies."),fire?8:17,COST,null));
                }
        }
        if(spells){
            int known=tag(item).getIntOr("pages",0);
            for(var f:Formula.values())if((known&f.bit())==0&&WordRegistry.spellEnabled(f)){
                boolean scroll=item.is(Items.PAPER);
                magic(open,closed,ink,monarch,new Row("spell:"+f,Component.literal("Spell: "+f.title),
                    scroll?"A scroll that casts it **once**. Anyone can use it.":"A **grimoire** page. Costs **"+f.cost+" Mana** each time you cast it.",10+f.ordinal(),scroll?f.cost:0,null));
            }
        }
        closed.values().forEach(open::addAll);
        return open;
    }
    private static void magic(List<Row> open,SortedMap<Integer,List<Row>> closed,int ink,boolean monarch,Row row){
        Component locked=!monarch?Component.literal("Needs a Monarch"):ink<0?Component.literal("Needs ").append(Ink.label(0)):null;
        if(locked==null)open.add(row);
        else closed.computeIfAbsent(monarch?0:98,k->new ArrayList<>()).add(new Row(row.key,row.name,row.does,row.mark,row.mana,locked));
    }
    private static Component name(Holder<Enchantment> h,int level){
        return Component.empty().append(h.value().description()).append(h.value().getMaxLevel()==1?"":" "+Component.translatable("enchantment.level."+level).getString());
    }
    /** What an enchantment costs this soul: 20 Mana, or all it can hold if that is less, so halflings can enchant too. */
    static int mana(Row row,int most){return row.key.startsWith("spell:")||row.key.startsWith("charge:")?row.mana:Math.min(row.mana,most);}

    /** Writes one line of the list. Returns the finished item, or null with nothing spent. */
    static ItemStack write(ServerPlayer p,ItemStack item,ItemStack inks,String key,int[] stroke){
        var d=Meditation.journal(p);boolean free=p.hasInfiniteMaterials();
        int ink=Ink.tier(inks);
        var row=rows(p.registryAccess(),item,ink,Cultivation.monarch(d)).stream().filter(r->r.key.equals(key)&&r.locked==null).findFirst().orElse(null);
        if(row==null||ink<0)return null;
        if(!Glyph.matches(row.mark,stroke)){tell(p,"The pattern faded. Your ink is safe.");return null;}
        int mana=mana(row,Cultivation.manaMax(d));
        String[] kind=key.split(":",2);
        var formula=kind[0].equals("spell")||kind[0].equals("charge")?Formula.valueOf(kind[1]):null;
        if(!free&&!(formula!=null&&mana>0?Runes.payMagik(p,formula,mana):PlayerPoints.payMana(p,mana))){
            tell(p,"You need "+mana+" Mana"+(formula==null?".":" and any ambient Magikas."));return null;
        }
        ItemStack out;int level=1;
        if(kind[0].equals("spell"))out=Runes.page(p,item,formula);
        else if(kind[0].equals("charge")){out=item.copy();Runes.bind(p,out,formula);}
        else{
            var h=p.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(net.minecraft.resources.ResourceKey.create(Registries.ENCHANTMENT,Identifier.parse(key))).orElseThrow();
            level=writeLevel(item,h,ink);
            out=item.is(Items.BOOK)?new ItemStack(Items.ENCHANTED_BOOK):item.copy();
            out.enchant(h,level);
        }
        boolean saved=RNG.nextDouble()<1-(1-THRIFT[Soul.rank(d,2)])*(1-eternia.progress.Crafts.part(p,eternia.progress.Crafts.Kind.INK));
        if(!free&&!saved)saved=eternia.progress.Crafts.consumeInkGift(p);
        if(!free&&!saved)inks.shrink(1);
        p.awardStat(Stats.ENCHANT_ITEM);
        eternia.guide.Guide.mark(p,"enchant");
        eternia.science.Research.traced(p,key);
        eternia.folk.Civic.did(p,"enchant");
        CriteriaTriggers.ENCHANTED_ITEM.trigger(p,out,level);
        tell(p,row.name.getString()+" written"+(saved&&!free?" • the ink was saved":""));
        return out;
    }

    static void register(){
        var bus=net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
        bus.addListener(Enchanting::table);bus.addListener(Enchanting::anvil);
    }
    /** Every enchanting table opens Eternia's screen. Items with a use of their own there keep it. */
    static void table(RightClickBlock e){
        if(!e.getLevel().getBlockState(e.getPos()).is(Blocks.ENCHANTING_TABLE)
            &&!e.getLevel().getBlockState(e.getPos()).is(eternia.forging.Stations.engraver()))return;
        if(e.getItemStack().getItem() instanceof com.eternia.dungeons.DungeonKeyFragmentItem||e.getEntity().isSecondaryUseActive()&&!e.getItemStack().isEmpty())return;
        e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);
        if(e.getHand()!=InteractionHand.MAIN_HAND||!(e.getEntity() instanceof ServerPlayer p)||p.isSpectator()||!p.isAlive())return;
        var at=e.getPos().immutable();
        p.openMenu(new SimpleMenuProvider((id,inv,who)->new EnchantingMenu(id,inv,net.minecraft.world.inventory.ContainerLevelAccess.create(p.level(),at)),
            Component.translatable("block.minecraft.enchanting_table")));
    }
    /** Minecraft's anvil cuts everything down to the usual maximum. A level from Mythic or Transcendent ink survives it. */
    static void anvil(AnvilUpdateEvent e){
        if(e.getOutput().isEmpty())return;
        var left=EnchantmentHelper.getEnchantmentsForCrafting(e.getLeft());var right=EnchantmentHelper.getEnchantmentsForCrafting(e.getRight());
        EnchantmentHelper.updateEnchantments(e.getOutput(),all->{
            for(var h:Set.copyOf(all.keySet()))all.upgrade(h,Math.max(left.getLevel(h),right.getLevel(h)));
        });
    }

    /** Launch test: the real menu with real stacks, every pattern, every quality of ink, and nothing spent on a refusal. */
    public static String test(ServerPlayer p){
        var was=Meditation.journal(p).copy();var mode=p.gameMode.getGameModeForPlayer();
        var bad=new ArrayList<String>();
        try{
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            var d=Meditation.journal(p);
            d.putBoolean("monarch",true);d.putString(eternia.race.Birth.AS,"human");d.putInt("allocation",0);d.putInt("workers",200);
            var reg=p.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
            for(var h:reg.listElements().toList()){
                if(h.is(EnchantmentTags.CURSE))continue;
                if(id(h).startsWith("minecraft:")&&!INFO.containsKey(id(h)))bad.add("no entry for "+id(h));
                if(!Glyph.matches(info(h).mark,Glyph.pack(Glyph.guide(info(h).mark))))bad.add("pattern of "+id(h));
            }
            for(String id:INFO.keySet())if(reg.get(Identifier.parse(id)).isEmpty())bad.add("unknown "+id);
            String[][] cases={
                // item, ink, what to write, the level expected (0: refused)
                {"diamond_sword","0","minecraft:sharpness","1"},{"diamond_sword","3","minecraft:sharpness","4"},{"diamond_sword","4","minecraft:sharpness","5"},
                {"diamond_sword","5","minecraft:sharpness","6"},{"diamond_sword","6","minecraft:sharpness","7"},{"diamond_sword","0","minecraft:looting","0"},
                {"diamond_pickaxe","1","minecraft:silk_touch","0"},{"diamond_pickaxe","2","minecraft:silk_touch","1"},{"diamond_pickaxe","6","minecraft:silk_touch","1"},
                {"diamond_boots","3","minecraft:mending","0"},{"diamond_boots","4","minecraft:mending","1"},{"diamond_boots","6","minecraft:depth_strider","3"},
                {"diamond_pickaxe","4","minecraft:sharpness","0"},{"book","2","minecraft:protection","3"}};
            for(var c:cases){
                var item=new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(c[0])));
                var inks=new ItemStack(Ink.ALL.get(Integer.parseInt(c[1])).get(),2);
                PlayerPoints.fill(p);int mana=Cultivation.mana(Meditation.journal(p)),want=Integer.parseInt(c[3]);
                var out=attempt(p,item,inks,c[2],true);
                int got=EnchantmentHelper.getEnchantmentsForCrafting(out).getLevel(reg.getOrThrow(net.minecraft.resources.ResourceKey.create(Registries.ENCHANTMENT,Identifier.parse(c[2]))));
                int spent=mana-Cultivation.mana(Meditation.journal(p));
                if(got!=want||inks.getCount()!=(want>0?1:2)||spent!=(want>0?COST:0))bad.add(String.join(" ",c)+" got "+got+", "+inks.getCount()+" ink left, "+spent+" Mana spent");
            }
            PlayerPoints.fill(p);
            var forged=eternia.forging.Smithy.testBlade(p);
            var enhanced=attempt(p,forged,new ItemStack(Ink.ALL.get(6).get()),"minecraft:sharpness",true);
            if(enhanced.getEnchantments().getLevel(reg.getOrThrow(Enchantments.SHARPNESS))!=9)
                bad.add("Pure Mythril did not amplify Sharpness VII to IX");
            if(writeLevel(forged,reg.getOrThrow(Enchantments.MENDING),6)!=1||writeLevel(forged,reg.getOrThrow(Enchantments.MENDING),0)!=0)
                bad.add("Pure Mythril bypassed a single-level or ink restriction");
            PlayerPoints.fill(p);
            var ink=new ItemStack(Ink.ALL.get(3).get(),4);var sword=new ItemStack(Items.DIAMOND_SWORD);
            if(attempt(p,sword,ink,"minecraft:sharpness",false).isEnchanted()||ink.getCount()!=4)bad.add("a wrong pattern wrote or cost ink");
            sword=attempt(p,sword,ink,"minecraft:sharpness",true);
            if(attempt(p,sword,ink,"minecraft:smite",true).getEnchantments().size()!=1)bad.add("Smite joined Sharpness");
            if(ink.getCount()!=3)bad.add("a refusal cost ink");
            if(!attempt(p,sword,ink,"charge:EMBER",true).has(DataComponents.CUSTOM_DATA))bad.add("flame charge");
            PlayerPoints.fill(p);
            if(!attempt(p,new ItemStack(Items.PAPER),ink,"spell:EMBER",true).is(Runes.SCROLL.get()))bad.add("scroll");
            if(!attempt(p,new ItemStack(Items.BOOK),ink,"spell:EMBER",true).is(Runes.BOOKLET.get()))bad.add("grimoire");
            d.putString(eternia.race.Birth.AS,eternia.race.Birth.HALFLING);PlayerPoints.fill(p);
            if(!attempt(p,new ItemStack(Items.DIAMOND_SWORD),new ItemStack(Ink.ALL.get(0).get()),"minecraft:sharpness",true).isEnchanted())bad.add("a halfling cannot enchant");
            PlayerPoints.fill(p);
            var over=attempt(p,new ItemStack(Items.DIAMOND_SWORD),new ItemStack(Ink.ALL.get(6).get()),"minecraft:sharpness",true);
            var event=new AnvilUpdateEvent(over,over,null,over.copy(),1,1,p);
            EnchantmentHelper.updateEnchantments(event.getOutput(),m->m.set(reg.getOrThrow(Enchantments.SHARPNESS),5));
            anvil(event);
            if(event.getOutput().getEnchantments().getLevel(reg.getOrThrow(Enchantments.SHARPNESS))!=7)bad.add("the anvil cut Sharpness VII down");
            var recipes=p.level().getServer().getRecipeManager();
            for(int t=0;t<Ink.ALL.size();t++){
                var key=net.minecraft.resources.ResourceKey.create(Registries.RECIPE,Identifier.fromNamespaceAndPath(ID,Ink.id(t)));
                if(recipes.byKey(key).isEmpty())bad.add("no recipe for "+Ink.id(t));
            }
        }catch(Exception e){org.slf4j.LoggerFactory.getLogger("EterniaSmoke").error("Eternia smoke: enchanting",e);bad.add(e.toString());
        }finally{
            p.setGameMode(mode);Meditation.replaceJournal(p,was);Energy.sync(p);
        }
        return "enchanting table "+(bad.isEmpty()?"OK":"FAILED "+bad);
    }
    /** Used by the native-law launch check: a real traced enchant consumes the one-use opportunity, not ink. */
    public static boolean testInkGift(ServerPlayer p){
        var d=Meditation.journal(p);d.putBoolean("monarch",true);d.putInt("allocation",0);d.putInt("workers",200);
        for(int n=0;n<12;n++){
            PlayerPoints.fill(p);var ink=new ItemStack(Ink.ALL.get(0).get(),2);
            var out=attempt(p,new ItemStack(Items.DIAMOND_SWORD),ink,"minecraft:sharpness",true);
            if(!out.isEnchanted()||ink.getCount()!=2)return false;
            if(!eternia.progress.Crafts.hasInkGift(p))return !eternia.progress.Crafts.consumeInkGift(p);
        }
        return false;
    }
    private static ItemStack attempt(ServerPlayer p,ItemStack item,ItemStack ink,String key,boolean well){
        var menu=new EnchantingMenu(0,p.getInventory(),net.minecraft.world.inventory.ContainerLevelAccess.NULL);
        menu.getSlot(0).set(item.copy());menu.getSlot(1).set(ink);
        int mark=rows(p.registryAccess(),item,Ink.ALL.size()-1,true).stream().filter(r->r.key.equals(key)).mapToInt(Row::mark).findFirst().orElse(0);
        menu.write(p,key,Glyph.pack(Glyph.guide(well?mark:(mark+1)%Glyph.lines.length)));
        return menu.getSlot(0).getItem();
    }
}
