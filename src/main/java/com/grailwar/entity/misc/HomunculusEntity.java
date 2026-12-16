package com.grailwar.entity.misc;

import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Optional;
import java.util.UUID;

/**
 * Homunculus - an artificial familiar created through alchemy.
 * Small humanoid constructs that can perform simple tasks: carrying items, crafting, gathering.
 * Loyal to their creator and can be upgraded with different "programs".
 */
public class HomunculusEntity extends PathfinderMob {
    public enum Program {
        NONE(0, "None", "No special function"),
        CARRIER(1, "Carrier", "Carries items in inventory"),
        GATHERER(2, "Gatherer", "Collects resources"),
        CRAFTER(3, "Crafter", "Assists with crafting"),
        SCOUT(4, "Scout", "Explores and reports"),
        GUARDIAN(5, "Guardian", "Defends master");

        public final int id;
        public final String name;
        public final String description;

        Program(int id, String name, String description) {
            this.id = id;
            this.name = name;
            this.description = description;
        }

        public static Program byId(int id) {
            for (Program p : values()) if (p.id == id) return p;
            return NONE;
        }
    }

    private static final EntityDataAccessor<Integer> DATA_PROGRAM = SynchedEntityData.defineId(HomunculusEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<UUID>> DATA_MASTER = SynchedEntityData.defineId(HomunculusEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> DATA_INVENTORY_SLOT = SynchedEntityData.defineId(HomunculusEntity.class, EntityDataSerializers.INT);

    private static final int INVENTORY_SIZE = 9;
    private final ItemStack[] inventory = new ItemStack[INVENTORY_SIZE];

    private int masterCheckTimer;
    private int taskTimer;

    public HomunculusEntity(EntityType<? extends HomunculusEntity> type, Level level) {
        super(type, level);
        this.xpReward = 10;
        for (int i = 0; i < INVENTORY_SIZE; i++) inventory[i] = ItemStack.EMPTY;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 25)
                .add(Attributes.ATTACK_DAMAGE, 4)
                .add(Attributes.ARMOR, 3)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new RandomStrollGoal(this, 0.8));
        goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 16f));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_PROGRAM, 0);
        builder.define(DATA_MASTER, Optional.empty());
        builder.define(DATA_INVENTORY_SLOT, 0);
    }

    public Program getProgram() {
        return Program.byId(entityData.get(DATA_PROGRAM));
    }

    public void setProgram(Program program) {
        entityData.set(DATA_PROGRAM, program.id);
    }

    @Nullable
    public UUID getMasterUUID() {
        return entityData.get(DATA_MASTER).orElse(null);
    }

    public void setMasterUUID(@Nullable UUID uuid) {
        entityData.set(DATA_MASTER, Optional.ofNullable(uuid));
    }

    public ItemStack getItem(int slot) {
        if (slot >= 0 && slot < INVENTORY_SIZE) return inventory[slot];
        return ItemStack.EMPTY;
    }

    public void setItem(int slot, ItemStack stack) {
        if (slot >= 0 && slot < INVENTORY_SIZE) inventory[slot] = stack;
        entityData.set(DATA_INVENTORY_SLOT, slot);
    }

    @Override
    public void tick() {
        super.tick();

        if (level().isClientSide) return;

        // Program behavior
        if (taskTimer++ >= 100) {
            taskTimer = 0;
            executeProgram();
        }

        // Master validation
        if (masterCheckTimer++ >= 100) {
            masterCheckTimer = 0;
            UUID masterId = getMasterUUID();
            if (masterId != null && level() instanceof ServerLevel serverLevel) {
                if (serverLevel.getEntity(masterId) == null) {
                    discard();
                }
            }
        }
    }

    private void executeProgram() {
        switch (getProgram()) {
            case GATHERER -> gatherResources();
            case CARRIER -> followMaster();
            case SCOUT -> scoutArea();
            case GUARDIAN -> guardMaster();
            default -> {}
        }
    }

    private void gatherResources() {
        // Look for items on ground nearby
        for (var item : level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                getBoundingBox().inflate(16), e -> !e.getItem().isEmpty())) {
            if (distanceToSqr(item) < 4) {
                ItemStack stack = item.getItem().copy();
                if (addToInventory(stack)) {
                    item.discard();
                }
            }
        }
    }

    private void followMaster() {
        UUID masterId = getMasterUUID();
        if (masterId != null && level() instanceof ServerLevel serverLevel) {
            var master = serverLevel.getEntity(masterId);
            if (master != null && distanceTo(master) > 4) {
                getNavigation().moveTo(master, 1.0);
            }
        }
    }

    private void scoutArea() {
        // Random movement for scouting
        if (getNavigation().isDone()) {
            int x = (int) (getX() + random.nextInt(20) - 10);
            int z = (int) (getZ() + random.nextInt(20) - 10);
            int y = level().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            getNavigation().moveTo(x, y, z, 1.0);
        }
    }

    private void guardMaster() {
        UUID masterId = getMasterUUID();
        if (masterId != null && level() instanceof ServerLevel serverLevel) {
            var master = serverLevel.getEntity(masterId);
            if (master instanceof LivingEntity livingMaster) {
                // Attack anything threatening master
                for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class,
                        getBoundingBox().inflate(8), e -> e.isAlive() && e != this && e != livingMaster)) {
                    if (target.getLastHurtByMob() != null && target.getLastHurtByMob() == livingMaster ||
                        livingMaster.getLastHurtByMob() != null && livingMaster.getLastHurtByMob() == target) {
                        setTarget(target);
                        break;
                    }
                }
            }
        }
    }

    private boolean addToInventory(ItemStack stack) {
        for (int i = 0; i < INVENTORY_SIZE; i++) {
            if (inventory[i].isEmpty()) {
                inventory[i] = stack.copy();
                return true;
            } else if (ItemStack.isSameItemSameComponents(inventory[i], stack) &&
                    inventory[i].getCount() + stack.getCount() <= inventory[i].getMaxStackSize()) {
                inventory[i].grow(stack.getCount());
                return true;
            }
        }
        return false;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.isEmpty() && getProgram() == Program.CARRIER) {
            // Give item to homunculus
            if (addToInventory(stack)) {
                stack.shrink(1);
                return InteractionResult.sidedSuccess(level().isClientSide);
            }
        } else if (stack.is(Items.GLASS_BOTTLE) && getProgram() == Program.NONE) {
            // Change program with bottle (simplified)
            setProgram(Program.CARRIER);
            stack.shrink(1);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Program", getProgram().id);
        if (getMasterUUID() != null) tag.putUUID("Master", getMasterUUID());
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        for (ItemStack stack : inventory) {
            CompoundTag stackTag = new CompoundTag();
            if (!stack.isEmpty()) {
                stackTag.putString("Item", BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
                stackTag.putInt("Count", stack.getCount());
                // Save custom data component if present
                if (stack.has(DataComponents.CUSTOM_DATA)) {
                    stackTag.put("Tag", stack.get(DataComponents.CUSTOM_DATA).copyTag());
                }
            }
            list.add(stackTag);
        }
        tag.put("Inventory", list);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setProgram(Program.byId(tag.getInt("Program")));
        if (tag.hasUUID("Master")) setMasterUUID(tag.getUUID("Master"));
        net.minecraft.nbt.ListTag list = tag.getList("Inventory", net.minecraft.nbt.Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(list.size(), INVENTORY_SIZE); i++) {
            CompoundTag stackTag = list.getCompound(i);
            if (stackTag.contains("Item")) {
                var itemOpt = BuiltInRegistries.ITEM.get(ResourceLocation.parse(stackTag.getString("Item")));
                if (itemOpt != null) {
                    ItemStack stack = new ItemStack(itemOpt, stackTag.getInt("Count"));
                    if (stackTag.contains("Tag")) {
                        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(stackTag.getCompound("Tag")));
                    }
                    inventory[i] = stack;
                }
            }
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float damageMultiplier, net.minecraft.world.damagesource.DamageSource damageSource) {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource damageSourceIn) {
        return SoundEvents.SKELETON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.VILLAGER_AMBIENT;
    }
}
