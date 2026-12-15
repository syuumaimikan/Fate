package com.grailwar.client.sound;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** A looping note-block score: notes on game ticks, indexed by tick so that a player can play one tick at a time. */
public final class Song {
    /** A tonal note ({@code midi} set, {@code pitch} a detune factor) or a drum hit (raw {@code pitch}). */
    public record Note(int tick, Inst inst, int midi, float pitch, float vol) {}

    public final String name;
    public final int length;
    private final List<Note> notes;
    private final int[] first;

    private Song(String name, int length, List<Note> notes) {
        this.name = name;
        this.length = length;
        notes.sort(Comparator.comparingInt(Note::tick));
        this.notes = List.copyOf(notes);
        this.first = new int[length + 1];
        int i = 0;
        for (int t = 0; t <= length; t++) {
            while (i < this.notes.size() && this.notes.get(i).tick() < t) i++;
            first[t] = i;
        }
    }

    public List<Note> notes() {
        return notes;
    }

    /** The notes that start on tick {@code t} (0 to length - 1). */
    public List<Note> at(int t) {
        return notes.subList(first[t], first[t + 1]);
    }

    public static final class Builder {
        private final String name;
        private final int length;
        private final List<Note> notes = new ArrayList<>();
        private float gain = 1f;

        public Builder(String name, int length) {
            this.name = name;
            this.length = length;
        }

        public Builder n(int tick, Inst inst, int midi, float vol) {
            if (tick >= 0 && tick < length && vol > 0) notes.add(new Note(tick, inst, midi, 1f, vol));
            return this;
        }

        public Builder n(int tick, Inst inst, String names, float vol) {
            for (String s : names.trim().split("\\s+")) n(tick, inst, Inst.note(s), vol);
            return this;
        }

        /** A note played a fraction sharp or flat ({@code pitch} multiplies the playback pitch). */
        public Builder detuned(int tick, Inst inst, int midi, float vol, float pitch) {
            if (tick >= 0 && tick < length && vol > 0) notes.add(new Note(tick, inst, midi, pitch, vol));
            return this;
        }

        public Builder drum(int tick, Inst drum, float pitch, float vol) {
            if (tick >= 0 && tick < length && vol > 0) notes.add(new Note(tick, drum, -1, pitch, vol));
            return this;
        }

        /** Scales the whole arrangement, to even out how loud the pieces sound against each other. */
        public Builder gain(float g) {
            this.gain = g;
            return this;
        }

        public Song build() {
            List<Note> out = new ArrayList<>(notes.size());
            for (Note n : notes) out.add(new Note(n.tick(), n.inst(), n.midi(), n.pitch(), Math.min(1f, n.vol() * gain)));
            return new Song(name, length, out);
        }
    }
}
