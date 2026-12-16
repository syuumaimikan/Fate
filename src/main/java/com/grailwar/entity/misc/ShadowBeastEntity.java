package com.grailwar.entity.misc;

import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.LightLayer;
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
 * Shadow Beast - a creature of pure darkness and shadow.
 * Fast, stealthy predator that hunts at night. Can merge with shadows to teleport
 * and gains strength in darkness. Feared for its ability to drain light and life.
 */
public class ShadowBeastEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> DATA_SHADOW_FORM = SynchedEntityData.defineId(ShadowBeastEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<UUID>> DATA_MASTER = SynchedEntityData.defineId(ShadowBeastEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> DATA_NIGHT_POWER = SynchedEntityData.defineId(ShadowBeastEntity.class, EntityDataSerializers.BOOLEAN);

    private int masterCheckTimer;
    private int shadowTeleportCooldown;

    public ShadowBeastEntity(EntityType<? extends ShadowBeastEntity> type, Level level) {
        super(type, level);
        this.xpReward = 30;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 80)
                .add(Attributes.ATTACK_DAMAGE, 12)
                .add(Attributes.ARMOR, 4)
                .add(Attributes.MOVEMENT_SPEED, 0.4)
                .add(Attributes.FOLLOW_RANGE, 40)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(2, new RandomStrollGoal(this, 1.0));
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 16f));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false,
                e -> e instanceof Player || e instanceof com.grailwar.entity.servant.ServantEntity));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SHADOW_FORM, 0);
        builder.define(DATA_MASTER, Optional.empty());
        builder.define(DATA_NIGHT_POWER, false);
    }

    public int getShadowForm() {
        return entityData.get(DATA_SHADOW_FORM);
    }

    public void setShadowForm(int stage) {
        entityData.set(DATA_SHADOW_FORM, Mth.clamp(stage, 0, 3));
    }

    @Nullable
    public UUID getMasterUUID() {
        return entityData.get(DATA_MASTER).orElse(null);
    }

    public void setMasterUUID(@Nullable UUID uuid) {
        entityData.set(DATA_MASTER, Optional.ofNullable(uuid));
    }

    public boolean hasNightPower() {
        return entityData.get(DATA_NIGHT_POWER);
    }

    public void setNightPower(boolean on) {
        entityData.set(DATA_NIGHT_POWER, on);
    }

    @Override
    public void tick() {
        super.tick();

        // Night power detection
        if (level().dimension() == Level.OVERWORLD) {
            boolean night = level().isNight() || level().getBrightness(LightLayer.BLOCK, BlockPos.containing(position())) < 4;
            setNightPower(night);
        }

        if (level().isClientSide) {
            spawnParticles();
            return;
        }

        // Night power bonuses
        if (hasNightPower()) {
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.5);
            getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(16);
        } else {
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.35);
            getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(12);
        }

        // Shadow teleport
        if (shadowTeleportCooldown > 0) shadowTeleportCooldown--;

        if (level().isClientSide) {
            spawnParticles();
            return;
        }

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
        if (random.nextFloat() < 0.2f) {
            double x = getX() + (random.nextDouble() - 0.5) * getBbWidth();
            double y = getY() + random.nextDouble() * getBbHeight();
            double z = getZ() + (random.nextDouble() - 0.5) * getBbWidth();
            Vfx.of(VfxKind.BURST, new Vec3(x, y, z)).a(0.15f).b(2).color(0xFF101010).life(8).send(level());
        }
    }

    @Override
    public boolean doHurtTarget(Entity entity) {
        if (entity instanceof LivingEntity target) {
            target.hurt(level().damageSources().mobAttack(this), 12);
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
            target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0));
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 0));
        }
        return super.doHurtTarget(entity);
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        // Chance to dodge by turning into shadow
        if (random.nextFloat() < 0.2f && getShadowForm() > 0) {
            setShadowForm(getShadowForm() - 1);
            // Teleport away
            if (level() instanceof ServerLevel) {
                double x = getX() + (random.nextDouble() - 0.5) * 10;
                double z = getZ() + (random.nextDouble() - 0.5) * 10;
                teleportTo(x, getY(), z);
            }
            return false; // Dodged
        }
        return super.hurt(source, amount);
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
        return SoundEvents.WARDEN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WARDEN_DEATH;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.WARDEN_AMBIENT;
    }
}
