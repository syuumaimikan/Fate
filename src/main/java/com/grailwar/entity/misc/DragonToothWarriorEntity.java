package com.grailwar.entity.misc;

import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Optional;
import java.util.UUID;

/**
 * Dragon Tooth Warrior - a soldier born from a dragon's tooth.
 * Ancient Greek mythology: Cadmus sowed dragon teeth to create the Spartoi.
 * Strong, disciplined warriors with dragon-scale armor and fire breath.
 */
public class DragonToothWarriorEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> DATA_RANK = SynchedEntityData.defineId(DragonToothWarriorEntity.class, EntityDataSerializers.INT);

    public enum Rank {
        RECRUIT(0, "Recruit", 60, 10, 0.3f, 4.0f),
        VETERAN(1, "Veteran", 90, 14, 0.35f, 6.0f),
        CHAMPION(2, "Champion", 120, 18, 0.4f, 8.0f),
        CAPTAIN(3, "Captain", 150, 22, 0.45f, 10.0f);

        public final int id;
        public final String name;
        public final int maxHealth;
        public final int attackDamage;
        public final float speed;
        public final float armor;

        Rank(int id, String name, int maxHealth, int attackDamage, float speed, float armor) {
            this.id = id;
            this.name = name;
            this.maxHealth = maxHealth;
            this.attackDamage = attackDamage;
            this.speed = speed;
            this.armor = armor;
        }

        public static Rank byId(int id) {
            for (Rank r : values()) if (r.id == id) return r;
            return RECRUIT;
        }
    }

    private static final EntityDataAccessor<Integer> DATA_RANK_ID = SynchedEntityData.defineId(DragonToothWarriorEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<UUID>> DATA_MASTER = SynchedEntityData.defineId(DragonToothWarriorEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> DATA_DRAGON_FURY = SynchedEntityData.defineId(DragonToothWarriorEntity.class, EntityDataSerializers.BOOLEAN);

    private int masterCheckTimer;
    private int fireBreathCooldown;

    public DragonToothWarriorEntity(EntityType<? extends DragonToothWarriorEntity> type, Level level) {
        super(type, level);
        this.xpReward = 40;
    }

    public static AttributeSupplier.Builder createAttributes(Rank rank) {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, rank.maxHealth)
                .add(Attributes.ATTACK_DAMAGE, rank.attackDamage)
                .add(Attributes.ARMOR, rank.armor)
                .add(Attributes.MOVEMENT_SPEED, rank.speed)
                .add(Attributes.FOLLOW_RANGE, 40)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.3f);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.1, false));
        goalSelector.addGoal(2, new RandomStrollGoal(this, 0.8));
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 16f));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false,
                e -> e instanceof Player || e instanceof com.grailwar.entity.servant.ServantEntity));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_RANK_ID, 0);
        builder.define(DATA_MASTER, Optional.empty());
        builder.define(DATA_DRAGON_FURY, false);
    }

    public Rank getRank() {
        return Rank.byId(entityData.get(DATA_RANK_ID));
    }

    public void setRank(Rank rank) {
        entityData.set(DATA_RANK_ID, rank.id);
    }

    @Nullable
    public UUID getMasterUUID() {
        return entityData.get(DATA_MASTER).orElse(null);
    }

    public void setMasterUUID(@Nullable UUID uuid) {
        entityData.set(DATA_MASTER, Optional.ofNullable(uuid));
    }

    public boolean hasDragonFury() {
        return entityData.get(DATA_DRAGON_FURY);
    }

    public void setDragonFury(boolean on) {
        entityData.set(DATA_DRAGON_FURY, on);
    }

    @Override
    public void tick() {
        super.tick();

        if (level().isClientSide) {
            spawnParticles();
            return;
        }

        // Dragon Fury mode when low health
        if (!hasDragonFury() && getHealth() < getMaxHealth() * 0.3f) {
            setDragonFury(true);
        }

        // Fire breath
        if (fireBreathCooldown > 0) fireBreathCooldown--;

        // Master validation
        if (masterCheckTimer++ >= 100) {
            masterCheckTimer = 0;
            UUID masterId = getMasterUUID();
            if (masterId != null && level() instanceof ServerLevel serverLevel) {
                if (serverLevel.getEntity(masterId) == null) {
                    discard();
                }
            }
        }
    }

    private void spawnParticles() {
        if (hasDragonFury() && random.nextFloat() < 0.3f) {
            double x = getX() + (random.nextDouble() - 0.5) * getBbWidth();
            double y = getY() + random.nextDouble() * getBbHeight();
            double z = getZ() + (random.nextDouble() - 0.5) * getBbWidth();
            Vfx.of(VfxKind.BURST, new Vec3(x, y, z)).a(0.2f).b(3).color(0xFFFF4000).life(8).send(level());
        }
    }

    @Override
    public boolean doHurtTarget(Entity entity) {
        if (entity instanceof LivingEntity target) {
            Rank rank = getRank();
            int damage = rank.attackDamage + (hasDragonFury() ? 6 : 0);
            target.hurt(level().damageSources().mobAttack(this), damage);
            target.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, hasDragonFury() ? 200 : 100, 1));

            // Fire breath attack when in Dragon Fury
            if (hasDragonFury() && fireBreathCooldown <= 0 && distanceTo(target) < 8 && distanceTo(target) > 2) {
                fireBreath(target);
                fireBreathCooldown = 60;
            }
        }
        return super.doHurtTarget(entity);
    }

    private void fireBreath(LivingEntity target) {
        Vec3 from = position().add(0, getBbHeight() * 0.8, 0);
        Vec3 to = target.position().add(0, target.getBbHeight() * 0.5, 0);
        Vec3 dir = to.subtract(from).normalize();

        // Damage all entities in cone
        for (LivingEntity entity : level().getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().inflate(8, 4, 8),
                e -> e != this && e.isAlive())) {
            Vec3 toEntity = entity.position().subtract(from);
            if (toEntity.dot(dir) > 0 && toEntity.length() < 8) {
                double angle = Math.acos(toEntity.normalize().dot(dir));
                if (angle < Math.PI / 6) { // 30 degree cone
                    entity.hurt(level().damageSources().mobAttack(this), 12);
                    entity.igniteForSeconds(4);
                }
            }
        }

        // Visual
        if (level() instanceof ServerLevel) {
            level().playSound(null, blockPosition(), SoundEvents.DRAGON_FIREBALL_EXPLODE, net.minecraft.sounds.SoundSource.HOSTILE, 1.0f, 0.8f);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Rank", getRank().id);
        if (getMasterUUID() != null) tag.putUUID("Master", getMasterUUID());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setRank(Rank.byId(tag.getInt("Rank")));
        if (tag.hasUUID("Master")) setMasterUUID(tag.getUUID("Master"));
    }

    @Override
    public boolean causeFallDamage(float distance, float damageMultiplier, net.minecraft.world.damagesource.DamageSource damageSource) {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource damageSourceIn) {
        return SoundEvents.ZOMBIE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ZOMBIE_DEATH;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ZOMBIE_AMBIENT;
    }
}
