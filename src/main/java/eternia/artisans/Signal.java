package eternia.artisans;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

record Signal(int mode,int token,int tier,int step,int misses,int score,int x,int y,int details) implements CustomPacketPayload {
    Signal(int mode,int token,int tier,int step,int misses,int score,int x,int y){
        this(mode,token,tier,step,misses,score,x,y,0);
    }
    static final Type<Signal> TYPE=new Type<>(Identifier.fromNamespaceAndPath(Artisans.ID,"work"));
    public Type<Signal> type(){return TYPE;}
    static final StreamCodec<RegistryFriendlyByteBuf,Signal> CODEC=StreamCodec.of(
        (b,s)->{for(int i:new int[]{s.mode,s.token,s.tier,s.step,s.misses,s.score,s.x,s.y,s.details})b.writeInt(i);},
        b->new Signal(b.readInt(),b.readInt(),b.readInt(),b.readInt(),b.readInt(),b.readInt(),b.readInt(),b.readInt(),b.readInt()));
}
