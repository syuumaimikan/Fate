package com.grailwar.entity.servant.fate_go;

import com.grailwar.core.ServantType;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Lilith, Berserker: the night demon of the old tablets, a cheeky stray who cuts with shears taller than she is,
 * throws apples and charms her prey before the dark swallows it. Her phantasm bends cause and effect to drag
 * the one she has charmed down into the dark.
 */
public class LilithEntity extends GrandOrderServant {
    private static final int PINK = 0xFFE56AA2, DARK = 0xFF2A1F2E, MUD = 0xFF1A0A14, CANDY = 0xFFFFC0E0, APPLE = 0xFFE0303A;
    /** Who she has charmed, and until which game tick. */
    private final Map<LivingEntity, Long> charmed = new WeakHashMap<>();

    private final ServantAction a1 = blade("attack1", 1, 1.05f, PINK, CANDY);
    private final ServantAction a2 = blade("attack2", -1, 1.05f, PINK, CANDY);
    private final ServantAction a3 = act("attack3", 16).rooted().cooldown(4).cooldownKey("melee").onTick((t, target) -> {
        // the shears open and snap: two cuts in one beat
        if (t == 3) sound(GWSounds.SHEARS, 0.8f, 1.3f);
        if (t == 6) swing(3.8, 70, 0.8f, 0.2, new Vec3(0, 0.6, 0.4), new Vec3(0, -0.2, 1), 120, 1.2f, PINK, CANDY);
        if (t == 9) swing(3.8, 70, 0.8f, 0.6, new Vec3(0, -0.6, 0.4), new Vec3(0, 0.2, 1), 120, 0.9f, PINK, CANDY);
    });
    private final ServantAction apple = act("apple", 12).rooted().cooldown(30).cooldownKey("apple").onTick((t, target) -> {
        // a bitten apple, thrown hard
        if (t == 5) {
            magicBolt(aimAt(target), APPLE, 0xFF6FBF6A, 0.9f);
            sound(GWSounds.THROW, 0.9f, 1.2f);
        }
    });

