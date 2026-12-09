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
 * Aoko Aozaki - Master in Mahoyo context.
 * Fifth Magic (Magic Blue), Starmine, Flat Snark.
 */
public class AokoMasterEntity extends MasterEntity {
    public AokoMasterEntity(EntityType<? extends MasterEntity> type, Level level) {
        super(type, level);
    }

    public String getMasterName() { return "Aoko Aozaki"; }

    public ServantType getPreferredServant() { return ServantType.AOKO; }

    public static AttributeSupplier.Builder createMasterAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 45)
                .add(Attributes.ATTACK_DAMAGE, 9)
                .add(Attributes.ARMOR, 4)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 40);
    }

    protected void serverTick() {}

    @Nullable
    protected MasterAction chooseAction(LivingEntity target, double dist) { return null; }

    public float attackDamage() { return 9.0f; }
}