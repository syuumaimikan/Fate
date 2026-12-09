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

    /** La Black Luna: The black luna, destroys magical constructs. */
    private final ServantAction laBlackLuna = act("skill2", 25).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.astolfo.luna");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.8f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(7f).b(4).color(LUNA_BLACK).life(25).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 12 && tg != null) {
            sound(GWSounds.LASER, 2f, 1.1f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            for (int i = 0; i < 12; i++) {
                Vec3 p = position().add(0, 1.5, 0).add(d.scale(i * 1.2 + random.nextDouble() * 0.5));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(3)).a(0.15f).b(2).colors(LUNA_BLACK, PINK).life(8).variant(2).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.5, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 1.8)) {
                if (strike(e, magicPower() * 2.5f, magicSource(null), 1.0, true)) {
                    // Destroys magical buffs
                    e.removeEffect(MobEffects.DAMAGE_RESISTANCE);
                    e.removeEffect(MobEffects.REGENERATION);
                    e.removeEffect(MobEffects.DAMAGE_RESISTANCE);
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 2));
                }
            }
            Vfx.of(VfxKind.BURST, tg.position().add(0, tg.getBbHeight() * 0.5, 0)).a(0.3f).b(15).colors(LUNA_BLACK, PINK).life(15).send(level());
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

    /** La Black Luna - Full Release: The moon that destroys all magic. */
    private final ServantAction np = act("np", 100).rooted().cinematic().onTick(this::npTick);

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
        if (dist < 18 && ready(laBlackLuna) && random.nextInt(80) == 0) return laBlackLuna;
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

    private void npTick(int t, @Nullable LivingEntity tg) {
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.astolfo", PINK, LUNA_BLACK, 100);
            speak("grailwar.speech.astolfo.np1");
            sound(GWSounds.NP_CHARGE, 2.5f, 0.7f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(12f).b(3).d(15).colors(PINK, WHITE).life(90).variant(Vfx.TEX_SUMMON).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(15f).color(0x30FFB6C1).life(200).follow(this).send(level());
        }
        if (t == 18) speak("grailwar.speech.astolfo.np2");
        if (t == 20) {
            sound(GWSounds.LASER, 2.5f, 1f);
            sound(GWSounds.EXPLOSION, 2f, 0.8f);
            Vfx.of(VfxKind.PILLAR, position()).a(2f).b(40).colors(PINK, LUNA_BLACK).life(50).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(18).b(1).color(PINK).life(30).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.2, 0), 1.3f, 128, PINK, 40);
            Vfx.shake(level(), position(), 1.8f, 128, 40);
            // La Black Luna - anti-magic moon
            if (tg != null) {
                Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.2, 0)).normalize();
                for (int i = 0; i < 25; i++) {
                    Vec3 p = position().add(0, 1.2, 0).add(d.scale(i * 1.5));
                    Vfx.of(VfxKind.BEAM, p).dir(d.scale(5)).a(0.2f).b(3).colors(LUNA_BLACK, PINK).life(8).variant(2).send(level());
                }
                for (LivingEntity e : enemiesInCapsule(position().add(0, 1.2, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0).add(d.scale(37)), 2.5)) {
                    if (strike(e, magicPower() * 4.0f, npSource(), 2.0, true)) {
                        // Destroys ALL magical effects
                        e.removeAllEffects();
                        e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600, 3));
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 600, 3));
                    }
                }
            }
            // AoE magic destruction
            for (LivingEntity e : enemiesNear(position(), 18)) {
                e.removeEffect(MobEffects.DAMAGE_RESISTANCE);
                e.removeEffect(MobEffects.REGENERATION);
                e.removeEffect(MobEffects.DAMAGE_RESISTANCE);
                if (strike(e, magicPower() * 2.5f, npSource(), 1.2, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 2));
                }
            }
        }
        if (t >= 30 && t <= 90 && t % 4 == 0) {
            for (LivingEntity e : enemiesNear(position(), 20)) {
                if (strike(e, magicPower() * 1.8f, npSource(), 0.7, true)) {
                    e.removeEffect(MobEffects.DAMAGE_RESISTANCE);
                }
            }
        }
    }
}