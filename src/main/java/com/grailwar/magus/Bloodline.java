package com.grailwar.magus;

import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;

import java.util.List;

/**
 * The house a player is born into. It fixes how many Magic Circuits they carry and how good they are, which element
 * the circuits lean toward, the crafts written into the family's Magic Crest, and the odds of each origin. Old houses
 * are rare; most magi are the first or second of their line.
 */
public enum Bloodline {
    /** A family that never knew it had circuits: a first-generation magus. */
    COMMONER("commoner", 30, 8, 16, 1, 0xFFB0A898,
            List.of(Element.FIRE, Element.WATER, Element.EARTH, Element.WIND), List.of()),
    /** Two or three generations in: a modest crest of curses and wards. */
    UPSTART("upstart", 18, 14, 24, 2, 0xFF9AA0B8,
            List.of(Element.FIRE, Element.WATER, Element.EARTH, Element.WIND, Element.ETHER), List.of(Spell.CURSE)),
    /** Second Owner of Fuyuki: jewels charged over years, and the rare Average One. */
    TOHSAKA("tohsaka", 6, 36, 44, 5, 0xFFD8203A,
            List.of(Element.AVERAGE_ONE, Element.AVERAGE_ONE, Element.AVERAGE_ONE, Element.IMAGINARY), List.of(Spell.JEWEL)),
    /** The Finnish house of jewels, two of everything, and a curse that hits like a fist. */
    EDELFELT("edelfelt", 5, 34, 42, 5, 0xFF3A70D8,
            List.of(Element.AVERAGE_ONE, Element.EARTH, Element.WIND), List.of(Spell.JEWEL, Spell.FINN_SHOT)),
    /** A declining line kept alive by its worms: water and absorption. */
    MATOU("matou", 6, 18, 26, 3, 0xFF5A3A78,
            List.of(Element.WATER), List.of(Spell.DRAIN, Spell.WORM_SWARM)),
    /** The alchemists of the winter castle: circuits beyond any human house. */
    EINZBERN("einzbern", 4, 60, 90, 6, 0xFFE8E8F8,
            List.of(Element.ETHER, Element.WATER), List.of(Spell.STORCH_RITTER, Spell.HEALING)),
    /** A Lord's house of the Clock Tower: wind and water, and quicksilver that thinks. */
    ARCHIBALD("archibald", 4, 30, 40, 5, 0xFFB8C0D0,
            List.of(Element.WIND, Element.WATER), List.of(Spell.VOLUMEN_HYDRARGYRUM)),
    /** A line that studied time, and the hunter it produced. */
    EMIYA("emiya", 5, 20, 27, 2, 0xFFB84A2A,
            List.of(Element.FIRE, Element.EARTH, Element.SWORD), List.of(Spell.TIME_ALTER)),
    /** Runes, puppets and magic bullets: the house of the Blue. */
    AOZAKI("aozaki", 3, 40, 60, 5, 0xFF2A6AE8,
            List.of(Element.FIRE, Element.ETHER), List.of(Spell.RUNE_FIRE, Spell.MAGIC_BULLET)),
    /** Not magi at all: a house of demon hunters whose eyes see where things end. */
    RYOUGI("ryougi", 2, 6, 12, 2, 0xFF4A6AC8,
            List.of(Element.VOID), List.of(Spell.MYSTIC_EYES)),
    /** A family that serves the Church: Black Keys, the rite that returns the dead to rest, and a fist trained to kill. */
    EXECUTOR("executor", 4, 20, 30, 3, 0xFF2A2A30,
            List.of(Element.FIRE, Element.EARTH), List.of(Spell.BLACK_KEYS, Spell.BAPTISM_RITE, Spell.BAJIQUAN)),
    /** The thousand-year clan that broke from the Clock Tower: golems and bronze arms. */
    YGGDMILLENNIA("yggdmillennia", 4, 22, 32, 3, 0xFF6A8A3A,
            List.of(Element.EARTH, Element.FIRE), List.of(Spell.BRONZE_LINK, Spell.GOLEM)),
    /** A Japanese house of black magic, which pays for its craft in blood. */
    SAJYOU("sajyou", 3, 30, 40, 4, 0xFF8A1A2A,
            List.of(Element.EARTH, Element.WATER), List.of(Spell.CURSE, Spell.BLOOD_OFFERING)),
    /** The last witch of an old house: Ploys out of fairy tales. */
    KUONJI("kuonji", 2, 26, 34, 4, 0xFF2A4A3A,
            List.of(Element.ETHER), List.of(Spell.PLOY)),
    /** A house that has carried one Mystic Code down from the age of gods, and runes for a fighter's fists. */
    FRAGA("fraga", 2, 24, 34, 5, 0xFFC8A040,
            List.of(Element.FIRE, Element.EARTH), List.of(Spell.FRAGARACH, Spell.RUNE_FIRE)),
    /** Not magi: an old house with the blood of demons in it, and red hair that robs the heat from what it sees. */
    TOHNO("tohno", 2, 10, 18, 3, 0xFFB01828,
            List.of(Element.FIRE), List.of(Spell.PLUNDER)),
    /** Alchemists of the Atlas Institute: thought split into many lines, and a thread finer than a hair. */
    ATLAS("atlas", 2, 22, 30, 4, 0xFF4AA8A0,
            List.of(Element.ETHER, Element.EARTH), List.of(Spell.ETHER_LITE, Spell.DIVIDED_THOUGHT)),
    /** Demon hunters, not magi: barely any circuits, and a body trained for generations to kill what is not human. */
    NANAYA("nanaya", 2, 4, 10, 2, 0xFF3A3E52,
            List.of(Element.WIND), List.of(Spell.GOKUSHI, Spell.HACHITENSHO));

