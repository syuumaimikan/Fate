package com.grailwar.world;

import com.grailwar.GWConfig;
import com.grailwar.GrailWar;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Noble Phantasm terrain damage. Blasts carve bowl-shaped craters and trenches, fling chunks of the real blocks
 * (drawn on clients that want them) and can leave a rim of themed ground. The damage stays: what hung on the blasted
 * blocks comes down with them, and water finds its way in. A server that would rather have its land back can set a
 * delay, and then everything removed is remembered per level and grows back, bottom layer first, only where nothing
 * else has been put since.
 */
@EventBusSubscriber(modid = GrailWar.MODID)
public final class Terrain {
    /** The ground a blast leaves around its rim. */
    public enum Theme {
        RUBBLE(Blocks.COBBLESTONE, Blocks.GRAVEL, Blocks.COARSE_DIRT, Blocks.ANDESITE),
        MOLTEN(Blocks.MAGMA_BLOCK, Blocks.BLACKSTONE, Blocks.BASALT, Blocks.SMOOTH_BASALT),
        FROST(Blocks.PACKED_ICE, Blocks.SNOW_BLOCK, Blocks.BLUE_ICE, Blocks.ICE),
        SHADOW(Blocks.BLACKSTONE, Blocks.DEEPSLATE_TILES, Blocks.SCULK, Blocks.POLISHED_BLACKSTONE),
        GLASS(Blocks.CALCITE, Blocks.SMOOTH_QUARTZ, Blocks.WHITE_STAINED_GLASS, Blocks.AMETHYST_BLOCK);

        final Block[] palette;

        Theme(Block... palette) {
            this.palette = palette;
        }
    }

    /** Craters of an enlarged Noble Phantasm grow half as fast as its effects, so the block cap still digs a whole bowl. */
    private static double phantasmGrowth() {
        return 1 + (Vfx.scale() - 1) * 0.5;
    }

    /** Removes a bowl of terrain under a point. Returns the number of blocks removed. */
    public static int crater(ServerLevel level, @Nullable Entity source, Vec3 center, double radius, Theme theme) {
        if (!allowed(level, source)) return 0;
        double r = radius * GWConfig.TERRAIN_SCALE.get() * phantasmGrowth();
        if (r < 0.9) return 0;
        Blast blast = new Blast(level, theme);
        int ri = Mth.ceil(r);
        double depth = r * 0.62;
        BlockPos c = BlockPos.containing(center);
        // a bowl below the impact plus a short dome above it, so walls and banks in the way are knocked out too
        for (BlockPos bp : BlockPos.betweenClosed(c.offset(-ri, -Mth.ceil(depth), -ri), c.offset(ri, Mth.ceil(r * 0.5), ri))) {
            double dx = bp.getX() + 0.5 - center.x, dz = bp.getZ() + 0.5 - center.z, dy = bp.getY() + 0.5 - center.y;
            double vertical = dy < 0 ? dy / depth : dy / (r * 0.5);
            double k = (dx * dx + dz * dz) / (r * r) + vertical * vertical;
            double jag = 0.86 + 0.14 * noise(bp);
            if (k > jag) continue;
            if (!blast.remove(bp)) break;
        }
        if (GWConfig.TERRAIN_SCORCH.get()) blast.rim(center, r, ri);
        blast.finish(center, r);
        return blast.removed;
    }

    /** Carves a trench along a beam: a row of overlapping craters that widens slightly with distance. */
    public static int trench(ServerLevel level, @Nullable Entity source, Vec3 from, Vec3 dir, double length, double width, Theme theme) {
        if (!allowed(level, source)) return 0;
        Vec3 d = new Vec3(dir.x, 0, dir.z);
        if (d.lengthSqr() < 1e-4) return 0;
        d = d.normalize();
        double scale = GWConfig.TERRAIN_SCALE.get() * phantasmGrowth();
        Blast blast = new Blast(level, theme);
        double step = Math.max(1, width * 0.6);
        for (double s = 0; s <= length * scale; s += step) {
            Vec3 at = from.add(d.scale(s));
            Vec3 ground = surface(level, at);
            double w = width * scale * (0.8 + 0.4 * Math.min(1, s / Math.max(1, length)));
            int wi = Mth.ceil(w);
            BlockPos c = BlockPos.containing(ground);
            for (BlockPos bp : BlockPos.betweenClosed(c.offset(-wi, -Mth.ceil(w * 0.55), -wi), c.offset(wi, Mth.ceil(w * 0.6), wi))) {
                double dx = bp.getX() + 0.5 - ground.x, dz = bp.getZ() + 0.5 - ground.z, dy = bp.getY() + 0.5 - ground.y;
                double vertical = dy < 0 ? dy / (w * 0.55) : dy / (w * 0.6);
                if ((dx * dx + dz * dz) / (w * w) + vertical * vertical > 0.9 + 0.1 * noise(bp)) continue;
                if (!blast.remove(bp)) break;
            }
            if (GWConfig.TERRAIN_SCORCH.get() && ((int) (s / step)) % 2 == 0) blast.rim(ground, w, wi);
            if (blast.full()) break;
        }
        blast.finish(from.add(d.scale(length * scale * 0.5)), width * 2);
        return blast.removed;
    }

