package com.grailwar.entity.servant;

import com.grailwar.core.ServantClass;
import com.grailwar.core.Stance;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * The moves every Servant shares between its own techniques, so a fight reads like one: a flash step across the
 * field, a side hop away from a shot or a blade, a leap that comes down weapon-first, and the launcher that carries
 * the enemy into the air for a combo and slams them back into the ground.
 */
final class Maneuvers {
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private Maneuvers() {}

    /** E..EX (with +) as a number: E=1, D=2, C=3, B=4, A=5, EX=7; a plus adds half. */
    static float rank(String r) {
        if (r == null || r.isEmpty()) return 3;
        float base = r.startsWith("EX") ? 7 : switch (r.charAt(0)) {
            case 'A' -> 5;
            case 'B' -> 4;
            case 'C' -> 3;
            case 'D' -> 2;
            case 'E' -> 1;
            default -> 3;
        };
        return base + (r.contains("+") ? 0.5f : 0);
    }

    static float agility(ServantEntity s) {
        String[] r = s.servantType().ranks;
        return r.length > 2 ? rank(r[2]) : 3;
    }

    static float strength(ServantEntity s) {
        String[] r = s.servantType().ranks;
        return r.length > 0 ? rank(r[0]) : 3;
    }

    static boolean fightsAtRange(ServantEntity s) {
        return s.isRanged() || s.servantType().servantClass == ServantClass.ARCHER || s.servantType().servantClass == ServantClass.CASTER;
    }

    // ================================================================== choosing
    /** A move between techniques, or null to let the Servant's own kit decide. */
    @Nullable
    static ServantAction choose(ServantEntity s, LivingEntity target, double dist) {
        if (s.isPossessed() || (s.isContracted() && s.stance() == Stance.HOLD)) return null;
        var r = s.getRandom();
        if (!fightsAtRange(s)) {
            if (dist < 3.2 && s.ready(s.airRaidAction) && s.struckRecently(target, 30) && liftable(target) && r.nextInt(4) == 0) {
                return s.airRaidAction;
            }
            // a foe knocked flying is run down before it lands
            if (dist >= 3.5 && dist <= 16 && s.ready(s.pursuitAction) && s.struckRecently(target, 14) && agility(s) >= 3.5f
                    && flung(target) && liftable(target) && r.nextInt(2) == 0) {
                return s.pursuitAction;
            }
            // two blades at the edge of each other's reach: they circle and read one another before the first cut
            if (dist >= 4 && dist <= 9 && target instanceof ServantEntity foe && !fightsAtRange(foe) && s.onGround()
                    && s.ready(s.standoffAction) && foe.currentAction() == null && r.nextInt(6) == 0) {
                return s.standoffAction;
            }
            if (dist >= 6 && dist <= 13 && s.onGround() && s.ready(s.leapAction) && s.hasLineOfSight(target) && r.nextInt(3) == 0) {
                return s.leapAction;
            }
            if (dist >= s.preferredRange() + 2.5 && dist <= 18 && s.ready(s.dashAction) && s.hasLineOfSight(target)) {
                s.maneuverRetreat = false;
                return s.dashAction;
            }
        } else if (dist < s.preferredRange() * 0.45 && s.ready(s.dashAction) && r.nextInt(3) == 0) {
            // a ranged Servant caught close opens the distance again in one bound
            s.maneuverRetreat = true;
            return s.dashAction;
        }
        return null;
    }

    /** Off its feet or sliding away from a blow. */
    static boolean flung(LivingEntity t) {
        return !t.onGround() || t.getDeltaMovement().horizontalDistanceSqr() > 0.25;
    }

    static boolean liftable(LivingEntity t) {
        if (t.getBbHeight() > 3.2 || t.isPassenger() || t.isVehicle()) return false;
        return !(t instanceof ServantEntity se) || !se.isCinematic();
    }

    // ================================================================== reacting
    /** Looks for a shot or a blade about to land and, if quick enough, hops out of its way. */
    static void react(ServantEntity s) {
        if (s.riposteFoe != null) {
            // the blow has been slipped and the feet are set: answer it at once
            LivingEntity foe = s.riposteFoe;
            s.riposteFoe = null;
            if (s.currentAction() == null && foe.isAlive()) s.startAction(s.riposteAction, foe);
            return;
        }
        if (s.tickCount % 2 != 0 || s.isPossessed() || s.isNoAi() || s.isSceneActor() || s.isCinematic()
                || s.cooldowns.getInt("evade") > 0) return;
        if (s.isContracted() && s.stance() == Stance.PASSIVE) return;
        // a basic swing still winding up can be abandoned; anything further along is committed
        ServantAction cur = s.currentAction();
        if (cur != null && !(ServantEntity.isBasic(cur) && s.actionTick() <= 2)) return;
        Vec3 threat = incoming(s);
        if (threat == null) return;
        // the quicker the Servant, the likelier it moves before the blow arrives
        float chance = 0.1f + agility(s) * 0.07f;
        if (s.getRandom().nextFloat() > chance) {
            s.cooldowns.put("evade", 12);
            return;
        }
        Vec3 side = threat.cross(UP);
        side = side.lengthSqr() < 1e-4 ? s.dirLocal(1, 0, 0) : side.normalize();
        if (s.getRandom().nextBoolean()) side = side.scale(-1);
        if (!clear(s, side)) side = side.scale(-1);
        if (!clear(s, side)) side = threat.multiply(1, 0, 1).normalize();
        s.maneuverVec = side;
        if (cur != null) s.endAction();
        s.startAction(s.evadeAction, s.getTarget());
    }

