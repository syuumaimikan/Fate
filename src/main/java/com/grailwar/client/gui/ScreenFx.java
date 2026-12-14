package com.grailwar.client.gui;

import com.grailwar.GWConfig;
import com.grailwar.GrailWar;
import com.grailwar.net.VfxPayload;
import com.grailwar.vfx.VfxKind;
import com.grailwar.client.vfx.VfxManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ViewportEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Screen-space effects: flashes, camera shake, letterbox, Noble Phantasm titles, cracks and chant subtitles. */
public final class ScreenFx {
    private static final ResourceLocation CRACK = GrailWar.id("textures/gui/screen_crack.png");

    private static final class Timed {
        final int color, color2, life;
        final float power;
        final String text;
        int age;

        Timed(int color, int color2, float power, int life, String text) {
            this.color = color;
            this.color2 = color2;
            this.power = power;
            this.life = Math.max(1, life);
            this.text = text;
        }

        float t(float pt) {
            return Mth.clamp((age + pt) / life, 0, 1);
        }
    }

    private static final List<Timed> FLASHES = new ArrayList<>();
    private static final List<Timed> SHAKES = new ArrayList<>();
    private static final List<Timed> CHANTS = new ArrayList<>();
    /** Lowest GUI row the Noble Phantasm title block reached this frame, so the battle line can sit under it. */
    private static int titleBottom;
    @Nullable private static Timed title;
    @Nullable private static Timed crack;
    private static int cinematicLeft;
    private static float bars, barsO;

    // New screen effects
    private static float timeDilationIntensity = 0f;
    private static float timeDilationTimeScale = 1f;
    private static float timeDilationChromatic = 0f;
    private static float timeDilationVignette = 0f;
    private static int timeDilationLife = 0;

    private static float chromaticAberrationIntensity = 0f;
    private static float chromaticRadialOffset = 0f;
    private static float chromaticDirectionalOffset = 0f;
    private static int chromaticLife = 0;

    private static float screenDistortRadial = 0f;
    private static float screenDistortDirectional = 0f;
    private static float screenDistortCenterX = 0.5f;
    private static float screenDistortCenterY = 0.5f;
    private static int screenDistortType = 0;
    private static int screenDistortLife = 0;

    public static void add(VfxKind kind, VfxPayload p) {
        Player pl = Minecraft.getInstance().player;
        if (pl == null) return;
        double dist = pl.position().distanceTo(new Vec3(p.x(), p.y(), p.z()));
        float range = p.b() > 0 ? p.b() : 64;
        switch (kind) {
            case FLASH -> {
                if (dist > range) return;
                float k = (float) (1 - dist / range);
                float peak = Mth.clamp(p.a() * 0.22f, 0, 0.48f) * k * k
                        * GWConfig.FLASH_INTENSITY.get().floatValue();
                FLASHES.add(new Timed(p.color(), 0, Math.min(peak, 0.48f), Math.min(p.duration(), 8), ""));
            }
            case SHAKE -> {
                if (dist > range) return;
                float k = (float) (1 - dist / range);
                SHAKES.add(new Timed(0, 0, p.a() * k * GWConfig.SCREEN_SHAKE.get().floatValue(), p.duration(), ""));
            }
            case NP_TITLE -> {
                if (dist > range) return;
                title = new Timed(p.color(), p.color2(), 1, Math.min(Math.max(p.duration(), 50), 90), p.text());
            }
            case CINEMATIC -> {
                if (dist > range || !GWConfig.CINEMATIC_BARS.get()) return;
                cinematicLeft = Math.max(cinematicLeft, p.duration());
            }
            case SCREEN_CRACK -> {
                if (dist > range) return;
                crack = new Timed(p.color(), 0, 1, Math.max(20, p.duration()), "");
            }
            case CHANT -> {
                if (p.text().startsWith("grailwar.") && !net.minecraft.client.resources.language.I18n.exists(p.text())) return;
                if (dist > (p.duration() > 0 ? 48 : 32)) return;
                CHANTS.add(new Timed(p.color(), p.color2(), p.a(), p.duration(), p.text()));
                while (CHANTS.size() > 3) CHANTS.remove(0);
            }
            case TIME_DILATION -> {
                if (dist > range) return;
                timeDilationIntensity = p.a();
                timeDilationTimeScale = p.b();
                timeDilationChromatic = p.c();
                timeDilationVignette = p.d();
                timeDilationLife = p.duration();
                VfxManager.setGlobalTimeScale(timeDilationTimeScale);
                VfxManager.setGlobalChromaticAberration(timeDilationChromatic);
                VfxManager.setGlobalVignette(timeDilationVignette);
            }
            case CHROMATIC_ABERR -> {
                if (dist > range) return;
                chromaticAberrationIntensity = p.a();
                chromaticRadialOffset = p.c();
                chromaticDirectionalOffset = p.d();
                chromaticLife = p.duration();
                VfxManager.setGlobalChromaticAberration(chromaticAberrationIntensity);
            }
            case SCREEN_DISTORT -> {
                if (dist > range) return;
                screenDistortRadial = p.a();
                screenDistortDirectional = p.c();
                screenDistortCenterX = p.d();
                screenDistortCenterY = 0.5f; // p.d() could encode both
                screenDistortType = p.variant();
                screenDistortLife = p.duration();
                VfxManager.setGlobalRadialDistortion(screenDistortRadial);
                VfxManager.setGlobalDirectionalDistortion(screenDistortDirectional);
            }
            default -> {}
        }
    }

