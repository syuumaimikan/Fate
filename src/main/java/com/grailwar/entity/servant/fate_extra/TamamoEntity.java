package com.grailwar.entity.servant.fate_extra;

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
 * Tamamo-no-Mae - Caster/Fox Caster.
 * Witchcraft, Eightfold Blessings of Amaterasu.
 * Nine-tailed fox, fire and light magic.
 */
public class TamamoEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int FOX_ORANGE = 0xFFFF8C00, FOX_WHITE = 0xFFFFFFFF, AMATERASU_GOLD = 0xFFFFD700, FOX_RED = 0xFFFF4444;

    private int combo;
    private int comboTimer;
    private int tailCount = 9;

    private final ServantAction atk1 = act("attack1", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1f, 1.2f);
        if (t == 4) swing(3.0, 70, 1.0f, 0.5, new Vec3(0.5, 0, 0.3), new Vec3(0, 0, 1), 120, 1.0f, FOX_ORANGE, AMATERASU_GOLD);
    });
    private final ServantAction atk2 = act("attack2", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1f, 1.3f);
        if (t == 4) swing(3.0, 70, 1.0f, 0.5, new Vec3(-0.5, 0, 0.3), new Vec3(0, 0.1, 1), 110, 1.0f, FOX_ORANGE, AMATERASU_GOLD);
    });
    private final ServantAction atk3 = act("attack3", 16).rooted().cooldown(8).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1.1f);
        if (t == 6) {
            Vec3 c = local(0, 0, 3.0);
            VfxMath.slash(position().add(0, 1.2, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 150, 3.0f, FOX_ORANGE, FOX_WHITE, 9).send(level());
            slam(c, 3.0, 1.4f, 1.0, FOX_ORANGE, 0.45f);
            sound(GWSounds.SLAM, 0.9f, 1.2f);
        }
    });

    /** Witchcraft: Fox fire magic attacks. */
    private final ServantAction witchcraft = act("skill1", 25).rooted().cooldown(100).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.tamamo.witchcraft");
            sound(GWSounds.MAGIC_CAST, 1.3f, 1f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(5f).b(4).color(FOX_ORANGE).life(20).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 12 && tg != null) {
            sound(GWSounds.LASER, 1.5f, 1.1f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            // Fox fire bolts
            for (int i = 0; i < 9; i++) {
                Vec3 p = position().add(0, 1.5, 0).add(d.scale(i * 1.0 + random.nextDouble() * 0.5));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(2.5)).a(0.15f).b(2).colors(FOX_ORANGE, AMATERASU_GOLD).life(8).variant(1).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.5, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 1.5)) {
                if (strike(e, magicPower() * 1.8f, magicSource(null), 0.5, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0)); // Burn
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1));
                }
            }
            Vfx.of(VfxKind.BURST, tg.position().add(0, tg.getBbHeight() * 0.5, 0)).a(0.2f).b(10).colors(FOX_ORANGE, FOX_RED).life(12).send(level());
        }
    });

    /** Eightfold Blessings of Amaterasu: Healing and buffs. */
    private final ServantAction amaterasuBlessing = act("skill2", 28).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.tamamo.amaterasu");
            sound(GWSounds.HOLY_CHOIR, 1.5f, 1f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(8f).color(0x40FFD700).life(80).follow(this).send(level());
        }
        if (t == 14) {
            for (LivingEntity e : alliesNear(position(), 12)) {
                e.heal(getMaxHealth() * 0.3f);
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 1));
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 1));
                e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 1));
                e.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 0));
                e.removeAllEffects();
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.2, 0)).a(0.3f).b(20).colors(AMATERASU_GOLD, FOX_ORANGE).life(20).send(level());
            sound(GWSounds.HEAL, 2f, 0.9f);
        }
    });

    /** Nine Tails Manifestation: Releases true form temporarily. */
    private final ServantAction nineTails = act("skill3", 30).rooted().cooldown(240).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.tamamo.nine_tails");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.8f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(8f).b(2).d(12).colors(FOX_ORANGE, AMATERASU_GOLD).life(30).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 15) {
            // Massive power boost
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 3));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 1));
            heal(getMaxHealth() * 0.2f);
            // Nine fox fire pillars
            for (int i = 0; i < 9; i++) {
                double ang = i * Math.PI * 2 / 9;
                double r = 4;
                Vec3 p = position().add(Math.cos(ang) * r, 0.5, Math.sin(ang) * r);
                Vfx.of(VfxKind.PILLAR, p).a(1f).b(8).colors(FOX_ORANGE, FOX_RED).life(40).send(level());
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.2, 0)).a(0.3f).b(25).colors(FOX_ORANGE, AMATERASU_GOLD).life(20).send(level());
            sound(GWSounds.EXPLOSION, 1.5f, 0.8f);
        }
    });

    /** Eightfold Blessings of Amaterasu - Full Release: Sun goddess power. */
    private final ServantAction np = act("np", 130).rooted().cinematic().onTick(this::npTick);

    public TamamoEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.TAMAMO;
    }

    protected float magicPower() {
        return attackDamage() * 1.5f;
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Passive: fox fire particles
        if (tickCount % 40 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.2, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(FOX_ORANGE, AMATERASU_GOLD).life(20).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 14 && ready(witchcraft) && random.nextInt(80) == 0) return witchcraft;
        if (dist < 16 && ready(amaterasuBlessing) && (getHealth() < getMaxHealth() * 0.6f || random.nextInt(120) == 0)) return amaterasuBlessing;
        if (dist < 12 && ready(nineTails) && getHealth() < getMaxHealth() * 0.5f && random.nextInt(150) == 0) return nineTails;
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
            Vfx.npTitle(level(), position(), "grailwar.np.tamamo", AMATERASU_GOLD, FOX_ORANGE, 130);
            speak("grailwar.speech.tamamo.np1");
            sound(GWSounds.NP_CHARGE, 2.5f, 0.7f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(15f).b(3).d(18).colors(FOX_ORANGE, AMATERASU_GOLD).life(120).variant(Vfx.TEX_SUMMON).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(18f).color(0x30FFD700).life(200).follow(this).send(level());
        }
        if (t == 25) speak("grailwar.speech.tamamo.np2");
        if (t == 28) {
            sound(GWSounds.HOLY_CHOIR, 2.5f, 0.9f);
            sound(GWSounds.EXPLOSION, 2f, 0.7f);
            Vfx.of(VfxKind.PILLAR, position()).a(4f).b(60).colors(FOX_ORANGE, AMATERASU_GOLD).life(80).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(25).b(1).color(AMATERASU_GOLD).life(40).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.5, 0), 1.6f, 128, AMATERASU_GOLD, 60);
            Vfx.shake(level(), position(), 2.5f, 128, 60);
            // Sun goddess wrath
            for (LivingEntity e : enemiesNear(position(), 25)) {
                if (strike(e, magicPower() * 4.0f, npSource(), 2.0, true)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 1.5, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400, 0)); // Burn
                    e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 400, 1));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600, 2));
                }
            }
            // Ally full heal and buff
            for (LivingEntity e : alliesNear(position(), 25)) {
                e.heal(e.getMaxHealth());
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 1200, 2));
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 1200, 2));
                e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 1200, 2));
                e.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 1200, 0));
                e.removeAllEffects();
            }
            // Nine massive pillars
            for (int i = 0; i < 9; i++) {
                double ang = i * Math.PI * 2 / 9;
                double r = 8;
                Vec3 p = position().add(Math.cos(ang) * r, 0.5, Math.sin(ang) * r);
                Vfx.of(VfxKind.PILLAR, p).a(2f).b(20).colors(FOX_ORANGE, AMATERASU_GOLD).life(80).send(level());
            }
        }
        if (t >= 40 && t <= 120 && t % 5 == 0) {
            for (LivingEntity e : enemiesNear(position(), 28)) {
                if (strike(e, magicPower() * 1.8f, npSource(), 0.6, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 100, 0));
                }
            }
        }
    }
}