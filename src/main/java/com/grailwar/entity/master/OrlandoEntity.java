package com.grailwar.entity.master;

import com.grailwar.core.ServantType;
import net.minecraft.world.entity.Mob;
import com.grailwar.entity.master.MasterAction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Orlando Reeve - Master of Archer (Gilgamesh) in Fate/strange Fake.
 * Police magecraft, spiritual surgery, modern magecraft.
 */
public class OrlandoEntity extends MasterEntity {
    public OrlandoEntity(EntityType<? extends MasterEntity> type, Level level) {
        super(type, level);
    }

    public String getMasterName() { return "Orlando Reeve"; }

    public ServantType getPreferredServant() { return ServantType.GILGAMESH; }

    public static AttributeSupplier.Builder createMasterAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 45)
                .add(Attributes.ATTACK_DAMAGE, 8)
                .add(Attributes.ARMOR, 5)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.FOLLOW_RANGE, 40);
    }

    protected void serverTick() {}

    @Nullable
    protected MasterAction chooseAction(LivingEntity target, double dist) { return null; }

    public float attackDamage() { return 8.0f; }
}