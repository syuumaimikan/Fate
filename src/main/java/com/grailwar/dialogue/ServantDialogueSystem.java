package com.grailwar.dialogue;

import com.grailwar.core.ServantType;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.master.MasterData;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * Servant Dialogue System - Handles servant-specific dialogue lines for various events.
 * Supports configurable dialogue pools, conditions, and master-specific lines.
 * Lines are loaded from JSON config files and can be extended via datapacks.
 */
public class ServantDialogueSystem {
    private static final Map<ServantType, ServantDialogue> dialogueDatabase = new ConcurrentHashMap<>();
    private static final Map<UUID, DialogueState> playerDialogueStates = new ConcurrentHashMap<>();

    public record ServantDialogue(
            ServantType type,
            Map<DialogueTrigger, List<DialogueLine>> lines,
            Map<String, List<DialogueLine>> masterSpecificLines, // keyed by master name/UUID
            Map<String, List<DialogueLine>> relationshipLines, // keyed by other servant type
            List<DialogueLine> defaultLines
    ) {}

    public enum DialogueTrigger {
        // Combat triggers
        SPAWN,                    // When summoned
        NP_CHARGE_START,          // NP charging begins
        NP_CHARGE_COMPLETE,       // NP fully charged
        NP_ACTIVATE,              // NP activated
        NP_CLASH,                 // NP clash occurs
        NP_CLASH_WIN,             // Won NP clash
        NP_CLASH_LOSE,            // Lost NP clash
        NP_CLASH_PERFECT,         // Perfect clash
        SKILL_1_USE,              // Skill 1 used
        SKILL_2_USE,              // Skill 2 used
        SKILL_3_USE,              // Skill 3 used
        SKILL_4_USE,              // Skill 4 used
        SKILL_5_USE,              // Skill 5 used
        SKILL_6_USE,              // Skill 6 used
        SKILL_7_USE,              // Skill 7 used
        SKILL_8_USE,              // Skill 8 used
        SKILL_SYNERGY,            // Skill synergy activated
        ATTACK_COMBO_START,       // Starting combo
        ATTACK_COMBO_END,         // Finishing combo
        CRITICAL_HIT,             // Landed critical
        DODGE_ATTACK,             // Dodged attack
        BLOCK_ATTACK,             // Blocked attack
        LOW_HEALTH,               // Below 30% HP
        NEAR_DEATH,               // Below 10% HP
        HEAL_RECEIVED,            // Received healing
        BUFF_RECEIVED,            // Received buff
        DEBUFF_RECEIVED,          // Received debuff
        KILL_ENEMY,               // Killed enemy
        ALLY_DIED,                // Ally died
        MASTER_IN_DANGER,         // Master low HP
        MASTER_DIED,              // Master died

        // Social triggers
        CONTRACT_FORM,            // Contract formed
        CONTRACT_BREAK,           // Contract broken
        COMMAND_SEAL_USE,         // Command Seal used
        FIRST_MEETING,            // First meeting with master
        BOND_LEVEL_UP,            // Bond level increased
        DAWN,                     // Morning
        DUSK,                     // Evening
        NIGHT,                    // Night
        SPECIAL_DAY,              // Birthday/anniversary

        // Interaction triggers
        PAT_HEAD,                 // Player pats head
        FEED,                     // Player feeds
        GIFT_GIVEN,               // Player gives gift
        INSPECT,                  // Player inspects
        IDLE_LONG,                // Idle for long time
        WALK_TOGETHER,            // Walking with master
        COMBAT_TOGETHER,          // Fighting alongside master

        // Fate-specific triggers
        VS_SPECIFIC_SERVANT,      // Fighting specific servant (keyed by type)
        VS_CLASS_ADVANTAGE,       // Fighting class advantage
        VS_CLASS_DISADVANTAGE,    // Fighting class disadvantage
        HOLY_GRAIL_WAR_START,     // War begins
        HOLY_GRAIL_WAR_END,       // War ends
        MASTER_BETRAYAL,          // Master betrays
        SERVANT_BETRAYAL,         // Servant betrays
        TRUE_NAME_REVEALED,       // True name revealed
        NOBLE_PHANTASM_REVEALED,  // NP name revealed
    }

    public record DialogueLine(
            String id,
            String textKey,           // Translation key
            int weight,               // Selection weight (higher = more likely)
            List<DialogueCondition> conditions, // Conditions for this line to be valid
            int cooldown,             // Cooldown in seconds (0 = no cooldown)
            boolean oncePerBattle,    // Only once per battle
            boolean oncePerSummon,    // Only once per summon
            ChatFormatting formatting, // Text formatting
            String[] args             // Format arguments (e.g., {master}, {enemy})
    ) {}

