package com.grailwar.entity.servant.fate_go;

import com.grailwar.core.ServantType;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Altria Caster (Castoria): the child of prophecy from the fairy Britain, a little shy, carrying the staff of
 * selection. She is the support at the back of her side. Her phantasm rings the bell of the far-off paradise:
 * the sword of selection forms from her hope, her friends are healed and made hard to bring down.
 */
public class CastoriaEntity extends GrandOrderServant {
    private static final int BLUE = 0xFF64A8DC, GOLD = 0xFFE8C45A, WHITE = 0xFFFFF8E8, LEAF = 0xFF8ED8A8;
    private int swordTicks;

    private final ServantAction a1 = bolt("attack1", 1, 1.0f, BLUE, WHITE);
    private final ServantAction a2 = bolt("attack2", 1, 1.0f, GOLD, WHITE);
    private final ServantAction a3 = act("attack3", 15).rooted().cooldown(5).cooldownKey("ranged").onTick((t, target) -> {
        // the staff's tip draws a circle, and a shaft of light falls on the foe
        if (t == 3) Vfx.circle(level(), local(0, 0.08, 1.2), new Vec3(0, 1, 0), 1.0f, BLUE, 14, Vfx.TEX_CASTER, 4);
        if (t == 8 && target != null && target.isAlive() && target.distanceToSqr(this) < 18 * 18) {
            Vfx.of(VfxKind.SKY_PILLAR, target.position()).a(0.9f).b(20).colors(BLUE, WHITE).life(14).range(96).send(level());
            target.invulnerableTime = 0;
            strike(target, attackDamage() * 1.25f, magicSource(target), 0.3, false);
            sound(GWSounds.MAGIC_BOLT, 1.0f, 0.9f);
        }
    });

