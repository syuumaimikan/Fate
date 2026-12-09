package com.grailwar.entity.servant;

import com.grailwar.entity.servant.ServantAction;
import com.grailwar.core.ServantType;
import com.grailwar.entity.misc.PhantomEntity;
import com.grailwar.registry.GWParticles;
import com.grailwar.registry.GWSounds;
import com.grailwar.util.FxUtil;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import com.grailwar.vfx.VfxMath;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Rider — the Pale Rider, the fourth horseman, rider and horse one being. Not a hero but an ending given a shape: it
 * brings pestilence and famine, the dead ride behind it, and when the fourth seal breaks, death passes over the land.
 */
public class PaleRiderEntity extends ServantEntity {
    public static final int PALE = 0xFFA8FFB8, ASH = 0xFF6A7462, GRAVE = 0xFF1A2418, BONE = 0xFFE8E4D4, ROT = 0xFF7A9A4A;

    private record Blight(Vec3 pos, double r, int until, float dmg) {}

    private final List<Blight> blights = new ArrayList<>();
    private final Set<UUID> trampled = new HashSet<>();
    private Vec3 passFrom = Vec3.ZERO;
    private Vec3 passTo = Vec3.ZERO;
    private Vec3 sealAt = Vec3.ZERO;
    private int combo;
    private int comboTimer;

