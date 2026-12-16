package com.grailwar.structure;

import com.grailwar.entity.misc.EnforcerEntity;
import com.grailwar.entity.npc.MagusBrokerEntity;
import com.grailwar.registry.GWEntities;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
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
 * The Clock Tower - headquarters of the Mage's Association in London.
 * A massive magical fortress with twelve departments, each headed by a Lord.
 * Procedurally generates with lecture halls, laboratories, archives, and the Department of Policies.
 */
public class ClockTowerStructure extends Structure {
    public static final Codec<ClockTowerStructure> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(Structure.settingsCodec(instance))
                    .apply(instance, ClockTowerStructure::new));

    public ClockTowerStructure(StructureSettings settings) {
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
     * Generates the Clock Tower structure at the given position
     */
    public static void generateClockTower(WorldGenLevel level, BlockPos center) {
        // Main tower base (40x40)
        int baseSize = 20;
        int towerHeight = 50;

        // Foundation
        for (int y = -2; y < 0; y++) {
            for (int x = -baseSize; x <= baseSize; x++) {
                for (int z = -baseSize; z <= baseSize; z++) {
                    level.setBlock(center.offset(x, y, z), Blocks.DEEPSLATE_BRICKS.defaultBlockState(), 2);
                }
            }
        }

        // Ground floor - grand entrance hall
        for (int x = -baseSize; x <= baseSize; x++) {
            for (int z = -baseSize; z <= baseSize; z++) {
                level.setBlock(center.offset(x, 0, z), Blocks.POLISHED_ANDESITE.defaultBlockState(), 2);
            }
        }

        // Outer walls
        for (int y = 1; y <= towerHeight; y++) {
            for (int x = -baseSize; x <= baseSize; x++) {
                for (int z = -baseSize; z <= baseSize; z++) {
                    if (Math.abs(x) == baseSize || Math.abs(z) == baseSize) {
                        // Windows on floors 5, 10, 15, 20, 25, 30, 35, 40, 45
                        boolean isWindow = (y % 5 == 0 && y < towerHeight - 5 && Math.abs(x) != baseSize && Math.abs(z) != baseSize);
                        boolean isGate = (x == 0 && z == -baseSize && y < 4) ||
                                (x == 0 && z == baseSize && y < 4);

                        if (!isGate && !isWindow) {
                            level.setBlock(center.offset(x, y, z), Blocks.DEEPSLATE_BRICKS.defaultBlockState(), 2);
                        } else if (isWindow) {
                            level.setBlock(center.offset(x, y, z), Blocks.GLASS_PANE.defaultBlockState(), 2);
                        }
                    }
                }
            }
        }

        // Department floors (every 4 floors)
        for (int floor = 1; floor <= 12; floor++) {
            int y = floor * 4;
            generateDepartmentFloor(level, center, baseSize, y, floor);
        }

        // Top spire - Department of Policies
        generateSpire(level, center, baseSize, towerHeight);

        // Spawn entities if server level
        if (level instanceof ServerLevel serverLevel) {
            spawnClockTowerEntities(serverLevel, center, baseSize, towerHeight);
        }
    }

    private static void generateDepartmentFloor(WorldGenLevel level, BlockPos center, int baseSize, int y, int floor) {
        // Floor
        for (int x = -baseSize + 1; x <= baseSize - 1; x++) {
            for (int z = -baseSize + 1; z <= baseSize - 1; z++) {
                BlockState floorBlock = switch (floor % 4) {
                    case 1 -> Blocks.POLISHED_ANDESITE.defaultBlockState(); // General Fundamentals
                    case 2 -> Blocks.QUARTZ_BLOCK.defaultBlockState(); // Mineralogy
                    case 3 -> Blocks.BOOKSHELF.defaultBlockState(); // Archaeology
                    default -> Blocks.ENCHANTING_TABLE.defaultBlockState(); // Spiritual Evocation
                };
                level.setBlock(center.offset(x, y, z), floorBlock, 2);
            }
        }

        // Central staircase
        level.setBlock(center.offset(0, y, 0), Blocks.STONECUTTER.defaultBlockState(), 2);
        level.setBlock(center.above(y + 1), Blocks.LADDER.defaultBlockState(), 2);

        // Pillars at corners
        for (int dx : new int[]{-baseSize + 2, baseSize - 2}) {
            for (int dz : new int[]{-baseSize + 2, baseSize - 2}) {
                level.setBlock(center.offset(dx, y, dz), Blocks.QUARTZ_PILLAR.defaultBlockState(), 2);
                level.setBlock(center.offset(dx, y + 1, dz), Blocks.QUARTZ_PILLAR.defaultBlockState(), 2);
                level.setBlock(center.offset(dx, y + 2, dz), Blocks.QUARTZ_PILLAR.defaultBlockState(), 2);
            }
        }
    }

    private static void generateSpire(WorldGenLevel level, BlockPos center, int baseSize, int towerHeight) {
        // Spire tapering
        for (int y = towerHeight; y < towerHeight + 10; y++) {
            int size = baseSize - (y - towerHeight) * 2;
            if (size <= 0) break;
            for (int x = -size; x <= size; x++) {
                for (int z = -size; z <= size; z++) {
                    if (Math.abs(x) == size || Math.abs(z) == size) {
                        level.setBlock(center.offset(x, y, z), Blocks.QUARTZ_BRICKS.defaultBlockState(), 2);
                    } else {
                        level.setBlock(center.offset(x, y, z), Blocks.QUARTZ_BLOCK.defaultBlockState(), 2);
                    }
                }
            }
        }

        // Beacon at top
        level.setBlock(center.above(towerHeight + 10), Blocks.BEACON.defaultBlockState(), 2);
    }

    private static void spawnClockTowerEntities(ServerLevel level, BlockPos center, int baseSize, int towerHeight) {
        // Grand Enforcer at Department of Policies
        EnforcerEntity grandEnforcer = GWEntities.ENFORCER.get().create(level);
        if (grandEnforcer != null) {
            grandEnforcer.moveTo(center.getX(), center.getY() + towerHeight + 5, center.getZ(), 0, 0);
            grandEnforcer.setRank(EnforcerEntity.Rank.GRAND);
            grandEnforcer.finalizeSpawn(level, level.getCurrentDifficultyAt(grandEnforcer.blockPosition()), MobSpawnType.STRUCTURE, null);
            level.addFreshEntity(grandEnforcer);
        }

        // Magus Broker in lobby
        MagusBrokerEntity broker = GWEntities.MAGUS_BROKER.get().create(level);
        if (broker != null) {
            broker.moveTo(center.getX() + 3, center.getY() + 1, center.getZ() + 3, 0, 0);
            broker.finalizeSpawn(level, level.getCurrentDifficultyAt(broker.blockPosition()), MobSpawnType.STRUCTURE, null);
            level.addFreshEntity(broker);
        }

        // Enforcer guards on ground floor
        for (int i = 0; i < 4; i++) {
            EnforcerEntity guard = GWEntities.ENFORCER.get().create(level);
            if (guard != null) {
                double angle = i * Math.PI / 2;
                guard.moveTo(center.getX() + Math.cos(angle) * 15, center.getY() + 1, center.getZ() + Math.sin(angle) * 15, (float)(angle * 180 / Math.PI) + 90, 0);
                guard.setRank(EnforcerEntity.Rank.ENFORCER);
                guard.finalizeSpawn(level, level.getCurrentDifficultyAt(guard.blockPosition()), MobSpawnType.STRUCTURE, null);
                level.addFreshEntity(guard);
            }
        }
    }
}
