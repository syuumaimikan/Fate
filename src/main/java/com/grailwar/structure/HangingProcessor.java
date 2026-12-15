package com.grailwar.structure;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.jetbrains.annotations.Nullable;

/**
 * Paintings and item frames remember the block they hang on in world coordinates, so one saved in a structure file
 * would hang on a block far from where the structure is built. This points each one at the block it was actually
 * placed against.
 */
public final class HangingProcessor extends StructureProcessor {
    public static final HangingProcessor INSTANCE = new HangingProcessor();
    public static final MapCodec<HangingProcessor> CODEC = MapCodec.unit(() -> INSTANCE);

    private HangingProcessor() {}

    @Override
    public StructureTemplate.StructureEntityInfo processEntity(LevelReader level, BlockPos seedPos, StructureTemplate.StructureEntityInfo rawEntityInfo,
                                                               StructureTemplate.StructureEntityInfo entityInfo, StructurePlaceSettings settings,
                                                               @Nullable StructureTemplate template) {
        if (!entityInfo.nbt.contains("TileX")) return entityInfo;
        CompoundTag nbt = entityInfo.nbt.copy();
        BlockPos at = entityInfo.blockPos;
        nbt.putInt("TileX", at.getX());
        nbt.putInt("TileY", at.getY());
        nbt.putInt("TileZ", at.getZ());
        return new StructureTemplate.StructureEntityInfo(entityInfo.pos, at, nbt);
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return ModStructures.HANGING.get();
    }
}
