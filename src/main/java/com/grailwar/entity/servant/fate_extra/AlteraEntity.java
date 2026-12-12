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

    /** Military Tactics empowers allied Noble Phantasms. */
    private final ServantAction militaryTactics = act("skill1", 20).rooted().cooldown(200).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.alterra.tactics");
            sound(GWSounds.MAGIC_CAST, 1.1f, 1.1f);
        }
        if (t == 10) {
            addEffect(new MobEffectInstance(com.grailwar.registry.GWEffects.NP_POWER_UP, 180));
            for (LivingEntity ally : alliesNear(position(), 12))
                ally.addEffect(new MobEffectInstance(com.grailwar.registry.GWEffects.NP_POWER_UP, 180));
            Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_GLOW, 20, 0.23f, 0.2f, CIVILIZATION_GOLD, 14);
            sound(GWSounds.BUFF, 1.1f, 1.1f);
        }
    });

    /** Natural Body restores health and removes attack weakening. */
    private final ServantAction naturalBody = act("skill2", 20).rooted().cooldown(200).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.alterra.natural_body");
            sound(GWSounds.MAGIC_CAST, 1.1f, 1.2f);
        }
        if (t == 10) {
            removeEffect(MobEffects.WEAKNESS);
            heal(getMaxHealth() * 0.2f);
            Vfx.burst(level(), position().add(0, 1.1, 0), Vfx.P_GLOW, 18, 0.2f, 0.2f, PHOTON_BLUE, 16);
            sound(GWSounds.BUFF, 1.1f, 1.2f);
        }
    });

    /** Crest of the Star strengthens Altera and charges her Noble Phantasm. */
    private final ServantAction starCrest = act("skill3", 20).rooted().cooldown(220).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.alterra.star_crest");
            sound(GWSounds.MAGIC_CAST, 1.2f, 1.3f);
        }
        if (t == 10) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 240, 1));
            addNp(20);
            Vfx.burst(level(), position().add(0, 1.3, 0), Vfx.P_GLOW, 22, 0.25f, 0.25f, CIVILIZATION_GOLD, 18);
            sound(GWSounds.BUFF, 1.2f, 1.3f);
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
        return attackDamage() * 1.6f;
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
        if (dist < 16 && getNp() >= 55 && ready(militaryTactics) && random.nextInt(80) == 0) return militaryTactics;
        if (getHealth() < getMaxHealth() * 0.65f && ready(naturalBody) && random.nextInt(80) == 0) return naturalBody;
        if (dist < 14 && ready(starCrest) && random.nextInt(100) == 0) return starCrest;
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
        if (tick == 8 || tick == 16) {
            Vec3 sword = local(0.39, 1.4, 0.46);
            Vfx.of(VfxKind.GATHER, sword.add(0, 0.65, 0)).a(2.2f).b(3)
                    .colors(0xFF61DBFF, 0xFFFFDA68).life(13).variant(Vfx.P_GLOW).send(level());
            Vfx.burst(level(), sword.add(0, 0.7, 0), Vfx.P_SPARK, 12, 0.17f, 0.12f, 0xFF8FF4FF, 14);
            sound(GWSounds.CHIME_ECHO, 0.7f, tick == 8 ? 1.3f : 1.55f);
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
            Vfx.shockwave(level(), from.add(0, -0.95, 0), 3.0f, 0xFF83EFFF, 12, false);
            sound(GWSounds.WHOOSH, 1.4f, 1.15f);
        }
        if (tick < 22 || tick > 35) return;
        Vec3 from = position();
        move(net.minecraft.world.entity.MoverType.SELF, photonDirection.scale(1.45));
        hurtMarked = true;
        Vec3 to = position();
        if (from.distanceToSqr(to) < 0.04) return;
        for (LivingEntity enemy : enemiesInCapsule(from.add(0, 1, 0), to.add(0, 1, 0), 1.8)) {
            if (hasLineOfSight(enemy) && !photonHits.contains(enemy.getUUID())
                    && strike(enemy, magicPower() * 3.7f, npSource(), 1.0, true)) {
                photonHits.add(enemy.getUUID());
                enemy.addEffect(new MobEffectInstance(com.grailwar.registry.GWEffects.DEFENSE_DOWN, 180));
                Vfx.burst(level(), enemy.getBoundingBox().getCenter(), Vfx.P_SHARD, 22, 0.45f, 0.26f, 0xFFFFBE7B, 19);
            }
        }
    }

    private Vec3 photonDirection = Vec3.ZERO;
}
