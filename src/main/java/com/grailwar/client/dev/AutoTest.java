package com.grailwar.client.dev;

import com.grailwar.GrailWar;
import com.grailwar.block.SummoningCircleBlockEntity;
import com.grailwar.client.screen.GrailScreen;
import com.grailwar.client.screen.GrimoireScreen;
import com.grailwar.client.screen.SealScreen;
import com.grailwar.core.ServantType;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.registry.GWBlocks;
import com.grailwar.registry.GWItems;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.slf4j.Logger;

import java.io.File;
import java.util.ArrayDeque;
import java.util.List;
import java.util.function.Consumer;

/**
 * Development-only visual regression run. Enabled with {@code -Dgrailwar.autotest=true} (the {@code autotest} Gradle run):
 * creates a flat creative world, plays every action of every servant in front of a scripted camera and saves
 * screenshots to {@code run/screenshots/gwtest/}, then quits. Does nothing in normal play.
 */
@EventBusSubscriber(modid = GrailWar.MODID, value = Dist.CLIENT)
public final class AutoTest {
    private static final boolean ENABLED = Boolean.getBoolean("grailwar.autotest");
    private static final String ONLY = System.getProperty("grailwar.autotest.only", "");
    private static final Logger LOG = LogUtils.getLogger();
    private static final int FRAMES = 6;

    private record Step(int delay, Runnable run) {}

    private static final ArrayDeque<Step> QUEUE = new ArrayDeque<>();
    private static int phase, settle, wait, shotIndex;

    // server-thread state
    private static ServantEntity servant;
    private static Husk dummy;
    private static double groundY = -60;

