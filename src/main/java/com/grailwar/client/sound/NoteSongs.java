package com.grailwar.client.sound;

import java.util.ArrayList;
import java.util.List;

import static com.grailwar.client.sound.Inst.*;

/**
 * The original score arranged for note blocks: the same four pieces as {@code tools/gen_music.py}, with the same
 * progressions and themes, set on game ticks. Tempos are rounded to whole ticks per beat.
 */
public final class NoteSongs {
    private static Song battle, night, ritual, carnival;

    public static Song battle() {
        if (battle == null) battle = makeBattle();
        return battle;
    }

    public static Song night() {
        if (night == null) night = makeNight();
        return night;
    }

    public static Song ritual() {
        if (ritual == null) ritual = makeRitual();
        return ritual;
    }

    public static Song carnival() {
        if (carnival == null) carnival = makeCarnival();
        return carnival;
    }

    public static List<Song> all() {
        return List.of(battle(), night(), ritual(), carnival());
    }

    /** "Dm" at octave 3 -> D3 F3 A3; qualities m, (major), 7, m7, dim, sus4. */
    static int[] chord(String name, int octave) {
        String root = name.substring(0, name.length() > 1 && (name.charAt(1) == '#' || name.charAt(1) == 'b') ? 2 : 1);
        int r = Inst.note(root + octave);
        int[] shape = switch (name.substring(root.length())) {
            case "m" -> new int[]{0, 3, 7};
            case "" -> new int[]{0, 4, 7};
            case "7" -> new int[]{0, 4, 7, 10};
            case "m7" -> new int[]{0, 3, 7, 10};
            case "dim" -> new int[]{0, 3, 6};
            case "sus4" -> new int[]{0, 5, 7};
            default -> throw new IllegalArgumentException("Unknown chord " + name);
        };
        int[] out = new int[shape.length];
        for (int i = 0; i < shape.length; i++) out[i] = r + shape[i];
        return out;
    }

    private static void chord(Song.Builder s, int tick, Inst inst, int[] tones, int shift, float vol) {
        for (int i = 0; i < Math.min(3, tones.length); i++) s.n(tick, inst, tones[i] + shift, vol);
    }

    /** Puts a note into [lo, hi] by octaves. */
    private static int into(int midi, int lo, int hi) {
        while (midi < lo) midi += 12;
        while (midi > hi) midi -= 12;
        return midi;
    }

    private record Tone(String note, int beats) {}

    private static List<Tone> line(String spec) {
        List<Tone> out = new ArrayList<>();
        for (String t : spec.trim().split("\\s+")) {
            int at = t.indexOf(':');
            out.add(new Tone(t.substring(0, at), Integer.parseInt(t.substring(at + 1))));
        }
        return out;
    }

    // ------------------------------------------------------------------ battle

