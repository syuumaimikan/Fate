package com.grailwar.entity.servant;

import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationController;

/**
 * Plays the walk and the run at the pace at which the ground actually goes by, and backwards when the Servant gives
 * ground while facing the foe, so that feet push off the floor instead of sliding over it.
 */
final class GaitController extends AnimationController<ServantEntity> {
    /** Blocks the body covers in one stride of each gait, as tools/gen_motion.py draws them. */
    private static final double WALK_STRIDE = 1.0, RUN_STRIDE = 2.7;

    private double phase, last = -1;

    GaitController(ServantEntity servant, AnimationStateHandler<ServantEntity> handler) {
        super(servant, "movement", 0, handler);
    }

    @Override
    protected double adjustTick(double tick) {
        if (shouldResetTick) {
            phase = 0;
            last = tick;
            return super.adjustTick(tick);
        }
        double length = currentAnimation == null ? 0 : currentAnimation.animation().length();
        if (last >= 0 && tick > last) {
            phase += (tick - last) * pace(length);
            if (length > 0) phase = ((phase % length) + length) % length;
        }
        last = tick;
        return phase;
    }

    private double pace(double length) {
        if (currentAnimation == null) return 1;
        String name = currentAnimation.animation().name();
        boolean run = "run".equals(name);
        if (!run && !"walk".equals(name)) return 1;
        double speed = animatable.groundSpeed / Math.max(0.5, animatable.servantType().modelScale());
        double rate = speed / (run ? RUN_STRIDE : WALK_STRIDE) * length;
        rate = run ? Mth.clamp(rate, 0.8, 1.6) : Mth.clamp(rate, 0.6, 1.75);
        return animatable.backpedals ? -rate : rate;
    }
}
