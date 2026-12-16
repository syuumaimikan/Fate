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
 * Shade - a shadow familiar specializing in stealth and assassination.
 * Moves silently through shadows, can become invisible, and delivers critical strikes from behind.
 * Favored by assassins and practitioners of shadow magecraft.
 */
public class ShadeEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> DATA_STEALTH_STAGE = SynchedEntityData.defineId(ShadeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<UUID>> DATA_MASTER = SynchedEntityData.defineId(ShadeEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> DATA_SHADOW_STEP = SynchedEntityData.defineId(ShadeEntity.class, EntityDataSerializers.BOOLEAN);

    private int masterCheckTimer;
    private int stealthCooldown;
    private int shadowStepCooldown;

    public ShadeEntity(EntityType<? extends ShadeEntity> type, Level level) {
        super(type, level);
        this.xpReward = 15;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30)
                .add(Attributes.ATTACK_DAMAGE, 8)
                .add(Attributes.ARMOR, 2)
                .add(Attributes.MOVEMENT_SPEED, 0.4)
                .add(Attributes.FOLLOW_RANGE, 32)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.3);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new RandomStrollGoal(this, 1.0));
        goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 12f));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false,
                e -> e instanceof Player || e instanceof com.grailwar.entity.servant.ServantEntity));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STEALTH_STAGE, 0);
        builder.define(DATA_MASTER, Optional.empty());
        builder.define(DATA_SHADOW_STEP, false);
    }

    public int getStealthStage() {
        return entityData.get(DATA_STEALTH_STAGE);
    }

    public void setStealthStage(int stage) {
        entityData.set(DATA_STEALTH_STAGE, Mth.clamp(stage, 0, 3));
    }

    @Nullable
    public UUID getMasterUUID() {
        return entityData.get(DATA_MASTER).orElse(null);
    }

    public void setMasterUUID(@Nullable UUID uuid) {
        entityData.set(DATA_MASTER, Optional.ofNullable(uuid));
    }

    public boolean isShadowStepping() {
        return entityData.get(DATA_SHADOW_STEP);
    }

    public void setShadowStep(boolean on) {
        entityData.set(DATA_SHADOW_STEP, on);
    }

    @Override
    public void tick() {
        super.tick();

        if (level().isClientSide) {
            spawnParticles();
            return;
        }

        // Stealth progression
        if (!isInvisible() && getStealthStage() < 3) {
            setStealthStage(getStealthStage() + 1);
            if (getStealthStage() >= 3) {
                addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 600, 0, false, false));
            }
        }

        // Shadow step cooldown
        if (shadowStepCooldown > 0) shadowStepCooldown--;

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

        // Passive stealth - move faster while invisible
        if (isInvisible()) {
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.5);
        } else {
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.4);
        }
    }

    private void spawnParticles() {
        if (isInvisible() && random.nextFloat() < 0.1f) {
            double x = getX() + (random.nextDouble() - 0.5) * getBbWidth();
            double y = getY() + random.nextDouble() * getBbHeight();
            double z = getZ() + (random.nextDouble() - 0.5) * getBbWidth();
            Vfx.of(VfxKind.BURST, new Vec3(x, y, z)).a(0.08f).b(1).color(0xFF202020).life(6).send(level());
        }
    }

    @Override
    public boolean doHurtTarget(Entity entity) {
        if (entity instanceof LivingEntity target) {
            // Backstab bonus when invisible
            if (isInvisible()) {
                target.hurt(level().damageSources().mobAttack(this), 12);
                target.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 1));
                // Break invisibility after attack
                removeEffect(MobEffects.INVISIBILITY);
                setStealthStage(0);
            } else {
                // Apply blindness from shadow touch
                target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
                target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0));
            }
        }
        return super.doHurtTarget(entity);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (getMasterUUID() != null) tag.putUUID("Master", getMasterUUID());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Master")) setMasterUUID(tag.getUUID("Master"));
    }

    @Override
    public boolean causeFallDamage(float distance, float damageMultiplier, net.minecraft.world.damagesource.DamageSource damageSource) {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource damageSourceIn) {
        return SoundEvents.VEX_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VEX_DEATH;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.VEX_AMBIENT;
    }
}
