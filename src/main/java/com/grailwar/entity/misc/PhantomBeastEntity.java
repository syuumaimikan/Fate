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
 * Phantom Beast - a familiar modeled after legendary creatures.
 * Four variants: Griffin, Chimera, Hydra, Cerberus.
 * Powerful combat familiars with unique multi-attack patterns.
 */
public class PhantomBeastEntity extends PathfinderMob {
    public enum BeastType {
        GRIFFIN(0, "Griffin", 0xFFFFD700, 100, 14, 0.4f, 8.0f, 0.5f),
        CHIMERA(1, "Chimera", 0xFFFF4080, 120, 16, 0.35f, 10.0f, 0.4f),
        HYDRA(2, "Hydra", 0xFF00FF00, 150, 12, 0.3f, 15.0f, 0.6f),
        CERBERUS(3, "Cerberus", 0xFF800080, 130, 15, 0.4f, 12.0f, 0.5f);

        public final int id;
        public final String name;
        public final int color;
        public final int maxHealth;
        public final int attackDamage;
        public final float speed;
        public final double knockbackResist;
        public final double armor;

        BeastType(int id, String name, int color, int maxHealth, int attackDamage,
                  float speed, double knockbackResist, double armor) {
            this.id = id;
            this.name = name;
            this.color = color;
            this.maxHealth = maxHealth;
            this.attackDamage = attackDamage;
            this.speed = speed;
            this.knockbackResist = knockbackResist;
            this.armor = armor;
        }

        public static BeastType byId(int id) {
            for (BeastType b : values()) if (b.id == id) return b;
            return GRIFFIN;
        }
    }

    private static final EntityDataAccessor<Integer> DATA_BEAST_TYPE = SynchedEntityData.defineId(PhantomBeastEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<UUID>> DATA_MASTER = SynchedEntityData.defineId(PhantomBeastEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> DATA_HEAD_COUNT = SynchedEntityData.defineId(PhantomBeastEntity.class, EntityDataSerializers.INT);

    private int masterCheckTimer;
    private int multiAttackTimer;

    public PhantomBeastEntity(EntityType<? extends PhantomBeastEntity> type, Level level) {
        super(type, level);
        this.xpReward = 50;
    }

    public static AttributeSupplier.Builder createAttributes(BeastType beastType) {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, beastType.maxHealth)
                .add(Attributes.ATTACK_DAMAGE, beastType.attackDamage)
                .add(Attributes.ARMOR, (float) beastType.armor)
                .add(Attributes.MOVEMENT_SPEED, beastType.speed)
                .add(Attributes.FOLLOW_RANGE, 40)
                .add(Attributes.KNOCKBACK_RESISTANCE, beastType.knockbackResist);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.2, true));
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
        builder.define(DATA_BEAST_TYPE, 0);
        builder.define(DATA_MASTER, Optional.empty());
        builder.define(DATA_HEAD_COUNT, 1);
    }

    public BeastType getBeastType() {
        return BeastType.byId(entityData.get(DATA_BEAST_TYPE));
    }

    public void setBeastType(BeastType type) {
        entityData.set(DATA_BEAST_TYPE, type.id);
    }

    @Nullable
    public UUID getMasterUUID() {
        return entityData.get(DATA_MASTER).orElse(null);
    }

    public void setMasterUUID(@Nullable UUID uuid) {
        entityData.set(DATA_MASTER, Optional.ofNullable(uuid));
    }

    public int getHeadCount() {
        return entityData.get(DATA_HEAD_COUNT);
    }

    public void setHeadCount(int count) {
        entityData.set(DATA_HEAD_COUNT, Mth.clamp(count, 1, 3));
    }

    @Override
    public void tick() {
        super.tick();

        if (level().isClientSide) {
            spawnParticles();
            return;
        }

        // Multi-attack for Hydra and Cerberus
        if (multiAttackTimer > 0) multiAttackTimer--;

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
        BeastType type = getBeastType();
        if (random.nextFloat() < 0.1f) {
            double x = getX() + (random.nextDouble() - 0.5) * getBbWidth();
            double y = getY() + random.nextDouble() * getBbHeight();
            double z = getZ() + (random.nextDouble() - 0.5) * getBbWidth();
            Vfx.of(VfxKind.BURST, new Vec3(x, y, z)).a(0.2f).b(3).color(type.color).life(10).send(level());
        }
    }

    @Override
    public boolean doHurtTarget(Entity entity) {
        if (entity instanceof LivingEntity target) {
            BeastType type = getBeastType();
            int damage = type.attackDamage + getHeadCount() * 2;
            target.hurt(level().damageSources().mobAttack(this), damage);

            // Multi-attack for multi-headed beasts
            if (getBeastType() == BeastType.HYDRA || getBeastType() == BeastType.CERBERUS) {
                if (multiAttackTimer <= 0 && getHeadCount() > 1) {
                    multiAttackTimer = 20;
                    for (int i = 1; i < getHeadCount(); i++) {
                        target.hurt(level().damageSources().mobAttack(this), damage / 2);
                    }
                }
            }

            // Elemental effects based on beast type
            switch (getBeastType()) {
                case GRIFFIN -> target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 60, 1));
                case CHIMERA -> target.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 1));
                case HYDRA -> target.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 1));
                case CERBERUS -> target.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 2));
            }
        }
        return super.doHurtTarget(entity);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("BeastType", getBeastType().id);
        if (getMasterUUID() != null) tag.putUUID("Master", getMasterUUID());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setBeastType(BeastType.byId(tag.getInt("BeastType")));
        if (tag.hasUUID("Master")) setMasterUUID(tag.getUUID("Master"));
    }

    @Override
    public boolean causeFallDamage(float distance, float damageMultiplier, net.minecraft.world.damagesource.DamageSource damageSource) {
        return getBeastType() == BeastType.GRIFFIN ? false : super.causeFallDamage(distance, damageMultiplier, damageSource);
    }

    @Override
    protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource damageSourceIn) {
        return switch (getBeastType()) {
            case GRIFFIN -> SoundEvents.PHANTOM_HURT;
            case CHIMERA -> SoundEvents.HOGLIN_HURT;
            case HYDRA -> SoundEvents.WARDEN_HURT;
            case CERBERUS -> SoundEvents.WARDEN_HURT;
        };
    }

    @Override
    protected SoundEvent getDeathSound() {
        return switch (getBeastType()) {
            case GRIFFIN -> SoundEvents.PHANTOM_DEATH;
            case CHIMERA -> SoundEvents.HOGLIN_DEATH;
            case HYDRA -> SoundEvents.WARDEN_DEATH;
            case CERBERUS -> SoundEvents.WARDEN_DEATH;
        };
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return switch (getBeastType()) {
            case GRIFFIN -> SoundEvents.PHANTOM_AMBIENT;
            case CHIMERA -> SoundEvents.HOGLIN_AMBIENT;
            case HYDRA -> SoundEvents.WARDEN_AMBIENT;
            case CERBERUS -> SoundEvents.WARDEN_AMBIENT;
        };
    }
}
