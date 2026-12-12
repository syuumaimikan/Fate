package com.grailwar.entity.servant.fate_extra;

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
 * Nero Claudius - Saber/Red Saber.
 * Aestus Domus Aurea and the sword technique Laus Saint Claudius.
 * Imperial Privilege, Rose of Charm.
 */
public class NeroEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int ROSE_GOLD = 0xFFB8860B, GOLD = 0xFFFFD700, ROSE_RED = 0xFFFF4444, IMPERIAL_WHITE = 0xFFF5F5F5;

    private int combo;
    private int comboTimer;
    private int rosePetals = 0;

    private final ServantAction atk1 = act("attack1", 10).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.1f, 1.2f);
        if (t == 3) swing(3.2, 75, 1.0f, 0.5, new Vec3(0.6, 0, 0.3), new Vec3(0, 0, 1), 120, 1.0f, ROSE_GOLD, GOLD);
    });
    private final ServantAction atk2 = act("attack2", 10).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.1f, 1.3f);
        if (t == 3) swing(3.2, 75, 1.0f, 0.5, new Vec3(-0.6, 0, 0.3), new Vec3(0, 0.1, 1), 110, 1.0f, ROSE_GOLD, GOLD);
    });
    private final ServantAction atk3 = act("attack3", 14).rooted().cooldown(6).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1.1f);
        if (t == 5) {
            Vec3 c = local(0, 0, 2.8);
            VfxMath.slash(position().add(0, 1.3, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 160, 3.2f, ROSE_GOLD, IMPERIAL_WHITE, 10).send(level());
            slam(c, 3.2, 1.5f, 1.1, ROSE_GOLD, 0.5f);
            sound(GWSounds.SLAM, 0.9f, 1.2f);
        }
    });

    /** Imperial Privilege: Nero gains any skill she desires temporarily. */
    private final ServantAction imperialPrivilege = act("skill1", 25).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.nero.imperial");
            sound(GWSounds.BUFF, 1.5f, 1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(6f).b(2).d(10).colors(ROSE_GOLD, GOLD).life(20).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 12) {
            // Random powerful buff
            int choice = random.nextInt(4);
            switch (choice) {
                case 0 -> {
                    addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 2));
                    addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 2));
                    speak("grailwar.speech.nero.imperial_strength");
                }
                case 1 -> {
                    addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 2));
                    addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 1));
                    speak("grailwar.speech.nero.imperial_endurance");
                }
                case 2 -> {
                    addEffect(new MobEffectInstance(MobEffects.LUCK, 600, 1));
                    addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 1));
                    speak("grailwar.speech.nero.imperial_luck");
                }
                case 3 -> {
                    addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 0));
                    addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 3));
                    speak("grailwar.speech.nero.imperial_fire");
                }
            }
            heal(getMaxHealth() * 0.15f);
            Vfx.of(VfxKind.BURST, position().add(0, 1.3, 0)).a(0.2f).b(15).colors(ROSE_GOLD, ROSE_RED).life(15).send(level());
            sound(GWSounds.BUFF, 1.3f, 0.9f);
        }
    });

    /** Rose of Charm: Charms enemies with rose petals. */
    private final ServantAction roseCharm = act("skill2", 22).rooted().cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.nero.rose_charm");
            sound(GWSounds.MAGIC_CAST, 1.3f, 1.1f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(5f).b(4).color(ROSE_RED).life(20).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 11 && tg != null) {
            sound(GWSounds.MAGIC_CAST, 1.5f, 1.2f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            for (int i = 0; i < 15; i++) {
                Vec3 p = position().add(0, 1.5, 0).add(d.scale(i * 0.8 + random.nextDouble() * 0.5));
                Vfx.of(VfxKind.PETAL, p).dir(d.scale(0.5)).a(0.1f).b(1).colors(ROSE_RED, ROSE_GOLD).life(12).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.5, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 2.0)) {
                if (strike(e, magicPower() * 1.5f, magicSource(null), 0.4, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 300, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 300, 2));
                    // Charm: chance to turn to ally temporarily
                    if (random.nextFloat() < 0.3f) {
                        e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 400, 0)); // Visual indicator
                    }
                }
            }
            Vfx.of(VfxKind.BURST, tg.position().add(0, tg.getBbHeight() * 0.5, 0)).a(0.25f).b(12).colors(ROSE_RED, ROSE_GOLD).life(12).send(level());
        }
    });

    /** Laud Virtue: Heals and buffs allies with imperial radiance. */
    private final ServantAction laudVirtue = act("skill3", 20).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.nero.laud_virtue");
            sound(GWSounds.HOLY_CHOIR, 1.5f, 1f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(8f).color(0x40B8860B).life(60).follow(this).send(level());
        }
        if (t == 10) {
            for (LivingEntity e : alliesNear(position(), 15)) {
                e.heal(getMaxHealth() * 0.25f);
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 1));
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 1));
                e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 1));
                e.removeAllEffects(); // Cleanse debuffs
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.3, 0)).a(0.3f).b(20).colors(ROSE_GOLD, IMPERIAL_WHITE).life(20).send(level());
            sound(GWSounds.HEAL, 1.8f, 0.9f);
        }
    });

    /** Aestus Domus Aurea: Golden Theater of the Deranged Emperor. */
    private final ServantAction np = act("np", 120).rooted().cinematic().onTick(this::npTick);

    public NeroEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.NERO;
    }

    protected float magicPower() {
        return attackDamage() * 1.4f;
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Passive: rose petals fall around her
        if (tickCount % 60 == 0 && random.nextFloat() < 0.5f) {
            Vfx.of(VfxKind.PETAL, position().add((random.nextDouble() - 0.5) * 3, 2 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 3))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.2, -0.3, (random.nextDouble() - 0.5) * 0.2))
                    .a(0.08f).b(1).colors(ROSE_RED, ROSE_GOLD).life(30).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 12 && ready(imperialPrivilege) && random.nextInt(100) == 0) return imperialPrivilege;
        if (dist < 14 && ready(roseCharm) && random.nextInt(100) == 0) return roseCharm;
        if (dist < 16 && ready(laudVirtue) && (getHealth() < getMaxHealth() * 0.7f || random.nextInt(120) == 0)) return laudVirtue;
        if (dist <= 3.5 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 30;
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

    private void npTick(int tick, @Nullable LivingEntity target) {
        if (tick == 0) {
            actionOrigin = position();
            Vfx.npTitle(level(), actionOrigin, "grailwar.np.nero", GOLD, ROSE_RED, 116);
            Vfx.of(VfxKind.GOLDEN_THEATER, actionOrigin).a(11).b(4).colors(GOLD, ROSE_RED)
                    .life(122).range(96).send(level());
            sound(GWSounds.HOLY_CHOIR, 1.25f, 1.32f);
        }
        if (tick == 20) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 100, 1));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 1));
            sound(GWSounds.CHIME_ECHO, 1.25f, 1.45f);
        }
        if (tick >= 24 && tick <= 88 && tick % 8 == 0) {
            double angle = tick * 0.45;
            Vec3 rose = actionOrigin.add(Math.cos(angle) * 5, 2.0, Math.sin(angle) * 5);
            Vfx.of(VfxKind.BURST, rose).dir(new Vec3(0, -0.08, 0)).a(0.15f).b(12)
                    .colors(ROSE_RED, ROSE_GOLD).life(24).variant(Vfx.P_EMBER).send(level());
        }
        if (tick == 37 && target != null && target.isAlive() && hasLineOfSight(target) && distanceToSqr(target) < 12 * 12) {
            Vec3 near = target.position().subtract(forward().scale(2.1));
            if (level().noCollision(this, getBoundingBox().move(near.subtract(position())))) blinkTo(near);
        }
        if (tick != 45 && tick != 56 && tick != 67) return;
        Vec3 impact = local(0, 1.1, 2.0);
        Vfx.slash(level(), impact, dirLocal(tick == 56 ? -0.4 : 0.4, 0.3, 1), tick == 67 ? 4.2f : 3.2f, 170,
                tick == 56 ? -38 : 38, ROSE_RED, GOLD, 12);
        sound(GWSounds.SHING, 1.35f, 1.1f + (tick - 45) * 0.01f);
        if (tick == 67) {
            Vfx.npTitle(level(), actionOrigin, "grailwar.np.nero.finale", GOLD, ROSE_RED, 35);
            Vfx.of(VfxKind.PILLAR, impact.add(0, -1.0, 0)).a(0.85f).b(5.5f)
                    .colors(0xFFFFC753, 0xFFFFF0BD).life(14).send(level());
            Vfx.burst(level(), impact, Vfx.P_PETAL, 32, 0.32f, 0.25f, ROSE_RED, 25);
            sound(GWSounds.NP_RELEASE, 1.65f, 1.12f);
        }
        var source = com.grailwar.registry.GWDamage.source(level(), com.grailwar.registry.GWDamage.NERO_LAUS, this, this);
        for (LivingEntity enemy : enemiesInArc(4.2, 75, 2.4)) {
            if (enemy.distanceToSqr(actionOrigin) > 12 * 12 || !hasLineOfSight(enemy)) continue;
            if (strike(enemy, attackDamage() * (tick == 67 ? 2.6f : 1.3f), source, 0.1, true) && tick == 67) {
                enemy.addEffect(new MobEffectInstance(com.grailwar.registry.GWEffects.DEFENSE_DOWN, 80));
            }
        }
    }
}
