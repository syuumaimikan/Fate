package com.grailwar.entity.proj;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.particle.FxOptions;
import com.grailwar.registry.GWEffects;
import com.grailwar.registry.GWEntities;
import com.grailwar.registry.GWParticles;
import com.grailwar.registry.GWSounds;
import com.grailwar.util.FxUtil;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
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

/** The hurled crimson spear: homes relentlessly and bursts into thirty barbs. */
public class ThrownSpearEntity extends Projectile implements com.grailwar.combat.ProjectileClash.Clashing {
    public static final int CRIMSON = 0xFFE0182D;
    private float damage = 40;
    @Nullable private LivingEntity homing;
    @Nullable private Vec3 interceptedAt;

    public ThrownSpearEntity(EntityType<? extends ThrownSpearEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public ThrownSpearEntity(Level level, ServantEntity owner, float damage) {
        this(GWEntities.THROWN_SPEAR.get(), level);
        setOwner(owner);
        this.damage = damage;
    }

    public void setHoming(@Nullable LivingEntity t) {
        homing = t;
    }

    public void interceptAt(Vec3 position) {
        interceptedAt = position;
    }

    public void shoot(Vec3 dir, float speed) {
        setDeltaMovement(dir.normalize().scale(speed));
        face(dir);
    }

    private void face(Vec3 d) {
        setYRot((float) (Mth.atan2(d.x, d.z) * (180F / Math.PI)));
        setXRot((float) (Mth.atan2(d.y, d.horizontalDistance()) * (180F / Math.PI)));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {}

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
        Vec3 v = getDeltaMovement();
        if (level().isClientSide) {
            Vec3 p = position();
            for (int i = 0; i < 3; i++) {
                Vec3 q = p.subtract(v.scale(i / 3.0));
                level().addParticle(GWParticles.GLOW.get().opt(CRIMSON, 0.55f, 8), q.x, q.y, q.z, 0, 0, 0);
            }
            level().addParticle(GWParticles.SPARK.get().opt(0xFFFF6070, 0.2f, 14, 0f, 0.9f, FxOptions.GLOWY), p.x, p.y, p.z,
                    (random.nextDouble() - 0.5) * 0.2, (random.nextDouble() - 0.5) * 0.2, (random.nextDouble() - 0.5) * 0.2);
            return;
        }
        if (interceptedAt != null) {
            Vec3 remaining = interceptedAt.subtract(position());
            if (remaining.lengthSqr() <= v.lengthSqr()) {
                setPos(interceptedAt);
                Vfx.burst(level(), interceptedAt, Vfx.P_SPARK, 12, 0.32f, 0.12f, CRIMSON, 12);
                discard();
            } else {
                setPos(position().add(v));
            }
            return;
        }
        if (homing != null && homing.isAlive()) {
            Vec3 want = homing.position().add(0, homing.getBbHeight() * 0.5, 0).subtract(position()).normalize().scale(Math.max(2.2, v.length()));
            v = v.lerp(want, 0.25);
            setDeltaMovement(v);
        }
        if (tickCount % 2 == 0) {
            Vfx.of(VfxKind.SPIRAL, position()).dir(v.scale(-2)).a(0.5f).b(2).color(CRIMSON).life(8).variant(Vfx.P_SPARK).send(level());
        }
        Vec3 from = position();
        Vec3 to = from.add(v);
        HitResult hit = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (hit.getType() != HitResult.Type.MISS) to = hit.getLocation();
        if (com.grailwar.combat.ProjectileClash.sweep(this, from, to)) return;
        EntityHitResult eh = ProjectileUtil.getEntityHitResult(level(), this, from, to, getBoundingBox().expandTowards(v).inflate(1.2), this::canHitEntity);
        if (eh != null) to = eh.getLocation();
        setPos(to);
        face(v);
        if (eh != null || hit.getType() != HitResult.Type.MISS || tickCount > 80) explode(to);
    }

    // ---------------------------------------------------------------- meeting other shots in the air
    /** Thrown with everything behind it: no shot in the air can stop it, only a shield made for it, and it breaks what it meets. */
    @Override
    public float clashWeight() {
        return isRemoved() || interceptedAt != null ? 0 : 1000;
    }

    @Override
    public double clashRadius() {
        return 0.8;
    }

    @Override
    public boolean clashSpend(float share) {
        return true;
    }

    @Override
    public void clashBreak(Vec3 at) {
        setPos(at);
        explode(at);
    }

    @Override
    public int clashColor() {
        return CRIMSON;
    }

    @Override
    public boolean clashMetal() {
        return true;
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        return e instanceof LivingEntity && getOwner() instanceof ServantEntity s && s.isHostileTo(e);
    }

    private void explode(Vec3 c) {
        if (getOwner() instanceof ServantEntity s) {
            for (LivingEntity e : s.enemiesNear(c, 6.5)) {
                e.invulnerableTime = 0;
                if (s.strike(e, damage, s.npSource(), 1.4, true)) e.addEffect(new MobEffectInstance(GWEffects.THORN_CURSE, 600, 0));
            }
            s.carve(c, 3.5, 160);
        }
        level().playSound(null, c.x, c.y, c.z, GWSounds.BIG_IMPACT.get(), SoundSource.HOSTILE, 3f, 0.8f);
        level().playSound(null, c.x, c.y, c.z, GWSounds.CURSE.get(), SoundSource.HOSTILE, 2f, 0.7f);
        Vfx.of(VfxKind.SHOCKWAVE, c.add(0, 0.2, 0)).a(14).b(1).color(CRIMSON).life(22).variant(1).range(128).send(level());
        Vfx.of(VfxKind.PILLAR, c).a(1.8f).b(18).colors(CRIMSON, 0xFFFFC0C0).life(20).range(128).send(level());
        Vfx.of(VfxKind.GROUND_CRACK, c.add(0, 0.05, 0)).a(7).color(CRIMSON).life(100).send(level());
        Vfx.burst(level(), c.add(0, 1, 0), Vfx.P_SHARD, 30, 0.9f, 0.4f, CRIMSON, 30);
        Vfx.burst(level(), c.add(0, 1, 0), Vfx.P_SMOKE, 30, 0.4f, 1.8f, 0xFF4A2020, 50);
        Vfx.flash(level(), c, 0.7f, 48, CRIMSON, 16);
        Vfx.shake(level(), c, 1.4f, 56, 22);
        // the spear splits into thirty barbs that rain down over everything around the target
        Vec3 fall = getDeltaMovement().lengthSqr() > 1e-4 ? getDeltaMovement().normalize() : new Vec3(0, -1, 0);
        for (int i = 0; i < 30; i++) {
            double a = i * 2.399963;
            double reach = 6.0 * Math.sqrt((i + 0.5) / 30);
            Vec3 land = c.add(Math.cos(a) * reach, 0.1, Math.sin(a) * reach);
            Vec3 from = land.subtract(fall.scale(9 + random.nextDouble() * 4)).add(0, 3, 0);
            Vfx.of(VfxKind.BEAM, from).dir(land.subtract(from)).a(0.14f).b(2).colors(CRIMSON, 0xFFFFE0E0)
                    .life(9).variant(2).range(128).send(level());
        }
        Vfx.impactFrame(level(), c, Vfx.INK_CRIMSON, 5);
        for (int i = 0; i < 30; i++) {
            double a = i / 30.0 * Math.PI * 2;
            Vec3 d = new Vec3(Math.cos(a), 0.3 + random.nextDouble() * 0.5, Math.sin(a));
            Vfx.of(VfxKind.BEAM, c.add(0, 0.5, 0)).dir(d.scale(4 + random.nextDouble() * 3)).a(0.12f).b(1).colors(CRIMSON, 0xFFFFE0E0).life(8).variant(3).send(level());
        }
        FxUtil.particle(level(), GWParticles.EMBER.get().opt(CRIMSON, 0.15f, 40), c.x, c.y + 1, c.z, 30, 3, 1, 3, 0.1);
        discard();
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 160 * 160;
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
