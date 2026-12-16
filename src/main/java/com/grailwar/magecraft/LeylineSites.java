package com.grailwar.magecraft;

import com.grailwar.block.LeylineAnchorBlock;
import com.grailwar.master.MasterManager;
import com.grailwar.vfx.Vfx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Persistent ownership and temporary bounded fields, local to each dimension. */
public final class LeylineSites extends SavedData {
    /** Types of leyline sites. */
    public enum NodeType {
        /** Standard leyline intersection node. */
        NODE,
        /** Powerful spiritual land with thin world boundary. */
        SPIRITUAL_LAND,
        /** Mage Association branch office. */
        MAGE_ASSOCIATION,
        /** Holy Church headquarters. */
        CHURCH_HQ,
        /** Clock Tower (unique). */
        CLOCK_TOWER,
        /** Magus Workshop. */
        WORKSHOP
    }
    private static final int CAPTURE_TICKS = 100;
    private static final int FIELD_TICKS = 1200;
    private static final int FIELD_RADIUS = 20;
    private static final int FIELD_COLOR = 0xAC63DDE7;
    private static final double CAPTURE_DISTANCE_SQR = 36;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private final Map<BlockPos, Site> sites = new HashMap<>();

    /**
     * Registers a leyline node at the given position.
     * Creates a new site entry if one doesn't exist.
     */
    public void registerNode(BlockPos pos, NodeType type) {
        Site site = sites.computeIfAbsent(pos.immutable(), key -> new Site());
        site.nodeType = type;
        setDirty();
    }

    /** Gets the node type at the given position, or NODE if none registered. */
    public NodeType getNodeType(BlockPos pos) {
        Site site = sites.get(pos);
        return site != null ? site.nodeType : NodeType.NODE;
    }

    /** Checks if a position has a registered leyline node. */
    public boolean hasNode(BlockPos pos) {
        return sites.containsKey(pos);
    }