    /** The direction of the nearest blow about to land on {@code s}, or null. */
    @Nullable
    private static Vec3 incoming(ServantEntity s) {
        Vec3 me = s.getBoundingBox().getCenter();
        AABB box = s.getBoundingBox().inflate(10);
        for (Projectile p : s.level().getEntitiesOfClass(Projectile.class, box)) {
            Entity owner = p.getOwner();
            if (owner == s || owner == null || !s.isHostileTo(owner) || !s.evaluate(p.getId())) continue;
            Vec3 v = p.getDeltaMovement();
            double speed2 = v.lengthSqr();
            if (speed2 < 0.04) continue;
            Vec3 rel = me.subtract(p.position());
            double t = rel.dot(v) / speed2;
            if (t <= 0 || t > 9) continue;
            if (rel.subtract(v.scale(t)).lengthSqr() < 1.6 * 1.6) return v.normalize();
        }
        // a hostile Servant winding up a blow at arm's length
        for (ServantEntity foe : s.level().getEntitiesOfClass(ServantEntity.class, s.getBoundingBox().inflate(4.5))) {
            ServantAction a = foe.currentAction();
            if (foe == s || a == null || !ServantEntity.isBasic(a) || foe.actionTick() > 3 || !s.isHostileTo(foe) || !s.evaluate(foe.getId() * 31 + foe.tickCount / 8)) continue;
            Vec3 to = me.subtract(foe.getBoundingBox().getCenter());
            if (foe.forward().dot(to.normalize()) > 0.6) return to.normalize();
        }
        return null;
    }

    private static boolean clear(ServantEntity s, Vec3 dir) {
        Vec3 dest = s.position().add(dir.scale(3.2));
        return s.level().noCollision(s, s.getBoundingBox().move(dest.subtract(s.position())).deflate(0.05))
                && !s.level().noCollision(s, s.getBoundingBox().move(dest.subtract(s.position()).add(0, -1.2, 0)));
    }

    // ================================================================== the moves
    /** Flash step: a burst across the ground to the enemy's flank (or, for a ranged Servant, away from them). */
    static void dash(ServantEntity s, int t, @Nullable LivingEntity tg) {
        if (tg == null || !tg.isAlive()) {
            s.endAction();
            return;
        }
        Vec3 to = tg.position().subtract(s.position()).multiply(1, 0, 1);
        double dist = to.length();
        if (t == 0) {
            Vec3 dir = dist < 1e-3 ? s.forward() : to.normalize();
            float flank = (s.getRandom().nextBoolean() ? 1 : -1) * (14 + s.getRandom().nextFloat() * 22);
            if (s.maneuverRetreat) {
                Vec3 back = dir.scale(-1).yRot((float) Math.toRadians(flank * 1.6f));
                s.maneuverDest = s.position().add(back.scale(7.5));
            } else {
                Vec3 approach = dir.yRot((float) Math.toRadians(flank));
                s.maneuverDest = tg.position().subtract(approach.scale(1.9));
            }
            s.grantIFrames(7);
            int c = s.servantType().color;
            Vfx.burst(s.level(), s.position().add(0, 0.15, 0), Vfx.P_SMOKE, 10, 0.22f, 0.5f, 0xFF9A9080, 16);
            Vfx.of(VfxKind.SHOCKWAVE, s.position().add(0, 0.08, 0)).a(2.2f).b(1).color(c).life(8).variant(1).send(s.level());
            s.sound(GWSounds.WHOOSH, 0.9f, 0.85f);
            return;
        }
        Vec3 dest = s.maneuverDest;
        if (dest == null || t > 8) {
            s.setDeltaMovement(s.getDeltaMovement().multiply(0.3, 1, 0.3));
            if (t > 9) s.endAction();
            return;
        }
        Vec3 left = dest.subtract(s.position()).multiply(1, 0, 1);
        boolean arrived = left.length() < 0.6 || (!s.maneuverRetreat && dist < 2.3);
        if (arrived) {
            // stop on the spot, ready to cut: the Servant's own chain takes it from here
            s.setDeltaMovement(s.getDeltaMovement().multiply(0.15, 1, 0.15));
            s.hurtMarked = true;
            Vfx.burst(s.level(), s.position().add(0, 0.1, 0), Vfx.P_SMOKE, 6, 0.15f, 0.4f, 0xFF9A9080, 12);
            s.endAction();
            return;
        }
        double speed = Math.min(1.55, left.length());
        Vec3 v = left.normalize().scale(speed);
        s.setDeltaMovement(v.x, Math.min(s.getDeltaMovement().y, 0.05), v.z);
        s.hurtMarked = true;
        if (t % 2 == 1) {
            Vfx.of(VfxKind.SPIRAL, s.position().add(0, 0.9, 0)).dir(v.scale(-2.2)).a(0.35f).b(2).color(s.servantType().color).life(7)
                    .variant(Vfx.P_GLOW).send(s.level());
        }
    }

