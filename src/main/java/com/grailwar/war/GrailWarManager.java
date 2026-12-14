package com.grailwar.war;

import com.grailwar.GrailWar;
import com.grailwar.core.ServantType;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.master.MasterData;
import com.grailwar.master.MasterManager;
import com.grailwar.registry.GWAttachments;
import com.grailwar.registry.GWItems;
import com.grailwar.registry.GWParticles;
import com.grailwar.registry.GWSounds;
import com.grailwar.structure.HolyGrailStructure;
import com.grailwar.util.FxUtil;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.world.entity.EntityType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;

import javax.annotation.Nullable;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * Manages the Holy Grail War: player registration, win conditions, war phases,
 * Grail spawning, and multiplayer coordination.
 */
public final class GrailWarManager {
    public enum Phase {
        WAITING("waiting", ChatFormatting.GRAY),
        PREPARATION("preparation", ChatFormatting.AQUA),
        WAR("war", ChatFormatting.RED),
        FINISHED("finished", ChatFormatting.GOLD);

        public final String id;
        public final ChatFormatting color;

        Phase(String id, ChatFormatting color) {
            this.id = id;
            this.color = color;
        }

        public Component displayName() {
            return Component.translatable("grailwar.phase." + id).withStyle(color);
        }
    }

    public static final int MIN_PLAYERS = 2;
    public static final int MAX_PLAYERS = 7; // 7 Masters + 1 extra for irregular
    public static final int PREPARATION_TICKS = 6000; // 5 minutes
    public static final int WAR_TICKS = 72000; // 1 hour
    public static final int GRACE_PERIOD_TICKS = 1200; // 1 minute after death

    private static GrailWarManager INSTANCE;
    private Phase phase = Phase.WAITING;
    private int phaseTimer = 0;
    private final Set<UUID> participants = ConcurrentHashMap.newKeySet();
    private final Map<UUID, WarPlayerData> playerData = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> killCounts = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> servantDeaths = new ConcurrentHashMap<>();
    @Nullable private UUID winner;
    @Nullable private Phase syncedPhase;
    @Nullable private BlockPos grailPos;
    @Nullable private ServerLevel grailLevel;
    private boolean grailSpawned = false;

    private GrailWarManager() {}

    public static GrailWarManager get() {
        if (INSTANCE == null) INSTANCE = new GrailWarManager();
        return INSTANCE;
    }

    // ======================================================================= lifecycle
    public void onServerStart(MinecraftServer server) {
        load(server);
        resetPhase();
    }

    public void onServerTick(ServerTickEvent event) {
        if (phase == Phase.WAITING) return;

        phaseTimer--;
        if (phaseTimer <= 0) {
            switch (phase) {
                case PREPARATION -> startWar();
                case WAR -> endWar(null); // No winner - draw
                default -> {}
            }
        }

        // sync at once whenever the phase turns (start, war, end, reset), and every 30 s for the timer
        if (phase != syncedPhase || event.getServer().getTickCount() % 600 == 0) {
            syncedPhase = phase;
            syncAll(event.getServer());
        }

        // War-specific logic
        if (phase == Phase.WAR) {
            checkWinCondition();
            updateGrail();
        }
    }

