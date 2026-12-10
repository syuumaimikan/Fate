package com.grailwar.structure;

import com.grailwar.registry.GWBlocks;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.Optional;

/**
 * Church Structure - spawns a church with altar and summoning circle
 * Provides a location for Masters to form contracts
 */
public class ChurchStructure extends Structure {
    public static final Codec<ChurchStructure> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(Structure.settingsCodec(instance))
                    .apply(instance, ChurchStructure::new));

    public ChurchStructure(Structure.StructureSettings settings) {
        super(settings);
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        return Optional.empty();
    }

    @Override
    public StructureType<?> type() {
        return () -> (com.mojang.serialization.MapCodec<Structure>) CODEC;
    }

    /**
     * Generates the Church structure at the given position
     */
    public static void generateChurchStructure(WorldGenLevel level, BlockPos center) {
        // Foundation
        for (int x = -6; x <= 6; x++) {
            for (int z = -8; z <= 8; z++) {
                BlockPos bp = center.offset(x, -1, z);
                level.setBlock(bp, Blocks.STONE_BRICKS.defaultBlockState(), 2);
            }
        }

        // Floor
        for (int x = -5; x <= 5; x++) {
            for (int z = -7; z <= 7; z++) {
                BlockPos bp = center.offset(x, 0, z);
                level.setBlock(bp, Blocks.POLISHED_ANDESITE.defaultBlockState(), 2);
            }
        }

        // Walls
        for (int y = 1; y <= 6; y++) {
            for (int x = -5; x <= 5; x++) {
                for (int z = -7; z <= 7; z++) {
                    if (x == -5 || x == 5 || z == -7 || z == 7) {
                        if ((z == -7 || z == 7) && y >= 2 && y <= 4 && (x == -3 || x == 0 || x == 3)) {
                            level.setBlock(center.offset(x, y, z), Blocks.GLASS_PANE.defaultBlockState(), 2);
                        } else if ((x == -5 || x == 5) && y >= 2 && y <= 4 && (z == -4 || z == 0 || z == 4)) {
                            level.setBlock(center.offset(x, y, z), Blocks.GLASS_PANE.defaultBlockState(), 2);
                        } else {
                            BlockPos bp = center.offset(x, y, z);
                            level.setBlock(bp, Blocks.STONE_BRICKS.defaultBlockState(), 2);
                        }
                    }
                }
            }
        }

        // Roof
        for (int x = -6; x <= 6; x++) {
            for (int z = -8; z <= 8; z++) {
                BlockPos bp = center.offset(x, 7, z);
                level.setBlock(bp, Blocks.DARK_OAK_STAIRS.defaultBlockState(), 2);
            }
        }

        // Steeple
        for (int y = 8; y <= 14; y++) {
            int size = 14 - y + 1;
            for (int x = -size; x <= size; x++) {
                for (int z = -size; z <= size; z++) {
                    if (x == -size || x == size || z == -size || z == size) {
                        BlockPos bp = center.offset(x, y, z);
                        level.setBlock(bp, Blocks.DARK_OAK_STAIRS.defaultBlockState(), 2);
                    }
                }
            }
        }

        // Cross at top
        BlockPos crossPos = center.above(14);
        level.setBlock(crossPos, Blocks.GOLD_BLOCK.defaultBlockState(), 2);
        level.setBlock(crossPos.north(), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
        level.setBlock(crossPos.south(), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
        level.setBlock(crossPos.east(), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
        level.setBlock(crossPos.west(), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
        level.setBlock(crossPos.above(), Blocks.GOLD_BLOCK.defaultBlockState(), 2);

        // Altar
        BlockPos altarPos = center.offset(0, 1, -4);
        level.setBlock(altarPos, Blocks.QUARTZ_BLOCK.defaultBlockState(), 2);
        level.setBlock(altarPos.above(), GWBlocks.SUMMONING_CIRCLE.get().defaultBlockState(), 2);

        // Pews
        for (int z = -5; z <= -1; z++) {
            for (int x = -3; x <= 3; x++) {
                BlockPos bp = center.offset(x, 1, z);
                level.setBlock(bp, Blocks.DARK_OAK_PLANKS.defaultBlockState(), 2);
            }
        }

        // Torches
        for (int z = -6; z <= 6; z += 4) {
            level.setBlock(center.offset(-4, 2, z), Blocks.TORCH.defaultBlockState(), 2);
            level.setBlock(center.offset(4, 2, z), Blocks.TORCH.defaultBlockState(), 2);
        }
    }
}