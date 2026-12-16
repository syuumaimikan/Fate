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
 * Cu Chulainn - Lancer.
 * Gae Bolg, Protection from Arrows, Battle Continuation, Rune Magic.
 * Irish hero, spear that pierces the heart.
 */
public class CuChulainnEntity extends ServantEntity {
    public static final int SPEAR_BLUE = 0xFF1D3A8A, SPEAR_RED = 0xFFD62E2E, RUNE_GREEN = 0xFF2E8B57, GAE_BOLG_RED = 0xFFDC143C;

    private int combo;
    private int comboTimer;
    private boolean gaeBolgReady = true;
    @Nullable private Vec3 fatedHeart;

    private final ServantAction atk1 = act("attack1", 8).rooted().cooldown(1).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.2f, 1.2f);
        if (t == 2) swing(3.5, 80, 1.1f, 0.5, new Vec3(0.6, 0, 0.3), new Vec3(0, 0, 1), 120, 1.0f, SPEAR_BLUE, SPEAR_RED);
    });
    private final ServantAction atk2 = act("attack2", 8).rooted().cooldown(1).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.2f, 1.3f);
        if (t == 2) swing(3.5, 80, 1.1f, 0.5, new Vec3(-0.6, 0, 0.3), new Vec3(0, 0.1, 1), 110, 1.0f, SPEAR_BLUE, SPEAR_RED);
    });
    private final ServantAction atk3 = act("attack3", 12).rooted().cooldown(4).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1.1f);
        if (t == 4) {
            Vec3 c = local(0, 0, 4.0);
            VfxMath.slash(position().add(0, 1.4, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 160, 3.5f, SPEAR_BLUE, GAE_BOLG_RED, 12).send(level());
            slam(c, 3.5, 1.7f, 1.3, SPEAR_BLUE, 0.55f);
            sound(GWSounds.SLAM, 0.8f, 1.2f);
        }
    });

    /** Protection from Arrows: Avoids all ranged attacks. */
    private final ServantAction protectionFromArrows = act("skill1", 15).rooted().cooldown(100).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.cu.protection");
            sound(GWSounds.SHIELD, 1.3f, 1.1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(5f).b(2).d(8).colors(SPEAR_BLUE, RUNE_GREEN).life(15).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 7) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 2));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 4));
            Vfx.of(VfxKind.BURST, position().add(0, 1.4, 0)).a(0.25f).b(12).colors(SPEAR_BLUE, RUNE_GREEN).life(12).send(level());
            sound(GWSounds.BUFF, 1.3f, 1.2f);
        }
    });

    /** Battle Continuation: Survives fatal blows. */
    private final ServantAction battleContinuation = act("skill2", 18).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.cu.continuation");
            sound(GWSounds.BUFF, 1.5f, 1f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(6f).color(0x40D62E2E).life(50).follow(this).send(level());
        }
        if (t == 9) {
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 1));
            addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 4));
            heal(getMaxHealth() * 0.3f);
            Vfx.of(VfxKind.BURST, position().add(0, 1.4, 0)).a(0.3f).b(15).colors(SPEAR_RED, SPEAR_BLUE).life(15).send(level());
            sound(GWSounds.HEAL, 1.5f, 1f);
        }
    });

    /** Rune Magic: Norse runes for various effects. */
    private final ServantAction runeMagic = act("skill3", 22).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.cu.rune");
            sound(GWSounds.MAGIC_CAST, 1.3f, 1.1f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(6f).b(4).color(RUNE_GREEN).life(20).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 11) {
            int rune = random.nextInt(4);
            switch (rune) {
                case 0 -> { // Fehu - wealth/strength
                    addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 2));
                    speak("grailwar.speech.cu.rune_fehu");
                }
                case 1 -> { // Uruz - health/vitality
                    heal(getMaxHealth() * 0.4f);
                    addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 2));
                    speak("grailwar.speech.cu.rune_uruz");
                }
                case 2 -> { // Thurisaz - defense
                    addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 2));
                    addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 2));
                    speak("grailwar.speech.cu.rune_thurisaz");
                }
                case 3 -> { // Ansuz - wisdom/magic
                    addEffect(new MobEffectInstance(MobEffects.LUCK, 400, 2));
                    addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 2));
                    speak("grailwar.speech.cu.rune_ansuz");
                }
            }
            for (LivingEntity e : alliesNear(position(), 10)) {
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 1));
                e.heal(10.0f);
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.4, 0)).a(0.25f).b(15).colors(RUNE_GREEN, SPEAR_BLUE).life(15).send(level());
            sound(GWSounds.BUFF, 1.4f, 1.1f);
        }
    });

    /** Gáe Bolg Alternative - Soaring Throw: The spear that splits into thirty barbs. */
    private final ServantAction gaeBolgSoaring = act("skill4", 45).rooted().cinematic().cooldown(200).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.cu.gae_bolg_soaring");
            sound(GWSounds.NP_CHARGE, 1.5f, 0.8f);
            Vfx.of(VfxKind.GATHER, local(0.42, 1.67, -0.2)).a(5f).b(4).colors(GAE_BOLG_RED, SPEAR_BLUE).life(20).variant(Vfx.P_EMBER).send(level());
        }
        if (t == 10) {
            sound(GWSounds.WIND_BURST, 1.3f, 0.8f);
            Vfx.shockwave(level(), position().add(0, 0.06, 0), 5f, 0xB0DC143C, 16, true);
            setNoGravity(true);
        }
        if (t >= 10 && t < 24) {
            double k = 1 - (t - 10) / 14.0;
            Vec3 back = forward().scale(-0.3f * k);
            move(net.minecraft.world.entity.MoverType.SELF, new Vec3(back.x, 1.1f * k + 0.05, back.z));
            if (t % 2 == 0) Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_EMBER, 8, 0.15f, 0.2f, GAE_BOLG_RED, 16);
        }
        if (t >= 24 && t < 34) {
            setDeltaMovement(Vec3.ZERO);
            if (tg != null) lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, tg.getBoundingBox().getCenter());
        }
        if (t == 26) {
            Vec3 tip = local(0.34, 2.05, 0.2);
            Vfx.of(VfxKind.GATHER, tip).a(5f).b(5).colors(GAE_BOLG_RED, 0xFFFFD0D0).variant(Vfx.P_EMBER).life(14).range(128).send(level());
            Vfx.of(VfxKind.SPIRAL, position().add(0, 1, 0)).dir(new Vec3(0, 3, 0)).a(2f).b(4).color(GAE_BOLG_RED).life(14).variant(Vfx.P_SPARK).range(128).send(level());
            sound(GWSounds.CURSE, 1.4f, 0.6f);
        }
        if (t == 30) speak("grailwar.speech.cu.np2");
        if (t == 35 && tg != null) {
            Vec3 start = local(0.34, 2.05, 0.75);
            Vec3 focus = tg.getBoundingBox().getCenter();
            var spear = new com.grailwar.entity.proj.ThrownSpearEntity(level(), this, magicPower() * 5.0f);
            spear.setPos(start);
            spear.setHoming(tg);
            spear.shoot(focus.subtract(start), 3.0f);
            level().addFreshEntity(spear);
            sound(GWSounds.THROW, 2.5f, 0.6f);
            sound(GWSounds.SHOOT, 2.5f, 0.66f);
            Vfx.flare(level(), start, 2.5f, GAE_BOLG_RED, 10);
            Vfx.of(VfxKind.MACH_RINGS, start).dir(focus.subtract(start).normalize().scale(8)).a(1.8f).b(6)
                    .colors(GAE_BOLG_RED, 0xFFFFD0D0).life(16).range(128).send(level());
            Vfx.speedlines(level(), focus, 1.2f, 0xFFFFC0C8, 12);
        }
        if (t > 35) {
            if (onGround()) {
                if (getDeltaMovement().y < -0.1 || t == 36) {
                    Vfx.burst(level(), position().add(0, 0.2, 0), Vfx.P_SMOKE, 20, 0.3f, 1.0f, 0x9A6A5A50, 28);
                    sound(GWSounds.SLAM, 0.8f, 1.2f);
                }
                setDeltaMovement(Vec3.ZERO);
                setNoGravity(false);
            } else {
                move(net.minecraft.world.entity.MoverType.SELF, new Vec3(0, -Math.min(1.5, 0.2 + (t - 35) * 0.1), 0));
                setDeltaMovement(0, -0.8, 0);
                fallDistance = 0;
            }
        }
    });

    /** Rune Magic - Ultimate: Carves all four runes simultaneously. */
    private final ServantAction runeMagicUltimate = act("skill5", 28).rooted().cooldown(240).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.cu.rune_ultimate");
            sound(GWSounds.MAGIC_CAST, 2f, 1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(10f).b(3).d(14).colors(RUNE_GREEN, SPEAR_BLUE).life(25).variant(Vfx.TEX_RUNE).send(level());
        }
        if (t == 14) {
            // Fehu - Strength
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 3));
            // Uruz - Vitality
            heal(getMaxHealth() * 0.5f);
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 3));
            // Thurisaz - Defense
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 3));
            addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 4));
            // Ansuz - Wisdom
            addEffect(new MobEffectInstance(MobEffects.LUCK, 600, 3));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 3));
            // Extend to allies
            for (LivingEntity e : alliesNear(position(), 15)) {
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 2));
                e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 2));
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 1));
                e.heal(20.0f);
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.4, 0)).a(0.5f).b(25).colors(RUNE_GREEN, SPEAR_BLUE).life(20).send(level());
            Vfx.flash(level(), position(), 1.5f, 100, 0xFF2E8B57, 20);
            sound(GWSounds.BUFF, 2f, 1.2f);
            sound(GWSounds.HEAL, 2f, 1f);
        }
    });

    /** Gáe Bolg - Heart Seeker: The cursed thrust that reverses cause and effect. */
    private final ServantAction gaeBolgHeartSeeker = act("skill6", 40).rooted().cinematic().cooldown(220).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.cu.gae_bolg_heart");
            sound(GWSounds.CURSE, 1.5f, 0.7f);
            Vfx.of(VfxKind.GATHER, local(0.3, 0.35, 1.3)).a(3f).b(4).colors(GAE_BOLG_RED, 0xFFFFC0C0).variant(Vfx.P_EMBER).life(22).send(level());
        }
        if (t == 10 && tg != null) {
            fatedHeart = tg.getBoundingBox().getCenter().add(0, 0.25, 0);
            Vfx.flare(level(), fatedHeart, 1.5f, GAE_BOLG_RED, 40);
            Vfx.of(VfxKind.BEAM, local(0.3, 0.35, 1.3)).dir(fatedHeart.subtract(local(0.3, 0.35, 1.3)))
                    .a(0.06f).b(2).colors(GAE_BOLG_RED, 0xFFFFD0D0).life(18).variant(2).send(level());
            sound(GWSounds.HEARTBEAT, 1.5f, 0.8f);
        }
        if (t == 18) {
            speak("grailwar.speech.cu.np2");
            sound(GWSounds.HEARTBEAT, 1.8f, 0.9f);
            Vfx.timeDilation(level(), position(), 0.7f, 10, 0.4f, 0.7f, 0.6f);
        }
        if (t == 24) {
            Vec3 heart = tg != null && tg.isAlive() ? tg.getBoundingBox().getCenter().add(0, 0.25, 0)
                    : fatedHeart != null ? fatedHeart : local(0, 1.4, 3);
            Vec3 from = local(0.3, 0.6, 1.0);
            Vec3 bend = from.lerp(heart, 0.5).add(dirLocal(0.9, -0.5, 0));
            Vec3 last = from;
            for (int i = 1; i <= 5; i++) {
                double k = i / 5.0;
                Vec3 next = from.scale((1 - k) * (1 - k)).add(bend.scale(2 * k * (1 - k))).add(heart.scale(k * k));
                Vfx.of(VfxKind.BEAM, last).dir(next.subtract(last)).a(0.35f).b(4).colors(GAE_BOLG_RED, 0xFFFFE0E0)
                        .life(12).variant(2).send(level());
                last = next;
            }
            sound(GWSounds.THRUST, 2.2f, 0.7f);
            sound(GWSounds.RUPTURE, 2f, 0.75f);
            Vfx.flare(level(), heart, 3f, GAE_BOLG_RED, 12);
            Vfx.burst(level(), heart, Vfx.P_SHARD, 40, 0.6f, 0.2f, GAE_BOLG_RED, 26);
            Vec3 through = heart.subtract(bend).normalize();
            Vfx.of(VfxKind.BEAM, heart.subtract(through.scale(0.6))).dir(through.scale(3)).a(0.25f).b(4)
                    .colors(GAE_BOLG_RED, 0xFFFFE0E0).life(16).variant(3).send(level());
            Vfx.impactFrame(level(), heart, Vfx.INK_CRIMSON, 5);
            Vfx.shake(level(), heart, 1f, 40, 12);
            if (tg != null && tg.isAlive() && isHostileTo(tg) && distanceToSqr(tg) < 8 * 8) {
                tg.invulnerableTime = 0;
                if (strike(tg, magicPower() * 6.0f, npSource(), 0.5, true)) {
                    tg.addEffect(new MobEffectInstance(com.grailwar.registry.GWEffects.THORN_CURSE, 800, 0));
                }
            }
            fatedHeart = null;
        }
    });

    /**
     * Gáe Bolg, the soaring spear: he leaps high into the air, hangs at the top of the leap while the spear drinks
     * in all his mana, and hurls it down; it splits into thirty barbs before it lands.
     */
    private final ServantAction np = act("np", 72).rooted().cinematic().noGravity().clash(30, 24, 0xFFFF3350).onTick(this::npTick);
    /**
     * Gáe Bolg, the barbed spear that pierces with death: at close range the curse reverses cause and effect. The
     * thrust is fixed on the heart before it is made, so the spear's path bends round any dodge to arrive there.
     */
    private final ServantAction heartThrust = act("np_heart", 52).rooted().cinematic().clash(22, 18, 0xFFFF3350).onTick(this::heartTick);

    public CuChulainnEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.CU_CHULAINN;
    }

    protected float magicPower() {
        return attackDamage() * 1.4f;
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Rune particles
        if (tickCount % 35 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.4 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.1, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(SPEAR_BLUE, RUNE_GREEN).life(20).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist > 6 && dist < 20 && ready(gaeBolgSoaring) && random.nextInt(180) == 0) return gaeBolgSoaring;
        if (dist < 16 && ready(runeMagicUltimate) && (getHealth() < getMaxHealth() * 0.4f || random.nextInt(200) == 0)) return runeMagicUltimate;
        if (dist < 8 && dist < 18 && ready(gaeBolgHeartSeeker) && random.nextInt(150) == 0) return gaeBolgHeartSeeker;
        if (dist < 12 && ready(protectionFromArrows) && random.nextInt(100) == 0) return protectionFromArrows;
        if (dist < 10 && ready(battleContinuation) && (getHealth() < getMaxHealth() * 0.5f || random.nextInt(150) == 0)) return battleContinuation;
        if (dist < 14 && ready(runeMagic) && random.nextInt(100) == 0) return runeMagic;
        if (dist <= 4.0 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 25;
            int c = combo++ % 3;
            return c == 0 ? atk1 : c == 1 ? atk2 : atk3;
        }
        return null;
    }

    @Override
    protected ServantAction noblePhantasm(@Nullable LivingEntity target) {
        gaeBolgReady = false;
        return target != null && distanceToSqr(target) < 5.5 * 5.5 ? heartThrust : np;
    }

    @Override
    protected float npManaCost() {
        return 100;
    }

    private void npTick(int t, @Nullable LivingEntity target) {
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.cu_chulainn", GAE_BOLG_RED, SPEAR_BLUE, 63);
            speak("grailwar.speech.cu.np1");
            sound(GWSounds.NP_CHARGE, 1.4f, 0.82f);
            Vfx.circle(level(), position().add(0, 0.06, 0), new Vec3(0, 1, 0), 3.2f, 0xC0DC143C, 30, Vfx.TEX_RUNE, 1.4f);
            Vfx.of(VfxKind.GATHER, local(0.42, 1.67, -0.2)).a(1.9f).b(3).colors(GAE_BOLG_RED, 0xFFFFBAAC)
                    .variant(Vfx.P_EMBER).life(19).send(level());
        }
        if (t == 6) {
            sound(GWSounds.WIND_BURST, 1.3f, 0.8f);
            Vfx.shockwave(level(), position().add(0, 0.06, 0), 4.5f, 0xB0DC143C, 14, true);
            Vfx.burst(level(), position().add(0, 0.3, 0), Vfx.P_SMOKE, 24, 0.35f, 1.1f, 0x9A6A5A50, 30);
        }
        if (t >= 6 && t < 20) {
            // the leap: high and back, slowing to a stop at the top
            double k = 1 - (t - 6) / 14.0;
            Vec3 back = forward().scale(-0.32 * k);
            move(net.minecraft.world.entity.MoverType.SELF, new Vec3(back.x, 1.15 * k + 0.05, back.z));
            if (t % 2 == 0) Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_EMBER, 6, 0.1f, 0.18f, GAE_BOLG_RED, 14);
        }
        if (t >= 20 && t < 30) {
            setDeltaMovement(Vec3.ZERO);
            if (target != null) lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
        }
        if (t == 20) {
            // hanging at the top of the leap, the spear drinks in everything he has
            Vec3 tip = local(0.34, 2.05, 0.2);
            Vfx.of(VfxKind.GATHER, tip).a(4.2f).b(4).colors(GAE_BOLG_RED, 0xFFFFD0D0).variant(Vfx.P_EMBER).life(12).range(128).send(level());
            Vfx.of(VfxKind.SPIRAL, position().add(0, 1, 0)).dir(new Vec3(0, 2.4, 0)).a(1.6f).b(3).color(GAE_BOLG_RED)
                    .life(12).variant(Vfx.P_SPARK).range(128).send(level());
            Vfx.circle(level(), position().add(0, 1, 0), aimDir(), 2.2f, 0xD0DC143C, 14, Vfx.TEX_RUNE, -2.4f);
            sound(GWSounds.CURSE, 1.4f, 0.6f);
        }
        if (t == 25) speak("grailwar.speech.cu.np2");
        if (t == 30) {
            Vec3 start = local(0.34, 2.05, 0.75);
            Vec3 focus = target == null ? aim() : target.getBoundingBox().getCenter();
            var spear = new com.grailwar.entity.proj.ThrownSpearEntity(level(), this, magicPower() * 4.3f);
            spear.setPos(start);
            spear.setHoming(target);
            spear.shoot(focus.subtract(start), 2.6f);
            level().addFreshEntity(spear);
            sound(GWSounds.THROW, 2f, 0.6f);
            sound(GWSounds.SHOOT, 2f, 0.66f);
            Vfx.flare(level(), start, 2.2f, GAE_BOLG_RED, 8);
            Vfx.of(VfxKind.MACH_RINGS, start).dir(focus.subtract(start).normalize().scale(6)).a(1.4f).b(5)
                    .colors(GAE_BOLG_RED, 0xFFFFD0D0).life(14).range(128).send(level());
            Vfx.speedlines(level(), focus, 0.9f, 0xFFFFC0C8, 10);
        }
        if (t > 30) {
            // coming back down
            if (onGround()) {
                if (getDeltaMovement().y < -0.1 || t == 31) {
                    Vfx.burst(level(), position().add(0, 0.2, 0), Vfx.P_SMOKE, 16, 0.25f, 0.9f, 0x9A6A5A50, 24);
                    sound(GWSounds.SLAM, 0.8f, 1.2f);
                }
                setDeltaMovement(Vec3.ZERO);
            } else {
                move(net.minecraft.world.entity.MoverType.SELF, new Vec3(0, -Math.min(1.2, 0.2 + (t - 30) * 0.08), 0));
                setDeltaMovement(0, -0.5, 0);
                fallDistance = 0;
            }
        }
    }

    private void heartTick(int t, @Nullable LivingEntity target) {
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.cu_chulainn.heart", GAE_BOLG_RED, SPEAR_BLUE, 50);
            speak("grailwar.speech.cu.heart");
            sound(GWSounds.CURSE, 1.3f, 0.7f);
            // the spear held low, its tip almost touching the ground
            Vfx.of(VfxKind.GATHER, local(0.3, 0.35, 1.3)).a(2.2f).b(3).colors(GAE_BOLG_RED, 0xFFFFC0C0)
                    .variant(Vfx.P_EMBER).life(20).send(level());
            Vfx.circle(level(), position().add(0, 0.06, 0), new Vec3(0, 1, 0), 2.6f, 0xC0DC143C, 24, Vfx.TEX_RUNE, -1.6f);
        }
        if (t == 8 && target != null && target.isAlive()) {
            // the result comes first: the heart is marked as pierced before the thrust is made
            fatedHeart = target.getBoundingBox().getCenter().add(0, 0.25, 0);
            Vfx.flare(level(), fatedHeart, 1.1f, GAE_BOLG_RED, 30);
            Vfx.of(VfxKind.BEAM, local(0.3, 0.35, 1.3)).dir(fatedHeart.subtract(local(0.3, 0.35, 1.3)))
                    .a(0.04f).b(1).colors(GAE_BOLG_RED, 0xFFFFD0D0).life(14).variant(2).send(level());
            sound(GWSounds.HEARTBEAT, 1.3f, 0.8f);
        }
        if (t == 16) {
            speak("grailwar.speech.cu.np2");
            sound(GWSounds.HEARTBEAT, 1.5f, 0.9f);
            Vfx.timeDilation(level(), position(), 0.8f, 8, 0.3f, 0.6f, 0.6f);
        }
        if (t != 22) return;
        Vec3 heart = target != null && target.isAlive() ? target.getBoundingBox().getCenter().add(0, 0.25, 0)
                : fatedHeart != null ? fatedHeart : local(0, 1.4, 3);
        Vec3 from = local(0.3, 0.6, 1.0);
        // the spear's path curls up from the ground and bends to wherever the heart now is
        Vec3 bend = from.lerp(heart, 0.5).add(dirLocal(0.9, -0.5, 0));
        Vec3 last = from;
        for (int i = 1; i <= 5; i++) {
            double k = i / 5.0;
            Vec3 next = from.scale((1 - k) * (1 - k)).add(bend.scale(2 * k * (1 - k))).add(heart.scale(k * k));
            Vfx.of(VfxKind.BEAM, last).dir(next.subtract(last)).a(0.26f).b(3).colors(GAE_BOLG_RED, 0xFFFFE0E0)
                    .life(10).variant(2).send(level());
            last = next;
        }
        sound(GWSounds.THRUST, 1.8f, 0.7f);
        sound(GWSounds.RUPTURE, 1.6f, 0.75f);
        Vfx.flare(level(), heart, 2.4f, GAE_BOLG_RED, 9);
        Vfx.burst(level(), heart, Vfx.P_SHARD, 34, 0.5f, 0.18f, GAE_BOLG_RED, 22);
        // the spearhead bursts out through the back
        Vec3 through = heart.subtract(bend).normalize();
        Vfx.of(VfxKind.BEAM, heart.subtract(through.scale(0.6))).dir(through.scale(2.6)).a(0.18f).b(3)
                .colors(GAE_BOLG_RED, 0xFFFFE0E0).life(14).variant(3).send(level());
        Vfx.impactFrame(level(), heart, Vfx.INK_CRIMSON, 4);
        Vfx.shake(level(), heart, 0.7f, 32, 10);
        if (target != null && target.isAlive() && isHostileTo(target) && distanceToSqr(target) < 7 * 7) {
            // it cannot miss: the heart was pierced before the spear moved
            target.invulnerableTime = 0;
            if (strike(target, magicPower() * 4.6f, npSource(), 0.3, true)) {
                target.addEffect(new MobEffectInstance(com.grailwar.registry.GWEffects.THORN_CURSE, 600, 0));
            }
        }
        fatedHeart = null;
    }
}
