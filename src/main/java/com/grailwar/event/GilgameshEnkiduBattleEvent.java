package com.grailwar.event;

import com.grailwar.entity.servant.GilgameshEntity;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.entity.servant.fake.EnkiduEntity;
import com.grailwar.registry.GWEntities;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.SpellVisuals;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** A leyline echo at the Snowfield impact site. Its actors and attacks are visual only. */
public final class GilgameshEnkiduBattleEvent {
    private static final int CRIMSON = 0xFFFF304D;
    private static final int GOLD = 0xFFFFD348;
    private static final int IVORY = 0xFFFFF4CC;
    private static final int CLAY = 0xFFC99458;
    private static final int FINISH_TICK = 180;
    private static final Map<ServerLevel, GilgameshEnkiduBattleEvent> ACTIVE = new HashMap<>();

    private final ServerLevel level;
    private final GilgameshEntity gilgamesh;
    private final EnkiduEntity enkidu;
    private final Vec3 impact;
    private final Vec3 axis;
    private int age;

    private GilgameshEnkiduBattleEvent(ServerLevel level, GilgameshEntity gilgamesh, EnkiduEntity enkidu, Vec3 impact, Vec3 axis) {
        this.level = level;
        this.gilgamesh = gilgamesh;
        this.enkidu = enkidu;
        this.impact = impact;
        this.axis = axis;
    }

    public static boolean start(ServerLevel level, BlockPos center, Direction viewingDirection) {
        if (ACTIVE.containsKey(level)) return false;
        Direction across = viewingDirection.getClockWise();
        Vec3 left = Vec3.atBottomCenterOf(center.relative(across.getOpposite(), 11));
        Vec3 right = Vec3.atBottomCenterOf(center.relative(across, 11));
        if (!level.isPositionEntityTicking(BlockPos.containing(left))
                || !level.isPositionEntityTicking(BlockPos.containing(right))) return false;

        GilgameshEntity gilgamesh = GWEntities.GILGAMESH.get().create(level);
        EnkiduEntity enkidu = GWEntities.ENKIDU.get().create(level);
        if (gilgamesh == null || enkidu == null) return false;
        prepare(gilgamesh, left, across);
        prepare(enkidu, right, across.getOpposite());
        if (!level.noCollision(gilgamesh) || !level.noCollision(enkidu)) return false;
        if (!level.addFreshEntity(gilgamesh)) return false;
        if (!level.addFreshEntity(enkidu)) {
            gilgamesh.discard();
            return false;
        }

        var scene = new GilgameshEnkiduBattleEvent(level, gilgamesh, enkidu,
                Vec3.atBottomCenterOf(center).add(0, 1.4, 0), Vec3.atLowerCornerOf(across.getNormal()));
        ACTIVE.put(level, scene);
        scene.announce("begin");
        scene.sound(scene.impact, GWSounds.CHIME_ECHO.get(), 1.3f);
        return true;
    }

    private static void prepare(ServantEntity actor, Vec3 position, Direction facing) {
        float yaw = facing.toYRot();
        actor.moveTo(position.x, position.y, position.z, yaw, 0);
        actor.setYHeadRot(yaw);
        actor.setYBodyRot(yaw);
        actor.prepareSceneActor();
    }

    public static void tick(ServerLevel level) {
        var scene = ACTIVE.get(level);
        if (scene == null) return;
        if (!scene.gilgamesh.isAlive() || !scene.enkidu.isAlive()
                || !level.isPositionEntityTicking(scene.gilgamesh.blockPosition())
                || !level.isPositionEntityTicking(scene.enkidu.blockPosition())
                || scene.age == FINISH_TICK) {
            stop(level);
            return;
        }
        scene.play(++scene.age);
    }

    public static void stop(ServerLevel level) {
        var scene = ACTIVE.remove(level);
        if (scene != null) {
            scene.gilgamesh.discard();
            scene.enkidu.discard();
        }
    }