    /** A side hop away from the blow, untouchable for its first frames. */
    static void evade(ServantEntity s, int t, @Nullable LivingEntity tg) {
        // only ever a direction: an evade chosen on its own (no blow seen coming) steps back and aside
        Vec3 v = s.maneuverVec;
        if (v == null || Math.abs(v.lengthSqr() - 1) > 0.05) {
            v = s.dirLocal(s.getRandom().nextBoolean() ? 0.6 : -0.6, 0, -0.8);
            s.maneuverVec = v;
        }
        Vec3 dir = v;
        if (t == 0) {
            s.grantIFrames(6);
            s.sound(GWSounds.WHOOSH, 0.7f, 1.5f);
            Vfx.burst(s.level(), s.position().add(0, 0.1, 0), Vfx.P_SMOKE, 6, 0.18f, 0.4f, 0xFF9A9080, 12);
            s.setDeltaMovement(dir.x * 1.05, 0.18, dir.z * 1.05);
            s.hurtMarked = true;
        } else if (t <= 3) {
            s.setDeltaMovement(dir.x * (1.05 - t * 0.2), s.getDeltaMovement().y, dir.z * (1.05 - t * 0.2));
            s.hurtMarked = true;
        }
        if (t == 1) {
            Vfx.of(VfxKind.SPIRAL, s.position().add(0, 1, 0)).dir(dir.scale(-2)).a(0.4f).b(2).color(s.servantType().color).life(8)
                    .variant(Vfx.P_GLOW).send(s.level());
        }
        // a quick enough Servant does not just get out of the way: it lands and answers
        if (t == 4 && canRiposte(s, tg) && s.getRandom().nextFloat() < 0.55f) {
            s.riposteFoe = tg;
            s.endAction();
        }
    }

    static boolean canRiposte(ServantEntity s, @Nullable LivingEntity tg) {
        return tg != null && tg.isAlive() && !fightsAtRange(s) && agility(s) >= 4 && !s.isPossessed()
                && s.cooldowns.getInt("riposte") <= 0 && tg.distanceToSqr(s) < 5.5 * 5.5;
    }

    /**
     * The answer to a slipped blow: round behind the attacker before it has turned, and cut. If its back is against a
     * wall the Servant takes its flank instead.
     */
    static void riposte(ServantEntity s, int t, @Nullable LivingEntity tg) {
        if (tg == null || !tg.isAlive()) {
            s.endAction();
            return;
        }
        int c = s.servantType().color;
        if (t == 0) {
            Vec3 facing = tg.getLookAngle().multiply(1, 0, 1);
            if (facing.lengthSqr() < 1e-4) facing = s.position().subtract(tg.position()).multiply(1, 0, 1);
            facing = facing.lengthSqr() < 1e-4 ? s.forward().scale(-1) : facing.normalize();
            Vec3 spot = tg.position().subtract(facing.scale(1.8));
            if (!standable(s, spot)) spot = tg.position().add(facing.cross(UP).normalize().scale(s.getRandom().nextBoolean() ? 1.8 : -1.8));
            if (!standable(s, spot)) {
                s.endAction();
                return;
            }
            Vec3 from = s.position();
            Vfx.of(VfxKind.SPIRAL, from.add(0, 1, 0)).dir(spot.subtract(from)).a(0.45f).b(2).color(c).life(8).variant(Vfx.P_GLOW).send(s.level());
            Vfx.burst(s.level(), from.add(0, 1, 0), Vfx.P_GLOW, 10, 0.06f, 0.35f, c, 10);
            s.teleportTo(spot.x, spot.y, spot.z);
            s.grantIFrames(6);
            s.sound(GWSounds.WHOOSH, 1f, 1.6f);
            Vfx.speedlines(s.level(), spot.add(0, 1, 0), 0.6f, 0xFFFFFFFF, 6);
            return;
        }
        if (t == 3) {
            Vec3 at = tg.position().add(0, tg.getBbHeight() * 0.55, 0);
            boolean hit = s.strike(tg, s.attackDamage() * 1.1f, s.meleeSource(), 0.6, true);
            Vfx.slash(s.level(), at, new Vec3(0.25, 1, 0).normalize(), 2.6f, 170, s.getRandom().nextFloat() * 360, c, 0xFFFFFFFF, 8);
            if (hit) {
                s.hitSpark(tg, c);
                Vfx.impactFrame(s.level(), at, Vfx.INK_MONO, 2);
                Vfx.timeDilation(s.level(), at, 0.5f, 6, 0.35f, 0.3f, 0.3f);
                Vfx.screenSlash(s.level(), at, 1, 18, c, 6);
            }
            s.sound(GWSounds.SWING_HEAVY, 1f, 1.3f);
        }
    }

    private static boolean standable(ServantEntity s, Vec3 spot) {
        return s.level().noCollision(s, s.getBoundingBox().move(spot.subtract(s.position())));
    }

