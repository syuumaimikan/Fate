package com.grailwar.entity.servant.tsukihime_knk;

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
 * Soujuurou Shizuki - Assassin/Saber hybrid / "Ordinary High School Student".
 * No magecraft, but superhuman physical abilities, "Retrograde Canal" instinct.
 * Can perceive and counter magecraft through pure physical prowess.
 */
public class SoujuurouEntity extends ServantEntity {
    public static final int PLAIN_BLUE = 0xFF4169E1, ORDINARY_GRAY = 0xFF808080, RETROGRADE_GOLD = 0xFFFFD700, HEAT_HAZE_ORANGE = 0xFFFF8C00, BLOOD_RED = 0xFFDC143C;

    private int combo;
    private int comboTimer;
    private int retrogradeStacks = 0;
    private boolean heatHazeActive = false;

    private final ServantAction atk1 = act("attack1", 6).rooted().cooldown(0).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.3f, 1.4f);
        if (t == 2 && tg != null) {
            VfxMath.slash(position().add(0, 1.5, 0), dirLocal(0.5, 0, 0.3), dirLocal(0, 0, 1), 90, 2.2f, PLAIN_BLUE, ORDINARY_GRAY, 6).send(level());
            strike(tg, attackDamage() * 1.0f, meleeSource(), 0.3, false);
        }
    });
    private final ServantAction atk2 = act("attack2", 6).rooted().cooldown(0).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.3f, 1.5f);
        if (t == 2 && tg != null) {
            VfxMath.slash(position().add(0, 1.5, 0), dirLocal(-0.5, 0, 0.3), dirLocal(0, 0.1, 1), 100, 2.4f, HEAT_HAZE_ORANGE, PLAIN_BLUE, 7).send(level());
            strike(tg, attackDamage() * 1.1f, meleeSource(), 0.4, false);
        }
    });
    private final ServantAction atk3 = act("attack3", 10).rooted().cooldown(3).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1.1f, 1.2f);
        if (t == 3 && tg != null) {
            // Retrograde Canal - perfect counter
            Vec3 c = local(0, 0, 3.0);
            slam(c, 2.5, 1.6f, 1.0, RETROGRADE_GOLD, 0.4f);
            sound(GWSounds.CLANG, 1.0f, 1.3f);
        }
    });

    /** Retrograde Canal: Instinctive perception of magecraft, perfect counter. */
    private final ServantAction retrogradeCanal = act("skill1", 18).rooted().cooldown(90).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.soujuurou.retrograde");
            sound(GWSounds.MAGIC_CAST, 1.2f, 1.1f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(5f).b(3).color(RETROGRADE_GOLD).life(16).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 9) {
            retrogradeStacks = Math.min(5, retrogradeStacks + 1);
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, retrogradeStacks));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, retrogradeStacks));
            addEffect(new MobEffectInstance(MobEffects.LUCK, 400, 2));
            // Anti-magic field
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(8f).color(0x30FFD700).life(400).follow(this).send(level());
            sound(GWSounds.BUFF, 1.4f, 1.2f);
            speak("grailwar.speech.soujuurou.retrograde_active");
        }
    });

    /** Heat Haze: Superhuman speed, afterimages confuse enemies. */
    private final ServantAction heatHaze = act("skill2", 20).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.soujuurou.heat_haze");
            sound(GWSounds.WHOOSH, 1.5f, 1.3f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(6f).b(2).d(10).colors(HEAT_HAZE_ORANGE, ORDINARY_GRAY).life(18).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 10) {
            this.heatHazeActive = true;
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 500, 3));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 500, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 500, 1));
            // Afterimage effect
            for (int i = 0; i < 5; i++) {
                Vec3 p = position().add((random.nextDouble() - 0.5) * 2, random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2);
                Vfx.of(VfxKind.BURST, p).a(0.3f).b(8).colors(HEAT_HAZE_ORANGE, PLAIN_BLUE).life(12).send(level());
            }
            sound(GWSounds.BUFF, 1.5f, 1.3f);
        }
    });

    /** Ordinary Life: The ultimate defense - treating everything as "ordinary" to reject it. */
    private final ServantAction ordinaryLife = act("skill3", 25).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.soujuurou.ordinary");
            sound(GWSounds.HOLY_CHOIR, 1.3f, 1f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(10f).color(0x40808080).life(80).follow(this).send(level());
        }
        if (t == 12) {
            heal(getMaxHealth() * 0.3f);
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 3));
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 2));
            // Reject all debuffs
            removeAllEffects();
            Vfx.of(VfxKind.BURST, position().add(0, 1.5, 0)).a(0.4f).b(18).colors(ORDINARY_GRAY, RETROGRADE_GOLD).life(18).send(level());
            sound(GWSounds.HEAL, 1.8f, 1.1f);
            speak("grailwar.speech.soujuurou.ordinary_active");
        }
    });

    /** "I'm just an ordinary high school student" - Reality denial punch. */
    private final ServantAction np = act("np", 57).rooted().cinematic().onTick(this::npTick);

    public SoujuurouEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.SOUJUUROU;
    }

    protected float magicPower() {
        float mult = 1.3f + retrogradeStacks * 0.15f;
        if (heatHazeActive) mult *= 1.5f;
        return attackDamage() * mult;
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Ordinary particles - subtle, barely visible
        if (tickCount % 40 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 1.5, 1.5 + random.nextDouble() * 1.5, (random.nextDouble() - 0.5) * 1.5))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.05, 0.05, (random.nextDouble() - 0.5) * 0.05))
                    .a(0.05f).b(1).colors(ORDINARY_GRAY, PLAIN_BLUE).life(15).send(level());
        }
        // Retrograde stacks decay
        if (tickCount % 600 == 0 && retrogradeStacks > 0) retrogradeStacks--;
        // Heat haze expiry
        if (heatHazeActive && !hasEffect(MobEffects.MOVEMENT_SPEED)) heatHazeActive = false;
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (retrogradeStacks < 2 && ready(retrogradeCanal) && random.nextInt(80) == 0) return retrogradeCanal;
        if (!heatHazeActive && dist < 12 && ready(heatHaze) && random.nextInt(100) == 0) return heatHaze;
        if (getHealth() < getMaxHealth() * 0.6f && ready(ordinaryLife) && random.nextInt(120) == 0) return ordinaryLife;
        if (dist <= 3.5 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 20;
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
            Vfx.npTitle(level(), position(), "grailwar.np.soujuurou", PLAIN_BLUE, RETROGRADE_GOLD, 52);
            sound(GWSounds.HEARTBEAT, 1.31f, 0.82f);
        }
        if (tick == 4) {
            // his stance: the ground cracks under his feet and the air round him shimmers like heat
            for (int i = 0; i < 6; i++) {
                Vec3 d = forward().yRot((float) (i * Math.PI / 3 + 0.3));
                Vfx.of(VfxKind.LIGHTNING, position().add(0, 0.06, 0)).dir(d.scale(2.2 + random.nextDouble()))
                        .a(0.05f).b(0.35f).colors(ORDINARY_GRAY, 0xFFEFF4F4).life(40).send(level());
            }
            Vfx.of(VfxKind.AURA, position()).a(1.1f).color(0x66EFF4F4).variant(Vfx.P_SMOKE).life(26).follow(this).send(level());
            Vfx.timeDilation(level(), position(), 0.6f, 20, 0.5f, 0.3f, 0.4f);
            sound(GWSounds.EARTH, 0.9f, 1.4f);
        }
        if (target == null || !target.isAlive() || !hasLineOfSight(target)) return;
        if (tick == 16 && distanceToSqr(target) <= 12 * 12) {
            Vec3 near = target.position().subtract(forward().scale(1.38));
            Vec3 was = position();
            if (level().noCollision(this, getBoundingBox().move(near.subtract(position())))) {
                blinkTo(near);
                Vfx.of(VfxKind.BEAM, was.add(0, 1, 0)).dir(near.subtract(was)).a(0.3f).b(2).colors(0xFFEFF4F4, PLAIN_BLUE).life(6).variant(2).send(level());
                sound(GWSounds.WHOOSH, 1.2f, 1.3f);
            }
        }
        if (tick == 20) {
            Vfx.of(VfxKind.GATHER, local(0.3, 1.3, 0.7)).a(1.8f).b(2).colors(0xFFEFF4F4, RETROGRADE_GOLD).life(6).send(level());
        }
        if (tick == 24 && distanceToSqr(target) < 3.2 * 3.2) {
            Vec3 at = target.getBoundingBox().getCenter();
            Vfx.of(VfxKind.SHOCKWAVE, at).dir(forward()).a(1.25f).color(0xFFEFF4F4).life(9).send(level());
            Vfx.burst(level(), at, Vfx.P_SPARK, 20, 0.25f, 0.19f, RETROGRADE_GOLD, 11);
            // everything the fist carries goes into one point, and out through the far side
            Vfx.of(VfxKind.MACH_RINGS, at.subtract(forward().scale(0.5))).dir(forward()).a(1.3f).b(5)
                    .colors(0xFFEFF4F4, RETROGRADE_GOLD).life(14).range(96).send(level());
            Vfx.of(VfxKind.TORRENT, at).dir(forward().scale(12)).a(1.6f).colors(0xFFEFF4F4, PLAIN_BLUE).life(14).range(96).send(level());
            Vfx.shockwave(level(), position().add(0, 0.1, 0), 6f, 0xFFEFF4F4, 16, true);
            for (int i = 0; i < 6; i++) {
                Vec3 d = forward().yRot((float) (i * Math.PI / 3));
                Vfx.of(VfxKind.LIGHTNING, position().add(0, 0.06, 0)).dir(d.scale(3.5 + random.nextDouble() * 1.5))
                        .a(0.06f).b(0.4f).colors(ORDINARY_GRAY, 0xFFFFFFFF).life(30).send(level());
            }
            Vfx.impactFrame(level(), at, Vfx.INK_MONO, 5);
            Vfx.flash(level(), at, 0.6f, 40, 0xFFFFFFFF, 6);
            Vfx.shake(level(), at, 1.6f, 40, 14);
            sound(GWSounds.BIG_IMPACT, 1.6f, 0.82f);
            sound(GWSounds.SLAM, 1.4f, 1.1f);
            strike(target, attackDamage() * 5.9f, npSource(), 2.2, true);
            setHealth(Math.max(1, getHealth() - getMaxHealth() * 0.35f));
            addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1));
        }
    }
}
