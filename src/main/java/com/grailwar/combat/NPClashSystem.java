package com.grailwar.combat;

import com.grailwar.core.ServantType;
import com.grailwar.entity.proj.ThrownSpearEntity;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.SpellVisuals;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import com.grailwar.world.Terrain;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** Resolves two live casts at the release frame, before either canceled action applies damage. */
public final class NPClashSystem {
    private static final double AIM_TOLERANCE_SQR = 2.25 * 2.25;
    /** Beam struggles in progress, under both of their Servants. */
    private static final java.util.Map<ServantEntity, Struggle> STRUGGLES = new java.util.HashMap<>();

    private NPClashSystem() {}

    public static boolean beforeActionTick(ServantEntity caster, ServantAction.Clash cast, int tick) {
        if (!STRUGGLES.isEmpty() && caster.tickCount % 100 == 0) STRUGGLES.keySet().removeIf(e -> e.isRemoved());
        Struggle held = STRUGGLES.get(caster);
        if (held != null) return held.holds(caster);
        if (!(caster.level() instanceof ServerLevel level) || cast.guard() || tick > cast.releaseTick()) return true;
        if (tick != cast.releaseTick() && tick % 5 != 0) return true;

        ServantEntity opponent = findOpponent(caster, cast);
        if (opponent == null) return true;
        if (tick < cast.releaseTick()) {
            opponent.tryCounterNoblePhantasm(caster);
            return true;
        }

        ServantAction response = opponent.currentAction();
        if (response == null || response.clash() == null) return true;
        ServantAction.Clash counter = response.clash();
        int framesLeft = counter.releaseTick() - opponent.actionTick();
        // A guard already deployed can still intercept. An attack whose damage was released cannot be canceled retroactively.
        if (framesLeft > 20 || (!counter.guard() && framesLeft < 0) || (counter.guard() && framesLeft < -22)) return true;
        if (counter.guard()) {
            if (!canReach(opponent, caster, cast.reach())) return true;
        } else if (!canReach(opponent, caster, counter.reach())) {
            return true;
        }

        boolean enuma = isEnumaPair(caster.servantType(), opponent.servantType());
        int difference = getNPRank(caster.servantType()) - getNPRank(opponent.servantType());
        Vec3 from = focus(caster);
        Vec3 to = focus(opponent);
        Vec3 contact = counter.guard() ? to.lerp(from, 0.16) : from.lerp(to, 0.5);
        showContact(level, caster, opponent, cast, counter, contact, enuma, response.name.equals("counter_aias"));

        // two beams meeting head-on push against each other before either gives way
        if (!counter.guard() && cast.reach() > 6 && counter.reach() > 6) {
            Struggle st = new Struggle(level, caster, opponent, cast, counter, enuma);
            STRUGGLES.put(caster, st);
            STRUGGLES.put(opponent, st);
            st.announce();
            return false;
        }

        if (counter.guard()) {
            caster.endAction();
            return false;
        }
        if (enuma || difference == 0) {
            caster.endAction();
            opponent.endAction();
            return false;
        }
        if (difference < 0) {
            caster.endAction();
            return false;
        }
        opponent.endAction();
        return true;
    }

    @Nullable
    private static ServantEntity findOpponent(ServantEntity caster, ServantAction.Clash cast) {
        if (caster.actionTarget() instanceof ServantEntity target) {
            return canReach(caster, target, cast.reach()) ? target : null;
        }
        if (caster.actionTarget() != null) return null;
        Vec3 from = focus(caster);
        Vec3 to = from.add(caster.aimDir().scale(cast.reach()));
        ServantEntity closest = null;
        double best = Double.MAX_VALUE;
        var box = new AABB(from, to).inflate(3);
        for (ServantEntity candidate : caster.level().getEntitiesOfClass(ServantEntity.class, box)) {
            double distance = caster.distanceToSqr(candidate);
            if (distance < best && canReach(caster, candidate, cast.reach())) {
                closest = candidate;
                best = distance;
            }
        }
        return closest;
    }

    private static boolean canReach(ServantEntity from, ServantEntity to, float range) {
        if (!to.isAlive() || !from.isHostileTo(to) || !to.isHostileTo(from)
                || from.distanceToSqr(to) > range * range || !from.hasLineOfSight(to)) return false;
        Vec3 axis = from.aimDir();
        Vec3 offset = focus(to).subtract(focus(from));
        double forward = axis.dot(offset);
        return forward > 0 && offset.subtract(axis.scale(forward)).lengthSqr() <= AIM_TOLERANCE_SQR;
    }

