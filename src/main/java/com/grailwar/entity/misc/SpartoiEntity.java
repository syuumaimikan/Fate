package com.grailwar.entity.misc;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.core.ServantType;
import com.grailwar.particle.FxOptions;
import com.grailwar.registry.GWEntities;
import com.grailwar.registry.GWParticles;
import com.grailwar.registry.GWSounds;
import com.grailwar.util.FxUtil;
import com.grailwar.vfx.Vfx;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.UUID;

/** Dragon-tooth warrior: a skeletal soldier raised by the Caster, crumbling after half a minute. */
public class SpartoiEntity extends PathfinderMob implements GeoEntity {
    private static final EntityDataAccessor<Boolean> DATA_HETAIROI = SynchedEntityData.defineId(SpartoiEntity.class, EntityDataSerializers.BOOLEAN);
    public static final int RISE_TICKS = 20;
    public static final int LIFETIME = 600;
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation RISE = RawAnimation.begin().thenPlay("rise");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("attack");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    @Nullable private ServantEntity summoner;
    @Nullable private UUID summonerId;

    public SpartoiEntity(EntityType<? extends SpartoiEntity> type, Level level) {
        super(type, level);
        xpReward = 0;
    }

    public SpartoiEntity(Level level, ServantEntity summoner) {
        this(GWEntities.SPARTOI.get(), level);
        this.summoner = summoner;
        this.summonerId = summoner.getUUID();
        entityData.set(DATA_HETAIROI, summoner.servantType() == ServantType.ISKANDAR);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_HETAIROI, false);
    }

    public boolean isHetairoi() { return entityData.get(DATA_HETAIROI); }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 34)
                .add(Attributes.ATTACK_DAMAGE, 6)
                .add(Attributes.ARMOR, 6)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 32)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
    }

    @Nullable
    public ServantEntity getSummoner() {
        if (summoner == null && summonerId != null && level() instanceof ServerLevel sl && sl.getEntity(summonerId) instanceof ServantEntity s) {
            summoner = s;
        }
        return summoner;
    }

    public boolean isRising() {
        return !isHetairoi() && tickCount < RISE_TICKS;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true) {
            @Override
            public boolean canUse() {
                return !isRising() && super.canUse();
            }
        });
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new SummonerTargetGoal());
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false,
                e -> getSummoner() != null && getSummoner().isHostileTo(e)));
    }

    /** Copies the summoner's current target. */
    private class SummonerTargetGoal extends TargetGoal {
        SummonerTargetGoal() {
            super(SpartoiEntity.this, false);
            setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            ServantEntity s = getSummoner();
            return s != null && s.getTarget() != null && s.getTarget() != getTarget() && s.isHostileTo(s.getTarget());
        }

        @Override
        public void start() {
            ServantEntity s = getSummoner();
            if (s != null) mob.setTarget(s.getTarget());
            super.start();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (isHetairoi()) return;
            if (isRising() && tickCount % 2 == 0) {
                level().addParticle(GWParticles.SMOKE.get().opt(0xFF5A4A66, 0.7f, 26, -0.01f, 0.9f, FxOptions.SHRINK | FxOptions.NO_COLLIDE),
                        getX() + (random.nextDouble() - 0.5), getY() + 0.1, getZ() + (random.nextDouble() - 0.5), 0, 0.03, 0);
            }
            if (tickCount % 6 == 0) {
                level().addParticle(GWParticles.GLOW.get().opt(0xFFB57BFF, 0.18f, 12), getX() + (random.nextDouble() - 0.5) * 0.2,
                        getEyeY(), getZ() + (random.nextDouble() - 0.5) * 0.2, 0, 0, 0);
            }
            return;
        }
        if (isRising()) {
            getNavigation().stop();
            setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        }
        ServantEntity s = getSummoner();
        if (tickCount > LIFETIME || (tickCount > 5 && (s == null || !s.isAlive()))) crumble();
        if (getTarget() != null && s != null && !s.isHostileTo(getTarget())) setTarget(null);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        triggerAnim("action", "attack");
        ServantEntity s = getSummoner();
        if (s != null && target instanceof LivingEntity le) {
            float dmg = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
            DamageSource src = s.magicSource(this);
            boolean ok = le.hurt(src, dmg);
            if (ok) {
                Vec3 away = le.position().subtract(position());
                le.knockback(0.4, -away.x, -away.z);
                FxUtil.particle(level(), GWParticles.SPARK.get().opt(0xFFD8C8FF, 0.14f, 10, 0f, 0.85f, FxOptions.GLOWY),
                        le.getX(), le.getY() + le.getBbHeight() * 0.6, le.getZ(), 6, 0.2, 0.2, 0.2, 0.2);
                playSound(GWSounds.SWORD_HIT.get(), 0.6f, 1.3f);
            }
            return ok;
        }
        return super.doHurtTarget(target);
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (isRising()) amount *= 0.25f;
        if (src.getEntity() != null && getSummoner() != null && isAlliedTo(src.getEntity())) return false;
        return super.hurt(src, amount);
    }

    @Override
    public boolean isAlliedTo(Entity e) {
        ServantEntity s = getSummoner();
        if (s != null) {
            if (e == s) return true;
            if (e instanceof SpartoiEntity sp && sp.getSummoner() == s) return true;
            if (s.getOwnerUUID() != null && e.getUUID().equals(s.getOwnerUUID())) return true;
            if (e instanceof ServantEntity other && other.isRogue() && s.isRogue()) return true;
        }
        return super.isAlliedTo(e);
    }

    private void crumble() {
        if (isHetairoi()) {
            Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_SMOKE, 8, 0.08f, 0.3f, 0xFFD0B887, 15);
            discard();
            return;
        }
        Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_SMOKE, 14, 0.12f, 0.7f, 0xFF4A3A5A, 30);
        Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_SHARD, 10, 0.25f, 0.18f, 0xFFE8E0D0, 24);
        playSound(SoundEvents.SKELETON_DEATH, 0.8f, 0.7f);
        discard();
    }

    @Override
    public void die(DamageSource src) {
        super.die(src);
        if (!level().isClientSide) crumble();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isHetairoi() ? SoundEvents.PLAYER_BREATH : SoundEvents.SKELETON_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource src) {
        return isHetairoi() ? SoundEvents.PLAYER_HURT : SoundEvents.SKELETON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return isHetairoi() ? SoundEvents.PLAYER_DEATH : SoundEvents.SKELETON_DEATH;
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 4, state -> {
            if (isRising()) return state.setAndContinue(RISE);
            return state.setAndContinue(state.isMoving() ? WALK : IDLE);
        }));
        controllers.add(new AnimationController<>(this, "action", 2, state -> PlayState.STOP).triggerableAnim("attack", ATTACK));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
