package com.grailwar.entity.servant.tsukihime_knk;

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
    private Vec3 npImpact = Vec3.ZERO;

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

    /** FGO's Marble Phantasm: moonlight, falling petals and the lunar flower field. */
    private final ServantAction np = act("np", 180).rooted().cinematic().clash(70, 50, 0xFF4682B4).onTick(this::npTick);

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
            // Phase 0: Charge - Moonlight gathers, the princess of True Ancestors awakens
            Vfx.npTitle(level(), position(), "grailwar.np.arcueid", MOON_WHITE, MOON_BLUE, 180);
            speak("grailwar.speech.arcueid.np1");
            sound(GWSounds.NP_CHARGE, 3f, 0.45f);
            sound(GWSounds.HOLY_CHOIR, 1.5f, 0.7f);

            // Cinematic charge: time dilation, chromatic aberration
            Vfx.timeDilation(level(), position(), 1f, 80, 0.5f, 0.8f, 0.5f);
            Vfx.chromaticAberration(level(), position(), 0.6f, 70, 0.3f, 0.2f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(6f).color(0x184682B4).life(50).follow(this).send(level());

            // Moon field expands
            Vfx.of(VfxKind.ARCUEID_MOON_FIELD, position()).dir(forward()).a(18f).life(300).range(128).send(level());
            Vfx.of(VfxKind.MAGIC_CIRCLE_3D, position().add(0, 0.05, 0)).dir(new Vec3(0, 1, 0)).a(8f).b(6).c(1.5f).colors(MOON_WHITE, MOON_BLUE).life(160).variant(Vfx.TEX_SUMMON).follow(this).range(128).send(level());

            // Moonlight particles gathering
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(12f).b(5).color(MOON_BLUE).life(50).variant(Vfx.P_GLOW).follow(this).send(level());
            Vfx.burst(level(), position().add(0, 2, 0), Vfx.P_FEATHER, 50, 0.4f, 0.3f, MOON_WHITE, 40);
            Vfx.burst(level(), position().add(0, 2, 0), Vfx.P_PETAL, 40, 0.3f, 0.25f, MOON_BLUE, 35);
        }
        if (t >= 4 && t < 70 && t % 2 == 0) {
            // Moonlight gathering intensifies
            Vfx.of(VfxKind.GATHER, position().add((random.nextDouble() - 0.5) * 12, 0.5 + random.nextDouble() * 3, (random.nextDouble() - 0.5) * 12))
                    .a(8f + t * 0.06f).b(4).color(t % 4 == 0 ? MOON_WHITE : MOON_BLUE).life(12).variant(Vfx.P_GLOW).send(level());
            if (t % 6 == 0) {
                Vec3 p = position().add((random.nextDouble() - 0.5) * 20, 0.1, (random.nextDouble() - 0.5) * 20);
                FxUtil.particleVel(level(), GWParticles.SPARK.get().opt(MOON_WHITE, 0.2f, 60, -0.04f, 0.98f, FxOptions.GLOWY | FxOptions.FADE_IN), p, new Vec3(0, 0.15, 0));
            }
        }
        if (t == 15) {
            sound(GWSounds.HOLY_CHOIR, 2.5f, 0.8f);
            Vfx.of(VfxKind.FLARE, position().add(0, 3, 0)).a(1.5f).color(MOON_WHITE).life(60).follow(this).send(level());
        }
        if (t == 30) {
            speak("grailwar.speech.arcueid.np2");
            Vfx.shake(level(), position(), 0.4f, 40, 30);
            Vfx.screenDistort(level(), position(), 0.8f, 20, 0.5f, 0.4f, 0.4f, 0);
        }
        if (t == 45) {
            Vfx.timeDilation(level(), position(), 0.6f, 15, 0.7f, 0.9f, 0.5f);
            Vfx.flash(level(), position().add(0, 2, 0), 1f, 80, 0xFFFFFFFF, 15);
        }
        if (t == 70) {
            // Phase 1: Name card - Marble Phantasm
            Vfx.npCinematic(level(), position(), 1, 25, true, true, ServantType.ARCUEID.ordinal(), this);
        }
        if (t == 75) {
            // Phase 2: Reality Marble - The Millennium Castle Brunestud manifests
            sound(GWSounds.RUPTURE, 2.5f, 0.55f);
            sound(GWSounds.HOLY_CHOIR, 2.8f, 0.85f);
            sound(GWSounds.NP_RELEASE, 2.5f, 0.9f);

            npImpact = tg != null && tg.isAlive() ? tg.position().add(0, 0.5, 0) : local(0, 0, 8);
            actionOrigin = position();
            actionAim = npImpact;

            // The moon shines down - pillar of moonlight
            Vfx.of(VfxKind.PILLAR, npImpact).a(6f).b(120).colors(MOON_WHITE, MOON_BLUE).life(100).range(256).send(level());
            Vfx.of(VfxKind.BEAM, position().add(0, 100, 0)).dir(new Vec3(0, -100, 0)).a(3f).b(8).c(5f).colors(MOON_WHITE, MOON_BLUE).life(80).variant(0).range(256).send(level());
            Vfx.of(VfxKind.VOLUMETRIC_LIGHT, npImpact.add(0, -20, 0)).dir(new Vec3(0, 1, 0)).a(4f).b(80).color(MOON_WHITE).life(80).send(level());

            // Moon field expands to cover battlefield
            Vfx.of(VfxKind.ARCUEID_MOON_FIELD, position()).dir(forward()).a(40f).life(160).range(192).send(level());
            Vfx.of(VfxKind.REALITY_MARBLE, position()).dir(forward()).a(30f).b(4).colors(0xFF87CEEB, 0xFFB0E0E6).life(140).follow(this).range(192).send(level());

            // Shockwave of moonlight
            Vfx.of(VfxKind.SHOCKWAVE, npImpact.add(0, 0.15, 0)).a(18).b(1).color(0xFF60DBFF).life(30).send(level());
            Vfx.shake(level(), npImpact, 1.5f, 64, 30);
            Vfx.flash(level(), npImpact, 1.8f, 128, 0xFFFFFFFF, 25);
            Vfx.fovPunch(level(), npImpact, 0.15f, 20);

            // Petals and moonlight burst
            Vfx.of(VfxKind.BURST, npImpact.add(0, 0.8, 0)).a(0.6f).b(50).colors(0xFFB9F8FF, 0xFF278BFF).life(35).send(level());
            for (int i = 0; i < 16; i++) {
                double angle = i * Math.PI * 2 / 16;
                Vec3 ray = new Vec3(Math.cos(angle) * 8, 4 + (i % 4) * 1.5, Math.sin(angle) * 8);
                Vfx.of(VfxKind.BEAM, npImpact.add(0, 0.5, 0)).dir(ray).a(0.3f).b(3)
                        .colors(0xFF24AAFF, 0xFFC0FAFF).life(18).variant(2).send(level());
            }
        }
        if (t >= 75 && t <= 150) {
            // Ongoing moonlight rain
            if (t % 3 == 0) {
                Vec3 p = npImpact.add((random.nextDouble() - 0.5) * 16, 0.5, (random.nextDouble() - 0.5) * 16);
                Vfx.of(VfxKind.PILLAR, p).a(1.5f).b(20).colors(MOON_WHITE, MOON_BLUE).life(25).send(level());
            }
            if (t % 8 == 0) {
                for (LivingEntity e : enemiesNear(npImpact, 16)) {
                    if (strike(e, magicPower() * 3.0f, npSource(), 0.4, true)) {
                        e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 80, 1));
                        e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0));
                    }
                }
            }
            if (t % 12 == 0) {
                Vfx.of(VfxKind.SCREEN_DISTORT, npImpact).a(0.4f).c(0.25f).d(0.5f).life(10).variant(1).send(level());
            }
        }
        if (t == 120) {
            // Phase 3: Full moon descends
            Vfx.npCinematic(level(), position(), 3, 15, true, false, ServantType.ARCUEID.ordinal(), this);
            sound(GWSounds.HOLY_CHOIR, 3f, 0.9f);
            Vfx.timeDilation(level(), npImpact, 0.5f, 10, 0.8f, 1.0f, 0.5f);
            Vfx.flash(level(), npImpact, 2.5f, 192, 0xFFFFFFFF, 30);
            Vfx.shake(level(), npImpact, 2.0f, 100, 40);

            // Massive moonlight pillar
            Vfx.of(VfxKind.SKY_PILLAR, npImpact).a(8f).b(180).colors(MOON_WHITE, MOON_BLUE).life(50).range(256).send(level());
            Vfx.of(VfxKind.MOLTEN_FIELD, npImpact).a(25).colors(0xFFB9F8FF, 0xFFFFFFFF).life(80).range(160).send(level());
            Vfx.impactFrame(level(), npImpact.add(0, 1, 0), Vfx.INK_CYAN, 8);
        }
        if (t >= 130 && t <= 150) {
            // Final damage wave
            for (LivingEntity e : enemiesNear(npImpact, 20)) {
                if (strike(e, magicPower() * 4.0f, npSource(), 0.8, true)) {
                    e.igniteForSeconds(4);
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 1));
                }
            }
        }
        if (t == 155) {
            // Phase 4: Moonlight fades - falling petals
            Vfx.npCinematic(level(), position(), 4, 40, false, false, ServantType.ARCUEID.ordinal(), this);
            for (int i = 0; i < 24; i++) {
                double angle = i * Math.PI * 2 / 24;
                double r = 6 + i * 2;
                Vec3 p = npImpact.add(Math.cos(angle) * r, 0.1, Math.sin(angle) * r);
                FxUtil.particle(level(), GWParticles.FEATHER.get().opt(MOON_WHITE, 0.4f, 40, 0.02f, 0.96f, FxOptions.SPIN | FxOptions.FADE_IN | FxOptions.NO_COLLIDE | FxOptions.GLOWY),
                        p.x, p.y, p.z, 2, 0, 0.08, 0, 0.01);
                FxUtil.particle(level(), GWParticles.PETAL.get().opt(MOON_BLUE, 0.3f, 50, 0.01f, 0.98f, FxOptions.SPIN | FxOptions.FADE_IN | FxOptions.NO_COLLIDE | FxOptions.GLOWY),
                        p.x, p.y + 1, p.z, 3, 0, 0.1, 0, 0.02);
            }
            // Gentle moonlight particles
            for (int i = 0; i < 3; i++) {
                Vec3 p = npImpact.add((random.nextDouble() - 0.5) * 30, 0.2, (random.nextDouble() - 0.5) * 30);
                FxUtil.particle(level(), GWParticles.SMOKE.get().opt(0xFF404080, 2.0f, 80, -0.01f, 0.95f, FxOptions.SHRINK | FxOptions.NO_COLLIDE),
                        p.x, p.y, p.z, 8, 2, 1, 2, 0.03);
            }
        }
    }
}
