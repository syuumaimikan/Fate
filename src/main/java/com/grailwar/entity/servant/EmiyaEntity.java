package com.grailwar.entity.servant;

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
 * Emiya (Archer) - The Counter Guardian.
 * Unlimited Blade Works, Projection, Broken Phantasm.
 * Future Shirou, infinite sword creation.
 */
public class EmiyaEntity extends ServantEntity {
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
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(5f).b(4).color(PROJECTION_RED).life(20).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 10 && tg != null) {
            sound(GWSounds.LASER, 1.5f, 1.2f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            for (int i = 0; i < 12; i++) {
                Vec3 p = position().add(0, 1.5, 0).add(d.scale(i * 1.0 + random.nextDouble() * 0.5));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(3)).a(0.15f).b(2).colors(PROJECTION_RED, PROJECTION_GOLD).life(8).variant(1).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.5, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 1.5)) {
                if (strike(e, magicPower() * 2.0f, magicSource(null), 0.6, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 1));
                }
            }
            swordsProjected = Math.min(20, swordsProjected + 6);
        }
    });

    /** Broken Phantasm: Overcharges projected weapons. */
    private final ServantAction brokenPhantasm = act("skill2", 25).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.emiya.broken_phantasm");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.8f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(8f).b(2).d(12).colors(PROJECTION_RED, PROJECTION_GOLD).life(25).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 12 && tg != null) {
            sound(GWSounds.EXPLOSION, 2f, 1f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            for (int i = 0; i < 8; i++) {
                Vec3 p = position().add(0, 1.5, 0).add(d.scale(i * 1.5));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(4)).a(0.25f).b(3).colors(PROJECTION_GOLD, PROJECTION_RED).life(8).variant(1).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.5, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 2.0)) {
                if (strike(e, magicPower() * 3.0f, magicSource(null), 1.5, true)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 1.0, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0));
                }
            }
            Vfx.of(VfxKind.BURST, tg.position().add(0, tg.getBbHeight() * 0.5, 0)).a(0.3f).b(15).colors(PROJECTION_GOLD, PROJECTION_RED).life(15).send(level());
            Vfx.shake(level(), position(), 1.2f, 80, 25);
        }
    });

    /** Mind's Eye (True): Perfect analysis, evasion and counter. */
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

    /** Unlimited Blade Works: Infinite sword creation, reality marble. */
    private final ServantAction np = act("np", 120).rooted().cinematic().onTick(this::npTick);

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
            Vfx.npTitle(level(), position(), "grailwar.np.emiya", UBW_BLUE, PROJECTION_RED, 120);
            speak("grailwar.speech.emiya.np1");
            sound(GWSounds.NP_CHARGE, 2.5f, 0.7f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(14f).b(3).d(16).colors(UBW_BLUE, PROJECTION_RED).life(110).variant(Vfx.TEX_SUMMON).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(18f).color(0x302E4D9E).life(200).follow(this).send(level());
        }
        if (t == 22) speak("grailwar.speech.emiya.np2");
        if (t == 25) {
            sound(GWSounds.LASER, 2.5f, 0.9f);
            sound(GWSounds.EXPLOSION, 2f, 0.8f);
            Vfx.of(VfxKind.PILLAR, position()).a(3f).b(50).colors(UBW_BLUE, PROJECTION_RED).life(60).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(20).b(1).color(UBW_BLUE).life(35).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.3, 0), 1.5f, 128, UBW_BLUE, 50);
            Vfx.shake(level(), position(), 2.2f, 128, 50);
            // UBW - infinite swords
            for (LivingEntity e : enemiesNear(position(), 20)) {
                if (strike(e, magicPower() * 3.5f, npSource(), 1.8, true)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 1.2, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 1));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 2));
                }
            }
            // Sword rain
            for (int i = 0; i < 40; i++) {
                double ang = random.nextDouble() * Math.PI * 2;
                double r = 3 + random.nextDouble() * 17;
                Vec3 p = position().add(Math.cos(ang) * r, 1 + random.nextDouble() * 3, Math.sin(ang) * r);
                Vfx.of(VfxKind.SLASH, p).dir(new Vec3((random.nextDouble() - 0.5) * 0.5, -0.5, (random.nextDouble() - 0.5) * 0.5))
                        .a(0.15f).b(1).colors(PROJECTION_RED, PROJECTION_GOLD).life(15).send(level());
            }
            swordsProjected = 20;
        }
        if (t >= 35 && t <= 110 && t % 5 == 0) {
            for (LivingEntity e : enemiesNear(position(), 22)) {
                if (strike(e, magicPower() * 2.0f, npSource(), 0.8, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
                }
            }
        }
    }
}