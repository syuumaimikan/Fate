package com.grailwar.vfx;

import com.grailwar.net.VfxPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Fluent server-side builder for client visual effects. */
public final class Vfx {
    public static final int P_GLOW = 0, P_SPARK = 1, P_EMBER = 2, P_SMOKE = 3, P_RING = 4, P_PETAL = 5, P_FEATHER = 6,
            P_RUNE = 7, P_SHARD = 8, P_FLAME = 9, P_WIND = 10, P_SLASH = 11;
    public static final int TEX_SUMMON = 0, TEX_CASTER = 1, TEX_RUNE = 2, TEX_BLOOD = 3, TEX_GATE = 4;

    private final VfxKind kind;
    private Vec3 pos;
    private Vec3 dir = new Vec3(0, 1, 0);
    private float a, b, c, d;
    private int color = 0xFFFFFFFF, color2 = 0xFFFFFFFF, duration = 20, entity = -1, variant;
    private String text = "";
    private double range = 96;

    private Vfx(VfxKind kind, Vec3 pos) {
        this.kind = kind;
        this.pos = pos;
    }

    public static Vfx of(VfxKind kind, Vec3 pos) {
        return new Vfx(kind, pos);
    }

    public Vfx pos(Vec3 p) {
        pos = p;
        return this;
    }

    public Vfx dir(Vec3 v) {
        dir = v;
        return this;
    }

    public Vfx a(float v) {
        a = v;
        return this;
    }

    public Vfx b(float v) {
        b = v;
        return this;
    }

    public Vfx c(float v) {
        c = v;
        return this;
    }

    public Vfx d(float v) {
        d = v;
        return this;
    }

    public Vfx color(int argb) {
        color = argb;
        return this;
    }

    public Vfx color2(int argb) {
        color2 = argb;
        return this;
    }

    public Vfx colors(int c1, int c2) {
        color = c1;
        color2 = c2;
        return this;
    }

    public Vfx life(int ticks) {
        duration = ticks;
        return this;
    }

    public Vfx follow(Entity e) {
        entity = e.getId();
        return this;
    }

    public Vfx entity(int id) {
        entity = id;
        return this;
    }

    public Vfx variant(int v) {
        variant = v;
        return this;
    }

    public Vfx text(String t) {
        text = t;
        return this;
    }

    public Vfx range(double r) {
        range = r;
        return this;
    }

    public VfxPayload payload() {
        return new VfxPayload(kind.ordinal(), pos.x, pos.y, pos.z, (float) dir.x, (float) dir.y, (float) dir.z, a, b, c, d,
                color, color2, duration, entity, variant, text);
    }

    public void send(Level level) {
        if (level instanceof ServerLevel sl) {
            PacketDistributor.sendToPlayersNear(sl, null, pos.x, pos.y, pos.z, range, payload());
        }
    }

    // ------------------------------------------------------------------ shorthands
    public static void circle(Level l, Vec3 p, Vec3 normal, float radius, int color, int life, int tex, float spin) {
        of(VfxKind.CIRCLE, p).dir(normal).a(radius).b(spin).d(6).color(color).color2(color).life(life).variant(tex).send(l);
    }

    public static void shockwave(Level l, Vec3 p, float radius, int color, int life, boolean debris) {
        of(VfxKind.SHOCKWAVE, p).a(radius).b(1f).color(color).life(life).variant(debris ? 1 : 0).send(l);
    }

    public static void burst(Level l, Vec3 p, int particle, int count, float speed, float size, int color, int life) {
        of(VfxKind.BURST, p).a(speed).b(count).c(size).color(color).life(life).variant(particle).send(l);
    }

    public static void shake(Level l, Vec3 p, float intensity, float range, int life) {
        of(VfxKind.SHAKE, p).a(intensity).b(range).life(life).range(range + 16).send(l);
    }

    public static void flash(Level l, Vec3 p, float intensity, float range, int color, int life) {
        of(VfxKind.FLASH, p).a(intensity).b(range).color(color).life(life).range(range + 16).send(l);
    }

    public static void flare(Level l, Vec3 p, float size, int color, int life) {
        of(VfxKind.FLARE, p).a(size).color(color).life(life).send(l);
    }

    /** A crescent slash. Plane is defined by its normal; startDeg rotates the arc within the plane. */
    public static void slash(Level l, Vec3 p, Vec3 normal, float radius, float arc, float startDeg, int color, int core, int life) {
        of(VfxKind.SLASH, p).dir(normal).a(radius).b(arc).c(startDeg).d(0.35f * radius).colors(color, core).life(life).send(l);
    }

    public static void npTitle(Level l, Vec3 p, String key, int color, int color2, int life) {
        of(VfxKind.NP_TITLE, p).text(key).b(64).colors(color, color2).life(life).range(64).send(l);
        of(VfxKind.CINEMATIC, p).b(64).life(life).range(64).send(l);
    }

    private Vfx() {
        this(VfxKind.FLARE, Vec3.ZERO);
    }
}
