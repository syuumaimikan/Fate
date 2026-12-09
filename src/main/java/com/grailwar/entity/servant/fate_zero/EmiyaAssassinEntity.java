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

    /** Projection: Kanshou & Bakuya thrown as boomerangs. */
    private final ServantAction craneWing = act("skill2", 28).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.emiya.crane");
            sound(GWSounds.SWING, 1f, 0.9f);
            Vfx.of(VfxKind.SPIRAL, position().add(0, 1.5, 0)).dir(forward()).a(2f).b(3).color(RED).life(16).send(level());
        }
        if (t >= 6 && t <= 24 && t % 6 == 0) {
            sound(GWSounds.SWING, 0.9f, 1.2f);
            Vec3 o = local(0, 1.5, 0.5);
            Vec3 d = aimDir();
            for (LivingEntity e : enemiesInCapsule(o, o.add(d.scale(18)), 1.8)) {
                if (strike(e, attackDamage() * 1.0f, magicSource(null), 1.3, true)) {
                    hitSpark(e, RED);
                }
            }
            Vfx.of(VfxKind.SPIRAL, o).dir(d.scale(18)).a(1.5f).b(2).color(RED).life(12).variant(Vfx.P_GLOW).send(level());
        }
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

    /** Unlimited Blade Works: Infinite Creation of Swords. */
    private final ServantAction ubw = act("np", 110).rooted().cinematic().onTick(this::ubwTick);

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
        if (dist < 14 && ready(craneWing) && random.nextInt(80) == 0) return craneWing;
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
        return ubw;
    }

    @Override
    protected float npManaCost() {
        return 100;
    }

    private void ubwTick(int t, @Nullable LivingEntity tg) {
        Vec3 center = position().add(0, 1.2, 0);
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.emiya_assassin", RED, 0xFFC0392B, 110);
            speak("grailwar.speech.emiya.np1");
            sound(GWSounds.NP_CHARGE, 2.5f, 0.9f);
            setFlag(F_REVEALED, true);
            Vfx.of(VfxKind.DOME, center).a(20f).color(0x88E03030).life(100).follow(this).send(level());
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(22f).b(1).d(12).colors(RED, GOLD).life(100).variant(Vfx.TEX_SUMMON).follow(this).send(level());
        }
        if (t >= 4 && t < 60) {
            if (t % 3 == 0) {
                Vec3 p = center.add((random.nextDouble() - 0.5) * 30, (random.nextDouble() - 0.5) * 10, (random.nextDouble() - 0.5) * 30);
                Vfx.of(VfxKind.SPIRAL, p).dir(new Vec3(0, 1, 0)).a(1.2f).b(2).color(t % 6 == 0 ? RED : GOLD).life(10).variant(Vfx.P_GLOW).send(level());
            }
            if (t % 10 == 0) Vfx.of(VfxKind.SHOCKWAVE, center).a(12).b(1).color(RED).life(20).send(level());
        }
        if (t == 50) {
            speak("grailwar.speech.emiya.np2");
            Vfx.shake(level(), center, 0.6f, 60, 24);
        }
        if (t == 60) {
            sound(GWSounds.NP_RELEASE, 3f, 1f);
            sound(GWSounds.BEAM_ROAR, 2.5f, 0.9f);
            Vec3 d = aimDir();
            if (Math.abs(d.y) > 0.5) d = new Vec3(d.x, Math.signum(d.y) * 0.5, d.z).normalize();
            Vec3 end = center.add(d.scale(50));
            actionOrigin = center;
            actionAim = end;
            Vfx.of(VfxKind.BEAM, center).dir(d.scale(50)).a(4.0f).b(8).c(5f).colors(RED, GOLD).life(30).variant(0).range(192).send(level());
            Vfx.flash(level(), center, 1.0f, 80, 0xFFFF6B6B, 24);
            Vfx.shake(level(), center, 1.5f, 80, 30);
        }
        if (t >= 60 && t <= 100) {
            Vec3 o = actionOrigin;
            Vec3 end = actionAim;
            Vec3 d = end.subtract(o).normalize();
            if (t % 4 == 1) {
                for (LivingEntity e : enemiesInCapsule(o, end, 3.0)) {
                    strike(e, attackDamage() * 1.4f, npSource(), 0.3, true);
                    e.igniteForSeconds(5);
                }
            }
            if (t % 3 == 0) {
                double along = 5 + random.nextDouble() * 45;
                Vec3 p = o.add(d.scale(along));
                Vfx.of(VfxKind.SHOCKWAVE, p).dir(d).a(5 + random.nextFloat() * 3).b(1).color(RED).life(12).send(level());
                Vfx.burst(level(), p, Vfx.P_SPARK, 20, 0.5f, 0.3f, RED, 18);
            }
        }
        if (t == 105) setFlag(F_REVEALED, false);
    }
}