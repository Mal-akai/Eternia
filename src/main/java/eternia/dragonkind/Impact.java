package eternia.dragonkind;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

// Server selects the effect and contact point. Only the client builds its mesh.
record Impact(double x,double y,double z,int radius,Signature kind,int phase) implements CustomPacketPayload {
    static final Type<Impact> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(Dragonkind.ID,"impact"));
    public Type<Impact> type(){return TYPE;}
    static final StreamCodec<RegistryFriendlyByteBuf,Impact> CODEC=new StreamCodec<>(){
        public Impact decode(RegistryFriendlyByteBuf b){return new Impact(b.readDouble(),b.readDouble(),b.readDouble(),b.readInt(),b.readEnum(Signature.class),b.readInt());}
        public void encode(RegistryFriendlyByteBuf b,Impact p){
            b.writeDouble(p.x);b.writeDouble(p.y);b.writeDouble(p.z);b.writeInt(p.radius);b.writeEnum(p.kind);b.writeInt(p.phase);
        }
    };
    static void send(ServerLevel w,Vec3 p,int r,Signature kind){
        PacketDistributor.sendToPlayersNear(w,null,p.x,p.y,p.z,80,new Impact(p.x,p.y,p.z,r,kind,0));
        if(r>=4&&(kind!=Signature.MIRAGE||r<=5)){
            var id=ResourceLocation.fromNamespaceAndPath(Dragonkind.ID,"crest_"+kind.power);
            w.playSound(null,net.minecraft.core.BlockPos.containing(p),net.minecraft.sounds.SoundEvent.createVariableRangeEvent(id),
                net.minecraft.sounds.SoundSource.PLAYERS,kind==Signature.DAWN?.28f:.88f,kind==Signature.FAULT?.82f:1f);
        }
    }
    static void ascend(ServerLevel w,Vec3 o,Ascension a,boolean finish){
        PacketDistributor.sendToPlayersNear(w,null,o.x,o.y,o.z,96,new Impact(o.x,o.y,o.z,a.radius,a.art,finish?2:1));
        var id=ResourceLocation.fromNamespaceAndPath(Dragonkind.ID,finish?"ascend_"+a.id:"crest_"+a.art.power);
        w.playSound(null,net.minecraft.core.BlockPos.containing(o),net.minecraft.sounds.SoundEvent.createVariableRangeEvent(id),
            net.minecraft.sounds.SoundSource.PLAYERS,finish?.92f:.65f,finish?1f:.83f);
    }
    record Pulse(Impact impact,long start){}
    static final java.util.ArrayDeque<Pulse> pulses=new java.util.ArrayDeque<>();
    static java.lang.ref.WeakReference<net.minecraft.world.level.Level> world=new java.lang.ref.WeakReference<>(null);
    void accept(net.minecraft.world.level.Level level){
        if(phase<0||phase>2||!level.isClientSide||radius<=0||radius>60||!Double.isFinite(x+y+z))return;
        if(world.get()!=level){world=new java.lang.ref.WeakReference<>(level);pulses.clear();}
        if(pulses.size()>=12)pulses.removeFirst();
        pulses.addLast(new Pulse(this,level.getGameTime()));
    }
}