    public static void clear() {
        FLASHES.clear();
        SHAKES.clear();
        CHANTS.clear();
        title = null;
        crack = null;
        cinematicLeft = 0;
        bars = barsO = 0;
        timeDilationIntensity = timeDilationTimeScale = timeDilationChromatic = timeDilationVignette = 0;
        timeDilationLife = 0;
        chromaticAberrationIntensity = chromaticRadialOffset = chromaticDirectionalOffset = 0;
        chromaticLife = 0;
        screenDistortRadial = screenDistortDirectional = screenDistortCenterX = screenDistortCenterY = 0;
        screenDistortType = 0;
        screenDistortLife = 0;
    }

    public static void tick() {
        age(FLASHES);
        age(SHAKES);
        age(CHANTS);
        if (title != null && ++title.age >= title.life) title = null;
        if (crack != null && ++crack.age >= crack.life) crack = null;
        barsO = bars;
        if (cinematicLeft > 0) {
            cinematicLeft--;
            bars = Math.min(1, bars + 0.12f);
        } else {
            bars = Math.max(0, bars - 0.08f);
        }

        // New screen effects tick
        if (timeDilationLife > 0 && --timeDilationLife == 0) {
            timeDilationIntensity = timeDilationChromatic = timeDilationVignette = 0;
            timeDilationTimeScale = 1;
            VfxManager.setGlobalTimeScale(1);
            VfxManager.setGlobalChromaticAberration(0);
            VfxManager.setGlobalVignette(0);
        }

        if (chromaticLife > 0 && --chromaticLife == 0) {
            chromaticAberrationIntensity = chromaticRadialOffset = chromaticDirectionalOffset = 0;
            VfxManager.setGlobalChromaticAberration(0);
        }

        if (screenDistortLife > 0 && --screenDistortLife == 0) {
            screenDistortRadial = screenDistortDirectional = 0;
            VfxManager.setGlobalRadialDistortion(0);
            VfxManager.setGlobalDirectionalDistortion(0);
        }

        // Hit pause handling
        if (hitPauseTimer > 0) {
            hitPauseTimer--;
        }
    }

    // Hit pause system
    private static int hitPauseTimer = 0;

    public static int getHitPauseTimer() { return hitPauseTimer; }
    public static void setHitPauseTimer(int ticks) { hitPauseTimer = Math.max(0, ticks); }
    public static boolean isHitPaused() { return hitPauseTimer > 0; }

    private static void age(List<Timed> l) {
        Iterator<Timed> it = l.iterator();
        while (it.hasNext()) {
            Timed t = it.next();
            if (++t.age >= t.life) it.remove();
        }
    }

    // ===================================================================== camera shake
    public static void camera(ViewportEvent.ComputeCameraAngles e) {
        if (SHAKES.isEmpty()) return;
        float pt = (float) e.getPartialTick();
        float power = 0;
        for (Timed s : SHAKES) {
            float k = 1 - s.t(pt);
            power += s.power * k * k;
        }
        power = Math.min(power, 3f);
        if (power <= 0.001f) return;
        Player pl = Minecraft.getInstance().player;
        float time = (pl != null ? pl.tickCount : 0) + pt;
        float yaw = (Mth.sin(time * 1.9f) + Mth.sin(time * 3.7f + 1.3f) * 0.5f) * power * 1.6f;
        float pitch = (Mth.sin(time * 2.3f + 0.7f) + Mth.sin(time * 4.1f + 2.1f) * 0.5f) * power * 1.6f;
        float roll = Mth.sin(time * 1.3f + 0.4f) * power * 1.1f;
        e.setYaw(e.getYaw() + yaw);
        e.setPitch(e.getPitch() + pitch);
        e.setRoll(e.getRoll() + roll);
    }

