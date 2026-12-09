package com.grailwar.entity.servant;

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
 * Sasaki Kojiro - Assassin/Saber.
 * Tsubame Gaeshi, Vitrification, Mind's Eye (False).
 * Technique that reaches the realm of True Magic.
 */
public class KojiroEntity extends ServantEntity {
    public static final int SWORD_BLUE = 0xFF3C4A7A, SWORD_WHITE = 0xFFDCE6FF, TSUBAME_WHITE = 0xFFFFFFFF, MIND_EYE_BLUE = 0xFF4682B4;

    private int combo;
    private int comboTimer;
    private boolean vitrificationActive = false;

    private final ServantAction atk1 = act("attack1", 6).rooted().cooldown(1).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.3f, 1.4f);
        if (t == 2) swing(3.0, 70, 1.1f, 0.4, new Vec3(0.5, 0, 0.3), new Vec3(0, 0, 1), 110, 1.0f, SWORD_BLUE, SWORD_WHITE);
    });
    private final ServantAction atk2 = act("attack2", 6).rooted().cooldown(1).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.3f, 1.5f);
        if (t == 2) swing(3.0, 70, 1.1f, 0.4, new Vec3(-0.5, 0, 0.3), new Vec3(0, 0.1, 1), 100, 1.0f, SWORD_BLUE, SWORD_WHITE);
    });
    private final ServantAction atk3 = act("attack3", 10).rooted().cooldown(3).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1.2f, 1.2f);
        if (t == 3) {
            Vec3 c = local(0, 0, 3.5);
            VfxMath.slash(position().add(0, 1.3, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 150, 3.0f, SWORD_BLUE, TSUBAME_WHITE, 12).send(level());
            slam(c, 3.0, 1.5f, 1.1, SWORD_BLUE, 0.5f);
            sound(GWSounds.SLAM, 0.9f, 1.3f);
        }
    });

    /** Vitrification: Mental calm, perfect defense and counter. */
    private final ServantAction vitrificationAction = act("skill1", 18).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.kojiro.vitrification");
            sound(GWSounds.MAGIC_CAST, 1.3f, 1.1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(6f).b(2).d(10).colors(SWORD_BLUE, MIND_EYE_BLUE).life(18).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 9) {
            this.vitrificationActive = true;
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 3));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 2));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 2));
            addEffect(new MobEffectInstance(MobEffects.GLOWING, 400, 0));
            Vfx.of(VfxKind.BURST, position().add(0, 1.3, 0)).a(0.25f).b(12).colors(SWORD_BLUE, SWORD_WHITE).life(12).send(level());
            sound(GWSounds.BUFF, 1.4f, 1.2f);
            speak("grailwar.speech.kojiro.vitrification_active");
        }
    });

    /** Mind's Eye (False): Battle intuition, predicts attacks. */
    private final ServantAction mindsEye = act("skill2", 16).rooted().cooldown(100).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.kojiro.minds_eye");
            sound(GWSounds.MAGIC_CAST, 1.5f, 1.1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(5f).b(2).d(8).colors(MIND_EYE_BLUE, SWORD_WHITE).life(16).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 8) {
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 3));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 1));
            addEffect(new MobEffectInstance(MobEffects.LUCK, 300, 2));
            // Mark nearby enemies
            for (LivingEntity e : enemiesNear(position(), 15)) {
                e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 300, 0));
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.3, 0)).a(0.2f).b(10).colors(MIND_EYE_BLUE, SWORD_WHITE).life(10).send(level());
            sound(GWSounds.BUFF, 1.3f, 1.3f);
        }
    });

    /** Tsubame Gaeshi: The technique that rivals True Magic - simultaneous three strikes. */
    private final ServantAction np = act("np", 80).rooted().cinematic().onTick(this::npTick);

    public KojiroEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.KOJIRO;
    }

    protected float magicPower() {
        return attackDamage() * (vitrificationActive ? 1.8f : 1.4f);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Sword particles
        if (tickCount % 25 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.3 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.1, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(SWORD_BLUE, SWORD_WHITE).life(20).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (!vitrificationActive && ready(vitrificationAction) && random.nextInt(100) == 0) return vitrificationAction;
        if (dist < 14 && ready(mindsEye) && random.nextInt(80) == 0) return mindsEye;
        if (dist <= 3.5 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 20;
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
            Vfx.npTitle(level(), position(), "grailwar.np.kojiro", TSUBAME_WHITE, SWORD_BLUE, 80);
            speak("grailwar.speech.kojiro.np1");
            sound(GWSounds.NP_CHARGE, 2.5f, 0.7f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(12f).b(3).d(15).colors(TSUBAME_WHITE, SWORD_BLUE).life(70).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 15) speak("grailwar.speech.kojiro.np2");
        if (t == 18) {
            sound(GWSounds.SWING_HEAVY, 2f, 1.5f);
            sound(GWSounds.SLAM, 2f, 1.3f);
            Vfx.of(VfxKind.PILLAR, position()).a(2f).b(30).colors(TSUBAME_WHITE, SWORD_BLUE).life(40).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(15).b(1).color(TSUBAME_WHITE).life(25).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.3, 0), 1.2f, 128, TSUBAME_WHITE, 35);
            Vfx.shake(level(), position(), 1.8f, 128, 35);
            // Tsubame Gaeshi - three simultaneous strikes from different angles
            if (tg != null) {
                Vec3[] angles = {
                    forward(),
                    new Vec3(forward().x + 0.3, forward().y, forward().z + 0.3).normalize(),
                    new Vec3(forward().x - 0.3, forward().y, forward().z - 0.3).normalize()
                };
                for (Vec3 d : angles) {
                    for (int i = 0; i < 8; i++) {
                        Vec3 p = position().add(0, 1.3, 0).add(d.scale(i * 1.0));
                        Vfx.of(VfxKind.SLASH, p).dir(d).a(0.2f).b(2).colors(TSUBAME_WHITE, SWORD_BLUE).life(8).send(level());
                    }
                }
                for (LivingEntity e : enemiesInCapsule(position().add(0, 1.3, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 3.0)) {
                    // Three simultaneous strikes
                    for (int strike = 0; strike < 3; strike++) {
                        if (strike(e, attackDamage() * 2.5f, physicalSource(), 1.0, true)) {
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 2));
                        }
                    }
                }
            }
        }
        if (t >= 25 && t <= 70 && t % 4 == 0) {
            for (LivingEntity e : enemiesNear(position(), 18)) {
                if (strike(e, attackDamage() * 2.0f, physicalSource(), 0.8, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
                }
            }
        }
    }
}