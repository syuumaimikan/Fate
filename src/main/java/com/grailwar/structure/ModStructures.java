package com.grailwar.structure;

import com.grailwar.GrailWar;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModStructures {
    public static final DeferredRegister<Structure> STRUCTURES = DeferredRegister.create(Registries.STRUCTURE, GrailWar.MODID);

    // Default structure settings - empty biome set (structures are placed programmatically by GrailWarManager)
    private static final Structure.StructureSettings DEFAULT_SETTINGS = new Structure.StructureSettings(
            HolderSet.direct()
    );

    // Structures
    public static final DeferredHolder<Structure, HolyGrailStructure> HOLY_GRAIL = STRUCTURES.register("holy_grail",
            () -> new HolyGrailStructure(DEFAULT_SETTINGS));

    public static final DeferredHolder<Structure, ChurchStructure> CHURCH = STRUCTURES.register("church",
            () -> new ChurchStructure(DEFAULT_SETTINGS));

    public static final DeferredHolder<Structure, CastleStructure> CASTLE = STRUCTURES.register("castle",
            () -> new CastleStructure(DEFAULT_SETTINGS));

    private ModStructures() {}
}