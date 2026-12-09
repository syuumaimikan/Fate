package com.grailwar.entity.ai;

import com.grailwar.core.Stance;
import com.grailwar.entity.servant.ServantEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** Chases/kites the target and asks the servant for its next move. */
public class ServantCombatGoal extends Goal {
    private final ServantEntity servant;
    private int repath;
    private int strafeDir = 1;
    private int strafeTimer;

    public ServantCombatGoal(ServantEntity servant) {
        this.servant = servant;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity t = servant.getTarget();
        if (t == null || !t.isAlive() || servant.isPossessed()) return false;
        if (servant.isContracted() && servant.stance() == Stance.PASSIVE) return false;
        return servant.isHostileTo(t);
    }

    @Override
    public boolean canContinueToUse() {
        return canUse() && servant.distanceToSqr(servant.getTarget()) < 64 * 64;
    }

    @Override
    public void stop() {
        servant.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity t = servant.getTarget();
        if (t == null) return;
        servant.getLookControl().setLookAt(t, 40f, 40f);
        double dist = servant.distanceTo(t) - t.getBbWidth() * 0.5;
        if (servant.currentAction() == null) {
            var a = servant.selectAction(t, dist);
            if (a != null) {
                servant.startAction(a, t);
                return;
            }
        }
        boolean hold = servant.isContracted() && servant.stance() == Stance.HOLD;
        double pref = servant.preferredRange();
        if (servant.isRanged()) {
            if (dist < pref * 0.5 && !hold) {
                Vec3 away = servant.position().subtract(t.position()).normalize().scale(6);
                servant.getNavigation().moveTo(servant.getX() + away.x, servant.getY(), servant.getZ() + away.z, 1.4);
            } else if (dist > pref * 1.25 && !hold) {
                if (--repath <= 0) {
                    repath = 8;
                    servant.getNavigation().moveTo(t, 1.2);
                }
            } else {
                servant.getNavigation().stop();
                if (--strafeTimer <= 0) {
                    strafeTimer = 30 + servant.getRandom().nextInt(40);
                    strafeDir = -strafeDir;
                }
                if (!hold) servant.getMoveControl().strafe(0, strafeDir * 0.5f);
            }
        } else {
            if (dist > pref && !hold) {
                if (--repath <= 0) {
                    repath = 5;
                    servant.getNavigation().moveTo(t, dist > 6 ? 1.45 : 1.15);
                }
            } else {
                servant.getNavigation().stop();
            }
        }
    }
}
