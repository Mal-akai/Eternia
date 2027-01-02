package eternia.race;

import eternia.artisans.PlayerPoints;
import eternia.evolution.Step;
import eternia.progress.Abilities;
import eternia.progress.Progress;
import java.util.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import static eternia.race.NaturalWings.*;

/** A read-only projection of the same offers the server will accept, with the race id and the one they were born as. */
public record RaceSync(String race, String born, List<Row> rows) implements CustomPacketPayload {
    public record Row(String id, String title, String detail, String state, int percent) {}
    public static final Type<RaceSync> TYPE = new Type<>(Physiology.id("racial_view"));
    @Override public Type<RaceSync> type() { return TYPE; }
    public static final StreamCodec<RegistryFriendlyByteBuf,RaceSync> CODEC = StreamCodec.of(
        (b,v) -> {
            b.writeUtf(v.race); b.writeUtf(v.born);
            b.writeVarInt(v.rows.size());
            for (Row r : v.rows) {
                b.writeUtf(r.id); b.writeUtf(r.title); b.writeUtf(r.detail);
                b.writeUtf(r.state); b.writeVarInt(r.percent);
            }
        }, b -> {
            String race = b.readUtf(), born = b.readUtf();
            int count = b.readVarInt();
            if (count < 0 || count > 128) throw new IllegalArgumentException("Invalid racial row count");
            var rows = new ArrayList<Row>();
            for (int i = 0; i < count; i++)
                rows.add(new Row(b.readUtf(),b.readUtf(),b.readUtf(),b.readUtf(),b.readVarInt()));
            return new RaceSync(race,born,rows);
        });

