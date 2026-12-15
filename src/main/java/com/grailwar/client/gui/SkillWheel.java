package com.grailwar.client.gui;

import com.grailwar.GrailWar;
import com.grailwar.client.Keys;
import com.grailwar.client.PossessionClient;
import com.grailwar.core.ServantType;
import com.grailwar.magus.MagusManager;
import com.grailwar.magus.Spell;
import com.grailwar.master.MasterData;
import com.grailwar.net.GWNetwork;
import com.grailwar.registry.GWAttachments;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculatePlayerTurnEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The wheel: hold a key and everything that can be worked stands in a ring about the crosshair. The mouse leans towards
 * one, letting go takes it. One wheel holds the Master's own crafts, the other the Servant's techniques. The world goes
 * on meanwhile, and so do the Master's feet; only the view stands still.
 */
@EventBusSubscriber(modid = GrailWar.MODID, value = Dist.CLIENT)
public final class SkillWheel {
    public enum Mode { CRAFTS, SERVANT }

    /** One wedge. {@code cost} is what it takes (mana, or the Noble Phantasm gauge), {@code left} ticks until it is ready. */
    private record Entry(ResourceLocation icon, Component name, Component kind, Component desc, int color, Component cost, boolean payable,
                         int left, int max, boolean current, int id) {}

    private static final ResourceLocation RUNES = GrailWar.id("textures/vfx/circle_rune.png");
    private static final ResourceLocation SEAL = GrailWar.id("textures/vfx/circle_caster.png");
    private static final ResourceLocation GLOW = GrailWar.id("textures/vfx/glow.png");
    private static final int PAGE = 12;
    private static final float DEAD = 13, REACH = 62;
    private static final Set<ResourceLocation> SMOOTHED = new HashSet<>();

    @Nullable private static Mode mode;
    private static List<Entry> entries = List.of();
    private static int page, hover = -1;
    private static final float[] swell = new float[PAGE];
    private static float px, py, shown;
    private static double lastX, lastY;
    private static boolean freshMouse;
    private static long openedAt, lastFrame, flashAt = -10000;
    private static int flashIndex = -1;
    /** The key that opened the wheel has to come up before it opens again (after a cancel). */
    private static boolean waitRelease;
    private static boolean held;

    private SkillWheel() {}

    public static boolean isOpen() {
        return mode != null;
    }

    private static KeyMapping key(Mode m) {
        return m == Mode.CRAFTS ? Keys.WHEEL : Keys.ARTS;
    }

