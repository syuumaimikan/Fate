package com.grailwar.magecraft;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.registry.GWEntities;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.*;

/**
 * Puppet/Doll Magecraft System - Used by Alice Kuonji (Ploy Kickshaws) and Touko Aozaki.
 * Allows creation and control of autonomous doll familiars with various abilities.
 * Includes: Puppet creation, consciousness transfer, coordinated attacks, puppet storage.
 */
public class PuppetSystem {

    public static final String TAG_PUPPEts = "puppets";
    public static final String TAG_ACTIVE_PUPPET = "active_puppet";
    public static final String TAG_PUPPET_SLOTS = "puppet_slots";

    public enum PuppetType {
        KICKSHAW(0, "Kickshaw", "Fairy tale construct", 0xFFFF69B4, 20, 5),
        AUTOMATON(1, "Automaton", "Mechanical doll", 0xFF8B4513, 40, 8),
        HOMUNCULUS(2, "Homunculus", "Artificial human", 0xFFF5DEB3, 60, 12),
        SELF_PORTRAIT(3, "Self Portrait", "Perfect copy of creator", 0xFFFFFFFF, 80, 15),
        PRIMORDIAL(4, "Primordial Doll", "Ancient mystery doll", 0xFF8A2BE2, 100, 20);

        public final int id;
        public final String name;
        public final String description;
        public final int color;
        public final int baseHealth;
        public final int baseDamage;

        PuppetType(int id, String name, String description, int color, int baseHealth, int baseDamage) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.color = color;
            this.baseHealth = baseHealth;
            this.baseDamage = baseDamage;
        }

