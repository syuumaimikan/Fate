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
    private record PoisonTrap(Vec3 position, int expiry) {}
    private final java.util.List<PoisonTrap> traps = new java.util.ArrayList<>();

    private final ServantAction atk1 = act("attack1", 10).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SHOOT, 1.1f, 1.2f);
        if (t == 3) {
            Vec3 d = aim().subtract(position().add(0, 1.6, 0)).normalize();
            shootArrow(d, 2.5f, FOREST_GREEN, POISON_GREEN, 1.0f);
            Vfx.of(VfxKind.SLASH, position().add(0, 1.6, 0).add(d.scale(1.5))).dir(d).a(0.1f).b(1).colors(FOREST_GREEN, POISON_GREEN).life(6).send(level());
        }
    });
    private final ServantAction atk2 = act("attack2", 12).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SHOOT, 1.1f, 1.3f);
        if (t == 4) {
            Vec3 d = aim().subtract(position().add(0, 1.6, 0)).normalize();
            // Triple shot
            for (double offset : new double[]{-0.3, 0, 0.3}) {
                Vec3 d2 = new Vec3(d.x + offset * d.z, d.y, d.z - offset * d.x).normalize();
                shootArrow(d2, 2.3f, FOREST_GREEN, POISON_GREEN, 0.8f);
            }
        }
    });
    private final ServantAction atk3 = act("attack3", 16).rooted().cooldown(8).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SHOOT, 1.2f, 1.1f);
        if (t == 6) {
            Vec3 d = aim().subtract(position().add(0, 1.6, 0)).normalize();
            // Charged poison shot
            shootArrow(d, 3.5f, POISON_GREEN, FOREST_GREEN, 2.0f, true);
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
            for (LivingEntity enemy : enemiesNear(position(), 14)) {
                if (!hasLineOfSight(enemy)) continue;
                enemy.addEffect(new MobEffectInstance(MobEffects.POISON, 240, 0));
                enemy.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 0));
                Vfx.burst(level(), enemy.position().add(0, 0.7, 0), Vfx.P_SMOKE, 8, 0.12f, 0.12f, DARK_GREEN, 12);
            }
            // Lay poison traps
            for (int i = 0; i < 3 && traps.size() < 6; i++) {
                double ang = random.nextDouble() * Math.PI * 2;
                double r = 3 + random.nextDouble() * 4;
                Vec3 trapPos = groundAt(getX() + Math.cos(ang) * r, getZ() + Math.sin(ang) * r, getY());
                Vfx.of(VfxKind.CIRCLE, trapPos).a(1.5f).b(1).d(3).colors(POISON_GREEN, DARK_GREEN).life(26).variant(Vfx.TEX_SUMMON).send(level());
                traps.add(new PoisonTrap(trapPos, tickCount + 400));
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
            }
            // Teleport to random position nearby
            Vec3 newPos = position().add((random.nextDouble() - 0.5) * 10, 0, (random.nextDouble() - 0.5) * 10);
            teleportTo(newPos.x, newPos.y, newPos.z);
            addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 200, 0));
            Vfx.of(VfxKind.BURST, position()).a(0.2f).b(15).colors(FOREST_GREEN, DARK_GREEN).life(15).send(level());
            sound(GWSounds.TELEPORT, 1.3f, 1.2f);
        }
    });

    /** Yew Bow: an anti-personnel shot that amplifies poison already in its target. */
    private final ServantAction np = act("np", 64).rooted().cinematic().onTick(this::npTick);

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
        if (tickCount % 3 == 0) traps.removeIf(trap -> {
            if (tickCount >= trap.expiry()) return true;
            var victims = enemiesNear(trap.position().add(0, 0.3, 0), 1.55);
            if (victims.isEmpty()) return false;
            for (LivingEntity enemy : victims) {
                enemy.addEffect(new MobEffectInstance(MobEffects.POISON, 240, 1));
            }
            Vfx.burst(level(), trap.position().add(0, 0.4, 0), Vfx.P_SMOKE, 18, 0.35f, 0.24f, POISON_GREEN, 25);
            sound(GWSounds.RUPTURE, 1.2f, 1.3f);
            return true;
        });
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
        if (dist > 6 && ready(subversiveActivities) && traps.size() < 6 && random.nextInt(100) == 0) return subversiveActivities;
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

    @Nullable private LivingEntity yewTarget;

    private void npTick(int tick, @Nullable LivingEntity target) {
        if (tick == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.robin_hood", POISON_GREEN, FOREST_GREEN, 62);
            sound(GWSounds.NP_CHARGE, 1.15f, 1.12f);
            // the Faceless King's cloak falls away in a scatter of leaves
            Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_PETAL, 30, 0.35f, 0.18f, FOREST_GREEN, 30);
            yewTarget = null;
        }
        Vec3 from = local(0.2, 1.43, 0.58);
        // leaves whirl in to the bow as it draws on the yew's poison
        if (tick >= 4 && tick <= 20 && tick % 4 == 0) {
            int k = (tick - 4) / 4;
            Vfx.circle(level(), from.add(forward().scale(0.3)), forward(), 0.5f + k * 0.18f, k % 2 == 0 ? POISON_GREEN : 0xFFE9E195, 18,
                    Vfx.TEX_RUNE, k % 2 == 0 ? 2f : -2f);
            Vfx.burst(level(), position().add(0, 1.2, 0), Vfx.P_PETAL, 6, 0.25f, 0.15f, DARK_GREEN, 18);
        }
        if (tick == 11) Vfx.of(VfxKind.GATHER, from).a(1.25f).b(2).color(POISON_GREEN).life(12).send(level());
        if (tick == 24) loose(target, from);
        // the poison blooms a second time inside it
        if (tick == 36 && yewTarget != null && yewTarget.isAlive()) {
            Vec3 c = yewTarget.getBoundingBox().getCenter();
            Vfx.of(VfxKind.SKY_PILLAR, yewTarget.position()).a(1.0f).b(14).colors(POISON_GREEN, DARK_GREEN).life(18).range(96).send(level());
            Vfx.of(VfxKind.CLOUD, c).a(3f).colors(POISON_GREEN, DARK_GREEN).life(40).send(level());
            Vfx.burst(level(), c, Vfx.P_PETAL, 24, 0.4f, 0.18f, POISON_GREEN, 26);
            yewTarget.invulnerableTime = 0;
            strike(yewTarget, magicPower() * 0.9f, npSource(), 0.2, true);
            yewTarget.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1));
            sound(GWSounds.RUPTURE, 1.3f, 0.9f);
            yewTarget = null;
        }
    }

    private void loose(@Nullable LivingEntity target, Vec3 from) {
        Vec3 d = target != null ? target.getBoundingBox().getCenter().subtract(from).normalize() : aimDir();
        Vec3 end = from.add(d.scale(23));
        var block = level().clip(new net.minecraft.world.level.ClipContext(from, end,
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this));
        if (block.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) end = block.getLocation();
        LivingEntity hit = null;
        for (LivingEntity enemy : enemiesInCapsule(from, end, 0.45)) {
            if (hasLineOfSight(enemy) && (hit == null || enemy.distanceToSqr(from) < hit.distanceToSqr(from))) hit = enemy;
        }
        if (hit != null) end = hit.getBoundingBox().getCenter();
        Vfx.of(VfxKind.BEAM, from).dir(end.subtract(from)).a(0.09f).b(3).c(2)
                .colors(0xFFE9E195, FOREST_GREEN).life(5).send(level());
        Vfx.of(VfxKind.MACH_RINGS, from.add(d.scale(0.8))).dir(d).a(0.9f).b(3).colors(POISON_GREEN, 0xFFE9E195).life(12).range(96).send(level());
        Vfx.speedlines(level(), from, 0.6f, 0xFFE9E195, 10);
        sound(GWSounds.SHOOT, 1.65f, 1.43f);
        if (hit == null) return;
        boolean poisoned = hit.hasEffect(MobEffects.POISON);
        if (!strike(hit, magicPower() * (poisoned ? 3.3f : 1.65f), npSource(), 0.5, true)) return;
        Vec3 impact = end;
        Vfx.of(VfxKind.YEW_TREE, hit.position()).a(1f).life(60).range(96).send(level());
        Vfx.burst(level(), impact, Vfx.P_PETAL, 26, 0.31f, 0.17f, FOREST_GREEN, 28);
        // the yew bursts out of the wound: roots split the ground, its poison breathes out round the target
        Vfx.shockwave(level(), hit.position().add(0, 0.1, 0), 4.5f, FOREST_GREEN, 16, true);
        for (int i = 0; i < 6; i++) {
            Vec3 r = new Vec3(1, 0, 0).yRot((float) (i * Math.PI / 3 + random.nextDouble() * 0.4));
            Vfx.of(VfxKind.LIGHTNING, hit.position().add(0, 0.06, 0)).dir(r.scale(2 + random.nextDouble() * 1.5)).a(0.07f).b(0.4f)
                    .colors(YEW_BROWN, DARK_GREEN).life(40).send(level());
        }
        Vfx.of(VfxKind.CLOUD, impact).a(poisoned ? 2.6f : 1.6f).colors(POISON_GREEN, DARK_GREEN).life(30).send(level());
        sound(GWSounds.EARTH, 1.2f, 1.2f);
        if (poisoned) sound(GWSounds.RUPTURE, 1.2f, 1.3f);
        yewTarget = hit;
    }

}