    public interface DialogueCondition {
        boolean test(ServantEntity servant, LivingEntity target, Map<String, Object> context);
    }

    public static class DialogueState {
        private final Map<String, Long> lineCooldowns = new HashMap<>();
        private final Set<String> usedOncePerBattle = Collections.synchronizedSet(new HashSet<>());
        private final Set<String> usedOncePerSummon = Collections.synchronizedSet(new HashSet<>());
        private int bondLevel = 0;
        private long lastDialogueTime = 0;
        private int dialogueCount = 0;

        public boolean isOnCooldown(String lineId) {
            Long lastUse = lineCooldowns.get(lineId);
            if (lastUse == null) return false;
            return System.currentTimeMillis() - lastUse < 1000; // Will check actual cooldown in canUse
        }

        public void markUsed(String lineId, int cooldownSeconds) {
            lineCooldowns.put(lineId, System.currentTimeMillis() + cooldownSeconds * 1000L);
        }

        public boolean canUse(String lineId, boolean oncePerBattle, boolean oncePerSummon) {
            if (oncePerBattle && usedOncePerBattle.contains(lineId)) return false;
            if (oncePerSummon && usedOncePerSummon.contains(lineId)) return false;

            Long lastUse = lineCooldowns.get(lineId);
            if (lastUse != null && System.currentTimeMillis() < lastUse) return false;

            return true;
        }

        public void markUsedBattle(String lineId) { usedOncePerBattle.add(lineId); }
        public void markUsedSummon(String lineId) { usedOncePerSummon.add(lineId); }
        public void resetBattle() { usedOncePerBattle.clear(); }
        public void resetSummon() { usedOncePerBattle.clear(); usedOncePerSummon.clear(); }
    }

    /**
     * Registers dialogue for a servant type.
     */
    public static void registerDialogue(ServantType type, ServantDialogue dialogue) {
        dialogueDatabase.put(type, dialogue);
    }

    /**
     * Gets a random valid dialogue line for the given trigger and context.
     */
    public static Optional<DialogueLine> getDialogueLine(ServantEntity servant, DialogueTrigger trigger,
                                                          LivingEntity target, Map<String, Object> context) {
        ServantDialogue dialogue = dialogueDatabase.get(servant.servantType());
        if (dialogue == null) return Optional.empty();

        List<DialogueLine> lines = dialogue.lines().get(trigger);
        if (lines == null || lines.isEmpty()) {
            lines = dialogue.defaultLines();
        }

        if (lines == null || lines.isEmpty()) return Optional.empty();

        // Get or create dialogue state
        DialogueState state = getDialogueState(servant);

        // Filter valid lines
        List<DialogueLine> validLines = lines.stream()
                .filter(line -> state.canUse(line.id(), line.oncePerBattle(), line.oncePerSummon()))
                .filter(line -> line.conditions().stream().allMatch(c -> c.test(servant, target, context)))
                .toList();

        if (validLines.isEmpty()) return Optional.empty();

        // Weighted random selection
        int totalWeight = validLines.stream().mapToInt(DialogueLine::weight).sum();
        int random = new Random().nextInt(totalWeight);
        int current = 0;

        for (DialogueLine line : validLines) {
            current += line.weight();
            if (random < current) {
                // Mark as used
                state.markUsed(line.id(), line.cooldown());
                if (line.oncePerBattle()) state.markUsedBattle(line.id());
                if (line.oncePerSummon()) state.markUsedSummon(line.id());
                state.lastDialogueTime = System.currentTimeMillis();
                state.dialogueCount++;
                return Optional.of(line);
            }
        }

        return Optional.empty();
    }

    /**
     * Speaks a dialogue line for the servant.
     */
    public static void speak(ServantEntity servant, DialogueTrigger trigger,
                              LivingEntity target, Map<String, Object> context) {
        Optional<DialogueLine> lineOpt = getDialogueLine(servant, trigger, target, context);
        if (lineOpt.isEmpty()) return;

        DialogueLine line = lineOpt.get();
        String formattedText = formatDialogue(line, servant, target, context);

        MutableComponent component = Component.literal(formattedText)
                .withStyle(line.formatting());

        // Send to nearby players
        if (servant.level() instanceof ServerLevel serverLevel) {
            for (ServerPlayer player : serverLevel.getPlayers(entity ->
                    entity.distanceToSqr(servant) < 32 * 32)) {
                player.sendSystemMessage(component);
            }
        }
    }

