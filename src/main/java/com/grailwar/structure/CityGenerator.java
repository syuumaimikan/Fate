package com.grailwar.structure;

import com.grailwar.magecraft.LeylineSites;
import com.grailwar.registry.GWEntities;
import com.grailwar.entity.npc.MagusBrokerEntity;
import com.grailwar.entity.misc.EnforcerEntity;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.*;
import java.util.concurrent.CompletableFuture;

/**
 * Procedural City Generator - creates full cities with districts, roads, and landmarks.
 * Cities are built around leyline nodes and feature distinct districts:
 * - Residential: Housing, inns, parks
 * - Commercial: Markets, shops, guild halls
 * - Industrial: Workshops, warehouses, smithies
 * - Academic: Libraries, academies, research labs
 * - Temple: Shrines, churches, ritual sites
 * - Noble: Mansions, estates, government buildings
 * - Slum: Crowded housing, black markets, hidden passages
 * - Park: Gardens, forests, open spaces
 */
public class CityGenerator {
    /** City districts, each with a theme and building templates. */
    public enum District {
        RESIDENTIAL("residential", 0xFF8FBC8F, "grailwar.city.district.residential",
                Blocks.OAK_PLANKS, Blocks.COBBLESTONE, Blocks.OAK_LOG, Blocks.GLASS_PANE,
                0.6, 0.3, 0.1),
        COMMERCIAL("commercial", 0xFFDAA520, "grailwar.city.district.commercial",
                Blocks.STONE_BRICKS, Blocks.POLISHED_ANDESITE, Blocks.QUARTZ_BLOCK, Blocks.LANTERN,
                0.3, 0.5, 0.2),
        INDUSTRIAL("industrial", 0xFF696969, "grailwar.city.district.industrial",
                Blocks.DEEPSLATE_BRICKS, Blocks.BLACKSTONE, Blocks.IRON_BLOCK, Blocks.FURNACE,
                0.2, 0.6, 0.2),
        ACADEMIC("academic", 0xFF4169E1, "grailwar.city.district.academic",
                Blocks.QUARTZ_BLOCK, Blocks.BOOKSHELF, Blocks.ENCHANTING_TABLE, Blocks.BLUE_STAINED_GLASS_PANE,
                0.2, 0.3, 0.5),
        TEMPLE("temple", 0xFFFFD700, "grailwar.city.district.temple",
                Blocks.POLISHED_BLACKSTONE, Blocks.GOLD_BLOCK, Blocks.WHITE_STAINED_GLASS_PANE, Blocks.SOUL_LANTERN,
                0.1, 0.2, 0.7),
        NOBLE("noble", 0xFF800080, "grailwar.city.district.noble",
                Blocks.QUARTZ_BLOCK, Blocks.PURPUR_BLOCK, Blocks.PURPLE_STAINED_GLASS_PANE, Blocks.END_ROD,
                0.1, 0.2, 0.7),
        SLUM("slum", 0xFF556B2F, "grailwar.city.district.slum",
                Blocks.OAK_PLANKS, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.LANTERN,
                0.8, 0.1, 0.1),
        PARK("park", 0xFF228B22, "grailwar.city.district.park",
                Blocks.GRASS_BLOCK, Blocks.OAK_LEAVES, Blocks.FLOWERING_AZALEA, Blocks.OAK_FENCE,
                0.05, 0.05, 0.9);

        public final String id;
        public final int color;
        public final String langKey;
        public final BlockState primaryBlock;
        public final BlockState secondaryBlock;
        public final BlockState accentBlock;
        public final BlockState detailBlock;
        public final double buildingDensity;
        public final double roadDensity;
        public final double greenDensity;

        District(String id, int color, String langKey,
                 Block primary, Block secondary, Block accent, Block detail,
                 double buildingDensity, double roadDensity, double greenDensity) {
            this.id = id;
            this.color = color;
            this.langKey = langKey;
            this.primaryBlock = primary.defaultBlockState();
            this.secondaryBlock = secondary.defaultBlockState();
            this.accentBlock = accent.defaultBlockState();
            this.detailBlock = detail.defaultBlockState();
            this.buildingDensity = buildingDensity;
            this.roadDensity = roadDensity;
            this.greenDensity = greenDensity;
        }

