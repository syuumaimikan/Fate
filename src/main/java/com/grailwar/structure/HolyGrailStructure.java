package com.grailwar.structure;

import com.grailwar.GrailWar;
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
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.Optional;

/**
 * Holy Grail Structure - spawns a pedestal with summoning circle for the Holy Grail
 * Custom structure generation for the Holy Grail War centerpiece
 */
public class HolyGrailStructure extends Structure {
    public static final Codec<HolyGrailStructure> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(Structure.settingsCodec(instance))
                    .apply(instance, HolyGrailStructure::new));

    public HolyGrailStructure(Structure.StructureSettings settings) {
        super(settings);
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        // Structure generation is handled by GrailWarManager at runtime
        // This structure is registered for potential future use with structure templates
        return Optional.empty();
    }

    @Override
    public StructureType<?> type() {
        return () -> (com.mojang.serialization.MapCodec<Structure>) CODEC;
    }

    /**
     * Generates the Holy Grail structure at the given position
     * Called by GrailWarManager when the war starts
     */
    public static void generateHolyGrailStructure(WorldGenLevel level, BlockPos center) {
        // Base platform
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                BlockPos bp = center.offset(x, -1, z);
                level.setBlock(bp, GWBlocks.SUMMONING_CIRCLE.get().defaultBlockState(), 2);
            }
        }

        // Pedestal
        for (int y = 0; y < 3; y++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    BlockPos bp = center.offset(x, y, z);
                    if (y == 2 && (x == 0 && z == 0)) continue; // Center for grail
                    level.setBlock(bp, Blocks.GOLD_BLOCK.defaultBlockState(), 2);
                }
            }

            // Decorative pillars
            for (int x = -3; x <= 3; x += 6) {
                for (int z = -3; z <= 3; z += 6) {
                    for (int pillarY = 0; pillarY < 5; pillarY++) {
                        BlockPos bp = center.offset(x, pillarY, z);
                        level.setBlock(bp, Blocks.QUARTZ_PILLAR.defaultBlockState(), 2);
                    }
                }
            }

            // Glowstone lighting
            for (int x = -2; x <= 2; x += 4) {
                for (int z = -2; z <= 2; z += 4) {
                    BlockPos bp = center.offset(x, 4, z);
                    level.setBlock(bp, Blocks.GLOWSTONE.defaultBlockState(), 2);
                }
            }
        }
    }
}