package com.grailwar.entity.servant;

import com.grailwar.entity.servant.ServantAction;
import com.grailwar.entity.proj.MagicBoltEntity;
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

    /** One word of High-Speed Divine Words: a shaft of violet light from a circle in the air. */
    private void divineBeam(Vec3 from, Vec3 to) {
        Vfx.of(VfxKind.BEAM, from).dir(to.subtract(from)).a(0.22f).b(3).colors(0xFFB070FF, 0xFFF4E4FF)
                .life(10).variant(2).range(96).send(level());
        Vfx.burst(level(), to, Vfx.P_EMBER, 8, 0.3f, 0.2f, VIOLET, 14);
        for (LivingEntity hit : enemiesInCapsule(from, to, 0.9)) {
            hit.invulnerableTime = 0;
            strike(hit, magicPower() * 0.32f, npSource(), 0.05, false);
        }
    }

        private void shootMagicBolt(Vec3 dir, int color1, int color2, float damageMult) {
        var bolt = new MagicBoltEntity(level(), this, MagicBoltEntity.COLORED_MAGIC, magicPower() * damageMult);
        bolt.setArrowColors(color1, color2);
        bolt.setPos(position().add(0, 1.5, 0).add(dir.scale(0.5)));
        bolt.shoot(dir, 1.65f);
        level().addFreshEntity(bolt);
    }

    /** High-Speed Divine Words: Instant casting of ancient spells. */
    private final ServantAction divineWords = act("skill1", 18).rooted().cooldown(80).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.medea.divine_words");
            sound(GWSounds.MAGIC_CAST, 1.5f, 1.1f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(6f).b(4).color(PURPLE).life(18).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 9) {
            addNp(80);
            Vfx.burst(level(), position().add(0, 1.4, 0), Vfx.P_RUNE, 20, 0.18f, 0.2f, VIOLET, 16);
            sound(GWSounds.BUFF, 1.2f, 1.25f);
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
            Vfx.of(VfxKind.PILLAR, spawnPos).a(2f).b(10).colors(DRAGON_GOLD, PURPLE).life(30).send(level());
            sound(GWSounds.ROAR, 2f, 0.8f);
        }
    });

    private final ServantAction withdrawal = act("skill3", 22).rooted().freeFacing().cooldown(150).onTick((t, tg) -> {
        if (t == 3) {
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(1.8f).b(3).d(4)
                    .colors(PURPLE, VIOLET).life(16).variant(Vfx.TEX_RUNE).send(level());
        }
        if (t == 11) {
            Vec3 from = position();
            Vec3 away = tg == null ? forward().scale(-1) : from.subtract(tg.position()).multiply(1, 0, 1).normalize();
            for (int step = 5; step >= 1; step--) {
                Vec3 p = from.add(away.scale(step));
                if (!level().noCollision(this, getBoundingBox().move(p.subtract(from)))) continue;
                if (level().noCollision(this, getBoundingBox().move(p.subtract(from).add(0, -0.15, 0)))) continue;
                blinkTo(p);
                Vfx.burst(level(), from.add(0, 1, 0), Vfx.P_RUNE, 16, 0.21f, 0.25f, PURPLE, 16);
                Vfx.burst(level(), p.add(0, 1, 0), Vfx.P_RUNE, 16, 0.21f, 0.25f, VIOLET, 16);
                sound(GWSounds.DEMATERIALIZE, 1.2f, 1.3f);
                break;
            }
        }
    });

    private final ServantAction np = act("np", 55).rooted().cinematic()
            .onTick(this::npTick).onEnd(() -> setFlag(F_REVEALED, false));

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
        if (getNp() < 40 && dist < 18 && ready(divineWords) && random.nextInt(80) == 0) return divineWords;
        if (dragonSummoned < 2 && dist < 16 && ready(argonCoin) && random.nextInt(150) == 0) return argonCoin;
        if (dist < 5 && ready(withdrawal) && random.nextInt(35) == 0) return withdrawal;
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

    @Override
    protected boolean npNeedsTarget() {
        return true;
    }

    /**
     * Rule Breaker. The witch of the Age of Gods spreads her cloak like wings and opens a fan of circles in the air,
     * each a single word of High-Speed Divine Words, and they fire at once; under cover of the barrage she steps through
     * space to her victim and stabs with the zigzag dagger, and every contract and enchantment on them shatters.
     */
    private void npTick(int tick, @Nullable LivingEntity target) {
        if (tick == 0) {
            setFlag(F_REVEALED, true);
            Vfx.npTitle(level(), position(), "grailwar.np.medea", PURPLE, RULE_BREAKER_RED, 54);
            sound(GWSounds.CHIME_ECHO, 1.35f, 1.19f);
            Vfx.flare(level(), local(0.39, 1.35, 0.45), 0.53f, RULE_BREAKER_RED, 13);
            // the cloak spread like a bat's wings
            Vfx.of(VfxKind.CREST_WINGS, position()).dir(forward()).a(3.0f).colors(0xFF5A2A9A, VIOLET)
                    .follow(this).life(26).range(96).send(level());
        }
        if (tick == 2 || tick == 4 || tick == 6) {
            // a fan of circles opens in the air behind her, two words at a time
            for (int side : new int[]{-1, 1}) {
                int n = tick / 2;
                Vec3 at = local(side * (1.2 + n * 1.1), 2.2 + n * 0.8 - (n == 3 ? 0.4 : 0), -0.6 - n * 0.3);
                Vfx.circle(level(), at, aimDir(), 0.9f, 0xCCB070FF, 22, Vfx.TEX_CASTER, side * 1.2f);
            }
            if (tick == 2) Vfx.circle(level(), local(0, 3.6, -0.8), aimDir(), 1.2f, 0xCCD08CFF, 22, Vfx.TEX_CASTER, 0.9f);
            sound(GWSounds.MAGIC_CAST, 1.1f, 1.1f + tick * 0.06f);
        }
        if (tick == 9 && target != null && target.isAlive()) {
            // every word fires at once
            Vec3 focus = target.getBoundingBox().getCenter();
            for (int n = 1; n <= 3; n++) {
                for (int side : new int[]{-1, 1}) {
                    Vec3 at = local(side * (1.2 + n * 1.1), 2.2 + n * 0.8 - (n == 3 ? 0.4 : 0), -0.6 - n * 0.3);
                    divineBeam(at, focus.add((n - 2) * 0.4, 0, side * 0.4));
                }
            }
            divineBeam(local(0, 3.6, -0.8), focus);
            sound(GWSounds.LASER, 1.6f, 0.9f);
            sound(GWSounds.BEAM_ROAR, 1.2f, 1.4f);
            Vfx.shockwave(level(), target.position().add(0, 0.06, 0), 4.5f, 0xA0B070FF, 14, true);
        }
        if (tick == 8) {
            Vec3 blade = local(0.39, 1.35, 0.45);
            Vfx.of(VfxKind.GATHER, blade).a(1.3f).b(3).colors(0xFFBD36BC, 0xFFFF7CB7)
                    .life(12).variant(Vfx.P_RUNE).send(level());
            sound(GWSounds.CURSE, 0.75f, 1.25f);
        }
        if (tick == 13 && target != null && target.isAlive() && hasLineOfSight(target)
                && distanceToSqr(target) > 7 && distanceToSqr(target) < 18 * 18) {
            Vec3 from = position();
            Vec3 desired = target.position().subtract(forward().scale(1.8));
            if (level().noCollision(this, getBoundingBox().move(desired.subtract(from)))) {
                setPos(desired);
                Vfx.burst(level(), from.add(0, 1, 0), Vfx.P_EMBER, 16, 0.29f, 0.21f, PURPLE, 16);
                Vfx.burst(level(), desired.add(0, 1, 0), Vfx.P_EMBER, 16, 0.29f, 0.21f, PURPLE, 16);
                // spatial transfer: the same circle at the place she leaves and the place she arrives
                Vfx.circle(level(), from.add(0, 0.06, 0), new Vec3(0, 1, 0), 1.6f, 0xCC9A5AE0, 16, Vfx.TEX_CASTER, 2f);
                Vfx.circle(level(), desired.add(0, 0.06, 0), new Vec3(0, 1, 0), 1.6f, 0xCC9A5AE0, 16, Vfx.TEX_CASTER, -2f);
                sound(GWSounds.TELEPORT, 1.1f, 1.2f);
            }
        }
        if (tick != 24 || target == null || !target.isAlive() || !isHostileTo(target)
                || distanceToSqr(target) >= 3.3 * 3.3 || !hasLineOfSight(target)) return;
        if (target instanceof ServantEntity spirit) {
            if (spirit.isCinematic()) spirit.endAction();
        }
        var source = com.grailwar.registry.GWDamage.source(level(), com.grailwar.registry.GWDamage.RULE_BREAKER, this, this);
        if (!strike(target, magicPower() * 1.6f, source, 0.19, true)) return;
        target.getActiveEffects().stream().map(MobEffectInstance::getEffect)
                .filter(effect -> effect.value().isBeneficial()).toList().forEach(target::removeEffect);
        if (target instanceof ServantEntity spirit && spirit.isAlive() && spirit.isContracted()) {
            com.grailwar.master.MasterManager.severContract(spirit);
        }
        addNp(20);
        Vec3 at = target.getBoundingBox().getCenter();
        // every bond on the victim is drawn out as rings of glyphs, cracks along the dagger's zigzag and bursts
        Vfx.of(VfxKind.RULE_BREAKER, at).dir(at.subtract(position())).a(1.5f).colors(0xFFC58CFF, 0xFFFFF0FF)
                .life(24).range(96).send(level());
        Vfx.slash(level(), at, dirLocal(1, 0.6, 0.6), 2.1f, 80, 35, PURPLE, RULE_BREAKER_RED, 10);
        Vfx.impactFrame(level(), at, Vfx.INK_VIOLET, 4);
        Vfx.flash(level(), at, 0.35f, 24, 0xFFE8D0FF, 6);
        Vfx.shake(level(), at, 0.4f, 24, 8);
        sound(GWSounds.SHATTER, 1.8f, 1.12f);
        sound(GWSounds.CHIME_ECHO, 1.2f, 1.6f);
    }
}
