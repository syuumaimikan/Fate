package com.grailwar.entity.misc;

import com.grailwar.core.SealingDesignation;
import com.grailwar.core.Stance;
import com.grailwar.entity.ai.FollowMasterGoal;
import com.grailwar.entity.ai.EnforcerSpellGoal;
import com.grailwar.entity.master.MasterEntity;
import com.grailwar.entity.proj.SpellBoltEntity;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.magus.MagusManager;
import com.grailwar.registry.GWAttachments;
import com.grailwar.registry.GWDamage;
import com.grailwar.registry.GWEntities;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import java.util.Optional;
import java.util.Objects;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * Clock Tower Enforcer - elite agents dispatched to hunt down and seal designated magi and Servants.
 * They are ruthless, efficient, and operate with the full authority of the Clock Tower.
 */
public class EnforcerEntity extends PathfinderMob implements Enemy {
    /** Enforcer ranks, from lowest to highest. */
    public enum Rank {
        AGENT("agent", 40, 1f, 0xFF808080, "grailwar.enforcer.agent"),
        ENFORCER("enforcer", 60, 1.1f, 0xFF404040, "grailwar.enforcer.enforcer"),
        EXECUTOR("executor", 90, 1.2f, 0xFF202020, "grailwar.enforcer.executor"),
        GRAND("grand", 150, 1.3f, 0xFF000000, "grailwar.enforcer.grand");

        public final String id;
        public final float health;
        public final float scale;
        public final int color;
        public final String langKey;

        Rank(String id, float health, float scale, int color, String langKey) {
            this.id = id;
            this.health = health;
            this.scale = scale;
            this.color = color;
            this.langKey = langKey;
        }

        public Component displayName() {
            return Component.translatable(langKey);
        }

        public static Rank byOrdinal(int ordinal) {
            if (ordinal < 0 || ordinal >= values().length) return AGENT;
            return values()[ordinal];
        }
    }

