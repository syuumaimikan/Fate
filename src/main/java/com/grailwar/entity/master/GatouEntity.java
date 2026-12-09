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
 * Gatou Monji - Master of Berserker (Archer) in Fate/Extra.
 * Code casts, Buddhist magecraft.
 */
public class GatouEntity extends MasterEntity {
    public GatouEntity(EntityType<? extends MasterEntity> type, Level level) {
        super(type, level);
    }

    public String getMasterName() { return "Gatou Monji"; }

    public ServantType getPreferredServant() { return ServantType.EMIYA; }

    public static AttributeSupplier.Builder createMasterAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 50)
                .add(Attributes.ATTACK_DAMAGE, 8)
                .add(Attributes.ARMOR, 5)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.FOLLOW_RANGE, 40);
    }

    protected void serverTick() {}

    @Nullable
    protected MasterAction chooseAction(LivingEntity target, double dist) { return null; }

    public float attackDamage() { return 8.0f; }
}