    // ===================================================================== overlay
    public static void render(GuiGraphics g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        float pt = dt.getGameTimeDeltaPartialTick(false);
        int w = g.guiWidth(), h = g.guiHeight();
        Font font = mc.font;

        // letterbox
        int inset = topInset(h, pt);
        if (inset > 0) {
            g.fill(0, 0, w, inset, 0xFF000000);
            g.fill(0, h - inset, w, h, 0xFF000000);
        }

        // screen crack
        if (crack != null) {
            float t = crack.t(pt);
            float a = t < 0.6f ? 1 : 1 - (t - 0.6f) / 0.4f;
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            int c = crack.color;
            g.setColor(((c >> 16) & 0xFF) / 255f, ((c >> 8) & 0xFF) / 255f, (c & 0xFF) / 255f, a * 0.95f);
            g.blit(CRACK, 0, 0, w, h, 0, 0, 512, 512, 512, 512);
            g.setColor(1, 1, 1, 1);
            RenderSystem.disableBlend();
        }

        // flashes
        float fa = 0;
        int fr = 0, fg = 0, fb = 0;
        for (Timed f : FLASHES) {
            float k = (1 - f.t(pt));
            float a = Mth.clamp(f.power * k * k, 0, 1);
            if (a > fa) {
                fa = a;
                fr = (f.color >> 16) & 0xFF;
                fg = (f.color >> 8) & 0xFF;
                fb = f.color & 0xFF;
            }
        }
        if (fa > 0.01f) {
            int tint = (fr << 16) | (fg << 8) | fb;
            int edge = ((int) (fa * 255) << 24) | tint;
            int band = h / 5;
            g.fillGradient(0, 0, w, band, edge, tint);
            g.fillGradient(0, h - band, w, h, tint, edge);
        }

        // Screen flash from VfxManager (critical hits, combo finishers, etc.)
        float screenFlash = VfxManager.getScreenFlashIntensity();
        if (screenFlash > 0.01f) {
            int flashColor = VfxManager.getScreenFlashColor();
            int edge = ((int) (screenFlash * 255) << 24) | (flashColor & 0xFFFFFF);
            int band = h / 3;
            g.fillGradient(0, 0, w, band, edge, flashColor & 0xFFFFFF);
            g.fillGradient(0, h - band, w, h, flashColor & 0xFFFFFF, edge);
        }

        // Vignette from time dilation
        float vignette = VfxManager.getGlobalVignette();
        // the Noble Phantasm post pass draws a proper vignette; this one is the fallback without it
        if (vignette > 0.01f && !GWConfig.PHANTASM_GRADING.get()) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            // Draw vignette as four corner gradients
            int vSize = Math.min(w, h) / 2;
            for (int i = 0; i < vSize; i++) {
                float a = vignette * (1 - (float) i / vSize) * 0.5f;
                int alpha = (int) (a * 255) << 24;
                g.fill(0, 0, w, i, alpha);
                g.fill(0, h - i, w, h, alpha);
                g.fill(0, i, i, h - i, alpha);
                g.fill(w - i, i, w, h - i, alpha);
            }
            RenderSystem.disableBlend();
        }

        // Hit pause visual indicator (white frame flash)
        if (isHitPaused()) {
            float hp = hitPauseTimer / 10f; // Normalize
            int alpha = (int) (Mth.clamp(hp, 0, 1) * 180) << 24 | 0xFFFFFF;
            g.fill(0, 0, w, 4, alpha);
            g.fill(0, h - 4, w, h, alpha);
            g.fill(0, 4, 4, h - 4, alpha);
            g.fill(w - 4, 4, w, h - 4, alpha);
        }

        // Noble Phantasm title
        titleBottom = 0;
        if (title != null) renderTitle(g, font, title, pt, w, h);

