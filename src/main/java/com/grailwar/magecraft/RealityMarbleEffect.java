package com.grailwar.magecraft;

/**
 * Interface for Reality Marble effects that trigger on deploy, tick, and end.
 */
public interface RealityMarbleEffect {
    void onDeploy(RealityMarbleInstance instance);
    void onTick(RealityMarbleInstance instance);
    void onEnd(RealityMarbleInstance instance);
}