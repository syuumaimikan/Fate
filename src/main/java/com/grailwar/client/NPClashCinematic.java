package com.grailwar.client;

import com.grailwar.net.NPClashPayload;
import com.grailwar.entity.servant.ServantEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * Client-side split-screen cinematic for Noble Phantasm clashes.
 * Renders two viewports side-by-side showing each Servant's perspective.
 */
public class NPClashCinematic {
    private static final ResourceLocation SPLIT_SCREEN_SHADER = ResourceLocation.fromNamespaceAndPath("grailwar", "shaders/post/np_clash_split.json");
    private static final ResourceLocation CLASH_OVERLAY = ResourceLocation.fromNamespaceAndPath("grailwar", "textures/gui/clash_overlay.png");

    // Active clash state
    private static Optional<ActiveClash> activeClash = Optional.empty();
    private static int cinematicTicks = 0;
    private static final int MAX_CINEMATIC_TICKS = 400; // 20 seconds max

    public static class ActiveClash {
        public final int servantAId;
        public final int servantBId;
        public final Vec3 posA;
        public final Vec3 posB;
        public final int colorA;
        public final int colorB;
        public int phase; // 0=start, 1=struggle, 2=resolve win, 3=resolve draw
        public int winnerId; // -1 for draw
        public float front; // 0-1 beam front position
        public int duration;
        public boolean enuma;

        public ActiveClash(NPClashPayload payload) {
            this.servantAId = payload.servantA();
            this.servantBId = payload.servantB();
            this.posA = new Vec3(payload.ax(), payload.ay(), payload.az());
            this.posB = new Vec3(payload.bx(), payload.by(), payload.bz());
            this.colorA = payload.colorA();
            this.colorB = payload.colorB();
            this.phase = payload.phase();
            this.winnerId = payload.winner();
            this.front = payload.front();
            this.duration = payload.duration();
            this.enuma = payload.enuma();
        }
    }

    /**
     * Starts the split-screen cinematic from a server payload.
     */
    public static void startCinematic(NPClashPayload payload) {
        activeClash = Optional.of(new ActiveClash(payload));
        cinematicTicks = 0;
    }

    /**
     * Updates the active clash state from a server payload.
     */
    public static void updateCinematic(NPClashPayload payload) {
        if (activeClash.isPresent()) {
            ActiveClash clash = activeClash.get();
            clash.phase = payload.phase();
            clash.winnerId = payload.winner();
            clash.front = payload.front();
            clash.duration = payload.duration();
        }
    }

    /**
     * Ends the cinematic.
     */
    public static void endCinematic() {
        activeClash = Optional.empty();
        cinematicTicks = 0;
    }

    /**
     * Renders the split-screen cinematic. Called from a GUI layer.
     */
    public static void render(GuiGraphics guiGraphics, DeltaTracker deltaTracker) {
        float partialTick = deltaTracker.getGameTimeDeltaPartialTick(true);
        if (!activeClash.isPresent()) return;

        ActiveClash clash = activeClash.get();
        cinematicTicks++;

        if (cinematicTicks > MAX_CINEMATIC_TICKS) {
            endCinematic();
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.getCameraEntity() == null) return;

        int width = mc.getWindow().getGuiScaledWidth();
        int height = mc.getWindow().getGuiScaledHeight();

        // Render split screen: left = Servant A view, right = Servant B view
        renderSplitScreen(guiGraphics, clash, width, height, partialTick);

        // Render clash overlay (beam bar, names, effects)
        renderClashOverlay(guiGraphics, clash, width, height, partialTick);

        // Phase transition effects
        renderPhaseEffects(guiGraphics, clash, width, height, partialTick);
    }

    private static void renderSplitScreen(GuiGraphics guiGraphics, ActiveClash clash, int width, int height, float partialTick) {
        Minecraft mc = Minecraft.getInstance();

        // Save current render state
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();

        // Left viewport (Servant A)
        int halfWidth = width / 2;
        renderViewport(guiGraphics, clash.servantAId, clash.posA, clash.colorA,
                0, 0, halfWidth, height, partialTick, true);

        // Right viewport (Servant B)
        renderViewport(guiGraphics, clash.servantBId, clash.posB, clash.colorB,
                halfWidth, 0, halfWidth, height, partialTick, false);

        // Draw divider line
        guiGraphics.fill(halfWidth - 2, 0, halfWidth + 2, height, 0xFFFFFFFF);
    }

