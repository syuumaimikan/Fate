package com.grailwar.entity.misc;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.entity.master.MasterEntity;
import com.grailwar.registry.GWEntities;
import com.grailwar.registry.GWSounds;
import com.grailwar.registry.GWParticles;
import com.grailwar.util.FxUtil;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A heroic phantom: a translucent, scripted summon called up by a Noble Phantasm or skill — beasts of the steppe,
 * the king's knights, Amazon cavalry, phantom swordsmen. Chargers run a straight line and strike everything they pass
 * once; duellists hunt the summoner's foe and fence it until they fade.
 */
public class PhantomEntity extends Entity implements GeoEntity {
    public static final int LION = 0, KNIGHT = 1, AMAZON = 2, SWORDSMAN = 3, WRAITH = 4;
    public static final String[] MODELS = {"phantom_lion", "phantom_knight", "phantom_amazon", "phantom_swordsman", "phantom_wraith"};

    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(PhantomEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(PhantomEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(PhantomEntity.class, EntityDataSerializers.INT);
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("run");
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("attack");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    @Nullable private ServantEntity owner;
    @Nullable private UUID ownerId;
    private Vec3 heading = new Vec3(0, 0, 1);
    private double speed = 0.6;
    private float damage = 10;
    private double knock = 0.6;
    private double reach = 1.4;
    private final Set<UUID> struck = new HashSet<>();
    private int attackCd = 8;
    private boolean moving = true;
    // orbit mode (horse-archers circling a foe, loosing arrows, then closing in for the kill)
    private boolean orbiting;
    private Vec3 center = Vec3.ZERO;
    @Nullable private LivingEntity quarry;
    private double orbitR, orbitAng, orbitVel;
    private int volleyCd;

    public PhantomEntity(EntityType<? extends PhantomEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** Spawns a phantom at {@code pos} heading along {@code dir}; returns it (already added to the level). */
    public static PhantomEntity summon(ServantEntity owner, int variant, Vec3 pos, Vec3 dir, double speed, int life, float damage, int color) {
        PhantomEntity p = new PhantomEntity(GWEntities.PHANTOM.get(), owner.level());
        p.owner = owner;
        p.ownerId = owner.getUUID();
        Vec3 flat = new Vec3(dir.x, 0, dir.z);
        p.heading = flat.lengthSqr() < 1e-6 ? owner.forward() : flat.normalize();
        p.speed = speed;
        p.damage = damage;
        p.entityData.set(VARIANT, variant);
        p.entityData.set(COLOR, color);
        p.entityData.set(LIFE, life);
        double gy = p.groundY(pos, pos.y);
        p.moveTo(pos.x, gy, pos.z, yawOf(p.heading), 0);
        p.reach = variant == LION ? 1.3 : variant == SWORDSMAN ? 1.0 : 1.6;
        owner.level().addFreshEntity(p);
        Vfx.of(VfxKind.FLARE, p.position().add(0, 1, 0)).a(1.6f).color(color).life(8).send(owner.level());
        Vfx.burst(owner.level(), p.position().add(0, 1, 0), Vfx.P_GLOW, 10, 0.25f, 0.25f, color, 14);
        return p;
    }

    /** Overload accepting MasterEntity as owner. */
    public static PhantomEntity summon(MasterEntity owner, int variant, Vec3 pos, Vec3 dir, double speed, int life, float damage, int color) {
        PhantomEntity p = new PhantomEntity(GWEntities.PHANTOM.get(), owner.level());
        p.ownerId = owner.getUUID();
        Vec3 flat = new Vec3(dir.x, 0, dir.z);
        p.heading = flat.lengthSqr() < 1e-6 ? owner.forward() : flat.normalize();
        p.speed = speed;
        p.damage = damage;
        p.entityData.set(VARIANT, variant);
        p.entityData.set(COLOR, color);
        p.entityData.set(LIFE, life);
        double gy = p.groundY(pos, pos.y);
        p.moveTo(pos.x, gy, pos.z, yawOf(p.heading), 0);
        p.reach = variant == LION ? 1.3 : variant == SWORDSMAN ? 1.0 : 1.6;
        owner.level().addFreshEntity(p);
        Vfx.of(VfxKind.FLARE, p.position().add(0, 1, 0)).a(1.6f).color(color).life(8).send(owner.level());
        Vfx.burst(owner.level(), p.position().add(0, 1, 0), Vfx.P_GLOW, 10, 0.25f, 0.25f, color, 14);
        return p;
    }

    /** A rider circling {@code quarry} at {@code radius}, loosing arrows, who wheels inward for the last 14 ticks of its life. */
    public static PhantomEntity orbit(ServantEntity owner, int variant, LivingEntity quarry, double radius, double ang0, double angVel,
                                      int life, float damage, int color) {
        Vec3 c = quarry.position();
        Vec3 pos = c.add(Math.cos(ang0) * radius, 0, Math.sin(ang0) * radius);
        Vec3 tangent = new Vec3(-Math.sin(ang0) * Math.signum(angVel), 0, Math.cos(ang0) * Math.signum(angVel));
        PhantomEntity p = summon(owner, variant, pos, tangent, 0.8, life, damage, color);
        p.orbiting = true;
        p.center = c;
        p.quarry = quarry;
        p.orbitR = radius;
        p.orbitAng = ang0;
        p.orbitVel = angVel;
        p.volleyCd = 6 + p.random.nextInt(10);
        return p;
    }

    public PhantomEntity knock(double k) {
        knock = k;
        return this;
    }

    private static float yawOf(Vec3 d) {
        return (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90f;
    }

    public int variant() {
        return entityData.get(VARIANT);
    }

    public int color() {
        return entityData.get(COLOR);
    }

    public int life() {
        return entityData.get(LIFE);
    }

    /** 0..1 opacity envelope: fades in, holds, then dissolves. */
    public float fade(float pt) {
        float t = tickCount + pt;
        return Mth.clamp(t / 6f, 0, 1) * Mth.clamp((life() - t) / 10f, 0, 1);
    }

    @Nullable
    private ServantEntity owner() {
        if (owner == null && ownerId != null && level() instanceof ServerLevel sl && sl.getEntity(ownerId) instanceof ServantEntity s) owner = s;
        return owner;
    }

    private double groundY(Vec3 p, double fallback) {
        int top = level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(p.x), Mth.floor(p.z));
        // phantoms pass through walls, but never climb more than a few blocks or sink into a cliff face
        return Math.abs(top - fallback) > 4 ? fallback : top;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            clientFx();
            return;
        }
        ServantEntity o = owner();
        if (tickCount >= life() || o == null || !o.isAlive()) {
            vanish();
            return;
        }
        if (orbiting) orbit(o);
        else if (variant() == SWORDSMAN) duel(o);
        else charge(o);
    }

    private void charge(ServantEntity o) {
        Vec3 next = position().add(heading.scale(speed));
        double y = Mth.lerp(0.5, getY(), groundY(next, getY()));
        setPos(next.x, y, next.z);
        setYRot(yawOf(heading));
        for (LivingEntity e : o.enemiesNear(position().add(0, 0.9, 0), reach + 0.6)) {
            if (struck.add(e.getUUID()) && o.strike(e, damage, o.npSource(), knock, true)) {
                o.hitSpark(e, color());
                Vfx.burst(level(), e.position().add(0, e.getBbHeight() * 0.6, 0), Vfx.P_SPARK, 8, 0.35f, 0.15f, color(), 10);
            }
        }
    }

    private void orbit(ServantEntity o) {
        if (quarry != null && quarry.isAlive()) center = center.lerp(quarry.position(), 0.15);
        if (life() - tickCount <= 14) {
            // wheel inward and ride the foe down
            orbiting = false;
            Vec3 to = center.subtract(position()).multiply(1, 0, 1);
            if (to.lengthSqr() > 1e-4) heading = to.normalize();
            speed = 0.95;
            return;
        }
        orbitAng += orbitVel;
        Vec3 next = center.add(Math.cos(orbitAng) * orbitR, 0, Math.sin(orbitAng) * orbitR);
        Vec3 step = next.subtract(position()).multiply(1, 0, 1);
        if (step.lengthSqr() > 1e-4) heading = step.normalize();
        setPos(next.x, Mth.lerp(0.5, getY(), groundY(next, getY())), next.z);
        setYRot(yawOf(heading));
        if (--volleyCd <= 0 && quarry != null && quarry.isAlive()) {
            volleyCd = 12 + random.nextInt(8);
            Vec3 from = position().add(0, 2.1, 0);
            Vec3 at = quarry.position().add((random.nextDouble() - 0.5) * 0.6, quarry.getBbHeight() * 0.6, (random.nextDouble() - 0.5) * 0.6);
            Vfx.of(VfxKind.BEAM, from).dir(at.subtract(from)).a(0.12f).b(3).c(2).colors(color(), 0xFFFFFFFF).life(5).variant(0).range(80).send(level());
            if (o.strike(quarry, damage, o.npSource(), 0.15, true)) {
                Vfx.burst(level(), at, Vfx.P_SPARK, 5, 0.25f, 0.1f, color(), 8);
            }
            level().playSound(null, from.x, from.y, from.z, GWSounds.WHOOSH.get(), SoundSource.HOSTILE, 0.5f, 1.6f + random.nextFloat() * 0.3f);
        }
    }

    private void duel(ServantEntity o) {
        LivingEntity t = o.getTarget();
        if (t == null || !t.isAlive() || t.distanceToSqr(this) > 24 * 24) {
            List<LivingEntity> near = o.enemiesNear(position(), 16);
            t = near.isEmpty() ? null : near.get(0);
        }
        if (attackCd > 0) attackCd--;
        if (t == null) {
            moving = false;
            return;
        }
        Vec3 to = t.position().subtract(position());
        Vec3 flat = new Vec3(to.x, 0, to.z);
        double dist = flat.length();
        if (dist > 1e-3) heading = flat.scale(1 / dist);
        setYRot(yawOf(heading));
        moving = dist > reach + 0.9;
        if (moving) {
            Vec3 next = position().add(heading.scale(Math.min(speed, dist - reach)));
            setPos(next.x, Mth.lerp(0.5, getY(), groundY(next, getY())), next.z);
        } else if (attackCd <= 0) {
            attackCd = 14 + random.nextInt(6);
            triggerAnim("main", "attack");
            if (o.strike(t, damage, o.npSource(), knock, true)) o.hitSpark(t, color());
            Vec3 c = t.position().add(0, t.getBbHeight() * 0.6, 0);
            Vfx.slash(level(), c, heading.cross(new Vec3(0, 1, 0)).normalize(), 1.3f, 150, random.nextFloat() * 360, color(), 0xFFFFFFFF, 6);
        }
    }

    private void vanish() {
        if (!level().isClientSide) {
            Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_GLOW, 14, 0.2f, 0.3f, color(), 16);
        }
        discard();
    }

    private void clientFx() {
        float f = fade(0);
        if (f <= 0.05f) return;
        int c = color();
        double w = variant() == KNIGHT || variant() == AMAZON || variant() == WRAITH ? 0.9 : 0.5;
        if (random.nextFloat() < 0.8f) {
            FxUtil.particle(level(), GWParticles.GLOW.get().opt(c, 0.18f + random.nextFloat() * 0.12f, 14), getX() + (random.nextDouble() - 0.5) * w * 2,
                    getY() + random.nextDouble() * 1.8, getZ() + (random.nextDouble() - 0.5) * w * 2, 1, 0, 0, 0, 0.01);
        }
        if (variant() != SWORDSMAN && tickCount % 2 == 0) {
            FxUtil.particle(level(), GWParticles.SMOKE.get().opt(0xFFB8B0A0, 0.5f, 18), getX(), getY() + 0.1, getZ(), 1, 0.3, 0.05, 0.3, 0.01);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(VARIANT, 0);
        b.define(COLOR, 0xFFFFFFFF);
        b.define(LIFE, 40);
    }

    @Override
    public boolean shouldBeSaved() {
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
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 3, state -> {
            boolean run = variant() != SWORDSMAN || Math.abs(getX() - xo) + Math.abs(getZ() - zo) > 0.02;
            return state.setAndContinue(run ? RUN : IDLE);
        }).triggerableAnim("attack", ATTACK));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
