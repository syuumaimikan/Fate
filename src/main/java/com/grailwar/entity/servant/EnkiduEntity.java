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
import java.util.List;
import java.util.Set;

/**
 * Lancer — Enkidu, the wild man shaped from clay. Fights like the beasts he ran with; the earth itself answers him,
 * rising in spears. His Noble Phantasm turns the ground to the primordial clay and shapes it into one great lance.
 */
public class EnkiduEntity extends ServantEntity {
    public static final int GOLD = 0xFFFFC848, CLAY = 0xFFB08058, JADE = 0xFF40D8A0, EARTH = 0xFF6A4A2E, DUST = 0xFFB89A70;

    private int combo;
    private int comboTimer;
    private Vec3 lanceAim = Vec3.ZERO;
    private final Set<Integer> waveHit = new HashSet<>();

    private final ServantAction thrust = act("attack1", 10).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.THRUST, 0.9f, 0.9f);
        if (t == 4) spearLine(4.6, 1.0f, 0.6);
    });
    private final ServantAction sweep = act("attack2", 14).rooted().cooldown(3).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 3) sound(GWSounds.SWING_HEAVY, 1f, 1.1f);
        if (t == 7) swing(4.0, 110, 1.0f, 1.0, new Vec3(-1, 0, 0.2), new Vec3(0, 0, 1), 175, 1.0f, GOLD, 0xFFFFF0C0);
    });
    /** The left palm strikes the earth and three spikes answer, marching outward. */
    private final ServantAction palm = act("attack3", 18).rooted().cooldown(10).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 8) {
            sound(GWSounds.SLAM, 1f, 1.2f);
            Vec3 hand = local(0.5, 0, 0.9);
            Vfx.of(VfxKind.SHOCKWAVE, hand.add(0, 0.1, 0)).a(2.2f).b(1).color(DUST).life(10).send(level());
            Vfx.burst(level(), hand.add(0, 0.2, 0), Vfx.P_SMOKE, 8, 0.15f, 0.6f, DUST, 20);
        }
        if (t == 8 || t == 10 || t == 12) {
            int i = (t - 8) / 2;
            Vec3 p = position().add(forward().scale(1.8 + i * 1.5));
            earthSpike(p, 0.55f + i * 0.12f, 2.0f + i * 0.5f, 0.7f, CLAY, GOLD, 34);
            sound(GWSounds.EARTH, 0.8f, 1.3f - i * 0.1f);
        }
    });
    /** A beast's leap: springs high, dives and drives the spear into the ground in a ring of spikes. */
    private final ServantAction leap = act("skill1", 20).cooldown(90).freeFacing().onTick((t, tg) -> {
        if (t == 5) {
            Vec3 to = (tg != null ? tg.position() : position().add(forward().scale(8))).subtract(position());
            Vec3 flat = new Vec3(to.x, 0, to.z);
            double d = Math.min(flat.length(), 12);
            Vec3 h = flat.lengthSqr() < 1e-4 ? forward() : flat.normalize();
            setDeltaMovement(h.scale(d * 0.11 + 0.2).add(0, 0.95, 0));
            hurtMarked = true;
            sound(GWSounds.WHOOSH, 1f, 0.8f);
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.1, 0)).a(2.6f).b(1).color(DUST).life(10).send(level());
            Vfx.burst(level(), position().add(0, 0.2, 0), Vfx.P_SMOKE, 10, 0.2f, 0.7f, DUST, 22);
        }
        if (t > 5 && t < 14) {
            if (tg != null) faceToward(tg.position());
            FxUtil.particle(level(), GWParticles.GLOW.get().opt(GOLD, 0.25f, 10), getX(), getY() + 1, getZ(), 2, 0.3, 0.5, 0.3, 0.01);
        }
        if (t == 12) setDeltaMovement(getDeltaMovement().multiply(0.6, 1, 0.6).add(0, -1.4, 0));
        if (t == 14) {
            Vec3 c = groundAt(getX(), getZ(), getY());
            sound(GWSounds.BIG_IMPACT, 1.2f, 1.1f);
            slam(c, 3.2, 1.4f, 1.0, GOLD, 0.5f);
            for (int i = 0; i < 6; i++) {
                Vec3 p = c.add(VfxMath.onArc(new Vec3(0, 1, 0), i * 60 + 15).scale(2.4));
                earthSpike(p, 0.5f, 1.8f + random.nextFloat() * 0.6f, 0.4f, CLAY, GOLD, 30);
            }
        }
    });
    /** Earthen lances: the spear is driven into the ground and a line of spikes runs to the foe. */
    private final ServantAction lances = act("skill2", 26).rooted().cooldown(160).onTick((t, tg) -> {
        if (t == 6) {
            sound(GWSounds.SLAM, 1.1f, 0.9f);
            sound(GWSounds.EARTH, 1f, 0.7f);
            Vec3 tip = local(0, 0, 1.2);
            Vfx.of(VfxKind.GROUND_CRACK, groundAt(tip.x, tip.z, getY()).add(0, 0.02, 0)).a(2.5f).color(GOLD).life(50).send(level());
            Vfx.shake(level(), position(), 0.25f, 18, 10);
        }
        if (t >= 8 && t <= 20 && t % 2 == 0) {
            int i = (t - 8) / 2;
            Vec3 dir = aimDir().multiply(1, 0, 1);
            dir = dir.lengthSqr() < 1e-4 ? forward() : dir.normalize();
            Vec3 side = dir.cross(new Vec3(0, 1, 0));
            Vec3 p = position().add(dir.scale(2.2 + i * 1.6)).add(side.scale((i % 2 == 0 ? 0.35 : -0.35)));
            earthSpike(p, 0.6f + i * 0.06f, 2.2f + i * 0.35f, 0.75f, CLAY, GOLD, 40 - i * 2);
            if (i % 2 == 0) sound(GWSounds.EARTH, 0.9f, 1.2f - i * 0.05f);
        }
    });
    /** The call of the wild: lions of the steppe run at the foe. */
    private final ServantAction call = act("skill3", 24).rooted().cooldown(420).onTick((t, tg) -> {
        if (t == 4) {
            sound(GWSounds.ROAR, 1.4f, 1.3f);
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 1.6, 0)).a(4).b(0.6f).color(JADE).life(12).send(level());
            Vfx.of(VfxKind.AURA, position()).a(1.2f).color(JADE).life(20).follow(this).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 10) {
            Vec3 dir = aimDir().multiply(1, 0, 1);
            dir = dir.lengthSqr() < 1e-4 ? forward() : dir.normalize();
            Vec3 side = dir.cross(new Vec3(0, 1, 0));
            for (int i = -1; i <= 1; i++) {
                Vec3 start = position().add(side.scale(i * 1.6)).subtract(dir.scale(1.2 + Math.abs(i) * 0.8));
                PhantomEntity.summon(this, PhantomEntity.LION, start, dir, 0.55, 40, attackDamage() * 1.4f, JADE).knock(0.9);
            }
            sound(GWSounds.ROAR, 1.2f, 0.8f);
        }
    });

    /** Primordial Clay: the earth becomes the clay of creation; a forest of spears rises and is shaped into one. */
    private final ServantAction np = act("np", 110).rooted().cinematic().noGravity().onTick(this::primordialClay);

    public EnkiduEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.ENKIDU;
    }

    private void spearLine(double reach, float mul, double knock) {
        Vec3 o = position().add(0, 1.2, 0);
        Vec3 d = aimDir();
        if (Math.abs(d.y) > 0.5) d = new Vec3(d.x, Math.signum(d.y) * 0.5, d.z).normalize();
        Vec3 end = o.add(d.scale(reach));
        Vfx.of(VfxKind.BEAM, o.add(d.scale(0.8))).dir(end.subtract(o)).a(0.26f).b(1).colors(GOLD, 0xFFFFF4D0).life(4).variant(2).send(level());
        Vfx.burst(level(), end, Vfx.P_SHARD, 4, 0.2f, 0.12f, CLAY, 8);
        for (LivingEntity e : enemiesInCapsule(o, end, 0.9)) {
            if (strike(e, attackDamage() * mul, meleeSource(), knock, false)) hitSpark(e, GOLD);
        }
    }

    private void primordialClay(int t, @Nullable LivingEntity tg) {
        Vec3 c = position();
        if (t == 0) {
            Vfx.npTitle(level(), c, "grailwar.np.enkidu", GOLD, JADE, 100);
            speak("grailwar.speech.enkidu.np1");
            sound(GWSounds.NP_CHARGE, 2f, 0.7f);
            sound(GWSounds.EARTH, 1.6f, 0.5f);
            waveHit.clear();
            lanceAim = tg != null ? tg.position().add(0, tg.getBbHeight() * 0.5, 0) : c.add(forward().scale(16)).add(0, 1, 0);
        }
        if (t == 5) {
            // the ground turns to the clay of creation
            Vfx.of(VfxKind.CIRCLE, c.add(0, 0.06, 0)).a(11f).b(2).d(10).colors(GOLD, EARTH).life(95).variant(Vfx.TEX_RUNE).send(level());
            Vfx.of(VfxKind.GROUND_CRACK, c.add(0, 0.04, 0)).a(10f).color(GOLD).life(100).send(level());
            Vfx.shake(level(), c, 0.3f, 40, 40);
        }
        if (t >= 6 && t < 44) setDeltaMovement(0, Math.min(getDeltaMovement().y, 0), 0);
        // waves of spears rise outward in rings
        if (t == 12 || t == 20 || t == 28 || t == 36) {
            int w = (t - 12) / 8;
            double r = 2.6 + w * 2.2;
            int n = 7 + w * 4;
            for (int i = 0; i < n; i++) {
                Vec3 p = c.add(VfxMath.onArc(new Vec3(0, 1, 0), i * 360f / n + w * 17).scale(r + random.nextDouble() * 0.6));
                Vec3 g = groundAt(p.x, p.z, c.y);
                float h = 2.2f + w * 0.6f + random.nextFloat() * 1.2f;
                Vfx.of(VfxKind.SPIKE, g).dir(new Vec3(p.x - c.x, r * 3, p.z - c.z)).a(0.55f + w * 0.08f).b(h).c(3).colors(CLAY, GOLD)
                        .life(80 - t).send(level());
            }
            for (LivingEntity e : enemiesNear(c, r + 1.2)) {
                double d = e.position().subtract(c).horizontalDistance();
                if (d > r - 1.6 && strike(e, magicPower() * 1.1f, npSource(), 0.2, true)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 0.6, 0));
                    e.hurtMarked = true;
                    hitSpark(e, GOLD);
                }
            }
            sound(GWSounds.EARTH, 1.6f, 0.7f + w * 0.12f);
            Vfx.shake(level(), c, 0.35f + w * 0.1f, 40, 10);
        }
        if (t == 40) speak("grailwar.speech.enkidu.np2");
        // rise; the clay dissolves into motes that are drawn up into the hands
        if (t >= 44 && t < 70) {
            setDeltaMovement(0, t < 56 ? 0.16 : 0, 0);
            hurtMarked = true;
            if (t % 2 == 0) {
                Vfx.of(VfxKind.GATHER, position().add(0, 3.2, 0)).a(7f).b(3).color(t % 4 == 0 ? GOLD : JADE).life(10).variant(Vfx.P_GLOW).send(level());
            }
            if (tg != null && tg.isAlive()) lanceAim = tg.position().add(0, tg.getBbHeight() * 0.5, 0);
            faceToward(lanceAim);
        }
        if (t == 50) {
            sound(GWSounds.NP_CHARGE, 2f, 1.1f);
            sound(GWSounds.HOLY_CHOIR, 1.2f, 0.6f);
        }
        if (t == 54) {
            // the great lance takes shape above him, pointed at the foe
            Vec3 hand = position().add(0, 3.4, 0);
            Vec3 d = lanceAim.subtract(hand).normalize();
            Vfx.of(VfxKind.SPIKE, hand.subtract(d.scale(3))).dir(d).a(0.9f).b(9f).c(14).colors(0xFFE8C070, GOLD).life(24).send(level());
            Vfx.of(VfxKind.FLARE, hand).a(2.6f).color(GOLD).life(22).follow(this).send(level());
        }
        if (t == 76) {
            Vec3 o = position().add(0, 2.4, 0);
            Vec3 d = lanceAim.subtract(o);
            if (d.lengthSqr() < 1) d = forward();
            d = d.normalize();
            Vec3 end = o.add(d.scale(34));
            sound(GWSounds.NP_RELEASE, 2.5f, 0.9f);
            sound(GWSounds.BEAM_ROAR, 2f, 1.2f);
            Vfx.of(VfxKind.BEAM, o).dir(end.subtract(o)).a(2.6f).b(3).c(4).d(2).colors(GOLD, 0xFFFFF4D0).life(22).variant(0).range(160).send(level());
            Vfx.of(VfxKind.SPIRAL, o).dir(end.subtract(o)).a(1.6f).b(8).color(JADE).life(18).variant(Vfx.P_GLOW).range(120).send(level());
            Vfx.flash(level(), o, 0.35f, 64, 0xFFFFF0C0, 10);
            Vfx.shake(level(), o, 1.2f, 64, 22);
            for (LivingEntity e : enemiesInCapsule(o, end, 2.4)) {
                if (strike(e, magicPower() * 5.0f, npSource(), 1.6, true)) hitSpark(e, GOLD);
            }
            Vfx.of(VfxKind.SHOCKWAVE, lanceAim).dir(d).a(6).b(1).color(GOLD).life(16).range(120).send(level());
            lanceAim = end;
        }
        // the earth answers along the lance's path
        if (t >= 78 && t <= 92 && t % 2 == 0) {
            Vec3 o = position();
            Vec3 d = lanceAim.subtract(o).multiply(1, 0, 1);
            if (d.lengthSqr() > 1e-4) {
                d = d.normalize();
                Vec3 p = o.add(d.scale(4 + (t - 78) * 1.9));
                earthSpike(p, 0.9f, 3.2f + random.nextFloat(), 0.9f, CLAY, GOLD, 46);
                if (t % 4 == 0) sound(GWSounds.EARTH, 1.4f, 0.8f);
            }
        }
        if (t > 92) setDeltaMovement(0, -0.22, 0);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // the clay knits itself whole while he stands on living earth
        if (tickCount % 40 == 0 && onGround() && getHealth() < getMaxHealth() && !hasEffect(MobEffects.REGENERATION)) {
            var below = level().getBlockState(blockPosition().below());
            if (below.is(net.minecraft.tags.BlockTags.DIRT) || below.is(net.minecraft.tags.BlockTags.SAND)) heal(1.5f);
        }
    }

    public float magicPower() {
        return attackDamage();
    }

    @Override
    public double preferredRange() {
        return 3.8;
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist > 5 && dist < 14 && ready(leap) && random.nextInt(3) == 0) return leap;
        if (dist > 5 && dist < 16 && ready(lances)) return lances;
        if (dist > 6 && dist < 24 && ready(call) && random.nextInt(20) == 0) return call;
        if (dist <= 4.6 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 30;
            int c = combo++ % 4;
            return c == 0 ? thrust : c == 1 ? sweep : c == 2 ? thrust : palm;
        }
        return null;
    }

    @Override
    protected ServantAction noblePhantasm(@Nullable LivingEntity target) {
        return np;
    }

    @Override
    protected float modifyIncomingDamage(DamageSource src, float amount) {
        // Perfect Form: a body of the gods' clay sheds a share of every blow
        return amount * 0.85f;
    }
}
