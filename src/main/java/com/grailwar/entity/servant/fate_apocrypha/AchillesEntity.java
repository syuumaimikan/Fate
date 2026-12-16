package com.grailwar.entity.servant.fate_apocrypha;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.core.ServantType;
import com.grailwar.particle.FxOptions;
import com.grailwar.registry.GWParticles;
import com.grailwar.registry.GWSounds;
import com.grailwar.util.FxUtil;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import com.grailwar.vfx.VfxMath;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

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
    private Vec3 chariotDirection = Vec3.ZERO;
    private boolean chariotBlocked;
    private final Set<UUID> chariotHits = new HashSet<>();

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

    /** Dromeus Komete - Ascension: The comet's true speed, transcending space. */
    private final ServantAction dromeusAscension = act("skill4", 20).cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.achilles.dromeus_ascension");
            sound(GWSounds.BUFF, 1.8f, 1.2f);
            sound(GWSounds.WIND_BURST, 1.5f, 0.7f);
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(6).b(1).color(GREEK_GOLD).life(14).send(level());
        }
        if (t >= 2 && t <= 14) {
            setNoGravity(true);
            Vec3 d = aimDir();
            if (d.horizontalDistance() < 0.1) d = forward();
            dashTo(aim(), 5.0);
            if (t % 2 == 0) {
                FxUtil.particle(level(), GWParticles.SPARK.get().opt(GREEK_GOLD, 0.5f, 12, -0.02f, 0.85f, FxOptions.GLOWY | FxOptions.ANIMATED),
                        getX(), getY() + 1, getZ(), 10, 0.5, 0.6, 0.5, 0.05);
            }
            if (t % 3 == 0 && tg != null) {
                strike(tg, attackDamage() * 1.5f, meleeSource(), 1.5, true);
            }
        }
        if (t == 16) {
            setNoGravity(false);
            setDeltaMovement(getDeltaMovement().multiply(0.15, 1, 0.15));
            sound(GWSounds.SWING_HEAVY, 1.2f, 1.1f);
            swing(4.0, 90, 1.5f, 1.0, new Vec3(1, 0.2, 0.3), new Vec3(0, 0, 1), 160, 1.4f, GREEK_BRONZE, CHARIOT_SILVER);
            Vfx.of(VfxKind.SHOCKWAVE, local(0, 1.2, 1.8)).dir(forward()).a(5f).b(1).color(GREEK_GOLD).life(12).send(level());
        }
    });

    /** Troias Tragoudi - Phthia: The chariot of the father, divine steeds of Peleus. */
    private final ServantAction troiasPhthia = act("skill5", 35).rooted().cooldown(250).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.achilles.phthia");
            sound(GWSounds.NP_CHARGE, 2f, 0.7f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(10f).b(5).colors(GREEK_GOLD, CHARIOT_SILVER).life(30).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 20) {
            chariotActive = true;
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 3));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 3));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 2));
            addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 4));
            Vfx.of(VfxKind.PILLAR, position()).a(3f).b(50).colors(GREEK_GOLD, CHARIOT_SILVER).life(80).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(20).b(1).color(GREEK_GOLD).life(30).send(level());
            Vfx.of(VfxKind.ACHILLES_CHARIOT, position()).dir(forward()).follow(this).life(120).range(256).send(level());
            sound(GWSounds.EXPLOSION, 1.8f, 0.8f);
            speak("grailwar.speech.achilles.chariot_ride");
            Vfx.flash(level(), position(), 1.5f, 100, 0xFFFFD700, 20);
        }
    });

    /** Akhilleus Kosmos - Aegis: The world-shield's true form, reflecting all. */
    private final ServantAction akhilleusAegis = act("skill6", 30).rooted().cinematic().cooldown(280).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.achilles.aegis");
            sound(GWSounds.SHIELD, 2f, 0.7f);
            sound(GWSounds.HOLY_CHOIR, 1.5f, 0.9f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(12f).color(0x60CD7F32).life(120).follow(this).send(level());
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(15f).b(3).d(20).colors(GREEK_BRONZE, GREEK_GOLD).life(28).variant(Vfx.TEX_RUNE).send(level());
        }
        if (t == 15) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 5)); // Near absolute
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 3));
            addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 5));
            addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 0));
            addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 600, 0));
            heal(getMaxHealth() * 0.3f);
            // Reflect damage back to attackers
            for (LivingEntity e : enemiesNear(position(), 12)) {
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 2));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 2));
                Vfx.burst(level(), e.position().add(0, 1, 0), Vfx.P_SPARK, 8, 0.2f, 0.2f, GREEK_BRONZE, 16);
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.3, 0)).a(0.5f).b(25).colors(GREEK_BRONZE, GREEK_GOLD).life(25).send(level());
            Vfx.flash(level(), position(), 1.8f, 120, 0xFFFFD700, 25);
            sound(GWSounds.BUFF, 2f, 1.1f);
            speak("grailwar.speech.achilles.aegis_active");
        }
    });

    /** Troias Tragōidia: the three-horse chariot charges along its chosen path. */
    private final ServantAction np = act("np", 92).rooted().cinematic().freeFacing().noGravity().onTick(this::npTick);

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
        if (dist > 8 && dist < 25 && ready(dromeusAscension) && random.nextInt(120) == 0) return dromeusAscension;
        if (!chariotActive && dist < 18 && ready(troiasPhthia) && random.nextInt(180) == 0) return troiasPhthia;
        if (dist < 12 && ready(akhilleusAegis) && (getHealth() < getMaxHealth() * 0.4f || random.nextInt(200) == 0)) return akhilleusAegis;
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
            Vec3 aim = actionAim.subtract(position());
            chariotDirection = new Vec3(aim.x, 0, aim.z).normalize();
            if (chariotDirection.lengthSqr() < 0.01) chariotDirection = forward();
            faceToward(position().add(chariotDirection));
            chariotHits.clear();
            chariotBlocked = false;
            Vfx.npTitle(level(), position(), "grailwar.np.achilles", GREEK_GOLD, CHARIOT_SILVER, 92);
            speak("grailwar.speech.achilles.np1");
            sound(GWSounds.NP_CHARGE, 1.5f, 1.1f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1, 1)).a(4).b(3).colors(0xFF58D5FF, 0xFFFFFFFF).life(18).send(level());
        }
        if (t == 8) {
            Vfx.of(VfxKind.ACHILLES_CHARIOT, position()).dir(chariotDirection).follow(this).life(76).range(128).send(level());
            sound(GWSounds.WHOOSH, 1.4f, 1.15f);
        }
        if (t == 28) speak("grailwar.speech.achilles.np2");
        if (t >= 16 && t < 68 && t % 5 == 0) {
            sound(net.minecraft.sounds.SoundEvents.HORSE_GALLOP, 0.9f, 0.85f + (t % 10) * 0.025f);
        }
        if (t == 38) {
            sound(GWSounds.WHOOSH, 2.0f, 0.75f);
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(5).b(0.5f)
                    .colors(0xFF49CFFF, 0xFFFFFFFF).life(15).send(level());
        }
        if (t >= 38 && t < 68) {
            Vec3 previous = position();
            // Include the next movement step and the foremost horse's muzzle.
            Vec3 probe = previous.add(chariotDirection.scale(5.8)).add(0, 1, 0);
            boolean clear = level().clip(new ClipContext(previous.add(0, 1, 0), probe,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
            if (!clear || chariotBlocked) {
                if (!chariotBlocked) sound(GWSounds.SLAM, 1.3f, 0.9f);
                chariotBlocked = true;
                return;
            }
            move(net.minecraft.world.entity.MoverType.SELF, chariotDirection.scale(0.95));
            Vec3 current = position();
            // The horses lead the hull; sweep only the distance actually travelled.
            Vec3 start = previous.add(chariotDirection.scale(3.0)).add(0, 1, 0);
            Vec3 end = current.add(chariotDirection.scale(3.8)).add(0, 1, 0);
            for (LivingEntity enemy : enemiesInCapsule(start, end, 2.0)) {
                if (chariotHits.add(enemy.getUUID()) && strike(enemy, magicPower() * 4.5f, npSource(), 1.4, true)) {
                    Vfx.of(VfxKind.BURST, enemy.position().add(0, 1, 0)).a(0.5f).b(12)
                            .colors(0xFF71DFFF, 0xFFFFFFFF).life(12).send(level());
                    sound(GWSounds.SLAM, 1.0f, 1.1f);
                }
            }
            if (t % 4 == 0) Vfx.of(VfxKind.BURST, previous.add(0, 0.25, 0)).dir(chariotDirection.scale(-0.2))
                    .a(0.14f).b(5).colors(0xFF5ACDFF, 0xFFFFFFFF).life(12).send(level());
        }
        if (t == 68) {
            sound(GWSounds.EXPLOSION, 1.5f, 1.1f);
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(6).b(0.7f)
                    .colors(0xFF38C2FF, 0xFFFFFFFF).life(18).send(level());
            Vfx.shake(level(), position(), 0.8f, 48, 10);
            chariotActive = false;
        }
    }
}
