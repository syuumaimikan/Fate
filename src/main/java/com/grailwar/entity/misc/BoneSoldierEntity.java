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
 * Bone Soldier - a skeletal warrior animated by necromancy.
 * Mindless undead that follow simple commands. High physical resistance,
 * immune to poison and wither. Can reassemble after being destroyed.
 */
public class BoneSoldierEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> DATA_WEAPON = SynchedEntityData.defineId(BoneSoldierEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<UUID>> DATA_MASTER = SynchedEntityData.defineId(BoneSoldierEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> DATA_REASSEMBLING = SynchedEntityData.defineId(BoneSoldierEntity.class, EntityDataSerializers.BOOLEAN);

    public enum Weapon {
        SWORD(0, "Sword", 8, 0.5f),
        SPEAR(1, "Spear", 6, 1.5f),
        AXE(2, "Axe", 10, 0.8f),
        BOW(3, "Bow", 5, 8.0f);

        public final int id;
        public final String name;
        public final int damage;
        public final float range;

        Weapon(int id, String name, int damage, float range) {
            this.id = id;
            this.name = name;
            this.damage = damage;
            this.range = range;
        }

        public static Weapon byId(int id) {
            for (Weapon w : values()) if (w.id == id) return w;
            return SWORD;
        }
    }

    private int masterCheckTimer;
    private int reassembleTimer;

    public BoneSoldierEntity(EntityType<? extends BoneSoldierEntity> type, Level level) {
        super(type, level);
        this.xpReward = 20;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 50)
                .add(Attributes.ATTACK_DAMAGE, 8)
                .add(Attributes.ARMOR, 8)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 32)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, false));
        goalSelector.addGoal(2, new RandomStrollGoal(this, 0.6));
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 16f));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false,
                e -> e instanceof Player || e instanceof com.grailwar.entity.servant.ServantEntity));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_WEAPON, 0);
        builder.define(DATA_MASTER, Optional.empty());
        builder.define(DATA_REASSEMBLING, false);
    }

    public Weapon getWeapon() {
        return Weapon.byId(entityData.get(DATA_WEAPON));
    }

    public void setWeapon(Weapon weapon) {
        entityData.set(DATA_WEAPON, weapon.id);
    }

    @Nullable
    public UUID getMasterUUID() {
        return entityData.get(DATA_MASTER).orElse(null);
    }

    public void setMasterUUID(@Nullable UUID uuid) {
        entityData.set(DATA_MASTER, Optional.ofNullable(uuid));
    }

    public boolean isReassembling() {
        return entityData.get(DATA_REASSEMBLING);
    }

    public void setReassembling(boolean on) {
        entityData.set(DATA_REASSEMBLING, on);
    }

    @Override
    public void tick() {
        super.tick();

        if (level().isClientSide) {
            spawnParticles();
            return;
        }

        // Reassembly after death
        if (isReassembling()) {
            reassembleTimer--;
            if (reassembleTimer <= 0) {
                setReassembling(false);
                heal(getMaxHealth());
                setHealth(getMaxHealth());
            }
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
        if (random.nextFloat() < 0.05f) {
            double x = getX() + (random.nextDouble() - 0.5) * getBbWidth();
            double y = getY() + random.nextDouble() * getBbHeight();
            double z = getZ() + (random.nextDouble() - 0.5) * getBbWidth();
            Vfx.of(VfxKind.BURST, new Vec3(x, y, z)).a(0.1f).b(1).color(0xFFE0E0E0).life(6).send(level());
        }
    }

    @Override
    public boolean doHurtTarget(Entity entity) {
        if (entity instanceof LivingEntity target) {
            Weapon weapon = getWeapon();
            target.hurt(level().damageSources().mobAttack(this), weapon.damage);
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 0));
        }
        return super.doHurtTarget(entity);
    }

    @Override
    public void die(net.minecraft.world.damagesource.DamageSource source) {
        // Chance to reassemble instead of dying
        if (!isReassembling() && random.nextFloat() < 0.3f && getMasterUUID() != null) {
            setReassembling(true);
            reassembleTimer = 100; // 5 seconds
            // Visual effect
            if (level() instanceof ServerLevel serverLevel) {
                serverLevel.playSound(null, blockPosition(), SoundEvents.SKELETON_HURT, net.minecraft.sounds.SoundSource.HOSTILE, 1.0f, 0.5f);
            }
            // Cancel death
            setHealth(1);
            return;
        }
        super.die(source);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Weapon", getWeapon().id);
        if (getMasterUUID() != null) tag.putUUID("Master", getMasterUUID());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setWeapon(Weapon.byId(tag.getInt("Weapon")));
        if (tag.hasUUID("Master")) setMasterUUID(tag.getUUID("Master"));
    }

    @Override
    public boolean causeFallDamage(float distance, float damageMultiplier, net.minecraft.world.damagesource.DamageSource damageSource) {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource damageSourceIn) {
        return SoundEvents.SKELETON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SKELETON_DEATH;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SKELETON_AMBIENT;
    }
}
