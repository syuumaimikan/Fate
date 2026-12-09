package com.grailwar.entity.ai;

import com.grailwar.entity.servant.ServantEntity;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;

public class RogueStrollGoal extends WaterAvoidingRandomStrollGoal {
    private final ServantEntity servant;

    public RogueStrollGoal(ServantEntity servant) {
        super(servant, 0.8);
        this.servant = servant;
    }

    @Override
    public boolean canUse() {
        return !servant.isContracted() && super.canUse();
    }
}
