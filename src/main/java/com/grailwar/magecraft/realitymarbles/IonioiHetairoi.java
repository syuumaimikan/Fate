package com.grailwar.magecraft.realitymarbles;

import com.grailwar.core.ServantType;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.magecraft.PlayerMagecraftData;
import com.grailwar.magecraft.RealityMarble;
import com.grailwar.magecraft.RealityMarbleEffect;
import com.grailwar.magecraft.RealityMarbleInstance;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.*;

/**
 * Ionioi Hetairoi - Iskandar's Reality Marble: Army of the King.
 * Summons his loyal soldiers as a massive army within the Reality Marble.
 * "My army is my nobility!"
 */
public class IonioiHetairoi extends RealityMarble {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("grailwar", "ionioi_hetairei");

    private static final int DEPLOYMENT_COST = 100;
    private static final int DURATION = 1800; // 90 seconds
    private static final int COOLDOWN = 7200; // 6 minutes
    private static final float RADIUS = 50f;

    public IonioiHetairoi() {
        super(ID,
                Component.translatable("grailwar.reality_marble.ionioi_hetairei.name"),
                Component.translatable("grailwar.reality_marble.ionioi_hetairei.desc"),
                0xFFFFC848, 0xFFC03020,
                DEPLOYMENT_COST, DURATION, COOLDOWN, RADIUS,
                RealityMarbleType.INNER_WORLD,
                List.of(new IonioiHetairoiEffect()),
                player -> canDeployIonioi(player)
        );
    }

    private static boolean canDeployIonioi(Player player) {
        // PlayerMagecraftData attachment system not yet fully implemented
        // For now, check player tags for eligibility
        return player.getTags().contains("ionioi_eligible") || player.getTags().contains("conqueror_origin") || player.getTags().contains("king_origin");
    }

    public static class IonioiHetairoiEffect implements RealityMarbleEffect {
        private int soldierSpawnTimer = 0;
        private int chargeTimer = 0;
        private final List<Entity> summonedSoldiers = new ArrayList<>();
        private boolean hasCharged = false;