    /** Crouch, spring high, and come down on the enemy weapon-first. */
    static void leap(ServantEntity s, int t, @Nullable LivingEntity tg) {
        if (t < 3) {
            if (tg == null) s.endAction();
            return;
        }
        Vec3 aim = tg != null && tg.isAlive() ? tg.position() : s.position().add(s.forward().scale(6));
        if (t == 3) {
            s.setDeltaMovement(s.getDeltaMovement().x, 0.8, s.getDeltaMovement().z);
            s.hurtMarked = true;
            s.fallDistance = 0;
            s.sound(GWSounds.WHOOSH, 1f, 0.7f);
            Vfx.of(VfxKind.SHOCKWAVE, s.position().add(0, 0.08, 0)).a(3).b(1).color(0xFF9A9080).life(10).variant(1).send(s.level());
            Vfx.burst(s.level(), s.position().add(0, 0.2, 0), Vfx.P_SMOKE, 14, 0.25f, 0.6f, 0xFF9A9080, 18);
            return;
        }
        s.fallDistance = 0;
        if (!s.onGround() || t < 6) {
            // steer through the air so the landing falls on the enemy
            Vec3 left = aim.subtract(s.position()).multiply(1, 0, 1);
            double remaining = Math.max(2, 24 - t);
            double speed = Math.min(0.8, left.length() / remaining * 1.6);
            Vec3 h = left.lengthSqr() < 0.25 ? Vec3.ZERO : left.normalize().scale(speed);
            double vy = s.getDeltaMovement().y;
            // past the top of the arc the body drives down onto the target instead of floating
            if (vy < 0) vy = Math.max(-2.2, vy - 0.09);
            s.setDeltaMovement(h.x, vy, h.z);
            s.hurtMarked = true;
            if (t % 3 == 0) Vfx.burst(s.level(), s.position().add(0, 1, 0), Vfx.P_GLOW, 2, 0.05f, 0.2f, s.servantType().color, 8);
            return;
        }
        // landing: the blow comes down with the body's whole weight behind it
        int c = s.servantType().color;
        s.slam(s.position().add(s.forward().scale(1.2)), 2.8, 1.1f, 0.8, c, 0.55f);
        Vfx.impactFrame(s.level(), s.position().add(0, 1, 0), Vfx.INK_MONO, 2);
        s.sound(GWSounds.SLAM, 1.1f, 1f);
        s.endAction();
    }

    /** Launcher, three cuts in the air and the slam back to the ground. */
    static void airRaid(ServantEntity s, int t, @Nullable LivingEntity tg) {
        if (tg == null || !tg.isAlive() || (t > 6 && t < 19 && tg.distanceToSqr(s) > 9 * 9)) {
            s.fallDistance = 0;
            if (t < 19) s.endAction();
            return;
        }
        int c = s.servantType().color;
        s.fallDistance = 0;
        if (t == 1) s.sound(GWSounds.SWING_HEAVY, 1f, 0.8f);
        if (t == 3) {
            if (s.strike(tg, s.attackDamage() * 0.7f, s.meleeSource(), 0, true)) {
                tg.setDeltaMovement(0, 1.05, 0);
                tg.hurtMarked = true;
                s.hitSpark(tg, c);
            }
            Vfx.slash(s.level(), tg.position().add(0, 1, 0), s.dirLocal(1, 0, 0), 2.6f, 150, 200, c, 0xFFFFFFFF, 9);
            Vfx.burst(s.level(), tg.position().add(0, 0.2, 0), Vfx.P_SMOKE, 12, 0.25f, 0.5f, 0xFF9A9080, 16);
        }
        if (t == 6) {
            Vec3 to = tg.position().subtract(s.position()).multiply(1, 0, 1);
            s.setDeltaMovement(to.x * 0.25, 1.15, to.z * 0.25);
            s.hurtMarked = true;
            s.sound(GWSounds.WHOOSH, 1f, 0.9f);
        }
        if (t >= 9 && t <= 17) {
            // both hang in the air while the cuts land
            tg.setDeltaMovement(tg.getDeltaMovement().multiply(0.2, 0, 0.2).add(0, 0.04, 0));
            tg.hurtMarked = true;
            tg.fallDistance = 0;
            Vec3 side = tg.position().subtract(s.position()).multiply(1, 0, 1);
            side = side.lengthSqr() < 1e-4 ? s.forward() : side.normalize();
            Vec3 spot = tg.position().subtract(side.scale(1.4)).add(0, -0.2, 0);
            s.setDeltaMovement(spot.subtract(s.position()).scale(0.5));
            s.hurtMarked = true;
            if (t == 9 || t == 12 || t == 15) {
                int k = (t - 9) / 3;
                if (s.strike(tg, s.attackDamage() * 0.45f, s.meleeSource(), 0, true)) s.hitSpark(tg, c);
                Vec3 normal = switch (k) {
                    case 0 -> new Vec3(0.6, 0.8, 0);
                    case 1 -> new Vec3(-0.6, 0.8, 0);
                    default -> UP;
                };
                Vfx.slash(s.level(), tg.position().add(0, tg.getBbHeight() * 0.5, 0), normal, 2.4f, 160, k * 70, c, 0xFFFFFFFF, 8);
                s.sound(GWSounds.SWING, 0.9f, 1.1f + k * 0.12f);
            }
        }
        if (t == 18) {
            if (s.strike(tg, s.attackDamage() * 0.9f, s.meleeSource(), 0, true)) s.hitSpark(tg, c);
            tg.setDeltaMovement(0, -1.8, 0);
            tg.hurtMarked = true;
            tg.fallDistance = 0;
            s.setDeltaMovement(0, -1.2, 0);
            s.hurtMarked = true;
            Vfx.impactFrame(s.level(), tg.position().add(0, 1, 0), Vfx.INK_MONO, 3);
            Vfx.slash(s.level(), tg.position().add(0, 1, 0), s.dirLocal(1, 0, 0), 3f, 170, 0, c, 0xFFFFFFFF, 10);
            s.sound(GWSounds.SWING_HEAVY, 1.2f, 0.7f);
        }
        if (t > 18) {
            tg.fallDistance = 0;
            if (tg.onGround() || t == 27) {
                Vec3 at = tg.position();
                Vfx.of(VfxKind.SHOCKWAVE, at.add(0, 0.12, 0)).a(5).b(1).color(c).life(14).variant(1).send(s.level());
                Vfx.of(VfxKind.GROUND_CRACK, at.add(0, 0.05, 0)).a(2.6f).color(0xFF6A6050).life(60).send(s.level());
                Vfx.burst(s.level(), at.add(0, 0.3, 0), Vfx.P_SMOKE, 22, 0.3f, 0.8f, 0xFF8A8070, 26);
                Vfx.shake(s.level(), at, 0.6f, 24, 10);
                s.strike(tg, s.attackDamage() * 0.3f, s.meleeSource(), 0.4, true);
                s.sound(GWSounds.BIG_IMPACT, 1.2f, 1f);
                s.endAction();
            }
        }
    }

