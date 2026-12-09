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
 * Jeanne d'Arc - Ruler/La Pucelle.
 * True Name Revelation, God's Resolution, Flag of Revelation.
 * Holy standard, miracles, judgment.
 */
public class JeanneEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int HOLY_WHITE = 0xFFFFFFFF, HOLY_GOLD = 0xFFFFD700, HOLY_BLUE = 0xFF4682B4, REVELATION_WHITE = 0xFFF8F8FF;

    private int combo;
    private int comboTimer;
    private int flags = 0;

    private final ServantAction atk1 = act("attack1", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 0.9f, 1.1f);
        if (t == 4) swing(3.2, 75, 1.0f, 0.5, new Vec3(0.5, 0, 0.3), new Vec3(0, 0, 1), 120, 1.0f, HOLY_WHITE, HOLY_GOLD);
    });
    private final ServantAction atk2 = act("attack2", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 0.9f, 1.2f);
        if (t == 4) swing(3.2, 75, 1.0f, 0.5, new Vec3(-0.5, 0, 0.3), new Vec3(0, 0.1, 1), 110, 1.0f, HOLY_WHITE, HOLY_GOLD);
    });
    private final ServantAction atk3 = act("attack3", 16).rooted().cooldown(6).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1f);
        if (t == 6) {
            Vec3 c = local(0, 0, 3.0);
            VfxMath.slash(position().add(0, 1.4, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 150, 3.2f, HOLY_WHITE, HOLY_GOLD, 10).send(level());
            slam(c, 3.2, 1.5f, 1.1, HOLY_GOLD, 0.5f);
            sound(GWSounds.SLAM, 0.9f, 1.2f);
        }
    });

    /** Flag of Revelation: Plants holy flag, buffs allies in area. */
    private final ServantAction flagOfRevelation = act("skill1", 25).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.jeanne.flag");
            sound(GWSounds.HOLY_CHOIR, 1.3f, 1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(6f).b(2).d(10).colors(HOLY_WHITE, HOLY_GOLD).life(20).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 12 && flags < 3) {
            Vec3 flagPos = position().add(forward().scale(5));
            Vfx.of(VfxKind.PILLAR, flagPos).a(2f).b(10).colors(HOLY_WHITE, HOLY_GOLD).life(600).send(level());
            flags++;
            // Buff allies in radius
            for (LivingEntity e : alliesNear(flagPos, 12)) {
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 1));
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 1));
                e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 1));
                e.heal(getMaxHealth() * 0.1f);
            }
            Vfx.of(VfxKind.BURST, flagPos.add(0, 1, 0)).a(0.25f).b(12).colors(HOLY_WHITE, HOLY_GOLD).life(15).send(level());
            sound(GWSounds.BUFF, 1.4f, 1f);
        }
    });

    /** God's Resolution: Judgment beam that pierces evil. */
    private final ServantAction godsResolution = act("skill2", 28).rooted().cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.jeanne.resolution");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.8f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.7, 0)).a(7f).b(4).color(HOLY_BLUE).life(25).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 14 && tg != null) {
            sound(GWSounds.LASER, 2f, 1f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.7, 0)).normalize();
            for (int i = 0; i < 18; i++) {
                Vec3 p = position().add(0, 1.7, 0).add(d.scale(i * 1.5));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(4)).a(0.2f).b(3).colors(HOLY_BLUE, HOLY_WHITE).life(8).variant(1).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.7, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 2.0)) {
                if (strike(e, magicPower() * 2.5f, magicSource(null), 1.0, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 200, 1));
                }
            }
            Vfx.of(VfxKind.BURST, tg.position().add(0, tg.getBbHeight() * 0.5, 0)).a(0.3f).b(15).colors(HOLY_BLUE, HOLY_WHITE).life(15).send(level());
            Vfx.shake(level(), position(), 1.0f, 80, 20);
        }
    });

    /** True Name Revelation: Reveals true name, gains divine protection. */
    private final ServantAction trueNameRevelation = act("skill3", 22).rooted().cooldown(200).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.jeanne.revelation");
            sound(GWSounds.HOLY_CHOIR, 1.8f, 0.9f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(8f).color(0x40FFFFFF).life(80).follow(this).send(level());
        }
        if (t == 11) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 3));
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 2));
            addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 0));
            addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 600, 0));
            heal(getMaxHealth() * 0.3f);
            // Cleanse all allies
            for (LivingEntity e : alliesNear(position(), 15)) {
                e.removeAllEffects();
                e.heal(e.getMaxHealth() * 0.2f);
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.4, 0)).a(0.35f).b(20).colors(HOLY_WHITE, HOLY_GOLD).life(20).send(level());
            sound(GWSounds.HEAL, 2f, 0.9f);
        }
    });

    /** La Pucelle: The Holy Maiden's Burning Sword. */
    private final ServantAction np = act("np", 120).rooted().cinematic().onTick(this::npTick);

    public JeanneEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.JEANNE;
    }

    protected float magicPower() {
        return attackDamage() * 1.5f;
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Holy particles
        if (tickCount % 35 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.4 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.2, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(HOLY_WHITE, HOLY_GOLD).life(20).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 14 && ready(flagOfRevelation) && flags < 2 && random.nextInt(100) == 0) return flagOfRevelation;
        if (dist < 18 && ready(godsResolution) && random.nextInt(100) == 0) return godsResolution;
        if (dist < 12 && ready(trueNameRevelation) && (getHealth() < getMaxHealth() * 0.6f || random.nextInt(150) == 0)) return trueNameRevelation;
        if (dist <= 3.5 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 30;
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
            Vfx.npTitle(level(), position(), "grailwar.np.jeanne", HOLY_WHITE, HOLY_GOLD, 120);
            speak("grailwar.speech.jeanne.np1");
            sound(GWSounds.NP_CHARGE, 3f, 0.6f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(16f).b(4).d(20).colors(HOLY_WHITE, HOLY_GOLD).life(110).variant(Vfx.TEX_SUMMON).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(20f).color(0x30FFFFFF).life(200).follow(this).send(level());
        }
        if (t == 25) speak("grailwar.speech.jeanne.np2");
        if (t == 28) {
            sound(GWSounds.HOLY_CHOIR, 2.5f, 1f);
            sound(GWSounds.EXPLOSION, 2f, 0.7f);
            Vfx.of(VfxKind.PILLAR, position()).a(4f).b(60).colors(HOLY_WHITE, HOLY_GOLD).life(80).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(22).b(1).color(HOLY_GOLD).life(40).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.4, 0), 1.8f, 128, HOLY_WHITE, 60);
            Vfx.shake(level(), position(), 2.5f, 128, 60);
            // La Pucelle - self-sacrificial holy fire
            for (LivingEntity e : enemiesNear(position(), 22)) {
                if (strike(e, magicPower() * 4.5f, npSource(), 2.2, true)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 1.5, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 400, 1));
                }
            }
            // Ally full heal and massive buff
            for (LivingEntity e : alliesNear(position(), 22)) {
                e.heal(e.getMaxHealth());
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 1200, 2));
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 1200, 2));
                e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 1200, 2));
                e.removeAllEffects();
            }
            // Jeanne takes damage (self-sacrifice)
            hurt(level().damageSources().magic(), getMaxHealth() * 0.3f);
        }
        if (t >= 40 && t <= 110 && t % 6 == 0) {
            for (LivingEntity e : enemiesNear(position(), 25)) {
                if (strike(e, magicPower() * 2.0f, npSource(), 0.8, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 100, 0));
                }
            }
        }
    }
}