    private static Vec3 focus(ServantEntity e) {
        return e.position().add(0, e.getBbHeight() * 0.58, 0);
    }

    private static boolean isEnumaPair(ServantType first, ServantType second) {
        return (first == ServantType.GILGAMESH && second == ServantType.ENKIDU)
                || (first == ServantType.ENKIDU && second == ServantType.GILGAMESH);
    }

    private static void showContact(ServerLevel level, ServantEntity caster, ServantEntity opponent,
                                    ServantAction.Clash cast, ServantAction.Clash counter, Vec3 contact,
                                    boolean enuma, boolean aias) {
        int firstColor = cast.color();
        int secondColor = counter.color();
        if (caster.servantType() == ServantType.CU_CHULAINN) {
            Vec3 start = caster.local(0.34, 2.05, 0.75);
            var spear = new ThrownSpearEntity(level, caster, 0);
            spear.setPos(start);
            spear.interceptAt(contact);
            spear.shoot(contact.subtract(start), 2.8f);
            level.addFreshEntity(spear);
        } else {
            trace(level, focus(caster), contact, cast, enuma ? 1.25f : 0.62f);
        }
        if (aias) {
            SpellVisuals.rhoAias(opponent, true);
        } else if (counter.guard()) {
            Vfx.circle(level, contact, focus(caster).subtract(focus(opponent)), 2.5f, secondColor, 19, Vfx.TEX_RUNE, 0.5f);
        } else {
            trace(level, focus(opponent), contact, counter, enuma ? 1.10f : 0.62f);
        }
        if (enuma) {
            boolean lanceFirst = caster.servantType() == ServantType.ENKIDU;
            Vec3 lance = focus(lanceFirst ? caster : opponent);
            SpellVisuals.enumaLance(level, lance, contact, 2.8f, 17);
            SpellVisuals.enumaImpact(level, contact, Math.min(caster.getY(), opponent.getY()));
        } else if (!aias) {
            Vfx.flare(level, contact, 1.8f, 0xFFFFEFD1, 11);
            Vfx.shockwave(level, contact, 9, secondColor, 23, false);
        }
        Vfx.flash(level, contact, 0.45f, 56, firstColor, 6);
        Vfx.shake(level, contact, enuma ? 0.95f : 0.5f, 52, 15);
        level.playSound(null, BlockPos.containing(contact),
                (enuma ? GWSounds.ENUMA_COLLISION : GWSounds.BIG_IMPACT).get(), SoundSource.HOSTILE, 2.6f, 1);
        String key = enuma ? "grailwar.combat.clash.enuma"
                : counter.guard() ? "grailwar.combat.clash.guard" : "grailwar.combat.clash.contact";
        for (var player : level.players()) {
            if (player.distanceToSqr(contact) < 48 * 48) {
                player.displayClientMessage(Component.translatable(key, caster.getName(), opponent.getName()), true);
            }
        }
    }

    private static void trace(ServerLevel level, Vec3 from, Vec3 to, ServantAction.Clash profile, float width) {
        if (profile.reach() <= 6) {
            Vfx.slash(level, to, new Vec3(0.28, 0.85, 0.44), 2.4f, 135, 25, profile.color(), 0xFFFFF9ED, 11);
            return;
        }
        Vfx.of(VfxKind.BEAM, from).dir(to.subtract(from)).a(width).b(2)
                .colors(profile.color(), 0xFFFFF9ED).life(14).variant(1).send(level);
    }

    // ======================================================================= beam struggle
    /** Whether this Servant's Noble Phantasm is locked against another right now. */
    public static boolean struggling(ServantEntity s) {
        return STRUGGLES.containsKey(s);
    }

    /** The Master leans in: spends a little mana to push their Servant's side. True if there was a struggle to push. */
    public static boolean push(ServantEntity s, net.minecraft.server.level.ServerPlayer master) {
        Struggle st = STRUGGLES.get(s);
        if (st == null || st.over) return false;
        var md = com.grailwar.master.MasterManager.data(master);
        if (!master.isCreative() && !md.consumeMana(4)) {
            master.displayClientMessage(Component.translatable("grailwar.combat.struggle.no_mana").withStyle(net.minecraft.ChatFormatting.RED), true);
            return true;
        }
        st.push(s, 2.4f);
        master.level().playSound(null, master.blockPosition(), GWSounds.CLANG.get(), SoundSource.PLAYERS, 0.5f, 1.6f);
        return true;
    }

