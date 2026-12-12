package com.grailwar.entity.misc;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.particle.FxOptions;
import com.grailwar.registry.GWEntities;
import com.grailwar.registry.GWParticles;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;

/** The winged white steed: a puppet the rider steers along a scripted flight path. */
public class PegasusEntity extends PathfinderMob implements GeoEntity {
    private static final EntityDataAccessor<Boolean> DATA_DIVING = SynchedEntityData.defineId(PegasusEntity.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("fly");
    private static final RawAnimation DIVE = RawAnimation.begin().thenLoop("dive");
    private static final RawAnimation SUMMON = RawAnimation.begin().thenPlay("summon").thenLoop("fly");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    @Nullable private ServantEntity summoner;
    @Nullable private Vec3 flyTarget;
    @Nullable private Vec3 faceTarget;
    private int faceTicks;

    public PegasusEntity(EntityType<? extends PegasusEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        setInvulnerable(true);
    }

    public PegasusEntity(Level level, ServantEntity summoner) {
        this(GWEntities.PEGASUS.get(), level);
        this.summoner = summoner;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 200).add(Attributes.MOVEMENT_SPEED, 0.35).add(Attributes.FLYING_SPEED, 0.8);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_DIVING, false);
    }

    public boolean isDiving() {
        return entityData.get(DATA_DIVING);
    }

    public void setDiving(boolean d) {
        entityData.set(DATA_DIVING, d);
    }

    public void flyTo(Vec3 p) {
        flyTarget = p;
    }

    public void faceToward(Vec3 p) {
        faceTarget = p;
        faceTicks = 3;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            clientFx();
            return;
        }
        if (summoner == null || !summoner.isAlive() || tickCount > 260) {
            discard();
            return;
        }
        Vec3 v = Vec3.ZERO;
        if (flyTarget != null) v = flyTarget.subtract(position());
        setDeltaMovement(v);
        Vec3 look = faceTicks-- > 0 && faceTarget != null ? faceTarget.subtract(position()) : v;
        if (look.horizontalDistanceSqr() > 1.0E-3) {
            float yaw = (float) (Mth.atan2(look.z, look.x) * (180F / Math.PI)) - 90F;
            setYRot(Mth.approachDegrees(getYRot(), yaw, 18));
            yBodyRot = getYRot();
            yHeadRot = getYRot();
        }
        float pitch = isDiving() ? (float) Mth.clamp(-v.y * 38, 8, 55) : (float) Mth.clamp(-v.y * 30, -30, 30);
        setXRot(Mth.approach(getXRot(), pitch, 6));
    }

    private void clientFx() {
        Vec3 p = position();
        float wing = Mth.sin(tickCount * 0.6f);
        if (tickCount % 2 == 0) {
            Vec3 right = Vec3.directionFromRotation(0, getYRot() + 90);
            for (int s = -1; s <= 1; s += 2) {
                Vec3 tip = p.add(right.scale(s * (1.6 + wing * 0.4))).add(0, 1.4 + wing * 0.5, 0);
                level().addParticle(GWParticles.FEATHER.get().opt(0xFFFFFFFF, 0.18f, 40, 0.004f, 0.94f, FxOptions.SPIN | FxOptions.NO_COLLIDE),
                        tip.x, tip.y, tip.z, (random.nextDouble() - 0.5) * 0.05, -0.02, (random.nextDouble() - 0.5) * 0.05);
            }
        }
        int c = isDiving() ? 0xFFFFFFFF : 0xFFE9D8FF;
        level().addParticle(GWParticles.GLOW.get().opt(c, isDiving() ? 1.4f : 0.7f, isDiving() ? 10 : 14), p.x, p.y + 0.9, p.z, 0, 0, 0);
        if (isDiving()) {
            for (int i = 0; i < 4; i++) {
                level().addParticle(GWParticles.SPARK.get().opt(0xFFFFF4FF, 0.25f, 12, 0f, 0.85f, FxOptions.GLOWY), p.x, p.y + 0.9, p.z,
                        (random.nextDouble() - 0.5) * 0.6, (random.nextDouble() - 0.5) * 0.6, (random.nextDouble() - 0.5) * 0.6);
            }
        }
    }

    @Override
    public void travel(Vec3 input) {
        if (level().isClientSide) {
            super.travel(input);
            return;
        }
        move(MoverType.SELF, getDeltaMovement());
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return null;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity e, EntityDimensions dim, float scale) {
        return new Vec3(0, 1.25 * scale, -0.15 * scale);
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction fn) {
        super.positionRider(passenger, fn);
        if (passenger instanceof LivingEntity le) {
            le.setYBodyRot(getYRot());
            le.yBodyRotO = yBodyRotO;
        }
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {}

    @Override
    public boolean causeFallDamage(float d, float m, DamageSource s) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 192 * 192;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 5, state -> {
            if (isDiving()) return state.setAndContinue(DIVE);
            if (tickCount < 20) return state.setAndContinue(SUMMON);
            return state.setAndContinue(FLY);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
