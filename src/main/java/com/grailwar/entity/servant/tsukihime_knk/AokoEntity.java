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
 * Aoko Aozaki - Caster/Magic Blue.
 * Magic Blue (Fifth Magic), Starmine, Flat Snark.
 * User of the Fifth True Magic - Magic Blue.
 */
public class AokoEntity extends com.grailwar.entity.servant.tsukihime_knk.ArcueidEntity {
    // Reusing some base from Arcueid but with different mechanics
    public static final int MAGIC_BLUE = 0xFF0000FF, STAR_GOLD = 0xFFFFD700, STARMINE_ORANGE = 0xFFFF8C00, FLAT_SNARK_PURPLE = 0xFF8A2BE2;

    private int combo;
    private int comboTimer;
    private int magicReserves = 3;

    private final ServantAction atk1 = act("attack1", 10).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.1f, 1.2f);
        if (t == 3 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            shootMagicBullet(d, 2.5f, MAGIC_BLUE, STAR_GOLD, 1.0f);
        }
    });
    private final ServantAction atk2 = act("attack2", 12).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.1f, 1.3f);
        if (t == 4 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            for (double offset : new double[]{-0.3, 0, 0.3}) {
                Vec3 d2 = new Vec3(d.x + offset * d.z, d.y, d.z - offset * d.x).normalize();
                shootMagicBullet(d2, 2.3f, MAGIC_BLUE, STAR_GOLD, 0.8f);
            }
        }
    });
    private final ServantAction atk3 = act("attack3", 16).rooted().cooldown(8).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.2f, 1.1f);
        if (t == 6 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            shootMagicBullet(d, 3.5f, STARMINE_ORANGE, STAR_GOLD, 2.0f);
            Vfx.of(VfxKind.BEAM, position().add(0, 1.5, 0)).dir(d.scale(4)).a(0.2f).b(3).colors(STARMINE_ORANGE, STAR_GOLD).life(8).variant(2).send(level());
            sound(GWSounds.LASER, 1.5f, 1.2f);
        }
    });

    private void shootMagicBullet(Vec3 dir, float speed, int color1, int color2, float damageMult) {
        // Magic bullet implementation would go here
    }

    /** Magic Blue: Fifth True Magic - manipulation of time/space. */
    private final ServantAction magicBlue = act("skill1", 25).rooted().cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.aoko.magic_blue");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.8f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(8f).b(4).color(MAGIC_BLUE).life(25).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 12) {
            magicReserves = Math.min(5, magicReserves + 1);
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, magicReserves));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 1));
            // Time manipulation - speed up self
            Vfx.of(VfxKind.BURST, position().add(0, 1.5, 0)).a(0.3f).b(15).colors(MAGIC_BLUE, STAR_GOLD).life(15).send(level());
            sound(GWSounds.BUFF, 1.5f, 1.1f);
            speak("grailwar.speech.aoko.magic_blue_active");
        }
    });

    /** Starmine: Explosive magic traps. */
    private final ServantAction starmine = act("skill2", 22).rooted().cooldown(100).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.aoko.starmine");
            sound(GWSounds.MAGIC_CAST, 1.3f, 1.1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(6f).b(2).d(10).colors(STARMINE_ORANGE, STAR_GOLD).life(20).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 11) {
            // Place starmine traps
            for (int i = 0; i < 5; i++) {
                double ang = random.nextDouble() * Math.PI * 2;
                double r = 3 + random.nextDouble() * 5;
                Vec3 trapPos = position().add(Math.cos(ang) * r, 0.1, Math.sin(ang) * r);
                Vfx.of(VfxKind.CIRCLE, trapPos).a(1.5f).b(1).d(3).colors(STARMINE_ORANGE, STAR_GOLD).life(600).variant(Vfx.TEX_SUMMON).send(level());
            }
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 1));
            Vfx.of(VfxKind.BURST, position().add(0, 1.5, 0)).a(0.25f).b(12).colors(STARMINE_ORANGE, MAGIC_BLUE).life(12).send(level());
            sound(GWSounds.BUFF, 1.3f, 1.2f);
        }
    });

    /** Flat Snark: Reality rewriting, unlocks potential. */
    private final ServantAction flatSnark = act("skill3", 28).rooted().cooldown(200).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.aoko.flat_snark");
            sound(GWSounds.HOLY_CHOIR, 1.5f, 1f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(8f).color(0x408A2BE2).life(80).follow(this).send(level());
        }
        if (t == 14) {
            heal(getMaxHealth() * 0.3f);
            magicReserves = 5;
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 500, 3));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 500, 2));
            addEffect(new MobEffectInstance(MobEffects.LUCK, 500, 2));
            for (LivingEntity e : alliesNear(position(), 15)) {
                e.heal(e.getMaxHealth() * 0.2f);
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 500, 1));
                e.addEffect(new MobEffectInstance(MobEffects.LUCK, 500, 1));
                e.removeAllEffects();
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.5, 0)).a(0.35f).b(20).colors(FLAT_SNARK_PURPLE, STAR_GOLD).life(20).send(level());
            sound(GWSounds.HEAL, 2f, 0.9f);
        }
    });

    /** Fifth Magic - Magic Blue: The ultimate magic that changes the past. */
    private final ServantAction np = act("np", 120).rooted().cinematic().onTick(this::npTick);

    public AokoEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.AOKO;
    }

    protected float magicPower() {
        return attackDamage() * (1.5f + magicReserves * 0.15f);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Magic particles
        if (tickCount % 30 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.5 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.1, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(MAGIC_BLUE, STAR_GOLD).life(20).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (magicReserves < 3 && ready(magicBlue) && random.nextInt(120) == 0) return magicBlue;
        if (dist < 18 && ready(starmine) && random.nextInt(80) == 0) return starmine;
        if (dist < 14 && ready(flatSnark) && (getHealth() < getMaxHealth() * 0.6f || random.nextInt(150) == 0)) return flatSnark;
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
            Vfx.npTitle(level(), position(), "grailwar.np.aoko", MAGIC_BLUE, STAR_GOLD, 120);
            speak("grailwar.speech.aoko.np1");
            sound(GWSounds.NP_CHARGE, 3f, 0.5f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(18f).b(4).d(22).colors(MAGIC_BLUE, STAR_GOLD).life(110).variant(Vfx.TEX_SUMMON).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(22f).color(0x300000FF).life(200).follow(this).send(level());
        }
        if (t == 25) speak("grailwar.speech.aoko.np2");
        if (t == 28) {
            magicReserves = 5;
            sound(GWSounds.LASER, 3f, 0.6f);
            sound(GWSounds.HOLY_CHOIR, 2.5f, 0.9f);
            Vfx.of(VfxKind.PILLAR, position()).a(4f).b(70).colors(MAGIC_BLUE, STAR_GOLD).life(100).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(25).b(1).color(MAGIC_BLUE).life(50).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.5, 0), 1.8f, 128, MAGIC_BLUE, 70);
            Vfx.shake(level(), position(), 2.5f, 128, 70);
            // Magic Blue - rewrite reality
            for (LivingEntity e : enemiesNear(position(), 25)) {
                if (strike(e, magicPower() * 4.5f, npSource(), 2.5, true)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 1.5, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 200, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 400, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 3));
                }
            }
            // Ally full restore - time reversal
            for (LivingEntity e : alliesNear(position(), 25)) {
                e.heal(e.getMaxHealth());
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 1200, 2));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1200, 2));
                e.addEffect(new MobEffectInstance(MobEffects.LUCK, 1200, 2));
                e.removeAllEffects();
            }
        }
        if (t >= 40 && t <= 110 && t % 5 == 0) {
            for (LivingEntity e : enemiesNear(position(), 28)) {
                if (strike(e, magicPower() * 2.5f, npSource(), 1.2, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 1));
                }
            }
        }
    }
}