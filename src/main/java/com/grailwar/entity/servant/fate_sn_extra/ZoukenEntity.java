package com.grailwar.entity.servant.fate_sn_extra;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.core.ServantType;
import com.grailwar.registry.GWSounds;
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
 * Zouken Matou - The Worm Master of the Matou family.
 * Caster-class with worm manipulation, body transfer, and ancient magecraft.
 */
public class ZoukenEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int WORM_GREEN = 0xFF2A4A2A, WORM_DARK = 0xFF0A1A0A, WORM_PURPLE = 0xFF4A004A, BLOOD_RED = 0xFF8B0000;

    private int wormSwarm = 0;

    private final ServantAction atk1 = act("attack1", 14).rooted().cooldown(3).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1f, 0.9f);
        if (t == 5) {
            Vec3 c = local(0, 0, 2.0);
            for (int i = 0; i < 5; i++) {
                Vec3 p = position().add(0, 1.0 + i * 0.3, 0).add(forward().scale(1.0 + i * 0.5));
                Vfx.of(VfxKind.BEAM, p).dir(forward().scale(2)).a(0.1f).b(2).colors(WORM_GREEN, WORM_PURPLE).life(8).variant(2).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.0, 0), position().add(0, 1.0, 0).add(forward().scale(3.5)), 1.0)) {
                if (strike(e, magicPower() * 0.7f, magicSource(null), 0.3, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 1));
                }
            }
            sound(GWSounds.RUPTURE, 1.2f, 1.1f);
        }
    });
    private final ServantAction atk2 = act("attack2", 16).rooted().cooldown(3).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SUMMON, 1.1f, 0.8f);
        if (t == 6) {
            // Worms burst from ground
            for (int i = 0; i < 8; i++) {
                double ang = random.nextDouble() * Math.PI * 2;
                double r = 2 + random.nextDouble() * 3;
                Vec3 p = position().add(Math.cos(ang) * r, 0.1, Math.sin(ang) * r);
                Vfx.of(VfxKind.PILLAR, p).a(0.5f).b(3).colors(WORM_GREEN, WORM_DARK).life(15).send(level());
            }
            for (LivingEntity e : enemiesNear(position(), 4)) {
                if (strike(e, magicPower() * 0.8f, magicSource(null), 0.4, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 150, 1));
                }
            }
        }
    });
    private final ServantAction atk3 = act("attack3", 20).rooted().cooldown(10).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.2f, 0.7f);
        if (t == 10 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.2, 0)).normalize();
            for (int i = 0; i < 12; i++) {
                Vec3 p = position().add(0, 1.2, 0).add(d.scale(i * 1.0 + random.nextDouble() * 0.5));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(2)).a(0.12f).b(2).colors(WORM_PURPLE, BLOOD_RED).life(8).variant(3).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.2, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 1.2)) {
                if (strike(e, magicPower() * 1.5f, magicSource(null), 0.5, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.POISON, 300, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 1));
                }
            }
            sound(GWSounds.RUPTURE, 1.5f, 1f);
        }
    });

    /** Worm Familiars: summons crest worms to swarm enemies. */
    private final ServantAction wormFamiliars = act("skill1", 25).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.zouken.worms");
            sound(GWSounds.SUMMON_BURST, 1.3f, 0.7f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(6f).b(2).d(10).colors(WORM_GREEN, WORM_DARK).life(20).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 12 && wormSwarm < 8) {
            for (int i = 0; i < 4; i++) {
                double ang = random.nextDouble() * Math.PI * 2;
                double r = 2 + random.nextDouble() * 4;
                Vec3 spawnPos = position().add(Math.cos(ang) * r, 0, Math.sin(ang) * r);
                com.grailwar.entity.misc.PhantomEntity ph = com.grailwar.entity.misc.PhantomEntity.summon(this,
                        com.grailwar.entity.misc.PhantomEntity.WRAITH, spawnPos, forward(), 0.6, 300, attackDamage() * 0.6f, WORM_GREEN);
                ph.setCustomName(net.minecraft.network.chat.Component.translatable("grailwar.crest_worm"));
                level().addFreshEntity(ph);
                wormSwarm++;
                Vfx.of(VfxKind.PILLAR, spawnPos).a(0.8f).b(3).colors(WORM_GREEN, WORM_DARK).life(15).send(level());
            }
            sound(GWSounds.SUMMON, 1.2f, 1f);
        }
    });

    /** Body Transfer: Zouken transfers his consciousness, gaining invulnerability and healing. */
    private final ServantAction bodyTransfer = act("skill2", 30).rooted().cooldown(240).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.zouken.transfer");
            sound(GWSounds.TELEPORT, 1.5f, 0.6f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(5f).color(0x402A4A2A).life(60).follow(this).send(level());
        }
        if (t == 15) {
            // Become invulnerable and heal
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 4));
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 2));
            addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 100, 0));
            heal(getMaxHealth() * 0.3f);
            sound(GWSounds.HEAL, 1.5f, 0.8f);
            Vfx.of(VfxKind.BURST, position().add(0, 1.0, 0)).a(0.2f).b(15).colors(WORM_PURPLE, WORM_GREEN).life(20).send(level());
            // Teleport behind target
            if (tg != null) {
                Vec3 behind = tg.position().subtract(tg.getLookAngle().scale(3)).add(0, 0.5, 0);
                teleportTo(behind.x, behind.y, behind.z);
                Vfx.of(VfxKind.PILLAR, position()).a(1f).b(5).colors(WORM_DARK, WORM_PURPLE).life(15).send(level());
            }
        }
    });

    /** Matou Magecraft: Ancient curse techniques that drain life. */
    private final ServantAction matouMagecraft = act("skill3", 28).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.zouken.magecraft");
            sound(GWSounds.MAGIC_CAST, 1.8f, 0.5f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.2, 0)).a(6f).b(4).color(WORM_PURPLE).life(25).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 14 && tg != null) {
            sound(GWSounds.RUPTURE, 2f, 0.8f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.2, 0)).normalize();
            for (int i = 0; i < 10; i++) {
                Vec3 p = position().add(0, 1.2, 0).add(d.scale(i * 1.2 + random.nextDouble() * 0.5));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(2)).a(0.15f).b(3).colors(WORM_PURPLE, BLOOD_RED).life(10).variant(3).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.2, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 1.5)) {
                if (strike(e, magicPower() * 2.5f, magicSource(null), 0.6, true)) {
                    heal(attackDamage() * 0.5f); // Life drain
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 400, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 300, 3));
                }
            }
        }
    });

    /** Crest Worm Colony: The true form of Zouken - thousands of worms consume everything. */
    private final ServantAction np = act("np", 110).rooted().cinematic().onTick(this::npTick);

    public ZoukenEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.ZOUKEN;
    }

    protected float magicPower() {
        return attackDamage() * 1.3f;
    }

    @Override
    protected void serverTick() {
        // Passive: worms heal Zouken
        if (tickCount % 40 == 0 && getHealth() < getMaxHealth()) heal(3.0f);
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 12 && ready(wormFamiliars) && wormSwarm < 5 && random.nextInt(80) == 0) return wormFamiliars;
        if (dist < 10 && ready(matouMagecraft) && random.nextInt(100) == 0) return matouMagecraft;
        if (getHealth() < getMaxHealth() * 0.4f && ready(bodyTransfer) && random.nextInt(150) == 0) return bodyTransfer;
        if (dist <= 4.0 && cooldowns.getInt("melee") <= 0) {
            int c = random.nextInt(3);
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
            Vfx.npTitle(level(), position(), "grailwar.np.zouken", WORM_PURPLE, WORM_GREEN, 110);
            speak("grailwar.speech.zouken.np1");
            sound(GWSounds.NP_CHARGE, 2.5f, 0.5f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(12f).b(3).d(15).colors(WORM_GREEN, WORM_PURPLE).life(100).variant(Vfx.TEX_SUMMON).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(10f).color(0x402A4A2A).life(200).follow(this).send(level());
        }
        if (t == 20) speak("grailwar.speech.zouken.np2");
        if (t == 25) {
            sound(GWSounds.RUPTURE, 3f, 0.5f);
            sound(GWSounds.SUMMON_BURST, 2f, 0.6f);
            Vfx.of(VfxKind.PILLAR, position()).a(4f).b(60).colors(WORM_GREEN, WORM_DARK).life(80).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(25).b(1).color(WORM_PURPLE).life(40).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.2, 0), 1.5f, 128, WORM_PURPLE, 50);
            Vfx.shake(level(), position(), 2.5f, 128, 60);
            // Massive worm explosion
            for (LivingEntity e : enemiesNear(position(), 25)) {
                if (strike(e, magicPower() * 3.5f, npSource(), 1.5, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 600, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.POISON, 600, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 600, 4));
                }
            }
            // Summon 30 crest worms
            for (int i = 0; i < 30; i++) {
                double ang = random.nextDouble() * Math.PI * 2;
                double r = 5 + random.nextDouble() * 20;
                Vec3 spawnPos = position().add(Math.cos(ang) * r, 0, Math.sin(ang) * r);
                com.grailwar.entity.misc.PhantomEntity ph = com.grailwar.entity.misc.PhantomEntity.summon(this,
                        com.grailwar.entity.misc.PhantomEntity.WRAITH, spawnPos, forward(), 0.7, 500, attackDamage() * 0.8f, WORM_GREEN);
                level().addFreshEntity(ph);
                wormSwarm++;
                Vfx.of(VfxKind.PILLAR, spawnPos).a(1f).b(4).colors(WORM_GREEN, WORM_DARK).life(20).send(level());
            }
        }
        if (t >= 35 && t <= 100 && t % 4 == 0) {
            for (LivingEntity e : enemiesNear(position(), 30)) {
                if (strike(e, magicPower() * 1.2f, npSource(), 0.4, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 1));
                    e.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 1));
                }
            }
            Vfx.of(VfxKind.RUPTURE, position().add((random.nextDouble() - 0.5) * 50, 1, (random.nextDouble() - 0.5) * 50))
                    .a(0.15f).b(1f).color(WORM_GREEN).life(10).variant(3).send(level());
        }
    }
}