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
 * Altera (Attila the Hun) - Saber/Sephyr.
 * Photon Ray, Civilization Destroyer.
 * Titan form, Photon laser, Mars civilization.
 */
public class AlteraEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int PHOTON_BLUE = 0xFF4682B4, PHOTON_WHITE = 0xFFFFFFFF, TITAN_GRAY = 0xFF8A8A8A, CIVILIZATION_GOLD = 0xFFFFD700;

    private int combo;
    private int comboTimer;
    private boolean titanMode = false;

    private final ServantAction atk1 = act("attack1", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 0.9f, 1.1f);
        if (t == 4) swing(3.8, 85, 1.2f, 0.6, new Vec3(0.7, 0, 0.4), new Vec3(0, 0, 1), 130, 1.1f, PHOTON_BLUE, PHOTON_WHITE);
    });
    private final ServantAction atk2 = act("attack2", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 0.9f, 1.2f);
        if (t == 4) swing(3.8, 85, 1.2f, 0.6, new Vec3(-0.7, 0, 0.4), new Vec3(0, 0.1, 1), 120, 1.0f, PHOTON_BLUE, PHOTON_WHITE);
    });
    private final ServantAction atk3 = act("attack3", 18).rooted().cooldown(8).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1f);
        if (t == 7) {
            Vec3 c = local(0, 0, 3.5);
            VfxMath.slash(position().add(0, 1.5, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 170, 3.8f, PHOTON_BLUE, PHOTON_WHITE, 12).send(level());
            slam(c, 3.8, 1.8f, 1.3, PHOTON_BLUE, 0.55f);
            sound(GWSounds.SLAM, 0.8f, 1.2f);
        }
    });

    /** Photon Ray: Fires a concentrated beam of photonic energy. */
    private final ServantAction photonRay = act("skill1", 25).rooted().cooldown(100).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.alterra.photon_ray");
            sound(GWSounds.MAGIC_CAST, 1.5f, 0.8f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.8, 0)).a(6f).b(4).color(PHOTON_BLUE).life(20).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 12 && tg != null) {
            sound(GWSounds.LASER, 2f, 1f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.8, 0)).normalize();
            for (int i = 0; i < 20; i++) {
                Vec3 p = position().add(0, 1.8, 0).add(d.scale(i * 1.5));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(5)).a(0.2f).b(3).colors(PHOTON_BLUE, PHOTON_WHITE).life(6).variant(1).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.8, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 2.0)) {
                if (strike(e, magicPower() * 3.0f, magicSource(null), 1.0, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1));
                }
            }
            Vfx.of(VfxKind.BURST, tg.position().add(0, tg.getBbHeight() * 0.5, 0)).a(0.3f).b(15).colors(PHOTON_BLUE, PHOTON_WHITE).life(15).send(level());
            Vfx.shake(level(), position(), 1.0f, 64, 20);
        }
    });

    /** Civilization Destroyer: Destroys enemy defenses and structures. */
    private final ServantAction civilizationDestroyer = act("skill2", 28).rooted().cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.alterra.civilization");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.7f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(8f).b(2).d(12).colors(PHOTON_BLUE, CIVILIZATION_GOLD).life(25).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 14) {
            sound(GWSounds.EXPLOSION, 2f, 0.8f);
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(15).b(1).color(PHOTON_BLUE).life(25).variant(1).send(level());
            for (LivingEntity e : enemiesNear(position(), 15)) {
                // Strip buffs
                e.removeAllEffects();
                if (strike(e, magicPower() * 2.5f, magicSource(null), 0.8, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 400, 3));
                }
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.5, 0)).a(0.3f).b(20).colors(PHOTON_BLUE, CIVILIZATION_GOLD).life(20).send(level());
        }
    });

    /** Sephyr Titan Form: Transforms into true Titan form. */
    private final ServantAction titanForm = act("skill3", 35).rooted().cooldown(300).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.alterra.titan");
            sound(GWSounds.NP_CHARGE, 2f, 0.6f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(10f).color(0x404682B4).life(100).follow(this).send(level());
        }
        if (t == 17) {
            titanMode = true;
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 2));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 1));
            heal(getMaxHealth() * 0.3f);
            sound(GWSounds.EXPLOSION, 2.5f, 0.7f);
            Vfx.of(VfxKind.PILLAR, position()).a(3f).b(40).colors(PHOTON_BLUE, PHOTON_WHITE).life(60).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(20).b(1).color(PHOTON_BLUE).life(30).send(level());
            Vfx.flash(level(), position().add(0, 1.8, 0), 1.3f, 128, PHOTON_BLUE, 40);
            Vfx.shake(level(), position(), 2.0f, 128, 40);
        }
    });

    /** Photon Ray - Full Release: Sephyr's civilization-ending laser. */
    private final ServantAction np = act("np", 76).rooted().cinematic().freeFacing().onTick(this::npTick);

    public AlteraEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.ALTERA;
    }

    protected float magicPower() {
        return attackDamage() * (titanMode ? 2.0f : 1.6f);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Passive photon particles
        if (tickCount % 30 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.5 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.1, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(PHOTON_BLUE, PHOTON_WHITE).life(20).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 16 && ready(photonRay) && random.nextInt(80) == 0) return photonRay;
        if (dist < 12 && ready(civilizationDestroyer) && random.nextInt(100) == 0) return civilizationDestroyer;
        if (!titanMode && dist < 14 && ready(titanForm) && (getHealth() < getMaxHealth() * 0.5f || random.nextInt(150) == 0)) return titanForm;
        if (dist <= 4.0 && cooldowns.getInt("melee") <= 0) {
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

    private final java.util.Set<java.util.UUID> photonHits = new java.util.HashSet<>();

    private void npTick(int tick, @Nullable LivingEntity target) {
        if (tick == 0) {
            photonHits.clear();
            Vfx.npTitle(level(), position(), "grailwar.np.altera", 0xFFFF8D64, 0xFF72E9FF, 78);
            sound(GWSounds.NP_CHARGE, 1.8f, 1.38f);
            Vfx.of(VfxKind.PHOTON_RAY, local(0.39, 1.4, 0.46)).dir(new Vec3(0, 1, 0)).a(0.62f).b(3.1f)
                    .life(23).variant(0).follow(this).send(level());
        }
        if (tick == 22) {
            actionOrigin = position();
            Vec3 horizontal = aimDir().multiply(1, 0, 1).normalize();
            photonDirection = horizontal.lengthSqr() > 0.1 ? horizontal : forward();
            faceToward(position().add(photonDirection));
            sound(GWSounds.NP_RELEASE, 2.05f, 1.1f);
            Vec3 from = local(0.1, 1.16, 0.15);
            var barrier = level().clip(new net.minecraft.world.level.ClipContext(from, from.add(photonDirection.scale(23)),
                    net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this));
            float trail = (float) from.distanceTo(barrier.getLocation());
            Vfx.of(VfxKind.PHOTON_RAY, from).dir(photonDirection).a(2.1f).b(trail)
                    .life(34).variant(1).send(level());
        }
        if (tick < 22 || tick > 35) return;
        Vec3 from = position();
        move(net.minecraft.world.entity.MoverType.SELF, photonDirection.scale(1.45));
        hurtMarked = true;
        Vec3 to = position();
        if (from.distanceToSqr(to) < 0.04) return;
        for (LivingEntity enemy : enemiesInCapsule(from.add(0, 1, 0), to.add(0, 1, 0), 1.8)) {
            if (photonHits.add(enemy.getUUID()) && strike(enemy, magicPower() * 3.7f, npSource(), 1.0, true)) {
                enemy.removeEffect(MobEffects.DAMAGE_RESISTANCE);
                Vfx.burst(level(), enemy.getBoundingBox().getCenter(), Vfx.P_SHARD, 22, 0.45f, 0.26f, 0xFFFFBE7B, 19);
            }
        }
    }

    private Vec3 photonDirection = Vec3.ZERO;
}
