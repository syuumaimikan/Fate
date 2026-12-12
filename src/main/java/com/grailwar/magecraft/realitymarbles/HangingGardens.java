package com.grailwar.magecraft.realitymarbles;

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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.*;

/**
 * Hanging Gardens of Babylon - Semiramis' Reality Marble.
 * The legendary floating gardens, a fortress of poison and beauty.
 * "Behold the gardens that touch the heavens."
 */
public class HangingGardens extends RealityMarble {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("grailwar", "hanging_gardens");

    private static final int DEPLOYMENT_COST = 100;
    private static final int DURATION = 1800; // 90 seconds
    private static final int COOLDOWN = 7200; // 6 minutes
    private static final float RADIUS = 45f;

    public HangingGardens() {
        super(ID,
                Component.translatable("grailwar.reality_marble.hanging_gardens.name"),
                Component.translatable("grailwar.reality_marble.hanging_gardens.desc"),
                0xFF800080, 0xFFFFD700,
                DEPLOYMENT_COST, DURATION, COOLDOWN, RADIUS,
                RealityMarbleType.CONCEPTUAL,
                List.of(new HangingGardensEffect()),
                player -> canDeployHangingGardens(player)
        );
    }

    private static boolean canDeployHangingGardens(Player player) {
        // PlayerMagecraftData attachment system not yet fully implemented
        // For now, check player tags for eligibility
        return player.getTags().contains("hanging_gardens_eligible") || player.getTags().contains("poison_magecraft") || player.getTags().contains("babylon_origin");
    }

    public static class HangingGardensEffect implements RealityMarbleEffect {
        private int poisonMistTimer = 0;
        private int vineAttackTimer = 0;
        private int flowerBombTimer = 0;

        @Override
        public void onDeploy(RealityMarbleInstance instance) {
            ServerLevel level = instance.level;
            Vec3 center = instance.center;

            // Luxurious deployment - floating gardens rise
            Vfx.of(VfxKind.PILLAR, center).a(8f).b(80).colors(0xFF800080, 0xFFFFD700).life(120).range(256).send(level);
            Entity casterEntity = level.getEntity(instance.casterId);
            Vfx.of(VfxKind.DOME, center.add(0, 0.1, 0)).a(50f).color(0x40800080).life(250).follow(casterEntity).send(level);

            // Floating garden platforms
            for (int i = 0; i < 5; i++) {
                double ang = i * Math.PI * 2 / 5;
                double r = 10 + instance.marble.radius * 0.5;
                Vec3 pos = center.add(Math.cos(ang) * r, 5 + i * 8, Math.sin(ang) * r);
                Vfx.of(VfxKind.PILLAR, pos).a(3f).b(10).colors(0xFF800080, 0xFF00FF00).life(60).send(level);
            }

            level.playSound(null, center.x, center.y, center.z, GWSounds.HOLY_CHOIR.get(), SoundSource.HOSTILE, 2.0f, 0.6f);
        }

