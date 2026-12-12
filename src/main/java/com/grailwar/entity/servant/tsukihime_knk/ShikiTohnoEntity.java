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
 * Shiki Tohno - Assassin.
 * Mystic Eyes of Death Perception, Nanaya assassination arts.
 * Cuts the lines of death, instant kill potential.
 */
public class ShikiTohnoEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int DEATH_BLUE = 0xFF0000FF, DEATH_WHITE = 0xFFFFFFFF, NANAYA_BLACK = 0xFF1A1A1A, LINE_RED = 0xFFDC143C;

    private int combo;
    private int comboTimer;
    private int mysticEyesActive = 0;

    private final ServantAction atk1 = act("attack1", 6).rooted().cooldown(1).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.3f, 1.4f);
        if (t == 2) swing(2.5, 60, 1.0f, 0.4, new Vec3(0.4, 0, 0.3), new Vec3(0, 0, 1), 100, 1.0f, DEATH_BLUE, DEATH_WHITE);
    });
    private final ServantAction atk2 = act("attack2", 6).rooted().cooldown(1).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.3f, 1.5f);
        if (t == 2) swing(2.5, 60, 1.0f, 0.4, new Vec3(-0.4, 0, 0.3), new Vec3(0, 0.1, 1), 90, 1.0f, DEATH_BLUE, DEATH_WHITE);
    });
    private final ServantAction atk3 = act("attack3", 10).rooted().cooldown(3).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1.2f, 1.2f);
        if (t == 3) {
            Vec3 c = local(0, 0, 3.0);
            VfxMath.slash(position().add(0, 1.2, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 140, 2.5f, DEATH_BLUE, LINE_RED, 10).send(level());
            slam(c, 2.5, 1.5f, 1.0, DEATH_BLUE, 0.5f);
            sound(GWSounds.SLAM, 0.9f, 1.3f);
        }
    });

    /** Mystic Eyes of Death Perception: Sees and cuts death lines. */
    private final ServantAction mysticEyes = act("skill1", 20).rooted().cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.shiki_tohno.mystic_eyes");
            sound(GWSounds.MAGIC_CAST, 1.8f, 1f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(6f).b(4).color(DEATH_BLUE).life(20).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 10) {
            mysticEyesActive = 300; // 15 seconds
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 3));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 2));
            addEffect(new MobEffectInstance(MobEffects.GLOWING, 300, 0));
            Vfx.of(VfxKind.BURST, position().add(0, 1.2, 0)).a(0.3f).b(15).colors(DEATH_BLUE, LINE_RED).life(15).send(level());
            sound(GWSounds.BUFF, 1.5f, 1.2f);
            speak("grailwar.speech.shiki_tohno.eyes_open");
        }
    });

    /** Nanaya Assassination Arts: Flash step and instant kill. */
    private final ServantAction nanayaArts = act("skill2", 22).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.shiki_tohno.nanaya");
            sound(GWSounds.TELEPORT, 1.5f, 1.2f);
            Vfx.of(VfxKind.PILLAR, position()).a(1.5f).b(5).colors(NANAYA_BLACK, DEATH_BLUE).life(15).send(level());
        }
        if (t == 11 && tg != null) {
            sound(GWSounds.SWING_HEAVY, 2f, 1.5f);
            // Flash behind target
            Vec3 behind = tg.position().subtract(tg.getLookAngle().scale(2)).add(0, 0.5, 0);
            teleportTo(behind.x, behind.y, behind.z);
            Vfx.of(VfxKind.PILLAR, position()).a(1.5f).b(5).colors(DEATH_BLUE, LINE_RED).life(15).send(level());
            // Death line cut
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.2, 0)).normalize();
            for (int i = 0; i < 8; i++) {
                Vec3 p = position().add(0, 1.2, 0).add(d.scale(i * 0.8));
                Vfx.of(VfxKind.SLASH, p).dir(d).a(0.12f).b(1).colors(DEATH_BLUE, LINE_RED).life(6).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.2, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 2.0)) {
                float dmg = attackDamage() * (mysticEyesActive > 0 ? 8.0f : 4.0f); // Instant kill if eyes active
                if (strike(e, dmg, physicalSource(), 2.0, true)) {
                    if (mysticEyesActive > 0) {
                        // True death - bypass invulnerability
                        e.hurt(level().damageSources().magic(), e.getHealth());
                    }
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 2));
                }
            }
        }
    });

    /** 17 Dissection: Cuts all lines of death in range. */
    private final ServantAction dissection = act("skill3", 25).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.shiki_tohno.dissection");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.8f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(8f).b(2).d(12).colors(DEATH_BLUE, NANAYA_BLACK).life(25).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 12) {
            sound(GWSounds.RUPTURE, 2f, 1.1f);
            for (LivingEntity e : enemiesNear(position(), 12)) {
                Vec3 d = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.2, 0)).normalize();
                for (int i = 0; i < 5; i++) {
                    Vec3 p = position().add(0, 1.2, 0).add(d.scale(i * 1.0));
                    Vfx.of(VfxKind.SLASH, p).dir(d).a(0.1f).b(1).colors(DEATH_BLUE, LINE_RED).life(6).send(level());
                }
                float dmg = attackDamage() * (mysticEyesActive > 0 ? 6.0f : 3.0f);
                if (strike(e, dmg, physicalSource(), 1.5, true)) {
                    if (mysticEyesActive > 0) {
                        e.hurt(level().damageSources().magic(), e.getHealth() * 0.8f);
                    }
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 300, 1));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 300, 2));
                }
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.2, 0)).a(0.3f).b(20).colors(DEATH_BLUE, LINE_RED).life(15).send(level());
        }
    });

    /** Satsujinki: The killer who sees death, ultimate assassination. */
    private final ServantAction np = act("np", 54).rooted().cinematic().onTick(this::npTick);

    public ShikiTohnoEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.SHIKI_TOHNO;
    }

    protected float magicPower() {
        return attackDamage() * 1.5f;
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        if (mysticEyesActive > 0) mysticEyesActive--;
        // Death line particles
        if (mysticEyesActive > 0 && tickCount % 10 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.2 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.1, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(DEATH_BLUE, LINE_RED).life(15).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (mysticEyesActive == 0 && ready(mysticEyes) && random.nextInt(120) == 0) return mysticEyes;
        if (dist < 14 && ready(nanayaArts) && random.nextInt(80) == 0) return nanayaArts;
        if (dist < 12 && ready(dissection) && random.nextInt(100) == 0) return dissection;
        if (dist <= 3.0 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 20;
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

    private void npTick(int tick, @Nullable LivingEntity target) {
        if (tick == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.shiki_tohno", DEATH_BLUE, LINE_RED, 53);
            Vfx.flare(level(), local(0.02, 1.65, 0.3), 0.42f, DEATH_BLUE, 14);
            sound(GWSounds.HEARTBEAT, 1.35f, 0.72f);
        }
        if (target == null || !target.isAlive() || !hasLineOfSight(target)) return;
        Vec3 at = target.getBoundingBox().getCenter();
        if (tick == 10 && distanceToSqr(target) <= 9 * 9) {
            Vfx.of(VfxKind.BEAM, at.add(0.31, 0.58, 0.19)).dir(new Vec3(-0.66, -1.1, -0.24))
                    .a(0.04f).b(4).colors(LINE_RED, 0xFFFFFFFF).life(16).send(level());
            Vec3 approach = target.position().subtract(forward().scale(1.9));
            if (level().noCollision(this, getBoundingBox().move(approach.subtract(position())))) blinkTo(approach);
        }
        if (tick != 24 || distanceToSqr(target) > 3.4 * 3.4) return;
        target.removeEffect(MobEffects.DAMAGE_RESISTANCE);
        Vfx.slash(level(), at, dirLocal(0.55, 0.28, 1), 2.6f, 148, -38, DEATH_BLUE, LINE_RED, 12);
        Vfx.burst(level(), at, Vfx.P_SHARD, 20, 0.28f, 0.32f, LINE_RED, 14);
        if (strike(target, attackDamage() * 4.3f, npSource(), 0.18, true)) {
            target.addEffect(new MobEffectInstance(com.grailwar.registry.GWEffects.THORN_CURSE, 135, 0));
            hitSpark(target, DEATH_BLUE);
        }
        sound(GWSounds.SHING, 1.45f, 1.31f);
    }
}