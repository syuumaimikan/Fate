package com.grailwar.structure;

import com.grailwar.entity.misc.EnforcerEntity;
import com.grailwar.registry.GWEntities;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Optional;

/**
 * Holy Church headquarters - headquarters of the Executors and the Burial Agency.
 * Contains the Iron Maiden, scripture archives, and executor training grounds.
 */
public class ChurchHeadquartersStructure extends Structure {
    public static final Codec<ChurchHeadquartersStructure> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(Structure.settingsCodec(instance))
                    .apply(instance, ChurchHeadquartersStructure::new));

    public ChurchHeadquartersStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        return Optional.empty(); // Placed programmatically
    }

    @Override
    public StructureType<?> type() {
        return () -> (com.mojang.serialization.MapCodec<Structure>) CODEC;
    }

    /**
     * Generates the Church HQ structure at the given position
     */
    public static void generateChurchHQ(WorldGenLevel level, BlockPos center) {
        int baseSize = 12;
        int height = 16;

        // Foundation - hallowed ground
        for (int y = -1; y < 0; y++) {
            for (int x = -baseSize; x <= baseSize; x++) {
                for (int z = -baseSize; z <= baseSize; z++) {
                    level.setBlock(center.offset(x, y, z), Blocks.WHITE_CONCRETE.defaultBlockState(), 2);
                }
            }
        }

        // Ground floor - nave
        for (int x = -baseSize; x <= baseSize; x++) {
            for (int z = -baseSize; z <= baseSize; z++) {
                level.setBlock(center.offset(x, 0, z), Blocks.POLISHED_BLACKSTONE.defaultBlockState(), 2);
            }
        }

        // Walls with stained glass
        for (int y = 1; y <= height; y++) {
            for (int x = -baseSize; x <= baseSize; x++) {
                for (int z = -baseSize; z <= baseSize; z++) {
                    if (Math.abs(x) == baseSize || Math.abs(z) == baseSize) {
                        boolean isWindow = y > 3 && y < height - 2 && (y % 2 == 0);
                        boolean isGate = (x == 0 && z == -baseSize && y < 4);

                        if (!isGate && !isWindow) {
                            level.setBlock(center.offset(x, y, z), Blocks.BLACKSTONE.defaultBlockState(), 2);
                        } else if (isWindow) {
                            // Stained glass - different colors
                            BlockState glass = switch ((x + z + y) % 5) {
                                case 0 -> Blocks.RED_STAINED_GLASS_PANE.defaultBlockState();
                                case 1 -> Blocks.BLUE_STAINED_GLASS_PANE.defaultBlockState();
                                case 2 -> Blocks.YELLOW_STAINED_GLASS_PANE.defaultBlockState();
                                case 3 -> Blocks.PURPLE_STAINED_GLASS_PANE.defaultBlockState();
                                default -> Blocks.WHITE_STAINED_GLASS_PANE.defaultBlockState();
                            };
                            level.setBlock(center.offset(x, y, z), glass, 2);
                        }
                    }
                }
            }
        }

        // Second floor - balcony
        for (int x = -baseSize + 1; x <= baseSize - 1; x++) {
            for (int z = -baseSize + 1; z <= baseSize - 1; z++) {
                if (Math.abs(x) > baseSize - 3 || Math.abs(z) > baseSize - 3) {
                    level.setBlock(center.offset(x, 5, z), Blocks.POLISHED_BLACKSTONE.defaultBlockState(), 2);
                    level.setBlock(center.offset(x, 6, z), Blocks.BLACKSTONE_WALL.defaultBlockState(), 2);
                }
            }
        }

        // Altar area
        for (int x = -2; x <= 2; x++) {
            for (int z = -5; z <= 0; z++) {
                level.setBlock(center.offset(x, 1, z), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
            }
        }

        // Roof - vaulted ceiling
        for (int y = height - 3; y <= height; y++) {
            int size = baseSize - (y - (height - 3)) * 2;
            if (size <= 0) continue;
            for (int x = -size; x <= size; x++) {
                for (int z = -size; z <= size; z++) {
                    if (Math.abs(x) == size || Math.abs(z) == size) {
                        level.setBlock(center.offset(x, y, z), Blocks.BLACKSTONE.defaultBlockState(), 2);
                    }
                }
            }
        }

        // Cross at top
        level.setBlock(center.above(height + 1), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
        level.setBlock(center.above(height + 1).north(), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
        level.setBlock(center.above(height + 1).south(), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
        level.setBlock(center.above(height + 1).east(), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
        level.setBlock(center.above(height + 1).west(), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
        level.setBlock(center.above(height + 2), Blocks.GOLD_BLOCK.defaultBlockState(), 2);

        // Spawn entities if server level
        if (level instanceof ServerLevel serverLevel) {
            spawnChurchEntities(serverLevel, center, baseSize);
        }
    }

    private static void spawnChurchEntities(ServerLevel level, BlockPos center, int baseSize) {
        // Burial Agency Executor
        EnforcerEntity executor = GWEntities.ENFORCER.get().create(level);
        if (executor != null) {
            executor.moveTo(center.getX(), center.getY() + 1, center.getZ(), 0, 0);
            executor.setRank(EnforcerEntity.Rank.EXECUTOR);
            executor.finalizeSpawn(level, level.getCurrentDifficultyAt(executor.blockPosition()), MobSpawnType.STRUCTURE, null);
            level.addFreshEntity(executor);
        }

        // Two Enforcer guards
        for (int i = 0; i < 2; i++) {
            EnforcerEntity guard = GWEntities.ENFORCER.get().create(level);
            if (guard != null) {
                double angle = i * Math.PI;
                guard.moveTo(center.getX() + Math.cos(angle) * 8, center.getY() + 1, center.getZ() + Math.sin(angle) * 8, (float)(angle * 180 / Math.PI) + 90, 0);
                guard.setRank(EnforcerEntity.Rank.ENFORCER);
                guard.finalizeSpawn(level, level.getCurrentDifficultyAt(guard.blockPosition()), MobSpawnType.STRUCTURE, null);
                level.addFreshEntity(guard);
            }
        }
    }
}
