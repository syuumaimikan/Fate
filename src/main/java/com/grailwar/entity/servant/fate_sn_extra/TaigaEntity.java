package com.grailwar.entity.servant.fate_sn_extra;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.core.ServantType;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import com.grailwar.vfx.VfxMath;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Taiga Fujimura - The Tiger of Fuyuki.
 * Not a true Servant, but summoned as a joke/extra class.
 * Uses bamboo sword (shinai) and tiger-themed attacks.
 */
public class TaigaEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int TIGER_ORANGE = 0xFFFF8C00, TIGER_BLACK = 0xFF1A1A1A, TIGER_WHITE = 0xFFFFFFFF, BAMBOO = 0xFF8FBC8F;

    private int combo;
    private int comboTimer;

    private final ServantAction atk1 = act("attack1", 10).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.1f, 1.2f);
        if (t == 3) swing(3.0, 70, 1.0f, 0.5, new Vec3(0.5, 0, 0.3), new Vec3(0, 0, 1), 120, 1.0f, TIGER_ORANGE, TIGER_BLACK);
    });
    private final ServantAction atk2 = act("attack2", 10).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.1f, 1.3f);
        if (t == 3) swing(3.0, 70, 1.0f, 0.5, new Vec3(-0.5, 0, 0.3), new Vec3(0, 0.1, 1), 110, 1.0f, TIGER_ORANGE, TIGER_BLACK);
    });
    private final ServantAction atk3 = act("attack3", 14).rooted().cooldown(6).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1.1f);
        if (t == 5) {
            Vec3 c = local(0, 0, 2.5);
            VfxMath.slash(position().add(0, 1.2, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 150, 3.0f, TIGER_ORANGE, TIGER_WHITE, 8).send(level());
            slam(c, 3.0, 1.4f, 1.0, TIGER_ORANGE, 0.4f);
            sound(GWSounds.SLAM, 0.9f, 1.2f);
        }
    });

    /** Tiger Dojo: Taiga's "teaching" - buffs allies and confuses enemies. */
    private final ServantAction tigerDojo = act("skill1", 20).rooted().cooldown(100).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.taiga.tiger_dojo");
            sound(GWSounds.MAGIC_CAST, 1.2f, 1.3f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(5f).b(2).d(8).colors(TIGER_ORANGE, TIGER_BLACK).life(20).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 10) {
            // Buff self and allies
            for (LivingEntity e : alliesNear(position(), 10)) {
                e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, 600, 1));
                e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, 600, 1));
                e.heal(10.0f);
            }
            // Confuse enemies
            for (LivingEntity e : enemiesNear(position(), 10)) {
                e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.CONFUSION, 200, 0));
                e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 200, 1));
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.0, 0)).a(0.15f).b(12).colors(TIGER_ORANGE, TIGER_WHITE).life(12).send(level());
            sound(GWSounds.BUFF, 1.3f, 1.1f);
        }
    });

    /** Bamboo Sword Mastery: rapid strikes with the shinai. */
    private final ServantAction bambooMastery = act("skill2", 25).rooted().cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.taiga.bamboo");
            sound(GWSounds.SWING, 1.5f, 1.5f);
        }
        if (t >= 5 && t <= 20 && t % 3 == 0 && tg != null) {
            sound(GWSounds.SWING, 1.2f, 1.4f + (t - 5) * 0.02f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.2, 0)).normalize();
            for (int i = 0; i < 3; i++) {
                Vec3 p = position().add(0, 1.2, 0).add(d.scale(i * 1.2));
                Vfx.of(VfxKind.SLASH, p).dir(d).a(0.1f).b(1).colors(TIGER_ORANGE, BAMBOO).life(6).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.2, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 1.2)) {
                strike(e, attackDamage() * 0.6f, physicalSource(), 0.2, false);
            }
        }
    });

    /** Tiger's Roar: intimidating presence that stuns nearby enemies. */
    private final ServantAction tigersRoar = act("skill3", 18).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.taiga.roar");
            sound(GWSounds.ROAR, 2f, 0.8f);
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 1.0, 0)).a(8f).b(1).color(TIGER_ORANGE).life(15).send(level());
        }
        if (t == 9) {
            for (LivingEntity e : enemiesNear(position(), 12)) {
                e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DIG_SLOWDOWN, 100, 0));
                e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, 200, 1));
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.0, 0)).a(0.2f).b(20).colors(TIGER_ORANGE, TIGER_BLACK).life(15).send(level());
            sound(GWSounds.EXPLOSION, 1.5f, 0.9f);
        }
    });

    /** Tiger Dojo Special Lesson: Ultimate teaching technique. */
    private final ServantAction np = act("np", 90).rooted().cinematic().onTick(this::npTick);

    public TaigaEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.TAIGA;
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 12 && ready(tigerDojo) && random.nextInt(100) == 0) return tigerDojo;
        if (dist < 10 && ready(bambooMastery) && random.nextInt(80) == 0) return bambooMastery;
        if (dist < 14 && ready(tigersRoar) && random.nextInt(120) == 0) return tigersRoar;
        if (dist <= 3.5 && cooldowns.getInt("melee") <= 0) {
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
        return 80; // Lower cost for joke servant
    }

    private void npTick(int t, @Nullable LivingEntity tg) {
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.taiga", TIGER_ORANGE, TIGER_BLACK, 90);
            speak("grailwar.speech.taiga.np1");
            sound(GWSounds.NP_CHARGE, 2f, 1.2f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(8f).b(2).d(12).colors(TIGER_ORANGE, TIGER_BLACK).life(80).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 15) speak("grailwar.speech.taiga.np2");
        if (t == 20) {
            sound(GWSounds.ROAR, 3f, 0.7f);
            sound(GWSounds.SWING_HEAVY, 2f, 1.5f);
            Vfx.of(VfxKind.PILLAR, position()).a(2f).b(30).colors(TIGER_ORANGE, TIGER_WHITE).life(40).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(15).b(1).color(TIGER_ORANGE).life(25).send(level());
            Vfx.flash(level(), position().add(0, 1.2, 0), 1.0f, 128, TIGER_ORANGE, 30);
            Vfx.shake(level(), position(), 1.5f, 128, 40);
            // Summon tiger illusions
            for (int i = 0; i < 5; i++) {
                double ang = random.nextDouble() * Math.PI * 2;
                double r = 5 + random.nextDouble() * 5;
                Vec3 spawnPos = position().add(Math.cos(ang) * r, 0, Math.sin(ang) * r);
                com.grailwar.entity.misc.PhantomEntity ph = com.grailwar.entity.misc.PhantomEntity.summon(this,
                        com.grailwar.entity.misc.PhantomEntity.LION, spawnPos, forward(), 1.2, 400, attackDamage() * 1.5f, TIGER_ORANGE);
                level().addFreshEntity(ph);
                Vfx.of(VfxKind.PILLAR, spawnPos).a(1.5f).b(5).colors(TIGER_ORANGE, TIGER_BLACK).life(20).send(level());
            }
        }
        if (t >= 30 && t <= 80 && t % 4 == 0 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.2, 0)).normalize();
            for (int i = 0; i < 5; i++) {
                Vec3 p = position().add(0, 1.2, 0).add(d.scale(i * 1.5));
                Vfx.of(VfxKind.SLASH, p).dir(d).a(0.12f).b(2).colors(TIGER_ORANGE, BAMBOO).life(8).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.2, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 1.5)) {
                strike(e, attackDamage() * 2.0f, physicalSource(), 0.5, true);
            }
        }
    }
}