package com.grailwar.client.screen;

import com.grailwar.client.render.GWRenderTypes;
import com.grailwar.net.GWNetwork;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

/** The vessel asks what you desire. */
public class GrailScreen extends Screen {
    private int age;

    public GrailScreen() {
        super(Component.translatable("grailwar.grail.title"));
    }

    @Override
    protected void init() {
        int bw = 220, x = (width - bw) / 2, y = height / 2 - 18;
        for (int i = 0; i < 4; i++) {
            final int wish = i;
            addRenderableWidget(Button.builder(Component.translatable("grailwar.wish." + i), b -> {
                        PacketDistributor.sendToServer(new GWNetwork.GrailWish(wish));
                        onClose();
                    }).bounds(x, y + i * 24, bw, 20)
                    .tooltip(Tooltip.create(Component.translatable("grailwar.wish." + i + ".desc"))).build());
        }
    }

    @Override
    public void tick() {
        age++;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        g.fillGradient(0, 0, width, height, 0xC0100A00, 0xE0040200);
        float t = age + pt;
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        int s = (int) (Math.min(width, height) * (0.9f + 0.05f * Mth.sin(t * 0.08f)));
        g.setColor(1f, 0.8f, 0.35f, Mth.clamp(t / 20f, 0, 1) * 0.55f);
        g.blit(GWRenderTypes.GLOW, (width - s) / 2, height / 2 - s / 2 - 30, s, s, 0, 0, 128, 128, 128, 128);
        int f = s / 2;
        g.setColor(1f, 0.95f, 0.8f, Mth.clamp(t / 20f, 0, 1) * 0.6f);
        g.blit(GWRenderTypes.FLARE, (width - f) / 2, height / 2 - f / 2 - 60, f, f, 0, 0, 128, 128, 128, 128);
        g.setColor(1, 1, 1, 1);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        float a = Mth.clamp((age + pt) / 15f, 0, 1);
        int alpha = Math.max(5, (int) (a * 255)) << 24;
        g.pose().pushPose();
        g.pose().translate(width / 2f, height / 2f - 72, 0);
        g.pose().scale(2f, 2f, 1);
        g.drawCenteredString(font, title, 0, 0, alpha | 0xFFE27A);
        g.pose().popPose();
        g.drawCenteredString(font, Component.translatable("grailwar.grail.prompt"), width / 2, height / 2 - 44, alpha | 0xD8C8A0);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
