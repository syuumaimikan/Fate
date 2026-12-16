package com.grailwar.entity.servant;

import com.grailwar.core.ServantType;
import com.grailwar.entity.servant.ServantAction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/**
 * Generic servant entity for ServantTypes without custom implementations.
 * Uses the base procedural AI, animations, and combat behavior.
 */
public class GenericServantEntity extends ServantEntity {

    public GenericServantEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        throw new IllegalStateException("servantType() must be overridden by concrete subclass");
    }

    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        // Default AI: use base combat logic
        return null;
    }

    @Override
    protected ServantAction noblePhantasm(@Nullable LivingEntity target) {
        // No NP by default - subclasses can override
        return null;
    }

    @Override
    protected float npManaCost() {
        return 100;
    }
}
