package com.grailwar.combat;

import com.grailwar.core.ServantType;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import com.grailwar.vfx.VfxMath;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * NP Clash System - Handles Noble Phantasm collisions and cancellations.
 * When two NPs collide, they can clash, cancel, or one can overpower the other.
 * Based on Fate lore: higher rank NPs win, same rank = clash, EX rank special rules.
 */
public class NPClashSystem {
    private static final Map<UUID, ActiveNP> activeNPs = new ConcurrentHashMap<>();
    private static final Map<UUID, ClashResult> pendingClashes = new ConcurrentHashMap<>();

    public record ActiveNP(
            UUID id,
            ServantEntity caster,
            ServantType npType,
            int npRank, // 1=E to 7=EX, 8=EX+
            Vec3 origin,
            Vec3 direction,
            float power,
            int remainingTicks,
            int maxTicks,
            NPClashType clashType
    ) {}

    public enum NPClashType {
        BEAM,        // Linear beam (Excalibur, Gae Bolg thrown, Enuma Elish)
        PROJECTILE,  // Thrown/projectile (Gate of Babylon, thrown NPs)
        AREA,        // Area effect (Ionioi Hetairoi, Unlimited Blade Works)
        MELEE,       // Melee range NP (Nine Lives, Tsubame Gaeshi)
        REALITY_MARBLE // Reality Marble deployment
    }

    public record ClashResult(
            UUID np1Id,
            UUID np2Id,
            ServantEntity caster1,
            ServantEntity caster2,
            ClashOutcome outcome,
            int clashPower,
            Vec3 clashPosition
    ) {}

    public enum ClashOutcome {
        NP1_WINS,      // NP1 overpowers NP2
        NP2_WINS,      // NP2 overpowers NP1
        MUTUAL_CANCEL, // Both NPs cancel out
        PERFECT_CLASH, // Perfect clash - both take damage, shockwave
        NP1_DOMINATES, // NP1 vastly superior (2+ rank difference)
        NP2_DOMINATES  // NP2 vastly superior
    }

    /**
     * Registers a new active Noble Phantasm for clash detection.
     */
    public static UUID registerNP(ServantEntity caster, ServantType npType, int npRank,
                                   Vec3 origin, Vec3 direction, float power, int durationTicks,
                                   NPClashType clashType) {
        UUID id = UUID.randomUUID();
        ActiveNP np = new ActiveNP(id, caster, npType, npRank, origin, direction, power, durationTicks, durationTicks, clashType);
        activeNPs.put(id, np);

        // Check for immediate clashes with existing NPs
        checkClashes(np);

        return id;
    }

    /**
     * Checks for clashes between the new NP and all existing active NPs.
     */
    private static void checkClashes(ActiveNP newNP) {
        for (ActiveNP existingNP : activeNPs.values()) {
            if (existingNP.id.equals(newNP.id)) continue;
            if (existingNP.caster.getUUID().equals(newNP.caster.getUUID())) continue; // Same caster

            // Check if NPs are on collision course
            if (willClash(newNP, existingNP)) {
                Vec3 clashPos = calculateClashPosition(newNP, existingNP);
                int clashTime = calculateClashTime(newNP, existingNP, clashPos);

                // Schedule clash resolution
                pendingClashes.put(UUID.randomUUID(), new ClashResult(
                        newNP.id, existingNP.id, newNP.caster, existingNP.caster,
                        ClashOutcome.MUTUAL_CANCEL, 0, clashPos
                ));

                // Visual indicator of impending clash
                if (newNP.caster.level() instanceof ServerLevel serverLevel) {
                    Vfx.of(VfxKind.GATHER, clashPos).a(5f).b(4).color(0xFFFFFFFF).life(clashTime).variant(Vfx.P_GLOW).send(serverLevel);
                    Vfx.of(VfxKind.CIRCLE, clashPos).a(8f).b(2).d(12).colors(0xFFFFFFFF, 0xFFFFD700).life(clashTime).variant(Vfx.TEX_SUMMON).send(serverLevel);
                }
            }
        }
    }

