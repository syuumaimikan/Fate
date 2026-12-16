package com.grailwar.structure;

import com.grailwar.magecraft.LeylineSites;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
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
 * Spiritual Lands - places where the boundary between worlds is thin.
 * Natural leyline wells, ancient ritual sites, or places of mystery.
 * Provide massive mana regeneration and unique ritual opportunities.
 */
public class SpiritualLandStructure extends Structure {
    public static final Codec<SpiritualLandStructure> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(Structure.settingsCodec(instance))
                    .apply(instance, SpiritualLandStructure::new));

    public SpiritualLandStructure(StructureSettings settings) {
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
     * Generates a Spiritual Land at the given position
     */
    public static void generateSpiritualLand(WorldGenLevel level, BlockPos center) {
        // Register as a spiritual land
        if (level instanceof ServerLevel serverLevel) {
            LeylineSites.get(serverLevel).registerNode(center, LeylineSites.NodeType.SPIRITUAL_LAND);
        }

        // Create a mystical grove (16x16 radius)
        for (int dx = -16; dx <= 16; dx++) {
            for (int dz = -16; dz <= 16; dz++) {
                if (dx * dx + dz * dz <= 256) {
                    BlockPos p = center.offset(dx, 0, dz);
                    int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getX(), p.getZ());

                    // Replace ground with mystical variants
                    level.setBlock(p.atY(groundY), Blocks.GRASS_BLOCK.defaultBlockState(), 2);

                    // Mystical plants
                    if (Math.random() < 0.2) {
                        level.setBlock(p.atY(groundY + 1), Blocks.LARGE_FERN.defaultBlockState(), 2);
                    }
                    if (Math.random() < 0.1) {
                        level.setBlock(p.atY(groundY + 1), Blocks.GLOW_LICHEN.defaultBlockState(), 2);
                    }
                    if (Math.random() < 0.05) {
                        level.setBlock(p.atY(groundY + 1), Blocks.AZURE_BLUET.defaultBlockState(), 2);
                    }
                    if (Math.random() < 0.03) {
                        level.setBlock(p.atY(groundY + 1), Blocks.WITHER_ROSE.defaultBlockState(), 2);
                    }
                }
            }
        }

        // Ancient standing stones circle (outer ring)
        for (int i = 0; i < 12; i++) {
            double angle = i * Math.PI / 6;
            int x = (int) Math.round(Math.cos(angle) * 12);
            int z = (int) Math.round(Math.sin(angle) * 12);
            BlockPos stone = center.offset(x, 0, z);
            int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, stone.getX(), stone.getZ());

            // Standing stone
            level.setBlock(stone.atY(groundY), Blocks.CHISELED_DEEPSLATE.defaultBlockState(), 2);
            level.setBlock(stone.atY(groundY + 1), Blocks.CHISELED_DEEPSLATE.defaultBlockState(), 2);
            level.setBlock(stone.atY(groundY + 2), Blocks.CHISELED_DEEPSLATE.defaultBlockState(), 2);
            level.setBlock(stone.atY(groundY + 3), Blocks.CHISELED_DEEPSLATE.defaultBlockState(), 2);
            level.setBlock(stone.atY(groundY + 4), Blocks.SOUL_LANTERN.defaultBlockState(), 2);
        }

        // Inner ritual circle
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            int x = (int) Math.round(Math.cos(angle) * 6);
            int z = (int) Math.round(Math.sin(angle) * 6);
            BlockPos stone = center.offset(x, 0, z);
            int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, stone.getX(), stone.getZ());

            level.setBlock(stone.atY(groundY), Blocks.POLISHED_BLACKSTONE.defaultBlockState(), 2);
            level.setBlock(stone.atY(groundY + 1), Blocks.POLISHED_BLACKSTONE.defaultBlockState(), 2);
            level.setBlock(stone.atY(groundY + 2), Blocks.SOUL_LANTERN.defaultBlockState(), 2);
        }

        // Central altar
        int altarY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, center.getX(), center.getZ());
        level.setBlock(center.atY(altarY), Blocks.ENCHANTING_TABLE.defaultBlockState(), 2);
        level.setBlock(center.atY(altarY + 1), Blocks.BEACON.defaultBlockState(), 2);

        // Particle effects (server side)
        if (level instanceof ServerLevel serverLevel) {
            Random random = new Random();
            for (int i = 0; i < 20; i++) {
                double angle = random.nextDouble() * Math.PI * 2;
                double radius = random.nextDouble() * 16;
                double x = center.getX() + 0.5 + Math.cos(angle) * radius;
                double y = center.getY() + 1 + random.nextDouble() * 8;
                double z = center.getZ() + 0.5 + Math.sin(angle) * radius;
                serverLevel.sendParticles(ParticleTypes.ENCHANT, x, y, z, 1, 0, 0, 0, 0.03);
                serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 1, 0, 0, 0, 0.02);
            }
        }
    }
}
