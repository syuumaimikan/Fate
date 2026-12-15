package com.grailwar.world;

import com.grailwar.GrailWar;
import com.grailwar.net.GWNetwork;
import com.grailwar.structure.DistrictPlacer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Tells each player's client which scored place they are standing in, so it can choose the music.
 * Structures are only known to the server, so this is checked here every two seconds and sent when it changes.
 */
@EventBusSubscriber(modid = GrailWar.MODID)
public final class MusicZones {
    public static final int NONE = 0, AMUSEMENT_PARK = 1;
    private static final ResourceKey<Structure> PARK = ResourceKey.create(Registries.STRUCTURE, GrailWar.id("misaki_amusement_park"));
    private static final Map<ServerPlayer, Integer> SENT = new WeakHashMap<>();
    private static final Map<String, DistrictPlacer.Manifest> MANIFESTS = new java.util.concurrent.ConcurrentHashMap<>();

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer sp) || sp.tickCount % 40 != 7) return;
        int zone = zoneAt(sp.serverLevel(), sp.blockPosition());
        Integer last = SENT.get(sp);
        if (last == null || last != zone) {
            SENT.put(sp, zone);
            PacketDistributor.sendToPlayer(sp, new GWNetwork.MusicZone(zone));
        }
    }

    public static int zoneAt(ServerLevel level, BlockPos pos) {
        Structure park = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(PARK);
        if (park != null && level.structureManager().getStructureAt(pos, park).isValid()) return AMUSEMENT_PARK;
        if (inDistrict(level, pos, "misaki_park")) return AMUSEMENT_PARK;
        return NONE;
    }

    /** Inside a district built with /grailwar district (which places blocks, not a structure). */
    private static boolean inDistrict(ServerLevel level, BlockPos pos, String name) {
        BlockPos origin = DistrictPlacer.Sites.get(level).origin(name);
        if (origin == null) return false;
        DistrictPlacer.Manifest m = MANIFESTS.computeIfAbsent(name, n -> DistrictPlacer.manifest(level.getServer(), n));
        if (m == null) return false;
        int dx = pos.getX() - origin.getX(), dz = pos.getZ() - origin.getZ(), dy = pos.getY() - origin.getY();
        return dx >= 0 && dx < m.sizeX() && dz >= 0 && dz < m.sizeZ() && dy >= -m.ground() - 8 && dy < m.sizeY();
    }

    private MusicZones() {}
}