    /**
     * Determines if two NPs will clash based on their trajectories.
     */
    private static boolean willClash(ActiveNP np1, ActiveNP np2) {
        // Simplified: check if paths intersect within range
        double distance = np1.origin.distanceTo(np2.origin);
        if (distance > 100) return false; // Too far

        // Check if directions are roughly opposite (heading towards each other)
        double dot = np1.direction.dot(np2.direction);
        return dot < -0.3; // Roughly opposite directions
    }

    /**
     * Calculates the position where two NPs will clash.
     */
    private static Vec3 calculateClashPosition(ActiveNP np1, ActiveNP np2) {
        // Simplified: midpoint between origins, adjusted by power
        double totalPower = np1.power + np2.power;
        double ratio = np1.power / totalPower;
        return np1.origin.lerp(np2.origin, ratio);
    }

    /**
     * Calculates when the clash will occur (in ticks).
     */
    private static int calculateClashTime(ActiveNP np1, ActiveNP np2, Vec3 clashPos) {
        double dist1 = np1.origin.distanceTo(clashPos);
        double dist2 = np2.origin.distanceTo(clashPos);
        double speed1 = np1.power * 0.1;
        double speed2 = np2.power * 0.1;
        return (int) Math.min(dist1 / Math.max(speed1, 0.1), dist2 / Math.max(speed2, 0.1));
    }

    /**
     * Resolves a clash between two NPs.
     */
    public static ClashOutcome resolveClash(ActiveNP np1, ActiveNP np2, Vec3 clashPos, ServerLevel level) {
        int rankDiff = np1.npRank - np2.npRank;
        double powerRatio = np1.power / Math.max(np2.power, 0.001);

        // EX+ rank special handling
        if (np1.npRank >= 8 && np2.npRank < 8) return ClashOutcome.NP1_DOMINATES;
        if (np2.npRank >= 8 && np1.npRank < 8) return ClashOutcome.NP2_DOMINATES;

        // Rank difference of 2+ = domination
        if (rankDiff >= 2) return ClashOutcome.NP1_DOMINATES;
        if (rankDiff <= -2) return ClashOutcome.NP2_DOMINATES;

        // Same rank or 1 rank difference
        if (rankDiff == 0) {
            // Perfect clash if power is similar
            if (powerRatio > 0.7 && powerRatio < 1.4) {
                triggerPerfectClash(np1, np2, clashPos, level);
                return ClashOutcome.PERFECT_CLASH;
            }
            return powerRatio > 1.0 ? ClashOutcome.NP1_WINS : ClashOutcome.NP2_WINS;
        }

        // 1 rank difference
        if (rankDiff == 1) {
            if (powerRatio > 1.5) return ClashOutcome.NP1_WINS;
            triggerPerfectClash(np1, np2, clashPos, level);
            return ClashOutcome.PERFECT_CLASH;
        }

        if (rankDiff == -1) {
            if (powerRatio < 0.67) return ClashOutcome.NP2_WINS;
            triggerPerfectClash(np1, np2, clashPos, level);
            return ClashOutcome.PERFECT_CLASH;
        }

        return ClashOutcome.MUTUAL_CANCEL;
    }

