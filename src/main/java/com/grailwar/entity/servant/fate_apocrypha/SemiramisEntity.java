package com.grailwar.entity.servant.fate_apocrypha;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.entity.proj.MagicBoltEntity;
import com.grailwar.core.ServantType;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import com.grailwar.vfx.VfxMath;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Semiramis (Assassin) - The Poison Queen of Assyria.
 * Hanging Gardens of Babylon, Sikera Usum, Double Summon.
 * Poison, gardens, territory creation, double class (Caster/Assassin).
 */
public class SemiramisEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int POISON_PURPLE = 0xFF4A0A4A, GARDEN_GREEN = 0xFF2E8B57, ROYAL_GOLD = 0xFFFFD700, SIKERA_RED = 0xFFDC143C;

    private int combo;
    private int comboTimer;
    private int gardenTicks;
    private Vec3 gardenCenter = Vec3.ZERO;

    private final ServantAction atk1 = act("attack1", 12).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.1f, 1.2f);
        if (t == 3 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            shootPoisonBolt(d, POISON_PURPLE, GARDEN_GREEN, 1.0f);
        }
    });
    private final ServantAction atk2 = act("attack2", 14).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.1f, 1.3f);
        if (t == 4 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            for (double offset : new double[]{-0.3, 0, 0.3}) {
                Vec3 d2 = new Vec3(d.x + offset * d.z, d.y, d.z - offset * d.x).normalize();
                shootPoisonBolt(d2, POISON_PURPLE, GARDEN_GREEN, 0.8f);
            }
        }
    });
    private final ServantAction atk3 = act("attack3", 18).rooted().cooldown(8).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.2f, 1.1f);
        if (t == 6 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            shootPoisonBolt(d, SIKERA_RED, POISON_PURPLE, 2.0f);
            Vfx.of(VfxKind.BEAM, position().add(0, 1.5, 0)).dir(d.scale(4)).a(0.2f).b(3).colors(SIKERA_RED, POISON_PURPLE).life(8).variant(2).send(level());
            sound(GWSounds.LASER, 1.5f, 1.2f);
        }
    });

    private void shootPoisonBolt(Vec3 dir, int color1, int color2, float damageMult) {
        var bolt = new MagicBoltEntity(level(), this, MagicBoltEntity.POISON_MAGIC, magicPower() * damageMult);
        bolt.setArrowColors(color1, color2);
        bolt.setPos(position().add(0, 1.5, 0).add(dir.scale(0.5)));
        bolt.shoot(dir, 1.65f);
        level().addFreshEntity(bolt);
    }

    /** Familiar (Dove) gathers magical energy. */
    private final ServantAction familiarDove = act("skill1", 25).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.semiramis.familiar");
            sound(GWSounds.MAGIC_CAST, 1.1f, 1.25f);
        }
        if (t == 12) {
            addNp(25);
            Vfx.burst(level(), position().add(0, 1.5, 0), Vfx.P_FEATHER, 22, 0.25f, 0.2f, 0xFFF5EAF8, 24);
            sound(GWSounds.BUFF, 1.1f, 1.2f);
        }
    });

    /** Sikera Usum: Poison that kills even heroes. */
    private final ServantAction sikeraUsum = act("skill2", 22).rooted().cooldown(100).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.semiramis.sikera");
            sound(GWSounds.MAGIC_CAST, 1.5f, 1.1f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(6f).b(4).color(SIKERA_RED).life(20).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 11 && tg != null) {
            sound(GWSounds.LASER, 1.8f, 1.2f);
            Vec3 from = position().add(0, 1.5, 0);
            Vec3 to = tg.getBoundingBox().getCenter();
            var block = level().clip(new net.minecraft.world.level.ClipContext(from, to,
                    net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this));
            if (block.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) to = block.getLocation();
            Vfx.of(VfxKind.BEAM, from).dir(to.subtract(from)).a(0.15f).b(2)
                    .colors(SIKERA_RED, POISON_PURPLE).life(8).variant(2).send(level());
            for (LivingEntity e : enemiesInCapsule(from, to, 1.8)) {
                if (!hasLineOfSight(e)) continue;
                if (strike(e, magicPower() * 3.0f, magicSource(null), 1.2, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 400, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.POISON, 400, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 3));
                }
            }
            Vfx.of(VfxKind.BURST, to).a(0.3f).b(15).colors(SIKERA_RED, POISON_PURPLE).life(15).send(level());
        }
    });

    /** Double Summon: Caster/Assassin, gains both class skills. */
    private final ServantAction doubleSummon = act("skill3", 20).rooted().cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.semiramis.double_summon");
            sound(GWSounds.MAGIC_CAST, 1.8f, 1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(8f).b(2).d(12).colors(ROYAL_GOLD, POISON_PURPLE).life(18).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 10) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 500, 2));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 500, 2));
            addEffect(new MobEffectInstance(MobEffects.LUCK, 500, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 500, 1));
            Vfx.of(VfxKind.BURST, position().add(0, 1.5, 0)).a(0.3f).b(15).colors(ROYAL_GOLD, POISON_PURPLE).life(15).send(level());
            sound(GWSounds.BUFF, 1.5f, 1.2f);
        }
    });

    /** Hanging Gardens of Babylon - Full Release: The floating gardens of poison. */
    private final ServantAction np = act("np", 130).rooted().cinematic().onTick(this::npTick);

    public SemiramisEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.SEMIRAMIS;
    }

    protected float magicPower() {
        return attackDamage() * (gardenTicks > 0 && distanceToSqr(gardenCenter) < 12 * 12 ? 1.8f : 1.5f);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        if (gardenTicks > 0) gardenTicks--;
        // Garden particles
        if (gardenTicks > 0 && tickCount % 25 == 0) {
            Vfx.of(VfxKind.BURST, gardenCenter.add((random.nextDouble() - 0.5) * 5, 1.5 + random.nextDouble() * 3, (random.nextDouble() - 0.5) * 5))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.2, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(GARDEN_GREEN, POISON_PURPLE).life(25).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (getNp() < 80 && ready(familiarDove) && random.nextInt(100) == 0) return familiarDove;
        if (dist < 18 && ready(sikeraUsum) && random.nextInt(80) == 0) return sikeraUsum;
        if (dist < 16 && ready(doubleSummon) && random.nextInt(120) == 0) return doubleSummon;
        if (dist <= 18 && cooldowns.getInt("ranged") <= 0) {
            comboTimer = 25;
            int c = combo++ % 3;
            return c == 0 ? atk1 : c == 1 ? atk2 : atk3;
        }
        return null;
    }

    @Override
    protected ServantAction noblePhantasm(@Nullable LivingEntity target) {
        return np;
    }

    @Override
    protected float npManaCost() {
        return 100;
    }

    private Vec3 artilleryMark = Vec3.ZERO;

    private void npTick(int tick, @Nullable LivingEntity target) {
        if (tick == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.semiramis", POISON_PURPLE, GARDEN_GREEN, 112);
            actionOrigin = position();
            Vfx.of(VfxKind.HANGING_GARDENS, actionOrigin).dir(forward()).a(6.2f).b(13.4f)
                    .colors(POISON_PURPLE, GARDEN_GREEN).life(123).range(132).send(level());
            Vfx.of(VfxKind.CIRCLE, actionOrigin.add(0, 0.07, 0)).a(11).b(3).d(18)
                    .colors(POISON_PURPLE, GARDEN_GREEN).life(121).variant(Vfx.TEX_RUNE).send(level());
            sound(GWSounds.EARTH, 1.78f, 0.68f);
        }
        if (tick == 33) {
            gardenCenter = actionOrigin;
            gardenTicks = 90;
            sound(GWSounds.HOLY_CHOIR, 1.3f, 0.73f);
            for (int i = 0; i < 9; i++) {
                double angle = i * Math.PI * 2 / 9;
                Vec3 mist = actionOrigin.add(Math.cos(angle) * 7, 0.22, Math.sin(angle) * 7);
                Vfx.of(VfxKind.CLOUD, mist).a(2.75f).colors(POISON_PURPLE, GARDEN_GREEN).life(78).send(level());
            }
        }
        if (tick == 48) {
            Vec3 mark = target != null && target.isAlive() && target.distanceToSqr(actionOrigin) < 24 * 24
                    ? target.position() : actionOrigin.add(forward().scale(5));
            artilleryMark = groundAt(mark.x, mark.z, mark.y);
            Vfx.of(VfxKind.CIRCLE, artilleryMark.add(0, 0.08, 0)).a(5).b(3).d(12)
                    .colors(0xFF7C53EF, 0xFFD0B0FF).life(19).variant(Vfx.TEX_RUNE).send(level());
        }
        if (tick == 57) {
            Vec3 focus = actionOrigin.add(0, 8.2, 0);
            var collision = level().clip(new net.minecraft.world.level.ClipContext(focus, artilleryMark.add(0, 0.15, 0),
                    net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this));
            Vec3 impact = collision.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
                    ? collision.getLocation().add(0, 0.05, 0) : artilleryMark.add(0, 0.15, 0);
            Vfx.of(VfxKind.BEAM, focus).dir(impact.subtract(focus)).a(1.35f).b(8).c(4)
                    .colors(0xFF6940DF, 0xFFE3C8FF).life(16).range(115).send(level());
            for (int i = 0; i < 11; i++) {
                double angle = i * Math.PI * 2 / 11;
                Vec3 cannon = actionOrigin.add(Math.cos(angle) * 4.5, 11.2, Math.sin(angle) * 4.5);
                var ray = level().clip(new net.minecraft.world.level.ClipContext(cannon, impact,
                        net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this));
                Vec3 end = ray.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK ? ray.getLocation() : impact;
                Vfx.of(VfxKind.BEAM, cannon).dir(end.subtract(cannon)).a(0.3f).b(6).c(2)
                        .colors(0xFF6630A6, 0xFFE8BFFF).life(14).range(115).send(level());
            }
            Vfx.of(VfxKind.RUPTURE, impact).dir(new Vec3(0, 1, 0)).a(5.3f).b(7)
                    .colors(0xFF9069F0, 0xFFF0DBFF).life(28).send(level());
            Vfx.shockwave(level(), impact, 8.0f, 0xFF9672F5, 23, true);
            Vfx.burst(level(), impact.add(0, 0.5, 0), Vfx.P_SHARD, 42, 0.48f, 0.54f, 0xFFC59AF4, 23);
            sound(GWSounds.NP_RELEASE, 2.12f, 0.78f);
            for (LivingEntity enemy : enemiesNear(impact, 5.2)) {
                var obstruction = level().clip(new net.minecraft.world.level.ClipContext(impact, enemy.getBoundingBox().getCenter(),
                        net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this));
                if (obstruction.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK)
                    strike(enemy, magicPower() * 3.2f, npSource(), 0.72, true);
            }
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 240, 0));
            for (LivingEntity ally : alliesNear(actionOrigin, 16))
                ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 240, 0));
        }
    }
}
