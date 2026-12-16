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
            P_RUNE = 7, P_SHARD = 8, P_FLAME = 9, P_WIND = 10, P_SLASH = 11,
            P_MAGIC_RUNE_3D = 12, P_REALITY_TEAR = 13, P_DIVINE_LIGHT = 14, P_CURSED_MUD = 15,
            P_HOLY_FEATHER = 16, P_CHAIN_LINK = 17, P_SWORD_RIBBON = 18, P_BLOOD_ROSE = 19,
            P_STAR_FRAGMENT = 20, P_VOID_PARTICLE = 21,
            P_LENS_FLARE = 22, P_PRISMATIC_DUST = 23, P_MANA_RIPPLE = 24, P_COMMAND_SEAL = 25,
            P_NP_CHARGE = 26, P_REALITY_MARBLE_FIELD = 27, P_TIME_DILATION = 28, P_CHROMATIC_SPLIT = 29;
    public static final int TEX_SUMMON = 0, TEX_CASTER = 1, TEX_RUNE = 2, TEX_BLOOD = 3, TEX_GATE = 4;

    // Screen effect parameters (packed into existing fields)
    private float screenShake = 0, timeScale = 1, chromaticAberration = 0, vignetteStrength = 0;
    private float radialDistortion = 0, directionalDistortion = 0, distortionCenterX = 0.5f, distortionCenterY = 0.5f;
    private float hitPause = 0, screenFlash = 0, numberPopup = 0;
    private int soundLayer = 0; // 0=none 1=impact 2=whoosh 3=magic 4=divine 5=explosion 6=clash

    private final VfxKind kind;
    private Vec3 pos;
    private Vec3 dir = new Vec3(0, 1, 0);
    private float a, b, c, d;
    private int color = 0xFFFFFFFF, color2 = 0xFFFFFFFF, duration = 20, entity = -1, variant;
    private String text = "";
    private double range = 96;

    /** Size multiplier for every effect sent while a Noble Phantasm is being performed (server thread only). */
    private static float npScale = 1f;

    /** The scale effects sent right now are drawn at: 1 outside a Noble Phantasm. */
    public static float scale() {
        return npScale;
    }

    /** Sets the scale for the effects sent until the next call; callers restore the previous value afterwards. */
    public static float setScale(float s) {
        float old = npScale;
        npScale = s;
        return old;
    }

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

    // --- Screen effect builders ---
    public Vfx screenShake(float intensity) {
        screenShake = intensity;
        return this;
    }

    public Vfx timeScale(float scale) {
        timeScale = scale;
        return this;
    }

    public Vfx chromaticAberration(float intensity) {
        chromaticAberration = intensity;
        return this;
    }

    public Vfx vignette(float strength) {
        vignetteStrength = strength;
        return this;
    }

    public Vfx radialDistortion(float strength) {
        radialDistortion = strength;
        return this;
    }

    public Vfx directionalDistortion(float strength) {
        directionalDistortion = strength;
        return this;
    }

    public Vfx distortionCenter(float x, float y) {
        distortionCenterX = x;
        distortionCenterY = y;
        return this;
    }

    public Vfx hitPause(float duration) {
        hitPause = duration;
        return this;
    }

    public Vfx screenFlash(float intensity) {
        screenFlash = intensity;
        return this;
    }

    public Vfx numberPopup(float scale) {
        numberPopup = scale;
        return this;
    }

    public Vfx soundLayer(int layer) {
        soundLayer = layer;
        return this;
    }

    public VfxPayload payload() {
        // Pack screen effects into variant and text fields for backward compatibility
        // We'll use a separate extended payload for full screen effects
        VfxPayload p = new VfxPayload(kind.ordinal(), pos.x, pos.y, pos.z, (float) dir.x, (float) dir.y, (float) dir.z, a, b, c, d,
                color, color2, duration, entity, variant, text);
        return npScale == 1f ? p : p.scaled(npScale);
    }

    public void send(Level level) {
        if (level instanceof ServerLevel sl) {
            PacketDistributor.sendToPlayersNear(sl, null, pos.x, pos.y, pos.z, range * Math.max(1f, npScale), payload());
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

    // --- Noble Phantasm staging ---
    public static final int INK_MONO = 0, INK_GOLD = 1, INK_CRIMSON = 2, INK_CYAN = 3, INK_VIOLET = 4, INK_BLOOD = 5;

    /**
     * Recolours the sky, fog and frame for everyone near {@code center}: zenith and horizon colours, cloud tint,
     * grade strength (0-1), cloud amount (0-1) and an optional low sun (size 0 for none, azimuth in degrees).
     */
    public static void atmosphere(Level l, Vec3 center, int zenith, int horizon, int cloud, float grade, float clouds,
                                  float sun, int sunAzimuth, int life) {
        of(VfxKind.NP_ATMOSPHERE, center).colors(zenith, horizon)
                .dir(new Vec3(((cloud >> 16) & 0xFF) / 255.0, ((cloud >> 8) & 0xFF) / 255.0, (cloud & 0xFF) / 255.0))
                .a(grade).b(110).c(clouds).d(sun).variant(sunAzimuth).life(life).range(140).send(l);
    }

    /** A high-contrast ink frame (positive, negative, release) for viewers within range. */
    public static void impactFrame(Level l, Vec3 p, int ink, int life) {
        of(VfxKind.IMPACT_FRAME, p).a(1).b(72).variant(ink).life(life).range(88).send(l);
    }

    public static void speedlines(Level l, Vec3 focus, float intensity, int color, int life) {
        of(VfxKind.SPEEDLINES, focus).a(intensity).b(64).color(color).life(life).range(80).send(l);
    }

    public static void fovPunch(Level l, Vec3 p, float delta, int life) {
        of(VfxKind.FOV_PUNCH, p).a(delta).b(56).life(life).range(72).send(l);
    }

    /** Bright cut lines across the whole screen, drawn one after another (blade phantasms). */
    public static void screenSlash(Level l, Vec3 p, int count, float angle, int color, int life) {
        of(VfxKind.SCREEN_SLASH, p).a(angle).b(count).c(64).colors(color, 0xFFFFFFFF).life(life).range(72).send(l);
    }

    public static void lensStreak(Level l, Vec3 p, float length, int color, int core, int life) {
        of(VfxKind.LENS_STREAK, p).a(length).colors(color, core).life(life).range(128).send(l);
    }

    // --- New cinematic effect shorthands ---
    /** Time dilation: slows game time locally with visual distortion */
    public static void timeDilation(Level l, Vec3 p, float intensity, int duration, float timeScale, float chromatic, float vignette) {
        of(VfxKind.TIME_DILATION, p).a(intensity).b(timeScale).c(chromatic).d(vignette).life(duration).send(l);
    }

    /** Chromatic aberration: RGB channel separation */
    public static void chromaticAberration(Level l, Vec3 p, float intensity, int duration, float radialOffset, float directionalOffset) {
        of(VfxKind.CHROMATIC_ABERR, p).a(intensity).c(radialOffset).d(directionalOffset).life(duration).send(l);
    }

    /** Screen distortion: shockwave/ripple/warp effect */
    public static void screenDistort(Level l, Vec3 p, float radial, int duration, float directional, float centerX, float centerY, int type) {
        of(VfxKind.SCREEN_DISTORT, p).a(radial).c(directional).d(centerX).life(duration).variant(type).send(l);
    }

    /** Particle trail: ribbon trail between two points */
    public static void particleTrail(Level l, Vec3 from, Vec3 to, float width, int duration, int segments, int color, int particle, Entity follow) {
        of(VfxKind.PARTICLE_TRAIL, from).dir(to.subtract(from)).a(width).b(duration).c(segments).color(color).variant(particle).entity(follow != null ? follow.getId() : -1).send(l);
    }

    /** 3D Magic circle with rotating rings and runes */
    public static void magicCircle3D(Level l, Vec3 p, Vec3 normal, float radius, int rings, float rotationSpeed, float runeDensity, int tex, Entity follow) {
        of(VfxKind.MAGIC_CIRCLE_3D, p).dir(normal).a(radius).b(rings).c(rotationSpeed).d(runeDensity).variant(tex).entity(follow != null ? follow.getId() : -1).send(l);
    }

    /** Reality marble boundary expansion */
    public static void realityMarble(Level l, Vec3 p, float radius, int expansionTime, float fogDensity, int fogColor, int skyboxType, Entity follow) {
        of(VfxKind.REALITY_MARBLE, p).a(radius).b(expansionTime).c(fogDensity).d(fogColor).variant(skyboxType).entity(follow != null ? follow.getId() : -1).send(l);
    }

    /** Noble Phantasm cinematic sequence */
    public static void npCinematic(Level l, Vec3 p, int phase, int duration, boolean letterbox, boolean timeFreeze, int servantId, Entity follow) {
        of(VfxKind.NP_CINEMATIC, p).a(phase).b(duration).c(letterbox ? 1 : 0).d(timeFreeze ? 1 : 0).variant(servantId).entity(follow != null ? follow.getId() : -1).send(l);
    }

    /** Combo finisher effect */
    public static void comboFinisher(Level l, Vec3 p, int hitCount, int duration, float screenFlash, float hitPause, int comboType) {
        of(VfxKind.COMBO_FINISHER, p).a(hitCount).c(screenFlash).d(hitPause).life(duration).variant(comboType).send(l);
    }

    /** Counter clash effect */
    public static void counterClash(Level l, Vec3 p, float clashPower, int duration, float timeStop, float screenFlash, int attackerServantId) {
        of(VfxKind.COUNTER_CLASH, p).a(clashPower).c(timeStop).d(screenFlash).life(duration).variant(attackerServantId).send(l);
    }

    /** Critical hit effect */
    public static void criticalHit(Level l, Vec3 p, float damageMult, int duration, float screenFlash, float numberPopup, int elementType) {
        of(VfxKind.CRITICAL_HIT, p).a(damageMult).c(screenFlash).d(numberPopup).life(duration).variant(elementType).send(l);
    }

    // --- Enhanced VFX shorthands ---
    /** Lens flare effect at position */
    public static void lensFlare(Level l, Vec3 p, float intensity, int color, int life) {
        of(VfxKind.LENS_FLARE, p).a(intensity).color(color).life(life).send(l);
    }

    /** Prismatic dust burst - multi-colored magical particles */
    public static void prismaticDust(Level l, Vec3 p, float speed, int count, float size, int life) {
        of(VfxKind.PRISMATIC_DUST, p).a(speed).b(count).c(size).life(life).send(l);
    }

    /** Mana ripple - expanding ring of magical energy */
    public static void manaRipple(Level l, Vec3 p, float radius, float speed, int color, int life) {
        of(VfxKind.MANA_RIPPLE, p).a(radius).b(speed).color(color).life(life).send(l);
    }

    /** Command Seal visual effect */
    public static void commandSeal(Level l, Vec3 p, int sealIndex, int color, int life) {
        of(VfxKind.COMMAND_SEAL_EFFECT, p).a(sealIndex).color(color).life(life).send(l);
    }

    /** NP Charge visual effect */
    public static void npChargeEffect(Level l, Vec3 p, float progress, int color, int life) {
        of(VfxKind.NP_CHARGE_EFFECT, p).a(progress).color(color).life(life).send(l);
    }

    /** Reality Marble field effect */
    public static void realityMarbleField(Level l, Vec3 p, float radius, int color, int color2, int life) {
        of(VfxKind.REALITY_MARBLE_FIELD, p).a(radius).colors(color, color2).life(life).send(l);
    }

    /** Time dilation field effect */
    public static void timeDilationField(Level l, Vec3 p, float timeScale, float intensity, int duration, float chromatic, float vignette) {
        of(VfxKind.TIME_DILATION_FIELD, p).a(intensity).b(timeScale).c(chromatic).d(vignette).life(duration).send(l);
    }

    /** Chromatic split effect */
    public static void chromaticSplit(Level l, Vec3 p, float intensity, int duration, float radial, float directional) {
        of(VfxKind.CHROMATIC_SPLIT_EFFECT, p).a(intensity).c(radial).d(directional).life(duration).send(l);
    }

    /** Depth of field effect */
    public static void depthOfField(Level l, Vec3 p, float focusDist, float aperture, int duration) {
        of(VfxKind.DEPTH_OF_FIELD, p).a(focusDist).b(aperture).life(duration).send(l);
    }

    /** Motion blur effect */
    public static void motionBlur(Level l, Vec3 p, float intensity, int duration) {
        of(VfxKind.MOTION_BLUR_EFFECT, p).a(intensity).life(duration).send(l);
    }

    /** Film grain effect */
    public static void filmGrain(Level l, Vec3 p, float intensity, int duration) {
        of(VfxKind.FILM_GRAIN, p).a(intensity).life(duration).send(l);
    }

    /** LUT color grading effect */
    public static void lutGrade(Level l, Vec3 p, float strength, int duration) {
        of(VfxKind.LUT_GRADE, p).a(strength).life(duration).send(l);
    }

    private Vfx() {
        this(VfxKind.FLARE, Vec3.ZERO);
    }
}
