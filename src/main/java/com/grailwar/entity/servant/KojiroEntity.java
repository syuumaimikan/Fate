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
    private final ServantAction np = act("np", 46).rooted().cinematic().clash(18, 5, TSUBAME_WHITE).clash(18, 5, 0xFFD1DBFF).onTick(this::npTick);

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

    private void npTick(int tick, @Nullable LivingEntity target) {
        if (tick == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.kojiro", TSUBAME_WHITE, SWORD_BLUE, 43);
            speak("grailwar.speech.kojiro.np1");
        }
        if (tick == 15) speak("grailwar.speech.kojiro.np2");
        if (tick != 18) return;
        Vec3 center = local(0, 1.27, 2.3);
        Vfx.slash(level(), center, dirLocal(0, 1, 0), 3.6f, 150, 14, SWORD_BLUE, TSUBAME_WHITE, 9);
        Vfx.slash(level(), center, dirLocal(-0.77, 0.63, 0), 3.45f, 145, 132, SWORD_BLUE, TSUBAME_WHITE, 9);
        Vfx.slash(level(), center, dirLocal(0.77, 0.63, 0), 3.45f, 145, -108, SWORD_BLUE, TSUBAME_WHITE, 9);
        sound(GWSounds.SWING_HEAVY, 1.6f, 1.53f);
        for (LivingEntity foe : enemiesInArc(5.0, 65, 2.4)) {
            if (strike(foe, attackDamage() * 5.45f, physicalSource(), 0.44, true)) hitSpark(foe, TSUBAME_WHITE);
        }
    }
}
