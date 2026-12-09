package com.grailwar.entity.servant;

import com.grailwar.entity.servant.ServantAction;
import com.grailwar.core.ServantType;
import com.grailwar.registry.GWParticles;
import com.grailwar.registry.GWSounds;
import com.grailwar.util.FxUtil;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Archer — Alcides, the hero under the name he was born with, who cast his divinity away. His great bow looses arrows
 * steeped in the blood of the Lernaean Hydra; where they fall the ground itself turns to poison.
 */
public class AlcidesEntity extends ServantEntity {
    public static final int VENOM = 0xFFB050FF, PALE = 0xFFF0D0FF, DARK = 0xFF2A0A3A, BILE = 0xFFA0FF60;
    private static final double K = 1.15;   // model scale

    private record Pool(Vec3 pos, double r, int until, float dmg) {}

    private int combo;
    private int comboTimer;
    private int peltTicks;
    private Vec3 rainAt = Vec3.ZERO;
    private Vec3 npAt = Vec3.ZERO;
    private Vec3 sky = Vec3.ZERO;
    private final List<Pool> pools = new ArrayList<>();

    private final ServantAction looseShot = act("attack1", 14).rooted().cooldown(6).cooldownKey("shot").onTick((t, tg) -> {
        if (tg != null) faceToward(tg.position());
        if (t == 2) sound(GWSounds.SHEATH, 0.7f, 1.5f);
        if (t == 8) loose(bow(), aimAt(tg), attackDamage() * 1.1f, false, 0.14f);
    });
    private final ServantAction volley = act("attack2", 18).rooted().cooldown(12).cooldownKey("shot").onTick((t, tg) -> {
        if (tg != null) faceToward(tg.position());
        if (t == 3) sound(GWSounds.SHEATH, 0.8f, 1.3f);
        if (t == 10) {
            Vec3 o = bow();
            Vec3 d = aimAt(tg).subtract(o);
            for (int i = -1; i <= 1; i++) {
                Vec3 di = d.yRot((float) Math.toRadians(i * 9));
                loose(o, o.add(di), attackDamage() * 0.9f, false, 0.12f);
            }
        }
    });
    /** Too close for the bow: a heel to the chest, and a bound back out of reach. */
    private final ServantAction kick = act("attack3", 14).rooted().cooldown(30).cooldownKey("kick").onTick((t, tg) -> {
        if (t == 2) sound(GWSounds.SWING_HEAVY, 0.9f, 0.8f);
        if (t == 6) {
            sound(GWSounds.SLAM, 1f, 1.3f);
            Vec3 f = local(0, 1.0 * K, 1.2);
            Vfx.of(VfxKind.SHOCKWAVE, f).dir(forward()).a(2.2f).b(0.8f).color(VENOM).life(8).send(level());
            Vfx.flare(level(), f, 1.4f, PALE, 5);
            for (LivingEntity e : enemiesInArc(3.0, 60, 2.4)) {
                if (strike(e, attackDamage() * 0.9f, meleeSource(), 1.8, false)) hitSpark(e, VENOM);
            }
        }
        if (t == 9) {
            Vec3 back = forward().scale(-0.75);
            setDeltaMovement(back.x, 0.32, back.z);
            hurtMarked = true;
        }
    });
    /** Venom Rain: a volley into the sky that comes down as a storm of poisoned shafts. */
    private final ServantAction rain = act("skill1", 32).rooted().cooldown(220).onTick((t, tg) -> {
        if (t < 10 && tg != null) faceToward(tg.position());
        if (t == 2) sound(GWSounds.SHEATH, 0.9f, 1.1f);
        if (t == 10) {
            rainAt = tg != null ? tg.position() : position().add(forward().scale(12));
            Vec3 o = bow();
            sound(GWSounds.WHOOSH, 1.4f, 0.8f);
            for (int i = 0; i < 6; i++) {
                Vec3 up = new Vec3((random.nextDouble() - 0.5) * 3, 16, (random.nextDouble() - 0.5) * 3).add(forward().scale(4));
                Vfx.of(VfxKind.BEAM, o).dir(up).a(0.1f).b(4).c(2).colors(VENOM, PALE).life(6 + i).variant(0).range(100).send(level());
            }
            Vfx.flare(level(), o, 1.6f, VENOM, 6);
        }
        if (t >= 18 && t <= 30 && t % 2 == 0) {
            for (int i = 0; i < 3; i++) {
                double a = random.nextDouble() * Math.PI * 2, r = Math.sqrt(random.nextDouble()) * 3.8;
                Vec3 g = groundAt(rainAt.x + Math.cos(a) * r, rainAt.z + Math.sin(a) * r, rainAt.y);
                Vec3 from = g.add(-1.5 + random.nextDouble(), 14, -1.5 + random.nextDouble());
                Vfx.of(VfxKind.BEAM, from).dir(g.subtract(from)).a(0.1f).b(4).c(2).colors(VENOM, PALE).life(5).variant(0).range(100).send(level());
                Vfx.burst(level(), g.add(0, 0.2, 0), Vfx.P_SPARK, 4, 0.2f, 0.1f, VENOM, 8);
                for (LivingEntity e : enemiesNear(g.add(0, 0.8, 0), 1.3)) {
                    if (strike(e, attackDamage() * 0.45f, npSource(), 0.1, true)) e.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 1));
                }
            }
            if (t % 4 == 0) sound(GWSounds.MAGIC_BOLT, 0.8f, 1.6f);
        }
        if (t == 30) addPool(rainAt, 3.8, 80, attackDamage() * 0.22f);
    });
    /** Hunter's Leap: springs back out of reach and, in the air, looses a shaft that passes through everything. */
    private final ServantAction leap = act("skill2", 24).cooldown(150).freeFacing().onTick((t, tg) -> {
        if (tg != null) faceToward(tg.position());
        if (t == 4) {
            sound(GWSounds.WHOOSH, 1f, 0.9f);
            Vec3 back = forward().scale(-0.95);
            setDeltaMovement(back.x, 0.55, back.z);
            hurtMarked = true;
            Vfx.burst(level(), position().add(0, 0.2, 0), Vfx.P_SMOKE, 8, 0.15f, 0.5f, 0xFF8A8070, 16);
        }
        if (t == 8) sound(GWSounds.SHEATH, 0.9f, 1.2f);
        if (t == 13) {
            Vec3 o = bow();
            Vec3 d = aimAt(tg).subtract(o);
            d = d.lengthSqr() < 1e-4 ? forward() : d.normalize();
            loose(o, o.add(d.scale(30)), attackDamage() * 2.4f, true, 0.32f);
            Vfx.of(VfxKind.SHOCKWAVE, o).dir(d).a(2.4f).b(0.6f).color(VENOM).life(10).send(level());
            Vfx.of(VfxKind.SPIRAL, o).dir(d.scale(14)).a(0.5f).b(4).color(PALE).life(10).variant(Vfx.P_SPARK).range(100).send(level());
            sound(GWSounds.SHING, 1.2f, 0.7f);
        }
    });
    /** The Black Pelt: the venom-darkened hide of the Nemean lion closes over him like armour. */
    private final ServantAction pelt = act("skill3", 16).rooted().cooldown(380).onTick((t, tg) -> {
        if (t == 3) {
            peltTicks = 120;
            sound(GWSounds.ROAR, 1.2f, 0.6f);
            sound(GWSounds.BARRIER, 0.9f, 0.7f);
            Vfx.of(VfxKind.AURA, position()).a(1.2f).color(VENOM).life(120).follow(this).variant(Vfx.P_EMBER).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(4).b(1).color(VENOM).life(14).send(level());
            Vfx.burst(level(), position().add(0, 1.2 * K, 0), Vfx.P_SMOKE, 10, 0.2f, 0.6f, DARK, 24);
            Vfx.of(VfxKind.FLARE, position().add(0, 2.0 * K, 0)).a(2f).color(VENOM).life(10).follow(this).send(level());
        }
    });
    /** Venom of Lerna: one arrow into the heavens, nine serpent heads coming down. */
    private final ServantAction venom = act("np", 100).rooted().cinematic().onTick(this::venomOfLerna);

    public AlcidesEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.ALCIDES;
    }

    private Vec3 bow() {
        return local(-0.4 * K, 1.5 * K, 0.85 * K);
    }

    private Vec3 aimAt(@Nullable LivingEntity tg) {
        return tg != null ? tg.position().add(0, tg.getBbHeight() * 0.6, 0) : bow().add(forward().scale(20));
    }

    /** Looses one venom arrow from {@code from} toward {@code to}; non-piercing arrows stop at the first foe. */
    private void loose(Vec3 from, Vec3 to, float dmg, boolean pierce, float width) {
        Vec3 d = to.subtract(from);
        if (d.lengthSqr() < 1e-4) return;
        Vec3 end = pierce ? to : from.add(d.normalize().scale(Math.max(d.length() + 6, 24)));
        List<LivingEntity> hits = new ArrayList<>(enemiesInCapsule(from, end, 0.8 + width));
        hits.sort(Comparator.comparingDouble(e -> e.distanceToSqr(from)));
        if (!pierce && !hits.isEmpty()) {
            LivingEntity first = hits.get(0);
            end = first.position().add(0, first.getBbHeight() * 0.6, 0);
            hits = List.of(first);
        }
        sound(GWSounds.WHOOSH, 0.9f, 1.5f + random.nextFloat() * 0.2f);
        Vfx.of(VfxKind.BEAM, from).dir(end.subtract(from)).a(width * 1.4f).b(4).c(3).colors(VENOM, 0xFFD890FF).life(pierce ? 10 : 6).variant(0).range(100).send(level());
        Vfx.of(VfxKind.SPIRAL, from).dir(end.subtract(from)).a(0.25f + width).b(3).color(DARK).life(8).variant(Vfx.P_SMOKE).range(80).send(level());
        Vfx.flare(level(), from, 0.9f, VENOM, 4);
        for (LivingEntity e : hits) {
            if (strike(e, dmg, meleeSource(), 0.35, pierce)) {
                e.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1));
                Vec3 p = e.position().add(0, e.getBbHeight() * 0.6, 0);
                Vfx.burst(level(), p, Vfx.P_SPARK, 8, 0.3f, 0.14f, VENOM, 8);
                Vfx.burst(level(), p, Vfx.P_SMOKE, 3, 0.1f, 0.4f, DARK, 18);
            }
        }
    }

    private void addPool(Vec3 at, double r, int ticks, float dmg) {
        Vec3 g = groundAt(at.x, at.z, at.y);
        pools.add(new Pool(g, r, tickCount + ticks, dmg));
        Vfx.of(VfxKind.CIRCLE, g.add(0, 0.04, 0)).a((float) r).b(2).d(4).colors(VENOM, DARK).life(ticks).variant(Vfx.TEX_BLOOD).send(level());
        Vfx.of(VfxKind.GROUND_CRACK, g.add(0, 0.03, 0)).a((float) r * 0.9f).color(VENOM).life(ticks).send(level());
    }

    private void venomOfLerna(int t, @Nullable LivingEntity tg) {
        if (t < 44 && tg != null) faceToward(tg.position());
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.alcides", VENOM, DARK, 90);
            speak("grailwar.speech.alcides.np1");
            sound(GWSounds.NP_CHARGE, 2f, 0.7f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(4.5f).b(4).d(6).colors(VENOM, DARK).life(50).variant(Vfx.TEX_BLOOD).send(level());
        }
        if (t >= 4 && t <= 40) {
            Vec3 b = bow();
            if (t % 2 == 0) Vfx.of(VfxKind.GATHER, b).a(4f).b(2).color(t % 4 == 0 ? VENOM : DARK).life(8).variant(Vfx.P_GLOW).send(level());
            if (t % 8 == 0) Vfx.flare(level(), b, 1.0f + t * 0.04f, VENOM, 9);
            if (t % 3 == 0) {
                FxUtil.particle(level(), GWParticles.SMOKE.get().opt(DARK, 0.7f, 30, -0.004f, 0.94f, com.grailwar.particle.FxOptions.GROW | com.grailwar.particle.FxOptions.NO_COLLIDE | com.grailwar.particle.FxOptions.FADE_IN), getX(), getY() + 0.2, getZ(), 2, 1.4, 0.1, 1.4, 0.02);
                FxUtil.particle(level(), GWParticles.EMBER.get().opt(VENOM, 0.2f, 24), getX(), getY() + 1, getZ(), 2, 0.8, 0.8, 0.8, 0.03);
            }
        }
        if (t == 14) sound(GWSounds.CURSE, 1.6f, 0.6f);
        if (t == 30) sound(GWSounds.HEARTBEAT, 1.6f, 0.8f);
        if (t == 40) {
            speak("grailwar.speech.alcides.np2");
            npAt = tg != null ? tg.position() : position().add(forward().scale(16));
            sky = npAt.add(0, 13, 0);
        }
        if (t == 44) {
            Vec3 o = bow();
            sound(GWSounds.NP_RELEASE, 2f, 0.8f);
            sound(GWSounds.WHOOSH, 1.6f, 0.6f);
            Vfx.of(VfxKind.BEAM, o).dir(sky.subtract(o)).a(0.6f).b(5).c(4).colors(VENOM, PALE).life(10).variant(0).range(140).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, o).dir(sky.subtract(o)).a(3.5f).b(0.6f).color(VENOM).life(12).send(level());
            Vfx.flash(level(), o, 0.3f, 40, VENOM, 8);
        }
        if (t == 50) {
            sound(GWSounds.RUPTURE, 2.4f, 0.6f);
            Vfx.of(VfxKind.FLARE, sky).a(6f).color(VENOM).life(20).range(160).send(level());
            Vfx.burst(level(), sky, Vfx.P_SHARD, 40, 0.7f, 0.25f, VENOM, 24);
        }
        // nine heads of the hydra come down, each by its own winding path
        if (t >= 52 && t <= 68 && (t - 52) % 2 == 0) {
            int i = (t - 52) / 2;
            double a = i * Math.PI * 2 / 9 + 0.3;
            Vec3 start = sky.add(Math.cos(a) * 5, (i % 3) * 1.2, Math.sin(a) * 5);
            Vec3 goal = (tg != null && tg.isAlive() ? tg.position() : npAt).add(Math.cos(a) * 0.8, 0.9, Math.sin(a) * 0.8);
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
            Vec3 ctrl = start.add(goal).scale(0.5).add(out.scale(6)).add(0, 2, 0);
            Vec3 prev = start;
            for (int s = 1; s <= 8; s++) {
                double u = s / 8.0, w = 1 - u;
                Vec3 p = start.scale(w * w).add(ctrl.scale(2 * w * u)).add(goal.scale(u * u));
                Vfx.of(VfxKind.BEAM, prev).dir(p.subtract(prev)).a(0.38f).b(2).colors(VENOM, 0xFFC070FF).life(12 + s).variant(3).range(160).send(level());
                prev = p;
            }
            Vfx.of(VfxKind.FLARE, goal).a(2.4f).color(VENOM).life(10).send(level());
            Vfx.burst(level(), goal, Vfx.P_SPARK, 12, 0.4f, 0.15f, i % 3 == 0 ? BILE : VENOM, 12);
            sound(GWSounds.MAGIC_BOLT, 1.4f, 0.6f + i * 0.05f);
            for (LivingEntity e : enemiesNear(goal, 2.4)) {
                e.invulnerableTime = 0;
                if (strike(e, attackDamage() * 0.75f, npSource(), 0.2, true)) e.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 1));
            }
        }
        if (t == 74) {
            Vec3 c = tg != null && tg.isAlive() ? tg.position() : npAt;
            sound(GWSounds.BIG_IMPACT, 2.4f, 0.7f);
            sound(GWSounds.CURSE, 2f, 0.5f);
            Vfx.of(VfxKind.FLARE, c.add(0, 1, 0)).a(6f).color(VENOM).life(18).range(140).send(level());
            Vfx.of(VfxKind.FLARE, c.add(0, 1, 0)).a(3.4f).color(PALE).life(10).range(140).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, c.add(0, 0.2, 0)).a(9).b(1).color(VENOM).life(18).variant(1).range(140).send(level());
            Vfx.of(VfxKind.SPIRAL, c).dir(new Vec3(0, 6, 0)).a(2.2f).b(3).color(VENOM).life(24).variant(Vfx.P_SMOKE).send(level());
            Vfx.burst(level(), c.add(0, 0.5, 0), Vfx.P_SMOKE, 30, 0.3f, 1.0f, DARK, 40);
            Vfx.flash(level(), c, 0.4f, 48, VENOM, 12);
            Vfx.shake(level(), c, 1.0f, 48, 18);
            for (LivingEntity e : enemiesNear(c, 5)) {
                e.invulnerableTime = 0;
                if (strike(e, attackDamage() * 2.6f, npSource(), 1.0, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
                    hitSpark(e, VENOM);
                }
            }
            addPool(c, 5, 100, attackDamage() * 0.35f);
        }
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        if (peltTicks > 0) peltTicks--;
        if (pools.isEmpty()) return;
        pools.removeIf(p -> tickCount >= p.until());
        for (Pool p : pools) {
            if ((tickCount & 3) == 0) {
                FxUtil.particle(level(), GWParticles.SMOKE.get().opt(0xFF6A2A8A, 0.9f, 34, -0.004f, 0.94f, com.grailwar.particle.FxOptions.GROW | com.grailwar.particle.FxOptions.NO_COLLIDE | com.grailwar.particle.FxOptions.FADE_IN), p.pos().x, p.pos().y + 0.2, p.pos().z,
                        2, p.r() * 0.5, 0.05, p.r() * 0.5, 0.01);
                FxUtil.particle(level(), GWParticles.GLOW.get().opt(VENOM, 0.18f, 20), p.pos().x, p.pos().y + 0.3, p.pos().z,
                        1, p.r() * 0.5, 0.2, p.r() * 0.5, 0.02);
            }
            if (tickCount % 10 == 0) {
                for (LivingEntity e : enemiesNear(p.pos().add(0, 0.6, 0), p.r())) {
                    e.invulnerableTime = 0;
                    if (strike(e, p.dmg(), npSource(), 0, true)) e.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 1));
                }
            }
        }
    }

    @Override
    public double preferredRange() {
        return 11;
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 3.2 && ready(kick)) return kick;
        if (dist < 5.5 && ready(leap)) return leap;
        if (hurtTime > 0 && ready(pelt)) return pelt;
        if (dist > 5 && dist < 26 && ready(rain) && random.nextInt(10) == 0) return rain;
        if (dist < 30 && cooldowns.getInt("shot") <= 0) {
            comboTimer = 40;
            return combo++ % 3 == 2 ? volley : looseShot;
        }
        return null;
    }

    @Override
    protected ServantAction noblePhantasm(@Nullable LivingEntity target) {
        return venom;
    }

    @Override
    protected float modifyIncomingDamage(DamageSource src, float amount) {
        if (peltTicks > 0) {
            Vfx.burst(level(), position().add(0, 1.2 * K, 0), Vfx.P_SMOKE, 4, 0.2f, 0.4f, DARK, 12);
            return amount * 0.5f;
        }
        return amount * 0.92f;
    }
}