    private static final EntityDataAccessor<Byte> DATA_RANK = SynchedEntityData.defineId(EnforcerEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Optional<UUID>> DATA_TARGET = SynchedEntityData.defineId(EnforcerEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Byte> DATA_STATE = SynchedEntityData.defineId(EnforcerEntity.class, EntityDataSerializers.BYTE);

    public static final byte STATE_IDLE = 0;
    public static final byte STATE_HUNTING = 1;
    public static final byte STATE_CASTING = 2;
    public static final byte STATE_SEALING = 3;

    @Nullable UUID sealTarget;
    public int castCd = 0;
    int castTicks = 0;
    int huntTimer = 0;
    int lastSpoke = -1000;

    public EnforcerEntity(EntityType<? extends EnforcerEntity> type, Level level) {
        super(type, level);
        xpReward = 50;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 60)
                .add(Attributes.MOVEMENT_SPEED, 0.35)
                .add(Attributes.FOLLOW_RANGE, 48)
                .add(Attributes.ARMOR, 4)
                .add(Attributes.ATTACK_DAMAGE, 8)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_RANK, (byte) 0);
        b.define(DATA_TARGET, Optional.empty());
        b.define(DATA_STATE, (byte) 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new EnforcerSpellGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, ServantEntity.class, true, this::isValidSealTarget));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, MasterEntity.class, true, this::isValidSealTarget));
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Player.class, true, this::isValidSealTarget));
    }

    public Rank rank() {
        return Rank.values()[entityData.get(DATA_RANK)];
    }

    public void setRank(Rank r) {
        entityData.set(DATA_RANK, (byte) r.ordinal());
        Objects.requireNonNull(getAttribute(Attributes.MAX_HEALTH)).setBaseValue(r.health);
        setHealth(getMaxHealth());
        setCustomName(r.displayName());
    }

    public boolean isHunting() {
        return (entityData.get(DATA_STATE) & STATE_HUNTING) != 0;
    }

    public boolean isCasting() {
        return (entityData.get(DATA_STATE) & STATE_CASTING) != 0;
    }

    public boolean isSealing() {
        return (entityData.get(DATA_STATE) & STATE_SEALING) != 0;
    }

    public void setState(byte bit, boolean on) {
        byte v = entityData.get(DATA_STATE);
        entityData.set(DATA_STATE, (byte) (on ? v | bit : v & ~bit));
    }

    public void setSealTarget(@Nullable LivingEntity target) {
        sealTarget = target != null ? target.getUUID() : null;
        if (target != null) {
            entityData.set(DATA_TARGET, Optional.of(target.getUUID()));
            setState(STATE_HUNTING, true);
            huntTimer = 0;
        } else {
            entityData.set(DATA_TARGET, Optional.empty());
            setState(STATE_HUNTING, false);
        }
    }

    @Nullable
    public LivingEntity getSealTarget() {
        if (sealTarget == null || !(level() instanceof ServerLevel sl)) return null;
        return sl.getEntity(sealTarget) instanceof LivingEntity e && e.isAlive() ? e : null;
    }

    private boolean isValidSealTarget(Entity e) {
        if (!(e instanceof LivingEntity le) || !le.isAlive()) return false;
        // Target sealed entities or those with sealing designations
        if (le instanceof ServantEntity s) {
            return s.isSealed() || s.sealingDesignation().hasRestrictions();
        }
        if (le instanceof MasterEntity m) {
            return m.getData(GWAttachments.MASTER).born() && m.getData(GWAttachments.MASTER).circuits() > 20;
        }
        if (le instanceof Player p) {
            var md = p.getData(GWAttachments.MASTER);
            return md.born() && md.circuits() > 20;
        }
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;

        if (castTicks > 0) {
            castTicks--;
            if (castTicks == 0) setState(STATE_CASTING, false);
        }
        if (castCd > 0) castCd--;

        if (huntTimer > 0) huntTimer--;

        LivingEntity target = getSealTarget();
        if (target != null) {
            if (!target.isAlive() || !level().getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(100)).contains(target)) {
                setSealTarget(null);
                return;
            }
            huntTimer = 100;
            getLookControl().setLookAt(target, 30, 30);
            double d = distanceTo(target);
            if (d < 20 && castCd <= 0 && hasLineOfSight(target)) {
                castSpell(target, d);
            }
            if (d < 3 && isSealing()) {
                performSealing(target);
            }
        } else if (getTarget() != null) {
            // Acquire new seal target if valid
            if (isValidSealTarget(getTarget())) {
                setSealTarget(getTarget());
            }
        }
    }

    private void castSpell(LivingEntity target, double d) {
        if (d > 24) return;
        Vec3 hand = position().add(0, getBbHeight() * 0.75, 0).add(getLookAngle().multiply(1, 0, 1).scale(0.5));
        Vec3 aim = target.position().add(0, target.getBbHeight() * 0.5, 0).subtract(hand).normalize();
        castTicks = 20;
        castCd = 40 + random.nextInt(40);
        setState(STATE_CASTING, true);
        swing(net.minecraft.world.InteractionHand.MAIN_HAND);

        switch (rank()) {
            case AGENT -> {
                // Basic magecraft bolts
                for (int i = -1; i <= 1; i++) {
                    bolt(hand, aim.yRot((float) Math.toRadians(i * 10)), SpellBoltEntity.GANDR, 6, 2f, 0xFF808080, 0);
                }
                Vfx.burst(level(), hand, Vfx.P_SPARK, 8, 0.15f, 0.2f, 0xFF808080, 10);
                sound(GWSounds.MAGIC_CAST, 1f, 1f);
            }
            case ENFORCER -> {
                // Black Keys + bounded field
                for (int i = -2; i <= 2; i++) {
                    bolt(hand, aim.yRot((float) Math.toRadians(i * 15)), SpellBoltEntity.BLACK_KEY, 10, 3f, 0xFF101010, 0);
                }
                Vfx.of(VfxKind.CIRCLE, target.position().add(0, 0.1, 0)).a(4f).b(3).d(6).colors(0xFF404040, 0xFFFFFFFF).life(40).variant(Vfx.TEX_RUNE).send(level());
                sound(GWSounds.THROW, 1.2f, 0.9f);
            }
            case EXECUTOR -> {
                // Command spells - sealing bolts
                for (int i = -2; i <= 2; i++) {
                    bolt(hand, aim.yRot((float) Math.toRadians(i * 12)), SpellBoltEntity.RUNE, 12, 2.5f, 0xFF202020, 0);
                }
                Vfx.of(VfxKind.DOME, position()).a(5f).color(0x40202020).life(60).follow(this).send(level());
                sound(GWSounds.COMMAND_SEAL, 1.5f, 0.8f);
            }
            case GRAND -> {
                // True magecraft - reality marble fragment
                for (int i = 0; i < 8; i++) {
                    bolt(hand, aim.yRot((float) Math.toRadians(i * 45)), SpellBoltEntity.BROKEN_PHANTASM, 15, 4f, 0xFF000000, 0);
                }
                Vfx.of(VfxKind.SHOCKWAVE, position()).a(10).b(1).color(0xFF000000).life(30).variant(1).send(level());
                for (LivingEntity e : MagusManager.foesNear(this, target.position(), 10)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 2));
                }
                sound(GWSounds.MAGIC, 2f, 0.7f);
            }
        }
    }

    private void performSealing(LivingEntity target) {
        if (target instanceof ServantEntity s) {
            SealingDesignation current = s.sealingDesignation();
            SealingDesignation next = current.escalate();
            if (next != null) {
                s.setSealingDesignation(next);
                Vfx.of(VfxKind.PILLAR, s.position()).a(1.5f).b(20).colors(rank().color, 0xFFFFFFFF).life(60).range(120).send(level());
                Vfx.burst(level(), s.position().add(0, 1, 0), Vfx.P_RUNE, 30, 0.2f, 0.3f, rank().color, 40);
                sound(GWSounds.SEAL, 2f, 1f);
                say(Component.translatable("grailwar.enforcer.sealed", s.getName(), next.name));
            }
        }
        setState(STATE_SEALING, false);
    }

    private void bolt(Vec3 from, Vec3 dir, int type, float dmg, float speed, int color, int variant) {
        if (!(level() instanceof ServerLevel sl)) return;
        SpellBoltEntity bolt = new SpellBoltEntity(sl, this, type, dmg, 1f, color);
        bolt.setPos(from.x, from.y, from.z);
        bolt.shoot(dir, speed);
        bolt.variant(variant);
        sl.addFreshEntity(bolt);
    }

    private void sound(net.neoforged.neoforge.registries.DeferredHolder<SoundEvent, SoundEvent> s, float vol, float pitch) {
        level().playSound(null, blockPosition(), s.get(), SoundSource.HOSTILE, vol, pitch);
    }

    private void say(Component line) {
        if (tickCount - lastSpoke < 60) return;
        lastSpoke = tickCount;
        for (Player p : level().players()) {
            if (p.distanceToSqr(this) < 64 * 64) p.displayClientMessage(line, false);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("Rank", (byte) rank().ordinal());
        if (sealTarget != null) tag.putUUID("SealTarget", sealTarget);
        tag.putByte("State", entityData.get(DATA_STATE));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setRank(Rank.byOrdinal(tag.getByte("Rank")));
        sealTarget = tag.hasUUID("SealTarget") ? tag.getUUID("SealTarget") : null;
        entityData.set(DATA_STATE, tag.getByte("State"));
    }

    public static void spawnForTarget(ServerLevel level, LivingEntity target, SealingDesignation designation) {
        Rank rank = switch (designation) {
            case MONITORED -> Rank.AGENT;
            case DESIGNATED -> Rank.ENFORCER;
            case FORBIDDEN -> Rank.EXECUTOR;
            case SEALED -> Rank.GRAND;
            default -> Rank.AGENT;
        };
        EnforcerEntity enforcer = GWEntities.ENFORCER.get().create(level);
        if (enforcer == null) return;
        enforcer.moveTo(target.getX() + level.random.nextGaussian() * 8, target.getY(), target.getZ() + level.random.nextGaussian() * 8, 0, 0);
        enforcer.setRank(rank);
        enforcer.setSealTarget(target);
        enforcer.finalizeSpawn(level, level.getCurrentDifficultyAt(enforcer.blockPosition()), MobSpawnType.EVENT, null);
        level.addFreshEntity(enforcer);
        Vfx.of(VfxKind.PILLAR, enforcer.position()).a(1f).b(15).colors(rank.color, 0xFFFFFFFF).life(40).range(80).send(level);
    }
}
