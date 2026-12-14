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
 * Hassan-i-Sabbah (True Assassin) - The Old Man of the Mountain.
 * Zabaniya: Delusional Heartbeat, Zabaniya: Delusion Illusion.
 * Hundred Faces, presence concealment, instant death.
 */
public class HassanEntity extends ServantEntity {
    public static final int SHADOW_BLUE = 0xFF3A4050, SHADOW_WHITE = 0xFFE8E8F0, HEART_RED = 0xFFDC143C, ZABANIYA_PURPLE = 0xFF4A004A;

    private int combo;
    private int comboTimer;

    private final ServantAction atk1 = act("attack1", 8).rooted().cooldown(1).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.2f, 1.3f);
        if (t == 2) swing(2.5, 60, 1.0f, 0.4, new Vec3(0.4, 0, 0.3), new Vec3(0, 0, 1), 100, 1.0f, SHADOW_BLUE, SHADOW_WHITE);
    });
    private final ServantAction atk2 = act("attack2", 8).rooted().cooldown(1).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.2f, 1.4f);
        if (t == 2) swing(2.5, 60, 1.0f, 0.4, new Vec3(-0.4, 0, 0.3), new Vec3(0, 0.1, 1), 90, 1.0f, SHADOW_BLUE, SHADOW_WHITE);
    });
    private final ServantAction atk3 = act("attack3", 12).rooted().cooldown(4).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1.1f, 1.2f);
        if (t == 3) {
            Vec3 c = local(0, 0, 3.0);
            VfxMath.slash(position().add(0, 1.2, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 140, 2.5f, SHADOW_BLUE, HEART_RED, 10).send(level());
            slam(c, 2.5, 1.4f, 1.0, SHADOW_BLUE, 0.45f);
            sound(GWSounds.SLAM, 0.9f, 1.3f);
        }
    });

    /** Hundred Faces: Splits into multiple bodies. */
    private final ServantAction throwing = act("skill1", 22).rooted().cooldown(185).onTick((t, target) -> {
        if (t != 8 && t != 11 && t != 14) return;
        Vec3 from = local(0.38, 1.47, 0.58);
        Vec3 direction = aimDir();
        Vec3 end = from.add(direction.scale(13));
        Vfx.of(VfxKind.BEAM, from).dir(end.subtract(from)).a(0.06f).b(3)
                .colors(SHADOW_WHITE, SHADOW_BLUE).life(5).variant(2).send(level());
        sound(GWSounds.SWING, 0.85f, 1.41f);
        for (LivingEntity hit : enemiesInCapsule(from, end, 0.32)) {
            if (hasLineOfSight(hit) && strike(hit, attackDamage() * 0.75f, meleeSource(), 0.18, false)) hitSpark(hit, SHADOW_WHITE);
        }
    });

    /** Self-Modification: a temporary increase in physical attack power. */
    private final ServantAction selfModification = act("skill2", 25).rooted().cooldown(120).onTick((t, target) -> {
        if (t != 12) return;
        addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 115, 1));
        sound(GWSounds.CURSE, 0.9f, 0.85f);
        Vfx.of(VfxKind.GATHER, local(0.36, 1.41, 0.23)).a(1.28f).b(2)
                .colors(HEART_RED, ZABANIYA_PURPLE).variant(Vfx.P_EMBER).life(13).send(level());
    });

    /** Presence Concealment: Perfect stealth. */
    private final ServantAction presenceConcealment = act("skill3", 15).rooted().cooldown(100).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.hassan.concealment");
            sound(GWSounds.STEALTH, 1.5f, 1f);
            Vfx.of(VfxKind.PILLAR, position()).a(1.5f).b(5).colors(SHADOW_BLUE, SHADOW_WHITE).life(15).send(level());
        }
        if (t == 7) {
            addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 400, 0));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 2));
            Vfx.of(VfxKind.BURST, position().add(0, 1.2, 0)).a(0.2f).b(10).colors(SHADOW_BLUE, SHADOW_WHITE).life(10).send(level());
            sound(GWSounds.BUFF, 1.3f, 1.3f);
        }
    });

    /** Zabaniya: Delusion Illusion - The ultimate assassination technique. */
    private Vec3 heartFocus;
    private final ServantAction np = act("np", 63).rooted().cinematic().onTick(this::npTick)
            .onEnd(() -> heartFocus = null);

    public HassanEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.HASSAN;
    }

    protected float magicPower() {
        return attackDamage() * 1.5f;
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Shadow particles
        if (tickCount % 30 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.2 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.1, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(SHADOW_BLUE, ZABANIYA_PURPLE).life(20).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (ready(throwing) && random.nextInt(120) == 0) return throwing;
        if (dist < 14 && ready(selfModification) && random.nextInt(80) == 0) return selfModification;
        if (dist < 10 && ready(presenceConcealment) && (getHealth() < getMaxHealth() * 0.6f || random.nextInt(100) == 0)) return presenceConcealment;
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

    @Override
    protected boolean npNeedsTarget() {
        return true;
    }

    /**
     * Zabaniya, Delusional Heartbeat. The bindings fall from Shaytan's arm and it stretches across the gap to touch the
     * victim's chest; it draws back a replica of the heart made of ether, which beats louder and faster in the
     * darkness until the hand closes on it, and the real heart bursts with it.
     */
    private void npTick(int t, @Nullable LivingEntity target) {
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.hassan", ZABANIYA_PURPLE, HEART_RED, 70);
            speak("grailwar.speech.hassan.np1");
            sound(GWSounds.CURSE, 1.5f, 0.68f);
            Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_SMOKE, 30, 0.12f, 1.2f, 0xCC120A14, 40);
            Vfx.of(VfxKind.AURA, position()).a(1.3f).color(0xFF3A0A2A).life(50).follow(this).variant(Vfx.P_SMOKE).send(level());
        }
        if (t == 5) {
            // the cursed arm is unbound
            Vec3 shoulder = local(0.32, 1.49, 0.05);
            Vfx.burst(level(), shoulder, Vfx.P_FEATHER, 18, 0.25f, 0.28f, 0xFFCDBFA8, 26);
            sound(GWSounds.WHOOSH, 1.1f, 0.6f);
        }
        if (t == 9 && canReachHeart(target)) {
            Vec3 hand = local(0.32, 1.49, 0.35);
            heartFocus = target.getBoundingBox().getCenter().add(0, 0.17, 0);
            Vfx.of(VfxKind.ZABANIYA_HAND, hand).dir(heartFocus.subtract(hand)).colors(0xFF2A0A24, HEART_RED)
                    .life(42).range(96).send(level());
            sound(GWSounds.DIVE, 1.2f, 0.55f);
        }
        if (heartFocus != null && (t == 19 || t == 21)) {
            // the touch: a pale flash over the chest as the heart is copied
            if (t == 19) Vfx.flare(level(), heartFocus, 1.6f, 0xFFFFE0E4, 6);
            sound(GWSounds.HEARTBEAT, 1.0f, 0.9f);
        }
        if (heartFocus != null && (t == 28 || t == 33 || t == 37 || t == 39)) {
            float loud = 1.0f + (t - 28) * 0.07f;
            sound(GWSounds.HEARTBEAT, loud, 0.85f + (t - 28) * 0.02f);
            Vfx.flash(level(), heartFocus, 0.18f + (t - 28) * 0.012f, 24, HEART_RED, 5);
        }
        if (t == 29 && heartFocus != null) speak("grailwar.speech.hassan.np2");
        if (t != 40 || heartFocus == null) return;
        Vec3 at = local(0.38, 1.78, 0.75);
        sound(GWSounds.RUPTURE, 1.8f, 0.7f);
        Vfx.burst(level(), at, Vfx.P_SHARD, 26, 0.36f, 0.18f, HEART_RED, 20);
        Vfx.flare(level(), at, 1.2f, HEART_RED, 7);
        Vfx.impactFrame(level(), at, Vfx.INK_BLOOD, 5);
        if (canReachHeart(target) && strike(target, target.getMaxHealth() * 0.62f + magicPower() * 2.5f, npSource(), 0.18, true)) {
            Vec3 chest = target.getBoundingBox().getCenter().add(0, 0.17, 0);
            Vfx.flare(level(), chest, 2.2f, HEART_RED, 9);
            Vfx.burst(level(), chest, Vfx.P_SHARD, 44, 0.55f, 0.2f, 0xFFB00A24, 26);
            Vfx.burst(level(), chest, Vfx.P_SMOKE, 18, 0.18f, 0.9f, 0xAA5A0A18, 34);
            Vfx.of(VfxKind.SPIRAL, chest).dir(new Vec3(0, 1, 0)).a(0.9f).b(2).color(HEART_RED).life(14).variant(Vfx.P_EMBER).send(level());
            Vfx.shockwave(level(), target.position().add(0, 0.06, 0), 4.5f, 0xB0DC143C, 14, false);
            Vfx.shake(level(), chest, 0.6f, 24, 10);
            sound(GWSounds.HEARTBEAT, 1.6f, 0.45f);
        }
        heartFocus = null;
    }

    private boolean canReachHeart(@Nullable LivingEntity target) {
        return target != null && target.isAlive() && isHostileTo(target) && distanceToSqr(target) < 13 * 13
                && hasLineOfSight(target);
    }
}
