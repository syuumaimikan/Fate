package com.grailwar.client.vfx;

import com.grailwar.GWConfig;
import com.grailwar.GrailWar;
import com.grailwar.client.render.Draw;
import com.grailwar.client.render.GWRenderTypes;
import com.grailwar.net.VfxPayload;
import com.grailwar.vfx.VfxKind;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Screen-level Noble Phantasm staging shared by every servant: the recoloured sky and fog, full-screen colour grade,
 * selective bloom, radial speed blur, chromatic split, ink impact frames, speedlines and field-of-view punches.
 */
public final class PhantasmDirector {
    private static final class Atmosphere {
        final Vec3 center;
        final float range, strength, clouds, sun;
        final int zenith, horizon, cloud, sunAzimuth, life;
        int age;

        Atmosphere(VfxPayload p) {
            center = new Vec3(p.x(), p.y(), p.z());
            zenith = p.color();
            horizon = p.color2();
            cloud = 0xFF000000 | (Mth.clamp((int) (p.dx() * 255), 0, 255) << 16)
                    | (Mth.clamp((int) (p.dy() * 255), 0, 255) << 8) | Mth.clamp((int) (p.dz() * 255), 0, 255);
            strength = Mth.clamp(p.a(), 0, 1);
            range = p.b() > 0 ? p.b() : 96;
            clouds = Mth.clamp(p.c(), 0, 1);
            sun = Math.max(0, p.d());
            sunAzimuth = p.variant();
            life = Math.max(20, p.duration());
        }

        float weight(Vec3 eye, float pt) {
            float time = age + pt;
            float envelope = Math.min(Mth.clamp(time / 14f, 0, 1), Mth.clamp((life - time) / 22f, 0, 1));
            double distance = eye.distanceTo(center);
            float falloff = (float) Mth.clamp((range - distance) / (range * 0.35), 0, 1);
            float k = envelope * falloff;
            return k * k * (3 - 2 * k);
        }
    }

    private record Timed(float power, int color, int variant, Vec3 focus, int life, int[] age) {
        float t(float pt) {
            return Mth.clamp((age[0] + pt) / life, 0, 1);
        }
    }

    private static final List<Atmosphere> ATMOSPHERES = new ArrayList<>();
    private static final List<Timed> SPEEDLINES = new ArrayList<>();
    private static final List<Timed> PUNCHES = new ArrayList<>();
    private record Cuts(float angle, int count, int color, int core, int life, long seed, int[] age) {}
    private static final List<Cuts> CUTS = new ArrayList<>();
    private record CutIn(int entity, int color, int deep, int life, int[] age) {}
    @Nullable private static CutIn cutIn;
    private static int inkAge = -1, inkLife, inkMode;
    private static float inkPower;
    private static long lastInkTick = -100;
    private static long clientTicks;
    private static float bloomKick;

    @Nullable private static PostChain post;
    private static boolean postFailed;
    private static int postWidth = -1, postHeight = -1;

    private PhantasmDirector() {}

    static boolean handles(VfxKind kind) {
        return switch (kind) {
            case NP_ATMOSPHERE, IMPACT_FRAME, SPEEDLINES, FOV_PUNCH, SCREEN_SLASH, NP_CUT_IN -> true;
            default -> false;
        };
    }

    static void add(VfxKind kind, VfxPayload p) {
        Player player = Minecraft.getInstance().player;
        if (player == null) return;
        Vec3 at = new Vec3(p.x(), p.y(), p.z());
        double range = p.b() > 0 ? p.b() : 80;
        switch (kind) {
            case NP_ATMOSPHERE -> {
                ATMOSPHERES.add(new Atmosphere(p));
                while (ATMOSPHERES.size() > 4) ATMOSPHERES.remove(0);
            }
            case IMPACT_FRAME -> {
                if (player.position().distanceTo(at) > range || !GWConfig.IMPACT_FRAMES.get()) return;
                // One ink frame (a positive and a negative flash) per second at most.
                if (clientTicks - lastInkTick < 20) return;
                lastInkTick = clientTicks;
                inkAge = 0;
                inkLife = Mth.clamp(p.duration(), 3, 8);
                inkMode = p.variant();
                inkPower = Mth.clamp(p.a() <= 0 ? 1 : p.a(), 0, 1);
                bloomKick = Math.max(bloomKick, 1);
            }
            case SPEEDLINES -> {
                if (player.position().distanceTo(at) > range) return;
                SPEEDLINES.add(new Timed(Mth.clamp(p.a(), 0, 2), p.color(), p.variant(), at, Math.max(4, p.duration()), new int[1]));
                while (SPEEDLINES.size() > 3) SPEEDLINES.remove(0);
            }
            case SCREEN_SLASH -> {
                if (player.position().distanceTo(at) > (p.c() > 0 ? p.c() : 64)) return;
                CUTS.add(new Cuts(p.a(), Mth.clamp((int) p.b(), 1, 8), p.color(), p.color2(), Math.max(6, p.duration()),
                        (long) (p.x() * 31 + p.z() * 17) ^ clientTicks, new int[1]));
                while (CUTS.size() > 3) CUTS.remove(0);
            }
            case NP_CUT_IN -> {
                if (!GWConfig.NP_CUT_INS.get() || p.entity() < 0) return;
                // the cut-in is for the hero's own master; anyone else sees it only from close by, so a rival's
                // phantasm across the field does not black out the middle of the screen mid-fight
                boolean mine = player.level().getEntity(p.entity()) instanceof com.grailwar.entity.servant.ServantEntity s
                        && player.getUUID().equals(s.getOwnerUUID());
                if (!mine && player.position().distanceTo(at) > 28) return;
                cutIn = new CutIn(p.entity(), p.color(), p.color2(), Math.max(16, p.duration()), new int[1]);
            }
            case FOV_PUNCH -> {
                if (player.position().distanceTo(at) > range) return;
                PUNCHES.add(new Timed(Mth.clamp(p.a(), -0.6f, 0.6f), 0, p.variant(), at, Math.max(4, p.duration()), new int[1]));
                while (PUNCHES.size() > 3) PUNCHES.remove(0);
            }
            default -> {}
        }
    }

