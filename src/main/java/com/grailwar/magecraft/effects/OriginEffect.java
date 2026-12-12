package com.grailwar.magecraft.effects;

import com.grailwar.magecraft.MagecraftType;
import com.grailwar.magecraft.PlayerMagecraftData;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/**
 * Base interface for Origin effects that modify player behavior based on their Origin.
 * Origins are fundamental soul orientations that passively affect magic.
 */
public interface OriginEffect {
    /** Unique identifier for this effect */
    ResourceLocation getId();

    /** Display name */
    Component getName();

    /** Description */
    Component getDescription();

    /** Called every tick while the player has this origin */
    default void onTick(Player player, PlayerMagecraftData data) {}

    /** Called when player casts a spell */
    default void onSpellCast(Player player, PlayerMagecraftData data, MagecraftType magecraft, int spellIndex) {}

    /** Called when player deals damage */
    default void onDamageDealt(Player player, PlayerMagecraftData data, float amount, boolean isMagic) {}

    /** Called when player takes damage */
    default void onDamageTaken(Player player, PlayerMagecraftData data, float amount) {}

    /** Called when player kills an entity */
    default void onKill(Player player, PlayerMagecraftData data, boolean wasMagic) {}

    /** Called when player uses an item */
    default void onItemUse(Player player, PlayerMagecraftData data, net.minecraft.world.item.ItemStack stack) {}

    /** Serialize to NBT */
    default CompoundTag serialize(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", getId().toString());
        return tag;
    }

    /** Deserialize from NBT */
    @Nullable
    static OriginEffect deserialize(HolderLookup.Provider provider, CompoundTag tag) {
        return null; // Handled by registry
    }
}