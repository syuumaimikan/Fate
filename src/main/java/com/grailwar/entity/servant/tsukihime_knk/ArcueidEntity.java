package com.grailwar.entity.servant.tsukihime_knk;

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
 * Arcueid Brunestud - Berserker/Moon Princess.
 * Marble Phantasm, Millennium Castle Brunestud, Archetype Earth.
 * True Ancestor, princess of the True Ancestors.
 */
public class ArcueidEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int MOON_WHITE = 0xFFFFFFFF, MOON_BLUE = 0xFF4682B4, BRUNESTUD_GOLD = 0xFFFFD700, CRIMSON_RED = 0xFFDC143C;

    private int combo;
    private int comboTimer;
    private boolean archetypeEarthActive = false;

    private final ServantAction atk1 = act("attack1", 8).rooted().cooldown(1).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.2f, 1.3f);
        if (t == 2) swing(3.5, 80, 1.2f, 0.5, new Vec3(0.6, 0, 0.3), new Vec3(0, 0, 1), 120, 1.1f, MOON_WHITE, MOON_BLUE);
    });
    private final ServantAction atk2 = act("attack2", 8).rooted().cooldown(1).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.2f, 1.4f);
        if (t == 2) swing(3.5, 80, 1.2f, 0.5, new Vec3(-0.6, 0, 0.3), new Vec3(0, 0.1, 1), 110, 1.0f, MOON_WHITE, MOON_BLUE);
    });
    private final ServantAction atk3 = act("attack3", 12).rooted().cooldown(4).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1.1f);
        if (t == 4) {
            Vec3 c = local(0, 0, 4.0);
            VfxMath.slash(position().add(0, 1.4, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 170, 3.5f, MOON_WHITE, BRUNESTUD_GOLD, 12).send(level());
            slam(c, 3.5, 1.8f, 1.3, MOON_WHITE, 0.55f);
            sound(GWSounds.SLAM, 0.8f, 1.2f);
        }
    });

    /** Marble Phantasm: Reality manipulation, creates whatever she imagines. */
    private final ServantAction marblePhantasm = act("skill1", 25).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.arcueid.marble");
            sound(GWSounds.MAGIC_CAST, 1.5f, 1f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(8f).b(4).color(MOON_BLUE).life(25).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 12 && tg != null) {
            sound(GWSounds.RUPTURE, 2f, 1.1f);
            // Create marble phantasm effect - terrain manipulation
            Vec3 targetPos = tg.position().add(0, 0.5, 0);
            Vfx.of(VfxKind.PILLAR, targetPos).a(3f).b(10).colors(MOON_WHITE, MOON_BLUE).life(40).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, targetPos.add(0, 0.2, 0)).a(8).b(1).color(MOON_BLUE).life(20).send(level());
            for (LivingEntity e : enemiesNear(targetPos, 8)) {
                if (strike(e, magicPower() * 2.5f, magicSource(null), 1.2, true)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 1.5, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 100, 1));
                    e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 1));
                }
            }
        }
    });

    /** Millennium Castle Brunestud: Summons her castle, heals and buffs. */
    private final ServantAction millenniumCastle = act("skill2", 28).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.arcueid.castle");
            sound(GWSounds.HOLY_CHOIR, 1.5f, 1f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(10f).color(0x40FFFFFF).life(100).follow(this).send(level());
        }
        if (t == 14) {
            heal(getMaxHealth() * 0.4f);
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 500, 2));
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 500, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 500, 1));
            for (LivingEntity e : alliesNear(position(), 15)) {
                e.heal(e.getMaxHealth() * 0.3f);
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 500, 1));
                e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 500, 1));
                e.removeAllEffects();
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.4, 0)).a(0.35f).b(20).colors(MOON_WHITE, BRUNESTUD_GOLD).life(20).send(level());
            sound(GWSounds.HEAL, 2f, 0.9f);
        }
    });

    /** Archetype Earth: True Ancestor's full power, planetary scale. */
    private final ServantAction archetypeEarthAction = act("skill3", 35).rooted().cooldown(300).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.arcueid.archetype");
            sound(GWSounds.NP_CHARGE, 2f, 0.6f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(15f).b(3).d(20).colors(MOON_WHITE, BRUNESTUD_GOLD).life(30).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 17) {
            this.archetypeEarthActive = true;
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 3));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 2));
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 2));
            heal(getMaxHealth() * 0.5f);
            Vfx.of(VfxKind.PILLAR, position()).a(4f).b(60).colors(MOON_WHITE, MOON_BLUE).life(80).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(25).b(1).color(MOON_BLUE).life(40).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.4, 0), 1.8f, 128, MOON_WHITE, 60);
            Vfx.shake(level(), position(), 2.5f, 128, 60);
            sound(GWSounds.EXPLOSION, 2f, 0.7f);
            speak("grailwar.speech.arcueid.archetype_active");
        }
    });

    /** Archetype Earth - Luminary: Planetary reality marble. */
    private final ServantAction np = act("np", 140).rooted().cinematic().onTick(this::npTick);

    public ArcueidEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.ARCUEID;
    }

    protected float magicPower() {
        return attackDamage() * (archetypeEarthActive ? 2.5f : 1.6f);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Moon particles
        if (tickCount % 30 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.4 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.2, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(MOON_WHITE, MOON_BLUE).life(20).send(level());
        }
        // True Ancestor regen
        if (tickCount % 60 == 0 && getHealth() < getMaxHealth()) heal(3.0f);
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 12 && ready(marblePhantasm) && random.nextInt(80) == 0) return marblePhantasm;
        if (dist < 14 && ready(millenniumCastle) && (getHealth() < getMaxHealth() * 0.6f || random.nextInt(150) == 0)) return millenniumCastle;
        if (!archetypeEarthActive && dist < 16 && ready(archetypeEarthAction) && (getHealth() < getMaxHealth() * 0.4f || random.nextInt(200) == 0)) return archetypeEarthAction;
        if (dist <= 4.2 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 25;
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
            Vfx.npTitle(level(), position(), "grailwar.np.arcueid", MOON_WHITE, MOON_BLUE, 140);
            speak("grailwar.speech.arcueid.np1");
            sound(GWSounds.NP_CHARGE, 3f, 0.5f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(20f).b(4).d(25).colors(MOON_WHITE, MOON_BLUE).life(130).variant(Vfx.TEX_SUMMON).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(25f).color(0x30FFFFFF).life(200).follow(this).send(level());
        }
        if (t == 30) speak("grailwar.speech.arcueid.np2");
        if (t == 35) {
            sound(GWSounds.RUPTURE, 3f, 0.6f);
            sound(GWSounds.HOLY_CHOIR, 2.5f, 0.9f);
            Vfx.of(VfxKind.PILLAR, position()).a(5f).b(80).colors(MOON_WHITE, MOON_BLUE).life(100).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(30).b(1).color(MOON_BLUE).life(50).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.4, 0), 2.0f, 256, MOON_WHITE, 80);
            Vfx.shake(level(), position(), 3.0f, 256, 80);
            // Planetary reality marble
            for (LivingEntity e : enemiesNear(position(), 30)) {
                if (strike(e, magicPower() * 4.0f, npSource(), 2.5, true)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 2.0, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 200, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 400, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 3));
                }
            }
            // Reality manipulation pillars
            for (int i = 0; i < 12; i++) {
                double ang = i * Math.PI * 2 / 12;
                double r = 10 + random.nextDouble() * 20;
                Vec3 p = position().add(Math.cos(ang) * r, 1, Math.sin(ang) * r);
                Vfx.of(VfxKind.PILLAR, p).a(3f).b(15).colors(MOON_WHITE, MOON_BLUE).life(60).send(level());
            }
        }
        if (t >= 50 && t <= 130 && t % 6 == 0) {
            for (LivingEntity e : enemiesNear(position(), 35)) {
                if (strike(e, magicPower() * 2.5f, npSource(), 1.2, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 100, 1));
                }
            }
        }
    }
}