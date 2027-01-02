package eternia.dev;

import eternia.artisans.PlayerPoints;
import eternia.power.Element;
import eternia.power.Hit;
import eternia.power.Vfx;
import eternia.vfx.SpellFx;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** Mahō's canonical Event Horizon; server-only, isolated historical-profile prototype. */
public final class EventHorizon {
    private EventHorizon() {}
    // Tuning knobs, NOT lore constants. D&D spell slots/rounds/dice do not exist in Minecraft.
    static final int CAP = 12, EXPIRY = 1200, GUARD = 160, CHARGE_UP = 100, WAVE_INTERVAL = 12;
    static final int OVERCHARGE_DELAY = 100;
    static final float RADIUS = 18f, DAMAGE_PER_CHARGE = 6f, CHARGE_ENERGY = 6f;
    static final Element[] SPECTRUM = {Element.FIRE, Element.ICE, Element.LIGHTNING, Element.LIGHT, Element.DARKNESS};
    static final int[] COLORS = {0xff5374, 0x57e5ff, 0xb18dff, 0xffefac, 0xc84bff};
    private record Charge(Element element, long expiry) {}
    private record Storm(Vec3 center, int charges, long impact, int[] nextWave, boolean[] overcharged) {}
    private static final class State {
        final ServerPlayer player;
        final ServerLevel level;
        final ArrayDeque<Charge> charges = new ArrayDeque<>();
        long guardUntil, overclockUntil, refractUntil;
        Element overclock = Element.NONE, refract = Element.NONE;
        boolean aura, internalDamage;
        Storm storm;
        State(ServerPlayer p) { player = p; level = (ServerLevel)p.level(); }
    }
    private static final Map<UUID, State> STATES = new HashMap<>();

