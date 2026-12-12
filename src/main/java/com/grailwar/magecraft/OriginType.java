package com.grailwar.magecraft;

import com.grailwar.magecraft.effects.OriginEffect;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Represents a player's Origin - the fundamental orientation of their soul/magic circuits.
 * Determines their natural affinity and potential unique magecraft.
 * Examples: "Severing", "Binding", "Consumption", "Restoration", "Sword", "Flame", etc.
 */
public class OriginType {
    public final ResourceLocation id;
    public final Component name;
    public final Component description;
    public final int primaryColor;
    public final int secondaryColor;
    public final OriginRarity rarity;
    public final List<OriginEffect> effects;
    public final List<ResourceLocation> compatibleElements;
    public final List<ResourceLocation> incompatibleElements;
    public final double manifestationChance; // 0.0 to 1.0
    public final boolean grantsUniqueMagecraft;

    public OriginType(ResourceLocation id, Component name, Component description,
                      int primaryColor, int secondaryColor, OriginRarity rarity,
                      List<OriginEffect> effects, List<ResourceLocation> compatibleElements,
                      List<ResourceLocation> incompatibleElements, double manifestationChance,
                      boolean grantsUniqueMagecraft) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.primaryColor = primaryColor;
        this.secondaryColor = secondaryColor;
        this.rarity = rarity;
        this.effects = effects;
        this.compatibleElements = compatibleElements;
        this.incompatibleElements = incompatibleElements;
        this.manifestationChance = manifestationChance;
        this.grantsUniqueMagecraft = grantsUniqueMagecraft;
    }

    public void onPlayerTick(Player player, PlayerMagecraftData data) {
        for (OriginEffect effect : effects) {
            effect.onTick(player, data);
        }
    }

    public void onSpellCast(Player player, PlayerMagecraftData data, MagecraftType magecraft, int spellIndex) {
        for (OriginEffect effect : effects) {
            effect.onSpellCast(player, data, magecraft, spellIndex);
        }
    }

    public void onDamageDealt(Player player, PlayerMagecraftData data, float amount, boolean isMagic) {
        for (OriginEffect effect : effects) {
            effect.onDamageDealt(player, data, amount, isMagic);
        }
    }

    public void onDamageTaken(Player player, PlayerMagecraftData data, float amount) {
        for (OriginEffect effect : effects) {
            effect.onDamageTaken(player, data, amount);
        }
    }

    public CompoundTag serialize(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id.toString());
        return tag;
    }

    @Nullable
    public static OriginType deserialize(HolderLookup.Provider provider, CompoundTag tag) {
        return null;
    }

    public enum OriginRarity {
        COMMON(0xFF808080, "Common", 0.4),
        UNCOMMON(0xFF4CAF50, "Uncommon", 0.25),
        RARE(0xFF2196F3, "Rare", 0.15),
        EPIC(0xFF9C27B0, "Epic", 0.08),
        LEGENDARY(0xFFFF9800, "Legendary", 0.03),
        UNIQUE(0xFFE91E63, "Unique", 0.01);

        public final int color;
        public final String displayName;
        public final double baseChance;

        OriginRarity(int color, String displayName, double baseChance) {
            this.color = color;
            this.displayName = displayName;
            this.baseChance = baseChance;
        }
    }
}