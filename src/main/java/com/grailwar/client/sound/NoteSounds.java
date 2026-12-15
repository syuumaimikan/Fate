package com.grailwar.client.sound;

import com.grailwar.GWConfig;
import com.grailwar.GrailWar;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.components.SubtitleOverlay;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Plays every Grail War sound the way a big server builds its sounds: out of note blocks and other vanilla sounds, layered
 * and sequenced tick by tick (see {@link NoteSoundBook}). Works on the client, so it covers sounds the server sends and
 * sounds the client plays itself. The original sound's subtitle, volume, reach and pitch carry over: the pitch transposes
 * the notes by whole semitones so they stay in tune. Switched off by the {@code noteBlockSounds} client option.
 */
@EventBusSubscriber(modid = GrailWar.MODID, value = Dist.CLIENT)
public final class NoteSounds {
    private static final Map<String, List<Jingle>> BOOK = NoteSoundBook.build();
    private static final Map<String, ResourceLocation> IDS = new HashMap<>();
    private static final Map<ResourceLocation, WeighedSoundEvents> UNTITLED = new HashMap<>();
    private static final RandomSource RANDOM = RandomSource.create();
    /** How many times one sound may start in one tick; a volley of thirty arrows does not need thirty jingles. */
    private static final int SAME_TICK_LIMIT = 5;
    private static final int QUEUE_LIMIT = 4000;

    /** Where and how loud the original sound was. */
    record Origin(double x, double y, double z, boolean relative, SoundSource source, float volume, float range,
                  int transpose, float pitch) {}

    record Pending(int due, Jingle.Hit hit, Origin origin) {}

    private static final List<Pending> QUEUE = new ArrayList<>();
    private static final Map<String, Integer> STARTED_THIS_TICK = new HashMap<>();
    private static int clock, replaced;
    @Nullable private static SubtitleOverlay subtitles;
    private static boolean subtitlesLooked;

    public static boolean enabled() {
        return GWConfig.CLIENT_SPEC.isLoaded() && GWConfig.NOTE_BLOCK_SOUNDS.get();
    }

    /** The effects by sound event path (e.g. {@code magic.bolt}), one list entry per variant. */
    public static Map<String, List<Jingle>> book() {
        return BOOK;
    }

    @SubscribeEvent
    public static void play(PlaySoundEvent e) {
        SoundInstance s = e.getSound();
        if (s == null || !enabled()) return;
        ResourceLocation id = s.getLocation();
        if (!GrailWar.MODID.equals(id.getNamespace())) return;
        List<Jingle> variants = BOOK.get(id.getPath());
        if (variants == null) return;
        e.setSound(null);
        replaced++;

        int started = STARTED_THIS_TICK.merge(id.getPath(), 1, Integer::sum);
        if (started > SAME_TICK_LIMIT) return;
        Minecraft mc = Minecraft.getInstance();
        WeighedSoundEvents events = s.resolve(mc.getSoundManager());
        float volume = s.getVolume(), pitch = s.getPitch();
        boolean positional = !s.isRelative() && s.getAttenuation() == SoundInstance.Attenuation.LINEAR;
        float range = positional ? Math.max(volume, 1f) * s.getSound().getAttenuationDistance() : Float.POSITIVE_INFINITY;
        int transpose = Mth.clamp(Math.round((float) (12 * Math.log(Math.max(pitch, 0.01f)) / Math.log(2))), -12, 12);
        Origin o = new Origin(s.getX(), s.getY(), s.getZ(), !positional && s.isRelative(), s.getSource(), volume,
                range, transpose, pitch);
        subtitle(mc, s, events, range);

        Jingle j = variants.get(variants.size() == 1 ? 0 : RANDOM.nextInt(variants.size()));
        for (Jingle.Hit h : j.hits()) {
            if (h.tick() <= 0) sound(mc, h, o);
            else if (QUEUE.size() < QUEUE_LIMIT) QUEUE.add(new Pending(clock + h.tick(), h, o));
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        STARTED_THIS_TICK.clear();
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) return;
        clock++;
        if (QUEUE.isEmpty()) return;
        List<Pending> due = new ArrayList<>();
        QUEUE.removeIf(p -> {
            if (p.due() > clock) return false;
            due.add(p);
            return true;
        });
        for (Pending p : due) sound(mc, p.hit(), p.origin());
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut e) {
        QUEUE.clear();
    }

    /** Plays one hit, scaled for distance the way vanilla's linear falloff would. */
    private static void sound(Minecraft mc, Jingle.Hit h, Origin o) {
        float gain = Math.min(o.volume(), 1f) * h.vol();
        if (Float.isFinite(o.range())) {
            Vec3 ear = mc.gameRenderer.getMainCamera().getPosition();
            double d = Math.sqrt(ear.distanceToSqr(o.x(), o.y(), o.z()));
            gain *= (float) Math.max(0, 1 - d / o.range());
        }
        if (gain < 0.004f) return;
        float pitch = h.tonal() ? h.inst().pitch(h.midi() + o.transpose()) : Mth.clamp(h.pitch() * o.pitch(), 0.5f, 2f);
        mc.getSoundManager().play(new Note(id(h.sound()), o.source(), gain, pitch, o.x(), o.y(), o.z(), o.relative()));
    }

