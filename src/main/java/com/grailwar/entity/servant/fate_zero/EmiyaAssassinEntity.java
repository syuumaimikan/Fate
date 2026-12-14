package com.grailwar.entity.servant.fate_zero;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.core.ServantType;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.entity.servant.ServantAction;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Assassin — EMIYA (Assassin class). The Counter Guardian as an Assassin.
 * Projection Magecraft, Presence Concealment, Triple-Linked Crane Wings, Unlimited Blade Works.
 */
public class EmiyaAssassinEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int DARK_RED = 0xFF2A1A2A, RED = 0xFFE03030, WHITE = 0xFFFFFFFF, GOLD = 0xFFFFD86A, BLUE = 0xFF6FA8FF;

    private int combo;
    private int comboTimer;
    private int stealthTimer = 0;

    private final ServantAction atk1 = act("attack1", 10).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 0.9f, 1.2f);
        if (t == 4) swing(3.2, 75, 1.0f, 0.6, new Vec3(0.8, 0.1, 0.3), new Vec3(0, 0, 1), 140, 1.0f, RED, WHITE);
    });
    private final ServantAction atk2 = act("attack2", 10).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 0.9f, 1.3f);
        if (t == 4) swing(3.2, 75, 1.0f, 0.6, new Vec3(-0.8, -0.2, 0.3), new Vec3(0, 0.1, 1), 130, 1.0f, RED, WHITE);
    });
    private final ServantAction atk3 = act("attack3", 14).rooted().cooldown(6).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1.1f);
        if (t == 6) {
            Vec3 c = local(0, 0, 1.8);
            VfxMath.slash(position().add(0, 1.1, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 120, 3.0f, RED, WHITE, 8).send(level());
            slam(c, 3.0, 1.5f, 1.1, RED, 0.4f);
            sound(GWSounds.SLAM, 0.7f, 1.4f);
        }
    });

    /** Presence Concealment: vanish and strike from shadows. */
    private final ServantAction concealment = act("skill1", 16).cooldown(100).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.emiya_assassin.concealment");
            sound(GWSounds.DEMATERIALIZE, 0.8f, 1.6f);
            Vfx.of(VfxKind.SPIRAL, position().add(0, 1, 0)).dir(new Vec3(0, 2, 0)).a(1.5f).b(2).color(DARK_RED).life(10).variant(Vfx.P_GLOW).send(level());
            setFlag(F_STEALTH, true);
            stealthTimer = 200; // 10 seconds
        }
        if (t == 8 && tg != null) {
            Vec3 behind = tg.position().add(tg.getLookAngle().scale(-2.5));
            blinkTo(new Vec3(behind.x, position().y, behind.z));
            sound(GWSounds.WHOOSH, 1f, 1.3f);
            Vfx.of(VfxKind.SPIRAL, position().add(0, 1, 0)).dir(new Vec3(0, -2, 0)).a(1.5f).b(2).color(DARK_RED).life(10).variant(Vfx.P_GLOW).send(level());
            setFlag(F_STEALTH, false);
            stealthTimer = 0;
        }
        if (t == 10 && tg != null) {
            sound(GWSounds.SWING_HEAVY, 1.2f, 1.2f);
            swing(3.5, 90, 2.0f, 1.2, new Vec3(0, 0, 0.5), new Vec3(0, 0.2, 1), 160, 1.3f, RED, WHITE);
        }
    });

    private final ServantAction firearm = act("skill2", 28).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 8 || t == 13 || t == 18) fireRound(tg, 1.04f);
    });

    /** Mind's Eye (True): calm analysis grants perfect evasion and counter. */
    private final ServantAction mindsEye = act("skill3", 20).rooted().cooldown(240).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.emiya.mindseye");
            sound(GWSounds.BARRIER, 1.3f, 1.4f);
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 2, false, false));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 1, false, false));
            Vfx.of(VfxKind.AURA, position()).a(1.5f).color(BLUE).life(400).follow(this).variant(Vfx.P_GLOW).send(level());
        }
    });

    private final ServantAction chronosRose = act("np", 72).rooted().cinematic().freeFacing()
            .onTick(this::chronosRoseTick);

    public EmiyaAssassinEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.EMIYA_ASSASSIN;
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        if (stealthTimer > 0) {
            stealthTimer--;
            if (stealthTimer == 0) setFlag(F_STEALTH, false);
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 12 && ready(concealment) && random.nextInt(60) == 0) return concealment;
        if (dist < 14 && ready(firearm) && random.nextInt(80) == 0) return firearm;
        if (ready(mindsEye) && getHealth() < getMaxHealth() * 0.5f && random.nextInt(100) == 0) return mindsEye;
        if (dist <= 3.2 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 35;
            int c = combo++ % 3;
            return c == 0 ? atk1 : c == 1 ? atk2 : atk3;
        }
        return null;
    }

    @Override
    protected ServantAction noblePhantasm(@Nullable LivingEntity target) {
        return chronosRose;
    }

    @Override
    protected float npManaCost() {
        return 100;
    }

    private void fireRound(@Nullable LivingEntity target, float multiplier) {
        Vec3 from = local(0.24, 1.46, 0.72);
        Vec3 goal = target != null ? target.getBoundingBox().getCenter() : from.add(aimDir().scale(16));
        Vec3 to = from.add(goal.subtract(from).normalize().scale(16));
        var block = level().clip(new net.minecraft.world.level.ClipContext(from, to,
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this));
        if (block.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) to = block.getLocation();
        LivingEntity hit = null;
        for (LivingEntity candidate : enemiesInCapsule(from, to, 0.28)) {
            if (hit == null || candidate.distanceToSqr(from) < hit.distanceToSqr(from)) hit = candidate;
        }
        if (hit != null) {
            to = hit.getBoundingBox().getCenter();
            if (strike(hit, attackDamage() * multiplier, magicSource(null), 0.19, false)) hitSpark(hit, WHITE);
        }
        Vfx.of(VfxKind.BEAM, from).dir(to.subtract(from)).a(0.045f).b(4).c(2)
                .colors(0xFFFFB953, WHITE).life(3).send(level());
        Vfx.flare(level(), from, 0.67f, 0xFFFFC267, 4);
        sound(GWSounds.GUNSHOT, 1.3f, 0.95f + random.nextFloat() * 0.15f);
    }

    /**
     * Chronos Rose: Time Alter. He speeds up his own time inside his body and the world around him seems to stand
     * still; he flickers from point to point round his target, firing a burst from each and cutting in between, and
     * ends with a single round from the break-action pistol, the bullet made from his own ribs that severs and
     * rebinds whatever it hits.
     */
    private void chronosRoseTick(int tick, @Nullable LivingEntity target) {
        if (tick == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.emiya_assassin", RED, WHITE, 66);
            speak("grailwar.speech.emiya_assassin.accel");
            sound(GWSounds.HEARTBEAT, 1.45f, 0.67f);
            sound(GWSounds.CLOCK_ACCEL, 1.6f, 1.0f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.06, 0)).a(2.1f).b(3).d(12)
                    .colors(DARK_RED, WHITE).life(26).variant(Vfx.TEX_RUNE).send(level());
            // the clock inside his body, racing
            Vfx.of(VfxKind.CLOCK_DIAL, position().add(0, 0.08, 0)).dir(new Vec3(0, 1, 0)).a(2.6f).b(9)
                    .colors(RED, WHITE).life(60).follow(this).range(96).send(level());
        }
        if (tick == 6) {
            Vfx.timeDilation(level(), position(), 0.9f, 46, 0.3f, 0.7f, 0.5f);
            sound(GWSounds.HEARTBEAT, 1.2f, 1.6f);
        }
        if (target != null && target.isAlive() && distanceToSqr(target) <= 18 * 18) {
            if (tick >= 10 && tick <= 45 && (tick - 10) % 5 == 0) {
                // a flicker to the next point round the target, leaving a red streak behind
                int beat = (tick - 10) / 5;
                double angle = beat * 2.4 + 0.6;
                double radius = beat % 2 == 0 ? 4.5 : 2.2;
                Vec3 from = position();
                Vec3 spot = target.position().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
                if (level().noCollision(this, getBoundingBox().move(spot.subtract(from)))) {
                    blinkTo(spot);
                    Vfx.of(VfxKind.BEAM, from.add(0, 1, 0)).dir(spot.subtract(from)).a(0.3f).b(2).colors(RED, WHITE).life(6).variant(2).send(level());
                    Vfx.burst(level(), from.add(0, 1, 0), Vfx.P_SMOKE, 8, 0.15f, 0.4f, 0xAA2A1A2A, 12);
                }
                faceToward(target.position());
                if (beat % 2 == 0) {
                    // a burst from the submachine gun
                    for (int round = 0; round < 3; round++) fireRound(target, 0.32f);
                } else {
                    swing(3.2, 90, 0.7f, 0.25, new Vec3(0, 0, 0.5), new Vec3(beat % 4 == 1 ? 0.5 : -0.5, 0.3, 1), 150, 1.2f, RED, WHITE);
                }
            } else if (tick > 45) {
                faceToward(target.position());
            }
        }
        if (tick == 50) {
            Vfx.flare(level(), local(0.24, 1.46, 0.72), 1.0f, GOLD, 12);
            sound(GWSounds.SHEATH, 1.2f, 1.4f);
        }
        if (tick == 56) originBullet(target);
    }

    /** The Origin Bullet: one heavy round whose hit leaves cracks of severed-and-rebound light over the target. */
    private void originBullet(@Nullable LivingEntity target) {
        Vec3 from = local(0.24, 1.46, 0.72);
        Vec3 goal = target != null ? target.getBoundingBox().getCenter() : from.add(aimDir().scale(20));
        Vfx.of(VfxKind.BEAM, from).dir(goal.subtract(from)).a(0.14f).b(4).c(2).colors(GOLD, WHITE).life(6).send(level());
        Vfx.flare(level(), from, 2.4f, 0xFFFFD08A, 6);
        Vfx.of(VfxKind.MACH_RINGS, from).dir(goal.subtract(from).normalize().scale(3)).a(0.8f).b(3).colors(GOLD, WHITE).life(10).send(level());
        sound(GWSounds.GUNSHOT, 2.4f, 0.7f);
        sound(GWSounds.SHOOT, 2.0f, 0.5f);
        sound(GWSounds.EXPLOSION, 0.8f, 1.6f);
        if (target == null || !target.isAlive() || !hasLineOfSight(target)) return;
        Vec3 at = target.getBoundingBox().getCenter();
        Vfx.impactFrame(level(), at, Vfx.INK_MONO, 4);
        for (int i = 0; i < 7; i++) {
            Vec3 d = new Vec3(random.nextDouble() - 0.5, random.nextDouble() - 0.5, random.nextDouble() - 0.5).normalize();
            Vfx.of(VfxKind.LIGHTNING, at).dir(d.scale(1.6 + random.nextDouble())).a(0.05f).b(0.4f).colors(WHITE, RED).life(12).send(level());
        }
        Vfx.burst(level(), at, Vfx.P_SHARD, 24, 0.4f, 0.16f, WHITE, 18);
        target.invulnerableTime = 0;
        if (strike(target, attackDamage() * 2.8f, npSource(), 0.6, true)) {
            target.getActiveEffects().stream().map(MobEffectInstance::getEffect)
                    .filter(effect -> effect.value().isBeneficial()).toList().forEach(target::removeEffect);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
        }
    }
}