    private void play(int tick) {
        Vec3 fromGilgamesh = gilgamesh.position().add(0, 1.4, 0);
        Vec3 fromEnkidu = enkidu.position().add(0, 1.4, 0);
        switch (tick) {
            case 7 -> SpellVisuals.enumaRoots(level, enkidu.position(), axis.scale(-1), 57);
            case 16, 26, 40, 50 -> {
                Vec3 spread = axis.cross(new Vec3(0, 1, 0)).scale((tick - 34) * 0.19);
                Vec3 gate = fromGilgamesh.add(spread).add(0, 1.1, 0).subtract(axis.scale(1.1));
                Vec3 canopy = fromGilgamesh.subtract(axis.scale(5)).add(0, 5.6, 0);
                Vec3 bank = fromEnkidu.subtract(axis.scale(2)).add(0, 0.6, 0);
                Vfx.of(VfxKind.VAULT_STORM, canopy).dir(bank.subtract(canopy)).a(9.6f).b(108)
                        .colors(0xFFED9D30, IVORY).life(23).send(level);
                Vfx.of(VfxKind.VAULT_STORM, bank.add(0, -1.1, 0)).dir(canopy.subtract(bank).scale(0.88)).a(7.4f).b(90)
                        .colors(0xFFDAD250, 0xFFF2FFE0).life(23).send(level);
                Vec3 right = axis.cross(new Vec3(0, 1, 0));
                for (int col = -2; col <= 2; col++) {
                    Vec3 ring = gate.add(right.scale(col * 1.62)).add(0, 0.85 + Math.abs(col) * 0.62, 0);
                    Vfx.circle(level, ring, bank.subtract(ring), 0.62f + Math.abs(col) * 0.09f, GOLD, 15, Vfx.TEX_GATE, 1.8f);
                    if (col % 2 == 0) spike(bank.add(right.scale(col * 1.7)).add(0, -2.1, 0), canopy.subtract(bank), 7, 20);
                }
                Vec3 sparks = impact.add(0, 2.45 + (tick % 3), 0);
                Vfx.burst(level, sparks, Vfx.P_EMBER, 58, 0.70f, 0.075f, GOLD, 16);
                Vfx.flare(level, sparks, tick == 50 ? 2.1f : 0.7f, IVORY, 7);
                sound(gate, GWSounds.GATE_FIRE.get(), 0.8f);
                sound(fromEnkidu, GWSounds.EARTH.get(), 0.8f);
            }
            case 60 -> {
                gilgamesh.poseForSnowfieldClash();
                enkidu.poseForSnowfieldClash();
                announce("charge");
                sound(impact, GWSounds.ENUMA_PRESSURE.get(), 2.3f);
                SpellVisuals.drawEa(gilgamesh, 13);
                Vfx.of(VfxKind.GATHER, fromGilgamesh).a(7).b(3).colors(CRIMSON, GOLD).life(37).send(level);
                SpellVisuals.enumaRoots(level, enkidu.position(), axis.scale(-1), 42);
            }
            case 98 -> {
                Vec3 beam = impact.subtract(fromGilgamesh);
                Vfx.of(VfxKind.BEAM, fromGilgamesh).dir(beam).a(1.65f).b(2)
                        .colors(CRIMSON, 0xFFFFCCD1).life(25).variant(1).send(level);
                SpellVisuals.enumaLance(level, fromEnkidu, impact, 5, 24);
                Vfx.flare(level, impact, 1.1f, IVORY, 15);
            }
            case 120 -> {
                sound(impact, GWSounds.ENUMA_COLLISION.get(), 3.5f);
                Vfx.flash(level, impact, 0.45f, 70, IVORY, 7);
                Vfx.shake(level, impact, 0.9f, 70, 19);
                SpellVisuals.enumaImpact(level, impact, impact.y - 1.4);
                Vfx.of(VfxKind.GROUND_CRACK, impact.add(0, -1.4, 0)).a(8).color(CLAY).life(55).send(level);
            }
            case 151 -> announce("aftermath");
            default -> {}
        }
    }

    private void spike(Vec3 start, Vec3 direction, float length, int life) {
        Vfx.of(VfxKind.SPIKE, start).dir(direction).a(0.76f).b(length).c(4)
                .colors(CLAY, GOLD).life(life).send(level);
    }

    private void sound(Vec3 at, SoundEvent sound, float volume) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.BLOCKS, volume, 1f);
    }

    private void announce(String stage) {
        for (var player : level.players()) {
            if (player.distanceToSqr(impact) < 72 * 72) {
                player.displayClientMessage(Component.translatable("grailwar.snowfield." + stage), true);
            }
        }
    }
}
