package com.grailwar.entity.misc;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.registry.GWSounds;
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
import net.minecraft.world.damagesource.DamageTypes;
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
 * Pale Rider's Familiars - Disease spirits that spread pestilence.
 * Manifestations of the concept of "Death by Disease" from the Pale Horse.
 * Can infect enemies with various status effects and spread to nearby entities.
 */
public class PaleRiderFamiliarEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> DATA_DISEASE_TYPE = SynchedEntityData.defineId(PaleRiderFamiliarEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<UUID>> DATA_MASTER = SynchedEntityData.defineId(PaleRiderFamiliarEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> DATA_INFECTION_STAGE = SynchedEntityData.defineId(PaleRiderFamiliarEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_SPORE_CLOUD = SynchedEntityData.defineId(PaleRiderFamiliarEntity.class, EntityDataSerializers.BOOLEAN);

    public enum DiseaseType {
        PESTILENCE(0, 0xFF8B0000, "Pestilence", "Spreads weakness and decay"),
        PLAGUE(1, 0xFF2A2A2A, "Plague", "Spreads withering and contagion"),
        FAMINE(2, 0xFF8B4513, "Famine", "Drains hunger and strength"),
        DEATH(3, 0xFF1A1A1A, "Death", "Instant death chance, fear");

        public final int id;
        public final int color;
        public final String name;
        public final String description;

        DiseaseType(int id, int color, String name, String description) {
            this.id = id;
            this.color = color;
            this.name = name;
            this.description = description;
        }

        public static DiseaseType byId(int id) {
            for (DiseaseType type : values()) if (type.id == id) return type;
            return PESTILENCE;
        }
    }

    private int infectionTick;
    private int spreadCooldown;
    private int masterCheckTimer;

    public PaleRiderFamiliarEntity(EntityType<? extends PaleRiderFamiliarEntity> type, Level level) {
        super(type, level);
        this.xpReward = 10;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40)
                .add(Attributes.ATTACK_DAMAGE, 6)
                .add(Attributes.ARMOR, 4)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 32)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new RandomStrollGoal(this, 0.8));
        goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 16f));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, e -> e instanceof ServantEntity || e instanceof Player));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_DISEASE_TYPE, 0);
        builder.define(DATA_MASTER, Optional.empty());
        builder.define(DATA_INFECTION_STAGE, 0);
        builder.define(DATA_SPORE_CLOUD, false);
    }

    public DiseaseType getDiseaseType() {
        return DiseaseType.byId(entityData.get(DATA_DISEASE_TYPE));
    }

    public void setDiseaseType(DiseaseType type) {
        entityData.set(DATA_DISEASE_TYPE, type.id);
    }

    @Nullable
    public UUID getMasterUUID() {
        return entityData.get(DATA_MASTER).orElse(null);
    }

    public void setMasterUUID(@Nullable UUID uuid) {
        entityData.set(DATA_MASTER, Optional.ofNullable(uuid));
    }

    public int getInfectionStage() {
        return entityData.get(DATA_INFECTION_STAGE);
    }

    public void setInfectionStage(int stage) {
        entityData.set(DATA_INFECTION_STAGE, Mth.clamp(stage, 0, 3));
    }

    public boolean hasSporeCloud() {
        return entityData.get(DATA_SPORE_CLOUD);
    }

    public void setSporeCloud(boolean on) {
        entityData.set(DATA_SPORE_CLOUD, on);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            spawnParticles();
            return;
        }

        // Infection progression
        infectionTick++;
        if (infectionTick >= 200) { // Every 10 seconds
            infectionTick = 0;
            int stage = getInfectionStage();
            if (stage < 3) setInfectionStage(stage + 1);
        }

        // Spore cloud spread
        if (hasSporeCloud() && spreadCooldown <= 0) {
            spreadSpores();
            spreadCooldown = 60; // Every 3 seconds
        } else if (spreadCooldown > 0) {
            spreadCooldown--;
        }

        // Master validation
        if (masterCheckTimer++ >= 100) {
            masterCheckTimer = 0;
            UUID masterId = getMasterUUID();
            if (masterId != null && level() instanceof ServerLevel serverLevel) {
                if (serverLevel.getEntity(masterId) == null) {
                    // Master died, familiar dissolves
                    discard();
                }
            }
        }

        // Passive disease aura
        if (tickCount % 40 == 0) {
            DiseaseType type = getDiseaseType();
            for (LivingEntity entity : level().getEntitiesOfClass(LivingEntity.class,
                    getBoundingBox().inflate(4, 3, 4),
                    e -> e != this && e.isAlive() && (e instanceof Player || e instanceof ServantEntity))) {
                applyDiseaseEffect(entity, type);
            }
        }
    }

    private void spawnParticles() {
        DiseaseType type = getDiseaseType();
        if (random.nextFloat() < 0.3f) {
            Vec3 pos = position().add((random.nextDouble() - 0.5) * getBbWidth(), random.nextDouble() * getBbHeight(), (random.nextDouble() - 0.5) * getBbWidth());
            Vfx.of(VfxKind.BURST, pos).a(0.15f).b(2).color(type.color).life(10).send(level());
        }
        if (hasSporeCloud() && random.nextFloat() < 0.5f) {
            Vec3 pos = position().add((random.nextDouble() - 0.5) * 2, 0.5, (random.nextDouble() - 0.5) * 2);
            Vfx.of(VfxKind.CLOUD, pos).a(0.3f).b(1).color(type.color).life(15).send(level());
        }
    }

    private void spreadSpores() {
        DiseaseType type = getDiseaseType();
        for (LivingEntity entity : level().getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().inflate(8, 4, 8),
                e -> e != this && e.isAlive() && (e instanceof Player || e instanceof ServantEntity))) {
            applyDiseaseEffect(entity, type);
            // Chance to create new familiar
            if (random.nextFloat() < 0.05f && !(entity instanceof PaleRiderFamiliarEntity)) {
                // Infection creates a new familiar on death
                entity.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.WITHER, 600, 1));
            }
        }
        // Visual
        Vfx.of(VfxKind.BURST, position().add(0, 1, 0)).a(0.5f).b(10).color(type.color).life(20).send(level());
        sound(GWSounds.CURSE.get(), 1.0f, 1.2f);
    }

    private void applyDiseaseEffect(LivingEntity target, DiseaseType type) {
        if (target.isInvulnerable()) return;

        switch (type) {
            case PESTILENCE -> {
                target.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.WEAKNESS, 200, 1));
                target.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 200, 0));
            }
            case PLAGUE -> {
                target.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.WITHER, 200, 0));
                target.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.POISON, 200, 0));
            }
            case FAMINE -> {
                target.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.HUNGER, 200, 1));
                target.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.DIG_SLOWDOWN, 200, 1));
                if (target instanceof Player player) {
                    player.causeFoodExhaustion(0.5f);
                }
            }
            case DEATH -> {
                target.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.WITHER, 100, 1));
                target.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.DARKNESS, 200, 0));
                // Small chance of instant kill on very low health
                if (target.getHealth() < target.getMaxHealth() * 0.1f && random.nextFloat() < 0.02f) {
                    target.hurt(level().damageSources().magic(), Float.MAX_VALUE);
                }
            }
        }
    }

    @Override
    public boolean doHurtTarget(Entity entity) {
        if (entity instanceof LivingEntity target) {
            applyDiseaseEffect(target, getDiseaseType());
            // Chance to infect
            if (random.nextFloat() < 0.3f) {
                target.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.WITHER, 400, 0));
            }
        }
        return super.doHurtTarget(entity);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("DiseaseType", getDiseaseType().id);
        if (getMasterUUID() != null) tag.putUUID("Master", getMasterUUID());
        tag.putInt("InfectionStage", getInfectionStage());
        tag.putBoolean("SporeCloud", hasSporeCloud());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setDiseaseType(DiseaseType.byId(tag.getInt("DiseaseType")));
        if (tag.hasUUID("Master")) setMasterUUID(tag.getUUID("Master"));
        setInfectionStage(tag.getInt("InfectionStage"));
        setSporeCloud(tag.getBoolean("SporeCloud"));
    }

    @Override
    public boolean causeFallDamage(float distance, float damageMultiplier, DamageSource damageSource) {
        return false;
    }

    protected SoundEvent getHurtSound(DamageSource damageSourceIn) {
        return SoundEvents.HUSK_HURT;
    }

    protected SoundEvent getDeathSound() {
        return SoundEvents.HUSK_DEATH;
    }

    protected SoundEvent getAmbientSound() {
        return SoundEvents.HUSK_AMBIENT;
    }

    public void sound(SoundEvent event, float volume, float pitch) {
        playSound(event, volume, pitch);
    }
}