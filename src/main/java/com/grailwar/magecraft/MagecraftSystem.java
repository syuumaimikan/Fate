package com.grailwar.magecraft;

import com.grailwar.GrailWar;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Magecraft System - Registration and initialization.
 * Note: MagecraftTypes, OriginTypes, and ElementalAffinities are registered via Data Packs (JSON files)
 * in data/grailwar/magecraft_types/, data/grailwar/origin_types/, data/grailwar/elemental_affinities/
 */
public class MagecraftSystem {
    // These are registered via Data Packs, not code
    // public static final DeferredRegister<MagecraftType> MAGECRAFT_TYPES = DeferredRegister.create(Registries.DATA_PACK_REGISTRY, GrailWar.MODID);
    // public static final DeferredRegister<OriginType> ORIGIN_TYPES = DeferredRegister.create(Registries.DATA_PACK_REGISTRY, GrailWar.MODID);
    // public static final DeferredRegister<ElementalAffinity> ELEMENTAL_AFFINITIES = DeferredRegister.create(Registries.DATA_PACK_REGISTRY, GrailWar.MODID);

    public static void init() {
        // Initialize magecraft system
    }
}