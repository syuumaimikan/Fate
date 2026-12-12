package com.grailwar.magecraft;

import com.grailwar.combat.NPClashSystem;
import com.grailwar.core.ServantType;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.*;

/**
 * Noble Phantasm Theft System - Avenger (Jester Karture) class skill.
 * Allows stealing an enemy Servant's Noble Phantasm and using it against them.
 * Based on Fate/strange Fake's Avenger class ability "Verg Avesta" and NP theft.
 */
public class NoblePhantasmTheft {
    public static final String TAG_STOLEN_NP = "stolen_np";
    public static final String TAG_THEFT_COOLDOWN = "np_theft_cooldown";

    public record StolenNP(
            ResourceLocation npId,
            String npName,
            int npRank, // E=0 to EX=6, EX+=7
            int originalOwnerId, // Entity ID
            ServantType originalOwnerType,
            int remainingUses,
            int theftTick,
            int maxDuration // Ticks before NP returns
    ) {}

    private final Map<UUID, List<StolenNP>> stolenNPs = new HashMap<>();
    private final Map<UUID, Integer> theftCooldowns = new HashMap<>();

    // Singleton instance
    private static NoblePhantasmTheft INSTANCE;

    public static NoblePhantasmTheft getInstance() {
        if (INSTANCE == null) INSTANCE = new NoblePhantasmTheft();
        return INSTANCE;
    }

    private NoblePhantasmTheft() {}

    /**
     * Attempt to steal a Noble Phantasm from a target Servant.
     * Success chance based on: thief's NP rank vs target's NP rank, Luck, theft skill level.
     */
    public boolean attemptTheft(LivingEntity thief, ServantEntity target, ServerLevel level) {
        if (!(thief instanceof ServerPlayer player)) return false;
        if (target == null || !target.isAlive()) return false;

        UUID thiefId = thief.getUUID();
        UUID targetId = target.getUUID();

        // Check cooldown
        int cooldown = theftCooldowns.getOrDefault(thiefId, 0);
        if (cooldown > 0) {
            player.displayClientMessage(Component.translatable("grailwar.np_theft.cooldown", cooldown / 20), true);
            return false;
        }

        // Check if target has NP available
        if (target.getNp() < 100) {
            player.displayClientMessage(Component.translatable("grailwar.np_theft.target_no_np"), true);
            return false;
        }

        // Calculate success chance
        double baseChance = 0.3; // 30% base
        int thiefLuck = getLuckStat(thief);
        int targetLuck = getLuckStat(target);
        baseChance += (thiefLuck - targetLuck) * 0.02;

        // Rank difference modifier
        int thiefNPRank = getNPRank(thief);
        int targetNPRank = getNPRank(target);
        baseChance += (thiefNPRank - targetNPRank) * 0.1;

        // Avenger class bonus
        if (hasAvengerClass(thief)) baseChance += 0.2;

        // Command Seal usage guarantees success but consumes seal
        if (player.getMainHandItem().getItem() == net.minecraft.world.item.Items.NETHER_STAR) { // Placeholder for Command Seal
            baseChance = 1.0;
        }

        boolean success = level.random.nextDouble() < baseChance;

        if (success) {
            performTheft(thief, target, level, player);
        } else {
            // Failed theft - backlash
            thief.hurt(level.damageSources().magic(), 10.0f);
            player.displayClientMessage(Component.translatable("grailwar.np_theft.failed"), true);
            Vfx.of(VfxKind.SHOCKWAVE, thief.position()).a(3f).b(1).color(0xFF8B0000).life(20).send(level);
        }

        // Set cooldown regardless of success
        theftCooldowns.put(thiefId, 1200); // 60 seconds

        return success;
    }

