package com.grailwar;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class GWConfig {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue NP_BLOCK_DAMAGE = B
            .comment("Allow Noble Phantasms (Excalibur, Enuma Elish, Bellerophon...) to carve terrain. Also requires the mobGriefing gamerule.")
            .define("noblePhantasmBlockDamage", false);
    public static final ModConfigSpec.DoubleValue SERVANT_DAMAGE_VS_PLAYERS = B
            .comment("Damage multiplier for servant attacks against players.")
            .defineInRange("servantDamageVsPlayers", 0.5, 0.0, 10.0);
    public static final ModConfigSpec.DoubleValue ROGUE_HEALTH_MULTIPLIER = B
            .comment("Health multiplier for rogue (hostile) servants.")
            .defineInRange("rogueHealthMultiplier", 2.0, 0.1, 20.0);
    public static final ModConfigSpec.IntValue SEAL_REGEN_TICKS = B
            .comment("Ticks for one Command Seal to regenerate (24000 = one Minecraft day). 0 disables regeneration.")
            .defineInRange("commandSealRegenTicks", 24000, 0, Integer.MAX_VALUE);
    public static final ModConfigSpec.IntValue SERVANT_RESPAWN_TICKS = B
            .comment("Ticks before a fallen servant can re-materialize.")
            .defineInRange("servantRespawnTicks", 6000, 0, Integer.MAX_VALUE);
    public static final ModConfigSpec.DoubleValue ROGUE_SPAWN_CHANCE = B
            .comment("Chance per night-minute that a rogue servant appears near a Master (0 disables).")
            .defineInRange("rogueSpawnChance", 0.02, 0.0, 1.0);
    public static final ModConfigSpec.BooleanValue CINEMATIC_BARS = B
            .comment("Show cinematic letterbox bars during Noble Phantasms.")
            .define("cinematicBars", true);
    public static final ModConfigSpec.DoubleValue SCREEN_SHAKE = B
            .comment("Camera shake intensity multiplier.")
            .defineInRange("screenShake", 1.0, 0.0, 3.0);
    public static final ModConfigSpec.DoubleValue FLASH_INTENSITY = B
            .comment("Screen flash intensity multiplier.")
            .defineInRange("flashIntensity", 1.0, 0.0, 1.0);
    public static final ModConfigSpec.BooleanValue PHANTASM_GRADING = B
            .comment("Recolor the sky and apply full-screen color grading, radial blur and chromatic aberration during Noble Phantasms.")
            .define("phantasmGrading", true);
    public static final ModConfigSpec.BooleanValue IMPACT_FRAMES = B
            .comment("Show brief high-contrast ink frames when a Noble Phantasm lands (at most two flashes per second).")
            .define("impactFrames", true);
    public static final ModConfigSpec.BooleanValue NP_CUT_INS = B
            .comment("Slide the servant across a coloured band when a Noble Phantasm begins, like a cut-in.")
            .define("npCutIns", true);

    public static final ModConfigSpec SPEC = B.build();

    private GWConfig() {}
}
