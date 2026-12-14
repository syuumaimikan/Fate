package com.grailwar.entity.servant.fate_go;

import com.grailwar.core.ServantType;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Metatron Jeanne, Ruler: the archangel Metatron called down with Jeanne d'Arc as its outer shell, a judge with no
 * mercy in it. Her throne feeds her gauge; as the absolute agent she grows until her head is in the sky; her
 * phantasm takes the form people imagine as the highest of angels and passes judgement in pillars of fire.
 */
public class MetatronJeanneEntity extends GrandOrderServant {
    private static final int GOLD = 0xFFFFE08A, WHITE = 0xFFFBF7EC, FLAME = 0xFFFFB347, BLUE = 0xFF9FD8FF;
    private static final ResourceLocation GIANT = ResourceLocation.fromNamespaceAndPath("grailwar", "absolute_agent");
    private int giantTicks;

    private final ServantAction a1 = blade("attack1", 1, 1.0f, GOLD, WHITE);
    private final ServantAction a2 = blade("attack2", -1, 1.0f, GOLD, WHITE);
    private final ServantAction a3 = act("attack3", 15).rooted().cooldown(4).cooldownKey("melee").onTick((t, target) -> {
        if (t == 3) sound(GWSounds.SWING_HEAVY, 1, 1.1f);
        if (t == 7) {
            swing(4.2, 90, 1.4f, 0.9, new Vec3(0, 1, 0.3), new Vec3(0, -0.3, 1), 170, 1.0f, GOLD, WHITE);
            Vfx.shockwave(level(), local(0, 0.1, 2), 3f, GOLD, 12, false);
        }
    });