    private void performTheft(LivingEntity thief, ServantEntity target, ServerLevel level, ServerPlayer player) {
        // Create stolen NP record
        ServantType targetType = target.servantType();
        UUID thiefId = thief.getUUID();
        StolenNP stolen = new StolenNP(
                ResourceLocation.fromNamespaceAndPath("grailwar", targetType.id + "_np"), // NP ID
                targetType.npName().getString(),
                getNPRank(target),
                target.getId(),
                targetType,
                1, // One use
                (int) level.getGameTime(),
                6000 // 5 minutes
        );

        stolenNPs.computeIfAbsent(thiefId, k -> new ArrayList<>()).add(stolen);

        // Visual effects
        Vfx.of(VfxKind.SPIRAL, target.position().add(0, 1.5, 0))
                .dir(thief.position().subtract(target.position()).normalize())
                .a(0.5f).b(5).colors(0xFF8B0000, 0xFFFFD700).life(30).send(level);
        Vfx.of(VfxKind.BURST, thief.position().add(0, 1.5, 0))
                .a(0.5f).b(10).colors(0xFF8B0000, 0xFFFFD700).life(30).send(level);
        level.playSound(null, thief, GWSounds.NP_CHARGE.get(), net.minecraft.sounds.SoundSource.HOSTILE, 1.5f, 1.0f);

        // Target loses NP and is stunned
        target.setNp(0);
        target.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 100, 4));
        target.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                net.minecraft.world.effect.MobEffects.WEAKNESS, 100, 2));

        // Notify
        player.displayClientMessage(Component.translatable("grailwar.np_theft.success", stolen.npName()), true);
        // Notify target's master if they're a player
        ServerPlayer targetMaster = target.getOwnerPlayer();
        if (targetMaster != null) {
            targetMaster.displayClientMessage(Component.translatable("grailwar.np_theft.lost", stolen.npName()), true);
        }

        // Broadcast to nearby players
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            if (p != player && p.distanceToSqr(thief) < 64 * 64) {
                p.displayClientMessage(Component.translatable("grailwar.np_theft.witness", player.getName(), stolen.npName()), false);
            }
        }
    }

    /**
     * Use a stolen Noble Phantasm.
     */
    public boolean useStolenNP(LivingEntity user, LivingEntity target, ServerLevel level, int index) {
        UUID userId = user.getUUID();
        List<StolenNP> list = stolenNPs.get(userId);
        if (list == null || list.isEmpty() || index < 0 || index >= list.size()) {
            return false;
        }

        StolenNP stolen = list.get(index);
        if (stolen.remainingUses <= 0) {
            list.remove(index);
            return false;
        }

        // Check duration
        if (level.getGameTime() - stolen.theftTick > stolen.maxDuration) {
            list.remove(index);
            if (user instanceof ServerPlayer player) {
                player.displayClientMessage(Component.translatable("grailwar.np_theft.expired"), true);
            }
            return false;
        }

        // Execute the stolen NP
        executeStolenNP(user, target, level, stolen);

        // Consume use
        StolenNP updated = new StolenNP(
                stolen.npId, stolen.npName, stolen.npRank, stolen.originalOwnerId,
                stolen.originalOwnerType, stolen.remainingUses - 1,
                stolen.theftTick, stolen.maxDuration
        );
        list.set(index, updated);

        if (updated.remainingUses <= 0) {
            list.remove(index);
        }

        return true;
    }

    private void executeStolenNP(LivingEntity user, LivingEntity target, ServerLevel level, StolenNP stolen) {
        // Visual - stolen NP activation
        Vfx.of(VfxKind.PILLAR, user.position()).a(3f).b(50).colors(0xFF8B0000, 0xFFFFD700).life(80).send(level);
        Vfx.of(VfxKind.SHOCKWAVE, user.position().add(0, 0.2, 0)).a(20f).b(1).color(0xFF8B0000).life(40).send(level);
        level.playSound(null, user, GWSounds.NP_CHARGE.get(), net.minecraft.sounds.SoundSource.HOSTILE, 2.0f, 0.8f);

        // Damage based on NP rank
        float baseDamage = switch (stolen.npRank) {
            case 0 -> 20f;  // E
            case 1 -> 30f;  // D
            case 2 -> 45f;  // C
            case 3 -> 60f;  // B
            case 4 -> 80f;  // A
            case 5 -> 100f; // A+
            case 6 -> 150f; // EX
            case 7 -> 200f; // EX+
            default -> 50f;
        };

        // Apply to target
        if (target != null && target.isAlive()) {
            target.hurt(level.damageSources().magic(), baseDamage);
            target.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                    net.minecraft.world.effect.MobEffects.WITHER, 200, 1));
        }

        // AoE damage
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class,
                user.getBoundingBox().inflate(10, 5, 10),
                e -> e != user && e.isAlive())) {
            entity.hurt(level.damageSources().magic(), baseDamage * 0.5f);
        }

        // If original owner is nearby, they take extra damage
        Entity originalOwner = level.getEntity(stolen.originalOwnerId);
        if (originalOwner instanceof LivingEntity owner && owner.isAlive() && owner.distanceTo(user) < 20) {
            owner.hurt(level.damageSources().magic(), baseDamage * 1.5f);
            Vfx.of(VfxKind.BEAM, owner.position().add(0, 1.5, 0))
                    .dir(user.position().subtract(owner.position()).normalize().scale(5))
                    .a(0.3f).b(3).colors(0xFF8B0000, 0xFFFFFFFF).life(10).send(level);
        }
    }

    public List<StolenNP> getStolenNPs(UUID thiefId) {
        return new ArrayList<>(stolenNPs.getOrDefault(thiefId, Collections.emptyList()));
    }

    public int getTheftCooldown(UUID thiefId) {
        return theftCooldowns.getOrDefault(thiefId, 0);
    }

    public void tick() {
        // Decrease cooldowns
        theftCooldowns.replaceAll((k, v) -> Math.max(0, v - 1));

        // Clean up expired stolen NPs
        stolenNPs.forEach((k, v) -> v.removeIf(np -> np.remainingUses <= 0));
        stolenNPs.entrySet().removeIf(e -> e.getValue().isEmpty());
    }

    public CompoundTag serialize(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        CompoundTag stolenTag = new CompoundTag();
        for (Map.Entry<UUID, List<StolenNP>> entry : stolenNPs.entrySet()) {
            CompoundTag listTag = new CompoundTag();
            for (int i = 0; i < entry.getValue().size(); i++) {
                StolenNP np = entry.getValue().get(i);
                CompoundTag npTag = new CompoundTag();
                npTag.putString("npId", np.npId.toString());
                npTag.putString("npName", np.npName);
                npTag.putInt("npRank", np.npRank);
                npTag.putInt("originalOwnerId", np.originalOwnerId);
                npTag.putString("originalOwnerType", np.originalOwnerType.id);
                npTag.putInt("remainingUses", np.remainingUses);
                npTag.putLong("theftTick", np.theftTick);
                npTag.putInt("maxDuration", np.maxDuration);
                listTag.put("np_" + i, npTag);
            }
            stolenTag.put(entry.getKey().toString(), listTag);
        }
        tag.put("stolenNPs", stolenTag);

        CompoundTag cooldownTag = new CompoundTag();
        for (Map.Entry<UUID, Integer> entry : theftCooldowns.entrySet()) {
            cooldownTag.putInt(entry.getKey().toString(), entry.getValue());
        }
        tag.put("cooldowns", cooldownTag);

        return tag;
    }

    public void deserialize(HolderLookup.Provider provider, CompoundTag tag) {
        stolenNPs.clear();
        theftCooldowns.clear();

        if (tag.contains("stolenNPs")) {
            CompoundTag stolenTag = tag.getCompound("stolenNPs");
            for (String uuidStr : stolenTag.getAllKeys()) {
                try {
                    UUID uuid = UUID.fromString(uuidStr);
                    CompoundTag listTag = stolenTag.getCompound(uuidStr);
                    List<StolenNP> list = new ArrayList<>();
                    for (String key : listTag.getAllKeys()) {
                        CompoundTag npTag = listTag.getCompound(key);
                        list.add(new StolenNP(
                                ResourceLocation.parse(npTag.getString("npId")),
                                npTag.getString("npName"),
                                npTag.getInt("npRank"),
                                npTag.getInt("originalOwnerId"),
                                ServantType.byId(npTag.getString("originalOwnerType")),
                                npTag.getInt("remainingUses"),
                                (int) npTag.getLong("theftTick"),
                                npTag.getInt("maxDuration")
                        ));
                    }
                    stolenNPs.put(uuid, list);
                } catch (Exception ignored) {}
            }
        }

        if (tag.contains("cooldowns")) {
            CompoundTag cooldownTag = tag.getCompound("cooldowns");
            for (String uuidStr : cooldownTag.getAllKeys()) {
                try {
                    theftCooldowns.put(UUID.fromString(uuidStr), cooldownTag.getInt(uuidStr));
                } catch (Exception ignored) {}
            }
        }
    }

    private int getLuckStat(LivingEntity entity) {
        // Simplified - would check actual Luck parameter
        return 5;
    }

    private int getNPRank(LivingEntity entity) {
        if (entity instanceof ServantEntity servant) {
            return NPClashSystem.getNPRank(servant.servantType());
        }
        return 3; // B rank default
    }

    private boolean hasAvengerClass(LivingEntity entity) {
        if (entity instanceof ServantEntity servant) {
            return servant.servantType().servantClass == com.grailwar.core.ServantClass.AVENGER;
        }
        // Check for player with Avenger magecraft
        return false;
    }
}