        public Component displayName() {
            return Component.translatable(langKey);
        }
    }

    /** City size categories. */
    public enum Size {
        HAMLET(3, 4, 50, 0.3),      // 3x3 districts, ~50 buildings
        VILLAGE(4, 6, 100, 0.5),    // 4x4 districts, ~100 buildings
        TOWN(6, 8, 250, 0.7),       // 6x6 districts, ~250 buildings
        CITY(8, 12, 500, 0.9),      // 8x8 districts, ~500 buildings
        METROPOLIS(12, 20, 1000, 1.0); // 12x12 districts, ~1000 buildings

        public final int minDistricts;
        public final int maxDistricts;
        public final int estimatedBuildings;
        public final double leylineAffinity;

        Size(int minDistricts, int maxDistricts, int estimatedBuildings, double leylineAffinity) {
            this.minDistricts = minDistricts;
            this.maxDistricts = maxDistricts;
            this.estimatedBuildings = estimatedBuildings;
            this.leylineAffinity = leylineAffinity;
        }
    }

    /** A single city district placement. */
    public static class DistrictPlacement {
        public final District district;
        public final BlockPos origin;
        public final int sizeX;
        public final int sizeZ;
        public final int rotation; // 0, 90, 180, 270

        public DistrictPlacement(District district, BlockPos origin, int sizeX, int sizeZ, int rotation) {
            this.district = district;
            this.origin = origin;
            this.sizeX = sizeX;
            this.sizeZ = sizeZ;
            this.rotation = rotation;
        }

        public boolean contains(BlockPos pos) {
            return pos.getX() >= origin.getX() && pos.getX() < origin.getX() + sizeX &&
                   pos.getZ() >= origin.getZ() && pos.getZ() < origin.getZ() + sizeZ;
        }
    }

    /** A complete generated city. */
    public static class City {
        public final String name;
        public final BlockPos center;
        public final Size size;
        public final List<DistrictPlacement> districts = new ArrayList<>();
        public final List<BlockPos> roads = new ArrayList<>();
        public final List<BlockPos> landmarks = new ArrayList<>();
        public final BlockPos leylineNode;
        public final long seed;
        public final Map<String, Object> metadata = new HashMap<>();

        public City(String name, BlockPos center, Size size, BlockPos leylineNode, long seed) {
            this.name = name;
            this.center = center;
            this.size = size;
            this.leylineNode = leylineNode;
            this.seed = seed;
        }

        public DistrictPlacement getDistrictAt(BlockPos pos) {
            for (DistrictPlacement d : districts) {
                if (d.contains(pos)) return d;
            }
            return null;
        }
    }

    /**
     * Generates a complete city around a leyline node.
     * Returns the generated City object for further processing.
     */
    public static City generateCity(ServerLevel level, BlockPos leylineNode, String name, Size size, long seed) {
        RandomSource random = RandomSource.create(seed);
        City city = new City(name, leylineNode, size, leylineNode, seed);

        // Register the leyline node
        LeylineSites.get(level).registerNode(leylineNode, LeylineSites.NodeType.NODE);

        // Determine district count
        int districtCount = size.minDistricts + random.nextInt(size.maxDistricts - size.minDistricts + 1);

        // Generate city layout using a simple grid with organic growth
        generateCityLayout(city, random, districtCount);

        // Build each district
        for (DistrictPlacement placement : city.districts) {
            buildDistrict(level, city, placement, random);
        }

        // Generate roads connecting districts
        generateRoads(level, city, random);

        // Place landmarks
        placeLandmarks(level, city, random);

        // Spawn city NPCs
        spawnCityNPCs(level, city, random);

        return city;
    }

    private static void generateCityLayout(City city, RandomSource random, int districtCount) {
        int gridSize = (int) Math.ceil(Math.sqrt(districtCount));
        int districtSize = 64; // 64x64 blocks per district

        // Start with central district at leyline node
        District firstDistrict = pickDistrictForLeyline(random);
        city.districts.add(new DistrictPlacement(firstDistrict, city.center.offset(-districtSize / 2, 0, -districtSize / 2),
                districtSize, districtSize, 0));

        // Place remaining districts around the center in a spiral
        int placed = 1;
        int ring = 1;
        int dir = 0; // 0=E, 1=S, 2=W, 3=N
        int stepsInDir = 1;
        int stepsTaken = 0;
        int dirChanges = 0;

        BlockPos current = city.center;
        int[][] directions = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};