    public record Request(String id) implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(Physiology.id("racial_request"));
        @Override public Type<Request> type() { return TYPE; }
        public static final StreamCodec<RegistryFriendlyByteBuf,Request> CODEC = StreamCodec.of(
            (b,v) -> b.writeUtf(v.id,64), b -> new Request(b.readUtf(64)));
        public void handle(ServerPlayer p) {
            if (!id.isEmpty() && unlock(p,id)) {
                if (Abilities.ALL.containsKey(id)) Progress.autoSlot(p,id);
                NaturalWings.update(p);
                Progress.sync(p);
            }
            PacketDistributor.sendToPlayer(p, view(p));
        }
    }

    static boolean unlock(ServerPlayer p, String id) {
        if (!p.isAlive() || p.isSpectator() || id.isEmpty() ||
            view(p).rows.stream().noneMatch(r -> r.id.equals(id) && r.state.equals("Unlock"))) return false;
        if (!List.of(POWER,BLOCK,FLIGHT).contains(id)) return PlayerPoints.learn(p,id);
        PlayerPoints.journal(p).putBoolean(id,true);
        PlayerPoints.save(p);
        return true;
    }

    private static RaceSync view(ServerPlayer p) {
        var j = PlayerPoints.journal(p);
        var race = Physiology.race(p);
        var rows = new ArrayList<Row>();
        var learned = PlayerPoints.skills(p);
        var ids = new LinkedHashSet<String>();
        for (String s : learned) if (s.startsWith("birth_") || Physiology.intrinsic(s)) ids.add(s);
        String wish = j.getStringOr("wishSkill","");
        if (Birth.born(p) && wish.startsWith("wish_")) ids.add(wish);
        if (race.equals("dragon")) ids.addAll(DragonKind.of(p).skills);
        else if (BeastKind.of(p) != null) ids.addAll(BeastKind.of(p).skills);
        else if (race.equals("demon")) ids.addAll(Demon.skills(p));
        else if (race.equals(DragonBlood.LIZARDFOLK)) ids.addAll(DragonBlood.LIZARD_SKILLS);
        else if (DragonBlood.look(p,race) == DragonLook.SCALES) ids.addAll(DragonBlood.SCALE_SKILLS);
        for (String id : ids) {
            var a = Abilities.ALL.get(id);
            if (a == null) continue;
            if (id.startsWith("demon_")) {
                String wrong = Demon.blocked(p, id);
                rows.add(new Row(id, a.name(), a.description() + (wrong == null ? "" : " " + wrong), wrong != null ? "Locked" : learned.contains(id) ? "Learned" : "Unlock", -1));
                continue;
            }
            if (id.equals(DragonForm.ID)) {
                String wrong = DragonForm.missing(p);
                boolean has = learned.contains(id);
                rows.add(new Row(id, a.name(), a.description() + (has || wrong == null ? "" : " " + wrong), has ? "Learned" : wrong != null ? "Locked" : "Unlock", has ? -1 : DragonForm.progress(p)));
                continue;
            }
            boolean tail = id.equals("dragon_tail") && !learned.contains("dragon_claw");
            rows.add(new Row(id,a.name(),a.description() + (tail ? " Requires Dragon Claw." : ""),
                learned.contains(id) ? "Learned" : tail ? "Locked" : "Unlock",-1));
            if (id.equals("dragon_wings") && race.equals("dragon")) {
                int air = j.getIntOr(AIR,0), flaps = j.getIntOr(FLAPS,0);
                boolean wings = learned.contains(id), powered = wings && NaturalWings.has(p,POWER);
                upgrade(rows, POWER,"Powered Glide","Hold jump while gliding to flap for 2 stamina.",wings,
                    NaturalWings.has(p,POWER),air,POWER_AT,0,0);
                upgrade(rows, BLOCK,"Wing Block","Crouch with wings open to halve blockable damage and descend.",wings,
                    NaturalWings.has(p,BLOCK),air,BLOCK_AT,0,0);
                upgrade(rows, FLIGHT,"True Flight","Double-jump to fly and hover. Drains up to 4 stamina per second.",powered,
                    NaturalWings.has(p,FLIGHT),air,FLIGHT_AT,flaps,BOOSTS);
            }
        }
        if (race.equals("demon")) for (int t = Demon.tier(p) + 1; t <= Demon.BARON; t++)
            meter(rows, "Tier " + t + ": " + Demon.NAMES[t], Demon.GAINS[t].replaceAll("\\*\\*|\\{[+-]|}", "") + " Devour Tao by killing.", Demon.essence(p), Demon.NEEDS[t], "essence");
        var rise = Rise.of(race);
        if (rise != null) meter(rows, rise.title, plain(rise.gives) + ".", Rise.done(p, rise), rise.goal, rise.deed);
        if (race.equals("dragon")) for (int i = 1; i < 5; i++) if (i >= Rise.rank(p))
            meter(rows, "Rank " + (i + 1) + ": " + Rise.RANKS.get(i), "Sneak and use gems, gold or netherite in the air to swallow them. Each rank: 1 more heart, stronger hits, 1 armor, hotter breath.", Rise.hoard(p), Rise.NEEDS[i], "hoard");
        for (Step s : Step.ALL) if (Step.takes(race, s)) {
            String name = Lineage.subrace(s.toRace());
            switch (s.when()) {
                case HEARTS -> {
                    double n = DragonBlood.turned(j);
                    String eaten = "Dragon heart value eaten: " + j.getIntOr("dragonHearts",0) + ". ";
                    if (!race.equals(DragonBlood.LIZARDFOLK))
                        hearts(rows,"Scales",n,DragonBlood.SCALES,eaten + "Opens Dragon Eye and Dragon Claw.");
                    hearts(rows,name,n,s.hearts(),eaten + "Hearts assimilate over time while playing.");
                    if (!race.equals(DragonBlood.LIZARDFOLK))
                        hearts(rows,"Half-dragon",n,DragonBlood.full(),"After Lizardfolk. Heart progress carries over.");
                }
                case INFECTED -> rows.add(new Row("",name,"Die to an infectious creature or ghoul. Hard: always. Normal: 50%. Easy or Peaceful: never.","",-1));
                case BLOOD -> meter(rows,name,"Sneak and use an empty hand on sleeping or severely wounded humankind. Stand still.",j.getIntOr("bloodDrunk",0),s.drinks(),"drinks");
                case STARVED -> meter(rows,name,"Go " + (int)s.days() + " days without feeding. Meat and kills reset this.",
                    Undeath.state(p).getIntOr("hungry",0)/20,(int)(s.days()*eternia.life.LifeStory.DAY/20),"seconds");
                case ABSORBED -> meter(rows,"Restore " + Lineage.subrace(Birth.as(p)),"Absorb Tao from kills, then sleep.",
                    Undeath.state(p).getIntOr("tao",0),Undeath.needed(p),"Tao");
                case EFFECT, CURED -> {
                    var state = Undeath.state(p);
                    boolean cure = s.when() == Step.When.CURED;
                    int left = state.getStringOr("into","").equals(s.toRace()) ? state.getIntOr("change",0) : s.seconds();
                    meter(rows,cure ? "Cure to " + Lineage.subrace(Birth.as(p)) : name,
                        cure ? "Eat a golden apple under Weakness, then wait." : "Receive Regeneration, then wait.",
                        s.seconds()-left,s.seconds(),"seconds");
                }
                default -> {}
            }
        }
        String shown = Demon.shown(p);
        return new RaceSync(shown,Birth.born(p) ? Birth.as(p) : shown,rows);
    }

    private static int pct(double n,double goal) { return (int)Math.clamp(n*100/goal,0,100); }
    private static void hearts(List<Row> rows,String title,double n,double goal,String text) {
        rows.add(new Row("",title,text + " Assimilated " + Math.floor(n*100)/100 + " / " + goal,"",pct(n,goal)));
    }
    private static String plain(String s) { return s.replaceAll("\\*\\*|\\{[+-]|}", "").replace("\n", ", "); }
    private static void meter(List<Row> rows,String title,String text,int n,int goal,String unit) {
        rows.add(new Row("",title,text + " " + n + " / " + goal + " " + unit,"",pct(n,goal)));
    }
    private static void upgrade(List<Row> rows,String id,String title,String detail,boolean prerequisite,
                                boolean owned,int air,int goal,int flaps,int boosts) {
        int progress = pct(air,goal);
        String req = " Glide " + Math.min(air,goal) + "/" + goal + "s";
        if (boosts > 0) {
            progress = Math.min(progress,pct(flaps,boosts));
            req += " and boost " + flaps + "/" + boosts + " times";
        }
        if (!prerequisite) req += ". Requires " + (boosts > 0 ? "Powered Glide" : "Dragon Wings");
        rows.add(new Row(id,title,detail + (owned ? "" : req + "."),owned ? "Learned" :
            prerequisite && progress == 100 ? "Unlock" : "Locked",progress));
    }
}