    /**
     * The chase: a foe sent flying is overtaken in a single flash step and struck again before it lands. Caught in the
     * air it is driven straight back into the ground; caught on its feet it is thrown on along its way.
     */
    static void pursuit(ServantEntity s, int t, @Nullable LivingEntity tg) {
        if (tg == null || !tg.isAlive()) {
            s.endAction();
            return;
        }
        int c = s.servantType().color;
        s.fallDistance = 0;
        if (t == 0) {
            s.pursuitStruck = false;
            s.pursuitSlam = false;
            s.grantIFrames(8);
            Vfx.burst(s.level(), s.position().add(0, 1, 0), Vfx.P_GLOW, 10, 0.12f, 0.35f, c, 10);
            Vfx.of(VfxKind.SHOCKWAVE, s.position().add(0, 0.08, 0)).a(2.4f).b(1).color(c).life(8).variant(1).send(s.level());
            Vfx.speedlines(s.level(), s.position().add(0, 1, 0), 0.7f, c, 10);
            s.sound(GWSounds.WHOOSH, 1f, 1.3f);
        }
        if (s.pursuitStruck) {
            // the rest is the fall: a foe driven down meets the ground hard
            tg.fallDistance = 0;
            if (s.pursuitSlam && (tg.onGround() || t == 17)) {
                s.pursuitSlam = false;
                Vec3 at = tg.position();
                Vfx.of(VfxKind.SHOCKWAVE, at.add(0, 0.12, 0)).a(4.5f).b(1).color(c).life(14).variant(1).send(s.level());
                Vfx.of(VfxKind.GROUND_CRACK, at.add(0, 0.05, 0)).a(2.4f).color(0xFF6A6050).life(60).send(s.level());
                Vfx.burst(s.level(), at.add(0, 0.3, 0), Vfx.P_SMOKE, 18, 0.3f, 0.7f, 0xFF8A8070, 24);
                Vfx.shake(s.level(), at, 0.5f, 22, 8);
                s.strike(tg, s.attackDamage() * 0.25f, s.meleeSource(), 0, true);
                s.sound(GWSounds.BIG_IMPACT, 1.1f, 1.05f);
            }
            return;
        }
        // overtake: aim where the foe is about to be, not where it is
        Vec3 aim = tg.position().add(tg.getDeltaMovement().scale(2)).add(0, tg.getBbHeight() * 0.3, 0);
        Vec3 to = aim.subtract(s.position());
        double d = s.distanceTo(tg);
        if (d > 2.4 && t < 10) {
            Vec3 v = to.normalize().scale(Math.min(2.2, to.length() * 0.6 + 0.6));
            s.setDeltaMovement(v);
            s.hurtMarked = true;
            Vfx.burst(s.level(), s.position().add(0, 1, 0), Vfx.P_GLOW, 2, 0.03f, 0.3f, c, 8);
            return;
        }
        if (d > 3.4) {
            s.endAction();
            return;
        }
        boolean airborne = !tg.onGround();
        if (s.strike(tg, s.attackDamage() * 0.85f, s.meleeSource(), 0, true)) {
            s.hitSpark(tg, c);
            if (airborne) {
                tg.setDeltaMovement(0, -1.9, 0);
                s.pursuitSlam = true;
            } else {
                Vec3 on = tg.position().subtract(s.position()).multiply(1, 0, 1);
                on = on.lengthSqr() < 1e-4 ? s.forward() : on.normalize();
                tg.setDeltaMovement(on.x * 0.9, 0.45, on.z * 0.9);
            }
            tg.hurtMarked = true;
        }
        s.setDeltaMovement(s.getDeltaMovement().scale(0.1));
        s.hurtMarked = true;
        Vec3 at = tg.getBoundingBox().getCenter();
        Vfx.slash(s.level(), at, airborne ? s.dirLocal(1, 0, 0) : UP, 2.8f, 165, airborne ? -80 : 0, c, 0xFFFFFFFF, 9);
        Vfx.impactFrame(s.level(), at, Vfx.INK_MONO, 3);
        Vfx.timeDilation(s.level(), at, 0.5f, 7, 0.35f, 0.3f, 0.3f);
        Vfx.screenSlash(s.level(), at, 1, airborne ? 70 : 20, c, 6);
        s.sound(GWSounds.SWING_HEAVY, 1.1f, 0.9f);
        s.sound(GWSounds.CRITICAL_HIT, 0.8f, 1.1f);
        s.pursuitStruck = true;
    }

