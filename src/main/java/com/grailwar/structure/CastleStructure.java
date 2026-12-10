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
 * Castle Structure - spawns a castle with throne room and summoning circle
 * Provides a strategic location for Masters in the Holy Grail War
 */
public class CastleStructure extends Structure {
    public static final Codec<CastleStructure> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(Structure.settingsCodec(instance))
                    .apply(instance, CastleStructure::new));

    public CastleStructure(Structure.StructureSettings settings) {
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
     * Generates the Castle structure at the given position
     */
    public static void generateCastleStructure(WorldGenLevel level, BlockPos center) {
        // Outer walls (20x20)
        int wallRadius = 10;
        int wallHeight = 8;

        for (int y = 0; y < wallHeight; y++) {
            for (int x = -wallRadius; x <= wallRadius; x++) {
                for (int z = -wallRadius; z <= wallRadius; z++) {
                    if (Math.abs(x) == wallRadius || Math.abs(z) == wallRadius) {
                        boolean isGate = (x == 0 && z == -wallRadius && y < 3) ||
                                (x == 0 && z == wallRadius && y < 3) ||
                                (z == 0 && x == -wallRadius && y < 3) ||
                                (z == 0 && x == wallRadius && y < 3);

                        boolean isCrenel = y == wallHeight - 1 && (x % 2 == 0 || z % 2 == 0);

                        if (!isGate) {
                            BlockPos bp = center.offset(x, y, z);
                            if (isCrenel) {
                                level.setBlock(bp, Blocks.STONE_BRICK_WALL.defaultBlockState(), 2);
                            } else {
                                level.setBlock(bp, Blocks.STONE_BRICKS.defaultBlockState(), 2);
                            }
                        }
                    }
                }
            }
        }

        // Corner towers
        int towerRadius = 12;
        int towerHeight = 12;
        for (int tx : new int[]{-towerRadius, towerRadius}) {
            for (int tz : new int[]{-towerRadius, towerRadius}) {
                for (int y = 0; y < towerHeight; y++) {
                    for (int x = -2; x <= 2; x++) {
                        for (int z = -2; z <= 2; z++) {
                            if (Math.abs(x) == 2 || Math.abs(z) == 2) {
                                BlockPos bp = center.offset(tx + x, y, tz + z);
                                if (y == towerHeight - 1) {
                                    level.setBlock(bp, Blocks.STONE_BRICK_WALL.defaultBlockState(), 2);
                                } else {
                                    level.setBlock(bp, Blocks.STONE_BRICKS.defaultBlockState(), 2);
                                }
                            }
                        }
                    }
                    // Tower roof
                    for (int x = -3; x <= 3; x++) {
                        for (int z = -3; z <= 3; z++) {
                            BlockPos bp = center.offset(tx + x, towerHeight, tz + z);
                            level.setBlock(bp, Blocks.DARK_OAK_STAIRS.defaultBlockState(), 2);
                        }
                    }
                    // Flag
                    level.setBlock(center.offset(tx, towerHeight + 1, tz), Blocks.RED_BANNER.defaultBlockState(), 2);
                }
            }

            // Inner keep
            for (int y = 0; y < 6; y++) {
                for (int x = -4; x <= 4; x++) {
                    for (int z = -4; z <= 4; z++) {
                        if (y == 0) {
                            BlockPos bp = center.offset(x, y, z);
                            level.setBlock(bp, Blocks.STONE_BRICKS.defaultBlockState(), 2);
                        } else if (y < 5 && (x == -4 || x == 4 || z == -4 || z == 4)) {
                            BlockPos bp = center.offset(x, y, z);
                            level.setBlock(bp, Blocks.STONE_BRICKS.defaultBlockState(), 2);
                        } else if (y == 5) {
                            BlockPos bp = center.offset(x, y, z);
                            level.setBlock(bp, Blocks.STONE_BRICK_STAIRS.defaultBlockState(), 2);
                        }
                    }
                }
            }

            // Throne room
            BlockPos thronePos = center.offset(0, 1, 0);
            level.setBlock(thronePos, Blocks.GOLD_BLOCK.defaultBlockState(), 2);
            level.setBlock(thronePos.above(), Blocks.RED_CARPET.defaultBlockState(), 2);

            // Summoning circle in throne room
            level.setBlock(thronePos.below(), GWBlocks.SUMMONING_CIRCLE.get().defaultBlockState(), 2);

            // Torches on walls
            for (int z = -9; z <= 9; z += 4) {
                for (int y = 2; y < 8; y += 3) {
                    level.setBlock(center.offset(-10, y, z), Blocks.TORCH.defaultBlockState(), 2);
                    level.setBlock(center.offset(10, y, z), Blocks.TORCH.defaultBlockState(), 2);
                    level.setBlock(center.offset(z, y, -10), Blocks.TORCH.defaultBlockState(), 2);
                    level.setBlock(center.offset(z, y, 10), Blocks.TORCH.defaultBlockState(), 2);
                }
            }

            // Inner torches
            for (int x = -3; x <= 3; x += 3) {
                for (int z = -3; z <= 3; z += 3) {
                    level.setBlock(center.offset(x, 2, z), Blocks.SOUL_TORCH.defaultBlockState(), 2);
                }
            }

            // Moat (water around)
            for (int x = -12; x <= 12; x++) {
                for (int z = -12; z <= 12; z++) {
                    if (Math.abs(x) > 10 || Math.abs(z) > 10) {
                        BlockPos bp = center.offset(x, 0, z);
                        level.setBlock(bp, Blocks.WATER.defaultBlockState(), 2);
                    }
                }
            }

            // Bridge
            for (int x = -2; x <= 2; x++) {
                for (int z = -12; z <= -10; z++) {
                    BlockPos bp = center.offset(x, 0, z);
                    level.setBlock(bp, Blocks.OAK_PLANKS.defaultBlockState(), 2);
                }
            }
        }
    }
}