package com.grailwar.core;

import net.minecraft.network.chat.Component;

public enum ServantClass {
    SABER("saber", 0xFF4A7BE0, 0xFFF2D27A),
    ARCHER("archer", 0xFFE0B030, 0xFFC0392B),
    LANCER("lancer", 0xFF2B5FD9, 0xFFE03A3A),
    RIDER("rider", 0xFF9B59B6, 0xFFF5F0FF),
    CASTER("caster", 0xFF8E44AD, 0xFFB57BFF),
    ASSASSIN("assassin", 0xFF6A7BA0, 0xFFE8E8F0),
    BERSERKER("berserker", 0xFFC0392B, 0xFF2B0A0A),
    SHIELDER("shielder", 0xFF4682B4, 0xFFFFFFFF),
    RULER("ruler", 0xFFFFF8DC, 0xFFFFD700),
    EXECUTOR("executor", 0xFF8B0000, 0xFFFFFFFF),
    AVENGER("avenger", 0xFF8B008B, 0xFFD700FF),
    PRETENDER("pretender", 0xFF6A5ACD, 0xFFE0D8FF),
    UNBEAST("unbeast", 0xFFB8B4D0, 0xFFFF8A4C),
    ALTER_EGO("alter_ego", 0xFFE066AA, 0xFF8A2BE2),
    MOON_CANCER("moon_cancer", 0xFF8A2BE2, 0xFFFF1493);

    public final String id;
    public final int color;
    public final int accent;

    ServantClass(String id, int color, int accent) {
        this.id = id;
        this.color = color;
        this.accent = accent;
    }

    public Component displayName() {
        return Component.translatable("grailwar.class." + id);
    }
}
