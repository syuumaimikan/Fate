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
import com.grailwar.vfx.VfxMath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.*;

/**
 * Unlimited Blade Works - EMIYA/Shirou's Reality Marble.
 * Infinite sword creation, weapon projection, blade rain.
 * "I am the bone of my sword..."
 */
public class UnlimitedBladeWorks extends RealityMarble {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("grailwar", "unlimited_blade_works");

    private static final int DEPLOYMENT_COST = 80;
    private static final int DURATION = 1200; // 60 seconds
    private static final int COOLDOWN = 3600; // 3 minutes
    private static final float RADIUS = 30f;

    public UnlimitedBladeWorks() {
        super(ID,
                Component.translatable("grailwar.reality_marble.ubw.name"),
                Component.translatable("grailwar.reality_marble.ubw.desc"),
                0xFFE0B030, 0xFFC0392B,
                DEPLOYMENT_COST, DURATION, COOLDOWN, RADIUS,
                RealityMarbleType.INNER_WORLD,
                List.of(new UBWEffect()),
                player -> canDeployUBW(player)
        );
    }

    private static boolean canDeployUBW(Player player) {
        // PlayerMagecraftData attachment system not yet fully implemented
        // For now, check player tags for eligibility
        return player.getTags().contains("ubw_eligible") || player.getTags().contains("projection_magecraft") || player.getTags().contains("sword_origin");
    }

    public static class UBWEffect implements RealityMarbleEffect {
        private int swordRainTimer = 0;
        private int bladeSpawnTimer = 0;
        private final List<Vec3> floatingBlades = new ArrayList<>();

