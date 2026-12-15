package com.grailwar.client.gui;

import com.grailwar.client.Keys;
import com.grailwar.magus.MagusManager;
import com.grailwar.magus.Spell;
import com.grailwar.master.MasterData;
import com.grailwar.registry.GWAttachments;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * The magus's own panel, bottom right: the craft the cast key will work, how long until it is ready, and — for a magus
 * without a Servant, whose mana the Master HUD does not show — the mana left in the circuits.
 */
public final class MagusHud {
    private static float manaShown;

    public static void render(GuiGraphics g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen != null && !(mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen)) return;
        if (mc.player.isSpectator() || SkillWheel.isOpen() || com.grailwar.client.PossessionClient.possessed() != null) return;
        MasterData md = mc.player.getData(GWAttachments.MASTER);
        if (!md.born()) return;
        Spell s = MagusManager.selected(md);
        if (s == null) return;
        Font font = mc.font;
        float pt = dt.getGameTimeDeltaPartialTick(false);
        long elapsed = Math.max(0, net.minecraft.Util.getMillis() / 50 - md.clientSyncTick);
        int cd = (int) Math.max(0, md.spellCooldown(s) - elapsed);
        boolean master = md.isMaster() || md.hasServant();

        int w = 132, h = master ? 24 : 33;
        int x = g.guiWidth() - w - 4, y = g.guiHeight() - h - 4;
        // on a narrow screen the hotbar reaches this corner: sit above the health and food rows instead
        if (x < g.guiWidth() / 2 + 96) y -= 40;
        int accent = s.color | 0xFF000000;
        g.fill(x - 2, y - 2, x + w, y + h, 0x88000000);
        g.fill(x - 2, y - 2, x - 1, y + h, accent);

        // the craft's own sign, and a little ring turning about it in its colour
        float t = mc.player.tickCount + pt;
        int cx = x + 8, cy = y + 8;
        for (int i = 0; i < 6; i++) {
            double a = t * 0.05 + i * Math.PI / 3;
            int px = cx + (int) Math.round(Math.cos(a) * 8), py = cy + (int) Math.round(Math.sin(a) * 8);
            g.fill(px, py, px + 1, py + 1, accent);
        }
        SkillHud.icon(g, com.grailwar.GrailWar.id("textures/gui/spell/" + s.id + ".png"), cx - 6, cy - 6, 13, cd <= 0);

        Component name = s.displayName().copy().withStyle(st -> st.withColor(s.color & 0xFFFFFF).withBold(s.kind != Spell.Kind.COMMON));
        g.drawString(font, name, x + 18, y + 1, 0xFFFFFFFF, true);
        String key = "[" + Keys.CAST.getTranslatedKeyMessage().getString() + "]";
        g.drawString(font, key, x + w - 4 - font.width(key), y + 1, 0xFFB0B0B0, true);
        Component turn = Component.translatable("grailwar.wheel.change", Keys.WHEEL.getTranslatedKeyMessage());
        SkillHud.drawScaled(g, font, turn, x + w - 4 - (int) (font.width(turn) * 0.62f), y - 9, 0.62f, 0xFFB0A8B8);

        int by = y + 12;
        float ready = s.cooldown <= 0 ? 1 : 1 - Mth.clamp(cd / (float) s.cooldown, 0, 1);
        int barW = w - 22;
        g.fill(x + 18, by, x + 18 + barW, by + 3, 0xFF1A1A1A);
        g.fill(x + 18, by, x + 18 + (int) (barW * ready), by + 3, cd > 0 ? 0xFF707070 : accent);
        String info = cd > 0 ? String.format("%.1fs", cd / 20f) : Component.translatable("grailwar.magus.hud.mana_cost", s.mana).getString();
        g.drawString(font, info, x + 18, by + 5, cd > 0 ? 0xFFA0A0A0 : 0xFFA8D8FF, false);

        if (!master) {
            int my = y + h - 5;
            float mana = md.mana() / Math.max(1, md.maxMana());
            manaShown = Mth.lerp(0.2f, manaShown, mana);
            g.fill(x + 2, my, x + w - 4, my + 3, 0xFF0A1428);
            g.fill(x + 2, my, x + 2 + (int) ((w - 6) * manaShown), my + 3, 0xFF6FC3FF);
            String m = (int) md.mana() + "/" + (int) md.maxMana();
            g.drawString(font, m, x + w - 4 - font.width(m), by + 5, 0xFFA8D8FF, false);
        }
    }

    private MagusHud() {}
}
