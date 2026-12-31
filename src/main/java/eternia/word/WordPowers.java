package eternia.word;

import eternia.power.Element;
import eternia.power.Hit;
import eternia.power.Status;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Every Word's direct verb power. A Word with no entry here cannot be rolled. */
public final class WordPowers {
    private WordPowers() {}
    public static final Map<String, WordPower> ALL = new LinkedHashMap<>();
    /** REFLECT: player → {until (game time), percent}. */
    static final Map<UUID, long[]> REFLECTING = new HashMap<>();
    /** Last damage each player dealt (for ECHO). */
    static final Map<UUID, Float> LAST_DEALT = new HashMap<>();

    /** A Word's first ability (Awakened). */
    private static void add(String word, String name, String trueSoul, String enlightened, int cost, int cooldownSeconds, WordPower.Cast cast) {
        kit(word).ex(name, trueSoul, enlightened, 1, cost, cooldownSeconds, cast);
    }

    /** Adds abilities to a Word, creating it if new. */
    static Kit kit(String word) { return new Kit(ALL.computeIfAbsent(word, w -> new WordPower(w, new ArrayList<>())).expressions()); }

    record Kit(List<WordPower.Expression> list) {
        Kit ex(String name, String desc, String enlightened, int stage, int cost, int cooldownSeconds, WordPower.Cast cast) {
            list.add(new WordPower.Expression(name, desc, enlightened, stage, cost, cooldownSeconds * 20, cast)); return this;
        }
        /** Second ability, at Awakened. */
        Kit two(String name, String desc, String en, int cost, int cd, WordPower.Cast c) { return ex(name, desc, en, 1, cost, cd, c); }
        /** Capstone ability, at Attuned. */
        Kit cap(String name, String desc, int cost, int cd, WordPower.Cast c) { return ex(name, desc, "", 2, cost, cd, c); }
    }