    /** The highest solid surface at or below a point (up to 8 blocks down), or the point itself. */
    public static Vec3 surface(ServerLevel level, Vec3 at) {
        BlockPos p = BlockPos.containing(at);
        for (int i = 0; i < 8; i++) {
            BlockPos below = p.below(i);
            if (!level.getBlockState(below).isAir()) return new Vec3(at.x, below.getY() + 1, at.z);
        }
        return at;
    }

    private static boolean allowed(ServerLevel level, @Nullable Entity source) {
        return GWConfig.TERRAIN_DESTRUCTION.get() && EventHooks.canEntityGrief(level, source);
    }

    private static double noise(BlockPos p) {
        long h = p.asLong() * 0x9E3779B97F4A7C15L;
        h ^= h >>> 31;
        return (h & 0xFFFF) / 65535.0;
    }

    static boolean breakable(ServerLevel level, BlockPos bp, BlockState st) {
        if (st.isAir() || !st.getFluidState().isEmpty() && st.getFluidState().isSource()) return false;
        if (st.hasBlockEntity()) return false;
        // the mod's own anchors, circles and markers hold a place's story together, and a blast is never undone
        if (GrailWar.MODID.equals(BuiltInRegistries.BLOCK.getKey(st.getBlock()).getNamespace())) return false;
        float hardness = st.getDestroySpeed(level, bp);
        return hardness >= 0 && hardness <= 30 && !st.is(Blocks.BEDROCK) && !st.is(Blocks.END_PORTAL_FRAME);
    }

    private static final class Blast {
        final ServerLevel level;
        final Theme theme;
        final int max = GWConfig.TERRAIN_MAX_BLOCKS.get();
        final boolean remember = GWConfig.TERRAIN_RESTORE_SECONDS.get() > 0;
        final Map<Block, Integer> seen = new HashMap<>();
        /** Where the blast dug, when it is there to stay. */
        final List<BlockPos> dug = new ArrayList<>();
        final RandomSource random;
        int removed;

        Blast(ServerLevel level, Theme theme) {
            this.level = level;
            this.theme = theme;
            this.random = level.getRandom();
        }

        boolean full() {
            return removed >= max;
        }

        boolean remove(BlockPos bp) {
            if (full()) return false;
            BlockState st = level.getBlockState(bp);
            if (!breakable(level, bp, st)) return true;
            if (remember) Scars.get(level).add(bp, st, level.getGameTime());
            else dug.add(bp.immutable());
            seen.merge(st.getBlock(), 1, Integer::sum);
            // no neighbour updates yet: the bowl is dug whole first, and only then does what is left around it settle
            level.setBlock(bp, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            removed++;
            return true;
        }

        /** Replaces the top block of a ring around the bowl with the theme's ground. */
        void rim(Vec3 center, double r, int ri) {
            double outer = r * 1.45;
            int oi = Mth.ceil(outer);
            BlockPos c = BlockPos.containing(center);
            for (int x = -oi; x <= oi; x++) {
                for (int z = -oi; z <= oi; z++) {
                    double dist = Math.sqrt(x * x + z * z);
                    if (dist > outer || dist < r * 0.55) continue;
                    if (random.nextFloat() > 0.82 - (dist - r * 0.55) / (outer - r * 0.55) * 0.55) continue;
                    BlockPos top = topSolid(c.offset(x, 0, z), Mth.ceil(r * 0.7) + 2);
                    if (top == null) continue;
                    BlockState st = level.getBlockState(top);
                    if (!breakable(level, top, st)) continue;
                    Block pick = theme.palette[random.nextInt(theme.palette.length)];
                    if (st.is(pick)) continue;
                    if (remember) Scars.get(level).add(top, st, level.getGameTime());
                    level.setBlock(top, pick.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }

        @Nullable
        BlockPos topSolid(BlockPos column, int span) {
            for (int dy = span; dy >= -span; dy--) {
                BlockPos p = column.above(dy);
                if (!level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir()) return p;
            }
            return null;
        }

        /**
         * The land around a lasting wound comes to rest: torches, flowers, doors and rails that lost their footing
         * drop, fences and walls let go of what is gone, sand slides and water runs in.
         */
        void settle() {
            for (BlockPos hole : dug) {
                for (Direction side : Direction.values()) {
                    BlockPos next = hole.relative(side);
                    BlockState st = level.getBlockState(next);
                    if (st.isAir()) continue;
                    BlockState now = st.updateShape(side.getOpposite(), level.getBlockState(hole), level, next, hole);
                    if (now != st) Block.updateOrDestroy(st, now, level, next, Block.UPDATE_ALL);
                }
            }
            dug.clear();
        }

        void finish(Vec3 center, double r) {
            if (removed == 0) return;
            settle();
            List<Map.Entry<Block, Integer>> common = new ArrayList<>(seen.entrySet());
            common.sort(Map.Entry.<Block, Integer>comparingByValue().reversed());
            int[] ids = new int[3];
            for (int i = 0; i < 3; i++) {
                ids[i] = Block.getId(common.get(Math.min(i, common.size() - 1)).getKey().defaultBlockState());
            }
            int chunks = Mth.clamp(removed / 6, 10, 70);
            Vfx.of(VfxKind.BLOCK_DEBRIS, center).a((float) r).b((float) Math.min(2.4, 0.9 + r * 0.12)).d(chunks)
                    .colors(ids[0], ids[1]).variant(ids[2]).life(70).range(110).send(level);
            BlockState dust = Block.stateById(ids[0]);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, dust), center.x, center.y + 0.5, center.z,
                    Mth.clamp(removed, 20, 160), r * 0.45, 0.6, r * 0.45, 0.25);
            level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE,
                    (float) Math.min(4, 1 + r * 0.3), 0.6f + random.nextFloat() * 0.2f);
        }
    }