    /** Charisma of Hope: the whole side's strength rises, and the gauge of one. */
    private final ServantAction charisma = act("skill1", 18).rooted().cooldown(240).onTick((t, target) -> {
        if (t == 0) speak("grailwar.speech.castoria.hope");
        if (t != 9) return;
        addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 1));
        for (LivingEntity ally : alliesNear(position(), 20)) ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 1));
        ServantEntity chosen = neediestAlly(20);
        chosen.addNp(20);
        Vfx.circle(level(), position().add(0, 0.08, 0), new Vec3(0, 1, 0), 4.5f, GOLD, 30, Vfx.TEX_SUMMON, 2);
        Vfx.burst(level(), position().add(0, 2, 0), Vfx.P_PETAL, 24, 0.4f, 0.25f, LEAF, 40);
        sound(GWSounds.BUFF, 1.2f, 1.2f);
    });
    /** Blessing of the Lake: water from the far lake runs to one of her side and fills their gauge. */
    private final ServantAction lake = act("skill2", 16).rooted().cooldown(220).onTick((t, target) -> {
        if (t == 0) speak("grailwar.speech.castoria.lake");
        if (t == 8) {
            ServantEntity ally = neediestAlly(20);
            ally.addNp(ally == this ? 30 : 40);
            Vec3 from = position().add(0, 0.2, 0);
            if (ally != this) {
                Vfx.of(VfxKind.TORRENT, from).dir(ally.position().add(0, 0.2, 0).subtract(from)).a(0.7f).colors(BLUE, WHITE).life(14).send(level());
            }
            Vfx.of(VfxKind.SPIRAL, ally.position()).dir(new Vec3(0, 3, 0)).a(1.1f).b(2).color(BLUE).life(20).variant(Vfx.P_GLOW).send(level());
            sound(GWSounds.FLOOD, 0.5f, 1.6f);
        }
    });
    /** Sword of Selection: for a few moments nothing can break her side. */
    private final ServantAction sword = act("skill3", 16).rooted().cooldown(300).onTick((t, target) -> {
        if (t == 0) speak("grailwar.speech.castoria.sword");
        if (t == 8) {
            swordTicks = 60;
            for (LivingEntity ally : alliesNear(position(), 16)) {
                ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 4));
                Vfx.flare(level(), ally.position().add(0, 1.2, 0), 1.6f, GOLD, 14);
            }
            Vfx.of(VfxKind.SKY_PILLAR, position()).a(1.0f).b(26).colors(GOLD, WHITE).life(18).range(96).send(level());
            sound(GWSounds.SHING, 1.2f, 1.1f);
        }
    });
    private final ServantAction np = act("np", 104).rooted().cinematic().onTick(this::npTick);

    public CastoriaEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.CASTORIA;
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
    protected void serverTick() {
        if (swordTicks > 0) swordTicks--;
    }

    @Override
    protected float modifyIncomingDamage(DamageSource src, float amount) {
        if (swordTicks > 0) return 0;
        return super.modifyIncomingDamage(src, amount);
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (ready(charisma) && random.nextInt(120) == 0) return charisma;
        if (ready(lake) && random.nextInt(130) == 0) return lake;
        if (getHealth() < getMaxHealth() * 0.45f && ready(sword) && random.nextInt(30) == 0) return sword;
        if (dist <= 18 && cooldowns.getInt("ranged") <= 0) return switch (combo++ % 3) { case 0 -> a1; case 1 -> a2; default -> a3; };
        return null;
    }

    private void npTick(int t, @Nullable LivingEntity target) {
        Vec3 c = position();
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.castoria", BLUE, GOLD, 102);
            speak("grailwar.speech.castoria.np1");
            sound(GWSounds.NP_CHARGE, 1.4f, 1.15f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.4, 0)).a(5f).b(5).colors(GOLD, WHITE).life(22).variant(Vfx.P_PETAL).send(level());
        }
        // the bell of the paradise far off: one star, the sword of selection forms out of it, and the bell rings
        if (t == 10) {
            Vfx.of(VfxKind.AVALON_BELL, c.add(0, 0.05, 0)).a(13f).colors(GOLD, BLUE).life(92).range(192).send(level());
        }
        for (int n = 0; n < 5; n++) {
            if (t == 10 + (int) (92 * (0.2f + 0.13f * n))) {
                sound(GWSounds.BELL_TOLL, 2.2f - n * 0.15f, 1.0f - n * 0.03f);
                Vfx.shockwave(level(), c.add(0, 0.1, 0), 8 + n * 3f, n % 2 == 0 ? GOLD : BLUE, 18, false);
            }
        }
        if (t == 34) speak("grailwar.speech.castoria.np2");
        if (t == 40) {
            Vfx.of(VfxKind.DOME, c).a(12f).color(0x50FFE6A0).variant(0).life(60).range(160).send(level());
            Vfx.lensStreak(level(), c.add(0, 8, 0), 18, GOLD, WHITE, 16);
        }
        // the promised star shines on her friends: healed, cleared, hard to bring down
        if (t == 58) {
            Vfx.flash(level(), c, 0.8f, 96, WHITE, 14);
            heal(getMaxHealth() * 0.15f);
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 1));
            for (LivingEntity ally : alliesNear(c, 22)) {
                for (var effect : ally.getActiveEffects().stream().filter(e -> !e.getEffect().value().isBeneficial()).toList()) {
                    ally.removeEffect(effect.getEffect());
                }
                ally.heal(ally.getMaxHealth() * 0.25f);
                ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 1));
                ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 300, 1));
                ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
                if (ally instanceof ServantEntity s) s.addNp(10);
                Vfx.of(VfxKind.SKY_PILLAR, ally.position()).a(1.0f).b(24).colors(GOLD, WHITE).life(20).range(128).send(level());
            }
            // and the foes caught in the light are burned by it, though she is no fighter
            for (LivingEntity e : enemiesNear(c, 16)) {
                e.invulnerableTime = 0;
                strike(e, attackDamage() * 3.0f, npSource(), 0.8, true);
                Vfx.burst(level(), e.getEyePosition(), Vfx.P_STAR_FRAGMENT, 12, 0.3f, 0.2f, GOLD, 20);
            }
            sound(GWSounds.HOLY_CHOIR, 2.0f, 1.2f);
            sound(GWSounds.HEAL, 1.6f, 1.0f);
        }
        if (t >= 60 && t <= 96 && t % 4 == 0) {
            Vec3 r = c.add((random.nextDouble() - 0.5) * 22, 0.2, (random.nextDouble() - 0.5) * 22);
            Vfx.burst(level(), r, Vfx.P_PETAL, 6, 0.15f, 0.3f, random.nextBoolean() ? WHITE : LEAF, 50);
        }
    }
}