        public static PuppetType byId(int id) {
            for (PuppetType type : values()) if (type.id == id) return type;
            return KICKSHAW;
        }
    }

    public static class PuppetEntity extends PathfinderMob {
        private static final EntityDataAccessor<Integer> DATA_PUPPET_TYPE = SynchedEntityData.defineId(PuppetEntity.class, EntityDataSerializers.INT);
        private static final EntityDataAccessor<Optional<UUID>> DATA_CREATOR = SynchedEntityData.defineId(PuppetEntity.class, EntityDataSerializers.OPTIONAL_UUID);
        private static final EntityDataAccessor<Integer> DATA_LOYALTY = SynchedEntityData.defineId(PuppetEntity.class, EntityDataSerializers.INT);
        private static final EntityDataAccessor<Boolean> DATA_AWAKE = SynchedEntityData.defineId(PuppetEntity.class, EntityDataSerializers.BOOLEAN);

        private final PuppetType type;
        private int awakeTimer;
        private UUID creatorId;
        private int loyalty;

        public PuppetEntity(EntityType<? extends PuppetEntity> entityType, Level level, PuppetType type, UUID creator) {
            super(entityType, level);
            this.type = type;
            this.creatorId = creator;
            this.loyalty = 100;
            this.xpReward = 5;
        }

        public static AttributeSupplier.Builder createAttributes(PuppetType type) {
            return Mob.createMobAttributes()
                    .add(Attributes.MAX_HEALTH, type.baseHealth)
                    .add(Attributes.ATTACK_DAMAGE, type.baseDamage)
                    .add(Attributes.ARMOR, 4)
                    .add(Attributes.MOVEMENT_SPEED, 0.28)
                    .add(Attributes.FOLLOW_RANGE, 24)
                    .add(Attributes.KNOCKBACK_RESISTANCE, 0.3);
        }

        @Override
        protected void registerGoals() {
            goalSelector.addGoal(0, new FloatGoal(this));
            goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, true));
            goalSelector.addGoal(2, new RandomStrollGoal(this, 0.8));
            goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 12f));
            targetSelector.addGoal(1, new HurtByTargetGoal(this));
            targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
            targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false,
                    e -> e instanceof ServantEntity || e instanceof Player));
        }

        @Override
        protected void defineSynchedData(SynchedEntityData.Builder builder) {
            super.defineSynchedData(builder);
            builder.define(DATA_PUPPET_TYPE, type.id);
            builder.define(DATA_CREATOR, Optional.ofNullable(creatorId));
            builder.define(DATA_LOYALTY, loyalty);
            builder.define(DATA_AWAKE, false);
        }

        public PuppetType getPuppetType() { return type; }
        public UUID getCreatorId() { return creatorId; }
        public void setCreatorId(UUID id) { this.creatorId = id; entityData.set(DATA_CREATOR, Optional.ofNullable(id)); }
        public int getLoyalty() { return loyalty; }
        public void setLoyalty(int l) { loyalty = Mth.clamp(l, 0, 100); entityData.set(DATA_LOYALTY, loyalty); }
        public boolean isAwake() { return entityData.get(DATA_AWAKE); }
        public void setAwake(boolean awake) { entityData.set(DATA_AWAKE, awake); }

        @Override
        public void tick() {
            super.tick();
            if (level().isClientSide) {
                spawnParticles();
                return;
            }

            // Loyalty decay
            if (tickCount % 600 == 0 && loyalty > 0) {
                loyalty--;
                entityData.set(DATA_LOYALTY, loyalty);
                if (loyalty <= 0) {
                    // Puppet goes rogue
                    setAwake(true);
                }
            }

            // Awake state - puppet acts independently
            if (isAwake() && awakeTimer++ > 2400) { // 2 minutes
                // Return to dormant
                setAwake(false);
                awakeTimer = 0;
            }
        }

        private void spawnParticles() {
            if (random.nextFloat() < 0.2f) {
                Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * getBbWidth(),
                        random.nextDouble() * getBbHeight(),
                        (random.nextDouble() - 0.5) * getBbWidth()))
                        .a(0.1f).b(1).color(type.color).life(10).send(level());
            }
        }

        @Override
        public boolean doHurtTarget(Entity entity) {
            if (entity instanceof LivingEntity target) {
                // Puppets apply special effects based on type
                switch (type) {
                    case KICKSHAW -> target.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                            net.minecraft.world.effect.MobEffects.CONFUSION, 100, 0));
                    case AUTOMATON -> target.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                            net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
                    case HOMUNCULUS -> target.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                            net.minecraft.world.effect.MobEffects.WEAKNESS, 100, 1));
                    case SELF_PORTRAIT -> {
                        target.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                                net.minecraft.world.effect.MobEffects.WITHER, 100, 1));
                        // Copy target's appearance briefly
                    }
                    case PRIMORDIAL -> target.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                            net.minecraft.world.effect.MobEffects.WITHER, 200, 2));
                }
            }
            return super.doHurtTarget(entity);
        }

        @Override
        public void addAdditionalSaveData(CompoundTag tag) {
            super.addAdditionalSaveData(tag);
            tag.putInt("PuppetType", type.id);
            if (creatorId != null) tag.putUUID("Creator", creatorId);
            tag.putInt("Loyalty", loyalty);
            tag.putBoolean("Awake", isAwake());
        }

        @Override
        public void readAdditionalSaveData(CompoundTag tag) {
            super.readAdditionalSaveData(tag);
            // Type is fixed at creation
            if (tag.hasUUID("Creator")) creatorId = tag.getUUID("Creator");
            loyalty = tag.getInt("Loyalty");
            setAwake(tag.getBoolean("Awake"));
        }

        @Override
        public boolean causeFallDamage(float distance, float damageMultiplier, DamageSource damageSource) {
            return false;
        }

        protected SoundEvent getHurtSound(DamageSource damageSourceIn) {
            return SoundEvents.ARMOR_STAND_BREAK;
        }

        protected SoundEvent getDeathSound() {
            return SoundEvents.ARMOR_STAND_BREAK;
        }
    }

    // Puppet Manager for players
    public static class PuppetManager {
        private final Map<UUID, List<PuppetData>> playerPuppets = new HashMap<>();
        private final Map<UUID, Integer> activePuppetSlot = new HashMap<>();
        private static final int MAX_PUPPETS = 5;

        public static class PuppetData {
            public final PuppetType type;
            public final String name;
            public int health;
            public int maxHealth;
            public int damage;
            public int loyalty;
            public int experience;
            public int level;
            public final Map<String, Integer> upgrades = new HashMap<>();
            public UUID entityId; // If currently summoned (non-final for reassignment)

            public PuppetData(PuppetType type, String name) {
                this.type = type;
                this.name = name;
                this.maxHealth = type.baseHealth;
                this.health = maxHealth;
                this.damage = type.baseDamage;
                this.loyalty = 100;
                this.experience = 0;
                this.level = 1;
                this.entityId = null;
            }
        }

        public List<PuppetData> getPuppets(UUID playerId) {
            return new ArrayList<>(playerPuppets.getOrDefault(playerId, Collections.emptyList()));
        }

        public boolean createPuppet(UUID playerId, PuppetType type, String name, ServerLevel level) {
            List<PuppetData> puppets = playerPuppets.computeIfAbsent(playerId, k -> new ArrayList<>());
            if (puppets.size() >= MAX_PUPPETS) return false;

            PuppetData puppet = new PuppetData(type, name);
            puppets.add(puppet);
            return true;
        }

        public boolean summonPuppet(UUID playerId, int slotIndex, ServerPlayer player, Level level) {
            List<PuppetData> puppets = playerPuppets.get(playerId);
            if (puppets == null || slotIndex < 0 || slotIndex >= puppets.size()) return false;

            PuppetData puppet = puppets.get(slotIndex);
            if (puppet.entityId != null) return false; // Already summoned

            // Create entity
            PuppetEntity entity = new PuppetEntity(GWEntities.PUPPET.get(), level, puppet.type, playerId);
            entity.moveTo(player.getX() + 1, player.getY(), player.getZ() + 1, player.getYRot(), 0);
            entity.setCreatorId(playerId);
            entity.setHealth(puppet.health);
            entity.setAwake(true);
            level.addFreshEntity(entity);

            puppet.entityId = entity.getUUID();
            activePuppetSlot.put(playerId, slotIndex);
            return true;
        }

        public void dismissPuppet(UUID playerId, ServerLevel level) {
            Integer slot = activePuppetSlot.get(playerId);
            if (slot == null) return;

            List<PuppetData> puppets = playerPuppets.get(playerId);
            if (puppets == null || slot >= puppets.size()) return;

            PuppetData puppet = puppets.get(slot);
            if (puppet.entityId != null) {
                Entity entity = level.getEntity(puppet.entityId);
                if (entity instanceof PuppetEntity pe) {
                    puppet.health = (int) pe.getHealth();
                    pe.discard();
                }
                puppet.entityId = null;
            }
            activePuppetSlot.remove(playerId);
        }

        public void transferConsciousness(UUID playerId, int fromSlot, int toSlot, ServerLevel level) {
            // Advanced: Transfer consciousness between puppets (Touko's ability)
            dismissPuppet(playerId, level);
            summonPuppet(playerId, toSlot, getPlayer(playerId, level), level);
        }

        private ServerPlayer getPlayer(UUID id, ServerLevel level) {
            return level.getServer().getPlayerList().getPlayer(id);
        }

        public void tick() {
            // Update puppet entities
            for (Map.Entry<UUID, Integer> entry : activePuppetSlot.entrySet()) {
                UUID playerId = entry.getKey();
                int slot = entry.getValue();
                List<PuppetData> puppets = playerPuppets.get(playerId);
                if (puppets == null || slot >= puppets.size()) continue;

                PuppetData puppet = puppets.get(slot);
                if (puppet.entityId != null) {
                    // Entity exists, sync health
                }
            }
        }

        public CompoundTag serialize(HolderLookup.Provider provider) {
            CompoundTag tag = new CompoundTag();
            for (Map.Entry<UUID, List<PuppetData>> entry : playerPuppets.entrySet()) {
                CompoundTag listTag = new CompoundTag();
                for (int i = 0; i < entry.getValue().size(); i++) {
                    PuppetData p = entry.getValue().get(i);
                    CompoundTag pTag = new CompoundTag();
                    pTag.putInt("type", p.type.id);
                    pTag.putString("name", p.name);
                    pTag.putInt("health", p.health);
                    pTag.putInt("maxHealth", p.maxHealth);
                    pTag.putInt("damage", p.damage);
                    pTag.putInt("loyalty", p.loyalty);
                    pTag.putInt("experience", p.experience);
                    pTag.putInt("level", p.level);
                    if (p.entityId != null) pTag.putUUID("entityId", p.entityId);
                    CompoundTag upgradesTag = new CompoundTag();
                    for (Map.Entry<String, Integer> up : p.upgrades.entrySet()) {
                        upgradesTag.putInt(up.getKey(), up.getValue());
                    }
                    pTag.put("upgrades", upgradesTag);
                    listTag.put("puppet_" + i, pTag);
                }
                tag.put(entry.getKey().toString(), listTag);
            }
            CompoundTag activeTag = new CompoundTag();
            for (Map.Entry<UUID, Integer> entry : activePuppetSlot.entrySet()) {
                activeTag.putInt(entry.getKey().toString(), entry.getValue());
            }
            tag.put("activeSlots", activeTag);
            return tag;
        }

        public void deserialize(HolderLookup.Provider provider, CompoundTag tag) {
            playerPuppets.clear();
            activePuppetSlot.clear();

            for (String uuidStr : tag.getAllKeys()) {
                if (uuidStr.equals("activeSlots")) continue;
                try {
                    UUID playerId = UUID.fromString(uuidStr);
                    CompoundTag listTag = tag.getCompound(uuidStr);
                    List<PuppetData> list = new ArrayList<>();
                    for (String key : listTag.getAllKeys()) {
                        CompoundTag pTag = listTag.getCompound(key);
                        PuppetType type = PuppetType.byId(pTag.getInt("type"));
                        PuppetData p = new PuppetData(type, pTag.getString("name"));
                        p.health = pTag.getInt("health");
                        p.maxHealth = pTag.getInt("maxHealth");
                        p.damage = pTag.getInt("damage");
                        p.loyalty = pTag.getInt("loyalty");
                        p.experience = pTag.getInt("experience");
                        p.level = pTag.getInt("level");
                        if (pTag.hasUUID("entityId")) p.entityId = pTag.getUUID("entityId");
                        if (pTag.contains("upgrades")) {
                            CompoundTag upTag = pTag.getCompound("upgrades");
                            for (String upKey : upTag.getAllKeys()) {
                                p.upgrades.put(upKey, upTag.getInt(upKey));
                            }
                        }
                        list.add(p);
                    }
                    playerPuppets.put(playerId, list);
                } catch (Exception ignored) {}
            }

            if (tag.contains("activeSlots")) {
                CompoundTag activeTag = tag.getCompound("activeSlots");
                for (String uuidStr : activeTag.getAllKeys()) {
                    try {
                        activePuppetSlot.put(UUID.fromString(uuidStr), activeTag.getInt(uuidStr));
                    } catch (Exception ignored) {}
                }
            }
        }
    }
}