        while (placed < districtCount) {
            for (int i = 0; i < stepsInDir && placed < districtCount; i++) {
                current = current.offset(directions[dir][0] * districtSize, 0, directions[dir][1] * districtSize);

                // Pick district type based on neighbors and randomness
                District district = pickDistrictType(city, current, random);
                int rotation = random.nextInt(4) * 90;

                city.districts.add(new DistrictPlacement(district,
                        current.offset(-districtSize / 2, 0, -districtSize / 2),
                        districtSize, districtSize, rotation));
                placed++;
            }

            dir = (dir + 1) % 4;
            stepsTaken++;
            dirChanges++;
            if (dirChanges == 2) {
                dirChanges = 0;
                stepsInDir++;
            }
        }
    }

    private static District pickDistrictForLeyline(RandomSource random) {
        // Leyline centers are often Academic, Temple, or Commercial
        District[] options = {District.ACADEMIC, District.TEMPLE, District.COMMERCIAL, District.NOBLE};
        return options[random.nextInt(options.length)];
    }

    private static District pickDistrictType(City city, BlockPos pos, RandomSource random) {
        // Weighted random based on distance from center and neighbors
        double dist = pos.distManhattan(city.center) / 64.0;

        // Closer to center = more commercial/academic/noble
        // Further = more residential/industrial/slum
        if (dist < 1.5) {
            return random.nextFloat() < 0.4 ? District.COMMERCIAL :
                    random.nextFloat() < 0.7 ? District.ACADEMIC : District.NOBLE;
        } else if (dist < 3.0) {
            return random.nextFloat() < 0.5 ? District.RESIDENTIAL :
                    random.nextFloat() < 0.8 ? District.COMMERCIAL : District.INDUSTRIAL;
        } else {
            return random.nextFloat() < 0.4 ? District.RESIDENTIAL :
                    random.nextFloat() < 0.6 ? District.SLUM :
                    random.nextFloat() < 0.8 ? District.INDUSTRIAL : District.PARK;
        }
    }

    private static void buildDistrict(WorldGenLevel level, City city, DistrictPlacement placement, RandomSource random) {
        int baseX = placement.origin.getX();
        int baseZ = placement.origin.getZ();
        int sizeX = placement.sizeX;
        int sizeZ = placement.sizeZ;
        int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, baseX + sizeX / 2, baseZ + sizeZ / 2);

        // Foundation
        for (int y = -2; y < 0; y++) {
            for (int x = 0; x < sizeX; x++) {
                for (int z = 0; z < sizeZ; z++) {
                    level.setBlock(new BlockPos(baseX + x, groundY + y, baseZ + z), Blocks.STONE.defaultBlockState(), 2);
                }
            }
        }

        // Ground level
        for (int x = 0; x < sizeX; x++) {
            for (int z = 0; z < sizeZ; z++) {
                BlockPos pos = new BlockPos(baseX + x, groundY, baseZ + z);
                // Roads at district boundaries
                if (x < 3 || x >= sizeX - 3 || z < 3 || z >= sizeZ - 3) {
                    level.setBlock(pos, Blocks.STONE_BRICKS.defaultBlockState(), 2);
                } else if (random.nextFloat() < placement.district.roadDensity && (x % 8 == 0 || z % 8 == 0)) {
                    level.setBlock(pos, Blocks.STONE_BRICKS.defaultBlockState(), 2);
                } else if (random.nextFloat() < placement.district.greenDensity) {
                    level.setBlock(pos, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                    if (random.nextFloat() < 0.1) level.setBlock(pos.above(), Blocks.OAK_SAPLING.defaultBlockState(), 2);
                } else {
                    level.setBlock(pos, placement.district.primaryBlock, 2);
                }
            }
        }

        // Buildings
        int buildingCount = (int) (sizeX * sizeZ * placement.district.buildingDensity / 100);
        for (int i = 0; i < buildingCount; i++) {
            int bx = baseX + random.nextInt(sizeX - 8) + 4;
            int bz = baseZ + random.nextInt(sizeZ - 8) + 4;
            int by = level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
            int bw = random.nextInt(6) + 4;
            int bd = random.nextInt(6) + 4;
            int bh = random.nextInt(4) + 2;

            buildBuilding(level, new BlockPos(bx, by, bz), bw, bd, bh, placement.district, random);
        }
    }

    private static void buildBuilding(WorldGenLevel level, BlockPos origin, int width, int depth, int height,
                                      District district, RandomSource random) {
        // Foundation
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                level.setBlock(origin.offset(x, -1, z), district.secondaryBlock, 2);
            }
        }

        // Floor
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                level.setBlock(origin.offset(x, 0, z), district.primaryBlock, 2);
            }
        }

        // Walls
        for (int y = 1; y <= height; y++) {
            for (int x = 0; x < width; x++) {
                for (int z = 0; z < depth; z++) {
                    boolean isWall = x == 0 || x == width - 1 || z == 0 || z == depth - 1;
                    boolean isWindow = isWall && y > 1 && y < height && random.nextFloat() < 0.3;
                    boolean isDoor = isWall && y == 1 && (x == width / 2 || z == depth / 2) && random.nextFloat() < 0.5;

                    if (isDoor) {
                        level.setBlock(origin.offset(x, y, z), Blocks.OAK_DOOR.defaultBlockState(), 2);
                    } else if (isWindow) {
                        level.setBlock(origin.offset(x, y, z), district.accentBlock, 2);
                    } else if (isWall) {
                        level.setBlock(origin.offset(x, y, z), district.primaryBlock, 2);
                    } else if (y == height && random.nextFloat() < 0.3) {
                        level.setBlock(origin.offset(x, y, z), district.detailBlock, 2);
                    }
                }
            }
        }

        // Roof
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                level.setBlock(origin.offset(x, height + 1, z), Blocks.DARK_OAK_STAIRS.defaultBlockState(), 2);
            }
        }

        // Chimney/detail
        if (random.nextFloat() < 0.3) {
            int cx = origin.getX() + random.nextInt(width);
            int cz = origin.getZ() + random.nextInt(depth);
            for (int y = height + 1; y <= height + 3; y++) {
                level.setBlock(new BlockPos(cx, y, cz), Blocks.BRICKS.defaultBlockState(), 2);
            }
        }
    }

    private static void generateRoads(WorldGenLevel level, City city, RandomSource random) {
        // Main roads between district centers
        for (int i = 0; i < city.districts.size(); i++) {
            DistrictPlacement a = city.districts.get(i);
            BlockPos aCenter = new BlockPos(a.origin.getX() + a.sizeX / 2, 0, a.origin.getZ() + a.sizeZ / 2);

            // Connect to nearest neighbor
            DistrictPlacement nearest = null;
            double nearestDist = Double.MAX_VALUE;
            for (int j = 0; j < city.districts.size(); j++) {
                if (i == j) continue;
                DistrictPlacement b = city.districts.get(j);
                BlockPos bCenter = new BlockPos(b.origin.getX() + b.sizeX / 2, 0, b.origin.getZ() + b.sizeZ / 2);
                double dist = aCenter.distSqr(bCenter);
                if (dist < nearestDist) {
                    nearestDist = dist;
                    nearest = b;
                }
            }

            if (nearest != null) {
                BlockPos bCenter = new BlockPos(nearest.origin.getX() + nearest.sizeX / 2, 0, nearest.origin.getZ() + nearest.sizeZ / 2);
                drawRoad(level, aCenter, bCenter, random);
            }
        }
    }

    private static void drawRoad(WorldGenLevel level, BlockPos from, BlockPos to, RandomSource random) {
        int x = from.getX();
        int z = from.getZ();
        int targetX = to.getX();
        int targetZ = to.getZ();

        // L-shaped road
        while (x != targetX) {
            int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            level.setBlock(new BlockPos(x, groundY, z), Blocks.STONE_BRICKS.defaultBlockState(), 2);
            if (random.nextFloat() < 0.1) level.setBlock(new BlockPos(x, groundY + 1, z), Blocks.LANTERN.defaultBlockState(), 2);
            x += (targetX > x) ? 1 : -1;
        }
        while (z != targetZ) {
            int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            level.setBlock(new BlockPos(x, groundY, z), Blocks.STONE_BRICKS.defaultBlockState(), 2);
            if (random.nextFloat() < 0.1) level.setBlock(new BlockPos(x, groundY + 1, z), Blocks.LANTERN.defaultBlockState(), 2);
            z += (targetZ > z) ? 1 : -1;
        }
    }

    private static void placeLandmarks(WorldGenLevel level, City city, RandomSource random) {
        // Central plaza at leyline node
        int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, city.leylineNode.getX(), city.leylineNode.getZ());
        BlockPos plaza = city.leylineNode.atY(groundY);

        // Fountain
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                if (x * x + z * z <= 9) {
                    level.setBlock(plaza.offset(x, 0, z), Blocks.QUARTZ_BLOCK.defaultBlockState(), 2);
                }
            }
        }
        level.setBlock(plaza.above(), Blocks.WATER.defaultBlockState(), 2);
        level.setBlock(plaza.above(2), Blocks.COBBLESTONE.defaultBlockState(), 2);

        city.landmarks.add(plaza);

        // District-specific landmarks
        for (DistrictPlacement placement : city.districts) {
            BlockPos center = new BlockPos(placement.origin.getX() + placement.sizeX / 2,
                    level.getHeight(Heightmap.Types.MOTION_BLOCKING,
                            placement.origin.getX() + placement.sizeX / 2,
                            placement.origin.getZ() + placement.sizeZ / 2),
                    placement.origin.getZ() + placement.sizeZ / 2);

            switch (placement.district) {
                case ACADEMIC -> placeAcademy(level, center, random);
                case TEMPLE -> placeTemple(level, center, random);
                case COMMERCIAL -> placeMarket(level, center, random);
                case NOBLE -> placeManor(level, center, random);
                case INDUSTRIAL -> placeFactory(level, center, random);
                case PARK -> placeGarden(level, center, random);
            }

            city.landmarks.add(center);
        }
    }

    private static void placeAcademy(WorldGenLevel level, BlockPos center, RandomSource random) {
        // Library tower
        for (int y = 0; y < 10; y++) {
            for (int x = -4; x <= 4; x++) {
                for (int z = -4; z <= 4; z++) {
                    if (x == -4 || x == 4 || z == -4 || z == 4) {
                        level.setBlock(center.offset(x, y, z), Blocks.QUARTZ_BLOCK.defaultBlockState(), 2);
                    } else if (y == 0 || y == 9) {
                        level.setBlock(center.offset(x, y, z), Blocks.QUARTZ_BLOCK.defaultBlockState(), 2);
                    }
                }
            }
        }
        level.setBlock(center.above(10), Blocks.BEACON.defaultBlockState(), 2);
    }

    private static void placeTemple(WorldGenLevel level, BlockPos center, RandomSource random) {
        // Shrine
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                if (x == -3 || x == 3 || z == -3 || z == 3) {
                    level.setBlock(center.offset(x, 0, z), Blocks.POLISHED_BLACKSTONE.defaultBlockState(), 2);
                }
            }
        }
        level.setBlock(center.above(), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
        level.setBlock(center.above(2), Blocks.END_ROD.defaultBlockState(), 2);
    }

    private static void placeMarket(WorldGenLevel level, BlockPos center, RandomSource random) {
        // Market stalls
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            int x = (int) Math.round(Math.cos(angle) * 6);
            int z = (int) Math.round(Math.sin(angle) * 6);
            BlockPos stall = center.offset(x, 0, z);
            level.setBlock(stall, Blocks.OAK_FENCE.defaultBlockState(), 2);
            level.setBlock(stall.above(), Blocks.CHEST.defaultBlockState(), 2);
        }
    }

    private static void placeManor(WorldGenLevel level, BlockPos center, RandomSource random) {
        // Mansion
        for (int y = 0; y < 6; y++) {
            for (int x = -5; x <= 5; x++) {
                for (int z = -5; z <= 5; z++) {
                    if (x == -5 || x == 5 || z == -5 || z == 5) {
                        level.setBlock(center.offset(x, y, z), Blocks.QUARTZ_BLOCK.defaultBlockState(), 2);
                    } else if (y == 5) {
                        level.setBlock(center.offset(x, y, z), Blocks.PURPUR_STAIRS.defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    private static void placeFactory(WorldGenLevel level, BlockPos center, RandomSource random) {
        // Smokestack
        for (int y = 0; y < 15; y++) {
            level.setBlock(center.offset(0, y, 0), Blocks.BLACKSTONE.defaultBlockState(), 2);
        }
    }

    private static void placeGarden(WorldGenLevel level, BlockPos center, RandomSource random) {
        // Trees and flowers
        for (int i = 0; i < 20; i++) {
            int x = center.getX() + random.nextInt(16) - 8;
            int z = center.getZ() + random.nextInt(16) - 8;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            if (random.nextFloat() < 0.5) {
                level.setBlock(new BlockPos(x, y, z), Blocks.OAK_SAPLING.defaultBlockState(), 2);
            } else {
                level.setBlock(new BlockPos(x, y, z), Blocks.AZURE_BLUET.defaultBlockState(), 2);
            }
        }
    }

    private static void spawnCityNPCs(ServerLevel level, City city, RandomSource random) {
        // Spawn Magus Brokers in Commercial and Academic districts
        for (DistrictPlacement placement : city.districts) {
            if (placement.district == District.COMMERCIAL || placement.district == District.ACADEMIC) {
                BlockPos center = new BlockPos(placement.origin.getX() + placement.sizeX / 2,
                        level.getHeight(Heightmap.Types.MOTION_BLOCKING,
                                placement.origin.getX() + placement.sizeX / 2,
                                placement.origin.getZ() + placement.sizeZ / 2),
                        placement.origin.getZ() + placement.sizeZ / 2);

                MagusBrokerEntity broker = GWEntities.MAGUS_BROKER.get().create(level);
                if (broker != null) {
                    broker.moveTo(center.getX(), center.getY(), center.getZ(), random.nextFloat() * 360, 0);
                    broker.finalizeSpawn(level, level.getCurrentDifficultyAt(broker.blockPosition()), MobSpawnType.STRUCTURE, null);
                    level.addFreshEntity(broker);
                }
            }

            // Spawn Enforcer patrols in Noble, Temple, and near leyline
            if (placement.district == District.NOBLE || placement.district == District.TEMPLE ||
                    placement.district == District.ACADEMIC || placement.origin.distSqr(city.leylineNode) < 64 * 64) {
                BlockPos center = new BlockPos(placement.origin.getX() + placement.sizeX / 2,
                        level.getHeight(Heightmap.Types.MOTION_BLOCKING,
                                placement.origin.getX() + placement.sizeX / 2,
                                placement.origin.getZ() + placement.sizeZ / 2),
                        placement.origin.getZ() + placement.sizeZ / 2);

                for (int i = 0; i < 2; i++) {
                    EnforcerEntity enforcer = GWEntities.ENFORCER.get().create(level);
                    if (enforcer != null) {
                        enforcer.moveTo(center.getX() + random.nextGaussian() * 10, center.getY(), center.getZ() + random.nextGaussian() * 10,
                                random.nextFloat() * 360, 0);
                        enforcer.setRank(EnforcerEntity.Rank.ENFORCER);
                        enforcer.finalizeSpawn(level, level.getCurrentDifficultyAt(enforcer.blockPosition()), MobSpawnType.STRUCTURE, null);
                        level.addFreshEntity(enforcer);
                    }
                }
            }
        }

        // Grand Enforcer at city center (leyline node)
        EnforcerEntity grand = GWEntities.ENFORCER.get().create(level);
        if (grand != null) {
            int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, city.leylineNode.getX(), city.leylineNode.getZ());
            grand.moveTo(city.leylineNode.getX(), groundY + 5, city.leylineNode.getZ(), 0, 0);
            grand.setRank(EnforcerEntity.Rank.GRAND);
            grand.finalizeSpawn(level, level.getCurrentDifficultyAt(grand.blockPosition()), MobSpawnType.STRUCTURE, null);
            level.addFreshEntity(grand);
        }
    }

    /** Command to generate a city at a location. */
    public static void generateCityCommand(ServerLevel level, BlockPos pos, String name, Size size) {
        long seed = System.currentTimeMillis() ^ pos.asLong();
        City city = generateCity(level, pos, name, size, seed);

        // Notify players
        for (var player : level.players()) {
            player.sendSystemMessage(Component.translatable("grailwar.city.generated", city.name,
                    city.districts.size(), city.landmarks.size()).withStyle(ChatFormatting.GREEN));
        }
    }
}
