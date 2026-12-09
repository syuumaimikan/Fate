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
 * Cu Chulainn - Lancer.
 * Gae Bolg, Protection from Arrows, Battle Continuation, Rune Magic.
 * Irish hero, spear that pierces the heart.
 */
public class CuChulainnEntity extends ServantEntity {
    public static final int SPEAR_BLUE = 0xFF1D3A8A, SPEAR_RED = 0xFFD62E2E, RUNE_GREEN = 0xFF2E8B57, GAE_BOLG_RED = 0xFFDC143C;

    private int combo;
    private int comboTimer;
    private boolean gaeBolgReady = true;

    private final ServantAction atk1 = act("attack1", 8).rooted().cooldown(1).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.2f, 1.2f);
        if (t == 2) swing(3.5, 80, 1.1f, 0.5, new Vec3(0.6, 0, 0.3), new Vec3(0, 0, 1), 120, 1.0f, SPEAR_BLUE, SPEAR_RED);
    });
    private final ServantAction atk2 = act("attack2", 8).rooted().cooldown(1).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.2f, 1.3f);
        if (t == 2) swing(3.5, 80, 1.1f, 0.5, new Vec3(-0.6, 0, 0.3), new Vec3(0, 0.1, 1), 110, 1.0f, SPEAR_BLUE, SPEAR_RED);
    });
    private final ServantAction atk3 = act("attack3", 12).rooted().cooldown(4).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1.1f);
        if (t == 4) {
            Vec3 c = local(0, 0, 4.0);
            VfxMath.slash(position().add(0, 1.4, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 160, 3.5f, SPEAR_BLUE, GAE_BOLG_RED, 12).send(level());
            slam(c, 3.5, 1.7f, 1.3, SPEAR_BLUE, 0.55f);
            sound(GWSounds.SLAM, 0.8f, 1.2f);
        }
    });

    /** Protection from Arrows: Avoids all ranged attacks. */
    private final ServantAction protectionFromArrows = act("skill1", 15).rooted().cooldown(100).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.cu.protection");
            sound(GWSounds.SHIELD, 1.3f, 1.1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(5f).b(2).d(8).colors(SPEAR_BLUE, RUNE_GREEN).life(15).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 7) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 2));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 4));
            Vfx.of(VfxKind.BURST, position().add(0, 1.4, 0)).a(0.25f).b(12).colors(SPEAR_BLUE, RUNE_GREEN).life(12).send(level());
            sound(GWSounds.BUFF, 1.3f, 1.2f);
        }
    });

    /** Battle Continuation: Survives fatal blows. */
    private final ServantAction battleContinuation = act("skill2", 18).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.cu.continuation");
            sound(GWSounds.BUFF, 1.5f, 1f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(6f).color(0x40D62E2E).life(50).follow(this).send(level());
        }
        if (t == 9) {
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 1));
            addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 4));
            heal(getMaxHealth() * 0.3f);
            Vfx.of(VfxKind.BURST, position().add(0, 1.4, 0)).a(0.3f).b(15).colors(SPEAR_RED, SPEAR_BLUE).life(15).send(level());
            sound(GWSounds.HEAL, 1.5f, 1f);
        }
    });

    /** Rune Magic: Norse runes for various effects. */
    private final ServantAction runeMagic = act("skill3", 22).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.cu.rune");
            sound(GWSounds.MAGIC_CAST, 1.3f, 1.1f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(6f).b(4).color(RUNE_GREEN).life(20).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 11) {
            int rune = random.nextInt(4);
            switch (rune) {
                case 0 -> { // Fehu - wealth/strength
                    addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 2));
                    speak("grailwar.speech.cu.rune_fehu");
                }
                case 1 -> { // Uruz - health/vitality
                    heal(getMaxHealth() * 0.4f);
                    addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 2));
                    speak("grailwar.speech.cu.rune_uruz");
                }
                case 2 -> { // Thurisaz - defense
                    addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 2));
                    addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 2));
                    speak("grailwar.speech.cu.rune_thurisaz");
                }
                case 3 -> { // Ansuz - wisdom/magic
                    addEffect(new MobEffectInstance(MobEffects.LUCK, 400, 2));
                    addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 2));
                    speak("grailwar.speech.cu.rune_ansuz");
                }
            }
            for (LivingEntity e : alliesNear(position(), 10)) {
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 1));
                e.heal(10.0f);
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.4, 0)).a(0.25f).b(15).colors(RUNE_GREEN, SPEAR_BLUE).life(15).send(level());
            sound(GWSounds.BUFF, 1.4f, 1.1f);
        }
    });

    /** Gae Bolg: The spear of piercing death, reverses causality. */
    private final ServantAction np = act("np", 100).rooted().cinematic().onTick(this::npTick);

    public CuChulainnEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.CU_CHULAINN;
    }

    protected float magicPower() {
        return attackDamage() * 1.4f;
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Rune particles
        if (tickCount % 35 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.4 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.1, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(SPEAR_BLUE, RUNE_GREEN).life(20).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 12 && ready(protectionFromArrows) && random.nextInt(100) == 0) return protectionFromArrows;
        if (dist < 10 && ready(battleContinuation) && (getHealth() < getMaxHealth() * 0.5f || random.nextInt(150) == 0)) return battleContinuation;
        if (dist < 14 && ready(runeMagic) && random.nextInt(100) == 0) return runeMagic;
        if (dist <= 4.0 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 25;
            int c = combo++ % 3;
            return c == 0 ? atk1 : c == 1 ? atk2 : atk3;
        }
        return null;
    }

    @Override
    protected ServantAction noblePhantasm(@Nullable LivingEntity target) {
        gaeBolgReady = false;
        return np;
    }

    @Override
    protected float npManaCost() {
        return 100;
    }

    private void npTick(int t, @Nullable LivingEntity tg) {
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.cu_chulainn", GAE_BOLG_RED, SPEAR_BLUE, 100);
            speak("grailwar.speech.cu.np1");
            sound(GWSounds.NP_CHARGE, 2.5f, 0.7f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(12f).b(3).d(15).colors(GAE_BOLG_RED, SPEAR_BLUE).life(90).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 18) speak("grailwar.speech.cu.np2");
        if (t == 20) {
            sound(GWSounds.LASER, 3f, 0.8f);
            sound(GWSounds.RUPTURE, 2f, 1f);
            Vfx.of(VfxKind.PILLAR, position()).a(2f).b(40).colors(GAE_BOLG_RED, SPEAR_RED).life(50).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(18).b(1).color(GAE_BOLG_RED).life(30).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.4, 0), 1.3f, 128, GAE_BOLG_RED, 40);
            Vfx.shake(level(), position(), 2.0f, 128, 40);
            // Gae Bolg - causality reversal, always hits heart
            if (tg != null) {
                Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.4, 0)).normalize();
                for (int i = 0; i < 15; i++) {
                    Vec3 p = position().add(0, 1.4, 0).add(d.scale(i * 2.0));
                    Vfx.of(VfxKind.BEAM, p).dir(d.scale(6)).a(0.2f).b(3).colors(GAE_BOLG_RED, SPEAR_RED).life(8).variant(1).send(level());
                }
                for (LivingEntity e : enemiesInCapsule(position().add(0, 1.4, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 2.5)) {
                    // True damage - bypasses all defense
                    e.hurt(level().damageSources().magic(), e.getHealth() * 0.8f + attackDamage() * 4.0f);
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 400, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 2));
                }
            }
        }
        if (t >= 30 && t <= 90 && t % 4 == 0) {
            for (LivingEntity e : enemiesNear(position(), 20)) {
                if (strike(e, magicPower() * 2.0f, npSource(), 0.8, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
                }
            }
        }
    }
}