    /** Clash of Heroic Spirits: D minor, 150 bpm (8 ticks a beat). Drums under a racing guitar ostinato, horn stabs, and the heroic theme on flutes and bells. */
    private static Song makeBattle() {
        final int beat = 8, bar = 32;
        List<String[]> sections = new ArrayList<>();
        for (int i = 0; i < 4; i++) sections.add(new String[]{"intro", ""});
        String[] a = {"Dm", "Bb", "F", "C"}, b = {"Dm", "Gm", "Bb", "A"};
        String[] c = {"Bb", "C", "Dm", "Dm", "Gm", "A", "Dm", "Dm"}, bridge = {"Gm", "Gm", "A", "A"};
        for (int r = 0; r < 2; r++) for (String ch : a) sections.add(new String[]{"A", ch});
        for (int r = 0; r < 2; r++) for (String ch : b) sections.add(new String[]{"B", ch});
        for (int r = 0; r < 2; r++) for (String ch : a) sections.add(new String[]{"A", ch});
        for (String ch : bridge) sections.add(new String[]{"bridge", ch});
        for (String ch : c) sections.add(new String[]{"C", ch});
        for (int r = 0; r < 2; r++) for (String ch : b) sections.add(new String[]{"B", ch});
        for (String ch : c) sections.add(new String[]{"C", ch});
        sections.add(new String[]{"end", "Dm"});
        sections.add(new String[]{"end", "Dm"});

        Song.Builder s = new Song.Builder("battle", sections.size() * bar).gain(0.82f);
        int d2 = note("D2");
        for (int i = 0; i < sections.size(); i++) {
            String sec = sections.get(i)[0], ch = sections.get(i)[1];
            int at = i * bar;
            if (sec.equals("intro")) {
                // drums rolling up from nothing over a drone, then a horn call
                if (i < 2) for (int k = 0; k < 16; k++) s.drum(at + k * 2, BASEDRUM, 0.6f, 0.15f + 0.45f * (i * 16 + k) / 32f);
                for (int q = 0; q < 2; q++) s.n(at + q * 16, DIDGERIDOO, d2, 0.3f + 0.06f * i);
                s.n(at, BASS, d2, 0.5f);
                if (i == 2) {
                    s.n(at, PLING, "D4", 0.55f).n(at, GUITAR, "D3", 0.45f);
                    s.n(at + beat, PLING, "A4", 0.55f).n(at + beat, GUITAR, "A3", 0.45f);
                    s.n(at + 2 * beat, PLING, "D5", 0.6f).n(at + 2 * beat, GUITAR, "D4", 0.5f).n(at + 2 * beat, FLUTE, "D5", 0.4f);
                }
                if (i == 3) {
                    s.n(at, PLING, "A4 C5", 0.55f).n(at, GUITAR, "A3", 0.45f).n(at, FLUTE, "C5", 0.4f);
                    for (int k = 0; k < 8; k++) s.drum(at + 16 + k * 2, SNARE, 1.0f, 0.2f + 0.06f * k);
                }
                continue;
            }
            int[] tones = chord(ch, 3);
            int root = into(tones[0], 42, 54);
            boolean minor = tones[1] - tones[0] == 3;
            if (!sec.equals("end")) {
                // contrabass on the root, and the racing ostinato
                s.n(at, BASS, root - 12, 0.7f).n(at + 16, BASS, root - 12, 0.55f);
                int[] pattern = sec.equals("bridge") ? new int[8] : new int[]{0, 0, 12, 0, 7, 0, 12, 10};
                for (int k = 0; k < 16; k++) {
                    int p = pattern[k % 8];
                    if (p == 10 && !minor) p = 9;
                    s.n(at + k * 2, GUITAR, root + p, k % 4 == 0 ? 0.5f : 0.34f);
                }
                // drums
                int[] kicks = sec.equals("bridge") ? new int[]{0, 8, 16, 24, 28} : new int[]{0, 4, 16, 28};
                for (int h : kicks) s.drum(at + h, BASEDRUM, 0.7f, h == 0 ? 0.8f : 0.55f);
                s.drum(at + 8, SNARE, 1.0f, 0.45f).drum(at + 24, SNARE, 1.0f, 0.45f);
                for (int h = 4; h < 32; h += 8) s.drum(at + h, HAT, 1.3f, 0.2f);
            }
            if (sec.equals("bridge") && i % 4 == 3) {
                for (int k = 0; k < 8; k++) s.drum(at + 16 + k * 2, SNARE, 1.0f, 0.2f + 0.05f * k);
            }
            // horn stabs
            if (sec.equals("A")) {
                chord(s, at, PLING, tones, 12, 0.4f);
                chord(s, at + 12, PLING, tones, 12, 0.36f);
            }
            if (sec.equals("C")) {
                chord(s, at, PLING, tones, 12, 0.38f);
                chord(s, at + 16, PLING, tones, 12, 0.24f);
            }
            // the chord in the upper voices
            if (sec.equals("B") || sec.equals("C")) {
                chord(s, at, HARP, tones, 12, 0.22f);
                chord(s, at + 16, HARP, tones, 12, 0.16f);
            }
            if (sec.equals("end") && sections.get(i - 1)[0].equals("C")) {
                s.drum(at, BASEDRUM, 0.55f, 1f).drum(at, SNARE, 0.7f, 0.55f).drum(at, HAT, 0.8f, 0.45f);
                s.n(at, BASS, "D2 A2", 0.8f).n(at, GUITAR, "D3 F3 A3", 0.55f).n(at, PLING, "D4 F4 A4 D5", 0.55f)
                        .n(at, FLUTE, "D5 A5", 0.5f).n(at, BELL, "D6 F6 A6", 0.5f).n(at, DIDGERIDOO, "D2", 0.6f);
                for (int r = 1; r <= 3; r++) {
                    float v = 0.32f / r;
                    s.n(at + r * 8, PLING, "D4 F4 A4", v).n(at + r * 8, BELL, "D6 A6", v * 0.8f).n(at + r * 8, BASS, "D2", v * 1.4f);
                }
            }
        }
        // the themes over their sections
        List<Tone> themeB = line("D5:3 A4:1 Bb4:2 D5:1 G5:1 F5:3 D5:1 E5:4 D5:2 F5:1 A5:1 G5:2 Bb5:1 A5:1 F5:2 D5:2 C#5:2 E5:2");
        List<Tone> themeC = line("F5:2 D5:1 F5:1 G5:2 E5:1 G5:1 A5:4 A5:2 G5:1 F5:1 G5:2 Bb5:2 A5:3 G5:1 F5:2 E5:1 C#5:1 D5:4");
        for (int i = 0; i < sections.size(); i++) {
            String sec = sections.get(i)[0];
            if (!(sec.equals("B") || sec.equals("C")) || sections.get(i - 1)[0].equals(sec)) continue;
            int t = i * bar;
            for (Tone tone : sec.equals("B") ? themeB : themeC) {
                int f = note(tone.note());
                s.n(t, FLUTE, f, 0.55f);
                if (sec.equals("B")) {
                    s.n(t, XYLOPHONE, f + 12, 0.18f);
                } else {
                    s.n(t, BELL, f + 12, 0.3f).n(t, PLING, f - 12, 0.26f);
                }
                if (tone.beats() >= 3) s.n(t + 12, FLUTE, f, 0.25f);
                t += tone.beats() * beat;
            }
        }
        return s.build();
    }