        @Override
        public void onDeploy(RealityMarbleInstance instance) {
            ServerLevel level = instance.level;
            Vec3 center = instance.center;

            // Initial deployment - massive visual
            Vfx.of(VfxKind.PILLAR, center).a(8f).b(80).colors(0xFFE0B030, 0xFFC0392B).life(120).range(256).send(level);
            Vfx.of(VfxKind.SHOCKWAVE, center.add(0, 0.2, 0)).a(40f).b(1).color(0xFFE0B030).life(80).send(level);
            Entity caster = level.getEntity(instance.casterId);
            Vfx.of(VfxKind.DOME, center.add(0, 0.1, 0)).a(35f).color(0x40E0B030).life(200).follow(caster).send(level);

            level.playSound(null, center.x, center.y, center.z, GWSounds.NP_CHARGE.get(), SoundSource.HOSTILE, 3.0f, 0.5f);

            // Initial sword field generation
            for (int i = 0; i < 50; i++) {
                double ang = i * Math.PI * 2 / 50;
                double r = 5 + instance.marble.radius * 0.8;
                Vec3 pos = center.add(Math.cos(ang) * r, 1 + Math.random() * 10, Math.sin(ang) * r);
                floatingBlades.add(pos);
                Vfx.of(VfxKind.BEAM, pos).dir(new Vec3(0, -1, 0)).a(0.15f).b(2).colors(0xFFE0B030, 0xFFC0392B).life(20).send(level);
            }

            // Grant caster infinite projection
            Entity casterEntity = level.getEntity(instance.casterId);
            if (casterEntity instanceof LivingEntity living) {
                living.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, instance.marble.duration, 2));
                living.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, instance.marble.duration, 1));
            }
        }

        @Override
        public void onTick(RealityMarbleInstance instance) {
            ServerLevel level = instance.level;
            Vec3 center = instance.center;

            // Continuous sword field visual
            if (instance.remainingTicks % 5 == 0) {
                for (Vec3 blade : floatingBlades) {
                    Vfx.of(VfxKind.BEAM, blade.add(0, -0.02, 0)).dir(new Vec3(0, -0.1, 0))
                            .a(0.1f).b(1).colors(0xFFE0B030, 0xFFC0392B).life(10).send(level);
                }
            }

            // Sword rain - periodic AoE damage
            swordRainTimer++;
            if (swordRainTimer >= 40) { // Every 2 seconds
                swordRainTimer = 0;
                swordRain(instance);
            }

            // Blade spawn - new swords appear
            bladeSpawnTimer++;
            if (bladeSpawnTimer >= 100) { // Every 5 seconds
                bladeSpawnTimer = 0;
                spawnNewBlades(instance);
            }

            // Passive damage to enemies inside
            if (instance.remainingTicks % 20 == 0) {
                for (LivingEntity entity : instance.getAffectedEntities()) {
                    if (entity.getUUID().equals(instance.casterId)) continue;
                    entity.hurt(level.damageSources().magic(), 4.0f);
                    entity.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                            net.minecraft.world.effect.MobEffects.WEAKNESS, 40, 1));
                    // Bleed effect
                    Vfx.of(VfxKind.BEAM, entity.position().add(0, 1, 0)).dir(new Vec3(0, -1, 0))
                            .a(0.1f).b(1).colors(0xFFE0B030, 0xFFC0392B).life(8).send(level);
                }
            }
        }

        private void swordRain(RealityMarbleInstance instance) {
            ServerLevel level = instance.level;
            Vec3 center = instance.center;

            // Rain swords from sky
            for (int i = 0; i < 20; i++) {
                double x = center.x + (Math.random() - 0.5) * instance.marble.radius * 1.5;
                double z = center.z + (Math.random() - 0.5) * instance.marble.radius * 1.5;
                double y = center.y + 20 + Math.random() * 10;

                Vec3 start = new Vec3(x, y, z);
                Vec3 end = new Vec3(x, center.y, z);

                Vfx.of(VfxKind.BEAM, start).dir(new Vec3(0, -1, 0).scale(5))
                        .a(0.2f).b(3).colors(0xFFE0B030, 0xFFC0392B).life(15).send(level);

                // Damage at impact
                for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class,
                        new net.minecraft.world.phys.AABB(x - 1, center.y - 1, z - 1, x + 1, center.y + 2, z + 1),
                        e -> !e.getUUID().equals(instance.casterId))) {
                    entity.hurt(level.damageSources().magic(), 12.0f);
                    entity.setDeltaMovement(entity.getDeltaMovement().add(0, -1, 0));
                }
            }

            level.playSound(null, center.x, center.y, center.z, GWSounds.WIND_BURST.get(), SoundSource.HOSTILE, 2.0f, 1.2f);
        }

        private void spawnNewBlades(RealityMarbleInstance instance) {
            ServerLevel level = instance.level;
            Vec3 center = instance.center;

            for (int i = 0; i < 8; i++) {
                double ang = Math.random() * Math.PI * 2;
                double r = 3 + Math.random() * instance.marble.radius;
                Vec3 pos = center.add(Math.cos(ang) * r, 1 + Math.random() * 8, Math.sin(ang) * r);
                floatingBlades.add(pos);

                Vfx.of(VfxKind.PILLAR, pos).a(1f).b(5).colors(0xFFE0B030, 0xFFC0392B).life(40).send(level);
            }
        }

        @Override
        public void onEnd(RealityMarbleInstance instance) {
            ServerLevel level = instance.level;
            Vec3 center = instance.center;

            // Swords shatter and fade
            Vfx.of(VfxKind.SHOCKWAVE, center).a(30f).b(1).color(0xFFE0B030).life(60).send(level);
            for (Vec3 blade : floatingBlades) {
                Vfx.of(VfxKind.BURST, blade).a(0.3f).b(5).colors(0xFFE0B030, 0xFFC0392B).life(20).send(level);
            }
            level.playSound(null, center.x, center.y, center.z, GWSounds.SHATTER.get(), SoundSource.HOSTILE, 2.0f, 0.8f);

            // Remove caster buffs
            Entity caster = level.getEntity(instance.casterId);
            if (caster instanceof LivingEntity living) {
                living.removeEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST);
                living.removeEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED);
            }
        }
    }
}