package com.grailwar.entity.master;

import com.grailwar.entity.ai.ServantActionGoal;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/**
 * Goal that drives the Master's action state machine.
 */
public class MasterActionGoal extends Goal {
    private final MasterEntity master;

    public MasterActionGoal(MasterEntity master) {
        this.master = master;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    public boolean canUse() {
        return master.isAlive() && !master.level().isClientSide;
    }

    public boolean canContinueToUse() {
        return canUse();
    }

    public void tick() {
        if (master.current != null) return;

        LivingEntity target = master.getTarget();
        if (target == null || !target.isAlive()) return;

        double dist = master.distanceToSqr(target);
        MasterAction action = master.selectAction(target, Math.sqrt(dist));
        if (action != null) {
            master.startAction(action, target);
        }
    }
}