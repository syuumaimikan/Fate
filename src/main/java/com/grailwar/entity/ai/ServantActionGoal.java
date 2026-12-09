package com.grailwar.entity.ai;

import com.grailwar.entity.servant.ServantEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/** Blocks all movement goals while an action is running (the action itself drives motion). */
public class ServantActionGoal extends Goal {
    private final ServantEntity servant;

    public ServantActionGoal(ServantEntity servant) {
        this.servant = servant;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        return servant.currentAction() != null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }
}