    /** A Command Seal spent mid-struggle pours straight into the beam. */
    public static boolean sealPush(ServantEntity s) {
        Struggle st = STRUGGLES.get(s);
        if (st == null || st.over) return false;
        st.seal(s);
        return true;
    }

    static final class Struggle {
        private static final int MAX_TICKS = 84;
        final ServerLevel level;
        final ServantEntity a, b;
        final ServantAction actionA, actionB;
        final ServantAction.Clash ca, cb;
        final boolean enuma;
        /** Where the beams meet, 0 at {@code a}, 1 at {@code b}. */
        float front = 0.5f;
        float pushA, pushB, sealA, sealB;
        int ticks;
        long lastTick = -1;
        boolean over;
        @Nullable ServantEntity winner;

        Struggle(ServerLevel level, ServantEntity a, ServantEntity b, ServantAction.Clash ca, ServantAction.Clash cb, boolean enuma) {
            this.level = level;
            this.a = a;
            this.b = b;
            this.actionA = a.currentAction();
            this.actionB = b.currentAction();
            this.ca = ca;
            this.cb = cb;
            this.enuma = enuma;
        }

        void push(ServantEntity s, float amount) {
            if (s == a) pushA = Math.min(10, pushA + amount);
            else pushB = Math.min(10, pushB + amount);
        }

        void seal(ServantEntity s) {
            if (s == a) sealA += 6;
            else sealB += 6;
            Vec3 at = focus(s);
            Vfx.burst(level, at, Vfx.P_RUNE, 30, 0.3f, 0.3f, 0xFFE0203A, 24);
            Vfx.flash(level, at, 0.6f, 48, 0xFFE0203A, 8);
        }

        void announce() {
            for (var p : level.players()) {
                if (p.distanceToSqr(a) > 64 * 64) continue;
                boolean mine = a.getOwnerUUID() != null && a.getOwnerUUID().equals(p.getUUID())
                        || b.getOwnerUUID() != null && b.getOwnerUUID().equals(p.getUUID());
                p.displayClientMessage(Component.translatable(mine ? "grailwar.combat.struggle.start_master" : "grailwar.combat.struggle.start",
                        a.getName(), b.getName()).withStyle(net.minecraft.ChatFormatting.GOLD), false);
            }
            level.playSound(null, BlockPos.containing(focus(a).lerp(focus(b), 0.5)), GWSounds.ENUMA_COLLISION.get(), SoundSource.HOSTILE, 2.4f, 0.8f);
        }

        /** Called from each side's action tick: false keeps that side's Noble Phantasm frozen at its release. */
        boolean holds(ServantEntity s) {
            advance();
            if (!over) return false;
            if (s == winner) {
                STRUGGLES.remove(s);
                return true;
            }
            STRUGGLES.remove(s);
            if (s.currentAction() != null) s.endAction();
            return false;
        }

        private boolean intact(ServantEntity s, ServantAction act) {
            return s.isAlive() && !s.isRemoved() && s.currentAction() == act;
        }

        private float power(ServantEntity s, float push, float seal) {
            float hp = s.getHealth() / Math.max(1, s.getMaxHealth());
            return getNPRank(s.servantType()) + hp * 1.5f + push + seal;
        }

        private boolean drivenByMaster(ServantEntity s) {
            var owner = s.getOwnerPlayer();
            return owner != null && owner.distanceToSqr(s) < 64 * 64;
        }

        private void advance() {
            long now = level.getGameTime();
            if (now == lastTick || over) return;
            lastTick = now;
            boolean liveA = intact(a, actionA), liveB = intact(b, actionB);
            if (!liveA || !liveB) {
                finish(liveA ? a : liveB ? b : null);
                return;
            }
            ticks++;
            // a Servant without a Master nearby pushes on its own will
            if (!drivenByMaster(a) && ticks % 7 == 0) pushA = Math.min(10, pushA + 1.2f + a.getRandom().nextFloat());
            if (!drivenByMaster(b) && ticks % 7 == 3) pushB = Math.min(10, pushB + 1.2f + b.getRandom().nextFloat());
            float pa = power(a, pushA, sealA), pb = power(b, pushB, sealB);
            pushA *= 0.93f;
            pushB *= 0.93f;
            if (!enuma) front += (pa - pb) * 0.0028f + (a.getRandom().nextFloat() - 0.5f) * 0.006f;
            front = net.minecraft.util.Mth.clamp(front, 0.04f, 0.96f);
            show();
            if (ticks % 4 == 0) report();
            if (front >= 0.92f) finish(a);
            else if (front <= 0.08f) finish(b);
            else if (ticks >= (enuma ? 60 : MAX_TICKS)) finish(enuma || Math.abs(front - 0.5f) < 0.1f ? null : front > 0.5f ? a : b);
        }

