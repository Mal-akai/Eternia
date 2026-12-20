package eternia.progress;

import java.util.ArrayList;
import java.util.List;
import eternia.client.EterniaUi;
import static eternia.client.EterniaUi.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** One discipline at a time. The graph and inspector remain usable as the data grows. */
final class TreeScreen extends Screen {
    private static final int NODE=24, STEP_X=68, STEP_Y=38, LEFT=10, TOP=48;
    private int slot, panX, panY;
    private String branch="body", selected, cachedBranch;
    private List<TreeData.Node> cachedNodes=List.of();
    private int minGX,minGY,maxGX,maxGY;
    TreeScreen() { super(Component.literal("Skill Tree")); }

    @Override public boolean isPauseScreen() { return false; }

    private boolean in(double x,double y,int a,int b,int w,int h) { return x>=a && x<a+w && y>=b && y<b+h; }
    private int inspectW() { return Math.min(180,Math.max(105,width/3)); }
    private int inspectX() { return width-10-inspectW(); }
    private int graphRight() { return inspectX()-8; }
    private int graphBottom() { return height-43; }
    private int cols() { return Math.max(1,(graphRight()-LEFT-8)/STEP_X); }
    private int rows() { return Math.max(1,(graphBottom()-TOP-18)/STEP_Y); }
    private List<TreeData.Node> nodes() {
        if(!branch.equals(cachedBranch)) {
            cachedBranch=branch;
            cachedNodes=TreeData.NODES.values().stream().filter(n->n.branch().equals(branch)).toList();
            minGX=cachedNodes.stream().mapToInt(TreeData.Node::x).min().orElse(0);
            minGY=cachedNodes.stream().mapToInt(TreeData.Node::y).min().orElse(0);
            maxGX=cachedNodes.stream().mapToInt(TreeData.Node::x).max().orElse(0);
            maxGY=cachedNodes.stream().mapToInt(TreeData.Node::y).max().orElse(0);
        }
        return cachedNodes;
    }
    private int minX() { nodes(); return minGX; }
    private int minY() { nodes(); return minGY; }
    private int maxPanX() { nodes(); return Math.max(0,maxGX-minGX+1-cols()); }
    private int maxPanY() { nodes(); return Math.max(0,maxGY-minGY+1-rows()); }
    private void clampPan() { panX=Math.max(0,Math.min(panX,maxPanX())); panY=Math.max(0,Math.min(panY,maxPanY())); }
    private int gx(TreeData.Node n) { return n.x()-minX()-panX; }
    private int gy(TreeData.Node n) { return n.y()-minY()-panY; }
    private int nx(TreeData.Node n) { return LEFT+42+gx(n)*STEP_X; }
    private int ny(TreeData.Node n) { return TOP+16+gy(n)*STEP_Y; }
    private boolean visible(TreeData.Node n) { return n.branch().equals(branch)&&gx(n)>=0&&gx(n)<cols()&&gy(n)>=0&&gy(n)<rows(); }
    private TreeData.Node at(double x,double y) {
        for(var n:nodes()) if(visible(n)&&in(x,y,nx(n)-NODE/2,ny(n)-NODE/2,NODE,NODE)) return n;
        return null;
    }
    private int tabW() { return Math.max(36,(width-20)/Math.max(1,TreeData.BRANCHES.size())); }
    private int slotW() { return Math.max(40,(width-28)/Math.max(1,Progress.SLOTS)); }
    private int slotX(int i) { return 10+i*(slotW()+4); }
    private int slotY() { return height-26; }
    private String trim(String s,int w) {
        if(font.width(s)<=w) return s;
        while(s.length()>1&&font.width(s+"…")>w) s=s.substring(0,s.length()-1);
        return s+"…";
    }
    private void text(GuiGraphicsExtractor g,String s,int x,int y,int c,int w) { g.text(font,trim(s,w),x,y,c,false); }
    private int wrap(GuiGraphicsExtractor g,String s,int x,int y,int w,int bottom,int c) {
        String line="";
        for(String word:s.split(" ")) {
            String next=line.isEmpty()?word:line+" "+word;
            if(font.width(next)>w&&!line.isEmpty()) {
                if(y+9>bottom)return y;
                text(g,line,x,y,c,w); y+=10; line=word;
            } else line=next;
        }
        if(!line.isEmpty()&&y+9<=bottom) { text(g,line,x,y,c,w); y+=10; }
        return y;
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt) {
        clampPan();
        var s=ProgressClient.state;
        var owned=s.nodes();
        // Opaque ink and brass frame replace the low-contrast translucent prototype.
        g.fill(0,0,width,height,0xf4101416);
        g.horizontalLine(10,width-11,25,EDGE);
        g.text(font,"Skill tree",12,12,GOLD,true);
        String pts=s.free()+" points";
        g.text(font,pts,width-12-font.width(pts),12,READY,true);

        int k=0;
        for(var b:TreeData.BRANCHES.values()) {
            int x=10+k++*tabW(), w=tabW()-3, c=accent(b.id());
            boolean active=b.id().equals(branch);
            frame(g,x,29,w,16,active?SLATE:WELL,active?c:EDGE);
            g.centeredText(font,b.name(),x+w/2,33,active?IVORY:MUTED);
        }
        frame(g,LEFT,TOP,graphRight()-LEFT,graphBottom()-TOP,WELL,EDGE);
        frame(g,inspectX(),TOP,inspectW(),graphBottom()-TOP,WELL,EDGE);

        // Tiny grid points provide orientation without obscuring labels.
        for(int x=LEFT+9;x<graphRight()-5;x+=12)
            for(int y=TOP+7;y<graphBottom()-18;y+=12) g.fill(x,y,x+1,y+1,0xff26302f);

        // Draw only visible same-branch connections. Cross-branch requirements appear in the inspector.
        for(var n:nodes()) if(visible(n)) for(String r:n.requires()) {
            var p=TreeData.NODES.get(r);
            if(p==null||!visible(p))continue;
            int x1=nx(p),y1=ny(p),x2=nx(n),y2=ny(n),mid=(y1+y2)/2;
            int c=owned.contains(n.id())?BRASS:owned.contains(r)?accent(branch):0xff3e4847;
            if(y1==y2)g.horizontalLine(Math.min(x1,x2),Math.max(x1,x2),y1,c);
            else {
                g.verticalLine(x1,Math.min(y1,mid),Math.max(y1,mid),c);
                g.horizontalLine(Math.min(x1,x2),Math.max(x1,x2),mid,c);
                g.verticalLine(x2,Math.min(y2,mid),Math.max(y2,mid),c);
            }
        }
        var hover=at(mx,my);
        for(var n:nodes()) if(visible(n)) {
            int x=nx(n),y=ny(n);
            boolean have=owned.contains(n.id()), ready=!have&&TreeData.available(n,owned)&&s.free()>=n.cost();
            boolean focused=n==hover||n.id().equals(selected);
            int c=have?GOLD:ready?READY:LOCK;
            if(focused)g.outline(x-14,y-14,28,28,IVORY);
            medallion(g,x-12,y-12,branch,c,have?GOLD:ready?accent(branch):LOCK,have||ready);
            if(n.ability()!=null)g.fill(x+7,y-9,x+10,y-6,have?GOLD:accent(branch));
            int equipped=n.ability()==null?-1:s.slots().indexOf(n.ability());
            if(equipped>=0)g.text(font,trim(keyName(equipped),12),x-11,y-11,IVORY,true);
            g.centeredText(font,trim(n.name(),STEP_X-8),x,y+14,have?GOLD:ready?IVORY:MUTED);
        }

        // Four navigation buttons allow arbitrarily large rectangular trees, with no off-screen purchases.
        int navY=graphBottom()-14;
        nav(g,LEFT+6,navY,"<",panX>0);
        nav(g,LEFT+23,navY,">",panX<maxPanX());
        nav(g,LEFT+40,navY,"^",panY>0);
        nav(g,LEFT+57,navY,"v",panY<maxPanY());
        String count=nodes().stream().filter(n->owned.contains(n.id())).count()+"/"+nodes().size();
        g.text(font,count,graphRight()-7-font.width(count),navY+2,MUTED,false);
        TreeData.Node detail=hover!=null?hover:TreeData.NODES.get(selected);
        if(detail==null||!detail.branch().equals(branch))detail=nodes().stream().findFirst().orElse(null);
        inspector(g,detail,owned,s.free());

        for(int i=0;i<Progress.SLOTS;i++) {
            int x=slotX(i), y=slotY();
            var a=Abilities.ALL.get(i<s.slots().size()?s.slots().get(i):"");
            frame(g,x,y,slotW(),17,i==slot?SLATE:WELL,i==slot?GOLD:EDGE);
            text(g,keyName(i)+": "+(a==null?"Empty":a.name()),x+5,y+4,i==slot?GOLD:IVORY,slotW()-10);
        }
        super.extractRenderState(g,mx,my,dt);
        // Compact GUI scaling cannot always fit the full description in the inspector.
        if(hover!=null&&height<230) {
            var lines=new ArrayList<Component>();
            lines.add(Component.literal(hover.name()).withColor(GOLD));
            lines.add(Component.literal(hover.description()).withColor(IVORY));
            var a=hover.ability()==null?null:Abilities.ALL.get(hover.ability());
            if(a!=null) {
                lines.add(Component.literal(a.description()).withColor(IVORY));
                lines.add(Component.literal(a.cost()+" "+a.fuel().name()+" · "+a.cooldownTicks()/20+"s recharge").withColor(accent(hover.branch())));
            }
            lines.add(Component.literal(hover.cost()+" points").withColor(READY));
            for(String id:hover.requires())if(!owned.contains(id)&&TreeData.NODES.containsKey(id))
                lines.add(Component.literal("Needs: "+TreeData.NODES.get(id).name()).withColor(WARN));
            g.setComponentTooltipForNextFrame(font,lines,mx,my);
        }
    }

