package eternia.artisans;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import java.util.Locale;

final class Honours {
    static void award(ServerPlayer p,String path,String criterion){
        var a=p.level().getServer().getAdvancements().get(Identifier.fromNamespaceAndPath(Artisans.ID,"cutting/"+path));
        if(a!=null)p.getAdvancements().award(a,criterion);
    }
    static void perfect(ServerPlayer p,int tier){
        String name=Rules.NAME[tier].toLowerCase(Locale.ROOT);
        award(p,"first","perfect");
        award(p,name,"perfect");
        award(p,"master",name);
    }
}