    static {
        add("PUSH", "Shove", "Shove whatever you look at far away.", "A shockwave throws back everything around you, and your target much further.", 15, 4, (p, en) -> {
            var t = aimed(p, 16);
            boolean any = false;
            if (t != null) { push(t, p.position(), en ? 3.0 : 2.0, 0.5); any = true; }
            if (en) for (var e : near(p, 6)) { push(e, p.position(), 1.6, 0.4); any = true; }
            if (any) { fx(p, ParticleTypes.GUST, 6); sound(p, SoundEvents.ENDER_DRAGON_FLAP, 1.2f); }
            return any;
        });
        add("PULL", "Draw", "Drag whatever you look at to you.", "Everything nearby, items included, is drawn to you.", 15, 4, (p, en) -> {
            var t = aimed(p, 20);
            boolean any = false;
            if (t != null) { push(t, p.position(), -Math.min(2.2, 0.25 * t.distanceTo(p)), 0.3); any = true; }
            if (en) {
                for (var e : near(p, 10)) { push(e, p.position(), -Math.min(1.8, 0.2 * e.distanceTo(p)), 0.2); any = true; }
                any |= gather(p, 10);
            }
            if (any) sound(p, SoundEvents.ENDER_DRAGON_FLAP, 0.6f);
            return any;
        });
        add("LIFT", "Raise", "Raise whatever you look at into the air.", "Lift every foe around you; you drift down gently.", 20, 8, (p, en) -> {
            List<LivingEntity> targets = en ? near(p, 6) : one(aimed(p, 16));
            for (var e : targets) e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, en ? 80 : 50, 1), p);
            if (en) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0));
            if (!targets.isEmpty()) fx(p, ParticleTypes.CLOUD, 12);
            return !targets.isEmpty();
        });
        add("SEVER", "Cut", "Cut what you look at; armour barely helps.", "A deeper cut that keeps bleeding.", 20, 6, (p, en) -> {
            var t = aimed(p, 12);
            if (t == null) return false;
            var src = p.damageSources().playerAttack(p);
            Hit.of(src).resistBypass(1).barrierBypass(1).armourBypass(.8f);
            t.hurtServer(level(p), src, en ? 12f : 6f);
            if (en) t.addEffect(new MobEffectInstance(Status.FATAL_POISON, 80, 0), p);
            level(p).sendParticles(ParticleTypes.SWEEP_ATTACK, t.getX(), t.getY() + t.getBbHeight() / 2, t.getZ(), 1, 0, 0, 0, 0);
            sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f);
            return true;
        });
        add("HASTEN", "Quicken", "You move and work faster for a while.", "Your allies nearby are hastened too.", 15, 20, (p, en) -> {
            for (var a : allies(p, en ? 8 : 0)) {
                a.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, en ? 2 : 1));
                a.addEffect(new MobEffectInstance(MobEffects.HASTE, 200, en ? 2 : 1));
            }
            fx(p, ParticleTypes.ELECTRIC_SPARK, 15);
            return true;
        });
        add("GATHER", "Call", "Call loose items and experience around you to your hand.", "Reach much further.", 10, 5, (p, en) -> gather(p, en ? 24 : 10));
        add("BIND", "Hold", "Hold what you look at in place.", "Bind every foe around you, for longer.", 20, 10, (p, en) -> {
            List<LivingEntity> targets = en ? near(p, 5) : one(aimed(p, 16));
            for (var e : targets) e.addEffect(new MobEffectInstance(Status.PARALYSIS, en ? 100 : 60, 0), p);
            if (!targets.isEmpty()) fx(p, ParticleTypes.ENCHANT, 20);
            return !targets.isEmpty();
        });
        add("GUARD", "Ward Body", "Ward your body against physical harm.", "Ward against physical and magical harm, stronger.", 20, 25, (p, en) -> {
            p.addEffect(new MobEffectInstance(Status.PHYSICAL_BARRIER, 200, en ? 2 : 1));
            if (en) p.addEffect(new MobEffectInstance(Status.MAGIC_BARRIER, 200, 1));
            sound(p, SoundEvents.ANVIL_LAND, 1.6f);
            return true;
        });
        add("GROW", "Bloom", "Plants and crops around you grow at once.", "A far wider area grows, and your body mends.", 15, 10, (p, en) -> {
            int r = en ? 7 : 3, grown = 0;
            var base = p.blockPosition();
            for (var pos : BlockPos.betweenClosed(base.offset(-r, -1, -r), base.offset(r, 1, r)))
                if (net.minecraft.world.item.BoneMealItem.growCrop(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BONE_MEAL), level(p), pos.immutable())) grown++;
            if (en) p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
            if (grown > 0 || en) fx(p, ParticleTypes.HAPPY_VILLAGER, 20);
            return grown > 0 || en;
        });
        add("ENDURE", "Withstand", "Your body shrugs off harm for a while.", "Harder, with extra protection on top.", 20, 30, (p, en) -> {
            p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 200, en ? 2 : 1));
            if (en) p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 2));
            return true;
        });
        add("MEND", "Close Wounds", "Close your wounds.", "Close your wounds fully and mend allies nearby.", 20, 15, (p, en) -> {
            p.heal(en ? 14f : 6f);
            p.clearFire();
            if (en) for (var a : allies(p, 6)) if (a != p) a.heal(8f);
            fx(p, ParticleTypes.HEART, 6);
            return true;
        });
        add("PURIFY", "Cleanse", "Cleanse every harmful effect from yourself.", "Cleanse yourself and allies nearby, and put out flames.", 15, 15, (p, en) -> {
            for (var a : allies(p, en ? 8 : 0)) {
                var bad = new ArrayList<Holder<MobEffect>>();
                for (var i : a.getActiveEffects()) if (i.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) bad.add(i.getEffect());
                bad.forEach(a::removeEffect);
                if (en) a.clearFire();
            }
            fx(p, ParticleTypes.SPLASH, 25);
            return true;
        });
        add("KINDLE", "Ignite", "Set what you look at alight.", "A ring of fire ignites every foe around you.", 15, 5, (p, en) -> {
            List<LivingEntity> targets = en ? near(p, 5) : one(aimed(p, 16));
            for (var e : targets) {
                var src = p.damageSources().playerAttack(p);
                Hit.of(src).element(Element.FIRE);
                e.hurtServer(level(p), src, en ? 6f : 4f);
                e.setRemainingFireTicks(Math.max(e.getRemainingFireTicks(), en ? 140 : 100));
            }
            if (!targets.isEmpty()) { fx(p, ParticleTypes.FLAME, 25); sound(p, SoundEvents.FIRECHARGE_USE, 1f); if (en) weather(p, eternia.power.Vfx.Theme.FIRE, 5); }
            return !targets.isEmpty();
        });
        add("FREEZE", "Freeze Solid", "Freeze what you look at solid for a moment.", "Freeze every foe around you.", 20, 10, (p, en) -> {
            List<LivingEntity> targets = en ? near(p, 6) : one(aimed(p, 16));
            for (var e : targets) {
                e.setTicksFrozen(e.getTicksRequiredToFreeze() + (en ? 200 : 120));
                e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, en ? 100 : 60, 3), p);
            }
            if (!targets.isEmpty()) { fx(p, ParticleTypes.SNOWFLAKE, 30); sound(p, SoundEvents.GLASS_BREAK, 1.6f); if (en) weather(p, eternia.power.Vfx.Theme.ICE, 6); }
            return !targets.isEmpty();
        });
        add("SLOW", "Crawl", "Slow what you look at to a crawl.", "Slow every foe around you, and weaken them.", 15, 8, (p, en) -> {
            List<LivingEntity> targets = en ? near(p, 7) : one(aimed(p, 20));
            for (var e : targets) {
                e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 160, en ? 3 : 2), p);
                if (en) e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 1), p);
            }
            return !targets.isEmpty();
        });
        add("REFLECT", "Rebound", "Melee blows against you rebound on the attacker (half) for 6 seconds.", "Full rebound for 10 seconds.", 25, 30, (p, en) -> {
            REFLECTING.put(p.getUUID(), new long[]{level(p).getGameTime() + (en ? 200 : 120), en ? 100 : 50});
            fx(p, ParticleTypes.END_ROD, 20);
            return true;
        });
        add("REVEAL", "Unveil", "Every creature near you glows, even through walls.", "A far wider sweep, and you see in the dark.", 10, 15, (p, en) -> {
            for (var e : near(p, en ? 48 : 24, true)) e.addEffect(new MobEffectInstance(MobEffects.GLOWING, en ? 400 : 200, 0), p);
            if (en) p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 600, 0));
            return true;
        });
        add("HIDE", "Unseen", "Become unseen for a while.", "Longer, and creatures hunting you lose your trail.", 20, 30, (p, en) -> {
            p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, en ? 400 : 200, 0));
            if (en) for (var e : near(p, 16, true)) if (e instanceof Mob m && m.getTarget() == p) m.setTarget(null);
            fx(p, ParticleTypes.SMOKE, 20);
            return true;
        });
        add("RESONATE", "Pulse", "A pulse of sound hurts and staggers everything around you.", "A wider, stronger pulse.", 20, 8, (p, en) -> {
            var targets = near(p, en ? 8 : 5);
            for (var e : targets) {
                var src = p.damageSources().playerAttack(p);
                Hit.of(src).element(Element.SOUND);
                e.hurtServer(level(p), src, en ? 7f : 4f);
                e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1), p);
            }
            level(p).sendParticles(ParticleTypes.SONIC_BOOM, p.getX(), p.getY() + 1, p.getZ(), 1, 0, 0, 0, 0);
            sound(p, SoundEvents.WARDEN_SONIC_BOOM, 1.6f);
            return true;
        });
    }

    // ---- Each Word's second ability (Awakened) and capstone (Attuned). Words, 20 Dec 2026. PROVISIONAL. ----
    static {
        kit("PUSH")
            .two("Recoil", "Push yourself away from where you look, fast.", "Further, and the ground you leave is shoved too.", 10, 5, (p, en) -> {
                Vec3 back = p.getLookAngle().scale(en ? -2.4 : -1.7);
                p.setDeltaMovement(back.x, Math.max(0.35, back.y), back.z); launch(p);
                if (en) for (var e : near(p, 3)) push(e, p.position(), 1.2, 0.3);
                fx(p, ParticleTypes.GUST, 4); sound(p, SoundEvents.ENDER_DRAGON_FLAP, 1.4f); return true; })
            .cap("Crushing Force", "Press every foe around you into the ground: damage and heavy slowness.", 35, 14, (p, en) -> {
                var t = near(p, 7);
                for (var e : t) { e.setDeltaMovement(e.getDeltaMovement().x, -1.5, e.getDeltaMovement().z); e.needsSync = true; hurt(p, e, 8f, null); eff(p, e, MobEffects.SLOWNESS, 80, 3); }
                fx(p, ParticleTypes.EXPLOSION, 3); sound(p, SoundEvents.GENERIC_EXPLODE, 0.7f); return !t.isEmpty(); });
        kit("PULL")
            .two("Reel", "Pull yourself to whatever you look at.", "Twice the reach.", 10, 5, (p, en) -> {
                Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(en ? 40 : 22));
                var hit = p.level().clip(new net.minecraft.world.level.ClipContext(eye, end, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
                if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS) return false;
                Vec3 d = hit.getLocation().subtract(p.position());
                Vec3 v = d.normalize().scale(Math.min(3.0, 0.3 * d.length() + 0.8));
                p.setDeltaMovement(v.x, v.y + 0.3, v.z); launch(p);
                sound(p, SoundEvents.ENDER_DRAGON_FLAP, 1.8f); return true; })
            .cap("Collapse", "Drag every foe around you into one point in front of you, crushing them together.", 35, 14, (p, en) -> {
                Vec3 point = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(3));
                var t = near(p, 12);
                for (var e : t) { push(e, point, -Math.min(2.5, 0.3 * e.position().distanceTo(point)), 0.2); hurt(p, e, 5f, null); }
                fx(p, ParticleTypes.REVERSE_PORTAL, 30); return !t.isEmpty(); });
        kit("LIFT")
            .two("Ascend", "Rise into the air yourself, then drift down safely.", "Higher and longer.", 15, 10, (p, en) -> {
                p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, en ? 60 : 35, en ? 2 : 1));
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, en ? 300 : 200, 0));
                fx(p, ParticleTypes.CLOUD, 15); return true; })
            .cap("Hurl Skyward", "Fling what you look at high into the sky.", 30, 12, (p, en) -> {
                var t = foe(p, 18); if (t == null) return false;
                t.setDeltaMovement(t.getDeltaMovement().x, 2.4 * (1 - t.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) * 0.6), t.getDeltaMovement().z);
                t.needsSync = true; if (t instanceof ServerPlayer sp) launch(sp);
                fx(p, ParticleTypes.CLOUD, 20); sound(p, SoundEvents.ENDER_DRAGON_FLAP, 0.6f); return true; });
        kit("SEVER")
            .two("Sever Ties", "Cut away every helpful effect on what you look at.", "Its shielding absorption is cut away too.", 15, 10, (p, en) -> {
                var t = foe(p, 14); if (t == null) return false;
                strip(t); if (en) t.setAbsorptionAmount(0);
                level(p).sendParticles(ParticleTypes.SWEEP_ATTACK, t.getX(), t.getY() + 1, t.getZ(), 2, 0.3, 0.3, 0.3, 0); return true; })
            .cap("Severing Arc", "One cut through everything in front of you; armour barely helps.", 35, 12, (p, en) -> {
                int n = 0;
                for (var e : front(p, 6, 0.3)) { var src = p.damageSources().playerAttack(p); Hit.of(src).resistBypass(1).barrierBypass(1).armourBypass(.8f); e.hurtServer(level(p), src, 9f); if (++n >= 6) break; }
                sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7f); fx(p, ParticleTypes.SWEEP_ATTACK, 4); return n > 0; });
        kit("HASTEN")
            .two("Blur", "Burst forward faster than the eye.", "Further, and you stay quick.", 10, 4, (p, en) -> {
                Vec3 v = p.getLookAngle().multiply(1, 0, 1).normalize().scale(en ? 2.6 : 2.0);
                p.setDeltaMovement(v.x, 0.2, v.z); launch(p);
                p.addEffect(new MobEffectInstance(MobEffects.SPEED, en ? 100 : 40, 2));
                fx(p, ParticleTypes.ELECTRIC_SPARK, 10); return true; })
            .cap("Overdrive", "Everything about you runs faster: speed, work and blows.", 40, 45, (p, en) -> {
                p.addEffect(new MobEffectInstance(MobEffects.SPEED, 240, 3)); p.addEffect(new MobEffectInstance(MobEffects.HASTE, 240, 3));
                p.addEffect(new MobEffectInstance(Status.STRENGTHEN, 240, 1));
                fx(p, ParticleTypes.ELECTRIC_SPARK, 30); sound(p, SoundEvents.BEACON_ACTIVATE, 1.8f); return true; });
        kit("GATHER")
            .two("Gather Vigor", "Draw a little life from every foe around you into yourself.", "Stronger draw.", 20, 12, (p, en) -> {
                float got = 0;
                for (var e : near(p, 8)) if (hurt(p, e, en ? 4f : 2.5f, null)) got += en ? 4f : 2.5f;
                if (got <= 0) return false;
                p.heal(Math.min(got, en ? 16 : 10)); fx(p, ParticleTypes.HEART, 5); return true; })
            .cap("Gathering Storm", "Gather every foe around you into a storm of lightning.", 40, 16, (p, en) -> {
                var t = near(p, 10);
                for (var e : t) { push(e, p.position(), -Math.min(1.8, 0.2 * e.distanceTo(p)), 0.3); hurt(p, e, 7f, Element.LIGHTNING); }
                fx(p, ParticleTypes.ELECTRIC_SPARK, 40); sound(p, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.2f); return !t.isEmpty(); });
        kit("BIND")
            .two("Tether", "Bind what you look at to its place and to you: it can barely move or fight.", "Longer.", 15, 10, (p, en) -> {
                var t = foe(p, 16); if (t == null) return false;
                eff(p, t, MobEffects.SLOWNESS, en ? 160 : 100, 4); eff(p, t, MobEffects.WEAKNESS, en ? 160 : 100, 1);
                if (t instanceof Mob m) m.setTarget(p);
                fx(p, ParticleTypes.ENCHANT, 15); return true; })
            .cap("Chain Binding", "Bind what you look at, and the binding leaps to every foe near it.", 35, 16, (p, en) -> {
                var t = foe(p, 18); if (t == null) return false;
                eff(p, t, Status.PARALYSIS, 100, 0);
                for (var e : level(p).getEntitiesOfClass(LivingEntity.class, t.getBoundingBox().inflate(6), e -> e != t && e != p && near(p, 30).contains(e))) eff(p, e, Status.PARALYSIS, 80, 0);
                fx(p, ParticleTypes.ENCHANT, 30); return true; });
        kit("GUARD")
            .two("Guard Others", "Ward the players around you against physical harm.", "Against magic too.", 20, 25, (p, en) -> {
                for (var a : allies(p, 8)) { a.addEffect(new MobEffectInstance(Status.PHYSICAL_BARRIER, 200, 1)); if (en) a.addEffect(new MobEffectInstance(Status.MAGIC_BARRIER, 200, 1)); }
                sound(p, SoundEvents.ANVIL_LAND, 1.8f); return true; })
            .cap("Bulwark", "Become a wall: near-immune for a moment, unmovable, and foes are thrown off you.", 40, 40, (p, en) -> {
                p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 80, 3)); p.addEffect(new MobEffectInstance(Status.STEADFAST, 160, 0));
                for (var e : near(p, 4)) push(e, p.position(), 1.4, 0.3);
                sound(p, SoundEvents.ANVIL_LAND, 0.8f); fx(p, ParticleTypes.END_ROD, 20); return true; });
        kit("GROW")
            .two("Bramble", "Roots and thorns burst up under every foe around you.", "Wider, sharper.", 20, 10, (p, en) -> {
                var t = near(p, en ? 8 : 5);
                for (var e : t) { hurt(p, e, en ? 4f : 3f, Element.EARTH); eff(p, e, MobEffects.SLOWNESS, 80, 2); }
                fx(p, ParticleTypes.SPORE_BLOSSOM_AIR, 30); return !t.isEmpty(); })
            .cap("Verdant Surge", "Life surges through you and every player near you.", 40, 40, (p, en) -> {
                for (var a : allies(p, 10)) { a.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1)); a.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 1)); }
                fx(p, ParticleTypes.HAPPY_VILLAGER, 40); return true; });
        kit("ENDURE")
            .two("Steel Will", "Shake off every harmful effect and stay hardened a while.", "Longer.", 20, 25, (p, en) -> {
                cleanse(p); p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, en ? 200 : 120, 0)); return true; })
            .cap("Last Stand", "For 10 seconds nothing can bring you below 1 health.", 50, 120, (p, en) -> {
                p.addEffect(new MobEffectInstance(Status.LAST_STAND, 200, 0));
                sound(p, SoundEvents.BEACON_ACTIVATE, 0.6f); fx(p, ParticleTypes.END_ROD, 25); return true; });
        kit("MEND")
            .two("Mending Touch", "Close the wounds of the player you look at.", "Much more.", 15, 10, (p, en) -> {
                if (!(aimed(p, 12) instanceof ServerPlayer a)) return false;
                a.heal(en ? 14f : 8f); a.clearFire(); level(p).sendParticles(ParticleTypes.HEART, a.getX(), a.getY() + 1.5, a.getZ(), 5, 0.4, 0.4, 0.4, 0); return true; })
            .cap("Renewal", "A lasting renewal for you and every player near you.", 45, 45, (p, en) -> {
                for (var a : allies(p, 8)) { a.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 2)); a.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 1)); }
                fx(p, ParticleTypes.HEART, 12); return true; });
        kit("PURIFY")
            .two("Purge", "Strip a foe's helpful effects; the undead burn at your touch.", "Stronger against the undead.", 15, 8, (p, en) -> {
                var t = foe(p, 16); if (t == null) return false;
                strip(t); if (undead(t)) hurt(p, t, en ? 12f : 7f, Element.LIGHT);
                fx(p, ParticleTypes.SPLASH, 15); return true; })
            .cap("Sanctify", "Holy water washes everything around you: foes are stripped and scalded, the undead most of all.", 40, 20, (p, en) -> {
                var t = near(p, 7);
                for (var e : t) { strip(e); hurt(p, e, undead(e) ? 12f : 5f, Element.LIGHT); }
                for (var a : allies(p, 7)) cleanse(a);
                fx(p, ParticleTypes.END_ROD, 40); return true; });
        kit("KINDLE")
            .two("Fan the Flames", "Every burning foe around you flares up: extra fire damage and longer burning.", "Wider.", 15, 8, (p, en) -> {
                int n = 0;
                for (var e : near(p, en ? 16 : 12)) if (e.isOnFire()) { hurt(p, e, 5f, Element.FIRE); e.setRemainingFireTicks(e.getRemainingFireTicks() + 100); n++; }
                if (n > 0) fx(p, ParticleTypes.LAVA, 10); return n > 0; })
            .cap("Conflagration", "A firestorm erupts around you.", 45, 18, (p, en) -> {
                var t = near(p, 9);
                for (var e : t) { hurt(p, e, 9f, Element.FIRE); e.setRemainingFireTicks(Math.max(e.getRemainingFireTicks(), 200)); }
                p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0));
                fx(p, ParticleTypes.FLAME, 80); sound(p, SoundEvents.DRAGON_FIREBALL_EXPLODE, 1f); if (!t.isEmpty()) weather(p, eternia.power.Vfx.Theme.FIRE, 9); return true; });
        kit("FREEZE")
            .two("Frost Mantle", "Wrap yourself in ice: harder to hurt, and close foes are chilled.", "Thicker ice.", 20, 20, (p, en) -> {
                p.addEffect(new MobEffectInstance(Status.PHYSICAL_BARRIER, 200, en ? 2 : 1));
                for (var e : near(p, 3.5)) eff(p, e, MobEffects.SLOWNESS, 60, 1);
                fx(p, ParticleTypes.SNOWFLAKE, 25); return true; })
            .cap("Glacial Prison", "Encase what you look at in ice: it cannot move and takes heavy cold damage.", 40, 18, (p, en) -> {
                var t = foe(p, 18); if (t == null) return false;
                hurt(p, t, 9f, Element.ICE); eff(p, t, Status.PARALYSIS, 100, 0); eff(p, t, MobEffects.SLOWNESS, 200, 2);
                t.setTicksFrozen(t.getTicksRequiredToFreeze() + 260);
                fx(p, ParticleTypes.SNOWFLAKE, 40); sound(p, SoundEvents.GLASS_BREAK, 0.7f); return true; });
        kit("SLOW")
            .two("Drag", "What you look at strikes and works sluggishly.", "Heavier.", 15, 8, (p, en) -> {
                var t = foe(p, 18); if (t == null) return false;
                eff(p, t, MobEffects.MINING_FATIGUE, 120, en ? 3 : 2); eff(p, t, MobEffects.WEAKNESS, 120, en ? 1 : 0); return true; })
            .cap("Stasis Field", "Everything around you slows almost to a stop, while you do not.", 40, 25, (p, en) -> {
                var t = near(p, 9);
                for (var e : t) { eff(p, e, MobEffects.SLOWNESS, 120, 5); eff(p, e, MobEffects.MINING_FATIGUE, 120, 3); }
                p.addEffect(new MobEffectInstance(MobEffects.SPEED, 120, 1));
                fx(p, ParticleTypes.PORTAL, 40); return true; });
        kit("REFLECT")
            .two("Glare", "Reflect light into the eyes of what you look at: blinded and dizzy.", "Longer.", 10, 10, (p, en) -> {
                var t = foe(p, 16); if (t == null) return false;
                eff(p, t, MobEffects.BLINDNESS, en ? 120 : 70, 0); eff(p, t, MobEffects.NAUSEA, en ? 160 : 100, 0);
                if (t instanceof Mob m) m.setTarget(null); return true; })
            .cap("Perfect Mirror", "For 6 seconds every kind of harm aimed at you rebounds in full, and you take only half.", 50, 60, (p, en) -> {
                REFLECTING.put(p.getUUID(), new long[]{level(p).getGameTime() + 120, 100, 1});
                fx(p, ParticleTypes.END_ROD, 40); sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f); return true; });
        kit("REVEAL")
            .two("Expose", "Lay bare what you look at: it glows and takes 25% more damage.", "50% more.", 15, 12, (p, en) -> {
                var t = foe(p, 24); if (t == null) return false;
                eff(p, t, Status.EXPOSED, 240, en ? 1 : 0); eff(p, t, MobEffects.GLOWING, 240, 0); return true; })
            .cap("Truesight", "See everything: the invisible are revealed, all creatures glow, and darkness parts.", 30, 40, (p, en) -> {
                for (var e : near(p, 48, true)) { e.removeEffect(MobEffects.INVISIBILITY); e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 600, 0), p); }
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1200, 0)); return true; });
        kit("HIDE")
            .two("Shadowstep", "Step out of sight and reappear behind what you look at.", "Further.", 20, 10, (p, en) -> {
                var t = foe(p, en ? 24 : 14); if (t == null) return false;
                Vec3 behind = t.position().subtract(t.getLookAngle().multiply(1, 0, 1).normalize().scale(1.5));
                fx(p, ParticleTypes.SMOKE, 15); p.teleportTo(behind.x, t.getY(), behind.z); fx(p, ParticleTypes.SMOKE, 15); return true; })
            .cap("Vanish", "Disappear completely: unseen, quick, and forgotten by everything hunting you.", 40, 50, (p, en) -> {
                p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 400, 0)); p.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 1));
                forget(p, 32); fx(p, ParticleTypes.SMOKE, 40); return true; });
        kit("RESONATE")
            .two("Harmony", "A chord that strengthens you and every player near you.", "Stronger chord.", 20, 30, (p, en) -> {
                for (var a : allies(p, 10)) { a.addEffect(new MobEffectInstance(Status.STRENGTHEN, 240, en ? 1 : 0)); a.addEffect(new MobEffectInstance(MobEffects.SPEED, 240, 0)); }
                fx(p, ParticleTypes.NOTE, 15); return true; })
            .cap("Shatterpoint", "Find what you look at's breaking frequency: huge sound damage through armour.", 40, 16, (p, en) -> {
                var t = foe(p, 16); if (t == null) return false;
                var src = p.damageSources().playerAttack(p); Hit.of(src).element(Element.SOUND).resistBypass(1).armourBypass(1);
                t.hurtServer(level(p), src, 14f); eff(p, t, MobEffects.NAUSEA, 120, 0);
                level(p).sendParticles(ParticleTypes.SONIC_BOOM, t.getX(), t.getY() + 1, t.getZ(), 1, 0, 0, 0, 0); sound(p, SoundEvents.WARDEN_SONIC_BOOM, 0.8f); return true; });

        // ---- New verbs (from Aristotle's candidate list), three abilities each. ----
        kit("WEAKEN")
            .ex("Sap", "Drain the strength of what you look at.", "Drains more.", 1, 15, 8, (p, en) -> one(foe(p, 18), t -> eff(p, t, MobEffects.WEAKNESS, 200, en ? 2 : 1)))
            .two("Brittle", "Make what you look at fragile: it takes 25% more damage.", "50% more.", 20, 12, (p, en) -> one(foe(p, 18), t -> eff(p, t, Status.EXPOSED, 200, en ? 1 : 0)))
            .cap("Enfeeble", "Every foe around you is weakened, slowed and clumsy.", 40, 25, (p, en) -> all(near(p, 9), e -> { eff(p, e, MobEffects.WEAKNESS, 200, 2); eff(p, e, MobEffects.SLOWNESS, 200, 0); eff(p, e, MobEffects.MINING_FATIGUE, 200, 1); }));
        kit("GUIDE")
            .ex("Lead Astray", "Turn what you look at against the nearest other creature.", "It also forgets you.", 1, 15, 10, (p, en) -> {
                if (!(foe(p, 20) instanceof Mob m)) return false;
                var other = level(p).getEntitiesOfClass(Mob.class, m.getBoundingBox().inflate(12), o -> o != m && o.isAlive()).stream().min(java.util.Comparator.comparingDouble(o -> o.distanceToSqr(m))).orElse(null);
                if (other == null) return false;
                m.setTarget(other); return true; })
            .two("Pathfinder", "Your way is clear: faster, lighter on your feet, safe from falls.", "Faster still.", 15, 30, (p, en) -> {
                p.addEffect(new MobEffectInstance(MobEffects.SPEED, 400, en ? 2 : 1)); p.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 400, 1));
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 400, 0)); return true; })
            .cap("Herd", "Every creature around you turns on the others.", 45, 30, (p, en) -> {
                var mobs = level(p).getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(14), Mob::isAlive);
                if (mobs.size() < 2) return false;
                for (int i = 0; i < mobs.size(); i++) mobs.get(i).setTarget(mobs.get((i + 1) % mobs.size()));
                fx(p, ParticleTypes.ENCHANT, 30); return true; });
        kit("RELEASE")
            .ex("Break Free", "Release yourself from every hold: slowness, paralysis, levitation and weakness.", "And a burst of speed.", 1, 10, 10, (p, en) -> {
                for (var h : List.of(MobEffects.SLOWNESS, MobEffects.WEAKNESS, MobEffects.LEVITATION, MobEffects.MINING_FATIGUE, Status.PARALYSIS)) p.removeEffect(h);
                p.setTicksFrozen(0); p.addEffect(new MobEffectInstance(MobEffects.SPEED, en ? 100 : 40, 1)); return true; })
            .two("Unleash", "Release your held-back strength for a short while.", "Stronger.", 20, 30, (p, en) -> {
                p.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 160, en ? 2 : 1)); fx(p, ParticleTypes.CRIT, 20); return true; })
            .cap("Unbound", "Burst free: everything near you is thrown back, and you are cleansed and empowered.", 45, 40, (p, en) -> {
                for (var e : near(p, 7)) push(e, p.position(), 2.0, 0.5);
                cleanse(p); p.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 200, 1)); p.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 1));
                fx(p, ParticleTypes.EXPLOSION, 3); sound(p, SoundEvents.GENERIC_EXPLODE, 1.2f); return true; });
        kit("SEAL")
            .ex("Seal Strength", "Seal away what you look at's ability to fight.", "Longer.", 1, 20, 12, (p, en) -> one(foe(p, 16), t -> { eff(p, t, MobEffects.WEAKNESS, en ? 160 : 100, 3); eff(p, t, MobEffects.MINING_FATIGUE, en ? 160 : 100, 2); }))
            .two("Seal Wounds", "Seal your wounds: poisons and withering end, and you mend a little.", "Mends more.", 15, 15, (p, en) -> {
                for (var h : List.of(MobEffects.POISON, MobEffects.WITHER, Status.FATAL_POISON, Status.BLACK_BURN)) p.removeEffect(h);
                p.heal(en ? 8f : 4f); return true; })
            .cap("Sealed Away", "Seal what you look at inside itself: it cannot move or fight.", 45, 25, (p, en) -> one(foe(p, 18), t -> { eff(p, t, Status.PARALYSIS, 120, 0); eff(p, t, MobEffects.WEAKNESS, 200, 3); fx(p, ParticleTypes.ENCHANT, 30); }));
        kit("SENSE")
            .ex("Sense Danger", "Every creature hunting you glows, and you move a little quicker.", "Also everything else nearby.", 1, 10, 12, (p, en) -> {
                for (var e : near(p, 32, true)) if (en || (e instanceof Mob m && m.getTarget() == p)) e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0), p);
                p.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 0)); return true; })
            .two("Sense Weakness", "Find the weak point of what you look at: it takes 20% more damage.", "Longer, and it glows.", 15, 12, (p, en) -> one(foe(p, 20), t -> { eff(p, t, Status.EXPOSED, en ? 300 : 160, 0); if (en) eff(p, t, MobEffects.GLOWING, 300, 0); }))
            .cap("Foresight", "For 8 seconds you sense blows before they land: 60% of hits miss you.", 45, 45, (p, en) -> { p.addEffect(new MobEffectInstance(Status.FORESIGHT, 160, 1)); fx(p, ParticleTypes.END_ROD, 20); return true; });
        kit("ECHO")
            .ex("Echo Strike", "Your last blow strikes again, at what you look at.", "The echo is louder.", 1, 15, 6, (p, en) -> {
                Float last = LAST_DEALT.get(p.getUUID()); if (last == null) return false;
                float most = (float) ((en ? 30 : 20) * eternia.progress.Might.reach(p));
                return one(foe(p, 16), t -> eternia.progress.Might.exact(() -> hurt(p, t, Math.min(last * (en ? 1.2f : 1f), most), Element.SOUND))); })
            .two("Echolocation", "Hear the shape of the world: every creature nearby glows and you see in the dark.", "Further.", 10, 15, (p, en) -> {
                for (var e : near(p, en ? 40 : 24, true)) e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0), p);
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0)); return true; })
            .cap("Resounding Echo", "For 10 seconds every blow you land echoes, striking 50% harder.", 45, 45, (p, en) -> { p.addEffect(new MobEffectInstance(Status.ECHOING, 200, 0)); fx(p, ParticleTypes.NOTE, 15); return true; });
        kit("HEAT")
            .ex("Searing Touch", "Heat what you look at until it burns.", "Hotter.", 1, 15, 5, (p, en) -> one(foe(p, 16), t -> { hurt(p, t, en ? 7f : 5f, Element.FIRE); t.setRemainingFireTicks(Math.max(t.getRemainingFireTicks(), 80)); }))
            .two("Heatwave", "A wave of heat saps the foes around you; you are unaffected by fire.", "Stronger.", 20, 15, (p, en) -> {
                for (var e : near(p, 7)) { hurt(p, e, en ? 5f : 3f, Element.FIRE); eff(p, e, MobEffects.WEAKNESS, 100, 0); eff(p, e, MobEffects.SLOWNESS, 100, 0); }
                p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 300, 0)); fx(p, ParticleTypes.SMALL_FLAME, 40); weather(p, eternia.power.Vfx.Theme.FIRE, 7); return true; })
            .cap("Melting Point", "Heat what you look at past its melting point: heavy fire damage through armour.", 40, 14, (p, en) -> one(foe(p, 18), t -> {
                var src = p.damageSources().playerAttack(p); Hit.of(src).element(Element.FIRE).resistBypass(0.5f).armourBypass(1);
                t.hurtServer(level(p), src, 13f); t.setRemainingFireTicks(Math.max(t.getRemainingFireTicks(), 120)); fx(p, ParticleTypes.LAVA, 10); }));
        kit("COOL")
            .ex("Chill", "Chill what you look at: it slows and starts to freeze.", "Colder.", 1, 10, 5, (p, en) -> one(foe(p, 16), t -> { eff(p, t, MobEffects.SLOWNESS, 100, en ? 2 : 1); t.setTicksFrozen(t.getTicksRequiredToFreeze() + 60); hurt(p, t, 2f, Element.ICE); }))
            .two("Cool Head", "Cool your body: flames go out, fire cannot hurt you, and you recover.", "Longer.", 15, 25, (p, en) -> {
                p.clearFire(); p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, en ? 900 : 400, 0)); p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0)); return true; })
            .cap("Frostfall", "Bitter cold falls on everything around you.", 40, 18, (p, en) -> {
                boolean hit = all(near(p, 9), e -> { hurt(p, e, 6f, Element.ICE); eff(p, e, MobEffects.SLOWNESS, 140, 2); e.setTicksFrozen(e.getTicksRequiredToFreeze() + 160); });
                if (hit) weather(p, eternia.power.Vfx.Theme.ICE, 9);
                return hit; });
        kit("SHAPE")
            .ex("Shape Body", "Reshape your body for battle: stronger and tougher.", "More so.", 1, 20, 30, (p, en) -> { p.addEffect(new MobEffectInstance(Status.STRENGTHEN, 300, en ? 1 : 0)); p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 300, 0)); return true; })
            .two("Stoneform", "Shape your skin to stone: physical harm barely reaches you, but you are heavy and unmovable.", "Harder stone.", 20, 25, (p, en) -> {
                p.addEffect(new MobEffectInstance(Status.PHYSICAL_BARRIER, 200, en ? 3 : 2)); p.addEffect(new MobEffectInstance(Status.STEADFAST, 200, 0)); p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 200, 0)); return true; })
            .cap("Reshape", "Twist what you look at's form: shrunk, weakened and exposed.", 45, 25, (p, en) -> one(foe(p, 18), t -> { eff(p, t, Status.SHRUNK, 300, 0); eff(p, t, MobEffects.WEAKNESS, 300, 1); eff(p, t, Status.EXPOSED, 300, 0); }));
        kit("SHRINK")
            .ex("Shrink Self", "Become small: hard to hit and able to slip through gaps.", "Even smaller.", 1, 10, 20, (p, en) -> { p.addEffect(new MobEffectInstance(Status.SHRUNK, 600, en ? 1 : 0)); return true; })
            .two("Shrink Foe", "Shrink what you look at; its blows weaken.", "Smaller, weaker.", 20, 15, (p, en) -> one(foe(p, 16), t -> { eff(p, t, Status.SHRUNK, 300, en ? 1 : 0); eff(p, t, MobEffects.WEAKNESS, 300, en ? 1 : 0); }))
            .cap("Diminish", "Every foe around you shrinks and weakens.", 45, 30, (p, en) -> all(near(p, 9), e -> { eff(p, e, Status.SHRUNK, 300, 1); eff(p, e, MobEffects.WEAKNESS, 300, 1); }));
        kit("ABSORB")
            .ex("Absorb Blows", "For 8 seconds half of the damage you take is absorbed into Stamina.", "Longer.", 1, 20, 25, (p, en) -> { p.addEffect(new MobEffectInstance(Status.ABSORBING, en ? 260 : 160, 0)); return true; })
            .two("Absorb Heat", "Drink in fire: flames go out, fire cannot hurt you, and the heat heals you.", "Heals more.", 15, 20, (p, en) -> {
                float heal = p.isOnFire() || p.isInLava() ? (en ? 10f : 6f) : 2f;
                p.clearFire(); p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 300, 0)); p.heal(heal); return true; })
            .cap("Absorb Life", "Take in the life of every foe around you.", 45, 25, (p, en) -> {
                float got = 0; for (var e : near(p, 9)) if (hurt(p, e, 5f, null)) got += 5f;
                if (got <= 0) return false; p.heal(Math.min(got, 20f)); fx(p, ParticleTypes.HEART, 10); return true; });
        kit("EMIT")
            .ex("Flash", "Emit a blinding flash: foes near you are blinded.", "Wider.", 1, 10, 10, (p, en) -> all(near(p, en ? 9 : 6), e -> { eff(p, e, MobEffects.BLINDNESS, 70, 0); if (e instanceof Mob m) m.setTarget(null); }))
            .two("Beam", "A beam of light at what you look at.", "Stronger.", 20, 6, (p, en) -> one(foe(p, 28), t -> { hurt(p, t, (en ? 9f : 7f) * (undead(t) ? 1.5f : 1f), Element.LIGHT); beam(p, t, ParticleTypes.END_ROD); }))
            .cap("Radiance", "Blaze with light: foes around you are seared (the undead most), and you mend.", 45, 25, (p, en) -> {
                for (var e : near(p, 10)) hurt(p, e, undead(e) ? 12f : 6f, Element.LIGHT);
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 1)); fx(p, ParticleTypes.END_ROD, 60); return true; });
        kit("DISPERSE")
            .ex("Dispel", "Disperse every effect on what you look at, good or bad.", "Its absorption too.", 1, 15, 10, (p, en) -> one(foe(p, 18), t -> { t.removeAllEffects(); if (en) t.setAbsorptionAmount(0); }))
            .two("Scatter", "Foes around you are flung away in every direction.", "Harder.", 20, 12, (p, en) -> all(near(p, 7), e -> {
                Vec3 r = new Vec3(p.getRandom().nextDouble() - 0.5, 0, p.getRandom().nextDouble() - 0.5);
                push(e, e.position().subtract(r), en ? 2.0 : 1.4, 0.4); }))
            .cap("Dissolve", "Everything around you comes apart a little: effects and shields scatter, and they are hurt.", 45, 25, (p, en) -> all(near(p, 9), e -> { e.removeAllEffects(); e.setAbsorptionAmount(0); hurt(p, e, 6f, null); }));
        kit("CORRODE")
            .ex("Corrode", "What you look at begins to wither.", "Faster.", 1, 15, 8, (p, en) -> one(foe(p, 16), t -> eff(p, t, MobEffects.WITHER, 140, en ? 1 : 0)))
            .two("Rust", "Eat away the armour of what you look at.", "More armour lost.", 20, 12, (p, en) -> one(foe(p, 16), t -> eff(p, t, Status.CORRODED, 300, en ? 2 : 1)))
            .cap("Acid Rain", "Corrosion falls on every foe around you: poisoned, withering, armour eaten.", 45, 25, (p, en) -> all(near(p, 9), e -> { eff(p, e, MobEffects.POISON, 140, 1); eff(p, e, MobEffects.WITHER, 140, 0); eff(p, e, Status.CORRODED, 200, 1); }));
        kit("SPLIT")
            .ex("Split Strike", "One strike splits into two: what you look at and the foe nearest it.", "Harder strikes.", 1, 15, 6, (p, en) -> one(foe(p, 16), t -> {
                hurt(p, t, en ? 7f : 5f, null);
                level(p).getEntitiesOfClass(LivingEntity.class, t.getBoundingBox().inflate(5), e -> e != t && e != p && !p.isAlliedTo(e) && !(e instanceof ServerPlayer)).stream()
                    .min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(t))).ifPresent(e -> hurt(p, e, en ? 7f : 5f, null)); }))
            .two("Fracture", "Split the guard of what you look at: armour cracks and it is hurt.", "Deeper cracks.", 20, 12, (p, en) -> one(foe(p, 16), t -> { eff(p, t, Status.CORRODED, 200, en ? 2 : 1); hurt(p, t, 4f, null); }))
            .cap("Splinter", "What you look at shatters outward: it and every foe near it are struck.", 45, 18, (p, en) -> one(foe(p, 18), t -> {
                hurt(p, t, 9f, null);
                for (var e : level(p).getEntitiesOfClass(LivingEntity.class, t.getBoundingBox().inflate(5), e -> e != t && e != p && !p.isAlliedTo(e) && !(e instanceof ServerPlayer))) hurt(p, e, 5f, null);
                level(p).sendParticles(ParticleTypes.CRIT, t.getX(), t.getY() + 1, t.getZ(), 30, 1, 1, 1, 0.2); }));
        kit("MARK")
            .ex("Mark", "Mark what you look at: it glows for you and takes 25% more damage.", "Longer.", 1, 10, 10, (p, en) -> one(foe(p, 30), t -> { eff(p, t, Status.EXPOSED, en ? 600 : 300, 0); eff(p, t, MobEffects.GLOWING, en ? 600 : 300, 0); }))
            .two("Hunt", "Every marked creature around you glows, and you hunt faster.", "Wider.", 10, 20, (p, en) -> {
                for (var e : near(p, en ? 96 : 64, true)) if (e.hasEffect(Status.EXPOSED)) e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 300, 0), p);
                p.addEffect(new MobEffectInstance(MobEffects.SPEED, 300, 1)); p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0)); return true; })
            .cap("Death Mark", "Mark what you look at for death: in 5 seconds it takes 24 damage.", 50, 40, (p, en) -> one(foe(p, 24), t -> { eff(p, t, Status.DOOMED, 100, 1); eff(p, t, MobEffects.GLOWING, 100, 0); }));
        kit("DISRUPT")
            .ex("Disrupt", "Throw what you look at off: it loses its target, staggers and reels.", "Longer.", 1, 15, 8, (p, en) -> one(foe(p, 18), t -> { if (t instanceof Mob m) m.setTarget(null); eff(p, t, MobEffects.NAUSEA, en ? 200 : 120, 0); eff(p, t, MobEffects.SLOWNESS, en ? 100 : 60, 1); }))
            .two("Shockwave", "A disrupting pulse: foes around you freeze for a moment and are jarred.", "Longer freeze.", 20, 12, (p, en) -> all(near(p, 6), e -> { eff(p, e, Status.PARALYSIS, en ? 40 : 20, 0); hurt(p, e, 3f, Element.SOUND); }))
            .cap("Break Focus", "Every foe around you loses its focus: no target, no helpful effects, weakened.", 45, 30, (p, en) -> all(near(p, 12), e -> { if (e instanceof Mob m) m.setTarget(null); strip(e); eff(p, e, MobEffects.WEAKNESS, 200, 1); }));
        kit("SILENCE")
            .ex("Hush", "Go silent: every creature hunting you loses track of you.", "From further away.", 1, 15, 20, (p, en) -> { forget(p, en ? 32 : 16); return true; })
            .two("Muffle", "Silence what you look at: dazed, blinded and weakened.", "Longer.", 20, 12, (p, en) -> one(foe(p, 16), t -> { eff(p, t, MobEffects.BLINDNESS, en ? 100 : 60, 0); eff(p, t, MobEffects.WEAKNESS, en ? 200 : 120, 1); }))
            .cap("Dead Silence", "Absolute silence falls around you: foes stop dead and lose their strength.", 45, 30, (p, en) -> all(near(p, 10), e -> { eff(p, e, Status.PARALYSIS, 50, 0); eff(p, e, MobEffects.WEAKNESS, 160, 1); if (e instanceof Mob m) m.setTarget(null); }));
        kit("WARD")
            .ex("Ward", "Ward yourself against magic.", "Stronger ward.", 1, 15, 20, (p, en) -> { p.addEffect(new MobEffectInstance(Status.MAGIC_BARRIER, 240, en ? 2 : 1)); return true; })
            .two("Ward Others", "Ward the players around you against both kinds of harm.", "Stronger.", 25, 30, (p, en) -> {
                for (var a : allies(p, 8)) { a.addEffect(new MobEffectInstance(Status.MAGIC_BARRIER, 240, en ? 1 : 0)); a.addEffect(new MobEffectInstance(Status.PHYSICAL_BARRIER, 240, en ? 1 : 0)); } return true; })
            .cap("Sanctuary", "For 10 seconds a warded ring keeps hostile creatures out.", 45, 50, (p, en) -> { p.addEffect(new MobEffectInstance(Status.SANCTUARY, 200, 0)); fx(p, ParticleTypes.END_ROD, 30); return true; });
        kit("TEMPER")
            .ex("Temper Body", "Temper yourself: harder and stronger for a while.", "Longer.", 1, 15, 30, (p, en) -> { p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, en ? 600 : 300, 0)); p.addEffect(new MobEffectInstance(Status.STRENGTHEN, en ? 600 : 300, 0)); return true; })
            .two("Tempered Strike", "A blow tempered to a fine edge, at the foe in front of you.", "Harder.", 15, 6, (p, en) -> one(foe(p, p.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE) + 1), t -> {
                hurt(p, t, (float) eternia.progress.Might.blade(p) + (en ? 7f : 4f), null); sound(p, SoundEvents.ANVIL_LAND, 1.6f); }))
            .cap("Forged in Fire", "Become forged steel: strong, hard and unburnable.", 45, 50, (p, en) -> {
                p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 300, 0)); p.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 300, 1)); p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 300, 1));
                fx(p, ParticleTypes.FLAME, 30); sound(p, SoundEvents.ANVIL_LAND, 0.7f); return true; });
        kit("FORTIFY")
            .ex("Fortify", "Fortify yourself with extra protective health.", "More.", 1, 15, 25, (p, en) -> { p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, en ? 2 : 1)); return true; })
            .two("Fortify Allies", "Fortify every player near you.", "More.", 25, 35, (p, en) -> { for (var a : allies(p, 8)) { a.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, en ? 1 : 0)); a.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 300, 0)); } return true; })
            .cap("Fortress", "Become a fortress: nearly unhurt, unmovable, but slow.", 45, 50, (p, en) -> {
                p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 160, 2)); p.addEffect(new MobEffectInstance(Status.STEADFAST, 160, 0)); p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 160, 0));
                sound(p, SoundEvents.ANVIL_LAND, 0.6f); return true; });
        kit("RESTORE")
            .ex("Restore", "Restore your body: wounds close and flames go out.", "More.", 1, 15, 12, (p, en) -> { p.heal(en ? 10f : 6f); p.clearFire(); return true; })
            .two("Restore Vigor", "Restore your Stamina completely.", "", 20, 40, (p, en) -> { eternia.artisans.PlayerPoints.restoreStamina(p, eternia.artisans.PlayerPoints.staminaMax(p)); fx(p, ParticleTypes.HAPPY_VILLAGER, 10); return true; })
            .cap("Full Restoration", "Restore yourself completely: full health, every harmful effect gone.", 60, 120, (p, en) -> {
                p.heal(p.getMaxHealth()); cleanse(p); p.clearFire(); fx(p, ParticleTypes.HEART, 12); sound(p, SoundEvents.BEACON_ACTIVATE, 1.4f); return true; });
    }


    /** Word damage rules: rebound, exposure, last stand, foresight, absorbing, echoing. */
    static void damage(LivingIncomingDamageEvent e) {
        var target = e.getEntity();
        float amount = e.getAmount();
        if (e.getSource().getEntity() instanceof ServerPlayer attacker && attacker != target) {
            if (attacker.hasEffect(Status.ECHOING)) amount *= 1.5f;
            LAST_DEALT.put(attacker.getUUID(), amount);
        }
        var exposed = target.getEffect(Status.EXPOSED);
        if (exposed != null) amount *= 1 + 0.25f * (exposed.getAmplifier() + 1);
        var foresight = target.getEffect(Status.FORESIGHT);
        if (foresight != null && target.getRandom().nextFloat() < Math.min(0.6f, 0.3f * (foresight.getAmplifier() + 1))) {
            e.setCanceled(true); return;
        }
        if (target instanceof ServerPlayer p) {
            long[] r = REFLECTING.get(p.getUUID());
            if (r != null && level(p).getGameTime() > r[0]) { REFLECTING.remove(p.getUUID()); r = null; }
            if (r != null) {
                boolean all = r.length > 2 && r[2] == 1;
                LivingEntity attacker = e.getSource().getEntity() instanceof LivingEntity l ? l : null;
                boolean melee = e.getSource().getDirectEntity() instanceof LivingEntity;
                if (attacker != null && attacker != p && (all || melee)) attacker.hurtServer(level(p), p.damageSources().thorns(p), amount * r[1] / 100f);
                if (all) amount *= 0.5f;
            }
            if (p.hasEffect(Status.ABSORBING)) {
                float taken = amount * 0.5f; amount -= taken;
                eternia.artisans.PlayerPoints.restoreStamina(p, Math.max(1, Math.round(taken * 3)));
            }
        }
        if (target.hasEffect(Status.LAST_STAND) && amount >= target.getHealth() - 1) amount = Math.max(0, target.getHealth() - 1);
        if (amount <= 0) e.setCanceled(true); else e.setAmount(amount);
    }

    // ---- Small building blocks for Word abilities. ----

    /** The foe in the player's line of sight, or null (allies, armour stands and protected players excluded). */
    static LivingEntity foe(ServerPlayer p, double range) {
        var t = aimed(p, range);
        if (t == null || p.isAlliedTo(t) || t instanceof net.minecraft.world.entity.decoration.ArmorStand) return null;
        if (t instanceof ServerPlayer o && !p.canHarmPlayer(o)) return null;
        return t;
    }

    /** Runs {@code then} on {@code t} if there is one; true if there was. */
    static boolean one(LivingEntity t, java.util.function.Consumer<LivingEntity> then) { if (t == null) return false; then.accept(t); return true; }
    /** Runs {@code each} on every entity in {@code list}; true if there were any. */
    /** An ice or fire power over an area leaves local weather around the caster (data powers do this in SpecPowers). */
    static void weather(ServerPlayer p, eternia.power.Vfx.Theme theme, double radius) { eternia.world.SkillWeather.leave(p, theme, p.position(), radius); }

    static boolean all(List<LivingEntity> list, java.util.function.Consumer<LivingEntity> each) { list.forEach(each); return !list.isEmpty(); }

    /** Damage from the player, with an element (null = physical). */
    static boolean hurt(ServerPlayer p, LivingEntity e, float amount, Element element) {
        var src = p.damageSources().playerAttack(p);
        if (element != null) Hit.of(src).element(element);
        return e.hurtServer(level(p), src, amount);
    }

    static void eff(ServerPlayer p, LivingEntity e, Holder<MobEffect> effect, int ticks, int amp) { e.addEffect(new MobEffectInstance(effect, ticks, amp), p); }

    /** Foes in front of the player within {@code r}; {@code minDot} 0.5 = 120 degrees, 0.3 = about 145. */
    static List<LivingEntity> front(ServerPlayer p, double r, double minDot) {
        Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize();
        return near(p, r).stream().filter(e -> { Vec3 d = e.position().subtract(p.position()).multiply(1, 0, 1); return d.lengthSqr() < 1e-4 || d.normalize().dot(look) >= minDot; }).toList();
    }

    static void strip(LivingEntity e) {
        var good = new ArrayList<Holder<MobEffect>>();
        for (var i : e.getActiveEffects()) if (i.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL) good.add(i.getEffect());
        good.forEach(e::removeEffect);
    }

    static void cleanse(LivingEntity e) {
        var bad = new ArrayList<Holder<MobEffect>>();
        for (var i : e.getActiveEffects()) if (i.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) bad.add(i.getEffect());
        bad.forEach(e::removeEffect);
    }

    static boolean undead(LivingEntity e) { return eternia.race.Undeath.is(e); }

    /** Every creature within {@code r} that is hunting the player stops. */
    static void forget(ServerPlayer p, double r) {
        for (var m : level(p).getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(r), m -> m.getTarget() == p)) m.setTarget(null);
    }

    static void beam(ServerPlayer p, LivingEntity t, SimpleParticleType type) {
        Vec3 a = p.getEyePosition(), b = t.getBoundingBox().getCenter();
        for (int i = 1; i <= 16; i++) { Vec3 q = a.lerp(b, i / 16.0); level(p).sendParticles(type, q.x, q.y, q.z, 1, 0.02, 0.02, 0.02, 0); }
    }

    static void launch(ServerPlayer p) { p.needsSync = true; p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(p)); }

    static ServerLevel level(ServerPlayer p) { return (ServerLevel) p.level(); }
    static void sound(ServerPlayer p, SoundEvent s, float pitch) { level(p).playSound(null, p.blockPosition(), s, SoundSource.PLAYERS, 0.9f, pitch); }
    static void sound(ServerPlayer p, Holder<SoundEvent> s, float pitch) { sound(p, s.value(), pitch); }
    static void fx(ServerPlayer p, SimpleParticleType t, int n) { level(p).sendParticles(t, p.getX(), p.getY() + 1, p.getZ(), n, 0.7, 0.5, 0.7, 0.05); }

    static List<LivingEntity> one(LivingEntity e) { return e == null ? List.of() : List.of(e); }

    static LivingEntity aimed(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(range));
        var block = p.level().clip(new net.minecraft.world.level.ClipContext(eye, end, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
        end = block.getLocation();
        LivingEntity best = null; double bestDist = Double.MAX_VALUE;
        for (var e : level(p).getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(1), e -> e != p && e.isAlive() && !e.isSpectator())) {
            var hit = e.getBoundingBox().inflate(0.3).clip(eye, end);
            if (hit.isPresent() && eye.distanceToSqr(hit.get()) < bestDist) { bestDist = eye.distanceToSqr(hit.get()); best = e; }
        }
        return best;
    }

    static List<LivingEntity> near(ServerPlayer p, double r) { return near(p, r, false); }

    /** Living things around the player that are not the player's allies (all of them with {@code everyone}). */
    static List<LivingEntity> near(ServerPlayer p, double r, boolean everyone) {
        return level(p).getEntitiesOfClass(LivingEntity.class, new AABB(p.blockPosition()).inflate(r),
            e -> e != p && e.isAlive() && !e.isSpectator() && e.distanceToSqr(p) <= r * r
                && (everyone || (!p.isAlliedTo(e) && !(e instanceof ServerPlayer o && !p.canHarmPlayer(o))))
                && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand));
    }

    /** The player and, within {@code r}, other players (0 = only the player), but not one they are fighting. */
    static List<LivingEntity> allies(ServerPlayer p, double r) {
        var out = new ArrayList<LivingEntity>(); out.add(p);
        if (r > 0) for (var o : level(p).players()) if (o != p && o.distanceToSqr(p) <= r * r && !o.isSpectator() && !eternia.combat.Duel.rivals(p, o)) out.add(o);
        return out;
    }

    static void push(LivingEntity e, Vec3 from, double strength, double lift) {
        strength *= 1 - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        if (Math.abs(strength) < 1e-3) return;
        Vec3 d = e.position().subtract(from).multiply(1, 0, 1);
        if (d.lengthSqr() < 1e-4) d = new Vec3(0, 0, 1);
        d = d.normalize().scale(strength);
        e.setDeltaMovement(e.getDeltaMovement().add(d.x, lift, d.z));
        e.needsSync = true;
        if (e instanceof ServerPlayer sp) sp.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(sp));
    }

    static boolean gather(ServerPlayer p, double r) {
        var box = new AABB(p.blockPosition()).inflate(r);
        boolean any = false;
        for (var i : level(p).getEntitiesOfClass(ItemEntity.class, box, i -> i.isAlive())) { i.setPos(p.getX(), p.getY() + 0.5, p.getZ()); i.setNoPickUpDelay(); any = true; }
        for (var o : level(p).getEntitiesOfClass(ExperienceOrb.class, box, o -> o.isAlive())) { o.setPos(p.getX(), p.getY() + 0.5, p.getZ()); any = true; }
        if (any) fx(p, ParticleTypes.PORTAL, 20);
        return any;
    }

    // Data kits last, so every Word written in Java keeps its Java kit.
    static { SpecPowers.load(); }
}
