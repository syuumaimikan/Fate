package com.grailwar.structure;

import com.grailwar.GrailWar;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModStructures {
    public static final DeferredRegister<Structure> STRUCTURES = DeferredRegister.create(Registries.STRUCTURE, GrailWar.MODID);
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, GrailWar.MODID);

    // Structures
    // public static final DeferredHolder<Structure, HolyGrailStructure> HOLY_GRAIL = STRUCTURES.register("holy_grail", () ->
    //         new HolyGrailStructure(StructureSettings.DEFAULT));

    // public static final DeferredHolder<Structure, ChurchStructure> CHURCH = STRUCTURES.register("church", () ->
    //         new ChurchStructure(StructureSettings.DEFAULT));

    // public static final DeferredHolder<Structure, CastleStructure> CASTLE = STRUCTURES.register("castle", () ->
    //         new CastleStructure(StructureSettings.DEFAULT));

    // Structure Types
    // public static final DeferredHolder<StructureType<?>, StructureType<HolyGrailStructure>> TYPE_HOLY_GRAIL =
    //         STRUCTURE_TYPES.register("holy_grail", () -> () -> HolyGrailStructure.CODEC);

    // public static final DeferredHolder<StructureType<?>, StructureType<ChurchStructure>> TYPE_CHURCH =
    //         STRUCTURE_TYPES.register("church", () -> () -> ChurchStructure.CODEC);

    // public static final DeferredHolder<StructureType<?>, StructureType<CastleStructure>> TYPE_CASTLE =
    //         STRUCTURE_TYPES.register("castle", () -> () -> CastleStructure.CODEC);

    // Structure Pieces
    // public static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE_HOLY_GRAIL =
    //         STRUCTURE_TYPES.register("holy_grail_piece", () -> new StructurePieceType(HolyGrailStructure.Pieces.HolyGrailPiece::new));

    // public static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE_CHURCH =
    //         STRUCTURE_TYPES.register("church_piece", () -> new StructurePieceType(ChurchStructure.Pieces.ChurchPiece::new));

    // public static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE_CASTLE =
    //         STRUCTURE_TYPES.register("castle_piece", () -> new StructurePieceType(CastleStructure.Pieces.CastlePiece::new));

    private ModStructures() {}
}