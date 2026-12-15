package com.grailwar.entity.servant;

import com.grailwar.core.ServantType;
import com.grailwar.entity.misc.PhantomEntity;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * True Caster (François Prelati) — an illusionist who can deceive the world's texture.
 */
public class PrelatiEntity extends ServantEntity {
    public static final int PURPLE = 0xFF8E44AD, PINK = 0xFFE0A0FF, GOLD = 0xFFFFD86A, DARK = 0xFF2A0A2A;

    private int combo;
    private int comboTimer;

    private final ServantAction atk1 = act("attack1", 16).rooted().cooldown(4).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 0.8f, 1.2f);
        if (t == 6) {
            Vec3 c = local(0, 1.2, 2.0);
            VfxMath.slash(c, dirLocal(0, 1, 0.5), dirLocal(0, 0, 1), 120, 3.5f, PINK, PURPLE, 9).send(level());
            for (LivingEntity e : enemiesInArc(4.0, 70, 2.5)) {
                if (strike(e, attackDamage() * 0.9f, magicSource(null), 0.6, true)) hitSpark(e, PURPLE);
            }
        }
    });
    private final ServantAction atk2 = act("attack2", 16).rooted().cooldown(4).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 0.8f, 1.3f);
        if (t == 6) {
            Vec3 c = local(0, 1.2, 2.0);
            Vfx.of(VfxKind.SPIRAL, c).dir(forward().scale(4)).a(2f).b(3).color(PINK).life(12).variant(Vfx.P_GLOW).send(level());
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.2, 0), position().add(0, 1.2, 0).add(forward().scale(4)), 2.0)) {
                if (strike(e, attackDamage() * 0.9f, magicSource(null), 0.6, true)) hitSpark(e, PURPLE);
            }
        }
    });
    private final ServantAction atk3 = act("attack3", 22).rooted().cooldown(12).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 2) sound(GWSounds.MAGIC_CAST, 1f, 1f);
        if (t == 10) {
            Vec3 c = local(0, 1.0, 2.5);
            Vfx.of(VfxKind.SHOCKWAVE, c).a(4f).b(1).color(PURPLE).life(14).send(level());
            Vfx.burst(level(), c, Vfx.P_SPARK, 30, 0.4f, 0.5f, PINK, 18);
            for (LivingEntity e : enemiesNear(c, 4.5)) {
                if (strike(e, attackDamage() * 1.3f, magicSource(null), 1.0, true)) hitSpark(e, PURPLE);
            }
            sound(GWSounds.BIG_IMPACT, 0.6f, 1.5f);
        }
    });

    /** Perception spell: disorient foes inside the affected area. */
    private final ServantAction grandIllusion = act("skill1", 40).rooted().cooldown(240).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.prelati.illusion");
            sound(GWSounds.NP_CHARGE, 1.5f, 0.9f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(25f).color(0x668E44AD).life(120).follow(this).send(level());
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(28f).b(1.5f).d(14).colors(PURPLE, PINK).life(120).variant(Vfx.TEX_SUMMON).follow(this).send(level());
        }
        if (t >= 10 && t <= 30 && t % 5 == 0) {
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(20).b(1).color(PURPLE).life(20).send(level());
            for (LivingEntity e : enemiesNear(position(), 22)) {
                if (random.nextFloat() < 0.3f) {
                    e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 1, false, false));
                    e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0, false, false));
                }
            }
        }
    });

    /** Horos: rewrite perception, buff allies / debuff enemies. */
    private final ServantAction horos = act("skill2", 30).rooted().cooldown(200).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.prelati.horos");
            sound(GWSounds.HOLY_CHOIR, 1f, 1.1f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(4f).b(4).color(GOLD).life(18).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 15) {
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(18).b(1).color(GOLD).life(16).send(level());
            Vfx.burst(level(), position().add(0, 1.2, 0), Vfx.P_SPARK, 40, 0.4f, 0.5f, GOLD, 20);
            // Buff allies, debuff enemies
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(20))) {
                if (isAlliedTo(e)) {
                    e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 1, false, false));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1, false, false));
                    e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 1, false, false));
                    heal(e.getMaxHealth() * 0.1f);
                } else if (isHostileTo(e)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1, false, false));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 1, false, false));
                }
            }
        }
    });

    /** Conjure short-lived attackers as part of the illusion. */
    private final ServantAction phantasms = act("skill3", 50).rooted().cooldown(300).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.prelati.phantasms");
            sound(GWSounds.NP_CHARGE, 2f, 0.8f);
            Vfx.of(VfxKind.GATHER, position().add(0, 2, 0)).a(5f).b(5).color(PURPLE).life(24).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 20) {
            sound(GWSounds.BIG_IMPACT, 1.2f, 1.4f);
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(22).b(1).color(PURPLE).life(20).send(level());
            Vec3 focus = tg == null ? local(0, 0, 7) : tg.position();
            Vec3 side = dirLocal(1, 0, 0);
            for (int i = -3; i <= 3; i += 2) {
                Vec3 p = groundAt(focus.x + side.x * i, focus.z + side.z * i, focus.y);
                Vfx.of(VfxKind.SPIRAL, p).dir(new Vec3(0, 2, 0)).a(2f).b(3).color(PURPLE).life(16).variant(Vfx.P_GLOW).send(level());
                PhantomEntity.summon(this, PhantomEntity.WRAITH, p, focus.subtract(p), 0.28, 23, attackDamage() * 0.47f, PURPLE)
                        .knock(0.2);
            }
        }
    });

    private final ServantAction np = act("np", 80).rooted().cinematic().onTick(this::npTick);

    public PrelatiEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.PRELATI;
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Ambient illusion particles
        if (tickCount % 8 == 0 && current == null) {
            Vec3 p = local((random.nextDouble() - 0.5) * 2, 1.2, (random.nextDouble() - 0.5) * 2);
            FxUtil.particle(level(), GWParticles.SPARK.get().opt(0x88E0A0FF, 0.3f, 8, 0, 0.9f, FxOptions.GLOWY), p.x, p.y, p.z, 1, 0.1, 0.2, 0.1, 0.02);
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 25 && ready(grandIllusion) && random.nextInt(150) == 0) return grandIllusion;
        if (dist < 22 && ready(horos) && (getHealth() < getMaxHealth() * 0.6f || random.nextInt(120) == 0)) return horos;
        if (dist < 20 && ready(phantasms) && random.nextInt(200) == 0) return phantasms;
        if (dist <= 4.0 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 45;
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
        Vec3 center = position();
        // the illusions rain down: shards of every colour falling out of the inverted tower
        if (t >= 6 && t <= 28 && t % 2 == 0) {
            for (int i = 0; i < 2; i++) {
                double a = random.nextDouble() * Math.PI * 2, r = 3 + random.nextDouble() * 18;
                Vec3 ground = center.add(Math.cos(a) * r, 0.1, Math.sin(a) * r);
                int c = net.minecraft.util.Mth.hsvToRgb(random.nextFloat(), 0.55f, 1f) | 0xFF000000;
                Vfx.of(VfxKind.BEAM, ground.add(0, 16, 0)).dir(new Vec3(0, -16, 0)).a(0.14f).b(2).colors(c, 0xFFFFFFFF).life(7).send(level());
                Vfx.flare(level(), ground.add(0, 0.3, 0), 0.9f, c, 8);
                Vfx.burst(level(), ground.add(0, 0.3, 0), Vfx.P_PETAL, 5, 0.22f, 0.14f, c, 20);
            }
            if (t % 6 == 0) sound(GWSounds.MAGIC_BOLT, 1.0f, 1.3f + random.nextFloat() * 0.4f);
        }
        // the illusion keeps turning, a kaleidoscope over the whole field
        if (t >= 36 && t <= 72 && t % 9 == 0) {
            int k = (t - 36) / 9;
            int c = net.minecraft.util.Mth.hsvToRgb(k * 0.2f, 0.5f, 1f) | 0xFF000000;
            Vfx.circle(level(), center.add(0, 0.08 + k * 0.02, 0), new Vec3(0, 1, 0), 6 + k * 4f, c, 30, Vfx.TEX_CASTER, k % 2 == 0 ? 1.5f : -1.5f);
            Vfx.burst(level(), center.add(0, 2, 0), Vfx.P_PETAL, 16, 0.45f, 0.16f, c, 30);
        }
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.prelati", PURPLE, PINK, 90);
            speak("grailwar.speech.prelati.np1");
            sound(GWSounds.NP_CHARGE, 2.5f, 0.9f);
            Vfx.of(VfxKind.GRAND_ILLUSION, position()).a(28).colors(DARK, PINK).life(80).range(56).send(level());
        }
        if (t == 30) {
            speak("grailwar.speech.prelati.np2");
            sound(GWSounds.BIG_IMPACT, 1.8f, 1.2f);
            // the tip of the inverted tower comes down: an illusion, but the body believes it was struck
            Vec3 tip = tg != null && tg.isAlive() && tg.distanceToSqr(center) < 28 * 28 ? tg.position() : center.add(forward().scale(6));
            Vfx.of(VfxKind.SKY_PILLAR, tip).a(3f).b(40).colors(PINK, 0xFFFFFFFF).life(26).range(128).send(level());
            Vfx.shockwave(level(), tip.add(0, 0.1, 0), 9f, PINK, 18, true);
            Vfx.flash(level(), center, 0.7f, 56, PINK, 10);
            Vfx.impactFrame(level(), tip.add(0, 1, 0), Vfx.INK_VIOLET, 5);
            Vfx.chromaticAberration(level(), center, 0.5f, 40, 0.25f, 0.1f);
            Vfx.shake(level(), tip, 1.4f, 48, 14);
            for (LivingEntity e : enemiesNear(position(), 28)) {
                strike(e, attackDamage() * 1.2f, npSource(), 0.4, true);
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 140, 1));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 110, 1));
                e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100));
                Vfx.burst(level(), e.getEyePosition(), Vfx.P_PETAL, 12, 0.32f, 0.12f, GOLD, 26);
            }
            Vfx.shockwave(level(), position().add(0, 0.07, 0), 28, 0xAAE0A0DF, 25, false);
            sound(GWSounds.CHIME_ECHO, 1.6f, 1.40f);
        }
    }
}