    /**
     * The stand-off: two warriors at the edge of each other's reach step sideways around a common centre, blades ready,
     * reading one another. A light catches the blade as it begins; once either commits to a swing the moment breaks.
     */
    static void standoff(ServantEntity s, int t, @Nullable LivingEntity tg) {
        if (tg == null || !tg.isAlive()) {
            s.endAction();
            return;
        }
        Vec3 rel = s.position().subtract(tg.position()).multiply(1, 0, 1);
        double r = rel.length();
        if (r < 1e-3 || r > 12) {
            s.endAction();
            return;
        }
        int c = s.servantType().color;
        if (t == 0) {
            s.standoffDir = s.getRandom().nextBoolean() ? 1 : -1;
            Vfx.lensStreak(s.level(), s.position().add(s.forward().scale(0.6)).add(0, 1.3, 0), 2.6f, c, 0xFFFFFFFF, 8);
            s.sound(GWSounds.SHING, 0.6f, 1.4f);
        }
        // now and then a feint the other way
        if (t == 14 && s.getRandom().nextInt(3) == 0) s.standoffDir = -s.standoffDir;
        double want = Math.max(4.5, Math.min(6.5, r));
        Vec3 radial = rel.scale(1 / r);
        Vec3 tangent = new Vec3(-radial.z, 0, radial.x).scale(s.standoffDir);
        Vec3 v = tangent.scale(0.17).add(radial.scale((want - r) * 0.12));
        s.setDeltaMovement(v.x, s.getDeltaMovement().y, v.z);
        s.hurtMarked = true;
        if (t % 8 == 4 && s.onGround()) {
            Vfx.burst(s.level(), s.position().add(0, 0.1, 0), Vfx.P_SMOKE, 3, 0.06f, 0.3f, 0xFF9A9080, 12);
        }
        // the foe commits: the reading is over
        if (t >= 8 && tg instanceof ServantEntity f && f.currentAction() != null && ServantEntity.isBasic(f.currentAction())) s.endAction();
    }

    // ================================================================== blades meeting
    /**
     * Two Servants swung at each other in the same instant: the blades meet instead of the bodies. Usually both are
     * thrown back a step in a shower of sparks; sometimes they lock and lean into it until one gives.
     */
    static void bladeClash(ServantEntity defender, ServantEntity attacker) {
        Vec3 a = defender.getBoundingBox().getCenter(), b = attacker.getBoundingBox().getCenter();
        Vec3 mid = a.lerp(b, 0.5).add(0, 0.25, 0);
        defender.cooldowns.put("blade_clash", 34);
        attacker.cooldowns.put("blade_clash", 34);
        defender.endAction();
        attacker.endAction();
        int ca = defender.servantType().color, cb = attacker.servantType().color;
        Vfx.burst(defender.level(), mid, Vfx.P_SPARK, 26, 0.55f, 0.18f, 0xFFFFE6B0, 12);
        Vfx.burst(defender.level(), mid, Vfx.P_SPARK, 10, 0.4f, 0.14f, ca, 10);
        Vfx.burst(defender.level(), mid, Vfx.P_SPARK, 10, 0.4f, 0.14f, cb, 10);
        Vfx.flare(defender.level(), mid, 2.2f, 0xFFFFFFFF, 6);
        Vfx.of(VfxKind.SHOCKWAVE, mid).a(3.5f).b(1).color(0xFFFFF2D8).life(9).send(defender.level());
        Vfx.impactFrame(defender.level(), mid, Vfx.INK_MONO, 2);
        Vfx.shake(defender.level(), mid, 0.35f, 20, 6);
        defender.level().playSound(null, mid.x, mid.y, mid.z, GWSounds.CLANG.get(), net.minecraft.sounds.SoundSource.HOSTILE, 1.6f, 0.75f);
        defender.level().playSound(null, mid.x, mid.y, mid.z, GWSounds.SHING.get(), net.minecraft.sounds.SoundSource.HOSTILE, 1.1f, 1.2f);
        boolean melee = !fightsAtRange(defender) && !fightsAtRange(attacker) && !defender.isPossessed() && !attacker.isPossessed();
        int roll = defender.getRandom().nextInt(6);
        if (melee && roll < 2 && agility(defender) >= 3 && agility(attacker) >= 3) {
            // neither gives ground: they turn about each other trading cuts, each one turned aside
            startExchange(defender, attacker);
            return;
        }
        if (melee && roll < 3) {
            defender.bindPartner = attacker;
            attacker.bindPartner = defender;
            defender.startAction(defender.bindAction, attacker);
            attacker.startAction(attacker.bindAction, defender);
            return;
        }
        Vec3 apart = a.subtract(b).multiply(1, 0, 1);
        apart = apart.lengthSqr() < 1e-4 ? defender.forward().scale(-1) : apart.normalize();
        defender.setDeltaMovement(apart.x * 0.75, 0.15, apart.z * 0.75);
        attacker.setDeltaMovement(-apart.x * 0.75, 0.15, -apart.z * 0.75);
        defender.hurtMarked = attacker.hurtMarked = true;
    }

