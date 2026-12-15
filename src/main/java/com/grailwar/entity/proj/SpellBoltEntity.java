package com.grailwar.entity.proj;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.magus.MagusManager;
import com.grailwar.particle.FxOptions;
import com.grailwar.registry.GWDamage;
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
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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

/** A spell in flight, thrown by a player magus: a curse, a jewel, a bullet, a blade. */
public class SpellBoltEntity extends Projectile implements com.grailwar.combat.ProjectileClash.Clashing {
    public static final int GANDR = 0, FINN = 1, JEWEL = 2, BULLET = 3, BLACK_KEY = 4, RUNE = 5, NEEDLE = 6, ORIGIN = 7,
            BIRD = 8, SWORD = 9, BROKEN_PHANTASM = 10, FALCHION = 11, LEAD = 12;
    /** Jewel variants: which stone was spent. */
    public static final int GEM_PEBBLE = 0, GEM_DIAMOND = 1, GEM_EMERALD = 2, GEM_AMETHYST = 3, GEM_LAPIS = 4, GEM_RUBY = 5;
    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(SpellBoltEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_COLOR = SynchedEntityData.defineId(SpellBoltEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(SpellBoltEntity.class, EntityDataSerializers.INT);
    private float damage = 4;
    private float power = 1;
    @Nullable private LivingEntity homing;
    private int maxAge = 80;

    public SpellBoltEntity(EntityType<? extends SpellBoltEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public SpellBoltEntity(Level level, LivingEntity owner, int kind, float damage, float power, int color) {
        this(GWEntities.SPELL_BOLT.get(), level);
        setOwner(owner);
        entityData.set(DATA_KIND, kind);
        entityData.set(DATA_COLOR, color);
        this.damage = damage;
        this.power = power;
    }

    public int kind() {
        return entityData.get(DATA_KIND);
    }

    public int color() {
        return entityData.get(DATA_COLOR);
    }

    public int variant() {
        return entityData.get(DATA_VARIANT);
    }

    public SpellBoltEntity variant(int v) {
        entityData.set(DATA_VARIANT, v);
        return this;
    }

    public SpellBoltEntity homing(@Nullable LivingEntity t) {
        homing = t;
        return this;
    }

    public SpellBoltEntity maxAge(int ticks) {
        maxAge = ticks;
        return this;
    }

    /** Jewels, falling swords and broken phantasms arc under gravity. */
    public boolean falls() {
        int k = kind();
        return k == JEWEL || k == SWORD || k == BROKEN_PHANTASM;
    }

    /** Blades and bullets are drawn as streaks along their flight; the rest as glowing orbs. */
    public boolean bladed() {
        int k = kind();
        return k == BLACK_KEY || k == SWORD || k == BROKEN_PHANTASM || k == BULLET || k == ORIGIN || k == FALCHION;
    }

    public void shoot(Vec3 dir, float speed) {
        setDeltaMovement(dir.normalize().scale(speed));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(DATA_KIND, GANDR);
        b.define(DATA_COLOR, 0xFF5A1020);
        b.define(DATA_VARIANT, 0);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 v = getDeltaMovement();
        if (falls()) v = v.add(0, kind() == JEWEL ? -0.045 : -0.08, 0);
        if (level().isClientSide) {
            trail(v);
            setPos(position().add(v));
            return;
        }
        if (homing != null && homing.isAlive() && tickCount > 3) {
            Vec3 want = homing.getBoundingBox().getCenter().subtract(position()).normalize().scale(Math.max(0.8, v.length()));
            v = v.lerp(want, kind() == BIRD ? 0.18 : kind() == FALCHION ? 0.2 : 0.12);
        }
        setDeltaMovement(v);
        Vec3 from = position();
        Vec3 to = from.add(v);
        HitResult block = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (block.getType() != HitResult.Type.MISS) to = block.getLocation();
        if (com.grailwar.combat.ProjectileClash.sweep(this, from, to)) return;
        EntityHitResult eh = ProjectileUtil.getEntityHitResult(level(), this, from, to, getBoundingBox().expandTowards(v).inflate(0.5), this::canHitEntity);
        if (eh != null) to = eh.getLocation();
        setPos(to);
        if (eh != null || block.getType() != HitResult.Type.MISS) {
            impact(to, eh != null && eh.getEntity() instanceof LivingEntity le ? le : null);
            discard();
        } else if (tickCount > maxAge) {
            if (falls() || kind() == RUNE) impact(to, null);
            discard();
        }
    }

    // ---------------------------------------------------------------- meeting other shots in the air
    @Override
    public float clashWeight() {
        return isRemoved() ? 0 : damage;
    }

    @Override
    public double clashRadius() {
        return kind() == SWORD || kind() == BROKEN_PHANTASM ? 0.6 : 0.45;
    }

    @Override
    public boolean clashSpend(float share) {
        damage *= 1 - 0.7f * share;
        return damage >= 0.5f;
    }

    @Override
    public void clashBreak(Vec3 at) {
        setPos(at);
        // a jewel, a fire rune or a Broken Phantasm cut in the air still goes off where it was cut
        if (kind() == JEWEL || kind() == RUNE || kind() == BROKEN_PHANTASM) impact(at, null);
        discard();
    }

    @Override
    public int clashColor() {
        return color();
    }

    @Override
    public boolean clashMetal() {
        int k = kind();
        return k == BLACK_KEY || k == ORIGIN || k == SWORD || k == FALCHION || k == BROKEN_PHANTASM || k == LEAD;
    }

    private void trail(Vec3 v) {
        Vec3 p = position();
        int c = color();
        switch (kind()) {
            case GANDR, FINN -> {
                level().addParticle(GWParticles.SMOKE.get().opt(0xFF1A0408, kind() == FINN ? 0.5f : 0.28f, 14, -0.01f, 0.9f,
                        FxOptions.NO_COLLIDE | FxOptions.GROW), p.x, p.y, p.z, 0, 0, 0);
                level().addParticle(GWParticles.GLOW.get().opt(c, kind() == FINN ? 0.5f : 0.3f, 8), p.x, p.y, p.z, 0, 0, 0);
            }
            case JEWEL -> level().addParticle(GWParticles.SPARK.get().opt(c, 0.12f, 12, 0.01f, 0.9f, FxOptions.GLOWY), p.x, p.y, p.z,
                    (random.nextDouble() - 0.5) * 0.05, 0.02, (random.nextDouble() - 0.5) * 0.05);
            case RUNE -> level().addParticle(GWParticles.FLAME.get().opt(c, 0.3f, 12, -0.02f, 0.9f, FxOptions.GLOWY | FxOptions.ANIMATED),
                    p.x, p.y, p.z, (random.nextDouble() - 0.5) * 0.06, 0.02, (random.nextDouble() - 0.5) * 0.06);
            case BIRD -> level().addParticle(GWParticles.FEATHER.get().opt(c, 0.16f, 18, 0.01f, 0.92f, FxOptions.SPIN), p.x, p.y, p.z,
                    (random.nextDouble() - 0.5) * 0.05, 0, (random.nextDouble() - 0.5) * 0.05);
            case NEEDLE -> level().addParticle(GWParticles.GLOW.get().opt(c, 0.12f, 6), p.x, p.y, p.z, 0, 0, 0);
            case LEAD -> level().addParticle(GWParticles.GLOW.get().opt(c, 0.05f, 3), p.x, p.y, p.z, 0, 0, 0);
            default -> level().addParticle(GWParticles.GLOW.get().opt(c, 0.14f, 6), p.x, p.y, p.z, 0, 0, 0);
        }
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        return getOwner() instanceof LivingEntity owner && MagusManager.hostile(owner, e, false);
    }

    private LivingEntity caster() {
        return getOwner() instanceof LivingEntity le ? le : null;
    }

    private void hurt(LivingEntity t, float amount, net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType> type) {
        t.invulnerableTime = 0;
        t.hurt(GWDamage.source(level(), type, this, caster()), amount);
    }

    private void impact(Vec3 at, @Nullable LivingEntity target) {
        LivingEntity owner = caster();
        int c = color();
        switch (kind()) {
            case GANDR -> {
                // the finger-pointed curse: it hurts a little and sickens a lot
                if (target != null) {
                    hurt(target, damage, GWDamage.MAGECRAFT);
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, power > 1.6f ? 1 : 0));
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0));
                }
                Vfx.burst(level(), at, Vfx.P_CURSED_MUD, 10, 0.18f, 0.22f, 0xFF3A0810, 16);
                Vfx.flare(level(), at, 0.8f, c, 5);
                level().playSound(null, at.x, at.y, at.z, GWSounds.CURSE.get(), SoundSource.PLAYERS, 0.6f, 1.6f);
            }
            case FINN -> {
                // Gandr condensed until it lands like a fist
                if (target != null) {
                    hurt(target, damage, GWDamage.MAGECRAFT);
                    Vec3 push = getDeltaMovement().normalize();
                    target.knockback(1.4, -push.x, -push.z);
                    target.hurtMarked = true;
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 1));
                }
                for (LivingEntity e : MagusManager.foesNear(owner, at, 2.5)) if (e != target) hurt(e, damage * 0.4f, GWDamage.MAGECRAFT);
                Vfx.shockwave(level(), at, 3.5f, 0xC0400818, 12, true);
                Vfx.burst(level(), at, Vfx.P_SMOKE, 10, 0.22f, 0.45f, 0xFF4A1420, 18);
                Vfx.flare(level(), at, 1.8f, 0xFFFF3040, 7);
                Vfx.impactFrame(level(), at, Vfx.INK_CRIMSON, 3);
                level().playSound(null, at.x, at.y, at.z, GWSounds.BIG_IMPACT.get(), SoundSource.PLAYERS, 0.9f, 1.3f);
            }
            case JEWEL -> jewel(at, target, owner, c);
            case LEAD -> {
                // an ordinary bullet: enough for a man or a monster, but a Servant is made of mystery and it only sparks
                if (target instanceof ServantEntity) {
                    Vfx.burst(level(), at, Vfx.P_SPARK, 4, 0.25f, 0.08f, 0xFFFFF0C0, 6);
                    level().playSound(null, at.x, at.y, at.z, GWSounds.CLANG.get(), SoundSource.HOSTILE, 0.25f, 2.0f);
                } else if (target != null) {
                    target.invulnerableTime = 0;
                    target.hurt(owner != null ? damageSources().mobProjectile(this, owner) : damageSources().generic(), damage);
                    Vfx.burst(level(), at, Vfx.P_SPARK, 3, 0.2f, 0.08f, c, 6);
                } else {
                    Vfx.burst(level(), at, Vfx.P_SMOKE, 2, 0.03f, 0.1f, 0xFF9A9080, 10);
                }
            }
            case BULLET -> {
                if (target != null) hurt(target, damage, GWDamage.MAGECRAFT);
                Vfx.burst(level(), at, Vfx.P_SPARK, 8, 0.3f, 0.14f, c, 10);
                Vfx.flare(level(), at, 0.6f, 0xFFE8F8FF, 4);
            }
            case BLACK_KEY -> {
                // made to return the dead to the ground: twice as sharp against them
                if (target != null) {
                    boolean dead = target.getType().is(EntityTypeTags.UNDEAD);
                    hurt(target, dead ? damage * 2 : damage, GWDamage.MAGECRAFT);
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 24, 3));
                }
                Vfx.burst(level(), at, Vfx.P_SHARD, 8, 0.3f, 0.16f, 0xFFE0E4F0, 12);
                level().playSound(null, at.x, at.y, at.z, GWSounds.SHING.get(), SoundSource.PLAYERS, 0.5f, 1.5f);
            }
            case RUNE -> {
                // the fire rune breaks open into a short-lived wall of flame
                for (LivingEntity e : MagusManager.foesNear(owner, at, 3.6)) {
                    hurt(e, damage, GWDamage.MAGECRAFT);
                    e.igniteForSeconds(5);
                }
                if (target != null && !MagusManager.foesNear(owner, at, 3.6).contains(target)) hurt(target, damage, GWDamage.MAGECRAFT);
                Vfx.of(VfxKind.FIRE_SWEEP, at).a(4.5f).b(1).colors(0xFFFF7A30, 0xFFFFE6A0).life(18).send(level());
                Vfx.circle(level(), at.add(0, 0.05, 0), new Vec3(0, 1, 0), 2.2f, 0xFFFF7A30, 18, Vfx.TEX_RUNE, 3f);
                Vfx.burst(level(), at, Vfx.P_FLAME, 26, 0.3f, 0.4f, 0xFFFF7A30, 20);
                level().playSound(null, at.x, at.y, at.z, GWSounds.EXPLOSION.get(), SoundSource.PLAYERS, 1f, 1.1f);
            }
            case NEEDLE -> {
                if (target != null) hurt(target, damage, GWDamage.MAGECRAFT);
                Vfx.burst(level(), at, Vfx.P_SPARK, 6, 0.2f, 0.1f, 0xFFE8F0FF, 8);
            }
            case ORIGIN -> {
                // a bullet ground from the shooter's own ribs: what it hits is cut and joined back wrong
                if (target != null) {
                    boolean circuits = target instanceof ServantEntity || target instanceof net.minecraft.server.level.ServerPlayer sp
                            && com.grailwar.master.MasterManager.data(sp).born();
                    hurt(target, circuits ? damage * 2.5f : damage, GWDamage.MAGECRAFT);
                    if (target instanceof ServantEntity s) s.setNp(0);
                    if (circuits) {
                        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 2));
                        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
                        Vfx.of(VfxKind.RUPTURE, target.getBoundingBox().getCenter()).a(1.6f).colors(0xFFD84040, 0xFFFFE0E0).life(20).send(level());
                        Vfx.impactFrame(level(), at, Vfx.INK_CRIMSON, 4);
                    }
                }
                Vfx.burst(level(), at, Vfx.P_SPARK, 14, 0.4f, 0.16f, 0xFFD84040, 12);
                level().playSound(null, at.x, at.y, at.z, GWSounds.RUPTURE.get(), SoundSource.PLAYERS, 1f, 1.2f);
            }
            case BIRD -> {
                if (target != null) hurt(target, damage, GWDamage.MAGECRAFT);
                Vfx.burst(level(), at, Vfx.P_FEATHER, 10, 0.2f, 0.2f, c, 20);
            }
            case FALCHION -> {
                // one of the married pair; the other is never far behind
                if (target != null) {
                    hurt(target, damage, GWDamage.MAGECRAFT);
                    target.invulnerableTime = 0;
                }
                Vfx.burst(level(), at, Vfx.P_SPARK, 10, 0.35f, 0.16f, c, 10);
                Vfx.slash(level(), at, new Vec3(0, 1, 0), 1.1f, 200f, random.nextFloat() * 360f, c, 0xFFFFFFFF, 6);
                level().playSound(null, at.x, at.y, at.z, GWSounds.SHING.get(), SoundSource.PLAYERS, 0.7f, 1.2f + random.nextFloat() * 0.3f);
            }
            case SWORD -> {
                // a blade out of the hill of swords, falling point first
                for (LivingEntity e : MagusManager.foesNear(owner, at, 1.8)) hurt(e, damage, GWDamage.MAGECRAFT);
                if (target != null && target.distanceToSqr(at) > 1.8 * 1.8) hurt(target, damage, GWDamage.MAGECRAFT);
                Vfx.burst(level(), at, Vfx.P_SHARD, 8, 0.3f, 0.16f, 0xFFD8DDE8, 10);
                Vfx.of(VfxKind.SHOCKWAVE, at.add(0, 0.1, 0)).a(1.6f).b(1).color(0xFFE07A3A).life(8).send(level());
                level().playSound(null, at.x, at.y, at.z, GWSounds.SHING.get(), SoundSource.PLAYERS, 0.35f, 0.9f + random.nextFloat() * 0.4f);
            }
            case BROKEN_PHANTASM -> {
                // the projected blade is broken on purpose: all the mystery packed into it goes off at once
                for (LivingEntity e : MagusManager.foesNear(owner, at, 4.2)) {
                    hurt(e, damage, GWDamage.MAGECRAFT);
                    Vec3 away = e.position().subtract(at);
                    e.knockback(0.9, -away.x, -away.z);
                }
                if (target != null && target.distanceToSqr(at) > 4.2 * 4.2) hurt(target, damage, GWDamage.MAGECRAFT);
                Vfx.shockwave(level(), at, 6f, 0xFF6AB0FF, 16, true);
                Vfx.flare(level(), at, 3.2f, 0xFFFFFFFF, 9);
                Vfx.burst(level(), at, Vfx.P_SHARD, 36, 0.8f, 0.4f, 0xFFB8E0FF, 22);
                Vfx.burst(level(), at, Vfx.P_SMOKE, 20, 0.3f, 1.2f, 0xFF404858, 40);
                Vfx.impactFrame(level(), at, Vfx.INK_CYAN, 4);
                Vfx.shake(level(), at, 0.6f, 24, 10);
                level().playSound(null, at.x, at.y, at.z, GWSounds.BIG_IMPACT.get(), SoundSource.PLAYERS, 1.4f, 1f);
            }
            default -> {
            }
        }
    }

    /** A jewel releases the mana stored in it: which stone decides what it does. */
    private void jewel(Vec3 at, @Nullable LivingEntity target, @Nullable LivingEntity owner, int c) {
        int gem = variant();
        double radius = switch (gem) {
            case GEM_DIAMOND -> 5.2;
            case GEM_PEBBLE -> 2.4;
            default -> 3.8;
        };
        java.util.List<LivingEntity> hit = new java.util.ArrayList<>(MagusManager.foesNear(owner, at, radius));
        if (target != null && !hit.contains(target)) hit.add(target);
        for (LivingEntity e : hit) {
            hurt(e, damage, GWDamage.MAGECRAFT);
            switch (gem) {
                case GEM_EMERALD -> {
                    // wind: up and away
                    Vec3 away = e.position().subtract(at).normalize();
                    e.setDeltaMovement(e.getDeltaMovement().add(away.x * 0.8, 0.9, away.z * 0.8));
                    e.hurtMarked = true;
                }
                case GEM_AMETHYST -> e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 4));
                case GEM_LAPIS -> {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
                    e.setTicksFrozen(Math.max(e.getTicksFrozen(), 200));
                }
                case GEM_RUBY -> e.igniteForSeconds(6);
                default -> {
                }
            }
        }
        float r = (float) radius;
        Vfx.shockwave(level(), at, r * 1.6f, c, 16, true);
        Vfx.flare(level(), at, r * 0.6f, 0xFFFFFFFF, 8);
        Vfx.burst(level(), at, Vfx.P_SHARD, 20 + (int) (r * 6), 0.6f, 0.3f, c, 22);
        Vfx.burst(level(), at, Vfx.P_STAR_FRAGMENT, 14, 0.35f, 0.3f, 0xFFFFFFFF, 26);
        if (gem == GEM_DIAMOND) {
            Vfx.of(VfxKind.PILLAR, at).a(1.4f).b(9).colors(c, 0xFFFFFFFF).life(18).send(level());
            Vfx.impactFrame(level(), at, Vfx.INK_GOLD, 4);
            Vfx.shake(level(), at, 0.7f, 28, 12);
        }
        level().playSound(null, at.x, at.y, at.z, GWSounds.GLASS_BELL.get(), SoundSource.PLAYERS, 1f, 1.6f);
        level().playSound(null, at.x, at.y, at.z, GWSounds.BIG_IMPACT.get(), SoundSource.PLAYERS, gem == GEM_DIAMOND ? 1.4f : 0.8f, 1.2f);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