    /**
     * Formats dialogue text with placeholder replacement.
     */
    private static String formatDialogue(DialogueLine line, ServantEntity servant,
                                          LivingEntity target, Map<String, Object> context) {
        String text = net.minecraft.locale.Language.getInstance().getOrDefault(line.textKey());

        // Replace placeholders
        text = text.replace("{servant}", servant.getName().getString());
        text = text.replace("{master}", getMasterName(servant));
        text = text.replace("{enemy}", target != null ? target.getName().getString() : "enemy");
        text = text.replace("{np}", getNPName(servant));
        text = text.replace("{class}", servant.servantType().servantClass.id);

        // Custom args
        if (line.args() != null) {
            for (int i = 0; i < line.args().length; i++) {
                text = text.replace("{" + i + "}", line.args()[i]);
            }
        }

        // Context variables
        if (context != null) {
            for (Map.Entry<String, Object> entry : context.entrySet()) {
                text = text.replace("{" + entry.getKey() + "}", entry.getValue().toString());
            }
        }

        return text;
    }

    private static String getMasterName(ServantEntity servant) {
        // Would integrate with MasterManager
        return "Master";
    }

    private static String getNPName(ServantEntity servant) {
        return "Noble Phantasm";
    }

    private static DialogueState getDialogueState(ServantEntity servant) {
        return playerDialogueStates.computeIfAbsent(servant.getUUID(), k -> new DialogueState());
    }

    /**
     * Resets battle-specific dialogue state.
     */
    public static void onBattleStart(ServantEntity servant) {
        DialogueState state = getDialogueState(servant);
        state.resetBattle();
    }

    /**
     * Resets summon-specific dialogue state.
     */
    public static void onSummon(ServantEntity servant) {
        DialogueState state = getDialogueState(servant);
        state.resetSummon();
    }

    /**
     * Built-in conditions for dialogue lines.
     */
    public static class Conditions {
        public static final DialogueCondition ALWAYS = (s, t, c) -> true;

        public static final DialogueCondition LOW_HEALTH = (s, t, c) ->
                s.getHealth() < s.getMaxHealth() * 0.3f;

        public static final DialogueCondition CRITICAL_HEALTH = (s, t, c) ->
                s.getHealth() < s.getMaxHealth() * 0.1f;

        public static final DialogueCondition MASTER_LOW_HEALTH = (s, t, c) -> {
            // Would check master HP
            return false;
        };

        public static final DialogueCondition VS_SERVANT = (s, t, c) -> {
            if (t instanceof ServantEntity enemy) {
                ServantType targetType = (ServantType) c.get("targetType");
                return targetType != null && enemy.servantType() == targetType;
            }
            return false;
        };

        public static final DialogueCondition HAS_BOND_LEVEL = (s, t, c) -> {
            int required = (Integer) c.getOrDefault("level", 1);
            DialogueState state = getDialogueState(s);
            return state.bondLevel >= required;
        };

        public static final DialogueCondition FIRST_TIME = (s, t, c) -> {
            DialogueState state = getDialogueState(s);
            return state.dialogueCount == 0;
        };

        public static final DialogueCondition RANDOM_CHANCE = (s, t, c) -> {
            double chance = (Double) c.getOrDefault("chance", 0.1);
            return Math.random() < chance;
        };

        public static final DialogueCondition TIME_OF_DAY = (s, t, c) -> {
            if (!(s.level() instanceof ServerLevel level)) return false;
            long time = level.getDayTime() % 24000;
            String period = (String) c.get("period");
            return switch (period) {
                case "dawn" -> time >= 0 && time < 6000;
                case "day" -> time >= 6000 && time < 12000;
                case "dusk" -> time >= 12000 && time < 18000;
                case "night" -> time >= 18000;
                default -> true;
            };
        };
    }

    /**
     * Loads dialogue from JSON config files.
     * Format:
     * {
     *   "type": "arthur",
     *   "lines": {
     *     "spawn": [
     *       {"id": "arthur_spawn_1", "text": "grailwar.speech.arthur.spawn.1", "weight": 100, "conditions": []}
     *     ]
     *   }
     * }
     */
    public static void loadFromJson(ResourceLocation location) {
        // Implementation would parse JSON and populate dialogueDatabase
        // For now, register default dialogues programmatically
    }

    /**
     * Registers default dialogues for all servants.
     */
    public static void registerDefaultDialogues() {
        // Artoria (Saber)
        registerDialogue(ServantType.ARTHUR, createArthurDialogue());

        // Artoria Alter
        registerDialogue(ServantType.ARTORIA_ALTER, createArtoriaAlterDialogue());

        // Gilgamesh
        registerDialogue(ServantType.GILGAMESH, createGilgameshDialogue());

        // Emiya
        registerDialogue(ServantType.EMIYA, createEmiyaDialogue());

        // Cu Chulainn
        registerDialogue(ServantType.CU_CHULAINN, createCuChulainnDialogue());

        // Add more as needed...
    }

