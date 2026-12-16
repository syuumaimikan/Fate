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
    public static final DeferredRegister<net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType<?>> PROCESSORS =
            DeferredRegister.create(Registries.STRUCTURE_PROCESSOR, GrailWar.MODID);

    /** Re-hangs the paintings saved in a house's structure file on the walls they were placed against. */
    public static final DeferredHolder<net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType<?>,
            net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType<HangingProcessor>> HANGING =
            PROCESSORS.register("hanging", () -> () -> HangingProcessor.CODEC);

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

    // Nasuverse structures
    public static final DeferredHolder<Structure, ClockTowerStructure> CLOCK_TOWER = STRUCTURES.register("clock_tower",
            () -> new ClockTowerStructure(DEFAULT_SETTINGS));

    public static final DeferredHolder<Structure, MageAssociationStructure> MAGE_ASSOCIATION = STRUCTURES.register("mage_association",
            () -> new MageAssociationStructure(DEFAULT_SETTINGS));

    public static final DeferredHolder<Structure, ChurchHeadquartersStructure> CHURCH_HQ = STRUCTURES.register("church_hq",
            () -> new ChurchHeadquartersStructure(DEFAULT_SETTINGS));

    public static final DeferredHolder<Structure, LeyLineNodeStructure> LEY_LINE_NODE = STRUCTURES.register("ley_line_node",
            () -> new LeyLineNodeStructure(DEFAULT_SETTINGS));

    public static final DeferredHolder<Structure, SpiritualLandStructure> SPIRITUAL_LAND = STRUCTURES.register("spiritual_land",
            () -> new SpiritualLandStructure(DEFAULT_SETTINGS));

    public static final DeferredHolder<Structure, WorkshopStructure> WORKSHOP = STRUCTURES.register("workshop",
            () -> new WorkshopStructure(DEFAULT_SETTINGS));

    private ModStructures() {}
}