    // ------------------------------------------------------------------ night

    /** Grail War Night: A minor, 75 bpm (16 ticks a beat). A low pulse, a harp turning over in the dark, a vibraphone remembering something, a distant heartbeat. */
    private static Song makeNight() {
        final int beat = 16, bar = 64, bars = 36;
        String[] prog = {"Am", "F", "Dm", "E", "Am", "F", "G", "E"};
        Song.Builder s = new Song.Builder("night", bars * bar).gain(2.2f);
        for (int i = 0; i < bars; i++) {
            int at = i * bar;
            int[] tones = chord(prog[i % 8], 3);
            s.n(at, BASS, "A1", 0.32f).n(at + 2 * beat, BASS, "E2", 0.2f);
            // the pad: guitar in the quiet sections, a humming flute choir in the middle
            if (i >= 4 && i < 32) {
                if (i >= 12 && i < 24) {
                    for (int t : tones) {
                        s.n(at, FLUTE, into(t + 12, 66, 90), 0.15f).n(at + 2 * beat, FLUTE, into(t + 12, 66, 90), 0.09f);
                    }
                } else {
                    for (int t : tones) s.n(at, GUITAR, into(t, 42, 66), 0.18f);
                }
            }
            // harp arpeggio in eighths
            if (i >= 2 && i < 34) {
                int[] arp = {tones[0], tones[1], tones[2], tones[0] + 12, tones[2] + 12, tones[0] + 12, tones[2], tones[1]};
                for (int k = 0; k < arp.length; k++) {
                    if (i % 4 == 3 && k > 4) continue;
                    s.n(at + k * beat / 2, HARP, arp[k], k == 0 ? 0.34f : 0.26f);
                }
            }
            // a distant heartbeat
            if (i % 2 == 0 && i >= 4 && i < 34) {
                s.drum(at, BASEDRUM, 0.55f, 0.35f).drum(at + 7, BASEDRUM, 0.5f, 0.25f);
            }
        }
        // the vibraphone remembers
        List<Tone> motif = line("E5:1 C5:1 A4:1 B4:1 C5:1 D5:1 E5:2 F5:1 E5:1 D5:1 C5:1 B4:4 "
                + "E5:1 C5:1 A4:1 B4:1 C5:1 D5:1 E5:2 D5:1 C5:1 B4:1 A4:1 G#4:4");
        for (int start : new int[]{8, 24}) {
            int t = start * bar;
            for (Tone tone : motif) {
                int f = note(tone.note());
                s.n(t, IRON_XYLOPHONE, f, 0.45f).n(t, BELL, f + 12, 0.16f);
                t += tone.beats() * beat;
            }
        }
        for (int k = 0; k < 16; k++) s.drum(31 * bar + k * 4, HAT, 1.6f, 0.04f + 0.18f * k / 15f);
        return s.build();
    }

    // ------------------------------------------------------------------ ritual

