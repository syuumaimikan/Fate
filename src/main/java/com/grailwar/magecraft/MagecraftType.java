package com.grailwar.magecraft;

import com.grailwar.magecraft.effects.MagecraftEffect;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

/**
 * Represents a family/lineage magecraft that a player can inherit or awaken to.
 * Examples: Tohsaka (Jewel), Matou (Imaginary Numbers), Einzbern (Alchemy), Edelfelt (Gandr), etc.
 */
public class MagecraftType {
    public final ResourceLocation id;
    public final Component name;
    public final Component description;
    public final int primaryColor;
    public final int secondaryColor;
    public final MagecraftTier tier;
    public final List<MagecraftEffect> effects;
    public final List<ResourceLocation> compatibleOrigins;
    public final List<ResourceLocation> incompatibleOrigins;
    public final double awakeningChance; // 0.0 to 1.0
    public final int minCircuitQuality;
    public final int maxCircuitQuality;

    public MagecraftType(ResourceLocation id, Component name, Component description,
                         int primaryColor, int secondaryColor, MagecraftTier tier,
                         List<MagecraftEffect> effects, List<ResourceLocation> compatibleOrigins,
                         List<ResourceLocation> incompatibleOrigins, double awakeningChance,
                         int minCircuitQuality, int maxCircuitQuality) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.primaryColor = primaryColor;
        this.secondaryColor = secondaryColor;
        this.tier = tier;
        this.effects = effects;
        this.compatibleOrigins = compatibleOrigins;
        this.incompatibleOrigins = incompatibleOrigins;
        this.awakeningChance = awakeningChance;
        this.minCircuitQuality = minCircuitQuality;
        this.maxCircuitQuality = maxCircuitQuality;
    }

    public void onPlayerTick(Player player, PlayerMagecraftData data) {
        for (MagecraftEffect effect : effects) {
            effect.onTick(player, data);
        }
    }

    public void onPlayerJoin(Player player, PlayerMagecraftData data) {
        for (MagecraftEffect effect : effects) {
            effect.onJoin(player, data);
        }
    }

    public void onPlayerRespawn(Player player, PlayerMagecraftData data) {
        for (MagecraftEffect effect : effects) {
            effect.onRespawn(player, data);
        }
    }

    public boolean canAwaken(PlayerMagecraftData data) {
        return data.getCircuitQuality() >= minCircuitQuality &&
               data.getCircuitQuality() <= maxCircuitQuality &&
               (compatibleOrigins.isEmpty() || data.getOrigin() == null || compatibleOrigins.contains(data.getOrigin().id));
    }

    public void applyMagecraft(Player player, PlayerMagecraftData data, int skillIndex, @Nullable ItemStack catalyst) {
        if (skillIndex >= 0 && skillIndex < effects.size()) {
            effects.get(skillIndex).execute(player, data, catalyst);
        }
    }

    public CompoundTag serialize(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id.toString());
        return tag;
    }

    @Nullable
    public static MagecraftType deserialize(HolderLookup.Provider provider, CompoundTag tag) {
        // Deserialization handled by registry
        return null;
    }

    public enum MagecraftTier {
        COMMON(0xFF808080, "Common", 0.3),
        UNCOMMON(0xFF4CAF50, "Uncommon", 0.2),
        RARE(0xFF2196F3, "Rare", 0.1),
        EPIC(0xFF9C27B0, "Epic", 0.05),
        LEGENDARY(0xFFFF9800, "Legendary", 0.02),
        TRUE_MAGIC(0xFFE91E63, "True Magic", 0.001);

        public final int color;
        public final String displayName;
        public final double baseChance;

        MagecraftTier(int color, String displayName, double baseChance) {
            this.color = color;
            this.displayName = displayName;
            this.baseChance = baseChance;
        }
    }
}