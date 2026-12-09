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
 * Robin Hood - Archer/Green Archer.
 * Yew Bow, Poison, Faceless King, Subversive Activities.
 * Guerrilla warfare, traps, poison tactics.
 */
public class RobinHoodEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int FOREST_GREEN = 0xFF2E8B57, DARK_GREEN = 0xFF1A4A1A, POISON_GREEN = 0xFF00FF00, YEW_BROWN = 0xFF8B4513;

    private int combo;
    private int comboTimer;
    private int trapsLaid = 0;

    private final ServantAction atk1 = act("attack1", 10).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SHOOT, 1.1f, 1.2f);
        if (t == 3 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.6, 0)).normalize();
            shootArrow(d, 2.5f, FOREST_GREEN, POISON_GREEN, 1.0f);
            Vfx.of(VfxKind.SLASH, position().add(0, 1.6, 0).add(d.scale(1.5))).dir(d).a(0.1f).b(1).colors(FOREST_GREEN, POISON_GREEN).life(6).send(level());
        }
    });
    private final ServantAction atk2 = act("attack2", 12).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SHOOT, 1.1f, 1.3f);
        if (t == 4 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.6, 0)).normalize();
            // Triple shot
            for (double offset : new double[]{-0.3, 0, 0.3}) {
                Vec3 d2 = new Vec3(d.x + offset * d.z, d.y, d.z - offset * d.x).normalize();
                shootArrow(d2, 2.3f, FOREST_GREEN, POISON_GREEN, 0.8f);
            }
        }
    });
    private final ServantAction atk3 = act("attack3", 16).rooted().cooldown(8).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SHOOT, 1.2f, 1.1f);
        if (t == 6 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.6, 0)).normalize();
            // Charged poison shot
            shootArrow(d, 3.5f, POISON_GREEN, FOREST_GREEN, 2.0f);
            Vfx.of(VfxKind.BEAM, position().add(0, 1.6, 0)).dir(d.scale(4)).a(0.2f).b(3).colors(POISON_GREEN, FOREST_GREEN).life(8).variant(2).send(level());
            sound(GWSounds.LASER, 1.5f, 1.2f);
        }
    });

    /** Subversive Activities: Lays traps and gains stealth. */
    private final ServantAction subversiveActivities = act("skill1", 22).rooted().cooldown(100).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.robin.subversive");
            sound(GWSounds.STEALTH, 1.3f, 1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(5f).b(2).d(8).colors(FOREST_GREEN, DARK_GREEN).life(20).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 11) {
            addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.INVISIBILITY, 400, 0));
            addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, 400, 1));
            addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, 400, 1));
            // Lay poison traps
            for (int i = 0; i < 3; i++) {
                double ang = random.nextDouble() * Math.PI * 2;
                double r = 3 + random.nextDouble() * 4;
                Vec3 trapPos = position().add(Math.cos(ang) * r, 0.1, Math.sin(ang) * r);
                Vfx.of(VfxKind.CIRCLE, trapPos).a(1.5f).b(1).d(3).colors(POISON_GREEN, DARK_GREEN).life(400).variant(Vfx.TEX_SUMMON).send(level());
                trapsLaid++;
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.3, 0)).a(0.2f).b(10).colors(FOREST_GREEN, POISON_GREEN).life(12).send(level());
        }
    });

    /** Yew Bow: Poison arrows that weaken enemies over time. */
    private final ServantAction yewBow = act("skill2", 25).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.robin.yew_bow");
            sound(GWSounds.NP_CHARGE, 1.5f, 0.9f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.6, 0)).a(5f).b(4).color(POISON_GREEN).life(20).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 12 && tg != null) {
            sound(GWSounds.SHOOT, 2f, 1.3f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.6, 0)).normalize();
            for (int i = 0; i < 12; i++) {
                Vec3 p = position().add(0, 1.6, 0).add(d.scale(i * 1.2 + random.nextDouble() * 0.5));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(3)).a(0.15f).b(2).colors(POISON_GREEN, FOREST_GREEN).life(8).variant(2).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.6, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 1.8)) {
                if (strike(e, magicPower() * 2.0f, magicSource(null), 0.6, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.POISON, 400, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 1));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 300, 2));
                }
            }
        }
    });

    /** Faceless King: Creates decoys and confuses enemies. */
    private final ServantAction facelessKing = act("skill3", 20).rooted().cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.robin.faceless");
            sound(GWSounds.TELEPORT, 1.5f, 0.8f);
            Vfx.of(VfxKind.PILLAR, position()).a(1.5f).b(5).colors(DARK_GREEN, FOREST_GREEN).life(15).send(level());
        }
        if (t == 10) {
            // Create 3 decoys
            for (int i = 0; i < 3; i++) {
                double ang = random.nextDouble() * Math.PI * 2;
                double r = 2 + random.nextDouble() * 3;
                Vec3 decoyPos = position().add(Math.cos(ang) * r, 0, Math.sin(ang) * r);
                com.grailwar.entity.misc.PhantomEntity decoy = com.grailwar.entity.misc.PhantomEntity.summon(this,
                        com.grailwar.entity.misc.PhantomEntity.KNIGHT, decoyPos, forward(), 1.0, 300, 0, FOREST_GREEN);
                decoy.setCustomName(net.minecraft.network.chat.Component.translatable("grailwar.robin_decoy"));
                level().addFreshEntity(decoy);
            }
            // Teleport to random position nearby
            Vec3 newPos = position().add((random.nextDouble() - 0.5) * 10, 0, (random.nextDouble() - 0.5) * 10);
            teleportTo(newPos.x, newPos.y, newPos.z);
            addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 200, 0));
            Vfx.of(VfxKind.BURST, position()).a(0.2f).b(15).colors(FOREST_GREEN, DARK_GREEN).life(15).send(level());
            sound(GWSounds.TELEPORT, 1.3f, 1.2f);
        }
    });

    /** Yew Bow - Full Release: Poison rain that covers the battlefield. */
    private final ServantAction np = act("np", 100).rooted().cinematic().onTick(this::npTick);

    public RobinHoodEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.ROBIN_HOOD;
    }

    protected float magicPower() {
        return attackDamage() * 1.3f;
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Forest particles
        if (tickCount % 40 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 3, 1.5 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 3))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, -0.1, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(FOREST_GREEN, POISON_GREEN).life(25).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist > 6 && ready(subversiveActivities) && trapsLaid < 6 && random.nextInt(100) == 0) return subversiveActivities;
        if (dist < 20 && ready(yewBow) && random.nextInt(80) == 0) return yewBow;
        if (dist < 12 && ready(facelessKing) && (getHealth() < getMaxHealth() * 0.5f || random.nextInt(120) == 0)) return facelessKing;
        if (dist <= 18 && cooldowns.getInt("ranged") <= 0) {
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
            Vfx.npTitle(level(), position(), "grailwar.np.robin_hood", POISON_GREEN, FOREST_GREEN, 100);
            speak("grailwar.speech.robin.np1");
            sound(GWSounds.NP_CHARGE, 2.5f, 0.8f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(12f).b(3).d(15).colors(POISON_GREEN, FOREST_GREEN).life(90).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 18) speak("grailwar.speech.robin.np2");
        if (t == 20) {
            sound(GWSounds.SHOOT, 3f, 1.4f);
            sound(GWSounds.LASER, 2f, 1f);
            Vfx.of(VfxKind.PILLAR, position()).a(2f).b(40).colors(POISON_GREEN, FOREST_GREEN).life(50).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(18).b(1).color(POISON_GREEN).life(30).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.6, 0), 1.2f, 128, POISON_GREEN, 40);
            Vfx.shake(level(), position(), 1.8f, 128, 40);
            // Poison rain
            for (LivingEntity e : enemiesNear(position(), 25)) {
                if (strike(e, magicPower() * 3.0f, npSource(), 1.5, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.POISON, 600, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 600, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 400, 1));
                }
            }
            // Poison clouds
            for (int i = 0; i < 15; i++) {
                double ang = random.nextDouble() * Math.PI * 2;
                double r = 5 + random.nextDouble() * 20;
                Vec3 p = position().add(Math.cos(ang) * r, 1, Math.sin(ang) * r);
                Vfx.of(VfxKind.CLOUD, p).a(3f).colors(POISON_GREEN, DARK_GREEN).life(200).send(level());
            }
        }
        if (t >= 30 && t <= 90 && t % 4 == 0) {
            for (LivingEntity e : enemiesNear(position(), 28)) {
                if (strike(e, magicPower() * 1.5f, npSource(), 0.5, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 1));
                }
            }
        }
    }
}