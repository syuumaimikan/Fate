package com.grailwar.entity.servant.fate_sn_extra;

import com.grailwar.entity.servant.ServantEntity;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Alter/Salter - Sakura Matou corrupted by Angra Mainyu's mud.
 * Infinite mana from the Grail, shadow manipulation, All the World's Evil.
 */
public class SakuraAlterEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int PURPLE_BLACK = 0xFF4A004A, SHADOW = 0xFF1A0A1A, RED = 0xFF8B0000, VOID = 0xFF0A0A0A;

    private int combo;
    private int comboTimer;
    private int shadowMinions = 0;

    private final ServantAction atk1 = act("attack1", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 0.9f, 1.1f);
        if (t == 4) swing(3.5, 80, 1.1f, 0.6, new Vec3(0.8, 0.2, 0.3), new Vec3(0, 0, 1), 140, 1.1f, PURPLE_BLACK, RED);
    });
    private final ServantAction atk2 = act("attack2", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 0.9f, 1.2f);
        if (t == 4) swing(3.5, 80, 1.1f, 0.6, new Vec3(-0.8, -0.2, 0.3), new Vec3(0, 0.1, 1), 130, 1.0f, PURPLE_BLACK, RED);
    });
    private final ServantAction atk3 = act("attack3", 18).rooted().cooldown(8).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1f);
        if (t == 7) {
            Vec3 c = local(0, 0, 2.0);
            VfxMath.slash(position().add(0, 1.1, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 130, 3.5f, PURPLE_BLACK, RED, 9).send(level());
            slam(c, 3.5, 1.6f, 1.2, PURPLE_BLACK, 0.45f);
            sound(GWSounds.SLAM, 0.8f, 1.3f);
        }
    });

    /** Shadow Giants: summons shadow familiars to fight alongside her. */
    private final ServantAction shadowGiants = act("skill1", 25).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.sakura_alter.shadow_giants");
            sound(GWSounds.SUMMON_BURST, 1.3f, 0.8f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(6f).b(2).d(10).colors(PURPLE_BLACK, RED).life(20).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 12 && shadowMinions < 5) {
            for (int i = 0; i < 3; i++) {
                double ang = random.nextDouble() * Math.PI * 2;
                double r = 3 + random.nextDouble() * 3;
                Vec3 spawnPos = position().add(Math.cos(ang) * r, 0, Math.sin(ang) * r);
                com.grailwar.entity.misc.PhantomEntity ph = com.grailwar.entity.misc.PhantomEntity.summon(this,
                        com.grailwar.entity.misc.PhantomEntity.WRAITH, spawnPos, forward(), 0.8, 400, attackDamage() * 0.8f, PURPLE_BLACK);
                ph.setCustomName(net.minecraft.network.chat.Component.translatable("grailwar.shadow_giant"));
                level().addFreshEntity(ph);
                shadowMinions++;
                Vfx.of(VfxKind.PILLAR, spawnPos).a(1f).b(4).colors(PURPLE_BLACK, RED).life(18).send(level());
            }
            sound(GWSounds.SUMMON_BURST, 1.2f, 1.1f);
        }
    });

    /** Imaginary Numbers: shadow tendrils that pierce defenses and drain mana. */
    private final ServantAction imaginaryNumbers = act("skill2", 28).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.sakura_alter.imaginary");
            sound(GWSounds.MAGIC_CAST, 1.5f, 0.7f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(5f).b(4).color(PURPLE_BLACK).life(20).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 14 && tg != null) {
            sound(GWSounds.RUPTURE, 2f, 1f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            for (int i = 0; i < 8; i++) {
                Vec3 p = position().add(0, 1.5, 0).add(d.scale(i * 1.5 + random.nextDouble() * 0.5));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(2)).a(0.15f).b(2).colors(PURPLE_BLACK, VOID).life(8).variant(2).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.5, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 1.5)) {
                if (strike(e, magicPower() * 2.0f, magicSource(null), 0.5, true)) {
                    if (e instanceof com.grailwar.entity.master.MasterEntity) {
                        // Drain mana from Master
                    }
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 1));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 2));
                }
            }
        }
    });

    /** All the World's Evil: the Grail's mud consumes all. */
    private final ServantAction allWorldsEvil = act("skill3", 35).rooted().cooldown(300).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.sakura_alter.all_evil");
            sound(GWSounds.NP_CHARGE, 2f, 0.6f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(8f).color(PURPLE_BLACK).life(100).follow(this).send(level());
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(10f).b(2).d(15).colors(PURPLE_BLACK, RED).life(100).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t >= 10 && t <= 30 && t % 2 == 0) {
            // Shadow waves expanding outward
            double r = 2 + (t - 10) * 0.8;
            for (LivingEntity e : enemiesNear(position(), r + 1)) {
                if (strike(e, magicPower() * 0.8f, magicSource(null), 0.3, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 300, 1));
                    e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 3));
                }
            }
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a((float) r).b(1).color(PURPLE_BLACK).life(12).send(level());
            if (t % 4 == 0) sound(GWSounds.EARTH, 1.2f, 0.8f + (t - 10) * 0.02f);
        }
    });

    /** Angra Mainyu / Shadow Giant: the full release of the Grail's mud. */
    private final ServantAction np = act("np", 130).rooted().cinematic().onTick(this::npTick);

    public SakuraAlterEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.SAKURA_ALTER;
    }

    protected float magicPower() {
        return attackDamage() * 1.5f; // Infinite mana from Grail
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Passive shadow regeneration
        if (tickCount % 20 == 0 && getHealth() < getMaxHealth()) heal(2.0f);
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 14 && ready(shadowGiants) && shadowMinions < 3 && random.nextInt(60) == 0) return shadowGiants;
        if (dist < 12 && ready(imaginaryNumbers) && random.nextInt(80) == 0) return imaginaryNumbers;
        if (dist < 18 && ready(allWorldsEvil) && getHealth() < getMaxHealth() * 0.5f && random.nextInt(100) == 0) return allWorldsEvil;
        if (dist <= 3.5 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 35;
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
            Vfx.npTitle(level(), position(), "grailwar.np.sakura_alter", RED, PURPLE_BLACK, 130);
            speak("grailwar.speech.sakura_alter.np1");
            sound(GWSounds.NP_CHARGE, 3f, 0.5f);
            sound(GWSounds.RUPTURE, 2f, 0.7f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(15f).b(3).d(20).colors(PURPLE_BLACK, RED).life(120).variant(Vfx.TEX_SUMMON).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(12f).color(0x304A004A).life(200).follow(this).send(level());
        }
        if (t == 25) speak("grailwar.speech.sakura_alter.np2");
        if (t == 30) {
            // The Grail's mud erupts
            sound(GWSounds.RUPTURE, 3f, 0.6f);
            sound(GWSounds.HOLY_CHOIR, 1.5f, 0.8f);
            Vfx.of(VfxKind.PILLAR, position()).a(3f).b(50).colors(PURPLE_BLACK, RED).life(60).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(20).b(1).color(PURPLE_BLACK).life(30).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.5, 0), 1.2f, 128, 0xFF4A004A, 40);
            Vfx.shake(level(), position(), 2.0f, 128, 50);
            // Massive shadow explosion
            for (LivingEntity e : enemiesNear(position(), 20)) {
                if (strike(e, magicPower() * 4.0f, npSource(), 2.0, true)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 1.5, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 600, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 400, 1));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 600, 4));
                }
            }
            // Summon 20 shadow giants
            for (int i = 0; i < 20; i++) {
                double ang = random.nextDouble() * Math.PI * 2;
                double r = 8 + random.nextDouble() * 12;
                Vec3 spawnPos = position().add(Math.cos(ang) * r, 0, Math.sin(ang) * r);
                com.grailwar.entity.misc.PhantomEntity ph = com.grailwar.entity.misc.PhantomEntity.summon(this,
                        com.grailwar.entity.misc.PhantomEntity.WRAITH, spawnPos, forward(), 1.0, 600, attackDamage() * 1.2f, PURPLE_BLACK);
                level().addFreshEntity(ph);
                shadowMinions++;
                Vfx.of(VfxKind.PILLAR, spawnPos).a(1.5f).b(5).colors(PURPLE_BLACK, RED).life(24).send(level());
            }
        }
        if (t >= 40 && t <= 120 && t % 5 == 0) {
            // Continued mud waves
            for (LivingEntity e : enemiesNear(position(), 25)) {
                if (strike(e, magicPower() * 1.5f, npSource(), 0.5, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 1));
                }
            }
            Vfx.of(VfxKind.RUPTURE, position().add((random.nextDouble() - 0.5) * 40, 2, (random.nextDouble() - 0.5) * 40))
                    .a(0.15f).b(1f).color(PURPLE_BLACK).life(8).variant(3).send(level());
        }
    }
}