package com.grailwar.entity.misc;

import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Optional;
import java.util.UUID;

/**
 * Wisp - a minor spirit of light used for scouting and illumination.
 * The most basic familiar, formed from raw magical energy.
 * Emits constant light and can reveal invisible entities.
 */
public class WispEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> DATA_COLOR = SynchedEntityData.defineId(WispEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<UUID>> DATA_MASTER = SynchedEntityData.defineId(WispEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> DATA_REVEAL = SynchedEntityData.defineId(WispEntity.class, EntityDataSerializers.BOOLEAN);

    public enum WispColor {
        WHITE(0, 0xFFFFFFFF, "Pure"),
        BLUE(1, 0xFF4080FF, "Mana"),
        GREEN(2, 0xFF40FF80, "Life"),
        RED(3, 0xFFFF4040, "Warning"),
        PURPLE(4, 0xFFBF40FF, "Mystic"),
        GOLD(5, 0xFFFFD700, "Divine");

        public final int id;
        public final int color;
        public final String name;

        WispColor(int id, int color, String name) {
            this.id = id;
            this.color = color;
            this.name = name;
        }

        public static WispColor byId(int id) {
            for (WispColor c : values()) if (c.id == id) return c;
            return WHITE;
        }
    }

    private int masterCheckTimer;
    private float pulsePhase;

    public WispEntity(EntityType<? extends WispEntity> type, Level level) {
        super(type, level);
        this.xpReward = 5;
        this.noCulling = true;
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10)
                .add(Attributes.MOVEMENT_SPEED, 0.5)
                .add(Attributes.FOLLOW_RANGE, 48)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new RandomStrollGoal(this, 0.8));
        goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 16f));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COLOR, 0);
        builder.define(DATA_MASTER, Optional.empty());
        builder.define(DATA_REVEAL, false);
    }

    public WispColor getColor() {
        return WispColor.byId(entityData.get(DATA_COLOR));
    }

    public void setColor(WispColor color) {
        entityData.set(DATA_COLOR, color.id);
    }

    @Nullable
    public UUID getMasterUUID() {
        return entityData.get(DATA_MASTER).orElse(null);
    }

    public void setMasterUUID(@Nullable UUID uuid) {
        entityData.set(DATA_MASTER, Optional.ofNullable(uuid));
    }

    public boolean isRevealing() {
        return entityData.get(DATA_REVEAL);
    }

    public void setRevealing(boolean on) {
        entityData.set(DATA_REVEAL, on);
    }

    @Override
    public void tick() {
        super.tick();
        pulsePhase += 0.1f;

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

        // Reveal invisible entities nearby
        if (isRevealing() && tickCount % 20 == 0) {
            for (LivingEntity entity : level().getEntitiesOfClass(LivingEntity.class,
                    getBoundingBox().inflate(16, 8, 16),
                    e -> e != this && e.isAlive() && e.isInvisible())) {
                entity.removeEffect(net.minecraft.world.effect.MobEffects.INVISIBILITY);
            }
        }
    }

    private void spawnParticles() {
        WispColor color = getColor();
        for (int i = 0; i < 2; i++) {
            double angle = pulsePhase + i * Math.PI;
            double x = getX() + Math.cos(angle) * 0.3;
            double y = getY() + getBbHeight() * 0.5 + Math.sin(pulsePhase * 2) * 0.2;
            double z = getZ() + Math.sin(angle) * 0.3;
            Vfx.of(VfxKind.BURST, new Vec3(x, y, z)).a(0.1f).b(1).color(color.color).life(8).send(level());
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float damageMultiplier, net.minecraft.world.damagesource.DamageSource damageSource) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Color", getColor().id);
        if (getMasterUUID() != null) tag.putUUID("Master", getMasterUUID());
        tag.putBoolean("Reveal", isRevealing());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setColor(WispColor.byId(tag.getInt("Color")));
        if (tag.hasUUID("Master")) setMasterUUID(tag.getUUID("Master"));
        setRevealing(tag.getBoolean("Reveal"));
    }

    protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource damageSourceIn) {
        return SoundEvents.GLASS_BREAK;
    }

    protected SoundEvent getDeathSound() {
        return SoundEvents.GLASS_BREAK;
    }

    protected SoundEvent getAmbientSound() {
        return SoundEvents.EXPERIENCE_ORB_PICKUP;
    }
}
