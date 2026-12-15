package com.grailwar.client.screen;

import com.grailwar.client.Keys;
import com.grailwar.core.ServantType;
import com.grailwar.master.MasterData;
import com.grailwar.net.GWNetwork;
import com.grailwar.registry.GWAttachments;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Every Servant bound to the player: the one serving now on top, those waiting in spirit form below. Click one (or press
 * its number) to call it back; the current one takes its place in reserve.
 */
public class RosterScreen extends Screen {
    private static final int ROW = 24, WIDTH = 260, GOLD = 0xFFE0B050;
    private int open;
    private int hovered = -1;
    private float scroll;

    public RosterScreen() {
        super(Component.translatable("grailwar.roster.title"));
    }

    private MasterData data() {
        return Minecraft.getInstance().player.getData(GWAttachments.MASTER);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        open++;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        g.fillGradient(0, 0, width, height, 0xC0080610, 0xE0080610);
        int left = width / 2 - WIDTH / 2;
        // a dark sheet behind the list, so the HUD and chat underneath don't read through
        g.fill(left - 12, 8, left + WIDTH + 14, height - 6, 0xF0100C16);
        g.renderOutline(left - 12, 8, WIDTH + 26, height - 14, 0x80E0B050);
    }

    private int listTop() {
        return 74;
    }

    private int visibleRows() {
        return Math.max(3, (height - listTop() - 46) / ROW);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        float k = Mth.clamp((open + pt) / 5f, 0, 1);
        k = 1 - (1 - k) * (1 - k);
        MasterData md = data();
        int cx = width / 2, left = cx - WIDTH / 2;
        int alpha = (int) (k * 255);
        g.drawCenteredString(font, title, cx, 18, GOLD);
        g.fill(cx - 70, 31, cx + 70, 32, (alpha / 2 << 24) | 0xE0B050);

        // the Servant serving now
        ServantType active = md.servant();
        int y = 40;
        if (active != null) {
            card(g, left, y, active, Component.translatable(md.isSpirit() ? "grailwar.roster.active_spirit" : "grailwar.roster.active"), true, false, k);
        } else {
            g.drawCenteredString(font, Component.translatable("grailwar.roster.none").withStyle(ChatFormatting.GRAY), cx, y + 8, 0xFFFFFFFF);
        }

        // and everyone waiting in reserve
        List<ServantType> waiting = md.clientReserve;
        int rows = visibleRows();
        int max = Math.max(0, waiting.size() - rows);
        scroll = Mth.clamp(scroll, 0, max);
        int first = (int) scroll;
        hovered = -1;
        g.drawString(font, Component.translatable("grailwar.roster.reserve", waiting.size()), left, listTop() - 12, 0xFFB8A890);
        for (int i = first; i < Math.min(waiting.size(), first + rows); i++) {
            int ry = listTop() + (i - first) * ROW;
            boolean h = mx >= left && mx < left + WIDTH && my >= ry && my < ry + ROW - 3;
            if (h) hovered = i;
            Component tag = Component.literal(i < 9 ? "[" + (i + 1) + "]" : "");
            card(g, left, ry, waiting.get(i), tag, false, h, k);
        }
        if (waiting.isEmpty()) {
            List<FormattedCharSequence> lines = font.split(Component.translatable("grailwar.roster.empty_hint"), WIDTH);
            int hy = listTop() + 4;
            for (FormattedCharSequence l : lines) {
                g.drawCenteredString(font, l, cx, hy, 0xFF9A9088);
                hy += 10;
            }
        }
        if (max > 0) {
            int track = rows * ROW - 3, top = listTop();
            int thumb = Math.max(12, track * rows / waiting.size());
            int ty = top + (int) ((track - thumb) * (scroll / max));
            g.fill(left + WIDTH + 4, top, left + WIDTH + 6, top + track, 0x40FFFFFF);
            g.fill(left + WIDTH + 4, ty, left + WIDTH + 6, ty + thumb, 0xC0E0B050);
        }
        List<FormattedCharSequence> hint = font.split(Component.translatable("grailwar.roster.hint"), Math.min(width - 20, 360));
        int hy = height - 14 - hint.size() * 10;
        for (FormattedCharSequence l : hint) {
            g.drawCenteredString(font, l, cx, hy, 0xFF8A8078);
            hy += 10;
        }
    }

    /** One Servant: a band in its colour, class and true name, and a tag on the right. */
    private void card(GuiGraphics g, int x, int y, ServantType t, Component tag, boolean active, boolean hover, float k) {
        int a = (int) (k * (hover ? 0xE0 : 0xB0));
        int c = t.color & 0xFFFFFF;
        g.fill(x, y, x + WIDTH, y + ROW - 3, (a << 24) | (active ? 0x2A1A10 : hover ? 0x2A2030 : 0x15121C));
        g.fill(x, y, x + 3, y + ROW - 3, 0xFF000000 | c);
        if (active || hover) g.renderOutline(x, y, WIDTH, ROW - 3, active ? 0xC0E0B050 : 0x90FFFFFF);
        g.drawString(font, t.servantClass.displayName(), x + 8, y + 3, 0xFF000000 | brighten(c));
        g.drawString(font, t.trueName(), x + 8, y + 12, 0xFFE8E0D8);
        g.drawString(font, tag, x + WIDTH - 6 - font.width(tag), y + 7, active ? GOLD : 0xFF9A9088);
    }

    private static int brighten(int rgb) {
        int r = (rgb >> 16) & 255, gr = (rgb >> 8) & 255, b = rgb & 255;
        return (Math.min(255, r + 90) << 16) | (Math.min(255, gr + 90) << 8) | Math.min(255, b + 90);
    }

    private void choose(int index) {
        if (index < 0 || index >= data().clientReserve.size()) return;
        PacketDistributor.sendToServer(new GWNetwork.SwitchServant(index));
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
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        scroll -= (float) dy;
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key >= 49 && key <= 57) {
            choose(key - 49);
            return true;
        }
        if (Keys.ROSTER.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
}
