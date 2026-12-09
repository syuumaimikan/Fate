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
 * Orion - Archer (with Artemis).
 * Artois Argetes, Orion's Bow, Goddess's Blessing.
 * Hunter constellation, Artemis's beloved.
 */
public class OrionEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int STAR_WHITE = 0xFFFFFFFF, STAR_GOLD = 0xFFFFD700, ARTEMIS_BLUE = 0xFF4169E1, HUNTER_GREEN = 0xFF228B22;

    private int combo;
    private int comboTimer;
    private boolean artemisMode = false;

    private final ServantAction atk1 = act("attack1", 10).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SHOOT, 1.1f, 1.2f);
        if (t == 3 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.6, 0)).normalize();
            shootArrow(d, 2.5f, STAR_GOLD, STAR_WHITE, 1.0f);
            Vfx.of(VfxKind.SLASH, position().add(0, 1.6, 0).add(d.scale(1.5))).dir(d).a(0.1f).b(1).colors(STAR_GOLD, STAR_WHITE).life(6).send(level());
        }
    });
    private final ServantAction atk2 = act("attack2", 12).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SHOOT, 1.1f, 1.3f);
        if (t == 4 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.6, 0)).normalize();
            for (double offset : new double[]{-0.2, 0, 0.2}) {
                Vec3 d2 = new Vec3(d.x + offset * d.z, d.y, d.z - offset * d.x).normalize();
                shootArrow(d2, 2.3f, STAR_GOLD, ARTEMIS_BLUE, 0.8f);
            }
        }
    });
    private final ServantAction atk3 = act("attack3", 16).rooted().cooldown(8).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SHOOT, 1.2f, 1.1f);
        if (t == 6 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.6, 0)).normalize();
            shootArrow(d, 3.5f, ARTEMIS_BLUE, STAR_GOLD, 2.0f);
            Vfx.of(VfxKind.BEAM, position().add(0, 1.6, 0)).dir(d.scale(4)).a(0.2f).b(3).colors(ARTEMIS_BLUE, STAR_WHITE).life(8).variant(2).send(level());
            sound(GWSounds.LASER, 1.5f, 1.2f);
        }
    });

    /** Orion's Bow: Rapid fire star arrows. */
    private final ServantAction orionsBow = act("skill1", 20).rooted().cooldown(80).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.orion.bow");
            sound(GWSounds.NP_CHARGE, 1.5f, 0.9f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.6, 0)).a(5f).b(4).color(STAR_GOLD).life(20).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 10 && tg != null) {
            sound(GWSounds.SHOOT, 2f, 1.4f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.6, 0)).normalize();
            for (int i = 0; i < 15; i++) {
                Vec3 p = position().add(0, 1.6, 0).add(d.scale(i * 1.0 + random.nextDouble() * 0.5));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(3)).a(0.15f).b(2).colors(STAR_GOLD, STAR_WHITE).life(8).variant(1).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.6, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 1.8)) {
                if (strike(e, magicPower() * 1.8f, magicSource(null), 0.5, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 1));
                }
            }
        }
    });

    /** Goddess's Blessing: Artemis empowers Orion. */
    private final ServantAction goddessesBlessing = act("skill2", 25).rooted().cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.orion.blessing");
            sound(GWSounds.HOLY_CHOIR, 1.5f, 1f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(6f).color(0x404169E1).life(50).follow(this).send(level());
        }
        if (t == 12) {
            artemisMode = true;
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 2));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 1));
            addEffect(new MobEffectInstance(MobEffects.LUCK, 600, 2));
            heal(getMaxHealth() * 0.2f);
            // Artemis visual
            Vfx.of(VfxKind.PILLAR, position()).a(2f).b(30).colors(ARTEMIS_BLUE, STAR_WHITE).life(40).range(256).send(level());
            Vfx.of(VfxKind.BURST, position().add(0, 1.6, 0)).a(0.25f).b(15).colors(ARTEMIS_BLUE, STAR_GOLD).life(15).send(level());
            sound(GWSounds.BUFF, 1.4f, 1.1f);
            speak("grailwar.speech.orion.artemis_here");
        }
    });

    /** Hunter's Instinct: Evasion and critical sight. */
    private final ServantAction huntersInstinct = act("skill3", 18).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.orion.instinct");
            sound(GWSounds.MAGIC_CAST, 1.3f, 1.1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(6f).b(2).d(10).colors(HUNTER_GREEN, STAR_GOLD).life(18).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 9) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 1));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 2));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 2));
            // Mark all enemies
            for (LivingEntity e : enemiesNear(position(), 25)) {
                e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 400, 0));
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.6, 0)).a(0.2f).b(12).colors(HUNTER_GREEN, STAR_GOLD).life(12).send(level());
            sound(GWSounds.BUFF, 1.3f, 1.2f);
        }
    });

    /** Artois Argetes: The bow of the stars, Artemis's full power. */
    private final ServantAction np = act("np", 120).rooted().cinematic().onTick(this::npTick);

    public OrionEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.ORION;
    }

    protected float magicPower() {
        return attackDamage() * (artemisMode ? 1.8f : 1.4f);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Star particles
        if (tickCount % 30 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 3, 1.6 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 3))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.1, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(STAR_WHITE, STAR_GOLD).life(20).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 20 && ready(orionsBow) && random.nextInt(80) == 0) return orionsBow;
        if (!artemisMode && dist < 16 && ready(goddessesBlessing) && random.nextInt(120) == 0) return goddessesBlessing;
        if (dist < 18 && ready(huntersInstinct) && random.nextInt(100) == 0) return huntersInstinct;
        if (dist <= 18 && cooldowns.getInt("ranged") <= 0) {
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
            Vfx.npTitle(level(), position(), "grailwar.np.orion", STAR_GOLD, ARTEMIS_BLUE, 120);
            speak("grailwar.speech.orion.np1");
            sound(GWSounds.NP_CHARGE, 2.5f, 0.7f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(16f).b(3).d(18).colors(STAR_GOLD, ARTEMIS_BLUE).life(110).variant(Vfx.TEX_SUMMON).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(20f).color(0x30FFD700).life(200).follow(this).send(level());
        }
        if (t == 25) speak("grailwar.speech.orion.np2");
        if (t == 28) {
            sound(GWSounds.SHOOT, 3f, 1.3f);
            sound(GWSounds.LASER, 2.5f, 1f);
            Vfx.of(VfxKind.PILLAR, position()).a(3f).b(60).colors(STAR_GOLD, ARTEMIS_BLUE).life(80).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(22).b(1).color(STAR_GOLD).life(40).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.6, 0), 1.6f, 128, STAR_GOLD, 50);
            Vfx.shake(level(), position(), 2.2f, 128, 50);
            // Star rain
            if (tg != null) {
                Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.6, 0)).normalize();
                for (int i = 0; i < 40; i++) {
                    Vec3 p = position().add(0, 1.6, 0).add(d.scale(i * 2.0));
                    Vfx.of(VfxKind.BEAM, p).dir(d.scale(6)).a(0.3f).b(4).colors(STAR_GOLD, ARTEMIS_BLUE).life(8).variant(1).send(level());
                }
                for (LivingEntity e : enemiesInCapsule(position().add(0, 1.6, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0).add(d.scale(80)), 3.0)) {
                    if (strike(e, magicPower() * 4.5f, npSource(), 2.2, true)) {
                        e.setDeltaMovement(e.getDeltaMovement().add(0, 1.5, 0));
                        e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 400, 0));
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 2));
                    }
                }
            }
            // Stars fall everywhere
            for (LivingEntity e : enemiesNear(position(), 22)) {
                if (strike(e, magicPower() * 3.0f, npSource(), 1.5, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0));
                }
            }
        }
        if (t >= 40 && t <= 110 && t % 5 == 0) {
            for (LivingEntity e : enemiesNear(position(), 25)) {
                if (strike(e, magicPower() * 2.0f, npSource(), 0.8, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
                }
            }
        }
    }
}