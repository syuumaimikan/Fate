package com.grailwar.entity.servant;

import com.grailwar.entity.servant.ServantAction;
import com.grailwar.core.ServantType;
import com.grailwar.entity.misc.PhantomEntity;
import com.grailwar.registry.GWParticles;
import com.grailwar.registry.GWSounds;
import com.grailwar.util.FxUtil;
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
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Rider — Hippolyta, queen of the Amazons. Double axe and crescent shield, and about her waist the girdle the war god
 * gave her; her Noble Phantasm sets it blazing and calls her riders to circle the foe before she falls on it herself.
 */
public class HippolytaEntity extends ServantEntity {
    public static final int RED = 0xFFFF3828, GOLD = 0xFFFFC040, BRONZE = 0xFFC08A3A, EMBER = 0xFFFF7A30;

    private int combo;
    private int comboTimer;
    private Vec3 leapFrom = Vec3.ZERO;
    private Vec3 leapTo = Vec3.ZERO;
    private final Set<UUID> rammed = new HashSet<>();

    private final ServantAction cleave = act("attack1", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 2) sound(GWSounds.SWING_HEAVY, 1f, 1.1f);
        if (t == 5) swing(3.8, 70, 1.05f, 0.8, new Vec3(0.8, 0.9, 0.2), new Vec3(0, 0, 1), 170, 1.1f, RED, GOLD);
    });
    /** A full turn with the axe at arm's length. */
    private final ServantAction whirl = act("attack2", 16).rooted().cooldown(4).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 4) sound(GWSounds.SWING_HEAVY, 1f, 0.9f);
        if (t == 8) {
            sound(GWSounds.WIND_BURST, 0.8f, 1.3f);
            Vec3 c = position().add(0, 1.0, 0);
            VfxMath.slash(c, dirLocal(1, 0, 0), dirLocal(0, 0, 1), 360, 3.6f, RED, GOLD, 10).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(4.2f).b(1).color(EMBER).life(10).send(level());
            for (LivingEntity e : enemiesNear(c, 3.8)) {
                if (strike(e, attackDamage() * 1.0f, meleeSource(), 1.0, false)) hitSpark(e, RED);
            }
        }
    });
    /** The pelta to the face, then the axe from on high. */
    private final ServantAction bashChop = act("attack3", 20).rooted().cooldown(10).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 5) {
            sound(GWSounds.CLANG, 1f, 0.75f);
            Vec3 s = local(-0.4, 1.2, 0.9);
            Vfx.flare(level(), s, 1.4f, GOLD, 5);
            Vfx.of(VfxKind.SHOCKWAVE, s).dir(forward()).a(1.8f).b(0.8f).color(GOLD).life(8).send(level());
            for (LivingEntity e : enemiesInArc(2.8, 60, 2.2)) {
                if (strike(e, attackDamage() * 0.6f, meleeSource(), 1.3, false)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 2));
                    hitSpark(e, GOLD);
                }
            }
        }
        if (t == 10) sound(GWSounds.SWING_HEAVY, 1f, 0.8f);
        if (t == 12) {
            swing(3.6, 50, 1.6f, 0.9, new Vec3(0, 1, 0.2), new Vec3(0, 0, 1), 160, 1.2f, RED, GOLD);
            Vec3 g = position().add(forward().scale(2.4));
            Vfx.of(VfxKind.GROUND_CRACK, groundAt(g.x, g.z, getY()).add(0, 0.03, 0)).a(1.8f).color(RED).life(36).send(level());
            Vfx.burst(level(), g.add(0, 0.2, 0), Vfx.P_SMOKE, 6, 0.15f, 0.5f, 0xFF8A8070, 16);
        }
    });
    /** A javelin of war-god fire, conjured in her hand and hurled. */
    private final ServantAction javelin = act("skill1", 22).rooted().cooldown(130).onTick((t, tg) -> {
        if (tg != null && t < 12) faceToward(tg.position());
        Vec3 hand = local(0.4, 2.3, -0.2);
        if (t == 2) {
            sound(GWSounds.MAGIC_CAST, 1f, 0.8f);
            Vfx.of(VfxKind.GATHER, hand).a(2.5f).b(2).color(RED).life(8).variant(Vfx.P_EMBER).send(level());
        }
        if (t >= 2 && t < 10 && t % 2 == 0) Vfx.flare(level(), hand, 1.0f + t * 0.08f, EMBER, 4);
        if (t == 10) {
            Vec3 at = tg != null ? tg.position().add(0, tg.getBbHeight() * 0.5, 0) : position().add(forward().scale(16)).add(0, 1, 0);
            sound(GWSounds.THRUST, 1.4f, 0.7f);
            sound(GWSounds.WHOOSH, 1.2f, 0.7f);
            Vfx.of(VfxKind.BEAM, hand).dir(at.subtract(hand)).a(0.4f).b(5).c(4).colors(RED, GOLD).life(8).variant(0).range(100).send(level());
            Vfx.of(VfxKind.SPIRAL, hand).dir(at.subtract(hand)).a(0.4f).b(5).color(EMBER).life(10).variant(Vfx.P_EMBER).range(100).send(level());
            sound(GWSounds.IMPACT, 1.6f, 0.8f);
            Vfx.of(VfxKind.FLARE, at).a(3f).color(EMBER).life(10).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, at).a(2.6f).b(1).color(RED).life(10).send(level());
            Vfx.burst(level(), at, Vfx.P_EMBER, 24, 0.5f, 0.2f, EMBER, 18);
            Vfx.shake(level(), at, 0.5f, 24, 8);
            for (LivingEntity e : enemiesNear(at, 2.8)) {
                if (strike(e, attackDamage() * 2.0f, meleeSource(), 0.8, true)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 0.45, 0));
                    e.hurtMarked = true;
                    e.igniteForSeconds(3);
                }
            }
        }
    });
    /** The War God's Girdle: the gift of Ares blazes and fills the queen with his strength. */
    private final ServantAction girdle = act("skill2", 26).rooted().cooldown(520).onTick((t, tg) -> {
        if (t == 4) sound(GWSounds.NP_CHARGE, 1.2f, 1.4f);
        if (t == 8) {
            sound(GWSounds.ROAR, 1.3f, 1.25f);
            sound(GWSounds.SUMMON_BURST, 1f, 1.3f);
            Vec3 waist = position().add(0, 0.85, 0);
            Vfx.of(VfxKind.FLARE, waist).a(2.6f).color(GOLD).life(14).follow(this).send(level());
            Vfx.of(VfxKind.PILLAR, position()).a(1.0f).b(9).colors(RED, GOLD).life(20).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(5).b(1).color(RED).life(14).send(level());
            Vfx.of(VfxKind.AURA, position()).a(1.1f).color(RED).life(220).follow(this).variant(Vfx.P_EMBER).send(level());
            empower(220);
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 220, 1));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 220, 0));
        }
    });
    /** Amazon Charge: shield first, she runs straight through the line. */
    private final ServantAction charge = act("skill3", 18).cooldown(170).onTick((t, tg) -> {
        if (t == 0) rammed.clear();
        if (t < 4 && tg != null) faceToward(tg.position());
        if (t == 3) sound(GWSounds.WIND_BURST, 1f, 0.9f);
        if (t >= 4 && t <= 12) {
            Vec3 f = forward();
            setDeltaMovement(f.x * 0.95, getDeltaMovement().y, f.z * 0.95);
            hurtMarked = true;
            if (t % 2 == 0) {
                Vfx.of(VfxKind.SHOCKWAVE, local(0, 1.1, 0.9)).dir(f).a(1.4f).b(0.6f).color(GOLD).life(6).send(level());
                FxUtil.particle(level(), GWParticles.SMOKE.get().opt(0xFF9A8A70, 0.6f, 18, -0.004f, 0.94f, com.grailwar.particle.FxOptions.GROW | com.grailwar.particle.FxOptions.NO_COLLIDE | com.grailwar.particle.FxOptions.FADE_IN), getX(), getY() + 0.1, getZ(), 2, 0.3, 0.05, 0.3, 0.01);
            }
            for (LivingEntity e : enemiesNear(local(0, 1, 0.8), 1.7)) {
                if (rammed.add(e.getUUID()) && strike(e, attackDamage() * 1.2f, meleeSource(), 1.6, false)) {
                    hitSpark(e, GOLD);
                    sound(GWSounds.CLANG, 0.9f, 0.8f);
                }
            }
        }
        if (t == 13) setDeltaMovement(getDeltaMovement().multiply(0.2, 1, 0.2));
    });

    /** Girdle of the War God: the riders circle and loose, then the queen falls on the foe like her father's spear. */
    private final ServantAction np = act("np", 110).rooted().cinematic().noGravity().onTick(this::girdleOfTheWarGod);

    public HippolytaEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.HIPPOLYTA;
    }

    private void girdleOfTheWarGod(int t, @Nullable LivingEntity tg) {
        if (t < 64 && tg != null) faceToward(tg.position());
        if (t < 64) setDeltaMovement(0, 0, 0);
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.hippolyta", RED, GOLD, 100);
            speak("grailwar.speech.hippolyta.np1");
            sound(GWSounds.WAR_HORN, 1.6f, 1.35f);
            sound(GWSounds.NP_CHARGE, 1.6f, 1.2f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(4f).b(5).d(6).colors(RED, GOLD).life(40).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 4) {
            Vfx.of(VfxKind.FLARE, position().add(0, 0.85, 0)).a(3f).color(GOLD).life(60).follow(this).send(level());
            Vfx.of(VfxKind.PILLAR, position()).a(1.0f).b(10).colors(RED, GOLD).life(22).send(level());
            Vfx.of(VfxKind.AURA, position()).a(1.2f).color(RED).life(100).follow(this).variant(Vfx.P_EMBER).send(level());
            sound(GWSounds.ROAR, 1.4f, 1.3f);
        }
        if (t == 10) {
            LivingEntity q = tg != null ? tg : null;
            if (q != null) {
                double base = Math.atan2(getZ() - q.getZ(), getX() - q.getX());
                for (int i = 0; i < 8; i++) {
                    PhantomEntity.orbit(this, PhantomEntity.AMAZON, q, 7.5, base + i * Math.PI / 4, 0.085, 66, attackDamage() * 0.55f, GOLD).knock(1.2);
                }
            }
            sound(GWSounds.GALLOP, 2.4f, 1.05f);
        }
        if (t == 30 || t == 50) sound(GWSounds.GALLOP, 2.2f, 1f);
        if (t > 10 && t < 62 && t % 4 == 0) {
            FxUtil.particle(level(), GWParticles.EMBER.get().opt(EMBER, 0.22f, 20), getX(), getY() + 1, getZ(), 3, 0.5, 0.7, 0.5, 0.04);
        }
        if (t == 60) speak("grailwar.speech.hippolyta.np2");
        if (t == 64) {
            leapFrom = position();
            Vec3 goal = tg != null && tg.isAlive() ? tg.position() : position().add(forward().scale(10));
            Vec3 back = goal.subtract(leapFrom).multiply(1, 0, 1);
            back = back.lengthSqr() < 1e-4 ? forward() : back.normalize();
            leapTo = groundAt(goal.x - back.x * 1.2, goal.z - back.z * 1.2, goal.y);
            sound(GWSounds.WHOOSH, 1.6f, 0.7f);
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(4).b(1).color(GOLD).life(10).variant(1).send(level());
            Vfx.burst(level(), position().add(0, 0.2, 0), Vfx.P_SMOKE, 12, 0.2f, 0.6f, 0xFF9A8A70, 20);
        }
        if (t > 64 && t <= 80) {
            double s = (t - 64) / 16.0;
            double e = s * s * (3 - 2 * s);
            Vec3 p = leapFrom.lerp(leapTo, e).add(0, 7.5 * 4 * s * (1 - s), 0);
            setPos(p.x, p.y, p.z);
            setDeltaMovement(0, 0, 0);
            if (t % 2 == 0) Vfx.flare(level(), position().add(0, 1, 0), 1.2f, EMBER, 5);
        }
        if (t == 80) {
            Vec3 c = position();
            sound(GWSounds.NP_RELEASE, 2.4f, 1.1f);
            sound(GWSounds.BIG_IMPACT, 2.4f, 0.8f);
            Vfx.of(VfxKind.PILLAR, c).a(2.4f).b(20).colors(RED, GOLD).life(26).range(140).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, c.add(0, 0.2, 0)).a(11).b(1).color(RED).life(20).variant(1).range(140).send(level());
            Vfx.of(VfxKind.GROUND_CRACK, c.add(0, 0.04, 0)).a(5.5f).color(RED).life(80).send(level());
            Vfx.of(VfxKind.FLARE, c.add(0, 1.2, 0)).a(5f).color(GOLD).life(14).range(140).send(level());
            Vfx.burst(level(), c.add(0, 0.5, 0), Vfx.P_EMBER, 50, 0.7f, 0.3f, EMBER, 24);
            Vfx.burst(level(), c.add(0, 0.3, 0), Vfx.P_SMOKE, 24, 0.3f, 0.9f, 0xFF8A7A60, 34);
            Vfx.flash(level(), c, 0.5f, 48, 0xFFFFB080, 12);
            Vfx.shake(level(), c, 1.2f, 48, 20);
            for (LivingEntity e : enemiesNear(c, 5.5)) {
                e.invulnerableTime = 0;
                if (strike(e, attackDamage() * 4.5f, npSource(), 1.6, true)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 0.6, 0));
                    e.hurtMarked = true;
                    hitSpark(e, RED);
                }
            }
            carve(c, 2.4, 30);
        }
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
    }

    @Override
    public double preferredRange() {
        return 3.2;
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist > 7 && dist < 22 && ready(javelin) && random.nextInt(6) == 0) return javelin;
        if (dist > 4 && dist < 10 && ready(charge) && random.nextInt(8) == 0) return charge;
        if (dist < 8 && ready(girdle) && getHealth() < getMaxHealth() * 0.8f && random.nextInt(10) == 0) return girdle;
        if (dist <= 4.2 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 30;
            int c = combo++ % 4;
            return c == 0 ? cleave : c == 1 ? whirl : c == 2 ? cleave : bashChop;
        }
        return null;
    }

    @Override
    protected ServantAction noblePhantasm(@Nullable LivingEntity target) {
        return np;
    }

    @Override
    protected float modifyIncomingDamage(DamageSource src, float amount) {
        return amount * 0.9f;
    }
}
