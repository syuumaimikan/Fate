package com.grailwar.client;

import com.grailwar.GrailWar;
import com.grailwar.client.gui.ScreenFx;
import com.grailwar.client.vfx.VfxManager;
import com.grailwar.master.MasterData;
import com.grailwar.registry.GWAttachments;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** Game-bus client hooks: effect ticking, world-space VFX rendering, camera shake, keys. */
@EventBusSubscriber(modid = GrailWar.MODID, value = Dist.CLIENT)
public final class ClientEvents {
    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        // Handle hit pause - freeze game logic but continue rendering
        if (ScreenFx.getHitPauseTimer() > 0) {
            ScreenFx.setHitPauseTimer(ScreenFx.getHitPauseTimer() - 1);
            return; // Skip game logic tick during hit pause
        }

        VfxManager.tick();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            MasterData md = mc.player.getData(GWAttachments.MASTER);
            if (md.sealFlash > 0) md.sealFlash--;
            Keys.handle();
        }
    }

    @SubscribeEvent
    public static void renderStage(RenderLevelStageEvent e) {
        VfxManager.render(e);
        com.grailwar.client.vfx.WorldShader.render(e);
    }

    @SubscribeEvent
    public static void camera(ViewportEvent.ComputeCameraAngles e) {
        ScreenFx.camera(e);
    }

    @SubscribeEvent
    public static void fogColor(ViewportEvent.ComputeFogColor e) {
        com.grailwar.client.vfx.PhantasmDirector.fogColor(e);
    }

    @SubscribeEvent
    public static void fov(ViewportEvent.ComputeFov e) {
        com.grailwar.client.vfx.PhantasmDirector.fov(e);
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut e) {
        ScreenFx.clear();
        com.grailwar.client.vfx.PhantasmDirector.clear();
    }

    private ClientEvents() {}
}
