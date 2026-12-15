package com.grailwar.magus;

import net.minecraft.network.chat.Component;

/**
 * Origin (起源): the impulse a soul was born from. Most people never feel theirs; a magus who does is pushed by it,
 * and a few origins open magecraft no study could reach.
 */
public enum Origin {
    /** Not awakened: the commonest fate. */
    DORMANT("dormant", 0xFF9A9088),
    /** Sword: Projection comes as easily as breathing, and the inner world is a hill of blades. */
    SWORD("sword", 0xFFD8DDE8),
    /** Severance and Binding: what is cut is joined back wrong. Ground into bullets it wrecks circuits. */
    SEVER_BIND("sever_bind", 0xFFD84040),
    /** Absorption: draining others feeds the drinker. */
    ABSORPTION("absorption", 0xFF7A4AA8),
    /** Nothingness: closest to the void that every line of death leads back to. */
    NOTHINGNESS("nothingness", 0xFF4A6AC8),
    /** Stillness: what is held stays held; bounded fields last longer. */
    STILLNESS("stillness", 0xFF8AD0D8);

    public final String id;
    public final int color;

    Origin(String id, int color) {
        this.id = id;
        this.color = color;
    }

    public Component displayName() {
        return Component.translatable("grailwar.magus.origin." + id);
    }

    public static Origin byId(String id) {
        for (Origin o : values()) if (o.id.equals(id)) return o;
        return DORMANT;
    }
}
