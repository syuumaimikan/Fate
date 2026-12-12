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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** Resolves two live casts at the release frame, before either canceled action applies damage. */
public final class NPClashSystem {
    private static final double AIM_TOLERANCE_SQR = 2.25 * 2.25;

    private NPClashSystem() {}

    public static boolean beforeActionTick(ServantEntity caster, ServantAction.Clash cast, int tick) {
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
