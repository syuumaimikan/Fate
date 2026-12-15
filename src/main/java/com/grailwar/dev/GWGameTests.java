package com.grailwar.dev;

import com.grailwar.GrailWar;
import com.grailwar.core.ServantType;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.entity.servant.ServantEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Server-side checks that run on a dedicated server (./gradlew runGameTestServer), where no client classes exist:
 * every hero fires every action, Noble Phantasm included, against a target. A crash, a client-only call or an
 * exception while ticking fails the run. This is the multiplayer smoke test.
 */
@EventBusSubscriber(modid = GrailWar.MODID)
public final class GWGameTests {
    private static final String ARENA = "grailwar:gametest/arena";

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent e) {
        e.register(GWGameTests.class);
    }

    @GameTestGenerator
    public static Collection<TestFunction> everyAction() {
        List<TestFunction> tests = new ArrayList<>();
        // -Dgrailwar.gametestOnly=emiya,heracles narrows the run to a few heroes while chasing a problem
        List<String> only = List.of(System.getProperty("grailwar.gametestOnly", "").split(","));
        for (ServantType type : ServantType.values()) {
            if (!only.get(0).isEmpty() && !only.contains(type.id)) continue;
            tests.add(new TestFunction("grailwar_" + type.id, "actions_" + type.id, ARENA, Rotation.NONE, 2400, 0, true,
                    false, 1, 1, false, helper -> runAll(helper, type)));
        }
        return tests;
    }

    private static void runAll(GameTestHelper helper, ServantType type) {
        ServantEntity servant = type.entityType().create(helper.getLevel());
        Husk target = EntityType.HUSK.create(helper.getLevel());
        if (servant == null || target == null) {
            helper.fail("Could not create " + type.id);
            return;
        }
        BlockPos at = helper.absolutePos(new BlockPos(13, 4, 7));
        BlockPos foe = helper.absolutePos(new BlockPos(13, 4, 16));
        servant.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        target.moveTo(foe.getX() + 0.5, foe.getY(), foe.getZ() + 0.5, 180, 0);
        servant.devStripAi();
        servant.setInvulnerable(true);
        target.setNoAi(true);
        target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
        target.setHealth(1000);
        helper.getLevel().addFreshEntity(servant);
        helper.getLevel().addFreshEntity(target);
        servant.setTarget(target);
        List<ServantAction> actions = List.copyOf(servant.actionList());
        float[] dealt = new float[1];
        long tick = 2;
        for (ServantAction action : actions) {
            long start = tick;
            helper.runAfterDelay(start, () -> {
                servant.endAction();
                if (Boolean.getBoolean("grailwar.gametestTrace")) {
                    GrailWar.LOG.info("[GameTrace] {} before {}: dealt {} at {} blocks, hostile {}, target alive {}, servant {} target {} hurtTime {} invul {}",
                            type.id, action.name, 1000 - target.getHealth(), String.format("%.1f", servant.distanceTo(target)), servant.isHostileTo(target),
                            target.isAlive(), servant.position(), target.position(), target.hurtTime, target.isInvulnerable());
                }
                // no technique carries its user out of the fight: a dodge or a dash that does has mixed up a point and a direction
                if (servant.distanceTo(target) > 64) {
                    helper.fail(type.id + " ended up " + Math.round(servant.distanceTo(target)) + " blocks from its foe before " + action.name);
                    return;
                }
                dealt[0] += 1000 - target.getHealth();
                target.setHealth(1000);
                target.removeAllEffects();
                servant.setNp(100);
                servant.startAction(action, target);
            });
            tick += action.duration + 6;
        }
        long end = tick + 4;
        helper.runAfterDelay(end, () -> {
            servant.endAction();
            dealt[0] += 1000 - target.getHealth();
            servant.discard();
            target.discard();
            GrailWar.LOG.info("[GameTest] {} ran {} actions over {} ticks on the dedicated server, dealing {}",
                    type.id, actions.size(), helper.getTick(), Math.round(dealt[0]));
            helper.succeed();
        });
    }

    private GWGameTests() {}
}
