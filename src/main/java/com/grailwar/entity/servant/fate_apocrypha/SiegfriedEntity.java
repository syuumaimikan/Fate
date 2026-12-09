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
 * Siegfried - Saber of Black.
 * Armor of Fafnir, Balmung, Dragon Slayer.
 * Bathed in dragon blood, invulnerable except back.
 */
public class SiegfriedEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int DRAGON_BLUE = 0xFF1E4A8A, DRAGON_GOLD = 0xFF1E90FF, FAFNIR_GOLD = 0xFFFFD700, BALMUNG_SILVER = 0xFFC0C0C0;

    private int combo;
    private int comboTimer;
    private boolean fafnirActive = false;
    private int backVulnerable = 0;

    private final ServantAction atk1 = act("attack1", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 0.9f, 1.1f);
        if (t == 4) swing(3.8, 85, 1.2f, 0.6, new Vec3(0.7, 0, 0.4), new Vec3(0, 0, 1), 130, 1.1f, DRAGON_BLUE, DRAGON_GOLD);
    });
    private final ServantAction atk2 = act("attack2", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 0.9f, 1.2f);
        if (t == 4) swing(3.8, 85, 1.2f, 0.6, new Vec3(-0.7, 0, 0.4), new Vec3(0, 0.1, 1), 120, 1.0f, DRAGON_BLUE, DRAGON_GOLD);
    });
    private final ServantAction atk3 = act("attack3", 18).rooted().cooldown(8).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1f);
        if (t == 7) {
            Vec3 c = local(0, 0, 4.0);
            VfxMath.slash(position().add(0, 1.6, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 180, 3.8f, DRAGON_BLUE, BALMUNG_SILVER, 14).send(level());
            slam(c, 3.8, 2.0f, 1.4, DRAGON_BLUE, 0.6f);
            sound(GWSounds.SLAM, 0.8f, 1.2f);
        }
    });

    /** Armor of Fafnir: Dragon blood armor, nullifies B-rank and below. */
    private final ServantAction armorOfFafnir = act("skill1", 20).rooted().cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.siegfried.fafnir");
            sound(GWSounds.SHIELD, 1.5f, 0.9f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(6f).color(0x401E4A8A).life(60).follow(this).send(level());
        }
        if (t == 10) {
            fafnirActive = true;
            backVulnerable = 600;
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 3)); // Near invulnerable
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 3));
            addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 0));
            heal(getMaxHealth() * 0.2f);
            Vfx.of(VfxKind.BURST, position().add(0, 1.6, 0)).a(0.3f).b(18).colors(DRAGON_BLUE, FAFNIR_GOLD).life(18).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(10).b(1).color(DRAGON_BLUE).life(20).send(level());
            sound(GWSounds.BUFF, 1.4f, 1f);
            speak("grailwar.speech.siegfried.fafnir_active");
        }
    });

    /** Dragon Slayer: Bonus damage against dragon-type enemies. */
    private final ServantAction dragonSlayer = act("skill2", 18).rooted().cooldown(100).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.siegfried.dragon_slayer");
            sound(GWSounds.ROAR, 1.8f, 1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(8f).b(2).d(12).colors(DRAGON_GOLD, FAFNIR_GOLD).life(18).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 9) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 1));
            // Extra damage to dragon-type
            Vfx.of(VfxKind.BURST, position().add(0, 1.6, 0)).a(0.25f).b(12).colors(DRAGON_GOLD, DRAGON_BLUE).life(12).send(level());
            sound(GWSounds.BUFF, 1.3f, 1.2f);
        }
    });

    /** Balmung: Phantasmal greatsword, anti-army. */
    private final ServantAction balmung = act("skill3", 25).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.siegfried.balmung");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.8f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.8, 0)).a(8f).b(4).color(DRAGON_GOLD).life(25).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 12 && tg != null) {
            sound(GWSounds.LASER, 2f, 1.1f);
            sound(GWSounds.SLAM, 1.5f, 1f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.8, 0)).normalize();
            for (int i = 0; i < 15; i++) {
                Vec3 p = position().add(0, 1.8, 0).add(d.scale(i * 1.5));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(4)).a(0.25f).b(3).colors(DRAGON_BLUE, DRAGON_GOLD).life(8).variant(1).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.8, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 2.5)) {
                float mult = 2.5f + (fafnirActive ? 0.5f : 0);
                if (strike(e, magicPower() * mult, magicSource(null), 1.3, true)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 1.0, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 300, 1));
                }
            }
            Vfx.of(VfxKind.BURST, tg.position().add(0, tg.getBbHeight() * 0.5, 0)).a(0.3f).b(15).colors(DRAGON_GOLD, BALMUNG_SILVER).life(15).send(level());
            Vfx.shake(level(), position(), 1.2f, 80, 25);
        }
    });

    /** Balmung - Full Release: The sword that twilight of the gods. */
    private final ServantAction np = act("np", 110).rooted().cinematic().onTick(this::npTick);

    public SiegfriedEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.SIEGFRIED;
    }

    protected float magicPower() {
        return attackDamage() * (fafnirActive ? 1.5f : 1.4f);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        if (backVulnerable > 0) backVulnerable--;
        if (fafnirActive && backVulnerable <= 0) fafnirActive = false;
        // Dragon particles
        if (tickCount % 30 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.6 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.1, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(DRAGON_BLUE, DRAGON_GOLD).life(20).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (!fafnirActive && ready(armorOfFafnir) && random.nextInt(150) == 0) return armorOfFafnir;
        if (dist < 18 && ready(balmung) && random.nextInt(80) == 0) return balmung;
        if (dist < 14 && ready(dragonSlayer) && random.nextInt(100) == 0) return dragonSlayer;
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
            Vfx.npTitle(level(), position(), "grailwar.np.siegfried", DRAGON_BLUE, DRAGON_GOLD, 110);
            speak("grailwar.speech.siegfried.np1");
            sound(GWSounds.NP_CHARGE, 2.5f, 0.7f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(14f).b(3).d(16).colors(DRAGON_BLUE, DRAGON_GOLD).life(100).variant(Vfx.TEX_SUMMON).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(18f).color(0x301E4A8A).life(200).follow(this).send(level());
        }
        if (t == 22) speak("grailwar.speech.siegfried.np2");
        if (t == 25) {
            sound(GWSounds.LASER, 2.5f, 0.9f);
            sound(GWSounds.EXPLOSION, 2f, 0.8f);
            Vfx.of(VfxKind.PILLAR, position()).a(3f).b(50).colors(DRAGON_BLUE, DRAGON_GOLD).life(60).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(22).b(1).color(DRAGON_GOLD).life(35).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.6, 0), 1.5f, 128, DRAGON_BLUE, 50);
            Vfx.shake(level(), position(), 2.2f, 128, 50);
            // Balmung - anti-dragon/anti-army
            if (tg != null) {
                Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.6, 0)).normalize();
                for (int i = 0; i < 35; i++) {
                    Vec3 p = position().add(0, 1.6, 0).add(d.scale(i * 2.0));
                    Vfx.of(VfxKind.BEAM, p).dir(d.scale(6)).a(0.3f).b(4).colors(DRAGON_BLUE, DRAGON_GOLD).life(8).variant(1).send(level());
                }
                for (LivingEntity e : enemiesInCapsule(position().add(0, 1.6, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0).add(d.scale(70)), 3.5)) {
                    if (strike(e, magicPower() * 4.5f, npSource(), 2.5, true)) {
                        e.setDeltaMovement(e.getDeltaMovement().add(0, 1.5, 0));
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 2));
                        e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 1));
                    }
                }
            }
        }
        if (t >= 35 && t <= 100 && t % 5 == 0) {
            for (LivingEntity e : enemiesNear(position(), 25)) {
                if (strike(e, magicPower() * 2.5f, npSource(), 1.0, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
                }
            }
        }
    }
}