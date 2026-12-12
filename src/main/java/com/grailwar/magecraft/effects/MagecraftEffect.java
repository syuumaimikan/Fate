package com.grailwar.magecraft.effects;

import com.grailwar.magecraft.PlayerMagecraftData;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/**
 * Base interface for magecraft effects that can be applied by a MagecraftType.
 * Each effect represents a specific spell or passive ability.
 */
public interface MagecraftEffect {
    /** Unique identifier for this effect */
    ResourceLocation getId();

    /** Display name */
    Component getName();

    /** Description */
    Component getDescription();

    /** Mana cost to activate */
    int getManaCost(Player player, PlayerMagecraftData data);

    /** Cooldown in ticks */
    int getCooldown(Player player, PlayerMagecraftData data);

    /** Whether this effect requires a target entity */
    boolean requiresTarget();

    /** Whether this effect requires a catalyst item */
    boolean requiresCatalyst();

    /** Execute the effect */
    void execute(Player player, PlayerMagecraftData data, @Nullable ItemStack catalyst);

    /** Called every tick while the player has this magecraft */
    default void onTick(Player player, PlayerMagecraftData data) {}

    /** Called when player joins the world */
    default void onJoin(Player player, PlayerMagecraftData data) {}

    /** Called when player respawns */
    default void onRespawn(Player player, PlayerMagecraftData data) {}

    /** Serialize to NBT */
    default CompoundTag serialize(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", getId().toString());
        return tag;
    }

    /** Deserialize from NBT */
    @Nullable
    static MagecraftEffect deserialize(HolderLookup.Provider provider, CompoundTag tag) {
        return null; // Handled by registry
    }
}