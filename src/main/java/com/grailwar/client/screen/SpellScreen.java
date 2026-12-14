package com.grailwar.client.screen;

import com.grailwar.magus.Bloodline;
import com.grailwar.magus.MagusManager;
import com.grailwar.magus.Spell;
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
 * The magus's grimoire of their own body: on the left who they were born as (house, circuits, element, origin), on the
 * right a ring of every craft they know. Click a craft to set it on the cast key; right-click to work it at once.
 */
public class SpellScreen extends Screen {
    private int open;
    private int hovered = -1;

    public SpellScreen() {
        super(Component.translatable("grailwar.magus.screen.title"));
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
        g.fillGradient(0, 0, width, height, 0xC0060812, 0xE0060812);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        MasterData md = data();
        float t = open + pt;
        if (!md.born()) {
            g.drawCenteredString(font, Component.translatable("grailwar.magus.screen.unborn").withStyle(ChatFormatting.GRAY), width / 2, height / 2, 0xFFFFFFFF);
            return;
        }
        Bloodline line = md.bloodline();
        int accent = line.color | 0xFF000000;
        // ---------------------------------------------------------------- profile
        int px = profileLeft(), py = 24, pw = profileWidth();
        g.fill(px - 8, py - 8, px + pw + 8, height - 8, 0xF0100C16);
        g.renderOutline(px - 8, py - 8, pw + 16, height - py, (accent & 0xFFFFFF) | 0x90000000);
        g.drawString(font, Component.translatable("grailwar.magus.screen.house").withStyle(ChatFormatting.GRAY), px, py, 0xFFFFFFFF, false);
        g.pose().pushPose();
        g.pose().translate(px, py + 11, 0);
        g.pose().scale(1.5f, 1.5f, 1);
        g.drawString(font, line.displayName().copy().withStyle(ChatFormatting.BOLD), 0, 0, accent, true);
        g.pose().popPose();
        int y = py + 28;
        for (FormattedCharSequence l : font.split(line.description().copy().withStyle(ChatFormatting.ITALIC), pw)) {
            g.drawString(font, l, px, y, 0xFFC8C0B0, false);
            y += 10;
        }
        y += 6;
        y = row(g, px, y, pw, "grailwar.magus.screen.circuits", Component.literal(String.valueOf(md.circuits())), 0xFFE8E0FF);
        y = row(g, px, y, pw, "grailwar.magus.screen.quality", Component.literal(Bloodline.rank(md.quality())), 0xFFFFD870);
        y = row(g, px, y, pw, "grailwar.magus.screen.element", md.element().displayName(), md.element().color | 0xFF000000);
        y = row(g, px, y, pw, "grailwar.magus.screen.origin", md.origin().displayName(), 0xFFFFB0B0);
        y = row(g, px, y, pw, "grailwar.magus.screen.mana", Component.literal((int) md.mana() + " / " + (int) md.maxMana()), 0xFF8FD0FF);
        y = row(g, px, y, pw, "grailwar.magus.screen.regen",
                Component.literal(String.format("%.1f", md.circuitRegen() * 20)), 0xFF8FD0FF);
        // a strip of lit circuits: one tick per circuit, coloured by quality
        y += 6;
        int perRow = pw / 3;
        for (int i = 0; i < md.circuits(); i++) {
            int cx = px + (i % perRow) * 3, cy = y + (i / perRow) * 4;
            float pulse = 0.5f + 0.5f * Mth.sin(t * 0.2f - i * 0.15f);
            int c = com.grailwar.client.gui.HudOverlay.lerpColor(0xFF1F5030, 0xFF7CFF9A, pulse * (0.4f + md.quality() * 0.1f));
            g.fill(cx, cy, cx + 2, cy + 3, c);
        }
        if (MagusManager.marbleOpen(md) || md.origin() == com.grailwar.magus.Origin.SWORD) {
            int practiced = md.spellCasts(Spell.PROJECTION);
            int ny = y + ((md.circuits() - 1) / perRow + 1) * 4 + 8;
            Component note = MagusManager.marbleOpen(md) ? Component.translatable("grailwar.magus.screen.marble_open")
                    : Component.translatable("grailwar.magus.screen.marble_progress", practiced, MagusManager.MARBLE_PRACTICE);
            for (FormattedCharSequence l : font.split(note.copy().withStyle(ChatFormatting.GOLD), pw)) {
                g.drawString(font, l, px, ny, 0xFFFFFFFF, false);
                ny += 10;
            }
        }

        // ---------------------------------------------------------------- the list of crafts
        List<Spell> known = MagusManager.known(md);
        int n = known.size();
        Spell selected = MagusManager.selected(md);
        long elapsed = Math.max(0, net.minecraft.Util.getMillis() / 50 - md.clientSyncTick);
        int lx = listLeft(), lw = width - 10 - lx, ly = listTop();
        int detailH = 58;
        g.fill(lx - 6, 16, lx + lw + 4, height - 8, 0xF0100C16);
        g.renderOutline(lx - 6, 16, lw + 10, height - 24, (accent & 0xFFFFFF) | 0x90000000);
        g.drawString(font, Component.translatable("grailwar.magus.screen.crafts").withStyle(ChatFormatting.GRAY), lx, 22, 0xFFFFFFFF, false);
        int rh = rowHeight(n);
        hovered = -1;
        for (int i = 0; i < n; i++) {
            int ry = ly + i * rh;
            if (mx >= lx - 2 && mx < lx + lw && my >= ry && my < ry + rh) hovered = i;
        }
        for (int i = 0; i < n; i++) {
            Spell s = known.get(i);
            int ry = ly + i * rh;
            int c = s.color | 0xFF000000;
            boolean sel = s == selected, hov = i == hovered;
            int cd = (int) Math.max(0, md.spellCooldown(s) - elapsed);
            if (sel || hov) g.fill(lx - 2, ry, lx + lw, ry + rh - 1, sel ? 0x60FFD870 : 0x30FFFFFF);
            if (sel) g.fill(lx - 2, ry, lx - 1, ry + rh - 1, 0xFFFFD870);
            // the craft's sigil: a small diamond, grey while it cools
            int cx = lx + 6, cy = ry + rh / 2 - 1, d = Math.min(4, rh / 2 - 1);
            for (int k = -d; k <= d; k++) {
                int wdt = d - Math.abs(k);
                g.fill(cx - wdt, cy + k, cx + wdt + 1, cy + k + 1, cd > 0 ? 0xFF505050 : c);
            }
            int ty = ry + (rh - 8) / 2;
            String num = i < 9 ? String.valueOf(i + 1) : " ";
            g.drawString(font, num, lx + 13, ty, 0xFF808080, false);
            Component name = s.displayName().copy().withStyle(st -> st.withBold(s.kind == Spell.Kind.MARBLE));
            int nameColor = s.kind == Spell.Kind.COMMON ? 0xFFE8E4DC : c;
            if ((nameColor & 0xFFFFFF) < 0x303030) nameColor = 0xFFC04050;
            g.drawString(font, name, lx + 21, ty, cd > 0 ? 0xFF8A8A8A : nameColor, false);
            String right = cd > 0 ? ((cd + 19) / 20) + "s" : String.valueOf(s.mana);
            g.drawString(font, right, lx + lw - 4 - font.width(right), ty, cd > 0 ? 0xFFA0A0A0 : 0xFF8FD0FF, false);
        }
        // the detail box names whatever is under the mouse, or the selected craft
        Spell focus = hovered >= 0 ? known.get(hovered) : selected;
        int dy0 = height - 10 - detailH;
        g.fill(lx - 2, dy0 - 4, lx + lw, dy0 - 3, 0x40FFFFFF);
        if (focus != null) {
            int fc = focus.color | 0xFF000000;
            if ((fc & 0xFFFFFF) < 0x303030) fc = 0xFFC04050;
            Component head = focus.displayName().copy().withStyle(ChatFormatting.BOLD).append(Component.literal("  ")
                    .append(Component.translatable("grailwar.magus.kind." + focus.kind.name().toLowerCase(java.util.Locale.ROOT))
                            .withStyle(st -> st.withBold(false).withColor(ChatFormatting.DARK_GRAY))));
            g.drawString(font, head, lx, dy0, fc, false);
            int dy = dy0 + 11;
            for (FormattedCharSequence l : font.split(focus.description(), lw - 4)) {
                if (dy > height - 30) break;
                g.drawString(font, l, lx, dy, 0xFFD8D0C0, false);
                dy += 9;
            }
            String stats = Component.translatable("grailwar.magus.screen.stats", focus.mana, String.format("%.1f", focus.cooldown / 20f),
                    md.spellCasts(focus)).getString();
            g.drawString(font, stats, lx, height - 20, 0xFF8FD0FF, false);
        }
        int hy = height - 19;
        List<FormattedCharSequence> hint = font.split(Component.translatable("grailwar.magus.screen.hint").withStyle(ChatFormatting.DARK_GRAY),
                profileWidth());
        for (int i = hint.size() - 1; i >= 0; i--) {
            g.drawString(font, hint.get(i), profileLeft(), hy, 0xFFFFFFFF, false);
            hy -= 9;
        }
    }

