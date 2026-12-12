package com.grailwar.magecraft.realitymarbles;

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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.*;

/**
 * Garden of Avalon - Artoria's Reality Marble.
 * The eternal paradise where the King rests, healing all wounds.
 * "The garden where the King sleeps."
 */
public class GardenOfAvalon extends RealityMarble {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("grailwar", "garden_of_avalon");

    private static final int DEPLOYMENT_COST = 90;
    private static final int DURATION = 1500; // 75 seconds
    private static final int COOLDOWN = 5400; // 4.5 minutes
    private static final float RADIUS = 40f;

    public GardenOfAvalon() {
        super(ID,
                Component.translatable("grailwar.reality_marble.avalon.name"),
                Component.translatable("grailwar.reality_marble.avalon.desc"),
                0xFFF4D36B, 0xFF3F6FD8,
                DEPLOYMENT_COST, DURATION, COOLDOWN, RADIUS,
                RealityMarbleType.BOUNDED_FIELD,
                List.of(new AvalonEffect()),
                player -> canDeployAvalon(player)
        );
    }

    private static boolean canDeployAvalon(Player player) {
        // PlayerMagecraftData is attached to player via the main data attachment
        // For now, check if player has the required origin through other means
        // TODO: Implement proper data attachment when attachment system is fixed
        return player.getTags().contains("avalon_eligible") || player.getTags().contains("sword_origin");
    }

    public static class AvalonEffect implements RealityMarbleEffect {
        private int healPulseTimer = 0;
        private int cleanseTimer = 0;

        @Override
        public void onDeploy(RealityMarbleInstance instance) {
            ServerLevel level = instance.level;
            Vec3 center = instance.center;

            // Gentle, divine deployment
            Vfx.of(VfxKind.PILLAR, center).a(6f).b(60).colors(0xFFF4D36B, 0xFF3F6FD8).life(100).range(256).send(level);
            Entity casterEntity = level.getEntity(instance.casterId);
            Vfx.of(VfxKind.DOME, center.add(0, 0.1, 0)).a(45f).color(0x40F4D36B).life(200).follow(casterEntity).send(level);
            Vfx.of(VfxKind.BURST, center.add(0, 1, 0)).a(0.5f).b(30).colors(0xFFF4D36B, 0xFF3F6FD8).life(40).send(level);

            level.playSound(null, center.x, center.y, center.z, GWSounds.HOLY_CHOIR.get(), SoundSource.HOSTILE, 2.5f, 0.7f);

            // Initial full heal
            for (LivingEntity entity : instance.getAffectedEntities()) {
                if (isAlly(entity, instance)) {
                    entity.heal(entity.getMaxHealth());
                    entity.removeAllEffects();
                }
            }
        }

        @Override
        public void onTick(RealityMarbleInstance instance) {
            ServerLevel level = instance.level;
            Vec3 center = instance.center;

            // Continuous healing aura
            if (instance.remainingTicks % 10 == 0) {
                for (LivingEntity entity : instance.getAffectedEntities()) {
                    if (!isAlly(entity, instance)) continue;
                    entity.heal(2.0f);
                    if (entity.getHealth() < entity.getMaxHealth() * 0.5) {
                        entity.heal(3.0f);
                    }
                    Vfx.of(VfxKind.BEAM, entity.position().add(0, 1, 0)).dir(new Vec3(0, 1, 0))
                            .a(0.1f).b(1).colors(0xFFF4D36B, 0xFF3F6FD8).life(8).send(level);
                }
            }

            // Major heal pulse every 15 seconds
            healPulseTimer++;
            if (healPulseTimer >= 300) {
                healPulseTimer = 0;
                for (LivingEntity entity : instance.getAffectedEntities()) {
                    if (!isAlly(entity, instance)) continue;
                    entity.heal(entity.getMaxHealth() * 0.3f);
                    entity.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                            net.minecraft.world.effect.MobEffects.REGENERATION, 300, 2));
                    entity.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                            net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 300, 2));
                    Vfx.of(VfxKind.BURST, entity.position().add(0, 1, 0)).a(0.3f).b(10).colors(0xFFF4D36B, 0xFFFFFFFF).life(20).send(level);
                }
                level.playSound(null, center.x, center.y, center.z, GWSounds.HEAL.get(), SoundSource.HOSTILE, 1.5f, 0.9f);
            }

            // Cleanse debuffs every 10 seconds
            cleanseTimer++;
            if (cleanseTimer >= 200) {
                cleanseTimer = 0;
                for (LivingEntity entity : instance.getAffectedEntities()) {
                    if (!isAlly(entity, instance)) continue;
                    entity.removeAllEffects();
                }
            }

            // Passive damage reduction for allies
            if (instance.remainingTicks % 20 == 0) {
                for (LivingEntity entity : instance.getAffectedEntities()) {
                    if (!isAlly(entity, instance)) continue;
                    entity.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                            net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 40, 3));
                }
            }

            // Damage enemies who enter
            if (instance.remainingTicks % 20 == 0) {
                for (LivingEntity entity : instance.getAffectedEntities()) {
                    if (isAlly(entity, instance)) continue;
                    entity.hurt(level.damageSources().magic(), 5.0f);
                    entity.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                            net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 40, 2));
                    entity.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                            net.minecraft.world.effect.MobEffects.WEAKNESS, 40, 1));
                }
            }
        }

        private boolean isAlly(LivingEntity entity, RealityMarbleInstance instance) {
            if (entity.getUUID().equals(instance.casterId)) return true;
            if (entity instanceof ServerPlayer) return true; // Players are allies
            return false;
        }

        @Override
        public void onEnd(RealityMarbleInstance instance) {
            ServerLevel level = instance.level;
            Vec3 center = instance.center;

            // Gentle fade
            Vfx.of(VfxKind.DOME, center.add(0, 0.1, 0)).a(50f).color(0x40F4D36B).life(120).send(level);
            for (LivingEntity entity : instance.getAffectedEntities()) {
                if (isAlly(entity, instance)) {
                    Vfx.of(VfxKind.BURST, entity.position().add(0, 1, 0)).a(0.2f).b(5).colors(0xFFF4D36B, 0xFF3F6FD8).life(15).send(level);
                }
            }
            level.playSound(null, center.x, center.y, center.z, GWSounds.HOLY_CHOIR.get(), SoundSource.HOSTILE, 1.5f, 0.8f);
        }
    }
}