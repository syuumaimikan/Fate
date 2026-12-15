package com.grailwar.combat;

import com.grailwar.vfx.Vfx;
import com.grailwar.entity.master.MasterEntity;
import com.grailwar.entity.master.RivalMasterEntity;
import com.grailwar.entity.proj.GateWeaponEntity;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.registry.GWSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Shots that meet in the air cancel each other: a Gandr against a Gandr, the Gate's treasures against projected
 * blades, a Black Key against a magic bullet. When one is far stronger it flies on through, spent by what it broke;
 * when they are close, both burst where they met.
 */
public final class ProjectileClash {
    private ProjectileClash() {}

    /** A shot that can meet another in the air. */
    public interface Clashing {
        /** How much this shot can break before it is spent; 0 while it is not flying (a gate still opening). */
        float clashWeight();

        /** Radius of the shot for meeting another. */
        double clashRadius();

        /** Spends this share (0..1) of the shot's weight on what it broke. False when nothing is left of it. */
        boolean clashSpend(float share);

        /** The shot breaks apart at this point. */
        void clashBreak(Vec3 at);

        int clashColor();

        /** Steel rather than spell: it rings when it meets something. */
        default boolean clashMetal() {
            return false;
        }
    }

    /** Shots broken in the air since the game started; the tests read it. */
    public static int count;

    /** Within this share of each other two shots break together. */
    private static final float EVEN = 0.2f;

    /**
     * Checks the path a shot is about to fly for an enemy shot, and settles the meeting. Called by each shot on the
     * server before it moves; true when this shot was broken and must stop.
     */
    public static boolean sweep(Projectile self, Vec3 from, Vec3 to) {
        if (!(self instanceof Clashing me) || me.clashWeight() <= 0 || self.level().isClientSide) return false;
        Entity owner = self.getOwner();
        if (owner == null) return false;
        AABB box = new AABB(from, to).inflate(3.0);
        for (Projectile other : self.level().getEntitiesOfClass(Projectile.class, box, e -> e != self && !e.isRemoved())) {
            if (!(other instanceof Clashing them) || them.clashWeight() <= 0) continue;
            if (!opposed(owner, other.getOwner())) continue;
            Vec3 o0 = new Vec3(other.xo, other.yo, other.zo);
            Vec3 o1 = other.position().add(other.getDeltaMovement());
            Vec3[] near = closest(from, to, o0, o1);
            double reach = me.clashRadius() + them.clashRadius();
            if (near[0].distanceToSqr(near[1]) > reach * reach) continue;
            Vec3 at = near[0].add(near[1]).scale(0.5);
            if (!settle(self, other, at)) return true;
        }
        return false;
    }

    /** Settles one meeting; true while the first shot still flies. */
    public static boolean settle(Projectile a, Projectile b, Vec3 at) {
        Clashing ca = (Clashing) a, cb = (Clashing) b;
        float wa = ca.clashWeight(), wb = cb.clashWeight();
        boolean aLives = false, bLives = false;
        if (Math.abs(wa - wb) > EVEN * Math.max(wa, wb)) {
            if (wa > wb) aLives = ca.clashSpend(wb / wa);
            else bLives = cb.clashSpend(wa / wb);
        }
        count++;
        burst(a, ca, cb, at, Math.max(wa, wb));
        if (!aLives) ca.clashBreak(at);
        if (!bLives) cb.clashBreak(at);
        return aLives;
    }

    private static void burst(Projectile a, Clashing ca, Clashing cb, Vec3 at, float weight) {
        var level = a.level();
        float size = (float) Math.min(1.6, 0.5 + weight / 30.0);
        Vfx.burst(level, at, Vfx.P_SPARK, 10 + (int) (size * 8), 0.34f * size, 0.12f, ca.clashColor(), 12);
        Vfx.burst(level, at, Vfx.P_SPARK, 10 + (int) (size * 8), 0.34f * size, 0.12f, cb.clashColor(), 12);
        Vfx.burst(level, at, Vfx.P_GLOW, 6, 0.08f, 0.3f * size, 0xFFFFF4E0, 8);
        Vfx.shockwave(level, at, 1.6f * size, 0xB0FFF0D8, 10, false);
        boolean metal = ca.clashMetal() || cb.clashMetal();
        level.playSound(null, at.x, at.y, at.z, metal ? GWSounds.CLANG.get() : GWSounds.SHATTER.get(), SoundSource.HOSTILE,
                0.8f + size * 0.3f, metal ? 1.1f + a.getRandom().nextFloat() * 0.3f : 1.4f + a.getRandom().nextFloat() * 0.2f);
    }

    /** Whether two shooters are on opposite sides: only enemies' shots meet. */
    public static boolean opposed(@Nullable Entity a, @Nullable Entity b) {
        if (a == null || b == null || a == b) return false;
        return against(a, b) || against(b, a);
    }

    private static boolean against(Entity x, Entity y) {
        if (x instanceof RivalMasterEntity rm) return rm.isFoe(y);
        if (x instanceof ServantEntity s) return s.isHostileTo(y);
        if (x instanceof MasterEntity m) return m.isHostileTo(y);
        if (x instanceof Player p && y instanceof Player q) return p.canHarmPlayer(q);
        if (x instanceof Mob m) return m.getTarget() == y;
        return false;
    }