    private static ServantDialogue createArthurDialogue() {
        Map<DialogueTrigger, List<DialogueLine>> lines = new HashMap<>();

        lines.put(DialogueTrigger.SPAWN, List.of(
                new DialogueLine("arthur_spawn_1", "grailwar.speech.arthur.spawn.1", 100,
                        List.of(Conditions.ALWAYS), 0, false, false, ChatFormatting.GOLD, null),
                new DialogueLine("arthur_spawn_2", "grailwar.speech.arthur.spawn.2", 80,
                        List.of(Conditions.FIRST_TIME), 0, true, false, ChatFormatting.GOLD, null)
        ));

        lines.put(DialogueTrigger.NP_ACTIVATE, List.of(
                new DialogueLine("arthur_np_1", "grailwar.speech.arthur.np.1", 100,
                        List.of(Conditions.ALWAYS), 0, false, false, ChatFormatting.GOLD, null),
                new DialogueLine("arthur_np_2", "grailwar.speech.arthur.np.2", 80,
                        List.of(Conditions.HAS_BOND_LEVEL), 0, false, false, ChatFormatting.GOLD, null)
        ));

        lines.put(DialogueTrigger.LOW_HEALTH, List.of(
                new DialogueLine("arthur_low_hp_1", "grailwar.speech.arthur.low_hp.1", 100,
                        List.of(Conditions.LOW_HEALTH), 30, false, false, ChatFormatting.RED, null)
        ));

        lines.put(DialogueTrigger.VS_SPECIFIC_SERVANT, List.of(
                new DialogueLine("arthur_vs_gilgamesh", "grailwar.speech.arthur.vs.gilgamesh", 100,
                        List.of(Conditions.VS_SERVANT), 0, true, false, ChatFormatting.GOLD,
                        new String[]{"Gilgamesh"}),
                new DialogueLine("arthur_vs_mordred", "grailwar.speech.arthur.vs.mordred", 100,
                        List.of(Conditions.VS_SERVANT), 0, true, false, ChatFormatting.GOLD,
                        new String[]{"Mordred"})
        ));

        // Skill dialogues
        lines.put(DialogueTrigger.SKILL_1_USE, List.of(
                new DialogueLine("arthur_skill1_1", "grailwar.speech.arthur.skill1.1", 100,
                        List.of(Conditions.ALWAYS), 10, false, false, ChatFormatting.GOLD, null)
        ));
        lines.put(DialogueTrigger.SKILL_2_USE, List.of(
                new DialogueLine("arthur_skill2_1", "grailwar.speech.arthur.skill2.1", 100,
                        List.of(Conditions.ALWAYS), 10, false, false, ChatFormatting.GOLD, null)
        ));
        lines.put(DialogueTrigger.SKILL_3_USE, List.of(
                new DialogueLine("arthur_skill3_1", "grailwar.speech.arthur.skill3.1", 100,
                        List.of(Conditions.ALWAYS), 10, false, false, ChatFormatting.GOLD, null)
        ));
        lines.put(DialogueTrigger.SKILL_4_USE, List.of(
                new DialogueLine("arthur_skill4_1", "grailwar.speech.arthur.skill4.1", 100,
                        List.of(Conditions.ALWAYS), 15, false, false, ChatFormatting.GOLD, null)
        ));
        lines.put(DialogueTrigger.SKILL_5_USE, List.of(
                new DialogueLine("arthur_skill5_1", "grailwar.speech.arthur.skill5.1", 100,
                        List.of(Conditions.ALWAYS), 15, false, false, ChatFormatting.GOLD, null)
        ));
        lines.put(DialogueTrigger.SKILL_6_USE, List.of(
                new DialogueLine("arthur_skill6_1", "grailwar.speech.arthur.skill6.1", 100,
                        List.of(Conditions.ALWAYS), 15, false, false, ChatFormatting.GOLD, null)
        ));
        lines.put(DialogueTrigger.SKILL_SYNERGY, List.of(
                new DialogueLine("arthur_synergy_1", "grailwar.speech.arthur.synergy.1", 100,
                        List.of(Conditions.ALWAYS), 0, false, false, ChatFormatting.YELLOW, null)
        ));

        return new ServantDialogue(ServantType.ARTHUR, lines, Map.of(), Map.of(), List.of());
    }

