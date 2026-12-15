package com.grailwar.war;

import com.grailwar.GWConfig;
import com.grailwar.entity.npc.MagusBrokerEntity;
import com.grailwar.registry.GWEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

/** Now and then a broker of the Mage's Association passes near a magus with his wares, as a wandering trader does. */
public final class Brokers {
    private static final String TAG = "grailwar_broker";
    /** How long he stays before moving on: half an hour. */
    public static final int STAY = 36000;

    private Brokers() {}

    public static void tick(ServerPlayer p) {
        if (p.tickCount % 1200 != 300) return;
        double chance = GWConfig.BROKER_CHANCE.get();
        if (chance <= 0 || p.isSpectator() || p.level().dimension() != Level.OVERWORLD) return;
        CompoundTag t = p.getPersistentData().getCompound(TAG);
        long now = p.level().getGameTime();
        if (now < t.getLong("Next") || p.getRandom().nextDouble() >= chance) return;
        if (!p.serverLevel().getEntitiesOfClass(MagusBrokerEntity.class, p.getBoundingBox().inflate(160)).isEmpty()) return;
        if (arrive(p, 18 + p.getRandom().nextDouble() * 10) != null) {
            // at most once every two days for each player
            t.putLong("Next", now + 48000L);
            p.getPersistentData().put(TAG, t);
        }
    }

    /** A broker steps out about {@code dist} blocks from the player and makes his way towards them. */
    @Nullable
    public static MagusBrokerEntity arrive(ServerPlayer p, double dist) {
        ServerLevel sl = p.serverLevel();
        for (int attempt = 0; attempt < 8; attempt++) {
            double ang = p.getRandom().nextDouble() * Math.PI * 2;
            int x = (int) Math.floor(p.getX() + Math.cos(ang) * dist);
            int z = (int) Math.floor(p.getZ() + Math.sin(ang) * dist);
            int y = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos at = new BlockPos(x, y, z);
            if (!sl.getBlockState(at.below()).getFluidState().isEmpty() || !sl.noCollision(GWEntities.MAGUS_BROKER.get().getDimensions().makeBoundingBox(x + 0.5, y, z + 0.5))) continue;
            MagusBrokerEntity b = GWEntities.MAGUS_BROKER.get().spawn(sl, at, MobSpawnType.EVENT);
            if (b == null) return null;
            b.setDespawnDelay(STAY);
            b.setWanderTarget(p.blockPosition());
            b.restrictTo(p.blockPosition(), 16);
            p.displayClientMessage(Component.translatable("grailwar.broker.arrives").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC), true);
            return b;
        }
        return null;
    }
}
