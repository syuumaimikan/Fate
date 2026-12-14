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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * U-Olga Marie, Unbeast: the planet's self-proclaimed head of state, giant-sized, a little horn on her brow, the four
 * elements at her call. Her phantasm runs the end of human history she once watched on a model of the Earth, and
 * plays it out for real over the field.
 */
public class UOlgaMarieEntity extends GrandOrderServant {
    private static final int VIOLET = 0xFF9A7BFF, ORANGE = 0xFFFF8A4C, OCEAN = 0xFF3A6AD8, LIGHT = 0xFFFFE6B0, WHITE = 0xFFF2F0F6;
    private static final int FIRE = 0xFFFF6A2A, WATER = 0xFF4AA8FF, WIND = 0xFFE6F6FF, EARTH = 0xFFB08A4A;
    private int npBoostTicks, gutsCooldown;

    private final ServantAction a1 = bolt("attack1", 1, 1.15f, FIRE, LIGHT);
    private final ServantAction a2 = bolt("attack2", 1, 1.15f, WATER, WHITE);
    private final ServantAction a3 = bolt("attack3", 4, 1.6f, VIOLET, ORANGE);

    /** Unprecedented: the phantasm will hit harder, and her own skills come round again sooner. */
    private final ServantAction unprecedented = act("skill1", 18).rooted().cooldown(220).onTick((t, target) -> {
        if (t == 0) speak("grailwar.speech.u_olga_marie.manifesto");
        if (t == 9) {
            npBoostTicks = 400;
            recoverSkillCooldowns(80);
            int[] elements = {FIRE, WATER, WIND, EARTH};
            for (int i = 0; i < 4; i++) {
                double a = i * Math.PI / 2;
                Vec3 c = position().add(Math.cos(a) * 2.2, 0.1, Math.sin(a) * 2.2);
                Vfx.circle(level(), c, new Vec3(0, 1, 0), 1.0f, elements[i], 30, Vfx.TEX_CASTER, 3);
                Vfx.of(VfxKind.SPIRAL, c).dir(new Vec3(0, 3, 0)).a(0.6f).b(2).color(elements[i]).life(20).variant(Vfx.P_GLOW).send(level());
            }
            sound(GWSounds.MAGIC_CAST, 1.4f, 0.8f);
        }
    });
    /** Earth-Shaking: the gauge fills at once, and the ground under her and her side pays for it. */
    private final ServantAction earthShaking = act("skill2", 22).rooted().cooldown(420).onTick((t, target) -> {
        if (t == 0) speak("grailwar.speech.u_olga_marie.shaking");
        if (t == 12) {
            addNp(100);
            hurt(damageSources().magic(), getMaxHealth() * 0.08f);
            for (LivingEntity ally : alliesNear(position(), 8)) ally.hurt(damageSources().magic(), ally.getMaxHealth() * 0.04f);
            Vfx.of(VfxKind.SKY_PILLAR, position()).a(2.5f).b(50).colors(VIOLET, ORANGE).life(22).range(128).send(level());
            Vfx.shockwave(level(), position().add(0, 0.1, 0), 10f, VIOLET, 22, true);
            Vfx.shake(level(), position(), 1.4f, 48, 20);
            sound(GWSounds.EARTH, 2.0f, 0.6f);
        }
    });
    /** Seamless: half the gauge spent on her own body. */
    private final ServantAction seamless = act("skill3", 18).rooted().cooldown(300).onTick((t, target) -> {
        if (t == 9) {
            setNp(Math.max(0, getNp() - 50));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 300, 1));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 1));
            Vfx.of(VfxKind.AURA, position()).a(1.8f).color(VIOLET).variant(Vfx.P_STAR_FRAGMENT).life(60).follow(this).send(level());
            sound(GWSounds.BUFF, 1.4f, 0.8f);
        }
    });
    private final ServantAction np = act("np", 124).rooted().cinematic().onTick(this::npTick);

    public UOlgaMarieEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.U_OLGA_MARIE;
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
    public boolean isRanged() {
        return true;
    }

    @Override
    public double preferredRange() {
        return 9;
    }

    @Override
    protected void serverTick() {
        if (npBoostTicks > 0) npBoostTicks--;
        if (gutsCooldown > 0) gutsCooldown--;
    }

    /** Guardian of Human History: she refuses to fall to a threat to humanity, once in a while. */
    @Override
    protected boolean preventDeath(DamageSource src) {
        if (gutsCooldown > 0) return false;
        gutsCooldown = 20 * 120;
        setHealth(getMaxHealth() * 0.3f);
        Vfx.of(VfxKind.SKY_PILLAR, position()).a(1.8f).b(30).colors(VIOLET, WHITE).life(20).range(96).send(level());
        sound(GWSounds.SUMMON, 1.4f, 0.7f);
        speak("grailwar.speech.u_olga_marie.guts");
        return true;
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (getNp() < 40 && ready(earthShaking) && random.nextInt(200) == 0) return earthShaking;
        if (ready(unprecedented) && getNp() > 60 && random.nextInt(80) == 0) return unprecedented;
        if (getNp() >= 50 && getNp() < 95 && ready(seamless) && dist < 10 && random.nextInt(160) == 0) return seamless;
        if (dist <= 20 && cooldowns.getInt("ranged") <= 0) return switch (combo++ % 3) { case 0 -> a1; case 1 -> a2; default -> a3; };
        return null;
    }

    private void npTick(int t, @Nullable LivingEntity target) {
        Vec3 field = groundAt(target, 22, 10);
        Vec3 globe = field.add(position()).scale(0.5).add(0, 14, 0);
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.u_olga_marie", VIOLET, ORANGE, 122);
            speak("grailwar.speech.u_olga_marie.np1");
            sound(GWSounds.NP_CHARGE, 2.0f, 0.7f);
            int[] elements = {FIRE, WATER, WIND, EARTH};
            for (int i = 0; i < 4; i++) {
                Vfx.of(VfxKind.SPIRAL, position().add(0, 0.2, 0)).dir(new Vec3(0, 5 + i, 0)).a(2.2f + i * 0.4f).b(3).color(elements[i])
                        .life(30).variant(Vfx.P_GLOW).send(level());
            }
        }
        // the model of the planet she watched it end on, as big as a hill over the field
        if (t == 10) {
            Vfx.of(VfxKind.CHALDEAS_GLOBE, globe).a(6.5f).colors(OCEAN, LIGHT).variant(1).life(112).range(192).send(level());
            Vfx.of(VfxKind.BEAM, position().add(0, 3, 0)).dir(globe.subtract(position().add(0, 3, 0))).a(0.5f).b(3)
                    .colors(VIOLET, WHITE).life(20).range(128).send(level());
            sound(GWSounds.ENUMA_PRESSURE, 2.0f, 0.6f);
        }
        // the simulated end is projected down onto the real ground, city by city
        if (t >= 34 && t <= 82 && t % 4 == 2) {
            double a = random.nextDouble() * Math.PI * 2, r = 4 + random.nextDouble() * 16;
            Vec3 g = field.add(Math.cos(a) * r, 0.1, Math.sin(a) * r);
            Vfx.of(VfxKind.BEAM, globe).dir(g.subtract(globe)).a(0.25f).b(2).colors(ORANGE, LIGHT).life(8).range(160).send(level());
            Vfx.shockwave(level(), g, 2.4f, ORANGE, 12, false);
            Vfx.burst(level(), g.add(0, 0.4, 0), Vfx.P_EMBER, 8, 0.3f, 0.2f, ORANGE, 16);
            for (LivingEntity e : enemiesNear(g, 2.5)) {
                e.invulnerableTime = 0;
                strike(e, attackDamage() * 0.35f, npSource(), 0.2, false);
            }
        }
        if (t == 46) {
            speak("grailwar.speech.u_olga_marie.np2");
            Vfx.chromaticAberration(level(), position(), 0.35f, 40, 0.2f, 0.05f);
        }
        // the four great elements sweep the field from four sides
        if (t == 78) {
            int[] elements = {FIRE, WATER, WIND, EARTH};
            for (int i = 0; i < 4; i++) {
                double a = i * Math.PI / 2 + Math.PI / 4;
                Vec3 from = field.add(Math.cos(a) * 22, 0.4, Math.sin(a) * 22);
                Vfx.of(VfxKind.TORRENT, from).dir(field.add(0, 0.4, 0).subtract(from).scale(2)).a(3.2f).colors(elements[i], WHITE)
                        .life(18).range(160).send(level());
            }
            sound(GWSounds.WIND_BURST, 2.0f, 0.6f);
            sound(GWSounds.FLOOD, 1.4f, 1.2f);
        }
        // and the planet comes apart over them
        if (t == 88) {
            float boost = npBoostTicks > 0 ? 1.3f : 1f;
            Vfx.of(VfxKind.SKY_PILLAR, field).a(7f).b(70).colors(ORANGE, WHITE).life(34).range(192).send(level());
            Vfx.of(VfxKind.BEAM, globe).dir(field.subtract(globe)).a(5f).b(3).c(2).colors(ORANGE, WHITE).life(18).range(192).send(level());
            Vfx.shockwave(level(), field.add(0, 0.1, 0), 26f, ORANGE, 30, true);
            Vfx.of(VfxKind.DEBRIS_LIFT, field).a(12f).b(40).colors(0xFF5A4A40, ORANGE).life(40).range(128).send(level());
            Vfx.impactFrame(level(), field.add(0, 1, 0), Vfx.INK_VIOLET, 7);
            Vfx.flash(level(), field, 1.0f, 120, WHITE, 14);
            Vfx.shake(level(), field, 2.2f, 96, 26);
            sound(GWSounds.ENUMA_COLLISION, 2.4f, 0.7f);
            sound(GWSounds.EXPLOSION, 2.4f, 0.5f);
            for (LivingEntity e : enemiesNear(field, 24)) {
                // strongest against those who carry the power of people and of the stars
                float mul = (e instanceof Player || e instanceof ServantEntity) ? 6.2f : 5.2f;
                e.invulnerableTime = 0;
                strike(e, attackDamage() * mul * boost, npSource(), 1.6, true);
            }
            for (LivingEntity ally : alliesNear(position(), 20)) {
                ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 0));
                if (ally instanceof ServantEntity s) s.addNp(10);
            }
        }
        if (t == 92) {
            Vfx.of(VfxKind.MOLTEN_FIELD, field).a(10f).colors(ORANGE, VIOLET).life(80).range(128).send(level());
            Vfx.of(VfxKind.MACH_RINGS, field).dir(new Vec3(0, 12, 0)).a(10f).b(5).colors(ORANGE, WHITE).life(26).range(160).send(level());
        }
    }
}