    /** The pale horse rears and its hooves come down. */
    private final ServantAction trample = act("attack1", 14).rooted().cooldown(3).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 2) sound(GWSounds.GALLOP, 0.6f, 0.7f);
        if (t == 7) {
            Vec3 c = local(0, 0, 1.6);
            sound(GWSounds.SLAM, 1f, 0.8f);
            slam(c, 2.4, 1.0f, 1.0, PALE, 0.4f);
        }
    });
    /** The harvest-blade swept low from the saddle. */
    private final ServantAction reap = act("attack2", 16).rooted().cooldown(4).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 4) sound(GWSounds.SWING_HEAVY, 1f, 0.7f);
        if (t == 8) swing(4.4, 100, 1.15f, 0.8, new Vec3(-1, 0.1, 0.2), new Vec3(0, 0, 1), 200, 1.7f, PALE, BONE);
    });
    /** Ride them down. */
    private final ServantAction rideDown = act("attack3", 20).cooldown(40).cooldownKey("ride").onTick((t, tg) -> {
        if (t == 0) trampled.clear();
        if (t < 4 && tg != null) faceToward(tg.position());
        if (t == 3) sound(GWSounds.GALLOP, 1.4f, 0.8f);
        if (t >= 4 && t <= 14) gallop(forward(), 0.9, attackDamage() * 1.2f);
        if (t == 15) setDeltaMovement(getDeltaMovement().multiply(0.2, 1, 0.2));
    });
    /** Pestilence: a creeping cloud of sickness spreads where it points. */
    private final ServantAction pestilence = act("skill1", 24).rooted().cooldown(280).onTick((t, tg) -> {
        if (tg != null && t < 10) faceToward(tg.position());
        if (t == 4) sound(GWSounds.CURSE, 1.2f, 0.6f);
        if (t == 10) {
            Vec3 at = tg != null ? tg.position() : position().add(forward().scale(8));
            Vec3 o = local(-0.5, 2.6, 1.2);
            Vfx.of(VfxKind.BEAM, o).dir(at.add(0, 0.5, 0).subtract(o)).a(0.3f).b(3).colors(ROT, PALE).life(8).variant(3).range(90).send(level());
            addBlight(at, 4.2, 110, attackDamage() * 0.3f);
            sound(GWSounds.RUPTURE, 1.2f, 0.7f);
        }
    });
    /** Famine: the strength goes out of everything nearby, and into the rider. */
    private final ServantAction famine = act("skill2", 20).rooted().cooldown(320).onTick((t, tg) -> {
        if (t == 6) {
            sound(GWSounds.DEMATERIALIZE, 1.4f, 0.6f);
            sound(GWSounds.HEARTBEAT, 1.2f, 0.5f);
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(8).b(1).color(ASH).life(16).send(level());
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(4f).b(2).d(5).colors(PALE, GRAVE).life(24).variant(Vfx.TEX_BLOOD).send(level());
            int n = 0;
            for (LivingEntity e : enemiesNear(position(), 8)) {
                e.addEffect(new MobEffectInstance(MobEffects.HUNGER, 200, 2));
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 1));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
                if (e instanceof ServerPlayer sp) sp.getFoodData().setFoodLevel(Math.max(0, sp.getFoodData().getFoodLevel() - 6));
                Vec3 from = e.position().add(0, e.getBbHeight() * 0.6, 0);
                Vfx.of(VfxKind.BEAM, from).dir(position().add(0, 2, 0).subtract(from)).a(0.12f).b(2).colors(PALE, ASH).life(10).variant(3).send(level());
                n++;
            }
            heal(4f * n + 2f);
        }
    });
    /** Hades Follows: the dead ride out behind it. */
    private final ServantAction hades = act("skill3", 26).rooted().cooldown(380).onTick((t, tg) -> {
        if (tg != null) faceToward(tg.position());
        if (t == 6) {
            sound(GWSounds.GATE_OPEN, 1.2f, 0.6f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(3.5f).b(3).d(6).colors(PALE, GRAVE).life(20).variant(Vfx.TEX_GATE).send(level());
        }
        if (t == 12) {
            sound(GWSounds.GALLOP, 1.8f, 0.7f);
            Vec3 d = tg != null ? tg.position().subtract(position()) : forward();
            Vec3 side = d.cross(new Vec3(0, 1, 0)).normalize();
            for (int i = -2; i <= 2; i++) {
                if (i == 0) continue;
                Vec3 p = position().add(side.scale(i * 1.6)).subtract(d.normalize().scale(1.5));
                PhantomEntity.summon(this, PhantomEntity.WRAITH, p, d, 0.7, 40, attackDamage() * 1.1f, PALE).knock(0.8);
            }
        }
    });
    /** The Fourth Seal: the seal in the heavens breaks, and death passes over the land. */
    private final ServantAction fourthSeal = act("np", 120).cinematic().onTick(this::fourthSeal);

    public PaleRiderEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.PALE_RIDER;
    }

    private void gallop(Vec3 dir, double speed, float dmg) {
        Vec3 d = dir.multiply(1, 0, 1).normalize();
        setYRot((float) (Math.atan2(d.z, d.x) * 180 / Math.PI) - 90f);
        setYBodyRot(getYRot());
        setDeltaMovement(d.x * speed, getDeltaMovement().y, d.z * speed);
        hurtMarked = true;
        if (tickCount % 2 == 0) {
            FxUtil.particle(level(), GWParticles.SMOKE.get().opt(0xFF8A9480, 0.8f, 30, -0.004f, 0.94f, com.grailwar.particle.FxOptions.GROW | com.grailwar.particle.FxOptions.NO_COLLIDE | com.grailwar.particle.FxOptions.FADE_IN), getX(), getY() + 0.1, getZ(), 2, 0.4, 0.05, 0.4, 0.01);
            FxUtil.particle(level(), GWParticles.GLOW.get().opt(PALE, 0.25f, 20), getX(), getY() + 1.2, getZ(), 2, 0.6, 0.6, 0.6, 0.02);
        }
        for (LivingEntity e : enemiesNear(position().add(0, 1, 0), 1.9)) {
            if (trampled.add(e.getUUID()) && strike(e, dmg, npSource(), 1.2, true)) hitSpark(e, PALE);
        }
    }

    private void addBlight(Vec3 at, double r, int ticks, float dmg) {
        Vec3 g = groundAt(at.x, at.z, at.y);
        blights.add(new Blight(g, r, tickCount + ticks, dmg));
        Vfx.of(VfxKind.CIRCLE, g.add(0, 0.04, 0)).a((float) r).b(2).d(4).colors(ROT, GRAVE).life(ticks).variant(Vfx.TEX_BLOOD).send(level());
        Vfx.burst(level(), g.add(0, 0.5, 0), Vfx.P_SMOKE, 24, 0.3f, 1.0f, 0xFF6A7A50, 40);
    }

    private void fourthSeal(int t, @Nullable LivingEntity tg) {
        Vec3 c = tg != null && tg.isAlive() ? tg.position() : position().add(forward().scale(8));
        if (t < 30) {
            if (tg != null) faceToward(tg.position());
            setDeltaMovement(0, getDeltaMovement().y, 0);
        }
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.pale_rider", PALE, GRAVE, 120);
            speak("grailwar.speech.pale_rider.np1");
            sound(GWSounds.NP_CHARGE, 1.6f, 0.5f);
            sound(GWSounds.THUNDER, 1.4f, 0.6f);
            sealAt = c.add(0, 14, 0);
        }
        if (t == 6) {
            Vfx.of(VfxKind.CIRCLE, sealAt).a(9f).b(4).d(8).colors(PALE, GRAVE).life(30).variant(Vfx.TEX_GATE).range(160).send(level());
            Vfx.of(VfxKind.CIRCLE, c.add(0, 0.05, 0)).a(8f).b(3).d(6).colors(PALE, GRAVE).life(110).variant(Vfx.TEX_BLOOD).send(level());
            sound(GWSounds.GATE_OPEN, 1.6f, 0.5f);
        }
        if (t == 20) sound(GWSounds.HEARTBEAT, 1.6f, 0.5f);
        if (t == 30) {
            // the seal shatters
            sound(GWSounds.SHATTER, 2.2f, 0.6f);
            sound(GWSounds.THUNDER, 1.8f, 0.8f);
            Vfx.of(VfxKind.FLARE, sealAt).a(8f).color(PALE).life(20).range(160).send(level());
            Vfx.burst(level(), sealAt, Vfx.P_SHARD, 60, 1.0f, 0.3f, PALE, 30);
            Vfx.flash(level(), c, 0.35f, 60, 0xFFD0FFD8, 12);
            speak("grailwar.speech.pale_rider.np2");
        }
        // pale light rains down from where the seal was
        if (t >= 32 && t <= 86 && t % 3 == 0) {
            double a = random.nextDouble() * Math.PI * 2, r = Math.sqrt(random.nextDouble()) * 7;
            Vec3 g = groundAt(c.x + Math.cos(a) * r, c.z + Math.sin(a) * r, c.y);
            Vfx.of(VfxKind.BEAM, sealAt.add((random.nextDouble() - 0.5) * 6, 0, (random.nextDouble() - 0.5) * 6)).dir(g.subtract(sealAt)).a(0.25f).b(2).colors(PALE, 0xFFFFFFFF).life(6).variant(0).range(160).send(level());
            Vfx.burst(level(), g.add(0, 0.2, 0), Vfx.P_SMOKE, 3, 0.15f, 0.5f, 0xFF7A8A70, 24);
            for (LivingEntity e : enemiesNear(g.add(0, 0.8, 0), 1.6)) {
                if (strike(e, attackDamage() * 0.35f, npSource(), 0.1, true)) e.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0));
            }
        }
        // three passes through the foe, each from a different side
        for (int pass = 0; pass < 3; pass++) {
            int start = 34 + pass * 16;
            if (t == start) {
                trampled.clear();
                double a = Math.atan2(getZ() - c.z, getX() - c.x) + (pass == 0 ? 0 : 2.1);
                passFrom = groundAt(c.x + Math.cos(a) * 9, c.z + Math.sin(a) * 9, c.y);
                passTo = groundAt(c.x - Math.cos(a) * 9, c.z - Math.sin(a) * 9, c.y);
                if (pass > 0) blinkTo(passFrom);
                sound(GWSounds.GALLOP, 2.2f, 0.75f);
                sound(GWSounds.ROAR, 1f, 0.5f);
            }
            if (t > start && t <= start + 12) {
                Vec3 d = passTo.subtract(position()).multiply(1, 0, 1);
                if (d.lengthSqr() > 0.25) gallop(d, 1.5, attackDamage() * 1.3f);
                if (t % 2 == 0) {
                    Vfx.of(VfxKind.GROUND_CRACK, groundAt(getX(), getZ(), getY()).add(0, 0.03, 0)).a(1.4f).color(PALE).life(70).send(level());
                }
            }
            if (t == start + 13) setDeltaMovement(0, getDeltaMovement().y, 0);
        }
        if (t == 86) {
            Vec3 back = position().subtract(c).multiply(1, 0, 1);
            back = back.lengthSqr() < 1e-4 ? forward().scale(-1) : back.normalize();
            blinkTo(groundAt(c.x + back.x * 5, c.z + back.z * 5, c.y));
            faceToward(c);
            setDeltaMovement(0, getDeltaMovement().y, 0);
        }
        if (t == 96) {
            sound(GWSounds.NP_RELEASE, 2.4f, 0.5f);
            sound(GWSounds.BIG_IMPACT, 2f, 0.6f);
            sound(GWSounds.CURSE, 2f, 0.4f);
            Vfx.of(VfxKind.PILLAR, c).a(3f).b(22).colors(PALE, 0xFFFFFFFF).life(26).range(160).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, c.add(0, 0.2, 0)).a(12).b(1).color(PALE).life(22).variant(1).range(160).send(level());
            Vfx.of(VfxKind.FLARE, c.add(0, 1.2, 0)).a(6f).color(PALE).life(16).range(160).send(level());
            Vfx.of(VfxKind.SPIRAL, c).dir(new Vec3(0, 8, 0)).a(2.6f).b(4).color(PALE).life(26).variant(Vfx.P_GLOW).send(level());
            Vfx.burst(level(), c.add(0, 0.5, 0), Vfx.P_SMOKE, 40, 0.5f, 1.2f, 0xFF5A6A50, 50);
            Vfx.flash(level(), c, 0.5f, 64, 0xFFD8FFE0, 14);
            Vfx.shake(level(), c, 1.2f, 64, 22);
            for (LivingEntity e : enemiesNear(c, 8)) {
                e.invulnerableTime = 0;
                if (strike(e, attackDamage() * 3.0f, npSource(), 1.0, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 160, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1));
                    hitSpark(e, PALE);
                }
            }
            addBlight(c, 6, 100, attackDamage() * 0.3f);
        }
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // the grass dies under the pale horse's feet
        if (tickCount % 3 == 0 && getDeltaMovement().horizontalDistanceSqr() > 0.01) {
            FxUtil.particle(level(), GWParticles.SMOKE.get().opt(0xFF7A8A70, 0.5f, 24, -0.004f, 0.94f, com.grailwar.particle.FxOptions.GROW | com.grailwar.particle.FxOptions.NO_COLLIDE | com.grailwar.particle.FxOptions.FADE_IN), getX(), getY() + 0.1, getZ(), 1, 0.4, 0.05, 0.4, 0.01);
        }
        if (blights.isEmpty()) return;
        blights.removeIf(b -> tickCount >= b.until());
        for (Blight b : blights) {
            if ((tickCount & 3) == 0) {
                FxUtil.particle(level(), GWParticles.SMOKE.get().opt(0xFF5A6A40, 1.0f, 36, -0.004f, 0.94f, com.grailwar.particle.FxOptions.GROW | com.grailwar.particle.FxOptions.NO_COLLIDE | com.grailwar.particle.FxOptions.FADE_IN), b.pos().x, b.pos().y + 0.3, b.pos().z,
                        2, b.r() * 0.5, 0.1, b.r() * 0.5, 0.01);
                FxUtil.particle(level(), GWParticles.GLOW.get().opt(PALE, 0.16f, 20), b.pos().x, b.pos().y + 0.3, b.pos().z,
                        1, b.r() * 0.5, 0.3, b.r() * 0.5, 0.02);
            }
            if (tickCount % 10 == 0) {
                for (LivingEntity e : enemiesNear(b.pos().add(0, 0.6, 0), b.r())) {
                    e.invulnerableTime = 0;
                    if (strike(e, b.dmg(), npSource(), 0, true)) {
                        e.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0));
                        e.addEffect(new MobEffectInstance(MobEffects.HUNGER, 60, 1));
                    }
                }
            }
        }
    }

    @Override
    public double preferredRange() {
        return 3.6;
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist > 5 && dist < 20 && ready(pestilence) && random.nextInt(8) == 0) return pestilence;
        if (dist < 8 && ready(famine) && random.nextInt(12) == 0) return famine;
        if (dist > 4 && dist < 18 && ready(hades) && random.nextInt(14) == 0) return hades;
        if (dist > 5 && dist < 12 && ready(rideDown) && random.nextInt(4) == 0) return rideDown;
        if (dist <= 4.6 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 30;
            return combo++ % 3 == 2 ? trample : reap;
        }
        return null;
    }

    @Override
    protected ServantAction noblePhantasm(@Nullable LivingEntity target) {
        return fourthSeal;
    }

    @Override
    protected float modifyIncomingDamage(DamageSource src, float amount) {
        return amount * 0.85f;
    }
}