        private Vec3 contact() {
            return focus(a).lerp(focus(b), front);
        }

        private void show() {
            Vec3 c = contact();
            if (ticks % 3 == 1) {
                Vfx.of(VfxKind.BEAM, focus(a)).dir(c.subtract(focus(a))).a(0.7f + 0.2f * (1 - front)).b(2).colors(ca.color(), 0xFFFFF9ED).life(4).variant(1).send(level);
                Vfx.of(VfxKind.BEAM, focus(b)).dir(c.subtract(focus(b))).a(0.7f + 0.2f * front).b(2).colors(cb.color(), 0xFFFFF9ED).life(4).variant(1).send(level);
            }
            float pulse = 2.4f + 0.6f * (float) Math.sin(ticks * 0.7);
            if (ticks % 2 == 0) {
                Vfx.flare(level, c, pulse, 0xFFFFF4E0, 3);
                Vfx.burst(level, c, Vfx.P_SPARK, 10, 0.7f, 0.2f, ca.color(), 10);
                Vfx.burst(level, c, Vfx.P_SPARK, 10, 0.7f, 0.2f, cb.color(), 10);
            }
            if (ticks % 6 == 0) {
                Vfx.shockwave(level, c, 6 + ticks * 0.06f, ticks % 12 == 0 ? ca.color() : cb.color(), 12, false);
                Vfx.shake(level, c, 0.35f + ticks * 0.006f, 60, 8);
            }
            if (ticks % 20 == 0) {
                Vfx.of(VfxKind.GROUND_CRACK, new Vec3(c.x, Math.min(a.getY(), b.getY()) + 0.05, c.z)).a(3 + ticks * 0.03f)
                        .color(0xFF5A4A3A).life(80).send(level);
            }
            if (ticks % 10 == 1) {
                level.playSound(null, BlockPos.containing(c), GWSounds.BEAM_ROAR.get(), SoundSource.HOSTILE, 2f, 0.8f + ticks * 0.004f);
            }
        }

        /** The Masters see which way the beams are going. */
        private void report() {
            for (var p : level.players()) {
                if (p.distanceToSqr(a) > 64 * 64) continue;
                boolean bSide = b.getOwnerUUID() != null && b.getOwnerUUID().equals(p.getUUID());
                float mine = bSide ? 1 - front : front;
                int cells = 24, filled = Math.round(mine * cells);
                int left = (bSide ? cb : ca).color() & 0xFFFFFF, right = (bSide ? ca : cb).color() & 0xFFFFFF;
                Component bar = Component.literal("█".repeat(Math.max(0, filled))).withStyle(st -> st.withColor(left))
                        .append(Component.literal("█".repeat(Math.max(0, cells - filled))).withStyle(st -> st.withColor(right)));
                boolean involved = bSide || a.getOwnerUUID() != null && a.getOwnerUUID().equals(p.getUUID());
                p.displayClientMessage(Component.translatable(involved ? "grailwar.combat.struggle.bar_master" : "grailwar.combat.struggle.bar", bar), true);
            }
        }

