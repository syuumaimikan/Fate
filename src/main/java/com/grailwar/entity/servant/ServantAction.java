package com.grailwar.entity.servant;

import javax.annotation.Nullable;
import net.minecraft.world.entity.LivingEntity;

/**
 * A timed servant move. The server runs {@link #tick} every tick for {@link #duration} ticks while the
 * matching GeckoLib animation (same name) plays on clients, so hit frames line up with the animation.
 */
public final class ServantAction {
    public interface Tick {
        void run(int t, @Nullable LivingEntity target);
    }

    public final String name;
    public final int duration;
    int cooldown;
    String cooldownKey;
    boolean rooted;
    boolean cinematic;
    boolean faceTarget = true;
    boolean noGravity;
    boolean needsTarget;
    Tick tick = (t, tg) -> {};
    Runnable onEnd = () -> {};

    ServantAction(String name, int duration) {
        this.name = name;
        this.duration = duration;
        this.cooldownKey = name;
    }

    public ServantAction cooldown(int ticks) {
        cooldown = ticks;
        return this;
    }

    public ServantAction cooldownKey(String key) {
        cooldownKey = key;
        return this;
    }

    /** Stops pathfinding while the action runs. */
    public ServantAction rooted() {
        rooted = true;
        return this;
    }

    /** Servant is invulnerable while the action runs (Noble Phantasms). */
    public ServantAction cinematic() {
        cinematic = true;
        return this;
    }

    public ServantAction freeFacing() {
        faceTarget = false;
        return this;
    }

    public ServantAction noGravity() {
        noGravity = true;
        return this;
    }

    /** The move does nothing without an enemy to aim at: a Master's order without one is refused. */
    public ServantAction needsTarget() {
        needsTarget = true;
        return this;
    }

    public boolean needsTargetFlag() {
        return needsTarget;
    }

    public boolean isCinematic() {
        return cinematic;
    }

    public ServantAction onTick(Tick t) {
        tick = t;
        return this;
    }

    public ServantAction onEnd(Runnable r) {
        onEnd = r;
        return this;
    }

    public int cooldown() {
        return cooldown;
    }

    public String cooldownKey() {
        return cooldownKey;
    }
}
