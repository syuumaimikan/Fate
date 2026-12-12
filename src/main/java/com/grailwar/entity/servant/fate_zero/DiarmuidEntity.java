package com.grailwar.entity.servant.fate_zero;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.core.ServantType;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.particle.FxOptions;
import com.grailwar.registry.GWEffects;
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
 * Lancer — Diarmuid Ua Duibhne. Dual spears: Gáe Buidhe (yellow, unhealable wounds) and Gáe Dearg (red, pierces magic).
 * Witch's Love Spot, Vitrification.
 */
public class DiarmuidEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int YELLOW = 0xFFE0C040, RED = 0xFFE04040, SILVER = 0xFFB0B0C0, WHITE = 0xFFFFFFFF;

    private int combo;
    private int comboTimer;
    private boolean buidheActive = false;
    private int buidheTimer = 0;

    private final ServantAction atk1 = act("attack1", 10).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.THRUST, 0.9f, 1.0f);
        if (t == 4) spearThrust(4.2, 1.0f, 0.6, buidheActive ? YELLOW : SILVER);
    });
    private final ServantAction atk2 = act("attack2", 12).rooted().cooldown(3).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 0.9f, 1.1f);
        if (t == 5) swing(3.8, 100, 1.0f, 0.7, new Vec3(-1, 0, 0.2), new Vec3(0, 0, 1), 170, 1.0f, RED, WHITE);
    });
    private final ServantAction atk3 = act("attack3", 16).rooted().cooldown(8).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 2) {
            sound(GWSounds.SWING_HEAVY, 1f, 1f);
            Vec3 d = aim().subtract(position());
            double len = Math.min(d.horizontalDistance(), 4) * 0.2;
            Vec3 h = new Vec3(d.x, 0, d.z).normalize().scale(len);
            setDeltaMovement(h.x, 0.4, h.z);
        }
        if (t == 9) {
            Vec3 c = local(0, 0, 2.2);
            VfxMath.slash(position().add(0, 1.2, 0), dirLocal(0, 1, 0.3), dirLocal(0, 0, 1), 160, 3.6f, YELLOW, RED, 9).send(level());
            slam(c, 3.6, 1.5f, 1.0, SILVER, 0.4f);
            sound(GWSounds.SLAM, 0.8f, 1.3f);
        }
    });

    /** Gáe Buidhe: the yellow rose of unhealable wounds. */
    private final ServantAction buidhe = act("skill1", 18).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.diarmuid.buidhe");
            sound(GWSounds.NP_CHARGE, 1.3f, 0.9f);
            Vfx.of(VfxKind.GATHER, local(0.3, 1.5, 0.5)).a(3f).b(3).color(YELLOW).life(14).variant(Vfx.P_GLOW).send(level());
            buidheActive = true;
            buidheTimer = 600; // 30 seconds
        }
        if (t % 3 == 0) Vfx.burst(level(), local(0.3, 1.5, 0.5), Vfx.P_SPARK, 3, 0.1f, 0.15f, YELLOW, 12);
    });

    /** Gáe Dearg: the red rose that pierces magic. */
    private final ServantAction dearg = act("skill2", 20).rooted().cooldown(200).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.diarmuid.dearg");
            sound(GWSounds.NP_CHARGE, 1.3f, 1.1f);
            Vfx.of(VfxKind.GATHER, local(-0.3, 1.5, 0.5)).a(3f).b(3).color(RED).life(14).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 10 && tg != null && distanceToSqr(tg) < 5 * 5 && hasLineOfSight(tg)) {
            sound(GWSounds.SWING_HEAVY, 1.2f, 1.3f);
            // Pierce magic: remove all beneficial effects
            dispelBuffs(tg);
            strike(tg, attackDamage() * 2.0f, magicSource(null), 1.0, true);
            tg.setDeltaMovement(tg.getDeltaMovement().add(0, 0.5, 0));
            Vfx.of(VfxKind.SHOCKWAVE, tg.position().add(0, 1, 0)).a(5).b(1).color(RED).life(14).send(level());
            Vfx.burst(level(), tg.position().add(0, 1.2, 0), Vfx.P_SPARK, 25, 0.4f, 0.5f, RED, 18);
        }
    });

    /** Vitrification: mental protection and evasion. */
    private final ServantAction vitrification = act("skill3", 14).cooldown(240).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.diarmuid.vitrification");
            sound(GWSounds.BARRIER, 1.2f, 1.4f);
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 1, false, false));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 1, false, false));
            Vfx.of(VfxKind.AURA, position()).a(1.2f).color(SILVER).life(400).follow(this).variant(Vfx.P_GLOW).send(level());
        }
        if (t % 3 == 0) Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_SPARK, 2, 0.1f, 0.12f, SILVER, 10);
    });

    /** Successive strikes with Gáe Dearg and Gáe Buidhe. */
    private final ServantAction np = act("np", 48).rooted().cinematic().onTick(this::npTick)
            .onEnd(() -> setFlag(F_REVEALED, false));

    public DiarmuidEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.DIARMUID;
    }

    private void spearThrust(double reach, float mul, double knock, int color) {
        Vec3 o = position().add(0, 1.2, 0);
        Vec3 d = aimDir();
        if (Math.abs(d.y) > 0.5) d = new Vec3(d.x, Math.signum(d.y) * 0.5, d.z).normalize();
        Vec3 end = o.add(d.scale(reach));
        Vfx.of(VfxKind.BEAM, o.add(d.scale(0.8))).dir(end.subtract(o)).a(0.26f).b(1).colors(color, WHITE).life(4).variant(2).send(level());
        Vfx.burst(level(), end, Vfx.P_SHARD, 4, 0.2f, 0.12f, color, 8);
        for (LivingEntity e : enemiesInCapsule(o, end, 0.9)) {
            if (strike(e, attackDamage() * mul, meleeSource(), knock, false)) {
                hitSpark(e, color);
                if (buidheActive) {
                    // Gáe Buidhe: apply unhealable wound effect
                    e.addEffect(new MobEffectInstance(com.grailwar.registry.GWEffects.THORN_CURSE, 400, 0));
                }
            }
        }
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        if (buidheTimer > 0) {
            buidheTimer--;
            if (buidheTimer == 0) buidheActive = false;
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 12 && ready(buidhe) && !buidheActive && random.nextInt(60) == 0) return buidhe;
        if (dist < 5 && ready(dearg) && target.getActiveEffects().stream().anyMatch(effect -> effect.getEffect().value().isBeneficial()) && random.nextInt(80) == 0) return dearg;
        if (ready(vitrification) && getHealth() < getMaxHealth() * 0.5f && random.nextInt(100) == 0) return vitrification;
        if (dist <= 4.2 && cooldowns.getInt("melee") <= 0) {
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
        return 70;
    }

    private void npTick(int tick, @Nullable LivingEntity target) {
        if (tick == 0) {
            setFlag(F_REVEALED, true);
            Vfx.npTitle(level(), position(), "grailwar.np.diarmuid", YELLOW, RED, 48);
            Vfx.flare(level(), local(0.35, 1.5, 0.62), 0.8f, RED, 12);
            Vfx.flare(level(), local(-0.35, 1.3, 0.53), 0.8f, YELLOW, 21);
        }
        if (tick == 11 && target != null && hasLineOfSight(target) && distanceToSqr(target) < 11 * 11) {
            Vec3 step = target.position().subtract(position()).multiply(1, 0, 1);
            Vec3 near = position().add(step.normalize().scale(Math.max(0, step.length() - 2.25)));
            if (level().noCollision(this, getBoundingBox().move(near.subtract(position())))) blinkTo(near);
        }
        if (tick != 15 && tick != 27) return;
        int color = tick == 15 ? RED : YELLOW;
        Vec3 from = local(tick == 15 ? 0.28 : -0.28, 1.25, 0.46);
        Vec3 end = from.add(aimDir().scale(4.4));
        sound(GWSounds.THRUST, 1.35f, tick == 15 ? 1.21f : 0.94f);
        Vfx.of(VfxKind.BEAM, from).dir(end.subtract(from)).a(0.15f).b(1)
                .colors(color, WHITE).life(5).variant(2).send(level());
        for (LivingEntity enemy : enemiesInCapsule(from, end, 0.76)) {
            if (!hasLineOfSight(enemy)) continue;
            if (tick == 15) dispelBuffs(enemy);
            if (strike(enemy, attackDamage() * 1.60f, npSource(), 0.25, true)) {
                if (tick == 27) enemy.addEffect(new MobEffectInstance(com.grailwar.registry.GWEffects.THORN_CURSE, 360, 0));
                hitSpark(enemy, color);
            }
        }
    }

    private static void dispelBuffs(LivingEntity target) {
        target.getActiveEffects().stream().map(MobEffectInstance::getEffect)
                .filter(effect -> effect.value().isBeneficial()).toList().forEach(target::removeEffect);
    }
}