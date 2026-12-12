package com.grailwar.entity.misc;

import com.grailwar.registry.GWEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;

public final class MahoyoConstruct extends PathfinderMob implements GeoEntity {
    public enum Form {
        DOLL("circuit_doll", 34, 4, true, 0.62f, 1.98f),
        SNARK("flat_snark", 90, 0, false, 1.8f, 3.15f),
        ICE("snark_ice", 16, 0, false, 0.95f, 2.45f),
        RUNE("workshop_rune", 18, 0, false, 0.82f, 1.31f),
        BEOWULF("beowulf", 54, 6, true, 1.08f, 1.85f),
        TROLL("thames_troll", 44, 5, true, 1.6f, 2.55f),
        TWIN("ploy_twin", 16, 2, true, 0.55f, 0.86f);

        public final String id;
        final int health;
        final int damage;
        final boolean walks;
        final EntityDimensions size;

        Form(String id, int health, int damage, boolean walks, float width, float height) {
            this.id = id;
            this.health = health;
            this.damage = damage;
            this.walks = walks;
            size = EntityDimensions.scalable(width, height);
        }
    }

    private static final EntityDataAccessor<Integer> FORM = SynchedEntityData.defineId(MahoyoConstruct.class, EntityDataSerializers.INT);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    @Nullable private LivingEntity owner;
    @Nullable private LivingEntity victim;
    private int lifetime;

    public MahoyoConstruct(EntityType<? extends MahoyoConstruct> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 34).add(Attributes.ATTACK_DAMAGE, 4)
                .add(Attributes.MOVEMENT_SPEED, 0.31).add(Attributes.KNOCKBACK_RESISTANCE, 0.65)
                .add(Attributes.FOLLOW_RANGE, 36);
    }

    @Nullable
    public static MahoyoConstruct manifest(ServerLevel level, Form form, Vec3 at, float yaw,
                                           @Nullable LivingEntity owner, @Nullable LivingEntity victim, int lifetime) {
        if (!level.isPositionEntityTicking(BlockPos.containing(at))) return null;
        var construct = GWEntities.MAHOYO_CONSTRUCT.get().create(level);
        if (construct == null) return null;
        construct.entityData.set(FORM, form.ordinal());
        construct.getAttribute(Attributes.MAX_HEALTH).setBaseValue(form.health);
        construct.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(form.damage);
        construct.setHealth(form.health);
        construct.moveTo(at.x, at.y, at.z, yaw, 0);
        construct.setYBodyRot(yaw);
        construct.setYHeadRot(yaw);
        construct.setNoAi(!form.walks);
        construct.setNoGravity(!form.walks);
        construct.setCustomName(Component.translatable("grailwar.construct." + form.id));
        construct.owner = owner;
        construct.victim = victim;
        construct.lifetime = lifetime;
        return level.noCollision(construct) && level.addFreshEntity(construct) ? construct : null;
    }

    public Form form() {
        return Form.values()[entityData.get(FORM)];
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (FORM.equals(key)) refreshDimensions();
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return form().size;
    }

    public void pursue(@Nullable LivingEntity target) {
        victim = target;
        setTarget(target);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FORM, Form.DOLL.ordinal());
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new MeleeAttackGoal(this, 1.1, true));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (tickCount >= lifetime || (owner != null && !owner.isAlive())) {
            discard();
            return;
        }
        if (form().walks && tickCount % 5 == 0) {
            setTarget(victim != null && victim.isAlive() && !isAlliedTo(victim) ? victim : null);
        }
    }

    @Override
    public boolean isAlliedTo(Entity entity) {
        return (owner != null && (entity == owner || owner.isAlliedTo(entity)
                || entity instanceof MahoyoConstruct other && other.owner == owner)) || super.isAlliedTo(entity);
    }

    @Override
    public boolean hurt(DamageSource damage, float amount) {
        if (damage.getEntity() != null && isAlliedTo(damage.getEntity())) return false;
        return super.hurt(damage, amount);
    }

    @Override
    public boolean doHurtTarget(Entity entity) {
        if (!super.doHurtTarget(entity)) return false;
        if (form() == Form.DOLL && entity instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 65, 0));
        }
        if (form() == Form.TWIN && entity instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 48, 5));
            setNoAi(true);
            lifetime = Math.min(lifetime, tickCount + 48);
        }
        return true;
    }

    @Override
    public boolean isPushable() {
        return form().walks;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 3,
                state -> state.setAndContinue(state.isMoving() ? WALK : IDLE)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
