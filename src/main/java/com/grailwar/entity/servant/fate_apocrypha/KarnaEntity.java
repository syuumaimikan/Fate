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
 * Karna - Lancer/Archer of Red.
 * Vasavi Shakti, Kavacha and Kundala, Brahmastra.
 * Son of Surya, armor of the sun, spear of light.
 */
public class KarnaEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int SUN_GOLD = 0xFFFFD700, SUN_ORANGE = 0xFFFF8C00, KAVACHA_GOLD = 0xFFDAA520, DIVINE_RED = 0xFFDC143C;

    private int combo;
    private int comboTimer;
    private boolean armorActive = true;

    private final ServantAction atk1 = act("attack1", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 0.9f, 1.1f);
        if (t == 4) swing(3.8, 85, 1.2f, 0.6, new Vec3(0.7, 0, 0.4), new Vec3(0, 0, 1), 130, 1.1f, SUN_GOLD, KAVACHA_GOLD);
    });
    private final ServantAction atk2 = act("attack2", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 0.9f, 1.2f);
        if (t == 4) swing(3.8, 85, 1.2f, 0.6, new Vec3(-0.7, 0, 0.4), new Vec3(0, 0.1, 1), 120, 1.0f, SUN_GOLD, KAVACHA_GOLD);
    });
    private final ServantAction atk3 = act("attack3", 18).rooted().cooldown(8).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1f);
        if (t == 7) {
            Vec3 c = local(0, 0, 4.0);
            VfxMath.slash(position().add(0, 1.6, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 180, 3.8f, SUN_GOLD, DIVINE_RED, 14).send(level());
            slam(c, 3.8, 2.0f, 1.4, SUN_GOLD, 0.6f);
            sound(GWSounds.SLAM, 0.8f, 1.2f);
        }
    });

    /** Kavacha and Kundala: Invincible armor that reduces all damage. */
    private final ServantAction kavachaKundala = act("skill1", 20).rooted().cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.karna.kavacha");
            sound(GWSounds.SHIELD, 1.5f, 0.9f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(6f).color(0x40DAA520).life(60).follow(this).send(level());
        }
        if (t == 10) {
            armorActive = true;
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 3));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 2));
            addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 0));
            Vfx.of(VfxKind.BURST, position().add(0, 1.6, 0)).a(0.3f).b(18).colors(KAVACHA_GOLD, SUN_GOLD).life(18).send(level());
            sound(GWSounds.BUFF, 1.4f, 1f);
        }
    });

    /** Brahmastra: Divine bow that fires sun arrows. */
    private final ServantAction brahmastra = act("skill2", 28).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.karna.brahmastra");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.8f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.8, 0)).a(7f).b(4).color(SUN_GOLD).life(25).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 14 && tg != null) {
            sound(GWSounds.SHOOT, 2f, 1.2f);
            sound(GWSounds.LASER, 1.8f, 1f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.8, 0)).normalize();
            for (int i = 0; i < 10; i++) {
                Vec3 p = position().add(0, 1.8, 0).add(d.scale(i * 2.0));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(5)).a(0.25f).b(3).colors(SUN_GOLD, SUN_ORANGE).life(8).variant(1).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.8, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 2.5)) {
                if (strike(e, magicPower() * 3.0f, magicSource(null), 1.5, true)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 1.0, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 300, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 1));
                }
            }
            Vfx.of(VfxKind.BURST, tg.position().add(0, tg.getBbHeight() * 0.5, 0)).a(0.3f).b(15).colors(SUN_GOLD, DIVINE_RED).life(15).send(level());
            Vfx.shake(level(), position(), 1.2f, 80, 25);
        }
    });

    /** Discernment of the Poor: Sees through all deceptions. */
    private final ServantAction discernment = act("skill3", 18).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.karna.discernment");
            sound(GWSounds.MAGIC_CAST, 1.3f, 1.1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(8f).b(2).d(12).colors(SUN_GOLD, SUN_ORANGE).life(20).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 9) {
            addEffect(new MobEffectInstance(MobEffects.GLOWING, 400, 0)); // True sight
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 1));
            // Reveal all invisible enemies
            for (LivingEntity e : enemiesNear(position(), 20)) {
                e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 400, 0));
                e.removeEffect(MobEffects.INVISIBILITY);
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.6, 0)).a(0.25f).b(15).colors(SUN_GOLD, KAVACHA_GOLD).life(15).send(level());
            sound(GWSounds.BUFF, 1.3f, 1.1f);
        }
    });

    /** Vasavi Shakti: The spear of Indra, anti-divine one-shot. */
    private final ServantAction np = act("np", 130).rooted().cinematic().onTick(this::npTick);

    public KarnaEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.KARNA;
    }

    protected float magicPower() {
        return attackDamage() * (armorActive ? 1.3f : 1.6f);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Sun particles
        if (tickCount % 25 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.6 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.2, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(SUN_GOLD, SUN_ORANGE).life(20).send(level());
        }
        // Armor passive regen
        if (armorActive && tickCount % 100 == 0 && getHealth() < getMaxHealth()) heal(5.0f);
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (!armorActive && ready(kavachaKundala) && random.nextInt(120) == 0) return kavachaKundala;
        if (dist < 20 && ready(brahmastra) && random.nextInt(80) == 0) return brahmastra;
        if (dist < 15 && ready(discernment) && random.nextInt(150) == 0) return discernment;
        if (dist <= 4.2 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 35;
            int c = combo++ % 3;
            return c == 0 ? atk1 : c == 1 ? atk2 : atk3;
        }
        return null;
    }

    @Override
    protected ServantAction noblePhantasm(@Nullable LivingEntity target) {
        armorActive = false; // Vasavi Shakti consumes armor
        return np;
    }

    @Override
    protected float npManaCost() {
        return 100;
    }

    private void npTick(int t, @Nullable LivingEntity tg) {
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.karna", SUN_GOLD, DIVINE_RED, 130);
            speak("grailwar.speech.karna.np1");
            sound(GWSounds.NP_CHARGE, 3f, 0.5f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(18f).b(4).d(22).colors(SUN_GOLD, SUN_ORANGE).life(120).variant(Vfx.TEX_SUMMON).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(22f).color(0x30FFD700).life(200).follow(this).send(level());
        }
        if (t == 30) speak("grailwar.speech.karna.np2");
        if (t == 35) {
            sound(GWSounds.LASER, 3f, 0.6f);
            sound(GWSounds.EXPLOSION, 2.5f, 0.7f);
            Vfx.of(VfxKind.PILLAR, position()).a(5f).b(80).colors(SUN_GOLD, DIVINE_RED).life(100).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(30).b(1).color(SUN_GOLD).life(50).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.8, 0), 2.0f, 256, SUN_GOLD, 80);
            Vfx.shake(level(), position(), 3.0f, 256, 80);
            // Vasavi Shakti - one shot spear
            if (tg != null) {
                Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.8, 0)).normalize();
                for (int i = 0; i < 50; i++) {
                    Vec3 p = position().add(0, 1.8, 0).add(d.scale(i * 2.5));
                    Vfx.of(VfxKind.BEAM, p).dir(d.scale(8)).a(0.4f).b(5).colors(SUN_GOLD, DIVINE_RED).life(10).variant(1).send(level());
                }
                for (LivingEntity e : enemiesInCapsule(position().add(0, 1.8, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0).add(d.scale(125)), 4.0)) {
                    if (strike(e, magicPower() * 8.0f, npSource(), 4.0, true)) {
                        e.setDeltaMovement(e.getDeltaMovement().add(0, 2.5, 0));
                        e.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 0));
                        e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600, 3));
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 600, 4));
                    }
                }
            }
            // Explosion
            for (LivingEntity e : enemiesNear(position(), 30)) {
                if (strike(e, magicPower() * 4.0f, npSource(), 2.0, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 300, 0));
                }
            }
        }
        if (t >= 50 && t <= 120 && t % 7 == 0) {
            for (LivingEntity e : enemiesNear(position(), 35)) {
                if (strike(e, magicPower() * 2.5f, npSource(), 1.0, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 100, 0));
                }
            }
        }
    }
}