    static void startExchange(ServantEntity a, ServantEntity b) {
        a.bindPartner = b;
        b.bindPartner = a;
        a.startAction(a.exchangeAction, b);
        b.startAction(b.exchangeAction, a);
        Vec3 mid = a.getBoundingBox().getCenter().lerp(b.getBoundingBox().getCenter(), 0.5);
        Vfx.speedlines(a.level(), mid, 0.5f, 0xFFFFF2D8, 10);
    }

    /**
     * An exchange of cuts: the pair turn about the point between them at sword's length while the blades meet again
     * and again, high and low, left and right, faster than the eye follows. At the end one of them gets through, or
     * neither does and they spring apart.
     */
    static void exchange(ServantEntity s, int t, @Nullable LivingEntity tg) {
        ServantEntity other = s.bindPartner;
        if (other == null || !other.isAlive() || other.currentAction() != other.exchangeAction) {
            s.endAction();
            return;
        }
        Vec3 mid = s.position().lerp(other.position(), 0.5);
        Vec3 axis = s.position().subtract(mid).multiply(1, 0, 1);
        axis = axis.lengthSqr() < 1e-4 ? s.forward().scale(-1) : axis.normalize();
        Vec3 want = mid.add(axis.yRot((float) Math.toRadians(5)).scale(1.2));
        Vec3 v = want.subtract(s.position()).multiply(1, 0, 1);
        s.setDeltaMovement(v.x * 0.6, s.getDeltaMovement().y, v.z * 0.6);
        s.hurtMarked = true;
        if (s.getId() > other.getId()) return; // one of the pair runs the shared effects and the verdict
        Level level = s.level();
        int ca = s.servantType().color, cb = other.servantType().color;
        Vec3 c = s.getBoundingBox().getCenter().lerp(other.getBoundingBox().getCenter(), 0.5);
        Vec3 side = axis.cross(UP).normalize();
        if (t >= 2 && t <= 23 && t % 3 == 2) {
            int k = (t - 2) / 3;
            double hi = switch (k % 3) {
                case 0 -> 0.55;
                case 1 -> -0.25;
                default -> 0.2;
            };
            Vec3 at = c.add(side.scale(k % 2 == 0 ? 0.45 : -0.45)).add(0, hi, 0);
            Vfx.burst(level, at, Vfx.P_SPARK, 10, 0.45f, 0.13f, 0xFFFFE6B0, 9);
            Vfx.slash(level, at, axis, 1.5f, 110, (k * 67) % 360, k % 2 == 0 ? ca : cb, 0xFFFFFFFF, 5);
            if (k % 3 == 2) Vfx.flare(level, at, 1.3f, 0xFFFFFFFF, 4);
            level.playSound(null, at.x, at.y, at.z, GWSounds.CLANG.get(), net.minecraft.sounds.SoundSource.HOSTILE, 0.8f, 0.85f + k * 0.06f);
        }
        if (t == 12) Vfx.speedlines(level, c, 0.45f, 0xFFFFF2D8, 8);
        if (t == 26) {
            float ps = agility(s) * 0.8f + strength(s) * 0.4f + s.getHealth() / s.getMaxHealth() * 1.5f + s.getRandom().nextFloat() * 2.5f;
            float po = agility(other) * 0.8f + strength(other) * 0.4f + other.getHealth() / other.getMaxHealth() * 1.5f
                    + other.getRandom().nextFloat() * 2.5f;
            other.endAction();
            s.endAction();
            Vec3 apart = other.position().subtract(s.position()).multiply(1, 0, 1);
            apart = apart.lengthSqr() < 1e-4 ? s.forward() : apart.normalize();
            if (Math.abs(ps - po) < 0.6f) {
                // neither got through: a last crossing of blades throws them apart
                s.setDeltaMovement(-apart.x * 0.9, 0.2, -apart.z * 0.9);
                other.setDeltaMovement(apart.x * 0.9, 0.2, apart.z * 0.9);
                s.hurtMarked = other.hurtMarked = true;
                Vfx.burst(level, c, Vfx.P_SPARK, 30, 0.7f, 0.18f, 0xFFFFE6B0, 14);
                Vfx.of(VfxKind.SHOCKWAVE, c).a(3.5f).b(1).color(0xFFFFF2D8).life(9).send(level);
                Vfx.impactFrame(level, c, Vfx.INK_MONO, 2);
                level.playSound(null, c.x, c.y, c.z, GWSounds.CLANG.get(), net.minecraft.sounds.SoundSource.HOSTILE, 1.5f, 0.7f);
                return;
            }
            ServantEntity winner = ps > po ? s : other, loser = winner == s ? other : s;
            Vec3 shove = loser.position().subtract(winner.position()).multiply(1, 0, 1);
            shove = shove.lengthSqr() < 1e-4 ? winner.forward() : shove.normalize();
            winner.strike(loser, winner.attackDamage() * 0.6f, winner.meleeSource(), 0, true);
            loser.setDeltaMovement(shove.x * 1.1, 0.3, shove.z * 1.1);
            loser.hurtMarked = true;
            loser.cooldowns.put("melee", 20);
            int wc = winner.servantType().color;
            Vec3 at = loser.getBoundingBox().getCenter();
            winner.hitSpark(loser, wc);
            Vfx.slash(level, at, new Vec3(-0.3, 1, 0.2).normalize(), 3f, 170, 0, wc, 0xFFFFFFFF, 9);
            Vfx.impactFrame(level, at, Vfx.INK_MONO, 3);
            Vfx.timeDilation(level, at, 0.6f, 10, 0.35f, 0.4f, 0.35f);
            Vfx.shake(level, at, 0.45f, 22, 8);
            level.playSound(null, at.x, at.y, at.z, GWSounds.BIG_IMPACT.get(), net.minecraft.sounds.SoundSource.HOSTILE, 1.1f, 1.3f);
        }
    }

