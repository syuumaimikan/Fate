package com.grailwar.magecraft;

import com.grailwar.GrailWar;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

/**
 * Manager for active Reality Marble instances in a level.
 * Extends SavedData for persistent storage.
 */
public class RealityMarbleManager extends SavedData {
    private final List<RealityMarbleInstance> instances = new ArrayList<>();

    public static RealityMarbleManager get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new net.minecraft.world.level.saveddata.SavedData.Factory<RealityMarbleManager>(
                        RealityMarbleManager::new,
                        (tag, provider) -> load(tag, provider)
                ),
                GrailWar.MODID + "_reality_marbles"
        );
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        tag.put("instances", serialize(provider));
        return tag;
    }

    public static RealityMarbleManager load(CompoundTag tag, HolderLookup.Provider provider) {
        RealityMarbleManager manager = new RealityMarbleManager();
        manager.deserialize(provider, tag.getCompound("instances"));
        return manager;
    }

    public void addInstance(RealityMarbleInstance instance) {
        instances.add(instance);
        setDirty();
    }

    public void removeInstance(RealityMarbleInstance instance) {
        instances.remove(instance);
        setDirty();
    }

    public void tick() {
        instances.removeIf(instance -> {
            instance.tick();
            return instance.remainingTicks <= 0;
        });
        setDirty();
    }

    public List<RealityMarbleInstance> getActiveInstances() {
        return List.copyOf(instances);
    }

    public CompoundTag serialize(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        // Serialize active instances
        return tag;
    }

    public void deserialize(HolderLookup.Provider provider, CompoundTag tag) {
        // Deserialize instances
    }
}