    // ================================================================== input
    /** Runs before vanilla reads its keys, so a number pressed over the wheel picks a wedge and not a hotbar slot. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void tick(ClientTickEvent.Pre e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            mode = null;
            return;
        }
        if (mode == null) {
            boolean crafts = Keys.WHEEL.isDown(), arts = Keys.ARTS.isDown();
            if (!crafts && !arts) waitRelease = false;
            if (waitRelease || mc.screen != null || mc.player.isSpectator()) return;
            if (arts) open(Mode.SERVANT);
            else if (crafts) open(Mode.CRAFTS);
            return;
        }
        if (mc.screen != null || !mc.isWindowActive() && !held) {
            cancel();
            return;
        }
        refresh();
        if (entries.isEmpty()) {
            cancel();
            return;
        }
        for (int i = 0; i < 9; i++) {
            boolean pressed = false;
            while (mc.options.keyHotbarSlots[i].consumeClick()) pressed = true;
            if (pressed && i < visible()) {
                setHover(i);
                commit(false);
                return;
            }
        }
        boolean attack = false, use = false;
        while (mc.options.keyAttack.consumeClick()) attack = true;
        while (mc.options.keyUse.consumeClick()) use = true;
        while (mc.options.keyPickItem.consumeClick()) use = true;
        if (use) {
            cancel();
        } else if (attack && hover >= 0) {
            commit(true);
        } else if (!held && !key(mode).isDown()) {
            commit(false);
        }
    }

    /** Opens the wheel if there is anything to put on it. */
    public static boolean open(Mode m) {
        Minecraft mc = Minecraft.getInstance();
        mode = m;
        page = 0;
        hover = -1;
        refresh();
        if (entries.isEmpty()) {
            mode = null;
            waitRelease = true;
            if (mc.player != null) mc.player.displayClientMessage(Component.translatable(m == Mode.CRAFTS ? "grailwar.wheel.no_crafts"
                    : mc.player.getData(GWAttachments.MASTER).hasServant() ? "grailwar.msg.not_materialized" : "grailwar.msg.no_servant")
                    .withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        for (int i = 0; i < entries.size(); i++) if (entries.get(i).current) page = i / PAGE;
        java.util.Arrays.fill(swell, 0);
        px = py = 0;
        freshMouse = true;
        openedAt = lastFrame = Util.getMillis();
        flashIndex = -1;
        sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.5f, 1.5f);
        return true;
    }

    public static void cancel() {
        mode = null;
        held = false;
        waitRelease = true;
    }

    /** Takes the highlighted wedge. {@code atOnce}: a craft is not only made ready but worked on the spot. */
    private static void commit(boolean atOnce) {
        Minecraft mc = Minecraft.getInstance();
        int at = page * PAGE + hover;
        Mode m = mode;
        if (hover >= 0 && at < entries.size() && mc.player != null) {
            Entry en = entries.get(at);
            if (m == Mode.CRAFTS) {
                PacketDistributor.sendToServer(new GWNetwork.SelectSpell(en.id));
                mc.player.getData(GWAttachments.MASTER).setSelectedSpell(en.id);
                if (atOnce) PacketDistributor.sendToServer(new GWNetwork.CastSpell(en.id, mc.player.isShiftKeyDown()));
            } else {
                int aimed = PossessionClient.possessed() != null ? PossessionClient.lockTarget() : Keys.lookTarget(mc.player);
                PacketDistributor.sendToServer(new GWNetwork.ServantCommand(en.id, aimed));
            }
            flashIndex = hover;
            flashAt = Util.getMillis();
            sound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.9f, 1.25f);
        }
        mode = null;
        held = false;
        waitRelease = true;
    }

    /** Dev tooling (autotest): holds the wheel open and leans towards wedge {@code i}; {@link #devRelease} lets go. */
    public static void devHold(Mode m, int i) {
        if (mode != m) open(m);
        held = true;
        if (i >= 0 && visible() > 0) {
            double a = Math.PI * 2 * i / visible() - Math.PI / 2;
            px = (float) Math.cos(a) * REACH * 0.8f;
            py = (float) Math.sin(a) * REACH * 0.8f;
            freshMouse = true;
            setHover(i);
        }
    }

    public static void devRelease() {
        if (mode != null) commit(false);
    }

    public static int devCount() {
        return entries.size();
    }

    private static int visible() {
        return Math.min(PAGE, entries.size() - page * PAGE);
    }

    private static int pages() {
        return (entries.size() + PAGE - 1) / PAGE;
    }

    private static void setHover(int i) {
        if (hover == i) return;
        hover = i;
        if (i >= 0) sound(SoundEvents.NOTE_BLOCK_HAT.value(), 0.35f, 1.1f + i * 0.05f);
    }

