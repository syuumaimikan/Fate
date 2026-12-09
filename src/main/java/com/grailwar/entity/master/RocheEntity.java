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
 * Roche Frain Yggdmillennia - Master of Caster (Avicebron) in Fate/Apocrypha.
 * Yggdmillennia magecraft, golemancy.
 */
public class RocheEntity extends MasterEntity {
    public RocheEntity(EntityType<? extends MasterEntity> type, Level level) {
        super(type, level);
    }

    public String getMasterName() { return "Roche Frain Yggdmillennia"; }

    public ServantType getPreferredServant() { return ServantType.MEDEA; }

    public static AttributeSupplier.Builder createMasterAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40)
                .add(Attributes.ATTACK_DAMAGE, 7)
                .add(Attributes.ARMOR, 4)
                .add(Attributes.MOVEMENT_SPEED, 0.26)
                .add(Attributes.FOLLOW_RANGE, 40);
    }

    protected void serverTick() {}

    @Nullable
    protected MasterAction chooseAction(LivingEntity target, double dist) { return null; }

    public float attackDamage() { return 7.0f; }
}