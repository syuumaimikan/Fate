package com.grailwar.entity.servant.fate_apocrypha;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.core.ServantType;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import com.grailwar.vfx.VfxMath;
import net.minecraft.world.damagesource.DamageSource;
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

    /** Flag of Revelation - Consecration: Plants multiple holy flags, creating a blessed zone. */
    private final ServantAction flagConsecration = act("skill4", 30).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.jeanne.flag_consecration");
            sound(GWSounds.HOLY_CHOIR, 2f, 1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(10f).b(3).d(14).colors(HOLY_WHITE, HOLY_GOLD).life(25).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t >= 10 && t <= 22 && t % 4 == 0 && flags < 6) {
            Vec3 flagPos = position().add(forward().scale(3 + flags * 3));
            Vfx.of(VfxKind.PILLAR, flagPos).a(2.5f).b(15).colors(HOLY_WHITE, HOLY_GOLD).life(800).send(level());
            flags++;
            for (LivingEntity e : alliesNear(flagPos, 15)) {
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 800, 1));
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 800, 1));
                e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 800, 2));
                e.heal(getMaxHealth() * 0.15f);
            }
            Vfx.of(VfxKind.BURST, flagPos.add(0, 1, 0)).a(0.3f).b(15).colors(HOLY_WHITE, HOLY_GOLD).life(18).send(level());
        }
        if (t == 25) {
            sound(GWSounds.BUFF, 1.8f, 1.1f);
            Vfx.of(VfxKind.DOME, position()).a(12f).color(0x30FFFFFF).life(800).follow(this).send(level());
        }
    });

    /** God's Resolution - Radiant: Divine judgment descends from the heavens. */
    private final ServantAction godsResolutionRadiant = act("skill5", 35).rooted().cinematic().cooldown(250).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.jeanne.resolution_radiant");
            sound(GWSounds.NP_CHARGE, 2.5f, 0.7f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.7, 0)).a(10f).b(5).color(HOLY_BLUE).life(30).variant(Vfx.P_GLOW).send(level());
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(15f).b(2).d(20).colors(HOLY_BLUE, HOLY_WHITE).life(30).variant(Vfx.TEX_RUNE).send(level());
        }
        if (t == 18 && tg != null) {
            sound(GWSounds.LASER, 3f, 1f);
            sound(GWSounds.HOLY_CHOIR, 2.5f, 1f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.7, 0)).normalize();
            Vfx.of(VfxKind.BEAM, position().add(0, 1.7, 0)).dir(d.scale(100)).a(3.5f).b(6).c(7f)
                    .colors(HOLY_BLUE, HOLY_WHITE).life(40).variant(1).range(256).send(level());
            Vfx.of(VfxKind.TORRENT, position().add(0, 1.7, 0)).dir(d.scale(80)).a(4f).colors(HOLY_BLUE, HOLY_WHITE).life(38).variant(1).range(200).send(level());
            Vfx.of(VfxKind.MACH_RINGS, position().add(0, 1.7, 0)).dir(d.scale(40)).a(6f).b(8).colors(HOLY_BLUE, HOLY_WHITE).life(30).range(200).send(level());
            Vfx.of(VfxKind.SCREEN_DISTORT, position().add(0, 1.7, 0)).a(2f).c(1.5f).d(0.8f).life(35).variant(0).send(level());
            Vfx.shockwave(level(), position().add(0, 0.2, 0), 20, HOLY_BLUE, 30, true);
            Vfx.flash(level(), position().add(0, 1.7, 0), 2f, 128, 0xFFFFFFFF, 20);
            Vfx.shake(level(), position(), 1.5f, 90, 30);
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.7, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 3.5)) {
                if (strike(e, magicPower() * 4.0f, magicSource(null), 2.5, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 600, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 300, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 600, 0));
                }
            }
            Vfx.burst(level(), tg.position().add(0, tg.getBbHeight() * 0.5, 0), Vfx.P_SPARK, 30, 0.6f, 0.5f, HOLY_BLUE, 25);
            Vfx.burst(level(), tg.position().add(0, tg.getBbHeight() * 0.5, 0), Vfx.P_GLOW, 25, 1f, 0.5f, HOLY_WHITE, 22);
        }
    });

    /** La Pucelle - Manifestation: The holy maiden's miracle, burning life for victory. */
    private final ServantAction laPucelleManifest = act("skill6", 40).rooted().cinematic().cooldown(300).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.jeanne.la_pucelle");
            sound(GWSounds.NP_CHARGE, 2f, 0.6f);
            Vfx.of(VfxKind.GATHER, local(0.26, 0, 0.31)).a(8f).b(4).colors(HOLY_WHITE, HOLY_GOLD).life(28).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 20 && tg != null) {
            sound(GWSounds.NP_RELEASE, 3f, 0.8f);
            sound(GWSounds.HOLY_CHOIR, 3f, 1f);
            sound(GWSounds.EXPLOSION, 2f, 0.8f);
            Vec3 from = local(0.26, 0, 0.31);
            Vec3 d = aimDir();
            double reach = tg == null ? 40 : Math.min(48, Math.max(6, from.distanceTo(tg.getBoundingBox().getCenter()) + 2.0));
            Vec3 end = from.add(d.scale(reach));
            Vfx.of(VfxKind.BEAM, from).dir(end.subtract(from)).a(3f).b(5).c(6f)
                    .colors(HOLY_WHITE, HOLY_GOLD).life(35).variant(1).send(level());
            Vfx.of(VfxKind.TORRENT, from).dir(end.subtract(from)).a(4f).colors(HOLY_WHITE, HOLY_GOLD).life(32).variant(1).send(level());
            Vfx.of(VfxKind.PILLAR, end).a(4f).b(100).colors(HOLY_GOLD, HOLY_WHITE).life(45).range(200).send(level());
            Vfx.of(VfxKind.SCREEN_DISTORT, from).a(2.5f).c(2f).d(1f).life(30).variant(0).send(level());
            Vfx.shockwave(level(), position().add(0, 0.2, 0), 18, HOLY_GOLD, 28, true);
            Vfx.flash(level(), from, 2f, 120, 0xFFFFFFFF, 15);
            Vfx.shake(level(), from, 1.3f, 70, 25);
            Vfx.impactFrame(level(), end, Vfx.INK_GOLD, 6);
            for (LivingEntity e : enemiesInCapsule(from, end, 3.0)) {
                if (strike(e, magicPower() * 3.5f, npSource(), 2.0, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 400, 0));
                }
            }
            Vfx.burst(level(), end, Vfx.P_FEATHER, 40, 0.8f, 0.6f, HOLY_WHITE, 30);
            Vfx.burst(level(), end, Vfx.P_GLOW, 35, 1f, 0.5f, HOLY_GOLD, 25);
            // Self damage as cost
            hurt(level().damageSources().magic(), getMaxHealth() * 0.1f);
        }
    });

    /** Luminosité Eternelle: the holy flag protects Jeanne and nearby allies. */
    private final ServantAction np = act("np", 92).rooted().cinematic().clashGuard(21, 0xFFFFE6A4).onTick(this::npTick);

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
        if (dist > 8 && dist < 25 && ready(godsResolutionRadiant) && random.nextInt(200) == 0) return godsResolutionRadiant;
        if (dist < 16 && ready(flagConsecration) && flags < 3 && random.nextInt(150) == 0) return flagConsecration;
        if (dist < 15 && ready(laPucelleManifest) && (getHealth() > getMaxHealth() * 0.5f) && random.nextInt(180) == 0) return laPucelleManifest;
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

    private void npTick(int tick, @Nullable LivingEntity target) {
        if (tick == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.jeanne", HOLY_WHITE, HOLY_GOLD, 82);
            sound(GWSounds.HOLY_CHOIR, 1.48f, 1.18f);
            Vfx.of(VfxKind.JEANNE_BANNER, position()).dir(forward()).life(89).follow(this).range(80).send(level());
        }
        if (tick == 21) {
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.07, 0)).a(7).b(2).d(9)
                    .colors(HOLY_WHITE, HOLY_GOLD).life(68).variant(Vfx.TEX_RUNE).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.04, 0)).a(7)
                    .color(0x32F9DF99).life(68).send(level());
            Vfx.of(VfxKind.PILLAR, local(0.26, 0, 0.31)).a(0.52f).b(6.4f)
                    .colors(HOLY_GOLD, HOLY_WHITE).life(24).send(level());
            sound(GWSounds.BARRIER, 1.42f, 1.2f);
        }
        if (tick < 21 || tick > 86 || tick % 8 != 5) return;
        var protectedEntities = new java.util.ArrayList<>(alliesNear(position(), 7));
        protectedEntities.add(this);
        for (LivingEntity ally : protectedEntities) {
            ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 18, 4, false, false));
            if (tick != 21) continue;
            ally.getActiveEffects().stream().map(MobEffectInstance::getEffect)
                    .filter(effect -> !effect.value().isBeneficial()).toList().forEach(ally::removeEffect);
            ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 105, 1));
            Vfx.burst(level(), ally.position().add(0, 1, 0), Vfx.P_GLOW, 11, 0.22f, 0.23f, HOLY_GOLD, 20);
        }
    }
}