    static void install() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> STATES.clear());
    }
    static void clear(ServerPlayer p) { STATES.remove(p.getUUID()); }
    private static boolean valid(State s) {
        return s.player.isAlive() && !s.player.isSpectator() && s.player.level() == s.level
            && LegendaryProfiles.hasMahoAccess(s.player);
    }
    private static State state(ServerPlayer p) {
        State s = STATES.get(p.getUUID());
        if (s != null && !valid(s)) { clear(p); s = null; }
        return s;
    }
    private static long now(State s) { return s.level.getGameTime(); }
    private static void prune(State s) { while (!s.charges.isEmpty() && s.charges.peekFirst().expiry() <= now(s)) s.charges.removeFirst(); }
    private static void message(State s, String text) {
        s.player.sendOverlayMessage(Component.literal(text + "  •  " + s.charges.size() + "/" + CAP + " Charges").withColor(0x70dfff));
    }
    static String status(ServerPlayer p) {
        State s=state(p);
        if(s==null) return "Event Horizon • 0/"+CAP+" Charges";
        prune(s);
        return "Event Horizon • "+s.charges.size()+"/"+CAP+" Charges"+(s.storm!=null?" • Quantum Rain active":"")+(s.guardUntil>now(s)?" • absorption armed":"");
    }
    private static int color(Element e) {
        for (int i = 0; i < SPECTRUM.length; i++) if (e == SPECTRUM[i]) return COLORS[i];
        return 0x65e7ff;
    }
    private static void spend(State s, int n) { for (int i = 0; i < n; i++) s.charges.removeFirst(); }
    private static void aura(State s) {
        SpellFx.spawn(s.level, s.player.position(), SpellFx.QUANTUM_AURA, 0x6eeaff, 1f, 14, null, 0, -1);
    }

    static boolean cast(ServerPlayer p, String op) {
        if (!LegendaryProfiles.hasMahoAccess(p) || !p.isAlive() || p.isSpectator()) return false;
        State s = state(p);
        if (s == null) { s = new State(p); STATES.put(p.getUUID(), s); }
        prune(s);
        int charges = s.charges.size();
        long t = now(s);
        switch (op) {
            case "horizon_absorb" -> {
                if (s.guardUntil > t) { message(s, "Absorption already active"); return false; }
                s.guardUntil = t + GUARD; aura(s); message(s, "Energy Absorption armed"); return true;
            }
            case "horizon_recharge" -> {
                int missing = PlayerPoints.manaMax(p) - PlayerPoints.mana(p);
                int n = Math.min(Math.min(3, charges), (missing + 11) / 12);
                if (n <= 0) { message(s, "No charge or missing Magika"); return false; }
                spend(s,n);
                PlayerPoints.journal(p).putInt("manaBalance", Math.min(PlayerPoints.manaMax(p), PlayerPoints.mana(p) + 12*n));
                PlayerPoints.save(p);
                aura(s); message(s, "Recharge"); return true;
            }
            case "horizon_refraction" -> {
                if (charges < 2 || s.refractUntil > t) { message(s, "Refraction needs two charges"); return false; }
                s.refract = s.charges.peekLast().element(); spend(s,2);
                s.refractUntil = t + 200; aura(s); message(s, "Refraction ready: " + s.refract); return true;
            }
            case "horizon_overclock" -> {
                if (charges < 1 || s.overclockUntil > t) { message(s, "Overclock needs a charge"); return false; }
                s.overclock = s.charges.peekLast().element(); spend(s,1);
                s.overclockUntil = t + 120; aura(s); message(s, "Overclock: " + s.overclock); return true;
            }
            case "horizon_aura" -> {
                s.aura = !s.aura; if (s.aura) aura(s); message(s, s.aura ? "Aethernexus aura shown" : "Aethernexus aura hidden"); return true;
            }
            case "horizon_rain" -> {
                if (charges < 6 || s.storm != null) { message(s, "Quantum Rain needs 6 charges and no active storm"); return false; }
                Vec3 center = aim(p);
                s.charges.clear();
                s.guardUntil = 0; // spent energy is committed; no absorption while the charge starts
                s.storm = new Storm(center, charges, t + CHARGE_UP, new int[]{0}, new boolean[]{false});
                SpellFx.spawn(s.level, center, SpellFx.QUANTUM_CHARGE, 0x9cefff, RADIUS, CHARGE_UP, null, 0, -1);
                s.level.playSound(null,p.blockPosition(),SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.PLAYERS,.8f,.65f);
                message(s, charges >= 9 ? "Quantum Rain • Singularity overcharge" : "Quantum Rain • charging");
                return true;
            }
            default -> { return false; }
        }
    }

    /** Permission is also checked by /eternia_profile's gamemaster command tree. */
    static int testCharges(ServerPlayer p, int count) {
        if (!LegendaryProfiles.hasMahoAccess(p) || !p.isAlive() || p.isSpectator()) return 0;
        State s = state(p);
        if (s == null) { s = new State(p); STATES.put(p.getUUID(),s); }
        s.charges.clear();
        for (int i = 0; i < Math.clamp(count, 1, CAP); i++) s.charges.addLast(new Charge(SPECTRUM[i%5], now(s)+EXPIRY));
        message(s,"OPERATOR TEST • artificial charges"); return 1;
    }

    private static Vec3 aim(ServerPlayer p) {
        LivingEntity target = Vfx.aimed(p, 48);
        if (target != null) return target.position();
        Vec3 eye=p.getEyePosition(), end=eye.add(p.getLookAngle().scale(48));
        var ray=p.level().clip(new ClipContext(eye,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));
        if (ray.getType() != HitResult.Type.MISS) return ray.getLocation();
        Vec3 direction = p.getLookAngle().multiply(1,0,1);
        if (direction.lengthSqr() < .001) direction = new Vec3(0,0,1);
        return p.position().add(direction.normalize().scale(18));
    }

    /** Called by the existing shared damage handler, before resistances. Refraction affects the next matching
     * elemental hit rather than rewriting a weapon's element or recursively adding another damage event. */
    public static float refraction(LivingIncomingDamageEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer p)) return e.getAmount();
        State s = state(p);
        if (s == null || s.internalDamage || s.refractUntil <= now(s) || e.getEntity() == p
            || Hit.read(e.getSource()).element() != s.refract || e.getAmount() <= 0) return e.getAmount();
        s.refractUntil = 0; message(s, "Refraction discharged");
        return e.getAmount() + 6f;
    }

    /** Receives the actual amount after native resistance, dodge, affinity and barriers.
     * Only tagged, external elemental damage can enter this finite charge ledger. */
    public static float defend(LivingIncomingDamageEvent e, float amount) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getSource().getEntity() == p || amount <= 0) return amount;
        State s = state(p);
        if (s == null) return amount;
        Element element = Hit.read(e.getSource()).element();
        if (!element.magical()) return amount;
        prune(s);
        long t = now(s);
        if (s.guardUntil > t && s.charges.size() < CAP) {
            int required = Math.max(1, (int)Math.ceil(amount / CHARGE_ENERGY));
            int stored = Math.min(CAP - s.charges.size(), required);
            // If capacity is insufficient, only the portion actually captured is prevented.
            for (int i=0;i<stored;i++) s.charges.addLast(new Charge(element,t+EXPIRY));
            amount = Math.max(0, amount - stored*CHARGE_ENERGY);
            SpellFx.spawn(s.level, p.getEyePosition(), SpellFx.FLASH, color(element), .65f, 12, null, 0, eternia.power.Vfx.Theme.SPACE);
            message(s, "Absorbed " + element);
        }
        if (s.overclockUntil > t && s.overclock == element) amount *= .5f;
        return amount;
    }

    /** Blocks the current storm may still break (see QuantumRainFx). */
    private static final java.util.Map<Storm, int[]> BUDGET = new java.util.IdentityHashMap<>();

    private static void tick() {
        var it = STATES.values().iterator();
        while (it.hasNext()) {
            State s=it.next();
            if (!valid(s)) { it.remove(); continue; }
            prune(s);
            long t=now(s);
            if ((s.aura || s.guardUntil > t) && t % 12 == 0) aura(s);
            Storm r=s.storm;
            if (r != null && t < r.impact()) QuantumRainFx.charge(s.level, r.center(), RADIUS, r.impact() - t, CHARGE_UP);
            if (r == null || t < r.impact()) continue;
            long age=t-r.impact();
            if (r.nextWave()[0]==0) {
                // A spell, not the parent ability: one sigil formation above the battlefield.
                SpellFx.spawn(s.level,r.center().add(0,20,0),SpellFx.CIRCLE,0xff9dec,RADIUS,60,null,0, eternia.power.Vfx.Theme.SPACE);
                SpellFx.spawn(s.level,r.center(),SpellFx.QUANTUM_RAIN,0xffffff,RADIUS,60,null,0, -1);
                s.level.playSound(null,r.center().x,r.center().y,r.center().z,SoundEvents.BEACON_ACTIVATE,SoundSource.PLAYERS,1f,.85f);
                QuantumRainFx.open(s.level, r.center(), RADIUS, COLORS);
                BUDGET.put(r, new int[]{QuantumRainFx.MAX_BLOCKS});
            }
            if (r.nextWave()[0]<5 && age>=r.nextWave()[0]*WAVE_INTERVAL) {
                int index=r.nextWave()[0]++;
                hit(s,r,SPECTRUM[index],r.charges()*DAMAGE_PER_CHARGE/5f);
                QuantumRainFx.wave(s.level, s.player, r.center(), RADIUS, COLORS[index], r.charges(), BUDGET.computeIfAbsent(r, k -> new int[]{QuantumRainFx.MAX_BLOCKS}));
                if (index == 4) SpellFx.spawn(s.level,r.center(),SpellFx.QUANTUM_AFTERGLOW,0xffffff,RADIUS,44,null,0, -1);
            }
            if (r.charges()>=9 && age>=OVERCHARGE_DELAY && !r.overcharged()[0]) {
                r.overcharged()[0]=true;
                SpellFx.spawn(s.level,r.center().add(0,1,0),SpellFx.FLASH,0xeab6ff,8f,24,null,0, eternia.power.Vfx.Theme.SPACE);
                hit(s,r,Element.SPACE,3f*(r.charges()-6));
                QuantumRainFx.wave(s.level, s.player, r.center(), RADIUS * 0.6f, 0xeab6ff, r.charges() * 2, BUDGET.computeIfAbsent(r, k -> new int[]{QuantumRainFx.MAX_BLOCKS}));
                // Terrain/construct erasure needs its own protected-world permission system. No block destruction.
            }
            if (age >= (r.charges()>=9 ? OVERCHARGE_DELAY+20 : 64)) { BUDGET.remove(r); s.storm=null; }
        }
    }
    private static void hit(State s,Storm r,Element element,float damage) {
        Vec3 c=r.center();
        AABB area=new AABB(c.x-RADIUS,c.y-6,c.z-RADIUS,c.x+RADIUS,c.y+12,c.z+RADIUS);
        int count=0;
        s.internalDamage=true;
        try {
            for (LivingEntity e:s.level.getEntitiesOfClass(LivingEntity.class,area,
                e -> e.isAlive() && !e.isSpectator() && e != s.player && !(e instanceof ServerPlayer) && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand) && !s.player.isAlliedTo(e))) {
                double dx=e.getX()-c.x,dz=e.getZ()-c.z,dist=dx*dx+dz*dz;
                if(dist>RADIUS*RADIUS || count>=96) continue;
                count++;
                var src=s.player.damageSources().indirectMagic(s.player,s.player);
                Hit.of(src).element(element);
                e.hurtServer(s.level,src,dist>RADIUS*RADIUS*.64 ? damage*.5f : damage);
            }
        } finally { s.internalDamage=false; }
    }
}
