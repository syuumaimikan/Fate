package com.grailwar.magus;

import net.minecraft.network.chat.Component;

/** A magus's elemental attribute (属性): which of the five great elements (or rarer ones) their circuits run toward. */
public enum Element {
    FIRE("fire", 0xFFFF6A3A),
    WATER("water", 0xFF3AA8FF),
    EARTH("earth", 0xFFC89A50),
    WIND("wind", 0xFF9AF0C8),
    ETHER("ether", 0xFFE8E0FF),
    /** All five at once: the rarest gift of a magus line (Average One). */
    AVERAGE_ONE("average_one", 0xFFFFD86A),
    /** Imaginary Numbers: shadows and things that are not there. */
    IMAGINARY("imaginary", 0xFF6A2AA8),
    /** Hollow / fictitious elements: what can exist but does not. */
    VOID("void", 0xFF2A2440),
    /** Shirou's line: the element of swords. */
    SWORD("sword", 0xFFD8DDE8);

    public final String id;
    public final int color;

    Element(String id, int color) {
        this.id = id;
        this.color = color;
    }

    public Component displayName() {
        return Component.translatable("grailwar.magus.element." + id);
    }

    public static Element byId(String id) {
        for (Element e : values()) if (e.id.equals(id)) return e;
        return FIRE;
    }
}
