package com.grailwar.entity.master;

import com.grailwar.core.ServantType;
import com.grailwar.entity.master.MasterAction;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.master.MasterData;
import com.grailwar.registry.GWAttachments;
import com.grailwar.registry.GWDamage;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.AABB;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.*;
import java.util.function.Consumer;

/**
 * Base class for Master entities - humans with Command Seals who can contract Servants.
 * Masters have lower stats but can use Command Seals and support their Servant.
 */
public abstract class MasterEntity extends PathfinderMob implements OwnableEntity {
    private static final EntityDataAccessor<Integer> DATA_COMMAND_SEALS = SynchedEntityData.defineId(MasterEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<UUID>> DATA_SERVANT = SynchedEntityData.defineId(MasterEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Optional<UUID>> DATA_OWNER = SynchedEntityData.defineId(MasterEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> DATA_ACTION = SynchedEntityData.defineId(MasterEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_STANCE = SynchedEntityData.defineId(MasterEntity.class, EntityDataSerializers.INT);

    protected final List<MasterAction> actions = new ArrayList<>();
    protected final Object2IntMap<String> cooldowns = new Object2IntOpenHashMap<>();

    @Nullable protected MasterAction current;
    protected int actionTick;
    @Nullable protected LivingEntity actionTarget;
    protected Vec3 actionAim = Vec3.ZERO;
    protected Vec3 actionOrigin = Vec3.ZERO;

    private int combatTicks = 1000;
    private int mana = 100;
    private int maxMana = 100;
    private int commandSeals = 3;

    public MasterEntity(EntityType<? extends MasterEntity> type, Level level) {
        super(type, level);
        this.xpReward = 20;
    }

    public abstract String getMasterName();

    public abstract ServantType getPreferredServant();

    // public abstract AttributeSupplier.Builder createMasterAttributes(); // Implemented as static in subclasses

    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MasterActionGoal(this));
        goalSelector.addGoal(2, new MasterCombatGoal(this));
        goalSelector.addGoal(3, new FollowServantGoal(this));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    protected MasterAction mact(String name, int duration) {
        MasterAction a = new MasterAction(name, duration);
        actions.add(a);
        return a;
    }

    public List<MasterAction> actionList() {
        return Collections.unmodifiableList(actions);
    }

    public boolean ready(MasterAction a) {
        return current == null && cooldowns.getInt(a.cooldownKey) <= 0;
    }

    public boolean startAction(MasterAction a, @Nullable LivingEntity target) {
        if (level().isClientSide) return false;
        current = a;
        actionTick = 0;
        actionTarget = target;
        actionOrigin = position();
        actionAim = target != null ? target.position().add(0, target.getBbHeight() * 0.5, 0)
                : position().add(getLookAngle().scale(20));
        if (a.cooldown > 0) cooldowns.put(a.cooldownKey, a.cooldown);
        entityData.set(DATA_ACTION, actions.indexOf(a));
        triggerAnim("action", a.name);
        if (a.rooted) getNavigation().stop();
        return true;
    }

    public void endAction() {
        MasterAction a = current;
        current = null;
        entityData.set(DATA_ACTION, -1);
        if (a != null) {
            a.onEnd.run();
        }
    }

    private void tickAction() {
        MasterAction a = current;
        if (a == null) return;
        if (actionTarget != null && actionTarget.isAlive()) {
            actionAim = actionTarget.position().add(0, actionTarget.getBbHeight() * 0.5, 0);
        }
        if (a.rooted) getNavigation().stop();
        if (a.faceTarget) faceToward(actionAim);
        try {
            a.tick.accept(actionTick, actionTarget);
        } catch (NullPointerException ex) {
            if (actionTarget != null) throw ex;
            endAction();
            return;
        }
        actionTick++;
        if (current == a && actionTick >= a.duration) endAction();
    }

    @Nullable
    public MasterAction selectAction(LivingEntity target, double dist) {
        if (current != null) return null;
        return chooseAction(target, dist);
    }

    @Nullable
    protected abstract MasterAction chooseAction(LivingEntity target, double dist);

    public void tick() {
        super.tick();
        if (level().isClientSide) {
            clientTick();
            return;
        }
        cooldowns.object2IntEntrySet().forEach(e -> {
            if (e.getIntValue() > 0) e.setValue(e.getIntValue() - 1);
        });
        tickAction();
        combatTicks++;
        if (getTarget() != null && combatTicks < 100 && tickCount % 20 == 0) addMana(1);
        if (combatTicks > 200 && tickCount % 40 == 0 && getHealth() < getMaxHealth()) {
            heal(getMaxHealth() * 0.005f);
        }
        serverTick();
    }

    protected void serverTick() {}

    protected void clientTick() {}

    // =================================================================== combat helpers

    public float attackDamage() {
        return (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    public DamageSource physicalSource() {
        return GWDamage.source(level(), GWDamage.PHYSICAL, this, this);
    }

    public DamageSource magicSource() {
        return GWDamage.source(level(), GWDamage.MAGECRAFT, this, this);
    }

    public boolean strike(LivingEntity t, float dmg, DamageSource src, double knock, boolean pierceIFrames) {
        if (!isHostileTo(t)) return false;
        if (pierceIFrames) t.invulnerableTime = 0;
        float d = dmg;
        boolean ok = t.hurt(src, d);
        if (ok) {
            if (knock > 0) {
                Vec3 away = t.position().subtract(position());
                t.knockback(knock, -away.x, -away.z);
                t.hurtMarked = true;
            }
            addMana(1);
            markCombat();
        }
        return ok;
    }

    public boolean isHostileTo(Entity e) {
        if (!(e instanceof LivingEntity le) || e == this || !e.isAlive() || e.isSpectator()) return false;
        if (e.getUUID().equals(getOwnerUUID()) || e.getUUID().equals(getServantUUID())) return false;
        if (e instanceof Player p && (p.isCreative() || p.isSpectator())) return false;
        return true;
    }

    public void markCombat() {
        combatTicks = 0;
    }

    // =================================================================== Mana & Command Seals

    public int getMana() {
        return mana;
    }

    public void setMana(int mana) {
        this.mana = Mth.clamp(mana, 0, maxMana);
    }

    public void addMana(int amount) {
        this.mana = Math.min(maxMana, this.mana + amount);
    }

    public boolean consumeMana(int amount) {
        if (mana >= amount) {
            mana -= amount;
            return true;
        }
        return false;
    }

    public int getMaxMana() {
        return maxMana;
    }

    public void setMaxMana(int maxMana) {
        this.maxMana = maxMana;
        this.mana = Math.min(mana, maxMana);
    }

    public int getCommandSeals() {
        return commandSeals;
    }

    public void setCommandSeals(int seals) {
        this.commandSeals = Mth.clamp(seals, 0, 3);
        entityData.set(DATA_COMMAND_SEALS, this.commandSeals);
    }

    public boolean useCommandSeal() {
        if (commandSeals > 0) {
            commandSeals--;
            entityData.set(DATA_COMMAND_SEALS, commandSeals);
            return true;
        }
        return false;
    }

    // =================================================================== Servant management

    @Nullable
    public UUID getServantUUID() {
        return entityData.get(DATA_SERVANT).orElse(null);
    }

    public void setServantUUID(@Nullable UUID uuid) {
        entityData.set(DATA_SERVANT, Optional.ofNullable(uuid));
    }

    @Nullable
    public ServantEntity getServant() {
        UUID uuid = getServantUUID();
        if (uuid == null || !(level() instanceof ServerLevel sl)) return null;
        return sl.getEntity(uuid) instanceof ServantEntity s ? s : null;
    }

    public boolean hasServant() {
        return getServant() != null;
    }

    public void contractServant(ServantEntity servant) {
        setServantUUID(servant.getUUID());
        servant.setOwnerUUID(getUUID());
    }

    public void dismissServant() {
        ServantEntity s = getServant();
        if (s != null) {
            s.setOwnerUUID(null);
        }
        setServantUUID(null);
    }

    // =================================================================== Command Seal effects

    /** Uses a Command Seal to empower the contracted Servant. */
    public boolean useCommandSealForEmpower() {
        if (!useCommandSeal()) return false;
        ServantEntity servant = getServant();
        if (servant != null) {
            servant.empower(600); // 30 seconds
            Vfx.of(VfxKind.PILLAR, servant.position()).a(2f).b(30).colors(0xFFFFD700, 0xFFFFFFFF).life(40).range(256).send(level());
            sound(GWSounds.COMMAND_SEAL, 1.5f, 1.0f);
            return true;
        }
        return false;
    }

    /** Uses a Command Seal to teleport the Servant to the Master. */
    public boolean useCommandSealForTeleport() {
        if (!useCommandSeal()) return false;
        ServantEntity servant = getServant();
        if (servant != null) {
            servant.teleportTo(position().x, position().y, position().z);
            Vfx.of(VfxKind.PILLAR, position()).a(2f).b(30).colors(0xFFFFD700, 0xFFFFFFFF).life(40).range(256).send(level());
            sound(GWSounds.TELEPORT, 1.5f, 1.0f);
            return true;
        }
        return false;
    }

    /** Uses a Command Seal to force the Servant to use their Noble Phantasm. */
    public boolean useCommandSealForNP() {
        if (!useCommandSeal()) return false;
        ServantEntity servant = getServant();
        if (servant != null) {
            servant.npOrdered = true;
            servant.npAimOverride = position().add(getLookAngle().scale(20));
            Vfx.of(VfxKind.PILLAR, servant.position()).a(3f).b(40).colors(0xFFFFD700, 0xFFB01E1E).life(50).range(256).send(level());
            sound(GWSounds.NP_CHARGE, 2f, 0.8f);
            return true;
        }
        return false;
    }

    // =================================================================== synced data

    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_COMMAND_SEALS, 3);
        b.define(DATA_SERVANT, Optional.empty());
        b.define(DATA_OWNER, Optional.empty());
        b.define(DATA_ACTION, -1);
        b.define(DATA_STANCE, 0);
    }

    @Nullable
    public UUID getOwnerUUID() {
        return entityData.get(DATA_OWNER).orElse(null);
    }

    public void setOwnerUUID(@Nullable UUID uuid) {
        entityData.set(DATA_OWNER, Optional.ofNullable(uuid));
    }

    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("CommandSeals", commandSeals);
        tag.putInt("Mana", mana);
        tag.putInt("MaxMana", maxMana);
        if (getServantUUID() != null) tag.putUUID("ServantUUID", getServantUUID());
    }

    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.commandSeals = tag.getInt("CommandSeals");
        this.mana = tag.getInt("Mana");
        this.maxMana = tag.getInt("MaxMana");
        if (tag.hasUUID("ServantUUID")) {
            setServantUUID(tag.getUUID("ServantUUID"));
        }
    }

    // =================================================================== animation/sound helpers

    protected void triggerAnim(String controller, String anim) {
        // GeckoLib animation trigger
    }

    protected void faceToward(Vec3 target) {
        Vec3 diff = target.subtract(position());
        setYRot((float) (Mth.atan2(diff.z, diff.x) * Mth.RAD_TO_DEG) - 90);
        setYHeadRot(getYRot());
    }

    protected Vec3 local(double x, double y, double z) {
        return position().add(getLookAngle().scale(x)).add(0, y, 0).add(new Vec3(-getLookAngle().z, 0, getLookAngle().x).scale(z));
    }

    public Vec3 forward() {
        return getLookAngle();
    }

    protected Vec3 dirLocal(double x, double y, double z) {
        Vec3 forward = getLookAngle();
        Vec3 right = new Vec3(-forward.z, 0, forward.x);
        Vec3 up = new Vec3(0, 1, 0);
        return forward.scale(x).add(up.scale(y)).add(right.scale(z)).normalize();
    }

    protected void swing(float reach, float angle, float damageMult, float knockback,
                         Vec3 startOffset, Vec3 endOffset, int arc, float width,
                         int color1, int color2) {
        // Swing visual effect
    }

    protected void slam(Vec3 center, float radius, float damageMult, float knockback, int color, float duration) {
        // Slam visual effect
    }

    protected void sound(SoundEvent sound, float volume, float pitch) {
        playSound(sound, volume, pitch);
    }

    protected void sound(net.minecraft.core.Holder<SoundEvent> sound, float volume, float pitch) {
        sound(sound.value(), volume, pitch);
    }

    protected java.util.List<LivingEntity> enemiesInCapsule(Vec3 from, Vec3 to, double radius) {
        AABB box = new AABB(from, to).inflate(radius);
        return level().getEntitiesOfClass(LivingEntity.class, box, e -> e != this && isHostileTo(e));
    }

    protected java.util.List<LivingEntity> alliesNear(Vec3 pos, double radius) {
        AABB box = new AABB(pos.x - radius, pos.y - radius, pos.z - radius, pos.x + radius, pos.y + radius, pos.z + radius);
        return level().getEntitiesOfClass(LivingEntity.class, box, e -> e != this && !isHostileTo(e));
    }

    private int lastSpoke = -1000;

    /** A line said aloud in the chat of everyone close enough to hear it; never more than one every three seconds. */
    protected void speak(String translationKey) {
        if (level().isClientSide || tickCount - lastSpoke < 60) return;
        lastSpoke = tickCount;
        net.minecraft.network.chat.Component line = net.minecraft.network.chat.Component.translatable("grailwar.speech.format",
                getDisplayName(), net.minecraft.network.chat.Component.translatable(translationKey));
        for (net.minecraft.world.entity.player.Player p : level().players()) {
            if (p.distanceToSqr(this) < 32 * 32) p.displayClientMessage(line, false);
        }
    }
}
