package com.grailwar.magecraft;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.Map;

/**
 * Represents a player's elemental affinities for the five great elements + imaginary.
 * Determines spell effectiveness and learning speed.
 */
public class ElementalAffinity {
    public final ResourceLocation id;
    public final Component name;
    public final Component description;
    public final int color;
    public final AffinityLevel baseLevel;

    public ElementalAffinity(ResourceLocation id, Component name, Component description,
                             int color, AffinityLevel baseLevel) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.color = color;
        this.baseLevel = baseLevel;
    }

    public double getSpellPowerMultiplier(AffinityLevel playerLevel) {
        return switch (playerLevel) {
            case NONE -> 0.0;
            case POOR -> 0.5;
            case AVERAGE -> 1.0;
            case GOOD -> 1.3;
            case EXCELLENT -> 1.6;
            case PRIME -> 2.0;
        };
    }

    public double getLearningSpeedMultiplier(AffinityLevel playerLevel) {
        return switch (playerLevel) {
            case NONE -> 0.0;
            case POOR -> 0.5;
            case AVERAGE -> 1.0;
            case GOOD -> 1.5;
            case EXCELLENT -> 2.0;
            case PRIME -> 3.0;
        };
    }

    public CompoundTag serialize(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id.toString());
        return tag;
    }

    @Nullable
    public static ElementalAffinity deserialize(HolderLookup.Provider provider, CompoundTag tag) {
        return null;
    }

    public enum AffinityLevel {
        NONE(0, "None", 0xFF808080),
        POOR(1, "Poor", 0xFF9E9E9E),
        AVERAGE(2, "Average", 0xFFBDBDBD),
        GOOD(3, "Good", 0xFFE0E0E0),
        EXCELLENT(4, "Excellent", 0xFFFFFFFF),
        PRIME(5, "Prime", 0xFFFFD700);

        public final int level;
        public final String displayName;
        public final int color;

        AffinityLevel(int level, String displayName, int color) {
            this.level = level;
            this.displayName = displayName;
            this.color = color;
        }
    }

    // Standard Fate elements
    public static final ResourceLocation FIRE = ResourceLocation.fromNamespaceAndPath("grailwar", "fire");
    public static final ResourceLocation WATER = ResourceLocation.fromNamespaceAndPath("grailwar", "water");
    public static final ResourceLocation EARTH = ResourceLocation.fromNamespaceAndPath("grailwar", "earth");
    public static final ResourceLocation WIND = ResourceLocation.fromNamespaceAndPath("grailwar", "wind");
    public static final ResourceLocation VOID = ResourceLocation.fromNamespaceAndPath("grailwar", "void"); // Ether/Imaginary
    public static final ResourceLocation IMAGINARY = ResourceLocation.fromNamespaceAndPath("grailwar", "imaginary"); // Imaginary Numbers
}