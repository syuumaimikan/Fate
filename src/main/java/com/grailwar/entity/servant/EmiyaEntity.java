package com.grailwar.entity.servant;

import com.grailwar.core.ServantType;
import com.grailwar.entity.proj.GateWeaponEntity;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.SpellVisuals;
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
 * Emiya (Archer) - The Counter Guardian.
 * Unlimited Blade Works, Projection, Broken Phantasm.
 * Future Shirou, infinite sword creation.
 */
public class EmiyaEntity extends ServantEntity {
    /** A projected blade for every blade thrown at him. */
    @Override
    public int interceptStyle() {
        return 1;
    }

    public static final int PROJECTION_RED = 0xFFB01E1E, PROJECTION_GOLD = 0xFFE0B030, UBW_BLUE = 0xFF2E4D9E, STEEL_GRAY = 0xFF8A8A8A;

    private int combo;
    private int comboTimer;
    private int swordsProjected = 0;

    private final ServantAction atk1 = act("attack1", 10).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.1f, 1.2f);
        if (t == 3) swing(3.0, 70, 1.0f, 0.5, new Vec3(0.5, 0, 0.3), new Vec3(0, 0, 1), 120, 1.0f, PROJECTION_RED, PROJECTION_GOLD);
    });
    private final ServantAction atk2 = act("attack2", 10).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.1f, 1.3f);
        if (t == 3) swing(3.0, 70, 1.0f, 0.5, new Vec3(-0.5, 0, 0.3), new Vec3(0, 0.1, 1), 110, 1.0f, PROJECTION_RED, PROJECTION_GOLD);
    });
    private final ServantAction atk3 = act("attack3", 14).rooted().cooldown(6).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1.1f);
        if (t == 5) {
            Vec3 c = local(0, 0, 3.0);
            VfxMath.slash(position().add(0, 1.3, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 150, 3.0f, PROJECTION_RED, UBW_BLUE, 10).send(level());
            slam(c, 3.0, 1.5f, 1.1, PROJECTION_RED, 0.5f);
            sound(GWSounds.SLAM, 0.9f, 1.2f);
        }
    });

    /** Projection: Creates swords from nothing. */
    private final ServantAction projection = act("skill1", 20).rooted().cooldown(80).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.emiya.projection");
            sound(GWSounds.MAGIC_CAST, 1.3f, 1.1f);
            projectionWires(3.3f, 17);
        }
        if (t == 10) {
            for (int i = -1; i <= 1; i++) projectedBlade(local(i * 0.76, 1.42 + 0.21 * Math.abs(i), 0.55), tg, 0, 6 + Math.abs(i), 0.72f);
            swordsProjected = Math.min(20, swordsProjected + 6);
        }
    });

    /** Caladbolg II is projected as an arrow and detonates on impact. */
    private final ServantAction brokenPhantasm = act("skill2", 32).rooted().cooldown(120).onTick((t, target) -> {
        if (t == 0) {
            speak("grailwar.speech.emiya.broken_phantasm");
            sound(GWSounds.NP_CHARGE, 1.35f, 1.02f);
            projectionWires(3.0f, 15);
        }
        if (t == 4) {
            Vfx.of(VfxKind.CALADBOLG_DRAW, local(-0.28, 1.49, 0.67)).dir(aimDir()).life(15).send(level());
        }
        if (t == 17) {
            Vec3 ready = local(-0.28, 1.49, 0.81);
            Vec3 focus = target == null ? aim() : target.getBoundingBox().getCenter();
            var bolt = new GateWeaponEntity(level(), this, GateWeaponEntity.CALADBOLG, magicPower() * 2.9f, null, 1);
            bolt.setProjected();
            bolt.setPos(ready);
            bolt.setAimPoint(focus);
            bolt.aimAt(focus);
            level().addFreshEntity(bolt);
            Vfx.flare(level(), ready, 0.83f, 0xFFA8F7E2, 7);
            // the silent cyan flash as the spiral arrow leaves the string
            Vfx.lensStreak(level(), ready, 9, 0xFF6FF0FF, 0xFFFFFFFF, 8);
            Vfx.speedlines(level(), ready, 0.8f, 0xFFD8FFFF, 10);
            sound(GWSounds.SHOOT, 1.65f, 0.78f);
        }
    });

    private final ServantAction mindsEye = act("skill3", 18).rooted().cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.emiya.minds_eye");
            sound(GWSounds.MAGIC_CAST, 1.3f, 1.1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(6f).b(2).d(10).colors(UBW_BLUE, PROJECTION_RED).life(18).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 9) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 2));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 1));
            addEffect(new MobEffectInstance(MobEffects.GLOWING, 400, 0));
            Vfx.of(VfxKind.BURST, position().add(0, 1.3, 0)).a(0.25f).b(12).colors(UBW_BLUE, PROJECTION_RED).life(12).send(level());
            sound(GWSounds.BUFF, 1.4f, 1.2f);
        }
    });

    /** Unlimited Blade Works (Manifested): Projects a localized reality marble, raining blades. */
    private final ServantAction ubwManifested = act("skill4", 35).rooted().cooldown(200).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.emiya.ubw_manifested");
            sound(GWSounds.NP_CHARGE, 1.5f, 0.8f);
            Vfx.of(VfxKind.GATHER, local(0.24, 1.4, 0.62)).a(5f).b(3).colors(UBW_BLUE, PROJECTION_RED).life(20).follow(this).send(level());
        }
        if (t == 10) {
            Vfx.of(VfxKind.BLUEPRINT_GRID, position()).dir(forward()).a(20).colors(0xFF5FE8FF, 0xFFE8FFFF).life(25).range(128).send(level());
        }
        if (t == 18) {
            sound(GWSounds.WIND_BURST, 1.5f, 0.7f);
            Vfx.of(VfxKind.UBW_FIELD, position()).a(16).life(30).range(48).send(level());
            Vfx.atmosphere(level(), position(), 0xFF2A1208, 0xFFE0863A, 0xFFB45A2C, 0.5f, 0.6f, 8, (int) Math.toDegrees(Math.atan2(-forward().z, -forward().x)), 40);
            Vfx.shockwave(level(), position().add(0, 0.06, 0), 18, 0xBBFD9455, 14, false);
            swordsProjected = 20;
        }
        if (t >= 20 && t <= 30 && (t - 20) % 2 == 0 && tg != null) {
            for (int i = -1; i <= 1; i++) {
                projectedBlade(local(i * 1.0, 2.0 + 0.5 * Math.abs(i), -0.5), tg, (i + 1) % 3 == 0 ? 3 : 0, 3 + Math.abs(i), 0.85f);
            }
            Vfx.speedlines(level(), getEyePosition(), 0.4f, 0xFFFFE6E0, 8);
        }
    });

    /** Rho Aias: The seven petals of the shield that blocks all. */
    private final ServantAction rhoAiasSkill = act("skill5", 28).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.emiya.rho_aias");
            sound(GWSounds.SHIELD, 1.5f, 1.2f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(8f).b(3).d(12).colors(0xFFFF83C6, 0xFFFFDBF3).life(28).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 8) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 3));
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 2));
            addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 4));
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(3f).color(0x80FF83C6).life(20).follow(this).send(level());
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(4f).b(7).d(12).colors(0xFFFF83C6, 0xFFFFDBF3).life(20).variant(Vfx.TEX_SUMMON).follow(this).send(level());
            Vfx.of(VfxKind.BURST, position().add(0, 1.5, 0)).a(0.3f).b(15).colors(0xFFFF83C6, 0xFFFFDBF3).life(15).send(level());
            sound(GWSounds.BUFF, 1.6f, 1.1f);
        }
        if (t >= 10 && t <= 25 && t % 3 == 0 && tg != null) {
            // Counter-projectiles while shielded
            projectedBlade(local(0, 1.5, 1.2), tg, 0, 1, 0.6f);
        }
    });

    /** Kanshou & Bakuya: The married swords, twin crane and swallow. */
    private final ServantAction kanshouBakuya = act("skill6", 20).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.emiya.kanshou_bakuya");
            sound(GWSounds.MAGIC_CAST, 1.4f, 1f);
            Vfx.of(VfxKind.PROJECTION_WIRES, local(-0.24, 1.4, 0.62)).dir(aimDir()).a(4f).life(18).follow(this).send(level());
            Vfx.of(VfxKind.PROJECTION_WIRES, local(0.24, 1.4, 0.62)).dir(aimDir()).a(4f).life(18).follow(this).send(level());
        }
        if (t == 8) {
            sound(GWSounds.SWING_HEAVY, 1.3f, 1.1f);
            // Project Kanshou (black)
            projectedBlade(local(-0.5, 1.4, 0.7), tg, 1, 4, 0.9f);
            // Project Bakuya (white)
            projectedBlade(local(0.5, 1.4, 0.7), tg, 2, 4, 0.9f);
            Vfx.of(VfxKind.BURST, position().add(0, 1.3, 0)).a(0.25f).b(10).colors(STEEL_GRAY, PROJECTION_RED).life(12).send(level());
        }
        if (t >= 10 && t <= 16 && t % 2 == 0 && tg != null) {
            // Additional thrown pairs
            projectedBlade(local(-0.5, 1.6, 0.9), tg, 1, 2, 0.7f);
            projectedBlade(local(0.5, 1.6, 0.9), tg, 2, 2, 0.7f);
        }
        if (t == 18) {
            // Final double slash
            swing(4.0, 90, 1.4f, 0.8, new Vec3(0.5, 0.2, 0.3), new Vec3(0, 0, 1), 160, 1.3f, STEEL_GRAY, PROJECTION_RED);
            if (tg != null) strike(tg, attackDamage() * 2.5f, meleeSource(), 1.5, true);
        }
    });

    /** Unlimited Blade Works: Infinite sword creation, reality marble. */
    private final ServantAction np = act("np", 145).rooted().cinematic().clash(36, 25, 0xFFFF9264).onTick(this::npTick);
    private final ServantAction rhoAias = act("counter_aias", 38).rooted().cinematic()
            .clashGuard(10, 0xFFFF83C6).counterAgainst(ServantType.CU_CHULAINN).onTick((tick, target) -> {
                if (tick == 0) {
                    Vfx.npTitle(level(), position(), "grailwar.np.rho_aias", 0xFFFF83C6, 0xFFFFDBF3, 38);
                    sound(GWSounds.SHIELD, 1.3f, 1.35f);
                    SpellVisuals.rhoAias(this, false);
                }
            });

    public EmiyaEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.EMIYA;
    }

    protected float magicPower() {
        return attackDamage() * (1.4f + swordsProjected * 0.02f);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // UBW particles
        if (tickCount % 30 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.3 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.1, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(PROJECTION_RED, UBW_BLUE).life(20).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist > 8 && dist < 22 && ready(ubwManifested) && random.nextInt(180) == 0) return ubwManifested;
        if (dist < 14 && ready(rhoAiasSkill) && (getHealth() < getMaxHealth() * 0.4f || random.nextInt(150) == 0)) return rhoAiasSkill;
        if (dist < 16 && ready(kanshouBakuya) && random.nextInt(100) == 0) return kanshouBakuya;
        if (dist < 16 && ready(projection) && random.nextInt(80) == 0) return projection;
        if (dist < 18 && ready(brokenPhantasm) && random.nextInt(100) == 0) return brokenPhantasm;
        if (dist < 12 && ready(mindsEye) && random.nextInt(120) == 0) return mindsEye;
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
        return 100;
    }

    private void npTick(int t, @Nullable LivingEntity tg) {
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.emiya", 0xFFFFC48A, 0xFFC25C4F, 76);
            speak("grailwar.speech.emiya.np1");
            sound(GWSounds.NP_CHARGE, 2.5f, 0.7f);
            projectionWires(4.8f, 30);
        }
        if (t == 6) {
            // The aria lays the blueprint: a cyan grid on the ground, wireframe gears turning overhead.
            Vfx.of(VfxKind.BLUEPRINT_GRID, position()).dir(forward()).a(14).colors(0xFF5FE8FF, 0xFFE8FFFF).life(34).range(96).send(level());
        }
        if (t == 27) speak("grailwar.speech.emiya.np2");
        if (t == 30) {
            // A wall of flame sweeps outward as the marble overwrites the world.
            Vfx.of(VfxKind.FIRE_SWEEP, position()).a(27).colors(0xFFFF8A2A, 0xFFFFE08A).life(16).range(96).send(level());
        }
        if (t == 36) {
            sound(GWSounds.WIND_BURST, 1.9f, 0.66f);
            Vfx.of(VfxKind.UBW_FIELD, position()).a(24).life(109).range(64).send(level());
            float azimuth = (float) Math.toDegrees(Math.atan2(-forward().z, -forward().x));
            Vfx.atmosphere(level(), position(), 0xFF2A1208, 0xFFE0863A, 0xFFB45A2C, 0.66f, 0.75f, 11, Math.round(azimuth), 129);
            Vfx.fovPunch(level(), position(), 0.16f, 18);
            Vfx.shockwave(level(), position().add(0, 0.06, 0), 24, 0xBBFD9455, 18, false);
            swordsProjected = 20;
        }
        if (t >= 53 && t <= 125 && (t - 53) % 18 == 0) {
            var targets = enemiesNear(position(), 24).stream().limit(4).toList();
            for (int i = -2; i <= 2; i++) {
                LivingEntity target = targets.isEmpty() ? tg : targets.get((i + 2) % targets.size());
                int model = (i + 2) % 4 == 1 ? 3 : 0;
                projectedBlade(local(i * 1.5, 2.4 + 0.55 * Math.abs(i), -0.8), target, model, 7 + (i + 2) * 2, 0.77f);
            }
            Vfx.speedlines(level(), getEyePosition(), 0.55f, 0xFFFFE6E0, 12);
        }
    }

    private void projectionWires(float radius, int life) {
        Vfx.of(VfxKind.PROJECTION_WIRES, local(0.24, 1.4, 0.62)).dir(aimDir()).a(radius).life(life).follow(this).send(level());
    }

    private void projectedBlade(Vec3 start, @Nullable LivingEntity target, int model, int delay, float power) {
        Vec3 focus = target == null ? aim() : target.getBoundingBox().getCenter();
        var sword = new GateWeaponEntity(level(), this, model, magicPower() * power, target, delay);
        sword.setProjected();
        sword.setPos(start);
        sword.setAimPoint(focus);
        sword.aimAt(focus);
        level().addFreshEntity(sword);
    }
}
