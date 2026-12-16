package com.grailwar.entity.servant;

import com.grailwar.GWConfig;
import com.grailwar.combat.NPClashSystem;
import com.grailwar.dialogue.RivalEncounters;
import com.grailwar.core.SealingDesignation;
import com.grailwar.core.SealingRestriction;
import com.grailwar.core.ServantType;
import com.grailwar.core.Stance;
import com.grailwar.dialogue.ServantDialogueSystem;
import com.grailwar.entity.ai.*;
import com.grailwar.entity.misc.SpartoiEntity;
import com.grailwar.entity.proj.MagicBoltEntity;
import com.grailwar.master.MasterData;
import com.grailwar.master.MasterManager;
import com.grailwar.registry.GWAttachments;
import com.grailwar.registry.GWDamage;
import com.grailwar.registry.GWItems;
import com.grailwar.registry.GWParticles;
import com.grailwar.registry.GWSounds;
import com.grailwar.util.FxUtil;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.stream.Collectors;
import software.bernie.geckolib.animation.AnimationState;
import net.minecraft.world.entity.decoration.ArmorStand;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.*;
import java.util.UUID;

/**
 * Base class of every Heroic Spirit. Handles the contract with a Master, the action state machine
 * (attacks/skills/Noble Phantasm synced to GeckoLib animations), the NP gauge and rogue boss behaviour.
 */
