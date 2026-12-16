package com.grailwar.entity.servant;

import com.grailwar.core.ServantType;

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
    public record Clash(int releaseTick, float reach, int color, boolean guard) {}

    private Clash clash;
    private ServantType counterOpponent;
    int cooldown;
    String cooldownKey;
    boolean rooted;
    boolean cinematic;
    boolean faceTarget = true;
    boolean noGravity;
    boolean needsTarget;
    boolean canPlayWhileMoving;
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

    public ServantAction clash(int releaseTick, float reach, int color) {
        clash = new Clash(releaseTick, reach, color, false);
        return this;
    }

    public ServantAction clashGuard(int releaseTick, int color) {
        clash = new Clash(releaseTick, 0, color, true);
        return this;
    }

    @Nullable
    public Clash clash() {
        return clash;
    }

    public ServantAction counterAgainst(ServantType opponent) {
        counterOpponent = opponent;
        return this;
    }

    public boolean canCounter(ServantType opponent) {
        return counterOpponent == null || counterOpponent == opponent;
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

    /** Allows this action to play on the upper body controller while the servant is moving. */
    public ServantAction canPlayWhileMoving() {
        canPlayWhileMoving = true;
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