    public static LeylineSites get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(LeylineSites::new, LeylineSites::load), "grailwar_leylines");
    }

    public void startCapture(ServerLevel level, BlockPos pos, ServerPlayer player) {
        Site site = sites.computeIfAbsent(pos.immutable(), key -> new Site());
        if (holds(level, site, player)) {
            tell(player, "held");
        } else if (site.wardExpires > level.getGameTime()) {
            tell(player, "protected");
        } else if (site.contender == null || site.contender.equals(player.getUUID())) {
            if (site.contender == null) {
                site.contender = player.getUUID();
                tell(player, "capture");
            }
        } else {
            tell(player, "contested");
        }
    }

    public boolean buildWard(ServerLevel level, BlockPos pos, ServerPlayer player) {
        Site site = sites.get(pos);
        if (site == null || !holds(level, site, player)) {
            tell(player, "claim_first");
            return false;
        }
        if (site.wardExpires > level.getGameTime()) {
            tell(player, "ward_active");
            return false;
        }
        site.wardExpires = level.getGameTime() + FIELD_TICKS;
        site.integrity = 3;
        site.insiders.clear();
        setDirty();
        tell(player, "ward_built");
        showWard(level, pos);
        return true;
    }

    public boolean severWard(ServerLevel level, BlockPos pos, ServerPlayer player) {
        Site site = sites.get(pos);
        long now = level.getGameTime();
        if (site == null || site.wardExpires <= now) {
            tell(player, "ward_missing");
            return false;
        }
        if (site.nextSever > now) return false;
        Vec3 at = Vec3.atBottomCenterOf(pos.above());
        if (holds(level, site, player) || --site.integrity <= 0) {
            site.wardExpires = 0;
            site.insiders.clear();
            tell(player, "ward_severed");
            Vfx.shockwave(level, at, FIELD_RADIUS, 0x95DA98F8, 18, false);
        } else {
            site.nextSever = now + 16;
            player.displayClientMessage(Component.translatable("grailwar.leyline.ward_integrity", site.integrity), true);
            Vfx.flare(level, at, 0.7f, 0xFFF4B8FB, 12);
        }
        setDirty();
        return true;
    }

    public void remove(BlockPos pos) {
        if (sites.remove(pos) != null) setDirty();
    }

    public boolean canBreak(ServerLevel level, BlockPos pos, ServerPlayer player) {
        Site site = sites.get(pos);
        if (site == null || site.wardExpires <= level.getGameTime() || holds(level, site, player)) return true;
        tell(player, "protected");
        return false;
    }

    public void tick(ServerLevel level) {
        long now = level.getGameTime();
        if (now % 10 != 0) return;
        var iterator = sites.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            BlockPos pos = entry.getKey();
            Site site = entry.getValue();
            if (!level.isPositionEntityTicking(pos)) {
                site.contender = null;
                site.progress = 0;
                site.insiders.clear();
                continue;
            }
            if (!(level.getBlockState(pos).getBlock() instanceof LeylineAnchorBlock)) {
                iterator.remove();
                setDirty();
                continue;
            }
            tickCapture(level, pos, site);
            if (site.owner == null && site.contender == null) {
                iterator.remove();
                continue;
            }
            if (site.wardExpires > now) {
                tickWard(level, pos, site, now);
            } else if (site.wardExpires != 0) {
                site.wardExpires = 0;
                site.insiders.clear();
                setDirty();
            }
            var owner = player(level, site.owner);
            if (now % 40 == 0 && owner != null && owner.distanceToSqr(Vec3.atCenterOf(pos)) <= FIELD_RADIUS * FIELD_RADIUS) {
                var master = MasterManager.data(owner);
                if (master.isMaster() && master.mana() < master.maxMana()) master.setMana(Math.min(master.mana() + 3, master.maxMana()));
            }
        }
    }

    private void tickCapture(ServerLevel level, BlockPos pos, Site site) {
        if (site.contender == null) return;
        ServerPlayer claimant = player(level, site.contender);
        Vec3 center = Vec3.atCenterOf(pos);
        if (claimant == null || !eligible(claimant) || claimant.distanceToSqr(center) > CAPTURE_DISTANCE_SQR) {
            site.contender = null;
            site.progress = 0;
            return;
        }
        for (ServerPlayer other : level.players()) {
            if (other != claimant && eligible(other) && !claimant.isAlliedTo(other)
                    && other.distanceToSqr(center) <= CAPTURE_DISTANCE_SQR) {
                site.progress = Math.max(0, site.progress - 10);
                tell(claimant, "contested");
                return;
            }
        }
        site.progress += 10;
        if (site.progress < CAPTURE_TICKS) {
            claimant.displayClientMessage(Component.translatable("grailwar.leyline.progress", site.progress), true);
            return;
        }
        site.owner = claimant.getUUID();
        site.ownerName = claimant.getScoreboardName();
        site.contender = null;
        site.progress = 0;
        setDirty();
        Vfx.circle(level, Vec3.atBottomCenterOf(pos.above()), UP, 3, FIELD_COLOR, 24, Vfx.TEX_RUNE, 2);
        tell(claimant, "claimed");
    }

    private static boolean eligible(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator();
    }

    private static void showWard(ServerLevel level, BlockPos pos) {
        Vfx.circle(level, Vec3.atBottomCenterOf(pos).add(0, 0.07, 0), UP, FIELD_RADIUS, FIELD_COLOR, 45, Vfx.TEX_RUNE, 0.3f);
    }

    private static void tickWard(ServerLevel level, BlockPos pos, Site site, long now) {
        if (now % 40 == 0) showWard(level, pos);
        Set<UUID> inside = new HashSet<>();
        Vec3 center = Vec3.atCenterOf(pos);
        var owner = player(level, site.owner);
        for (ServerPlayer intruder : level.players()) {
            if (!eligible(intruder) || intruder.distanceToSqr(center) > FIELD_RADIUS * FIELD_RADIUS || holds(level, site, intruder)) continue;
            inside.add(intruder.getUUID());
            if (site.insiders.contains(intruder.getUUID())) continue;
            tell(intruder, "entered");
            if (owner != null) owner.displayClientMessage(Component.translatable("grailwar.leyline.intruder", intruder.getDisplayName()), true);
            Vfx.burst(level, intruder.position().add(0, 1, 0), Vfx.P_RUNE, 5, 0.12f, 0.12f, FIELD_COLOR, 14);
        }
        site.insiders.clear();
        site.insiders.addAll(inside);
    }

    private static ServerPlayer player(ServerLevel level, UUID uuid) {
        return uuid != null && level.getPlayerByUUID(uuid) instanceof ServerPlayer player ? player : null;
    }

    private static boolean holds(ServerLevel level, Site site, ServerPlayer player) {
        if (player.getUUID().equals(site.owner)) return true;
        var team = player.getTeam();
        return team != null && site.ownerName != null && level.getScoreboard().getPlayersTeam(site.ownerName) == team;
    }

    private static void tell(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable("grailwar.leyline." + key), true);
    }

    private static LeylineSites load(CompoundTag tag, HolderLookup.Provider registry) {
        LeylineSites data = new LeylineSites();
        for (Tag row : tag.getList("Sites", Tag.TAG_COMPOUND)) {
            CompoundTag values = (CompoundTag) row;
            Site site = new Site();
            if (values.hasUUID("Owner")) site.owner = values.getUUID("Owner");
            if (values.contains("OwnerName")) site.ownerName = values.getString("OwnerName");
            site.wardExpires = values.getLong("WardExpires");
            site.integrity = values.getInt("Integrity");
            if (values.contains("NodeType")) site.nodeType = NodeType.values()[values.getInt("NodeType")];
            data.sites.put(BlockPos.of(values.getLong("Pos")), site);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registry) {
        ListTag rows = new ListTag();
        sites.forEach((pos, site) -> {
            if (site.owner == null) return;
            CompoundTag values = new CompoundTag();
            values.putLong("Pos", pos.asLong());
            values.putUUID("Owner", site.owner);
            if (site.ownerName != null) values.putString("OwnerName", site.ownerName);
            values.putLong("WardExpires", site.wardExpires);
            values.putInt("Integrity", site.integrity);
            values.putInt("NodeType", site.nodeType.ordinal());
            rows.add(values);
        });
        tag.put("Sites", rows);
        return tag;
    }

    private static final class Site {
        UUID owner;
        String ownerName;
        UUID contender;
        int progress;
        int integrity;
        long wardExpires;
        long nextSever;
        final Set<UUID> insiders = new HashSet<>();
        NodeType nodeType = NodeType.NODE;
    }
}
