package com.grailwar;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Two config files. The server file (per world, synced to clients that join) holds the rules everyone in a
 * multiplayer world shares: damage, spawning and what Noble Phantasms may do to the terrain. The client file holds
 * each player's own taste in screen effects.
 */
public final class GWConfig {
    private static final ModConfigSpec.Builder S = new ModConfigSpec.Builder();

    public static final ModConfigSpec.DoubleValue SERVANT_DAMAGE_VS_PLAYERS = S
            .comment("Damage multiplier for servant attacks against players.")
            .defineInRange("servantDamageVsPlayers", 0.5, 0.0, 10.0);
    public static final ModConfigSpec.DoubleValue ROGUE_HEALTH_MULTIPLIER = S
            .comment("Health multiplier for rogue (hostile) servants.")
            .defineInRange("rogueHealthMultiplier", 2.0, 0.1, 20.0);
    public static final ModConfigSpec.IntValue SEAL_REGEN_TICKS = S
            .comment("Ticks for one Command Seal to regenerate (24000 = one Minecraft day). 0 disables regeneration.")
            .defineInRange("commandSealRegenTicks", 24000, 0, Integer.MAX_VALUE);
    public static final ModConfigSpec.IntValue SERVANT_RESPAWN_TICKS = S
            .comment("Ticks before a fallen servant can re-materialize.")
            .defineInRange("servantRespawnTicks", 6000, 0, Integer.MAX_VALUE);
    public static final ModConfigSpec.DoubleValue ROGUE_SPAWN_CHANCE = S
            .comment("Chance per night-minute that a rogue servant appears near a Master (0 disables).")
            .defineInRange("rogueSpawnChance", 0.02, 0.0, 1.0);
    public static final ModConfigSpec.DoubleValue RIVAL_MASTER_CHANCE = S
            .comment("Chance per night-minute that a rival Master and their Servant come for a Master (0 disables; at most once a day).")
            .defineInRange("rivalMasterChance", 0.05, 0.0, 1.0);
    public static final ModConfigSpec.DoubleValue BROKER_CHANCE = S
            .comment("Chance per minute that a broker of the Mage's Association comes by with his wares (0 disables; at most once every two days).")
            .defineInRange("brokerChance", 0.04, 0.0, 1.0);
    public static final ModConfigSpec.BooleanValue TERRAIN_DESTRUCTION = S
            .comment("Let Noble Phantasms blast craters and trenches into the terrain. Blocks with contents (chests,",
                    "furnaces...) and unbreakable or very hard blocks are never touched, and the mobGriefing gamerule",
                    "and claim mods can still forbid it.")
            .define("terrainDestruction", true);
    public static final ModConfigSpec.DoubleValue TERRAIN_SCALE = S
            .comment("Size multiplier for craters and trenches.")
            .defineInRange("terrainScale", 1.0, 0.25, 3.0);
    /**
     * Off unless a server asks for it. The key is not the one older versions wrote (terrainRestoreSeconds, 45 by
     * default), so a world made back then stops healing its craters as well.
     */
    public static final ModConfigSpec.IntValue TERRAIN_RESTORE_SECONDS = S
            .comment("0 (the default) keeps blasted terrain the way a battle left it, for good. Any other number is how many",
                    "seconds pass before it grows back, bottom layer first.")
            .defineInRange("terrainRegrowSeconds", 0, 0, 3600);
    public static final ModConfigSpec.BooleanValue TERRAIN_SCORCH = S
            .comment("Leave scorched, molten, frozen or shadowed ground around craters.")
            .define("terrainScorch", true);
    public static final ModConfigSpec.IntValue TERRAIN_MAX_BLOCKS = S
            .comment("Most blocks a single blast may remove.")
            .defineInRange("terrainMaxBlocks", 900, 16, 6000);

    public static final ModConfigSpec.DoubleValue NP_SCALE = S
            .comment("Size multiplier for Noble Phantasms: their effects, the area they hit and, more gently, their craters.")
            .defineInRange("npScale", 1.6, 0.5, 3.0);
    public static final ModConfigSpec.DoubleValue NP_DAMAGE = S
            .comment("Damage multiplier for Noble Phantasms.")
            .defineInRange("npDamage", 1.75, 0.1, 10.0);

    public static final ModConfigSpec SERVER_SPEC = S.build();