    private static ServantDialogue createArtoriaAlterDialogue() {
        Map<DialogueTrigger, List<DialogueLine>> lines = new HashMap<>();

        lines.put(DialogueTrigger.SPAWN, List.of(
                new DialogueLine("alter_spawn_1", "grailwar.speech.artoria_alter.spawn.1", 100,
                        List.of(Conditions.ALWAYS), 0, false, false, ChatFormatting.DARK_RED, null)
        ));

        lines.put(DialogueTrigger.NP_ACTIVATE, List.of(
                new DialogueLine("alter_np_1", "grailwar.speech.artoria_alter.np.1", 100,
                        List.of(Conditions.ALWAYS), 0, false, false, ChatFormatting.DARK_RED, null)
        ));

        return new ServantDialogue(ServantType.ARTORIA_ALTER, lines, Map.of(), Map.of(), List.of());
    }

    private static ServantDialogue createGilgameshDialogue() {
        Map<DialogueTrigger, List<DialogueLine>> lines = new HashMap<>();

        lines.put(DialogueTrigger.SPAWN, List.of(
                new DialogueLine("gil_spawn_1", "grailwar.speech.gilgamesh.spawn.1", 100,
                        List.of(Conditions.ALWAYS), 0, false, false, ChatFormatting.GOLD, null),
                new DialogueLine("gil_spawn_2", "grailwar.speech.gilgamesh.spawn.2", 80,
                        List.of(Conditions.FIRST_TIME), 0, true, false, ChatFormatting.GOLD, null)
        ));

        lines.put(DialogueTrigger.NP_ACTIVATE, List.of(
                new DialogueLine("gil_np_1", "grailwar.speech.gilgamesh.np.1", 100,
                        List.of(Conditions.ALWAYS), 0, false, false, ChatFormatting.GOLD, null)
        ));

        lines.put(DialogueTrigger.VS_SPECIFIC_SERVANT, List.of(
                new DialogueLine("gil_vs_enkidu", "grailwar.speech.gilgamesh.vs.enkidu", 100,
                        List.of(Conditions.VS_SERVANT), 0, true, false, ChatFormatting.GOLD,
                        new String[]{"Enkidu"}),
                new DialogueLine("gil_vs_arthur", "grailwar.speech.gilgamesh.vs.arthur", 100,
                        List.of(Conditions.VS_SERVANT), 0, true, false, ChatFormatting.GOLD,
                        new String[]{"Artoria"})
        ));

        return new ServantDialogue(ServantType.GILGAMESH, lines, Map.of(), Map.of(), List.of());
    }

    private static ServantDialogue createEmiyaDialogue() {
        Map<DialogueTrigger, List<DialogueLine>> lines = new HashMap<>();

        lines.put(DialogueTrigger.SPAWN, List.of(
                new DialogueLine("emiya_spawn_1", "grailwar.speech.emiya.spawn.1", 100,
                        List.of(Conditions.ALWAYS), 0, false, false, ChatFormatting.RED, null)
        ));

        lines.put(DialogueTrigger.NP_ACTIVATE, List.of(
                new DialogueLine("emiya_np_1", "grailwar.speech.emiya.np.1", 100,
                        List.of(Conditions.ALWAYS), 0, false, false, ChatFormatting.RED, null)
        ));

        lines.put(DialogueTrigger.VS_SPECIFIC_SERVANT, List.of(
                new DialogueLine("emiya_vs_arthur", "grailwar.speech.emiya.vs.arthur", 100,
                        List.of(Conditions.VS_SERVANT), 0, true, false, ChatFormatting.RED,
                        new String[]{"Artoria"})
        ));

        return new ServantDialogue(ServantType.EMIYA, lines, Map.of(), Map.of(), List.of());
    }

    private static ServantDialogue createCuChulainnDialogue() {
        Map<DialogueTrigger, List<DialogueLine>> lines = new HashMap<>();

        lines.put(DialogueTrigger.SPAWN, List.of(
                new DialogueLine("cu_spawn_1", "grailwar.speech.cu_chulainn.spawn.1", 100,
                        List.of(Conditions.ALWAYS), 0, false, false, ChatFormatting.BLUE, null)
        ));

        lines.put(DialogueTrigger.NP_ACTIVATE, List.of(
                new DialogueLine("cu_np_1", "grailwar.speech.cu_chulainn.np.1", 100,
                        List.of(Conditions.ALWAYS), 0, false, false, ChatFormatting.BLUE, null)
        ));

        return new ServantDialogue(ServantType.CU_CHULAINN, lines, Map.of(), Map.of(), List.of());
    }
}