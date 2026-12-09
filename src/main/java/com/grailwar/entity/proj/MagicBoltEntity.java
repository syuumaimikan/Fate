package com.grailwar.entity.proj;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.particle.FxOptions;
import com.grailwar.registry.GWEntities;
import com.grailwar.registry.GWParticles;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** A glowing homing magic projectile (Caster's arcane bolts, Lancer's fire rune). */
public class MagicBoltEntity extends Projectile {
    public static final int ARCANE = 0, FIRE_RUNE = 1;
    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(MagicBoltEntity.class, EntityDataSerializers.INT);
    private float damage = 6;
    @Nullable private LivingEntity homing;

    public MagicBoltEntity(EntityType<? extends MagicBoltEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public MagicBoltEntity(Level level, ServantEntity owner, int kind, float damage) {
        this(GWEntities.MAGIC_BOLT.get(), level);
        setOwner(owner);
        entityData.set(DATA_KIND, kind);
        this.damage = damage;
    }

    public int kind() {
        return entityData.get(DATA_KIND);
    }

    public int color() {
        return kind() == FIRE_RUNE ? 0xFFFF7A30 : 0xFFB57BFF;
    }

    public int coreColor() {
        return kind() == FIRE_RUNE ? 0xFFFFE6A0 : 0xFFFFE0FF;
    }

    public void setHoming(@Nullable LivingEntity t) {
        homing = t;
    }

    public void shoot(Vec3 dir, float speed) {
        setDeltaMovement(dir.normalize().scale(speed));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(DATA_KIND, ARCANE);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 v = getDeltaMovement();
        if (level().isClientSide) {
            Vec3 p = position();
            int c = color();
            level().addParticle(GWParticles.GLOW.get().opt(c, 0.45f, 10), p.x, p.y, p.z, 0, 0, 0);
            if (kind() == FIRE_RUNE) {
                level().addParticle(GWParticles.FLAME.get().opt(c, 0.3f, 12, -0.02f, 0.9f, FxOptions.GLOWY | FxOptions.ANIMATED), p.x, p.y, p.z,
                        (random.nextDouble() - 0.5) * 0.06, 0.02, (random.nextDouble() - 0.5) * 0.06);
            } else {
                level().addParticle(GWParticles.RUNE.get().opt(c, 0.12f, 14, 0f, 0.9f, FxOptions.GLOWY), p.x, p.y, p.z,
                        (random.nextDouble() - 0.5) * 0.05, (random.nextDouble() - 0.5) * 0.05, (random.nextDouble() - 0.5) * 0.05);
            }
            return;
        }
        if (homing != null && homing.isAlive() && tickCount > 2) {
            Vec3 want = homing.position().add(0, homing.getBbHeight() * 0.5, 0).subtract(position()).normalize().scale(Math.max(0.9, v.length() * 1.03));
            v = v.lerp(want, 0.12);
            setDeltaMovement(v);
        }
        Vec3 from = position();
        Vec3 to = from.add(v);
        HitResult hit = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (hit.getType() != HitResult.Type.MISS) to = hit.getLocation();
        EntityHitResult eh = ProjectileUtil.getEntityHitResult(level(), this, from, to, getBoundingBox().expandTowards(v).inflate(0.6), this::canHitEntity);
        if (eh != null) to = eh.getLocation();
        setPos(to);
        if (eh != null || hit.getType() != HitResult.Type.MISS || tickCount > 100) burst(to);
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        return e instanceof LivingEntity && getOwner() instanceof ServantEntity s && s.isHostileTo(e);
    }

    private void burst(Vec3 c) {
        int col = color();
        if (getOwner() instanceof ServantEntity s) {
            double r = kind() == FIRE_RUNE ? 3.2 : 1.8;
            for (LivingEntity e : s.enemiesNear(c, r)) {
                e.invulnerableTime = 0;
                if (s.strike(e, damage, s.magicSource(this), 0.5, true) && kind() == FIRE_RUNE) e.igniteForSeconds(5);
            }
        }
        Vfx.burst(level(), c, kind() == FIRE_RUNE ? Vfx.P_FLAME : Vfx.P_SPARK, 18, 0.3f, 0.25f, col, 16);
        Vfx.of(VfxKind.SHOCKWAVE, c).dir(getDeltaMovement()).a(kind() == FIRE_RUNE ? 4.5f : 2.5f).b(1).color(col).life(10).send(level());
        Vfx.flare(level(), c, kind() == FIRE_RUNE ? 3f : 1.8f, coreColor(), 6);
        level().playSound(null, c.x, c.y, c.z, kind() == FIRE_RUNE ? GWSounds.IMPACT.get() : GWSounds.MAGIC_BOLT.get(), SoundSource.HOSTILE,
                0.8f, kind() == FIRE_RUNE ? 0.8f : 1.6f);
        discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
