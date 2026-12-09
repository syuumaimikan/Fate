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
 * Ryuunosuke Uryuu - Master of Caster (Gilles) in Fate/Zero.
 * No magecraft, serial killer, uses Caster's book.
 */
public class UryuuEntity extends MasterEntity {
    public UryuuEntity(EntityType<? extends MasterEntity> type, Level level) {
        super(type, level);
    }

    public String getMasterName() { return "Ryuunosuke Uryuu"; }

    public ServantType getPreferredServant() { return ServantType.GILLES; }

    public static AttributeSupplier.Builder createMasterAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 45)
                .add(Attributes.ATTACK_DAMAGE, 6)
                .add(Attributes.ARMOR, 3)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    protected void serverTick() {}

    @Nullable
    protected MasterAction chooseAction(LivingEntity target, double dist) { return null; }

    public float attackDamage() { return 6.0f; }
}