    /** Closest points between two segments. */
    static Vec3[] closest(Vec3 p1, Vec3 q1, Vec3 p2, Vec3 q2) {
        Vec3 d1 = q1.subtract(p1), d2 = q2.subtract(p2), r = p1.subtract(p2);
        double a = d1.lengthSqr(), e = d2.lengthSqr(), f = d2.dot(r);
        double s, t;
        if (a < 1.0E-8 && e < 1.0E-8) return new Vec3[]{p1, p2};
        if (a < 1.0E-8) {
            s = 0;
            t = clamp(f / e);
        } else {
            double c = d1.dot(r);
            if (e < 1.0E-8) {
                t = 0;
                s = clamp(-c / a);
            } else {
                double b = d1.dot(d2), denom = a * e - b * b;
                s = denom > 1.0E-8 ? clamp((b * f - c * e) / denom) : 0;
                t = (b * s + f) / e;
                if (t < 0) {
                    t = 0;
                    s = clamp(-c / a);
                } else if (t > 1) {
                    t = 1;
                    s = clamp((b - c) / a);
                }
            }
        }
        return new Vec3[]{p1.add(d1.scale(s)), p2.add(d2.scale(t))};
    }

    private static double clamp(double v) {
        return v < 0 ? 0 : v > 1 ? 1 : v;
    }

    // ================================================================== shooting shots down

    /** Shots someone has already sent a blade after, so a second guard does not waste one: shot id to game time. */
    private static final Map<UUID, Long> CLAIMED = new HashMap<>();
    private static final Map<UUID, Long> NEXT_GUARD = new HashMap<>();

    /** Heavier than this, a shot is not worth shooting at: a thrown Noble Phantasm goes where it is going. */
    private static final float TOO_HEAVY = 60;

    /**
     * Servants who answer shots with shots. The King of Heroes opens a gate behind his shoulder and fires a treasure
     * at anything aimed at him or his Master; the Archer of the red cloak projects a blade for it.
     */
    public static void guard(ServantEntity s) {
        int style = s.interceptStyle();
        if (style < 0 || s.tickCount % 2 != 0 || !s.isAlive() || s.isNoAi() || s.isPossessed()) return;
        long now = s.level().getGameTime();
        Long next = NEXT_GUARD.get(s.getUUID());
        if (next != null && next > now) return;
        if ((now & 255) == 0) CLAIMED.values().removeIf(t -> t < now);
        LivingEntity ward = s.getOwnerPlayer();
        Projectile threat = null;
        double best = Double.MAX_VALUE;
        AABB box = s.getBoundingBox().inflate(18);
        for (Projectile p : s.level().getEntitiesOfClass(Projectile.class, box, e -> e instanceof Clashing && !e.isRemoved())) {
            Clashing c = (Clashing) p;
            float w = c.clashWeight();
            if (w <= 0 || w > TOO_HEAVY || CLAIMED.containsKey(p.getUUID())) continue;
            Entity shooter = p.getOwner();
            if (shooter == null || !opposed(shooter, s)) continue;
            double d = Math.min(approach(p, s), ward != null && ward.distanceToSqr(s) < 24 * 24 ? approach(p, ward) : Double.MAX_VALUE);
            if (d < best) {
                best = d;
                threat = p;
            }
        }
        if (threat == null) return;
        CLAIMED.put(threat.getUUID(), now + 60);
        NEXT_GUARD.put(s.getUUID(), now + (style == 0 ? 3 : 5));
        Vec3 facing = threat.position().subtract(s.position()).multiply(1, 0, 1);
        Vec3 dir = facing.lengthSqr() > 1.0E-4 ? facing.normalize() : s.getLookAngle();
        Vec3 side = new Vec3(dir.z, 0, -dir.x);
        double lean = (s.getRandom().nextDouble() - 0.5) * 2.6;
        Vec3 origin = s.position().add(0, 2.1 + s.getRandom().nextDouble() * 0.9, 0).subtract(dir.scale(0.5)).add(side.scale(lean));
        float weight = ((Clashing) threat).clashWeight();
        int model = s.getRandom().nextInt(GateWeaponEntity.WEAPON_TYPES);
        GateWeaponEntity blade = new GateWeaponEntity(s.level(), s, model, Math.max(weight * 1.4f, 6f), null, 3);
        if (style == 1) blade.setProjected();
        blade.setPos(origin);
        blade.chase(threat);
        blade.aimAt(threat.position());
        s.level().addFreshEntity(blade);
    }

    /**
     * How close a shot comes to someone if it flies on as it is: squared distance at the nearest point, or no threat
     * at all when it flies away or would take more than a second to arrive.
     */
    private static double approach(Projectile p, LivingEntity who) {
        Vec3 v = p.getDeltaMovement();
        double speed2 = v.lengthSqr();
        if (speed2 < 0.04) return Double.MAX_VALUE;
        Vec3 to = who.getBoundingBox().getCenter().subtract(p.position());
        double t = to.dot(v) / speed2;
        if (t < 2 || t > 20) return Double.MAX_VALUE;
        double miss = to.subtract(v.scale(t)).lengthSqr();
        return miss < 3.0 * 3.0 ? miss : Double.MAX_VALUE;
    }
}
