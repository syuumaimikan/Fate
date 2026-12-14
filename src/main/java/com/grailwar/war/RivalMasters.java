package com.grailwar.war;

import com.grailwar.GWConfig;
import com.grailwar.entity.master.RivalMasterEntity;
import com.grailwar.entity.master.RivalMasterEntity.Rival;
import com.grailwar.master.MasterData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The war is fought at night, and the other Masters are out in it. Now and then one of them finds a player who is a
 * Master too: never one whose Servant the player already holds, and not one the player beat in the last few days.
 */
public final class RivalMasters {
    private static final String TAG = "grailwar_rivals";

    private RivalMasters() {}

    public static void tick(ServerPlayer p, MasterData md) {
        if (p.tickCount % 1200 != 900) return;
        double chance = GWConfig.RIVAL_MASTER_CHANCE.get();
        if (chance <= 0 || !md.isMaster() || p.isCreative() || p.isSpectator()) return;
        if (p.level().dimension() != Level.OVERWORLD || !p.level().isNight()) return;
        CompoundTag t = p.getPersistentData().getCompound(TAG);
        long now = p.level().getGameTime();
        if (now < t.getLong("Next") || p.getRandom().nextDouble() >= chance) return;
        if (!p.serverLevel().getEntitiesOfClass(RivalMasterEntity.class, p.getBoundingBox().inflate(160)).isEmpty()) return;
        Rival r = choose(p, md);
        if (r != null && appear(p, r, 26 + p.getRandom().nextDouble() * 10) != null) {
            t.putLong("Next", now + 24000L);
            p.getPersistentData().put(TAG, t);
        }
    }

    @Nullable
    public static Rival choose(ServerPlayer p, MasterData md) {
        CompoundTag t = p.getPersistentData().getCompound(TAG);
        long now = p.level().getGameTime();
        List<Rival> pool = new ArrayList<>();
        for (Rival r : Rival.values()) {
            // the player holds their Servant: that Master has nothing to fight with
            if (md.holds(r.servant)) continue;
            if (now < t.getLong("Bested_" + r.id)) continue;
            pool.add(r);
        }
        return pool.isEmpty() ? null : pool.get(p.getRandom().nextInt(pool.size()));
    }

    /** A rival Master and their Servant step out of the night about {@code dist} blocks away, facing the player. */
    @Nullable
    public static RivalMasterEntity appear(ServerPlayer p, Rival r, double dist) {
        ServerLevel sl = p.serverLevel();
        for (int attempt = 0; attempt < 6; attempt++) {
            double ang = p.getRandom().nextDouble() * Math.PI * 2;
            int x = (int) Math.floor(p.getX() + Math.cos(ang) * dist);
            int z = (int) Math.floor(p.getZ() + Math.sin(ang) * dist);
            int y = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (!sl.getBlockState(new BlockPos(x, y - 1, z)).getFluidState().isEmpty()) continue;
            Vec3 at = new Vec3(x + 0.5, y, z + 0.5);
            float yaw = (float) Math.toDegrees(Math.atan2(-(p.getX() - at.x), p.getZ() - at.z));
            RivalMasterEntity m = RivalMasterEntity.spawnPair(sl, r, at, yaw);
            if (m == null) return null;
            Component msg = Component.translatable("grailwar.rival_master.appears", r.displayName(), r.servant.servantClass.displayName())
                    .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD);
            for (ServerPlayer o : sl.players()) {
                if (o.distanceToSqr(m) < 128 * 128) o.displayClientMessage(msg, false);
            }
            return m;
        }
        return null;
    }

    /** Beaten by this player: that Master keeps away from them for three days. */
    public static void bested(ServerPlayer p, Rival r) {
        CompoundTag t = p.getPersistentData().getCompound(TAG);
        t.putLong("Bested_" + r.id, p.level().getGameTime() + 24000L * 3);
        p.getPersistentData().put(TAG, t);
    }
}