    private static final ModConfigSpec.Builder C = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue CINEMATIC_BARS = C
            .comment("Show cinematic letterbox bars during Noble Phantasms.")
            .define("cinematicBars", true);
    public static final ModConfigSpec.DoubleValue SCREEN_SHAKE = C
            .comment("Camera shake intensity multiplier.")
            .defineInRange("screenShake", 1.0, 0.0, 3.0);
    public static final ModConfigSpec.DoubleValue FLASH_INTENSITY = C
            .comment("Screen flash intensity multiplier.")
            .defineInRange("flashIntensity", 1.0, 0.0, 1.0);
    public static final ModConfigSpec.BooleanValue PHANTASM_GRADING = C
            .comment("Recolor the sky and apply full-screen color grading, radial blur and chromatic aberration during Noble Phantasms.")
            .define("phantasmGrading", true);
    public static final ModConfigSpec.BooleanValue IMPACT_FRAMES = C
            .comment("Show brief high-contrast ink frames when a Noble Phantasm lands (at most two flashes per second).")
            .define("impactFrames", true);
    public static final ModConfigSpec.BooleanValue NP_CUT_INS = C
            .comment("Slide the servant across a coloured band when a Noble Phantasm begins, like a cut-in.")
            .define("npCutIns", true);
    public static final ModConfigSpec.BooleanValue VOXEL_MODELS = C
            .comment("Build each character's hair and outer layer out of small 3D blocks instead of drawing it flat on the body.")
            .define("voxelModels", true);
    public static final ModConfigSpec.BooleanValue WORLD_SHADER = C
            .comment("The mod's own shader: bloom from lamps, fire and crafts, light shafts from the sun and moon, a grade that follows",
                     "the time of day (gold at dusk, deep blue on moonlit nights), distance haze and a soft vignette. It stands aside",
                     "by itself when a shader pack loader (Iris or Oculus) is installed. Toggle it in game with F7.")
            .define("worldShader", true);
    public static final ModConfigSpec.DoubleValue SHADER_STRENGTH = C
            .comment("How strongly the world shader grades colour and contrast (0 to 1).")
            .defineInRange("shaderStrength", 1.0, 0.0, 1.0);
    public static final ModConfigSpec.BooleanValue SHADER_BLOOM = C
            .comment("Let bright things glow in the world shader.")
            .define("shaderBloom", true);
    public static final ModConfigSpec.BooleanValue SHADER_RAYS = C
            .comment("Light shafts from the sun and moon in the world shader.")
            .define("shaderRays", true);
    public static final ModConfigSpec.BooleanValue BLOCK_DEBRIS = C
            .comment("Show flying chunks of the real blocks when a Noble Phantasm blasts the terrain.")
            .define("blockDebris", true);

    // --- UI scaling options ---
    public static final ModConfigSpec.DoubleValue UI_SCALE_GLOBAL = C
            .comment("Global UI scale multiplier (0.5 to 2.0). Affects all mod UI elements.")
            .defineInRange("uiScaleGlobal", 1.0, 0.5, 2.0);
    public static final ModConfigSpec.DoubleValue UI_SCALE_HUD = C
            .comment("HUD-specific scale multiplier (0.5 to 2.0). Multiplied with global scale.")
            .defineInRange("uiScaleHud", 1.0, 0.5, 2.0);
    public static final ModConfigSpec.DoubleValue UI_SCALE_GRIMOIRE = C
            .comment("Grimoire screen scale multiplier (0.5 to 2.0). Multiplied with global scale.")
            .defineInRange("uiScaleGrimoire", 1.0, 0.5, 2.0);
    public static final ModConfigSpec.DoubleValue UI_SCALE_SKILL_BAR = C
            .comment("Possession skill bar scale multiplier (0.5 to 2.0). Multiplied with global scale.")
            .defineInRange("uiScaleSkillBar", 1.0, 0.5, 2.0);
    public static final ModConfigSpec.DoubleValue UI_SCALE_SKILL_WHEEL = C
            .comment("Skill wheel scale multiplier (0.5 to 2.0). Multiplied with global scale.")
            .defineInRange("uiScaleSkillWheel", 1.0, 0.5, 2.0);
    public static final ModConfigSpec.IntValue UI_MIN_FONT_SIZE = C
            .comment("Minimum font size in pixels (8-16). Prevents text from becoming unreadable at small GUI scales.")
            .defineInRange("uiMinFontSize", 10, 8, 16);
    public static final ModConfigSpec.BooleanValue UI_DYNAMIC_SCALING = C
            .comment("Automatically scale UI based on GUI scale setting. When off, uses fixed multipliers above.")
            .define("uiDynamicScaling", true);
    public static final ModConfigSpec.BooleanValue UI_SHOW_SERVANT_PORTRAIT = C
            .comment("Show servant portrait in the HUD and possession bar.")
            .define("uiShowServantPortrait", true);
    public static final ModConfigSpec.BooleanValue UI_SKILL_BAR_TOOLTIPS = C
            .comment("Show skill tooltips when hovering over skill icons in the possession bar.")
            .define("uiSkillBarTooltips", true);
    public static final ModConfigSpec.IntValue UI_SKILL_BAR_SLOTS = C
            .comment("Number of skill slots in the possession bar (3-8). Requires server support for more than 3.")
            .defineInRange("uiSkillBarSlots", 6, 3, 8);

    public static final ModConfigSpec.BooleanValue ORIGINAL_SCORE = C
            .comment("Play the mod's own score in place of the vanilla music: battle music when servants fight nearby, a night theme",
                     "during the Grail War, the summoning ritual at a prepared circle and a waltz in the amusement park. Follows the Music volume slider.")
            .define("originalScore", true);

    public static final ModConfigSpec.BooleanValue NOTE_BLOCK_SOUNDS = C
            .comment("Play every Grail War sound and the score on note blocks and other vanilla sounds, layered and sequenced",
                     "tick by tick. Turn off for the synthesized recordings instead.")
            .define("noteBlockSounds", true);

    public static final ModConfigSpec CLIENT_SPEC = C.build();

    private GWConfig() {}
}
