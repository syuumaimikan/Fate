package com.grailwar.entity.misc;

import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundEvent;
import com.grailwar.registry.GWSounds;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Holder;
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
 * Elemental - a spirit of pure elemental energy.
 * Four variants: Fire, Water, Wind, Earth.
 * Each has unique abilities and provides elemental support to their master.
 */
public class ElementalEntity extends PathfinderMob {
    public enum Element {
        FIRE(0, "Fire", 0xFFFF4000,
                MobEffects.FIRE_RESISTANCE.value(), MobEffects.DAMAGE_BOOST.value()),
        WATER(1, "Water", 0xFF0080FF,
                MobEffects.WATER_BREATHING.value(), MobEffects.DOLPHINS_GRACE.value()),
        WIND(2, "Wind", 0xFF80FF80,
                MobEffects.LEVITATION.value(), MobEffects.MOVEMENT_SPEED.value()),
        EARTH(3, "Earth", 0xFF806020,
                MobEffects.DAMAGE_RESISTANCE.value(), MobEffects.MOVEMENT_SLOWDOWN.value());

        public final int id;
        public final String name;
        public final int color;
        public final MobEffect buff;
        public final MobEffect debuff;

        Element(int id, String name, int color,
                MobEffect buff, MobEffect debuff) {
            this.id = id;
            this.name = name;
            this.color = color;
            this.buff = buff;
            this.debuff = debuff;
        }

        public SimpleParticleType getParticle() {
            return switch (this) {
                case FIRE -> ParticleTypes.FLAME;
                case WATER -> ParticleTypes.HEART;
                case WIND -> ParticleTypes.ENCHANT;
                case EARTH -> ParticleTypes.SMOKE;
            };
        }

        public static Element byId(int id) {
            for (Element e : values()) if (e.id == id) return e;
            return FIRE;
        }
    }

    private static final EntityDataAccessor<Integer> DATA_ELEMENT = SynchedEntityData.defineId(ElementalEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<UUID>> DATA_MASTER = SynchedEntityData.defineId(ElementalEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> DATA_POWER = SynchedEntityData.defineId(ElementalEntity.class, EntityDataSerializers.INT);

    private int masterCheckTimer;

    public ElementalEntity(EntityType<? extends ElementalEntity> type, Level level) {
        super(type, level);
        this.xpReward = 25;
        this.noCulling = true;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 60)
                .add(Attributes.ATTACK_DAMAGE, 10)
                .add(Attributes.ARMOR, 4)
                .add(Attributes.MOVEMENT_SPEED, 0.35)
                .add(Attributes.FOLLOW_RANGE, 32)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, false));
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
        builder.define(DATA_ELEMENT, 0);
        builder.define(DATA_MASTER, Optional.empty());
        builder.define(DATA_POWER, 0);
    }

    public Element getElement() {
        return Element.byId(entityData.get(DATA_ELEMENT));
    }

    public void setElement(Element element) {
        entityData.set(DATA_ELEMENT, element.id);
    }

    @Nullable
    public UUID getMasterUUID() {
        return entityData.get(DATA_MASTER).orElse(null);
    }

    public void setMasterUUID(@Nullable UUID uuid) {
        entityData.set(DATA_MASTER, Optional.ofNullable(uuid));
    }

    public int getPower() {
        return entityData.get(DATA_POWER);
    }

    public void setPower(int power) {
        entityData.set(DATA_POWER, Mth.clamp(power, 0, 3));
    }

    @Override
    public void tick() {
        super.tick();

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

        // Grant elemental buff to master
        if (tickCount % 200 == 0) {
            UUID masterId = getMasterUUID();
            if (masterId != null && level() instanceof ServerLevel serverLevel) {
                var master = serverLevel.getEntity(masterId);
                if (master instanceof LivingEntity living && distanceTo(living) < 20) {
                    Element element = getElement();
                    living.addEffect(new MobEffectInstance(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(element.buff), 400, getPower()));
                }
            }
        }
    }

    private void spawnParticles() {
        Element element = getElement();
        if (random.nextFloat() < 0.3f) {
            double x = getX() + (random.nextDouble() - 0.5) * getBbWidth();
            double y = getY() + random.nextDouble() * getBbHeight();
            double z = getZ() + (random.nextDouble() - 0.5) * getBbWidth();
            level().addParticle(element.getParticle(), x, y, z, 0, 0, 0);
        }
    }

    @Override
    public boolean doHurtTarget(Entity entity) {
        if (entity instanceof LivingEntity target) {
            Element element = getElement();
            int power = getPower();
            target.hurt(level().damageSources().mobAttack(this), 8 + power * 2);
            target.addEffect(new MobEffectInstance(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(element.debuff), 200, power));
        }
        return super.doHurtTarget(entity);
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        // Resistance to own element
        if (source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE) && getElement() == Element.FIRE) return false;
        if (source.is(net.minecraft.tags.DamageTypeTags.IS_FREEZING) && getElement() == Element.WATER) return false;
        return super.hurt(source, amount);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Element", getElement().id);
        if (getMasterUUID() != null) tag.putUUID("Master", getMasterUUID());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setElement(Element.byId(tag.getInt("Element")));
        if (tag.hasUUID("Master")) setMasterUUID(tag.getUUID("Master"));
    }

    @Override
    public boolean causeFallDamage(float distance, float damageMultiplier, net.minecraft.world.damagesource.DamageSource damageSource) {
        return getElement() == Element.EARTH ? false : super.causeFallDamage(distance, damageMultiplier, damageSource);
    }

    @Override
    protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource damageSourceIn) {
        return switch (getElement()) {
            case FIRE -> SoundEvents.BLAZE_HURT;
            case WATER -> SoundEvents.DOLPHIN_HURT;
            case WIND -> GWSounds.WIND_BURST.get();
            case EARTH -> SoundEvents.IRON_GOLEM_HURT;
        };
    }

    @Override
    protected SoundEvent getDeathSound() {
        return switch (getElement()) {
            case FIRE -> SoundEvents.BLAZE_DEATH;
            case WATER -> SoundEvents.DOLPHIN_DEATH;
            case WIND -> GWSounds.WIND_BURST.get();
            case EARTH -> SoundEvents.IRON_GOLEM_DEATH;
        };
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return switch (getElement()) {
            case FIRE -> SoundEvents.BLAZE_AMBIENT;
            case WATER -> SoundEvents.DOLPHIN_AMBIENT;
            case WIND -> GWSounds.WHOOSH.get();
            case EARTH -> SoundEvents.IRON_GOLEM_HURT;
        };
    }
}