    /** Like a Shining Night: one foe is charmed. */
    private final ServantAction shiningNight = act("skill1", 18).rooted().cooldown(220).onTick((t, target) -> {
        if (t == 0) {
            speak("grailwar.speech.lilith.charm");
            sound(GWSounds.MAGIC_CAST, 1.0f, 1.3f);
        }
        if (t == 8 && target != null && target.isAlive() && target.distanceToSqr(this) < 14 * 14) {
            charm(target, 80, PINK);
            charmed.put(target, level().getGameTime() + 80);
            Vfx.of(VfxKind.ORION_HEARTS, target.getEyePosition()).dir(new Vec3(0, 0.3, 0)).life(30).range(64).send(level());
            Vfx.of(VfxKind.BEAM, getEyePosition()).dir(target.getEyePosition().subtract(getEyePosition())).a(0.08f).b(2)
                    .colors(CANDY, PINK).life(8).send(level());
            sound(GWSounds.CHIME_ECHO, 0.8f, 1.6f);
        }
    });
    /** Like Dancing Wings: a light step aside, and the next two blows find only air. */
    private final ServantAction dancingWings = act("skill2", 14).rooted().cooldown(180).onTick((t, target) -> {
        if (t == 2) {
            Vec3 aside = position().add(forward().yRot((float) (random.nextBoolean() ? Math.PI / 2 : -Math.PI / 2)).scale(3.5));
            Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_FEATHER, 12, 0.3f, 0.2f, DARK, 18);
            blinkTo(aside);
            evades = 2;
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1));
            sound(GWSounds.WINGS, 1.0f, 1.3f);
        }
    });
    /** Like an Ugly Love: strength and the gauge, at the cost of her own composure. */
    private final ServantAction uglyLove = act("skill3", 16).rooted().cooldown(260).onTick((t, target) -> {
        if (t == 0) speak("grailwar.speech.lilith.love");
        if (t == 8) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 240, 1));
            addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60, 0, false, false));
            addNp(35);
            Vfx.of(VfxKind.AURA, position()).a(1.2f).color(PINK).variant(Vfx.P_BLOOD_ROSE).life(40).follow(this).send(level());
            sound(GWSounds.HEARTBEAT, 1.2f, 1.2f);
        }
    });
    private final ServantAction np = act("np", 86).rooted().cinematic().onTick(this::npTick);

    public LilithEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.LILITH;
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

    private boolean isCharmed(LivingEntity e) {
        Long until = charmed.get(e);
        return until != null && until > level().getGameTime();
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        // charm first when the phantasm is near: it cuts far deeper into the charmed
        if (getNp() >= 80 && dist < 12 && ready(shiningNight) && !isCharmed(target)) return shiningNight;
        if (dist < 12 && ready(shiningNight) && random.nextInt(140) == 0) return shiningNight;
        if (dist < 5 && ready(dancingWings) && getHealth() < getMaxHealth() * 0.6f && random.nextInt(40) == 0) return dancingWings;
        if (getNp() < 70 && ready(uglyLove) && random.nextInt(160) == 0) return uglyLove;
        if (dist > 5 && dist < 14 && ready(apple) && random.nextInt(25) == 0) return apple;
        if (dist < 4 && cooldowns.getInt("melee") <= 0) return switch (combo++ % 3) { case 0 -> a1; case 1 -> a2; default -> a3; };
        return null;
    }

    private void npTick(int t, @Nullable LivingEntity target) {
        Vec3 at = target != null && target.isAlive() ? target.getBoundingBox().getCenter() : local(0, 1, 5);
        Vec3 feet = target != null && target.isAlive() ? target.position() : local(0, 0, 5);
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.lilith", PINK, DARK, 84);
            speak("grailwar.speech.lilith.np1");
            sound(GWSounds.NP_CHARGE, 1.4f, 1.25f);
            Vfx.of(VfxKind.AURA, position()).a(1.6f).color(MUD).variant(Vfx.P_CURSED_MUD).life(84).follow(this).send(level());
        }
        // the dark comes out of her like mud and runs to the one she has charmed
        if (t >= 6 && t <= 22 && t % 4 == 2) {
            Vec3 from = position().add(0, 0.15, 0);
            Vfx.of(VfxKind.TORRENT, from).dir(feet.add(0, 0.15, 0).subtract(from)).a(0.8f + t * 0.06f).colors(MUD, PINK)
                    .variant(1).life(14).range(80).send(level());
            Vfx.burst(level(), from.add(feet.subtract(from).scale(t / 24.0)), Vfx.P_CURSED_MUD, 10, 0.25f, 0.4f, MUD, 26);
            if (t == 10) sound(GWSounds.CURSE, 1.3f, 0.7f);
        }
        if (t == 22) {
            Vfx.of(VfxKind.DOME, feet).a(3.2f).color(0x9A1A0A14).variant(1).life(60).range(80).send(level());
        }
        // snakes come up out of the mud and coil round it
        if (t >= 24 && t <= 34 && t % 2 == 0) {
            int i = (t - 24) / 2;
            double a = i * Math.PI * 2 / 6;
            Vec3 base = feet.add(Math.cos(a) * 1.3, 0.05, Math.sin(a) * 1.3);
            Vfx.of(VfxKind.LIGHTNING, base).dir(new Vec3(-Math.cos(a) * 0.9, 2.4, -Math.sin(a) * 0.9)).a(0.12f).b(0.7f)
                    .colors(0xFF2A4A2A, 0xFF9AE07A).life(26).send(level());
            if (target != null) target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 6));
            if (i == 0) sound(GWSounds.CHAIN, 1.0f, 0.6f);
        }
        if (t == 30) speak("grailwar.speech.lilith.np2");
        // the shears: they open around it, tremble, and at the snap the dark takes it
        if (t == 28) {
            Vec3 dir = at.subtract(getEyePosition());
            Vfx.of(VfxKind.LILITH_SHEARS, at).dir(dir).a(7.5f).colors(PINK, 0xFFE8DCE6).life(40).range(96).send(level());
        }
        if (t == 40) sound(GWSounds.SHEARS, 2.0f, 0.75f);
        if (t == 49) {
            boolean wasCharmed = target != null && isCharmed(target);
            Vfx.impactFrame(level(), at, Vfx.INK_CRIMSON, 5);
            Vfx.screenSlash(level(), position(), 2, 45, PINK, 10);
            Vfx.flash(level(), at, 0.8f, 48, PINK, 8);
            Vfx.shake(level(), at, 1.4f, 40, 14);
            Vfx.chromaticAberration(level(), at, 0.5f, 26, 0.25f, 0.1f);
            Vfx.burst(level(), at, Vfx.P_BLOOD_ROSE, 34, 0.55f, 0.25f, PINK, 30);
            sound(GWSounds.BIG_IMPACT, 1.6f, 1.1f);
            if (target != null && target.isAlive()) {
                target.invulnerableTime = 0;
                strike(target, attackDamage() * (wasCharmed ? 6.4f : 4.6f), npSource(), 0.3, true);
                target.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 1));
                target.addEffect(new MobEffectInstance(MobEffects.WITHER, 120, 0));
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1));
            }
            for (LivingEntity e : enemiesNear(feet, 3.5)) {
                if (e == target) continue;
                strike(e, attackDamage() * 1.6f, npSource(), 0.6, true);
            }
        }
        // and the dark closes over the place it stood
        if (t >= 52 && t <= 70 && t % 6 == 4) {
            Vfx.of(VfxKind.CLOUD, feet.add(0, 0.8, 0)).a(2.4f - (t - 52) * 0.08f).colors(MUD, 0xFF5A1038).life(26).send(level());
            Vfx.burst(level(), feet.add(0, 0.3, 0), Vfx.P_CURSED_MUD, 14, 0.2f, 0.5f, MUD, 30);
        }
    }
}