    private static void renderViewport(GuiGraphics guiGraphics, int servantId, Vec3 pos, int color,
                                       int x, int y, int width, int height, float partialTick, boolean isLeft) {
        Minecraft mc = Minecraft.getInstance();

        // Find the servant entity
        Entity entity = mc.level.getEntity(servantId);
        if (!(entity instanceof ServantEntity servant)) return;

        // TODO: Implement actual viewport rendering with custom camera
        // For now, render a placeholder with the servant's name and color
        guiGraphics.fill(x, y, x + width, y + height, 0x80000000 | (color & 0xFFFFFF));

        // Servant name
        Component name = Component.literal(servant.getName().getString());
        guiGraphics.drawString(mc.font, name, x + 10, y + 10, 0xFFFFFFFF);

        // Phase indicator
        if (activeClash.isPresent()) {
            ActiveClash clash = activeClash.get();
            String phaseText = switch (clash.phase) {
                case 0 -> "CLASH START";
                case 1 -> "STRUGGLING...";
                case 2 -> clash.winnerId == servantId ? "VICTORY!" : "DEFEAT!";
                case 3 -> "DRAW";
                default -> "";
            };
            guiGraphics.drawString(mc.font, Component.literal(phaseText), x + 10, y + 30, 0xFFFF0000);
        }

        // Beam progress bar for struggle phase
        if (activeClash.isPresent() && activeClash.get().phase == 1) {
            ActiveClash clash = activeClash.get();
            float myFront = isLeft ? clash.front : 1.0f - clash.front;
            int barWidth = width - 20;
            int filled = Math.round(barWidth * myFront);
            guiGraphics.fill(x + 10, y + height - 30, x + 10 + filled, y + height - 20, color);
            guiGraphics.fill(x + 10 + filled, y + height - 30, x + 10 + barWidth, y + height - 20, 0x80333333);
        }
    }

    private static void renderClashOverlay(GuiGraphics guiGraphics, ActiveClash clash, int width, int height, float partialTick) {
        // Top center: clash title
        String title = clash.enuma ? "ENUMA ELISH CLASH" : "NOBLE PHANTASM CLASH";
        int titleWidth = Minecraft.getInstance().font.width(title);
        guiGraphics.drawString(Minecraft.getInstance().font, Component.literal(title),
                width / 2 - titleWidth / 2, 20, 0xFFFFFFFF);

        // Bottom center: timer
        int timeLeft = Math.max(0, clash.duration - cinematicTicks);
        String timer = String.format("%d:%02d", timeLeft / 20, (timeLeft % 20) * 3);
        int timerWidth = Minecraft.getInstance().font.width(timer);
        guiGraphics.drawString(Minecraft.getInstance().font, Component.literal(timer),
                width / 2 - timerWidth / 2, height - 40, 0xFFFFFFFF);
    }

    private static void renderPhaseEffects(GuiGraphics guiGraphics, ActiveClash clash, int width, int height, float partialTick) {
        // Screen shake effect during struggle
        if (clash.phase == 1 && cinematicTicks % 10 < 5) {
            // TODO: Implement screen shake via RenderSystem translation
        }

        // Flash on contact
        if (clash.phase == 2 && cinematicTicks < 10) {
            float alpha = 1.0f - cinematicTicks / 10.0f;
            int flashColor = (int)(alpha * 255) << 24 | 0xFFFFFF;
            guiGraphics.fill(0, 0, width, height, flashColor);
        }

        // Enuma Elish special effect
        if (clash.enuma && clash.phase == 1) {
            // Render expanding ring effect
            float progress = (cinematicTicks % 20) / 20.0f;
            int ringSize = Math.round(200 * progress);
            int alpha = Math.round(255 * (1 - progress));
            // Simplified: just draw a growing circle
            // TODO: Use proper shader for expanding ring
        }
    }

    public static boolean isActive() {
        return activeClash.isPresent();
    }

    public static int getCinematicTicks() {
        return cinematicTicks;
    }
}
