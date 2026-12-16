package com.grailwar.core;

import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

import javax.annotation.Nullable;

/**
 * The Clock Tower's sealing designation hierarchy.
 * Each level represents an escalating degree of restriction and surveillance.
 */
public enum SealingDesignation implements StringRepresentable {
    /** No designation - normal magus/servant. */
    NONE("none", 0xFFFFFF, Component.translatable("grailwar.sealing.none"),
            Component.translatable("grailwar.sealing.none.desc")),

    /** Under active surveillance by the Clock Tower. Limited restrictions. */
    MONITORED("monitored", 0xFFFF80, Component.translatable("grailwar.sealing.monitored"),
            Component.translatable("grailwar.sealing.monitored.desc"),
            SealingRestriction.MANA_DRAIN_LOW),

    /** Formally designated as dangerous. Significant restrictions applied. */
    DESIGNATED("designated", 0xFF8040, Component.translatable("grailwar.sealing.designated"),
            Component.translatable("grailwar.sealing.designated.desc"),
            SealingRestriction.MANA_DRAIN_MEDIUM, SealingRestriction.SKILL_SEAL_MINOR,
            SealingRestriction.NP_DELAY, SealingRestriction.ENFORCER_INTEREST),

    /** Forbidden magecraft/servant. Heavy restrictions and active hunting. */
    FORBIDDEN("forbidden", 0xFF2020, Component.translatable("grailwar.sealing.forbidden"),
            Component.translatable("grailwar.sealing.forbidden.desc"),
            SealingRestriction.MANA_DRAIN_HIGH, SealingRestriction.SKILL_SEAL_MAJOR,
            SealingRestriction.NP_BLOCKED, SealingRestriction.ENFORCER_HUNT,
            SealingRestriction.CONTRACT_UNSTABLE),

    /** Fully sealed by a sealing ritual. Near-total suppression. */
    SEALED("sealed", 0x202020, Component.translatable("grailwar.sealing.sealed"),
            Component.translatable("grailwar.sealing.sealed.desc"),
            SealingRestriction.MANA_DRAIN_TOTAL, SealingRestriction.SKILL_SEAL_TOTAL,
            SealingRestriction.NP_BLOCKED, SealingRestriction.STATS_HALVED,
            SealingRestriction.ENFORCER_GUARD, SealingRestriction.SPIRIT_FORM_ONLY);

    public final String id;
    public final int color;
    public final Component name;
    public final Component description;
    public final SealingRestriction[] restrictions;

    SealingDesignation(String id, int color, Component name, Component description, SealingRestriction... restrictions) {
        this.id = id;
        this.color = color;
        this.name = name;
        this.description = description;
        this.restrictions = restrictions;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    /** Whether this designation has any restrictions. */
    public boolean hasRestrictions() {
        return restrictions.length > 0;
    }

    /** Whether this designation includes a specific restriction. */
    public boolean hasRestriction(SealingRestriction restriction) {
        for (SealingRestriction r : restrictions) if (r == restriction) return true;
        return false;
    }

    /** The severity level (0-4). Higher = more severe. */
    public int severity() {
        return ordinal();
    }

    /** Whether this is at least as severe as the given designation. */
    public boolean atLeast(SealingDesignation other) {
        return ordinal() >= other.ordinal();
    }

    /** Gets the next higher designation, or null if already at maximum. */
    @Nullable
    public SealingDesignation escalate() {
        if (ordinal() < values().length - 1) return values()[ordinal() + 1];
        return null;
    }

    /** Gets the next lower designation, or null if already at minimum. */
    @Nullable
    public SealingDesignation deescalate() {
        if (ordinal() > 0) return values()[ordinal() - 1];
        return null;
    }

    @Nullable
    public static SealingDesignation byId(String id) {
        for (SealingDesignation d : values()) if (d.id.equals(id)) return d;
        return null;
    }

    /** All designations that have restrictions (excludes NONE). */
    public static SealingDesignation[] restricted() {
        return new SealingDesignation[]{MONITORED, DESIGNATED, FORBIDDEN, SEALED};
    }
}

/**
 * Individual restrictions that can be applied by a sealing designation.
 */
enum SealingRestriction {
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