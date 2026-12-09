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

    private void npTick(int t, @Nullable LivingEntity tg) {
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.semiramis", POISON_PURPLE, GARDEN_GREEN, 130);
            speak("grailwar.speech.semiramis.np1");
            sound(GWSounds.NP_CHARGE, 2.5f, 0.7f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(18f).b(3).d(22).colors(POISON_PURPLE, GARDEN_GREEN).life(120).variant(Vfx.TEX_SUMMON).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(25f).color(0x302E8B57).life(200).follow(this).send(level());
        }
        if (t == 28) speak("grailwar.speech.semiramis.np2");
        if (t == 30) {
            gardensActive = true;
            sound(GWSounds.LASER, 2.5f, 1f);
            sound(GWSounds.HOLY_CHOIR, 2f, 1f);
            Vfx.of(VfxKind.PILLAR, position()).a(4f).b(70).colors(GARDEN_GREEN, POISON_PURPLE).life(100).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(28).b(1).color(POISON_PURPLE).life(50).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.5, 0), 1.8f, 128, POISON_PURPLE, 70);
            Vfx.shake(level(), position(), 2.5f, 128, 70);
            // Hanging Gardens - massive territory
            for (LivingEntity e : enemiesNear(position(), 30)) {
                if (strike(e, magicPower() * 3.5f, npSource(), 2.0, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.POISON, 800, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 800, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 800, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 800, 3));
                }
            }
            // Ally full heal and massive buff
            for (LivingEntity e : alliesNear(position(), 30)) {
                e.heal(e.getMaxHealth());
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 1200, 2));
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 1200, 2));
                e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 1200, 2));
                e.addEffect(new MobEffectInstance(MobEffects.LUCK, 1200, 2));
                e.removeAllEffects();
            }
            // Poison cloud pillars
            for (int i = 0; i < 15; i++) {
                double ang = i * Math.PI * 2 / 15;
                double r = 10 + random.nextDouble() * 20;
                Vec3 p = position().add(Math.cos(ang) * r, 1, Math.sin(ang) * r);
                Vfx.of(VfxKind.DOME, p).a(5f).colors(POISON_PURPLE, GARDEN_GREEN).life(300).send(level());
            }
        }
        if (t >= 40 && t <= 120 && t % 6 == 0) {
            for (LivingEntity e : enemiesNear(position(), 35)) {
                if (strike(e, magicPower() * 2.0f, npSource(), 1.0, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 1));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1));
                }
            }
        }
    }
}