    /**
     * Triggers a perfect clash - cinematic event with shockwave and damage to both casters.
     */
    private static void triggerPerfectClash(ActiveNP np1, ActiveNP np2, Vec3 clashPos, ServerLevel level) {
        // Massive shockwave
        Vfx.of(VfxKind.SHOCKWAVE, clashPos.add(0, 0.2, 0)).a(30).b(1).color(0xFFFFFFFF).life(50).variant(1).send(level);
        Vfx.flash(level, clashPos, 2.5f, 256, 0xFFFFFFFF, 100);
        Vfx.shake(level, clashPos, 3.0f, 256, 100);

        // Sound
        level.playSound(null, BlockPos.containing(clashPos), GWSounds.EXPLOSION.get(), net.minecraft.sounds.SoundSource.HOSTILE, 3.0f, 0.5f);
        level.playSound(null, BlockPos.containing(clashPos), GWSounds.LASER.get(), net.minecraft.sounds.SoundSource.HOSTILE, 2.0f, 0.7f);

        // Visual clash effect - beam collision
        for (int i = 0; i < 50; i++) {
            double angle = Math.random() * Math.PI * 2;
            double radius = 5 + Math.random() * 15;
            Vec3 p = clashPos.add(Math.cos(angle) * radius, 1 + Math.random() * 5, Math.sin(angle) * radius);
            Vfx.of(VfxKind.BEAM, p).dir(new Vec3((Math.random() - 0.5) * 2, -1, (Math.random() - 0.5) * 2).normalize().scale(3))
                    .a(0.3f).b(3).colors(0xFFFFFFFF, 0xFFFFD700).life(20).variant(1).send(level);
        }

        // Damage both casters (perfect clash hurts both)
        np1.caster.hurt(np1.caster.damageSources().magic(), np1.caster.getMaxHealth() * 0.15f);
        np2.caster.hurt(np2.caster.damageSources().magic(), np2.caster.getMaxHealth() * 0.15f);

        // Knockback
        Vec3 kb1 = np1.direction.scale(-1).normalize().scale(2).add(0, 0.5, 0);
        Vec3 kb2 = np2.direction.scale(-1).normalize().scale(2).add(0, 0.5, 0);
        np1.caster.setDeltaMovement(np1.caster.getDeltaMovement().add(kb1));
        np2.caster.setDeltaMovement(np2.caster.getDeltaMovement().add(kb2));

        // Announce clash
        if (level.getServer() != null) {
            level.getServer().getPlayerList().broadcastSystemMessage(
                    Component.translatable("grailwar.np.clash_perfect", np1.caster.getName(), np2.caster.getName()), false);
        }
    }

    /**
     * Processes all active NPs each tick - updates positions, checks for clashes, handles expirations.
     */
    public static void tick(ServerLevel level) {
        List<UUID> toRemove = new ArrayList<>();

        for (ActiveNP np : activeNPs.values()) {
            // Update remaining time
            ActiveNP updated = new ActiveNP(
                    np.id, np.caster, np.npType, np.npRank, np.origin, np.direction, np.power,
                    np.remainingTicks - 1, np.maxTicks, np.clashType
            );

            if (updated.remainingTicks <= 0) {
                toRemove.add(np.id);
                continue;
            }

            // Update origin based on direction and speed (for beam/projectile types)
            if (np.clashType == NPClashType.BEAM || np.clashType == NPClashType.PROJECTILE) {
                Vec3 newOrigin = np.origin.add(np.direction.scale(np.power * 0.1f));
                updated = new ActiveNP(
                        np.id, np.caster, np.npType, np.npRank, newOrigin, np.direction, np.power,
                        np.remainingTicks - 1, np.maxTicks, np.clashType
                );
            }

            activeNPs.put(np.id, updated);
        }

        // Remove expired NPs
        for (UUID id : toRemove) {
            activeNPs.remove(id);
        }

        // Process pending clashes
        processPendingClashes(level);
    }

    /**
     * Processes all pending clash resolutions.
     */
    private static void processPendingClashes(ServerLevel level) {
        List<UUID> toRemove = new ArrayList<>();

        for (Map.Entry<UUID, ClashResult> entry : pendingClashes.entrySet()) {
            ClashResult clash = entry.getValue();
            ActiveNP np1 = activeNPs.get(clash.np1Id);
            ActiveNP np2 = activeNPs.get(clash.np2Id);

            if (np1 == null || np2 == null) {
                toRemove.add(entry.getKey());
                continue;
            }

            // Resolve the clash
            ClashOutcome outcome = resolveClash(np1, np2, clash.clashPosition(), level);

            // Apply outcome
            applyClashOutcome(outcome, np1, np2, clash.clashPosition(), level);

            toRemove.add(entry.getKey());
        }

        for (UUID id : toRemove) {
            pendingClashes.remove(id);
        }
    }

