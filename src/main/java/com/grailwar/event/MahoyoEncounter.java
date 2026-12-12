package com.grailwar.event;

import com.grailwar.block.MahoyoMarkerBlock;
import com.grailwar.entity.misc.MahoyoConstruct;
import com.grailwar.entity.misc.MahoyoConstruct.Form;
import com.grailwar.entity.servant.tsukihime_knk.AokoEntity;
import com.grailwar.registry.GWEntities;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Repeatable local battles. Temporary actors never become part of the saved world. */
public final class MahoyoEncounter {
    public enum Kind { PARK, MIRROR, WORKSHOP }

    private static final Map<ServerLevel, Map<BlockPos, MahoyoEncounter>> ACTIVE = new HashMap<>();
    private static final int SNARK_GREEN = 0xFF73F1B0;
    private static final int ICE_BLUE = 0xFF7BCFF8;
    private static final int RUNE_AMBER = 0xFFFFAC55;
    private static final int IVORY = 0xFFE9F9FA;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private final ServerLevel level;
    private final BlockPos marker;
    private final Direction facing;
    private final UUID initiator;
    private final Kind kind;
    private final ServerBossEvent bar;
    private final List<MahoyoConstruct> actors = new ArrayList<>();
    private int phase;
    private int age;
    private int idleTicks;
    private Vec3 danger;
    private AokoEntity aoko;
    private Vec3 moon;
    private Vec3 ice;

    private MahoyoEncounter(ServerLevel level, BlockPos marker, Direction facing, ServerPlayer initiator, Kind kind) {
        this.level = level;
        this.marker = marker.immutable();
        this.facing = facing;
        this.initiator = initiator.getUUID();
        this.kind = kind;
        bar = new ServerBossEvent(text(switch (kind) {
            case PARK -> "moon_discovery";
            case MIRROR -> "mirror_doll";
            case WORKSHOP -> "dolls";
        }),
                kind == Kind.PARK ? BossEvent.BossBarColor.GREEN : BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
    }

    public static boolean start(ServerLevel level, BlockPos marker, Direction facing, ServerPlayer participant, Kind kind) {
        if (participant.isSpectator() || level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return false;
        var sites = ACTIVE.computeIfAbsent(level, key -> new HashMap<>());
        if (sites.keySet().stream().anyMatch(other -> other.distSqr(marker) < 42 * 42)) return false;
        var encounter = new MahoyoEncounter(level, marker, facing, participant, kind);
        if (!encounter.startPhase()) {
            encounter.cleanUp();
            if (sites.isEmpty()) ACTIVE.remove(level);
            return false;
        }
        sites.put(marker.immutable(), encounter);
        encounter.announce(switch (kind) {
            case PARK -> "park_begin";
            case MIRROR -> "mirror_begin";
            case WORKSHOP -> "workshop_begin";
        });
        return true;
    }

    public static void tick(ServerLevel level) {
        var sites = ACTIVE.get(level);
        if (sites == null) return;
        sites.values().removeIf(encounter -> {
            if (encounter.play()) return false;
            encounter.cleanUp();
            return true;
        });
        if (sites.isEmpty()) ACTIVE.remove(level);
    }

    public static void stop(ServerLevel level) {
        var sites = ACTIVE.remove(level);
        if (sites != null) sites.values().forEach(MahoyoEncounter::cleanUp);
    }

    private boolean startPhase() {
        age = 0;
        danger = null;
        return switch (kind) {
            case PARK -> startParkPhase();
            case MIRROR -> spawn(Form.DOLL, 0, 7) != null;
            case WORKSHOP -> startWorkshopPhase();
        };
    }

    private boolean startParkPhase() {
        aoko = GWEntities.AOKO.get().create(level);
        if (aoko == null) return false;
        Vec3 spot = at(0, 6);
        aoko.moveTo(spot.x, spot.y, spot.z, facing.toYRot(), -25);
        aoko.setYBodyRot(facing.toYRot());
        aoko.setYHeadRot(facing.toYRot());
        aoko.prepareSceneActor();
        if (!level.noCollision(aoko) || !level.addFreshEntity(aoko)) return false;
        moon = at(0, 25).add(0, 16, 0);
        ice = spot.add(0, 1.4, 0).lerp(moon, 0.69);
        Vfx.of(VfxKind.MOON_OIL, moon).a(3.05f).colors(0xFFBDD857, 0xFFF6D58A)
                .life(137).variant(2).send(level);
        return true;
    }

    private boolean startWorkshopPhase() {
        if (phase == 0) {
            Vec3 at = at(0, 9);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.HOSTILE, 1.5f, 0.72f);
            return spawn(Form.DOLL, -3, 8) != null && spawn(Form.DOLL, 3, 9) != null;
        }
        if (phase == 1) {
            bar.setName(text("runes"));
            announce("runes_begin");
            return spawn(Form.RUNE, -5, 8) != null && spawn(Form.RUNE, 0, 11) != null && spawn(Form.RUNE, 5, 8) != null;
        }
        bar.setName(text("beowulf"));
        announce("beowulf_begin");
        return spawn(Form.BEOWULF, 0, 11) != null;
    }

    private MahoyoConstruct spawn(Form form, int side, int forward) {
        var construct = MahoyoConstruct.manifest(level, form, at(side, forward), facing.getOpposite().toYRot(),
                null, null, 20 * 60 * 5);
        if (construct != null) {
            actors.add(construct);
            Vfx.circle(level, construct.position().add(0, 0.04, 0), UP, 1.6f,
                    kind == Kind.PARK ? SNARK_GREEN : RUNE_AMBER, 28, Vfx.TEX_RUNE, 1.4f);
        }
        return construct;
    }

    private boolean play() {
        if (!level.isPositionEntityTicking(marker) || !(level.getBlockState(marker).getBlock() instanceof MahoyoMarkerBlock)) return false;
        List<ServerPlayer> present = level.players().stream().filter(player -> player.isAlive() && !player.isSpectator()
                && player.distanceToSqr(Vec3.atCenterOf(marker)) < 29 * 29).toList();
        if (present.isEmpty()) return ++idleTicks < 120;
        idleTicks = 0;
        bar.getPlayers().stream().filter(player -> !present.contains(player)).toList().forEach(bar::removePlayer);
        present.forEach(bar::addPlayer);
        age++;

        if (kind == Kind.PARK) return playPark(present);
        List<MahoyoConstruct> objectives = actors;
        if (objectives.stream().anyMatch(actor -> actor.isRemoved() && actor.getHealth() > 0)) return false;
        if (objectives.stream().noneMatch(MahoyoConstruct::isAlive)) {
            actors.removeIf(actor -> !actor.isAlive());
            int last = switch (kind) {
                case PARK -> throw new IllegalStateException("The park has its own timeline");
                case MIRROR -> 0;
                case WORKSHOP -> 2;
            };
            if (phase == last) {
                reward(present);
                return false;
            }
            phase++;
            return startPhase();
        }
        bar.setProgress((float) (objectives.stream().mapToDouble(MahoyoConstruct::getHealth).sum()
                / objectives.stream().mapToDouble(MahoyoConstruct::getMaxHealth).sum()));
        if (age % 10 == 1) {
            for (var actor : objectives) {
                if (actor.isAlive() && (actor.form() == Form.DOLL || actor.form() == Form.BEOWULF)) {
                    actor.pursue(present.stream().min(java.util.Comparator.comparingDouble(actor::distanceToSqr)).orElseThrow());
                }
            }
        }
        if (phase == 1) hazard(present);
        if (kind == Kind.MIRROR && age % 28 == 2) {
            Vec3 at = objectives.getFirst().position().add(0, 0.06, 0);
            Vfx.shockwave(level, at, 2.35f, 0x807A9BBE, 17, false);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.HOSTILE, 0.7f, 1.35f);
        }
        return true;
    }

