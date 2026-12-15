package com.grailwar.magus;

import net.minecraft.network.chat.Component;

/**
 * Every piece of magecraft a player magus can work. Common spells are open to anyone with circuits; family crafts
 * come down a bloodline's Magic Crest; origin crafts need the right origin; a Reality Marble needs both the origin and
 * long practice. Costs are mana from the same circuits that keep a Servant in the world.
 */
public enum Spell {
    // ---------------------------------------------------------------- common: taught in every workshop
    GANDR("gandr", Kind.COMMON, 6, 8, 0, 0xFF5A1020),
    REINFORCEMENT("reinforcement", Kind.COMMON, 25, 600, 0, 0xFF4ADFA0),
    ANALYSIS("analysis", Kind.COMMON, 8, 200, 0, 0xFF6AD8FF),
    HEALING("healing", Kind.COMMON, 22, 160, 0, 0xFF8AF07A),
    SUGGESTION("suggestion", Kind.COMMON, 15, 300, 0, 0xFFE0A0FF),
    BOUNDED_FIELD("bounded_field", Kind.COMMON, 35, 900, 10, 0xFFB8C8FF),

    // ---------------------------------------------------------------- family crafts, carried in a Magic Crest
    JEWEL("jewel", Kind.FAMILY, 18, 40, 0, 0xFFFF3A6A),
    FINN_SHOT("finn_shot", Kind.FAMILY, 22, 60, 10, 0xFF200810),
    DRAIN("drain", Kind.FAMILY, 18, 80, 0, 0xFF7A3AA8),
    WORM_SWARM("worm_swarm", Kind.FAMILY, 28, 240, 0, 0xFF5A3A5A),
    STORCH_RITTER("storch_ritter", Kind.FAMILY, 40, 400, 6, 0xFFE8F0FF),
    VOLUMEN_HYDRARGYRUM("volumen_hydrargyrum", Kind.FAMILY, 40, 400, 0, 0xFFC8D0DC),
    TIME_ALTER("time_alter", Kind.FAMILY, 30, 500, 0, 0xFFE8C060),
    RUNE_FIRE("rune_fire", Kind.FAMILY, 22, 80, 0, 0xFFFF7A30),
    MAGIC_BULLET("magic_bullet", Kind.FAMILY, 14, 30, 0, 0xFF34A7FF),
    BLACK_KEYS("black_keys", Kind.FAMILY, 12, 40, 0, 0xFFE0E4F0),
    BAPTISM_RITE("baptism_rite", Kind.FAMILY, 45, 400, 16, 0xFFFFF0B0),
    CURSE("curse", Kind.FAMILY, 20, 160, 0, 0xFF3A0A2A),
    BRONZE_LINK("bronze_link", Kind.FAMILY, 26, 120, 4, 0xFFC08040),
    PLOY("ploy", Kind.FAMILY, 24, 200, 0, 0xFF8ED9BB),

    // ---------------------------------------------------------------- crafts an origin or element opens
    PROJECTION("projection", Kind.ORIGIN, 20, 60, 6, 0xFF6AB0FF),
    ORIGIN_BULLET("origin_bullet", Kind.ORIGIN, 35, 200, 8, 0xFFD84040),
    MYSTIC_EYES("mystic_eyes", Kind.ORIGIN, 30, 600, 0, 0xFF4A8AFF),
    SHADOW_BIND("shadow_bind", Kind.ORIGIN, 26, 240, 0, 0xFF3A1A5A),

    // ---------------------------------------------------------------- Reality Marble
    UNLIMITED_BLADE_WORKS("unlimited_blade_works", Kind.MARBLE, 100, 3600, 40, 0xFFE07A3A),

    // ---------------------------------------------------------------- added later: kept at the end so the crafts above
    // keep their places (the wheel's selection is saved by position); the wheel still lists them by kind
    FAMILIAR("familiar", Kind.COMMON, 10, 300, 0, 0xFF8AA6C8),
    GOLEM("golem", Kind.FAMILY, 45, 1200, 20, 0xFF9A8A6A),
    ELEMENTAL("elemental", Kind.ORIGIN, 14, 50, 0, 0xFFE0C080),
    STASIS("stasis", Kind.ORIGIN, 30, 400, 8, 0xFF8AD0D8),
    BLOOD_OFFERING("blood_offering", Kind.FAMILY, 0, 300, 0, 0xFFB0182A),
    BAJIQUAN("bajiquan", Kind.FAMILY, 6, 50, 0, 0xFFE8D8B8),
    FRAGARACH("fragarach", Kind.FAMILY, 40, 900, 0, 0xFFE8D070),
    PLUNDER("plunder", Kind.FAMILY, 18, 120, 0, 0xFFC8182A),
    ETHER_LITE("ether_lite", Kind.FAMILY, 8, 24, 0, 0xFFB8F0FF),
    DIVIDED_THOUGHT("divided_thought", Kind.FAMILY, 25, 600, 0, 0xFF7AD8C8),
    /** The Nanaya killing art: the knife thrown first, the body already above and behind while the eyes follow it. */
    GOKUSHI("gokushi", Kind.FAMILY, 20, 260, 0, 0xFFB8C0D8),
    /** Eight cuts in the space of one breath, gliding in low. */
    HACHITENSHO("hachitensho", Kind.FAMILY, 10, 110, 0, 0xFFD8DCE8);

    public enum Kind { COMMON, FAMILY, ORIGIN, MARBLE }

    public final String id;
    public final Kind kind;
    public final int mana;
    public final int cooldown;
    /** Ticks of chanting before the spell takes hold (0: instant). */
    public final int chant;
    public final int color;

    Spell(String id, Kind kind, int mana, int cooldown, int chant, int color) {
        this.id = id;
        this.kind = kind;
        this.mana = mana;
        this.cooldown = cooldown;
        this.chant = chant;
        this.color = color;
    }

    public Component displayName() {
        return Component.translatable("grailwar.spell." + id);
    }

    public Component description() {
        return Component.translatable("grailwar.spell." + id + ".desc");
    }

    public static Spell byId(String id) {
        for (Spell s : values()) if (s.id.equals(id)) return s;
        return null;
    }

    public static Spell byOrdinal(int i) {
        return i >= 0 && i < values().length ? values()[i] : null;
    }
}