    /** Locked blades: both lean in, sparks grinding off the edges, until the stronger throws the other off. */
    static void bind(ServantEntity s, int t, @Nullable LivingEntity tg) {
        ServantEntity other = s.bindPartner;
        if (other == null || !other.isAlive() || other.currentAction() != other.bindAction) {
            s.endAction();
            return;
        }
        Vec3 axis = other.position().subtract(s.position()).multiply(1, 0, 1);
        axis = axis.lengthSqr() < 1e-4 ? s.forward() : axis.normalize();
        // hold at blade's length, swaying as each pushes
        double sway = Math.sin((t + (s.getId() < other.getId() ? 0 : 3.1)) * 0.6) * 0.06;
        double gap = s.position().distanceTo(other.position());
        s.setDeltaMovement(axis.scale((gap - 1.7) * 0.3 + sway).multiply(1, 0, 1).add(0, s.getDeltaMovement().y, 0));
        s.hurtMarked = true;
        if (s.getId() > other.getId()) return; // one of the pair runs the shared effects and the verdict
        Vec3 mid = s.getBoundingBox().getCenter().lerp(other.getBoundingBox().getCenter(), 0.5).add(0, 0.3, 0);
        if (t % 3 == 0) {
            Vfx.burst(s.level(), mid, Vfx.P_SPARK, 8, 0.35f, 0.14f, 0xFFFFE6B0, 10);
            s.level().playSound(null, mid.x, mid.y, mid.z, GWSounds.CLANG.get(), net.minecraft.sounds.SoundSource.HOSTILE, 0.6f, 0.6f + s.getRandom().nextFloat() * 0.2f);
        }
        if (t == 2) Vfx.of(VfxKind.SHOCKWAVE, mid).a(2.5f).b(1).color(0xFFFFF2D8).life(8).send(s.level());
        if (t == 20) {
            float ps = strength(s) + s.getHealth() / s.getMaxHealth() * 1.5f + s.getRandom().nextFloat() * 2.5f;
            float po = strength(other) + other.getHealth() / other.getMaxHealth() * 1.5f + other.getRandom().nextFloat() * 2.5f;
            ServantEntity winner = ps >= po ? s : other, loser = winner == s ? other : s;
            Vec3 shove = loser.position().subtract(winner.position()).multiply(1, 0, 1);
            shove = shove.lengthSqr() < 1e-4 ? winner.forward() : shove.normalize();
            loser.endAction();
            winner.endAction();
            loser.setDeltaMovement(shove.x * 1.3, 0.35, shove.z * 1.3);
            loser.hurtMarked = true;
            loser.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 30, 2));
            winner.strike(loser, winner.attackDamage() * 0.35f, winner.meleeSource(), 0, true);
            loser.cooldowns.put("melee", 24);
            Vfx.burst(s.level(), mid, Vfx.P_SPARK, 30, 0.7f, 0.2f, winner.servantType().color, 14);
            Vfx.flare(s.level(), mid, 3f, 0xFFFFFFFF, 7);
            Vfx.impactFrame(s.level(), mid, Vfx.INK_MONO, 3);
            Vfx.shake(s.level(), mid, 0.5f, 24, 8);
            s.level().playSound(null, mid.x, mid.y, mid.z, GWSounds.BIG_IMPACT.get(), net.minecraft.sounds.SoundSource.HOSTILE, 1.2f, 1.2f);
        }
    }
}