    public void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        ServerPlayer player = (ServerPlayer) event.getEntity();
        if (!participants.contains(player.getUUID())) {
            // Auto-register if war hasn't started
            if (phase == Phase.WAITING || phase == Phase.PREPARATION) {
                registerParticipant(player);
            }
        }
        syncPlayer(player);
    }

    public void onPlayerLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID uuid = event.getEntity().getUUID();
        if (phase == Phase.WAR && participants.contains(uuid)) {
            // Mark as disconnected, give grace period
            WarPlayerData data = playerData.get(uuid);
            if (data != null) data.disconnected = true;
        }
    }

    public void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof ServantEntity servant && servant.isRogue()) {
            // Track rogue servants for war events
        }
    }

    public void onLivingDeath(LivingDeathEvent event) {
        if (phase != Phase.WAR) return;
        Entity dead = event.getEntity();
        Entity killer = event.getSource().getEntity();

        if (dead instanceof ServantEntity servant && servant.isContracted()) {
            UUID owner = servant.getOwnerUUID();
            if (owner != null) {
                servantDeaths.merge(owner, 1, Integer::sum);
                WarPlayerData data = playerData.get(owner);
                if (data != null) data.servantAlive = false;

                // Notify
                for (ServerPlayer p : getServer().getPlayerList().getPlayers()) {
                    if (participants.contains(p.getUUID())) {
                        p.displayClientMessage(Component.translatable("grailwar.war.servant_fallen",
                                servant.servantType().servantClass.displayName()).withStyle(ChatFormatting.DARK_RED), false);
                    }
                }
                checkWinCondition();
            }
        }

        if (dead instanceof ServerPlayer player && participants.contains(player.getUUID())) {
            WarPlayerData data = playerData.get(player.getUUID());
            if (data != null) data.alive = false;

            if (killer instanceof ServerPlayer killerPlayer && participants.contains(killerPlayer.getUUID())) {
                killCounts.merge(killerPlayer.getUUID(), 1, Integer::sum);
            }
            checkWinCondition();
        }
    }

    // ======================================================================= registration
    public boolean registerParticipant(ServerPlayer player) {
        if (phase == Phase.WAR || phase == Phase.FINISHED) return false;
        if (participants.size() >= MAX_PLAYERS) return false;

        UUID uuid = player.getUUID();
        participants.add(uuid);
        playerData.put(uuid, new WarPlayerData(uuid));

        MasterData md = MasterManager.data(player);
        md.setMaster(true);

        // Give initial resources
        player.getInventory().placeItemBackInInventory(new ItemStack(GWItems.MERCURY_CHALK.get(), 2));
        player.getInventory().placeItemBackInInventory(new ItemStack(GWItems.CONTRACT_ITEM.get()));

        broadcast(Component.translatable("grailwar.war.player_joined", player.getDisplayName())
                .withStyle(ChatFormatting.AQUA));

        if (phase == Phase.WAITING && participants.size() >= MIN_PLAYERS) {
            startPreparation();
        }
        return true;
    }

    public void unregisterParticipant(UUID uuid) {
        participants.remove(uuid);
        playerData.remove(uuid);
        killCounts.remove(uuid);
        servantDeaths.remove(uuid);

        if (phase == Phase.WAR) checkWinCondition();
    }

    // ======================================================================= phase management
    public void startPreparation() {
        if (phase != Phase.WAITING) return;
        phase = Phase.PREPARATION;
        phaseTimer = PREPARATION_TICKS;
        broadcast(Component.translatable("grailwar.war.preparation_started", PREPARATION_TICKS / 1200)
                .withStyle(Phase.PREPARATION.color));
        // Spawn counterfeit grail shards in world
        spawnCounterfeitShards();
        syncAll(getServer());
    }

    public void startWar() {
        if (phase != Phase.PREPARATION) return;
        phase = Phase.WAR;
        phaseTimer = WAR_TICKS;

        // Give command seals to all
        for (UUID uuid : participants) {
            ServerPlayer p = getServer().getPlayerList().getPlayer(uuid);
            if (p != null) {
                MasterData md = MasterManager.data(p);
                md.setSeals(MasterData.MAX_SEALS);
                // Materialize servant if contracted
                if (md.hasServant() && md.isSpirit()) {
                    MasterManager.materialize(p, false);
                }
            }
        }

        // Spawn the Holy Grail at center
        spawnHolyGrail();

        broadcast(Component.translatable("grailwar.war.started").withStyle(Phase.WAR.color, ChatFormatting.BOLD));
        broadcast(Component.translatable("grailwar.war.grail_spawned").withStyle(ChatFormatting.GOLD));

        // Title screen for all
        for (UUID uuid : participants) {
            ServerPlayer p = getServer().getPlayerList().getPlayer(uuid);
            if (p != null) {
                p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(10, 100, 20));
                p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(
                        Component.translatable("grailwar.war.title").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD)));
                p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(
                        Component.translatable("grailwar.war.subtitle").withStyle(ChatFormatting.GOLD)));
            }
        }
    }

    public void endWar(@Nullable UUID winner) {
        if (phase == Phase.FINISHED) return;
        phase = Phase.FINISHED;
        this.winner = winner;

        String msg = winner != null
            ? getServer().getPlayerList().getPlayer(winner).getDisplayName().getString()
            : "none (draw)";
        broadcast(Component.translatable("grailwar.war.ended", msg).withStyle(Phase.FINISHED.color, ChatFormatting.BOLD));

        // Grant wish to winner
        if (winner != null) {
            ServerPlayer p = getServer().getPlayerList().getPlayer(winner);
            if (p != null) {
                p.getInventory().placeItemBackInInventory(new ItemStack(GWItems.HOLY_GRAIL.get()));
                p.displayClientMessage(Component.translatable("grailwar.war.wish_granted").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
            }
        }

        // Schedule reset
        getServer().execute(() -> {
            try { Thread.sleep(30000); } catch (InterruptedException ignored) {}
            resetWar();
        });
    }

    public void resetWar() {
        phase = Phase.WAITING;
        phaseTimer = 0;
        participants.clear();
        playerData.clear();
        killCounts.clear();
        servantDeaths.clear();
        winner = null;
        grailSpawned = false;
        grailPos = null;
        grailLevel = null;
        broadcast(Component.translatable("grailwar.war.reset").withStyle(ChatFormatting.GRAY));
        syncAll(getServer());
    }

    private void resetPhase() {
        phase = Phase.WAITING;
        phaseTimer = 0;
    }

    // ======================================================================= grail & world
    private void spawnHolyGrail() {
        ServerLevel overworld = getServer().getLevel(Level.OVERWORLD);
        if (overworld == null) return;

        // Find center of all participants
        Vec3 center = Vec3.ZERO;
        int count = 0;
        for (UUID uuid : participants) {
            ServerPlayer p = getServer().getPlayerList().getPlayer(uuid);
            if (p != null && p.level() == overworld) {
                center = center.add(p.position());
                count++;
            }
        }
        if (count > 0) center = center.scale(1.0 / count);

        BlockPos pos = BlockPos.containing(center.x, overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int)center.x, (int)center.z) + 5, center.z);
        grailPos = pos;
        grailLevel = overworld;
        grailSpawned = true;

        // Generate the Holy Grail structure
        HolyGrailStructure.generateHolyGrailStructure(overworld, pos);

        // Visual
        Vfx.of(VfxKind.PILLAR, new Vec3(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5)).a(3f).b(100).colors(0xFFFFE27A, 0xFFFFFFFF).life(600).range(512).send(overworld);
        Vfx.of(VfxKind.CIRCLE, new Vec3(pos.getX() + 0.5, pos.getY() - 0.5, pos.getZ() + 0.5)).a(8f).b(2).d(15).colors(0xFFFFD34D, 0xFFFFFFFF).life(600).variant(Vfx.TEX_SUMMON).range(512).send(overworld);
        overworld.playSound(null, pos, GWSounds.HOLY_CHOIR.get(), SoundSource.AMBIENT, 2f, 1f);
    }

    private void updateGrail() {
        if (!grailSpawned || grailLevel == null || grailPos == null) return;
        if (getServer().getTickCount() % 20 == 0) {
            Vec3 pos = new Vec3(grailPos.getX() + 0.5, grailPos.getY() + 1, grailPos.getZ() + 0.5);
            Vfx.of(VfxKind.SPARK, pos).a(0.3f).b(2).color(0xFFFFE27A).life(20).variant(Vfx.P_GLOW).send(grailLevel);
            if (getServer().getTickCount() % 100 == 0) {
                Vfx.of(VfxKind.SHOCKWAVE, pos).a(12).b(0).color(0xFFFFD34D).life(30).send(grailLevel);
            }
        }
    }

    private void spawnCounterfeitShards() {
        ServerLevel overworld = getServer().getLevel(Level.OVERWORLD);
        if (overworld == null) return;

        // Spawn shards around each participant
        for (UUID uuid : participants) {
            ServerPlayer p = getServer().getPlayerList().getPlayer(uuid);
            if (p != null) {
                for (int i = 0; i < 3; i++) {
                    double ang = p.getRandom().nextDouble() * Math.PI * 2;
                    double dist = 50 + p.getRandom().nextDouble() * 100;
                    int x = (int) (p.getX() + Math.cos(ang) * dist);
                    int z = (int) (p.getZ() + Math.sin(ang) * dist);
                    int y = overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);

                    // Drop shard item
                    overworld.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(
                            overworld, x + 0.5, y + 1, z + 0.5, new ItemStack(GWItems.COUNTERFEIT_SHARD.get())));
                }
            }
        }
    }

    // ======================================================================= win conditions
    private void checkWinCondition() {
        if (phase != Phase.WAR) return;

        // Count alive participants with alive servants
        List<UUID> alive = new ArrayList<>();
        for (UUID uuid : participants) {
            WarPlayerData data = playerData.get(uuid);
            ServerPlayer p = getServer().getPlayerList().getPlayer(uuid);
            if (p != null && p.isAlive() && data != null && data.alive && (data.servantAlive || data.hasContractedServant)) {
                alive.add(uuid);
            }
        }

        if (alive.size() <= 1) {
            endWar(alive.isEmpty() ? null : alive.get(0));
        }
    }

    // ======================================================================= sync & persistence
    /** Every player sees the war's phase (the HUD and the night music follow it), not only its participants. */
    public void syncAll(@Nullable MinecraftServer server) {
        if (server == null) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) syncPlayer(p);
    }

    public void syncPlayer(ServerPlayer player) {
        CompoundTag tag = new CompoundTag();
        tag.putString("phase", phase.id);
        tag.putInt("phaseTimer", phaseTimer);
        tag.putInt("participants", participants.size());
        tag.putBoolean("grailSpawned", grailSpawned);
        if (grailPos != null) {
            tag.putLong("grailPos", grailPos.asLong());
        }
        if (winner != null) tag.putUUID("winner", winner);

        WarPlayerData data = playerData.get(player.getUUID());
        if (data != null) {
            tag.putBoolean("alive", data.alive);
            tag.putBoolean("servantAlive", data.servantAlive);
            tag.putInt("kills", killCounts.getOrDefault(player.getUUID(), 0));
            tag.putInt("servantDeaths", servantDeaths.getOrDefault(player.getUUID(), 0));
        }

        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new com.grailwar.net.GWNetwork.WarSync(
                phase.id, phaseTimer, participants.size(), grailSpawned, grailPos != null ? grailPos.asLong() : 0L, winner,
                data == null || data.alive, data != null && data.servantAlive,
                killCounts.getOrDefault(player.getUUID(), 0), servantDeaths.getOrDefault(player.getUUID(), 0)));
    }

    public void save(MinecraftServer server) {
        CompoundTag tag = new CompoundTag();
        tag.putString("phase", phase.id);
        tag.putInt("phaseTimer", phaseTimer);
        tag.putBoolean("grailSpawned", grailSpawned);
        if (grailPos != null) tag.putLong("grailPos", grailPos.asLong());
        if (grailLevel != null) tag.putString("grailDim", grailLevel.dimension().location().toString());
        if (winner != null) tag.putUUID("winner", winner);

        ListTag parts = new ListTag();
        for (UUID uuid : participants) {
            CompoundTag p = new CompoundTag();
            p.putUUID("uuid", uuid);
            WarPlayerData data = playerData.get(uuid);
            if (data != null) {
                p.putBoolean("alive", data.alive);
                p.putBoolean("servantAlive", data.servantAlive);
                p.putBoolean("disconnected", data.disconnected);
            }
            p.putInt("kills", killCounts.getOrDefault(uuid, 0));
            p.putInt("servantDeaths", servantDeaths.getOrDefault(uuid, 0));
            parts.add(p);
        }
        tag.put("players", parts);

        // server.getWorldData().set(GrailWar.id("grail_war"), tag); // TODO: Use proper WorldSavedData
    }

    public void load(MinecraftServer server) {
        // CompoundTag tag = server.getWorldData().get(GrailWar.id("grail_war")); // TODO: Use proper WorldSavedData
        // if (tag == null) return;
        //
        // phase = Phase.valueOf(tag.getString("phase").toUpperCase());
        // phaseTimer = tag.getInt("phaseTimer");
        // grailSpawned = tag.getBoolean("grailSpawned");
        // if (tag.contains("grailPos")) grailPos = BlockPos.of(tag.getLong("grailPos"));
        // if (tag.contains("grailDim")) {
        //     ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION, GrailWar.id(tag.getString("grailDim")));
        //     grailLevel = server.getLevel(dim);
        // }
        // if (tag.contains("winner")) winner = tag.getUUID("winner");
        //
        // if (tag.contains("players")) {
        //     for (var el : tag.getList("players", 10)) {
        //         CompoundTag p = (CompoundTag) el;
        //         UUID uuid = p.getUUID("uuid");
        //         participants.add(uuid);
        //         WarPlayerData data = new WarPlayerData(uuid);
        //         data.alive = p.getBoolean("alive");
        //         data.servantAlive = p.getBoolean("servantAlive");
        //         data.disconnected = p.getBoolean("disconnected");
        //         playerData.put(uuid, data);
        //         killCounts.put(uuid, p.getInt("kills"));
        //         servantDeaths.put(uuid, p.getInt("servantDeaths"));
        //     }
        // }
    }

    // ======================================================================= getters
    public Phase getPhase() { return phase; }
    public int getPhaseTimer() { return phaseTimer; }
    public Set<UUID> getParticipants() { return Collections.unmodifiableSet(participants); }
    public boolean isParticipant(UUID uuid) { return participants.contains(uuid); }
    public int getParticipantCount() { return participants.size(); }
    @Nullable public UUID getWinner() { return winner; }
    @Nullable public BlockPos getGrailPos() { return grailPos; }
    @Nullable public ServerLevel getGrailLevel() { return grailLevel; }
    public boolean isGrailSpawned() { return grailSpawned; }
    public int getKills(UUID uuid) { return killCounts.getOrDefault(uuid, 0); }
    public int getServantDeaths(UUID uuid) { return servantDeaths.getOrDefault(uuid, 0); }

    @Nullable
    private MinecraftServer getServer() {
        return serverInstance;
    }

    private static MinecraftServer serverInstance;

    public static void setServerInstance(MinecraftServer server) {
        serverInstance = server;
    }

    public void broadcast(Component msg) {
        MinecraftServer server = getServer();
        if (server != null) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (participants.contains(p.getUUID())) {
                    p.displayClientMessage(msg, false);
                }
            }
        }
    }

    private static class WarPlayerData {
        final UUID uuid;
        boolean alive = true;
        boolean servantAlive = false;
        boolean hasContractedServant = false;
        boolean disconnected = false;

        WarPlayerData(UUID uuid) {
            this.uuid = uuid;
        }
    }
}