        @Override
        public void onTick(RealityMarbleInstance instance) {
            ServerLevel level = instance.level;
            Vec3 center = instance.center;

            // Poison mist - constant damage to enemies
            poisonMistTimer++;
            if (poisonMistTimer >= 20) { // Every second
                poisonMistTimer = 0;
                for (LivingEntity entity : instance.getAffectedEntities()) {
                    if (isAlly(entity, instance)) continue;
                    entity.hurt(level.damageSources().magic(), 3.0f);
                    entity.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                            net.minecraft.world.effect.MobEffects.POISON, 40, 1));
                    entity.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                            net.minecraft.world.effect.MobEffects.WITHER, 40, 0));
                }
            }

            // Vine attacks - entangle enemies
            vineAttackTimer++;
            if (vineAttackTimer >= 100) { // Every 5 seconds
                vineAttackTimer = 0;
                for (LivingEntity entity : instance.getAffectedEntities()) {
                    if (isAlly(entity, instance)) continue;
                    if (level.random.nextFloat() < 0.3f) {
                        entity.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                                net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 200, 3));
                        entity.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                                net.minecraft.world.effect.MobEffects.LEVITATION, 60, 1));
                        Vfx.of(VfxKind.SPIRAL, entity.position()).dir(new Vec3(0, 1, 0))
                                .a(0.3f).b(5).colors(0xFF00FF00, 0xFF800080).life(20).send(level);
                    }
                }
            }

            // Flower bombs - explosive blossoms
            flowerBombTimer++;
            if (flowerBombTimer >= 150) { // Every 7.5 seconds
                flowerBombTimer = 0;
                for (int i = 0; i < 8; i++) {
                    double ang = Math.random() * Math.PI * 2;
                    double r = Math.random() * instance.marble.radius;
                    Vec3 pos = center.add(Math.cos(ang) * r, 1, Math.sin(ang) * r);

                    Vfx.of(VfxKind.PILLAR, pos).a(2f).b(8).colors(0xFF800080, 0xFFFFD700).life(40).send(level);
                    Vfx.of(VfxKind.BURST, pos).a(0.4f).b(12).colors(0xFF800080, 0xFFFFD700).life(20).send(level);

                    for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class,
                            new net.minecraft.world.phys.AABB(pos.x - 3, pos.y - 3, pos.z - 3, pos.x + 3, pos.y + 3, pos.z + 3),
                            e -> !isAlly(e, instance))) {
                        entity.hurt(level.damageSources().magic(), 15.0f);
                        entity.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                                net.minecraft.world.effect.MobEffects.POISON, 200, 2));
                    }
                }
            }

            // Ally buffs - poison immunity, regeneration
            if (instance.remainingTicks % 20 == 0) {
                for (LivingEntity entity : instance.getAffectedEntities()) {
                    if (!isAlly(entity, instance)) continue;
                    entity.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                            net.minecraft.world.effect.MobEffects.REGENERATION, 40, 2));
                    entity.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                            net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 40, 1));
                    // Poison immunity
                    entity.removeEffect(net.minecraft.world.effect.MobEffects.POISON);
                    entity.removeEffect(net.minecraft.world.effect.MobEffects.WITHER);
                }
            }

            // Visual - floating petals
            if (instance.remainingTicks % 5 == 0) {
                for (int i = 0; i < 3; i++) {
                    double ang = Math.random() * Math.PI * 2;
                    double r = Math.random() * instance.marble.radius;
                    Vec3 pos = center.add(Math.cos(ang) * r, 2 + Math.random() * 10, Math.sin(ang) * r);
                    Vfx.of(VfxKind.BURST, pos).a(0.1f).b(2).colors(0xFF800080, 0xFFFFD700).life(15).send(level);
                }
            }
        }

        private boolean isAlly(LivingEntity entity, RealityMarbleInstance instance) {
            if (entity.getUUID().equals(instance.casterId)) return true;
            if (entity instanceof ServerPlayer) return true;
            return false;
        }

        @Override
        public void onEnd(RealityMarbleInstance instance) {
            ServerLevel level = instance.level;
            Vec3 center = instance.center;

            // Gardens wither and fall
            Vfx.of(VfxKind.SHOCKWAVE, center).a(40f).b(1).color(0xFF800080).life(100).send(level);
            for (int i = 0; i < 20; i++) {
                double ang = Math.random() * Math.PI * 2;
                double r = Math.random() * instance.marble.radius;
                Vec3 pos = center.add(Math.cos(ang) * r, 5 + Math.random() * 15, Math.sin(ang) * r);
                Vfx.of(VfxKind.BURST, pos).a(0.3f).b(8).colors(0xFF800080, 0xFF00FF00).life(30).send(level);
            }
            level.playSound(null, center.x, center.y, center.z, GWSounds.SHATTER.get(), SoundSource.HOSTILE, 2.0f, 0.7f);
        }
    }
}