        // chant subtitles
        int y = h - 78;
        boolean battleLineDrawn = false;
        for (int i = CHANTS.size() - 1; i >= 0; i--) {
            Timed c = CHANTS.get(i);
            boolean battleLine = c.power == 2;
            if (!I18n.exists(c.text) || (battleLine && battleLineDrawn)) continue;
            float time = c.age + pt;
            float a = Mth.clamp(time / 6f, 0, 1) * Mth.clamp((c.life - time) / 8f, 0, 1);
            if (a < 0.03f) continue;
            Component line = Component.translatable(c.text).withStyle(Style.EMPTY.withItalic(true));
            int lw = font.width(line);
            int x = (w - lw) / 2;
            int bg = (int) (a * 150) << 24;
            // the battle line sits under the title block, never on top of its subtitle
            int row = battleLine ? Math.max((int) (h * 0.37f), titleBottom + 6) : y;
            g.fillGradient(x - 24, row - 3, x + lw / 2, row + 11, 0, bg);
            g.fillGradient(x + lw / 2, row - 3, x + lw + 24, row + 11, bg, 0);
            int glowA = Math.max(5, (int) (a * 90));
            g.drawString(font, line, x, row + 1, (glowA << 24) | (c.color2 & 0xFFFFFF), false);
            g.drawString(font, line, x, row, (Math.max(5, (int) (a * 255)) << 24) | (c.color & 0xFFFFFF), false);
            if (battleLine) battleLineDrawn = true;
            else y -= 15;
        }
    }

    private static void renderTitle(GuiGraphics g, Font font, Timed t, float pt, int w, int h) {
        float time = t.age + pt;
        float alpha = Mth.clamp(time / 4f, 0, 1) * Mth.clamp((t.life - time) / 14f, 0, 1);
        if (alpha < 0.03f) return;
        String full = I18n.get(t.text);
        int shown = Mth.clamp((int) (full.length() * Math.min(1, time / 14f)) + 1, 0, full.length());
        String s = full.substring(0, shown);
        float scale = Math.min(1.65f + 0.18f * (1 - Math.min(1, time / 10f)),
                w * 0.75f / Math.max(1, font.width(full)));
        int cy = (int) (h * 0.26f);
        var pose = g.pose();
        pose.pushPose();
        pose.translate(w / 2f, cy, 0);
        pose.scale(scale, scale, 1);
        int fw = font.width(full);
        int x = -fw / 2;
        int a = Math.max(5, (int) (alpha * 255));
        int glow = Math.max(5, (int) (alpha * 70));
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx == 0 && dy == 0) continue;
                g.drawString(font, s, x + dx, -4 + dy, (glow << 24) | (t.color2 & 0xFFFFFF), false);
            }
        }
        g.drawString(font, s, x, -4, (a << 24) | (t.color & 0xFFFFFF), false);
        pose.popPose();

        // flourish line
        float lineK = Math.min(1, time / 16f);
        int half = (int) (w * 0.28f * (lineK * lineK * (3 - 2 * lineK)));
        int ly = cy + (int) (8 * scale);
        hline(g, w / 2 - half, w / 2 + half, ly, t.color2, alpha);

        String subKey = t.text + ".sub";
        titleBottom = I18n.exists(subKey) ? ly + 15 : ly + 2;
        if (I18n.exists(subKey) && time > 8) {
            float sa = alpha * Mth.clamp((time - 8) / 8f, 0, 1);
            Component sub = Component.translatable(subKey);
            int sw = font.width(sub);
            g.drawString(font, sub, (w - sw) / 2, ly + 5, (Math.max(5, (int) (sa * 255)) << 24) | 0xE8E0D0, true);
        }
    }

    private static void hline(GuiGraphics g, int x0, int x1, int y, int rgb, float alpha) {
        int mid = (x0 + x1) / 2;
        int n = Math.max(1, (x1 - x0) / 4);
        for (int i = 0; i < n; i++) {
            int a0 = x0 + (x1 - x0) * i / n, a1 = x0 + (x1 - x0) * (i + 1) / n;
            float k = 1 - Math.abs((a0 + a1) / 2f - mid) / Math.max(1f, (x1 - x0) / 2f);
            int a = (int) (alpha * 230 * k);
            if (a > 3) g.fill(a0, y, a1, y + 1, (a << 24) | (rgb & 0xFFFFFF));
        }
    }

    private ScreenFx() {}

    /** 0..1 how far the Noble Phantasm letterbox has closed in. */
    public static float letterbox(float pt) {
        return Mth.lerp(pt, barsO, bars);
    }

    static int topInset(int height, float pt) {
        float close = letterbox(pt);
        return (int) (height * 0.11f * close * close * (3 - 2 * close));
    }
}
