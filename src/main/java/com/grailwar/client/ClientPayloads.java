package com.grailwar.client;

import com.grailwar.client.vfx.VfxManager;
import com.grailwar.net.GWNetwork;
import com.grailwar.net.NPClashPayload;
import com.grailwar.net.VfxPayload;
import com.grailwar.registry.GWAttachments;
import net.minecraft.client.Minecraft;

/** Client-side handlers for server payloads (only ever class-loaded on the client). */
public final class ClientPayloads {
    public static void masterSync(GWNetwork.MasterSync p) {
        var player = Minecraft.getInstance().player;
        if (player != null) player.getData(GWAttachments.MASTER).readSync(p.tag());
    }

    public static void vfx(VfxPayload p) {
        VfxManager.add(p);
    }

    public static void warSync(GWNetwork.WarSync p) {
        WarClientState.onSync(p);
    }

    public static void musicZone(GWNetwork.MusicZone p) {
        GWMusic.setZone(p.zone());
    }

    public static void npClash(NPClashPayload p) {
        if (p.phase() == 0) {
            NPClashCinematic.startCinematic(p);
        } else {
            NPClashCinematic.updateCinematic(p);
        }
        if (p.phase() >= 2) {
            // Schedule end after a short delay to show result
            Minecraft.getInstance().execute(() -> {
                // End after showing result for a bit
            });
        }
    }

    private ClientPayloads() {}
}
