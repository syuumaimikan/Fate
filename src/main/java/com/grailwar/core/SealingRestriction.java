package com.grailwar.core;

import net.minecraft.network.chat.Component;

/**
 * Individual restrictions that can be applied by a sealing designation.
 */
public enum SealingRestriction {
    /** Reduces natural mana regeneration. */
    MANA_DRAIN_LOW(0.15f),
    MANA_DRAIN_MEDIUM(0.35f),
    MANA_DRAIN_HIGH(0.6f),
    MANA_DRAIN_TOTAL(0.9f),

    /** Seals lower-tier skills. */
    SKILL_SEAL_MINOR(1),
    /** Seals all active skills. */
    SKILL_SEAL_MAJOR(3),
    /** Seals all skills including passives. */
    SKILL_SEAL_TOTAL(8),

    /** Delays NP charge gain. */
    NP_DELAY(0.5f),
    /** Completely blocks NP usage. */
    NP_BLOCKED(0f),

    /** Halves base stats (health, attack, armor, speed). */
    STATS_HALVED(0.5f),

    /** Attracts Enforcer attention (passive). */
    ENFORCER_INTEREST(1),
    /** Actively hunted by Enforcers. */
    ENFORCER_HUNT(2),
    /** Enforcers guard the sealed entity. */
    ENFORCER_GUARD(3),

    /** Contract with Master becomes unstable. */
    CONTRACT_UNSTABLE(0.1f),

    /** Forces spirit form only - cannot materialize. */
    SPIRIT_FORM_ONLY(1);

    public final float value;

    SealingRestriction(float value) {
        this.value = value;
    }
}
