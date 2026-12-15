package com.grailwar.client.sound;

/**
 * The sixteen note-block instruments. A tonal instrument covers two octaves around its {@link #base} note (pitch 1.0),
 * F#-to-F# as the block plays them; a note outside that range is moved by octaves into it. The three drums take a raw pitch.
 */
public enum Inst {
    HARP("harp", 66, 0.32f),
    BASS("bass", 42, 0f),
    DIDGERIDOO("didgeridoo", 42, 0.05f),
    GUITAR("guitar", 54, -0.3f),
    BANJO("banjo", 66, 0.22f),
    BIT("bit", 66, -0.12f),
    PLING("pling", 66, -0.24f),
    IRON_XYLOPHONE("iron_xylophone", 66, -0.18f),
    FLUTE("flute", 78, 0.1f),
    COW_BELL("cow_bell", 78, 0.3f),
    BELL("bell", 90, 0.3f),
    CHIME("chime", 90, -0.34f),
    XYLOPHONE("xylophone", 90, 0.4f),
    BASEDRUM("basedrum", -1, 0f),
    SNARE("snare", -1, 0.14f),
    HAT("hat", -1, -0.28f);

    /** The vanilla sound event, e.g. {@code block.note_block.harp}. */
    public final String sound;
    /** The MIDI note the sample plays at pitch 1.0 (C4 = 60), or -1 for a drum. */
    public final int base;
    /** Where it sits across the stereo field when the score plays it. */
    public final float pan;

    Inst(String name, int base, float pan) {
        this.sound = "block.note_block." + name;
        this.base = base;
        this.pan = pan;
    }

    public boolean tonal() {
        return base >= 0;
    }

    public int low() {
        return base - 12;
    }

    public int high() {
        return base + 12;
    }

    /** Moves a note by whole octaves into this instrument's two-octave range. */
    public int fold(int midi) {
        if (!tonal()) return midi;
        while (midi < low()) midi += 12;
        while (midi > high()) midi -= 12;
        return midi;
    }

    /** The playback pitch for a note (folded into range), 0.5 to 2.0. */
    public float pitch(int midi) {
        return (float) Math.pow(2, (fold(midi) - base) / 12.0);
    }

    /** "C4" = 60, "F#3", "Bb5", "C#2". */
    public static int note(String name) {
        int i = "C D EF G A B".indexOf(Character.toUpperCase(name.charAt(0)));
        if (i < 0) throw new IllegalArgumentException("Not a note: " + name);
        int at = 1;
        if (name.length() > 2 && (name.charAt(1) == '#' || name.charAt(1) == 'b')) {
            i += name.charAt(1) == '#' ? 1 : -1;
            at = 2;
        }
        return 12 * (Integer.parseInt(name.substring(at)) + 1) + i;
    }
}
