package com.grailwar.client.screen;

import com.grailwar.client.Keys;
import com.grailwar.client.gui.HudOverlay;
import com.grailwar.master.MasterData;
import com.grailwar.net.GWNetwork;
import com.grailwar.registry.GWAttachments;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;

import java.util.List;

/** Radial menu for the four Command Seal orders. Hold the key, point, click (or press 1-4). */
public class SealScreen extends Screen {
    private static final String[] ORDERS = {"come", "unleash", "empower", "restore"};
    private static final int RED = 0xFFFF1E3C;
    private int hovered = -1;
    private int open;

    public SealScreen() {
        super(Component.translatable("grailwar.seal.title"));
    }

    @Override
    public void tick() {
        open++;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private MasterData data() {
        return Minecraft.getInstance().player.getData(GWAttachments.MASTER);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        g.fillGradient(0, 0, width, height, 0x60100004, 0xA0100004);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        float k = Mth.clamp((open + pt) / 5f, 0, 1);
        k = 1 - (1 - k) * (1 - k);
        float cx = width / 2f, cy = height / 2f;
        float r0 = 34 * k, r1 = 92 * k;
        double dx = mx - cx, dy = my - cy;
        double dist = Math.sqrt(dx * dx + dy * dy);
        hovered = -1;
        if (dist > 26 && dist < 140) {
            double ang = Math.toDegrees(Math.atan2(dy, dx)) + 90 + 45;
            ang = ((ang % 360) + 360) % 360;
            hovered = (int) (ang / 90) % 4;
        }
        MasterData md = data();
        boolean any = md.seals() > 0;
        g.flush();
        for (int i = 0; i < 4; i++) {
            float a0 = -90 - 45 + i * 90 + 2, a1 = a0 + 86;
            boolean h = i == hovered && any;
            int col = h ? 0xD0B01028 : 0x90200810;
            sector(g, cx, cy, r0, r1 + (h ? 6 : 0), a0, a1, col);
            sector(g, cx, cy, r1 + (h ? 6 : 0) - 1.5f, r1 + (h ? 6 : 0), a0, a1, h ? 0xFFFF5A6E : 0xA0802030);
        }
        HudOverlay.drawCrest(g, (int) cx - 24, (int) cy - 24, 48, md.seals(), md.sealFlash, open + pt);
        for (int i = 0; i < 4; i++) {
            double mid = Math.toRadians(-90 + i * 90);
            float lx = cx + (float) Math.cos(mid) * (r0 + r1) / 2f, ly = cy + (float) Math.sin(mid) * (r0 + r1) / 2f;
            Component name = Component.translatable("grailwar.seal.order." + ORDERS[i]);
            int c = !any ? 0xFF706060 : (i == hovered ? 0xFFFFFFFF : 0xFFFFB0B8);
            g.drawCenteredString(font, name, (int) lx, (int) ly - 8, c);
            g.drawCenteredString(font, Component.literal("[" + (i + 1) + "]"), (int) lx, (int) ly + 3, 0xFF9A6A70);
        }
        Component count = Component.translatable("grailwar.seal.remaining", md.seals()).withStyle(any ? ChatFormatting.RED : ChatFormatting.DARK_GRAY);
        g.drawCenteredString(font, count, (int) cx, (int) (cy + r1 + 14), 0xFFFFFFFF);
        if (hovered >= 0) {
            List<FormattedCharSequence> lines = font.split(Component.translatable("grailwar.seal.order." + ORDERS[hovered] + ".desc"), 220);
            int y = (int) (cy + r1 + 28);
            for (FormattedCharSequence l : lines) {
                g.drawCenteredString(font, l, (int) cx, y, 0xFFE8D8D8);
                y += 10;
            }
        }
        g.drawCenteredString(font, title, (int) cx, (int) (cy - r1 - 20), RED);
    }

    private static void sector(GuiGraphics g, float cx, float cy, float r0, float r1, float a0, float a1, int color) {
        Matrix4f m = g.pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        int n = 24;
        for (int i = 0; i <= n; i++) {
            double a = Math.toRadians(a0 + (a1 - a0) * i / n);
            float c = (float) Math.cos(a), s = (float) Math.sin(a);
            b.addVertex(m, cx + c * r0, cy + s * r0, 0).setColor(color);
            b.addVertex(m, cx + c * r1, cy + s * r1, 0).setColor(color);
        }
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.disableBlend();
    }

    private void choose(int order) {
        if (order < 0 || data().seals() <= 0) return;
        PacketDistributor.sendToServer(new GWNetwork.SealOrder(order));
        onClose();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && hovered >= 0) {
            choose(hovered);
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key >= 49 && key <= 52) {
            choose(key - 49);
            return true;
        }
        if (Keys.SEALS.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
}
