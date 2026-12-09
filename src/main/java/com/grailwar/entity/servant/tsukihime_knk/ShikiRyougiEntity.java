package com.grailwar.entity.servant.tsukihime_knk;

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
 * Shiki Ryougi (Saber) - Saber/Void Shiki.
 * Mystic Eyes of Death Perception (Void), Boundary of Emptiness.
 * Third personality "Void Shiki" - connected to the Root.
 */
public class ShikiRyougiEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int VOID_WHITE = 0xFFFFFFFF, VOID_BLACK = 0xFF0A0A0A, ROOT_BLUE = 0xFF0000FF, EMPTINESS_PURPLE = 0xFF4A004A;

    private int combo;
    private int comboTimer;
    private boolean voidMode = false;

    private final ServantAction atk1 = act("attack1", 8).rooted().cooldown(1).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.2f, 1.3f);
        if (t == 2) swing(3.0, 70, 1.1f, 0.45, new Vec3(0.5, 0, 0.3), new Vec3(0, 0, 1), 110, 1.0f, VOID_WHITE, ROOT_BLUE);
    });
    private final ServantAction atk2 = act("attack2", 8).rooted().cooldown(1).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.2f, 1.4f);
        if (t == 2) swing(3.0, 70, 1.1f, 0.45, new Vec3(-0.5, 0, 0.3), new Vec3(0, 0.1, 1), 100, 1.0f, VOID_WHITE, ROOT_BLUE);
    });
    private final ServantAction atk3 = act("attack3", 12).rooted().cooldown(4).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1.1f, 1.1f);
        if (t == 4) {
            Vec3 c = local(0, 0, 3.5);
            VfxMath.slash(position().add(0, 1.3, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 160, 3.0f, VOID_WHITE, EMPTINESS_PURPLE, 12).send(level());
            slam(c, 3.0, 1.6f, 1.2, VOID_WHITE, 0.5f);
            sound(GWSounds.SLAM, 0.8f, 1.2f);
        }
    });

    /** Boundary of Emptiness: Cuts through space itself. */
    private final ServantAction boundaryOfEmptiness = act("skill1", 22).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.shiki_ryougi.boundary");
            sound(GWSounds.MAGIC_CAST, 1.5f, 1f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(6f).b(4).color(VOID_BLACK).life(20).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 11 && tg != null) {
            sound(GWSounds.RUPTURE, 2f, 1.2f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            // Cut space itself - ignores blocks and defenses
            for (int i = 0; i < 12; i++) {
                Vec3 p = position().add(0, 1.5, 0).add(d.scale(i * 1.2));
                Vfx.of(VfxKind.SLASH, p).dir(d).a(0.15f).b(2).colors(VOID_WHITE, VOID_BLACK).life(8).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.5, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 1.5)) {
                if (strike(e, magicPower() * 3.0f, magicSource(null), 1.5, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 2));
                    // Cut through invulnerability
                    e.removeEffect(MobEffects.DAMAGE_RESISTANCE);
                }
            }
        }
    });

    /** Mystic Eyes of Death Perception (Void): Sees the end of all things. */
    private final ServantAction voidEyes = act("skill2", 25).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.shiki_ryougi.void_eyes");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.8f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(10f).b(2).d(14).colors(ROOT_BLUE, VOID_WHITE).life(25).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 12) {
            voidMode = true;
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 4));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 3));
            addEffect(new MobEffectInstance(MobEffects.GLOWING, 400, 0));
            Vfx.of(VfxKind.BURST, position().add(0, 1.3, 0)).a(0.35f).b(20).colors(ROOT_BLUE, VOID_WHITE).life(20).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(12).b(1).color(ROOT_BLUE).life(25).send(level());
            sound(GWSounds.BUFF, 1.5f, 1.2f);
            speak("grailwar.speech.shiki_ryougi.void_active");
        }
    });

    /** Third Personality Awakening: Void Shiki takes over. */
    private final ServantAction thirdPersonality = act("skill3", 30).rooted().cooldown(300).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.shiki_ryougi.third");
            sound(GWSounds.HOLY_CHOIR, 1.8f, 0.9f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(8f).color(0x404A004A).life(100).follow(this).send(level());
        }
        if (t == 15) {
            heal(getMaxHealth() * 0.5f);
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 500, 3));
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 500, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 500, 2));
            voidMode = true;
            Vfx.of(VfxKind.PILLAR, position()).a(3f).b(50).colors(EMPTINESS_PURPLE, VOID_WHITE).life(60).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(20).b(1).color(EMPTINESS_PURPLE).life(35).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.3, 0), 1.5f, 128, EMPTINESS_PURPLE, 50);
            sound(GWSounds.EXPLOSION, 1.8f, 0.8f);
            speak("grailwar.speech.shiki_ryougi.void_shiki");
        }
    });

    /** Void Shiki - Root Connection: Cuts the very concept of existence. */
    private final ServantAction np = act("np", 110).rooted().cinematic().onTick(this::npTick);

    public ShikiRyougiEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.SHIKI_RYOUGI;
    }

    protected float magicPower() {
        return attackDamage() * (voidMode ? 2.5f : 1.6f);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Void particles
        if (tickCount % 25 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.3 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.1, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(VOID_WHITE, VOID_BLACK).life(20).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 14 && ready(boundaryOfEmptiness) && random.nextInt(80) == 0) return boundaryOfEmptiness;
        if (!voidMode && dist < 16 && ready(voidEyes) && random.nextInt(120) == 0) return voidEyes;
        if (!voidMode && dist < 12 && ready(thirdPersonality) && (getHealth() < getMaxHealth() * 0.5f || random.nextInt(200) == 0)) return thirdPersonality;
        if (dist <= 3.5 && cooldowns.getInt("melee") <= 0) {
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
            Vfx.npTitle(level(), position(), "grailwar.np.shiki_ryougi", VOID_WHITE, ROOT_BLUE, 110);
            speak("grailwar.speech.shiki_ryougi.np1");
            sound(GWSounds.NP_CHARGE, 2.5f, 0.6f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(16f).b(3).d(18).colors(VOID_WHITE, VOID_BLACK).life(100).variant(Vfx.TEX_SUMMON).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(20f).color(0x300A0A0A).life(200).follow(this).send(level());
        }
        if (t == 22) speak("grailwar.speech.shiki_ryougi.np2");
        if (t == 25) {
            sound(GWSounds.RUPTURE, 3f, 0.7f);
            sound(GWSounds.HOLY_CHOIR, 2f, 1f);
            Vfx.of(VfxKind.PILLAR, position()).a(4f).b(60).colors(VOID_WHITE, VOID_BLACK).life(80).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(22).b(1).color(ROOT_BLUE).life(40).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.3, 0), 1.7f, 128, VOID_WHITE, 60);
            Vfx.shake(level(), position(), 2.5f, 128, 60);
            // Void cuts everything
            for (LivingEntity e : enemiesNear(position(), 22)) {
                Vec3 d = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.3, 0)).normalize();
                for (int i = 0; i < 15; i++) {
                    Vec3 p = position().add(0, 1.3, 0).add(d.scale(i * 1.0));
                    Vfx.of(VfxKind.SLASH, p).dir(d).a(0.15f).b(2).colors(VOID_WHITE, ROOT_BLUE).life(8).send(level());
                }
                if (strike(e, magicPower() * 5.0f, npSource(), 3.0, true)) {
                    // Conceptual death - bypasses all defenses
                    e.removeEffect(MobEffects.DAMAGE_RESISTANCE);
                    e.removeEffect(MobEffects.DAMAGE_RESISTANCE);
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 600, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 600, 4));
                }
            }
        }
        if (t >= 35 && t <= 100 && t % 5 == 0) {
            for (LivingEntity e : enemiesNear(position(), 25)) {
                if (strike(e, magicPower() * 2.5f, npSource(), 1.2, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
                }
            }
        }
    }
}