        private void finish(@Nullable ServantEntity win) {
            over = true;
            winner = win;
            Vec3 c = contact();
            if (win == null) {
                // neither gives: the meeting point bursts and both are caught in it
                Vfx.flare(level, c, 6f, 0xFFFFFFFF, 14);
                Vfx.flash(level, c, 0.9f, 96, 0xFFFFF4E0, 12);
                Vfx.shockwave(level, c, 16, 0xFFFFF2D8, 24, true);
                Vfx.impactFrame(level, c, Vfx.INK_MONO, 5);
                Vfx.shake(level, c, 1.1f, 80, 20);
                if (enuma) SpellVisuals.enumaImpact(level, c, Math.min(a.getY(), b.getY()));
                level.playSound(null, BlockPos.containing(c), GWSounds.ENUMA_COLLISION.get(), SoundSource.HOSTILE, 3f, 0.7f);
                for (ServantEntity s : new ServantEntity[]{a, b}) {
                    if (!s.isAlive()) continue;
                    s.hurt(com.grailwar.registry.GWDamage.source(level, com.grailwar.registry.GWDamage.NOBLE_PHANTASM, null, s == a ? b : a),
                            s.getMaxHealth() * 0.12f);
                    Vec3 away = s.position().subtract(c).multiply(1, 0, 1);
                    if (away.lengthSqr() > 1e-4) s.setDeltaMovement(away.normalize().scale(1.2).add(0, 0.5, 0));
                    s.hurtMarked = true;
                }
                Terrain.crater(level, null, Terrain.surface(level, new Vec3(c.x, Math.min(a.getY(), b.getY()), c.z)), 4, Terrain.Theme.RUBBLE);
            } else {
                ServantEntity lose = win == a ? b : a;
                Vfx.flare(level, c, 4.5f, (win == a ? ca : cb).color(), 10);
                Vfx.impactFrame(level, c, win == a ? Vfx.INK_GOLD : Vfx.INK_CRIMSON, 4);
                Vfx.shake(level, c, 0.9f, 72, 16);
                level.playSound(null, BlockPos.containing(c), GWSounds.BIG_IMPACT.get(), SoundSource.HOSTILE, 2.6f, 0.9f);
                // the loser's beam breaks; the winner's carries on through and lands as it was meant to
                Vfx.burst(level, c, Vfx.P_SHARD, 24, 0.6f, 0.25f, (win == a ? cb : ca).color(), 20);
            }
            for (var p : level.players()) {
                if (p.distanceToSqr(c) > 64 * 64) continue;
                p.displayClientMessage(win == null ? Component.translatable("grailwar.combat.struggle.even", a.getName(), b.getName())
                        : Component.translatable("grailwar.combat.struggle.won", win.getName(), (win == a ? b : a).getName()), true);
            }
            // a side whose action already ended is cleaned up here; a live side clears itself on its next tick
            if (!intact(a, actionA)) STRUGGLES.remove(a);
            if (!intact(b, actionB)) STRUGGLES.remove(b);
        }
    }

    public static class NPRanks {
        public static final int E = 1;
        public static final int D = 2;
        public static final int C = 3;
        public static final int B = 4;
        public static final int A = 5;
        public static final int A_PLUS = 6;
        public static final int EX = 7;
        public static final int EX_PLUS = 8; // For NPs like Enuma Elish, Ea
    }

    /**
     * Gets the NP rank for a servant type.
     */
    public static int getNPRank(ServantType type) {
        return switch (type) {
            case GILGAMESH -> NPRanks.EX_PLUS; // Enuma Elish
            case ARTHUR, ARTORIA_ALTER -> NPRanks.EX; // Excalibur
            case EMIYA -> NPRanks.EX; // Unlimited Blade Works
            case CU_CHULAINN -> NPRanks.A_PLUS; // Gae Bolg
            case MEDUSA -> NPRanks.A_PLUS; // Bellerophon
            case HERACLES -> NPRanks.A_PLUS; // Nine Lives
            case ISKANDAR -> NPRanks.EX; // Ionioi Hetairoi
            case KARNA -> NPRanks.EX; // Vasavi Shakti
            case ACHILLES -> NPRanks.EX; // Akhilleus Kosmos
            case SIEGFRIED -> NPRanks.A_PLUS; // Balmung
            case VLAD_APOCRYPHA -> NPRanks.A_PLUS; // Kaziklu Bey
            case JEANNE -> NPRanks.EX; // La Pucelle
            case MORDRED -> NPRanks.A_PLUS; // Clarent Blood Arthur
            case ASTOLFO -> NPRanks.A; // La Black Luna
            case FRAN -> NPRanks.A; // Blasted Tree
            case SEMIRAMIS -> NPRanks.EX; // Hanging Gardens
            case ENKIDU -> NPRanks.EX; // Enuma Elish
            case RICHARD -> NPRanks.A_PLUS; // Excalibur Galatine
            case ALCIDES -> NPRanks.EX; // God Hand
            case ARCUEID -> NPRanks.EX; // Archetype Earth
            case SHIKI_RYOUGI -> NPRanks.EX; // Void Shiki
            case AOKO -> NPRanks.EX; // Fifth Magic
            case SAKURA_ALTER -> NPRanks.EX; // Angra Mainyu
            case ANGRA_MAINYU -> NPRanks.EX; // Verg Avesta
            default -> NPRanks.A; // Default A rank
        };
    }
}
