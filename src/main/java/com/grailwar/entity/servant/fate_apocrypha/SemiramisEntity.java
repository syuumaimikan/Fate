package com.grailwar.entity.servant.fate_apocrypha;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.entity.servant.ServantAction;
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
    private boolean gardensActive = false;
    private int poisonClouds = 0;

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
        // Poison bolt firing
    }

    /** Hanging Gardens of Babylon: Territory creation, heals allies, poisons enemies. */
    private final ServantAction hangingGardens = act("skill1", 25).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.semiramis.gardens");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.8f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(12f).color(0x402E8B57).life(100).follow(this).send(level());
        }
        if (t == 12) {
            gardensActive = true;
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 1));
            for (LivingEntity e : alliesNear(position(), 20)) {
                e.heal(e.getMaxHealth() * 0.3f);
                e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 1));
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 1));
                e.removeAllEffects();
            }
            // Poison enemies in garden
            for (LivingEntity e : enemiesNear(position(), 20)) {
                if (strike(e, magicPower() * 1.0f, magicSource(null), 0.3, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.POISON, 600, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600, 1));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 600, 2));
                }
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.5, 0)).a(0.35f).b(20).colors(GARDEN_GREEN, POISON_PURPLE).life(20).send(level());
            sound(GWSounds.HEAL, 2f, 0.9f);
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
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            for (int i = 0; i < 10; i++) {
                Vec3 p = position().add(0, 1.5, 0).add(d.scale(i * 1.2 + random.nextDouble() * 0.5));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(3)).a(0.15f).b(2).colors(SIKERA_RED, POISON_PURPLE).life(8).variant(2).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.5, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 1.8)) {
                if (strike(e, magicPower() * 3.0f, magicSource(null), 1.2, true)) {
                    // Deadly poison - bypasses resistance
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 400, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.POISON, 400, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 3));
                }
            }
            Vfx.of(VfxKind.BURST, tg.position().add(0, tg.getBbHeight() * 0.5, 0)).a(0.3f).b(15).colors(SIKERA_RED, POISON_PURPLE).life(15).send(level());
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
            poisonClouds = Math.min(10, poisonClouds + 3);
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
        return attackDamage() * (gardensActive ? 1.8f : 1.5f);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Garden particles
        if (gardensActive && tickCount % 25 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 5, 1.5 + random.nextDouble() * 3, (random.nextDouble() - 0.5) * 5))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.2, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(GARDEN_GREEN, POISON_PURPLE).life(25).send(level());
        }
        // Passive poison
        if (tickCount % 60 == 0 && gardensActive) {
            for (LivingEntity e : enemiesNear(position(), 20)) {
                if (strike(e, magicPower() * 0.3f, magicSource(null), 0.1, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 1));
                }
            }
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (!gardensActive && ready(hangingGardens) && random.nextInt(150) == 0) return hangingGardens;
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
            gardensActive = true;
            sound(GWSounds.HOLY_CHOIR, 1.3f, 0.73f);
            for (int i = 0; i < 9; i++) {
                double angle = i * Math.PI * 2 / 9;
                Vec3 mist = actionOrigin.add(Math.cos(angle) * 7, 0.22, Math.sin(angle) * 7);
                Vfx.of(VfxKind.CLOUD, mist).a(2.75f).colors(POISON_PURPLE, GARDEN_GREEN).life(78).send(level());
            }
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 95, 1));
        }
        if (tick == 48) {
            Vec3 mark = target != null && target.isAlive() && target.distanceToSqr(actionOrigin) < 12 * 12
                    ? target.position() : actionOrigin.add(forward().scale(5));
            artilleryMark = groundAt(mark.x, mark.z, mark.y);
            Vfx.of(VfxKind.CIRCLE, artilleryMark.add(0, 0.08, 0)).a(5).b(3).d(12)
                    .colors(0xFF7C53EF, 0xFFD0B0FF).life(19).variant(Vfx.TEX_RUNE).send(level());
        }
        if (tick == 57) {
            Vec3 focus = actionOrigin.add(0, 8.2, 0);
            Vfx.of(VfxKind.BEAM, focus).dir(artilleryMark.subtract(focus)).a(1.8f).b(8).c(4)
                    .colors(0xFF6940DF, 0xFFE3C8FF).life(16).range(115).send(level());
            Vfx.of(VfxKind.RUPTURE, artilleryMark).dir(new Vec3(0, 1, 0)).a(5.3f).b(7)
                    .colors(0xFF9069F0, 0xFFF0DBFF).life(28).send(level());
            Vfx.shockwave(level(), artilleryMark, 8.0f, 0xFF9672F5, 23, true);
            Vfx.burst(level(), artilleryMark.add(0, 0.5, 0), Vfx.P_SHARD, 42, 0.48f, 0.54f, 0xFFC59AF4, 23);
            sound(GWSounds.NP_RELEASE, 2.12f, 0.78f);
            for (LivingEntity enemy : enemiesNear(artilleryMark, 5.2)) {
                if (strike(enemy, magicPower() * 3.2f, npSource(), 0.72, true)) {
                    enemy.addEffect(new MobEffectInstance(MobEffects.POISON, 122, 1));
                }
            }
        }
        if (tick < 33 || tick > 109 || (tick - 33) % 16 != 0) return;
        for (LivingEntity enemy : enemiesNear(actionOrigin, 11)) {
            enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 34, 0));
        }
    }
}
