package com.grailwar.entity.ai;

import com.grailwar.entity.misc.EnforcerEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import java.util.EnumSet;

/**
 * Goal for Enforcers to cast spells during combat.
 */
public class EnforcerSpellGoal extends Goal {
    private final EnforcerEntity enforcer;
    private int castCooldown;

    public EnforcerSpellGoal(EnforcerEntity enforcer) {
        this.enforcer = enforcer;
        setFlags(EnumSet.of(Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (enforcer.getSealTarget() == null || enforcer.isCasting()) return false;
        LivingEntity target = enforcer.getSealTarget();
        double dist = enforcer.distanceTo(target);
        return dist < 24 && enforcer.hasLineOfSight(target) && castCooldown <= 0;
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void start() {
        castCooldown = 40 + enforcer.getRandom().nextInt(40);
    }

    @Override
    public void stop() {
        enforcer.setState(EnforcerEntity.STATE_CASTING, false);
    }

    @Override
    public void tick() {
        if (enforcer.getSealTarget() == null) return;
        LivingEntity target = enforcer.getSealTarget();
        enforcer.getLookControl().setLookAt(target, 30, 30);
        double dist = enforcer.distanceTo(target);
        if (enforcer.castCd <= 0 && dist < 24 && enforcer.hasLineOfSight(target)) {
            // The actual casting is handled in EnforcerEntity.tick()
        }
    }
}
