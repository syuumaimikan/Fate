package com.grailwar.entity.ai;

import com.grailwar.core.Stance;
import com.grailwar.dialogue.RivalEncounters;
import com.grailwar.entity.servant.ServantEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

import java.util.Comparator;
import java.util.EnumSet;

public final class ServantTargetGoals {

    private abstract static class Base extends TargetGoal {
        protected final ServantEntity servant;
        protected LivingEntity candidate;

        Base(ServantEntity servant) {
            super(servant, false, false);
            this.servant = servant;
            setFlags(EnumSet.of(Goal.Flag.TARGET));
        }

        @Override
        public void start() {
            servant.setTarget(candidate);
            super.start();
        }

        protected boolean combatAllowed() {
            return !servant.isContracted() || servant.stance() != Stance.PASSIVE;
        }
    }

    /** Attacks whoever hurt the master. */
    public static class DefendMaster extends Base {
        private int lastStamp;

        public DefendMaster(ServantEntity s) {
            super(s);
        }

        @Override
        public boolean canUse() {
            if (!servant.isContracted() || !combatAllowed()) return false;
            ServerPlayer m = servant.getOwnerPlayer();
            if (m == null) return false;
            candidate = m.getLastHurtByMob();
            int stamp = m.getLastHurtByMobTimestamp();
            return stamp != lastStamp && candidate != null && candidate.isAlive() && candidate != servant
                    && !servant.isAlliedTo(candidate);
        }

        @Override
        public void start() {
            ServerPlayer m = servant.getOwnerPlayer();
            if (m != null) lastStamp = m.getLastHurtByMobTimestamp();
            super.start();
        }
    }

    /** Attacks what the master attacks. */
    public static class AssistMaster extends Base {
        private int lastStamp;

        public AssistMaster(ServantEntity s) {
            super(s);
        }

        @Override
        public boolean canUse() {
            if (!servant.isContracted() || !combatAllowed()) return false;
            ServerPlayer m = servant.getOwnerPlayer();
            if (m == null) return false;
            candidate = m.getLastHurtMob();
            int stamp = m.getLastHurtMobTimestamp();
            return stamp != lastStamp && candidate != null && candidate.isAlive() && candidate != servant
                    && !servant.isAlliedTo(candidate);
        }

        @Override
        public void start() {
            ServerPlayer m = servant.getOwnerPlayer();
            if (m != null) lastStamp = m.getLastHurtMobTimestamp();
            super.start();
        }
    }

    /** Fights back when attacked. */
    public static class Retaliate extends Base {
        private int lastStamp;

        public Retaliate(ServantEntity s) {
            super(s);
        }

        @Override
        public boolean canUse() {
            if (!combatAllowed()) return false;
            candidate = servant.getLastHurtByMob();
            int stamp = servant.getLastHurtByMobTimestamp();
            if (candidate == null || stamp == lastStamp || !candidate.isAlive()) return false;
            if (servant.isContracted() && candidate.getUUID().equals(servant.getOwnerUUID())) return false;
            return !servant.isAlliedTo(candidate);
        }

        @Override
        public void start() {
            lastStamp = servant.getLastHurtByMobTimestamp();
            super.start();
        }
    }

    /** Aggressive stance: hunts monsters near the master. */
    public static class HuntHostiles extends Base {
        public HuntHostiles(ServantEntity s) {
            super(s);
        }

        @Override
        public boolean canUse() {
            if (!servant.isContracted() || servant.stance() != Stance.AGGRESSIVE) return false;
            if (servant.getTarget() != null || servant.tickCount % 10 != 0) return false;
            candidate = servant.level().getEntitiesOfClass(LivingEntity.class, servant.getBoundingBox().inflate(20, 8, 20),
                            e -> (e instanceof Enemy || (e instanceof ServantEntity s && s.isRogue())) && e.isAlive() && servant.hasLineOfSight(e))
                    .stream().min(Comparator.comparingDouble(servant::distanceToSqr)).orElse(null);
            return candidate != null;
        }
    }

    /** Rogue servants hunt players and contracted servants. */
    public static class RogueHunt extends Base {
        private final TargetingConditions cond = TargetingConditions.forCombat().range(32);
        private long nextSearch;

        public RogueHunt(ServantEntity s) {
            super(s);
        }

        @Override
        public boolean canUse() {
            long time = servant.level().getGameTime();
            if (!servant.isRogue() || servant.getTarget() != null || time < nextSearch) return false;
            nextSearch = time + 10;
            candidate = servant.level().getEntitiesOfClass(ServantEntity.class, servant.getBoundingBox().inflate(18),
                            other -> other.isAlive() && other.isRogue() && servant.hasLineOfSight(other)
                                    && RivalEncounters.duelAsRogues(servant.servantType(), other.servantType()))
                    .stream().min(Comparator.comparingDouble(servant::distanceToSqr)).orElse(null);
            if (candidate != null) return true;
            Player p = servant.level().getNearestPlayer(cond, servant);
            LivingEntity best = p;
            for (ServantEntity s : servant.level().getEntitiesOfClass(ServantEntity.class, servant.getBoundingBox().inflate(28), s -> s.isContracted() && s.isAlive())) {
                if (best == null || servant.distanceToSqr(s) < servant.distanceToSqr(best)) best = s;
            }
            candidate = best;
            return candidate != null && servant.isHostileTo(candidate);
        }
    }

    @SuppressWarnings("unused")
    private static boolean isMob(LivingEntity e) {
        return e instanceof Mob;
    }

    private ServantTargetGoals() {}
}
