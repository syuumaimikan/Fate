package com.grailwar.entity.servant;

import com.grailwar.entity.servant.ServantAction;
import com.grailwar.core.ServantType;
import com.grailwar.registry.GWParticles;
import com.grailwar.registry.GWSounds;
import com.grailwar.util.FxUtil;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import com.grailwar.vfx.VfxMath;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Berserker — the Whitechapel phantom, a murderer never named, so the legend became the thing itself: a shape of fog in
 * a greatcoat with surgeon's knives for fingers. It strikes from the mist and is never quite where you looked.
 */
public class JackEntity extends ServantEntity {
    public static final int FOG = 0xFFB8BCC8, CRIMSON = 0xFFD01828, STEEL = 0xFFE8ECF4, SOOT = 0xFF1A1820, EMBER = 0xFFFF3020;

    private int fogTicks;
    private Vec3 fogCenter = Vec3.ZERO;
    private double fogRadius = 8;
    private int dodgeCd;
    private int combo;
    private int comboTimer;

    private final ServantAction rake = act("attack1", 10).rooted().cooldown(1).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 2 || t == 5) sound(GWSounds.SWING, 0.8f, 1.6f);
        if (t == 3) claw(new Vec3(1, 0.5, 0.2), 0.6f);
        if (t == 6) claw(new Vec3(-1, 0.4, 0.2), 0.6f);
    });
    private final ServantAction flurry = act("attack2", 16).rooted().cooldown(3).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 3 || t == 5 || t == 7 || t == 9) {
            sound(GWSounds.SWING, 0.7f, 1.7f + random.nextFloat() * 0.2f);
            claw(new Vec3(t % 4 == 1 ? 1 : -1, random.nextDouble() - 0.5, 0.2), 0.42f);
        }
    });
    /** A low lunge and a cross-cut at the end of it. */
    private final ServantAction lunge = act("attack3", 14).cooldown(8).cooldownKey("melee").onTick((t, tg) -> {
        if (t < 5 && tg != null) faceToward(tg.position());
        if (t == 4) sound(GWSounds.WHOOSH, 1f, 1.4f);
        if (t == 5) {
            Vec3 f = forward().scale(1.1);
            setDeltaMovement(f.x, 0.05, f.z);
            hurtMarked = true;
        }
        if (t == 7) {
            sound(GWSounds.SHING, 1f, 1.4f);
            Vec3 c = position().add(0, 1.0, 0);
            VfxMath.slash(c, dirLocal(1, 1, 0.2), dirLocal(0, 0, 1), 150, 2.4f, CRIMSON, STEEL, 8).send(level());
            VfxMath.slash(c, dirLocal(-1, 1, 0.2), dirLocal(0, 0, 1), 150, 2.4f, CRIMSON, STEEL, 8).send(level());
            for (LivingEntity e : enemiesInArc(3.0, 70, 2.4)) {
                if (strike(e, attackDamage() * 1.3f, meleeSource(), 0.5, false)) bleed(e);
            }
            setDeltaMovement(getDeltaMovement().multiply(0.2, 1, 0.2));
        }
    });
    /** London Fog: the yellow-grey murk rolls in, and in it he is nobody. */
    private final ServantAction fog = act("skill1", 24).rooted().cooldown(320).onTick((t, tg) -> {
        if (t == 4) {
            sound(GWSounds.WIND_BURST, 1.4f, 0.5f);
            sound(GWSounds.HEARTBEAT, 1f, 0.7f);
            raiseFog(position(), 8, 140);
        }
    });
    /** Gaslight Step: out of one pool of lamplight and into the dark behind you. */
    private final ServantAction gaslight = act("skill2", 14).rooted().cooldown(130).needsTarget().freeFacing().onTick((t, tg) -> {
        if (t == 3 && tg != null) {
            sound(GWSounds.TELEPORT, 0.9f, 1.6f);
            Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_SMOKE, 12, 0.2f, 0.6f, SOOT, 20);
            Vec3 back = tg.getLookAngle().multiply(1, 0, 1);
            back = back.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : back.normalize();
            blinkTo(groundAt(tg.getX() - back.x * 1.4, tg.getZ() - back.z * 1.4, tg.getY()));
            faceToward(tg.position());
            Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_SMOKE, 8, 0.15f, 0.4f, SOOT, 16);
        }
        if (t == 6) {
            sound(GWSounds.SHING, 1f, 1.5f);
            claw(new Vec3(1, 0.6, 0.2), 1.4f);
        }
    });
    /** Night Terror: the eyes in the fog flare, and every heart nearby forgets how to beat. */
    private final ServantAction terror = act("skill3", 20).rooted().cooldown(300).onTick((t, tg) -> {
        if (t == 5) {
            sound(GWSounds.ROAR, 1.2f, 1.6f);
            sound(GWSounds.CURSE, 1.2f, 1.4f);
            Vec3 eyes = position().add(0, 1.65, 0);
            Vfx.flare(level(), eyes.add(forward().scale(0.3)), 1.4f, EMBER, 10);
            Vfx.of(VfxKind.SHOCKWAVE, eyes).dir(forward()).a(6).b(0.6f).color(CRIMSON).life(14).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(6).b(1).color(SOOT).life(14).send(level());
            for (LivingEntity e : enemiesNear(position(), 7)) {
                e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 120, 0));
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
            }
        }
    });
    /** Fog of Whitechapel: a city of fog closes over the foe, and the knife comes from everywhere. */
    private final ServantAction whitechapel = act("np", 110).rooted().cinematic().freeFacing().onTick(this::fogOfWhitechapel);

    public JackEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.JACK;
    }

    private void claw(Vec3 s, float mul) {
        Vec3 c = position().add(0, 1.1, 0);
        VfxMath.slash(c, dirLocal(s.x, s.y, s.z), dirLocal(0, 0, 1), 130, 2.3f, CRIMSON, STEEL, 6).send(level());
        for (LivingEntity e : enemiesInArc(2.8, 75, 2.4)) {
            if (strike(e, attackDamage() * mul * (inFog(this) ? 1.25f : 1f), meleeSource(), 0.2, false)) bleed(e);
        }
    }

    private void bleed(LivingEntity e) {
        Vec3 p = e.position().add(0, e.getBbHeight() * 0.6, 0);
        Vfx.burst(level(), p, Vfx.P_SPARK, 6, 0.3f, 0.12f, CRIMSON, 10);
        e.addEffect(new MobEffectInstance(MobEffects.WITHER, 40, 0));
    }

    private boolean inFog(LivingEntity e) {
        return fogTicks > 0 && e.position().distanceToSqr(fogCenter) < fogRadius * fogRadius;
    }

    private void raiseFog(Vec3 c, double r, int ticks) {
        fogCenter = c;
        fogRadius = r;
        fogTicks = ticks;
        Vfx.of(VfxKind.SHOCKWAVE, c.add(0, 0.3, 0)).a((float) r).b(1).color(FOG).life(20).send(level());
        Vfx.burst(level(), c.add(0, 0.8, 0), Vfx.P_SMOKE, 18, 0.45f, 1.0f, 0xFF6A6A70, 44);
    }

    private void fogOfWhitechapel(int t, @Nullable LivingEntity tg) {
        Vec3 c = tg != null && tg.isAlive() ? tg.position() : position().add(forward().scale(5));
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.jack", CRIMSON, FOG, 110);
            speak("grailwar.speech.jack.np1");
            sound(GWSounds.NP_CHARGE, 1.4f, 0.6f);
            sound(GWSounds.HEARTBEAT, 1.4f, 0.6f);
        }
        if (t == 6) {
            sound(GWSounds.WIND_BURST, 1.8f, 0.4f);
            raiseFog(c, 11, 120);
            Vfx.of(VfxKind.CIRCLE, c.add(0, 0.05, 0)).a(7f).b(2).d(5).colors(CRIMSON, SOOT).life(100).variant(Vfx.TEX_BLOOD).send(level());
            Vfx.flash(level(), c, 0.25f, 40, 0xFF402028, 10);
        }
        if (t == 12) {
            setFlag(F_STEALTH, true);
            Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_SMOKE, 14, 0.2f, 0.5f, SOOT, 24);
        }
        // from the fog: one cut every few heartbeats, each from a new direction
        if (t >= 16 && t <= 76 && (t - 16) % 6 == 0) {
            int i = (t - 16) / 6;
            double a = i * 2.2 + random.nextDouble() * 0.4;
            Vec3 p = groundAt(c.x + Math.cos(a) * 1.5, c.z + Math.sin(a) * 1.5, c.y);
            blinkTo(p);
            faceToward(c);
            setFlag(F_STEALTH, false);
            triggerSwing();
            Vec3 m = c.add(0, 1.1, 0);
            Vfx.slash(level(), m, new Vec3(Math.cos(a + 1.57), 0, Math.sin(a + 1.57)), 1.7f, 150, random.nextFloat() * 360, CRIMSON, STEEL, 6);
            Vfx.burst(level(), m, Vfx.P_SPARK, 6, 0.3f, 0.12f, CRIMSON, 10);
            sound(GWSounds.SHING, 0.9f, 1.4f + random.nextFloat() * 0.3f);
            if (i % 3 == 0) sound(GWSounds.HEARTBEAT, 1.2f, 0.7f + i * 0.04f);
            for (LivingEntity e : enemiesNear(m, 2.0)) {
                e.invulnerableTime = 0;
                if (strike(e, attackDamage() * 0.5f, npSource(), 0.05, true)) bleed(e);
            }
        }
        if (t > 16 && t <= 78 && (t - 16) % 6 == 3) {
            setFlag(F_STEALTH, true);
            Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_SMOKE, 6, 0.15f, 0.4f, SOOT, 18);
        }
        if (t == 82) {
            speak("grailwar.speech.jack.np2");
            setFlag(F_STEALTH, false);
            Vec3 back = c.subtract(position()).multiply(1, 0, 1);
            back = back.lengthSqr() < 1e-4 ? forward() : back.normalize();
            blinkTo(groundAt(c.x - back.x * 1.4, c.z - back.z * 1.4, c.y));
            faceToward(c);
            Vfx.flare(level(), position().add(0, 1.65, 0).add(forward().scale(0.3)), 1.6f, EMBER, 14);
            sound(GWSounds.CURSE, 1.6f, 0.8f);
        }
        if (t == 90) {
            Vec3 m = c.add(0, 1.1, 0);
            sound(GWSounds.NP_RELEASE, 2f, 0.8f);
            sound(GWSounds.SWING_HEAVY, 1.6f, 1.2f);
            sound(GWSounds.RUPTURE, 1.6f, 1.2f);
            Vfx.slash(level(), m, forward(), 3.2f, 220, 45, CRIMSON, 0xFFFFE0E0, 16);
            Vfx.slash(level(), m, forward(), 3.2f, 220, -45, CRIMSON, 0xFFFFE0E0, 16);
            Vfx.of(VfxKind.FLARE, m).a(4f).color(CRIMSON).life(14).send(level());
            Vfx.of(VfxKind.SCREEN_CRACK, m).b(8).color(CRIMSON).life(18).send(level());
            Vfx.burst(level(), m, Vfx.P_SPARK, 40, 0.6f, 0.2f, CRIMSON, 20);
            Vfx.flash(level(), m, 0.4f, 40, 0xFFFF4050, 10);
            Vfx.shake(level(), m, 0.9f, 40, 14);
            for (LivingEntity e : enemiesNear(m, 3.2)) {
                e.invulnerableTime = 0;
                if (strike(e, attackDamage() * 3.4f, npSource(), 0.8, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 120, 1));
                    hitSpark(e, CRIMSON);
                }
            }
        }
    }

    private void triggerSwing() {
        Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_SMOKE, 4, 0.1f, 0.3f, SOOT, 14);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        if (dodgeCd > 0) dodgeCd--;
        if (fogTicks > 0) {
            fogTicks--;
            if (tickCount % 3 == 0) {
                for (int i = 0; i < 2; i++) {
                    double a = random.nextDouble() * Math.PI * 2, r = Math.sqrt(random.nextDouble()) * fogRadius;
                    FxUtil.particle(level(), GWParticles.SMOKE.get().opt(0xFF6A6C74, 1.1f + random.nextFloat() * 0.6f, 46, -0.004f, 0.94f, com.grailwar.particle.FxOptions.GROW | com.grailwar.particle.FxOptions.NO_COLLIDE | com.grailwar.particle.FxOptions.FADE_IN),
                            fogCenter.x + Math.cos(a) * r, fogCenter.y + 0.2 + random.nextDouble() * 1.2, fogCenter.z + Math.sin(a) * r,
                            1, 0.2, 0.1, 0.2, 0.005);
                }
            }
            if (tickCount % 10 == 0) {
                for (LivingEntity e : enemiesNear(fogCenter, fogRadius)) {
                    e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 0));
                }
                if (current == null || !"np".equals(current.name)) setFlag(F_STEALTH, inFog(this));
            }
            if (fogTicks == 0) setFlag(F_STEALTH, false);
        }
    }

    @Override
    public double preferredRange() {
        return 2.4;
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 9 && ready(fog) && random.nextInt(12) == 0) return fog;
        if (dist > 4 && dist < 16 && ready(gaslight) && random.nextInt(5) == 0) return gaslight;
        if (dist < 6 && ready(terror) && random.nextInt(14) == 0) return terror;
        if (dist > 3 && dist < 6 && cooldowns.getInt("melee") <= 0 && random.nextInt(3) == 0) return lunge;
        if (dist <= 3.2 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 24;
            return combo++ % 3 == 2 ? flurry : rake;
        }
        return null;
    }

    @Override
    protected ServantAction noblePhantasm(@Nullable LivingEntity target) {
        return whitechapel;
    }

    @Override
    protected float modifyIncomingDamage(DamageSource src, float amount) {
        // Unknowable: sometimes the blow passes through nothing but fog
        if (dodgeCd == 0 && random.nextFloat() < (inFog(this) ? 0.45f : 0.2f)) {
            dodgeCd = 60;
            Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_SMOKE, 12, 0.25f, 0.6f, 0xFF8A8A84, 22);
            sound(GWSounds.WHOOSH, 0.8f, 0.6f);
            Vec3 side = forward().cross(new Vec3(0, 1, 0)).scale(random.nextBoolean() ? 2.2 : -2.2);
            blinkTo(groundAt(getX() + side.x, getZ() + side.z, getY()));
            return 0;
        }
        return amount;
    }
}
