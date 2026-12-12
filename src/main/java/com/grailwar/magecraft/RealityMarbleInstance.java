package com.grailwar.magecraft;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.*;

/**
 * Instance of a deployed Reality Marble.
 */
public class RealityMarbleInstance {
    public final RealityMarble marble;
    public final ServerLevel level;
    public final UUID casterId;
    public final Vec3 center;
    public int remainingTicks;
    public final Map<UUID, CompoundTag> affectedEntities = new HashMap<>();

    public RealityMarbleInstance(RealityMarble marble, ServerLevel level, Player caster, Vec3 center) {
        this.marble = marble;
        this.level = level;
        this.casterId = caster.getUUID();
        this.center = center;
        this.remainingTicks = marble.duration;
    }

    public void tick() {
        remainingTicks--;
        for (RealityMarbleEffect effect : marble.effects) {
            effect.onTick(this);
        }
        if (remainingTicks <= 0) {
            end();
        }
    }

    public void end() {
        for (RealityMarbleEffect effect : marble.effects) {
            effect.onEnd(this);
        }
        RealityMarbleManager.get(level).removeInstance(this);
    }

    public boolean isInside(Vec3 pos) {
        return pos.distanceTo(center) <= marble.radius;
    }

    public List<LivingEntity> getAffectedEntities() {
        List<LivingEntity> entities = new ArrayList<>();
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class,
                new net.minecraft.world.phys.AABB(center.x - marble.radius, center.y - marble.radius, center.z - marble.radius,
                                                  center.x + marble.radius, center.y + marble.radius, center.z + marble.radius),
                e -> isInside(e.position()))) {
            entities.add(entity);
        }
        return entities;
    }
}