    /** The Summoning: E minor, 60 bpm (20 ticks a beat). A reed organ in a dark chapel, a flute choir rising with it, bells on the bar, until the circle answers in E major. */
    private static Song makeRitual() {
        final int beat = 20, bar = 80;
        String[] prog = {"Em", "C", "Am", "B", "Em", "G", "C", "B7", "Em", "C", "Am", "B", "Em", "G", "Am", "B7",
                "C", "D", "Em", "Em", "Am", "B", "C", "B7", "E", "E"};
        Song.Builder s = new Song.Builder("ritual", prog.length * bar).gain(2.1f);
        for (int i = 0; i < prog.length; i++) {
            int at = i * bar;
            int[] tones = chord(prog[i], 3);
            float swell = Math.min(1f, 0.45f + i * 0.03f);
            if (i < 24) {
                for (int h : new int[]{0, 2 * beat}) {
                    chord(s, at + h, BIT, tones, 0, 0.1f * swell);
                    s.n(at + h, DIDGERIDOO, tones[0] - 12, 0.35f * swell);
                }
                s.n(at, BASS, tones[0] - 12, 0.5f * swell);
                // a slow harp pulse
                int[] walk = {tones[0], tones[1], tones[2], tones[1]};
                for (int q = 0; q < 4; q++) s.n(at + q * beat, HARP, walk[q] + 12, 0.2f + 0.1f * swell);
            }
            if (i >= 8 && i < 24) {
                for (int h : new int[]{0, 2 * beat}) {
                    for (int k = 0; k < 3; k++) s.n(at + h, FLUTE, into(tones[k] + 12, 66, 90), (h == 0 ? 0.2f : 0.13f) * swell);
                }
            }
            if ((i % 2 == 0 || i >= 8) && i < 24) s.n(at, BELL, into(tones[0] + 24, 82, 98), 0.35f);
            if (i >= 20 && i < 24) {
                for (int k = 0; k < 16; k++) s.drum(at + k * 5, BASEDRUM, 0.6f, 0.15f + 0.5f * ((i - 20) * 16 + k) / 64f);
            }
            if (i == 24) {
                s.drum(at, BASEDRUM, 0.5f, 0.45f).drum(at, SNARE, 0.7f, 0.25f).drum(at, HAT, 0.7f, 0.2f);
                s.n(at, BASS, "E2", 0.4f).n(at, DIDGERIDOO, "E2", 0.3f).n(at, HARP, "E4 G#4 B4 E5", 0.22f)
                        .n(at, FLUTE, "E5 G#5 B5", 0.24f).n(at, BELL, "E6 G#6 B6", 0.24f).n(at, PLING, "B4 E5", 0.18f);
                for (int r = 1; r < 8; r++) {
                    float v = 0.36f / (1 + r * 0.6f);
                    s.n(at + r * beat, FLUTE, "E5 G#5 B5", v).n(at + r * beat, HARP, r % 2 == 0 ? "E4 B4" : "G#4 E5", v)
                            .n(at + r * beat, BASS, "E2", v * 1.3f);
                    if (r % 2 == 0) s.n(at + r * beat, BELL, "E6 B6", v);
                }
            }
        }
        return s.build();
    }

    // ------------------------------------------------------------------ carnival

    /** The Moonlit Amusement Park: a waltz in B minor, 171 bpm (7 ticks a beat), on music-box bells a little out of tune, the way rides sound when they turn with no one on them. */
    private static Song makeCarnival() {
        final int beat = 7, bar = 21, key = 4;
        String[] prog = {"Gm", "D7", "Gm", "Cm", "Gm", "D7", "Gm", "Gm", "Eb", "Cm", "D7", "Gm", "Cm", "D7", "Gm", "Gm"};
        List<Tone> melody = line("D5:1 Bb4:1 G4:1 A4:1 F#4:1 D4:1 G4:1 Bb4:1 D5:1 Eb5:2 D5:1 C5:1 Bb4:1 A4:1 D5:3 G4:1 A4:1 "
                + "Bb4:1 G4:3 G5:1 Eb5:1 Bb4:1 C5:1 Eb5:1 G5:1 F#5:1 A5:1 D5:1 G5:2 D5:1 Eb5:1 C5:1 G4:1 Bb4:1 A4:1 F#4:1 G4:3");
        int loops = 5, bars = prog.length * loops;
        Song.Builder s = new Song.Builder("carnival", bars * bar).gain(1.9f);
        for (int i = 0; i < bars; i++) {
            int at = i * bar, loop = i / prog.length;
            int[] tones = chord(prog[i % prog.length], 3);
            for (int k = 0; k < tones.length; k++) tones[k] += key;
            // oom: the bass; pah-pah: the harp
            s.n(at, BASS, tones[0] - 12, 0.55f);
            for (int h = 1; h <= 2; h++) {
                s.n(at + h * beat, HARP, tones[1] + 12, 0.24f).n(at + h * beat, HARP, tones[2] + 12, 0.24f);
                if (loop >= 1) s.drum(at + h * beat, HAT, 1.5f, 0.1f);
            }
            if (i % prog.length == 0 && i > 0) s.drum(at, HAT, 0.8f, 0.3f).drum(at, SNARE, 1.2f, 0.18f);
            if (loop == 2 || loop == 3) {
                for (int k = 0; k < 3; k++) s.n(at, FLUTE, into(tones[k] + 12, 66, 90), 0.13f);
            }
        }
        for (int lp = 0; lp < loops; lp++) {
            int t = lp * prog.length * bar;
            float detune = lp % 2 == 1 ? 1.004f : 0.996f;
            for (Tone tone : melody) {
                int f = note(tone.note()) + key;
                s.detuned(t, BELL, f + 12, 0.45f, detune);
                if (lp >= 1) s.n(t, CHIME, f + 12, 0.16f);
                if (lp == 3) s.n(t, FLUTE, f, 0.26f);
                t += tone.beats() * beat;
            }
        }
        return s.build();
    }

    private static int note(String n) {
        return Inst.note(n);
    }

    private NoteSongs() {}
}
