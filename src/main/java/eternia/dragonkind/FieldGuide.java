package eternia.dragonkind;

import eternia.text.Voice;
import java.util.List;
import java.io.*;
import java.nio.charset.StandardCharsets;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.*;
import net.minecraft.server.network.Filterable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.WrittenBookContent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

final class FieldGuide {
    private static final String MARK="EterniaDragonGuide";
    static final java.util.List<String[]> entries=new java.util.ArrayList<>();
    private static MutableComponent link(String label,int target){
        return Component.literal(label).withStyle(s->s.withColor(0x385059).withUnderlined(true)
            .withClickEvent(new ClickEvent.ChangePage(target)));
    }
    private static MutableComponent heading(String title){
        return Component.literal(title).withStyle(s->s.withBold(true).withColor(0x842e21));
    }
    private static WrittenBookContent read(){
        var pages=new java.util.ArrayList<Filterable<Component>>();
        Component first=Component.empty().append(heading("DRAGONKIND")).append("\nEternia field notes\n\n")
            .append(link("The hunt",2)).append("\n").append(link("Dens and eggs",5)).append("\n")
            .append(link("Crafting wings",9)).append("\n").append(link("First flight",11)).append("\n")
            .append(link("Earthfall",12)).append("\n").append(link("Affinities",14)).append("\n")
            .append(link("Tao matchups",26)).append("\n").append(link("Last advice",27)).append("\n").append(link("Launch Thrust",28)).append("\n").append(link("Awakening",29)).append("\n").append(link("Builds",30)).append(", ").append(link("Homes",31)).append(", ").append(link("Lairs",33));
        pages.add(Filterable.passThrough(first));
        try(var in=new BufferedReader(new InputStreamReader(FieldGuide.class.getResourceAsStream("/dragonkind_guide.txt"),StandardCharsets.UTF_8))){
            for(String line;(line=in.readLine())!=null;){
                int split=line.indexOf('|');
                entries.add(new String[]{line.substring(0,split),line.substring(split+1).replace("\\n","\n")});
                Component page=Component.empty().append(heading(line.substring(0,split))).append("\n")
                    .append(line.substring(split+1).replace("\\n","\n")).append("\n").append(link("Index",1));
                pages.add(Filterable.passThrough(page));
            }
        }catch(IOException ex){throw new UncheckedIOException(ex);}
        return new WrittenBookContent(Filterable.passThrough("Dragonkind Field Guide"),"Eternia",0,List.copyOf(pages),true);
    }
    private static final WrittenBookContent CONTENT=read();
    private static ItemStack book(){
        var stack=new ItemStack(Items.WRITTEN_BOOK);
        stack.set(DataComponents.WRITTEN_BOOK_CONTENT,CONTENT);
        return stack;
    }
    static void login(PlayerEvent.PlayerLoggedInEvent event){
        if(!(event.getEntity() instanceof ServerPlayer p)||p.isSpectator())return;
        var data=p.getPersistentData();
        var persisted=data.getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
        if(persisted.getBooleanOr(MARK,false))return;
        if(p.getInventory().getFreeSlot()<0){
            Voice.STORY.say("A field guide, and no hands free", "**Make room**, then type **/dragonbook**.").from("Dragon field guide").to(p);
            return;
        }
        issue(p);
    }
    static int issue(ServerPlayer p){
        var data=p.getPersistentData();
        var persisted=data.getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
        boolean paid=persisted.getBooleanOr(MARK,false)&&!p.isCreative();
        var hand=p.getMainHandItem();
        if(p.isSpectator()||paid&&!hand.is(Items.BOOK)){
            Voice.STORY.say("It needs blank pages", "Hold a **plain book** to bind a new one.").from("Dragon field guide").to(p);return 0;
        }
        if(paid&&hand.getCount()==1)p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,book());
        else {
            if(p.getInventory().getFreeSlot()<0||!p.addItem(book())){
                Voice.STORY.say("No room in your bags", "**Make room** for the field guide first.").from("Dragon field guide").to(p);return 0;
            }
            if(paid)hand.shrink(1);
        }
        persisted.putBoolean(MARK,true);data.put(Player.PERSISTED_NBT_TAG,persisted);
        return 1;
    }
}
