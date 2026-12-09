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
 * Mordred - Saber/Saber of Red.
 * Clarent Blood Arthur, Secret of Pedigree, Mana Burst.
 * Rebellion against father, Clarent the Radiant Sword.
 */
public class MordredEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int BLOOD_RED = 0xFFDC143C, DARK_RED = 0xFF8B0000, SILVER = 0xFFC0C0C0, REBELLION_BLACK = 0xFF1A1A1A;

    private int combo;
    private int comboTimer;
    private boolean helmRemoved = false;

    private final ServantAction atk1 = act("attack1", 10).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1f, 1.1f);
        if (t == 3) swing(3.5, 80, 1.1f, 0.55, new Vec3(0.7, 0, 0.3), new Vec3(0, 0, 1), 120, 1.0f, BLOOD_RED, SILVER);
    });
    private final ServantAction atk2 = act("attack2", 10).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1f, 1.2f);
        if (t == 3) swing(3.5, 80, 1.1f, 0.55, new Vec3(-0.7, 0, 0.3), new Vec3(0, 0.1, 1), 110, 1.0f, BLOOD_RED, SILVER);
    });
    private final ServantAction atk3 = act("attack3", 16).rooted().cooldown(6).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1f);
        if (t == 6) {
            Vec3 c = local(0, 0, 3.5);
            VfxMath.slash(position().add(0, 1.5, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 170, 3.5f, BLOOD_RED, SILVER, 12).send(level());
            slam(c, 3.5, 1.8f, 1.3, BLOOD_RED, 0.55f);
            sound(GWSounds.SLAM, 0.8f, 1.2f);
        }
    });

    /** Mana Burst: Infuses weapon with magical energy. */
    private final ServantAction manaBurst = act("skill1", 18).rooted().cooldown(80).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.mordred.mana_burst");
            sound(GWSounds.MAGIC_CAST, 1.3f, 1.1f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(5f).b(4).color(BLOOD_RED).life(18).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 9) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 2));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 1));
            Vfx.of(VfxKind.BURST, position().add(0, 1.5, 0)).a(0.25f).b(15).colors(BLOOD_RED, DARK_RED).life(12).send(level());
            sound(GWSounds.BUFF, 1.3f, 1.1f);
        }
    });

    /** Secret of Pedigree: Removes helm, reveals true power. */
    private final ServantAction secretOfPedigree = act("skill2", 25).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.mordred.pedigree");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.8f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(8f).b(2).d(12).colors(BLOOD_RED, REBELLION_BLACK).life(25).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 12) {
            helmRemoved = true;
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 1));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 1));
            heal(getMaxHealth() * 0.2f);
            Vfx.of(VfxKind.PILLAR, position()).a(2f).b(30).colors(BLOOD_RED, SILVER).life(40).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(12).b(1).color(BLOOD_RED).life(20).send(level());
            Vfx.flash(level(), position().add(0, 1.5, 0), 1.0f, 128, BLOOD_RED, 30);
            sound(GWSounds.EXPLOSION, 1.5f, 0.9f);
            speak("grailwar.speech.mordred.helm_off");
        }
    });

    /** Rebellion Against My Beautiful Father: Anti-father buff. */
    private final ServantAction rebellion = act("skill3", 20).rooted().cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.mordred.rebellion");
            sound(GWSounds.ROAR, 1.8f, 0.9f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(6f).color(0x408B0000).life(50).follow(this).send(level());
        }
        if (t == 10) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 1));
            Vfx.of(VfxKind.BURST, position().add(0, 1.5, 0)).a(0.3f).b(18).colors(BLOOD_RED, REBELLION_BLACK).life(18).send(level());
            sound(GWSounds.BUFF, 1.5f, 1f);
        }
    });

    /** Clarent Blood Arthur: The Radiant Sword of Rebellion. */
    private final ServantAction np = act("np", 110).rooted().cinematic().onTick(this::npTick);

    public MordredEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.MORDRED;
    }

    protected float magicPower() {
        return attackDamage() * (helmRemoved ? 1.8f : 1.4f);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Blood particles
        if (tickCount % 30 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.5 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.1, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(BLOOD_RED, DARK_RED).life(20).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 12 && ready(manaBurst) && random.nextInt(80) == 0) return manaBurst;
        if (!helmRemoved && dist < 14 && ready(secretOfPedigree) && (getHealth() < getMaxHealth() * 0.6f || random.nextInt(120) == 0)) return secretOfPedigree;
        if (dist < 10 && ready(rebellion) && random.nextInt(100) == 0) return rebellion;
        if (dist <= 3.8 && cooldowns.getInt("melee") <= 0) {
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
            Vfx.npTitle(level(), position(), "grailwar.np.mordred", BLOOD_RED, DARK_RED, 110);
            speak("grailwar.speech.mordred.np1");
            sound(GWSounds.NP_CHARGE, 2.5f, 0.7f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(15f).b(3).d(18).colors(BLOOD_RED, SILVER).life(100).variant(Vfx.TEX_SUMMON).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(18f).color(0x308B0000).life(200).follow(this).send(level());
        }
        if (t == 22) speak("grailwar.speech.mordred.np2");
        if (t == 25) {
            sound(GWSounds.LASER, 2.5f, 0.9f);
            sound(GWSounds.EXPLOSION, 2f, 0.8f);
            Vfx.of(VfxKind.PILLAR, position()).a(3f).b(50).colors(BLOOD_RED, DARK_RED).life(60).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(25).b(1).color(BLOOD_RED).life(40).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.5, 0), 1.6f, 128, BLOOD_RED, 50);
            Vfx.shake(level(), position(), 2.5f, 128, 50);
            // Clarent Blood Arthur beam
            if (tg != null) {
                Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
                for (int i = 0; i < 35; i++) {
                    Vec3 p = position().add(0, 1.5, 0).add(d.scale(i * 2.0));
                    Vfx.of(VfxKind.BEAM, p).dir(d.scale(6)).a(0.3f).b(4).colors(BLOOD_RED, SILVER).life(8).variant(1).send(level());
                }
                for (LivingEntity e : enemiesInCapsule(position().add(0, 1.5, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0).add(d.scale(70)), 3.5)) {
                    if (strike(e, magicPower() * 5.0f, npSource(), 3.0, true)) {
                        e.setDeltaMovement(e.getDeltaMovement().add(0, 1.8, 0));
                        e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 2));
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 2));
                    }
                }
            }
            // Explosion at impact
            for (LivingEntity e : enemiesNear(position(), 25)) {
                if (strike(e, magicPower() * 3.0f, npSource(), 1.5, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 1));
                }
            }
        }
        if (t >= 35 && t <= 100 && t % 5 == 0) {
            for (LivingEntity e : enemiesNear(position(), 28)) {
                if (strike(e, magicPower() * 1.8f, npSource(), 0.7, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
                }
            }
        }
    }
}