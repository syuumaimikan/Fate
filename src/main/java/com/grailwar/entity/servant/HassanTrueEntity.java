package com.grailwar.entity.servant;

import com.grailwar.entity.servant.ServantAction;
import com.grailwar.core.ServantType;
import com.grailwar.particle.FxOptions;
import com.grailwar.registry.GWParticles;
import com.grailwar.registry.GWSounds;
import com.grailwar.util.FxUtil;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import com.grailwar.vfx.VfxMath;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * True Assassin (Hassan-i-Sabbah / Shadow) — Zabaniya: Delusional Phantasm.
 */
public class HassanTrueEntity extends ServantEntity {
    public static final int SHADOW = 0xFF0A0A0A, PURPLE = 0xFF6A00A0, RED = 0xFFE03030, WHITE = 0xFFFFFFFF;

    private int combo;
    private int comboTimer;

    private final ServantAction atk1 = act("attack1", 9).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.1f, 1.4f);
        if (t == 3) swing(3.0, 65, 1.1f, 0.5, new Vec3(0.7, 0, 0.2), new Vec3(0, 0, 1), 120, 1.0f, PURPLE, RED);
    });
    private final ServantAction atk2 = act("attack2", 9).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.1f, 1.5f);
        if (t == 3) swing(3.0, 65, 1.1f, 0.5, new Vec3(-0.7, 0, 0.2), new Vec3(0, 0.1, 1), 110, 1.0f, PURPLE, RED);
    });
    private final ServantAction atk3 = act("attack3", 14).rooted().cooldown(7).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1.1f, 1.2f);
        if (t == 6) {
            Vec3 c = local(0, 0, 1.5);
            VfxMath.slash(position().add(0, 1.0, 0), dirLocal(0, 0.3, 0.5), dirLocal(0, 0, 1), 100, 2.8f, PURPLE, RED, 7).send(level());
            slam(c, 2.8, 1.5f, 1.0, PURPLE, 0.35f);
            sound(GWSounds.SLAM, 0.8f, 1.4f);
        }
    });

    /** Shadow Meld: become one with shadows, invulnerable and fast. */
    private final ServantAction shadowMeld = act("skill1", 30).cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.hassan_true.shadow");
            sound(GWSounds.DEMATERIALIZE, 0.7f, 1.5f);
            Vfx.of(VfxKind.SPIRAL, position().add(0, 1, 0)).dir(new Vec3(0, 2, 0)).a(2f).b(3).color(SHADOW).life(12).variant(Vfx.P_GLOW).send(level());
            setFlag(F_STEALTH, true);
            setNoGravity(true);
        }
        if (t > 0 && t < 25) {
            if (tg != null) {
                Vec3 behind = tg.position().add(tg.getLookAngle().scale(-2));
                setDeltaMovement(behind.subtract(position()).scale(0.15));
            }
        }
        if (t == 25) {
            setFlag(F_STEALTH, false);
            setNoGravity(false);
            if (tg != null) {
                sound(GWSounds.SWING_HEAVY, 1.3f, 1.2f);
                swing(4.0, 100, 2.0f, 1.2, new Vec3(0, 0, 0.5), new Vec3(0, 0.2, 1), 180, 1.3f, PURPLE, RED);
            }
        }
    });

    /** Zabaniya: Delusional Phantasm - attack through target's shadow. */
    private final ServantAction zabaniyaPhantasm = act("skill2", 25).rooted().cooldown(200).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.hassan_true.zabaniya");
            sound(GWSounds.NP_CHARGE, 1.5f, 0.8f);
            Vfx.of(VfxKind.GATHER, tg != null ? tg.position().add(0, 0.5, 0) : position().add(0, 1, 0)).a(4f).b(5).color(PURPLE).life(20).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 15 && tg != null) {
            sound(GWSounds.BIG_IMPACT, 1.5f, 1.3f);
            sound(GWSounds.DEMATERIALIZE, 1f, 1.4f);
            Vfx.of(VfxKind.SHOCKWAVE, tg.position().add(0, 0.5, 0)).a(5).b(1).color(RED).life(14).send(level());
            Vfx.burst(level(), tg.position().add(0, 1, 0), Vfx.P_SPARK, 35, 0.5f, 0.6f, PURPLE, 20);
            Vfx.of(VfxKind.PILLAR, tg.position().add(0, 0.5, 0)).a(0.5f).b(25).colors(PURPLE, RED).life(35).range(96).send(level());
            if (strike(tg, attackDamage() * 3.5f, npSource(), 0, true)) {
                tg.setDeltaMovement(tg.getDeltaMovement().add(0, 0.8, 0));
                hitSpark(tg, RED);
            }
        }
    });

    /** Shadow Clone: create a decoy that distracts enemies. */
    private final ServantAction shadowClone = act("skill3", 20).cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.hassan_true.clone");
            sound(GWSounds.WHOOSH, 0.9f, 1.3f);
            Vfx.of(VfxKind.SPIRAL, position().add(0, 1, 0)).dir(forward().scale(-3)).a(2f).b(3).color(SHADOW).life(12).send(level());
            // Visual clone effect
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(1.5f).color(SHADOW).life(120).follow(this).send(level());
        }
    });

    private final ServantAction np = act("np", 55).rooted().cinematic().onTick(this::npTick).onEnd(() -> setFlag(F_STEALTH, false));

    public HassanTrueEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.HASSAN_TRUE;
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 12 && ready(shadowMeld) && (getHealth() < getMaxHealth() * 0.4f || random.nextInt(80) == 0)) return shadowMeld;
        if (dist < 15 && ready(zabaniyaPhantasm) && target.getHealth() > target.getMaxHealth() * 0.6f && random.nextInt(100) == 0) return zabaniyaPhantasm;
        if (ready(shadowClone) && random.nextInt(150) == 0) return shadowClone;
        if (dist <= 3.0 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 30;
            int c = combo++ % 3;
            return c == 0 ? atk1 : c == 1 ? atk2 : atk3;
        }
        return null;
    }

    @Override
    protected ServantAction noblePhantasm(@Nullable LivingEntity target) {
        return np;
    }

    @Override
    protected float npManaCost() {
        return 60;
    }

    private void npTick(int tick, @Nullable LivingEntity target) {
        if (tick == 0) {
            actionOrigin = position();
            Vfx.npTitle(level(), position(), "grailwar.np.hassan_true", PURPLE, SHADOW, 76);
            sound(GWSounds.DEMATERIALIZE, 1.35f, 0.65f);
            setFlag(F_STEALTH, true);
            Vfx.of(VfxKind.CIRCLE, actionOrigin.add(0, 0.04, 0)).a(8).b(2).d(5)
                    .colors(0xFF332349, PURPLE).life(68).variant(Vfx.TEX_RUNE).send(level());
        }
        if (tick == 0) {
            Vfx.of(VfxKind.AURA, position()).a(1.3f).color(SHADOW).variant(Vfx.P_SMOKE).life(36).follow(this).send(level());
            Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_SMOKE, 30, 0.3f, 0.6f, 0xFF201830, 26);
        }
        // the shadows of the field reach up round the target and hold it
        if (tick >= 10 && tick <= 28 && tick % 6 == 4 && target != null && target.isAlive() && target.distanceToSqr(actionOrigin) <= 8 * 8) {
            int k = (tick - 10) / 6;
            Vfx.slash(level(), target.position().add(0, 0.15, 0), new Vec3(0, 1, 0), 1.4f + k * 0.25f, 140, k * 95, SHADOW, PURPLE, 12);
            Vfx.burst(level(), target.position().add(0, 0.2, 0), Vfx.P_SMOKE, 8, 0.15f, 0.5f, 0xFF201830, 18);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 24, 3, false, false));
            sound(GWSounds.WHOOSH, 0.8f, 0.55f + k * 0.1f);
        }
        // he rises out of the target's own shadow, at its back
        if (tick == 31 && target != null && target.isAlive() && target.distanceToSqr(actionOrigin) <= 8 * 8) {
            Vec3 look = target.getLookAngle().multiply(1, 0, 1);
            if (look.lengthSqr() < 1e-4) look = target.position().subtract(position()).multiply(1, 0, 1);
            Vec3 behind = target.position().subtract(look.normalize().scale(1.3));
            if (level().noCollision(this, getBoundingBox().move(behind.subtract(position())))) blinkTo(behind);
            faceToward(target.getBoundingBox().getCenter());
            Vfx.burst(level(), position().add(0, 0.6, 0), Vfx.P_SMOKE, 24, 0.35f, 0.6f, 0xFF201830, 20);
            sound(GWSounds.DEMATERIALIZE, 1.2f, 1.3f);
        }
        if (tick >= 10 && tick <= 58 && tick % 6 == 4) {
            Vfx.of(VfxKind.SHOCKWAVE, actionOrigin.add(0, 0.09, 0)).a(8).b(1)
                    .color(0xFF38244B).life(16).send(level());
            for (LivingEntity enemy : enemiesNear(actionOrigin, 8)) {
                enemy.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 18, 0, false, false));
            }
        }
        if (tick == 36 && target != null && target.isAlive() && target.distanceToSqr(actionOrigin) <= 8 * 8) {
            Vec3 at = target.getBoundingBox().getCenter();
            Vfx.slash(level(), at, new Vec3(0.8, 0.1, 0.6), 2.3f, 151, -45, PURPLE, RED, 11);
            Vfx.slash(level(), at, new Vec3(-0.8, 0.1, 0.6), 2.3f, 151, 45, PURPLE, RED, 11);
            Vfx.burst(level(), at, Vfx.P_SMOKE, 22, 0.3f, 0.4f, SHADOW, 23);
            Vfx.burst(level(), at, Vfx.P_SPARK, 18, 0.4f, 0.22f, RED, 14);
            Vfx.screenSlash(level(), at, 2, 35f, RED, 10);
            Vfx.shockwave(level(), actionOrigin.add(0, 0.1, 0), 8f, 0xFF38244B, 18, false);
            Vfx.shake(level(), at, 1.1f, 30, 10);
            if (strike(target, attackDamage() * 2.9f, npSource(), 0.32, true)) hitSpark(target, RED);
            sound(GWSounds.SHING, 1.4f, 0.78f);
            sound(GWSounds.SWORD_HIT, 1.3f, 0.7f);
        }
        // a second blade, from the other side, before the shadow lets go
        if (tick == 41 && target != null && target.isAlive() && distanceToSqr(target) <= 4 * 4) {
            Vec3 at = target.getBoundingBox().getCenter();
            Vfx.slash(level(), at, new Vec3(0, 1, 0.2), 2.0f, 160, 180, SHADOW, RED, 9);
            Vfx.burst(level(), at, Vfx.P_SPARK, 14, 0.35f, 0.2f, RED, 12);
            target.invulnerableTime = 0;
            if (strike(target, attackDamage() * 1.1f, npSource(), 0.6, true)) hitSpark(target, RED);
            sound(GWSounds.SWING_HEAVY, 1.2f, 1.2f);
        }
    }
}
