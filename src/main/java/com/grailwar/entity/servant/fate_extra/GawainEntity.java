package com.grailwar.entity.servant.fate_extra;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.core.ServantType;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import com.grailwar.vfx.VfxMath;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Gawain - Saber/Sun Knight.
 * Numeral of the Saint (Excalibur Galatine).
 * Solar power peaks at noon, overwhelming strength.
 */
public class GawainEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int SUN_GOLD = 0xFFFFD700, SUN_ORANGE = 0xFFFF8C00, KNIGHT_SILVER = 0xFFC0C0C0, SOLAR_WHITE = 0xFFFFFFFF;

    private int combo;
    private int comboTimer;
    private int solarLevel = 0; // 0-3, increases over time

    private final ServantAction atk1 = act("attack1", 10).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1f, 1.1f);
        if (t == 3) swing(3.5, 80, 1.1f, 0.55, new Vec3(0.6, 0, 0.3), new Vec3(0, 0, 1), 120, 1.0f, SUN_GOLD, SUN_ORANGE);
    });
    private final ServantAction atk2 = act("attack2", 10).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1f, 1.2f);
        if (t == 3) swing(3.5, 80, 1.1f, 0.55, new Vec3(-0.6, 0, 0.3), new Vec3(0, 0.1, 1), 110, 1.0f, SUN_GOLD, SUN_ORANGE);
    });
    private final ServantAction atk3 = act("attack3", 16).rooted().cooldown(6).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1f);
        if (t == 6) {
            Vec3 c = local(0, 0, 3.2);
            VfxMath.slash(position().add(0, 1.5, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 160, 3.5f, SUN_GOLD, SOLAR_WHITE, 10).send(level());
            slam(c, 3.5, 1.6f, 1.2, SUN_GOLD, 0.5f);
            sound(GWSounds.SLAM, 0.9f, 1.2f);
        }
    });

    /** Numeral of the Saint: Solar power increases over time. */
    private final ServantAction numeralOfSaint = act("skill1", 20).rooted().cooldown(80).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.gawain.numeral");
            sound(GWSounds.BUFF, 1.3f, 1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(6f).b(2).d(10).colors(SUN_GOLD, SUN_ORANGE).life(20).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 10) {
            solarLevel = Math.min(3, solarLevel + 1);
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, solarLevel));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, solarLevel));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, solarLevel > 1 ? 1 : 0));
            heal(getMaxHealth() * 0.1f * solarLevel);
            Vfx.of(VfxKind.BURST, position().add(0, 1.5, 0)).a(0.2f).b(10 + solarLevel * 5).colors(SUN_GOLD, SOLAR_WHITE).life(15).send(level());
            sound(GWSounds.BUFF, 1.2f, 1f + solarLevel * 0.1f);
            if (solarLevel >= 3) speak("grailwar.speech.gawain.noon");
        }
    });

    /** Excalibur Galatine: The Resurrected Sword of Victory. */
    private final ServantAction excaliburGalatine = act("skill2", 28).rooted().cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.gawain.galatine");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.8f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.8, 0)).a(7f).b(4).color(SUN_GOLD).life(25).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 14 && tg != null) {
            sound(GWSounds.LASER, 2f, 1f);
            sound(GWSounds.SLAM, 1.5f, 1.1f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.8, 0)).normalize();
            for (int i = 0; i < 15; i++) {
                Vec3 p = position().add(0, 1.8, 0).add(d.scale(i * 1.5));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(4)).a(0.25f).b(3).colors(SUN_GOLD, SUN_ORANGE).life(8).variant(1).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.8, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 2.5)) {
                float mult = 2.0f + solarLevel * 0.5f;
                if (strike(e, magicPower() * mult, magicSource(null), 1.2, true)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 1.0, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 1 + solarLevel));
                }
            }
            Vfx.of(VfxKind.BURST, tg.position().add(0, tg.getBbHeight() * 0.5, 0)).a(0.3f).b(15).colors(SUN_GOLD, SOLAR_WHITE).life(15).send(level());
            Vfx.shake(level(), position(), 1.2f, 80, 25);
        }
    });

    /** Sun Knight's Pride: Defensive stance, reflects damage. */
    private final ServantAction sunPride = act("skill3", 18).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.gawain.pride");
            sound(GWSounds.SHIELD, 1.5f, 0.9f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(5f).color(0x40FFD700).life(50).follow(this).send(level());
        }
        if (t == 9) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 300, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 300, 2)); // Reflect damage
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 300, 1));
            Vfx.of(VfxKind.BURST, position().add(0, 1.5, 0)).a(0.25f).b(12).colors(SUN_GOLD, KNIGHT_SILVER).life(15).send(level());
            sound(GWSounds.BUFF, 1.3f, 1.1f);
        }
    });

    /** Excalibur Galatine - Full Release: The sword that splits the earth. */
    private final ServantAction np = act("np", 110).rooted().cinematic().onTick(this::npTick);

    public GawainEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.GAWAIN;
    }

    protected float magicPower() {
        return attackDamage() * (1.3f + solarLevel * 0.2f);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Passive solar gain
        if (tickCount % 400 == 0 && solarLevel < 3) {
            solarLevel++;
            if (solarLevel >= 3) speak("grailwar.speech.gawain.noon");
        }
        // Solar particles
        if (tickCount % 25 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.5 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.2, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(SUN_GOLD, SUN_ORANGE).life(20).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 14 && ready(numeralOfSaint) && solarLevel < 3 && random.nextInt(80) == 0) return numeralOfSaint;
        if (dist < 16 && ready(excaliburGalatine) && random.nextInt(100) == 0) return excaliburGalatine;
        if (dist < 10 && ready(sunPride) && (getHealth() < getMaxHealth() * 0.6f || random.nextInt(120) == 0)) return sunPride;
        if (dist <= 3.8 && cooldowns.getInt("melee") <= 0) {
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
        return 100;
    }

    private void npTick(int t, @Nullable LivingEntity tg) {
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.gawain", SUN_GOLD, SUN_ORANGE, 110);
            speak("grailwar.speech.gawain.np1");
            sound(GWSounds.NP_CHARGE, 2.5f, 0.7f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(14f).b(3).d(16).colors(SUN_GOLD, SUN_ORANGE).life(100).variant(Vfx.TEX_SUMMON).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(16f).color(0x30FFD700).life(200).follow(this).send(level());
        }
        if (t == 22) speak("grailwar.speech.gawain.np2");
        if (t == 25) {
            sound(GWSounds.LASER, 2.5f, 0.9f);
            sound(GWSounds.EXPLOSION, 2f, 0.8f);
            Vfx.of(VfxKind.PILLAR, position()).a(3f).b(50).colors(SUN_GOLD, SUN_ORANGE).life(60).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(22).b(1).color(SUN_GOLD).life(35).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.8, 0), 1.5f, 128, SUN_GOLD, 50);
            Vfx.shake(level(), position(), 2.2f, 128, 50);
            // Solar beam
            if (tg != null) {
                Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.8, 0)).normalize();
                for (int i = 0; i < 30; i++) {
                    Vec3 p = position().add(0, 1.8, 0).add(d.scale(i * 2.0));
                    Vfx.of(VfxKind.BEAM, p).dir(d.scale(6)).a(0.3f).b(4).colors(SUN_GOLD, SOLAR_WHITE).life(8).variant(1).send(level());
                }
                for (LivingEntity e : enemiesInCapsule(position().add(0, 1.8, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0).add(d.scale(60)), 3.0)) {
                    float mult = 4.0f + solarLevel * 0.5f;
                    if (strike(e, magicPower() * mult, npSource(), 2.5, true)) {
                        e.setDeltaMovement(e.getDeltaMovement().add(0, 1.5, 0));
                        e.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400, 0));
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 2 + solarLevel));
                        e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 1));
                    }
                }
            }
            // Solar explosion
            for (LivingEntity e : enemiesNear(position(), 22)) {
                if (strike(e, magicPower() * 3.0f, npSource(), 1.5, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0));
                }
            }
            // Solar level resets after NP
            solarLevel = 0;
        }
        if (t >= 35 && t <= 100 && t % 5 == 0) {
            for (LivingEntity e : enemiesNear(position(), 25)) {
                if (strike(e, magicPower() * 1.8f, npSource(), 0.7, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 100, 0));
                }
            }
        }
    }
}