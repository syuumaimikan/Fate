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
public class MagicBoltEntity extends Projectile implements com.grailwar.combat.ProjectileClash.Clashing {
    public static final int ARCANE = 0, FIRE_RUNE = 1, SNAP = 2, DRAW = 3, PLOY = 4, ARROW = 5, POISON_ARROW = 6, ORION_ARROW = 7, CIEL_BOLT = 8, POISON_MAGIC = 9, COLORED_MAGIC = 10;
    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(MagicBoltEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TINT = SynchedEntityData.defineId(MagicBoltEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_CORE = SynchedEntityData.defineId(MagicBoltEntity.class, EntityDataSerializers.INT);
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

    // ---------------------------------------------------------------- meeting other shots in the air
    @Override
    public float clashWeight() {
        return isRemoved() ? 0 : damage;
    }

    @Override
    public double clashRadius() {
        return isArrow() ? 0.4 : 0.55;
    }

    @Override
    public boolean clashSpend(float share) {
        damage *= 1 - 0.7f * share;
        return damage >= 0.5f;
    }

    @Override
    public void clashBreak(Vec3 at) {
        setPos(at);
        discard();
    }

    @Override
    public int clashColor() {
        return color();
    }

    @Override
    public boolean clashMetal() {
        return isArrow();
    }

    public boolean isArrow() {
        return kind() == ARROW || kind() == POISON_ARROW || kind() == ORION_ARROW || kind() == CIEL_BOLT;
    }

    public void setArrowColors(int tint, int core) {
        entityData.set(DATA_TINT, tint);
        entityData.set(DATA_CORE, core);
    }

    public int color() {
        if (isArrow() || kind() == POISON_MAGIC || kind() == COLORED_MAGIC) return entityData.get(DATA_TINT);
        return switch (kind()) {
            case FIRE_RUNE -> 0xFFFF7A30;
            case SNAP, DRAW -> 0xFF34A7FF;
            case PLOY -> 0xFF8ED9BB;
            default -> 0xFFB57BFF;
        };
    }

    public int coreColor() {
        if (isArrow() || kind() == POISON_MAGIC || kind() == COLORED_MAGIC) return entityData.get(DATA_CORE);
        return switch (kind()) {
            case FIRE_RUNE -> 0xFFFFE6A0;
            case SNAP, DRAW -> 0xFFCAFAFF;
            case PLOY -> 0xFFE5F7DC;
            default -> 0xFFFFE0FF;
        };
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
        b.define(DATA_TINT, 0xFFE1C77F);
        b.define(DATA_CORE, 0xFFFFFFFF);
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
        Vec3 v = getDeltaMovement();
        if (level().isClientSide) {
            Vec3 p = position();
            int c = color();
            if (isArrow()) {
                level().addParticle(GWParticles.GLOW.get().opt(c, 0.11f, 7), p.x, p.y, p.z, 0, 0, 0);
                return;
            }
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
        if (com.grailwar.combat.ProjectileClash.sweep(this, from, to)) return;
        EntityHitResult eh = ProjectileUtil.getEntityHitResult(level(), this, from, to, getBoundingBox().expandTowards(v).inflate(0.6), this::canHitEntity);
        if (eh != null) to = eh.getLocation();
        setPos(to);
        if (isArrow()) {
            if (eh != null || hit.getType() != HitResult.Type.MISS) {
                if (eh != null && eh.getEntity() instanceof LivingEntity target && getOwner() instanceof ServantEntity owner) {
                    boolean moonArrow = kind() == ORION_ARROW;
                    boolean scripture = kind() == CIEL_BOLT;
                    // the Seventh Scripture is a weapon made to kill the dead
                    float dealt = scripture && target.getType().is(net.minecraft.tags.EntityTypeTags.UNDEAD) ? damage * 2 : damage;
                    if (owner.strike(target, dealt, moonArrow || scripture ? owner.npSource() : owner.physicalSource(), 0.23, moonArrow || scripture)) {
                        if (kind() == POISON_ARROW) target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 140));
                        if (moonArrow) {
                            target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, 200, 1));
                            if (target instanceof ServantEntity servant) servant.setNp(Math.max(0, servant.getNp() - 20));
                            Vfx.of(VfxKind.ORION_HEARTS, to).dir(getDeltaMovement()).life(32).range(96).send(level());
                            level().playSound(null, to.x, to.y, to.z, GWSounds.MAGIC_BOLT.get(), SoundSource.HOSTILE, 1.3f, 1.45f);
                            // the moon answers: a shaft of its light comes down where the arrow struck
                            Vfx.of(VfxKind.SKY_PILLAR, to).a(1.6f).b(28).colors(0xFFB8EFFF, 0xFFFFFFFF).life(24).range(128).send(level());
                            Vfx.shockwave(level(), to, 5f, 0xFF68DCFF, 16, true);
                            Vfx.burst(level(), to, Vfx.P_GLOW, 30, 0.45f, 0.3f, 0xFFFFC7E6, 22);
                            Vfx.flare(level(), to, 2.4f, 0xFFFFFFFF, 9);
                            Vfx.impactFrame(level(), to, Vfx.INK_CYAN, 5);
                            level().playSound(null, to.x, to.y, to.z, GWSounds.BIG_IMPACT.get(), SoundSource.HOSTILE, 1.5f, 1.3f);
                        }
                        if (scripture) {
                            Vfx.of(VfxKind.BURST, to).a(0.4f).b(28).colors(0xFF6C4DFF, 0xFFFFA6FD).life(24).send(level());
                            Vfx.of(VfxKind.SHOCKWAVE, to).dir(getDeltaMovement()).a(3).b(1).color(0xFFB16CFF).life(16).send(level());
                            level().playSound(null, to.x, to.y, to.z, GWSounds.RUPTURE.get(), SoundSource.HOSTILE, 1.4f, 1.15f);
                            // the verdict: a ring of scripture where it pierced, a cross of light raised over the target,
                            // and the bolt's line carried on out through its back
                            Vec3 d = getDeltaMovement().normalize();
                            Vec3 across = d.cross(new Vec3(0, 1, 0));
                            across = across.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : across.normalize();
                            Vfx.circle(level(), to, d, 3.2f, 0xFFB04FFF, 30, Vfx.TEX_RUNE, 3f);
                            Vfx.of(VfxKind.BEAM, to.subtract(0, 1, 0)).dir(new Vec3(0, 9, 0)).a(0.35f).b(2).colors(0xFFB04FFF, 0xFFFFFFFF).life(22).send(level());
                            Vfx.of(VfxKind.BEAM, to.add(0, 2.2, 0).subtract(across.scale(2.2))).dir(across.scale(4.4)).a(0.3f).b(2)
                                    .colors(0xFFB04FFF, 0xFFFFFFFF).life(22).send(level());
                            Vfx.of(VfxKind.BEAM, to).dir(d.scale(7)).a(0.25f).b(2).colors(0xFFB04FFF, 0xFFFFFFFF).life(10).send(level());
                            Vfx.flare(level(), to, 2.6f, 0xFFFFFFFF, 10);
                            Vfx.flash(level(), to, 0.6f, 48, 0xFFE0C8FF, 8);
                            Vfx.impactFrame(level(), to, Vfx.INK_VIOLET, 5);
                            level().playSound(null, to.x, to.y, to.z, GWSounds.BIG_IMPACT.get(), SoundSource.HOSTILE, 1.6f, 1.2f);
                        }
                    }
                }
                Vfx.burst(level(), to, Vfx.P_SPARK, 9, 0.25f, 0.16f, color(), 12);
                Vfx.flare(level(), to, 0.7f, coreColor(), 5);
                discard();
            } else if (tickCount > 30) discard();
            return;
        }
        if (eh != null || hit.getType() != HitResult.Type.MISS || tickCount > 100) burst(to);
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        return e instanceof LivingEntity && getOwner() instanceof ServantEntity s && s.isHostileTo(e);
    }

    private void burst(Vec3 c) {
        int col = color();
        if (getOwner() instanceof ServantEntity s) {
            double r = switch (kind()) {
                case FIRE_RUNE -> 3.2;
                case DRAW -> 2.4;
                case SNAP -> 1.2;
                default -> 1.8;
            };
            for (LivingEntity e : s.enemiesNear(c, r)) {
                if ((kind() == POISON_MAGIC || kind() == COLORED_MAGIC) && level().clip(new ClipContext(c.subtract(getDeltaMovement().normalize().scale(0.05)), e.getBoundingBox().getCenter(),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.BLOCK) continue;
                e.invulnerableTime = 0;
                if (s.strike(e, damage, s.magicSource(this), 0.5, true)) {
                    if (kind() == FIRE_RUNE) e.igniteForSeconds(5);
                    if (kind() == POISON_MAGIC) e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 120));
                }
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
