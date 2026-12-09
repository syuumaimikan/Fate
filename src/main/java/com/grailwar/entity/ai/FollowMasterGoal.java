package com.grailwar.entity.ai;

import com.grailwar.core.Stance;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** Follows the master, blinking (spirit-form dash) next to them when too far away. */
public class FollowMasterGoal extends Goal {
    private final ServantEntity servant;
    private ServerPlayer master;
    private int repath;

    public FollowMasterGoal(ServantEntity servant) {
        this.servant = servant;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!servant.isContracted() || servant.stance() == Stance.HOLD || servant.isPossessed()) return false;
        master = servant.getOwnerPlayer();
        if (master == null || master.isSpectator()) return false;
        return servant.distanceToSqr(master) > 5.5 * 5.5;
    }

    @Override
    public boolean canContinueToUse() {
        return master != null && master.isAlive() && servant.distanceToSqr(master) > 3 * 3 && servant.stance() != Stance.HOLD
                && (servant.getTarget() == null || servant.distanceToSqr(master) > 20 * 20);
    }

    @Override
    public void stop() {
        servant.getNavigation().stop();
        master = null;
    }

    @Override
    public void tick() {
        if (master == null) return;
        servant.getLookControl().setLookAt(master, 10f, servant.getMaxHeadXRot());
        double d2 = servant.distanceToSqr(master);
        if (d2 > 26 * 26) {
            blinkToMaster();
            return;
        }
        if (--repath <= 0) {
            repath = 10;
            servant.getNavigation().moveTo(master, d2 > 10 * 10 ? 1.5 : 1.05);
        }
    }

    private void blinkToMaster() {
        Vec3 behind = master.position().add(master.getLookAngle().multiply(1, 0, 1).normalize().scale(-2.0));
        for (int i = 0; i < 10; i++) {
            int x = (int) Math.floor(behind.x) + servant.getRandom().nextInt(5) - 2;
            int z = (int) Math.floor(behind.z) + servant.getRandom().nextInt(5) - 2;
            int y = (int) Math.floor(master.getY());
            BlockPos p = new BlockPos(x, y, z);
            if (WalkNodeEvaluator.getPathTypeStatic(servant, p) == PathType.WALKABLE || i == 9) {
                Vec3 from = servant.position();
                Vfx.burst(servant.level(), from.add(0, 1, 0), Vfx.P_GLOW, 20, 0.12f, 0.18f, servant.servantType().color, 20);
                servant.moveTo(x + 0.5, y, z + 0.5, servant.getYRot(), servant.getXRot());
                servant.getNavigation().stop();
                Vfx.of(VfxKind.PILLAR, servant.position()).a(0.5f).b(2.5f).colors(servant.servantType().color, 0xFFFFFFFF).life(14).send(servant.level());
                servant.sound(GWSounds.MATERIALIZE, 0.6f, 1.4f);
                return;
            }
        }
    }
}