    static void tick() {
        clientTicks++;
        ATMOSPHERES.removeIf(a -> ++a.age >= a.life);
        age(SPEEDLINES);
        age(PUNCHES);
        CUTS.removeIf(c -> ++c.age()[0] >= c.life());
        if (cutIn != null && ++cutIn.age()[0] >= cutIn.life()) cutIn = null;
        if (inkAge >= 0 && ++inkAge >= inkLife) inkAge = -1;
        bloomKick = Math.max(0, bloomKick - 0.12f);
    }

    private static void age(List<Timed> list) {
        list.removeIf(t -> ++t.age()[0] >= t.life());
    }

    public static void clear() {
        ATMOSPHERES.clear();
        SPEEDLINES.clear();
        PUNCHES.clear();
        CUTS.clear();
        cutIn = null;
        inkAge = -1;
        bloomKick = 0;
    }

    // ------------------------------------------------------------------ atmosphere sampling
    /** The blend of every active atmosphere as seen from the camera. */
    private record Sky(float weight, int zenith, int horizon, int cloud, float strength, float clouds, float sun, int sunAzimuth) {}

    @Nullable
    private static Sky sky(float pt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gameRenderer == null || ATMOSPHERES.isEmpty() || !GWConfig.PHANTASM_GRADING.get()) return null;
        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        float total = 0, keep = 1, strength = 0, clouds = 0, best = 0;
        float[] zen = new float[3], hor = new float[3], cl = new float[3];
        Atmosphere lead = null;
        for (Atmosphere a : ATMOSPHERES) {
            float w = a.weight(eye, pt);
            if (w <= 0) continue;
            total += w;
            keep *= 1 - w;
            strength += a.strength * w;
            clouds += a.clouds * w;
            accumulate(zen, a.zenith, w);
            accumulate(hor, a.horizon, w);
            accumulate(cl, a.cloud, w);
            // a later atmosphere wins ties, so a phantasm can hand the sky over to the next one
            if (w >= best) {
                best = w;
                lead = a;
            }
        }
        if (lead == null || total < 0.01f) return null;
        return new Sky(1 - keep, pack(zen, total), pack(hor, total), pack(cl, total), strength / total, clouds / total,
                lead.sun * best, lead.sunAzimuth);
    }

    private static void accumulate(float[] sum, int color, float w) {
        sum[0] += r(color) * w;
        sum[1] += g(color) * w;
        sum[2] += b(color) * w;
    }

    private static int pack(float[] sum, float total) {
        return 0xFF000000 | (Mth.clamp((int) (sum[0] / total * 255), 0, 255) << 16)
                | (Mth.clamp((int) (sum[1] / total * 255), 0, 255) << 8) | Mth.clamp((int) (sum[2] / total * 255), 0, 255);
    }

    private static float r(int c) { return ((c >> 16) & 0xFF) / 255f; }
    private static float g(int c) { return ((c >> 8) & 0xFF) / 255f; }
    private static float b(int c) { return (c & 0xFF) / 255f; }

    private static int lerpColor(int a, int b, float t) {
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        return 0xFF000000 | ((int) (ar + (br - ar) * t) << 16) | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }

    /** Distant terrain dissolves into the new horizon instead of the vanilla fog colour. */
    public static void fogColor(ViewportEvent.ComputeFogColor e) {
        Sky sky = sky((float) e.getPartialTick());
        if (sky == null) return;
        float w = sky.weight() * 0.92f;
        int horizon = sky.horizon();
        e.setRed(Mth.lerp(w, e.getRed(), r(horizon)));
        e.setGreen(Mth.lerp(w, e.getGreen(), g(horizon)));
        e.setBlue(Mth.lerp(w, e.getBlue(), b(horizon)));
    }

    /** Paints the replacement sky dome right after the vanilla sky, behind all terrain. */
    public static void renderSky(RenderLevelStageEvent e) {
        float pt = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        Sky sky = sky(pt);
        if (sky == null) return;
        float alpha = sky.weight();
        // The sky is drawn with the camera rotation alone; keep the global model-view out of it whatever it holds here.
        Matrix4f m = new Matrix4f(e.getModelViewMatrix());
        Matrix4fStack stack = RenderSystem.getModelViewStack();
        stack.pushMatrix();
        stack.identity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float radius = 80;
        int rings = 14, segments = 32;
        int ground = lerpColor(sky.horizon(), 0xFF050307, 0.72f);
        for (int ring = 0; ring < rings; ring++) {
            float e0 = -0.35f + (ring / (float) rings) * (Mth.HALF_PI + 0.35f);
            float e1 = -0.35f + ((ring + 1) / (float) rings) * (Mth.HALF_PI + 0.35f);
            int c0 = skyColor(sky, ground, e0, alpha), c1 = skyColor(sky, ground, e1, alpha);
            for (int s = 0; s < segments; s++) {
                float a0 = s * Mth.TWO_PI / segments, a1 = (s + 1) * Mth.TWO_PI / segments;
                vertex(buf, m, radius, e0, a0, c0);
                vertex(buf, m, radius, e0, a1, c0);
                vertex(buf, m, radius, e1, a1, c1);
                vertex(buf, m, radius, e1, a0, c1);
            }
        }
        // Underside closes the dome so nothing of the old sky shows below the horizon.
        for (int s = 0; s < segments; s++) {
            float a0 = s * Mth.TWO_PI / segments, a1 = (s + 1) * Mth.TWO_PI / segments;
            int c = skyColor(sky, ground, -0.35f, alpha);
            vertex(buf, m, radius, -0.35f, a0, c);
            vertex(buf, m, radius, -0.35f, a1, c);
            vertex(buf, m, radius, -Mth.HALF_PI, a1, (Math.round(alpha * 255) << 24) | (ground & 0xFFFFFF));
            vertex(buf, m, radius, -Mth.HALF_PI, a0, (Math.round(alpha * 255) << 24) | (ground & 0xFFFFFF));
        }
        BufferUploader.drawWithShader(buf.buildOrThrow());

        if (sky.sun() > 0 || sky.clouds() > 0) {
            RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA,
                    com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            if (sky.clouds() > 0) {
                RenderSystem.setShaderTexture(0, GWRenderTypes.NOISE);
                BufferBuilder clouds = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                float time = (clientTicks + pt) * 0.0009f;
                for (int band = 0; band < 3; band++) {
                    float lo = 0.03f + band * 0.11f, hi = lo + 0.16f;
                    int color = (Math.round(alpha * sky.clouds() * (0.55f - band * 0.12f) * 255) << 24) | (sky.cloud() & 0xFFFFFF);
                    for (int s = 0; s < segments; s++) {
                        float a0 = s * Mth.TWO_PI / segments, a1 = (s + 1) * Mth.TWO_PI / segments;
                        float u0 = s / 6f + time * (band + 1), u1 = (s + 1) / 6f + time * (band + 1);
                        texVertex(clouds, m, radius * 0.97f, lo, a0, u0, band * 0.33f, color & 0x00FFFFFF);
                        texVertex(clouds, m, radius * 0.97f, lo, a1, u1, band * 0.33f, color & 0x00FFFFFF);
                        texVertex(clouds, m, radius * 0.97f, (lo + hi) / 2, a1, u1, band * 0.33f + 0.17f, color);
                        texVertex(clouds, m, radius * 0.97f, (lo + hi) / 2, a0, u0, band * 0.33f + 0.17f, color);
                        texVertex(clouds, m, radius * 0.97f, (lo + hi) / 2, a0, u0, band * 0.33f + 0.17f, color);
                        texVertex(clouds, m, radius * 0.97f, (lo + hi) / 2, a1, u1, band * 0.33f + 0.17f, color);
                        texVertex(clouds, m, radius * 0.97f, hi, a1, u1, band * 0.33f + 0.33f, color & 0x00FFFFFF);
                        texVertex(clouds, m, radius * 0.97f, hi, a0, u0, band * 0.33f + 0.33f, color & 0x00FFFFFF);
                    }
                }
                BufferUploader.drawWithShader(clouds.buildOrThrow());
            }
            if (sky.sun() > 0) {
                RenderSystem.setShaderTexture(0, GWRenderTypes.GLOW);
                BufferBuilder sun = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                float az = sky.sunAzimuth() * Mth.DEG_TO_RAD;
                float size = sky.sun();
                Vec3 dir = new Vec3(Math.cos(az) * Math.cos(0.09), Math.sin(0.09), Math.sin(az) * Math.cos(0.09));
                Vec3 side = new Vec3(0, 1, 0).cross(dir).normalize();
                Vec3 up = dir.cross(side).normalize();
                Vec3 c = dir.scale(radius * 0.95f);
                int core = (Math.round(alpha * 255) << 24) | 0xFFF4D8;
                int halo = (Math.round(alpha * 150) << 24) | (sky.horizon() & 0xFFFFFF);
                skyQuad(sun, m, c, side.scale(size * 1.7), up.scale(size * 1.7), halo);
                skyQuad(sun, m, c, side.scale(size * 0.5), up.scale(size * 0.5), core);
                skyQuad(sun, m, c, side.scale(size * 4.5), up.scale(size * 0.16), halo);
                BufferUploader.drawWithShader(sun.buildOrThrow());
            }
        }
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        stack.popMatrix();
        RenderSystem.applyModelViewMatrix();
    }

    private static int skyColor(Sky a, int ground, float elevation, float alpha) {
        int color;
        if (elevation < 0) color = lerpColor(a.horizon(), ground, Mth.clamp(-elevation / 0.35f, 0, 1));
        else {
            float k = (float) Math.pow(Mth.clamp(elevation / Mth.HALF_PI, 0, 1), 0.55);
            color = lerpColor(a.horizon(), a.zenith(), k);
        }
        return (Math.round(alpha * 255) << 24) | (color & 0xFFFFFF);
    }

    private static void vertex(BufferBuilder buf, Matrix4f m, float radius, float elevation, float azimuth, int color) {
        float ce = Mth.cos(elevation);
        buf.addVertex(m, radius * ce * Mth.cos(azimuth), radius * Mth.sin(elevation), radius * ce * Mth.sin(azimuth)).setColor(color);
    }

    private static void texVertex(BufferBuilder buf, Matrix4f m, float radius, float elevation, float azimuth, float u, float v, int color) {
        float ce = Mth.cos(elevation);
        buf.addVertex(m, radius * ce * Mth.cos(azimuth), radius * Mth.sin(elevation), radius * ce * Mth.sin(azimuth))
                .setUv(u, v).setColor(color);
    }

    private static void skyQuad(BufferBuilder buf, Matrix4f m, Vec3 c, Vec3 e1, Vec3 e2, int color) {
        Vec3 p0 = c.subtract(e1).subtract(e2), p1 = c.add(e1).subtract(e2), p2 = c.add(e1).add(e2), p3 = c.subtract(e1).add(e2);
        buf.addVertex(m, (float) p0.x, (float) p0.y, (float) p0.z).setUv(0, 0).setColor(color);
        buf.addVertex(m, (float) p1.x, (float) p1.y, (float) p1.z).setUv(1, 0).setColor(color);
        buf.addVertex(m, (float) p2.x, (float) p2.y, (float) p2.z).setUv(1, 1).setColor(color);
        buf.addVertex(m, (float) p3.x, (float) p3.y, (float) p3.z).setUv(0, 1).setColor(color);
    }

    // ------------------------------------------------------------------ field of view
    public static void fov(ViewportEvent.ComputeFov e) {
        if (PUNCHES.isEmpty()) return;
        float pt = (float) e.getPartialTick();
        float delta = 0;
        for (Timed punch : PUNCHES) {
            float t = punch.t(pt);
            // Snap in over the first fifth, then ease back out.
            float env = t < 0.18f ? Draw.easeOut(t / 0.18f) : 1 - Draw.easeInOut((t - 0.18f) / 0.82f);
            delta += punch.power() * env;
        }
        e.setFOV(e.getFOV() * (1 + Mth.clamp(delta, -0.55f, 0.55f)));
    }

    // ------------------------------------------------------------------ post pass + speedlines (GUI layer below the HUD)
    public static void renderScreen(GuiGraphics graphics, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        float pt = dt.getGameTimeDeltaPartialTick(false);
        Vec3 focus = null;
        float lines = 0;
        int lineColor = 0xFFFFFFFF;
        for (Timed s : SPEEDLINES) {
            float t = s.t(pt);
            float env = Math.min(Mth.clamp(t / 0.12f, 0, 1), 1 - t);
            float k = s.power() * env;
            if (k > lines) {
                lines = k;
                lineColor = s.color();
                focus = s.variant() == 1 ? null : s.focus();
            }
        }
        float[] screenFocus = project(focus);
        applyPost(pt, lines, screenFocus);
        if (lines > 0.02f) drawSpeedlines(graphics, lines, lineColor, screenFocus);
        if (!CUTS.isEmpty()) drawCuts(graphics, pt);
        if (cutIn != null) drawCutIn(graphics, cutIn, pt);
    }

    /**
     * The cut-in: a slanted band in the phantasm's colours sweeps in from the right with streaks racing through it,
     * the servant drifts across it in three-quarter view, and the band leaves to the left.
     */
    /**
     * The Noble Phantasm cut-in: a dark strip opens out of a single line of light across the lower middle of the
     * screen, the servant's eyes in close-up on its right and their class, true name and epithet on its left, with
     * speed lines and a sheen running through it, then it shuts back into the line and is gone.
     */
    private static void drawCutIn(GuiGraphics graphics, CutIn cut, float pt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getEntity(cut.entity()) instanceof LivingEntity servant)) return;
        float time = cut.age()[0] + pt;
        float life = cut.life();
        int w = graphics.guiWidth(), h = graphics.guiHeight();
        float open = Draw.easeOut(Mth.clamp(time / 4f, 0, 1));
        float shut = Mth.clamp((time - (life - 5)) / 5f, 0, 1);
        float aperture = open * (1 - shut * shut);
        float fade = 1 - shut;
        float cy = h * 0.6f, full = h * 0.105f, half = Math.max(0.5f, full * aperture);
        int accent = cut.color() | 0xFF000000, deep = cut.deep() | 0xFF000000;
        int bright = mix(accent, 0xFFFFFFFF, 0.45f);
        Matrix4f m = graphics.pose().last().pose();
        Tesselator tess = Tesselator.getInstance();
        float enter = Draw.easeOut(Mth.clamp(time / 6f, 0, 1));
        float faceX = w * (0.75f - 0.07f * enter - 0.03f * Mth.clamp(time / life, 0, 1));

        // the world above and below falls into shadow; the strip itself is near-black tinted with the stage's sky
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buf = tess.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int dim = Math.round(0.45f * aperture * 255) << 24;
        rect(buf, m, 0, 0, w, cy - half, dim, dim);
        rect(buf, m, 0, cy + half, w, h, dim, dim);
        int edge = mix(0xFF050508, deep, 0.3f), core = mix(0xFF050508, mix(deep, accent, 0.35f), 0.5f);
        rect(buf, m, 0, cy - half, w, cy, edge, core);
        rect(buf, m, 0, cy, w, cy + half, core, edge);
        BufferUploader.drawWithShader(buf.buildOrThrow());

        // light inside the strip, additive and clipped to it
        graphics.enableScissor(0, Mth.floor(cy - half), w, Mth.ceil(cy + half));
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        buf = tess.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        // a soft light behind the face
        glow(buf, m, faceX, cy, w * 0.3f, full * 1.5f, (Math.round(120 * aperture) << 24) | (accent & 0xFFFFFF));
        // a screen-tone dot field behind the name, thinning out to the right
        float dot = Math.max(2f, h * 0.012f);
        int tone = (Math.round(34 * aperture) << 24) | (bright & 0xFFFFFF);
        for (float y = cy - full + dot * 0.5f; y < cy + full; y += dot) {
            boolean odd = Math.round((y - cy) / dot) % 2 != 0;
            for (float x = odd ? dot * 0.5f : 0; x < w * 0.42f; x += dot) {
                float r = dot * 0.36f * (1 - x / (w * 0.42f));
                if (r < 0.25f) break;
                rect(buf, m, x - r, y - r, x + r, y + r, tone, tone);
            }
        }
        // speed lines in two layers, the near ones long, fast and white
        RandomSource random = RandomSource.create(cut.entity() * 92821L);
        for (int i = 0; i < 44; i++) {
            boolean near = i % 3 == 0;
            float lane = cy + (random.nextFloat() * 2 - 1) * full;
            float speed = near ? 0.09f + random.nextFloat() * 0.05f : 0.03f + random.nextFloat() * 0.03f;
            float len = w * (near ? 0.22f + random.nextFloat() * 0.3f : 0.06f + random.nextFloat() * 0.14f);
            float x = ((random.nextFloat() - time * speed) % 1.4f + 1.4f) % 1.4f * w * 1.25f - len * 0.6f;
            float thick = near ? Math.max(0.6f, h * 0.0022f) : Math.max(0.35f, h * 0.0012f);
            int col = (Math.round((near ? 80 : 36 + random.nextInt(40)) * aperture) << 24) | ((near ? 0xFFFFFF : bright) & 0xFFFFFF);
            buf.addVertex(m, x, lane - thick, 0).setColor(col);
            buf.addVertex(m, x, lane + thick, 0).setColor(col);
            buf.addVertex(m, x + len, lane + thick, 0).setColor(col & 0x00FFFFFF);
            buf.addVertex(m, x + len, lane - thick, 0).setColor(col & 0x00FFFFFF);
        }
        // one slanted sheen sweeping across as the strip opens
        float sweep = (time - 1) / 9f;
        if (sweep > 0 && sweep < 1) {
            float sx = -w * 0.25f + sweep * w * 1.5f, sw = w * 0.07f, lean = full * 0.8f;
            int glint = (Math.round(70 * (1 - sweep)) << 24) | 0xFFFFFF, clear = 0x00FFFFFF;
            buf.addVertex(m, sx - sw + lean, cy - full, 0).setColor(clear);
            buf.addVertex(m, sx - sw - lean, cy + full, 0).setColor(clear);
            buf.addVertex(m, sx - lean, cy + full, 0).setColor(glint);
            buf.addVertex(m, sx + lean, cy - full, 0).setColor(glint);
            buf.addVertex(m, sx + lean, cy - full, 0).setColor(glint);
            buf.addVertex(m, sx - lean, cy + full, 0).setColor(glint);
            buf.addVertex(m, sx + sw - lean, cy + full, 0).setColor(clear);
            buf.addVertex(m, sx + sw + lean, cy - full, 0).setColor(clear);
        }
        // the flash of the strip tearing open
        if (time < 3) {
            int flash = (Math.round((1 - time / 3f) * 220) << 24) | (bright & 0xFFFFFF);
            rect(buf, m, 0, cy - half, w, cy + half, flash, flash);
        }
        BufferUploader.drawWithShader(buf.buildOrThrow());
        RenderSystem.defaultBlendFunc();

        // class, true name and epithet on the left, sliding the opposite way to the face
        float textIn = Draw.easeOut(Mth.clamp((time - 2) / 8f, 0, 1));
        int textA = Math.round(255 * textIn * fade);
        if (textA > 8 && servant instanceof com.grailwar.entity.servant.ServantEntity hero) {
            com.grailwar.core.ServantType type = hero.servantType();
            net.minecraft.client.gui.Font font = mc.font;
            float tx = w * 0.075f - (1 - textIn) * w * 0.05f + time * w * 0.0005f;
            float big = Math.max(1f, Math.round(full * 0.62f / 9f * 2) / 2f);
            float nameY = cy - big * 4.5f;
            float labelY = nameY - 12, epithetY = nameY + big * 9 + 4;
            int bar = (textA << 24) | (accent & 0xFFFFFF);
            graphics.fill(Math.round(tx - 7), Math.round(labelY), Math.round(tx - 5), Math.round(epithetY + 9), bar);
            String label = type.servantClass.displayName().getString().toUpperCase(java.util.Locale.ROOT);
            graphics.drawString(font, label, Math.round(tx), Math.round(labelY), (textA << 24) | (bright & 0xFFFFFF), false);
            graphics.pose().pushPose();
            graphics.pose().translate(tx, nameY, 0);
            graphics.pose().scale(big, big, 1);
            graphics.drawString(font, type.trueName(), 0, 0, (textA << 24) | 0xFFFFFF, true);
            graphics.pose().popPose();
            if (net.minecraft.client.resources.language.I18n.exists("grailwar.servant." + type.id + ".epithet")) {
                graphics.drawString(font, type.epithet(), Math.round(tx), Math.round(epithetY), (textA << 24) | 0xC8C8D0, false);
            }
            graphics.flush();
        }

        // the eyes in close-up: the head drawn about one and a half strips tall with the eye line on the strip's
        // centre, pushing in slowly
        float push = 1 + 0.07f * Mth.clamp(time / life, 0, 1);
        // every hero is a human-scale model (eyes 1.72 blocks up, head half a block tall) scaled up for giants, so the
        // framing follows the model's scale rather than its hitbox
        float k = servant instanceof com.grailwar.entity.servant.ServantEntity hero ? hero.servantType().modelScale()
                : Math.max(0.6f, servant.getBbHeight()) / 1.8f;
        float size = full * 3f * push / (0.486f * k);
        float eye = 1.72f * k;
        float sy = cy + eye * size;
        // the close-up has its own panel on the right, so a raised arm never runs over the name
        graphics.disableScissor();
        graphics.enableScissor(Math.round(w * 0.4f), Mth.floor(cy - half), w, Mth.ceil(cy + half));
        float bodyRot = servant.yBodyRot, bodyRotO = servant.yBodyRotO, yRot = servant.getYRot(), xRot = servant.getXRot();
        float head = servant.yHeadRot, headO = servant.yHeadRotO;
        try {
            servant.yBodyRot = servant.yBodyRotO = 180 + 24;
            servant.setYRot(180 + 24);
            servant.setXRot(0);
            servant.yHeadRot = servant.yHeadRotO = 180 + 16;
            Quaternionf camera = new Quaternionf();
            Quaternionf pose = new Quaternionf().rotateZ(Mth.PI);
            InventoryScreen.renderEntityInInventory(graphics, faceX, sy, size, new Vector3f(), pose, camera, servant);
        } finally {
            servant.yBodyRot = bodyRot;
            servant.yBodyRotO = bodyRotO;
            servant.setYRot(yRot);
            servant.setXRot(xRot);
            servant.yHeadRot = head;
            servant.yHeadRotO = headO;
            graphics.disableScissor();
        }

        // rims: a bright rule on each edge, and thin accent rules drawn in from opposite sides
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        buf = tess.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float lw = Math.max(1f, h * 0.0045f);
        int rule = (Math.round(255 * fade) << 24) | (bright & 0xFFFFFF);
        rect(buf, m, 0, cy - half - lw, w, cy - half, rule, rule);
        rect(buf, m, 0, cy + half, w, cy + half + lw, rule, rule);
        float reach = Draw.easeOut(Mth.clamp((time - 1) / 7f, 0, 1));
        float gap = lw * 2.6f, thin = Math.max(0.75f, lw * 0.55f);
        int line = (Math.round(230 * fade) << 24) | (accent & 0xFFFFFF);
        rect(buf, m, 0, cy - half - gap - thin, w * 0.46f * reach, cy - half - gap, line, line);
        rect(buf, m, w - w * 0.46f * reach, cy + half + gap, w, cy + half + gap + thin, line, line);
        // the panel divider in front of the close-up
        rect(buf, m, w * 0.4f - thin, cy - half, w * 0.4f, cy + half, line & 0x7FFFFFFF, line & 0x7FFFFFFF);
        BufferUploader.drawWithShader(buf.buildOrThrow());
        RenderSystem.disableBlend();
    }

    private static void rect(BufferBuilder buf, Matrix4f m, float x0, float y0, float x1, float y1, int top, int bottom) {
        buf.addVertex(m, x0, y0, 0).setColor(top);
        buf.addVertex(m, x0, y1, 0).setColor(bottom);
        buf.addVertex(m, x1, y1, 0).setColor(bottom);
        buf.addVertex(m, x1, y0, 0).setColor(top);
    }

    /** A soft elliptical glow as a fan of degenerate quads: bright at the centre, clear at the rim. */
    private static void glow(BufferBuilder buf, Matrix4f m, float cx, float cy, float rx, float ry, int color) {
        int clear = color & 0x00FFFFFF;
        for (int i = 0; i < 32; i++) {
            double a0 = i * Math.PI * 2 / 32, a1 = (i + 1) * Math.PI * 2 / 32;
            buf.addVertex(m, cx, cy, 0).setColor(color);
            buf.addVertex(m, cx + (float) Math.cos(a0) * rx, cy + (float) Math.sin(a0) * ry, 0).setColor(clear);
            buf.addVertex(m, cx + (float) Math.cos(a1) * rx, cy + (float) Math.sin(a1) * ry, 0).setColor(clear);
            buf.addVertex(m, cx, cy, 0).setColor(color);
        }
    }

    private static int mix(int a, int b, float t) {
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF, aa = a >>> 24;
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF, ba = b >>> 24;
        return (Math.round(aa + (ba - aa) * t) << 24) | (Math.round(ar + (br - ar) * t) << 16)
                | (Math.round(ag + (bg - ag) * t) << 8) | Math.round(ab + (bb - ab) * t);
    }

    /** Each cut snaps across the screen as a white-hot line, lingers as a coloured scar and fades. */
    private static void drawCuts(GuiGraphics graphics, float pt) {
        int w = graphics.guiWidth(), h = graphics.guiHeight();
        float reach = (float) Math.hypot(w, h);
        Matrix4f m = graphics.pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (Cuts cut : CUTS) {
            float time = cut.age()[0] + pt;
            RandomSource random = RandomSource.create(cut.seed());
            for (int i = 0; i < cut.count(); i++) {
                float born = i * Math.min(1.6f, cut.life() * 0.35f / cut.count());
                float local = time - born;
                if (local < 0) continue;
                float fade = Mth.clamp(1 - local / (cut.life() - born), 0, 1);
                if (fade <= 0) continue;
                float angle = (cut.angle() + (i == 0 ? 0 : (random.nextFloat() - 0.5f) * 110)) * Mth.DEG_TO_RAD;
                float cx = w * (0.5f + (random.nextFloat() - 0.5f) * 0.36f), cy = h * (0.5f + (random.nextFloat() - 0.5f) * 0.36f);
                // the line draws itself across in about a tick and a half
                float extend = Mth.clamp(local / 1.4f, 0, 1);
                float dx = Mth.cos(angle), dy = Mth.sin(angle);
                float sx = cx - dx * reach * 0.6f, sy = cy - dy * reach * 0.6f;
                float ex = sx + dx * reach * 1.2f * extend, ey = sy + dy * reach * 1.2f * extend;
                float hot = Mth.clamp(1 - local / 3f, 0, 1);
                cutQuad(buf, m, sx, sy, ex, ey, 9 + hot * 10, (Math.round(fade * 0.45f * 255) << 24) | (cut.color() & 0xFFFFFF));
                cutQuad(buf, m, sx, sy, ex, ey, 2.2f + hot * 2.5f, (Math.round(Math.min(1, fade * 1.4f) * 255) << 24) | (cut.core() & 0xFFFFFF));
            }
        }
        BufferUploader.drawWithShader(buf.buildOrThrow());
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    private static void cutQuad(BufferBuilder buf, Matrix4f m, float x0, float y0, float x1, float y1, float width, int color) {
        float len = (float) Math.hypot(x1 - x0, y1 - y0);
        if (len < 1) return;
        float px = -(y1 - y0) / len * width * 0.5f, py = (x1 - x0) / len * width * 0.5f;
        int edge = color & 0x00FFFFFF;
        // soft edges: bright along the centre line, transparent at both sides
        buf.addVertex(m, x0 + px, y0 + py, 0).setColor(edge);
        buf.addVertex(m, x1 + px, y1 + py, 0).setColor(edge);
        buf.addVertex(m, x1, y1, 0).setColor(color);
        buf.addVertex(m, x0, y0, 0).setColor(color);
        buf.addVertex(m, x0, y0, 0).setColor(color);
        buf.addVertex(m, x1, y1, 0).setColor(color);
        buf.addVertex(m, x1 - px, y1 - py, 0).setColor(edge);
        buf.addVertex(m, x0 - px, y0 - py, 0).setColor(edge);
    }

    private static float[] project(@Nullable Vec3 point) {
        if (point == null) return new float[]{0.5f, 0.5f};
        Minecraft mc = Minecraft.getInstance();
        var camera = mc.gameRenderer.getMainCamera();
        Vec3 d = point.subtract(camera.getPosition());
        Vec3 look = new Vec3(camera.getLookVector());
        Vec3 up = new Vec3(camera.getUpVector());
        Vec3 right = look.cross(up);
        double depth = d.dot(look);
        if (depth < 0.5) return new float[]{0.5f, 0.5f};
        double tan = Math.tan(Math.toRadians(mc.options.fov().get()) / 2);
        double aspect = mc.getWindow().getWidth() / (double) Math.max(1, mc.getWindow().getHeight());
        float x = (float) (0.5 + d.dot(right) / depth / (tan * aspect) * 0.5);
        float y = (float) (0.5 + d.dot(up) / depth / tan * 0.5);
        return new float[]{Mth.clamp(x, 0.08f, 0.92f), Mth.clamp(y, 0.08f, 0.92f)};
    }

    private static void applyPost(float pt, float lines, float[] focus) {
        Sky sky = sky(pt);
        float weight = sky == null ? 0 : sky.weight();
        float grade = sky == null ? 0 : weight * sky.strength();
        float ink = 0;
        boolean negative = false;
        if (inkAge >= 0) {
            float time = inkAge + pt;
            // positive frame, negative frame, then a quick release
            negative = time >= inkLife * 0.4f && time < inkLife * 0.75f;
            ink = inkPower * (time < inkLife * 0.75f ? 1 : Mth.clamp((inkLife - time) / (inkLife * 0.25f), 0, 1));
        }
        // older screen-distortion and chromatic cues finally render here, capped so stacked cues stay readable
        float radial = lines * 0.055f + Math.min(VfxManager.getGlobalRadialDistortion(), 1) * 0.035f;
        float aberration = Math.min(VfxManager.getGlobalChromaticAberration(), 1) * 0.004f + lines * 0.0035f + (ink > 0 ? 0.004f : 0);
        float bloom = weight * 0.8f + bloomKick * 0.9f;
        float vignette = weight * 0.42f + VfxManager.getGlobalVignette() * 0.6f;
        float distortion = Math.min(VfxManager.getGlobalDistortion(), 1) * 0.5f + (ink > 0 ? 0.3f : 0);
        boolean grading = GWConfig.PHANTASM_GRADING.get();
        if (!grading) {
            grade = radial = aberration = bloom = vignette = distortion = 0;
        }
        if (ink < 0.01f && grade < 0.01f && radial < 0.001f && aberration < 0.0005f && bloom < 0.01f && vignette < 0.01f && distortion < 0.01f) return;
        PostChain chain = chain();
        if (chain == null) return;
        int tint = sky == null ? 0xFFFFFFFF : sky.horizon();
        float max = Math.max(0.2f, Math.max(r(tint), Math.max(g(tint), b(tint))));
        chain.setUniform("Ink", ink);
        chain.setUniform("InkMode", inkMode);
        chain.setUniform("InkNegative", negative ? 1 : 0);
        chain.setUniform("Grade", Mth.clamp(grade, 0, 1));
        chain.setUniform("GradeR", r(tint) / max);
        chain.setUniform("GradeG", g(tint) / max);
        chain.setUniform("GradeB", b(tint) / max);
        chain.setUniform("Radial", radial);
        chain.setUniform("CenterX", focus[0]);
        chain.setUniform("CenterY", focus[1]);
        chain.setUniform("Aberration", aberration);
        chain.setUniform("Vignette", Mth.clamp(vignette, 0, 0.9f));
        chain.setUniform("Bloom", Mth.clamp(bloom, 0, 1.6f));
        chain.setUniform("DistortionStrength", distortion);
        chain.setUniform("DistortionScale", 64.0f);
        chain.setUniform("Time", clientTicks + pt);
        chain.setUniform("HDRExposure", 1.0f);
        chain.setUniform("HDRWhitePoint", 2.2f);
        chain.setUniform("TemporalAA", 0.3f);
        chain.setUniform("MotionVectorScale", 1.0f);
        chain.process(Minecraft.getInstance().getTimer().getGameTimeDeltaTicks());
        Minecraft.getInstance().getMainRenderTarget().bindWrite(false);
    }

    @Nullable
    private static PostChain chain() {
        if (postFailed) return null;
        Minecraft mc = Minecraft.getInstance();
        var target = mc.getMainRenderTarget();
        try {
            if (post == null) {
                post = new PostChain(mc.getTextureManager(), mc.getResourceManager(), target, GrailWar.id("shaders/post/phantasm.json"));
                postWidth = -1;
            }
            if (postWidth != target.width || postHeight != target.height) {
                post.resize(target.width, target.height);
                postWidth = target.width;
                postHeight = target.height;
            }
            return post;
        } catch (Exception ex) {
            LogUtils.getLogger().warn("Grail War: Noble Phantasm post shader unavailable", ex);
            postFailed = true;
            post = null;
            return null;
        }
    }

    private static void drawSpeedlines(GuiGraphics graphics, float power, int color, float[] focus) {
        int w = graphics.guiWidth(), h = graphics.guiHeight();
        float cx = focus[0] * w, cy = (1 - focus[1]) * h;
        float reach = (float) Math.hypot(w, h);
        RandomSource random = RandomSource.create(clientTicks * 341873128712L);
        Matrix4f m = graphics.pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        int count = 54 + (int) (power * 36);
        int rgb = color & 0xFFFFFF;
        for (int i = 0; i < count; i++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            float inner = reach * (0.18f + random.nextFloat() * 0.26f) * (1.15f - Math.min(1, power) * 0.25f);
            float width = (1.2f + random.nextFloat() * 4.2f) * (0.6f + power * 0.5f);
            float ca = Mth.cos(angle), sa = Mth.sin(angle);
            float ox = cx + ca * reach, oy = cy + sa * reach;
            float ix = cx + ca * inner, iy = cy + sa * inner;
            float px = -sa * width, py = ca * width;
            int outer = (Mth.clamp((int) (power * (120 + random.nextInt(110))), 0, 235) << 24) | rgb;
            buf.addVertex(m, ox + px, oy + py, 0).setColor(outer);
            buf.addVertex(m, ox - px, oy - py, 0).setColor(outer);
            buf.addVertex(m, ix, iy, 0).setColor(rgb);
        }
        BufferUploader.drawWithShader(buf.buildOrThrow());
        RenderSystem.disableBlend();
    }
}
