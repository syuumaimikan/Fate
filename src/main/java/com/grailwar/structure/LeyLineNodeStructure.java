package com.grailwar.structure;

import com.grailwar.magecraft.LeylineSites;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Optional;
import java.util.Random;

/**
 * Ley Line Nodes - points where leylines intersect or surface.
 * Highly magical locations that empower rituals and serve as fast-travel points for magi.
 */
public class LeyLineNodeStructure extends Structure {
    public static final Codec<LeyLineNodeStructure> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(Structure.settingsCodec(instance))
                    .apply(instance, LeyLineNodeStructure::new));

    public LeyLineNodeStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        return Optional.empty(); // Placed programmatically at leyline intersections
    }

    @Override
    public StructureType<?> type() {
        return () -> (com.mojang.serialization.MapCodec<Structure>) CODEC;
    }

    /**
     * Generates a Ley Line Node at the given position
     */
    public static void generateLeyLineNode(WorldGenLevel level, BlockPos center) {
        // Register this location as a leyline node
        if (level instanceof ServerLevel serverLevel) {
            LeylineSites.get(serverLevel).registerNode(center, LeylineSites.NodeType.NODE);
        }

        // Central pillar reaching deep underground
        for (int y = -20; y <= 20; y++) {
            BlockState block = y >= 0 ? Blocks.QUARTZ_BLOCK.defaultBlockState() : Blocks.DEEPSLATE_BRICKS.defaultBlockState();
            level.setBlock(center.above(y), block, 2);
        }

        // Four directional markers with beacons
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos marker = center.relative(dir, 5);
            level.setBlock(marker, Blocks.GLOWSTONE.defaultBlockState(), 2);
            level.setBlock(marker.above(), Blocks.BEACON.defaultBlockState(), 2);
            level.setBlock(marker.above(2), Blocks.GLASS.defaultBlockState(), 2);
        }

        // Ring of power
        for (int i = 0; i < 16; i++) {
            double angle = i * Math.PI / 8;
            int x = (int) Math.round(Math.cos(angle) * 8);
            int z = (int) Math.round(Math.sin(angle) * 8);
            BlockPos ringPos = center.offset(x, 0, z);
            level.setBlock(ringPos, Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState(), 2);
            level.setBlock(ringPos.above(), Blocks.SOUL_LANTERN.defaultBlockState(), 2);
        }

        // Central ritual platform
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                level.setBlock(center.offset(x, 1, z), Blocks.QUARTZ_STAIRS.defaultBlockState(), 2);
            }
        }
        level.setBlock(center.above(2), Blocks.ENCHANTING_TABLE.defaultBlockState(), 2);

        // Particle effects (server side)
        if (level instanceof ServerLevel serverLevel) {
            Random random = new Random();
            for (int i = 0; i < 30; i++) {
                double angle = random.nextDouble() * Math.PI * 2;
                double radius = 2 + random.nextDouble() * 6;
                double x = center.getX() + 0.5 + Math.cos(angle) * radius;
                double y = center.getY() + 2 + random.nextDouble() * 16;
                double z = center.getZ() + 0.5 + Math.sin(angle) * radius;
                serverLevel.sendParticles(ParticleTypes.ENCHANT, x, y, z, 1, 0, 0, 0, 0.05);
                serverLevel.sendParticles(ParticleTypes.END_ROD, x, y, z, 1, 0, 0, 0, 0.02);
            }
        }
    }
}
