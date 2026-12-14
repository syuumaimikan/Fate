package com.grailwar.entity.servant.fate_go;

import com.grailwar.core.ServantType;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;

/**
 * Nemo / Noah, Rider: the captain grown up, with Noah, builder of the ark, mixed into his saint graph. When it is
 * time to save the world he switches on Noah mode and sparkles. His phantasm brings the rain and the flood, sails
 * the ark across the field with its ram leading, and ends under the rainbow of the covenant.
 */
public class NemoNoahEntity extends GrandOrderServant {
    private static final int AQUA = 0xFF62C3FF, GOLD = 0xFFE6C463, WHITE = 0xFFF3F5F7, SEA = 0xFF2A6AB8, HULL = 0xFFFFD9A0;
    private static final int ARK_START = 26, ARK_LIFE = 72;
    private static final float ARK_LENGTH = 22, ARK_TRAVEL = 46;
    private final Set<LivingEntity> rammed = new HashSet<>();
    private Vec3 arkFrom = Vec3.ZERO, arkDir = new Vec3(0, 0, 1);

    private final ServantAction a1 = blade("attack1", 1, 1.0f, AQUA, WHITE);
    private final ServantAction a2 = act("attack2", 13).rooted().cooldown(3).cooldownKey("melee").onTick((t, target) -> {
        // the trident's thrust
        if (t == 3) sound(GWSounds.THRUST, 1.0f, 1.1f);
        if (t == 6) {
            Vec3 from = local(0, 1.2, 0.6), to = local(0, 1.2, 4.6);
            Vfx.of(VfxKind.BEAM, from).dir(to.subtract(from)).a(0.35f).b(2).colors(AQUA, WHITE).life(6).send(level());
            for (LivingEntity e : enemiesInCapsule(from, to, 0.9)) strike(e, attackDamage() * 1.15f, meleeSource(), 0.6, false);
        }
    });
    private final ServantAction a3 = act("attack3", 15).rooted().cooldown(4).cooldownKey("melee").onTick((t, target) -> {
        if (t == 4) sound(GWSounds.SWING_HEAVY, 1.0f, 1.0f);
        if (t == 7) {
            swing(4.0, 100, 1.25f, 1.0, new Vec3(-0.6, 0.2, 0.4), new Vec3(0.6, 0, 1), 180, 1.0f, AQUA, WHITE);
            Vec3 from = position().add(0, 0.2, 0);
            Vfx.of(VfxKind.TORRENT, from).dir(forward().scale(6)).a(1.4f).colors(SEA, WHITE).life(12).send(level());
        }
    });