    public static ResourceLocation id(String sound) {
        return IDS.computeIfAbsent(sound, ResourceLocation::withDefaultNamespace);
    }

    /** Shows the original sound's subtitle once, in place of a "Note Block plays" for every note. */
    private static void subtitle(Minecraft mc, SoundInstance s, @Nullable WeighedSoundEvents events, float range) {
        if (events == null || events.getSubtitle() == null || !mc.options.showSubtitles().get()) return;
        if (!subtitlesLooked) {
            subtitlesLooked = true;
            for (Field f : Gui.class.getDeclaredFields()) {
                if (f.getType() != SubtitleOverlay.class) continue;
                try {
                    f.setAccessible(true);
                    subtitles = (SubtitleOverlay) f.get(mc.gui);
                } catch (ReflectiveOperationException | RuntimeException ex) {
                    LogUtils.getLogger().warn("Note-block sounds cannot show subtitles: {}", ex.toString());
                }
            }
        }
        if (subtitles != null) subtitles.onPlaySound(s, events, range);
    }

    /**
     * One note-block or vanilla sound. Spatialised by direction only: its loudness over distance is worked out when it starts
     * ({@link #sound}), so that the layers of an effect keep their balance at any range. Carries no subtitle of its own.
     */
    public static final class Note extends SimpleSoundInstance {
        public Note(ResourceLocation id, SoundSource source, float volume, float pitch, double x, double y, double z, boolean relative) {
            super(id, source, volume, pitch, RANDOM, false, 0, SoundInstance.Attenuation.NONE, x, y, z, relative);
        }

        @Override
        public WeighedSoundEvents resolve(SoundManager manager) {
            WeighedSoundEvents events = super.resolve(manager);
            return events == null ? null : UNTITLED.computeIfAbsent(getLocation(), l -> new WeighedSoundEvents(l, null));
        }
    }

    /** How many sounds have been played as note blocks since the game started (for the self-test). */
    public static int replaced() {
        return replaced;
    }

    /**
     * Everything wrong with the book: a Grail War sound with no note-block version, a vanilla sound that does not exist,
     * a note outside its instrument's range or a pitch the game would clamp. Empty when all is well.
     */
    public static List<String> check(Minecraft mc, Set<String> recordingsOnly) {
        List<String> problems = new ArrayList<>();
        SoundManager sounds = mc.getSoundManager();
        for (ResourceLocation id : sounds.getAvailableSounds()) {
            if (id.getNamespace().equals(GrailWar.MODID) && !recordingsOnly.contains(id.getPath()) && !BOOK.containsKey(id.getPath())) {
                problems.add("no note-block version of " + id);
            }
        }
        for (Map.Entry<String, List<Jingle>> e : BOOK.entrySet()) {
            for (Jingle j : e.getValue()) {
                for (Jingle.Hit h : j.hits()) {
                    if (sounds.getSoundEvent(id(h.sound())) == null) problems.add(e.getKey() + ": no such sound " + h.sound());
                    if (h.tonal() && h.inst().fold(h.midi()) != h.midi()) {
                        problems.add(e.getKey() + ": note " + h.midi() + " is outside the " + h.inst() + "'s range");
                    }
                    if (!h.tonal() && (h.pitch() < 0.5f || h.pitch() > 2f)) problems.add(e.getKey() + ": pitch " + h.pitch() + " on " + h.sound());
                }
            }
        }
        return problems;
    }

    /** Writes the book and the score as plain tables (tick, sound, pitch, volume) for offline listening tools. */
    public static void dump(Path dir) throws IOException {
        Files.createDirectories(dir);
        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(dir.resolve("jingles.csv")))) {
            w.println("event,variant,tick,sound,pitch,vol,pan");
            for (Map.Entry<String, List<Jingle>> e : BOOK.entrySet()) {
                for (int v = 0; v < e.getValue().size(); v++) {
                    for (Jingle.Hit h : e.getValue().get(v).hits()) {
                        float pitch = h.tonal() ? h.inst().pitch(h.midi()) : h.pitch();
                        w.println(String.format(Locale.ROOT, "%s,%d,%d,%s,%.5f,%.4f,0", e.getKey(), v, h.tick(), h.sound(), pitch, h.vol()));
                    }
                }
            }
        }
        for (Song song : NoteSongs.all()) {
            try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(dir.resolve("song_" + song.name + ".csv")))) {
                w.println("event,variant,tick,sound,pitch,vol,pan");
                for (Song.Note n : song.notes()) {
                    float pitch = n.inst().tonal() ? n.inst().pitch(n.midi()) * n.pitch() : n.pitch();
                    w.println(String.format(Locale.ROOT, "%s,%d,%d,%s,%.5f,%.4f,%.2f", song.name, song.length, n.tick(), n.inst().sound,
                            pitch, n.vol(), n.inst().pan));
                }
            }
        }
    }

    private NoteSounds() {}
}
