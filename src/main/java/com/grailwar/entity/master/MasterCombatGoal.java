package com.grailwar.entity.master;

import com.grailwar.entity.servant.ServantEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * Goal that handles Master combat behavior - targeting and staying near Servant.
 */
public class MasterCombatGoal extends Goal {
    private final MasterEntity master;

    public MasterCombatGoal(MasterEntity master) {
        this.master = master;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public boolean canUse() {
        return master.isAlive() && !master.level().isClientSide;
    }

    public void tick() {
        // Prioritize protecting the Servant
        ServantEntity servant = master.getServant();
        if (servant != null && servant.isAlive()) {
            LivingEntity servantTarget = servant.getTarget();
            if (servantTarget != null && servantTarget.isAlive() && master.getTarget() != servantTarget) {
                master.setTarget(servantTarget);
            }

            // Stay near servant
            double distToServant = master.distanceToSqr(servant);
            if (distToServant > 16 * 16) {
                master.getNavigation().moveTo(servant, 1.2);
            }
        }

        // If no target, look for threats near servant
        if (master.getTarget() == null || !master.getTarget().isAlive()) {
            if (servant != null) {
                LivingEntity newTarget = findThreatNearServant(servant);
                if (newTarget != null) {
                    master.setTarget(newTarget);
                }
            }
        }
    }

    @Nullable
    private LivingEntity findThreatNearServant(ServantEntity servant) {
        // Simplified - would check for enemies near servant
        return null;
    }
}