    /** Voyager of Salvation: the whole crew hits harder and fills its gauge; the animals aboard most of all. */
    private final ServantAction voyager = act("skill1", 18).rooted().cooldown(240).onTick((t, target) -> {
        if (t == 0) {
            speak("grailwar.speech.nemo_noah.voyager");
            sound(GWSounds.WAR_HORN, 1.4f, 0.55f);
        }
        if (t != 9) return;
        addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 0));
        addNp(10);
        for (LivingEntity ally : alliesNear(position(), 16)) {
            ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 0));
            if (ally instanceof ServantEntity s) s.addNp(10);
        }
        for (Animal beast : level().getEntitiesOfClass(Animal.class, getBoundingBox().inflate(16),
                a -> a instanceof TamableAnimal tame && tame.isTame())) {
            beast.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 1));
            beast.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 300, 0));
        }
        Vfx.circle(level(), position().add(0, 0.08, 0), new Vec3(0, 1, 0), 4f, AQUA, 30, Vfx.TEX_SUMMON, 2);
        Vfx.of(VfxKind.MACH_RINGS, position()).dir(new Vec3(0, 4, 0)).a(3f).b(3).colors(AQUA, GOLD).life(18).send(level());
    });
    /** Protection of Faith: cleansed, healed, and the gauge raised. */
    private final ServantAction faith = act("skill2", 16).rooted().cooldown(220).onTick((t, target) -> {
        if (t == 8) {
            for (var effect : getActiveEffects().stream().filter(e -> !e.getEffect().value().isBeneficial()).toList()) {
                removeEffect(effect.getEffect());
            }
            heal(getMaxHealth() * 0.2f);
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0));
            addNp(30);
            Vfx.of(VfxKind.SKY_PILLAR, position()).a(1.0f).b(24).colors(GOLD, WHITE).life(18).range(96).send(level());
            sound(GWSounds.HEAL, 1.2f, 1.2f);
        }
    });
    /** Zohar's Stone: the stone of Noah's ark lights him; the next two blows do not land. */
    private final ServantAction zohar = act("skill3", 14).rooted().cooldown(260).onTick((t, target) -> {
        if (t == 6) {
            evades = 2;
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 0));
            Vfx.flare(level(), position().add(0, 1.4, 0), 2.2f, 0xFFFFF4C8, 16);
            Vfx.burst(level(), position().add(0, 1.4, 0), Vfx.P_STAR_FRAGMENT, 24, 0.4f, 0.18f, GOLD, 26);
            sound(GWSounds.CHIME_ECHO, 1.0f, 1.5f);
        }
    });
    private final ServantAction np = act("np", 112).rooted().cinematic().onTick(this::npTick);

    public NemoNoahEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.NEMO_NOAH;
    }

    @Override
    protected ServantAction noblePhantasm(@Nullable LivingEntity target) {
        return np;
    }

    @Override
    protected float npManaCost() {
        return 100;
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 16 && ready(voyager) && random.nextInt(130) == 0) return voyager;
        if ((getHealth() < getMaxHealth() * 0.55f || getNp() < 50) && ready(faith) && random.nextInt(90) == 0) return faith;
        if (dist < 6 && ready(zohar) && random.nextInt(100) == 0) return zohar;
        if (dist < 4.5 && cooldowns.getInt("melee") <= 0) return switch (combo++ % 3) { case 0 -> a1; case 1 -> a2; default -> a3; };
        return null;
    }

    /** Where the ark's bow is, matching the client's easing. */
    private Vec3 bowAt(int t) {
        float q = Mth.clamp((t - ARK_START) / (ARK_LIFE * 0.82f), 0, 1);
        q = q * q * (3 - 2 * q);
        return arkFrom.add(arkDir.scale(ARK_TRAVEL * q)).add(arkDir.scale(ARK_LENGTH * 0.5));
    }

    private void npTick(int t, @Nullable LivingEntity target) {
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.nemo_noah", AQUA, GOLD, 110);
            speak("grailwar.speech.nemo_noah.np1");
            sound(GWSounds.NP_CHARGE, 1.6f, 1.0f);
            // Noah mode: he sparkles
            Vfx.of(VfxKind.AURA, position()).a(1.5f).color(GOLD).variant(Vfx.P_STAR_FRAGMENT).life(110).follow(this).send(level());
            rammed.clear();
            Vec3 aim = target != null && target.isAlive() ? target.position().subtract(position()) : forward();
            arkDir = new Vec3(aim.x, 0, aim.z).lengthSqr() < 1e-4 ? forward() : new Vec3(aim.x, 0, aim.z).normalize();
            arkFrom = position().subtract(arkDir.scale(16)).add(0, 1.2, 0);
        }
        // forty days of rain, compressed into a few seconds
        if (t >= 4 && t <= 70 && t % 2 == 0) {
            for (int i = 0; i < 4; i++) {
                Vec3 g = position().add(arkDir.scale(10)).add((random.nextDouble() - 0.5) * 40, 0, (random.nextDouble() - 0.5) * 40);
                Vfx.of(VfxKind.BEAM, g.add(0, 18, 0)).dir(new Vec3(0.6, -18, 0.3)).a(0.04f).b(1).colors(0xFFB8D8F0, WHITE).life(4).range(96).send(level());
            }
        }
        if (t == 8) sound(GWSounds.THUNDER, 1.6f, 0.7f);
        // the flood rises
        if (t == 18) {
            sound(GWSounds.FLOOD, 2.4f, 0.85f);
            Vfx.of(VfxKind.TORRENT, arkFrom.subtract(0, 1, 0)).dir(arkDir.scale(ARK_TRAVEL + 10)).a(6f).colors(SEA, WHITE).life(56).range(160).send(level());
        }
        if (t >= 18 && t <= 60 && t % 6 == 0) {
            Vfx.shockwave(level(), position().add(arkDir.scale(10)).add(0, 0.2, 0), 8 + (t - 18) * 0.35f, AQUA, 18, false);
        }
        // the ark, ram first
        if (t == ARK_START) {
            Vfx.of(VfxKind.NOAH_ARK, arkFrom).dir(arkDir.scale(ARK_TRAVEL)).a(ARK_LENGTH).colors(HULL, AQUA).life(ARK_LIFE).range(192).send(level());
            Vfx.flash(level(), arkFrom, 0.6f, 80, HULL, 10);
            sound(GWSounds.WAR_HORN, 2.0f, 0.5f);
        }
        if (t == 40) speak("grailwar.speech.nemo_noah.np2");
        if (t > ARK_START && t <= ARK_START + ARK_LIFE * 0.85f) {
            Vec3 bow = bowAt(t), prev = bowAt(t - 1);
            for (LivingEntity e : enemiesInCapsule(prev.subtract(0, 1.5, 0), bow.subtract(0, 1.5, 0), 4.8)) {
                if (!rammed.add(e)) continue;
                e.invulnerableTime = 0;
                strike(e, attackDamage() * 5.4f, npSource(), 2.4, true);
                e.setDeltaMovement(e.getDeltaMovement().add(arkDir.scale(1.2)).add(0, 0.5, 0));
                Vfx.shockwave(level(), e.position().add(0, 0.2, 0), 4f, AQUA, 14, true);
                Vfx.burst(level(), e.getBoundingBox().getCenter(), Vfx.P_GLOW, 24, 0.6f, 0.3f, WHITE, 20);
                if (rammed.size() == 1) {
                    Vfx.impactFrame(level(), e.getBoundingBox().getCenter(), Vfx.INK_CYAN, 6);
                    Vfx.shake(level(), e.position(), 1.6f, 64, 16);
                    sound(GWSounds.BIG_IMPACT, 2.0f, 0.8f);
                }
            }
            if (t % 8 == 0) Vfx.burst(level(), bow.subtract(0, 1.2, 0), Vfx.P_GLOW, 16, 0.5f, 0.3f, WHITE, 18);
        }
        // the rain stops; a dove, and the rainbow of the covenant
        if (t == 96) {
            Vec3 c = position().add(arkDir.scale(14));
            Vfx.of(VfxKind.NOAH_ARK, c).dir(arkDir).a(20f).variant(1).life(60).range(192).send(level());
            Vfx.burst(level(), c.add(0, 8, 0), Vfx.P_FEATHER, 20, 0.3f, 0.3f, WHITE, 50);
            sound(GWSounds.HOLY_CHOIR, 1.4f, 1.2f);
            for (LivingEntity ally : alliesNear(position(), 20)) if (ally instanceof ServantEntity s) s.addNp(15);
            addNp(5);
        }
    }
}
