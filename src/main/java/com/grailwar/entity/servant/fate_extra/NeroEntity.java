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
 * Aestus Estus (Aestus Domus Aurea) - Theater of the Golden Emperor.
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

    private void npTick(int t, @Nullable LivingEntity tg) {
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.nero", ROSE_GOLD, GOLD, 120);
            speak("grailwar.speech.nero.np1");
            sound(GWSounds.NP_CHARGE, 2.5f, 0.8f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(12f).b(3).d(15).colors(ROSE_GOLD, GOLD).life(110).variant(Vfx.TEX_SUMMON).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(15f).color(0x30B8860B).life(200).follow(this).send(level());
        }
        if (t == 22) speak("grailwar.speech.nero.np2");
        if (t == 25) {
            sound(GWSounds.HOLY_CHOIR, 2f, 1f);
            sound(GWSounds.EXPLOSION, 1.5f, 0.8f);
            Vfx.of(VfxKind.PILLAR, position()).a(3f).b(50).colors(ROSE_GOLD, GOLD).life(60).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(22).b(1).color(ROSE_GOLD).life(35).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.5, 0), 1.4f, 128, ROSE_GOLD, 45);
            Vfx.shake(level(), position(), 2.2f, 128, 50);
            // Golden theater expands
            for (LivingEntity e : enemiesNear(position(), 22)) {
                if (strike(e, magicPower() * 3.5f, npSource(), 1.8, true)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 1.2, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 400, 1));
                    e.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 0)); // Burn
                }
            }
            // Ally buff
            for (LivingEntity e : alliesNear(position(), 22)) {
                e.heal(getMaxHealth() * 0.3f);
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 2));
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 2));
                e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 1));
            }
            // Rose petal storm
            for (int i = 0; i < 50; i++) {
                double ang = random.nextDouble() * Math.PI * 2;
                double r = random.nextDouble() * 22;
                Vec3 p = position().add(Math.cos(ang) * r, 1 + random.nextDouble() * 3, Math.sin(ang) * r);
                Vfx.of(VfxKind.PETAL, p).dir(new Vec3((random.nextDouble() - 0.5) * 0.5, -0.2, (random.nextDouble() - 0.5) * 0.5))
                        .a(0.1f).b(1).colors(ROSE_RED, ROSE_GOLD).life(40).send(level());
            }
        }
        if (t >= 35 && t <= 110 && t % 6 == 0) {
            for (LivingEntity e : enemiesNear(position(), 25)) {
                if (strike(e, magicPower() * 1.5f, npSource(), 0.5, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0));
                }
            }
            // Continuous rose petals
            for (int i = 0; i < 8; i++) {
                double ang = random.nextDouble() * Math.PI * 2;
                double r = 5 + random.nextDouble() * 20;
                Vec3 p = position().add(Math.cos(ang) * r, 1 + random.nextDouble() * 3, Math.sin(ang) * r);
                Vfx.of(VfxKind.PETAL, p).dir(new Vec3((random.nextDouble() - 0.5) * 0.3, -0.3, (random.nextDouble() - 0.5) * 0.3))
                        .a(0.1f).b(1).colors(ROSE_RED, ROSE_GOLD).life(25).send(level());
            }
        }
    }
}