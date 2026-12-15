package com.grailwar.vfx;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/**
 * How a magus holds their body while working a craft: a finger pointed for a curse, an arm flung for a thrown
 * jewel, both hands held out through a chant. Sent to every client nearby and played on the player's arms.
 */
public final class CastPose {
    public static final int POINT = 0, THROW = 1, CHANT = 2, RAISE = 3, SLASH = 4, STRIKE = 5, EYES = 6, SPREAD = 7;

    private CastPose() {}

    /** Plays {@code pose} on {@code e}'s arms for {@code ticks}. */
    public static void play(Level level, Entity e, int pose, int ticks) {
        Vfx.of(VfxKind.CAST_POSE, e.position()).follow(e).variant(pose).life(ticks).range(64).send(level);
    }

    /** How long each pose is held when it is not a chant. */
    public static int length(int pose) {
        return switch (pose) {
            case SPREAD, EYES -> 16;
            case RAISE -> 14;
            case STRIKE -> 8;
            default -> 10;
        };
    }
}
