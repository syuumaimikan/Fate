package com.grailwar.client.gui;

import com.grailwar.GrailWar;
import com.grailwar.client.Keys;
import com.grailwar.core.ServantType;
import com.grailwar.master.MasterData;
import com.grailwar.registry.GWAttachments;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** The Master's HUD: Command Seal crest, servant vitals, NP gauge and magic circuits. */
public final class HudOverlay {
    private static final ResourceLocation SEAL_BASE = GrailWar.id("textures/gui/seal_base.png");
    private static final ResourceLocation[] SEAL = {GrailWar.id("textures/gui/seal_0.png"), GrailWar.id("textures/gui/seal_1.png"), GrailWar.id("textures/gui/seal_2.png")};
    private static float npShown, hpShown, manaShown;

    public static void render(GuiGraphics g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        if (mc.screen instanceof com.grailwar.client.screen.SealScreen || mc.screen instanceof com.grailwar.client.screen.GrimoireScreen
                || mc.screen instanceof com.grailwar.client.screen.GrailScreen) return;
        MasterData md = mc.player.getData(GWAttachments.MASTER);
        if (!md.isMaster() && !md.hasServant()) return;
        float pt = dt.getGameTimeDeltaPartialTick(false);
        float time = mc.player.tickCount + pt;
        Font font = mc.font;
        int x0 = 6, y0 = 6 + ScreenFx.topInset(g.guiHeight(), pt);

        ServantType type = md.servant();
        int accent = type != null ? type.color : 0xFFB0B0B0;
        int bottom = y0 + (type == null ? 33 : 51);
        g.fill(x0 - 3, y0 - 3, x0 + 201, bottom, 0x78000000);
        g.fill(x0 - 3, y0 - 3, x0 - 2, bottom, 0xFF000000 | accent);

        drawCrest(g, x0, y0, type == null ? 29 : 46, md.seals(), md.sealFlash > 0 ? md.sealFlash - pt : 0, time);

        int tx = x0 + 52;
        int ty = y0;
        if (type == null) {
            g.drawString(font, Component.translatable("grailwar.hud.no_servant").withStyle(ChatFormatting.GRAY), tx, ty, 0xFFFFFFFF, true);
            ty += 13;
        } else {
            Component head = type.servantClass.displayName().copy().withStyle(s -> s.withColor(type.color & 0xFFFFFF).withBold(true))
                    .append(Component.literal("  ").append(type.trueName().copy().withStyle(ChatFormatting.WHITE)));
            SkillHud.drawFit(g, font, head, tx, ty, 146, 0xFFFFFFFF);
            ty += 11;
            float max = Math.max(1, md.clientServantMaxHp);
            float hp = md.respawnCooldown() > 0 ? 0 : md.clientServantHp / max;
            hpShown = Mth.lerp(0.15f, hpShown, hp);
            bar(g, tx, ty, 118, 5, hpShown, 0xFF7A0E14, 0xFFE8343C, 0xFF2A0A0A);
            g.drawString(font, String.valueOf((int) Math.ceil(md.clientServantHp)), tx + 122, ty - 2, 0xFFE8B0B0, true);
            ty += 8;
            float np = Mth.clamp(md.clientServantNp / 100f, 0, 1);
            npShown = Mth.lerp(0.2f, npShown, np);
            boolean ready = np >= 1;
            float pulse = ready ? 0.5f + 0.5f * Mth.sin(time * 0.3f) : 0;
            int npLo = ready ? lerpColor(0xFFB07A10, 0xFFFFF0B0, pulse) : 0xFF8A6410;
            bar(g, tx, ty, 118, 5, npShown, npLo, 0xFFFFD34D, 0xFF2A2008);
            String npTxt = ready ? Component.translatable("grailwar.hud.np_ready", Keys.NP.getTranslatedKeyMessage()).getString() : (int) (np * 100) + "%";
            g.drawString(font, npTxt, tx + 122, ty - 2, ready ? lerpColor(0xFFFFD34D, 0xFFFFFFFF, pulse) : 0xFFFFE6A0, true);
            ty += 8;
        }
        float mana = md.mana() / Math.max(1, md.maxMana());
        manaShown = Mth.lerp(0.2f, manaShown, mana);
        bar(g, tx, ty, 118, 3, manaShown, 0xFF1A4FA0, 0xFF6FC3FF, 0xFF0A1428);
        g.drawString(font, (int) md.mana() + "", tx + 122, ty - 3, 0xFFA8D8FF, true);
        ty += 7;
        Component state;
        if (type != null && md.respawnCooldown() > 0) {
            state = Component.translatable("grailwar.hud.reforming", md.respawnCooldown() / 20).withStyle(ChatFormatting.DARK_RED);
        } else if (type != null && md.isSpirit()) {
            state = Component.translatable("grailwar.hud.spirit").withStyle(ChatFormatting.AQUA);
        } else {
            state = md.stance().displayName().copy().withStyle(ChatFormatting.GRAY);
        }
        if (md.incarnated()) state = state.copy().append(Component.literal(" ✦").withStyle(ChatFormatting.GOLD));
        g.drawString(font, state, tx, ty, 0xFFFFFFFF, true);
    }

    private static void bar(GuiGraphics g, int x, int y, int w, int h, float v, int lo, int hi, int bg) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xC0000000);
        g.fill(x, y, x + w, y + h, bg);
        int fw = (int) (w * Mth.clamp(v, 0, 1));
        if (fw > 0) {
            g.fillGradient(x, y, x + fw, y + h, hi, lo);
            g.fill(x, y, x + fw, y + 1, (hi & 0x00FFFFFF) | 0x90000000);
            g.fill(x + fw - 1, y, x + fw, y + h, 0xD0FFFFFF);
        }
    }

    public static int lerpColor(int a, int b, float t) {
        t = Mth.clamp(t, 0, 1);
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF, aa = (a >>> 24);
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF, ba = (b >>> 24);
        return ((int) Mth.lerp(t, aa, ba) << 24) | ((int) Mth.lerp(t, ar, br) << 16) | ((int) Mth.lerp(t, ag, bg) << 8) | (int) Mth.lerp(t, ab, bb);
    }

    /** The three-stroke Command Seal crest; lit strokes glow and pulse, spent ones are faint scars. */
    public static void drawCrest(GuiGraphics g, int x, int y, int size, int seals, float flash, float time) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.setColor(0.35f, 0.08f, 0.1f, 0.55f);
        g.blit(SEAL_BASE, x, y, size, size, 0, 0, 64, 64, 64, 64);
        for (int i = 0; i < 3; i++) {
            boolean lit = i < seals;
            if (lit) {
                float p = 0.82f + 0.18f * Mth.sin(time * 0.12f + i * 1.7f);
                float f = Mth.clamp(flash / 30f, 0, 1);
                g.setColor(Math.min(1, p + f * 0.3f), 0.12f + f * 0.6f, 0.18f + f * 0.5f, 1f);
            } else {
                g.setColor(0.28f, 0.22f, 0.22f, 0.45f);
            }
            g.blit(SEAL[i], x, y, size, size, 0, 0, 64, 64, 64, 64);
        }
        if (seals > 0) {
            RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA, com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
            for (int i = 0; i < seals; i++) {
                g.setColor(1f, 0.2f, 0.25f, 0.25f + 0.15f * Mth.sin(time * 0.12f + i * 1.7f));
                g.blit(SEAL[i], x - 1, y - 1, size + 2, size + 2, 0, 0, 64, 64, 64, 64);
            }
            RenderSystem.defaultBlendFunc();
        }
        g.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
    }

    private HudOverlay() {}
}