    /**
     * Applies the result of a clash resolution.
     */
    private static void applyClashOutcome(ClashOutcome outcome, ActiveNP np1, ActiveNP np2, Vec3 clashPos, ServerLevel level) {
        switch (outcome) {
            case NP1_WINS -> {
                // NP1 continues, NP2 is cancelled
                activeNPs.remove(np2.id);
                Vfx.of(VfxKind.BURST, clashPos).a(0.4f).b(20).colors(0xFFFFD700, 0xFFB01E1E).life(20).send(level);
                announceClashResult(level, np1, np2, "grailwar.np.clash_win");
            }
            case NP2_WINS -> {
                activeNPs.remove(np1.id);
                Vfx.of(VfxKind.BURST, clashPos).a(0.4f).b(20).colors(0xFFFFD700, 0xFFB01E1E).life(20).send(level);
                announceClashResult(level, np2, np1, "grailwar.np.clash_win");
            }
            case NP1_DOMINATES -> {
                activeNPs.remove(np2.id);
                // NP1 powers up from absorbing NP2
                ActiveNP empowered = new ActiveNP(
                        np1.id, np1.caster, np1.npType, np1.npRank,
                        np1.origin, np1.direction, np1.power * 1.5f,
                        np1.remainingTicks, np1.maxTicks, np1.clashType
                );
                activeNPs.put(np1.id, empowered);
                Vfx.of(VfxKind.PILLAR, clashPos).a(5f).b(50).colors(0xFFFFD700, 0xFFFFFFFF).life(60).range(256).send(level);
                announceClashResult(level, np1, np2, "grailwar.np.clash_dominate");
            }
            case NP2_DOMINATES -> {
                activeNPs.remove(np1.id);
                ActiveNP empowered = new ActiveNP(
                        np2.id, np2.caster, np2.npType, np2.npRank,
                        np2.origin, np2.direction, np2.power * 1.5f,
                        np2.remainingTicks, np2.maxTicks, np2.clashType
                );
                activeNPs.put(np2.id, empowered);
                Vfx.of(VfxKind.PILLAR, clashPos).a(5f).b(50).colors(0xFFFFD700, 0xFFFFFFFF).life(60).range(256).send(level);
                announceClashResult(level, np2, np1, "grailwar.np.clash_dominate");
            }
            case MUTUAL_CANCEL -> {
                activeNPs.remove(np1.id);
                activeNPs.remove(np2.id);
                Vfx.of(VfxKind.SHOCKWAVE, clashPos.add(0, 0.2, 0)).a(20).b(1).color(0xFFFFFFFF).life(40).send(level);
                Vfx.flash(level, clashPos, 2.0f, 256, 0xFFFFFFFF, 80);
                announceClashResult(level, np1, np2, "grailwar.np.clash_cancel");
            }
            case PERFECT_CLASH -> {
                // Both continue but weakened
                ActiveNP weakened1 = new ActiveNP(
                        np1.id, np1.caster, np1.npType, np1.npRank,
                        np1.origin, np1.direction, np1.power * 0.6f,
                        np1.remainingTicks, np1.maxTicks, np1.clashType
                );
                ActiveNP weakened2 = new ActiveNP(
                        np2.id, np2.caster, np2.npType, np2.npRank,
                        np2.origin, np2.direction, np2.power * 0.6f,
                        np2.remainingTicks, np2.maxTicks, np2.clashType
                );
                activeNPs.put(np1.id, weakened1);
                activeNPs.put(np2.id, weakened2);
            }
        }
    }

    private static void announceClashResult(ServerLevel level, ActiveNP winner, ActiveNP loser, String translationKey) {
        if (level.getServer() != null) {
            level.getServer().getPlayerList().broadcastSystemMessage(
                    Component.translatable(translationKey, winner.caster.getName(), loser.caster.getName()), false);
        }
    }

    /**
     * Gets all active NPs for rendering/UI.
     */
    public static Collection<ActiveNP> getActiveNPs() {
        return Collections.unmodifiableCollection(activeNPs.values());
    }

    /**
     * Cancels a specific NP (e.g., when caster dies or cancels manually).
     */
    public static void cancelNP(UUID npId) {
        activeNPs.remove(npId);
    }

    /**
     * Cancels all NPs from a specific caster.
     */
    public static void cancelAllNPsFrom(ServantEntity caster) {
        activeNPs.entrySet().removeIf(entry -> entry.getValue().caster().equals(caster));
    }

    /**
     * NP Rank constants for easy reference.
     */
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