public abstract class ServantEntity extends PathfinderMob implements GeoEntity, OwnableEntity {
    private static final EntityDataAccessor<Optional<UUID>> DATA_OWNER = SynchedEntityData.defineId(ServantEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Float> DATA_NP = SynchedEntityData.defineId(ServantEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_FLAGS = SynchedEntityData.defineId(ServantEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_STANCE = SynchedEntityData.defineId(ServantEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIVES = SynchedEntityData.defineId(ServantEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ACTION = SynchedEntityData.defineId(ServantEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SEALING = SynchedEntityData.defineId(ServantEntity.class, EntityDataSerializers.INT);

    public static final int F_ROGUE = 1, F_CINEMATIC = 2, F_EMPOWERED = 4, F_HOVER = 8, F_UNVEILED = 16, F_REVEALED = 32,
            F_MOUNTED = 64, F_UNLEASHED = 128, F_STEALTH = 256, F_FALSE = 512, F_AOKO_SUPER = 1024,
            F_KARNA_ARMOR_LOST = 2048, F_MORDRED_UNHELMED = 4096;

    public static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    public static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    public static final RawAnimation RUN = RawAnimation.begin().thenLoop("run");
    public static final RawAnimation FLY = RawAnimation.begin().thenLoop("fly");

    protected final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    protected final List<ServantAction> actions = new ArrayList<>();
    protected final Object2IntMap<String> cooldowns = new Object2IntOpenHashMap<>();

    @Nullable protected ServantAction current;
    protected int actionTick;
    @Nullable protected LivingEntity actionTarget;
    protected Vec3 actionAim = Vec3.ZERO;
    protected Vec3 actionOrigin = Vec3.ZERO;

    /** Set by the master's order (or a Command Seal). */
    public boolean npOrdered;
    @Nullable public Vec3 npAimOverride;
    protected int combatTicks = 1000;
    private int snapshotTimer;
    private int ownerCheck;
    private int deathAnimTicks;
    @Nullable private ServerBossEvent bossEvent;
    private int empoweredTicks;
    private int lastFlinch = -100;
    /** When a worthy foe fell to this Servant: the closing pose follows once the technique has finished. */
    private int victoryAt = -1;
    /** Something the Master handed over, and how far through eating it the Servant is. */
    private ItemStack eating = ItemStack.EMPTY;
    private int eatTicks;
    private int lastMeal = -100000;
    /** When the Servant, idle and at peace, next does something with its hands. */
    private int nextFidget = 400;
    protected final ServantAction summonAction;
    private final ServantAction advanceAttack;
    private final ServantAction flankAttack;
    /** Moves every Servant shares between its own techniques (see {@link Maneuvers}). */
    final ServantAction dashAction, evadeAction, leapAction, airRaidAction, bindAction, exchangeAction, riposteAction, pursuitAction, standoffAction;
    /** Pursuit: the blow has landed (the rest is the fall); and whether it drove the foe down so the landing shakes the ground. */
    boolean pursuitStruck, pursuitSlam;
    /** Which way a stand-off circles: 1 or -1. */
    int standoffDir = 1;
    /** The Servant whose blade this one is locked against. */
    @Nullable ServantEntity bindPartner;
    /** A foe whose blow this Servant has just slipped, and will answer as soon as its feet are under it. */
    @Nullable LivingEntity riposteFoe;

    /** Skill tree progress - tracks unlocked skill nodes by name. */
    private final Set<String> unlockedSkillNodes = new HashSet<>();
    private int skillPoints = 0;

    /** Dev tooling (autotest): sets two Servants trading cuts with each other at once. */
    public void devExchange(ServantEntity other) {
        Maneuvers.startExchange(this, other);
    }

    /** Dev tooling (autotest): answers {@code foe} from behind as if its blow had just been slipped. */
    public boolean devRiposte(LivingEntity foe) {
        if (current != null) endAction();
        return startAction(riposteAction, foe);
    }

    /** Dev tooling (autotest): runs {@code foe} down as if it had just been knocked flying. */
    public boolean devPursuit(LivingEntity foe) {
        if (current != null) endAction();
        return startAction(pursuitAction, foe);
    }

    /** Dev tooling (autotest): circles {@code foe} at the edge of reach. */
    public boolean devStandoff(LivingEntity foe) {
        if (current != null) endAction();
        return startAction(standoffAction, foe);
    }

    public int cooldownLeft(String key) {
        return cooldowns.getInt(key);
    }

    @Nullable
    public ServantEntity bindPartnerForTest() {
        return bindPartner;
    }
    /** Which way an evade goes: a unit direction, chosen by whatever saw the blow coming. */
    @Nullable Vec3 maneuverVec;
    /** Where a dash is headed: a point in the world. Kept apart from {@link #maneuverVec} so the two are never mixed up. */
    @Nullable Vec3 maneuverDest;
    boolean maneuverRetreat;
    private int lastStrikeTick = -1000;
    @Nullable private LivingEntity lastStrikeTarget;
    private final int[] evaluated = new int[24];
    private int evaluatedAt;
    /** Client: recent fast positions, drawn as afterimages: {x, y, z, bodyYaw, gameTime}. */
    public final java.util.ArrayDeque<double[]> ghosts = new java.util.ArrayDeque<>();
    /** Client: how fast the ground goes by, whether the body is moving away from where it faces, and the renderer's memory of the last pose. */
    double groundSpeed;
    boolean backpedals;
    @Nullable public Object poseMemory;
    @Nullable private ServantAction followUp;
    private Footwork footwork = Footwork.STAND;
    private int lastImpactTick = -1;
    private long nextRivalGreeting;
    private long rivalReplyAt;
    @Nullable private ServantEntity rivalToAnswer;
    @Nullable private String rivalReply;

    protected ServantEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
        this.xpReward = 50;
        ServantType st = servantType();
        Objects.requireNonNull(getAttribute(Attributes.MAX_HEALTH)).setBaseValue(st.maxHealth);
        Objects.requireNonNull(getAttribute(Attributes.ATTACK_DAMAGE)).setBaseValue(st.attack);
        Objects.requireNonNull(getAttribute(Attributes.ARMOR)).setBaseValue(st.armor);
        Objects.requireNonNull(getAttribute(Attributes.MOVEMENT_SPEED)).setBaseValue(st.speed);
        setHealth(getMaxHealth());
        setPersistenceRequired();
        summonAction = act("summon", 50).rooted().freeFacing().cinematic();
        advanceAttack = act("attack_advance", 10).rooted().cooldown(32).cooldownKey("footwork")
                .onTick((tick, target) -> tickFootwork(tick, target, Footwork.ADVANCE)).onEnd(this::clearFootwork);
        flankAttack = act("attack_flank", 10).rooted().cooldown(32).cooldownKey("footwork")
                .onTick((tick, target) -> tickFootwork(tick, target, Footwork.RIGHT)).onEnd(this::clearFootwork);
        dashAction = act("dash", 12).rooted().cooldown(70).cooldownKey("dash").onTick((t, tg) -> Maneuvers.dash(this, t, tg));
        evadeAction = act("evade", 9).rooted().freeFacing().cooldown(46).cooldownKey("evade").onTick((t, tg) -> Maneuvers.evade(this, t, tg))
                .onEnd(() -> maneuverVec = null);
        leapAction = act("leap", 26).rooted().cooldown(170).cooldownKey("leap").onTick((t, tg) -> Maneuvers.leap(this, t, tg));
        airRaidAction = act("air_raid", 30).rooted().cooldown(280).cooldownKey("air_raid").onTick((t, tg) -> Maneuvers.airRaid(this, t, tg));
        bindAction = act("bind", 24).rooted().onTick((t, tg) -> Maneuvers.bind(this, t, tg)).onEnd(() -> bindPartner = null);
        exchangeAction = act("exchange", 30).rooted().onTick((t, tg) -> Maneuvers.exchange(this, t, tg)).onEnd(() -> bindPartner = null);
        riposteAction = act("riposte", 12).rooted().cooldown(160).cooldownKey("riposte").onTick((t, tg) -> Maneuvers.riposte(this, t, tg));
        pursuitAction = act("pursuit", 18).rooted().cooldown(150).cooldownKey("pursuit").onTick((t, tg) -> Maneuvers.pursuit(this, t, tg));
        standoffAction = act("standoff", 32).rooted().cooldown(420).cooldownKey("standoff").onTick((t, tg) -> Maneuvers.standoff(this, t, tg));
    }

    /** Untouchable for the next few ticks (dashes and hops). */
    void grantIFrames(int ticks) {
        dashIFrames = Math.max(dashIFrames, ticks);
    }

    /** Whether this Servant landed a blow on {@code t} within the last {@code ticks}. */
    boolean struckRecently(LivingEntity t, int ticks) {
        return lastStrikeTarget == t && tickCount - lastStrikeTick <= ticks;
    }

    /** True the first time an id is seen lately: each shot gets one chance to be dodged, not one per tick. */
    boolean evaluate(int id) {
        for (int seen : evaluated) if (seen == id) return false;
        evaluated[evaluatedAt++ % evaluated.length] = id;
        return true;
    }

    /** Called right after a summoning ritual binds this servant. */
    public void onContracted() {}

    public void playSummonAnimation() {
        startAction(summonAction, null);
        ServantDialogueSystem.onSummon(this);
        ServantDialogueSystem.speak(this, ServantDialogueSystem.DialogueTrigger.SPAWN, null, Map.of());
    }

    /** Holy Grail wish: the servant gains a body of flesh. */
    public void applyIncarnation() {
        Objects.requireNonNull(getAttribute(Attributes.MAX_HEALTH)).setBaseValue(servantType().maxHealth * 1.5);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 150)
                .add(Attributes.ATTACK_DAMAGE, 10)
                .add(Attributes.ARMOR, 10)
                .add(Attributes.ARMOR_TOUGHNESS, 6)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.FOLLOW_RANGE, 48)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.85)
                .add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.SAFE_FALL_DISTANCE, 24)
                .add(Attributes.FALL_DAMAGE_MULTIPLIER, 0.2)
                .add(Attributes.JUMP_STRENGTH, 0.6);
    }

    // =================================================================== abstract hooks
    public abstract ServantType servantType();

    /** Picks the next action against a target, or null to keep moving. NP is handled separately. */
    @Nullable
    protected abstract ServantAction chooseAction(LivingEntity target, double dist);

    /** The Noble Phantasm action; aim point is in {@link #actionAim}. */
    protected abstract ServantAction noblePhantasm(@Nullable LivingEntity target);

    /** Whether the NP needs an entity target. */
    protected boolean npNeedsTarget() {
        return false;
    }

    public double preferredRange() {
        return 2.4;
    }

    public boolean isRanged() {
        return false;
    }

    /** Hook for passives (evasion, god hand, ...). Return the damage to actually apply. */
    protected float modifyIncomingDamage(DamageSource src, float amount) {
        return amount;
    }

    /** Called when lethal damage arrives. Return true to cancel death (health already set by implementation). */
    protected boolean preventDeath(DamageSource src) {
        return false;
    }

    protected float npManaCost() {
        return 60;
    }

    // =================================================================== actions
    protected ServantAction act(String name, int duration) {
        ServantAction a = new ServantAction(name, duration);
        actions.add(a);
        return a;
    }

    /** Dev tooling (autotest): every action this servant knows, in registration order. */
    public List<ServantAction> actionList() {
        return java.util.Collections.unmodifiableList(actions);
    }

    /** Dev tooling (autotest): removes all goals so actions can be driven deterministically. */
    /** Test hook: puts a move on cooldown as if it had just been used. */
    public void devCooldown(String key, int ticks) {
        cooldowns.put(key, ticks);
    }

    public void devStripAi() {
        goalSelector.removeAllGoals(g -> true);
        targetSelector.removeAllGoals(g -> true);
    }

    public boolean ready(ServantAction a) {
        if (current != null) return false;
        if (cooldowns.getInt(a.cooldownKey()) > 0) return false;
        // Check sealing restrictions
        SealingDesignation d = sealingDesignation();
        if (d.hasRestriction(SealingRestriction.SKILL_SEAL_TOTAL)) return false;
        if (d.hasRestriction(SealingRestriction.SKILL_SEAL_MAJOR) && a.cooldown() > 100) return false;
        if (d.hasRestriction(SealingRestriction.SKILL_SEAL_MINOR) && a.cooldown() > 200) return false;
        return true;
    }

    public boolean startAction(ServantAction a, @Nullable LivingEntity target) {
        if (level().isClientSide) return false;
        current = a;
        actionTick = 0;
        lastImpactTick = -1;
        actionTarget = target;
        actionOrigin = position();
        actionAim = target != null ? target.position().add(0, target.getBbHeight() * 0.5, 0)
                : (npAimOverride != null ? npAimOverride : position().add(getLookAngle().scale(20)));
        if (a.cooldown() > 0) cooldowns.put(a.cooldownKey(), a.cooldown());
        entityData.set(DATA_ACTION, actions.indexOf(a));
        triggerAnim("action", a.name);
        if (a.rooted) getNavigation().stop();
        setFlag(F_CINEMATIC, a.cinematic);
        if (a.noGravity) setNoGravity(true);

        var trigger = switch (a.name) {
            case "skill1" -> ServantDialogueSystem.DialogueTrigger.SKILL_1_USE;
            case "skill2" -> ServantDialogueSystem.DialogueTrigger.SKILL_2_USE;
            case "skill3" -> ServantDialogueSystem.DialogueTrigger.SKILL_3_USE;
            case "skill4" -> ServantDialogueSystem.DialogueTrigger.SKILL_4_USE;
            case "skill5" -> ServantDialogueSystem.DialogueTrigger.SKILL_5_USE;
            case "skill6" -> ServantDialogueSystem.DialogueTrigger.SKILL_6_USE;
            case "skill7" -> ServantDialogueSystem.DialogueTrigger.SKILL_7_USE;
            case "skill8" -> ServantDialogueSystem.DialogueTrigger.SKILL_8_USE;
            default -> a.name.startsWith("np") && !servantType().usesChargedTechnique()
                    ? ServantDialogueSystem.DialogueTrigger.NP_ACTIVATE
                    : a.name.startsWith("attack") ? ServantDialogueSystem.DialogueTrigger.ATTACK_COMBO_START : null;
        };
        if (trigger != null) ServantDialogueSystem.speak(this, trigger, target, Map.of());

        // Track combo chains for skill synergies
        if (a.name.startsWith("skill")) {
            updateSkillCombo(a.name);
        }

        return true;
    }

    /** Updates the skill combo chain for synergy effects. */
    private void updateSkillCombo(String skillName) {
        if (comboWindow > 0 && !lastSkillUsed.isEmpty()) {
            // Check for synergy between last skill and current
            SkillSynergy synergy = checkSynergy(lastSkillUsed, skillName);
            if (synergy != null) applySynergy(synergy);
            comboChain++;
        } else {
            comboChain = 1;
        }
        lastSkillUsed = skillName;
        comboWindow = 100; // 5 seconds at 20 TPS
    }

    /** Skill synergy types. */
    public record SkillSynergy(String name, String from, String to, SynergyEffect effect, float power) {}

    public enum SynergyEffect {
        DAMAGE_BOOST, COOLDOWN_REDUCTION, NP_GAIN, HEAL, BUFF_EXTEND, AREA_EXPAND, CRIT_CHANCE, PIERCE_DEFENSE
    }

    @Nullable
    private SkillSynergy checkSynergy(String from, String to) {
        // First check servant-specific synergies
        SkillSynergy specific = checkSpecificSynergy(from, to);
        if (specific != null) return specific;

        // Then check branch-based synergies (more flexible)
        SkillSlot fromSlot = findSkillSlot(from);
        SkillSlot toSlot = findSkillSlot(to);
        if (fromSlot != null && toSlot != null) {
            return checkBranchSynergy(fromSlot, toSlot);
        }

        return null;
    }

    /** Servant-specific synergies - override in subclasses. */
    @Nullable
    protected SkillSynergy checkSpecificSynergy(String from, String to) {
        return switch (from + "->" + to) {
            case "skill1->skill2", "skill2->skill1" -> new SkillSynergy("Twin Strike", from, to, SynergyEffect.DAMAGE_BOOST, 1.3f);
            case "skill1->skill3", "skill3->skill1" -> new SkillSynergy("Mana Surge", from, to, SynergyEffect.NP_GAIN, 15f);
            case "skill2->skill3", "skill3->skill2" -> new SkillSynergy("Fortified Assault", from, to, SynergyEffect.BUFF_EXTEND, 1.5f);
            case "skill4->skill5", "skill5->skill4" -> new SkillSynergy("Ultimate Preparation", from, to, SynergyEffect.COOLDOWN_REDUCTION, 0.5f);
            case "skill5->skill6", "skill6->skill5" -> new SkillSynergy("Crescendo", from, to, SynergyEffect.DAMAGE_BOOST, 1.5f);
            case "skill6->skill4", "skill4->skill6" -> new SkillSynergy("Cycle of Power", from, to, SynergyEffect.NP_GAIN, 20f);
            default -> null;
        };
    }

    /** Finds a skill slot by action name. */
    @Nullable
    private SkillSlot findSkillSlot(String actionName) {
        return skillSlots().stream().filter(s -> s.action().name.equals(actionName)).findFirst().orElse(null);
    }

    /** Branch-based synergies - works for any skill combination. */
    @Nullable
    private SkillSynergy checkBranchSynergy(SkillSlot from, SkillSlot to) {
        SkillBranch fromBranch = from.branch();
        SkillBranch toBranch = to.branch();
        SkillType fromType = from.type();
        SkillType toType = to.type();

        // Same branch combos
        if (fromBranch == toBranch) {
            return switch (fromBranch) {
                case OFFENSE -> new SkillSynergy("Relentless Assault", from.action().name, to.action().name, SynergyEffect.DAMAGE_BOOST, 1.25f);
                case DEFENSE -> new SkillSynergy("Iron Wall", from.action().name, to.action().name, SynergyEffect.BUFF_EXTEND, 1.4f);
                case SUPPORT -> new SkillSynergy("Harmonious Aid", from.action().name, to.action().name, SynergyEffect.HEAL, 0.15f);
                case UTILITY -> new SkillSynergy("Fluid Motion", from.action().name, to.action().name, SynergyEffect.COOLDOWN_REDUCTION, 0.3f);
            };
        }

        // Cross-branch combos
        return switch (fromBranch + "->" + toBranch) {
            case "OFFENSE->DEFENSE" -> new SkillSynergy("Parry Riposte", from.action().name, to.action().name, SynergyEffect.CRIT_CHANCE, 1.0f);
            case "DEFENSE->OFFENSE" -> new SkillSynergy("Counter Strike", from.action().name, to.action().name, SynergyEffect.PIERCE_DEFENSE, 1.0f);
            case "OFFENSE->SUPPORT" -> new SkillSynergy("Battle Inspiration", from.action().name, to.action().name, SynergyEffect.NP_GAIN, 10f);
            case "SUPPORT->OFFENSE" -> new SkillSynergy("Empowered Blow", from.action().name, to.action().name, SynergyEffect.DAMAGE_BOOST, 1.35f);
            case "DEFENSE->SUPPORT" -> new SkillSynergy("Protective Blessing", from.action().name, to.action().name, SynergyEffect.BUFF_EXTEND, 1.3f);
            case "SUPPORT->DEFENSE" -> new SkillSynergy("Fortified Ward", from.action().name, to.action().name, SynergyEffect.AREA_EXPAND, 1.0f);
            case "OFFENSE->UTILITY" -> new SkillSynergy("Momentum Strike", from.action().name, to.action().name, SynergyEffect.CRIT_CHANCE, 1.0f);
            case "UTILITY->OFFENSE" -> new SkillSynergy("Opening Strike", from.action().name, to.action().name, SynergyEffect.DAMAGE_BOOST, 1.3f);
            case "DEFENSE->UTILITY" -> new SkillSynergy("Tactical Shift", from.action().name, to.action().name, SynergyEffect.COOLDOWN_REDUCTION, 0.4f);
            case "UTILITY->DEFENSE" -> new SkillSynergy("Evasive Guard", from.action().name, to.action().name, SynergyEffect.AREA_EXPAND, 1.0f);
            case "SUPPORT->UTILITY" -> new SkillSynergy("Swift Blessing", from.action().name, to.action().name, SynergyEffect.BUFF_EXTEND, 1.2f);
            case "UTILITY->SUPPORT" -> new SkillSynergy("Mobile Aid", from.action().name, to.action().name, SynergyEffect.HEAL, 0.1f);
            default -> null;
        };
    }

    private void applySynergy(SkillSynergy synergy) {
        switch (synergy.effect) {
            case DAMAGE_BOOST -> addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, (int) (synergy.power - 1)));
            case COOLDOWN_REDUCTION -> recoverSkillCooldowns((int) (synergy.power * 100));
            case NP_GAIN -> addNp(synergy.power);
            case HEAL -> heal(getMaxHealth() * synergy.power * 0.1f);
            case BUFF_EXTEND -> getActiveEffects().forEach(e -> {
                if (e.getEffect().value().isBeneficial()) addEffect(new MobEffectInstance(e.getEffect(), (int) (e.getDuration() * synergy.power), e.getAmplifier()));
            });
            case AREA_EXPAND -> { /* Handled in action tick */ }
            case CRIT_CHANCE -> addEffect(new MobEffectInstance(MobEffects.LUCK, 200, 2));
            case PIERCE_DEFENSE -> { /* Handled in strike */ }
        }
        // Visual feedback
        Vfx.of(VfxKind.BURST, position().add(0, 1.5, 0)).a(0.4f).b(20).colors(0xFFFFD700, servantType().color).life(20).send(level());
        sound(GWSounds.CRITICAL_HIT.get(), 0.8f, 1.2f);
    }

    /** Decrements combo window each tick. */
    private void tickComboWindow() {
        if (comboWindow > 0) comboWindow--;
        else {
            comboChain = 0;
            lastSkillUsed = "";
        }
    }

    public void endAction() {
        ServantAction a = current;
        current = null;
        entityData.set(DATA_ACTION, -1);
        setFlag(F_CINEMATIC, false);
        if (a != null) {
            if (actionTick < a.duration) stopTriggeredAnim("action", a.name);
            if (a.noGravity) setNoGravity(hoversNaturally());
            if (a.cinematic) {
                setFlag(F_UNLEASHED, false);
            }
            a.onEnd.run();
        }
    }

    protected boolean hoversNaturally() {
        return false;
    }

    @Nullable
    public ServantAction currentAction() {
        return current;
    }

    public int actionTick() {
        return actionTick;
    }

    private int clientActionIdx = -1;
    private int clientActionTicks;

    /** Client side: name of the action currently playing ("" when none). */
    public String clientActionName() {
        int idx = syncedAction();
        return idx >= 0 && idx < actions.size() ? actions.get(idx).name : "";
    }

    /** Client side: ticks since the current action started. */
    public int clientActionTicks() {
        return clientActionTicks;
    }

    /** Client side: action index currently playing (-1 none). */
    public int syncedAction() {
        return entityData.get(DATA_ACTION);
    }

    /** True while a Noble Phantasm (or the charged technique in its slot) is being performed. */
    public boolean performingNoblePhantasm() {
        return current != null && current.name.startsWith("np");
    }

    /**
     * Reach multiplier for hit areas: the configured Noble Phantasm scale while one is performed (or one of its
     * projectiles is flying), else 1. Matches the size its effects are drawn at.
     */
    protected double reach() {
        return Vfx.scale();
    }

    private void tickAction() {
        ServantAction a = current;
        if (a == null) return;
        float outer = Vfx.setScale(a.name.startsWith("np") ? (float) (double) GWConfig.NP_SCALE.get() : 1f);
        try {
            tickActionScaled(a);
        } finally {
            Vfx.setScale(outer);
        }
    }

    private void tickActionScaled(ServantAction a) {
        if (actionTarget != null && actionTarget.isAlive()) {
            actionAim = actionTarget.position().add(0, actionTarget.getBbHeight() * 0.5, 0);
        }
        if (a.rooted) getNavigation().stop();
        if (a.faceTarget) faceToward(actionAim);
        if (a.clash() != null && !NPClashSystem.beforeActionTick(this, a.clash(), actionTick)) return;
        CombatSurges.windup(this, a, actionTick);
        try {
            a.tick.run(actionTick, actionTarget);
        } catch (NullPointerException ex) {
            // a move ordered by hand can lack a target the AI would always have supplied: end it rather than the world
            if (actionTarget != null) throw ex;
            org.slf4j.LoggerFactory.getLogger("grailwar").warn("[GrailWar] {} '{}' needs a target; ended early", servantType().id, a.name);
            endAction();
            return;
        }
        actionTick++;
        if (current == a && actionTick >= a.duration) endAction();
    }

    /** Called by the combat goal. */
    @Nullable
    public ServantAction selectAction(LivingEntity target, double dist) {
        if (current != null) return null;
        if (wantsNoblePhantasm(target)) {
            ServantAction np = prepareNoblePhantasm(target);
            if (np != null) return np;
        }
        ServantAction maneuver = Maneuvers.choose(this, target, dist);
        if (maneuver != null) return maneuver;
        ServantAction next = chooseAction(target, dist);
        if (!ready(advanceAttack) || !hasLineOfSight(target)) return next;
        boolean ranged = isRanged() || switch (servantType().servantClass) {
            case ARCHER, CASTER -> true;
            default -> false;
        };
        if (next != null && isBasic(next) && dist > 2.2 && dist <= 13
                && (ranged || target.getDeltaMovement().horizontalDistanceSqr() > 0.0225)
                && random.nextInt(4) == 0) {
            return prepareFootwork(next, random.nextBoolean() ? Footwork.LEFT : Footwork.RIGHT);
        }
        if (!ranged && next == null && dist > preferredRange() + 0.6 && dist <= preferredRange() + 2.55
                && random.nextInt(5) == 0) {
            ServantAction attack = firstBasic();
            if (attack != null && ready(attack)) return prepareFootwork(attack, Footwork.ADVANCE);
        }
        return next;
    }

    protected boolean wantsNoblePhantasm(@Nullable LivingEntity target) {
        if (getNp() < 100) return false;
        if (cooldowns.getInt("np") > 0) return false;
        if (isRogue()) return target != null && (getHealth() < getMaxHealth() * 0.75f || random.nextInt(200) == 0);
        return npOrdered;
    }

    /** Pays the cost and returns the NP action, or null if it cannot be released. */
    @Nullable
    public ServantAction prepareNoblePhantasm(@Nullable LivingEntity target) {
        if (npNeedsTarget() && target == null) {
            tellOwner(Component.translatable("grailwar.msg.np_no_target"));
            npOrdered = false;
            return null;
        }
        ServantAction action = noblePhantasm(target);
        if (action == null) {
            npOrdered = false;
            tellOwner(Component.translatable("grailwar.msg.charge_unavailable"));
            return null;
        }
        return spendNoblePhantasm(true) ? action : null;
    }

    private boolean spendNoblePhantasm(boolean notifyOwner) {
        // Check sealing restrictions
        SealingDesignation d = sealingDesignation();
        if (d.hasRestriction(SealingRestriction.NP_BLOCKED)) {
            if (notifyOwner && isContracted()) {
                ServerPlayer owner = getOwnerPlayer();
                if (owner != null) tellOwner(Component.translatable("grailwar.msg.np_sealed"));
            }
            return false;
        }
        if (isContracted()) {
            ServerPlayer owner = getOwnerPlayer();
            if (owner == null) return false;
            MasterData md = owner.getData(GWAttachments.MASTER);
            boolean free = hasFlag(F_UNLEASHED);
            float cost = npManaCost();
            // Apply NP_DELAY restriction
            if (d.hasRestriction(SealingRestriction.NP_DELAY)) {
                cost *= (1f + d.restrictions.length * 0.5f); // Increase cost
            }
            if (!free && !owner.isCreative() && !md.consumeMana(cost)) {
                if (notifyOwner) tellOwner(Component.translatable("grailwar.msg.np_no_mana", (int) cost));
                npOrdered = false;
                return false;
            }
        }
        npOrdered = false;
        setNp(0);
        cooldowns.put("np", 60);
        return true;
    }

    @Nullable
    public LivingEntity actionTarget() {
        return actionTarget;
    }

    public boolean tryCounterNoblePhantasm(ServantEntity attacker) {
        if (sceneActor || isNoAi() || isPossessed() || !isAlive() || getNp() < 100
                || cooldowns.getInt("np") > 0 || (current != null && current.cinematic)
                || (isContracted() && stance() == Stance.PASSIVE) || !isHostileTo(attacker)) return false;
        double distance = distanceTo(attacker);
        ServantAction counter = null;
        for (ServantAction action : actions) {
            ServantAction.Clash profile = action.clash();
            if (profile != null && canCounterWith(action) && action.canCounter(attacker.servantType()) && (profile.guard() || distance <= profile.reach())
                    && (counter == null || profile.releaseTick() < counter.clash().releaseTick())) {
                counter = action;
            }
        }
        if (counter == null || !spendNoblePhantasm(false)) return false;
        if (current != null) endAction();
        return startAction(counter, attacker);
    }

    protected boolean canCounterWith(ServantAction action) {
        return true;
    }

    /** Immediately starts the NP (used by master order with no current target). */
    public boolean releaseNoblePhantasmNow(@Nullable LivingEntity target) {
        if (current != null && current.cinematic) return false;
        if (current != null) endAction();
        ServantAction np = prepareNoblePhantasm(target);
        if (np == null) return false;
        return startAction(np, target);
    }


    // =================================================================== direct control: Master orders and possession
    /** One of the servant's active skills as its Master sees it: the move, its grimoire entry (1-based), type, and branch. */
    public record SkillSlot(ServantAction action, int lang, SkillType type, SkillBranch branch) {}

    public enum SkillType {
        OFFENSIVE(0xFFE03030, "sword"),
        DEFENSIVE(0xFF3060E0, "shield"),
        SUPPORT(0xFF30E060, "heart"),
        UTILITY(0xFFE0A030, "star"),
        ULTIMATE(0xFFB030E0, "crown"),
        COUNTER(0xFFFF8040, "arrow");

        public final int color;
        public final String icon;
        SkillType(int color, String icon) { this.color = color; this.icon = icon; }
    }

    /** Skill branch classification for synergy system. */
    public enum SkillBranch {
        OFFENSE("sword", 0xFFE03030),
        DEFENSE("shield", 0xFF3060E0),
        SUPPORT("heart", 0xFF30E060),
        UTILITY("star", 0xFFE0A030);

        public final String icon;
        public final int color;
        SkillBranch(String icon, int color) { this.icon = icon; this.color = color; }
    }

    /** Skill tree node representing a skill upgrade path. */
    public static class SkillNode {
        public final String skillName;
        public final String displayName;
        public final SkillBranch branch;
        public final int tier; // 1 = base, 2 = upgraded, 3 = master
        public final SkillNode parent; // null for base skills
        public SkillNode[] children; // Up to 2 branching paths
        public final int cost; // Skill points required
        public final String description;
        public final java.util.function.Consumer<ServantEntity> onUnlock; // Effect when unlocked

        private SkillNode(String skillName, String displayName, SkillBranch branch, int tier,
                          SkillNode parent, SkillNode[] children, int cost, String description,
                          java.util.function.Consumer<ServantEntity> onUnlock) {
            this.skillName = skillName;
            this.displayName = displayName;
            this.branch = branch;
            this.tier = tier;
            this.parent = parent;
            this.children = children;
            this.cost = cost;
            this.description = description;
            this.onUnlock = onUnlock;
        }

        public static Builder builder(String skillName, String displayName, SkillBranch branch) {
            return new Builder(skillName, displayName, branch);
        }

        public static class Builder {
            private final String skillName;
            private final String displayName;
            private final SkillBranch branch;
            private int tier = 1;
            private SkillNode parent = null;
            private SkillNode[] children = new SkillNode[0];
            private int cost = 1;
            private String description = "";
            private java.util.function.Consumer<ServantEntity> onUnlock = e -> {};

            Builder(String skillName, String displayName, SkillBranch branch) {
                this.skillName = skillName;
                this.displayName = displayName;
                this.branch = branch;
            }

            public Builder tier(int tier) { this.tier = tier; return this; }
            public Builder parent(SkillNode parent) { this.parent = parent; return this; }
            public Builder children(SkillNode... children) { this.children = children; return this; }
            public Builder cost(int cost) { this.cost = cost; return this; }
            public Builder description(String description) { this.description = description; return this; }
            public Builder onUnlock(java.util.function.Consumer<ServantEntity> onUnlock) { this.onUnlock = onUnlock; return this; }

            public SkillNode build() {
                return new SkillNode(skillName, displayName, branch, tier, parent, children, cost, description, onUnlock);
            }
        }

        public boolean isBase() { return tier == 1; }
        public boolean isUnlocked(ServantEntity servant) {
            // Check if parent is unlocked
            if (parent != null && !parent.isUnlocked(servant)) return false;
            // Check servant's skill tree progress
            return servant.getSkillTreeProgress().contains(skillName);
        }
    }

    /** Skill tree for a servant - defines upgrade paths and branching choices. */
    public static class SkillTree {
        private final Map<String, SkillNode> nodes = new HashMap<>();
        private final Set<String> baseSkills = new HashSet<>();

        public SkillTree addNode(SkillNode node) {
            nodes.put(node.skillName, node);
            if (node.isBase()) baseSkills.add(node.skillName);
            return this;
        }

        public SkillNode getNode(String skillName) { return nodes.get(skillName); }
        public Collection<SkillNode> getAllNodes() { return nodes.values(); }
        public Set<String> getBaseSkills() { return baseSkills; }

        /** Get available upgrades for a given skill. */
        public List<SkillNode> getUpgradesFor(String skillName) {
            SkillNode node = nodes.get(skillName);
            if (node == null) return List.of();
            return Arrays.stream(node.children).filter(Objects::nonNull).toList();
        }

        /** Get all unlocked skills for a servant. */
        public List<SkillNode> getUnlockedSkills(ServantEntity servant) {
            return nodes.values().stream().filter(n -> n.isUnlocked(servant)).toList();
        }
    }

    /** What became of an order. */
    public enum Order { STARTED, QUEUED, COOLDOWN, NO_TARGET, NONE, BUSY }

    public enum Footwork { STAND, ADVANCE, LEFT, RIGHT }

    private static final int BUFFER_BASIC = -2;
    @Nullable private List<SkillSlot> skillSlots;
    private int playerCombo = -1, playerComboTimer;
    private int bufferedSlot = -1, bufferedTicks;
    @Nullable private LivingEntity bufferedTarget;
    @Nullable private Vec3 bufferedAim;
    private Footwork bufferedFootwork = Footwork.STAND;
    private int dashCooldown, dashIFrames;

    /** Combo chain tracking for skill synergies. */
    private String lastSkillUsed = "";
    private int comboChain = 0;
    private int comboWindow = 0;

    /** Active skills in grimoire order. Servants whose moves don't line up with skill1..8 override this. */
    protected List<SkillSlot> buildSkillSlots() {
        List<SkillSlot> out = new ArrayList<>();
        // Support up to 8 skills now
        for (int i = 1; i <= 8; i++) {
            ServantAction a = action("skill" + i);
            if (a != null) {
                SkillType type = inferSkillType(a);
                SkillBranch branch = inferSkillBranch(a);
                out.add(new SkillSlot(a, i, type, branch));
            }
        }
        return out;
    }

    /** Infers skill type from action properties. Override for custom classification. */
    protected SkillType inferSkillType(ServantAction a) {
        String name = a.name;
        if (name.contains("burst") || name.contains("attack") || name.contains("strike") || name.contains("slash") || name.contains("shot")) return SkillType.OFFENSIVE;
        if (name.contains("shield") || name.contains("guard") || name.contains("barrier") || name.contains("protect") || name.contains("defense") || name.contains("resist")) return SkillType.DEFENSIVE;
        if (name.contains("heal") || name.contains("buff") || name.contains("support") || name.contains("ally") || name.contains("bless")) return SkillType.SUPPORT;
        if (name.contains("dash") || name.contains("move") || name.contains("teleport") || name.contains("evade") || name.contains("leap")) return SkillType.UTILITY;
        if (a.cinematic && a.cooldown() > 200) return SkillType.ULTIMATE;
        if (name.contains("counter") || name.contains("riposte") || name.contains("parry")) return SkillType.COUNTER;
        return SkillType.OFFENSIVE;
    }

    /** Infers skill branch from action properties. Override for custom classification. */
    protected SkillBranch inferSkillBranch(ServantAction a) {
        String name = a.name;
        if (name.contains("burst") || name.contains("attack") || name.contains("strike") || name.contains("slash") || name.contains("shot") || name.contains("np")) return SkillBranch.OFFENSE;
        if (name.contains("shield") || name.contains("guard") || name.contains("barrier") || name.contains("protect") || name.contains("defense") || name.contains("resist") || name.contains("endure")) return SkillBranch.DEFENSE;
        if (name.contains("heal") || name.contains("buff") || name.contains("support") || name.contains("ally") || name.contains("bless") || name.contains("mana")) return SkillBranch.SUPPORT;
        return SkillBranch.OFFENSE;
    }

    public List<SkillSlot> skillSlots() {
        if (skillSlots == null) skillSlots = List.copyOf(buildSkillSlots());
        return skillSlots;
    }

    /** Gets skills filtered by type. */
    public List<SkillSlot> skillsOfType(SkillType type) {
        return skillSlots().stream().filter(s -> s.type() == type).toList();
    }

    /** Gets skills filtered by branch. */
    public List<SkillSlot> skillsOfBranch(SkillBranch branch) {
        return skillSlots().stream().filter(s -> s.branch() == branch).toList();
    }

    /** Gets the ultimate skill if any. */
    @Nullable
    public SkillSlot ultimateSkill() {
        return skillSlots().stream().filter(s -> s.type() == SkillType.ULTIMATE).findFirst().orElse(null);
    }

    /** Skill synergy: returns true if using {@code next} after {@code last} grants a bonus. */
    protected boolean hasSynergy(String last, String next) {
        return false; // Override per servant
    }

    /** Called when a skill is used to track combo chains. */
    protected void onSkillUsed(ServantAction a) {
        lastSkillUsed = a.name;
        comboChain++;
        comboWindow = 40; // 2 seconds to continue combo
    }

    /** Checks if a combo chain is active. */
    public boolean isComboActive() {
        return comboWindow > 0 && comboChain > 1;
    }

    /** Gets the current combo chain length. */
    public int comboChain() {
        return comboChain;
    }

    /** Resets the combo chain. */
    public void resetCombo() {
        comboChain = 0;
        comboWindow = 0;
        lastSkillUsed = "";
    }

    // =================================================================== Skill Tree System

    /** Returns the skill tree for this servant. Override to provide custom tree. */
    protected SkillTree createSkillTree() {
        return new SkillTree();
    }

    /** Cached skill tree instance. */
    @Nullable private SkillTree skillTree;

    public SkillTree getSkillTree() {
        if (skillTree == null) skillTree = createSkillTree();
        return skillTree;
    }

    /** Gets the set of unlocked skill node names. */
    public Set<String> getSkillTreeProgress() {
        return unlockedSkillNodes;
    }

    /** Unlocks a skill node if requirements are met. Returns true if successful. */
    public boolean unlockSkillNode(String skillName) {
        SkillTree tree = getSkillTree();
        SkillNode node = tree.getNode(skillName);
        if (node == null) return false;
        if (node.isUnlocked(this)) return true; // Already unlocked
        if (!node.isBase() && (node.parent == null || !node.parent.isUnlocked(this))) return false; // Parent not unlocked
        if (skillPoints < node.cost) return false; // Not enough skill points

        skillPoints -= node.cost;
        unlockedSkillNodes.add(skillName);
        if (node.onUnlock != null) node.onUnlock.accept(this);
        syncSkillTree();
        return true;
    }

    /** Awards skill points (e.g., on level up, bond increase). */
    public void awardSkillPoints(int points) {
        skillPoints += points;
        syncSkillTree();
    }

    /** Gets available skill points. */
    public int getSkillPoints() {
        return skillPoints;
    }

    /** Syncs skill tree to client. */
    private void syncSkillTree() {
        // Will be called after unlock/award to sync with client
    }

    /** Returns available upgrades for a given base skill. */
    public List<SkillNode> getAvailableUpgrades(String baseSkillName) {
        return getSkillTree().getUpgradesFor(baseSkillName).stream()
                .filter(n -> n.isUnlocked(this) || (n.parent != null && n.parent.isUnlocked(this)))
                .filter(n -> !n.isUnlocked(this))
                .toList();
    }

    @Nullable
    protected ServantAction action(String name) {
        for (ServantAction a : actions) if (a.name.equals(name)) return a;
        return null;
    }

    /** The basic attack chain (attack1, attack2, attack3), as far as this servant has one. */
    protected List<ServantAction> basicAttacks() {
        List<ServantAction> out = new ArrayList<>();
        for (int i = 1; i <= 3; i++) {
            ServantAction a = action("attack" + i);
            if (a != null) out.add(a);
        }
        if (out.isEmpty()) {
            for (ServantAction a : actions) if (a.name.startsWith("shadow_")) out.add(a);
        }
        return out;
    }

    static boolean isBasic(ServantAction action) {
        return action.name.equals("attack1") || action.name.equals("attack2") || action.name.equals("attack3")
                || action.name.startsWith("shadow_");
    }

    @Nullable
    private ServantAction firstBasic() {
        for (ServantAction a : actions) if (isBasic(a)) return a;
        return null;
    }

    private ServantAction prepareFootwork(ServantAction attack, Footwork direction) {
        followUp = attack;
        footwork = direction;
        return direction == Footwork.ADVANCE ? advanceAttack : flankAttack;
    }

    private void clearFootwork() {
        followUp = null;
        footwork = Footwork.STAND;
    }

    private void tickFootwork(int tick, @Nullable LivingEntity target, Footwork fallback) {
        Footwork direction = footwork == Footwork.STAND ? fallback : footwork;
        Vec3 travel = switch (direction) {
            case LEFT -> dirLocal(-1, 0, 0.14);
            case RIGHT -> dirLocal(1, 0, 0.14);
            default -> forward();
        };
        if (tick == 1) {
            int color = servantType().color;
            Vfx.of(VfxKind.SPIRAL, position().add(0, 0.28, 0)).dir(travel.scale(1.75))
                    .a(0.33f).b(2).color(color).life(10).variant(Vfx.P_GLOW).send(level());
            sound(GWSounds.WHOOSH, 0.68f, direction == Footwork.ADVANCE ? 1.12f : 1.47f);
        }
        if (tick >= 2 && tick <= 6 && (direction != Footwork.ADVANCE || target == null || distanceToSqr(target) > 2.35 * 2.35)) {
            move(net.minecraft.world.entity.MoverType.SELF, travel.scale(direction == Footwork.ADVANCE ? 0.44 : 0.37));
            hurtMarked = true;
        }
        if (tick == 8) {
            ServantAction attack = followUp != null ? followUp : firstBasic();
            Vec3 point = actionAim;
            endAction();
            if (attack != null && ready(attack) && (target == null || target.isAlive())) beginOrdered(attack, target, point);
        }
    }

    public int cooldownLeft(ServantAction a) {
        return a.cooldown() > 0 ? cooldowns.getInt(a.cooldownKey()) : 0;
    }

    /** Reduce each active skill's remaining cooldown without affecting attack or Noble Phantasm cooldowns. */
    public void recoverSkillCooldowns(int ticks) {
        if (ticks <= 0) return;
        for (SkillSlot slot : skillSlots()) {
            String key = slot.action().cooldownKey();
            int remaining = cooldowns.getInt(key);
            if (remaining > 0) cooldowns.put(key, Math.max(0, remaining - ticks));
        }
    }

    /** Skill cooldown reduction rate per tick (0.0 to 1.0). Override for passives like "Mana Burst" or "Battle Continuation". */
    protected float skillCooldownReductionRate() {
        float rate = 0f;
        // Bond level bonus: up to 20% at bond 10
        rate += bondLevel() * 0.02f;
        // Class-based bonuses
        rate += switch (servantType().servantClass) {
            case CASTER -> 0.05f; // Casters have faster cooldowns
            case BERSERKER -> -0.05f; // Berserkers slower
            default -> 0f;
        };
        return Mth.clamp(rate, 0f, 0.5f);
    }

    /** Passive cooldown recovery applied each tick. */
    private void tickSkillCooldownRecovery() {
        float rate = skillCooldownReductionRate();
        if (rate > 0) {
            recoverSkillCooldowns(Math.max(1, (int) (rate * 20))); // Convert rate to ticks per second
        }
    }

    /** Called when landing a critical hit - reduces skill cooldowns. */
    public void onCriticalHit() {
        recoverSkillCooldowns(20); // 1 second reduction
    }

    /** Called when dodging an attack - reduces skill cooldowns. */
    public void onDodge() {
        recoverSkillCooldowns(10); // 0.5 second reduction
    }

    /** Orders skill {@code slot} now, or as soon as the current move ends. */
    public Order orderSkill(int slot, @Nullable LivingEntity target, @Nullable Vec3 aim) {
        List<SkillSlot> list = skillSlots();
        if (slot < 0 || slot >= list.size()) return Order.NONE;
        ServantAction a = list.get(slot).action();
        if (cooldownLeft(a) > 0) return Order.COOLDOWN;
        if (a.needsTarget && target == null) return Order.NO_TARGET;
        if (current != null) {
            if (current.cinematic) return Order.BUSY;
            buffer(slot, target, aim, isPossessed() ? 10 : 40);
            return Order.QUEUED;
        }
        beginOrdered(a, target, aim);
        return Order.STARTED;
    }

    /** The possessing Master's basic attack: each press inside the combo window strikes with the next move of the chain. */
    public void possessedAttack(@Nullable LivingEntity target, @Nullable Vec3 aim, Footwork direction) {
        List<ServantAction> chain = basicAttacks();
        if (chain.isEmpty()) return;
        int idx = playerComboTimer > 0 ? (playerCombo + 1) % chain.size() : 0;
        ServantAction a = chain.get(idx);
        if (current != null || cooldownLeft(a) > 0) {
            if (current == null || !current.cinematic) {
                buffer(BUFFER_BASIC, target, aim, 8);
                bufferedFootwork = direction;
            }
            return;
        }
        playerCombo = idx;
        if (direction != Footwork.STAND && ready(advanceAttack)) {
            playerComboTimer = a.duration + advanceAttack.duration + 14;
            beginOrdered(prepareFootwork(a, direction), target, aim);
        } else {
            playerComboTimer = a.duration + 14;
            beginOrdered(a, target, aim);
        }
    }

    private void beginOrdered(ServantAction a, @Nullable LivingEntity target, @Nullable Vec3 aim) {
        if (target != null && target != getTarget() && isHostileTo(target)) setTarget(target);
        startAction(a, target);
        if (target == null && aim != null) actionAim = aim;
        markCombat();
    }

    private void buffer(int slot, @Nullable LivingEntity target, @Nullable Vec3 aim, int ticks) {
        bufferedSlot = slot;
        bufferedTarget = target;
        bufferedAim = aim;
        bufferedTicks = ticks;
    }

    /** A quick evasive step in the held movement direction (backwards when none), briefly untouchable. */
    public void possessedDash() {
        Player rider = possessor();
        if (rider == null || dashCooldown > 0 || current != null) return;
        float yaw = rider.getYRot() * Mth.DEG_TO_RAD;
        double ix = rider.xxa, iz = rider.zza;
        if (ix * ix + iz * iz < 0.01) iz = -1;
        double sin = Mth.sin(yaw), cos = Mth.cos(yaw);
        Vec3 dir = new Vec3(ix * cos - iz * sin, 0, iz * cos + ix * sin).normalize();
        // kept on the ground: ground friction stops it after ~3.5 blocks, airborne it would sail on
        setDeltaMovement(dir.x * 1.6, Math.min(0, getDeltaMovement().y), dir.z * 1.6);
        hurtMarked = true;
        dashCooldown = 16;
        dashIFrames = 7;
        int c = servantType().color;
        Vfx.of(VfxKind.SPIRAL, position().add(0, 1, 0)).dir(dir).a(0.35f).b(3).color(c).life(10).variant(Vfx.P_GLOW).send(level());
        Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.1, 0)).a(1.6f).b(0).color(c).life(8).send(level());
        FxUtil.particle(level(), GWParticles.WIND.get().opt(0xFFE8F0FF, 0.7f, 8, 0, 0.82f, com.grailwar.particle.FxOptions.GLOWY | com.grailwar.particle.FxOptions.SPIN),
                getX(), getY() + 0.8, getZ(), 6, 0.3, 0.5, 0.3, 0.04);
        sound(GWSounds.WHOOSH, 0.9f, 1.3f);
    }

    public void possessedJump() {
        if (isPossessed() && current == null) getJumpControl().jump();
    }

    public int dashCooldown() {
        return dashCooldown;
    }

    private void tickDirectControl() {
        if (playerComboTimer > 0) playerComboTimer--;
        if (dashCooldown > 0) dashCooldown--;
        if (dashIFrames > 0) dashIFrames--;
        if (comboWindow > 0) comboWindow--;
        if (comboWindow == 0 && comboChain > 0) resetCombo();
        if (bufferedTicks > 0) {
            bufferedTicks--;
            if (current == null) {
                int slot = bufferedSlot;
                LivingEntity t = bufferedTarget != null && bufferedTarget.isAlive() ? bufferedTarget : null;
                Vec3 aim = bufferedAim;
                bufferedTicks = 0;
                if (slot == BUFFER_BASIC) possessedAttack(t, aim, bufferedFootwork);
                else orderSkill(slot, t, aim);
            }
        }
        if (isPossessed()) {
            getNavigation().stop();
            combatTicks = Math.min(combatTicks, 150);
        }
    }

    /** Client sync for the Master's skill bar: remaining and full cooldown of every active skill. */
    public void writeSkillSync(CompoundTag t) {
        List<SkillSlot> list = skillSlots();
        int[] cd = new int[list.size()], max = new int[list.size()], lang = new int[list.size()], type = new int[list.size()], branch = new int[list.size()];
        for (int i = 0; i < list.size(); i++) {
            SkillSlot slot = list.get(i);
            ServantAction a = slot.action();
            cd[i] = cooldownLeft(a);
            max[i] = Math.max(1, a.cooldown());
            lang[i] = slot.lang();
            type[i] = slot.type().ordinal();
            branch[i] = slot.branch().ordinal();
        }
        t.putIntArray("skCd", cd);
        t.putIntArray("skMax", max);
        t.putIntArray("skLang", lang);
        t.putIntArray("skType", type);
        t.putIntArray("skBranch", branch);
        t.putInt("dashCd", dashCooldown);
        List<ServantAction> chain = basicAttacks();
        t.putInt("combo", playerComboTimer > 0 ? playerCombo + 1 : 0);
        t.putInt("comboLen", chain.size());
        t.putInt("comboChain", comboChain);
        t.putInt("comboWindow", comboWindow);
    }

    // ---- possession: the Master rides inside the servant and drives it

    @Nullable
    public Player possessor() {
        return getFirstPassenger() instanceof Player p && p.getUUID().equals(getOwnerUUID()) ? p : null;
    }

    public boolean isPossessed() {
        return possessor() != null;
    }

    @Override
    protected boolean canAddPassenger(Entity e) {
        return getPassengers().isEmpty() && e instanceof Player p && p.getUUID().equals(getOwnerUUID());
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity e, EntityDimensions dims, float scale) {
        // The Master's eye (and so the third-person camera's pivot) floats a little above the servant's head, so the
        // body sits below the crosshair instead of covering it; under a low ceiling it drops to just inside the crown.
        // Players ride 0.6 above their feet and see from 1.62, hence the 1.02.
        double h = dims.height();
        boolean headroom = level().noCollision(this, new AABB(getX() - 0.2, getY() + h, getZ() - 0.2, getX() + 0.2, getY() + h + 0.75, getZ() + 0.2));
        return new Vec3(0, Math.max(0, h + (headroom ? 0.45 : -0.15) - 1.02), 0);
    }

    @Override
    public boolean showVehicleHealth() {
        return false;
    }

    /** Stepping out leaves the Master a little behind the servant (then to either side), not inside its body. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Vec3 f = forward();
        Vec3 r = new Vec3(-f.z, 0, f.x);
        double back = getBbWidth() * 0.5 + 1.3;
        for (Vec3 off : new Vec3[]{f.scale(-back), r.scale(back), r.scale(-back), f.scale(back)}) {
            Vec3 at = position().add(off);
            Vec3 safe = net.minecraft.world.entity.vehicle.DismountHelper.findSafeDismountLocation(passenger.getType(), level(),
                    BlockPos.containing(at), true);
            if (safe != null) return safe;
        }
        return super.getDismountLocationForPassenger(passenger);
    }

    /** A possessed servant does not walk through portals: the Master would arrive without a body. */
    @Override
    public boolean canChangeDimensions(Level from, Level to) {
        return !isPossessed() && super.canChangeDimensions(from, to);
    }

    @Override
    protected void removePassenger(Entity passenger) {
        boolean wasMaster = passenger instanceof Player p && p.getUUID().equals(getOwnerUUID());
        super.removePassenger(passenger);
        if (wasMaster && !level().isClientSide) {
            bufferedTicks = 0;
            if (isAlive()) {
                Vfx.of(VfxKind.SPIRAL, position().add(0, 1.2, 0)).dir(new Vec3(0, 1, 0)).a(0.6f).b(2).color(servantType().color).life(14).variant(Vfx.P_GLOW).send(level());
                Vfx.burst(level(), position().add(0, 1.2, 0), Vfx.P_GLOW, 24, 0.2f, 0.25f, servantType().color, 18);
                sound(GWSounds.DEMATERIALIZE, 0.6f, 1.6f);
                if (passenger instanceof ServerPlayer sp) sp.displayClientMessage(Component.translatable("grailwar.msg.unpossess", getDisplayName()), true);
            }
        }
    }

    @Override
    public void travel(Vec3 input) {
        Player rider = !level().isClientSide && isAlive() ? possessor() : null;
        if (rider == null) {
            super.travel(input);
            return;
        }
        if (current == null) {
            float yaw = rider.getYRot();
            setYRot(yaw);
            setYHeadRot(yaw);
            setXRot(rider.getXRot() * 0.5f);
            // full input (unlike the AI's speed-scaled input): ~6.5 blocks/s at the base 0.32, a touch over a sprinting player
            setSpeed((float) (getAttributeValue(Attributes.MOVEMENT_SPEED) * 0.65));
            super.travel(new Vec3(rider.xxa, 0, rider.zza));
        } else {
            super.travel(Vec3.ZERO);
        }
    }

    // =================================================================== geckolib
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // nothing here fades by itself: PoseBlend carries the body from any motion to any other
        controllers.add(new GaitController(this, this::movementPredicate));

        // Upper body controller for actions that can play while moving (attacks, spells, gestures)
        AnimationController<ServantEntity> upperBody = new AnimationController<>(this, "upper_body", 0, this::upperBodyPredicate);
        for (ServantAction a : actions) {
            if (a.canPlayWhileMoving) {
                upperBody.triggerableAnim(a.name, RawAnimation.begin().thenPlay(a.name));
            }
        }
        controllers.add(upperBody);

        // a flinch plays over the stance and the stride, and any technique plays over the flinch
        AnimationController<ServantEntity> hurt = new AnimationController<>(this, "hurt", 0, s -> PlayState.STOP);
        hurt.triggerableAnim("damage", RawAnimation.begin().thenPlay("damage"));
        hurt.triggerableAnim("death", RawAnimation.begin().thenPlayAndHold("death"));
        hurt.triggerableAnim("victory", RawAnimation.begin().thenPlay("victory"));
        hurt.triggerableAnim("eat", RawAnimation.begin().thenPlay("eat"));
        hurt.triggerableAnim("fidget", RawAnimation.begin().thenPlay("fidget"));
        controllers.add(hurt);

        // Full body controller for cinematic actions (NP, big skills)
        AnimationController<ServantEntity> action = new AnimationController<>(this, "action", 0, s -> PlayState.STOP);
        for (ServantAction a : actions) action.triggerableAnim(a.name, RawAnimation.begin().thenPlay(a.name));
        controllers.add(action);

        // Facial expression controller
        AnimationController<ServantEntity> face = new AnimationController<>(this, "face", 0, this::facePredicate);
        face.triggerableAnim("focus", RawAnimation.begin().thenLoop("focus"));
        face.triggerableAnim("pain", RawAnimation.begin().thenPlay("pain"));
        face.triggerableAnim("determined", RawAnimation.begin().thenLoop("determined"));
        face.triggerableAnim("calm", RawAnimation.begin().thenLoop("calm"));
        controllers.add(face);

        registerExtraControllers(controllers);
    }

    protected void registerExtraControllers(AnimatableManager.ControllerRegistrar controllers) {}

    protected PlayState movementPredicate(AnimationState<ServantEntity> state) {
        if (hasFlag(F_HOVER) && !onGround()) return state.setAndContinue(FLY);
        if (state.isMoving()) {
            return state.setAndContinue(state.getLimbSwingAmount() > 0.42f && !backpedals ? RUN : WALK);
        }
        return state.setAndContinue(IDLE);
    }

    /** Upper body predicate: plays actions that can run while moving (light attacks, gestures). */
    protected PlayState upperBodyPredicate(AnimationState<ServantEntity> state) {
        if (current != null) {
            ServantAction a = action(current.name);
            if (a != null && a.canPlayWhileMoving) {
                return state.setAndContinue(RawAnimation.begin().thenPlay(a.name));
            }
        }
        return PlayState.STOP;
    }

    /** Facial expression predicate: plays expressions based on state. */
    protected PlayState facePredicate(AnimationState<ServantEntity> state) {
        // Pain expression when low health
        if (getHealth() < getMaxHealth() * 0.3f && !isPossessed()) {
            return state.setAndContinue(RawAnimation.begin().thenPlay("pain"));
        }
        // Focused expression during combat
        if (getTarget() != null && distanceTo(getTarget()) < 20) {
            return state.setAndContinue(RawAnimation.begin().thenLoop("focus"));
        }
        // Determined expression when empowered
        if (hasFlag(F_EMPOWERED)) {
            return state.setAndContinue(RawAnimation.begin().thenLoop("determined"));
        }
        // Calm expression when idle
        return state.setAndContinue(RawAnimation.begin().thenLoop("calm"));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    // =================================================================== synced data
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_OWNER, Optional.empty());
        b.define(DATA_NP, 0f);
        b.define(DATA_FLAGS, 0);
        b.define(DATA_STANCE, 0);
        b.define(DATA_LIVES, 0);
        b.define(DATA_ACTION, -1);
        b.define(DATA_SEALING, 0);
    }

    @Nullable
    @Override
    public UUID getOwnerUUID() {
        return entityData.get(DATA_OWNER).orElse(null);
    }

    public void setOwnerUUID(@Nullable UUID uuid) {
        entityData.set(DATA_OWNER, Optional.ofNullable(uuid));
        if (uuid != null) setFlag(F_ROGUE, false);
    }

    @Nullable
    public ServerPlayer getOwnerPlayer() {
        UUID u = getOwnerUUID();
        if (u == null || !(level() instanceof ServerLevel sl)) return null;
        return sl.getServer().getPlayerList().getPlayer(u);
    }

    public boolean isContracted() {
        return getOwnerUUID() != null;
    }

    public boolean isRogue() {
        return hasFlag(F_ROGUE);
    }

    public void setRogue(boolean rogue) {
        setFlag(F_ROGUE, rogue);
        if (rogue) {
            Objects.requireNonNull(getAttribute(Attributes.MAX_HEALTH)).setBaseValue(servantType().maxHealth * GWConfig.ROGUE_HEALTH_MULTIPLIER.get());
            setHealth(getMaxHealth());
            onBecomeRogue();
        }
    }

    protected void onBecomeRogue() {}

    /** A rogue's extra health ends with its new contract; the share of wounds it carried stays. */
    public void endRogueVigor() {
        var attr = Objects.requireNonNull(getAttribute(Attributes.MAX_HEALTH));
        double base = servantType().maxHealth;
        if (attr.getBaseValue() > base) {
            float share = getHealth() / Math.max(1, getMaxHealth());
            attr.setBaseValue(base);
            setHealth(Math.max(1, share * getMaxHealth()));
        }
    }

    /** Part of a staged scene (an event duel): not a Servant anyone can bind. */
    public boolean isSceneActor() {
        return sceneActor;
    }

    /** Sneak and use a stray Servant to offer it a contract (see {@link com.grailwar.master.MasterManager#contractRogue}). */
    @Override
    protected net.minecraft.world.InteractionResult mobInteract(Player player, net.minecraft.world.InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        net.minecraft.world.food.FoodProperties food = held.getFoodProperties(this);
        if (food != null && !player.isShiftKeyDown() && !sceneActor && isAlive() && isContracted() && player.getUUID().equals(getOwnerUUID())) {
            if (player instanceof ServerPlayer sp) offerFood(sp, held, food);
            return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (hand == net.minecraft.world.InteractionHand.MAIN_HAND && player.isShiftKeyDown() && isRogue() && !sceneActor && isAlive()) {
            if (boundToRival()) {
                if (player instanceof ServerPlayer sp) sp.displayClientMessage(Component.translatable("grailwar.rival_master.bound",
                        servantType().servantClass.displayName()).withStyle(net.minecraft.ChatFormatting.RED), true);
                return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
            }
            if (player instanceof ServerPlayer sp) {
                com.grailwar.master.MasterManager.contractRogue(sp, getId(),
                        player.getMainHandItem().is(com.grailwar.registry.GWItems.CONTRACT_ITEM.get()));
            }
            return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    /** Bound by a False contract (Counterfeit Grail Shard) or roaming as a False Servant: counterfeit light, real blades. */
    public boolean isFalseServant() {
        return hasFlag(F_FALSE);
    }

    public void setFalseServant(boolean on) {
        setFlag(F_FALSE, on);
    }

    public boolean hasFlag(int f) {
        return (entityData.get(DATA_FLAGS) & f) != 0;
    }

    public void setFlag(int f, boolean on) {
        int v = entityData.get(DATA_FLAGS);
        entityData.set(DATA_FLAGS, on ? (v | f) : (v & ~f));
    }

    public float getNp() {
        return entityData.get(DATA_NP);
    }

    public void setNp(float np) {
        entityData.set(DATA_NP, Mth.clamp(np, 0, 100));
    }

    public void addNp(float amount) {
        float boost = isContracted() ? 1f + bondLevel() * 0.05f : 1.2f;
        setNp(getNp() + amount * boost);
    }

    public Stance stance() {
        return Stance.byId(entityData.get(DATA_STANCE));
    }

    public void setStance(Stance s) {
        entityData.set(DATA_STANCE, s.ordinal());
    }

    /** The Clock Tower's sealing designation on this Servant. */
    public SealingDesignation sealingDesignation() {
        return SealingDesignation.byOrdinal(entityData.get(DATA_SEALING));
    }

    public void setSealingDesignation(SealingDesignation d) {
        entityData.set(DATA_SEALING, d.ordinal());
        if (d.hasRestrictions()) {
            applySealingRestrictions(d);
        }
    }

    /** Applies the restrictions of a sealing designation to this Servant. */
    protected void applySealingRestrictions(SealingDesignation d) {
        for (SealingRestriction r : d.restrictions) {
            switch (r) {
                case MANA_DRAIN_LOW, MANA_DRAIN_MEDIUM, MANA_DRAIN_HIGH, MANA_DRAIN_TOTAL -> {
                    // Mana drain handled in tickSpellCooldowns/mana regen
                }
                case SKILL_SEAL_MINOR, SKILL_SEAL_MAJOR, SKILL_SEAL_TOTAL -> {
                    // Skill sealing handled in ready() check
                }
                case NP_DELAY, NP_BLOCKED -> {
                    // NP blocking handled in spendNoblePhantasm()
                }
                case STATS_HALVED -> {
                    Objects.requireNonNull(getAttribute(Attributes.MAX_HEALTH)).setBaseValue(
                            Objects.requireNonNull(getAttribute(Attributes.MAX_HEALTH)).getBaseValue() * r.value);
                    Objects.requireNonNull(getAttribute(Attributes.ATTACK_DAMAGE)).setBaseValue(
                            Objects.requireNonNull(getAttribute(Attributes.ATTACK_DAMAGE)).getBaseValue() * r.value);
                    Objects.requireNonNull(getAttribute(Attributes.ARMOR)).setBaseValue(
                            Objects.requireNonNull(getAttribute(Attributes.ARMOR)).getBaseValue() * r.value);
                    Objects.requireNonNull(getAttribute(Attributes.MOVEMENT_SPEED)).setBaseValue(
                            Objects.requireNonNull(getAttribute(Attributes.MOVEMENT_SPEED)).getBaseValue() * r.value);
                    setHealth(Math.min(getHealth(), getMaxHealth()));
                }
                case SPIRIT_FORM_ONLY -> {
                    // Force spirit form via master data
                    if (isContracted()) {
                        ServerPlayer owner = getOwnerPlayer();
                        if (owner != null) {
                            owner.getData(GWAttachments.MASTER).setSpirit(true);
                        }
                    }
                }
            }
        }
    }

    /** Whether this Servant is under a sealing designation. */
    public boolean isSealed() {
        return sealingDesignation() != SealingDesignation.NONE;
    }

    public int lives() {
        return entityData.get(DATA_LIVES);
    }

    public void setLives(int l) {
        entityData.set(DATA_LIVES, l);
    }

    public boolean isCinematic() {
        return hasFlag(F_CINEMATIC);
    }

    protected int bondLevel() {
        ServerPlayer p = getOwnerPlayer();
        return p == null ? 0 : p.getData(GWAttachments.MASTER).bondLevel();
    }

    // =================================================================== goals
    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new ServantActionGoal(this));
        goalSelector.addGoal(2, new ServantCombatGoal(this));
        goalSelector.addGoal(3, new FollowMasterGoal(this));
        goalSelector.addGoal(6, new RogueStrollGoal(this));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new ServantTargetGoals.DefendMaster(this));
        targetSelector.addGoal(2, new ServantTargetGoals.AssistMaster(this));
        targetSelector.addGoal(3, new ServantTargetGoals.Retaliate(this));
        targetSelector.addGoal(4, new ServantTargetGoals.HuntHostiles(this));
        targetSelector.addGoal(5, new ServantTargetGoals.RogueHunt(this));
    }

    private boolean sceneActor;
    /** The rival Master this stray fights for, if any: a Servant with a living Master turns contracts down. */
    @Nullable private UUID rivalMaster;
    private String rivalId = "";

    public void prepareSceneActor() {
        sceneActor = true;
        setNoAi(true);
        setNoGravity(true);
        setInvulnerable(true);
        noPhysics = true;
    }

    // =================================================================== ticking
    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            int idx = syncedAction();
            if (idx != clientActionIdx) {
                clientActionIdx = idx;
                clientActionTicks = 0;
            } else {
                clientActionTicks++;
            }
            trackGhosts();
            trackGait();
            clientTick();
            return;
        }
        if (sceneActor) {
            tickAction();
            return;
        }
        if (isContracted() && !validateContract()) return;
        cooldowns.object2IntEntrySet().forEach(e -> {
            if (e.getIntValue() > 0) e.setValue(e.getIntValue() - 1);
        });
        // Apply sealing designation mana drain
        SealingDesignation d = sealingDesignation();
        if (d.hasRestriction(SealingRestriction.MANA_DRAIN_LOW) ||
            d.hasRestriction(SealingRestriction.MANA_DRAIN_MEDIUM) ||
            d.hasRestriction(SealingRestriction.MANA_DRAIN_HIGH) ||
            d.hasRestriction(SealingRestriction.MANA_DRAIN_TOTAL)) {
            float drain = 0f;
            for (SealingRestriction r : d.restrictions) {
                if (r == SealingRestriction.MANA_DRAIN_LOW) drain = Math.max(drain, 0.15f);
                else if (r == SealingRestriction.MANA_DRAIN_MEDIUM) drain = Math.max(drain, 0.35f);
                else if (r == SealingRestriction.MANA_DRAIN_HIGH) drain = Math.max(drain, 0.6f);
                else if (r == SealingRestriction.MANA_DRAIN_TOTAL) drain = Math.max(drain, 0.9f);
            }
            if (isContracted()) {
                ServerPlayer owner = getOwnerPlayer();
                if (owner != null) {
                    MasterData md = owner.getData(GWAttachments.MASTER);
                    md.setMana(Math.max(0, md.mana() - md.maxMana() * drain * 0.01f));
                }
            }
        }
        tickAction();
        tickMeal();
        tickFidget();
        if (victoryAt >= 0 && tickCount >= victoryAt && current == null) {
            victoryAt = -1;
            LivingEntity t = getTarget();
            if (t == null || !t.isAlive()) triggerAnim("hurt", "victory");
        }
        Maneuvers.react(this);
        com.grailwar.combat.ProjectileClash.guard(this);
        tickDirectControl();
        tickRivalConversation();
        combatTicks++;
        if (getTarget() != null && combatTicks < 100 && tickCount % 20 == 0) addNp(0.6f);
        if (combatTicks > 200 && tickCount % 40 == 0 && getHealth() < getMaxHealth() && !hasEffect(com.grailwar.registry.GWEffects.THORN_CURSE)) {
            heal(getMaxHealth() * 0.01f);
        }
        if (empoweredTicks > 0 && --empoweredTicks == 0) setFlag(F_EMPOWERED, false);
        if (hasFlag(F_EMPOWERED) && tickCount % 3 == 0) {
            FxUtil.particle(level(), GWParticles.SPARK.get().opt(0xFFFF2040, 0.18f, 12, -0.02f, 0.9f, com.grailwar.particle.FxOptions.GLOWY),
                    getRandomX(0.6), getRandomY(), getRandomZ(0.6), 1, 0.05, 0.08, 0.05, 0.02);
        }
        if (bossEvent != null) bossEvent.setProgress(getHealth() / getMaxHealth());

        // Dialogue triggers for health thresholds
        if (tickCount % 60 == 0) {
            float healthRatio = getHealth() / getMaxHealth();
            if (healthRatio < 0.1f) {
                ServantDialogueSystem.speak(this, ServantDialogueSystem.DialogueTrigger.NEAR_DEATH, getTarget(), Map.of());
            } else if (healthRatio < 0.3f) {
                ServantDialogueSystem.speak(this, ServantDialogueSystem.DialogueTrigger.LOW_HEALTH, getTarget(), Map.of());
            }
        }

        if (hasFlag(F_FALSE) && tickCount % 6 == 0) {
            // the counterfeit grail's light flickers off a False Servant like flakes of gilt
            FxUtil.particle(level(), GWParticles.SPARK.get().opt(random.nextBoolean() ? 0xFFE0A030 : 0xFFE02838, 0.12f, 18, 0.01f, 0.92f,
                    com.grailwar.particle.FxOptions.GLOWY), getRandomX(0.7), getRandomY(), getRandomZ(0.7), 1, 0.05, 0.1, 0.05, 0.01);
        }
        tickSkillCooldownRecovery();
        serverTick();
    }

    /** Ensures this entity is the master's current servant; discards stale copies. */
    private boolean validateContract() {
        if (++ownerCheck >= 10 || tickCount < 3) {
            ownerCheck = 0;
            ServerPlayer owner = getOwnerPlayer();
            if (owner == null || owner.level() != level()) {
                discard();
                return false;
            }
            MasterData md = owner.getData(GWAttachments.MASTER);
            if (!getUUID().equals(md.servantUuid()) || md.isSpirit()) {
                discard();
                return false;
            }
            if (md.stance() != stance()) setStance(md.stance());
        }
        if (++snapshotTimer >= 40) writeSnapshot();
        return true;
    }

    public void writeSnapshot() {
        snapshotTimer = 0;
        ServerPlayer owner = getOwnerPlayer();
        if (owner == null) return;
        owner.getData(GWAttachments.MASTER).setSnapshot(saveSnapshot());
    }

    public CompoundTag saveSnapshot() {
        CompoundTag tag = new CompoundTag();
        saveWithoutId(tag);
        tag.remove("Pos");
        tag.remove("Motion");
        tag.remove("UUID");
        tag.remove("Brain");
        return tag;
    }

    protected void serverTick() {
    }

    private void tickRivalConversation() {
        if (!(level() instanceof ServerLevel server)) return;
        long now = server.getGameTime();
        if (rivalToAnswer != null && now >= rivalReplyAt) {
            if (rivalToAnswer.isAlive() && rivalToAnswer.level() == server && distanceToSqr(rivalToAnswer) < 24 * 24) {
                speakRival(server, rivalReply);
            }
            rivalToAnswer = null;
            rivalReply = null;
        }
        if (now < nextRivalGreeting || !(getTarget() instanceof ServantEntity opponent)
                || now < opponent.nextRivalGreeting || distanceToSqr(opponent) > 20 * 20
                || !isHostileTo(opponent) || !hasLineOfSight(opponent)) return;
        RivalEncounters exchange = RivalEncounters.between(servantType(), opponent.servantType());
        if (exchange == null) return;
        nextRivalGreeting = opponent.nextRivalGreeting = now + 20 * 45;
        speakRival(server, exchange.line(servantType()));
        opponent.rivalToAnswer = this;
        opponent.rivalReply = exchange.line(opponent.servantType());
        opponent.rivalReplyAt = now + 19;
    }

    private void speakRival(ServerLevel level, String key) {
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(this) < 40 * 40) {
                player.sendSystemMessage(Component.translatable("grailwar.rival.speaker", getName(), Component.translatable(key)));
            }
        }
    }

    protected void clientTick() {}

    private void trackGait() {
        double dx = getX() - xo, dz = getZ() - zo, d = Math.sqrt(dx * dx + dz * dz);
        groundSpeed += (Math.min(d, 1) - groundSpeed) * 0.5;
        if (d > 0.03) {
            float yaw = yBodyRot * Mth.DEG_TO_RAD;
            double ahead = (-Mth.sin(yaw) * dx + Mth.cos(yaw) * dz) / d;
            backpedals = ahead < (backpedals ? -0.2 : -0.5);
        } else if (groundSpeed < 0.01) {
            backpedals = false;
        }
    }

    /** Client: remembers where the body was while it moved fast, for the afterimage trail. */
    private void trackGhosts() {
        long now = level().getGameTime();
        while (!ghosts.isEmpty() && now - (long) ghosts.peekFirst()[4] > 6) ghosts.pollFirst();
        double dx = getX() - xo, dy = getY() - yo, dz = getZ() - zo;
        double speed2 = dx * dx + dy * dy * 0.5 + dz * dz;
        if (speed2 > 0.55 * 0.55 && deathTime == 0) ghosts.addLast(new double[]{xo, yo, zo, yBodyRotO, now});
    }

    public void empower(int ticks) {
        empoweredTicks = ticks;
        setFlag(F_EMPOWERED, true);
        addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, ticks, 1, false, false));
        addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ticks, 1, false, false));
        addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, ticks, 1, false, false));
        addEffect(new MobEffectInstance(MobEffects.REGENERATION, ticks, 1, false, false));
    }

    // =================================================================== combat helpers
    public void markCombat() {
        combatTicks = 0;
    }

    public float attackDamage() {
        float base = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
        if (isContracted()) base *= 1f + bondLevel() * 0.03f;
        if (hasFlag(F_UNLEASHED)) base *= 1.5f;
        if (hasFlag(F_FALSE)) base *= 1.12f;
        return base;
    }

    public DamageSource meleeSource() {
        return GWDamage.source(level(), GWDamage.SERVANT, this, this);
    }

    public DamageSource npSource() {
        return GWDamage.source(level(), GWDamage.NOBLE_PHANTASM, this, this);
    }

    public DamageSource magicSource(@Nullable Entity direct) {
        return GWDamage.source(level(), GWDamage.MAGECRAFT, direct == null ? this : direct, this);
    }

    /** Deals damage with knockback away from {@code from}. */
    public boolean strike(LivingEntity t, float dmg, DamageSource src, double knock, boolean pierceIFrames) {
        if (!isHostileTo(t)) return false;
        if (pierceIFrames) t.invulnerableTime = 0;
        float d = dmg;
        if (t instanceof Player) d *= GWConfig.SERVANT_DAMAGE_VS_PLAYERS.get().floatValue();
        boolean ok = t.hurt(src, d);
        if (ok) {
            lastStrikeTick = tickCount;
            lastStrikeTarget = t;
            if (knock > 0) {
                Vec3 away = t.position().subtract(position());
                t.knockback(knock, -away.x, -away.z);
                t.hurtMarked = true;
            }
            addNp(2.2f);
            markCombat();
            ServerPlayer owner = getOwnerPlayer();
            if (owner != null) owner.getData(GWAttachments.MASTER).addBond(1);

            // Cinematic effects on hit
            if (level() instanceof ServerLevel serverLevel) {
                // Critical hit chance
                if (random.nextFloat() < 0.1f + bondLevel() * 0.02f) {
                    triggerCriticalHit(t, serverLevel);
                }
                if (current != null && lastImpactTick != tickCount) {
                    lastImpactTick = tickCount;
                    CombatSurges.impact(this, t, current);
                }
            }
        }
        return ok;
    }

    /** Triggers a critical hit cinematic effect. */
    protected void triggerCriticalHit(LivingEntity target, ServerLevel level) {
        Vfx.of(VfxKind.SHOCKWAVE, target.position().add(0, 0.2, 0)).a(8).b(1).color(0xFFFFD700).life(15).variant(1).send(level);
        Vfx.flash(level, target.position().add(0, target.getBbHeight() * 0.5, 0), 1.2f, 128, 0xFFFFD700, 20);
        Vfx.shake(level, target.position(), 1.0f, 64, 15);
        level.playSound(null, target.blockPosition(), GWSounds.CRITICAL_HIT.get(), SoundSource.HOSTILE, 1.5f, 1.3f);
        ServantDialogueSystem.speak(this, ServantDialogueSystem.DialogueTrigger.CRITICAL_HIT, target, Map.of());
    }

    /** Called when this servant dodges an attack. */
    public void onDodge(DamageSource src) {
        if (level() instanceof ServerLevel serverLevel) {
            Vfx.of(VfxKind.SPIRAL, position().add(0, 1, 0)).dir(new Vec3(0, 1, 0)).a(0.5f).b(3).color(servantType().color).life(12).variant(Vfx.P_GLOW).send(serverLevel);
            Vfx.flash(serverLevel, position().add(0, 1, 0), 0.8f, 64, servantType().color, 15);
            sound(GWSounds.WHOOSH, 0.8f, 1.5f);
            ServantDialogueSystem.speak(this, ServantDialogueSystem.DialogueTrigger.DODGE_ATTACK, getTarget(), Map.of());
        }
    }

    /** Called when this servant blocks an attack. */
    public void onBlock(DamageSource src, float damageBlocked) {
        if (level() instanceof ServerLevel serverLevel) {
            Vfx.of(VfxKind.SHIELD, position().add(0, 1, 0)).a(2f).b(8).color(0xFFFFFFFF).life(15).send(serverLevel);
            Vfx.flash(serverLevel, position().add(0, 1, 0), 1.0f, 64, 0xFFFFFFFF, 15);
            sound(GWSounds.SHIELD, 1.0f, 1.2f);
            ServantDialogueSystem.speak(this, ServantDialogueSystem.DialogueTrigger.BLOCK_ATTACK, getTarget(), Map.of());
        }
    }

    /** Servants who shoot incoming shots out of the air: 0 with the Gate's treasures, 1 with projected blades, -1 not at all. */
    public int interceptStyle() {
        return -1;
    }

    public boolean isHostileTo(Entity e) {
        if (!(e instanceof LivingEntity le) || e == this || !e.isAlive() || e.isSpectator()) return false;
        if (e instanceof ServantEntity actor && actor.sceneActor) return false;
        if (e instanceof Player p && (p.isCreative() || p.isSpectator())) return false;
        if (e instanceof ArmorStand) return false;
        if (isRogue()) {
            if (e instanceof ServantEntity s && s.isRogue()) {
                return RivalEncounters.duelAsRogues(servantType(), s.servantType());
            }
            if (e instanceof SpartoiEntity sp && sp.getSummoner() == this) return false;
            if (e instanceof Player) return true;
            if (e instanceof ServantEntity) return true;
            if (e == getTarget()) return true;
            if (e instanceof Mob m && m.getTarget() == this) return true;
            return e instanceof OwnableEntity o && o.getOwnerUUID() != null;
        }
        UUID owner = getOwnerUUID();
        if (owner != null) {
            if (e.getUUID().equals(owner)) return false;
            if (e instanceof OwnableEntity o && owner.equals(o.getOwnerUUID())) return false;
            if (e instanceof SpartoiEntity sp && sp.getSummoner() != null && owner.equals(sp.getSummoner().getOwnerUUID())) return false;
            Player op = level().getPlayerByUUID(owner);
            if (op != null && e.isAlliedTo(op)) return false;
            if (e instanceof Player && !(e == getTarget())) return false;
        }
        if (e == getTarget()) return true;
        if (e instanceof Mob m && (m.getTarget() == this || (owner != null && m.getTarget() != null && owner.equals(m.getTarget().getUUID())))) return true;
        if (e instanceof ServantEntity s) return s.isRogue() || s.getTarget() == this;
        return le instanceof Enemy;
    }

    public List<LivingEntity> enemiesNear(Vec3 c, double r) {
        r *= reach();
        AABB box = new AABB(c, c).inflate(r);
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, box, this::isHostileTo)) {
            if (e.getBoundingBox().getCenter().distanceToSqr(c) <= (r + e.getBbWidth()) * (r + e.getBbWidth())) out.add(e);
        }
        return out;
    }

    public List<LivingEntity> alliesNear(Vec3 c, double r) {
        r *= reach();
        AABB box = new AABB(c, c).inflate(r);
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, box, e -> !isHostileTo(e) && e != this)) {
            if (e.getBoundingBox().getCenter().distanceToSqr(c) <= (r + e.getBbWidth()) * (r + e.getBbWidth())) out.add(e);
        }
        return out;
    }

    /** Enemies inside a horizontal cone in front of the servant. */
    public List<LivingEntity> enemiesInArc(double range, double halfAngleDeg, double height) {
        range *= reach();
        height *= reach();
        Vec3 look = Vec3.directionFromRotation(0, getYRot());
        Vec3 c = position();
        List<LivingEntity> out = new ArrayList<>();
        double cos = Math.cos(Math.toRadians(halfAngleDeg));
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range + 1, height, range + 1), this::isHostileTo)) {
            Vec3 to = e.position().subtract(c);
            Vec3 flat = new Vec3(to.x, 0, to.z);
            double dist = flat.length() - e.getBbWidth() * 0.5;
            if (dist > range) continue;
            if (dist < 1.0 || flat.normalize().dot(look) >= cos) out.add(e);
        }
        return out;
    }

    /** Enemies within {@code r} of the segment a-b. */
    public List<LivingEntity> enemiesInCapsule(Vec3 a, Vec3 b, double r) {
        double k = reach();
        if (k != 1) {
            // a beam or thrust drawn k times larger from its start reaches k times further
            b = a.add(b.subtract(a).scale(k));
            r *= k;
        }
        AABB box = new AABB(a, b).inflate(r + 1);
        List<LivingEntity> out = new ArrayList<>();
        Vec3 ab = b.subtract(a);
        double len2 = ab.lengthSqr();
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, box, this::isHostileTo)) {
            Vec3 p = e.getBoundingBox().getCenter();
            double t = len2 == 0 ? 0 : Mth.clamp(p.subtract(a).dot(ab) / len2, 0, 1);
            Vec3 closest = a.add(ab.scale(t));
            double rr = r + e.getBbWidth() * 0.5 + e.getBbHeight() * 0.25;
            if (closest.distanceToSqr(p) <= rr * rr) out.add(e);
        }
        return out;
    }

    public void faceToward(Vec3 p) {
        double dx = p.x - getX(), dz = p.z - getZ();
        if (dx * dx + dz * dz < 1.0e-4) return;
        float yaw = (float) (Mth.atan2(dz, dx) * (180F / Math.PI)) - 90f;
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
        yRotO = yaw;
        yBodyRotO = yaw;
        yHeadRotO = yaw;
    }

    public Vec3 forward() {
        return Vec3.directionFromRotation(0, getYRot());
    }

    /** Horizontal offset helper in servant-local space (right, up, forward). */
    public Vec3 local(double right, double up, double fwd) {
        Vec3 f = forward();
        Vec3 r = new Vec3(-f.z, 0, f.x);
        return position().add(r.scale(right)).add(0, up, 0).add(f.scale(fwd));
    }

    public Vec3 aim() {
        return actionAim;
    }

    /** World direction from servant-local components (right, up, forward). */
    public Vec3 dirLocal(double right, double up, double fwd) {
        Vec3 f = forward();
        Vec3 r = new Vec3(-f.z, 0, f.x);
        return r.scale(right).add(0, up, 0).add(f.scale(fwd)).normalize();
    }

    /** Direction towards the current aim point (3D). */
    public Vec3 aimDir() {
        Vec3 d = actionAim.subtract(position().add(0, getBbHeight() * 0.6, 0));
        return d.lengthSqr() < 1e-4 ? forward() : d.normalize();
    }

    /**
     * A melee swing: draws a crescent from local direction {@code s} sweeping toward {@code m} and damages
     * enemies in a cone. Returns the entities hit.
     */
    public List<LivingEntity> swing(double range, double halfAngle, float dmgMul, double knock, Vec3 s, Vec3 m, float arc,
                                    float yOff, int color, int core) {
        Vec3 c = position().add(0, yOff, 0);
        com.grailwar.vfx.VfxMath.slash(c, dirLocal(s.x, s.y, s.z), dirLocal(m.x, m.y, m.z), arc, (float) range * 0.9f, color, core, 9).send(level());
        List<LivingEntity> hits = enemiesInArc(range, halfAngle, 2.5);
        for (LivingEntity e : hits) {
            if (strike(e, attackDamage() * dmgMul, meleeSource(), knock, false)) hitSpark(e, color);
        }
        return hits;
    }

    public void hitSpark(LivingEntity e, int color) {
        Vec3 p = e.position().add(0, e.getBbHeight() * 0.6, 0);
        Vfx.burst(level(), p, Vfx.P_SPARK, 10, 0.35f, 0.16f, color, 8);
        Vfx.flare(level(), p, 1.2f, color, 4);
        level().playSound(null, p.x, p.y, p.z, GWSounds.CLANG.get(), SoundSource.HOSTILE, 0.5f, 0.9f + random.nextFloat() * 0.3f);
    }

    /** Ground slam VFX + damage. */
    public List<LivingEntity> slam(Vec3 center, double radius, float dmgMul, double knock, int color, float shake) {
        Vfx.of(VfxKind.SHOCKWAVE, center.add(0, 0.15, 0)).a((float) radius * 1.6f).b(1f).color(color).life(16).variant(1).send(level());
        Vfx.of(VfxKind.GROUND_CRACK, center.add(0, 0.05, 0)).a((float) radius).color(color).life(60).send(level());
        Vfx.burst(level(), center.add(0, 0.3, 0), Vfx.P_SMOKE, 24, 0.25f, 0.9f, 0xFF8A8070, 30);
        Vfx.shake(level(), center, shake, (float) radius * 5, 12);
        List<LivingEntity> hits = enemiesNear(center, radius);
        for (LivingEntity e : hits) {
            if (strike(e, attackDamage() * dmgMul, meleeSource(), knock, false)) {
                e.setDeltaMovement(e.getDeltaMovement().add(0, 0.35 * knock, 0));
                hitSpark(e, color);
            }
        }
        return hits;
    }

    /**
     * Blasts a crater at a point, snapped down to the ground beneath it (see {@link com.grailwar.world.Terrain}; the
     * server config, mobGriefing and claim mods decide whether it happens). maxBlocks is kept for old callers.
     */
    public void carve(Vec3 c, double radius, int maxBlocks) {
        carve(c, radius, com.grailwar.world.Terrain.Theme.RUBBLE);
    }

    public void carve(Vec3 c, double radius, com.grailwar.world.Terrain.Theme theme) {
        if (!(level() instanceof ServerLevel sl)) return;
        com.grailwar.world.Terrain.crater(sl, this, com.grailwar.world.Terrain.surface(sl, c), radius, theme);
    }

    public void dashTo(Vec3 dest, double maxSpeed) {
        Vec3 d = dest.subtract(position());
        Vec3 v = d.length() > maxSpeed ? d.normalize().scale(maxSpeed) : d;
        setDeltaMovement(v.x, Math.max(v.y, getDeltaMovement().y), v.z);
        hurtMarked = true;
    }

    /** Teleports right next to the target, behind/in front based on offset. */
    public void blinkTo(Vec3 p) {
        Vec3 from = position();
        teleportTo(p.x, p.y, p.z);
        Vec3 dir = p.subtract(from);
        if (dir.lengthSqr() > 1) {
            Vfx.of(VfxKind.SPIRAL, from.add(0, 1, 0)).dir(dir).a(0.3f).b(2).color(servantType().color).life(10).variant(Vfx.P_GLOW).send(level());
        }
    }

    public void sound(SoundEvent s, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), s, SoundSource.HOSTILE, volume, pitch);
    }

    public void sound(net.minecraft.core.Holder<SoundEvent> s, float volume, float pitch) {
        sound(s.value(), volume, pitch);
    }

    /** Shoots an arrow projectile with custom visual effects. */
    public void shootArrow(Vec3 dir, float speed, int color1, int color2, float damageMult) {
        shootArrow(dir, speed, color1, color2, damageMult, false);
    }

    public void shootArrow(Vec3 dir, float speed, int color1, int color2, float damageMult, boolean poison) {
        if (level().isClientSide) return;
        int kind = poison ? MagicBoltEntity.POISON_ARROW : MagicBoltEntity.ARROW;
        MagicBoltEntity arrow = new MagicBoltEntity(level(), this, kind, attackDamage() * damageMult);
        arrow.setArrowColors(color1, color2);
        arrow.setPos(position().add(0, 1.6, 0).add(dir.scale(0.33)));
        arrow.shoot(dir, speed);
        if (level().addFreshEntity(arrow)) sound(GWSounds.SHOOT, 0.9f, 1.1f + speed * 0.07f);
    }

    public DamageSource physicalSource() {
        return GWDamage.source(level(), GWDamage.PHYSICAL, this, this);
    }

    public DamageSource magicSource(@Nullable LivingEntity target) {
        return GWDamage.source(level(), GWDamage.MAGECRAFT, target, this);
    }

    protected void tellOwner(Component msg) {
        ServerPlayer p = getOwnerPlayer();
        if (p != null) p.displayClientMessage(msg, true);
    }

    // =================================================================== meals
    /**
     * The Master hands over something to eat. A Servant does not need food, but most of them enjoy it: it heals a
     * little, stirs the mana, and a proper meal shared now and then deepens the bond. Spoiled or poisonous things are
     * politely refused, and a Servant mid-fight or mid-bite waits.
     */
    private void offerFood(ServerPlayer master, ItemStack held, net.minecraft.world.food.FoodProperties food) {
        if (eatTicks > 0 || current != null) {
            master.displayClientMessage(Component.translatable("grailwar.meal.busy", getDisplayName()).withStyle(net.minecraft.ChatFormatting.GRAY), true);
            return;
        }
        if (servantType() == ServantType.PALE_RIDER) {
            master.displayClientMessage(Component.translatable("grailwar.meal.pale_rider").withStyle(net.minecraft.ChatFormatting.DARK_GRAY), true);
            return;
        }
        boolean spoiled = food.effects().stream().anyMatch(e -> !e.effect().getEffect().value().isBeneficial()
                && e.effect().getEffect() != MobEffects.CONFUSION);
        if (spoiled) {
            speak("grailwar.meal.refuse");
            return;
        }
        eating = held.copyWithCount(1);
        if (!master.getAbilities().instabuild) held.shrink(1);
        eatTicks = 1;
        getNavigation().stop();
        getLookControl().setLookAt(master);
        triggerAnim("hurt", "eat");
    }

    private static final java.util.Set<String> FAVOURITE_LINES = java.util.Set.of("artoria_alter", "iskandar", "gilgamesh", "nero", "ciel",
            "kirei_assassin", "emiya", "taiga", "shiki_ryougi", "emiya_assassin", "alice_kuonji");

    /**
     * Left standing with nothing to do, a Servant does what people do: turns its blade in the light, spins its spear,
     * stretches, plays with a knife, pushes back its hair or tests its bowstring. Never in a fight, never on the move.
     */
    private void tickFidget() {
        if (tickCount < nextFidget) return;
        boolean still = getDeltaMovement().horizontalDistanceSqr() < 1.0e-4 && getNavigation().isDone();
        if (current != null || eatTicks > 0 || getTarget() != null || combatTicks < 200 || !still || servantType() == ServantType.PALE_RIDER) {
            nextFidget = tickCount + 100;
            return;
        }
        triggerAnim("hurt", "fidget");
        nextFidget = tickCount + 500 + random.nextInt(700);
    }

    /** Is this one of the Servant's favourites? A few of them are well known for what they like at the table. */
    private boolean favourite(ItemStack meal) {
        ServantType t = servantType();
        // the black king cares for quantity: anything that really fills the stomach will do
        if (t == ServantType.ARTORIA_ALTER) {
            var f = meal.getFoodProperties(this);
            return f != null && f.nutrition() >= 6;
        }
        if (meal.is(GWItems.KINGS_WINE.get())) return t == ServantType.ISKANDAR || t == ServantType.GILGAMESH || t == ServantType.NERO;
        if (meal.is(GWItems.CIEL_CURRY.get())) return t == ServantType.CIEL;
        if (meal.is(GWItems.MAPO_TOFU.get())) return t == ServantType.KIREI_ASSASSIN;
        if (meal.is(GWItems.EMIYA_BENTO.get())) return t == ServantType.EMIYA || t == ServantType.TAIGA;
        if (meal.is(GWItems.OBANYAKI.get())) return t == ServantType.TAIGA;
        // strawberry, and nothing else, for the girl with the eyes of death
        if (meal.is(GWItems.ICE_CREAM.get())) return t == ServantType.SHIKI_RYOUGI;
        // the magus killer ate whatever could be eaten fastest in the car between stakeouts
        if (meal.is(GWItems.HAMBURGER.get())) return t == ServantType.EMIYA_ASSASSIN;
        // tea in the drawing room of the house on the hill, every evening, without fail
        if (meal.is(GWItems.BLACK_TEA.get())) return t == ServantType.ALICE_KUONJI;
        return false;
    }

    private void tickMeal() {
        if (eatTicks <= 0) return;
        eatTicks++;
        ServerPlayer master = getOwnerPlayer();
        if (master != null) getLookControl().setLookAt(master);
        if ((eatTicks == 9 || eatTicks == 14 || eatTicks == 20) && level() instanceof ServerLevel sl) {
            Vec3 mouth = getEyePosition().add(getLookAngle().scale(0.3)).add(0, -0.15, 0);
            sl.sendParticles(new net.minecraft.core.particles.ItemParticleOption(net.minecraft.core.particles.ParticleTypes.ITEM, eating),
                    mouth.x, mouth.y, mouth.z, 6, 0.08, 0.05, 0.08, 0.06);
            level().playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 0.6f,
                    0.9f + random.nextFloat() * 0.3f);
        }
        if (eatTicks < 32) return;
        eatTicks = 0;
        net.minecraft.world.food.FoodProperties food = eating.getFoodProperties(this);
        int nutrition = food == null ? 1 : Math.max(1, food.nutrition());
        boolean fav = favourite(eating);
        boolean meal = tickCount - lastMeal > 2400;
        heal(nutrition * 2.5f * (fav ? 1.5f : 1));
        addNp(nutrition * 0.6f * (fav ? 2 : 1));
        if (master != null && meal) master.getData(GWAttachments.MASTER).addBond((20 + nutrition * 2) * (fav ? 2 : 1));
        if (meal) lastMeal = tickCount;
        String id = servantType().id;
        String key;
        if (fav && FAVOURITE_LINES.contains(id)) key = "grailwar.meal.favourite." + id;
        else if (fav) key = "grailwar.meal.favourite";
        else if (!meal) key = "grailwar.meal.again";
        else if (eating.getItem() instanceof com.grailwar.item.ProvisionItem || nutrition >= 6) key = "grailwar.meal.good";
        else key = "grailwar.meal.plain";
        speak(key);
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(fav ? net.minecraft.core.particles.ParticleTypes.HEART : net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER,
                    getX(), getY() + getBbHeight() + 0.3, getZ(), fav ? 5 : 4, 0.3, 0.15, 0.3, 0);
        }
        eating = ItemStack.EMPTY;
    }

    /** Keep combat chants in the subtitle layer and ordinary lines in the chat log. */
    public void speak(String key) {
        if (isCinematic()) {
            Vfx.of(VfxKind.CHANT, position()).text(key).a(2).colors(0xFFF4F2E8, servantType().color)
                    .life(30).range(48).send(level());
            return;
        }
        Component line = Component.translatable("grailwar.speech.format", getDisplayName(), Component.translatable(key));
        for (Player p : level().players()) {
            if (p.distanceToSqr(this) < 48 * 48) p.displayClientMessage(line, false);
        }
    }

    // =================================================================== damage & death
    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (level().isClientSide) return false;
        if (isCinematic() && !src.is(DamageTypes.FELL_OUT_OF_WORLD) && !src.is(DamageTypes.GENERIC_KILL)) return false;
        if (dashIFrames > 0 && !src.is(DamageTypes.FELL_OUT_OF_WORLD) && !src.is(DamageTypes.GENERIC_KILL)) {
            Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_GLOW, 8, 0.15f, 0.2f, 0xFFE8F0FF, 10);
            return false;
        }
        Entity attacker = src.getEntity();
        if (attacker != null && isContracted() && attacker.getUUID().equals(getOwnerUUID())) return false;
        if (attacker instanceof ServantEntity s && !s.isHostileTo(this) && !isHostileTo(s)) return false;
        // two blows thrown at each other in the same instant meet blade to blade
        if (attacker instanceof ServantEntity foe && src.getDirectEntity() == foe && current != null && isBasic(current)
                && foe.currentAction() != null && isBasic(foe.currentAction()) && actionTick <= 8 && isHostileTo(foe)
                && cooldowns.getInt("blade_clash") <= 0 && foe.cooldowns.getInt("blade_clash") <= 0
                && forward().dot(foe.position().subtract(position()).multiply(1, 0, 1).normalize()) > 0.35
                && random.nextFloat() < 0.7f) {
            Maneuvers.bladeClash(this, foe);
            return false;
        }
        if (src.is(DamageTypes.IN_WALL) || src.is(DamageTypes.CRAMMING) || src.is(DamageTypes.DROWN)) amount *= 0.2f;
        amount = modifyIncomingDamage(src, amount);
        if (amount <= 0) return false;
        if (amount >= getHealth() && !src.is(DamageTypes.FELL_OUT_OF_WORLD) && !src.is(DamageTypes.GENERIC_KILL) && preventDeath(src)) {
            return true;
        }
        boolean r = super.hurt(src, amount);
        if (r) {
            addNp(1.2f);
            markCombat();
            // a real blow staggers a Servant that is not in the middle of a technique
            if (current == null && amount >= 2f && tickCount - lastFlinch > 10 && isAlive()) {
                lastFlinch = tickCount;
                triggerAnim("hurt", "damage");
            }
        }
        return r;
    }

    @Override
    public void die(DamageSource src) {
        if (!level().isClientSide) {
            if (current != null) endAction();
            // whatever it was doing stops, and the Servant sinks to one knee as it turns to light
            stopTriggeredAnim("action", null);
            triggerAnim("hurt", "death");
            if (isContracted()) {
                ServerPlayer owner = getOwnerPlayer();
                if (owner != null && !(src.is(GWDamage.RULE_BREAKER) && MasterManager.severContract(this))) {
                    MasterManager.onServantDeath(owner, this);
                }
            } else if (src.getEntity() instanceof ServerPlayer killer) {
                killer.displayClientMessage(Component.translatable("grailwar.msg.rogue_defeated", servantType().servantClass.displayName()), false);
            }
            if (rivalMaster != null && level() instanceof ServerLevel sl
                    && sl.getEntity(rivalMaster) instanceof com.grailwar.entity.master.RivalMasterEntity m) {
                m.servantFell();
            }
            Vfx.of(VfxKind.PILLAR, position()).a(0.8f).b(6).colors(0xFFFFE9A0, 0xFFFFFFFF).life(50).send(level());
            Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_GLOW, 60, 0.25f, 0.25f, 0xFFFFE9A0, 50);
            sound(GWSounds.DEMATERIALIZE, 1.5f, 0.8f);
            // the moment a Heroic Spirit falls stops the world for a beat: an ink frame, a jolt, the edges drawn in
            Vfx.impactFrame(level(), position().add(0, 1, 0), Vfx.INK_GOLD, 5);
            Vfx.shake(level(), position(), 0.6f, 32, 14);
            Vfx.speedlines(level(), position().add(0, 1, 0), 0.8f, 0xFFFFE9A0, 14);
            sound(GWSounds.BIG_IMPACT, 1.2f, 0.7f);
        }
        super.die(src);
    }

    @Override
    public boolean killedEntity(ServerLevel level, LivingEntity victim) {
        // a Servant or a Master brought down: the fight ends on a flourish, not on a blank stare
        if (victim instanceof ServantEntity || victim instanceof com.grailwar.entity.master.MasterEntity
                || victim instanceof com.grailwar.entity.master.RivalMasterEntity || victim.getMaxHealth() >= 80) {
            victoryAt = tickCount + 8;
        }
        return super.killedEntity(level, victim);
    }

    @Override
    protected void tickDeath() {
        deathAnimTicks++;
        if (level().isClientSide) {
            for (int i = 0; i < 6; i++) {
                level().addParticle(GWParticles.GLOW.get().opt(0xFFFFE9A0, 0.15f + random.nextFloat() * 0.15f, 30, -0.04f, 0.96f, com.grailwar.particle.FxOptions.GLOWY),
                        getRandomX(0.8), getRandomY(), getRandomZ(0.8), 0, 0.02 + random.nextDouble() * 0.05, 0);
            }
        }
        if (deathAnimTicks >= 30 && !level().isClientSide) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource src, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, src, recentlyHit);
        if (isRogue()) {
            spawnAtLocation(new ItemStack(GWItems.GRAIL_FRAGMENT.get()));
            spawnAtLocation(new ItemStack(GWItems.SPIRIT_ORIGIN.get(), 2 + random.nextInt(3)));
            if (random.nextFloat() < 0.5f) spawnAtLocation(new ItemStack(servantType().catalyst()));
            if (isFalseServant()) spawnAtLocation(new ItemStack(GWItems.COUNTERFEIT_SHARD.get(), 1 + random.nextInt(2)));
        }
    }

    @Override
    protected boolean shouldDropLoot() {
        return isRogue();
    }

    @Override
    public boolean causeFallDamage(float dist, float mult, DamageSource src) {
        return false;
    }

    // =================================================================== spawn / persistence
    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance diff, MobSpawnType type, @Nullable SpawnGroupData data) {
        SpawnGroupData d = super.finalizeSpawn(level, diff, type, data);
        if (!isContracted()) setRogue(true);
        return d;
    }

    @Override
    public boolean shouldBeSaved() {
        // Contracted servants live in their master's data (snapshot); only rogues are saved with chunks.
        return !sceneActor && !isContracted() && super.shouldBeSaved();
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        UUID o = getOwnerUUID();
        if (o != null) tag.putUUID("Master", o);
        tag.putFloat("NP", getNp());
        tag.putBoolean("Rogue", isRogue());
        if (isFalseServant()) tag.putBoolean("False", true);
        tag.putInt("Lives", lives());
        tag.putInt("Stance", stance().ordinal());
        if (rivalMaster != null) {
            tag.putUUID("RivalMaster", rivalMaster);
            tag.putString("RivalId", rivalId);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Master")) setOwnerUUID(tag.getUUID("Master"));
        setNp(tag.getFloat("NP"));
        if (tag.getBoolean("Rogue")) setFlag(F_ROGUE, true);
        if (tag.getBoolean("False")) setFlag(F_FALSE, true);
        setLives(tag.getInt("Lives"));
        setStance(Stance.byId(tag.getInt("Stance")));
        if (tag.hasUUID("RivalMaster")) {
            rivalMaster = tag.getUUID("RivalMaster");
            rivalId = tag.getString("RivalId");
        }
    }

    // =================================================================== a rival Master's Servant
    /** Fights for a rival Master: a stray in every other way, but it will not take a new contract while they stand. */
    public void bindRival(UUID master, String id) {
        rivalMaster = master;
        rivalId = id;
    }

    @Nullable
    public UUID rivalMaster() {
        return rivalMaster;
    }

    public boolean boundToRival() {
        return rivalMaster != null && level() instanceof ServerLevel sl
                && sl.getEntity(rivalMaster) instanceof com.grailwar.entity.master.RivalMasterEntity m && m.holdsServant();
    }

    /** Its Master yielded or fled: now a stray like any other, free to answer a new one. */
    public void releaseFromRival() {
        rivalMaster = null;
        rivalId = "";
        if (bossEvent != null) bossEvent.setName(Component.translatable(isFalseServant() ? "grailwar.boss.false" : "grailwar.boss.rogue",
                servantType().servantClass.displayName()));
        Component msg = Component.translatable("grailwar.rival_master.freed", servantType().servantClass.displayName())
                .withStyle(net.minecraft.ChatFormatting.GOLD);
        for (Player p : level().players()) {
            if (p.distanceToSqr(this) < 64 * 64) p.displayClientMessage(msg, false);
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer p) {
        super.startSeenByPlayer(p);
        if (isRogue()) {
            if (bossEvent == null) {
                bossEvent = new ServerBossEvent(rivalMaster != null && !rivalId.isEmpty()
                        ? Component.translatable("grailwar.boss.rival", Component.translatable("grailwar.rival_master." + rivalId),
                        servantType().servantClass.displayName())
                        : Component.translatable(isFalseServant() ? "grailwar.boss.false" : "grailwar.boss.rogue",
                        servantType().servantClass.displayName()),
                        bossColor(), BossEvent.BossBarOverlay.NOTCHED_10);
                bossEvent.setDarkenScreen(false);
            }
            bossEvent.addPlayer(p);
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer p) {
        super.stopSeenByPlayer(p);
        if (bossEvent != null) bossEvent.removePlayer(p);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (bossEvent != null) bossEvent.removeAllPlayers();
        super.remove(reason);
    }

    protected BossEvent.BossBarColor bossColor() {
        return switch (servantType().servantClass) {
            case SABER, LANCER -> BossEvent.BossBarColor.BLUE;
            case ARCHER -> BossEvent.BossBarColor.YELLOW;
            case RIDER, CASTER -> BossEvent.BossBarColor.PURPLE;
            case ASSASSIN -> BossEvent.BossBarColor.WHITE;
            case BERSERKER -> BossEvent.BossBarColor.RED;
            case SHIELDER -> BossEvent.BossBarColor.GREEN;
            case RULER -> BossEvent.BossBarColor.YELLOW;
            case EXECUTOR -> BossEvent.BossBarColor.WHITE;
            case UNBEAST -> BossEvent.BossBarColor.WHITE;
            default -> BossEvent.BossBarColor.PINK;
        };
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    protected void pushEntities() {
        if (!isCinematic()) super.pushEntities();
    }

    @Override
    public boolean isPushable() {
        return !isCinematic() && super.isPushable();
    }

    @Override
    public boolean isAlliedTo(Entity e) {
        if (isContracted()) {
            if (e.getUUID().equals(getOwnerUUID())) return true;
            if (e instanceof OwnableEntity o && Objects.equals(o.getOwnerUUID(), getOwnerUUID())) return true;
        }
        return super.isAlliedTo(e);
    }

    @Override
    public Component getDisplayName() {
        if (hasCustomName()) return super.getDisplayName();
        return Component.translatable("grailwar.servant.display", servantType().servantClass.displayName(), servantType().trueName());
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource src) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return GWSounds.DEMATERIALIZE.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.6f;
    }

    public BlockPos safeBlockNear(Vec3 p) {
        return BlockPos.containing(p);
    }

    /** Top of the ground under (x, z), searched from a few blocks above refY down to several below. */
    public Vec3 groundAt(double x, double z, double refY) {
        int bx = net.minecraft.util.Mth.floor(x), bz = net.minecraft.util.Mth.floor(z), top = net.minecraft.util.Mth.floor(refY) + 3;
        for (int y = top; y > top - 12; y--) {
            BlockPos p = new BlockPos(bx, y, bz);
            BlockPos up = p.above();
            if (!level().getBlockState(p).getCollisionShape(level(), p).isEmpty()
                    && level().getBlockState(up).getCollisionShape(level(), up).isEmpty()) {
                return new Vec3(x, y + 1, z);
            }
        }
        return new Vec3(x, refY, z);
    }

    /** A spike of conjured earth erupting under {@code at}: VFX, damage, and a launch upward. */
    public List<LivingEntity> earthSpike(Vec3 at, float radius, float height, float dmgMul, int rock, int vein, int life) {
        Vec3 g = groundAt(at.x, at.z, at.y);
        Vfx.of(VfxKind.SPIKE, g).a(radius).b(height).c(3).colors(rock, vein).life(life).send(level());
        List<LivingEntity> hits = enemiesNear(g.add(0, height * 0.35, 0), radius + 0.9);
        for (LivingEntity e : hits) {
            if (strike(e, attackDamage() * dmgMul, meleeSource(), 0.25, true)) {
                e.setDeltaMovement(e.getDeltaMovement().add(0, 0.5, 0));
                e.hurtMarked = true;
                hitSpark(e, vein);
            }
        }
        return hits;
    }
}
