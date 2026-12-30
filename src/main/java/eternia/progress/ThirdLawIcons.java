package eternia.progress;

import eternia.port.PortGui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** Ability and native skill glyphs from the third law atlas. */
final class ThirdLawIcons {
    private ThirdLawIcons(){}
    private static final Identifier ATLAS=Identifier.fromNamespaceAndPath("eternia","textures/gui/third_law_atlas.png");
    private static final String[] ROWS={
        "path_gather_transcendent",
        "path_bind_mythic",
        "path_bind_transcendent",
        "path_guard_mythic",
        "path_grow_mythic",
        "path_grow_transcendent",
        "path_endure_mythic",
        "path_endure_transcendent",
        "path_mend_mythic",
        "path_purify_mythic",
        "path_purify_transcendent",
        "path_kindle_mythic",
        "path_kindle_transcendent",
        "path_freeze_mythic",
        "path_freeze_transcendent",
        "path_slow_mythic",
        "path_slow_transcendent",
        "path_reflect_mythic",
        "path_reflect_transcendent",
        "path_reveal_mythic"
    };
    static boolean draw(GuiGraphicsExtractor g,String id,int x,int y,int size){
        for(int row=0;row<ROWS.length;row++){
            String path=ROWS[row];int col=id.equals(path)?0:-1;
            if(col<0&&id.startsWith(path+"_")&&id.length()==path.length()+2){
                int n=id.charAt(id.length()-1)-'0';if(n>=1&&n<=5)col=n;
            }
            if(col>=0){PortGui.blit(g,ATLAS,x,y,size,size,col*16,row*16,16,16,96,320);return true;}
        }
        return false;
    }
}
