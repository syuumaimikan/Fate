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
    private final ServantAction fromHell = act("np", 86).rooted().cinematic().freeFacing()
            .onTick(this::fromHell).onEnd(() -> setFlag(F_EMPOWERED, false));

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

    private void fromHell(int tick, @Nullable LivingEntity target) {
        if (tick == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.jack", CRIMSON, FOG, 84);
            sound(GWSounds.HEARTBEAT, 1.45f, 0.62f);
        }
        if (tick == 12) {
            setFlag(F_EMPOWERED, true);
            raiseFog(position(), 8, 86);
            setFlag(F_STEALTH, false);
            Vfx.burst(level(), position().add(0, 1.9, 0), Vfx.P_SMOKE, 25, 0.41f, 0.29f, SOOT, 26);
            sound(GWSounds.ROAR, 1.75f, 0.62f);
        }
        if (target != null && target.isAlive()) faceToward(target.position());
        if (tick == 32 && target != null && hasLineOfSight(target) && distanceToSqr(target) <= 14 * 14) {
            Vec3 at = target.position().subtract(forward().scale(2.9));
            if (level().noCollision(this, getBoundingBox().move(at.subtract(position())))) blinkTo(at);
        }
        if (tick != 42 && tick != 55) return;
        int side = tick == 42 ? -1 : 1;
        Vec3 cut = local(side * 0.55, 1.65, 1.9);
        for (int claw = -1; claw <= 1; claw++) {
            Vfx.slash(level(), cut.add(dirLocal(claw * 0.30, claw * -0.14, 0)),
                    dirLocal(0.33 * side, 0.06, 1), 3.2f, 127, 37 * side, CRIMSON, STEEL, 12);
        }
        Vfx.burst(level(), cut, Vfx.P_SMOKE, 18, 0.38f, 0.35f, SOOT, 24);
        sound(GWSounds.SWING_HEAVY, 1.9f, 0.65f);
        for (LivingEntity enemy : enemiesInArc(5.0, 115, 3.2)) {
            if (hasLineOfSight(enemy) && strike(enemy, attackDamage() * 1.9f, npSource(), 0.55, true)) bleed(enemy);
        }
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
        return fromHell;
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
