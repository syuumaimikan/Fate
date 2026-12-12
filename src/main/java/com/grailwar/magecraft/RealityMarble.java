package com.grailwar.magecraft;

import com.grailwar.GrailWar;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.attachment.AttachmentType;

import javax.annotation.Nullable;
import java.util.*;
import java.util.function.Predicate;

/**
 * Reality Marble system - the ultimate magecraft that overwrites the world with the user's inner world.
 * Examples: Unlimited Blade Works (EMIYA/Shirou), Ionioi Hetairoi (Iskandar),
 * Nameless Forest (Tsubaki), Garden of Avalon (Artoria), etc.
 */
public class RealityMarble {
    public final ResourceLocation id;
    public final Component name;
    public final Component description;
    public final int primaryColor;
    public final int secondaryColor;
    public final int deploymentCost; // Mana cost
    public final int duration; // Ticks
    public final int cooldown; // Ticks
    public final float radius; // Blocks
    public final RealityMarbleType type;
    public final List<RealityMarbleEffect> effects;
    public final Predicate<Player> canDeploy;

    public RealityMarble(ResourceLocation id, Component name, Component description,
                         int primaryColor, int secondaryColor, int deploymentCost,
                         int duration, int cooldown, float radius, RealityMarbleType type,
                         List<RealityMarbleEffect> effects, Predicate<Player> canDeploy) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.primaryColor = primaryColor;
        this.secondaryColor = secondaryColor;
        this.deploymentCost = deploymentCost;
        this.duration = duration;
        this.cooldown = cooldown;
        this.radius = radius;
        this.type = type;
        this.effects = effects;
        this.canDeploy = canDeploy;
    }

    public boolean canDeploy(Player player, PlayerMagecraftData data) {
        return canDeploy.test(player) && data.consumeMana(deploymentCost);
    }

    public void deploy(ServerLevel level, Player player, Vec3 center) {
        RealityMarbleInstance instance = new RealityMarbleInstance(this, level, player, center);
        RealityMarbleManager.get(level).addInstance(instance);
        for (RealityMarbleEffect effect : effects) {
            effect.onDeploy(instance);
        }
    }

    public CompoundTag serialize(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id.toString());
        return tag;
    }

    public enum RealityMarbleType {
        INNER_WORLD("Inner World", "Overwrites reality with user's mental landscape"),
        BOUNDED_FIELD("Bounded Field", "Creates a bounded field with specific rules"),
        CONCEPTUAL("Conceptual", "Imposes a concept onto reality"),
        ANTI_WORLD("Anti-World", "Destroys/rewrites the world itself");

        public final String displayName;
        public final String description;

        RealityMarbleType(String displayName, String description) {
            this.displayName = displayName;
            this.description = description;
        }
    }

    // Attachment for tracking active reality marbles per level
    // Note: Full attachment registration requires Codec or IAttachmentSerializer implementation
    // For now, the data is saved via the level's data storage
}