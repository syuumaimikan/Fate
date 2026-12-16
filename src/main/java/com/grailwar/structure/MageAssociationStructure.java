package com.grailwar.structure;

import com.grailwar.entity.misc.EnforcerEntity;
import com.grailwar.entity.npc.MagusBrokerEntity;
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
 * Mage Association branch offices - smaller than the Clock Tower but fully functional.
 * Contains lecture halls, practice fields, libraries, and contract registration offices.
 */
public class MageAssociationStructure extends Structure {
    public static final Codec<MageAssociationStructure> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(Structure.settingsCodec(instance))
                    .apply(instance, MageAssociationStructure::new));

    public MageAssociationStructure(StructureSettings settings) {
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
     * Generates the Mage Association branch structure at the given position
     */
    public static void generateMageAssociation(WorldGenLevel level, BlockPos center) {
        int baseSize = 15;
        int height = 12;

        // Foundation
        for (int y = -1; y < 0; y++) {
            for (int x = -baseSize; x <= baseSize; x++) {
                for (int z = -baseSize; z <= baseSize; z++) {
                    level.setBlock(center.offset(x, y, z), Blocks.STONE_BRICKS.defaultBlockState(), 2);
                }
            }
        }

        // Ground floor
        for (int x = -baseSize; x <= baseSize; x++) {
            for (int z = -baseSize; z <= baseSize; z++) {
                level.setBlock(center.offset(x, 0, z), Blocks.POLISHED_ANDESITE.defaultBlockState(), 2);
            }
        }

        // Walls
        for (int y = 1; y <= height; y++) {
            for (int x = -baseSize; x <= baseSize; x++) {
                for (int z = -baseSize; z <= baseSize; z++) {
                    if (Math.abs(x) == baseSize || Math.abs(z) == baseSize) {
                        boolean isWindow = y % 3 == 0 && y < height - 2;
                        boolean isGate = (x == 0 && z == -baseSize && y < 3);

                        if (!isGate && !isWindow) {
                            level.setBlock(center.offset(x, y, z), Blocks.STONE_BRICKS.defaultBlockState(), 2);
                        } else if (isWindow) {
                            level.setBlock(center.offset(x, y, z), Blocks.GLASS_PANE.defaultBlockState(), 2);
                        }
                    }
                }
            }
        }

        // Floors
        for (int floor = 1; floor <= 3; floor++) {
            int y = floor * 3;
            for (int x = -baseSize + 1; x <= baseSize - 1; x++) {
                for (int z = -baseSize + 1; z <= baseSize - 1; z++) {
                    BlockState floorBlock = floor == 1 ? Blocks.POLISHED_ANDESITE.defaultBlockState() :
                            floor == 2 ? Blocks.BOOKSHELF.defaultBlockState() : Blocks.ENCHANTING_TABLE.defaultBlockState();
                    level.setBlock(center.offset(x, y, z), floorBlock, 2);
                }
            }
        }

        // Roof with beacon
        for (int x = -baseSize; x <= baseSize; x++) {
            for (int z = -baseSize; z <= baseSize; z++) {
                level.setBlock(center.offset(x, height, z), Blocks.DARK_OAK_STAIRS.defaultBlockState(), 2);
            }
        }
        level.setBlock(center.above(height + 1), Blocks.BEACON.defaultBlockState(), 2);

        // Spawn entities if server level
        if (level instanceof ServerLevel serverLevel) {
            spawnAssociationEntities(serverLevel, center, baseSize);
        }
    }

    private static void spawnAssociationEntities(ServerLevel level, BlockPos center, int baseSize) {
        // Enforcer guard
        EnforcerEntity enforcer = GWEntities.ENFORCER.get().create(level);
        if (enforcer != null) {
            enforcer.moveTo(center.getX(), center.getY() + 1, center.getZ(), 0, 0);
            enforcer.setRank(EnforcerEntity.Rank.ENFORCER);
            enforcer.finalizeSpawn(level, level.getCurrentDifficultyAt(enforcer.blockPosition()), MobSpawnType.STRUCTURE, null);
            level.addFreshEntity(enforcer);
        }

        // Magus Broker
        MagusBrokerEntity broker = GWEntities.MAGUS_BROKER.get().create(level);
        if (broker != null) {
            broker.moveTo(center.getX() + 2, center.getY() + 1, center.getZ() + 2, 0, 0);
            broker.finalizeSpawn(level, level.getCurrentDifficultyAt(broker.blockPosition()), MobSpawnType.STRUCTURE, null);
            level.addFreshEntity(broker);
        }
    }
}
