package com.grailwar.entity.servant.fake;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.core.ServantType;
import com.grailwar.entity.servant.ServantAction;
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
 * Enkidu - Lancer/Berserker (False).
 * Enuma Elish, Age of Babylon, Presence Detection.
 * Gilgamesh's only friend, clay puppet of the gods.
 */
public class EnkiduEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int CLAY_GREEN = 0xFFA87850, CLAY_GOLD = 0xFFFFC848, ENUMA_GREEN = 0xFF2E8B57, DIVINE_GOLD = 0xFFFFD700;

    private int combo;
    private int comboTimer;
    private boolean enumaActive = false;

    private final ServantAction atk1 = act("attack1", 10).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.1f, 1.2f);
        if (t == 3) swing(3.5, 80, 1.1f, 0.55, new Vec3(0.6, 0, 0.3), new Vec3(0, 0, 1), 120, 1.0f, CLAY_GREEN, CLAY_GOLD);
    });
    private final ServantAction atk2 = act("attack2", 10).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.1f, 1.3f);
        if (t == 3) swing(3.5, 80, 1.1f, 0.55, new Vec3(-0.6, 0, 0.3), new Vec3(0, 0.1, 1), 110, 1.0f, CLAY_GREEN, CLAY_GOLD);
    });
    private final ServantAction atk3 = act("attack3", 14).rooted().cooldown(6).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1.1f);
        if (t == 5) {
            Vec3 c = local(0, 0, 4.0);
            VfxMath.slash(position().add(0, 1.5, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 160, 3.5f, CLAY_GREEN, ENUMA_GREEN, 12).send(level());
            slam(c, 3.5, 1.7f, 1.2, CLAY_GREEN, 0.55f);
            sound(GWSounds.SLAM, 0.9f, 1.2f);
        }
    });

    /** Age of Babylon: Clay manipulation, creates weapons from earth. */
    private final ServantAction ageOfBabylon = act("skill1", 22).rooted().cooldown(100).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.enkidu.age_of_babylon");
            sound(GWSounds.MAGIC_CAST, 1.3f, 1.1f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(7f).b(4).color(CLAY_GREEN).life(20).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 11 && tg != null) {
            sound(GWSounds.LASER, 1.5f, 1.2f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            for (int i = 0; i < 15; i++) {
                Vec3 p = position().add(0, 1.5, 0).add(d.scale(i * 1.0 + random.nextDouble() * 0.5));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(3)).a(0.15f).b(2).colors(CLAY_GREEN, CLAY_GOLD).life(8).variant(1).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.5, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 1.8)) {
                if (strike(e, magicPower() * 2.0f, magicSource(null), 0.7, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 300, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 300, 2));
                }
            }
        }
    });

    /** Presence Detection: Perfect awareness, cannot be ambushed. */
    private final ServantAction presenceDetection = act("skill2", 18).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.enkidu.presence");
            sound(GWSounds.MAGIC_CAST, 1.5f, 1.1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(8f).b(2).d(12).colors(ENUMA_GREEN, CLAY_GOLD).life(18).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 9) {
            addEffect(new MobEffectInstance(MobEffects.GLOWING, 500, 0));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 500, 1));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 500, 1));
            addEffect(new MobEffectInstance(MobEffects.LUCK, 500, 2));
            // Reveal all enemies
            for (LivingEntity e : enemiesNear(position(), 30)) {
                e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 500, 0));
                e.removeEffect(MobEffects.INVISIBILITY);
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.5, 0)).a(0.25f).b(12).colors(ENUMA_GREEN, CLAY_GOLD).life(12).send(level());
            sound(GWSounds.BUFF, 1.4f, 1.2f);
        }
    });

    /** Transfiguration: Shapeshifts body for combat adaptation. */
    private final ServantAction transfiguration = act("skill3", 25).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.enkidu.transfiguration");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.8f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(8f).color(0x40A87850).life(80).follow(this).send(level());
        }
        if (t == 12) {
            int form = random.nextInt(3);
            switch (form) {
                case 0 -> { // Weapons
                    addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 500, 3));
                    speak("grailwar.speech.enkidu.form_weapon");
                }
                case 1 -> { // Shield
                    addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 500, 3));
                    addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 500, 2));
                    speak("grailwar.speech.enkidu.form_shield");
                }
                case 2 -> { // Wings
                    addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 500, 3));
                    addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 500, 2));
                    speak("grailwar.speech.enkidu.form_wings");
                }
            }
            heal(getMaxHealth() * 0.25f);
            Vfx.of(VfxKind.BURST, position().add(0, 1.5, 0)).a(0.3f).b(15).colors(CLAY_GREEN, DIVINE_GOLD).life(15).send(level());
            sound(GWSounds.BUFF, 1.5f, 1.1f);
        }
    });

    /** Enuma Elish: The chain that binds the heavens, anti-purge. */
    private final ServantAction np = act("np", 120).rooted().cinematic().onTick(this::npTick);

    public EnkiduEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.ENKIDU;
    }

    protected float magicPower() {
        return attackDamage() * (enumaActive ? 2.0f : 1.5f);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Clay particles
        if (tickCount % 30 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.5 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.1, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(CLAY_GREEN, CLAY_GOLD).life(20).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 18 && ready(ageOfBabylon) && random.nextInt(80) == 0) return ageOfBabylon;
        if (dist < 20 && ready(presenceDetection) && random.nextInt(150) == 0) return presenceDetection;
        if (dist < 14 && ready(transfiguration) && random.nextInt(120) == 0) return transfiguration;
        if (dist <= 4.0 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 30;
            int c = combo++ % 3;
            return c == 0 ? atk1 : c == 1 ? atk2 : atk3;
        }
        return null;
    }

    @Override
    protected ServantAction noblePhantasm(@Nullable LivingEntity target) {
        enumaActive = true;
        return np;
    }

    @Override
    protected float npManaCost() {
        return 100;
    }

    private void npTick(int t, @Nullable LivingEntity tg) {
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.enkidu", ENUMA_GREEN, DIVINE_GOLD, 120);
            speak("grailwar.speech.enkidu.np1");
            sound(GWSounds.NP_CHARGE, 3f, 0.5f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(16f).b(4).d(20).colors(ENUMA_GREEN, CLAY_GOLD).life(110).variant(Vfx.TEX_SUMMON).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(20f).color(0x302E8B57).life(200).follow(this).send(level());
        }
        if (t == 25) speak("grailwar.speech.enkidu.np2");
        if (t == 28) {
            sound(GWSounds.LASER, 3f, 0.6f);
            sound(GWSounds.EXPLOSION, 2f, 0.7f);
            Vfx.of(VfxKind.PILLAR, position()).a(4f).b(70).colors(ENUMA_GREEN, DIVINE_GOLD).life(100).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(25).b(1).color(ENUMA_GREEN).life(50).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.5, 0), 1.8f, 128, ENUMA_GREEN, 70);
            Vfx.shake(level(), position(), 2.5f, 128, 70);
            // Enuma Elish - chains of heaven
            if (tg != null) {
                Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
                for (int i = 0; i < 40; i++) {
                    Vec3 p = position().add(0, 1.5, 0).add(d.scale(i * 2.5));
                    Vfx.of(VfxKind.BEAM, p).dir(d.scale(6)).a(0.3f).b(4).colors(ENUMA_GREEN, DIVINE_GOLD).life(8).variant(1).send(level());
                }
                for (LivingEntity e : enemiesInCapsule(position().add(0, 1.5, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0).add(d.scale(100)), 3.5)) {
                    if (strike(e, magicPower() * 4.5f, npSource(), 2.5, true)) {
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 600, 4));
                        e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 600, 4));
                        e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 200, 2));
                    }
                }
            }
            // Divine chains bind all
            for (LivingEntity e : enemiesNear(position(), 25)) {
                if (strike(e, magicPower() * 3.0f, npSource(), 1.5, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 400, 3));
                }
            }
        }
        if (t >= 40 && t <= 110 && t % 5 == 0) {
            for (LivingEntity e : enemiesNear(position(), 28)) {
                if (strike(e, magicPower() * 2.0f, npSource(), 0.8, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 100, 1));
                }
            }
        }
    }
}