    public final String id;
    public final int weight;
    public final int circuitsMin, circuitsMax;
    /** Circuit quality, 1 (E) to 6 (A+). */
    public final int quality;
    public final int color;
    public final List<Element> elements;
    /** Crafts written into the family's Magic Crest. */
    public final List<Spell> crest;

    Bloodline(String id, int weight, int circuitsMin, int circuitsMax, int quality, int color, List<Element> elements, List<Spell> crest) {
        this.id = id;
        this.weight = weight;
        this.circuitsMin = circuitsMin;
        this.circuitsMax = circuitsMax;
        this.quality = quality;
        this.color = color;
        this.elements = elements;
        this.crest = crest;
    }

    public Component displayName() {
        return Component.translatable("grailwar.magus.bloodline." + id);
    }

    public Component description() {
        return Component.translatable("grailwar.magus.bloodline." + id + ".desc");
    }

    /** The origin a child of this house is born with; most are never awakened. */
    public Origin rollOrigin(RandomSource r, Element element) {
        float x = r.nextFloat();
        return switch (this) {
            case EMIYA -> element == Element.SWORD ? Origin.SWORD : x < 0.6f ? Origin.SEVER_BIND : Origin.DORMANT;
            case MATOU -> x < 0.5f ? Origin.ABSORPTION : Origin.DORMANT;
            case RYOUGI -> Origin.NOTHINGNESS;
            case ARCHIBALD, EINZBERN -> x < 0.15f ? Origin.STILLNESS : Origin.DORMANT;
            default -> x < 0.03f ? Origin.SWORD : x < 0.06f ? Origin.SEVER_BIND : x < 0.1f ? Origin.STILLNESS
                    : x < 0.13f ? Origin.ABSORPTION : Origin.DORMANT;
        };
    }

    public static Bloodline roll(RandomSource r) {
        int total = 0;
        for (Bloodline b : values()) total += b.weight;
        int pick = r.nextInt(total);
        for (Bloodline b : values()) {
            pick -= b.weight;
            if (pick < 0) return b;
        }
        return COMMONER;
    }

    public static Bloodline byId(String id) {
        for (Bloodline b : values()) if (b.id.equals(id)) return b;
        return null;
    }

    public static String rank(int quality) {
        return switch (quality) {
            case 1 -> "E";
            case 2 -> "D";
            case 3 -> "C";
            case 4 -> "B";
            case 5 -> "A";
            default -> "A+";
        };
    }
}
