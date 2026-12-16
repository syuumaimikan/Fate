package com.grailwar.client.gui;

import com.grailwar.GWConfig;
import com.grailwar.client.Keys;
import com.grailwar.client.PossessionClient;
import com.grailwar.core.ServantType;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.master.MasterData;
import com.grailwar.registry.GWAttachments;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Skill readouts. As a Master: a compact list of the servant's skills and their cooldowns under the Master panel.
 * While possessing: an action bar in place of the hotbar (attack chain, three skills, Noble Phantasm), the
 * servant's vitals, a reticle and the locked-on foe.
 */
public final class SkillHud {
    private static final int BG = 0xB80E0D14, EDGE = 0xFF000000;
    private static float hpShown = 1, lockHpShown = 1;
    private static final float[] readyFlash = new float[8];
    private static final boolean[] wasCooling = new boolean[8];

    private SkillHud() {}

    public static void render(GuiGraphics g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen != null && !(mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen)) return;
        MasterData md = mc.player.getData(GWAttachments.MASTER);
        ServantType type = md.servant();
        if (type == null || SkillWheel.isOpen()) return;
        float pt = dt.getGameTimeDeltaPartialTick(false);
        float time = mc.player.tickCount + pt;
        long elapsed = Math.max(0, Util.getMillis() / 50 - md.clientSyncTick);
        ServantEntity s = PossessionClient.possessed();
        if (s != null) possessed(g, mc, md, type, s, elapsed, time);
        else if (md.clientServantEntity >= 0 && md.clientSkillCd.length > 0 && !md.isSpirit()) masterList(g, mc, md, type, elapsed, time, pt);
    }

    private static int left(MasterData md, int i, long elapsed) {
        return i < md.clientSkillCd.length ? (int) Math.max(0, md.clientSkillCd[i] - elapsed) : 0;
    }

    private static Component skillName(ServantType type, MasterData md, int i) {
        return Component.translatable("grailwar.skill." + type.id + "." + md.clientSkillLang[i]);
    }

    // =================================================================== Master: order list under the panel
    private static void masterList(GuiGraphics g, Minecraft mc, MasterData md, ServantType type, long elapsed, float time, float pt) {
        Font font = mc.font;
        // Apply UI scaling with minimum font size enforcement
        double uiScale = GWConfig.UI_SCALE_GLOBAL.get() * GWConfig.UI_SCALE_HUD.get();
        double dynamicScale = GWConfig.UI_DYNAMIC_SCALING.get() ? mc.getWindow().getGuiScale() : 1.0;
        double effectiveScale = uiScale * dynamicScale;
        float minFontSize = GWConfig.UI_MIN_FONT_SIZE.get();

        int x = 3, y = 60 + ScreenFx.topInset(g.guiHeight(), pt), w = (int) (204 * effectiveScale);
        int n = Math.min(md.clientSkillCd.length, 8); // Support up to 8 skills
        int tall = 3 + n * 11 + 9;
        g.fill(x, y, x + w, y + tall, 0x60000000);
        g.fill(x, y, x + 1, y + tall, 0xFF000000 | type.color);
        Component more = Component.translatable("grailwar.wheel.all", Keys.ARTS.getTranslatedKeyMessage(), md.clientSkillCd.length + 1);
        drawScaled(g, font, more, x + 5, y + tall - 8, (float) Math.max(minFontSize / 12.0, 0.7f * effectiveScale), 0xFFB8B0C0);
        for (int i = 0; i < n; i++) {
            int ry = y + 2 + i * 11;
            int cd = left(md, i, elapsed);
            float frac = cd / (float) Math.max(1, md.clientSkillMax[i]);
            boolean ready = cd <= 0;
            Component key = i < 3 ? Keys.SKILLS[i].getTranslatedKeyMessage()
                    : mc.options.keyShift.getTranslatedKeyMessage().copy().append("+").append(Keys.SKILLS[i - 3].getTranslatedKeyMessage());
            int kw = font.width(key);
            g.fill(x + 4, ry, x + 8 + kw, ry + 9, ready ? 0xD0000000 | (type.color & 0xFFFFFF) : 0xC0303038);
            drawStringWithShadow(g, font, key, x + 6, ry + 1, ready ? 0xFF101010 : 0xFF9A9AA0, true);
            icon(g, art(type, md, i), x + 10 + kw, ry - 1, 11, ready);
            int nx = x + 23 + kw;
            int barX = x + w - 44;
            Component name = skillName(type, md, i);
            drawFit(g, font, name, nx, ry + 1, barX - nx - 4, ready ? 0xFFFFFFFF : 0xFF8A8A90);
            g.fill(barX, ry + 3, barX + 40, ry + 6, 0xC0000000);
            if (ready) {
                float pulse = 0.6f + 0.4f * Mth.sin(time * 0.25f + i);
                g.fill(barX, ry + 3, barX + 40, ry + 6, HudOverlay.lerpColor(0xFF000000 | type.color, 0xFFFFFFFF, pulse * 0.4f));
            } else {
                g.fill(barX, ry + 3, barX + (int) (40 * (1 - frac)), ry + 6, 0xFF5A5A66);
                String sec = String.format("%.0f", Math.ceil(cd / 20f));
                drawStringWithShadow(g, font, sec, barX - font.width(sec) - 3, ry + 1, 0xFFB0B0B8, true);
            }
        }
    }

    /** Draws a string with a shadow for better readability at small scales. */
    private static void drawStringWithShadow(GuiGraphics g, Font font, String text, int x, int y, int color, boolean shadow) {
        if (shadow) {
            g.drawString(font, text, x + 1, y + 1, color & 0x00FFFFFF | 0x80000000, true);
        }
        g.drawString(font, text, x, y, color, true);
    }

    /** Draws a component with a shadow for better readability at small scales. */
    private static void drawStringWithShadow(GuiGraphics g, Font font, Component text, int x, int y, int color, boolean shadow) {
        if (shadow) {
            g.drawString(font, text, x + 1, y + 1, color & 0x00FFFFFF | 0x80000000, true);
        }
        g.drawString(font, text, x, y, color, true);
    }

    // =================================================================== possession: action bar
    private static void possessed(GuiGraphics g, Minecraft mc, MasterData md, ServantType type, ServantEntity s, long elapsed, float time) {
        Font font = mc.font;
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        int accent = 0xFF000000 | type.color;

        // the Noble Phantasm owns the screen while the letterbox is down
        if (ScreenFx.letterbox(0) > 0.02f) return;
        reticle(g, w / 2, h / 2, accent, time);
        lockFrame(g, mc, font, w / 2, h / 2 + 14);

        int n = Math.min(3, md.clientSkillCd.length), extra = Math.max(0, Math.min(9, md.clientSkillCd.length) - 3);
        boolean alternatePloys = type == ServantType.ALICE_KUONJI && md.clientSkillCd.length >= 5 && mc.options.keyShift.isDown();
        int cardH = 30, gap = 3, basicW = 64, npW = 74, smallW = 22;
        int cardW = Mth.clamp((w - 16 - basicW - gap - npW - extra * (smallW + gap)) / Math.max(1, n) - gap, 44, 78);
        int total = basicW + gap + n * (cardW + gap) + extra * (smallW + gap) + npW;
        int x0 = (w - total) / 2, y0 = h - cardH - 6;

        // vitals above the bar
        float max = Math.max(1, s.getMaxHealth());
        hpShown = Mth.lerp(0.2f, hpShown, s.getHealth() / max);
        int hpW = total;
        g.fill(x0 - 1, y0 - 12, x0 + hpW + 1, y0 - 6, EDGE);
        g.fill(x0, y0 - 11, x0 + hpW, y0 - 7, 0xFF2A0A0A);
        g.fillGradient(x0, y0 - 11, x0 + (int) (hpW * hpShown), y0 - 7, 0xFFFF5A60, 0xFF8A1018);
        g.fill(x0, y0 - 11, x0 + (int) (hpW * hpShown), y0 - 10, 0x70FFFFFF);
        Component title = type.servantClass.displayName().copy().withStyle(st -> st.withColor(type.color & 0xFFFFFF).withBold(true))
                .append(Component.literal("  ")).append(type.trueName().copy().withStyle(st -> st.withColor(0xFFFFFF)));
        g.drawString(font, title, x0, y0 - 23, 0xFFFFFFFF, true);
        String hpTxt = (int) Math.ceil(s.getHealth()) + " / " + (int) max;
        g.drawString(font, hpTxt, x0 + hpW - font.width(hpTxt), y0 - 23, 0xFFF0B0B0, true);

        // Apply UI scaling for possession bar
        double uiScale = GWConfig.UI_SCALE_GLOBAL.get() * GWConfig.UI_SCALE_SKILL_BAR.get();
        double dynamicScale = GWConfig.UI_DYNAMIC_SCALING.get() ? mc.getWindow().getGuiScale() : 1.0;
        double effectiveScale = uiScale * dynamicScale;
        float minFontSize = GWConfig.UI_MIN_FONT_SIZE.get();

        // basic attack + dash
        int x = x0;
        card(g, x, y0, (int)(basicW * effectiveScale), cardH, accent, false);
        keyBadge(g, font, Component.translatable("grailwar.hud.left_click"), x + 3, y0 + 3, accent, true);
        drawFit(g, font, Component.translatable("grailwar.hud.attack"), x + 4, y0 + 14, (int)(basicW - 8), 0xFFFFFFFF);
        int len = Math.max(1, md.clientComboLen);
        for (int i = 0; i < len; i++) {
            int px = x + (int)(basicW * effectiveScale) - 6 - (len - i) * 6;
            boolean lit = i < md.clientCombo;
            g.fill(px, y0 + 5, px + 4, y0 + 9, lit ? accent : 0xFF3A3A44);
        }
        int dashCd = (int) Math.max(0, md.clientDashCd - elapsed);
        g.fill(x + 4, y0 + cardH - 5, x + (int)(basicW * effectiveScale) - 4, y0 + cardH - 3, 0xFF202028);
        g.fill(x + 4, y0 + cardH - 5, x + 4 + (int) (((basicW - 8) * effectiveScale) * (1 - dashCd / 16f)), y0 + cardH - 3, dashCd > 0 ? 0xFF5A5A66 : 0xFFB8E0FF);
        Component dash = Component.translatable("grailwar.hud.dash", mc.options.keyUse.getTranslatedKeyMessage());
        drawScaled(g, font, dash, x + 4, y0 + cardH + 1, (float) Math.max(minFontSize / 12.0, 0.6f * effectiveScale), 0xFFB0C8D8);
        x += (int)(basicW * effectiveScale) + gap;

        // skills - support up to 8 skills
        int maxVisible = GWConfig.UI_SKILL_BAR_SLOTS.get(); // 3-8
        int skillCount = md.clientSkillCd.length;
        int mainSkills = Math.min(maxVisible, skillCount);

        // Show skills 0 to mainSkills-1 as full cards
        for (int i = 0; i < mainSkills; i++) {
            int slot = alternatePloys && i < 2 ? i + 3 : i;
            int cd = left(md, slot, elapsed);
            float frac = cd / (float) Math.max(1, md.clientSkillMax[slot]);
            boolean ready = cd <= 0;
            if (wasCooling[slot] && ready) readyFlash[slot] = 1;
            wasCooling[slot] = !ready;
            readyFlash[slot] = Math.max(0, readyFlash[slot] - 0.04f);
            card(g, x, y0, (int)(cardW * effectiveScale), cardH, accent, ready);
            keyBadge(g, font, mc.options.keyHotbarSlots[i].getTranslatedKeyMessage(), x + 3, y0 + 3, accent, ready);
            icon(g, art(type, md, slot), x + 14, y0 + 1, 14, ready);

            // Show skill type color indicator
            int skillTypeColor = 0xFFFFFFFF;
            if (md.clientSkillType != null && slot < md.clientSkillType.length) {
                skillTypeColor = ServantEntity.SkillType.values()[md.clientSkillType[slot]].color;
            }
            drawFit(g, font, skillName(type, md, slot), x + 4, y0 + 15, (int)(cardW - 8), ready ? skillTypeColor : 0xFF7A7A82);

            // Combo indicator
            if (md.clientComboChain > 1 && md.clientComboWindow > 0) {
                int comboX = x + cardW - 12;
                g.fill(comboX, y0 + 1, comboX + 10, y0 + 9, 0xFFFFD700);
                drawScaledCentered(g, font, Component.literal("×" + md.clientComboChain), comboX + 5, y0 + 2, 0.7f, 0xFF000000);
            }

            if (!ready) {
                int sh = (int) ((cardH - 2) * frac);
                g.fill(x + 1, y0 + cardH - 1 - sh, x + cardW - 1, y0 + cardH - 1, 0x90000000);
                String sec = cd >= 200 ? String.valueOf((int) Math.ceil(cd / 20f)) : String.format("%.1f", cd / 20f);
                g.drawString(font, sec, x + cardW - 4 - font.width(sec), y0 + 4, 0xFFD8D8E0, true);
            }
            g.fill(x + 1, y0 + cardH - 3, x + 1 + (int) ((cardW - 2) * (1 - frac)), y0 + cardH - 1, ready ? accent : 0xFF4A4A56);
            if (readyFlash[slot] > 0) {
                int a = (int) (readyFlash[slot] * 200);
                g.fill(x, y0, x + cardW, y0 + cardH, (a << 24) | 0xFFFFFF);
            }
            x += cardW + gap;
        }

        // the rest of its techniques (beyond maxVisible), each a sign and a number
        for (int i = mainSkills; i < skillCount && i < 8; i++) {
            int cd = left(md, i, elapsed);
            float frac = cd / (float) Math.max(1, md.clientSkillMax[i]);
            boolean ready = cd <= 0;
            card(g, x, y0, (int)(smallW * effectiveScale), cardH, accent, ready);
            icon(g, art(type, md, i), x + 2, y0 + 10, 18, ready);
            drawScaled(g, font, mc.options.keyHotbarSlots[i].getTranslatedKeyMessage(), x + 3, y0 + 3, (float) Math.max(minFontSize / 12.0, 0.75f * effectiveScale), ready ? accent : 0xFF8A8A92);
            if (!ready) {
                int sh = (int) ((cardH - 2) * frac);
                g.fill(x + 1, y0 + cardH - 1 - sh, x + (int)(smallW * effectiveScale) - 1, y0 + cardH - 1, 0x90000000);
                drawScaledCentered(g, font, Component.literal(String.valueOf((int) Math.ceil(cd / 20f))), x + (int)(smallW * effectiveScale) / 2, y0 + 15, (float) Math.max(minFontSize / 12.0, 0.9f * effectiveScale), 0xFFE0E0E8);
            }
            g.fill(x + 1, y0 + cardH - 3, x + 1 + (int) (((smallW - 2) * effectiveScale) * (1 - frac)), y0 + cardH - 1, ready ? accent : 0xFF4A4A56);
            x += (int)(smallW * effectiveScale) + gap;
        }

        // Noble Phantasm
        float np = Mth.clamp(s.getNp() / 100f, 0, 1);
        boolean npReady = np >= 1;
        float pulse = npReady ? 0.5f + 0.5f * Mth.sin(time * 0.3f) : 0;
        int gold = npReady ? HudOverlay.lerpColor(0xFFE0A020, 0xFFFFF4C0, pulse) : 0xFF8A6410;
        card(g, x, y0, (int)(npW * effectiveScale), cardH, gold, npReady);
        keyBadge(g, font, Keys.NP.getTranslatedKeyMessage(), x + 3, y0 + 3, gold, npReady);
        String pct = (int) (np * 100) + "%";
        drawStringWithShadow(g, font, pct, x + (int)(npW * effectiveScale) - 4 - font.width(pct), y0 + 4, npReady ? gold : 0xFFE0C080, true);
        String npName = alternatePloys ? "grailwar.np.alice_kuonji.wandersnatch"
                : type.usesChargedTechnique() ? "grailwar.grimoire.charge_art" : "grailwar.hud.np";
        drawFit(g, font, Component.translatable(npName), x + 4, y0 + 15, (int)(npW - 8), npReady ? 0xFFFFF0C0 : 0xFFB09060);
        g.fill(x + 1, y0 + cardH - 3, x + (int)(npW * effectiveScale) - 1, y0 + cardH - 1, 0xFF2A2008);
        g.fill(x + 1, y0 + cardH - 3, x + 1 + (int) (((npW - 2) * effectiveScale) * np), y0 + cardH - 1, gold);

        Component release = Component.translatable("grailwar.hud.release", mc.options.keyShift.getTranslatedKeyMessage(), Keys.POSSESS.getTranslatedKeyMessage());
        drawScaled(g, font, release, x0 + total - (int) (font.width(release) * 0.6f), y0 + cardH + 1, (float) Math.max(minFontSize / 12.0, 0.6f * effectiveScale), 0xFFB0B0B8);
        Component footwork = Component.translatable("grailwar.hud.attack_footwork");
        drawScaled(g, font, footwork, x0 + (total - (int) (font.width(footwork) * 0.6f)) / 2, y0 + cardH + 1,
                (float) Math.max(minFontSize / 12.0, 0.6f * effectiveScale), 0xFFBEDBF1);
    }

    private static net.minecraft.resources.ResourceLocation art(ServantType type, MasterData md, int i) {
        return com.grailwar.GrailWar.id("textures/gui/skill/" + type.id + "_" + md.clientSkillLang[i] + ".png");
    }

    /** One of the wheel's signs, at whatever size the panel has room for. */
    static void icon(GuiGraphics g, net.minecraft.resources.ResourceLocation tex, int x, int y, int size, boolean lit) {
        SkillWheel.smooth(tex);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        float v = lit ? 1 : 0.45f;
        g.setColor(v, v, v, 1);
        g.blit(tex, x, y, size, size, 0, 0, 64, 64, 64, 64);
        g.setColor(1, 1, 1, 1);
    }

    private static void card(GuiGraphics g, int x, int y, int w, int h, int accent, boolean lit) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, EDGE);
        g.fill(x, y, x + w, y + h, BG);
        g.fill(x, y, x + w, y + 1, lit ? accent : (accent & 0x00FFFFFF) | 0x60000000);
    }

    private static void keyBadge(GuiGraphics g, Font font, Component key, int x, int y, int accent, boolean lit) {
        int kw = Math.min(font.width(key), 40);
        g.fill(x, y, x + kw + 4, y + 9, lit ? accent : 0xFF34343E);
        drawFit(g, font, key, x + 2, y + 1, 40, lit ? 0xFF0A0A0A : 0xFF9A9AA2);
    }

    /** Four ticks and a dot; they close in when a foe is locked. */
    private static void reticle(GuiGraphics g, int cx, int cy, int accent, float time) {
        boolean lock = PossessionClient.lockTarget() >= 0;
        int r = lock ? 4 : 6;
        int c = lock ? 0xFFFF5050 : (accent & 0x00FFFFFF) | 0xE0000000;
        g.fill(cx - r - 3, cy, cx - r, cy + 1, c);
        g.fill(cx + r + 1, cy, cx + r + 4, cy + 1, c);
        g.fill(cx, cy - r - 3, cx + 1, cy - r, c);
        g.fill(cx, cy + r + 1, cx + 1, cy + r + 4, c);
        g.fill(cx, cy, cx + 1, cy + 1, 0xFFFFFFFF);
    }

    private static void lockFrame(GuiGraphics g, Minecraft mc, Font font, int cx, int y) {
        int id = PossessionClient.lockTarget();
        Entity e = id >= 0 && mc.level != null ? mc.level.getEntity(id) : null;
        if (!(e instanceof LivingEntity le)) {
            lockHpShown = 1;
            return;
        }
        int bw = 64, x = cx - bw / 2;
        drawScaledCentered(g, font, le.getDisplayName(), cx, y + 5, 0.7f, 0xFFFFD0D0);
        float f = Mth.clamp(le.getHealth() / Math.max(1, le.getMaxHealth()), 0, 1);
        lockHpShown = Mth.lerp(0.25f, lockHpShown, f);
        g.fill(x - 1, y - 1, x + bw + 1, y + 4, EDGE);
        g.fill(x, y, x + bw, y + 3, 0xFF2A0A0A);
        g.fill(x, y, x + (int) (bw * lockHpShown), y + 3, 0xFFE8343C);
    }

    static void drawFit(GuiGraphics g, Font font, Component c, int x, int y, int maxW, int color) {
        int tw = font.width(c);
        if (tw <= maxW) {
            drawStringWithShadow(g, font, c, x, y, color, true);
        } else {
            float k = Math.max(0.55f, maxW / (float) tw);
            if (tw * k <= maxW + 0.5f) {
                drawScaled(g, font, c, x, y + (int) ((1 - k) * 4), k, color);
            } else {
                String clipped = font.plainSubstrByWidth(c.getString(), (int) (maxW / k) - font.width("…")) + "…";
                drawScaled(g, font, Component.literal(clipped).withStyle(c.getStyle()), x, y + (int) ((1 - k) * 4), k, color);
            }
        }
    }

    static void drawScaledCentered(GuiGraphics g, Font font, Component c, int cx, int y, float k, int color) {
        drawScaled(g, font, c, cx - (int) (font.width(c) * k / 2), y, k, color);
    }

    static void drawScaled(GuiGraphics g, Font font, Component c, int x, int y, float k, int color) {
        var pose = g.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(k, k, 1);
        drawStringWithShadow(g, font, c, 0, 0, color, true);
        pose.popPose();
    }
}
