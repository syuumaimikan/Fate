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
 * Astolfo (Rider) - The Paladin of Charlemagne.
 * Hippogriff, La Black Luna, Casseur de Logistille, Trap of Argalia.
 * Trap rider, cheerful, gender ambiguous.
 */
public class AstolfoEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int PINK = 0xFFFFB6C1, WHITE = 0xFFFFFFFF, LUNA_BLACK = 0xFF1A1A1A, HIPPOGRIFF_WHITE = 0xFFF8F8FF;

    private int combo;
    private int comboTimer;
    private boolean hippogriffSummoned = false;

    private final ServantAction atk1 = act("attack1", 8).rooted().cooldown(1).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.2f, 1.3f);
        if (t == 2) swing(2.8, 65, 1.0f, 0.4, new Vec3(0.4, 0, 0.3), new Vec3(0, 0, 1), 100, 1.0f, PINK, WHITE);
    });
    private final ServantAction atk2 = act("attack2", 8).rooted().cooldown(1).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.2f, 1.4f);
        if (t == 2) swing(2.8, 65, 1.0f, 0.4, new Vec3(-0.4, 0, 0.3), new Vec3(0, 0.1, 1), 90, 1.0f, PINK, WHITE);
    });
    private final ServantAction atk3 = act("attack3", 12).rooted().cooldown(4).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1.1f, 1.2f);
        if (t == 3) {
            Vec3 c = local(0, 0, 3.0);
            VfxMath.slash(position().add(0, 1.2, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 140, 2.8f, PINK, LUNA_BLACK, 10).send(level());
            slam(c, 2.8, 1.4f, 1.0, PINK, 0.45f);
            sound(GWSounds.SLAM, 0.9f, 1.3f);
        }
    });

    /** Hippogriff: Summons the magical beast to ride. */
    private final ServantAction hippogriff = act("skill1", 22).rooted().cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.astolfo.hippogriff");
            sound(GWSounds.SUMMON_BURST, 1.5f, 1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(8f).b(2).d(12).colors(HIPPOGRIFF_WHITE, PINK).life(20).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 11) {
            hippogriffSummoned = true;
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 500, 3));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 500, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 500, 1));
            addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 500, 0));
            // Summon Hippogriff entity
            com.grailwar.entity.misc.PegasusEntity hippo = new com.grailwar.entity.misc.PegasusEntity(level(), this);
            hippo.moveTo(position().add(forward().scale(3)));
            level().addFreshEntity(hippo);
            Vfx.of(VfxKind.PILLAR, position()).a(2f).b(30).colors(HIPPOGRIFF_WHITE, PINK).life(40).range(256).send(level());
            sound(GWSounds.EXPLOSION, 1.5f, 0.9f);
            speak("grailwar.speech.astolfo.hippogriff_ride");
        }
    });

    /** Casseur de Logistille: the book supplies a counter to magecraft. */
    private final ServantAction casseurDeLogistille = act("skill2", 25).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            sound(GWSounds.MAGIC_CAST, 1.2f, 1.25f);
            Vfx.of(VfxKind.ASTOLFO_BOOK, position()).dir(forward()).life(24).follow(this).send(level());
        }
        if (t == 12 && tg != null && tg.isAlive() && isHostileTo(tg) && distanceToSqr(tg) < 18 * 18 && hasLineOfSight(tg)) {
            tg.getActiveEffects().stream().map(MobEffectInstance::getEffect)
                    .filter(effect -> effect.value().isBeneficial()).toList().forEach(tg::removeEffect);
            if (tg instanceof ServantEntity caster && caster.isCinematic()
                    && caster.servantType().servantClass == com.grailwar.core.ServantClass.CASTER) caster.endAction();
            Vfx.of(VfxKind.BURST, tg.position().add(0, tg.getBbHeight() * 0.5, 0)).a(0.18f).b(10)
                    .colors(0xFFFFE5A0, WHITE).life(12).send(level());
            sound(GWSounds.SHIELD, 1.0f, 1.25f);
        }
    });

    /** Trap of Argalia: The golden trap, knocks down and binds. */
    private final ServantAction trapOfArgalia = act("skill3", 20).rooted().cooldown(100).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.astolfo.argalia");
            sound(GWSounds.MAGIC_CAST, 1.3f, 1.2f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(6f).b(2).d(10).colors(PINK, WHITE).life(18).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 10 && tg != null) {
            sound(GWSounds.RUPTURE, 1.5f, 1.2f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            for (int i = 0; i < 8; i++) {
                Vec3 p = position().add(0, 1.5, 0).add(d.scale(i * 1.0));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(3)).a(0.15f).b(2).colors(PINK, WHITE).life(8).variant(1).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.5, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 1.5)) {
                if (strike(e, magicPower() * 2.0f, magicSource(null), 0.8, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 300, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 100, 1));
                    e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 1));
                }
            }
        }
    });

    /** La Black Luna: a horn whose overwhelming sound causes panic. */
    private final ServantAction np = act("np", 62).rooted().cinematic().onTick(this::npTick);

    public AstolfoEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.ASTOLFO;
    }

    protected float magicPower() {
        return attackDamage() * (hippogriffSummoned ? 1.5f : 1.3f);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Pink particles
        if (tickCount % 30 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.2 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.1, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(PINK, WHITE).life(20).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (!hippogriffSummoned && dist < 16 && ready(hippogriff) && random.nextInt(120) == 0) return hippogriff;
        if (dist < 18 && ready(casseurDeLogistille) && random.nextInt(80) == 0) return casseurDeLogistille;
        if (dist < 14 && ready(trapOfArgalia) && random.nextInt(100) == 0) return trapOfArgalia;
        if (dist <= 3.0 && cooldowns.getInt("melee") <= 0) {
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
        Vec3 horn = local(0.25, 1.55, 0.9);
        if (tick == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.astolfo", PINK, WHITE, 59);
            Vfx.of(VfxKind.ASTOLFO_HORN, position()).dir(forward()).life(54).follow(this).range(80).send(level());
        }
        if (tick == 6) {
            // a breath drawn into the horn, the magic circle of the book flaring behind it
            sound(GWSounds.NP_CHARGE, 1.3f, 1.4f);
            Vfx.of(VfxKind.GATHER, horn).a(3.5f).b(3).colors(PINK, WHITE).life(14).send(level());
            Vfx.circle(level(), horn.subtract(forward().scale(0.4)), forward(), 1.6f, PINK, 30, Vfx.TEX_RUNE, 2.5f);
        }
        // the horn's roar: four walls of sound, each wider than the last, that send everything before him into a panic
        if (tick >= 20 && tick <= 38 && (tick - 20) % 6 == 0) {
            int wave = (tick - 20) / 6;
            Vec3 f = forward();
            sound(GWSounds.WAR_HORN, 2.35f, 1.19f - wave * 0.04f);
            sound(GWSounds.ROAR, 1.6f, 1.5f - wave * 0.1f);
            Vfx.of(VfxKind.MACH_RINGS, horn).dir(f).a(1.6f + wave * 0.9f).b(5).colors(PINK, WHITE).life(16).range(96).send(level());
            Vfx.shockwave(level(), position().add(f.scale(2 + wave * 2.5)).add(0, 0.1, 0), 4.5f + wave * 2, PINK, 14, true);
            Vfx.shake(level(), position(), 0.8f + wave * 0.25f, 30, 10);
            for (int i = 0; i < 6; i++) {
                Vec3 side = f.yRot((float) Math.toRadians(-45 + i * 18));
                Vfx.burst(level(), position().add(side.scale(4 + wave * 2.5)).add(0, 0.3, 0), Vfx.P_SMOKE, 4, 0.25f, 0.5f, 0xFFE8D8E0, 18);
            }
            for (LivingEntity enemy : enemiesInArc(13, 47.5, 4)) {
                if (!hasLineOfSight(enemy)) continue;
                if (strike(enemy, attackDamage() * (wave == 0 ? 1.7f : 0.35f), npSource(), wave == 0 ? 1.5 : 0.8, true) && wave == 0) {
                    enemy.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0));
                    enemy.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 0));
                }
            }
        }
        if (tick == 38) Vfx.flash(level(), position(), 0.5f, 40, PINK, 8);
    }
}
