package com.grailwar.entity.servant.tsukihime_knk;

import com.grailwar.entity.servant.ServantEntity;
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
 * Ciel - Executor/Burial Agent.
 * Seventh Holy Scripture, Iron Will, Baptism Rite.
 * Immortal executor of the Church, Roa's former host.
 */
public class CielEntity extends com.grailwar.entity.servant.tsukihime_knk.ArcueidEntity {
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
    private final ServantAction np = act("np", 110).rooted().cinematic().clash(25, 42, 0xFFD9D1FF).onTick(this::npTick);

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
            Vfx.npTitle(level(), position(), "grailwar.np.ciel", HOLY_WHITE, SCRIPTURE_GOLD, 110);
            speak("grailwar.speech.ciel.np1");
            sound(GWSounds.NP_CHARGE, 2.5f, 0.7f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(14f).b(3).d(16).colors(SCRIPTURE_GOLD, HOLY_WHITE).life(100).variant(Vfx.TEX_SUMMON).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(18f).color(0x30FFFFFF).life(200).follow(this).send(level());
        }
        if (t == 22) speak("grailwar.speech.ciel.np2");
        if (t == 25) {
            scriptureCharges = 5;
            sound(GWSounds.LASER, 2.5f, 1f);
            sound(GWSounds.HOLY_CHOIR, 2.5f, 1f);
            Vfx.of(VfxKind.PILLAR, position()).a(3f).b(50).colors(SCRIPTURE_GOLD, HOLY_WHITE).life(60).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(20).b(1).color(SCRIPTURE_GOLD).life(35).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.3, 0), 1.5f, 128, SCRIPTURE_GOLD, 50);
            Vfx.shake(level(), position(), 2.2f, 128, 50);
            // Seventh Scripture barrage
            if (tg != null) {
                Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.3, 0)).normalize();
                for (int i = 0; i < 30; i++) {
                    Vec3 p = position().add(0, 1.3, 0).add(d.scale(i * 2.0));
                    Vfx.of(VfxKind.BEAM, p).dir(d.scale(6)).a(0.25f).b(4).colors(SCRIPTURE_GOLD, HOLY_WHITE).life(8).variant(1).send(level());
                }
                for (LivingEntity e : enemiesInCapsule(position().add(0, 1.3, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0).add(d.scale(60)), 3.0)) {
                    if (strike(e, magicPower() * 4.5f, npSource(), 2.5, true)) {
                        e.removeEffect(MobEffects.DAMAGE_RESISTANCE);
                        e.removeEffect(MobEffects.DAMAGE_RESISTANCE);
                        e.addEffect(new MobEffectInstance(MobEffects.WITHER, 600, 2));
                        e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 400, 0));
                    }
                }
            }
            // Ally full heal
            for (LivingEntity e : alliesNear(position(), 20)) {
                e.heal(e.getMaxHealth());
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 1200, 2));
                e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 1200, 2));
                e.removeAllEffects();
            }
        }
        if (t >= 35 && t <= 100 && t % 5 == 0) {
            for (LivingEntity e : enemiesNear(position(), 22)) {
                if (strike(e, magicPower() * 2.0f, npSource(), 0.8, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
                }
            }
        }
    }
}