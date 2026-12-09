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
 * True Berserker (Humbaba / Huwawa) — Guardian of the Cedar Forest. Monstrous strength, forest roar.
 */
public class HumbabaEntity extends ServantEntity {
    public static final int GREEN = 0xFF2E8B2E, BROWN = 0xFF8B4513, RED = 0xFFE03030, GOLD = 0xFFFFD86A;

    private int combo;
    private int comboTimer;
    private int roarCooldown;

    private final ServantAction atk1 = act("attack1", 16).rooted().cooldown(4).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 0.8f);
        if (t == 6) {
            swing(5.0, 90, 1.4f, 1.2, new Vec3(1.5, 0.2, 0.5), new Vec3(0, 0, 1), 180, 1.5f, GREEN, BROWN);
            Vfx.of(VfxKind.SHOCKWAVE, local(0, 1.5, 2.5)).dir(forward()).a(4f).b(1).color(GREEN).life(12).send(level());
        }
    });
    private final ServantAction atk2 = act("attack2", 16).rooted().cooldown(4).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 0.85f);
        if (t == 6) {
            swing(5.0, 90, 1.4f, 1.2, new Vec3(-1.5, 0.2, 0.5), new Vec3(0, 0.2, 1), 170, 1.5f, GREEN, BROWN);
            Vfx.of(VfxKind.SHOCKWAVE, local(0, 1.5, 2.5)).dir(forward()).a(4f).b(1).color(GREEN).life(12).send(level());
        }
    });
    private final ServantAction atk3 = act("attack3", 28).rooted().cooldown(15).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 2) sound(GWSounds.SWING_HEAVY, 1.2f, 0.7f);
        if (t == 12) {
            Vec3 c = local(0, 0, 3.5);
            VfxMath.slash(position().add(0, 2.5, 0), dirLocal(0, 1, 0.3), dirLocal(0, 0, 1), 200, 5.0f, GREEN, BROWN, 12).send(level());
            slam(c, 5.0, 2.0f, 2.0, GREEN, 0.6f);
            sound(GWSounds.SLAM, 1f, 1.2f);
            sound(GWSounds.BIG_IMPACT, 0.8f, 1.3f);
        }
    });

    /** Forest Guardian's Roar: fear and knockback in large radius. */
    private final ServantAction forestRoar = act("skill1", 35).rooted().cooldown(200).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.humbaba.roar");
            sound(GWSounds.NP_CHARGE, 1.5f, 0.6f);
            Vfx.of(VfxKind.GATHER, position().add(0, 3, 0)).a(6f).b(5).color(GREEN).life(20).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 15) {
            sound(GWSounds.BIG_IMPACT, 2f, 1f);
            sound(GWSounds.WIND_BURST, 1.5f, 0.7f);
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.5, 0)).a(30).b(1).color(GREEN).life(24).variant(1).send(level());
            Vfx.of(VfxKind.GROUND_CRACK, position().add(0, 0.1, 0)).a(25).color(GREEN).life(100).send(level());
            Vfx.burst(level(), position().add(0, 2, 0), Vfx.P_SMOKE, 50, 0.5f, 1.0f, 0xFF8A8070, 40);
            Vfx.shake(level(), position(), 1.5f, 120, 40);
            for (LivingEntity e : enemiesNear(position(), 25)) {
                if (strike(e, attackDamage() * 1.5f, magicSource(null), 3.0, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2, false, false));
                    hitSpark(e, GREEN);
                }
            }
            roarCooldown = 200;
        }
    });

    /** Cedar Forest Blessing: regen and resistance in forest biome. */
    private final ServantAction forestBlessing = act("skill2", 25).rooted().cooldown(240).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.humbaba.blessing");
            sound(GWSounds.HOLY_CHOIR, 1f, 1.1f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(8f).color(GREEN).life(150).follow(this).send(level());
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(10f).b(2).d(10).colors(GREEN, GOLD).life(150).variant(Vfx.TEX_SUMMON).follow(this).send(level());
        }
        if (t == 10) {
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 2, false, false));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 2, false, false));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 1, false, false));
            heal(getMaxHealth() * 0.15f);
            Vfx.burst(level(), position().add(0, 2, 0), Vfx.P_FLAME, 40, 0.4f, 0.6f, GREEN, 24);
        }
    });

    /** Monstrous Strength: temporary massive damage boost. */
    private final ServantAction monstrousStrength = act("skill3", 20).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.humbaba.strength");
            sound(GWSounds.NP_CHARGE, 1.2f, 0.7f);
            Vfx.of(VfxKind.GATHER, position().add(0, 2.5, 0)).a(5f).b(4).color(RED).life(16).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 8) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 180, 3, false, false));
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 1, 0)).a(12).b(1).color(RED).life(14).send(level());
            Vfx.burst(level(), position().add(0, 2.5, 0), Vfx.P_SPARK, 30, 0.5f, 0.6f, RED, 20);
        }
    });

    private final ServantAction np = act("np", 100).rooted().cinematic().onTick(this::npTick);

    public HumbabaEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.HUMBABA;
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        if (roarCooldown > 0) roarCooldown--;
        // Ambient forest particles
        if (tickCount % 10 == 0 && current == null) {
            Vec3 p = local((random.nextDouble() - 0.5) * 3, 1.5 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 3);
            FxUtil.particle(level(), GWParticles.SPARK.get().opt(0x882E8B2E, 0.4f, 12, -0.02f, 0.9f, FxOptions.GLOWY), p.x, p.y, p.z, 1, 0.2, 0.4, 0.2, 0.03);
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 30 && ready(forestRoar) && random.nextInt(120) == 0) return forestRoar;
        if (ready(forestBlessing) && getHealth() < getMaxHealth() * 0.5f && random.nextInt(100) == 0) return forestBlessing;
        if (ready(monstrousStrength) && random.nextInt(100) == 0) return monstrousStrength;
        if (dist <= 5.5 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 50;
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
        return 100;
    }

    private void npTick(int t, @Nullable LivingEntity tg) {
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.humbaba", GREEN, BROWN, 100);
            speak("grailwar.speech.humbaba.np");
            sound(GWSounds.NP_CHARGE, 2.5f, 0.6f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(40f).color(0x662E8B2E).life(120).follow(this).send(level());
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(45f).b(1).d(15).colors(GREEN, GOLD).life(120).variant(Vfx.TEX_SUMMON).follow(this).send(level());
        }
        if (t == 40) {
            speak("grailwar.speech.humbaba.np2");
            sound(GWSounds.BIG_IMPACT, 2.5f, 0.8f);
            sound(GWSounds.WIND_BURST, 2f, 0.6f);
        }
        if (t == 50) {
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.5, 0)).a(50).b(1).color(GREEN).life(30).variant(1).send(level());
            Vfx.of(VfxKind.GROUND_CRACK, position().add(0, 0.1, 0)).a(45).color(GREEN).life(150).send(level());
            Vfx.burst(level(), position().add(0, 2, 0), Vfx.P_SMOKE, 80, 0.6f, 1.2f, 0xFF8A8070, 60);
            Vfx.shake(level(), position(), 2.5f, 200, 60);
            for (LivingEntity e : enemiesNear(position(), 45)) {
                if (strike(e, attackDamage() * 2.5f, npSource(), 4.0, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 3, false, false));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 2, false, false));
                    hitSpark(e, GREEN);
                }
            }
        }
        if (t >= 50 && t <= 90 && t % 8 == 0) {
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.5, 0)).a(40).b(1).color(GREEN).life(20).send(level());
            for (LivingEntity e : enemiesNear(position(), 35)) {
                strike(e, attackDamage() * 1.2f, npSource(), 1.5, true);
            }
        }
    }
}