    private boolean playPark(List<ServerPlayer> present) {
        if (aoko == null || aoko.isRemoved()) return false;
        Vec3 hand = aoko.local(0.31, 1.43, 0.56);
        switch (age) {
            case 16 -> {
                announce("moon_discovery");
                aoko.poseForParkShot();
            }
            case 30 -> {
                bar.setName(text("ice"));
                announce("ice_guard");
                frostShield(5);
                aokoBeam(hand, ice, 0.24f, 11);
            }
            case 57 -> {
                bar.setName(text("circulation"));
                announce("circulation_begin");
                Vfx.of(VfxKind.GATHER, hand).a(9).b(3).colors(0xD265CFED, IVORY)
                        .variant(Vfx.P_GLOW).life(75).send(level);
                Vfx.of(VfxKind.PROJECTION_WIRES, hand).dir(ice.subtract(hand)).a(4.8f).life(48).send(level);
            }
            case 62, 81, 100, 119 -> {
                int step = (age - 62) / 19;
                frostShield(4 - step);
                Vfx.circle(level, hand, ice.subtract(hand), 1.55f + step * 0.46f, 0xBA78DDF8, 19, Vfx.TEX_RUNE, 3.8f);
                aokoBeam(hand, ice, 0.42f + step * 0.22f, 15);
            }
            case 78 -> {
                var puppet = spawn(Form.DOLL, -4, 1);
                if (puppet != null) puppet.pursue(present.getFirst());
            }
            case 136 -> {
                aoko.poseForParkShot();
                bar.setName(text("snark"));
                announce("moon_break");
                actors.forEach(MahoyoConstruct::discard);
                actors.clear();
                Vfx.burst(level, ice, Vfx.P_SHARD, 50, 0.65f, 0.22f, ICE_BLUE, 28);
                aokoBeam(hand, moon, 1.42f, 24);
                Vfx.of(VfxKind.MOON_OIL, moon).variant(3).a(3.15f).colors(0xFF334C3C, 0xFFC8E865).life(34).send(level);
            }
            case 159 -> {
                bar.setName(text("oil_retaliation"));
                announce("oil_counter");
                Vec3 from = present.getFirst().position();
                var ground = level.clip(new net.minecraft.world.level.ClipContext(from.add(0, 0.8, 0), from.add(0, -8, 0),
                        net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, aoko));
                danger = ground.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? at(0, 5) : ground.getLocation().add(0, 0.04, 0);
                Vfx.circle(level, danger, UP, 3.45f, 0xC06CFB70, 35, Vfx.TEX_RUNE, -2.4f);
                Vfx.of(VfxKind.MOON_OIL, moon).variant(4).dir(danger.subtract(moon)).a(1.25f)
                        .colors(0xFF29AA50, 0xFFC8FF6B).life(31).send(level);
                level.playSound(null, moon.x, moon.y, moon.z, GWSounds.RUPTURE.get(), SoundSource.HOSTILE, 1.15f, 0.74f);
            }
            case 190 -> {
                Vfx.shockwave(level, danger, 7.2f, 0xDB72EE46, 23, false);
                Vfx.burst(level, danger, Vfx.P_EMBER, 34, 0.35f, 0.14f, 0xFF80EB39, 21);
                for (ServerPlayer player : present) {
                    if (player.distanceToSqr(danger) < 3.45 * 3.45) player.hurt(level.damageSources().magic(), 8);
                }
            }
            case 211 -> {
                reward(present);
                return false;
            }
            default -> {}
        }
        bar.setProgress(age < 136 ? 1 - age * 0.006f : Math.max(0, (211 - age) / 210f));
        return true;
    }