    private void nav(GuiGraphicsExtractor g,int x,int y,String label,boolean enabled) {
        frame(g,x,y,14,12,WELL,enabled?BRASS:LOCK); g.centeredText(font,label,x+7,y+2,enabled?IVORY:LOCK);
    }
    private void inspector(GuiGraphicsExtractor g,TreeData.Node n,List<String> owned,int free) {
        int x=inspectX()+8,y=TOP+8,w=inspectW()-16,bottom=graphBottom()-8;
        if(n==null) { wrap(g,"No nodes in this discipline yet.",x,y,w,bottom,MUTED);return; }
        boolean have=owned.contains(n.id()), ready=TreeData.available(n,owned)&&free>=n.cost();
        var a=n.ability()==null?null:Abilities.ALL.get(n.ability());
        y=wrap(g,n.name(),x,y,w,bottom,GOLD)+3;
        y=wrap(g,have?"Learned":ready?"Available":"Locked",x,y,w,bottom,have?GOLD:ready?READY:WARN);
        if(!have)y=wrap(g,n.cost()+" points",x,y,w,bottom,free>=n.cost()?IVORY:WARN);
        y+=3;
        if(y<bottom)g.horizontalLine(x,x+w-1,y,EDGE);
        y+=5;
        String hint=have?(a!=null?"Click to equip on "+keyName(slot):"Already learned"):ready?"Click node to learn":"Requires more progress";
        // Reserve room for the actionable state and prerequisites before the long description.
        y=wrap(g,hint,x,y,w,bottom,have?GOLD:ready?READY:MUTED)+3;
        var missing=new ArrayList<String>();
        for(String id:n.requires())if(!owned.contains(id)&&TreeData.NODES.containsKey(id))missing.add(TreeData.NODES.get(id).name());
        if(!missing.isEmpty())y=wrap(g,"Needs: "+String.join(", ",missing),x,y,w,bottom,WARN)+3;
        if(a!=null)y=wrap(g,a.cost()+" "+a.fuel().name().toLowerCase(java.util.Locale.ROOT)+" · "+a.cooldownTicks()/20+"s recharge",x,y,w,bottom,accent(n.branch()))+3;
        wrap(g,a!=null?a.description():n.description(),x,y,w,bottom,IVORY);
    }

