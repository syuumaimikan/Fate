package com.grailwar.client.screen;

import com.grailwar.client.Keys;
import com.grailwar.client.gui.HudOverlay;
import com.grailwar.core.ServantType;
import com.grailwar.master.MasterData;
import com.grailwar.registry.GWAttachments;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/** The Master's grimoire: parameters, Noble Phantasm and skills of the bound servant, and the state of the war. */
public class GrimoireScreen extends Screen {
    private static final String[] PARAMS = {"str", "end", "agi", "mana", "luck", "np"};
    private static final int W = 340, H = 214;
    private int age;

    public GrimoireScreen() {
        super(Component.translatable("item.grailwar.master_grimoire"));
    }

    @Override
    public void tick() {
        age++;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        // leave room under the book for the key-hint line, even on short GUI scales
        int x0 = (width - W) / 2, y0 = Math.max(8, (height - H - 18) / 2);
        // leather cover and pages
        g.fill(x0 - 6, y0 - 6, x0 + W + 6, y0 + H + 6, 0xFF2A1410);
        g.fill(x0 - 4, y0 - 4, x0 + W + 4, y0 + H + 4, 0xFF4A2418);
        g.fillGradient(x0, y0, x0 + W / 2 - 2, y0 + H, 0xFFEFE2C4, 0xFFDCCBA4);
        g.fillGradient(x0 + W / 2 + 2, y0, x0 + W, y0 + H, 0xFFEFE2C4, 0xFFDCCBA4);
        g.fill(x0 + W / 2 - 2, y0, x0 + W / 2 + 2, y0 + H, 0xFF8A6A48);

        MasterData md = Minecraft.getInstance().player.getData(GWAttachments.MASTER);
        ServantType type = md.servant();
        int lx = x0 + 10, rx = x0 + W / 2 + 10, pw = W / 2 - 20;
        if (type == null) {
            g.drawString(font, Component.translatable("grailwar.grimoire.unbound").withStyle(ChatFormatting.BOLD), lx, y0 + 10, 0xFF4A2418, false);
            int y = y0 + 26;
            for (int i = 0; i < 6; i++) {
                String key = "grailwar.grimoire.howto." + i;
                if (!I18n.exists(key)) break;
                for (FormattedCharSequence l : font.split(Component.translatable(key), pw)) {
                    g.drawString(font, l, lx, y, 0xFF3A2A1A, false);
                    y += 10;
                }
                y += 4;
            }
        } else {
            int col = type.color & 0xFFFFFF;
            g.fill(lx, y0 + 8, lx + 3, y0 + 40, 0xFF000000 | col);
            g.drawString(font, type.servantClass.displayName(), lx + 8, y0 + 9, darken(col), false);
            g.pose().pushPose();
            g.pose().translate(lx + 8, y0 + 20, 0);
            g.pose().scale(1.4f, 1.4f, 1);
            g.drawString(font, type.trueName(), 0, 0, 0xFF2A1A10, false);
            g.pose().popPose();
            g.drawString(font, type.epithet().copy().withStyle(ChatFormatting.ITALIC), lx + 8, y0 + 34, 0xFF6A5040, false);
            int y = y0 + 50;
            // label column sized to the longest (translated) parameter name so ranks never overlap it
            int labelW = 0;
            for (String p : PARAMS) labelW = Math.max(labelW, font.width(Component.translatable("grailwar.param." + p)));
            int rankX = lx + labelW + 5, barX = rankX + 16, barW = Math.max(30, lx + 142 - barX);
            for (int i = 0; i < 6; i++) {
                String rank = type.ranks[i];
                g.drawString(font, Component.translatable("grailwar.param." + PARAMS[i]), lx, y, 0xFF3A2A1A, false);
                g.drawString(font, rank, rankX, y, 0xFF8A1010, false);
                float v = rankValue(rank);
                int bw = (int) (barW * v / 6f);
                g.fill(barX, y + 2, barX + barW, y + 6, 0x40000000);
                g.fill(barX, y + 2, barX + bw, y + 6, 0xFF000000 | col);
                y += 12;
            }
            y += 6;
            g.drawString(font, Component.translatable("grailwar.grimoire.bond", md.bondLevel()), lx, y, 0xFF3A2A1A, false);
            float bond = Math.min(1, (md.bond() % 600) / 600f);
            g.fill(lx + 64, y + 2, lx + 142, y + 6, 0x40000000);
            g.fill(lx + 64, y + 2, lx + 64 + (int) (78 * (md.bondLevel() >= 10 ? 1 : bond)), y + 6, 0xFFD06AA0);
            y += 16;
            HudOverlay.drawCrest(g, lx, y, 32, md.seals(), 0, age + pt);
            g.drawString(font, Component.translatable("grailwar.grimoire.seals", md.seals()), lx + 38, y + 6, 0xFF8A1010, false);
            g.drawString(font, Component.translatable("grailwar.grimoire.mana", (int) md.mana(), (int) md.maxMana()), lx + 38, y + 18, 0xFF1A3A80, false);

            // right page: noble phantasm and skills, shrunk to fit when a language runs long
            int top = y0 + 9, avail = H - 18;
            int need = rightPage(g, type, 0, 0, pw, false);
            float k = need > avail ? Math.max(0.6f, avail / (float) need) : 1f;
            g.pose().pushPose();
            g.pose().translate(rx, top, 0);
            g.pose().scale(k, k, 1);
            rightPage(g, type, 0, 0, (int) (pw / k), true);
            g.pose().popPose();
        }
        // key hints across the bottom
        Component keys = Component.translatable("grailwar.grimoire.keys", Keys.NP.getTranslatedKeyMessage(), Keys.ATTACK.getTranslatedKeyMessage(),
                Keys.STANCE.getTranslatedKeyMessage(), Keys.SPIRIT.getTranslatedKeyMessage(), Keys.SEALS.getTranslatedKeyMessage());
        int ky = Math.min(y0 + H + 6, height - 20);
        g.drawCenteredString(font, keys, width / 2, ky, 0xFFD8C8A8);
        Component keys2 = Component.translatable("grailwar.grimoire.keys2", Keys.SKILLS[0].getTranslatedKeyMessage(), Keys.SKILLS[1].getTranslatedKeyMessage(),
                Keys.SKILLS[2].getTranslatedKeyMessage(), Keys.POSSESS.getTranslatedKeyMessage());
        g.drawCenteredString(font, keys2, width / 2, ky + 10, 0xFFC8B898);
    }

