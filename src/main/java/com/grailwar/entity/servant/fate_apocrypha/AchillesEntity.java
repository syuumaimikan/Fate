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
 * Achilles - Rider of Red.
 * Troias Tragoudi, Akhilleus Kosmos, Dromeus Komete.
 * Invulnerable except heel, chariot, speed.
 */
public class AchillesEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int GREEK_BRONZE = 0xFFCD7F32, GREEK_GOLD = 0xFFFFD700, HEEL_RED = 0xFFDC143C, CHARIOT_SILVER = 0xFFC0C0C0;

    private int combo;
    private int comboTimer;
    private boolean chariotActive = false;
    private int heelVulnerable = 0;

    private final ServantAction atk1 = act("attack1", 8).rooted().cooldown(1).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.1f, 1.3f);
        if (t == 2) swing(3.0, 70, 1.0f, 0.4, new Vec3(0.5, 0, 0.3), new Vec3(0, 0, 1), 110, 1.0f, GREEK_BRONZE, GREEK_GOLD);
    });
    private final ServantAction atk2 = act("attack2", 8).rooted().cooldown(1).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.1f, 1.4f);
        if (t == 2) swing(3.0, 70, 1.0f, 0.4, new Vec3(-0.5, 0, 0.3), new Vec3(0, 0.1, 1), 100, 1.0f, GREEK_BRONZE, GREEK_GOLD);
    });
    private final ServantAction atk3 = act("attack3", 14).rooted().cooldown(4).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1.1f);
        if (t == 5) {
            Vec3 c = local(0, 0, 3.0);
            VfxMath.slash(position().add(0, 1.3, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 150, 3.0f, GREEK_BRONZE, CHARIOT_SILVER, 10).send(level());
            slam(c, 3.0, 1.5f, 1.1, GREEK_BRONZE, 0.5f);
            sound(GWSounds.SLAM, 0.9f, 1.2f);
        }
    });

    /** Dromeus Komete: Speed of the comet, massive movement boost. */
    private final ServantAction dromeusKomete = act("skill1", 15).rooted().cooldown(80).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.achilles.dromeus");
            sound(GWSounds.BUFF, 1.3f, 1.3f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(5f).b(2).d(8).colors(GREEK_GOLD, GREEK_BRONZE).life(15).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 7) {
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 3));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 1));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 2));
            Vfx.of(VfxKind.BURST, position().add(0, 1.3, 0)).a(0.2f).b(15).colors(GREEK_GOLD, CHARIOT_SILVER).life(12).send(level());
            sound(GWSounds.BUFF, 1.2f, 1.3f);
        }
    });

    /** Troias Tragoudi: Chariot of Achilles, tramples enemies. */
    private final ServantAction troiasTragoudi = act("skill2", 30).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.achilles.chariot");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.8f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(8f).b(4).color(GREEK_GOLD).life(25).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 15) {
            chariotActive = true;
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 500, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 500, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 500, 1));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 500, 2));
            // Summon chariot phantom
            com.grailwar.entity.misc.PegasusEntity chariot = new com.grailwar.entity.misc.PegasusEntity(level(), this);
            chariot.moveTo(position().add(forward().scale(3)));
            level().addFreshEntity(chariot);
            Vfx.of(VfxKind.PILLAR, position()).a(2f).b(30).colors(GREEK_GOLD, CHARIOT_SILVER).life(50).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(15).b(1).color(GREEK_GOLD).life(25).send(level());
            sound(GWSounds.EXPLOSION, 1.5f, 0.9f);
            speak("grailwar.speech.achilles.chariot_ride");
        }
    });

    /** Akhilleus Kosmos: The shield that is a world, absolute defense. */
    private final ServantAction akhilleusKosmos = act("skill3", 25).rooted().cooldown(200).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.achilles.kosmos");
            sound(GWSounds.SHIELD, 1.8f, 0.8f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(8f).color(0x40CD7F32).life(80).follow(this).send(level());
        }
        if (t == 12) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 4)); // Near invulnerable
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 3));
            heal(getMaxHealth() * 0.2f);
            // Heel becomes vulnerable
            heelVulnerable = 400;
            Vfx.of(VfxKind.BURST, position().add(0, 1.3, 0)).a(0.35f).b(20).colors(GREEK_BRONZE, GREEK_GOLD).life(20).send(level());
            sound(GWSounds.BUFF, 1.5f, 1f);
            speak("grailwar.speech.achilles.kosmos_active");
        }
    });

    /** Akhilleus Kosmos - Troias Tragoudi: Chariot charges through the world-shield. */
    private final ServantAction np = act("np", 110).rooted().cinematic().onTick(this::npTick);

    public AchillesEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.ACHILLES;
    }

    protected float magicPower() {
        return attackDamage() * (chariotActive ? 1.8f : 1.4f);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        if (heelVulnerable > 0) heelVulnerable--;
        // Chariot particles
        if (chariotActive && tickCount % 20 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 3, 0.5, (random.nextDouble() - 0.5) * 3))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.2, 0.1, (random.nextDouble() - 0.5) * 0.2))
                    .a(0.1f).b(1).colors(GREEK_GOLD, CHARIOT_SILVER).life(15).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 12 && ready(dromeusKomete) && random.nextInt(80) == 0) return dromeusKomete;
        if (!chariotActive && dist < 16 && ready(troiasTragoudi) && random.nextInt(100) == 0) return troiasTragoudi;
        if (dist < 10 && ready(akhilleusKosmos) && (getHealth() < getMaxHealth() * 0.5f || random.nextInt(150) == 0)) return akhilleusKosmos;
        if (dist <= 3.5 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 25;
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
            Vfx.npTitle(level(), position(), "grailwar.np.achilles", GREEK_GOLD, GREEK_BRONZE, 110);
            speak("grailwar.speech.achilles.np1");
            sound(GWSounds.NP_CHARGE, 2.5f, 0.7f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(14f).b(3).d(16).colors(GREEK_GOLD, CHARIOT_SILVER).life(100).variant(Vfx.TEX_SUMMON).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(18f).color(0x30FFD700).life(200).follow(this).send(level());
        }
        if (t == 22) speak("grailwar.speech.achilles.np2");
        if (t == 25) {
            sound(GWSounds.EXPLOSION, 2f, 0.8f);
            sound(GWSounds.SLAM, 2f, 1f);
            Vfx.of(VfxKind.PILLAR, position()).a(3f).b(50).colors(GREEK_GOLD, CHARIOT_SILVER).life(60).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(25).b(1).color(GREEK_GOLD).life(40).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.3, 0), 1.5f, 128, GREEK_GOLD, 50);
            Vfx.shake(level(), position(), 2.5f, 128, 50);
            // Chariot charge through everything
            if (tg != null) {
                Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.3, 0)).normalize();
                for (int i = 0; i < 40; i++) {
                    Vec3 p = position().add(0, 1.3, 0).add(d.scale(i * 2.5));
                    Vfx.of(VfxKind.BEAM, p).dir(d.scale(6)).a(0.3f).b(4).colors(GREEK_GOLD, GREEK_BRONZE).life(8).variant(1).send(level());
                }
                for (LivingEntity e : enemiesInCapsule(position().add(0, 1.3, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0).add(d.scale(100)), 4.0)) {
                    if (strike(e, magicPower() * 4.5f, npSource(), 2.5, true)) {
                        e.setDeltaMovement(e.getDeltaMovement().add(0, 2.0, 0).add(d.scale(-1.0)));
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 2));
                    }
                }
            }
            // World shield explosion
            for (LivingEntity e : enemiesNear(position(), 25)) {
                if (strike(e, magicPower() * 3.0f, npSource(), 1.5, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 1));
                }
            }
            chariotActive = false;
        }
        if (t >= 35 && t <= 100 && t % 5 == 0) {
            for (LivingEntity e : enemiesNear(position(), 28)) {
                if (strike(e, magicPower() * 2.0f, npSource(), 0.8, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
                }
            }
        }
    }
}