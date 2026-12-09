package com.grailwar.entity.master;

import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Master equivalent of ServantAction - defines a timed action with tick callbacks.
 */
public class MasterAction {
    public final String name;
    public final int duration;
    public boolean rooted;
    public boolean faceTarget;
    public boolean noGravity;
    public int cooldown;
    public String cooldownKey;
    public BiConsumer<Integer, LivingEntity> tick = (t, tg) -> {};
    public Runnable onEnd = () -> {};

    private final List<BiConsumer<Integer, LivingEntity>> tickCallbacks = new ArrayList<>();

    public MasterAction(String name, int duration) {
        this.name = name;
        this.duration = duration;
    }

    public MasterAction rooted() { this.rooted = true; return this; }
    public MasterAction freeFacing() { this.faceTarget = false; return this; }
    public MasterAction faceTarget() { this.faceTarget = true; return this; }
    public MasterAction noGravity() { this.noGravity = true; return this; }
    public MasterAction cooldown(int ticks) { this.cooldown = ticks; return this; }
    public MasterAction cooldownKey(String key) { this.cooldownKey = key; return this; }

    public MasterAction onTick(BiConsumer<Integer, LivingEntity> cb) {
        tickCallbacks.add(cb);
        // Chain the callbacks
        BiConsumer<Integer, LivingEntity> prev = this.tick;
        this.tick = (t, tg) -> {
            prev.accept(t, tg);
            cb.accept(t, tg);
        };
        return this;
    }

    public MasterAction onEnd(Runnable r) {
        Runnable prev = this.onEnd;
        this.onEnd = () -> {
            prev.run();
            r.run();
        };
        return this;
    }
}