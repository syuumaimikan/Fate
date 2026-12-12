package com.grailwar.entity.servant.fate_go;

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
 * Mash Kyrielight - Shielder.
 * Lord Camelot, Mold Camelot, Ortinax.
 * Demi-Servant fused with Galahad, shield of the round table.
 */
public class MashEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int SHIELD_BLUE = 0xFF4682B4, SHIELD_WHITE = 0xFFFFFFFF, CAMELOT_GOLD = 0xFFFFD700, ORTINAX_PURPLE = 0xFF8A2BE2;

    private int combo;
    private int comboTimer;
    private boolean ortinaxMode = false;

    private final ServantAction atk1 = act("attack1", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1f, 1.1f);
        if (t == 4) swing(3.0, 70, 1.0f, 0.5, new Vec3(0.5, 0, 0.3), new Vec3(0, 0, 1), 120, 1.0f, SHIELD_BLUE, SHIELD_WHITE);
    });
    private final ServantAction atk2 = act("attack2", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1f, 1.2f);
        if (t == 4) swing(3.0, 70, 1.0f, 0.5, new Vec3(-0.5, 0, 0.3), new Vec3(0, 0.1, 1), 110, 1.0f, SHIELD_BLUE, SHIELD_WHITE);
    });
    private final ServantAction atk3 = act("attack3", 16).rooted().cooldown(6).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1f);
        if (t == 6) {
            Vec3 c = local(0, 0, 3.2);
            VfxMath.slash(position().add(0, 1.4, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 150, 3.0f, SHIELD_BLUE, CAMELOT_GOLD, 10).send(level());
            slam(c, 3.0, 1.5f, 1.1, SHIELD_BLUE, 0.5f);
            sound(GWSounds.SLAM, 0.9f, 1.2f);
        }
    });

    /** Mold Camelot: Deploy shield to protect allies. */
    private final ServantAction moldCamelot = act("skill1", 22).rooted().cooldown(100).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.mash.mold_camelot");
            sound(GWSounds.SHIELD, 1.3f, 1f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(8f).color(0x404682B4).life(60).follow(this).send(level());
        }
        if (t == 11) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 2));
            // Protect allies
            for (LivingEntity e : alliesNear(position(), 10)) {
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 1));
                e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 1));
                e.heal(getMaxHealth() * 0.1f);
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.4, 0)).a(0.25f).b(15).colors(SHIELD_BLUE, SHIELD_WHITE).life(15).send(level());
            sound(GWSounds.BUFF, 1.3f, 1.1f);
        }
    });

    /** Lord Camelot: Absolute defense, reflects all attacks. */
    private final ServantAction lordCamelot = act("skill2", 28).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.mash.lord_camelot");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.8f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(10f).b(2).d(14).colors(SHIELD_BLUE, CAMELOT_GOLD).life(25).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 14) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 300, 4)); // Near absolute
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 300, 3)); // Reflect
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 300, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 300, 3));
            heal(getMaxHealth() * 0.25f);
            Vfx.of(VfxKind.BURST, position().add(0, 1.4, 0)).a(0.3f).b(20).colors(SHIELD_BLUE, CAMELOT_GOLD).life(20).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(10).b(1).color(SHIELD_BLUE).life(20).send(level());
            sound(GWSounds.BUFF, 1.5f, 1f);
            speak("grailwar.speech.mash.lord_camelot_active");
        }
    });

    /** Ortinax: Activates Ortinax armor for enhanced combat. */
    private final ServantAction ortinax = act("skill3", 30).rooted().cooldown(240).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.mash.ortinax");
            sound(GWSounds.NP_CHARGE, 2f, 0.7f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(8f).b(4).color(ORTINAX_PURPLE).life(30).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 15) {
            ortinaxMode = true;
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 500, 2));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 500, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 500, 1));
            heal(getMaxHealth() * 0.2f);
            Vfx.of(VfxKind.PILLAR, position()).a(2f).b(40).colors(ORTINAX_PURPLE, SHIELD_BLUE).life(60).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(15).b(1).color(ORTINAX_PURPLE).life(30).send(level());
            Vfx.flash(level(), position().add(0, 1.5, 0), 1.2f, 128, ORTINAX_PURPLE, 40);
            sound(GWSounds.EXPLOSION, 1.5f, 0.9f);
            speak("grailwar.speech.mash.ortinax_active");
        }
    });

    /** Lord Camelot - Full Release: The shield that protects all. */
    private final ServantAction np = act("np", 110).rooted().cinematic().clashGuard(25, 0xFFAFC6FF).onTick(this::npTick);

    public MashEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.MASH;
    }

    protected float magicPower() {
        return attackDamage() * (ortinaxMode ? 1.7f : 1.3f);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Shield particles
        if (tickCount % 35 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.4 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.1, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(SHIELD_BLUE, SHIELD_WHITE).life(20).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 12 && ready(moldCamelot) && random.nextInt(80) == 0) return moldCamelot;
        if (dist < 10 && ready(lordCamelot) && (getHealth() < getMaxHealth() * 0.6f || random.nextInt(120) == 0)) return lordCamelot;
        if (!ortinaxMode && dist < 14 && ready(ortinax) && (getHealth() < getMaxHealth() * 0.5f || random.nextInt(150) == 0)) return ortinax;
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
            Vfx.npTitle(level(), position(), "grailwar.np.mash", SHIELD_BLUE, CAMELOT_GOLD, 90);
            sound(GWSounds.NP_CHARGE, 1.65f, 0.9f);
        }
        if (tick == 25) {
            Vec3 wall = local(0, 0, 3.2);
            Vfx.of(VfxKind.CAMELOT_GATE, wall).dir(forward()).a(8).b(7)
                    .colors(SHIELD_BLUE, CAMELOT_GOLD).life(80).range(100).send(level());
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.06, 0)).a(7).b(3).d(9)
                    .colors(SHIELD_BLUE, CAMELOT_GOLD).life(80).variant(Vfx.TEX_RUNE).send(level());
            Vfx.shockwave(level(), wall, 7.5f, SHIELD_BLUE, 19, true);
            sound(GWSounds.SHIELD, 1.8f, 0.8f);
        }
        if (tick < 25 || tick > 100 || (tick - 25) % 10 != 0) return;
        addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 22, 4, false, false));
        for (LivingEntity ally : alliesNear(position(), 7)) {
            ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 22, 4, false, false));
        }
    }
}
