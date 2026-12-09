package com.grailwar.entity.servant;

import com.grailwar.entity.servant.ServantAction;
import com.grailwar.core.ServantType;
import com.grailwar.particle.FxOptions;
import com.grailwar.registry.GWParticles;
import com.grailwar.registry.GWSounds;
import com.grailwar.util.FxUtil;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import com.grailwar.vfx.VfxMath;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Watcher (Observer) — The phenomenon of the False War. Manifests as shadow heroes to test the Master.
 */
public class WatcherEntity extends ServantEntity {
    public static final int GRAY = 0xFF808080, WHITE = 0xFFFFFFFF, GOLD = 0xFFFFD86A, BLUE = 0xFF6FA8FF;

    private int phase = 0; // 0=observe, 1=test, 2=judgment
    private int phaseTimer;
    private int shadowFormTicks;

    // Shadow forms - each mimics a different hero's fighting style
    private final ServantAction shadowSword = act("shadow_sword", 20).rooted().cooldown(20).onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 0.9f, 1.1f);
        if (t == 5) swing(4.0, 80, 1.2f, 0.8, new Vec3(0.8, 0.2, 0.3), new Vec3(0, 0, 1), 160, 1.2f, BLUE, WHITE);
        if (t == 10) swing(4.0, 80, 1.2f, 0.8, new Vec3(-0.8, -0.2, 0.3), new Vec3(0, 0.2, 1), 150, 1.15f, BLUE, WHITE);
    });

    private final ServantAction shadowSpear = act("shadow_spear", 18).rooted().cooldown(18).onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1f, 1.3f);
        if (t == 6) {
            Vec3 o = local(0, 1.2, 0.5);
            Vec3 d = aimDir().scale(10);
            Vfx.of(VfxKind.SPIRAL, o).dir(d).a(1.5f).b(3).color(GOLD).life(12).variant(Vfx.P_GLOW).send(level());
            for (LivingEntity e : enemiesInCapsule(o, o.add(d), 1.5)) {
                if (strike(e, attackDamage() * 1.3f, meleeSource(), 1.5, true)) hitSpark(e, GOLD);
            }
        }
    });

    private final ServantAction shadowArrow = act("shadow_arrow", 16).cooldown(16).onTick((t, tg) -> {
        if (t == 2) {
            sound(GWSounds.THROW, 1f, 1.4f);
            Vec3 o = position().add(0, 1.8, 0).add(forward().scale(0.5));
            Vec3 d = aimDir();
            Vfx.of(VfxKind.SPIRAL, o).dir(d.scale(25)).a(1.2f).b(2).color(WHITE).life(10).variant(Vfx.P_GLOW).send(level());
            for (LivingEntity e : enemiesInCapsule(o, o.add(d.scale(25)), 1.2)) {
                if (strike(e, attackDamage() * 1.1f, magicSource(null), 1.0, true)) hitSpark(e, WHITE);
            }
        }
    });

    private final ServantAction shadowMagic = act("shadow_magic", 22).rooted().cooldown(22).onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC, 0.9f, 1.2f);
        if (t == 8) {
            Vec3 c = local(0, 1.2, 3.0);
            Vfx.of(VfxKind.SHOCKWAVE, c).a(4f).b(1).color(BLUE).life(14).send(level());
            Vfx.burst(level(), c, Vfx.P_SPARK, 25, 0.4f, 0.5f, BLUE, 18);
            for (LivingEntity e : enemiesNear(c, 4.0)) {
                if (strike(e, attackDamage() * 1.2f, magicSource(null), 1.0, true)) hitSpark(e, BLUE);
            }
        }
    });

    /** Observer's Eye: reveal all entities in large radius, gain combat data. */
    private final ServantAction observersEye = act("skill1", 30).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.watcher.eye");
            sound(GWSounds.NP_CHARGE, 1.2f, 1.1f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(5f).b(4).color(GOLD).life(16).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 10) {
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(60).b(1).color(GOLD).life(20).variant(1).send(level());
            // Reveal all - give glow effect to enemies
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(60))) {
                if (isHostileTo(e)) {
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0, false, false));
                }
            }
        }
    });

    /** Shadow Shift: cycle through hero forms. */
    private final ServantAction shadowShift = act("skill2", 12).cooldown(30).onTick((t, tg) -> {
        if (t == 0) {
            sound(GWSounds.WHOOSH, 1f, 1.3f);
            Vfx.of(VfxKind.SPIRAL, position().add(0, 1, 0)).dir(new Vec3(0, 2, 0)).a(2f).b(3).color(GRAY).life(10).variant(Vfx.P_GLOW).send(level());
            phase = (phase + 1) % 4;
            shadowFormTicks = 200;
        }
    });

    /** Trial of the Hero: impose a challenge on target. */
    private final ServantAction trial = act("skill3", 25).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.watcher.trial");
            sound(GWSounds.BARRIER, 1f, 1.2f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(15f).color(0x66808080).life(80).follow(this).send(level());
        }
        if (t == 12 && tg != null) {
            sound(GWSounds.BIG_IMPACT, 1.2f, 1.4f);
            Vfx.of(VfxKind.SHOCKWAVE, tg.position().add(0, 1, 0)).a(5).b(1).color(GOLD).life(14).send(level());
            // Apply trial effects
            tg.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 1, false, false));
            tg.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 300, 1, false, false));
            // But also grant a boon if they survive
            // (handled by external logic)
        }
    });

    private final ServantAction np = act("np", 120).rooted().cinematic().onTick(this::npTick);

    public WatcherEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.WATCHER;
    }

    @Override
    protected void serverTick() {
        if (phaseTimer > 0) phaseTimer--;
        if (shadowFormTicks > 0) shadowFormTicks--;

        // Auto-cycle phases for AI
        if (phaseTimer == 0 && getTarget() != null) {
            phaseTimer = 400 + random.nextInt(400);
            phase = (phase + 1) % 4;
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (ready(observersEye) && random.nextInt(200) == 0) return observersEye;
        if (ready(shadowShift) && shadowFormTicks <= 0 && random.nextInt(100) == 0) return shadowShift;
        if (ready(trial) && target.getHealth() > target.getMaxHealth() * 0.7f && random.nextInt(150) == 0) return trial;

        // Use shadow form based on current phase
        ServantAction formAction = switch (phase) {
            case 0 -> shadowSword;
            case 1 -> shadowSpear;
            case 2 -> shadowArrow;
            default -> shadowMagic;
        };
        if (dist <= 5.0 && ready(formAction)) return formAction;
        return null;
    }

    @Override
    protected ServantAction noblePhantasm(@Nullable LivingEntity target) {
        return np;
    }

    @Override
    protected float npManaCost() {
        return 80;
    }

    @Override
    protected float modifyIncomingDamage(DamageSource src, float amount) {
        // Watcher takes reduced damage while observing
        if (phase == 0) return amount * 0.5f;
        return amount;
    }

    private void npTick(int t, @Nullable LivingEntity tg) {
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.watcher", GOLD, GRAY, 100);
            speak("grailwar.speech.watcher.np");
            sound(GWSounds.NP_CHARGE, 2f, 1f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(50f).color(0x66808080).life(120).follow(this).send(level());
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(55f).b(1).d(15).colors(GOLD, WHITE).life(120).variant(Vfx.TEX_SUMMON).follow(this).send(level());
        }
        if (t >= 10 && t <= 50 && t % 10 == 0) {
            // Cycle through all shadow forms rapidly
            for (LivingEntity e : enemiesNear(position(), 30)) {
                ServantAction[] forms = {shadowSword, shadowSpear, shadowArrow, shadowMagic};
                for (ServantAction form : forms) {
                    form.tick.run(t, e);
                }
            }
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(30).b(1).color(GOLD).life(16).send(level());
        }
        if (t == 60) {
            speak("grailwar.speech.watcher.np2");
            sound(GWSounds.BIG_IMPACT, 1.8f, 1.2f);
            // Final judgment - massive damage to all observed
            for (LivingEntity e : enemiesNear(position(), 50)) {
                if (strike(e, attackDamage() * 3.0f, npSource(), 2.0, true)) {
                    hitSpark(e, GOLD);
                }
                e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 400, 0, false, false));
            }
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(55).b(1).color(GOLD).life(24).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1, 0), 1.2f, 120, 0xFFFFD86A, 30);
        }
    }
}
