package com.grailwar.entity.master;

import com.grailwar.entity.servant.ServantEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;

import java.util.EnumSet;

/**
 * Goal that makes the Master follow their contracted Servant.
 */
public class FollowServantGoal extends Goal {
    private final MasterEntity master;

    public FollowServantGoal(MasterEntity master) {
        this.master = master;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public boolean canUse() {
        if (!master.isAlive() || master.level().isClientSide) return false;
        ServantEntity servant = master.getServant();
        return servant != null && servant.isAlive() && master.distanceToSqr(servant) > 10 * 10;
    }

    public void tick() {
        ServantEntity servant = master.getServant();
        if (servant != null && servant.isAlive()) {
            master.getNavigation().moveTo(servant, 1.1);
        }
    }
}