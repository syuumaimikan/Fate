package com.grailwar.structure;

import com.grailwar.entity.npc.MagusBrokerEntity;
import com.grailwar.registry.GWEntities;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Optional;
import java.util.UUID;

/**
 * Magus Workshop - personal research facility of a magus.
 * Contains bounded fields, familiars, magical reagents, and experimental setups.
 * Can be claimed by players who defeat the guardian.
 */
public class WorkshopStructure extends Structure {
    public static final Codec<WorkshopStructure> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(Structure.settingsCodec(instance))
                    .apply(instance, WorkshopStructure::new));

    public WorkshopStructure(StructureSettings settings) {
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
     * Generates a Magus Workshop at the given position
     */
    public static void generateWorkshop(WorldGenLevel level, BlockPos center) {
        int baseSize = 8;
        int height = 8;

        // Foundation with bounded field markers
        for (int y = -2; y < 0; y++) {
            for (int x = -baseSize; x <= baseSize; x++) {
                for (int z = -baseSize; z <= baseSize; z++) {
                    BlockState block = (Math.abs(x) == baseSize || Math.abs(z) == baseSize) ?
                            Blocks.PURPUR_BLOCK.defaultBlockState() : Blocks.DEEPSLATE_BRICKS.defaultBlockState();
                    level.setBlock(center.offset(x, y, z), block, 2);
                }
            }
        }

        // Ground floor - workshop floor
        for (int x = -baseSize; x <= baseSize; x++) {
            for (int z = -baseSize; z <= baseSize; z++) {
                level.setBlock(center.offset(x, 0, z), Blocks.POLISHED_BLACKSTONE.defaultBlockState(), 2);
            }
        }

        // Walls with windows
        for (int y = 1; y <= height; y++) {
            for (int x = -baseSize; x <= baseSize; x++) {
                for (int z = -baseSize; z <= baseSize; z++) {
                    if (Math.abs(x) == baseSize || Math.abs(z) == baseSize) {
                        boolean isWindow = y > 1 && y < height - 1 && y % 2 == 0;
                        boolean isGate = (x == 0 && z == -baseSize && y < 3);

                        if (!isGate && !isWindow) {
                            level.setBlock(center.offset(x, y, z), Blocks.BLACKSTONE.defaultBlockState(), 2);
                        } else if (isWindow) {
                            level.setBlock(center.offset(x, y, z), Blocks.PURPLE_STAINED_GLASS_PANE.defaultBlockState(), 2);
                        }
                    }
                }
            }
        }

        // Interior features
        // Workbench area
        level.setBlock(center.offset(-3, 1, -3), Blocks.CRAFTING_TABLE.defaultBlockState(), 2);
        level.setBlock(center.offset(-2, 1, -3), Blocks.ENCHANTING_TABLE.defaultBlockState(), 2);
        level.setBlock(center.offset(-1, 1, -3), Blocks.BOOKSHELF.defaultBlockState(), 2);
        level.setBlock(center.offset(0, 1, -3), Blocks.BOOKSHELF.defaultBlockState(), 2);
        level.setBlock(center.offset(1, 1, -3), Blocks.BOOKSHELF.defaultBlockState(), 2);

        // Brewing station
        level.setBlock(center.offset(3, 1, -3), Blocks.BREWING_STAND.defaultBlockState(), 2);
        level.setBlock(center.offset(3, 1, -2), Blocks.CAULDRON.defaultBlockState(), 2);

        // Storage
        level.setBlock(center.offset(-3, 1, 3), Blocks.CHEST.defaultBlockState(), 2);
        level.setBlock(center.offset(-2, 1, 3), Blocks.BARREL.defaultBlockState(), 2);

        // Summoning circle in center
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            int x = (int) Math.round(Math.cos(angle) * 3);
            int z = (int) Math.round(Math.sin(angle) * 3);
            level.setBlock(center.offset(x, 1, z), Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState(), 2);
        }
        level.setBlock(center.above(2), Blocks.BEACON.defaultBlockState(), 2);

        // Roof
        for (int x = -baseSize; x <= baseSize; x++) {
            for (int z = -baseSize; z <= baseSize; z++) {
                level.setBlock(center.offset(x, height, z), Blocks.BLACKSTONE_STAIRS.defaultBlockState(), 2);
            }
        }

        // Spawn guardian if server level
        if (level instanceof ServerLevel serverLevel) {
            spawnWorkshopGuardian(serverLevel, center, baseSize);
        }
    }

    private static void spawnWorkshopGuardian(ServerLevel level, BlockPos center, int baseSize) {
        // Magus Broker as guardian
        MagusBrokerEntity guardian = GWEntities.MAGUS_BROKER.get().create(level);
        if (guardian != null) {
            guardian.moveTo(center.getX(), center.getY() + 1, center.getZ(), 0, 0);
            guardian.finalizeSpawn(level, level.getCurrentDifficultyAt(guardian.blockPosition()), MobSpawnType.STRUCTURE, null);
            level.addFreshEntity(guardian);
        }

        // Familiar guards
        // Note: Additional familiar types would be spawned here
    }
}