    /** Seventy-Two True Names: she cannot be bound and slips the next blows. */
    private final ServantAction trueNames = act("skill1", 16).rooted().cooldown(220).onTick((t, target) -> {
        if (t == 0) speak("grailwar.speech.metatron_jeanne.names");
        if (t == 8) {
            for (var effect : getActiveEffects().stream().filter(e -> !e.getEffect().value().isBeneficial()).toList()) {
                removeEffect(effect.getEffect());
            }
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, 1));
            evades = 2;
            addNp(30);
            for (int i = 0; i < 3; i++) {
                Vfx.circle(level(), position().add(0, 0.6 + i * 0.7, 0), new Vec3(0, 1, 0), 1.2f + i * 0.2f, GOLD, 26, Vfx.TEX_RUNE, i % 2 == 0 ? 3 : -3);
            }
            sound(GWSounds.HOLY_CHOIR, 0.9f, 1.3f);
        }
    });
    /** Contracted Angels: her allies' skills come round sooner, and the verdict falls on one foe. */
    private final ServantAction angels = act("skill2", 18).rooted().cooldown(240).onTick((t, target) -> {
        if (t == 0) speak("grailwar.speech.metatron_jeanne.verdict");
        if (t != 9) return;
        for (LivingEntity ally : alliesNear(position(), 16)) {
            if (ally instanceof ServantEntity s) s.recoverSkillCooldowns(60);
            Vfx.burst(level(), ally.position().add(0, 2, 0), Vfx.P_HOLY_FEATHER, 10, 0.15f, 0.3f, WHITE, 40);
        }
        addNp(15);
        Vfx.burst(level(), position().add(0, 2.2, 0), Vfx.P_HOLY_FEATHER, 24, 0.35f, 0.3f, WHITE, 50);
        if (target != null && target.isAlive() && target.distanceToSqr(this) < 20 * 20) {
            // guilty
            Vfx.of(VfxKind.SKY_PILLAR, target.position()).a(0.8f).b(24).colors(GOLD, WHITE).life(14).range(96).send(level());
            target.invulnerableTime = 0;
            strike(target, attackDamage() * 0.9f, magicSource(target), 0.2, false);
            sound(GWSounds.THUNDER, 0.8f, 1.4f);
        }
    });
    /** Absolute Agent: her body swells until her head is in the sky. */
    private final ServantAction agent = act("skill3", 22).rooted().cooldown(320).onTick((t, target) -> {
        if (t == 0) {
            speak("grailwar.speech.metatron_jeanne.agent");
            sound(GWSounds.ENUMA_PRESSURE, 1.0f, 1.4f);
        }
        if (t == 12) {
            AttributeInstance scale = getAttribute(Attributes.SCALE);
            if (scale != null && !scale.hasModifier(GIANT)) {
                scale.addTransientModifier(new AttributeModifier(GIANT, 1.2, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
            giantTicks = 240;
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 240, 1));
            Vfx.shockwave(level(), position().add(0, 0.1, 0), 8f, GOLD, 20, true);
            Vfx.of(VfxKind.SKY_PILLAR, position()).a(2.2f).b(40).colors(GOLD, WHITE).life(20).range(128).send(level());
            Vfx.shake(level(), position(), 1.0f, 40, 14);
            sound(GWSounds.EARTH, 1.6f, 0.7f);
        }
    });
    private final ServantAction np = act("np", 100).rooted().cinematic().onTick(this::npTick);

    public MetatronJeanneEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.METATRON_JEANNE;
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
        // Throne Creation: her seat of judgement feeds the gauge
        if (tickCount % 40 == 0) addNp(2);
        if (giantTicks > 0 && --giantTicks == 0) {
            AttributeInstance scale = getAttribute(Attributes.SCALE);
            if (scale != null) scale.removeModifier(GIANT);
            Vfx.burst(level(), position().add(0, 1.5, 0), Vfx.P_HOLY_FEATHER, 20, 0.3f, 0.3f, WHITE, 30);
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 8 && ready(agent) && random.nextInt(120) == 0) return agent;
        if (getHealth() < getMaxHealth() * 0.6f && ready(trueNames) && random.nextInt(40) == 0) return trueNames;
        if (dist < 20 && ready(angels) && random.nextInt(140) == 0) return angels;
        double reach = 4 * (giantTicks > 0 ? 1.8 : 1);
        if (dist < reach && cooldowns.getInt("melee") <= 0) return switch (combo++ % 3) { case 0 -> a1; case 1 -> a2; default -> a3; };
        return null;
    }

    private void npTick(int t, @Nullable LivingEntity target) {
        Vec3 f = forward();
        Vec3 angel = position().add(0, 10, 0).subtract(f.scale(5));
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.metatron_jeanne", GOLD, WHITE, 98);
            speak("grailwar.speech.metatron_jeanne.np1");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.9f);
            Vfx.of(VfxKind.SKY_PILLAR, position()).a(1.2f).b(30).colors(GOLD, WHITE).life(26).range(128).send(level());
            Vfx.burst(level(), position().add(0, 1.5, 0), Vfx.P_HOLY_FEATHER, 30, 0.4f, 0.3f, WHITE, 40);
        }
        if (t == 10) Vfx.of(VfxKind.GATHER, position().add(0, 1.4, 0)).a(4f).b(4).colors(GOLD, WHITE).life(16).variant(Vfx.P_GLOW).send(level());
        // the true form: seventy-two wings, the eyes on them opening, the halo and the forty-nine gems
        if (t == 22) {
            Vfx.of(VfxKind.METATRON_SERAPH, angel).dir(f).a(11f).colors(GOLD, WHITE).life(78).range(192).send(level());
            Vfx.flash(level(), angel, 0.8f, 96, WHITE, 12);
            Vfx.fovPunch(level(), position(), 0.2f, 20);
            sound(GWSounds.HOLY_CHOIR, 2.4f, 0.8f);
            sound(GWSounds.WINGS, 2.0f, 0.6f);
        }
        if (t == 34) {
            speak("grailwar.speech.metatron_jeanne.np2");
            Vfx.chromaticAberration(level(), position(), 0.3f, 30, 0.15f, 0.05f);
            Vfx.lensStreak(level(), angel, 22, GOLD, WHITE, 18);
        }
        if (t >= 36 && t <= 50 && t % 3 == 0) {
            Vfx.burst(level(), angel.subtract(0, 2, 0), Vfx.P_HOLY_FEATHER, 16, 0.6f, 0.35f, WHITE, 50);
        }
        // the flame that was here: judgement comes down on every foe as a pillar of fire
        if (t == 52) {
            boolean first = true;
            for (LivingEntity foe : foesByDistance(position(), 24)) {
                Vec3 at = foe.position();
                Vfx.of(VfxKind.BEAM, angel).dir(foe.getBoundingBox().getCenter().subtract(angel)).a(1.1f).b(2).c(2)
                        .colors(FLAME, WHITE).life(16).range(160).send(level());
                Vfx.of(VfxKind.SKY_PILLAR, at).a(2.2f).b(48).colors(FLAME, WHITE).life(30).range(160).send(level());
                Vfx.of(VfxKind.MOLTEN_FIELD, at).a(2.6f).colors(FLAME, GOLD).life(60).range(96).send(level());
                foe.invulnerableTime = 0;
                float mul = foe instanceof Enemy ? 5.6f : 4.6f;
                if (strike(foe, attackDamage() * mul, npSource(), 0.8, true)) foe.igniteForSeconds(4);
                if (first) Vfx.impactFrame(level(), at.add(0, 1, 0), Vfx.INK_GOLD, 6);
                first = false;
            }
            Vfx.shake(level(), position(), 1.6f, 64, 18);
            Vfx.flash(level(), position(), 1.0f, 80, WHITE, 10);
            sound(GWSounds.NP_RELEASE, 2.4f, 0.8f);
            sound(GWSounds.EXPLOSION, 2.0f, 0.7f);
        }
        if (t == 56) {
            Vfx.shockwave(level(), position().add(0, 0.1, 0), 24f, GOLD, 24, true);
            Vfx.of(VfxKind.MACH_RINGS, position()).dir(new Vec3(0, 10, 0)).a(8f).b(5).colors(GOLD, WHITE).life(24).range(128).send(level());
        }
        // and the angels' mercy for her own side
        if (t == 62) {
            heal(getMaxHealth() * 0.2f);
            for (LivingEntity ally : alliesNear(position(), 20)) {
                ally.heal(ally.getMaxHealth() * 0.25f);
                if (ally instanceof ServantEntity s) s.addNp(10);
                Vfx.of(VfxKind.SKY_PILLAR, ally.position()).a(0.9f).b(18).colors(BLUE, WHITE).life(18).range(96).send(level());
            }
            sound(GWSounds.HEAL, 1.6f, 1.1f);
        }
        if (t >= 66 && t <= 92 && t % 5 == 1) {
            Vec3 r = position().add((random.nextDouble() - 0.5) * 30, 12, (random.nextDouble() - 0.5) * 30);
            Vfx.burst(level(), r, Vfx.P_HOLY_FEATHER, 10, 0.2f, 0.35f, WHITE, 70);
        }
    }
}
