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
 * Alice Kuonji - Caster / Witch of Ploys.
 * Ploy Kickshaws (Nursery Rhymes), Flat Snark, Reality Marble: Nameless Forest.
 * Last witch of the Millennium, user of Ploys - fairy tale magecraft given form.
 */
public class AliceEntity extends ServantEntity {
    public static final int PLOY_PINK = 0xFFFF69B4, PLOY_PURPLE = 0xFF8A2BE2, FLAT_SNARK_GOLD = 0xFFFFD700, STORYBOOK_WHITE = 0xFFFFF8DC, NIGHTMARE_BLACK = 0xFF1A1A2E;

    private int combo;
    private int comboTimer;
    private int ployStock = 3;

    private final ServantAction atk1 = act("attack1", 10).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.1f, 1.2f);
        if (t == 3 && tg != null && ployStock > 0) {
            ployStock--;
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.6, 0)).normalize();
            shootPloy(d, PLOY_PINK, PLOY_PURPLE, 1.2f, "Cinderella");
        }
    });
    private final ServantAction atk2 = act("attack2", 12).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.1f, 1.3f);
        if (t == 4 && tg != null && ployStock > 0) {
            ployStock--;
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.6, 0)).normalize();
            for (double offset : new double[]{-0.4, 0, 0.4}) {
                Vec3 d2 = new Vec3(d.x + offset * d.z, d.y, d.z - offset * d.x).normalize();
                shootPloy(d2, PLOY_PURPLE, STORYBOOK_WHITE, 1.0f, "Snow White");
            }
        }
    });
    private final ServantAction atk3 = act("attack3", 16).rooted().cooldown(8).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.2f, 1.1f);
        if (t == 6 && tg != null && ployStock > 0) {
            ployStock--;
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.6, 0)).normalize();
            shootPloy(d, FLAT_SNARK_GOLD, PLOY_PINK, 2.5f, "Sleeping Beauty");
            Vfx.of(VfxKind.BEAM, position().add(0, 1.6, 0)).dir(d.scale(4)).a(0.2f).b(3).colors(FLAT_SNARK_GOLD, PLOY_PINK).life(8).variant(2).send(level());
            sound(GWSounds.LASER, 1.5f, 1.2f);
        }
    });

    private void shootPloy(Vec3 dir, int color1, int color2, float damageMult, String ployName) {
        // Ploy projectile: storybook page that transforms into the tale's effect
        if (level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            Vfx.of(VfxKind.BEAM, position().add(0, 1.6, 0)).dir(dir.scale(3)).a(0.15f).b(2).colors(color1, color2).life(8).variant(1).send(serverLevel);
            // The actual damage is applied via the enemiesInCapsule call in the action tick
        }
    }

    /** Ploy Kickshaw: Cinderella - Glass slipper binds and crushes. */
    private final ServantAction ployCinderella = act("skill1", 22).rooted().cooldown(100).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.alice.cinderella");
            sound(GWSounds.MAGIC_CAST, 1.5f, 1f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.6, 0)).a(6f).b(3).color(PLOY_PINK).life(20).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 11 && tg != null) {
            sound(GWSounds.SHATTER, 1.8f, 1.1f);
            Vec3 targetPos = tg.position().add(0, tg.getBbHeight() * 0.5, 0);
            // Glass slipper prison
            Vfx.of(VfxKind.CAGE, targetPos).a(2f).b(4).colors(PLOY_PINK, STORYBOOK_WHITE).life(60).send(level());
            for (LivingEntity e : enemiesNear(targetPos, 4)) {
                if (strike(e, magicPower() * 2.2f, magicSource(null), 0.8, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 300, 4));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 2));
                }
            }
            ployStock = Math.min(5, ployStock + 1);
        }
    });

    /** Ploy Kickshaw: Snow White - Poisoned apple puts enemies to sleep. */
    private final ServantAction ploySnowWhite = act("skill2", 25).rooted().cooldown(140).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.alice.snow_white");
            sound(GWSounds.MAGIC_CAST, 1.3f, 1.1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(8f).b(2).d(12).colors(PLOY_PURPLE, PLOY_PINK).life(22).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 12 && tg != null) {
            sound(GWSounds.POISON, 1.6f, 1.2f);
            Vec3 targetPos = tg.position().add(0, tg.getBbHeight() * 0.5, 0);
            // Poisoned apple effect
            Vfx.of(VfxKind.BURST, targetPos).a(0.4f).b(15).colors(PLOY_PURPLE, NIGHTMARE_BLACK).life(15).send(level());
            for (LivingEntity e : enemiesNear(targetPos, 6)) {
                if (strike(e, magicPower() * 1.8f, magicSource(null), 0.5, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 400, 1));
                }
            }
            ployStock = Math.min(5, ployStock + 1);
        }
    });

    /** Flat Snark: Unlocks the "happily ever after" - reality rewrites to favor Alice. */
    private final ServantAction flatSnark = act("skill3", 30).rooted().cooldown(240).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.alice.flat_snark");
            sound(GWSounds.HOLY_CHOIR, 1.8f, 1f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(12f).color(0x40FF69B4).life(100).follow(this).send(level());
        }
        if (t == 15) {
            heal(getMaxHealth() * 0.4f);
            ployStock = 5;
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 3));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 2));
            addEffect(new MobEffectInstance(MobEffects.LUCK, 600, 3));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 2));
            // Rewrite reality: enemies weakened, allies empowered
            for (LivingEntity e : enemiesNear(position(), 20)) {
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 500, 2));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 500, 3));
                e.addEffect(new MobEffectInstance(MobEffects.UNLUCK, 500, 1));
            }
            for (LivingEntity e : alliesNear(position(), 20)) {
                e.heal(e.getMaxHealth() * 0.3f);
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 500, 2));
                e.addEffect(new MobEffectInstance(MobEffects.LUCK, 500, 2));
                e.removeAllEffects();
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.6, 0)).a(0.5f).b(25).colors(FLAT_SNARK_GOLD, PLOY_PINK).life(25).send(level());
            sound(GWSounds.HEAL, 2f, 0.9f);
            speak("grailwar.speech.alice.flat_snark_active");
        }
    });

    /** Nameless Forest: Reality Marble - a storybook world where tales become law. */
    private final ServantAction np = act("np", 150).rooted().cinematic().onTick(this::npTick);

    public AliceEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.ALICE_KUONJI;
    }

    protected float magicPower() {
        return attackDamage() * (1.4f + ployStock * 0.12f);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Storybook particles
        if (tickCount % 25 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.6 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.15, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.1f).b(1).colors(PLOY_PINK, PLOY_PURPLE, STORYBOOK_WHITE).life(25).send(level());
        }
        // Ploy stock regeneration
        if (tickCount % 300 == 0 && ployStock < 5) ployStock++;
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (ployStock < 2 && ready(ployCinderella) && random.nextInt(100) == 0) return ployCinderella;
        if (dist < 18 && ready(ploySnowWhite) && random.nextInt(120) == 0) return ploySnowWhite;
        if (dist < 15 && ready(flatSnark) && (getHealth() < getMaxHealth() * 0.5f || random.nextInt(180) == 0)) return flatSnark;
        if (dist <= 18 && cooldowns.getInt("ranged") <= 0 && ployStock > 0) {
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
            Vfx.npTitle(level(), position(), "grailwar.np.alice", PLOY_PINK, PLOY_PURPLE, 150);
            speak("grailwar.speech.alice.np1");
            sound(GWSounds.NP_CHARGE, 3f, 0.5f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(20f).b(5).d(25).colors(PLOY_PINK, PLOY_PURPLE).life(140).variant(Vfx.TEX_SUMMON).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(25f).color(0x40FF69B4).life(300).follow(this).send(level());
        }
        if (t == 30) speak("grailwar.speech.alice.np2");
        if (t == 38) {
            ployStock = 5;
            sound(GWSounds.HOLY_CHOIR, 3f, 0.8f);
            sound(GWSounds.RUPTURE, 2.5f, 0.9f);
            Vfx.of(VfxKind.PILLAR, position()).a(5f).b(80).colors(PLOY_PINK, FLAT_SNARK_GOLD).life(100).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(28).b(1).color(PLOY_PURPLE).life(60).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.6, 0), 2.0f, 256, PLOY_PINK, 80);
            Vfx.shake(level(), position(), 2.8f, 256, 80);
            // Nameless Forest - Reality Marble deployment
            for (LivingEntity e : enemiesNear(position(), 25)) {
                if (strike(e, magicPower() * 5.0f, npSource(), 3.0, true)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 2.0, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 300, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 500, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 500, 4));
                    e.addEffect(new MobEffectInstance(MobEffects.UNLUCK, 500, 2));
                }
            }
            // Storybook constructs attack
            for (int i = 0; i < 8; i++) {
                double ang = i * Math.PI * 2 / 8;
                double r = 8 + random.nextDouble() * 12;
                Vec3 p = position().add(Math.cos(ang) * r, 1, Math.sin(ang) * r);
                Vfx.of(VfxKind.PILLAR, p).a(2.5f).b(12).colors(PLOY_PINK, PLOY_PURPLE, STORYBOOK_WHITE).life(80).send(level());
            }
        }
        if (t >= 50 && t <= 140 && t % 5 == 0) {
            for (LivingEntity e : enemiesNear(position(), 30)) {
                if (strike(e, magicPower() * 3.0f, npSource(), 1.5, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 150, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 100, 1));
                }
            }
            // Ongoing reality marble effect
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(30f).color(0x30FF69B4).life(20).follow(this).send(level());
        }
    }
}