    /** Lays out (and, when {@code draw}, renders) the NP and skill page; returns the height used. */
    private int rightPage(GuiGraphics g, ServantType type, int rx, int y, int pw, boolean draw) {
        int y0 = y;
        String category = type.usesChargedTechnique() ? "grailwar.grimoire.charge_art" : "grailwar.grimoire.np";
        if (draw) g.drawString(font, Component.translatable(category).withStyle(ChatFormatting.BOLD), rx, y, 0xFF6A4A10, false);
        y += 12;
        y = para(g, type.npName(), rx, y, pw, 3, 0xFF8A5A00, draw) + 1;
        String sub = "grailwar.np." + type.id + ".sub";
        if (I18n.exists(sub)) {
            y = para(g, Component.translatable(sub).withStyle(ChatFormatting.ITALIC), rx, y, pw, 2, 0xFF7A6A50, draw) + 2;
        }
        y = para(g, Component.translatable("grailwar.np." + type.id + ".desc"), rx, y, pw, 8, 0xFF4A3A2A, draw);
        y += 6;
        if (draw) g.drawString(font, Component.translatable("grailwar.grimoire.skills").withStyle(ChatFormatting.BOLD), rx, y, 0xFF6A4A10, false);
        y += 12;
        int slots = type == ServantType.ALICE_KUONJI ? 5 : 3;
        for (int i = 1; i <= slots; i++) {
            String key = "grailwar.skill." + type.id + "." + i;
            if (!I18n.exists(key)) continue;
            y = para(g, Component.literal("◆ ").append(Component.translatable(key)), rx, y, pw, 3, 0xFF2A1A10, draw) + 1;
            y = para(g, Component.translatable(key + ".desc"), rx + 8, y, pw - 8, 4, 0xFF4A3A2A, draw);
            y += 3;
        }
        return y - y0;
    }

    private int para(GuiGraphics g, Component c, int x, int y, int w, int maxLines) {
        return para(g, c, x, y, w, maxLines, 0xFF4A3A2A, true);
    }

    private int para(GuiGraphics g, Component c, int x, int y, int w, int maxLines, int color, boolean draw) {
        List<FormattedCharSequence> lines = font.split(c, w);
        for (int i = 0; i < Math.min(maxLines, lines.size()); i++) {
            if (draw) g.drawString(font, lines.get(i), x, y, color, false);
            y += 9;
        }
        return y;
    }

    private static int darken(int rgb) {
        int r = (int) (((rgb >> 16) & 0xFF) * 0.55f), gg = (int) (((rgb >> 8) & 0xFF) * 0.55f), b = (int) ((rgb & 0xFF) * 0.55f);
        return 0xFF000000 | (r << 16) | (gg << 8) | b;
    }

    static float rankValue(String r) {
        if (r == null || r.isEmpty() || r.equals("-")) return 0;
        float base = switch (r.charAt(0)) {
            case 'E' -> r.startsWith("EX") ? 6 : 1;
            case 'D' -> 2;
            case 'C' -> 3;
            case 'B' -> 4;
            case 'A' -> 5;
            default -> 0;
        };
        long plus = r.chars().filter(ch -> ch == '+').count();
        return Math.min(6, base + plus * 0.4f);
    }
}
