package com.grailwar.core;

import net.minecraft.network.chat.Component;

/** How a contracted servant behaves. */
public enum Stance {
    /** Follows the master, defends them and attacks what the master attacks. */
    GUARD("guard"),
    /** Additionally hunts any hostile monster nearby. */
    AGGRESSIVE("aggressive"),
    /** Holds position and only defends itself. */
    HOLD("hold"),
    /** Never initiates combat. */
    PASSIVE("passive");

    public final String id;

    Stance(String id) {
        this.id = id;
    }

    public Stance next() {
        return values()[(ordinal() + 1) % values().length];
    }

    public Component displayName() {
        return Component.translatable("grailwar.stance." + id);
    }

    public static Stance byId(int i) {
        return values()[Math.floorMod(i, values().length)];
    }
}