        @Override
        public void onDeploy(RealityMarbleInstance instance) {
            ServerLevel level = instance.level;
            Vec3 center = instance.center;

            // Massive deployment - golden plains appear
            Vfx.of(VfxKind.PILLAR, center).a(12f).b(120).colors(0xFFFFC848, 0xFFC03020).life(150).range(256).send(level);
            Vfx.of(VfxKind.SHOCKWAVE, center.add(0, 0.2, 0)).a(60f).b(1).color(0xFFFFC848).life(120).send(level);
            Entity caster = level.getEntity(instance.casterId);
            Vfx.of(VfxKind.DOME, center.add(0, 0.1, 0)).a(55f).color(0x40FFC848).life(300).follow(caster).send(level);

            level.playSound(null, center.x, center.y, center.z, GWSounds.WAR_HORN.get(), SoundSource.HOSTILE, 4.0f, 0.6f);

            // Initial army spawn
            spawnArmy(instance, 30);

            // Grant caster command aura
            if (caster instanceof LivingEntity living) {
                living.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, instance.marble.duration, 3));
                living.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, instance.marble.duration, 2));
                living.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, instance.marble.duration, 2));
            }
        }

        @Override
        public void onTick(RealityMarbleInstance instance) {
            ServerLevel level = instance.level;
            Vec3 center = instance.center;

            // Clean up dead soldiers
            summonedSoldiers.removeIf(e -> !e.isAlive());

            // Reinforce army periodically
            soldierSpawnTimer++;
            if (soldierSpawnTimer >= 200 && summonedSoldiers.size() < 100) { // Every 10 seconds, max 100
                soldierSpawnTimer = 0;
                spawnArmy(instance, 10);
            }

            // Grand charge - halfway through
            chargeTimer++;
            if (!hasCharged && instance.remainingTicks <= instance.marble.duration / 2) {
                hasCharged = true;
                grandCharge(instance);
            }

            // Soldier AI - attack enemies in range
            if (instance.remainingTicks % 10 == 0) {
                for (Entity soldier : summonedSoldiers) {
                    if (soldier instanceof Mob mob) {
                        LivingEntity target = findNearestEnemy(mob, instance);
                        if (target != null) {
                            mob.setTarget(target);
                        }
                    }
                }
            }

            // Passive ally buff
            if (instance.remainingTicks % 20 == 0) {
                for (LivingEntity entity : instance.getAffectedEntities()) {
                    if (entity.getUUID().equals(instance.casterId)) continue;
                    if (isAlly(entity, instance)) {
                        entity.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                                net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, 60, 1));
                        entity.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                                net.minecraft.world.effect.MobEffects.REGENERATION, 60, 1));
                    }
                }
            }
        }

        private void spawnArmy(RealityMarbleInstance instance, int count) {
            ServerLevel level = instance.level;
            Vec3 center = instance.center;
            Entity caster = level.getEntity(instance.casterId);

            for (int i = 0; i < count; i++) {
                double ang = Math.random() * Math.PI * 2;
                double r = 5 + Math.random() * instance.marble.radius * 0.8;
                Vec3 pos = center.add(Math.cos(ang) * r, 0.5, Math.sin(ang) * r);

                // Create phantom soldier
                SoldierEntity soldier = new SoldierEntity(EntityType.ZOMBIE, level);
                soldier.moveTo(pos.x, pos.y, pos.z, (float) (Math.random() * 360), 0);
                soldier.setCustomName(net.minecraft.network.chat.Component.literal("Soldier of the King"));
                soldier.setCustomNameVisible(false);
                soldier.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40);
                soldier.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(8);
                soldier.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.35);
                soldier.setHealth(40);
                if (caster instanceof Mob livingCaster) {
                    LivingEntity target = livingCaster.getTarget();
                    if (target != null) {
                        soldier.setTarget(target);
                    }
                }
                level.addFreshEntity(soldier);
                summonedSoldiers.add(soldier);

                // Spawn effect
                Vfx.of(VfxKind.CLOUD, pos).a(1.5f).b(3).colors(0xFFFFC848, 0xFFFFD700).life(30).send(level);
            }
        }

        private void grandCharge(RealityMarbleInstance instance) {
            ServerLevel level = instance.level;
            Vec3 center = instance.center;
            Entity caster = level.getEntity(instance.casterId);

            level.playSound(null, center.x, center.y, center.z, GWSounds.WAR_HORN.get(), SoundSource.HOSTILE, 5.0f, 0.5f);
            Vfx.of(VfxKind.SHOCKWAVE, center).a(80f).b(1).color(0xFFFFC848).life(200).send(level);

            // All soldiers charge at once
            for (Entity soldier : summonedSoldiers) {
                if (soldier instanceof Mob mob && mob.getTarget() != null) {
                    Vec3 targetPos = mob.getTarget().position();
                    Vec3 dir = targetPos.subtract(mob.position()).normalize();
                    mob.setDeltaMovement(mob.getDeltaMovement().add(dir.x * 2, 0.5, dir.z * 2));
                    mob.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                            net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, 200, 2));
                    mob.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                            net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, 200, 2));
                }
            }

            // Massive AoE damage at charge impact
            if (caster != null) {
                for (LivingEntity enemy : instance.getAffectedEntities()) {
                    if (isAlly(enemy, instance)) continue;
                    enemy.hurt(level.damageSources().magic(), 25.0f);
                    enemy.setDeltaMovement(enemy.getDeltaMovement().add(0, 2, 0));
                }
            }
        }

        private LivingEntity findNearestEnemy(LivingEntity soldier, RealityMarbleInstance instance) {
            double minDist = 400; // 20 blocks squared
            LivingEntity nearest = null;
            for (LivingEntity entity : instance.getAffectedEntities()) {
                if (entity.getUUID().equals(instance.casterId)) continue;
                if (isAlly(entity, instance)) continue;
                double dist = soldier.distanceToSqr(entity);
                if (dist < minDist) {
                    minDist = dist;
                    nearest = entity;
                }
            }
            return nearest;
        }

        private boolean isAlly(LivingEntity entity, RealityMarbleInstance instance) {
            if (entity.getUUID().equals(instance.casterId)) return true;
            if (entity instanceof ServerPlayer) return false; // Players are not auto-allies
            return summonedSoldiers.contains(entity);
        }

        @Override
        public void onEnd(RealityMarbleInstance instance) {
            ServerLevel level = instance.level;
            Vec3 center = instance.center;

            // Army fades away
            Vfx.of(VfxKind.SHOCKWAVE, center).a(50f).b(1).color(0xFFFFC848).life(120).send(level);
            for (Entity soldier : summonedSoldiers) {
                if (soldier.isAlive()) {
                    Vfx.of(VfxKind.BURST, soldier.position()).a(0.4f).b(8).colors(0xFFFFC848, 0xFFFFD700).life(30).send(level);
                    soldier.discard();
                }
            }
            level.playSound(null, center.x, center.y, center.z, GWSounds.WAR_HORN.get(), SoundSource.HOSTILE, 2.0f, 0.7f);

            // Remove caster buffs
            Entity caster = level.getEntity(instance.casterId);
            if (caster instanceof LivingEntity living) {
                living.removeEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST);
                living.removeEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED);
                living.removeEffect(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE);
            }
        }
    }

    // Simple soldier entity
    public static class SoldierEntity extends net.minecraft.world.entity.monster.Zombie {
        public SoldierEntity(EntityType<? extends net.minecraft.world.entity.monster.Zombie> type, Level level) {
            super(type, level);
        }

        @Override
        protected void registerGoals() {
            super.registerGoals();
            goalSelector.addGoal(2, new net.minecraft.world.entity.ai.goal.MeleeAttackGoal(this, 1.2, true));
        }

        @Override
        public boolean causeFallDamage(float distance, float damageMultiplier, net.minecraft.world.damagesource.DamageSource damageSource) {
            return false;
        }
    }
}