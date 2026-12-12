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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Vlad III (Lancer) - Lord Impaler.
 * Kaziklu Bey, Legend of Dracula, Protection of the Faith.
 * Impalement, vampire legend, defender of Romania.
 */
public class VladApocryphaEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int IMPALER_BLACK = 0xFF0A0A0A, IMPALER_RED = 0xFF8B0000, DRACULA_CRIMSON = 0xFFDC143C, FAITH_GOLD = 0xFFFFD700;

    private int combo;
    private int comboTimer;
    private boolean draculaMode = false;
    private int stakes = 0;
    private int stakeFieldUntil;
    private Vec3 stakeFieldCenter = Vec3.ZERO;
    private Vec3 impalementFocus = Vec3.ZERO;

    private final ServantAction atk1 = act("attack1", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 0.9f, 1.1f);
        if (t == 4) swing(3.8, 85, 1.2f, 0.6, new Vec3(0.7, 0, 0.4), new Vec3(0, 0, 1), 130, 1.1f, IMPALER_BLACK, IMPALER_RED);
    });
    private final ServantAction atk2 = act("attack2", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 0.9f, 1.2f);
        if (t == 4) swing(3.8, 85, 1.2f, 0.6, new Vec3(-0.7, 0, 0.4), new Vec3(0, 0.1, 1), 120, 1.0f, IMPALER_BLACK, IMPALER_RED);
    });
    private final ServantAction atk3 = act("attack3", 18).rooted().cooldown(8).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1f);
        if (t == 7) {
            Vec3 c = local(0, 0, 4.0);
            VfxMath.slash(position().add(0, 1.6, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 180, 3.8f, IMPALER_BLACK, DRACULA_CRIMSON, 14).send(level());
            slam(c, 3.8, 2.0f, 1.4, IMPALER_BLACK, 0.6f);
            sound(GWSounds.SLAM, 0.8f, 1.2f);
        }
    });

    /** Kaziklu Bey: Fortress of Impalement, creates stake field. */
    private final ServantAction kazikluBey = act("skill1", 25).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.vlad.kaziklu");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.8f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(10f).b(2).d(14).colors(IMPALER_BLACK, IMPALER_RED).life(25).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 12 && stakes < 20) {
            stakeFieldUntil = tickCount + 600;
            stakeFieldCenter = position();
            for (int i = 0; i < 5; i++) {
                double ang = random.nextDouble() * Math.PI * 2;
                double r = 3 + random.nextDouble() * 5;
                Vec3 stakePos = position().add(Math.cos(ang) * r, 0.1, Math.sin(ang) * r);
                Vfx.of(VfxKind.PILLAR, stakePos).a(2f).b(8).colors(IMPALER_RED, DRACULA_CRIMSON).life(600).send(level());
                stakes++;
            }
            // Damage enemies in field
            for (LivingEntity e : enemiesNear(position(), 12)) {
                if (strike(e, magicPower() * 1.5f, magicSource(null), 0.6, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 300, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 1));
                }
            }
            sound(GWSounds.RUPTURE, 1.5f, 1.1f);
        }
    });

    /** Legend of Dracula: Transforms into vampire lord. */
    private final ServantAction legendOfDracula = act("skill2", 28).rooted().cooldown(200).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.vlad.dracula");
            sound(GWSounds.NP_CHARGE, 2f, 0.7f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(8f).color(0x408B0000).life(100).follow(this).send(level());
        }
        if (t == 14) {
            draculaMode = true;
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 500, 2));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 500, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 500, 1));
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 500, 1));
            heal(getMaxHealth() * 0.3f);
            // Bat swarm visual
            for (int i = 0; i < 20; i++) {
                double ang = random.nextDouble() * Math.PI * 2;
                double r = 2 + random.nextDouble() * 5;
                Vec3 p = position().add(Math.cos(ang) * r, 1 + random.nextDouble() * 2, Math.sin(ang) * r);
                Vfx.of(VfxKind.BURST, p).dir(new Vec3((random.nextDouble() - 0.5) * 0.3, 0.2, (random.nextDouble() - 0.5) * 0.3))
                        .a(0.1f).b(1).colors(IMPALER_RED, DRACULA_CRIMSON).life(20).send(level());
            }
            Vfx.of(VfxKind.PILLAR, position()).a(2f).b(40).colors(IMPALER_RED, DRACULA_CRIMSON).life(60).range(256).send(level());
            Vfx.flash(level(), position().add(0, 1.6, 0), 1.3f, 128, DRACULA_CRIMSON, 45);
            sound(GWSounds.ROAR, 2f, 0.8f);
            speak("grailwar.speech.vlad.dracula_active");
        }
    });

    /** Protection of the Faith: Divine protection against evil. */
    private final ServantAction protectionOfFaith = act("skill3", 18).rooted().cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.vlad.faith");
            sound(GWSounds.HOLY_CHOIR, 1.5f, 1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(8f).b(2).d(12).colors(FAITH_GOLD, IMPALER_BLACK).life(18).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 9) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 500, 2));
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 500, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 500, 2));
            heal(getMaxHealth() * 0.25f);
            // Purify debuffs
            removeEffect(MobEffects.WITHER);
            removeEffect(MobEffects.POISON);
            removeEffect(MobEffects.WEAKNESS);
            Vfx.of(VfxKind.BURST, position().add(0, 1.6, 0)).a(0.3f).b(15).colors(FAITH_GOLD, IMPALER_BLACK).life(15).send(level());
            sound(GWSounds.HEAL, 1.5f, 1.1f);
        }
    });

    /** Kaziklu Bey - Full Release: The forest of impalement. */
    private final ServantAction np = act("np", 90).rooted().cinematic().onTick(this::npTick);

    public VladApocryphaEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.VLAD_APOCRYPHA;
    }

    protected float magicPower() {
        return attackDamage() * (draculaMode ? 1.8f : 1.4f);
    }

    @Override
    protected void triggerCriticalHit(LivingEntity target, ServerLevel level) {
        // The generic golden critical flash obscures the dark stake sequence.
        if (currentAction() != np) super.triggerCriticalHit(target, level);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Stake field damage
        if (stakes > 0 && tickCount >= stakeFieldUntil) stakes = 0;
        if (stakes > 0 && tickCount % 40 == 0) {
            for (LivingEntity e : enemiesNear(stakeFieldCenter, 15)) {
                strike(e, magicPower() * 0.5f, magicSource(null), 0.2, true);
            }
        }
        // Vampire particles
        if (draculaMode && tickCount % 20 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 3, 1.5 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 3))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.2, 0.2, (random.nextDouble() - 0.5) * 0.2))
                    .a(0.1f).b(1).colors(IMPALER_RED, DRACULA_CRIMSON).life(15).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (stakes < 10 && ready(kazikluBey) && random.nextInt(100) == 0) return kazikluBey;
        if (!draculaMode && dist < 14 && ready(legendOfDracula) && (getHealth() < getMaxHealth() * 0.6f || random.nextInt(150) == 0)) return legendOfDracula;
        if (dist < 12 && ready(protectionOfFaith) && (getHealth() < getMaxHealth() * 0.6f || random.nextInt(120) == 0)) return protectionOfFaith;
        if (dist <= 4.2 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 35;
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
            impalementFocus = tg != null ? tg.position() : actionAim.add(0, -0.9, 0);
            Vec3 offset = impalementFocus.subtract(position());
            if (offset.lengthSqr() > 32 * 32) impalementFocus = position().add(offset.normalize().scale(32));
            Vfx.npTitle(level(), position(), "grailwar.np.vlad_apocrypha", 0xFF9BABB8, IMPALER_RED, 90);
            speak("grailwar.speech.vlad.np1");
            sound(GWSounds.NP_CHARGE, 1.6f, 0.75f);
        }
        if (t == 15) {
            if (tg != null && tg.isAlive() && distanceToSqr(tg) <= 32 * 32) impalementFocus = tg.position();
            for (int i = 0; i < 24; i++) {
                double angle = i * 2.399963;
                double radius = 0.8 + Math.sqrt(i / 24.0) * 5;
                Vec3 at = impalementFocus.add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
                Vfx.of(VfxKind.VLAD_STAKE, at).dir(new Vec3(0, 1, 0)).a(3.3f + (i % 4) * 0.5f)
                        .b(0.18f + (i % 3) * 0.04f).life(65).send(level());
            }
            sound(GWSounds.EARTH, 1.6f, 0.75f);
        }
        if (t == 21) {
            for (LivingEntity enemy : enemiesNear(impalementFocus, 5)) {
                if (strike(enemy, magicPower() * 2.2f, npSource(), 0.25, true)) {
                    enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 2));
                }
            }
            sound(GWSounds.RUPTURE, 1.5f, 0.85f);
        }
        if (t == 38) speak("grailwar.speech.vlad.np2");
        if (t == 42) {
            if (tg != null && tg.isAlive() && distanceToSqr(tg) <= 32 * 32) impalementFocus = tg.position();
            for (int i = 0; i < 24; i++) {
                double angle = i * 2.399963;
                double radius = Math.sqrt(i / 24.0) * 4.5;
                Vec3 at = impalementFocus.add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
                Vfx.of(VfxKind.VLAD_STAKE, at).dir(new Vec3(0, 1, 0)).a(4.0f + (i % 3) * 0.6f)
                        .b(0.17f + (i % 2) * 0.05f).variant(1).life(45).send(level());
            }
            sound(GWSounds.WHOOSH, 1.4f, 0.8f);
        }
        if (t == 51) {
            for (LivingEntity enemy : enemiesNear(impalementFocus, 4.5)) {
                if (strike(enemy, magicPower() * 3.0f, npSource(), 0.5, true)) {
                    enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
                }
            }
            sound(GWSounds.RUPTURE, 2f, 0.7f);
            Vfx.of(VfxKind.BURST, impalementFocus.add(0, 0.2, 0)).a(0.2f).b(18)
                    .colors(0xFF50505B, 0xFF9D9BA3).life(12).send(level());
            Vfx.shake(level(), impalementFocus, 0.6f, 36, 9);
        }
    }
}