    private AutoTest() {}

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        if (!ENABLED) return;
        Minecraft mc = Minecraft.getInstance();
        switch (phase) {
            case 0 -> {
                // wait for resource loading, skip first-launch screens, then build the world from wherever we are
                if (mc.getOverlay() != null || mc.screen == null) return;
                if (mc.options.onboardAccessibility) {
                    mc.options.onboardAccessibility = false;
                    mc.options.save();
                }
                // the movement tutorial toast would sit on top of every GUI shot
                mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
                if (++settle > 40) {
                    settle = 0;
                    createWorld(mc);
                    phase = 1;
                }
            }
            case 1 -> {
                if (mc.player != null && mc.level != null && mc.getSingleplayerServer() != null && mc.screen == null && ++settle > 80) {
                    phase = 2;
                    buildScript();
                    wait = 0;
                    LOG.info("[AutoTest] script built: {} steps", QUEUE.size());
                }
            }
            case 2 -> {
                if (wait > 0) {
                    wait--;
                    return;
                }
                Step s = QUEUE.poll();
                if (s == null) {
                    phase = 3;
                    LOG.info("[AutoTest] finished, {} screenshots", shotIndex);
                    mc.stop();
                    return;
                }
                try {
                    s.run.run();
                } catch (Throwable t) {
                    LOG.error("[AutoTest] step failed", t);
                }
                Step next = QUEUE.peek();
                wait = next == null ? 0 : next.delay;
            }
            default -> {}
        }
    }

    // =================================================================== setup
    private static void createWorld(Minecraft mc) {
        GameRules rules = new GameRules();
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        String name = "gw_autotest_" + System.currentTimeMillis();
        LevelSettings ls = new LevelSettings(name, GameType.CREATIVE, false, Difficulty.NORMAL, true, rules, WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(name, ls, new WorldOptions(20240607L, false, false),
                ra -> ra.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.screen);
    }

    private static void buildScript() {
        Minecraft mc = Minecraft.getInstance();
        new File(mc.gameDirectory, "screenshots/gwtest").mkdirs();
        mc.options.hideGui = true;
        server(sl -> {
            run(sl, "time set 6000");
            run(sl, "weather clear");
            run(sl, "gamerule sendCommandFeedback false");
        });
        ServantType[] types = ServantType.values();
        if (ONLY.contains("possess")) {
            boolean any = false;
            for (int i = 0; i < types.length; i++) {
                if (!ONLY.contains(types[i].id)) continue;
                possessSuite(types[i], i);
                any = true;
            }
            if (!any) possessSuite(ServantType.ARTHUR, 0);
            return;
        }
        for (int i = 0; i < types.length; i++) {
            if (!ONLY.isEmpty() && !ONLY.contains(types[i].id)) continue;
            servantSuite(types[i], i);
        }
        if (ONLY.isEmpty() || ONLY.contains("ritual")) ritualSuite(types.length);
        else if (ONLY.contains("false")) falseWarSuite(types.length + 1);
    }

    // =================================================================== per-servant suite
    private static void servantSuite(ServantType type, int idx) {
        Minecraft mc = Minecraft.getInstance();
        double bx = idx * 96 + 0.5, bz = 0.5;
        double k = type.modelScale();
        String tag = String.format("%02d_%s", idx, type.id);

        // read the action list from a throwaway client-side instance
        ServantEntity probe = type.entityType().create(mc.level);
        if (probe == null) return;
        List<ServantAction> acts = List.copyOf(probe.actionList());
        probe.discard();

        // move the player first so the area's chunks are loaded and entity-ticking before anything spawns there
        camera(0, bx, bz, -4.6 * k, 1.9 * k, 3.4 * k, 0, 1.1 * k, 0.8);
        step(40, () -> server(sl -> {
            groundY = prepareArea(sl, bx, bz);
            spawn(sl, type, bx, bz);
        }));
        camera(10, bx, bz, -4.6 * k, 1.9 * k, 3.4 * k, 0, 1.1 * k, 0.8);
        shot(30, tag + "_00_idle34");
        camera(4, bx, bz, k > 1.2 ? 1.4 : 0, 1.55 * k, 3.6 * k, 0, 1.15 * k, 0);   // big models: step aside of the dummy
        shot(10, tag + "_01_front");
        camera(4, bx, bz, 1.6 * k, 1.6 * k, -3.4 * k, 0, 1.15 * k, 0);
        shot(10, tag + "_02_back");
        camera(4, bx, bz, -3.6 * k, 1.4 * k, 0, 0, 1.15 * k, 0);
        shot(10, tag + "_03_side");

        // locomotion
        step(4, () -> server(sl -> {
            reset(sl, bx, bz);
            servant.getNavigation().moveTo(bx, groundY, bz + 14, 1.0);
        }));
        camera(0, bx, bz, -6.5 * k, 2.2 * k, 6, 0, 1.0 * k, 6);
        shot(14, tag + "_04_walk_a");
        shot(5, tag + "_04_walk_b");
        step(8, () -> server(sl -> {
            reset(sl, bx, bz);
            servant.getNavigation().moveTo(bx, groundY, bz + 24, 2.0);
        }));
        shot(10, tag + "_05_run_a");
        shot(4, tag + "_05_run_b");

        int seq = 10;
        for (ServantAction a : acts) {
            final String an = a.name;
            boolean big = an.startsWith("np") || an.equals("skill3") && type == ServantType.MEDUSA || an.equals("revive");
            String base = tag + "_" + seq++ + "_" + an;
            step(10, () -> server(sl -> reset(sl, bx, bz)));
            if (big) wideCamera(type, an, bx, bz, k);
            else camera(0, bx, bz, -3.6 * k, 1.7 * k, 2.4 * k, 0, 1.0 * k, 1.2);
            step(8, () -> server(sl -> {
                if (servant == null) return;
                if (an.equals("summon")) servant.playSummonAnimation();
                else servant.startAction(servant.actionList().stream().filter(x -> x.name.equals(an)).findFirst().orElseThrow(), dummy);
            }));
            int span = a.duration + 10;
            int prev = 0;
            int frames = an.startsWith("np") ? FRAMES * 2 : FRAMES;
            for (int f = 0; f < frames; f++) {
                int at = Math.round((f + 0.6f) * span / frames);
                shot(Math.max(0, at - prev), base + "_" + f + "_t" + at);
                prev = at;
            }
        }
        step(10, () -> server(sl -> clearArea(sl, bx, bz, true)));
    }

    private static void wideCamera(ServantType type, String action, double bx, double bz, double k) {
        if (type == ServantType.MEDUSA && action.equals("np")) camera(0, bx, bz, -26, 14, -2, 0, 12, 14);
        else if (type == ServantType.MEDEA && action.equals("np")) camera(0, bx, bz, -24, 7, -10, 0, 11, 6);
        else if (type == ServantType.CU_CHULAINN && action.equals("np2")) camera(0, bx, bz, -16, 7, -4, 0, 5, 8);
        else if (type == ServantType.ENKIDU && action.equals("np")) camera(0, bx, bz, -10, 5.5, -5, 0, 2.5, 6);
        else if (type == ServantType.RICHARD && action.equals("np")) camera(0, bx, bz, -6, 2.4, -2, 0, 1.3, 5);
        else if (type == ServantType.ALCIDES && action.equals("np")) camera(0, bx, bz, -12, 4, -4, 0, 5.5, 5);
        else if (type == ServantType.DUMAS && action.equals("np")) camera(0, bx, bz, -6, 2.6, -1, 0, 1.3, 3.5);
        else if (type == ServantType.ASSASSIN_ALAMUT && action.equals("np")) camera(0, bx, bz, -9, 4.5, -2, 0, 3.2, 4.5);
        else if (type == ServantType.JACK && action.equals("np")) camera(0, bx, bz, -6, 2.6, -1, 0, 1.2, 4);
        else if (type == ServantType.PALE_RIDER && action.equals("np")) camera(0, bx, bz, -12, 4, -6, 0, 6, 5);
        else if (type == ServantType.HIPPOLYTA && action.equals("np")) camera(0, bx, bz, -11, 7, -5, 0, 1.2, 5);
        else if (action.equals("np") && (type == ServantType.KOJIRO || type == ServantType.CU_CHULAINN || type == ServantType.HERACLES)
                || action.equals("np2") && type == ServantType.MEDEA)
            camera(0, bx, bz, -7 * k, 3 * k, 0.5, 0, 1.2 * k, 3.5); // melee NPs: keep the strike itself readable
        else camera(0, bx, bz, -12 * k, 5.5 * k, -3, 0, 1.8 * k, 9);
    }

    // =================================================================== ritual + GUI suite
    private static void ritualSuite(int idx) {
        Minecraft mc = Minecraft.getInstance();
        double bx = idx * 96 + 0.5, bz = 0.5;
        String tag = String.format("%02d_ritual", idx);
        camera(0, bx, bz, -5.5, 3.6, 5.5, 0, 0.8, 0);
        step(40, () -> server(sl -> {
            groundY = prepareArea(sl, bx, bz);
            BlockPos pos = BlockPos.containing(bx, groundY, bz);
            sl.setBlockAndUpdate(pos, GWBlocks.SUMMONING_CIRCLE.get().defaultBlockState());
            if (sl.getBlockEntity(pos) instanceof SummoningCircleBlockEntity be) be.setCatalyst(new ItemStack(GWItems.CATALYST_ARTHUR.get()));
        }));
        camera(30, bx, bz, -5.5, 3.6, 5.5, 0, 0.8, 0);
        shot(10, tag + "_00_circle");
        step(2, () -> server(sl -> {
            BlockPos pos = BlockPos.containing(bx, groundY, bz);
            ServerPlayer sp = player(sl);
            if (sl.getBlockEntity(pos) instanceof SummoningCircleBlockEntity be && sp != null) be.tryBeginRitual(sp);
        }));
        for (int i = 1; i <= 12; i++) shot(i == 1 ? 10 : 18, String.format("%s_%02d_ritual", tag, i));
        shot(40, tag + "_20_after");
        step(10, () -> mc.options.hideGui = false);
        shot(10, tag + "_21_hud");
        step(2, () -> mc.setScreen(new GrimoireScreen()));
        shot(10, tag + "_22_grimoire");
        step(2, () -> mc.setScreen(new SealScreen()));
        shot(10, tag + "_23_seals");
        step(2, () -> mc.setScreen(new GrailScreen()));
        shot(10, tag + "_24_grail");
        step(2, () -> {
            mc.setScreen(null);
            mc.options.hideGui = true;
        });
    }

    /** The false war: a Counterfeit Grail Shard in the circle, then a False Servant tearing through the sky. */
    private static void falseWarSuite(int idx) {
        double bx = idx * 96 + 0.5, bz = 0.5;
        String tag = String.format("%02d_false", idx);
        camera(0, bx, bz, -5.5, 3.6, 5.5, 0, 0.8, 0);
        step(40, () -> server(sl -> {
            groundY = prepareArea(sl, bx, bz);
            BlockPos pos = BlockPos.containing(bx, groundY, bz);
            sl.setBlockAndUpdate(pos, GWBlocks.SUMMONING_CIRCLE.get().defaultBlockState());
            if (sl.getBlockEntity(pos) instanceof SummoningCircleBlockEntity be) be.setCatalyst(new ItemStack(GWItems.COUNTERFEIT_SHARD.get()));
        }));
        camera(30, bx, bz, -5.5, 3.6, 5.5, 0, 0.8, 0);
        shot(10, tag + "_00_circle");
        step(2, () -> server(sl -> {
            BlockPos pos = BlockPos.containing(bx, groundY, bz);
            ServerPlayer sp = player(sl);
            if (sl.getBlockEntity(pos) instanceof SummoningCircleBlockEntity be && sp != null) be.tryBeginRitual(sp);
        }));
        for (int i = 1; i <= 12; i++) shot(i == 1 ? 10 : 18, String.format("%s_%02d_ritual", tag, i));
        shot(40, tag + "_13_after");
        // a False Servant arrives ten blocks off
        step(2, () -> server(sl -> {
            ServerPlayer sp = player(sl);
            if (sp != null) com.grailwar.master.MasterManager.spawnRogueNear(sp, ServantType.JACK);
        }));
        camera(0, bx, bz, -12, 7, -6, 0, 2, 0);
        for (int i = 0; i < 6; i++) shot(i == 0 ? 4 : 8, String.format("%s_%02d_rogue", tag, 20 + i));
        step(10, () -> server(sl -> clearArea(sl, bx, bz, true)));
    }

    // =================================================================== possession & skill orders
    /** The Master steps into the servant and fights with its hands (keys pressed for real), then orders a skill from outside. */
    private static void possessSuite(ServantType type, int idx) {
        Minecraft mc = Minecraft.getInstance();
        double bx = idx * 96 + 0.5, bz = 0.5;
        String tag = String.format("%02d_possess_%s", idx, type.id);
        int[] foe = {-1};
        camera(0, bx, bz, -2.5, 1.62, -3, 0, 1.2, 0);
        step(40, () -> server(sl -> {
            groundY = prepareArea(sl, bx, bz);
            restoreGround(sl, bx, bz);
            ServerPlayer sp = player(sl);
            if (sp == null) return;
            sp.getAbilities().flying = false;
            sp.onUpdateAbilities();
            com.grailwar.master.MasterManager.contract(sp, type, new Vec3(bx, groundY, bz));
            run(sl, "title @a clear");
        }));
        step(60, () -> {
            mc.options.hideGui = false;
            server(sl -> run(sl, "title @a clear"));
        });
        shot(10, tag + "_00_master");
        step(2, () -> net.minecraft.client.KeyMapping.click(com.grailwar.client.Keys.POSSESS.getKey()));
        shot(5, tag + "_01_merge");
        shot(20, tag + "_02_possessed");
        // three foes ahead; the middle one is the lock
        step(2, () -> server(sl -> {
            for (int i = 0; i < 3; i++) {
                Husk h = EntityType.HUSK.create(sl);
                if (h == null) continue;
                h.moveTo(bx + (i - 1) * 4, groundY, bz + 12 + (i == 1 ? 0 : 2), 180, 0);
                h.setNoAi(true);
                h.setSilent(true);
                h.setPersistenceRequired();
                java.util.Objects.requireNonNull(h.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH)).setBaseValue(400);
                h.setHealth(400);
                sl.addFreshEntity(h);
                if (i == 1) foe[0] = h.getId();
            }
        }));
        step(4, () -> look(mc, 0, 12));
        Vec3[] runFrom = {Vec3.ZERO};
        step(4, () -> {
            runFrom[0] = com.grailwar.client.PossessionClient.possessed() != null ? com.grailwar.client.PossessionClient.possessed().position() : Vec3.ZERO;
            net.minecraft.client.KeyMapping.set(mc.options.keyUp.getKey(), true);
        });
        shot(5, tag + "_03_run_a");
        shot(5, tag + "_03_run_b");
        step(10, () -> {
            net.minecraft.client.KeyMapping.set(mc.options.keyUp.getKey(), false);
            var ps = com.grailwar.client.PossessionClient.possessed();
            if (ps != null) LOG.info("[AutoTest] ran {} blocks in 20 ticks", String.format("%.2f", ps.position().distanceTo(runFrom[0])));
        });
        for (int i = 0; i < 3; i++) {
            step(i == 0 ? 8 : 9, () -> {
                LOG.info("[AutoTest] lock={} foe={}", com.grailwar.client.PossessionClient.lockTarget(), foe[0]);
                net.minecraft.client.KeyMapping.click(mc.options.keyAttack.getKey());
            });
            shot(5, String.format("%s_%02d_attack%d", tag, 4 + i, i + 1));
        }
        String[] skillShots = {"_07_skill1", "_08_skill2", "_09_skill3"};
        for (int i = 0; i < 3; i++) {
            final int k = i;
            step(26, () -> net.minecraft.client.KeyMapping.click(mc.options.keyHotbarSlots[k].getKey()));
            shot(5, tag + skillShots[i] + "_a");
            shot(9, tag + skillShots[i] + "_b");
        }
        // sidestep left
        step(30, () -> {
            look(mc, 0, 12);
            net.minecraft.client.KeyMapping.set(mc.options.keyLeft.getKey(), true);
        });
        Vec3[] before = {Vec3.ZERO};
        step(2, () -> {
            server(sl -> {
                ServerPlayer sp = player(sl);
                ServantEntity s = sp == null ? null : com.grailwar.master.MasterManager.findServant(sp);
                if (s != null) before[0] = s.position();
            });
            net.minecraft.client.KeyMapping.click(mc.options.keyUse.getKey());
        });
        shot(3, tag + "_10_dash");
        step(8, () -> server(sl -> {
            ServerPlayer sp = player(sl);
            ServantEntity s = sp == null ? null : com.grailwar.master.MasterManager.findServant(sp);
            if (s != null) LOG.info("[AutoTest] dash moved {} blocks, possessed={}", String.format("%.2f", s.position().distanceTo(before[0])), s.isPossessed());
        }));
        step(4, () -> net.minecraft.client.KeyMapping.set(mc.options.keyLeft.getKey(), false));
        shot(10, tag + "_11_cooldowns");
        // the Noble Phantasm, by the Master's own hand
        step(2, () -> server(sl -> {
            ServerPlayer sp = player(sl);
            ServantEntity s = sp == null ? null : com.grailwar.master.MasterManager.findServant(sp);
            if (s != null) s.setNp(100);
        }));
        step(10, () -> look(mc, 0, 8));
        step(4, () -> net.minecraft.client.KeyMapping.click(com.grailwar.client.Keys.NP.getKey()));
        for (int i = 0; i < 6; i++) shot(i == 0 ? 8 : 14, String.format("%s_%02d_np", tag, 12 + i));
        shot(60, tag + "_18_after_np");
        // step back out, then order a skill as a Master
        step(10, () -> net.minecraft.client.KeyMapping.click(com.grailwar.client.Keys.POSSESS.getKey()));
        shot(6, tag + "_19_release");
        step(70, () -> {
            look(mc, 0, 10);
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.grailwar.net.GWNetwork.ServantCommand(
                    com.grailwar.net.GWNetwork.ServantCommand.SKILL_1, foe[0]));
        });
        shot(4, tag + "_20_order_a");
        shot(10, tag + "_20_order_b");
        step(2, () -> net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.grailwar.net.GWNetwork.ServantCommand(
                com.grailwar.net.GWNetwork.ServantCommand.SKILL_3, foe[0])));
        shot(4, tag + "_21_order_cooldown");
        step(10, () -> {
            mc.options.hideGui = true;
            server(sl -> {
                ServerPlayer sp = player(sl);
                if (sp != null) com.grailwar.master.MasterManager.releaseContract(sp);
                clearArea(sl, bx, bz, true);
            });
        });
    }

    private static void look(Minecraft mc, float yaw, float pitch) {
        if (mc.player == null) return;
        mc.player.setYRot(yaw);
        mc.player.yRotO = yaw;
        mc.player.setXRot(pitch);
        mc.player.xRotO = pitch;
    }

    // =================================================================== server helpers
    private static double prepareArea(ServerLevel sl, double bx, double bz) {
        int x = Mth.floor(bx), z = Mth.floor(bz);
        sl.getChunk(x >> 4, z >> 4);
        int top = sl.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        clearArea(sl, bx, bz, false);
        return top;
    }

    private static void clearArea(ServerLevel sl, double bx, double bz, boolean dropServant) {
        AABB box = new AABB(bx - 48, -80, bz - 48, bx + 48, 120, bz + 64);
        for (Entity e : sl.getEntities((Entity) null, box, e -> !(e instanceof Player))) {
            if (!dropServant && (e == servant || e == dummy)) continue;
            e.discard();
        }
        if (dropServant) {
            servant = null;
            dummy = null;
        }
    }

    private static void restoreGround(ServerLevel sl, double bx, double bz) {
        int x = Mth.floor(bx), z = Mth.floor(bz), y = (int) groundY;
        run(sl, String.format("fill %d %d %d %d %d %d minecraft:air", x - 18, y, z - 14, x + 18, y + 18, z + 34));
        run(sl, String.format("fill %d %d %d %d %d %d minecraft:dirt", x - 18, y - 3, z - 14, x + 18, y - 2, z + 34));
        run(sl, String.format("fill %d %d %d %d %d %d minecraft:grass_block", x - 18, y - 1, z - 14, x + 18, y - 1, z + 34));
    }

    private static void spawn(ServerLevel sl, ServantType type, double bx, double bz) {
        clearArea(sl, bx, bz, true);
        ServantEntity s = type.entityType().create(sl);
        Husk h = EntityType.HUSK.create(sl);
        if (s == null || h == null) return;
        s.moveTo(bx, groundY, bz, 0, 0);
        s.setPersistenceRequired();
        sl.addFreshEntity(s);
        s.devStripAi();
        h.moveTo(bx, groundY, bz + 4.5, 180, 0);
        h.setNoAi(true);
        h.setInvulnerable(true);
        h.setSilent(true);
        h.setPersistenceRequired();
        sl.addFreshEntity(h);
        s.setTarget(h);
        servant = s;
        dummy = h;
    }

    private static void reset(ServerLevel sl, double bx, double bz) {
        if (servant == null || !servant.isAlive()) return;
        if (servant.currentAction() != null) servant.endAction();
        clearArea(sl, bx, bz, false);
        restoreGround(sl, bx, bz);
        servant.getNavigation().stop();
        servant.setDeltaMovement(Vec3.ZERO);
        servant.moveTo(bx, groundY, bz, 0, 0);
        servant.setYHeadRot(0);
        servant.setYBodyRot(0);
        servant.setHealth(servant.getMaxHealth());
        servant.setNp(100);
        if (dummy != null) {
            dummy.moveTo(bx, groundY, bz + 4.5, 180, 0);
            dummy.setDeltaMovement(Vec3.ZERO);
            dummy.removeAllEffects();
            dummy.clearFire();
            servant.setTarget(dummy);
        }
    }

    private static ServerPlayer player(ServerLevel sl) {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? null : sl.getServer().getPlayerList().getPlayer(mc.player.getUUID());
    }

    private static void run(ServerLevel sl, String cmd) {
        MinecraftServer srv = sl.getServer();
        srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack().withSuppressedOutput().withLevel(sl), cmd);
    }

    private static void server(Consumer<ServerLevel> job) {
        MinecraftServer srv = Minecraft.getInstance().getSingleplayerServer();
        if (srv == null) return;
        srv.execute(() -> {
            try {
                job.accept(srv.overworld());
            } catch (Throwable t) {
                LOG.error("[AutoTest] server job failed", t);
            }
        });
    }

    // =================================================================== client helpers
    private static void step(int delay, Runnable r) {
        QUEUE.add(new Step(delay, r));
    }

    /** Places the player's eye at base+(ox,oy,oz) looking at base+(lx,ly,lz). */
    private static void camera(int delay, double bx, double bz, double ox, double oy, double oz, double lx, double ly, double lz) {
        step(delay, () -> server(sl -> {
            ServerPlayer sp = player(sl);
            if (sp == null) return;
            double ex = bx + ox, ey = groundY + oy, ez = bz + oz;
            double dx = lx - ox, dy = ly - oy, dz = lz - oz;
            float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90f;
            float pitch = (float) -(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * Mth.RAD_TO_DEG);
            sp.getAbilities().flying = true;
            sp.onUpdateAbilities();
            sp.teleportTo(sl, ex, ey - sp.getEyeHeight(), ez, yaw, pitch);
            sp.setDeltaMovement(Vec3.ZERO);
        }));
    }

    private static void shot(int delay, String name) {
        step(delay, () -> {
            Minecraft mc = Minecraft.getInstance();
            Screenshot.grab(mc.gameDirectory, "gwtest/" + name + ".png", mc.getMainRenderTarget(), c -> {});
            shotIndex++;
        });
    }
}