    static String keyName(int i) {
        String k=ProgressClient.CAST[i].getTranslatedKeyMessage().getString();
        return k.length()>8?k.substring(0,8):k;
    }

    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event,boolean doubleClick) {
        double x=event.x(),y=event.y();
        if(event.button()!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT)return super.mouseClicked(event,doubleClick);
        int k=0;
        for(var b:TreeData.BRANCHES.values()) {
            if(in(x,y,10+k*tabW(),29,tabW()-3,16)) {branch=b.id();panX=panY=0;selected=null;return true;} k++;
        }
        for(int i=0;i<Progress.SLOTS;i++)if(in(x,y,slotX(i),slotY(),slotW(),17)){slot=i;return true;}
        int navY=graphBottom()-14;
        if(in(x,y,LEFT+6,navY,14,12)){panX--;clampPan();return true;}
        if(in(x,y,LEFT+23,navY,14,12)){panX++;clampPan();return true;}
        if(in(x,y,LEFT+40,navY,14,12)){panY--;clampPan();return true;}
        if(in(x,y,LEFT+57,navY,14,12)){panY++;clampPan();return true;}
        var n=at(x,y);
        if(n!=null) {
            selected=n.id();
            var s=ProgressClient.state;
            if(s.nodes().contains(n.id())) {
                if(n.ability()!=null)ClientPacketDistributor.sendToServer(new ProgressAction(ProgressAction.ASSIGN,n.ability(),slot));
            } else if(TreeData.available(n,s.nodes())&&s.free()>=n.cost())
                ClientPacketDistributor.sendToServer(new ProgressAction(ProgressAction.BUY,n.id(),0));
            return true;
        }
        return super.mouseClicked(event,doubleClick);
    }
}
