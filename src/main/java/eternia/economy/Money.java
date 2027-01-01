package eternia.economy;

import eternia.text.Voice;
import java.util.*;
import com.eternia.glory.GloryLedger;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.registries.*;
import static net.minecraft.commands.Commands.*;

/** Physical, freely exchangeable money. No link to Glory, no recipe that mints money from metal. */
public final class Money {
    private Money() {}
    public enum Coin {
        COPPER("copper",1), SILVER("silver",10), GOLD("gold",100), PLATINUM("platinum",1000);
        public final String id;
        public final int value;
        Coin(String id,int value){this.id=id;this.value=value;}
        public static Coin from(String id){for(Coin c:values())if(c.id.equals(id))return c;return null;}
    }
    private static final int MAIN=36;
    private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems("eternia");
    private static final Map<Coin,DeferredItem<Item>> COINS=new EnumMap<>(Coin.class);
    static {for(Coin c:Coin.values())COINS.put(c,ITEMS.registerItem(c.id+"_currency_coin",Item::new,()->new Item.Properties().stacksTo(64)));}
    public static Item item(Coin c){return COINS.get(c).get();}
    public static void register(IEventBus bus){
        ITEMS.register(bus);
        // The former Glory creative tab contains all denominations and the God Coin.
        NeoForge.EVENT_BUS.addListener(Money::commands);
        Market.register();
    }
    public static boolean isCoin(Item candidate){
        for(Coin c:Coin.values())if(candidate==item(c))return true;
        return false;
    }
    public static int value(ItemStack stack){
        if(!stack.isEmpty())for(Coin c:Coin.values())if(stack.is(item(c)))return c.value;
        return 0;
    }
    static ItemStack[] snapshot(ServerPlayer p){
        var a=new ItemStack[MAIN];for(int i=0;i<MAIN;i++)a[i]=p.getInventory().getItem(i).copy();return a;
    }
    static long total(ItemStack[] slots){
        long n=0;for(ItemStack s:slots)n+=(long)value(s)*s.getCount();return n;
    }
    public static long balance(ServerPlayer p){return total(snapshot(p));}
    private static GloryLedger ledger(ServerPlayer p){return GloryLedger.get(p.level().getServer());}
    public static long bank(ServerPlayer p){return ledger(p).ordinaryBalance(p.getUUID());}
    private static boolean canBank(ServerPlayer p){return p.isAlive()&&!p.isCreative()&&!p.isSpectator()&&!eternia.creation.Creation.pending(p);}
    /** A balance in copper units; return a human-readable failure or success for both commands and the shared screen. */
    public static String deposit(ServerPlayer p,long wanted){
        if(!canBank(p)||wanted<=0)return "Deposit refused.";
        var before=snapshot(p);long carried=total(before);long amount=Math.min(wanted,carried);
        if(amount==0)return "No ordinary coins to deposit.";
        if(wanted!=Long.MAX_VALUE&&wanted>carried)return "Not enough carried ordinary coins.";
        if(bank(p)>Long.MAX_VALUE-amount)return "Bank capacity exceeded.";
        var after=plan(before,carried-amount,null,0);
        if(after==null)return "Not enough space to make change.";
        ledger(p).setOrdinary(p.getUUID(),bank(p)+amount);commit(p,after);
        return "Deposited "+format(amount)+".";
    }
    public static String withdraw(ServerPlayer p,long amount){
        if(!canBank(p)||amount<=0||bank(p)<amount)return "Withdrawal refused: not enough banked ordinary coins.";
        var before=snapshot(p);long carried=total(before);
        if(amount>2304000L||carried>2304000L-amount)return "Not enough inventory capacity.";
        var after=plan(before,carried+amount,null,0);
        if(after==null)return "Not enough inventory space; nothing withdrawn.";
        ledger(p).setOrdinary(p.getUUID(),bank(p)-amount);commit(p,after);
        return "Withdrew "+format(amount)+".";
    }
    public static boolean transferBank(ServerPlayer p,String name,long amount){
        if(!canBank(p)||amount<=0)return false;
        var ledger=ledger(p);var to=ledger.findByName(name).orElse(null);
        if(to==null||to.equals(p.getUUID())||bank(p)<amount||ledger.ordinaryBalance(to)>Long.MAX_VALUE-amount)return false;
        ledger.transferOrdinary(p.getUUID(),to,amount);return true;
    }
    public static String format(long amount){
        if(amount==0)return "0 copper";
        var parts=new ArrayList<String>();var values=Coin.values();
        for(int i=values.length-1;i>=0;i--){Coin c=values[i];long n=amount/c.value;amount%=c.value;if(n>0)parts.add(n+" "+c.id);}
        return String.join(", ",parts);
    }
    static boolean insert(ItemStack[] slots,Coin c,long count){
        for(int i=0;i<slots.length&&count>0;i++){
            ItemStack s=slots[i];
            if(!s.is(item(c)))continue;
            int add=(int)Math.min(count,s.getMaxStackSize()-s.getCount());
            s.grow(add);count-=add;
        }
        for(int i=0;i<slots.length&&count>0;i++)if(slots[i].isEmpty()){
            int n=(int)Math.min(64,count);slots[i]=new ItemStack(item(c),n);count-=n;
        }
        return count==0;
    }
    /** Pure plan on copied stacks; leave the world inventory unchanged if the complete conversion will not fit. */
    static ItemStack[] plan(ItemStack[] original,long amount,Coin requested,int count){
        if(amount<0||count<0||requested==null&&count!=0)return null;
        long required=requested==null?0:(long)requested.value*count;
        if(required>amount)return null;
        var out=new ItemStack[original.length];for(int i=0;i<out.length;i++)out[i]=value(original[i])!=0?ItemStack.EMPTY:original[i].copy();
        if(requested!=null&&!insert(out,requested,count))return null;
        amount-=required;
        var coins=Coin.values();
        for(int i=coins.length-1;i>=0;i--){var c=coins[i];long n=amount/c.value;amount%=c.value;if(!insert(out,c,n))return null;}
        return out;
    }
    static void commit(ServerPlayer p,ItemStack[] slots){
        for(int i=0;i<MAIN;i++)p.getInventory().setItem(i,slots[i]);
        p.getInventory().setChanged();
        p.containerMenu.broadcastChanges();
    }
    public static boolean exchange(ServerPlayer p,Coin requested,int count){
        if(!canBank(p)||count<1||requested==null)return false;
        var original=snapshot(p);var next=plan(original,total(original),requested,count);
        if(next==null)return false;commit(p,next);return true;
    }
    public static boolean pay(ServerPlayer from,ServerPlayer to,int copper){
        if(from==to||copper<=0||!canBank(from)||!canBank(to)
            ||from.level()!=to.level()||from.distanceToSqr(to)>64)return false;
        var a=snapshot(from);var b=snapshot(to);long x=total(a),y=total(b);
        if(x<copper)return false;
        var nextA=plan(a,x-copper,null,0);var nextB=plan(b,y+copper,null,0);
        if(nextA==null||nextB==null)return false;
        // Both plans complete before either inventory changes. All callers execute on the server thread.
        commit(from,nextA);commit(to,nextB);return true;
    }
    /** Takes a fee, from the bank first and then from what is carried. False, and nothing taken, when it can't be paid. */
    public static boolean charge(ServerPlayer p,long amount){
        if(!canBank(p)||amount<=0)return false;
        long saved=Math.min(bank(p),amount),rest=amount-saved;
        if(rest>0){var before=snapshot(p);if(total(before)<rest)return false;var after=plan(before,total(before)-rest,null,0);if(after==null)return false;commit(p,after);}
        if(saved>0)ledger(p).setOrdinary(p.getUUID(),bank(p)-saved);
        return true;
    }
    /** Bounty rewards create ordinary money, not God Coins. No crafting recipe can create new money. */
    public static int bountyValue(int tier){return switch(tier){case 0->20;case 1->50;case 2->150;default->400;};}
    public static void reward(ServerPlayer p,int amount){
        if(amount<=0)return;
        var coins=Coin.values();
        for(int i=coins.length-1;i>=0;i--){var c=coins[i];int count=amount/c.value;amount%=c.value;
            while(count>0){int n=Math.min(64,count);var stack=new ItemStack(item(c),n);
                p.getInventory().add(stack);if(!stack.isEmpty())p.spawnAtLocation((net.minecraft.server.level.ServerLevel)p.level(),stack);
                count-=n;}}
        p.getInventory().setChanged();
    }
    static void commands(RegisterCommandsEvent e){
        e.getDispatcher().register(command("currency"));
        e.getDispatcher().register(command("money"));
    }
    private static int showBalance(ServerPlayer p){
        Voice.COIN.say("Your purse", "**"+format(balance(p))+"** on you, **"+format(bank(p))+"** in the bank.").to(p);
        Voice.COIN.say("Your God Coins", "**"+com.eternia.glory.GloryInventory.count(p)+"** on you, **"+ledger(p).balance(p.getUUID())+"** in the bank.").to(p);
        return 1;
    }
    static LiteralArgumentBuilder<CommandSourceStack> command(String root){
        return literal(root)
            .executes(c->showBalance(c.getSource().getPlayerOrException()))
            .then(literal("balance").executes(c->showBalance(c.getSource().getPlayerOrException())))
            .then(literal("shop").executes(c->com.eternia.glory.shop.GloryShop.open(c.getSource().getPlayerOrException())?1:0))
            .then(com.eternia.glory.GloryCommands.divineTree())
            .then(literal("bank")
                .then(literal("deposit").then(literal("all").executes(c->{var p=c.getSource().getPlayerOrException();Voice.COIN.line(deposit(p,Long.MAX_VALUE)).from("The bank").to(p);return 1;}))
                    .then(argument("copper_value",LongArgumentType.longArg(1)).executes(c->{var p=c.getSource().getPlayerOrException();Voice.COIN.line(deposit(p,LongArgumentType.getLong(c,"copper_value"))).from("The bank").to(p);return 1;})))
                .then(literal("withdraw").then(argument("copper_value",LongArgumentType.longArg(1)).executes(c->{var p=c.getSource().getPlayerOrException();Voice.COIN.line(withdraw(p,LongArgumentType.getLong(c,"copper_value"))).from("The bank").to(p);return 1;})))
                .then(literal("transfer").then(argument("player",StringArgumentType.word())
                    .suggests((c,b)->net.minecraft.commands.SharedSuggestionProvider.suggest(GloryLedger.get(c.getSource().getServer()).knownNames(),b))
                    .then(argument("copper_value",LongArgumentType.longArg(1)).executes(c->{var p=c.getSource().getPlayerOrException();long n=LongArgumentType.getLong(c,"copper_value");String name=StringArgumentType.getString(c,"player");
                        if(!transferBank(p,name,n)){Voice.COIN.say("The clerk shakes their head", "{-That transfer can't be made.} Check the **name** and your **balance**.").from("The bank").to(p);return 0;}
                        Voice.COIN.say("Sent", "**"+format(n)+"** is in **"+name+"**'s account now.").from("The bank").to(p);return 1;
                    })))))

            .then(literal("exchange").then(argument("denomination",StringArgumentType.word())
                .suggests((c,b)->{for(Coin coin:Coin.values())if(coin.id.startsWith(b.getRemainingLowerCase()))b.suggest(coin.id);return b.buildFuture();})
                .then(argument("count",IntegerArgumentType.integer(1,2304)).executes(c->{
                    var p=c.getSource().getPlayerOrException();Coin coin=Coin.from(StringArgumentType.getString(c,"denomination"));int n=IntegerArgumentType.getInteger(c,"count");
                    if(!exchange(p,coin,n)){Voice.COIN.say("No deal", "{-You need enough money and room in your bags}, and a coin that exists.").from("The bank").to(p);return 0;}
                    Voice.COIN.say("Changed", "**"+n+" "+coin.id+"** coins, counted twice. The rest came back as change.").from("The bank").to(p);return 1;
                }))))
            .then(literal("pay").then(argument("player",EntityArgument.player()).then(argument("copper_value",IntegerArgumentType.integer(1,2304000)).executes(c->{
                var p=c.getSource().getPlayerOrException();var to=EntityArgument.getPlayer(c,"player");int n=IntegerArgumentType.getInteger(c,"copper_value");
                if(!pay(p,to,n)){Voice.COIN.say("No coins changed hands", "**Stand close to them**, have enough money, and make sure they have room.").to(p);return 0;}
                Voice.COIN.say("Paid "+format(n), "To **"+to.getScoreboardName()+"**.").to(p);Voice.COIN.say("+"+format(n), "**"+p.getScoreboardName()+"** pressed it into your hand.").to(to);return 1;
            }))));
    }
    public static String smoke(net.minecraft.server.level.ServerLevel level){
        var a=new ItemStack[MAIN];Arrays.fill(a,ItemStack.EMPTY);
        a[0]=new ItemStack(item(Coin.GOLD),2);a[1]=new ItemStack(item(Coin.COPPER),3);a[2]=new ItemStack(Items.DIAMOND);
        var b=plan(a,total(a),Coin.SILVER,10);
        if(b==null||total(a)!=203||total(b)!=203||!b[2].is(Items.DIAMOND)||b[2].getCount()!=1||a[0].getCount()!=2)
            throw new IllegalStateException("Currency exchange did not conserve value or items");
        if(plan(a,203,Coin.GOLD,3)!=null||value(new ItemStack(com.eternia.glory.GloryMod.GOD_COIN.get()))!=0)
            throw new IllegalStateException("Currency invalid value or Glory crossover");
        var full=new ItemStack[MAIN];Arrays.fill(full,new ItemStack(Items.STONE,64));full[0]=new ItemStack(item(Coin.GOLD));
        if(plan(full,100,Coin.COPPER,100)!=null||total(full)!=100)throw new IllegalStateException("Currency failed exchange mutated inventory");
        String result="Eternia currency value conservation, capacity and Glory isolation passed";
        if(!level.getServer().isDedicatedServer())return result;
        var pos=level.getRespawnData().pos();
        ServerPlayer p=eternia.dev.Mock.join(level,"currency_a",pos.getX()+.5,pos.getY()+2,pos.getZ()+.5);
        ServerPlayer q=eternia.dev.Mock.join(level,"currency_b",pos.getX()+1.5,pos.getY()+2,pos.getZ()+.5);
        try {
            p.getInventory().clearContent();q.getInventory().clearContent();
            reward(p,203);
            if(!exchange(p,Coin.SILVER,10)||balance(p)!=203)throw new IllegalStateException("Currency live exchange failed");
            if(!pay(p,q,100)||balance(p)!=103||balance(q)!=100||pay(p,q,104))throw new IllegalStateException("Currency live transfer failed");
            q=eternia.dev.Mock.again(q);
            if(balance(q)!=100||balance(p)!=103)throw new IllegalStateException("Currency relog lost coins");
            var shared=ledger(p);shared.set(p.getUUID(),7);
            deposit(p,100);
            if(balance(p)!=3||bank(p)!=100||shared.balance(p.getUUID())!=7)throw new IllegalStateException("Ordinary deposit changed divine balance");
            if(!transferBank(p,q.getScoreboardName(),25)||bank(p)!=75||bank(q)!=25)throw new IllegalStateException("Ordinary bank transfer failed");
            withdraw(p,75);
            if(balance(p)!=78||bank(p)!=0||shared.balance(p.getUUID())!=7)throw new IllegalStateException("Ordinary withdraw changed divine balance");
            var saved=GloryLedger.load(shared.save(new net.minecraft.nbt.CompoundTag(),null),null);
            if(saved.ordinaryBalance(q.getUUID())!=25||saved.balance(p.getUUID())!=7)throw new IllegalStateException("Shared bank serialization failed");
            for(int i=0;i<MAIN;i++)q.getInventory().setItem(i,new ItemStack(Items.STONE,64));
            if(pay(p,q,1)||balance(p)!=78)throw new IllegalStateException("Currency transfer consumed money with full recipient");
            withdraw(q,25);
            if(bank(q)!=25)throw new IllegalStateException("Full inventory withdrawal lost money");
            return result+"; player payments, change, shared bank and relog passed";
        } finally {eternia.dev.Mock.leave(q);eternia.dev.Mock.leave(p);}
    }
}
