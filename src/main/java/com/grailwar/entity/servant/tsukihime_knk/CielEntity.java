package com.grailwar.entity.servant.tsukihime_knk;

import com.grailwar.entity.servant.ServantEntity;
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
 * Ciel - Executor/Burial Agent.
 * Seventh Holy Scripture, Iron Will, Baptism Rite.
 * Immortal executor of the Church, Roa's former host.
 */
public class CielEntity extends ServantEntity {
    public static final int HOLY_WHITE = 0xFFFFFFFF, SCRIPTURE_GOLD = 0xFFFFD700, EXECUTOR_BLACK = 0xFF1A1A1A, BAPTISM_BLUE = 0xFF4169E1;

    private int combo;
    private int comboTimer;
    private int scriptureCharges = 3;

    private final ServantAction atk1 = act("attack1", 8).rooted().cooldown(1).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.2f, 1.3f);
        if (t == 2) swing(3.2, 75, 1.1f, 0.5, new Vec3(0.5, 0, 0.3), new Vec3(0, 0, 1), 110, 1.0f, HOLY_WHITE, SCRIPTURE_GOLD);
    });
    private final ServantAction atk2 = act("attack2", 8).rooted().cooldown(1).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.2f, 1.4f);
        if (t == 2) swing(3.2, 75, 1.1f, 0.5, new Vec3(-0.5, 0, 0.3), new Vec3(0, 0.1, 1), 100, 1.0f, HOLY_WHITE, SCRIPTURE_GOLD);
    });
    private final ServantAction atk3 = act("attack3", 12).rooted().cooldown(4).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1.1f, 1.1f);
        if (t == 4) {
            Vec3 c = local(0, 0, 3.5);
            VfxMath.slash(position().add(0, 1.3, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 150, 3.2f, HOLY_WHITE, BAPTISM_BLUE, 12).send(level());
            slam(c, 3.2, 1.6f, 1.2, HOLY_WHITE, 0.5f);
            sound(GWSounds.SLAM, 0.8f, 1.2f);
        }
    });

    /** Seventh Holy Scripture: The conceptual weapon, never misses. */
    private final ServantAction seventhScripture = act("skill1", 20).rooted().cooldown(100).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.ciel.scripture");
            sound(GWSounds.NP_CHARGE, 1.5f, 0.9f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(6f).b(4).color(SCRIPTURE_GOLD).life(20).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 10 && tg != null && scriptureCharges > 0) {
            scriptureCharges--;
            sound(GWSounds.LASER, 2f, 1.2f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            for (int i = 0; i < 10; i++) {
                Vec3 p = position().add(0, 1.5, 0).add(d.scale(i * 1.5));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(4)).a(0.2f).b(3).colors(SCRIPTURE_GOLD, HOLY_WHITE).life(8).variant(1).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.5, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 2.0)) {
                if (strike(e, magicPower() * 3.0f, magicSource(null), 1.5, true)) {
                    // Conceptual damage - bypasses defense
                    e.removeEffect(MobEffects.DAMAGE_RESISTANCE);
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 1));
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0));
                }
            }
        }
    });

    /** Iron Will: Executor's unbreakable resolve. */
    private final ServantAction ironWill = act("skill2", 18).rooted().cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.ciel.iron_will");
            sound(GWSounds.BUFF, 1.5f, 1f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(6f).color(0x40FFFFFF).life(50).follow(this).send(level());
        }
        if (t == 9) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 3));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 3));
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 1));
            heal(getMaxHealth() * 0.2f);
            scriptureCharges = Math.min(5, scriptureCharges + 1);
            Vfx.of(VfxKind.BURST, position().add(0, 1.3, 0)).a(0.3f).b(18).colors(HOLY_WHITE, SCRIPTURE_GOLD).life(18).send(level());
            sound(GWSounds.BUFF, 1.4f, 1.1f);
        }
    });

    /** Baptism Rite: Purifies evil, heals allies. */
    private final ServantAction baptismRite = act("skill3", 25).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.ciel.baptism");
            sound(GWSounds.HOLY_CHOIR, 1.8f, 1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(10f).b(2).d(14).colors(BAPTISM_BLUE, HOLY_WHITE).life(25).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 12) {
            sound(GWSounds.HEAL, 2f, 0.9f);
            for (LivingEntity e : alliesNear(position(), 15)) {
                e.heal(e.getMaxHealth() * 0.4f);
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 500, 2));
                e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 500, 2));
                e.removeAllEffects();
            }
            for (LivingEntity e : enemiesNear(position(), 15)) {
                if (strike(e, magicPower() * 2.0f, magicSource(null), 0.8, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 300, 1));
                }
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.3, 0)).a(0.35f).b(20).colors(BAPTISM_BLUE, HOLY_WHITE).life(20).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(15).b(1).color(BAPTISM_BLUE).life(30).send(level());
        }
    });

    /** Seventh Holy Scripture - Full Release: The gun that kills the dead. */
    private final ServantAction np = act("np", 100).rooted().cinematic().freeFacing().onTick(this::npTick);

    public CielEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.CIEL;
    }

    protected float magicPower() {
        return attackDamage() * 1.5f;
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Scripture charges regenerate
        if (tickCount % 300 == 0 && scriptureCharges < 5) scriptureCharges++;
        // Immortal regen
        if (tickCount % 80 == 0 && getHealth() < getMaxHealth()) heal(2.0f);
        // Holy particles
        if (tickCount % 35 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.3 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.2, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(HOLY_WHITE, SCRIPTURE_GOLD).life(20).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (scriptureCharges > 0 && dist < 18 && ready(seventhScripture) && random.nextInt(80) == 0) return seventhScripture;
        if (dist < 12 && ready(ironWill) && (getHealth() < getMaxHealth() * 0.6f || random.nextInt(120) == 0)) return ironWill;
        if (dist < 16 && ready(baptismRite) && random.nextInt(100) == 0) return baptismRite;
        if (dist <= 3.5 && cooldowns.getInt("melee") <= 0) {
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
            Vec3 aim = actionAim.subtract(position());
            Vec3 direction = new Vec3(aim.x, 0, aim.z).normalize();
            if (direction.lengthSqr() < 0.01) direction = forward();
            faceToward(position().add(direction));
            Vfx.npTitle(level(), position(), "grailwar.np.ciel", 0xFFD9E5FF, 0xFFFF475A, 75);
            speak("grailwar.speech.ciel.np1");
            sound(GWSounds.NP_CHARGE, 1.7f, 0.85f);
            Vfx.of(VfxKind.CIEL_SCRIPTURE, position()).dir(direction).life(76).follow(this).range(96).send(level());
        }
        if (t == 35) speak("grailwar.speech.ciel.np2");
        // the scripture's verses lock round the muzzle one ring after another as it charges
        if (t >= 12 && t <= 52 && t % 8 == 4) {
            int k = (t - 12) / 8;
            Vec3 muzzle = local(0.35, 1.45, 1.3);
            Vfx.circle(level(), muzzle, forward(), 0.9f + k * 0.35f, k % 2 == 0 ? 0xFFB04FFF : 0xFFE8F8FF, 26, Vfx.TEX_RUNE, k % 2 == 0 ? 2f : -2f);
            Vfx.of(VfxKind.GATHER, muzzle).a(2.2f).b(2).colors(0xFFB04FFF, 0xFFFFFFFF).life(10).send(level());
            if (k == 2) sound(GWSounds.RUNE, 1.2f, 1.3f);
        }
        if (t == 58) {
            Vec3 start = position().add(0, 1.6, 0);
            Vec3 destination = tg != null && tg.isAlive() ? tg.getBoundingBox().getCenter() : actionAim;
            Vec3 direction = destination.subtract(start).normalize();
            if (direction.lengthSqr() < 0.01) direction = forward();
            MagicBoltEntity bolt = new MagicBoltEntity(level(), this, MagicBoltEntity.CIEL_BOLT, magicPower() * 5.0f);
            bolt.setArrowColors(0xFFB04FFF, 0xFFE8F8FF);
            bolt.setPos(start.add(direction.scale(0.6)));
            bolt.shoot(direction, 2.5f);
            if (tg != null && isHostileTo(tg)) bolt.setHoming(tg);
            if (level().addFreshEntity(bolt)) {
                sound(GWSounds.GUNSHOT, 2.4f, 0.55f);
                sound(GWSounds.LASER, 1.3f, 1.2f);
                Vfx.flare(level(), start.add(direction.scale(1)), 1.3f, 0xFFBDEEFF, 7);
                // the recoil of a weapon made to kill the dead
                Vfx.of(VfxKind.MACH_RINGS, start.add(direction.scale(1.2))).dir(direction).a(1.5f).b(4)
                        .colors(0xFFB04FFF, 0xFFFFFFFF).life(14).range(96).send(level());
                Vfx.shockwave(level(), position().add(0, 0.1, 0), 3.5f, 0xFFB16CFF, 12, true);
                Vfx.speedlines(level(), start, 0.8f, 0xFFE8F8FF, 12);
                Vfx.shake(level(), position(), 1.1f, 24, 8);
            }
        }
    }
}
