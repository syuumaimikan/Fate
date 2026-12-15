package com.grailwar.entity.proj;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.entity.master.MasterEntity;
import com.grailwar.particle.FxOptions;
import com.grailwar.registry.GWEntities;
import com.grailwar.registry.GWParticles;
import com.grailwar.registry.GWSounds;
import com.grailwar.util.FxUtil;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;

import javax.annotation.Nullable;

/**
 * A treasure fired from the Gate of the golden vault: emerges from a ripple, launches, strikes, then dissolves.
 */
public class GateWeaponEntity extends Projectile implements com.grailwar.combat.ProjectileClash.Clashing {
    public static final int WEAPON_TYPES = 5;
    public static final int CALADBOLG = WEAPON_TYPES;
    public static final int GOLD = 0xFFFFD34D;
    private static final EntityDataAccessor<Integer> DATA_WEAPON = SynchedEntityData.defineId(GateWeaponEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(GateWeaponEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_DELAY = SynchedEntityData.defineId(GateWeaponEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_PROJECTED = SynchedEntityData.defineId(GateWeaponEntity.class, EntityDataSerializers.BOOLEAN);
    public static final int EMERGING = 0, FLYING = 1, STUCK = 2;

    private float damage = 8;
    @Nullable private LivingEntity homing;
    @Nullable private Vec3 aimPoint;
    /** A shot this blade was sent after, to cut out of the air. */
    @Nullable private Entity chase;
    private int stateTicks;
    /** Client: the position of the gate ripple. */
    public Vec3 gatePos = Vec3.ZERO;
    public int clientFireTick = -1;

    public GateWeaponEntity(EntityType<? extends GateWeaponEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public GateWeaponEntity(Level level, LivingEntity owner, int weapon, float damage, @Nullable LivingEntity target, int delay) {
        this(GWEntities.GATE_WEAPON.get(), level);
        setOwner(owner);
        entityData.set(DATA_WEAPON, weapon);
        entityData.set(DATA_DELAY, delay);
        this.damage = damage;
        this.homing = target;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(DATA_WEAPON, 0);
        b.define(DATA_STATE, EMERGING);
        b.define(DATA_DELAY, 10);
        b.define(DATA_PROJECTED, false);
    }

    public void setProjected() {
        entityData.set(DATA_PROJECTED, true);
    }

    public boolean projected() {
        return entityData.get(DATA_PROJECTED);
    }

    public int lightColor() {
        if (weapon() == CALADBOLG) return 0xFFFF675E;
        return projected() ? 0xFF70DED1 : GOLD;
    }

    public int weapon() {
        return entityData.get(DATA_WEAPON);
    }

    public int state() {
        return entityData.get(DATA_STATE);
    }

    public int delay() {
        return entityData.get(DATA_DELAY);
    }

    public void setAimPoint(Vec3 p) {
        aimPoint = p;
    }

    public void aimAt(Vec3 target) {
        Vec3 d = target.subtract(position());
        double h = d.horizontalDistance();
        setYRot((float) (Mth.atan2(d.x, d.z) * (180F / Math.PI)));
        setXRot((float) (Mth.atan2(d.y, h) * (180F / Math.PI)));
        yRotO = getYRot();
        xRotO = getXRot();
    }

    /** Sends this blade after a shot in the air instead of a target on the ground. */
    public void chase(Entity shot) {
        chase = shot;
    }

    private Vec3 targetPoint() {
        if (chase != null && !chase.isRemoved()) return chase.position().add(chase.getDeltaMovement().scale(2));
        if (homing != null && homing.isAlive()) return homing.position().add(0, homing.getBbHeight() * 0.5, 0);
        if (aimPoint != null) return aimPoint;
        return position().add(getLookAngle().scale(20));
    }

    /** Scale of the Noble Phantasm that fired this, so its flight and impact effects match the rest. */
    private final float vfxScale = Vfx.scale();

    @Override
    public void tick() {
        float outer = Vfx.setScale(vfxScale);
        try {
            tickScaled();
        } finally {
            Vfx.setScale(outer);
        }
    }

    private void tickScaled() {
        super.tick();
        stateTicks++;
        int st = state();
        if (level().isClientSide) {
            if (tickCount == 1) gatePos = position();
            if (st == FLYING) {
                if (clientFireTick < 0) clientFireTick = tickCount;
                Vec3 p = position();
                level().addParticle(GWParticles.GLOW.get().opt(lightColor(), 0.35f, 6), p.x, p.y, p.z, 0, 0, 0);
                level().addParticle(GWParticles.SPARK.get().opt(0xFFFFF0B0, 0.12f, 10, 0f, 0.9f, FxOptions.GLOWY), p.x, p.y, p.z,
                        (random.nextDouble() - 0.5) * 0.05, (random.nextDouble() - 0.5) * 0.05, (random.nextDouble() - 0.5) * 0.05);
            }
            return;
        }
        if (st == EMERGING) {
            aimAt(targetPoint());
            if (stateTicks == 1 && !projected()) level().playSound(null, getX(), getY(), getZ(), GWSounds.GATE_OPEN.get(), SoundSource.HOSTILE, 0.4f, 1.3f + random.nextFloat() * 0.3f);
            if (stateTicks >= delay()) {
                entityData.set(DATA_STATE, FLYING);
                stateTicks = 0;
                Vec3 d = targetPoint().subtract(position()).normalize();
                setDeltaMovement(d.scale(weapon() == CALADBOLG ? 2.9 : 2.1));
                level().playSound(null, getX(), getY(), getZ(), projected() ? GWSounds.SWING.get() : GWSounds.GATE_FIRE.get(),
                        SoundSource.HOSTILE, 0.7f, 0.9f + random.nextFloat() * 0.3f);
                return;
            }
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        if (st == FLYING) {
            Vec3 v = getDeltaMovement();
            if (chase != null && !chase.isRemoved()) {
                Vec3 want = chase.position().add(chase.getDeltaMovement()).subtract(position()).normalize().scale(v.length());
                v = v.lerp(want, 0.6);
                setDeltaMovement(v);
            } else if (stateTicks < 6 && homing != null && homing.isAlive()) {
                Vec3 want = targetPoint().subtract(position()).normalize().scale(v.length());
                v = v.lerp(want, 0.35);
                setDeltaMovement(v);
            }
            Vec3 from = position();
            Vec3 to = from.add(v);
            HitResult hit = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (hit.getType() != HitResult.Type.MISS) to = hit.getLocation();
            if (com.grailwar.combat.ProjectileClash.sweep(this, from, to)) return;
            EntityHitResult eh = ProjectileUtil.getEntityHitResult(level(), this, from, to, getBoundingBox().expandTowards(v).inflate(1.0), this::canHitEntity);
            if (eh != null) {
                setPos(eh.getLocation());
                hitEntity(eh.getEntity());
                return;
            }
            setPos(to);
            aimAt(to.add(v));
            if (hit.getType() == HitResult.Type.BLOCK) {
                impact(to);
                if (weapon() == CALADBOLG) {
                    discard();
                    return;
                }
                entityData.set(DATA_STATE, STUCK);
                stateTicks = 0;
                setDeltaMovement(Vec3.ZERO);
            }
            if (stateTicks > 60) discard();
            return;
        }
        if (st == STUCK && stateTicks > 20) {
            Vfx.burst(level(), position(), Vfx.P_GLOW, 8, 0.05f, 0.15f, GOLD, 16);
            discard();
        }
    }

    // ---------------------------------------------------------------- meeting other shots in the air
    @Override
    public float clashWeight() {
        if (isRemoved() || state() != FLYING) return 0;
        return weapon() == CALADBOLG ? damage * 2 : damage;
    }

    @Override
    public double clashRadius() {
        return weapon() == CALADBOLG ? 0.9 : 0.7;
    }

    @Override
    public boolean clashSpend(float share) {
        if (weapon() == CALADBOLG) return true;
        damage *= 1 - 0.7f * share;
        return damage >= 0.5f;
    }

    @Override
    public void clashBreak(Vec3 at) {
        setPos(at);
        if (weapon() == CALADBOLG) impact(at);
        else Vfx.burst(level(), at, Vfx.P_GLOW, 6, 0.05f, 0.2f, lightColor(), 12);
        discard();
    }

    @Override
    public int clashColor() {
        return lightColor();
    }

    @Override
    public boolean clashMetal() {
        return true;
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        if (!(e instanceof LivingEntity)) return false;
        Entity o = getOwner();
        if (o instanceof ServantEntity s) return s.isHostileTo(e);
        if (o instanceof MasterEntity m) return m.isHostileTo(e);
        return super.canHitEntity(e);
    }

    private void hitEntity(Entity e) {
        Entity o = getOwner();
        if (weapon() != CALADBOLG && o instanceof ServantEntity s && e instanceof LivingEntity le) {
            le.invulnerableTime = 0;
            s.strike(le, damage, s.magicSource(this), 0.35, true);
        }
        if (weapon() != CALADBOLG && o instanceof MasterEntity m && e instanceof LivingEntity le) {
            m.strike(le, damage, m.physicalSource(), 0.35, true);
        }
        impact(position());
        if (weapon() != CALADBOLG) Vfx.burst(level(), position(), Vfx.P_GLOW, 6, 0.05f, 0.2f, GOLD, 14);
        discard();
    }

    private void impact(Vec3 p) {
        if (weapon() == CALADBOLG) {
            if (getOwner() instanceof ServantEntity archer) {
                for (LivingEntity foe : archer.enemiesNear(p, 5)) {
                    archer.strike(foe, damage, archer.magicSource(this), 0.86, true);
                }
            }
            Vfx.of(VfxKind.CALADBOLG_BLAST, p).a(6).life(36).range(96).send(level());
            if (level() instanceof net.minecraft.server.level.ServerLevel sl) {
                com.grailwar.world.Terrain.crater(sl, getOwner(), com.grailwar.world.Terrain.surface(sl, p), 4.2,
                        com.grailwar.world.Terrain.Theme.GLASS);
            }
            // The space around the blast twists violet for a moment.
            Vfx.of(VfxKind.MACH_RINGS, p.add(0, -2, 0)).dir(new Vec3(0, 7, 0)).a(7.5f).b(4).colors(0xFF9A3AE0, 0xFFFFB0F0).life(22).range(96).send(level());
            Vfx.atmosphere(level(), p, 0xFF10041A, 0xFF8A2A7A, 0xFFE070E0, 0.5f, 0.4f, 0, 0, 46);
            Vfx.impactFrame(level(), p, Vfx.INK_VIOLET, 6);
            Vfx.fovPunch(level(), p, 0.16f, 14);
            Vfx.shockwave(level(), p, 8.4f, 0xC4EB4EBB, 24, true);
            Vfx.burst(level(), p, Vfx.P_EMBER, 36, 0.56f, 0.35f, 0xFFEE51BA, 24);
            Vfx.shake(level(), p, 0.74f, 38, 13);
            level().playSound(null, p.x, p.y, p.z, GWSounds.EXPLOSION.get(), SoundSource.HOSTILE, 1.85f, 0.86f);
            return;
        }
        if (level() instanceof net.minecraft.server.level.ServerLevel sl && random.nextInt(3) == 0) {
            // every third treasure that lands pocks the ground, so a barrage leaves a field of small craters
            com.grailwar.world.Terrain.crater(sl, getOwner(), com.grailwar.world.Terrain.surface(sl, p), 1.6,
                    com.grailwar.world.Terrain.Theme.RUBBLE);
        }
        Vfx.burst(level(), p, Vfx.P_SPARK, 12, 0.35f, 0.16f, lightColor(), 12);
        Vfx.of(VfxKind.SHOCKWAVE, p.add(0, 0.1, 0)).a(2.2f).b(1).color(lightColor()).life(10).send(level());
        Vfx.flare(level(), p, 1.6f, lightColor(), 5);
        level().playSound(null, p.x, p.y, p.z, GWSounds.IMPACT.get(), SoundSource.HOSTILE, 0.6f, 1.1f + random.nextFloat() * 0.3f);
        FxUtil.particle(level(), GWParticles.SMOKE.get().opt(0xFF8A8070, 0.8f, 24, -0.01f, 0.9f, FxOptions.SHRINK | FxOptions.NO_COLLIDE), p.x, p.y, p.z, 3, 0.3, 0.2, 0.3, 0.02);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 128 * 128;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @SuppressWarnings("unused")
    private static AABB box(Vec3 a) {
        return new AABB(a, a);
    }

    @SuppressWarnings("unused")
    private static BlockHitResult none() {
        return null;
    }
}