    private static void sound(net.minecraft.sounds.SoundEvent s, float volume, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(s, pitch, volume));
    }

    /** The mouse turns the wheel, not the head. */
    @SubscribeEvent
    public static void turn(CalculatePlayerTurnEvent e) {
        if (mode != null) e.setMouseSensitivity(-1 / 3.0);
    }

    @SubscribeEvent
    public static void scroll(InputEvent.MouseScrollingEvent e) {
        if (mode == null) return;
        e.setCanceled(true);
        int step = e.getScrollDeltaY() > 0 ? -1 : e.getScrollDeltaY() < 0 ? 1 : 0;
        if (step == 0 || entries.isEmpty()) return;
        int n = entries.size(), at = hover < 0 ? current() : page * PAGE + hover;
        at = Math.floorMod(at + step, n);
        page = at / PAGE;
        double a = Math.PI * 2 * (at % PAGE) / visible() - Math.PI / 2;
        px = (float) Math.cos(a) * REACH * 0.8f;
        py = (float) Math.sin(a) * REACH * 0.8f;
        setHover(at % PAGE);
    }

    private static int current() {
        for (int i = 0; i < entries.size(); i++) if (entries.get(i).current) return i;
        return -1;
    }

    @SubscribeEvent
    public static void interaction(InputEvent.InteractionKeyMappingTriggered e) {
        if (mode != null) {
            e.setCanceled(true);
            e.setSwingHand(false);
        }
    }

    @SubscribeEvent
    public static void hideCrosshair(RenderGuiLayerEvent.Pre e) {
        if (mode != null && e.getName().equals(VanillaGuiLayers.CROSSHAIR)) e.setCanceled(true);
    }

    // ================================================================== what is on it
    private static void refresh() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mode == null) return;
        MasterData md = mc.player.getData(GWAttachments.MASTER);
        long elapsed = Math.max(0, Util.getMillis() / 50 - md.clientSyncTick);
        List<Entry> out = new ArrayList<>();
        if (mode == Mode.CRAFTS) {
            Spell sel = MagusManager.selected(md);
            for (Spell s : MagusManager.known(md)) {
                int left = (int) Math.max(0, md.spellCooldown(s) - elapsed);
                out.add(new Entry(GrailWar.id("textures/gui/spell/" + s.id + ".png"), s.displayName(),
                        Component.translatable("grailwar.magus.kind." + s.kind.name().toLowerCase(java.util.Locale.ROOT)), s.description(), s.color,
                        Component.translatable("grailwar.magus.hud.mana_cost", s.mana), md.mana() >= s.mana || mc.player.isCreative(),
                        left, Math.max(1, s.cooldown), s == sel, s.ordinal()));
            }
        } else if (md.hasServant() && md.servant() != null && md.clientServantEntity >= 0 && !md.isSpirit()) {
            ServantType type = md.servant();
            for (int i = 0; i < md.clientSkillCd.length; i++) {
                int lang = md.clientSkillLang[i];
                int left = (int) Math.max(0, md.clientSkillCd[i] - elapsed);
                out.add(new Entry(GrailWar.id("textures/gui/skill/" + type.id + "_" + lang + ".png"),
                        Component.translatable("grailwar.skill." + type.id + "." + lang), Component.translatable("grailwar.wheel.skill"),
                        Component.translatable("grailwar.skill." + type.id + "." + lang + ".desc"), type.color,
                        Component.translatable("grailwar.wheel.cooldown", String.format("%.0f", md.clientSkillMax[i] / 20f)), true,
                        left, Math.max(1, md.clientSkillMax[i]), false, GWNetwork.ServantCommand.SKILL_SLOT + i));
            }
            if (!out.isEmpty()) {
                out.add(new Entry(GrailWar.id("textures/gui/skill/" + type.id + "_np.png"), type.npName(), Component.translatable(
                        type.usesChargedTechnique() ? "grailwar.grimoire.charge_art" : "grailwar.hud.np"),
                        Component.translatable("grailwar.np." + type.id + ".desc"), 0xFFFFD34D,
                        Component.translatable("grailwar.wheel.gauge", 100), md.clientServantNp >= 100, 0, 1, false,
                        GWNetwork.ServantCommand.NOBLE_PHANTASM));
            }
        }
        entries = out;
        if (page >= Math.max(1, pages())) page = 0;
        if (hover >= visible()) hover = -1;
    }

    // ================================================================== drawing
    public static void render(GuiGraphics g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        long now = Util.getMillis();
        float sec = Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        boolean open = mode != null;
        shown = Mth.clamp(shown + (open ? sec / 0.16f : -sec / 0.14f), 0, 1);
        if (shown <= 0 || entries.isEmpty() || mc.options.hideGui) return;
        if (open) pointer(mc);

        float cx = g.guiWidth() / 2f, cy = g.guiHeight() / 2f - 6;
        float outer = Math.min(96, g.guiHeight() / 2f - 24), inner = outer * 0.5f;
        float ease = open ? back(shown) : shown * shown;
        float alpha = open ? Math.min(1, shown * 1.6f) : shown;
        int n = visible();
        float time = (now % 1000000L) / 1000f;

        g.fill(0, 0, g.guiWidth(), g.guiHeight(), (int) (alpha * 0x62) << 24 | 0x05030A);
        Entry lit = hover >= 0 && page * PAGE + hover < entries.size() ? entries.get(page * PAGE + hover) : null;
        Entry cur = current() >= 0 ? entries.get(current()) : null;
        Entry told = lit != null ? lit : cur;
        int tint = told != null ? bright(told.color) : 0xFFFFFF;

        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(cx, cy, 0);
        pose.scale(0.55f + 0.45f * ease, 0.55f + 0.45f * ease, 1);
        disc(pose, SEAL, outer * 1.34f, time * 4, tint, 0.20f * alpha);
        disc(pose, RUNES, inner * 1.02f, -time * 14, tint, 0.42f * alpha);

        // the hub is shaded so the words over it read against any ground
        Matrix4f hub = pose.last().pose();
        band(hub, 0, Math.PI * 2, 0.01f, inner * 0.8f, 0, argb(0x07050C, 0.72f * alpha), argb(0x07050C, 0.66f * alpha), 64);
        band(hub, 0, Math.PI * 2, inner * 0.8f, inner, 0, argb(0x07050C, 0.66f * alpha), argb(0x07050C, 0.30f * alpha), 64);

        float turn = (1 - shown) * -0.5f;
        for (int i = 0; i < n; i++) {
            float want = i == hover && open ? 1 : 0;
            swell[i] += (want - swell[i]) * Math.min(1, sec * 18);
            wedge(pose, entries.get(page * PAGE + i), i, n, inner, outer, turn, alpha, now);
        }
        ringLine(pose, inner - 1.5f, 1.1f, tint, 0.75f * alpha);
        ringLine(pose, inner - 5, 0.5f, tint, 0.35f * alpha);
        ringLine(pose, outer + 8, 0.6f, tint, 0.30f * alpha);
        for (int i = 0; i < n; i++) icon(g, pose, entries.get(page * PAGE + i), i, n, inner, outer, turn, alpha);
        if (open) needle(pose, inner, tint, alpha);
        pose.popPose();

        if (told != null && alpha > 0.35f) words(g, mc.font, told, lit != null, cx, cy, inner, outer, alpha);
        if (open && pages() > 1) {
            for (int i = 0; i < pages(); i++) {
                int dx = (int) (cx - pages() * 4 + i * 8), dy = (int) (cy - outer - 15);
                g.fill(dx, dy, dx + 4, dy + 4, i == page ? 0xFFFFFFFF : 0x80808080);
            }
        }
    }

    /** Reads how far the mouse has leaned since the last frame: a point that cannot leave the wheel. */
    private static void pointer(Minecraft mc) {
        double x = mc.mouseHandler.xpos(), y = mc.mouseHandler.ypos();
        if (!freshMouse && !held) {
            double k = 1 / mc.getWindow().getGuiScale();
            px += (float) ((x - lastX) * k);
            py += (float) ((y - lastY) * k);
            float r = Mth.sqrt(px * px + py * py);
            if (r > REACH) {
                px *= REACH / r;
                py *= REACH / r;
            }
            if (x != lastX || y != lastY) {
                int n = visible();
                if (r < DEAD) setHover(-1);
                else setHover(Math.floorMod(Math.round((float) ((Math.atan2(py, px) + Math.PI / 2) / (Math.PI * 2) * n)), n));
            }
        }
        freshMouse = false;
        lastX = x;
        lastY = y;
    }

    private static void wedge(PoseStack pose, Entry en, int i, int n, float inner, float outer, float turn, float alpha, long now) {
        float s = swell[i];
        double step = Math.PI * 2 / n, mid = step * i - Math.PI / 2 + turn;
        float gap = n == 1 ? 0 : 0.9f;
        double a0 = mid - step / 2, a1 = mid + step / 2;
        float in = inner + 1.5f, out = outer + s * 7;
        int c = bright(en.color);
        boolean ready = en.left <= 0 && en.payable;
        int low = mix(0x0B0912, c, 0.08f + 0.20f * s), high = mix(0x16121F, c, (ready ? 0.26f : 0.10f) + 0.36f * s);
        sector(pose, a0, a1, in, out, gap, argb(low, (0.78f + 0.14f * s) * alpha), argb(high, (0.78f + 0.14f * s) * alpha));
        if (en.left > 0) {
            // the wait runs down round the wedge like the hand of a clock
            double f = Mth.clamp(en.left / (float) en.max, 0, 1);
            sector(pose, a0, a0 + (a1 - a0) * f, in, out, gap, argb(0x000000, 0.55f * alpha), argb(0x000000, 0.62f * alpha));
        }
        int rim = en.payable ? mix(c, 0xFFFFFF, 0.35f * s) : 0xB03040;
        float ra = (ready ? 0.75f : 0.35f) + 0.25f * s;
        sector(pose, a0, a1, out - 1.1f - s * 0.6f, out, gap, argb(rim, ra * alpha), argb(rim, ra * alpha));
        if (en.current) sector(pose, a0, a1, in, in + 1.6f, gap, argb(0xFFFFFF, 0.9f * alpha), argb(c, 0.9f * alpha));
        if (s > 0.02f) sector(pose, a0, a1, out, out + 7 * s, gap, argb(c, 0.34f * s * alpha), argb(c, 0));
        float flash = flashIndex == i ? 1 - (now - flashAt) / 260f : 0;
        if (flash > 0) sector(pose, a0, a1, in, out, gap, argb(0xFFFFFF, 0.75f * flash), argb(c, 0.75f * flash));
    }

    private static void icon(GuiGraphics g, PoseStack pose, Entry en, int i, int n, float inner, float outer, float turn, float alpha) {
        float s = swell[i];
        double mid = Math.PI * 2 * i / n - Math.PI / 2 + turn;
        float r = (inner + outer) / 2 + s * 4;
        float x = (float) Math.cos(mid) * r, y = (float) Math.sin(mid) * r;
        float size = Math.min(26, (float) (Math.PI * 2 * r / n) * 0.72f) * (1 + 0.22f * s);
        boolean ready = en.left <= 0 && en.payable;
        smooth(en.icon);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        float v = ready ? 1 : 0.42f;
        RenderSystem.setShaderColor(v, v, v, alpha * (ready ? 1 : 0.8f));
        quad(pose, en.icon, x - size / 2, y - size / 2, size, size);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        Font font = Minecraft.getInstance().font;
        if (en.left > 0) {
            String t = en.left >= 200 ? String.valueOf((int) Math.ceil(en.left / 20f)) : String.format("%.1f", en.left / 20f);
            text(g, font, t, x, y - 4, 1, 0xFFFFFF, alpha);
        }
        if (i < 9) {
            float nr = outer - 6 + s * 7;
            text(g, font, String.valueOf(i + 1), (float) Math.cos(mid) * nr, (float) Math.sin(mid) * nr - 2.5f, 0.62f, ready ? 0xE8E0D0 : 0x8A8590, alpha * 0.85f);
        }
    }

    /** Name, kind and price at the hub; what it does underneath the ring. */
    private static void words(GuiGraphics g, Font font, Entry en, boolean lit, float cx, float cy, float inner, float outer, float alpha) {
        int c = bright(en.color);
        float fit = inner * 1.62f;
        float k = 0.9f;
        List<FormattedCharSequence> name = font.split(en.name.copy().withStyle(s -> s.withBold(false)), (int) (fit / k));
        if (name.size() > 3) {
            k = 0.7f;
            name = font.split(en.name, (int) (fit / k));
        }
        int lines = Math.min(3, name.size());
        float h = 7 + lines * 10 * k + 8;
        float y = cy - h / 2 - 1;
        text(g, font, en.kind, cx, y, 0.62f, mix(c, 0xFFFFFF, 0.25f), alpha * 0.9f);
        y += 7.5f;
        for (int i = 0; i < lines; i++) {
            line(g, font, name.get(i), cx, y, k, lit ? 0xFFFFFF : 0xD8D2E0, alpha);
            y += 10 * k;
        }
        y += 1;
        Component cost = en.left > 0 ? Component.translatable("grailwar.wheel.wait", String.format("%.1f", en.left / 20f)) : en.cost;
        text(g, font, cost, cx, y, 0.72f, en.left > 0 ? 0xA8A4B0 : en.payable ? 0xA8D8FF : 0xFF6070, alpha);

        int w = Math.min(g.guiWidth() - 24, 290);
        List<FormattedCharSequence> desc = font.split(en.desc, (int) (w / 0.8f));
        float dy = Math.min(cy + outer + 12, g.guiHeight() - 27);
        int dl = Math.min(2, desc.size());
        int widest = 0;
        for (int i = 0; i < dl; i++) widest = Math.max(widest, font.width(desc.get(i)));
        Component hint = Component.translatable(mode == Mode.SERVANT ? "grailwar.wheel.hint.servant" : "grailwar.wheel.hint.crafts");
        int hw = (int) Math.max(widest * 0.4f, font.width(hint) * 0.3f) + 6;
        g.fill((int) cx - hw, (int) dy - 3, (int) cx + hw, (int) (dy + dl * 8.5f + 8), (int) (alpha * 0xB4) << 24);
        g.fill((int) cx - hw, (int) dy - 3, (int) cx + hw, (int) dy - 2, argb(c, 0.8f * alpha));
        for (int i = 0; i < dl; i++) line(g, font, desc.get(i), cx, dy + i * 8.5f, 0.8f, 0xE6E0EC, alpha);
        if (mode != null) text(g, font, hint, cx, dy + dl * 8.5f + 1, 0.6f, 0xA8A2B4, alpha * 0.9f);
    }

    /** The pointer: a spark on a short thread from the hub. */
    private static void needle(PoseStack pose, float inner, int tint, float alpha) {
        float r = Mth.sqrt(px * px + py * py);
        if (r < 1) return;
        float k = Math.min(r, inner - 7) / r, x = px * k, y = py * k;
        double a = Math.atan2(y, x);
        Matrix4f m = pose.last().pose();
        BufferBuilder b = begin(VertexFormat.Mode.TRIANGLES);
        float ex = (float) Math.cos(a), ey = (float) Math.sin(a), tip = inner - 4;
        float sx = -ey * 4.2f, sy = ex * 4.2f;
        float fade = Mth.clamp((r - 4) / 12, 0, 1) * alpha;
        b.addVertex(m, ex * tip, ey * tip, 0).setColor(argb(0xFFFFFF, fade));
        b.addVertex(m, ex * (tip - 6) + sx, ey * (tip - 6) + sy, 0).setColor(argb(tint, fade * 0.9f));
        b.addVertex(m, ex * (tip - 6) - sx, ey * (tip - 6) - sy, 0).setColor(argb(tint, fade * 0.9f));
        end(b);
        RenderSystem.setShaderColor(((tint >> 16) & 255) / 255f, ((tint >> 8) & 255) / 255f, (tint & 255) / 255f, fade * 0.8f);
        additive();
        quad(pose, GLOW, ex * (tip - 3) - 7, ey * (tip - 3) - 7, 14, 14);
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    // ------------------------------------------------------------------ primitives
    /** A slice of a ring. The straight sides keep an even gap between neighbours, and the edges are feathered. */
    private static void sector(PoseStack pose, double a0, double a1, float r0, float r1, float gap, int c0, int c1) {
        if (a1 - a0 < 1e-3) return;
        Matrix4f m = pose.last().pose();
        int seg = Math.max(2, (int) Math.ceil((a1 - a0) * 24));
        band(m, a0, a1, r0, r1, gap, c0, c1, seg);
        band(m, a0, a1, r1, r1 + 0.5f, gap, c1, c1 & 0xFFFFFF, seg);
        band(m, a0, a1, r0 - 0.5f, r0, gap, c0 & 0xFFFFFF, c0, seg);
    }

    private static void band(Matrix4f m, double a0, double a1, float r0, float r1, float gap, int c0, int c1, int seg) {
        BufferBuilder b = begin(VertexFormat.Mode.TRIANGLE_STRIP);
        double g0 = gap / r0, g1 = gap / r1;
        for (int i = 0; i <= seg; i++) {
            double t = i / (double) seg;
            double in = Mth.lerp(t, a0 + g0, a1 - g0), out = Mth.lerp(t, a0 + g1, a1 - g1);
            b.addVertex(m, (float) Math.cos(out) * r1, (float) Math.sin(out) * r1, 0).setColor(c1);
            b.addVertex(m, (float) Math.cos(in) * r0, (float) Math.sin(in) * r0, 0).setColor(c0);
        }
        end(b);
    }

    private static void ringLine(PoseStack pose, float r, float w, int rgb, float alpha) {
        int c = argb(rgb, alpha);
        band(pose.last().pose(), 0, Math.PI * 2, r - w / 2, r + w / 2, 0, c, c, 96);
    }

    private static void disc(PoseStack pose, ResourceLocation tex, float r, float degrees, int rgb, float alpha) {
        smooth(tex);
        pose.pushPose();
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(degrees));
        additive();
        RenderSystem.setShaderColor(((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f, alpha);
        quad(pose, tex, -r, -r, r * 2, r * 2);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.defaultBlendFunc();
        pose.popPose();
    }

    private static void additive() {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA, com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
    }

    private static void quad(PoseStack pose, ResourceLocation tex, float x, float y, float w, float h) {
        RenderSystem.setShaderTexture(0, tex);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.disableCull();
        Matrix4f m = pose.last().pose();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        b.addVertex(m, x, y, 0).setUv(0, 0);
        b.addVertex(m, x, y + h, 0).setUv(0, 1);
        b.addVertex(m, x + w, y + h, 0).setUv(1, 1);
        b.addVertex(m, x + w, y, 0).setUv(1, 0);
        BufferUploader.drawWithShader(b.buildOrThrow());
    }

    private static BufferBuilder begin(VertexFormat.Mode vm) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        return Tesselator.getInstance().begin(vm, DefaultVertexFormat.POSITION_COLOR);
    }

    private static void end(BufferBuilder b) {
        BufferUploader.drawWithShader(b.buildOrThrow());
    }

    /** Icons are drawn smaller than they are painted: let the card blend the texels. */
    static void smooth(ResourceLocation tex) {
        if (SMOOTHED.add(tex)) Minecraft.getInstance().getTextureManager().getTexture(tex).setFilter(true, false);
    }

    private static void text(GuiGraphics g, Font font, String s, float cx, float y, float k, int rgb, float alpha) {
        line(g, font, Component.literal(s).getVisualOrderText(), cx, y, k, rgb, alpha);
    }

    private static void text(GuiGraphics g, Font font, Component s, float cx, float y, float k, int rgb, float alpha) {
        line(g, font, s.getVisualOrderText(), cx, y, k, rgb, alpha);
    }

    private static void line(GuiGraphics g, Font font, FormattedCharSequence s, float cx, float y, float k, int rgb, float alpha) {
        int a = (int) (Mth.clamp(alpha, 0, 1) * 255);
        if (a < 6) return; // the font treats a nearly invisible colour as opaque
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(cx - font.width(s) * k / 2, y, 0);
        pose.scale(k, k, 1);
        g.drawString(font, s, 0, 0, a << 24 | rgb & 0xFFFFFF, true);
        g.flush();
        pose.popPose();
    }

    private static int argb(int rgb, float a) {
        return (int) (Mth.clamp(a, 0, 1) * 255) << 24 | rgb & 0xFFFFFF;
    }

    private static int mix(int a, int b, float t) {
        return HudOverlay.lerpColor(a | 0xFF000000, b | 0xFF000000, t) & 0xFFFFFF;
    }

    /** Crafts done in black still have to read against a dark ring. */
    private static int bright(int rgb) {
        int r = rgb >> 16 & 255, gr = rgb >> 8 & 255, b = rgb & 255, top = Math.max(1, Math.max(r, Math.max(gr, b)));
        if (top >= 190) return rgb & 0xFFFFFF;
        float k = 190f / top * 0.82f;
        return Math.min(255, (int) (r * k) + 34) << 16 | Math.min(255, (int) (gr * k) + 34) << 8 | Math.min(255, (int) (b * k) + 34);
    }

    private static float back(float t) {
        float u = t - 1;
        return 1 + 2.4f * u * u * u + 1.4f * u * u;
    }
}
