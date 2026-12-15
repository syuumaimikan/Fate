package com.grailwar.client.sound;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * One sound effect written for note blocks and other vanilla sounds: hits laid out on game ticks (20 a second), the way
 * a server sequences them. Built with a small fluent API; the result is immutable once {@link #hits()} is read.
 */
public final class Jingle {
    /** One sound: a note on a tonal instrument ({@code inst} and {@code midi}), or a vanilla sound at a raw pitch. */
    public record Hit(int tick, String sound, Inst inst, int midi, float pitch, float vol) {
        public boolean tonal() {
            return inst != null && inst.tonal();
        }
    }

    private final List<Hit> hits = new ArrayList<>();
    private boolean sealed;

    public static Jingle of() {
        return new Jingle();
    }

    /** A note or chord: {@code notes} is one or more note names separated by spaces. */
    public Jingle n(int tick, Inst inst, String notes, float vol) {
        for (String n : notes.trim().split("\\s+")) add(new Hit(tick, inst.sound, inst, Inst.note(n), 1f, vol));
        return this;
    }

    /** Notes one after another, {@code step} ticks apart, the volume moving from {@code v0} to {@code v1}; "-" rests. */
    public Jingle seq(int tick, int step, Inst inst, String notes, float v0, float v1) {
        String[] ns = notes.trim().split("\\s+");
        for (int i = 0; i < ns.length; i++) {
            if (ns[i].equals("-")) continue;
            add(new Hit(tick + i * step, inst.sound, inst, Inst.note(ns[i]), 1f, lerp(v0, v1, i, ns.length)));
        }
        return this;
    }

    /** Notes at the given ticks (space separated), paired in order with {@code notes}. */
    public Jingle at(String ticks, Inst inst, String notes, float v0, float v1) {
        String[] ts = ticks.trim().split("\\s+"), ns = notes.trim().split("\\s+");
        if (ts.length != ns.length) throw new IllegalArgumentException(ts.length + " ticks for " + ns.length + " notes");
        for (int i = 0; i < ts.length; i++) {
            add(new Hit(Integer.parseInt(ts[i]), inst.sound, inst, Inst.note(ns[i]), 1f, lerp(v0, v1, i, ts.length)));
        }
        return this;
    }

    /** Two notes alternating every {@code step} ticks, {@code count} times: a tremolo or a trill. */
    public Jingle trem(int tick, int step, int count, Inst inst, String pair, float v0, float v1) {
        String[] ns = pair.trim().split("\\s+");
        for (int i = 0; i < count; i++) {
            add(new Hit(tick + i * step, inst.sound, inst, Inst.note(ns[i % ns.length]), 1f, lerp(v0, v1, i, count)));
        }
        return this;
    }

    /** A vanilla sound (its id without the namespace) at a raw pitch. */
    public Jingle fx(int tick, String sound, float pitch, float vol) {
        add(new Hit(tick, sound, null, -1, pitch, vol));
        return this;
    }

    /** A drum hit. */
    public Jingle fx(int tick, Inst drum, float pitch, float vol) {
        add(new Hit(tick, drum.sound, drum, -1, pitch, vol));
        return this;
    }

    /** The same sound repeated {@code count} times, {@code step} ticks apart, pitch and volume gliding. */
    public Jingle roll(int tick, int step, int count, String sound, float p0, float p1, float v0, float v1) {
        for (int i = 0; i < count; i++) {
            add(new Hit(tick + i * step, sound, null, -1, lerp(p0, p1, i, count), lerp(v0, v1, i, count)));
        }
        return this;
    }

    public Jingle roll(int tick, int step, int count, Inst drum, float p0, float p1, float v0, float v1) {
        for (int i = 0; i < count; i++) {
            add(new Hit(tick + i * step, drum.sound, drum, -1, lerp(p0, p1, i, count), lerp(v0, v1, i, count)));
        }
        return this;
    }

    /** Hits at the given ticks of one sound, pitches and volumes paired in order. */
    public Jingle hits(String ticks, String sound, String pitches, float v0, float v1) {
        String[] ts = ticks.trim().split("\\s+"), ps = pitches.trim().split("\\s+");
        for (int i = 0; i < ts.length; i++) {
            add(new Hit(Integer.parseInt(ts[i]), sound, null, -1, Float.parseFloat(ps[i % ps.length]), lerp(v0, v1, i, ts.length)));
        }
        return this;
    }

    public Jingle hits(String ticks, Inst drum, String pitches, float v0, float v1) {
        String[] ts = ticks.trim().split("\\s+"), ps = pitches.trim().split("\\s+");
        for (int i = 0; i < ts.length; i++) {
            add(new Hit(Integer.parseInt(ts[i]), drum.sound, drum, -1, Float.parseFloat(ps[i % ps.length]), lerp(v0, v1, i, ts.length)));
        }
        return this;
    }

    /** Scales every hit's volume (a hit never plays louder than full volume, so loud layers saturate first). */
    public Jingle gain(float g) {
        if (sealed) throw new IllegalStateException("Jingle already in use");
        hits.replaceAll(h -> new Hit(h.tick(), h.sound(), h.inst(), h.midi(), h.pitch(), Math.min(1f, h.vol() * g)));
        return this;
    }

    private void add(Hit h) {
        if (sealed) throw new IllegalStateException("Jingle already in use");
        hits.add(h);
    }

    private static float lerp(float a, float b, int i, int n) {
        return n <= 1 ? a : a + (b - a) * i / (n - 1);
    }

    /** The hits in time order. */
    public List<Hit> hits() {
        if (!sealed) {
            hits.sort(Comparator.comparingInt(Hit::tick));
            sealed = true;
        }
        return Collections.unmodifiableList(hits);
    }

    public int length() {
        List<Hit> h = hits();
        return h.isEmpty() ? 0 : h.get(h.size() - 1).tick();
    }
}
