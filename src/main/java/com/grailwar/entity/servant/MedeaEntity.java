package com.grailwar.entity.servant;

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
 * Medea (Caster) - The Witch of Colchis.
 * Rule Breaker, Argon Coin, High-Speed Divine Words.
 * Betrayal, dragon summoning, ancient magecraft.
 */
public class MedeaEntity extends ServantEntity {
    public static final int PURPLE = 0xFF3B2470, VIOLET = 0xFFC58CFF, RULE_BREAKER_RED = 0xFFDC143C, DRAGON_GOLD = 0xFFFFD700;

    private int combo;
    private int comboTimer;
    private int dragonSummoned = 0;

    private final ServantAction atk1 = act("attack1", 12).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.1f, 1.2f);
        if (t == 3 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            shootMagicBolt(d, PURPLE, VIOLET, 1.0f);
        }
    });
    private final ServantAction atk2 = act("attack2", 14).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.1f, 1.3f);
        if (t == 4 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            for (double offset : new double[]{-0.3, 0, 0.3}) {
                Vec3 d2 = new Vec3(d.x + offset * d.z, d.y, d.z - offset * d.x).normalize();
                shootMagicBolt(d2, PURPLE, VIOLET, 0.8f);
            }
        }
    });
    private final ServantAction atk3 = act("attack3", 18).rooted().cooldown(8).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.2f, 1.1f);
        if (t == 6 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            shootMagicBolt(d, RULE_BREAKER_RED, PURPLE, 2.0f);
            Vfx.of(VfxKind.BEAM, position().add(0, 1.5, 0)).dir(d.scale(4)).a(0.2f).b(3).colors(RULE_BREAKER_RED, PURPLE).life(8).variant(2).send(level());
            sound(GWSounds.LASER, 1.5f, 1.2f);
        }
    });

    private void shootMagicBolt(Vec3 dir, int color1, int color2, float damageMult) {
        // Magic bolt firing
    }

    /** High-Speed Divine Words: Instant casting of ancient spells. */
    private final ServantAction divineWords = act("skill1", 18).rooted().cooldown(80).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.medea.divine_words");
            sound(GWSounds.MAGIC_CAST, 1.5f, 1.1f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(6f).b(4).color(PURPLE).life(18).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 9 && tg != null) {
            sound(GWSounds.LASER, 1.8f, 1.2f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            for (int i = 0; i < 15; i++) {
                Vec3 p = position().add(0, 1.5, 0).add(d.scale(i * 1.0 + random.nextDouble() * 0.5));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(3)).a(0.15f).b(2).colors(PURPLE, VIOLET).life(8).variant(1).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.5, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 1.8)) {
                if (strike(e, magicPower() * 2.5f, magicSource(null), 0.8, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 300, 2));
                }
            }
        }
    });

    /** Argon Coin: Summons the Colchis Dragon. */
    private final ServantAction argonCoin = act("skill2", 28).rooted().cooldown(200).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.medea.argon_coin");
            sound(GWSounds.SUMMON_BURST, 1.8f, 0.9f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(10f).b(2).d(14).colors(DRAGON_GOLD, PURPLE).life(25).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 14 && dragonSummoned < 2) {
            dragonSummoned++;
            Vec3 spawnPos = position().add(forward().scale(5));
            com.grailwar.entity.misc.PhantomEntity dragon = com.grailwar.entity.misc.PhantomEntity.summon(this,
                    com.grailwar.entity.misc.PhantomEntity.KNIGHT, spawnPos, forward(), 2.0, 500, attackDamage() * 1.5f, DRAGON_GOLD);
            dragon.setCustomName(net.minecraft.network.chat.Component.translatable("grailwar.colchis_dragon"));
            level().addFreshEntity(dragon);
            Vfx.of(VfxKind.PILLAR, spawnPos).a(2f).b(10).colors(DRAGON_GOLD, PURPLE).life(30).send(level());
            sound(GWSounds.ROAR, 2f, 0.8f);
        }
    });

    /** Rule Breaker: The dagger that breaks all contracts and magecraft. */
    private final ServantAction ruleBreaker = act("skill3", 22).rooted().cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.medea.rule_breaker");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.8f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(8f).b(2).d(12).colors(RULE_BREAKER_RED, PURPLE).life(20).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 11 && tg != null) {
            sound(GWSounds.RUPTURE, 2f, 1.2f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            for (int i = 0; i < 10; i++) {
                Vec3 p = position().add(0, 1.5, 0).add(d.scale(i * 1.2));
                Vfx.of(VfxKind.SLASH, p).dir(d).a(0.15f).b(2).colors(RULE_BREAKER_RED, PURPLE).life(8).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.5, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 1.5)) {
                if (strike(e, magicPower() * 3.0f, magicSource(null), 1.5, true)) {
                    // Breaks all buffs and contracts
                    e.removeAllEffects();
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 2));
                }
            }
            Vfx.of(VfxKind.BURST, tg.position().add(0, tg.getBbHeight() * 0.5, 0)).a(0.3f).b(15).colors(RULE_BREAKER_RED, PURPLE).life(15).send(level());
        }
    });

    /** Rule Breaker - Full Release: Betrays all concepts, breaks the world. */
    private final ServantAction np = act("np", 110).rooted().cinematic().onTick(this::npTick);

    public MedeaEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.MEDEA;
    }

    protected float magicPower() {
        return attackDamage() * 1.5f;
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Magic particles
        if (tickCount % 30 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.5 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.1, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(PURPLE, VIOLET).life(20).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 18 && ready(divineWords) && random.nextInt(80) == 0) return divineWords;
        if (dragonSummoned < 2 && dist < 16 && ready(argonCoin) && random.nextInt(150) == 0) return argonCoin;
        if (dist < 14 && ready(ruleBreaker) && random.nextInt(100) == 0) return ruleBreaker;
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
            Vfx.npTitle(level(), position(), "grailwar.np.medea", RULE_BREAKER_RED, PURPLE, 110);
            speak("grailwar.speech.medea.np1");
            sound(GWSounds.NP_CHARGE, 2.5f, 0.7f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(14f).b(3).d(16).colors(RULE_BREAKER_RED, PURPLE).life(100).variant(Vfx.TEX_SUMMON).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(18f).color(0x303B2470).life(200).follow(this).send(level());
        }
        if (t == 22) speak("grailwar.speech.medea.np2");
        if (t == 25) {
            sound(GWSounds.RUPTURE, 2.5f, 1f);
            sound(GWSounds.HOLY_CHOIR, 2f, 1f);
            Vfx.of(VfxKind.PILLAR, position()).a(3f).b(50).colors(RULE_BREAKER_RED, PURPLE).life(60).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(20).b(1).color(RULE_BREAKER_RED).life(35).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.5, 0), 1.5f, 128, RULE_BREAKER_RED, 50);
            Vfx.shake(level(), position(), 2.2f, 128, 50);
            // Rule Breaker - breaks everything
            for (LivingEntity e : enemiesNear(position(), 20)) {
                Vec3 d = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
                for (int i = 0; i < 12; i++) {
                    Vec3 p = position().add(0, 1.5, 0).add(d.scale(i * 1.0));
                    Vfx.of(VfxKind.SLASH, p).dir(d).a(0.15f).b(2).colors(RULE_BREAKER_RED, PURPLE).life(8).send(level());
                }
                if (strike(e, magicPower() * 4.0f, npSource(), 2.0, true)) {
                    // Breaks ALL effects, contracts, invulnerability
                    e.removeAllEffects();
                    e.removeEffect(MobEffects.DAMAGE_RESISTANCE);
                    e.removeEffect(MobEffects.DAMAGE_RESISTANCE);
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 600, 3));
                }
            }
        }
        if (t >= 35 && t <= 100 && t % 5 == 0) {
            for (LivingEntity e : enemiesNear(position(), 22)) {
                if (strike(e, magicPower() * 2.0f, npSource(), 0.8, true)) {
                    e.removeAllEffects();
                }
            }
        }
    }
}