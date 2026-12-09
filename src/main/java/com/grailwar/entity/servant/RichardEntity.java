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
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
 * Saber — Richard I, the Lionheart. A crusader king who sang as well as he fought: troubadour's songs, a lion's roar,
 * an unbreakable shield; his Noble Phantasms call his few knights to the charge, or hurl the famous sword he gave away.
 */
public class RichardEntity extends ServantEntity {
    public static final int GOLD = 0xFFFFC23A, RED = 0xFFC81E28, LIGHT = 0xFFFFF4D8;

    private int combo;
    private int comboTimer;
    private int resolveTicks;
    private int lionheartCd;
    private Vec3 swordAt = Vec3.ZERO;
    private Vec3 chargeDir = new Vec3(0, 0, 1);
    private final Set<UUID> trampled = new HashSet<>();

    private final ServantAction cutDown = act("attack1", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 2) sound(GWSounds.SWING, 1f, 0.95f);
        if (t == 5) swing(3.6, 75, 1.0f, 0.6, new Vec3(0.7, 0.75, 0.2), new Vec3(0, 0, 1), 180, 1.1f, GOLD, LIGHT);
    });
    private final ServantAction sweep = act("attack2", 14).rooted().cooldown(3).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 3) sound(GWSounds.SWING, 1f, 0.85f);
        if (t == 6) swing(3.8, 95, 1.1f, 0.8, new Vec3(1, 0.05, 0.2), new Vec3(0, 0, 1), 200, 1.0f, GOLD, LIGHT);
    });
    /** Shield bash, then the overhead chop. */
    private final ServantAction bashChop = act("attack3", 20).rooted().cooldown(10).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 5) {
            sound(GWSounds.CLANG, 1f, 0.7f);
            Vec3 s = local(-0.4, 1.2, 0.9);
            Vfx.flare(level(), s, 1.6f, GOLD, 5);
            Vfx.of(VfxKind.SHOCKWAVE, s).dir(forward()).a(1.8f).b(0.8f).color(LIGHT).life(8).send(level());
            for (LivingEntity e : enemiesInArc(2.8, 60, 2.2)) {
                if (strike(e, attackDamage() * 0.7f, meleeSource(), 1.4, false)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 2));
                    hitSpark(e, LIGHT);
                }
            }
        }
        if (t == 10) sound(GWSounds.SWING_HEAVY, 1f, 1f);
        if (t == 12) {
            swing(3.6, 55, 1.5f, 0.9, new Vec3(0, 1, 0.2), new Vec3(0, 0, 1), 160, 1.2f, GOLD, LIGHT);
            Vec3 g = position().add(forward().scale(2.4));
            Vfx.of(VfxKind.GROUND_CRACK, groundAt(g.x, g.z, getY()).add(0, 0.03, 0)).a(1.6f).color(GOLD).life(30).send(level());
        }
    });
    /** The Lion's Roar: a war cry that steels the king and his master and breaks the nerve of his foes. */
    private final ServantAction roar = act("skill1", 30).rooted().cooldown(400).onTick((t, tg) -> {
        if (t == 6) {
            sound(GWSounds.ROAR, 1.6f, 0.75f);
            sound(GWSounds.WAR_HORN, 1.0f, 1.2f);
        }
        if (t == 8) {
            Vec3 c = position().add(0, 1.2, 0);
            Vfx.of(VfxKind.FLARE, c.add(0, 1.6, 0)).a(1.8f).color(GOLD).life(14).follow(this).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(7).b(1).color(GOLD).life(16).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, c).dir(forward()).a(5).b(0.6f).color(RED).life(12).send(level());
            Vfx.of(VfxKind.SPIRAL, position()).dir(new Vec3(0, 3, 0)).a(1.4f).b(3).color(GOLD).life(20).variant(Vfx.P_EMBER).send(level());
            Vfx.of(VfxKind.AURA, position()).a(1.2f).color(GOLD).life(60).follow(this).variant(Vfx.P_EMBER).send(level());
            Vfx.shake(level(), c, 0.3f, 20, 10);
            empower(160);
            for (LivingEntity e : enemiesNear(position(), 7)) {
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
                Vec3 push = e.position().subtract(position()).multiply(1, 0, 1).normalize().scale(0.8);
                e.push(push.x, 0.25, push.z);
                e.hurtMarked = true;
            }
            ServerPlayer owner = getOwnerPlayer();
            if (owner != null && owner.distanceToSqr(this) < 20 * 20) {
                owner.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 0));
                Vfx.of(VfxKind.AURA, owner.position()).a(0.8f).color(GOLD).life(30).follow(owner).variant(Vfx.P_EMBER).send(level());
            }
        }
    });
    /** The Troubadour's Lay: a song of the king's own making that mends wounds and lifts hearts. */
    private final ServantAction lay = act("skill2", 40).rooted().cooldown(600).onTick((t, tg) -> {
        if (t == 4) {
            sound(GWSounds.LUTE, 1.3f, 1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(3f).b(3).d(6).colors(GOLD, LIGHT).life(36).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 20) sound(GWSounds.LUTE, 1.1f, 1.19f);
        if (t >= 4 && t <= 36 && t % 3 == 0 && level() instanceof ServerLevel sl) {
            for (int i = 0; i < 2; i++) {
                Vec3 p = position().add(VfxMath.onArc(new Vec3(0, 1, 0), random.nextFloat() * 360).scale(0.6 + random.nextDouble() * 1.2));
                sl.sendParticles(ParticleTypes.NOTE, p.x, getY() + 1.4 + random.nextDouble() * 1.2, p.z, 0, random.nextInt(25) / 24.0, 0, 0, 1);
            }
            FxUtil.particle(level(), GWParticles.GLOW.get().opt(GOLD, 0.3f, 20), getX(), getY() + 1.2, getZ(), 2, 0.8, 0.6, 0.8, 0.02);
        }
        if (t >= 6 && t <= 36 && t % 6 == 0) {
            heal(2.5f);
            ServerPlayer owner = getOwnerPlayer();
            if (owner != null && owner.distanceToSqr(this) < 14 * 14) {
                owner.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
                FxUtil.particle(level(), GWParticles.GLOW.get().opt(GOLD, 0.25f, 16), owner.getX(), owner.getY() + 1, owner.getZ(), 3, 0.4, 0.6, 0.4, 0.02);
            }
        }
    });
    /** Crusader's Resolve: the shield is set and the king does not yield. */
    private final ServantAction resolve = act("skill3", 16).rooted().cooldown(260).onTick((t, tg) -> {
        if (t == 2) {
            resolveTicks = 90;
            sound(GWSounds.BARRIER, 1f, 1.2f);
            sound(GWSounds.CLANG, 0.9f, 0.6f);
            Vfx.of(VfxKind.CIRCLE, local(-0.3, 1.2, 1.0)).dir(forward()).a(1.2f).b(6).d(3).colors(GOLD, LIGHT).life(90).variant(Vfx.TEX_SUMMON).follow(this).send(level());
            Vfx.of(VfxKind.AURA, position()).a(1f).color(LIGHT).life(90).follow(this).variant(Vfx.P_GLOW).send(level());
        }
    });

    /** Charge at Jaffa: a handful of knights and their king break an army. */
    private final ServantAction jaffa = act("np", 90).cinematic().onTick(this::chargeAtJaffa);
    /** The Gifted Sword: the blade he once gave away, hurled like a falling star. */
    private final ServantAction giftedSword = act("np2", 60).rooted().cinematic().onTick(this::giftedSword);

    public RichardEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.RICHARD;
    }

    private void chargeAtJaffa(int t, @Nullable LivingEntity tg) {
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.richard", GOLD, RED, 80);
            speak("grailwar.speech.richard.np1");
            sound(GWSounds.WAR_HORN, 2f, 1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(4f).b(5).d(6).colors(GOLD, RED).life(30).variant(Vfx.TEX_SUMMON).send(level());
            trampled.clear();
        }
        if (t == 8) {
            Vfx.of(VfxKind.PILLAR, position()).a(0.8f).b(8).colors(GOLD, LIGHT).life(18).send(level());
            Vfx.flash(level(), position(), 0.35f, 30, 0xFFFFE8B0, 8);
            sound(GWSounds.NP_CHARGE, 1.6f, 1.2f);
        }
        if (t < 24 && tg != null) faceToward(tg.position());
        if (t == 22) {
            speak("grailwar.speech.richard.np2");
            Vec3 to = (tg != null ? tg.position() : position().add(forward().scale(10))).subtract(position());
            chargeDir = to.multiply(1, 0, 1).lengthSqr() < 1e-4 ? forward() : to.multiply(1, 0, 1).normalize();
            Vec3 side = chargeDir.cross(new Vec3(0, 1, 0));
            // the wedge: three ranks of knights behind and beside the king
            double[][] slots = {{1.8, 1.6}, {-1.8, 1.6}, {3.6, 3.2}, {-3.6, 3.2}, {5.4, 4.8}, {-5.4, 4.8}, {0, 4.2}};
            for (double[] s : slots) {
                Vec3 p = position().add(side.scale(s[0])).subtract(chargeDir.scale(s[1]));
                PhantomEntity.summon(this, PhantomEntity.KNIGHT, p, chargeDir, 0.78, 48, attackDamage() * 2.0f, GOLD).knock(1.2);
            }
            sound(GWSounds.GALLOP, 2.4f, 1f);
            sound(GWSounds.ROAR, 1.2f, 1.2f);
        }
        if (t == 34) sound(GWSounds.GALLOP, 2.2f, 0.95f);
        if (t >= 24 && t < 50) {
            setYRot((float) (Math.atan2(chargeDir.z, chargeDir.x) * 180 / Math.PI) - 90f);
            setYBodyRot(getYRot());
            setDeltaMovement(chargeDir.x * 0.72, getDeltaMovement().y, chargeDir.z * 0.72);
            hurtMarked = true;
            if (t % 2 == 0) FxUtil.particle(level(), GWParticles.SMOKE.get().opt(0xFFB8B0A0, 0.6f, 20, -0.004f, 0.94f, com.grailwar.particle.FxOptions.GROW | com.grailwar.particle.FxOptions.NO_COLLIDE | com.grailwar.particle.FxOptions.FADE_IN), getX(), getY() + 0.1, getZ(), 2, 0.3, 0.05, 0.3, 0.01);
            for (LivingEntity e : enemiesNear(position().add(0, 1, 0), 1.8)) {
                if (trampled.add(e.getUUID()) && strike(e, attackDamage() * 1.4f, npSource(), 1.0, true)) hitSpark(e, GOLD);
            }
            if (tg != null && tg.distanceToSqr(this) < 2.6 * 2.6 && t < 48) setDeltaMovement(0, getDeltaMovement().y, 0);
        }
        if (t == 50) setDeltaMovement(getDeltaMovement().multiply(0.1, 1, 0.1));
        if (t == 52) {
            sound(GWSounds.NP_RELEASE, 2f, 1.2f);
            sound(GWSounds.SWING_HEAVY, 1.6f, 0.8f);
            Vec3 c = position().add(0, 1.1, 0);
            VfxMath.slash(c, dirLocal(1, 0.1, 0.3), dirLocal(0, 0, 1), 220, 6.0f, GOLD, 0xFFFFFFFF, 14).send(level());
            VfxMath.slash(c.add(0, 0.3, 0), dirLocal(1, 0.3, 0.3), dirLocal(0, 0.15, 1), 200, 5.2f, RED, 0xFFFFE0A0, 12).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(9).b(1).color(GOLD).life(18).variant(1).send(level());
            Vfx.flash(level(), c, 0.6f, 40, 0xFFFFE8B0, 12);
            Vfx.shake(level(), c, 0.9f, 40, 16);
            for (LivingEntity e : enemiesInArc(6.0, 110, 3.0)) {
                if (strike(e, attackDamage() * 4.0f, npSource(), 1.8, true)) hitSpark(e, GOLD);
            }
        }
        if (t == 70) {
            Vfx.of(VfxKind.FLARE, position().add(0, 3.2, 0)).a(3f).color(GOLD).life(16).follow(this).send(level());
            sound(GWSounds.SHING, 1.2f, 1.1f);
        }
    }

    private void giftedSword(int t, @Nullable LivingEntity tg) {
        Vec3 hand = position().add(0, 3.0, 0);
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.richard.sword", GOLD, LIGHT, 58);
            speak("grailwar.speech.richard.np3");
            sound(GWSounds.NP_CHARGE, 2f, 1f);
        }
        if (t == 4) sound(GWSounds.HOLY_CHOIR, 1.4f, 1.1f);
        if (t >= 2 && t < 26) {
            if (tg != null) faceToward(tg.position());
            if (t % 2 == 0) Vfx.of(VfxKind.GATHER, hand).a(3.5f).b(2).color(t % 4 == 0 ? GOLD : LIGHT).life(8).variant(Vfx.P_GLOW).send(level());
            if (t % 6 == 0) Vfx.flare(level(), hand, 1.4f + t * 0.06f, GOLD, 8);
        }
        if (t == 26) swordAt = tg != null ? tg.position() : position().add(forward().scale(18));
        if (t == 28) {
            Vec3 o = local(-0.3, 2.2, 0.6);
            Vec3 d = swordAt.add(0, 1, 0).subtract(o);
            sound(GWSounds.WHOOSH, 1.6f, 0.6f);
            sound(GWSounds.SHING, 1.4f, 0.8f);
            Vfx.of(VfxKind.BEAM, o).dir(d).a(0.55f).b(5).c(6).colors(GOLD, 0xFFFFFFFF).life(9).variant(0).range(120).send(level());
            Vfx.of(VfxKind.SPIRAL, o).dir(d).a(0.5f).b(5).color(LIGHT).life(10).variant(Vfx.P_SPARK).range(100).send(level());
        }
        if (t == 33) {
            Vec3 c = swordAt;
            sound(GWSounds.NP_RELEASE, 2.2f, 1.3f);
            sound(GWSounds.BIG_IMPACT, 2f, 0.9f);
            Vfx.of(VfxKind.PILLAR, c).a(2.0f).b(18).colors(GOLD, 0xFFFFFFFF).life(24).range(120).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, c.add(0, 0.2, 0)).a(8).b(1).color(GOLD).life(18).variant(1).range(120).send(level());
            Vfx.of(VfxKind.GROUND_CRACK, c.add(0, 0.04, 0)).a(4.5f).color(GOLD).life(70).send(level());
            Vfx.of(VfxKind.FLARE, c.add(0, 1.2, 0)).a(5f).color(LIGHT).life(12).range(120).send(level());
            Vfx.burst(level(), c.add(0, 0.6, 0), Vfx.P_SPARK, 40, 0.6f, 0.2f, GOLD, 20);
            Vfx.flash(level(), c, 0.65f, 48, 0xFFFFF0C8, 14);
            Vfx.shake(level(), c, 1.0f, 48, 18);
            for (LivingEntity e : enemiesNear(c, 4.6)) {
                if (strike(e, attackDamage() * 4.6f, npSource(), 1.4, true)) hitSpark(e, GOLD);
            }
            carve(c, 2.2, 30);
        }
        if (t == 40) {
            Vec3 o = swordAt.add(0, 1, 0);
            Vfx.of(VfxKind.BEAM, o).dir(local(-0.3, 2.2, 0.6).subtract(o)).a(0.35f).b(6).c(6).colors(GOLD, 0xFFFFFFFF).life(8).variant(0).range(120).send(level());
        }
        if (t == 48) {
            sound(GWSounds.SHING, 1.2f, 1.2f);
            Vfx.flare(level(), local(-0.4, 1.6, 0.4), 1.8f, GOLD, 6);
        }
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        if (resolveTicks > 0) resolveTicks--;
        if (lionheartCd > 0) lionheartCd--;
        // Lionheart: at the brink, the king's courage blazes up
        if (lionheartCd == 0 && getHealth() < getMaxHealth() * 0.3f && isAlive()) {
            lionheartCd = 1200;
            empower(140);
            heal(getMaxHealth() * 0.1f);
            sound(GWSounds.ROAR, 1.4f, 0.8f);
            Vfx.of(VfxKind.FLARE, position().add(0, 1.4, 0)).a(3f).color(GOLD).life(14).follow(this).send(level());
            Vfx.of(VfxKind.AURA, position()).a(1.2f).color(RED).life(80).follow(this).variant(Vfx.P_EMBER).send(level());
        }
    }

    @Override
    public double preferredRange() {
        return 3.2;
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (getHealth() < getMaxHealth() * 0.55f && ready(lay) && random.nextInt(8) == 0) return lay;
        if (dist < 7 && ready(roar) && random.nextInt(12) == 0) return roar;
        if (dist < 5 && ready(resolve) && hurtTime > 0) return resolve;
        if (dist <= 4.2 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 30;
            int c = combo++ % 4;
            return c == 0 ? cutDown : c == 1 ? sweep : c == 2 ? cutDown : bashChop;
        }
        return null;
    }

    @Override
    protected ServantAction noblePhantasm(@Nullable LivingEntity target) {
        if (target == null) return jaffa;
        return distanceTo(target) > 14 ? giftedSword : jaffa;
    }

    @Override
    protected float modifyIncomingDamage(DamageSource src, float amount) {
        if (resolveTicks > 0) {
            Vec3 s = local(-0.3, 1.2, 0.9);
            Vfx.flare(level(), s, 1.4f, GOLD, 4);
            Vfx.burst(level(), s, Vfx.P_SPARK, 6, 0.3f, 0.12f, LIGHT, 6);
            sound(GWSounds.CLANG, 0.8f, 1.3f);
            return amount * 0.3f;
        }
        return amount;
    }
}