    private void frostShield(int slabs) {
        Vec3 side = Vec3.atLowerCornerOf(facing.getClockWise().getNormal());
        for (int i = 0; i < slabs; i++) {
            double offset = (i - (slabs - 1) * 0.5) * 0.81;
            Vec3 base = ice.add(side.scale(offset)).add(0, -1.55 + i % 2 * 0.45, 0);
            Vfx.of(VfxKind.SPIKE, base).dir(UP.add(side.scale(offset * 0.15))).a(0.95f).b(4.1f).c(4)
                    .colors(ICE_BLUE, IVORY).life(slabs == 5 ? 40 : 21).send(level);
        }
    }

    private void aokoBeam(Vec3 start, Vec3 end, float width, int life) {
        Vfx.of(VfxKind.BEAM, start).dir(end.subtract(start)).a(width).b(3).colors(0xFF259DFF, 0xFFD0F7FF).life(life).variant(2).send(level);
        Vfx.flare(level, end, width * 1.2f, IVORY, 8);
        Vfx.burst(level, end, Vfx.P_SHARD, 11, 0.43f, 0.12f, ICE_BLUE, 19);
        level.playSound(null, start.x, start.y, start.z, GWSounds.LASER.get(), SoundSource.HOSTILE, 1.5f, 1.3f - width * 0.16f);
    }

    private void reward(List<ServerPlayer> present) {
        announce("won");
        present.stream().filter(player -> player.getUUID().equals(initiator)).findFirst().ifPresent(player -> {
            player.getInventory().placeItemBackInInventory(new ItemStack(Items.AMETHYST_SHARD, 4));
            player.giveExperiencePoints(15);
        });
    }

    private void hazard(List<ServerPlayer> present) {
        int beat = age % 84;
        if (beat == 14) {
            var target = present.get(level.random.nextInt(present.size()));
            Vec3 ahead = target.position();
            danger = level.clip(new net.minecraft.world.level.ClipContext(ahead, ahead.add(0, -6, 0),
                    net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, target))
                    .getLocation().add(0, 0.06, 0);
            Vfx.circle(level, danger, UP, 2.15f, RUNE_AMBER, 22, Vfx.TEX_RUNE, 1.4f);
            level.playSound(null, danger.x, danger.y, danger.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 1, 0.64f);
        }
        if (beat != 35 || danger == null) return;
        Vfx.of(VfxKind.BEAM, danger).dir(new Vec3(0, 3, 0)).a(0.25f).b(2).colors(RUNE_AMBER, IVORY).life(10).send(level);
        Vfx.burst(level, danger.add(0, 0.4, 0), Vfx.P_SHARD, 12, 0.3f, 0.12f, RUNE_AMBER, 18);
        level.playSound(null, danger.x, danger.y, danger.z, GWSounds.SHATTER.get(), SoundSource.HOSTILE, 1.1f, 1f);
        for (ServerPlayer player : present) {
            if (player.distanceToSqr(danger) < 4.4) player.hurt(level.damageSources().magic(), 4);
        }
        danger = null;
    }

    private Vec3 at(int side, int forward) {
        return Vec3.atBottomCenterOf(marker.relative(facing, forward).relative(facing.getClockWise(), side));
    }

    private void announce(String name) {
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(Vec3.atCenterOf(marker)) < 29 * 29) player.displayClientMessage(text(name), true);
        }
    }

    private static Component text(String name) {
        return Component.translatable("grailwar.mahoyo." + name);
    }

    private void cleanUp() {
        bar.removeAllPlayers();
        actors.forEach(MahoyoConstruct::discard);
        if (aoko != null) aoko.discard();
    }
}