    private int listLeft() {
        return profileLeft() + profileWidth() + 18;
    }

    private int listTop() {
        return 34;
    }

    private int profileLeft() {
        return 14;
    }

    private int profileWidth() {
        return Mth.clamp(width * 2 / 5, 150, 200);
    }

    private int rowHeight(int n) {
        int room = height - 10 - 58 - 8 - listTop();
        return Mth.clamp(room / Math.max(1, n), 10, 15);
    }

    private int row(GuiGraphics g, int x, int y, int w, String key, Component value, int color) {
        g.drawString(font, Component.translatable(key).withStyle(ChatFormatting.GRAY), x, y, 0xFFFFFFFF, false);
        g.drawString(font, value, x + w - font.width(value), y, color, false);
        g.fill(x, y + 10, x + w, y + 11, 0x30FFFFFF);
        return y + 14;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (hovered >= 0) {
            List<Spell> known = MagusManager.known(data());
            if (hovered < known.size()) {
                Spell s = known.get(hovered);
                PacketDistributor.sendToServer(new GWNetwork.SelectSpell(s.ordinal()));
                data().setSelectedSpell(s.ordinal());
                if (button == 1) {
                    onClose();
                    PacketDistributor.sendToServer(new GWNetwork.CastSpell(s.ordinal(), hasShiftDown()));
                }
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key >= org.lwjgl.glfw.GLFW.GLFW_KEY_1 && key <= org.lwjgl.glfw.GLFW.GLFW_KEY_9) {
            List<Spell> known = MagusManager.known(data());
            int i = key - org.lwjgl.glfw.GLFW.GLFW_KEY_1;
            if (i < known.size()) {
                PacketDistributor.sendToServer(new GWNetwork.SelectSpell(known.get(i).ordinal()));
                data().setSelectedSpell(known.get(i).ordinal());
                onClose();
                return true;
            }
        }
        if (com.grailwar.client.Keys.SPELLS.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
}