    // ============================================================================================== restoring
    private record Scar(long pos, BlockState state, long removedAt) {}

    /** Every removed or replaced block in one level, waiting to grow back. */
    public static final class Scars extends SavedData {
        private final List<Scar> scars = new ArrayList<>();
        private final java.util.Set<Long> held = new java.util.HashSet<>();

        public static Scars get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(new Factory<>(Scars::new, Scars::load), "grailwar_terrain_scars");
        }

        void add(BlockPos pos, BlockState state, long time) {
            // the first record of a spot keeps the original block, so repeated blasts never "restore" rubble
            if (!held.add(pos.asLong())) return;
            scars.add(new Scar(pos.asLong(), state, time));
            setDirty();
        }

        public int pending() {
            return scars.size();
        }

        void tick(ServerLevel level) {
            if (scars.isEmpty()) return;
            int seconds = GWConfig.TERRAIN_RESTORE_SECONDS.get();
            long now = level.getGameTime();
            if (seconds <= 0) {
                scars.clear();
                held.clear();
                setDirty();
                return;
            }
            long due = now - seconds * 20L;
            List<Scar> ready = new ArrayList<>();
            for (Scar s : scars) {
                if (s.removedAt <= due) ready.add(s);
            }
            if (ready.isEmpty()) return;
            // bottom layer first, a few hundred a tick, so a crater visibly fills back in over a second or two
            ready.sort(Comparator.comparingInt(s -> BlockPos.of(s.pos).getY()));
            if (ready.size() > 220) ready = ready.subList(0, 220);
            var done = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<Scar, Boolean>());
            done.addAll(ready);
            scars.removeIf(done::contains);
            for (Scar s : ready) {
                BlockPos bp = BlockPos.of(s.pos);
                held.remove(s.pos);
                if (!level.isLoaded(bp)) continue;
                BlockState now2 = level.getBlockState(bp);
                boolean replaceable = now2.isAir() || now2.is(Blocks.FIRE) || now2.canBeReplaced()
                        || isRimBlock(now2);
                if (!replaceable) continue;
                level.setBlock(bp, s.state, Block.UPDATE_ALL);
                if (level.getRandom().nextInt(6) == 0) {
                    level.sendParticles(ParticleTypes.HAPPY_VILLAGER, bp.getX() + 0.5, bp.getY() + 1.1, bp.getZ() + 0.5, 1, 0.2, 0.1, 0.2, 0);
                }
            }
            setDirty();
        }

        private static boolean isRimBlock(BlockState st) {
            for (Theme t : Theme.values()) {
                for (Block b : t.palette) {
                    if (st.is(b)) return true;
                }
            }
            return false;
        }

        private static Scars load(CompoundTag tag, HolderLookup.Provider registry) {
            Scars data = new Scars();
            HolderLookup<Block> blocks = registry.lookupOrThrow(Registries.BLOCK);
            ListTag list = tag.getList("scars", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag e = list.getCompound(i);
                long pos = e.getLong("p");
                if (data.held.add(pos)) {
                    data.scars.add(new Scar(pos, NbtUtils.readBlockState(blocks, e.getCompound("s")), e.getLong("t")));
                }
            }
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registry) {
            ListTag list = new ListTag();
            for (Scar s : scars) {
                CompoundTag e = new CompoundTag();
                e.putLong("p", s.pos);
                e.put("s", NbtUtils.writeBlockState(s.state));
                e.putLong("t", s.removedAt);
                list.add(e);
            }
            tag.put("scars", list);
            return tag;
        }
    }

    @SubscribeEvent
    public static void levelTick(LevelTickEvent.Post e) {
        if (e.getLevel() instanceof ServerLevel sl && sl.getGameTime() % 5 == 0) Scars.get(sl).tick(sl);
    }

    private Terrain() {}
}
