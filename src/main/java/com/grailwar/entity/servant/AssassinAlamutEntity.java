package com.grailwar.entity.servant;

import com.grailwar.entity.servant.ServantAction;
import com.grailwar.core.ServantType;
import com.grailwar.registry.GWSounds;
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

/**
 * Assassin — a nameless devotee of the mountain fortress of Alamut. White as the eagle, quiet as the dark between two
 * heartbeats; twin curved daggers, knives that fly, and a dive from on high that ends a war in one stroke.
 */
public class AssassinAlamutEntity extends ServantEntity {
    public static final int GOLD = 0xFFE0A830, WHITE = 0xFFF4EEDC, STEEL = 0xFFD8DCE4, SHADOW = 0xFF1A1418, BLOOD = 0xFFC02028;

    private int combo;
    private int comboTimer;
    private int stealthTicks;
    private Vec3 diveFrom = Vec3.ZERO;
    private Vec3 diveTo = Vec3.ZERO;

    private final ServantAction cut = act("attack1", 10).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 2) sound(GWSounds.SWING, 0.9f, 1.4f);
        if (t == 4) blade(3.0, 90, 0.9f, new Vec3(0.9, 0.4, 0.2), 150);
    });
    private final ServantAction twin = act("attack2", 12).rooted().cooldown(3).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 2 || t == 6) sound(GWSounds.SWING, 0.9f, 1.5f);
        if (t == 4) blade(3.0, 80, 0.7f, new Vec3(1, -0.3, 0.2), 140);
        if (t == 7) blade(3.0, 80, 0.8f, new Vec3(-1, 0.3, 0.2), 140);
    });
    /** Three knives from the bandolier, fanned. */
    private final ServantAction knives = act("attack3", 14).rooted().cooldown(30).cooldownKey("knives").onTick((t, tg) -> {
        if (tg != null) faceToward(tg.position());
        if (t == 7) {
            Vec3 o = local(0.3, 1.4, 0.6);
            Vec3 at = tg != null ? tg.position().add(0, tg.getBbHeight() * 0.6, 0) : o.add(forward().scale(14));
            sound(GWSounds.WHOOSH, 1f, 1.8f);
            for (int i = -1; i <= 1; i++) {
                Vec3 d = at.subtract(o).yRot((float) Math.toRadians(i * 8));
                Vec3 end = o.add(d.normalize().scale(Math.max(d.length() + 3, 16)));
                Vfx.of(VfxKind.BEAM, o).dir(end.subtract(o)).a(0.08f).b(3).c(2).colors(STEEL, 0xFFFFFFFF).life(5).variant(0).range(80).send(level());
                for (LivingEntity e : enemiesInCapsule(o, end, 0.7)) {
                    if (strike(e, backstab(attackDamage() * 0.6f), meleeSource(), 0.2, false)) {
                        e.addEffect(new MobEffectInstance(MobEffects.POISON, 40, 0));
                        Vfx.burst(level(), e.position().add(0, e.getBbHeight() * 0.6, 0), Vfx.P_SPARK, 5, 0.25f, 0.1f, STEEL, 8);
                    }
                    break;
                }
            }
        }
    });
    /** The Eagle's Dive: up onto the wind, and down like a stooping falcon. */
    private final ServantAction dive = act("skill1", 26).cooldown(150).freeFacing().noGravity().onTick((t, tg) -> {
        if (tg != null) faceToward(tg.position());
        if (t == 0) setDeltaMovement(0, 0, 0);
        if (t == 4) {
            Vec3 at = tg != null ? tg.position() : position().add(forward().scale(6));
            diveTo = at;
            diveFrom = at.add(forward().scale(-2.5)).add(0, 7, 0);
            sound(GWSounds.WINGS, 1.2f, 1.3f);
            Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_FEATHER, 16, 0.3f, 0.4f, WHITE, 24);
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(2.6f).b(1).color(WHITE).life(10).send(level());
            blinkTo(diveFrom);
            Vfx.burst(level(), diveFrom.add(0, 1, 0), Vfx.P_FEATHER, 16, 0.3f, 0.4f, WHITE, 24);
        }
        if (t > 4 && t < 12) setDeltaMovement(0, 0, 0);
        if (t == 11) sound(GWSounds.DIVE, 1.2f, 1.2f);
        if (t >= 12 && t <= 16) {
            double s = (t - 12) / 4.0;
            Vec3 p = diveFrom.lerp(diveTo, s * s);
            setPos(p.x, p.y, p.z);
            setDeltaMovement(0, 0, 0);
            Vfx.burst(level(), p.add(0, 1, 0), Vfx.P_FEATHER, 3, 0.1f, 0.2f, WHITE, 16);
        }
        if (t == 16) {
            sound(GWSounds.IMPACT, 1.4f, 1.2f);
            sound(GWSounds.SHING, 1.2f, 1.3f);
            Vec3 c = position().add(0, 1, 0);
            VfxMath.slash(c, dirLocal(1, 1, 0.2), dirLocal(0, 0, 1), 180, 2.6f, GOLD, 0xFFFFFFFF, 10).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.15, 0)).a(4).b(1).color(WHITE).life(12).send(level());
            Vfx.burst(level(), c, Vfx.P_FEATHER, 20, 0.5f, 0.3f, WHITE, 26);
            Vfx.shake(level(), c, 0.5f, 20, 8);
            for (LivingEntity e : enemiesNear(c, 2.6)) {
                if (strike(e, backstab(attackDamage() * 2.4f), meleeSource(), 0.8, true)) hitSpark(e, GOLD);
            }
        }
    });
    /** Vanish: a breath of smoke, and she is somewhere else — behind you. */
    private final ServantAction vanish = act("skill2", 16).rooted().cooldown(240).freeFacing().onTick((t, tg) -> {
        if (t == 4) {
            sound(GWSounds.TELEPORT, 1f, 1.4f);
            Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_SMOKE, 10, 0.2f, 0.4f, 0xFF6A6268, 20);
            setFlag(F_STEALTH, true);
            stealthTicks = 90;
            if (tg != null) {
                Vec3 back = tg.getLookAngle().multiply(1, 0, 1);
                back = back.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : back.normalize();
                Vec3 p = groundAt(tg.getX() - back.x * 1.6, tg.getZ() - back.z * 1.6, tg.getY());
                blinkTo(p);
                faceToward(tg.position());
            }
            Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_SMOKE, 6, 0.15f, 0.35f, 0xFF6A6268, 16);
        }
    });
    /** Smoke of Alamut: a bomb of choking smoke, and a leap back out of it. */
    private final ServantAction smoke = act("skill3", 14).rooted().cooldown(260).onTick((t, tg) -> {
        if (t == 4) {
            sound(GWSounds.WIND_BURST, 1.2f, 0.7f);
            Vec3 c = position().add(0, 0.6, 0);
            Vfx.burst(level(), c, Vfx.P_SMOKE, 22, 0.3f, 0.9f, 0xFF6A6468, 34);
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(4.5f).b(1).color(0xFFB8B0A8).life(12).send(level());
            for (LivingEntity e : enemiesNear(c, 4.5)) {
                e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 70, 0));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 1));
            }
        }
        if (t == 6) {
            Vec3 back = forward().scale(-0.9);
            setDeltaMovement(back.x, 0.45, back.z);
            hurtMarked = true;
        }
    });
    /** Eagle's Nest: the fortress opens in the dark and its devotees fall on the foe from every side. */
    private final ServantAction eaglesNest = act("np", 100).rooted().cinematic().noGravity().freeFacing().onTick(this::eaglesNest);

    public AssassinAlamutEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.ASSASSIN_ALAMUT;
    }

    /** Strikes from hiding cut deeper; the first blow breaks the stealth. */
    private float backstab(float dmg) {
        if (stealthTicks > 0) {
            stealthTicks = 0;
            setFlag(F_STEALTH, false);
            Vfx.flare(level(), position().add(0, 1.2, 0), 1.6f, BLOOD, 6);
            return dmg * 1.7f;
        }
        return dmg;
    }

    private void blade(double range, double half, float mul, Vec3 s, float arc) {
        Vec3 c = position().add(0, 1.1, 0);
        VfxMath.slash(c, dirLocal(s.x, s.y, s.z), dirLocal(0, 0, 1), arc, (float) range * 0.85f, STEEL, 0xFFFFFFFF, 7).send(level());
        for (LivingEntity e : enemiesInArc(range, half, 2.4)) {
            if (strike(e, backstab(attackDamage() * mul), meleeSource(), 0.4, false)) hitSpark(e, GOLD);
        }
    }

    private void eaglesNest(int t, @Nullable LivingEntity tg) {
        Vec3 c = tg != null && tg.isAlive() ? tg.position() : position().add(forward().scale(5));
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.assassin_alamut", GOLD, WHITE, 100);
            speak("grailwar.speech.assassin_alamut.np1");
            sound(GWSounds.NP_CHARGE, 1.4f, 1.3f);
            setDeltaMovement(0, 0, 0);
        }
        if (t == 6) {
            sound(GWSounds.GATE_OPEN, 1.2f, 1.4f);
            Vfx.of(VfxKind.CIRCLE, c.add(0, 0.05, 0)).a(6f).b(4).d(6).colors(GOLD, SHADOW).life(84).variant(Vfx.TEX_RUNE).send(level());
            // the fortress rising in the dark: towers of pale light in a ring
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI / 3;
                Vec3 p = groundAt(c.x + Math.cos(a) * 6.5, c.z + Math.sin(a) * 6.5, c.y);
                Vfx.of(VfxKind.PILLAR, p).a(0.7f).b(9).colors(GOLD, WHITE).life(80).send(level());
            }
            Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_SMOKE, 10, 0.2f, 0.4f, 0xFF6A6268, 20);
            setFlag(F_STEALTH, true);
        }
        // nine devotees: each a blink to a point around the foe and a cut straight through
        if (t >= 14 && t <= 54 && (t - 14) % 5 == 0) {
            int i = (t - 14) / 5;
            double a = i * 2.4;
            Vec3 from = groundAt(c.x + Math.cos(a) * 3, c.z + Math.sin(a) * 3, c.y);
            Vec3 to = groundAt(c.x - Math.cos(a) * 3, c.z - Math.sin(a) * 3, c.y);
            blinkTo(from);
            faceToward(c);
            Vec3 mid = c.add(0, 1.0, 0);
            Vfx.of(VfxKind.BEAM, from.add(0, 1, 0)).dir(to.subtract(from)).a(0.18f).b(3).colors(GOLD, 0xFFFFFFFF).life(6).variant(0).send(level());
            Vfx.slash(level(), mid, to.subtract(from).normalize(), 1.6f, 160, random.nextFloat() * 360, i % 2 == 0 ? GOLD : STEEL, 0xFFFFFFFF, 7);
            Vfx.burst(level(), mid, Vfx.P_FEATHER, 6, 0.3f, 0.2f, WHITE, 18);
            sound(GWSounds.SHING, 1f, 1.2f + i * 0.05f);
            for (LivingEntity e : enemiesNear(mid, 2.0)) {
                e.invulnerableTime = 0;
                if (strike(e, attackDamage() * 0.55f, npSource(), 0.1, true)) hitSpark(e, GOLD);
            }
            blinkTo(to);
            setDeltaMovement(0, 0, 0);
        }
        if (t == 58) {
            speak("grailwar.speech.assassin_alamut.np2");
            diveTo = c;
            diveFrom = c.add(0, 8, 0);
            blinkTo(diveFrom);
            setFlag(F_STEALTH, false);
            sound(GWSounds.WINGS, 1.6f, 1.1f);
            Vfx.burst(level(), diveFrom.add(0, 1, 0), Vfx.P_FEATHER, 30, 0.5f, 0.4f, WHITE, 30);
            Vfx.of(VfxKind.FLARE, diveFrom.add(0, 1, 0)).a(3f).color(GOLD).life(14).send(level());
        }
        if (t > 58 && t < 68) {
            setDeltaMovement(0, 0, 0);
            setPos(diveFrom.x, diveFrom.y, diveFrom.z);
            faceToward(c);
        }
        if (t == 66) sound(GWSounds.DIVE, 1.6f, 1f);
        if (t >= 68 && t <= 72) {
            double s = (t - 68) / 4.0;
            Vec3 p = diveFrom.lerp(diveTo, s * s);
            setPos(p.x, p.y, p.z);
            setDeltaMovement(0, 0, 0);
            Vfx.burst(level(), p.add(0, 1, 0), Vfx.P_FEATHER, 4, 0.1f, 0.2f, WHITE, 18);
        }
        if (t == 72) {
            Vec3 m = position().add(0, 1, 0);
            sound(GWSounds.NP_RELEASE, 2f, 1.4f);
            sound(GWSounds.BIG_IMPACT, 1.8f, 1.2f);
            Vfx.slash(level(), m, new Vec3(1, 0, 0), 3.2f, 200, 45, GOLD, 0xFFFFFFFF, 14);
            Vfx.slash(level(), m, new Vec3(0, 0, 1), 3.2f, 200, -45, WHITE, 0xFFFFFFFF, 14);
            Vfx.of(VfxKind.FLARE, m).a(4.5f).color(GOLD).life(14).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.15, 0)).a(8).b(1).color(GOLD).life(16).send(level());
            Vfx.of(VfxKind.GROUND_CRACK, position().add(0, 0.04, 0)).a(3.5f).color(GOLD).life(60).send(level());
            Vfx.burst(level(), m, Vfx.P_FEATHER, 50, 0.8f, 0.4f, WHITE, 40);
            Vfx.flash(level(), m, 0.4f, 40, 0xFFFFF0D0, 10);
            Vfx.shake(level(), m, 1.0f, 40, 16);
            for (LivingEntity e : enemiesNear(m, 3.5)) {
                e.invulnerableTime = 0;
                if (strike(e, attackDamage() * 3.4f, npSource(), 1.2, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 1));
                    hitSpark(e, BLOOD);
                }
            }
        }
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        if (stealthTicks > 0 && --stealthTicks == 0) setFlag(F_STEALTH, false);
    }

    @Override
    public double preferredRange() {
        return 2.6;
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist > 6 && dist < 16 && ready(dive) && random.nextInt(6) == 0) return dive;
        if (dist > 5 && dist < 18 && ready(vanish) && random.nextInt(10) == 0) return vanish;
        if (dist < 3.5 && hurtTime > 0 && ready(smoke)) return smoke;
        if (dist > 4 && dist < 14 && ready(knives) && random.nextInt(4) == 0) return knives;
        if (dist <= 3.4 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 24;
            return combo++ % 3 == 2 ? twin : cut;
        }
        return null;
    }

    @Override
    protected ServantAction noblePhantasm(@Nullable LivingEntity target) {
        return eaglesNest;
    }

    @Override
    protected float modifyIncomingDamage(DamageSource src, float amount) {
        // presence concealment: a blow that lands on her while hidden glances off the shadow
        return stealthTicks > 0 ? amount * 0.6f : amount;
    }
}
