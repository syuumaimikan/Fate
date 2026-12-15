package com.grailwar.client.dev;

import com.grailwar.GWConfig;

import com.grailwar.GrailWar;
import com.grailwar.block.SummoningCircleBlockEntity;
import com.grailwar.client.screen.GrailScreen;
import com.grailwar.client.screen.GrimoireScreen;
import com.grailwar.client.screen.SealScreen;
import com.grailwar.client.renderer.ServantRenderer;
import com.grailwar.core.ServantType;
import com.grailwar.entity.misc.MahoyoConstruct;
import com.grailwar.entity.misc.MahoyoConstruct.Form;
import com.grailwar.entity.misc.PegasusEntity;
import com.grailwar.entity.misc.PhantomEntity;
import com.grailwar.entity.master.ShirouEntity;
import com.grailwar.entity.proj.GateWeaponEntity;
import com.grailwar.entity.proj.ThrownSpearEntity;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.entity.servant.tsukihime_knk.AokoEntity;
import com.grailwar.entity.servant.fate_apocrypha.KarnaEntity;
import com.grailwar.entity.servant.fate_apocrypha.MordredEntity;
import com.grailwar.magecraft.LeylineSites;
import com.grailwar.master.MasterManager;
import com.grailwar.net.GWNetwork.ServantCommand;
import com.grailwar.registry.GWBlocks;
import com.grailwar.registry.GWEntities;
import com.grailwar.registry.GWItems;
import com.grailwar.structure.DistrictPlacer;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.flat.FlatLayerInfo;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.slf4j.Logger;

import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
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
    private static ShirouEntity shirou;
    private static ServantEntity supportAlly;
    private static ServantAction supportSkill;
    private static int supportCooldown;
    private static net.minecraft.world.entity.Mob dummy;
    private static Husk chariotBystander;
    private static Husk aokoBystander;
    private static float karnaArmoredDamage;
    private static float gensaiBaselineDamage;
    private static GateWeaponEntity godHandFirstWeapon;
    private static double groundY = -60;
    private static BlockPos snowfieldMarker;
    private static final List<ServantEntity> rosterPreview = new ArrayList<>();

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
        mc.createWorldOpenFlows().createFreshLevel(name, ls, new WorldOptions(20240607L, false, false), ra -> {
            var dimensions = ra.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions();
            if (!ONLY.equals("snowfield")) return dimensions;
            var desert = ra.registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.DESERT);
            var settings = new FlatLevelGeneratorSettings(Optional.empty(), desert, List.of());
            settings.getLayersInfo().addAll(List.of(new FlatLayerInfo(1, Blocks.BEDROCK),
                    new FlatLayerInfo(126, Blocks.SANDSTONE), new FlatLayerInfo(1, Blocks.SAND)));
            settings.updateLayers();
            return dimensions.replaceOverworldGenerator(ra, new FlatLevelSource(settings));
        }, mc.screen);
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
        if (ONLY.equals("snowfield")) {
            snowfieldSuite();
            return;
        }
        if (ONLY.equals("shirou-projection")) {
            shirouProjectionReview();
            return;
        }
        if (ONLY.equals("aoko-review")) {
            aokoReview();
            return;
        }
        if (ONLY.equals("karna-review")) {
            karnaReview();
            return;
        }
        if (ONLY.equals("new-servants")) {
            newServantsReview();
            return;
        }
        if (ONLY.equals("mordred-review")) {
            mordredReview();
            return;
        }
        if (ONLY.equals("fran-review")) {
            franReview();
            return;
        }
        if (ONLY.equals("siegfried-review")) {
            siegfriedReview();
            return;
        }
        if (ONLY.equals("altera-review")) {
            alteraReview();
            return;
        }
        if (ONLY.equals("robin-review")) {
            robinReview();
            return;
        }
        if (ONLY.equals("nero-review")) {
            neroReview();
            return;
        }
        if (ONLY.equals("semiramis-review")) {
            semiramisReview();
            return;
        }
        if (ONLY.equals("medea-review")) {
            medeaReview();
            return;
        }
        if (ONLY.equals("rogue-contracts")) {
            rogueContracts();
            return;
        }
        if (ONLY.equals("magecraft")) {
            magecraft();
            return;
        }
        if (ONLY.equals("poses")) {
            poses();
            return;
        }
        if (ONLY.equals("wheel")) {
            wheelSuite();
            return;
        }
        if (ONLY.equals("maneuvers")) {
            maneuvers();
            return;
        }
        if (ONLY.equals("provisions")) {
            provisions();
            return;
        }
        if (ONLY.equals("wilds")) {
            wilds();
            return;
        }
        if (ONLY.equals("paintings")) {
            paintings();
            return;
        }
        if (ONLY.equals("castle")) {
            castleSuite();
            return;
        }
        if (ONLY.equals("shader")) {
            shaderSuite();
            return;
        }
        if (ONLY.equals("broker")) {
            broker();
            return;
        }
        if (ONLY.equals("combos")) {
            comboSuite();
            return;
        }
        if (ONLY.equals("skill-poses")) {
            skillPoseSuite();
            return;
        }
        if (ONLY.equals("stances")) {
            stanceSuite();
            return;
        }
        if (ONLY.equals("meals")) {
            mealSuite();
            return;
        }
        if (ONLY.equals("rivals")) {
            rivalSuite();
            return;
        }
        if (ONLY.equals("clash")) {
            clashSuite();
            return;
        }
        if (ONLY.equals("voxels")) {
            voxelSuite();
            return;
        }
        if (ONLY.equals("medea-contract-review")) {
            medeaContractReview();
            return;
        }
        if (ONLY.equals("ea-pressure-review")) {
            eaPressureReview();
            return;
        }
        if (ONLY.equals("vault-canopy-review")) {
            vaultCanopyReview();
            return;
        }
        if (ONLY.equals("excalibur-charge-review")) {
            excaliburChargeReview();
            return;
        }
        if (ONLY.equals("ubw-horizon-review")) {
            ubwHorizonReview();
            return;
        }
        if (ONLY.equals("caladbolg-blast-review")) {
            caladbolgBlastReview();
            return;
        }
        if (ONLY.equals("fuyuki-expansion")) {
            fuyukiExpansionReview();
            return;
        }
        if (ONLY.equals("snowfield-district")) {
            snowfieldDistrict();
            return;
        }
        if (ONLY.equals("roster")) {
            rosterSuite(types);
            return;
        }
        if (ONLY.equals("audit")) {
            auditSuite(types);
            rosterMechanicsReview();
            combatStyleReview();
            return;
        }
        if (ONLY.equals("locations")) {
            locationsSuite();
            return;
        }
        if (ONLY.equals("prelati-review")) {
            servantSuite(ServantType.PRELATI, 0);
            return;
        }
        if (ONLY.equals("summons")) {
            summonReview();
            return;
        }
        if (ONLY.equals("tamamo-review")) {
            tamamoReview();
            return;
        }
        if (ONLY.equals("mahoyo-magic")) {
            mahoyoMagic();
            return;
        }
        if (ONLY.equals("mahoyo-moves")) {
            mahoyoMoves();
            return;
        }
        if (ONLY.equals("misaki-park")) {
            misakiPark();
            return;
        }
        if (ONLY.equals("terrain-review")) {
            terrainReview();
            return;
        }
        if (ONLY.equals("cutin-review")) {
            cutInReview();
            return;
        }
        if (ONLY.equals("music")) {
            musicSuite();
            return;
        }
        if (ONLY.equals("np-rework") || ONLY.startsWith("np-rework:")) {
            npRework(ONLY.contains(":") ? ONLY.substring(ONLY.indexOf(':') + 1) : "");
            return;
        }
        if (ONLY.equals("np-gallery") || ONLY.startsWith("np-gallery:")) {
            npGallery(ONLY.contains(":") ? ONLY.substring(ONLY.indexOf(':') + 1) : "");
            return;
        }
        if (ONLY.equals("achilles-review")) {
            achillesReview();
            return;
        }
        if (ONLY.equals("orion-review")) {
            orionReview();
            return;
        }
        if (ONLY.equals("vlad-review")) {
            vladReview();
            return;
        }
        if (ONLY.equals("iskandar-review")) {
            iskandarReview();
            return;
        }
        if (ONLY.equals("berserker-lancelot-review")) {
            berserkerLancelotReview();
            return;
        }
        if (ONLY.equals("god-hand-review")) {
            godHandReview();
            return;
        }
        if (ONLY.equals("arcueid-review")) {
            arcueidReview();
            return;
        }
        if (ONLY.equals("ciel-review")) {
            cielReview();
            return;
        }
        if (ONLY.equals("astolfo-review")) {
            astolfoReview();
            return;
        }
        if (ONLY.equals("jeanne-review")) {
            jeanneReview();
            return;
        }
        if (ONLY.equals("shiki-ryougi-review")) {
            shikiRyougiReview();
            return;
        }
        if (ONLY.equals("ryuudou-review")) {
            ryuudouReview();
            return;
        }
        if (ONLY.equals("castle-review")) {
            castleReview();
            return;
        }
        if (ONLY.equals("roster-style")) {
            combatStyleReview();
            return;
        }
        if (ONLY.equals("roster-mechanics")) {
            rosterMechanicsReview();
            return;
        }
        if (ONLY.equals("canonical")) {
            canonicalCombatReview();
            return;
        }
        if (ONLY.equals("reference")) {
            referenceSuite();
            return;
        }
        if (ONLY.equals("duel") || ONLY.equals("duel-before")) {
            duelSuite();
            if (ONLY.equals("duel")) emiyaShowcase();
            return;
        }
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

    private static void ryuudouReview() {
        // the template's terrace starts 20 blocks in: the axis runs along x 65, the terrace's surface is at y 27,
        // the great stair descends from z 89 to z 119, the main hall's floor is at y 30
        BlockPos origin = new BlockPos(32, 64, 32);
        step(0, () -> groundY = origin.getY());
        step(0, () -> server(sl -> {
            run(sl, "time set 6000");
            run(sl, "gamerule doDaylightCycle false");
        }));
        camera(1, 32, 32, 65.5, 14, 150, 65, 26, 84);
        step(75, () -> server(sl -> {
            for (int cx = 0; cx <= 13; cx++) for (int cz = 0; cz <= 13; cz++) sl.getChunk(cx, cz);
            placeTemplate(sl, "ryuudou_temple", origin);
            int steps = 0;
            for (int z = 89; z <= 119; z++) {
                int y = -1;
                for (int yy = 33; yy >= 3; yy--) {
                    if (!sl.getBlockState(origin.offset(65, yy, z)).isAir()) {
                        y = yy;
                        break;
                    }
                }
                BlockPos path = origin.offset(65, y, z);
                if (y < 3 || !sl.getBlockState(path.above()).isAir() || !sl.getBlockState(path.above(2)).isAir())
                    throw new IllegalStateException("The temple stair is blocked at z " + z);
                if (sl.getBlockState(path).getBlock() instanceof net.minecraft.world.level.block.StairBlock) steps++;
            }
            if (steps < 24) throw new IllegalStateException("The temple stair has only " + steps + " steps");
            if (!sl.getBlockState(origin.offset(65, 32, 43)).is(GWBlocks.LEYLINE_ANCHOR.get()))
                throw new IllegalStateException("Temple altar anchor missing");
            if (!sl.getBlockState(origin.offset(33, 35, 67)).is(Blocks.BELL))
                throw new IllegalStateException("The temple bell is missing");
            int chests = 0;
            for (BlockPos pos : BlockPos.betweenClosed(origin, origin.offset(130, 70, 128)))
                if (sl.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity c && c.getLootTable() != null
                        && c.getLootTable().location().getPath().equals("chests/ryuudou_temple")) chests++;
            if (chests != 2) throw new IllegalStateException("The temple should keep 2 loot chests, not " + chests);
            LOG.info("[RyuudouReview] Temple template, {} steps up the stair, the bell, the altar and {} chests passed", steps, chests);
        }));
        shot(160, "ryuudou_mountain_approach");
        camera(5, 32, 32, 65.5, 22, 103, 65, 38, 84);
        shot(30, "ryuudou_gate");
        camera(5, 32, 32, 65.5, 30.6, 84.5, 59, 32, 84.5);
        shot(30, "ryuudou_guardian");
        camera(5, 32, 32, 65.5, 39.6, 79.5, 65, 30, 50);
        shot(30, "ryuudou_court");
        camera(5, 32, 32, 58.5, 30.6, 66.5, 65, 38, 50);
        shot(30, "ryuudou_hall_front");
        camera(5, 32, 32, 65.5, 32.6, 51.5, 65, 35, 38);
        shot(30, "ryuudou_main_hall");
        camera(5, 32, 32, 65.5, 33.6, 45.5, 65, 36, 38);
        shot(30, "ryuudou_sanctum");
        camera(5, 32, 32, 160, 80, 160, 65, 27, 55);
        shot(60, "ryuudou_aerial");
        camera(5, 32, 32, 110, 36, 64, 91, 38, 35);
        shot(30, "ryuudou_pagoda");
        camera(5, 32, 32, 46, 34, 80, 33, 32, 67);
        shot(30, "ryuudou_belfry");
        camera(5, 32, 32, 92, 36, 78, 100, 32, 55);
        shot(30, "ryuudou_storehouse");
        camera(5, 32, 32, 30.5, 30.6, 45.5, 28, 29.5, 38);
        shot(30, "ryuudou_house");
        camera(5, 32, 32, 41.5, 29.6, 44.5, 35, 29, 45);
        shot(30, "ryuudou_kitchen");
        camera(5, 32, 32, 48.5, 31, 30.5, 80, 28, 25);
        shot(30, "ryuudou_pond");
        camera(5, 32, 32, 92.5, 16, 0.5, 92, 12, 12);
        shot(30, "ryuudou_cleft");
        step(5, () -> server(sl -> run(sl, "time set 14000")));
        camera(5, 32, 32, 65.5, 39.6, 79.5, 65, 30, 50);
        shot(40, "ryuudou_court_night");
        step(5, () -> server(sl -> run(sl, "time set 6000")));
        camera(0, 256, 256, 0, -95, 0, 0, -95, 1);
        step(70, () -> server(sl -> {
            run(sl, "place structure grailwar:ryuudou_temple 256 64 256");
            BlockPos anchor = BlockPos.findClosestMatch(new BlockPos(256, -32, 256), 100, 12,
                    pos -> sl.getBlockState(pos).is(GWBlocks.LEYLINE_ANCHOR.get()))
                    .orElseThrow(() -> new IllegalStateException("Temple worldgen structure failed to place"));
            LOG.info("[RyuudouReview] Worldgen structure placed altar at {}", anchor);
        }));
    }

    private static void snowfieldSuite() {
        BlockPos origin = new BlockPos(32, 64, 32);
        step(0, () -> groundY = origin.getY());
        camera(1, origin.getX(), origin.getZ(), 0, 11, 0, 0, 1, 1);
        step(80, () -> server(sl -> {
            run(sl, "place structure grailwar:snowfield_outpost " + origin.getX() + " " + origin.getY() + " " + origin.getZ());
            snowfieldMarker = BlockPos.findClosestMatch(origin, 47, 7, pos -> sl.getBlockState(pos).is(GWBlocks.SNOWFIELD_MARKER.get()))
                    .orElseThrow(() -> new IllegalStateException("Snowfield structure placement failed"));
            Direction facing = sl.getBlockState(snowfieldMarker).getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING);
            Vec3 across = Vec3.atLowerCornerOf(facing.getClockWise().getNormal());
            Vec3 front = Vec3.atLowerCornerOf(facing.getNormal());
            Vec3 center = Vec3.atCenterOf(snowfieldMarker).add(front.scale(10));
            Vec3 eye = center.subtract(front.scale(20)).add(across.scale(-13)).add(0, 11, 0);
            Vec3 look = center.add(0, 1.5, 0).subtract(eye);
            float yaw = (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90f;
            float pitch = (float) -(Mth.atan2(look.y, look.horizontalDistance()) * Mth.RAD_TO_DEG);
            ServerPlayer sp = player(sl);
            sp.teleportTo(sl, eye.x, eye.y - sp.getEyeHeight(), eye.z, yaw, pitch);
            LOG.info("[AutoTest] Snowfield worldgen structure placed with marker facing {}", facing);
        }));
        shot(30, "snowfield_outpost");
        step(5, () -> server(sl -> {
            BlockPos marker = snowfieldMarker;
            AABB scene = new AABB(marker).inflate(25);
            var hit = new BlockHitResult(Vec3.atCenterOf(marker), Direction.UP, marker, false);
            sl.getBlockState(marker).useWithoutItem(sl, player(sl), hit);
            sl.getBlockState(marker).useWithoutItem(sl, player(sl), hit);
            var actors = sl.getEntitiesOfClass(ServantEntity.class, scene);
            if (actors.size() != 2 || actors.stream().anyMatch(actor -> actor.shouldBeSaved() || !actor.isInvulnerable())) {
                throw new IllegalStateException("Snowfield echo must spawn exactly two temporary actors");
            }
            LOG.info("[AutoTest] Snowfield echo started with two temporary actors");
        }));
        shot(37, "snowfield_gate");
        shot(39, "snowfield_charge");
        shot(31, "snowfield_enuma");
        shot(20, "snowfield_collision");
        step(85, () -> server(sl -> {
            BlockPos marker = snowfieldMarker;
            AABB scene = new AABB(marker).inflate(25);
            if (!sl.getEntitiesOfClass(ServantEntity.class, scene).isEmpty()) throw new IllegalStateException("Snowfield echo leaked actors");
            var hit = new BlockHitResult(Vec3.atCenterOf(marker), Direction.UP, marker, false);
            sl.getBlockState(marker).useWithoutItem(sl, player(sl), hit);
            if (sl.getEntitiesOfClass(ServantEntity.class, scene).size() != 2) throw new IllegalStateException("Snowfield echo could not be replayed");
            LOG.info("[AutoTest] Snowfield actors cleaned up and echo replayed");
        }));
        shot(2, "snowfield_replay");
    }

    /** Runs every registered action in a real level and captures its buildup and release. */
    private static void auditSuite(ServantType[] types) {
        final int groupSize = 7;
        final double stageZ = 31.5;
        var actors = new ArrayList<ServantEntity>();
        var targets = new ArrayList<Husk>();
        List<List<ServantAction>> profiles = new ArrayList<>();
        for (ServantType type : types) {
            ServantEntity probe = type.entityType().create(Minecraft.getInstance().level);
            if (probe == null) throw new IllegalStateException("Cannot inspect " + type.id);
            profiles.add(List.copyOf(probe.actionList()));
            probe.discard();
        }
        camera(0, 32, stageZ, 0, 4.2, 20.5, 0, 2.1, 0);
        step(55, () -> server(sl -> {
            run(sl, "clear @a");
            run(sl, "time set 13000");
        }));
        for (int first = 0; first < types.length; first += groupSize) {
            int start = first;
            int end = Math.min(start + groupSize, types.length);
            int slots = profiles.subList(start, end).stream().mapToInt(List::size).max().orElseThrow();
            for (int index = 0; index < slots; index++) {
                int slot = index;
                int duration = profiles.subList(start, end).stream().filter(list -> list.size() > slot)
                        .mapToInt(list -> list.get(slot).duration).max().orElseThrow();
                int impact = profiles.subList(start, end).stream().filter(list -> list.size() > slot)
                        .map(list -> list.get(slot)).mapToInt(action -> action.clash() == null
                                ? Math.max(4, action.duration / 2) : action.clash().releaseTick() + 3)
                        .sorted().skip((end - start - 1L) / 2).findFirst().orElse(Math.max(4, duration / 2));
                step(2, () -> server(sl -> {
                    actors.forEach(ServantEntity::discard);
                    targets.forEach(Husk::discard);
                    actors.clear();
                    targets.clear();
                    for (int i = start; i < end; i++) {
                        if (profiles.get(i).size() <= slot) continue;
                        var actor = types[i].entityType().create(sl);
                        var target = EntityType.HUSK.create(sl);
                        if (actor == null || target == null) throw new IllegalStateException("Audit spawn failed for " + types[i].id);
                        double x = 32 + (i - start - (groupSize - 1) / 2.0) * 4.1;
                        actor.moveTo(x, groundY, stageZ, 0, 0);
                        actor.setYBodyRot(0);
                        actor.setYHeadRot(0);
                        actor.devStripAi();
                        actor.setInvulnerable(true);
                        target.moveTo(x, groundY, stageZ + 3.4, 180, 0);
                        target.setNoAi(true);
                        target.setInvulnerable(true);
                        target.setInvisible(true);
                        target.setSilent(true);
                        if (!sl.addFreshEntity(actor) || !sl.addFreshEntity(target)) throw new IllegalStateException("Audit actors rejected");
                        actors.add(actor);
                        targets.add(target);
                        actor.setTarget(target);
                        actor.setNp(100);
                        var action = actor.actionList().get(slot);
                        if (!actor.startAction(action, target)) throw new IllegalStateException("Audit action refused: " + action.name);
                        LOG.info("[ActionAudit] {} {} {}", types[i].id, slot, action.name);
                    }
                }));
                String frame = String.format("audit_%02d_%02d", first, index);
                int early = Math.min(8, impact);
                shot(early, frame + "_start");
                shot(Math.max(0, impact - early), frame + "_impact");
                shot(Math.max(0, duration - impact + 6), frame + "_end");
            }
        }
        step(3, () -> server(sl -> {
            actors.forEach(ServantEntity::discard);
            targets.forEach(Husk::discard);
            LOG.info("[ActionAudit] Completed all {} roster entries", types.length);
        }));
    }

    private static void locationsSuite() {
        step(0, () -> {
            Minecraft.getInstance().options.pauseOnLostFocus = false;
            unpause();
        });
        step(5, () -> server(sl -> {
            BlockPos observatory = new BlockPos(220, -63, 10);
            BlockPos church = new BlockPos(270, -63, 10);
            for (int chunkX = 13; chunkX <= 19; chunkX++) {
                for (int chunkZ = 0; chunkZ <= 4; chunkZ++) sl.getChunk(chunkX, chunkZ);
            }
            placeTemplate(sl, "fuyuki_observatory", observatory);
            placeTemplate(sl, "snowfield_church", church);
            if (!sl.getBlockState(observatory.offset(17, 4, 17)).is(GWBlocks.LEYLINE_ANCHOR.get())) {
                throw new IllegalStateException("Leyline observatory anchor was not placed");
            }
            if (!sl.getBlockState(church.offset(18, 5, 10)).is(Blocks.LECTERN)) {
                throw new IllegalStateException("Snowfield church altar was not placed");
            }
            LOG.info("[AutoTest] Observatory and church templates placed successfully");
        }));
        Minecraft.getInstance().options.hideGui = false;
        BlockPos park = new BlockPos(4, -63, 4);
        BlockPos parkMarker = park.offset(33, 3, 42);
        camera(0, park.getX(), park.getZ(), 57, 53, 112, 58, 4, 48);
        step(70, () -> server(sl -> {
            placeTemplate(sl, "misaki_amusement_park", park);
            if (!sl.getBlockState(park.offset(94, 7, 45)).is(Blocks.RED_CONCRETE)
                    || !sl.getBlockState(park.offset(99, 24, 8)).is(Blocks.WAXED_COPPER_BLOCK)) {
                throw new IllegalStateException("Expanded park rides did not place");
            }
            run(sl, "time set midnight");
        }));
        shot(20, "misaki_park_overview");
        camera(0, parkMarker.getX(), parkMarker.getZ(), 9, 6, 13, 0, 8, -13);
        step(15, () -> server(sl -> {
            useMarker(sl, parkMarker, GWBlocks.PARK_MARKER.get());
            var actors = sl.getEntitiesOfClass(ServantEntity.class, new AABB(parkMarker).inflate(20));
            if (actors.size() != 1 || actors.getFirst().servantType() != ServantType.AOKO || actors.getFirst().shouldBeSaved()) {
                throw new IllegalStateException("The park did not spawn its temporary Aoko actor");
            }
        }));
        shot(34, "misaki_park_ice");
        shot(52, "misaki_park_circulation");
        shot(57, "misaki_park_moonbreak");
        shot(9, "misaki_park_moon_fragments");
        shot(26, "misaki_park_last_oil");
        shot(40, "misaki_park_cleared");
        step(2, () -> server(sl -> {
            if (!sl.getEntitiesOfClass(ServantEntity.class, new AABB(parkMarker).inflate(20)).isEmpty()) {
                throw new IllegalStateException("The park did not finish after the Moon Oil counterattack");
            }
            LOG.info("[AutoTest] Park scene started and completed through the Moon Oil counterattack");
        }));
        camera(0, parkMarker.getX(), parkMarker.getZ(), 7, 7, 12, -1.7, 6.2, -11);
        step(6, () -> Minecraft.getInstance().options.hideGui = true);
        step(8, () -> server(sl -> {
            servant = GWEntities.ALICE_KUONJI.get().create(sl);
            dummy = EntityType.HUSK.create(sl);
            if (servant == null || dummy == null) throw new IllegalStateException("Moon Oil actors unavailable");
            servant.moveTo(parkMarker.getX() + 3.5, parkMarker.getY(), parkMarker.getZ() - 2.5, 180, 0);
            dummy.moveTo(parkMarker.getX() + 0.5, parkMarker.getY(), parkMarker.getZ() - 15.5, 0, 0);
            servant.devStripAi();
            dummy.setNoAi(true);
            if (!sl.addFreshEntity(servant) || !sl.addFreshEntity(dummy)) throw new IllegalStateException("Moon Oil actors could not spawn");
            servant.setTarget(dummy);
            servant.setNp(100);
            if (!servant.releaseNoblePhantasmNow(dummy)) throw new IllegalStateException("Moon Oil could not start");
        }));
        shot(21, "alice_moon_oil_carnival");
        shot(21, "alice_moon_oil_crescent");
        shot(21, "alice_moon_oil_volley");
        step(4, () -> server(sl -> {
            if (dummy.getHealth() >= dummy.getMaxHealth()) throw new IllegalStateException("Moon Oil volley did not hit its target");
            servant.endAction();
            dummy.setHealth(dummy.getMaxHealth());
            dummy.moveTo(servant.getX(), servant.getY(), servant.getZ() - 7, 90, 0);
            dummy.setYHeadRot(90);
            LOG.info("[AutoTest] Alice completed Moon Oil through the carnival, crescent and damaging volley");
            ServerPlayer owner = player(sl);
            servant.setOwnerUUID(owner.getUUID());
            MasterManager.data(owner).bind(ServantType.ALICE_KUONJI);
            MasterManager.data(owner).setServantUuid(servant.getUUID());
            owner.setShiftKeyDown(true);
            MasterManager.handleCommand(owner, ServantCommand.SKILL_1, dummy.getId());
            owner.setShiftKeyDown(false);
            if (servant.currentAction() == null || !servant.currentAction().name.equals("skill4")) {
                throw new IllegalStateException("Crouching skill 1 did not select Starlings");
            }
        }));
        camera(0, parkMarker.getX(), parkMarker.getZ(), 8, 5, 4, 1, 2, -7);
        shot(22, "alice_starlings");
        step(14, () -> server(sl -> {
            if (!dummy.hasEffect(MobEffects.GLOWING)) throw new IllegalStateException("Starlings did not mark the target");
            dummy.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            ServerPlayer owner = player(sl);
            owner.setShiftKeyDown(true);
            MasterManager.handleCommand(owner, ServantCommand.SKILL_2, dummy.getId());
            owner.setShiftKeyDown(false);
            if (servant.currentAction() == null || !servant.currentAction().name.equals("skill5")) {
                throw new IllegalStateException("Crouching skill 2 did not select Scratch Dumpty");
            }
        }));
        shot(19, "alice_scratch_dumpty");
        step(25, () -> server(sl -> {
            if (!dummy.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) || dummy.getHealth() >= dummy.getMaxHealth()) {
                throw new IllegalStateException("Scratch Dumpty did not hit when its target looked away");
            }
            LOG.info("[AutoTest] Crouching skill commands dispatched Starlings and Scratch Dumpty");
            dummy.setHealth(dummy.getMaxHealth());
            dummy.moveTo(parkMarker.getX() + 0.5, parkMarker.getY(), parkMarker.getZ() - 15.5, 0, 0);
            dummy.setYHeadRot(0);
            ServerPlayer owner = player(sl);
            servant.setNp(100);
            owner.setShiftKeyDown(true);
            MasterManager.handleCommand(owner, ServantCommand.NOBLE_PHANTASM, dummy.getId());
            owner.setShiftKeyDown(false);
            if (servant.currentAction() == null || !servant.currentAction().name.equals("np_wandersnatch")) {
                throw new IllegalStateException("Crouching NP command did not select Wandersnatch");
            }
        }));
        camera(0, parkMarker.getX(), parkMarker.getZ(), 7, 7, 12, -1.7, 6.2, -11);
        shot(49, "alice_wandersnatch");
        step(3, () -> server(sl -> {
            if (dummy.getHealth() >= dummy.getMaxHealth()) throw new IllegalStateException("Wandersnatch did not hit the target");
            MasterManager.data(player(sl)).releaseContract();
            servant.discard();
            dummy.discard();
            LOG.info("[AutoTest] Wandersnatch hit the target inside the fog");
        }));
        step(0, () -> Minecraft.getInstance().options.hideGui = false);
        BlockPos mirror = park.offset(46, 3, 77);
        camera(0, mirror.getX(), mirror.getZ(), 1.5, 2.3, 3.3, 0, 1.1, -6.5);
        step(18, () -> server(sl -> useMarker(sl, mirror, GWBlocks.MIRROR_MARKER.get())));
        shot(12, "misaki_mirror_house");
        step(4, () -> server(sl -> {
            defeat(sl, mirror, Form.DOLL, 1);
            LOG.info("[AutoTest] The park's mirror house started a separate Aoko automaton fight");
        }));

        BlockPos workshop = new BlockPos(132, -63, 4);
        BlockPos workshopMarker = workshop.offset(22, 3, 23);
        camera(0, workshopMarker.getX(), workshopMarker.getZ(), 2, 2.5, 2.6, 0, 1.2, -8);
        step(45, () -> server(sl -> {
            placeTemplate(sl, "misaki_puppet_workshop", workshop);
            useMarker(sl, workshopMarker, GWBlocks.WORKSHOP_MARKER.get());
        }));
        shot(20, "misaki_automatons");
        step(10, () -> server(sl -> defeat(sl, workshopMarker, Form.DOLL, 2)));
        shot(34, "misaki_runes");
        step(6, () -> server(sl -> defeat(sl, workshopMarker, Form.RUNE, 3)));
        shot(14, "misaki_beowulf");
        step(5, () -> server(sl -> {
            defeat(sl, workshopMarker, Form.BEOWULF, 1);
            LOG.info("[AutoTest] Workshop advanced from automatons through runestones to Beowulf");
        }));

        BlockPos leyline = fuyukiDistrict();
        camera(1, leyline.getX(), leyline.getZ(), 1, 2, 3, 0, 0.5, 0);
        step(12, () -> server(sl -> useMarker(sl, leyline, GWBlocks.LEYLINE_ANCHOR.get())));
        step(112, () -> server(sl -> {
            LeylineSites sites = LeylineSites.get(sl);
            ServerPlayer participant = player(sl);
            if (!sites.buildWard(sl, leyline, participant) || sites.buildWard(sl, leyline, participant)) {
                throw new IllegalStateException("Leyline claim or ward creation failed");
            }
        }));
        shot(12, "fuyuki_ward");
        step(3, () -> server(sl -> {
            LeylineSites sites = LeylineSites.get(sl);
            ServerPlayer participant = player(sl);
            if (!sites.severWard(sl, leyline, participant) || sites.severWard(sl, leyline, participant)) {
                throw new IllegalStateException("Leyline ward severance failed");
            }
            LOG.info("[AutoTest] Leyline claimed, bounded field built and severed");
        }));
        step(0, () -> groundY = -60);

        BlockPos scar = snowfieldDistrict();
        camera(0, scar.getX(), scar.getZ(), -1, 5.5, 16, 0, 2.4, -10);
        step(18, () -> server(sl -> {
            useMarker(sl, scar, GWBlocks.SNOWFIELD_MARKER.get());
            var actors = sl.getEntitiesOfClass(ServantEntity.class, new AABB(scar).inflate(25));
            if (actors.size() != 2 || actors.stream().anyMatch(ServantEntity::shouldBeSaved)) {
                throw new IllegalStateException("The city scar did not start the Snowfield duel");
            }
            LOG.info("[AutoTest] Snowfield city marker started the scene with two temporary actors");
        }));
        shot(42, "snowfield_city_barrage");
        shot(25, "snowfield_ea_draw");
        shot(11, "snowfield_city_charge");
        camera(20, scar.getX(), scar.getZ(), -2, 9.5, 25, 0, 6.5, -10);
        shot(13, "snowfield_enkidu_lance");
        shot(23, "snowfield_city_enuma");
    }

    private static void summonReview() {
        record Move(ServantType type, String name, int release) {}
        var moves = List.of(new Move(ServantType.MEDEA, "skill2", 14),
                new Move(ServantType.ROBIN_HOOD, "skill3", 10),
                new Move(ServantType.SAKURA_ALTER, "skill1", 12), new Move(ServantType.SAKURA_ALTER, "np", 30),
                new Move(ServantType.SHINJI, "skill1", 12), new Move(ServantType.SHINJI, "skill3", 9),
                new Move(ServantType.SHINJI, "np", 22),
                new Move(ServantType.ZOUKEN, "skill1", 12), new Move(ServantType.ZOUKEN, "np", 25),
                new Move(ServantType.GILLES, "skill1", 12), new Move(ServantType.GILLES, "skill2", 20));
        int x = 32, z = 31;
        camera(0, x, z, -9, 7, 13, 0, 1.5, 3);
        step(55, () -> server(sl -> run(sl, "time set noon")));
        for (Move move : moves) {
            step(2, () -> server(sl -> {
                if (servant != null) servant.discard();
                if (dummy != null) dummy.discard();
                sl.getEntitiesOfClass(PhantomEntity.class, new AABB(BlockPos.containing(x, groundY, z)).inflate(48))
                        .forEach(PhantomEntity::discard);
                servant = move.type().entityType().create(sl);
                dummy = EntityType.HUSK.create(sl);
                if (servant == null || dummy == null) throw new IllegalStateException("Summon review actors unavailable");
                servant.moveTo(x, groundY, z, 0, 0);
                servant.devStripAi();
                servant.setInvulnerable(true);
                dummy.moveTo(x, groundY, z + 7, 180, 0);
                dummy.setNoAi(true);
                dummy.setInvulnerable(true);
                if (!sl.addFreshEntity(servant) || !sl.addFreshEntity(dummy)) throw new IllegalStateException("Summon actors rejected");
                servant.setTarget(dummy);
                var action = servant.actionList().stream().filter(candidate -> candidate.name.equals(move.name())).findFirst().orElseThrow();
                if (!servant.startAction(action, dummy)) throw new IllegalStateException("Cannot start summon " + move);
            }));
            shot(move.release() + 4, "summon_" + move.type().id + "_" + move.name());
            step(2, () -> server(sl -> {
                var phantoms = sl.getEntitiesOfClass(PhantomEntity.class, servant.getBoundingBox().inflate(42));
                if (phantoms.isEmpty()) throw new IllegalStateException("No phantom spawned for " + move);
                LOG.info("[AutoTest] {} {} spawned {} phantoms", move.type().id, move.name(), phantoms.size());
            }));
        }
    }

    private static void caladbolgBlastReview() {
        int x = 32, z = 32;
        net.minecraft.world.entity.Mob[] near = new net.minecraft.world.entity.Mob[1];
        net.minecraft.world.entity.Mob[] far = new net.minecraft.world.entity.Mob[1];
        Minecraft.getInstance().options.hideGui = true;
        camera(0, x, z, 13, 6, 8, 0, 2, 9);
        canonCast(ServantType.EMIYA, "skill2", x, z, 12);
        step(1, () -> server(sl -> {
            near[0] = EntityType.HUSK.create(sl);
            far[0] = EntityType.HUSK.create(sl);
            if (near[0] == null || far[0] == null) throw new IllegalStateException("Missing blast controls");
            near[0].moveTo(x + 3, groundY, z + 12, 0, 0);
            far[0].moveTo(x + 10, groundY, z + 12, 0, 0);
            for (var mob : new net.minecraft.world.entity.Mob[]{near[0], far[0]}) {
                mob.setNoAi(true);
                mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(160);
                mob.setHealth(160);
                sl.addFreshEntity(mob);
            }
        }));
        shot(12, "caladbolg_bow_draw");
        shot(14, "caladbolg_violet_blast");
        step(4, () -> server(sl -> {
            assertCanonDamage("Caladbolg II");
            if (near[0].getHealth() >= 160 || far[0].getHealth() != 160)
                throw new IllegalStateException("Caladbolg's blast hit the wrong area");
            LOG.info("[CaladbolgBlastReview] Target and nearby enemy hit, distant enemy unharmed");
        }));
    }

    private static void ubwHorizonReview() {
        int x = 32, z = 32;
        Minecraft.getInstance().options.hideGui = true;
        camera(0, x, z, -10, 4, 4, 2, 3, 7);
        canonCast(ServantType.EMIYA, "np", x, z, 12);
        shot(55, "ubw_horizon_gears");
        shot(30, "ubw_horizon_volley");
        step(4, () -> server(sl -> assertCanonDamage("Unlimited Blade Works")));
        shot(70, "ubw_horizon_closed");
    }

    private static void excaliburChargeReview() {
        int x = 32, z = 32;
        Minecraft.getInstance().options.hideGui = true;
        camera(0, x, z, 13, 7, 18, 0, 5, 0);
        step(30, () -> server(sl -> run(sl, "time set 13100")));
        canonCast(ServantType.ARTHUR, "np", x, z, 20);
        shot(30, "excalibur_charge_blade");
        shot(32, "excalibur_charge_release");
        step(3, () -> server(sl -> assertCanonDamage("Excalibur")));
    }

    private static void vaultCanopyReview() {
        int x = 32, z = 32;
        Minecraft.getInstance().options.hideGui = true;
        camera(0, x, z, 15, 8, 20, 0, 6, 0);
        canonCast(ServantType.GILGAMESH, "skill1", x, z, 100);
        step(1, () -> server(sl -> {
            dummy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(5000);
            dummy.setHealth(5000);
        }));
        shot(14, "vault_canopy_first_wave");
        step(1, () -> server(sl -> assertVaultWeapons(sl, 40)));
        shot(7, "vault_canopy_second_wave");
        step(1, () -> server(sl -> assertVaultWeapons(sl, 80)));
        shot(7, "vault_canopy_third_wave");
        step(1, () -> server(sl -> assertVaultWeapons(sl, 120)));
        step(60, () -> server(sl -> {
            if (dummy.getHealth() >= 5000) throw new IllegalStateException("Vault volley did not damage its target");
            LOG.info("[VaultCanopyReview] Three 40-weapon waves spawned and hit");
        }));
    }

    private static void assertVaultWeapons(ServerLevel level, int expected) {
        long count = level.getEntitiesOfClass(GateWeaponEntity.class, servant.getBoundingBox().inflate(140),
                weapon -> weapon.getOwner() == servant).size();
        if (count < expected) throw new IllegalStateException("Expected at least " + expected + " vault weapons, got " + count);
    }

    private static void eaPressureReview() {
        int x = 32, z = 32;
        Minecraft.getInstance().options.hideGui = true;
        camera(0, x, z, 6.5, 4.5, 10, 0, 1.8, 0);
        step(40, () -> server(sl -> run(sl, "time set 13100")));
        canonCast(ServantType.GILGAMESH, "np", x, z, 15);
        shot(21, "ea_pressure_charge");
        shot(17, "ea_pressure_release");
        step(3, () -> server(sl -> assertCanonDamage("Enuma Elish")));
    }

    private static void canonicalCombatReview() {
        int x = 32, z = 32;
        Minecraft.getInstance().options.hideGui = true;
        camera(0, x, z, 6.5, 5.4, 15, 0, 2.9, 0.5);
        step(54, () -> server(sl -> run(sl, "time set 13100")));
        canonCast(ServantType.GILGAMESH, "skill1", x, z, 18);
        shot(15, "gilgamesh_24_gates");
        step(1, () -> server(sl -> {
            int projectiles = sl.getEntitiesOfClass(GateWeaponEntity.class, servant.getBoundingBox().inflate(22)).size();
            if (projectiles < 24) throw new IllegalStateException("Gate of Babylon spawned only " + projectiles + " weapons");
            LOG.info("[AutoTest] Gate of Babylon spawned at least 24 weapons");
        }));
        camera(0, x, z, 11, 5.1, -1, 0, 2.8, 7);
        shot(14, "gilgamesh_weapons_in_flight");
        step(16, () -> server(sl -> assertCanonDamage("Gate of Babylon")));

        camera(0, x, z, 15, 7, 4, 0, 3, 7);
        canonCast(ServantType.ENKIDU, "np", x, z, 16);
        shot(21, "enkidu_garden_charge");
        shot(16, "enkidu_golden_lance");
        shot(11, "enkidu_binding_impact");
        step(3, () -> server(sl -> {
            assertCanonDamage("Enkidu's Enuma Elish");
            if (!dummy.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) throw new IllegalStateException("Enkidu did not bind the target");
        }));

        camera(0, x, z, 13, 6.5, 3, 0, 3.1, 7);
        canonCast(ServantType.MEDUSA, "np", x, z, 15);
        shot(21, "medusa_pegasus_rise");
        step(1, () -> server(sl -> {
            if (!(servant.getVehicle() instanceof PegasusEntity)) throw new IllegalStateException("Medusa did not mount Pegasus");
        }));
        shot(16, "medusa_bellerophon_dive");
        shot(8, "medusa_bellerophon_impact");
        step(7, () -> server(sl -> {
            assertCanonDamage("Bellerophon");
            if (servant.isPassenger()) throw new IllegalStateException("Bellerophon did not dismount");
        }));

        camera(0, x, z, 9.5, 4.8, 4, 0, 2.6, 7);
        canonCast(ServantType.CU_CHULAINN, "np", x, z, 18);
        shot(13, "cu_throw_windup");
        shot(10, "cu_gae_bolg_in_flight");
        step(1, () -> server(sl -> {
            if (sl.getEntitiesOfClass(ThrownSpearEntity.class, servant.getBoundingBox().inflate(22)).size() != 1) {
                throw new IllegalStateException("Gae Bolg was not an actual thrown spear");
            }
        }));
        shot(10, "cu_gae_bolg_impact");
        step(3, () -> server(sl -> assertCanonDamage("Gae Bolg")));

        camera(0, x, z, 6.5, 2.7, 2.9, 0, 1.3, 3.6);
        canonCast(ServantType.HASSAN, "np", x, z, 7);
        shot(22, "hassan_zabaniya_reach");
        shot(12, "hassan_pseudo_heart");
        shot(8, "hassan_zabaniya_crush");
        step(3, () -> server(sl -> assertCanonDamage("Zabaniya")));
        canonCast(ServantType.HASSAN, "skill2", x, z, 7);
        step(16, () -> server(sl -> {
            if (!servant.hasEffect(MobEffects.DAMAGE_BOOST)) throw new IllegalStateException("Self-Modification did not strengthen Hassan");
        }));

        camera(0, x, z, 8.5, 3.8, 3, 0, 1.8, 5.5);
        canonCast(ServantType.EMIYA, "skill2", x, z, 18);
        shot(13, "emiya_caladbolg_draw");
        step(6, () -> server(sl -> {
            var arrow = sl.getEntitiesOfClass(GateWeaponEntity.class, servant.getBoundingBox().inflate(24),
                    weapon -> weapon.weapon() == GateWeaponEntity.CALADBOLG);
            if (arrow.size() != 1) throw new IllegalStateException("Caladbolg II arrow was not launched");
        }));
        shot(3, "emiya_caladbolg_arrow");
        shot(11, "emiya_caladbolg_impact");
        step(3, () -> server(sl -> assertCanonDamage("Caladbolg II")));
    }

    private static void rosterMechanicsReview() {
        int x = 32, z = 32;
        camera(0, x, z, 6.5, 3, 4.5, 0, 1.5, 2.4);
        canonCast(ServantType.MEDEA, "np", x, z, 3);
        step(2, () -> server(sl -> dummy.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 2))));
        shot(25, "medea_rule_breaker");
        step(2, () -> server(sl -> {
            assertCanonDamage("Rule Breaker");
            if (dummy.hasEffect(MobEffects.DAMAGE_RESISTANCE)) throw new IllegalStateException("Rule Breaker did not dispel");
        }));

        camera(0, x, z, 6.5, 3, 3.5, 0, 1.5, 2.4);
        canonCast(ServantType.DIARMUID, "np", x, z, 3);
        step(2, () -> server(sl -> {
            dummy.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120));
            dummy.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.WEAKNESS, 120));
        }));
        shot(16, "diarmuid_red_spear");
        shot(12, "diarmuid_yellow_spear");
        step(2, () -> server(sl -> {
            assertCanonDamage("Gáe Dearg and Gáe Buidhe");
            if (dummy.hasEffect(MobEffects.MOVEMENT_SPEED) || !dummy.hasEffect(MobEffects.WEAKNESS)
                    || !dummy.hasEffect(com.grailwar.registry.GWEffects.THORN_CURSE)) throw new IllegalStateException("Dual spear effects incorrect");
        }));

        camera(0, x, z, 8.5, 4, 6.5, 0, 1.8, 3);
        canonCast(ServantType.ROBIN_HOOD, "np", x, z, 7, EntityType.PIG);
        step(2, () -> server(sl -> {
            servant.setRogue(true);
            dummy.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.POISON, 180));
        }));
        shot(25, "robin_yew_bow_poison");
        step(2, () -> server(sl -> {
            assertCanonDamage("Yew Bow");
            if (!dummy.hasEffect(MobEffects.POISON) || dummy.getHealth() > 125) throw new IllegalStateException("Yew Bow did not amplify poison");
        }));

        camera(0, x, z, 8, 4.8, 5, 0, 1.9, 2.4);
        canonCast(ServantType.JACK, "np", x, z, 4);
        shot(27, "jack_from_hell_form");
        step(1, () -> server(sl -> {
            if (!servant.hasFlag(ServantEntity.F_EMPOWERED)) throw new IllegalStateException("Jack did not transform");
        }));
        shot(14, "jack_from_hell_claws");
        step(45, () -> server(sl -> {
            assertCanonDamage("From Hell");
            if (servant.hasFlag(ServantEntity.F_EMPOWERED)) throw new IllegalStateException("Jack did not return to normal");
        }));

        camera(0, x, z, 7.5, 3.5, 8, 0, 1.6, 2);
        canonCast(ServantType.ANGRA_MAINYU, "np", x, z, 4);
        step(18, () -> server(sl -> {
            if (!servant.hurt(sl.damageSources().mobAttack(dummy), 28)) throw new IllegalStateException("Angra did not take the marked enemy’s hit");
        }));
        shot(32, "angra_verg_avesta_return");
        step(2, () -> server(sl -> assertCanonDamage("Verg Avesta")));

        camera(0, x, z, 5, 2.8, 8, 0, 1.4, 0.6);
        step(2, () -> server(sl -> {
            servant.discard();
            dummy.discard();
            servant = ServantType.DUMAS.entityType().create(sl);
            if (servant == null) throw new IllegalStateException("Dumas could not spawn");
            servant.moveTo(x, groundY, z, 0, 0);
            servant.devStripAi();
            if (!sl.addFreshEntity(servant)) throw new IllegalStateException("Dumas spawn refused");
            servant.setNp(100);
            if (servant.releaseNoblePhantasmNow(null) || servant.getNp() != 100) {
                throw new IllegalStateException("Dumas spent charge without a Master");
            }
            var owner = player(sl);
            servant.setOwnerUUID(owner.getUUID());
            MasterManager.data(owner).bind(ServantType.DUMAS);
            MasterManager.data(owner).setServantUuid(servant.getUUID());
            if (!servant.releaseNoblePhantasmNow(null)) throw new IllegalStateException("Dumas refused to write for the nearby Master");
        }));
        shot(27, "dumas_writes_hero");
        step(2, () -> server(sl -> {
            var owner = player(sl);
            if (!owner.hasEffect(MobEffects.DAMAGE_BOOST) || !owner.hasEffect(MobEffects.DAMAGE_RESISTANCE)
                    || !owner.hasEffect(MobEffects.MOVEMENT_SPEED)) throw new IllegalStateException("Dumas did not empower his Master");
            LOG.info("[RosterMechanics] Dispel, unhealing wound, poison detonation, demonic form, damage reflection and Master support passed");
        }));
    }

    private static void combatStyleReview() {
        int x = 32, z = 32;
        step(4, () -> server(sl -> run(sl, "time set 12600")));
        camera(0, x, z, 7, 4, 6, 0, 1.4, 3);
        canonCast(ServantType.ARTHUR, "attack1", x, z, 5, EntityType.HUSK);
        step(2, () -> server(sl -> {
            var owner = player(sl);
            servant.endAction();
            servant.setOwnerUUID(owner.getUUID());
            MasterManager.data(owner).bind(ServantType.ARTHUR);
            MasterManager.data(owner).setServantUuid(servant.getUUID());
            MasterManager.togglePossession(owner, servant);
        }));
        step(5, () -> server(sl -> {
            var owner = player(sl);
            MasterManager.handleCommand(owner, ServantCommand.BASIC_ADVANCE, dummy.getId());
            if (servant.currentAction() == null || !servant.currentAction().name.equals("attack_advance")) {
                throw new IllegalStateException("Forward attack input did not start footwork");
            }
            owner.stopRiding();
        }));
        shot(5, "arthur_advance_step");
        shot(10, "arthur_advance_strike");
        step(2, () -> server(sl -> {
            if (servant.getZ() < z + 1.25) throw new IllegalStateException("Advancing attack did not close the gap");
            assertCanonDamage("Advancing attack");
        }));

        canonCast(ServantType.ARTHUR, "attack_flank", x, z, 3);
        shot(6, "arthur_flanking_step");
        shot(10, "arthur_flanking_strike");
        step(2, () -> server(sl -> {
            if (Math.abs(servant.getX() - x) < 1.2) throw new IllegalStateException("Flanking attack did not move sideways");
            assertCanonDamage("Flanking attack");
        }));

        camera(0, x, z, 8, 4, 5.8, 0, 1.6, 4);
        canonCast(ServantType.ROBIN_HOOD, "attack3", x, z, 22, EntityType.PIG);
        shot(8, "robin_arrow_in_flight");
        step(1, () -> server(sl -> {
            var arrows = sl.getEntitiesOfClass(com.grailwar.entity.proj.MagicBoltEntity.class,
                    servant.getBoundingBox().inflate(30), bolt -> bolt.isArrow() && bolt.getOwner() == servant);
            if (arrows.size() != 1) throw new IllegalStateException("Robin did not fire a physical projectile");
        }));
        shot(7, "robin_poisoned_power_shot");
        step(3, () -> server(sl -> {
            assertCanonDamage("Robin’s power shot");
            if (!dummy.hasEffect(MobEffects.POISON)) throw new IllegalStateException("Robin's power shot did not poison");
        }));

        canonCast(ServantType.ORION, "attack2", x, z, 13);
        shot(5, "orion_spread_shot");
        step(1, () -> server(sl -> {
            var arrows = sl.getEntitiesOfClass(com.grailwar.entity.proj.MagicBoltEntity.class,
                    servant.getBoundingBox().inflate(30), bolt -> bolt.isArrow() && bolt.getOwner() == servant);
            if (arrows.size() != 3) throw new IllegalStateException("Orion spread shot did not launch three arrows");
        }));
        step(8, () -> server(sl -> assertCanonDamage("Orion’s spread shot")));

        camera(0, x, z, 12, 5.1, 4, 0, 2, 7);
        canonCast(ServantType.ALTERA, "np", x, z, 12);
        shot(15, "altera_three_color_blade");
        shot(16, "altera_photon_ray");
        step(7, () -> server(sl -> {
            assertCanonDamage("Photon Ray");
            if (servant.getZ() < z + 14) throw new IllegalStateException("Altera did not rush through the target");
        }));

        camera(0, x, z, 14, 6.1, 4, 0, 2.1, 8);
        canonCast(ServantType.KARNA, "np", x, z, 17);
        shot(17, "karna_armor_releases");
        shot(16, "karna_divine_spear");
        shot(6, "karna_spear_in_flight");
        shot(9, "karna_vasavi_shakti_impact");
        step(4, () -> server(sl -> assertCanonDamage("Vasavi Shakti")));

        camera(0, x, z, 14, 5.1, 4, 0, 2, 8);
        canonCast(ServantType.MORDRED, "np", x, z, 15);
        shot(16, "mordred_red_lightning");
        shot(13, "mordred_clarent_release");
        step(3, () -> server(sl -> assertCanonDamage("Clarent Blood Arthur")));

        camera(0, x, z, 13, 7.1, 9, 0, 2.8, 2.5);
        canonCast(ServantType.FRAN, "np", x, z, 4);
        shot(30, "frankenstein_blasted_tree");
        step(2, () -> server(sl -> assertCanonDamage("Blasted Tree")));

        camera(0, x, z, 18, 10, 18, 0, 7.5, 1);
        canonCast(ServantType.SEMIRAMIS, "np", x, z, 5);
        shot(40, "semiramis_hanging_gardens");
        shot(19, "semiramis_garden_bombardment");
        step(2, () -> server(sl -> {
            assertCanonDamage("Hanging Gardens");
            LOG.info("[CombatStyle] Advancing and flanking hits, projectiles and five new spell releases passed");
        }));
    }

    private static void shikiRyougiReview() {
        int x = 32, z = 32;
        camera(0, x, z, 8, 4, 11, 0, 1.5, 5);
        canonCast(ServantType.SHIKI_RYOUGI, "np", x, z, 7);
        step(2, () -> server(sl -> {
            dummy.getAttribute(Attributes.ARMOR).setBaseValue(30);
            dummy.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 4));
            chariotBystander = EntityType.HUSK.create(sl);
            if (chariotBystander == null) throw new IllegalStateException("Death-line bystander unavailable");
            chariotBystander.moveTo(x + 3, groundY, z + 7, 0, 0);
            chariotBystander.setNoAi(true);
            chariotBystander.getAttribute(Attributes.MAX_HEALTH).setBaseValue(160);
            chariotBystander.setHealth(160);
            sl.addFreshEntity(chariotBystander);
        }));
        shot(13, "shiki_death_lines");
        step(1, () -> server(sl -> {
            if (dummy.getHealth() < 160) throw new IllegalStateException("Mystic Eyes hit before the cut");
        }));
        shot(12, "shiki_death_cut");
        step(2, () -> server(sl -> {
            assertCanonDamage("Mystic Eyes of Death Perception");
            if (!dummy.hasEffect(MobEffects.DAMAGE_RESISTANCE)) throw new IllegalStateException("Death cut removed resistance");
            if (dummy.hasEffect(com.grailwar.registry.GWEffects.THORN_CURSE)) throw new IllegalStateException("Death cut applied unrelated curse");
            if (chariotBystander.getHealth() < 160) throw new IllegalStateException("Death cut hit a bystander");
            LOG.info("[ShikiRyougiReview] Single cut bypassed armor and resistance without removing them");
        }));
        canonCast(ServantType.SHIKI_RYOUGI, "np", x, z, 7);
        step(2, () -> server(sl -> {
            for (int dx = -2; dx <= 2; dx++) for (int dy = 0; dy < 4; dy++) {
                sl.setBlockAndUpdate(BlockPos.containing(x + dx, groundY + dy, z + 4),
                        net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            }
        }));
        step(35, () -> server(sl -> {
            if (dummy.getHealth() < 160 || servant.getZ() > z + 2) throw new IllegalStateException("Death cut passed through a wall");
            LOG.info("[ShikiRyougiReview] Wall blocked the approach and cut");
            for (int dx = -2; dx <= 2; dx++) for (int dy = 0; dy < 4; dy++) {
                sl.setBlockAndUpdate(BlockPos.containing(x + dx, groundY + dy, z + 4),
                        net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            }
        }));
    }

    private static void jeanneReview() {
        int x = 32, z = 32;
        ServantEntity[] allies = new ServantEntity[2];
        camera(0, x, z, 9, 5, 12, 0, 2.5, 0);
        canonCast(ServantType.JEANNE, "np", x, z, 6);
        step(2, () -> server(sl -> {
            for (int i = 0; i < 2; i++) {
                allies[i] = ServantType.ARTHUR.entityType().create(sl);
                if (allies[i] == null) throw new IllegalStateException("Jeanne ally unavailable");
                allies[i].moveTo(x + (i == 0 ? 3 : 16), groundY, z, 0, 0);
                allies[i].devStripAi();
                sl.addFreshEntity(allies[i]);
                allies[i].addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.WEAKNESS, 200));
                allies[i].addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.DAMAGE_BOOST, 200));
            }
            servant.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.WEAKNESS, 200));
            dummy.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.WEAKNESS, 200));
        }));
        shot(13, "jeanne_banner_raised");
        step(1, () -> server(sl -> {
            if (servant.hasEffect(MobEffects.DAMAGE_RESISTANCE) || allies[0].hasEffect(MobEffects.DAMAGE_RESISTANCE)) {
                throw new IllegalStateException("Holy flag protected before activation");
            }
        }));
        shot(12, "jeanne_banner_barrier");
        step(2, () -> server(sl -> {
            if (!servant.hasEffect(MobEffects.DAMAGE_RESISTANCE) || !allies[0].hasEffect(MobEffects.DAMAGE_RESISTANCE)) {
                throw new IllegalStateException("Holy flag did not protect Jeanne and her ally");
            }
            if (allies[1].hasEffect(MobEffects.DAMAGE_RESISTANCE) || dummy.hasEffect(MobEffects.DAMAGE_RESISTANCE)) {
                throw new IllegalStateException("Holy flag protected an outsider or enemy");
            }
            if (servant.hasEffect(MobEffects.WEAKNESS) || allies[0].hasEffect(MobEffects.WEAKNESS)
                    || !allies[0].hasEffect(MobEffects.DAMAGE_BOOST) || !dummy.hasEffect(MobEffects.WEAKNESS)) {
                throw new IllegalStateException("Holy flag cleansed the wrong effects or entities");
            }
            float selfHealth = servant.getHealth(), allyHealth = allies[0].getHealth();
            servant.hurt(sl.damageSources().mobAttack(dummy), 15);
            allies[0].hurt(sl.damageSources().mobAttack(dummy), 15);
            if (servant.getHealth() < selfHealth || allies[0].getHealth() < allyHealth) {
                throw new IllegalStateException("Holy flag failed to block ordinary damage");
            }
            LOG.info("[JeanneReview] Flag protected caster and ally, cleansed debuffs and spared enemies");
        }));
        step(90, () -> server(sl -> {
            if (servant.hasEffect(MobEffects.DAMAGE_RESISTANCE) || allies[0].hasEffect(MobEffects.DAMAGE_RESISTANCE)) {
                throw new IllegalStateException("Holy flag protection outlasted the effect");
            }
            LOG.info("[JeanneReview] Flag protection expired");
            for (ServantEntity ally : allies) ally.discard();
        }));
    }

    private static void astolfoReview() {
        int x = 32, z = 32;
        camera(0, x, z, 8, 4, 10, 0, 1.5, 0);
        canonCast(ServantType.ASTOLFO, "np", x, z, 7);
        step(2, () -> server(sl -> {
            dummy.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 0));
            chariotBystander = EntityType.HUSK.create(sl);
            if (chariotBystander == null) throw new IllegalStateException("Horn bystander unavailable");
            chariotBystander.moveTo(x + 9, groundY, z, 0, 0);
            chariotBystander.setNoAi(true);
            chariotBystander.getAttribute(Attributes.MAX_HEALTH).setBaseValue(160);
            chariotBystander.setHealth(160);
            sl.addFreshEntity(chariotBystander);
        }));
        shot(12, "astolfo_horn_deploy");
        step(2, () -> server(sl -> {
            if (dummy.getHealth() < 160) throw new IllegalStateException("Horn hit before sounding");
        }));
        shot(9, "astolfo_horn_wave");
        step(2, () -> server(sl -> {
            assertCanonDamage("La Black Luna");
            if (!dummy.hasEffect(MobEffects.CONFUSION)) throw new IllegalStateException("Horn did not confuse the target");
            if (!dummy.hasEffect(MobEffects.DAMAGE_BOOST)) throw new IllegalStateException("Horn wrongly dispelled a buff");
            if (chariotBystander.getHealth() < 160) throw new IllegalStateException("Horn hit outside its forward arc");
            LOG.info("[AstolfoReview] Horn confused target without dispelling buffs or hitting outside arc");
        }));
        canonCast(ServantType.ASTOLFO, "np", x, z, 7);
        step(2, () -> server(sl -> {
            for (int dx = -2; dx <= 2; dx++) for (int dy = 0; dy < 4; dy++) {
                sl.setBlockAndUpdate(BlockPos.containing(x + dx, groundY + dy, z + 4),
                        net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            }
        }));
        step(28, () -> server(sl -> {
            if (dummy.getHealth() < 160) throw new IllegalStateException("Horn struck through a wall");
            LOG.info("[AstolfoReview] Wall blocked the horn");
            for (int dx = -2; dx <= 2; dx++) for (int dy = 0; dy < 4; dy++) {
                sl.setBlockAndUpdate(BlockPos.containing(x + dx, groundY + dy, z + 4),
                        net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            }
        }));
        canonCast(ServantType.ASTOLFO, "skill2", x, z, 7);
        step(2, () -> server(sl -> dummy.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.DAMAGE_BOOST, 400))));
        shot(8, "astolfo_spellbook");
        step(8, () -> server(sl -> {
            if (dummy.hasEffect(MobEffects.DAMAGE_BOOST)) throw new IllegalStateException("Spellbook failed to dispel enhancement");
            if (dummy.getHealth() < 160) throw new IllegalStateException("Spellbook caused unrelated damage");
            LOG.info("[AstolfoReview] Spellbook dispelled enhancement without damaging target");
        }));
        canonCast(ServantType.ASTOLFO, "skill2", x, z, 7, ServantType.MEDEA.entityType());
        step(2, () -> server(sl -> {
            ServantEntity caster = (ServantEntity) dummy;
            caster.setRogue(true);
            caster.devStripAi();
            var action = caster.actionList().stream().filter(a -> a.name.equals("np")).findFirst().orElseThrow();
            if (!caster.startAction(action, servant) || !caster.isCinematic()) {
                throw new IllegalStateException("Caster did not begin an interruptible NP");
            }
        }));
        step(18, () -> server(sl -> {
            if (((ServantEntity) dummy).isCinematic()) throw new IllegalStateException("Spellbook failed to interrupt Caster NP");
            LOG.info("[AstolfoReview] Spellbook interrupted Caster NP");
        }));
    }

    private static void cielReview() {
        int x = 32, z = 32;
        camera(0, x, z, 10, 5, 12, 0, 2.2, 0);
        canonCast(ServantType.CIEL, "np", x, z, 14);
        step(2, () -> server(sl -> {
            if (servant.actionList().stream().filter(a -> a.name.equals("np")).count() != 1) {
                throw new IllegalStateException("Ciel inherited another servant's NP");
            }
            chariotBystander = EntityType.HUSK.create(sl);
            if (chariotBystander == null) throw new IllegalStateException("Scripture bystander unavailable");
            chariotBystander.moveTo(x + 4, groundY, z + 14, 0, 0);
            chariotBystander.setNoAi(true);
            chariotBystander.getAttribute(Attributes.MAX_HEALTH).setBaseValue(160);
            chariotBystander.setHealth(160);
            sl.addFreshEntity(chariotBystander);
        }));
        shot(35, "ciel_scripture_deploy");
        step(1, () -> server(sl -> {
            if (dummy.getHealth() < 160) throw new IllegalStateException("Scripture hit before firing");
        }));
        shot(21, "ciel_scripture_shot");
        camera(0, x, z, 8, 4, 18, 0, 1.5, 14);
        shot(8, "ciel_scripture_impact");
        step(3, () -> server(sl -> {
            assertCanonDamage("Seventh Holy Scripture");
            if (chariotBystander.getHealth() < 160) throw new IllegalStateException("Scripture hit an off-path target");
            LOG.info("[CielReview] Single target and unique action passed");
        }));
        canonCast(ServantType.CIEL, "np", x, z, 14);
        step(2, () -> server(sl -> {
            for (int dx = -2; dx <= 2; dx++) for (int dy = 0; dy < 4; dy++) {
                sl.setBlockAndUpdate(BlockPos.containing(x + dx, groundY + dy, z + 7),
                        net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            }
        }));
        step(82, () -> server(sl -> {
            if (dummy.getHealth() < 160) throw new IllegalStateException("Scripture struck through a wall");
            LOG.info("[CielReview] Wall blocked the shot");
            for (int dx = -2; dx <= 2; dx++) for (int dy = 0; dy < 4; dy++) {
                sl.setBlockAndUpdate(BlockPos.containing(x + dx, groundY + dy, z + 7),
                        net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            }
        }));
    }

    private static void arcueidReview() {
        int x = 32, z = 32;
        float[] healthAfterImpact = {0};
        camera(0, x, z, 12, 6, 16, 0, 4, 0);
        canonCast(ServantType.ARCUEID, "np", x, z, 8);
        step(2, () -> server(sl -> {
            chariotBystander = EntityType.HUSK.create(sl);
            if (chariotBystander == null) throw new IllegalStateException("Moon field bystander unavailable");
            chariotBystander.moveTo(x + 25, groundY, z + 8, 0, 0);
            chariotBystander.setNoAi(true);
            chariotBystander.getAttribute(Attributes.MAX_HEALTH).setBaseValue(160);
            chariotBystander.setHealth(160);
            sl.addFreshEntity(chariotBystander);
        }));
        shot(35, "arcueid_moon_and_petals");
        step(1, () -> server(sl -> {
            if (dummy.getHealth() < 160) throw new IllegalStateException("Marble Phantasm hit before impact");
        }));
        shot(42, "arcueid_impact");
        step(10, () -> server(sl -> {
            assertCanonDamage("Marble Phantasm");
            healthAfterImpact[0] = dummy.getHealth();
            if (chariotBystander.getHealth() < 160) throw new IllegalStateException("Marble Phantasm hit a distant enemy");
        }));
        shot(45, "arcueid_lunar_flower_field");
        step(15, () -> server(sl -> {
            if (dummy.isAlive() && dummy.getHealth() < healthAfterImpact[0]) {
                throw new IllegalStateException("Marble Phantasm repeated its impact");
            }
            LOG.info("[ArcueidReview] Timed impact, distance and no repeated damage passed");
        }));
    }

    private static void godHandReview() {
        int x = 32, z = 32;
        camera(0, x, z, 8, 5, 10, 0, 1.5, 0);
        canonCast(ServantType.HERACLES, "attack1", x, z, 7);
        step(3, () -> server(sl -> {
            servant.endAction();
            supportAlly = ServantType.GILGAMESH.entityType().create(sl);
            if (supportAlly == null) throw new IllegalStateException("God Hand attacker unavailable");
            supportAlly.moveTo(x + 6, groundY, z, 90, 0);
            supportAlly.devStripAi();
            sl.addFreshEntity(supportAlly);
            supportAlly.setTarget(servant);
            godHandFirstWeapon = new GateWeaponEntity(sl, supportAlly, 0, 10000, servant, 0);
            servant.setHealth(1);
            if (!servant.hurt(supportAlly.magicSource(godHandFirstWeapon), 10000) || !servant.isAlive()) {
                throw new IllegalStateException("God Hand did not revive Heracles");
            }
        }));
        shot(9, "heracles_god_hand_revive");
        step(2, () -> server(sl -> {
            var repeat = supportAlly.magicSource(godHandFirstWeapon);
            if (servant.hurt(repeat, 10000)) throw new IllegalStateException("God Hand did not resist the same attack");
            var saved = new net.minecraft.nbt.CompoundTag();
            servant.addAdditionalSaveData(saved);
            if (saved.getInt("GodHandLives") != 10) throw new IllegalStateException("God Hand used the wrong number of lives");
            ServantEntity restored = ServantType.HERACLES.entityType().create(sl);
            if (restored == null) throw new IllegalStateException("God Hand restore actor unavailable");
            restored.readAdditionalSaveData(saved);
            restored.moveTo(x + 3, groundY, z, 0, 0);
            sl.addFreshEntity(restored);
            supportAlly.setTarget(restored);
            if (restored.hurt(repeat, 10000)) throw new IllegalStateException("God Hand immunity was not saved");
            var restoredTag = new net.minecraft.nbt.CompoundTag();
            restored.addAdditionalSaveData(restoredTag);
            if (restoredTag.getInt("GodHandLives") != 10) throw new IllegalStateException("God Hand lives were not saved");
            restored.discard();
            supportAlly.setTarget(servant);
            for (int i = 0; i < 10; i++) {
                var differentWeapon = new GateWeaponEntity(sl, supportAlly, i % 5, 10000, servant, 0);
                servant.setHealth(1);
                if (!servant.hurt(supportAlly.magicSource(differentWeapon), 10000) || !servant.isAlive()) {
                    throw new IllegalStateException("God Hand failed resurrection " + (i + 2));
                }
            }
            var spent = new net.minecraft.nbt.CompoundTag();
            servant.addAdditionalSaveData(spent);
            if (spent.getInt("GodHandLives") != 0) throw new IllegalStateException("God Hand should have no lives left");
            var finalWeapon = new GateWeaponEntity(sl, supportAlly, 0, 10000, servant, 0);
            servant.setHealth(1);
            servant.hurt(supportAlly.magicSource(finalWeapon), 10000);
            if (servant.isAlive()) throw new IllegalStateException("God Hand survived a twelfth distinct lethal attack");
            LOG.info("[GodHandReview] Eleven revivals, attack resistance, persistence and final death passed");
        }));
    }

    private static void berserkerLancelotReview() {
        int x = 32, z = 32;
        camera(0, x, z, 9, 4.5, 11, 0, 1.3, 3);
        canonCast(ServantType.LANCELOT_BERSERKER, "np", x, z, 7);
        step(2, () -> server(sl -> {
            chariotBystander = EntityType.HUSK.create(sl);
            if (chariotBystander == null) throw new IllegalStateException("Berserker bystander unavailable");
            chariotBystander.moveTo(x, groundY, z + 28, 0, 0);
            chariotBystander.setNoAi(true);
            chariotBystander.getAttribute(Attributes.MAX_HEALTH).setBaseValue(160);
            chariotBystander.setHealth(160);
            sl.addFreshEntity(chariotBystander);
        }));
        shot(12, "berserker_arondight_draw");
        step(1, () -> server(sl -> {
            if (!servant.hasFlag(ServantEntity.F_REVEALED)) throw new IllegalStateException("Arondight was not drawn");
            if (dummy.getHealth() < 160) throw new IllegalStateException("Arondight hit before the rush");
        }));
        shot(15, "berserker_arondight_rush");
        shot(20, "berserker_arondight_combo");
        step(7, () -> server(sl -> {
            assertCanonDamage("Arondight");
            if (chariotBystander.getHealth() < 160) throw new IllegalStateException("Arondight hit a distant enemy");
            if (!sl.getEntitiesOfClass(GateWeaponEntity.class, servant.getBoundingBox().inflate(32)).isEmpty()) {
                throw new IllegalStateException("Arondight spawned unrelated gate weapons");
            }
            servant.endAction();
            if (servant.hasFlag(ServantEntity.F_REVEALED)) throw new IllegalStateException("Arondight flag persisted on interruption");
        }));
        canonCast(ServantType.LANCELOT_BERSERKER, "np", x, z, 7);
        step(2, () -> server(sl -> {
            for (int dx = -2; dx <= 2; dx++) for (int dy = 0; dy < 3; dy++) {
                sl.setBlockAndUpdate(BlockPos.containing(x + dx, groundY + dy, z + 3),
                        net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            }
        }));
        shot(62, "berserker_arondight_wall");
        step(2, () -> server(sl -> {
            if (dummy.getHealth() < 160) throw new IllegalStateException("Arondight struck through a wall");
            for (int dx = -2; dx <= 2; dx++) for (int dy = 0; dy < 3; dy++) {
                sl.setBlockAndUpdate(BlockPos.containing(x + dx, groundY + dy, z + 3),
                        net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            }
            LOG.info("[BerserkerLancelotReview] Close swordplay, interruption and wall blocking passed");
        }));
        canonCast(ServantType.LANCELOT_BERSERKER, "skill2", x, z, 3);
        shot(19, "berserker_arondight_skill");
        step(2, () -> server(sl -> {
            assertCanonDamage("Arondight skill");
            if (chariotBystander.getHealth() < 160) throw new IllegalStateException("Arondight skill hit at beam range");
        }));
        step(15, () -> server(sl -> {
            if (servant.hasFlag(ServantEntity.F_REVEALED)) throw new IllegalStateException("Arondight skill did not clean up");
            LOG.info("[BerserkerLancelotReview] Arondight skill and cleanup passed");
        }));
    }

    private static void iskandarReview() {
        int x = 32, z = 32;
        camera(0, x, z, 14, 6, -12, 0, 1.5, -6);
        canonCast(ServantType.ISKANDAR, "np", x, z, 25);
        step(2, () -> server(sl -> dummy.setInvulnerable(true)));
        shot(30, "iskandar_desert_army");
        step(3, () -> server(sl -> {
            var soldiers = sl.getEntitiesOfClass(com.grailwar.entity.misc.SpartoiEntity.class,
                    new AABB(BlockPos.containing(x, groundY, z)).inflate(32), soldier -> soldier.getSummoner() == servant);
            if (soldiers.size() != 50 || soldiers.stream().anyMatch(soldier -> !soldier.isHetairoi())) {
                throw new IllegalStateException("Expected 50 human army soldiers, got " + soldiers.size());
            }
            if (soldiers.stream().noneMatch(soldier -> soldier.getTarget() == dummy)) {
                throw new IllegalStateException("Army did not charge the enemy");
            }
        }));
        camera(0, x, z, 8, 4.5, -4, 0, 1.4, -4);
        shot(20, "iskandar_infantry");
        step(220, () -> server(sl -> {
            var soldiers = sl.getEntitiesOfClass(com.grailwar.entity.misc.SpartoiEntity.class,
                    new AABB(BlockPos.containing(x, groundY, z)).inflate(48), soldier -> soldier.getSummoner() == servant);
            if (!soldiers.isEmpty()) throw new IllegalStateException("Army persisted after the field ended");
            if (!sl.getBlockState(BlockPos.containing(x, groundY - 1, z)).is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK)) {
                throw new IllegalStateException("Army field modified the underlying terrain");
            }
            LOG.info("[IskandarReview] Human army charged, expired, and preserved terrain");
        }));
    }

    private static void vladReview() {
        int x = 32, z = 32;
        camera(0, x, z, 15, 8, 17, 0, 2.5, 10);
        canonCast(ServantType.VLAD_APOCRYPHA, "np", x, z, 10);
        step(2, () -> server(sl -> {
            chariotBystander = EntityType.HUSK.create(sl);
            if (chariotBystander == null) throw new IllegalStateException("Vlad bystander unavailable");
            chariotBystander.moveTo(x + 10, groundY, z + 10, 0, 0);
            chariotBystander.setNoAi(true);
            chariotBystander.getAttribute(Attributes.MAX_HEALTH).setBaseValue(160);
            chariotBystander.setHealth(160);
            sl.addFreshEntity(chariotBystander);
        }));
        shot(20, "vlad_rising_stakes");
        shot(25, "vlad_stakes_descend");
        shot(9, "vlad_stakes_impact");
        step(2, () -> server(sl -> {
            assertCanonDamage("Kazikli Bey");
            if (!dummy.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) throw new IllegalStateException("Stakes did not hinder the target");
            if (chariotBystander.getHealth() < 160) throw new IllegalStateException("Stake attack harmed an enemy outside its visual area");
        }));
        step(50, () -> server(sl -> {
            dummy.setHealth(160);
            dummy.removeAllEffects();
            dummy.setDeltaMovement(Vec3.ZERO);
        }));
        step(85, () -> server(sl -> {
            if (dummy.getHealth() < 160 || chariotBystander.getHealth() < 160) {
                throw new IllegalStateException("Kazikli Bey left permanent invisible damage");
            }
            LOG.info("[VladReview] Stakes struck their area and caused no permanent invisible damage");
        }));
    }

    private static void orionReview() {
        int x = 32, z = 32;
        camera(0, x, z, 10, 5.5, 12, 0, 3, 0);
        canonCast(ServantType.ORION, "np", x, z, 13);
        step(2, () -> server(sl -> {
            chariotBystander = EntityType.HUSK.create(sl);
            if (chariotBystander == null) throw new IllegalStateException("Orion bystander unavailable");
            chariotBystander.moveTo(x + 3, groundY, z + 10, 0, 0);
            chariotBystander.setNoAi(true);
            chariotBystander.getAttribute(Attributes.MAX_HEALTH).setBaseValue(160);
            chariotBystander.setHealth(160);
            sl.addFreshEntity(chariotBystander);
        }));
        shot(30, "orion_moon_and_bow");
        step(1, () -> server(sl -> {
            if (dummy.getHealth() < 160) throw new IllegalStateException("Orion damaged the target before release");
        }));
        shot(27, "orion_arrow_release");
        camera(0, x, z, 10, 5, 18, 0, 1.6, 13);
        shot(12, "orion_hearts_impact");
        step(2, () -> server(sl -> {
            assertCanonDamage("Tri-Star Amore Mio");
            if (!dummy.hasEffect(MobEffects.WEAKNESS)) throw new IllegalStateException("Moon arrow did not weaken its target");
            if (chariotBystander.getHealth() < 160) throw new IllegalStateException("Moon arrow harmed a bystander");
            LOG.info("[OrionReview] Arrow hit a single target and applied weakness");
        }));
        camera(0, x, z, 10, 5.5, 12, 0, 2, 6);
        canonCast(ServantType.ORION, "np", x, z, 13);
        step(2, () -> server(sl -> {
            for (int dx = -2; dx <= 2; dx++) for (int dy = 0; dy < 4; dy++) {
                sl.setBlockAndUpdate(BlockPos.containing(x + dx, groundY + dy, z + 7),
                        net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            }
        }));
        shot(78, "orion_wall_block");
        step(2, () -> server(sl -> {
            if (dummy.getHealth() < 160) throw new IllegalStateException("Moon arrow hit through a wall");
            LOG.info("[OrionReview] Wall stopped the arrow");
            for (int dx = -2; dx <= 2; dx++) for (int dy = 0; dy < 4; dy++) {
                sl.setBlockAndUpdate(BlockPos.containing(x + dx, groundY + dy, z + 7),
                        net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            }
            if (chariotBystander != null) chariotBystander.discard();
        }));
        canonCast(ServantType.ORION, "np", x, z, 13, ServantType.ARTHUR.entityType());
        step(2, () -> server(sl -> {
            ServantEntity target = (ServantEntity) dummy;
            target.setRogue(true);
            target.setNp(70);
        }));
        step(78, () -> server(sl -> {
            ServantEntity target = (ServantEntity) dummy;
            if (target.getNp() > 55) throw new IllegalStateException("Moon arrow did not reduce the target's NP");
            if (!target.hasEffect(MobEffects.WEAKNESS)) throw new IllegalStateException("Moon arrow did not weaken the servant");
            LOG.info("[OrionReview] Arrow reduced a servant's NP and attack power");
        }));
    }

    private static void achillesReview() {
        int x = 32, z = 32;
        camera(0, x, z, 13, 6, 11, 0, 1.5, 2);
        canonCast(ServantType.ACHILLES, "np", x, z, 11);
        step(2, () -> server(sl -> {
            chariotBystander = EntityType.HUSK.create(sl);
            if (chariotBystander == null) throw new IllegalStateException("Chariot bystander unavailable");
            chariotBystander.moveTo(x + 8, groundY, z + 7, 0, 0);
            chariotBystander.setNoAi(true);
            chariotBystander.getAttribute(Attributes.MAX_HEALTH).setBaseValue(160);
            chariotBystander.setHealth(160);
            sl.addFreshEntity(chariotBystander);
        }));
        shot(22, "achilles_three_horse_chariot");
        step(1, () -> server(sl -> {
            if (dummy.getHealth() < 160) throw new IllegalStateException("Chariot hit before charging");
        }));
        camera(0, x, z, 16, 7, 16, 0, 1.5, 10);
        shot(21, "achilles_charge");
        shot(27, "achilles_aftermath");
        step(2, () -> server(sl -> {
            assertCanonDamage("Troias Tragōidia");
            if (chariotBystander.getHealth() < 160) throw new IllegalStateException("Chariot harmed an enemy off its path");
            if (servant.getZ() < z + 15) throw new IllegalStateException("Chariot did not travel along its path");
            LOG.info("[AchillesReview] Three-horse charge hit its path and spared the bystander");
        }));
        canonCast(ServantType.ACHILLES, "np", x, z, 11);
        step(2, () -> server(sl -> {
            for (int dx = -3; dx <= 3; dx++) for (int dy = 0; dy < 4; dy++) {
                sl.setBlockAndUpdate(BlockPos.containing(x + dx, groundY + dy, z + 5),
                        net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            }
        }));
        shot(75, "achilles_wall_collision");
        step(2, () -> server(sl -> {
            if (dummy.getHealth() < 160) throw new IllegalStateException("Chariot hit through a wall");
            if (servant.getZ() > z + 1.5) throw new IllegalStateException("Chariot horses entered a wall");
            LOG.info("[AchillesReview] Wall blocked movement and damage");
        }));
    }

    /**
     * Every hero fires their Noble Phantasm alone on a clean field, captured while charging, at release and in the
     * aftermath. Pass np-gallery:id,id to film only some of them.
     */
    private static void npGallery(String filter) {
        int x = 32, z = 32;
        var wanted = filter.isEmpty() ? java.util.Set.<String>of() : java.util.Set.of(filter.split(","));
        camera(0, x, z, 12, 5.7, 11, 0, 2.5, 3);
        step(40, () -> server(sl -> {
            run(sl, "time set 6000");
            run(sl, "weather clear");
        }));
        for (ServantType type : ServantType.values()) {
            if (!wanted.isEmpty() && !wanted.contains(type.id)) continue;
            ServantEntity probe = type.entityType().create(Minecraft.getInstance().level);
            if (probe == null) continue;
            var np = probe.actionList().stream().filter(a -> a.name.equals("np")).findFirst().orElse(null);
            probe.discard();
            if (np == null) continue;
            int release = np.clash() != null ? np.clash().releaseTick() : Math.max(6, np.duration / 2);
            int charge = Math.max(4, release - 8);
            int after = Math.max(4, Math.min(np.duration - release, 22));
            step(2, () -> server(sl -> sl.getEntitiesOfClass(Entity.class,
                    new AABB(BlockPos.containing(x, groundY, z)).inflate(60), e -> !(e instanceof Player)).forEach(Entity::discard)));
            canonCast(type, "np", x, z, 7);
            shot(charge, "np_" + type.id + "_1charge");
            shot(release + 3 - charge, "np_" + type.id + "_2release");
            shot(after, "np_" + type.id + "_3after");
            step(Math.max(10, np.duration - release - after) + 40, () -> server(sl -> {
                if (servant != null) servant.endAction();
            }));
        }
        step(2, () -> LOG.info("[NpGallery] Filmed every Noble Phantasm"));
    }

    /** One reworked move filmed from a chosen angle at chosen ticks. */
    private record Take(ServantType type, String move, int distance, double[] camera, int... ticks) {}

    /** The Noble Phantasms rebuilt for the flashier, more faithful pass, each framed where its key beats can be seen. */
    private static void npRework(String filter) {
        int x = 32, z = 32;
        var wanted = filter.isEmpty() ? java.util.Set.<String>of() : java.util.Set.of(filter.split(","));
        step(40, () -> server(sl -> {
            run(sl, "time set 6000");
            run(sl, "weather clear");
        }));
        Take[] takes = {
                // batch 1
                new Take(ServantType.HASSAN, "np", 6, new double[]{6.5, 2.6, 2.5, 0, 1.5, 3}, 22, 30, 41),
                new Take(ServantType.KOJIRO, "np", 4, new double[]{-5, 2.2, 0.5, 0, 1.5, 3}, 9, 19, 23),
                new Take(ServantType.MEDEA, "np", 8, new double[]{7.5, 4, -3, 0, 2, 4}, 10, 14, 25, 29),
                new Take(ServantType.CU_CHULAINN, "np", 9, new double[]{9, 5, -6, 0, 6, 3}, 16, 24, 32, 38),
                new Take(ServantType.CU_CHULAINN, "np_heart", 4, new double[]{5, 2, 0.5, 0, 1.3, 2.5}, 12, 23, 27),
                new Take(ServantType.LANCELOT_BERSERKER, "np", 7, new double[]{7, 3, 0, 0, 1.4, 4}, 12, 30, 58),
                new Take(ServantType.LANCELOT_BERSERKER, "skill1", 10, new double[]{6, 2.5, -2, 0, 1.4, 5}, 14, 22),
                new Take(ServantType.EMIYA_ASSASSIN, "np", 7, new double[]{8, 4, -1, 0, 1, 5}, 12, 31, 57),
                new Take(ServantType.ANGRA_MAINYU, "np", 7, new double[]{7, 3, -2, 0, 1.4, 4}, 10, 33, 50),
                new Take(ServantType.DIARMUID, "np", 7, new double[]{6, 2.5, 1, 0, 1.3, 5}, 15, 24, 33),
                // batch 3
                new Take(ServantType.ASTOLFO, "np", 8, new double[]{7, 3, -3, 0, 1.5, 5}, 8, 21, 33),
                new Take(ServantType.CIEL, "np", 10, new double[]{8, 3.5, -2, 0, 1.5, 6}, 36, 59, 64),
                new Take(ServantType.HASSAN_TRUE, "np", 5, new double[]{6, 3, -1, 0, 1.2, 4}, 18, 32, 37, 42),
                new Take(ServantType.ORION, "np", 10, new double[]{8, 4, -3, 0, 2.5, 6}, 46, 59, 64),
                new Take(ServantType.SOUJUUROU, "np", 8, new double[]{6, 2.5, -1, 0, 1.3, 5}, 6, 17, 25),
                new Take(ServantType.KIREI_ASSASSIN, "np", 5, new double[]{6, 3, -3, 0, 2.5, 2}, 12, 22, 26),
                // batch 4
                new Take(ServantType.PRELATI, "np", 8, new double[]{14, 8, -10, 0, 2, 8}, 16, 31, 50),
                new Take(ServantType.TOUKO_AOZAKI, "np", 8, new double[]{7, 3, -2, 0, 1.4, 5}, 24, 32, 46, 54),
                new Take(ServantType.TSUBAKI, "np", 6, new double[]{10, 6, -8, 0, 1, 2}, 34, 42, 61),
                new Take(ServantType.ROBIN_HOOD, "np", 10, new double[]{8, 3.5, -2, 0, 1.5, 6}, 16, 25, 37),
                // batch 5: the Grand Order arrivals, a close look at each, then the phantasm
                new Take(ServantType.LILITH, "attack1", 4, new double[]{2.6, 1.9, 3.2, 0, 1.3, 0}, 3),
                new Take(ServantType.LILITH, "np", 7, new double[]{8, 3, 1, 0, 1.4, 4}, 4, 9, 14, 22, 30, 42, 50, 60),
                new Take(ServantType.METATRON_JEANNE, "attack1", 4, new double[]{2.6, 1.9, 3.2, 0, 1.3, 0}, 3),
                new Take(ServantType.METATRON_JEANNE, "skill3", 6, new double[]{9, 4, 8, 0, 3, 0}, 20),
                new Take(ServantType.METATRON_JEANNE, "np", 8, new double[]{16, 5, -12, 0, 6, 2}, 24, 40, 54, 64),
                new Take(ServantType.METATRON_JEANNE, "np", 8, new double[]{2, 4, 16, 0, 8, -4}, 30, 44),
                new Take(ServantType.U_OLGA_MARIE, "attack1", 4, new double[]{3.6, 2.6, 4.4, 0, 1.9, 0}, 3),
                new Take(ServantType.U_OLGA_MARIE, "np", 10, new double[]{22, 8, -10, 0, 9, 5}, 20, 50, 80, 90, 100),
                new Take(ServantType.NEMO_NOAH, "attack1", 4, new double[]{2.6, 1.9, 3.2, 0, 1.3, 0}, 3),
                new Take(ServantType.NEMO_NOAH, "np", 8, new double[]{24, 9, 4, 0, 2, 6}, 20, 44, 60, 80, 100),
                new Take(ServantType.OBERON, "attack1", 4, new double[]{2.6, 1.9, 3.2, 0, 1.3, 0}, 3),
                new Take(ServantType.OBERON, "np", 8, new double[]{12, 9, -6, 0, 0, 6}, 14, 36, 56, 66, 80),
                new Take(ServantType.CASTORIA, "attack1", 4, new double[]{2.6, 1.9, 3.2, 0, 1.3, 0}, 3),
                new Take(ServantType.CASTORIA, "np", 8, new double[]{14, 10, -10, 0, 1, 2}, 20, 40, 60, 80),
                new Take(ServantType.MORGAN, "attack1", 4, new double[]{2.6, 1.9, 3.2, 0, 1.3, 0}, 3),
                new Take(ServantType.MORGAN, "np", 8, new double[]{34, 10, -9, 0, 8, -9}, 30, 50, 60, 76, 104),
        };
        for (Take take : takes) {
            if (!wanted.isEmpty() && !wanted.contains(take.type().id)) continue;
            double[] c = take.camera();
            camera(2, x, z, c[0], c[1], c[2], c[3], c[4], c[5]);
            canonCast(take.type(), take.move(), x, z, take.distance());
            int at = 0;
            for (int tick : take.ticks()) {
                shot(Math.max(1, tick - at), "rework_" + take.type().id + "_" + take.move() + "_t" + tick);
                at = tick;
            }
            step(40, () -> server(sl -> {
                if (servant != null) servant.endAction();
            }));
        }
        step(2, () -> LOG.info("[NpRework] Filmed the reworked Noble Phantasms"));
    }

    /** Walks the score through each situation and checks the director picks the right track and the sound engine plays it. */
    private static void musicSuite() {
        int x = 32, z = 32;
        noteBlockSounds(x, z);
        step(40, () -> server(sl -> {
            run(sl, "time set 6000");
            run(sl, "weather clear");
            com.grailwar.war.GrailWarManager.get().resetWar();
            com.grailwar.war.GrailWarManager.get().syncAll(sl.getServer());
        }));
        camera(0, x, z, -6, 2, -6, 0, 1, 0);
        step(40, () -> expectMusic(com.grailwar.client.GWMusic.Track.NONE, "a quiet day"));
        step(2, () -> server(sl -> run(sl, "time set 18000")));
        step(40, () -> expectMusic(com.grailwar.client.GWMusic.Track.NONE, "night with no war"));
        step(2, () -> server(sl -> {
            com.grailwar.war.GrailWarManager.get().startPreparation();
            com.grailwar.war.GrailWarManager.get().syncAll(sl.getServer());
        }));
        step(40, () -> expectMusic(com.grailwar.client.GWMusic.Track.NIGHT, "night during the war"));
        step(80, () -> expectPlaying("night"));
        // the park as /grailwar district builds it: the server finds the player inside it and tells the client
        step(2, () -> server(sl -> com.grailwar.structure.DistrictPlacer.Sites.get(sl)
                .put("misaki_park", BlockPos.containing(x - 40, groundY, z - 40))));
        step(80, () -> expectMusic(com.grailwar.client.GWMusic.Track.CARNIVAL, "inside the amusement park"));
        step(60, () -> expectPlaying("carnival"));
        step(2, () -> server(sl -> com.grailwar.structure.DistrictPlacer.Sites.get(sl).remove("misaki_park")));
        step(80, () -> expectMusic(com.grailwar.client.GWMusic.Track.NIGHT, "leaving the amusement park"));
        canonCast(ServantType.KOJIRO, "attack1", x, z, 4);
        step(4, () -> expectMusic(com.grailwar.client.GWMusic.Track.BATTLE, "a servant attacking"));
        step(60, () -> {
            expectMusic(com.grailwar.client.GWMusic.Track.BATTLE, "just after the fight (the battle music holds)");
            expectPlaying("battle");
        });
        step(2, () -> server(sl -> {
            if (servant != null) servant.discard();
            if (dummy != null) dummy.discard();
        }));
        step(260, () -> expectMusic(com.grailwar.client.GWMusic.Track.NIGHT, "the fight long over"));
        step(2, () -> server(sl -> {
            BlockPos at = BlockPos.containing(x + 3, groundY, z + 3);
            sl.setBlockAndUpdate(at, GWBlocks.SUMMONING_CIRCLE.get().defaultBlockState());
            if (sl.getBlockEntity(at) instanceof SummoningCircleBlockEntity c) c.setCatalyst(new net.minecraft.world.item.ItemStack(GWItems.CATALYST_KOJIRO.get()));
            else throw new IllegalStateException("No summoning circle block entity");
        }));
        step(50, () -> expectMusic(com.grailwar.client.GWMusic.Track.RITUAL, "a catalyst laid on a circle"));
        step(60, () -> expectPlaying("ritual"));
        step(2, () -> server(sl -> {
            sl.setBlockAndUpdate(BlockPos.containing(x + 3, groundY, z + 3), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            com.grailwar.war.GrailWarManager.get().resetWar();
            com.grailwar.war.GrailWarManager.get().syncAll(sl.getServer());
        }));
        step(2, () -> LOG.info("[Music] Every situation chose its track"));
    }

    /** Every sound has a note-block version that resolves; each one, played here, is swapped for its notes. */
    private static void noteBlockSounds(int x, int z) {
        step(2, () -> {
            var only = java.util.Set.of(com.grailwar.registry.GWSounds.MUSIC_BATTLE.getId().getPath(), com.grailwar.registry.GWSounds.MUSIC_NIGHT.getId().getPath(),
                    com.grailwar.registry.GWSounds.MUSIC_RITUAL.getId().getPath(), com.grailwar.registry.GWSounds.MUSIC_CARNIVAL.getId().getPath());
            var problems = com.grailwar.client.sound.NoteSounds.check(Minecraft.getInstance(), only);
            if (!problems.isEmpty()) throw new IllegalStateException("Note-block sounds: " + String.join("; ", problems));
            try {
                com.grailwar.client.sound.NoteSounds.dump(Minecraft.getInstance().gameDirectory.toPath().resolve("notesounds"));
            } catch (java.io.IOException e) {
                throw new IllegalStateException(e);
            }
            LOG.info("[Sound] {} note-block effects check out", com.grailwar.client.sound.NoteSounds.book().size());
        });
        var events = new java.util.ArrayList<>(com.grailwar.client.sound.NoteSounds.book().keySet());
        int[] before = new int[1];
        step(1, () -> before[0] = com.grailwar.client.sound.NoteSounds.replaced());
        for (int i = 0; i < events.size(); i += 5) {
            int from = i;
            step(3, () -> {
                for (int k = from; k < Math.min(from + 5, events.size()); k++) {
                    var ev = net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT
                            .get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(GrailWar.MODID, events.get(k)));
                    if (ev == null) throw new IllegalStateException("No sound event " + events.get(k));
                    Minecraft.getInstance().level.playLocalSound(x + 0.5, groundY + 1, z + 0.5, ev,
                            net.minecraft.sounds.SoundSource.PLAYERS, 0.6f, 1f, false);
                }
            });
        }
        step(60, () -> {
            int swapped = com.grailwar.client.sound.NoteSounds.replaced() - before[0];
            if (swapped < events.size()) throw new IllegalStateException("Only " + swapped + " of " + events.size() + " sounds were played as notes");
            LOG.info("[Sound] {} sounds played as note blocks", swapped);
        });
    }

    private static void expectMusic(com.grailwar.client.GWMusic.Track want, String situation) {
        var got = com.grailwar.client.GWMusic.current();
        if (got != want) throw new IllegalStateException("Music for " + situation + ": wanted " + want + ", got " + got);
        LOG.info("[Music] {} -> {}", situation, got);
    }

    private static void expectPlaying(String track) {
        if (com.grailwar.client.GWMusic.isPlaying()) LOG.info("[Music] {} is playing", track);
        else LOG.warn("[Music] {} is not playing (no sound device?)", track);
    }

    /** Aoko's Magic Blow, Fifth Magic and Super Aoko volley; Alice's Diddle Diddle at night; Touko's sun runes and crests. */
    /** Aoko's Snap and Draw rounds and crest, Starmine's fireworks, Starbow's trench; Alice's blackbirds, bell, moon and hound. */
    private static void mahoyoMagic() {
        int x = 32, z = 32;
        step(5, () -> server(sl -> run(sl, "time set 6000")));
        camera(0, x, z, -4.5, 2.2, -2.5, 0, 1.4, 5);
        canonCast(ServantType.AOKO, "attack1", x, z, 14);
        shot(6, "magic_aoko_snap");
        canonCast(ServantType.AOKO, "attack3", x, z, 14);
        shot(8, "magic_aoko_draw");
        camera(0, x, z, 16, 5, -10, 0, 7, 2);
        canonCast(ServantType.AOKO, "skill2", x, z, 14);
        shot(11, "magic_aoko_starmine_sky");
        step(16, () -> server(sl -> dummy.teleportTo(x + 3.8, groundY, z)));
        camera(0, x, z, 10, 4, -6, 3.8, 1.5, 0);
        shot(3, "magic_aoko_starmine_trap");
        camera(20, x, z, 8, 4, -6, 0, 1.6, 10);
        canonCast(ServantType.AOKO, "np_starbow", x, z, 24);
        shot(32, "magic_aoko_starbow_circles");
        shot(16, "magic_aoko_starbow_release");
        camera(0, x, z, 9, 12, 2, 0, 0, 14);
        shot(22, "magic_aoko_starbow_trench");
        step(30, () -> server(sl -> run(sl, "time set 18000")));
        camera(0, x, z, 4, 2.6, -3, 0, 2.4, 5);
        canonCast(ServantType.ALICE_KUONJI, "attack3", x, z, 14);
        shot(10, "magic_alice_blackbirds");
        shot(5, "magic_alice_blackbirds_wheel");
        camera(0, x, z, 7, 3.5, 5, 0, 2.2, 0.6);
        canonCast(ServantType.ALICE_KUONJI, "skill1", x, z, 10);
        shot(20, "magic_alice_glass_bell");
        camera(0, x, z, -26, 14, -22, 0, 22, 18);
        canonCast(ServantType.ALICE_KUONJI, "np", x, z, 12);
        shot(26, "magic_alice_snark_field");
        shot(16, "magic_alice_snark_moon");
        shot(20, "magic_alice_snark_fall");
        camera(30, x, z, -30, 12, -28, 0, 14, 10);
        canonCast(ServantType.ALICE_KUONJI, "np_wandersnatch", x, z, 9);
        shot(36, "magic_alice_wandersnatch");
        shot(10, "magic_alice_wandersnatch_claws");
        // the Thames Troll needs a river: dig one beside Alice, raise the giant, then fill it back in
        step(20, () -> server(sl -> run(sl, "fill " + (x - 9) + " " + ((int) groundY - 3) + " " + (z - 6) + " " + (x - 3) + " " + ((int) groundY - 1) + " " + (z + 14) + " water")));
        camera(0, x, z, -14, 6, -10, 0, 5, 3);
        canonCast(ServantType.ALICE_KUONJI, "skill3", x, z, 10);
        shot(36, "magic_alice_thames_troll");
        step(20, () -> server(sl -> run(sl, "fill " + (x - 9) + " " + ((int) groundY - 3) + " " + (z - 6) + " " + (x - 3) + " " + ((int) groundY - 1) + " " + (z + 14) + " grass_block")));
        step(30, () -> server(sl -> run(sl, "time set 6000")));
    }

    private static void mahoyoMoves() {
        int x = 32, z = 32;
        step(5, () -> server(sl -> run(sl, "time set 6000")));
        camera(0, x, z, 13, 6, 6, 0, 1.5, 9);
        canonCast(ServantType.AOKO, "skill3", x, z, 14);
        shot(14, "mahoyo_magic_blow_chant");
        shot(11, "mahoyo_magic_blow_release");
        shot(8, "mahoyo_magic_blow_crater");
        camera(20, x, z, 6, 4, 9, 0, 2.2, 0);
        canonCast(ServantType.AOKO, "np", x, z, 8);
        shot(16, "mahoyo_fifth_magic_clock");
        shot(15, "mahoyo_fifth_magic_flowers");
        step(40, () -> server(sl -> {
            var attack = servant.actionList().stream().filter(a -> a.name.equals("attack2")).findFirst().orElseThrow();
            servant.endAction();
            if (!servant.startAction(attack, dummy)) throw new IllegalStateException("Super Aoko could not attack");
        }));
        camera(0, x, z, 9, 3.5, -5, 0, 2, 4);
        shot(7, "mahoyo_super_volley");
        camera(30, x, z, 14, 9, -4, 0, 0, 6);
        canonCast(ServantType.TOUKO_AOZAKI, "skill3", x, z, 6);
        shot(20, "mahoyo_sun_runes");
        shot(5, "mahoyo_sun_rune_pillar");
        camera(20, x, z, -2, 3.2, -7, 0, 2, 0);
        canonCast(ServantType.TOUKO_AOZAKI, "np", x, z, 6);
        shot(40, "mahoyo_crest_wings");
        step(30, () -> server(sl -> run(sl, "time set 18000")));
        camera(0, x, z, 12, 7, 10, 0, 1, 0);
        canonCast(ServantType.ALICE_KUONJI, "skill1", x, z, 8);
        shot(14, "mahoyo_diddle_diddle");
        shot(20, "mahoyo_diddle_night");
    }

    private static final BlockPos MISAKI_PARK = new BlockPos(3072, -53, 1024);

    /** Builds the full-scale amusement park, checks both echoes, and photographs it by day and by night. */
    private static void misakiPark() {
        BlockPos o = MISAKI_PARK;
        var map = buildDistrict("misaki_park", o, List.of(), sl -> {
            var m = DistrictPlacer.manifest(sl.getServer(), "misaki_park");
            if (!sl.getBlockState(m.landmark(o, "park_echo")).is(GWBlocks.PARK_MARKER.get())) {
                throw new IllegalStateException("Park echo missing from the plaza");
            }
            if (!sl.getBlockState(m.landmark(o, "mirror_echo")).is(GWBlocks.MIRROR_MARKER.get())) {
                throw new IllegalStateException("Mirror echo missing from the mirror house");
            }
        });
        districtViews(o, new String[][]{
                {"misaki_gate", "128", "8", "-14", "128", "8", "30"},
                {"misaki_overview", "16", "72", "16", "150", "0", "140"},
                {"misaki_plaza", "128", "16", "134", "128", "4", "90"},
                {"misaki_ferris", "146", "16", "52", "196", "30", "70"},
                {"misaki_coaster", "196", "34", "196", "238", "14", "176"},
                {"misaki_carousel", "92", "10", "112", "62", "6", "92"},
                {"misaki_haunted_mirror", "96", "26", "98", "48", "6", "120"},
        });
        step(5, () -> server(sl -> run(sl, "time set 18000")));
        districtViews(o, new String[][]{
                {"misaki_night_plaza", "128", "16", "134", "128", "10", "90"},
                {"misaki_night_ferris", "150", "12", "40", "196", "30", "70"},
        });
    }

    private static int solidBefore;

    /** How many blocks stand in the arena around {@code x, z}, from eight below the ground to eight above it. */
    private static int solidBlocks(ServerLevel sl, int x, int z) {
        int n = 0;
        int g = (int) Math.floor(groundY);
        for (var bp : net.minecraft.core.BlockPos.betweenClosed(x - 30, g - 8, z - 20, x + 30, g + 8, z + 60)) {
            if (!sl.getBlockState(bp).isAir()) n++;
        }
        return n;
    }

    /**
     * Karna's spear blasts a crater with flying block debris and a themed rim, and the crater is still there long after:
     * nothing grows back, and no torch is left hanging over the hole. Then the same with a server that asked for
     * regrowth: Excalibur's trench is remembered and fills back in.
     */
    private static void terrainReview() {
        int x = 32, z = 32;
        step(5, () -> server(sl -> {
            if (GWConfig.TERRAIN_RESTORE_SECONDS.getDefault() != 0) throw new IllegalStateException("Terrain grows back by default");
            GWConfig.TERRAIN_RESTORE_SECONDS.set(0);
            run(sl, "gamerule mobGriefing true");
            run(sl, "time set 6000");
            int g = (int) Math.floor(groundY);
            for (int dx = -9; dx <= 9; dx += 3) {
                for (int dz = 3; dz <= 24; dz += 3) {
                    sl.setBlock(new net.minecraft.core.BlockPos(x + dx, g, z + dz), net.minecraft.world.level.block.Blocks.TORCH.defaultBlockState(), 3);
                }
            }
            solidBefore = solidBlocks(sl, x, z);
        }));
        camera(0, x, z, 16, 9, 2, 0, 0, 10);
        canonCast(ServantType.KARNA, "np", x, z, 12);
        shot(42, "terrain_karna_blast");
        shot(14, "terrain_karna_debris");
        step(30, () -> server(sl -> {
            int gone = solidBefore - solidBlocks(sl, x, z);
            if (gone < 40) throw new IllegalStateException("Karna's spear left no crater (" + gone + " blocks)");
            LOG.info("[TerrainReview] Karna crater removed {} blocks", gone);
            solidBefore = solidBlocks(sl, x, z);
            if (servant != null) servant.endAction();
        }));
        step(200, () -> server(sl -> {
            int later = solidBlocks(sl, x, z);
            if (later > solidBefore) throw new IllegalStateException("The crater filled back in by " + (later - solidBefore) + " blocks");
            if (com.grailwar.world.Terrain.Scars.get(sl).pending() != 0) throw new IllegalStateException("A lasting crater is waiting to grow back");
            int g = (int) Math.floor(groundY);
            for (var bp : net.minecraft.core.BlockPos.betweenClosed(x - 12, g - 8, z - 2, x + 12, g + 2, z + 28)) {
                var st = sl.getBlockState(bp);
                if (st.is(net.minecraft.world.level.block.Blocks.TORCH) && !st.canSurvive(sl, bp)) {
                    throw new IllegalStateException("A torch hangs over the crater at " + bp.toShortString());
                }
            }
            LOG.info("[TerrainReview] The crater is there to stay");
        }));
        camera(0, x, z, 16, 9, 2, 0, 0, 10);
        shot(4, "terrain_karna_lasting");
        step(5, () -> server(sl -> GWConfig.TERRAIN_RESTORE_SECONDS.set(600)));
        camera(0, x, z, -14, 12, -6, 0, 0, 22);
        canonCast(ServantType.ARTHUR, "np", x, z, 30);
        shot(76, "terrain_excalibur_trench");
        shot(24, "terrain_excalibur_after");
        step(40, () -> server(sl -> {
            if (servant != null) servant.endAction();
            if (com.grailwar.world.Terrain.Scars.get(sl).pending() == 0) throw new IllegalStateException("The trench was not remembered");
            GWConfig.TERRAIN_RESTORE_SECONDS.set(2);
        }));
        step(140, () -> server(sl -> {
            int pending = com.grailwar.world.Terrain.Scars.get(sl).pending();
            if (pending > 0) throw new IllegalStateException("Terrain did not grow back (" + pending + " left)");
            LOG.info("[TerrainReview] With regrowth asked for, the trench grew back");
        }));
        step(2, () -> server(sl -> GWConfig.TERRAIN_RESTORE_SECONDS.set(0)));
    }

    /** The Noble Phantasm cut-in sweeping in, holding with the servant inside, and leaving, across three heroes. */
    private static void cutInReview() {
        int x = 32, z = 32;
        camera(0, x, z, 12, 5.7, 11, 0, 2.5, 0);
        canonCast(ServantType.ARTHUR, "np", x, z, 7);
        shot(3, "cutin_arthur_enter");
        shot(9, "cutin_arthur_hold");
        shot(16, "cutin_arthur_exit");
        canonCast(ServantType.GILGAMESH, "np", x, z, 7);
        shot(12, "cutin_gilgamesh_hold");
        canonCast(ServantType.TAMAMO, "np", x, z, 7);
        shot(12, "cutin_tamamo_hold");
        // differently built heroes, so the eye-line framing holds for tall, short and hatted models alike
        for (ServantType type : new ServantType[]{ServantType.HERACLES, ServantType.JACK, ServantType.AOKO, ServantType.ISKANDAR}) {
            canonCast(type, "np", x, z, 7);
            shot(12, "cutin_" + type.id + "_hold");
        }
    }

    private static void tamamoReview() {
        int x = 32, z = 32;
        camera(0, x, z, 12, 5.7, 11, 0, 2.5, 0);
        canonCast(ServantType.TAMAMO, "np", x, z, 7);
        step(2, () -> server(sl -> {
            servant.setHealth(servant.getMaxHealth() * 0.5f);
            supportAlly = ServantType.ARTHUR.entityType().create(sl);
            if (supportAlly == null) throw new IllegalStateException("Tamamo ally could not spawn");
            supportAlly.moveTo(x + 2.5, groundY, z + 1, 0, 0);
            supportAlly.devStripAi();
            if (!sl.addFreshEntity(supportAlly)) throw new IllegalStateException("Tamamo ally spawn rejected");
            supportAlly.setHealth(supportAlly.getMaxHealth() * 0.5f);
            supportAlly.setNp(0);
            supportSkill = supportAlly.skillSlots().stream().map(ServantEntity.SkillSlot::action)
                    .max(java.util.Comparator.comparingInt(ServantAction::cooldown)).orElseThrow();
            if (!supportAlly.startAction(supportSkill, dummy)) throw new IllegalStateException("Ally skill did not start");
            supportAlly.endAction();
            supportCooldown = supportAlly.cooldownLeft(supportSkill);
            if (supportCooldown < 180) throw new IllegalStateException("Ally skill needs longer cooldown for review");
        }));
        shot(18, "tamamo_talismans");
        shot(21, "tamamo_torii");
        shot(18, "tamamo_mirror");
        shot(11, "tamamo_healing");
        step(2, () -> server(sl -> {
            if (servant.getHealth() <= servant.getMaxHealth() * 0.6f) throw new IllegalStateException("Tamamo did not heal herself");
            if (supportAlly.getHealth() <= supportAlly.getMaxHealth() * 0.6f) throw new IllegalStateException("Tamamo did not heal her ally");
            if (supportAlly.getNp() < 20 || servant.getNp() < 20) throw new IllegalStateException("Tamamo did not replenish NP");
            int elapsed = supportAlly.tickCount;
            if (supportAlly.cooldownLeft(supportSkill) > Math.max(0, supportCooldown - elapsed - 90)) {
                throw new IllegalStateException("Tamamo did not recover skill cooldown");
            }
            if (dummy.getHealth() < 160) throw new IllegalStateException("Tamamo harmed the target");
            LOG.info("[TamamoReview] Ally and caster healing, NP recovery and skill cooldown recovery passed");
        }));
    }

    private static void castleReview() {
        int x = 32, z = 32;
        camera(0, x, z, 14, 7, 12, 0, 2.8, 2);
        canonCast(ServantType.MASH, "np", x, z, 5);
        shot(36, "mash_camelot_gate");
        step(2, () -> server(sl -> {
            if (!servant.hasEffect(MobEffects.DAMAGE_RESISTANCE)) {
                throw new IllegalStateException("Lord Camelot did not protect Mash");
            }
            if (dummy.getHealth() < 160) throw new IllegalStateException("Lord Camelot damaged the target");
        }));
        camera(85, x, z, 15, 8, 12, 0, 2, 3);
        canonCast(ServantType.NERO, "np", x, z, 5);
        shot(27, "nero_golden_theater");
        shot(22, "nero_theater_slash");
        step(22, () -> server(sl -> {
            assertCanonDamage("Golden Theater swordplay");
            if (!servant.hasEffect(MobEffects.DAMAGE_BOOST)) throw new IllegalStateException("Golden Theater did not empower Nero");
        }));
        camera(0, x, z, 13, 5, 4, 0, 1.8, 7);
        canonCast(ServantType.SIEGFRIED, "np", x, z, 14);
        shot(29, "siegfried_balmung");
        step(2, () -> server(sl -> {
            assertCanonDamage("Balmung");
            LOG.info("[CastleReview] Camelot protection and Balmung release passed");
        }));
    }

    private static void canonCast(ServantType type, String move, int x, int z, int distance) {
        canonCast(type, move, x, z, distance, EntityType.HUSK);
    }

    private static void canonCast(ServantType type, String move, int x, int z, int distance,
                                  EntityType<? extends net.minecraft.world.entity.Mob> targetType) {
        step(15, () -> server(sl -> {
            if (servant != null) {
                servant.endAction();
                servant.discard();
            }
            if (dummy != null) dummy.discard();
            var area = new AABB(BlockPos.containing(x, groundY, z)).inflate(52);
            sl.getEntitiesOfClass(GateWeaponEntity.class, area).forEach(Entity::discard);
            sl.getEntitiesOfClass(ThrownSpearEntity.class, area).forEach(Entity::discard);
            servant = type.entityType().create(sl);
            dummy = targetType.create(sl);
            if (servant == null || dummy == null) throw new IllegalStateException("Missing canonical review actors for " + type);
            servant.moveTo(x, groundY, z, 0, 0);
            servant.devStripAi();
            dummy.moveTo(x, groundY, z + distance, 180, 0);
            dummy.setNoAi(true);
            dummy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(160);
            dummy.setHealth(160);
            if (!sl.addFreshEntity(servant) || !sl.addFreshEntity(dummy)) throw new IllegalStateException("Actors failed to spawn for " + type);
            servant.setTarget(dummy);
            var action = servant.actionList().stream().filter(candidate -> candidate.name.equals(move)).findFirst().orElseThrow();
            if (!servant.startAction(action, dummy)) throw new IllegalStateException("Could not start " + type + " " + move);
        }));
    }

    private static void assertCanonDamage(String move) {
        if (dummy.getHealth() >= 160) throw new IllegalStateException(move + " did not hit its target");
        LOG.info("[AutoTest] {} damaged its target", move);
    }

    private static void placeTemplate(ServerLevel level, String name, BlockPos origin) {
        run(level, "place template grailwar:" + name + " " + origin.getX() + " " + origin.getY() + " " + origin.getZ());
    }

    private static void useMarker(ServerLevel level, BlockPos pos, net.minecraft.world.level.block.Block block) {
        var state = level.getBlockState(pos);
        if (!state.is(block)) throw new IllegalStateException("Template marker not placed at " + pos);
        state.useWithoutItem(level, player(level), new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    private static List<MahoyoConstruct> constructs(ServerLevel level, BlockPos pos, Form form) {
        return level.getEntitiesOfClass(MahoyoConstruct.class, new AABB(pos).inflate(30),
                entity -> entity.form() == form && entity.isAlive());
    }

    private static void defeat(ServerLevel level, BlockPos pos, Form form, int count) {
        var actors = constructs(level, pos, form);
        if (actors.size() != count) throw new IllegalStateException("Missing encounter targets of form " + form + ": " + actors.size());
        for (MahoyoConstruct actor : actors) {
            if (!actor.hurt(level.damageSources().playerAttack(player(level)), actor.getMaxHealth() + 5)) {
                throw new IllegalStateException("Target rejected player damage: " + form);
            }
        }
    }

    /** One Servant of each fighting style throwing its three basic attacks, caught on the wind-up, the blow and the follow-through. */
    private static void comboSuite() {
        ServantType[][] groups = {{ServantType.ARTHUR, ServantType.KARNA, ServantType.ARAYA_SOUREN, ServantType.JACK},
                {ServantType.AOKO, ServantType.ROBIN_HOOD, ServantType.ALCIDES}};
        double x = 24, z = 24;
        List<ServantEntity> actors = new ArrayList<>();
        List<Husk> targets = new ArrayList<>();
        for (int g = 0; g < groups.length; g++) {
            ServantType[] picks = groups[g];
            int group = g;
            step(g == 0 ? 65 : 30, () -> server(sl -> {
                actors.forEach(ServantEntity::discard);
                targets.forEach(Husk::discard);
                actors.clear();
                targets.clear();
                for (int i = 0; i < picks.length; i++) {
                    ServantEntity actor = picks[i].entityType().create(sl);
                    Husk target = EntityType.HUSK.create(sl);
                    if (actor == null || target == null) throw new IllegalStateException("Combo actor creation failed for " + picks[i].id);
                    // side-on to the camera, each facing its own target
                    double ax = x + (i - 1.5) * 4.2 - 1;
                    actor.moveTo(ax, groundY, z, -90, 0);
                    actor.setYBodyRot(-90);
                    actor.setYHeadRot(-90);
                    actor.devStripAi();
                    actor.setInvulnerable(true);
                    target.moveTo(ax + 2.4, groundY, z, 90, 0);
                    target.setNoAi(true);
                    target.setInvulnerable(true);
                    target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.INVISIBILITY, 2000, 0, false, false));
                    target.setInvisible(true);
                    target.setSilent(true);
                    if (!sl.addFreshEntity(actor) || !sl.addFreshEntity(target)) throw new IllegalStateException("Combo actors rejected");
                    actor.setTarget(target);
                    actors.add(actor);
                    targets.add(target);
                }
                LOG.info("[AutoTest] Combo group {}: {}", group, actors.stream().map(a -> a.servantType().id).toList());
            }));
            camera(0, x, z, 0, 1.3, 9.0, 0, 1.0, 0);
            int[][] beats = {{3, 2, 2}, {3, 2, 2}, {6, 2, 3}};
            for (int k = 1; k <= 3; k++) {
                String name = "attack" + k;
                step(30, () -> server(sl -> {
                    for (int i = 0; i < actors.size(); i++) {
                        ServantEntity actor = actors.get(i);
                        if (actor.currentAction() != null) actor.endAction();
                        actor.moveTo(actor.getX(), groundY, z, -90, 0);
                        actor.setYBodyRot(-90);
                        var action = actor.actionList().stream().filter(a -> a.name.equals(name)).findFirst().orElseThrow();
                        if (!actor.startAction(action, targets.get(i))) throw new IllegalStateException(actor.servantType().id + " refused " + name);
                    }
                }));
                String tag = "combo_g" + g + "_" + name;
                shot(beats[k - 1][0], tag + "_a_wind");
                shot(beats[k - 1][1], tag + "_b_blow");
                shot(beats[k - 1][2], tag + "_c_follow");
            }
        }
        step(30, () -> server(sl -> {
            actors.forEach(ServantEntity::discard);
            targets.forEach(Husk::discard);
            LOG.info("[AutoTest] Every fighting style threw its combo");
        }));
    }

    /**
     * Each skill's and Noble Phantasm's motion, played without its effects. Every Servant in a row is started early or
     * late so that all of them reach the decisive frame of their own motion on the same tick, and the row is shot just
     * before, on and after it.
     */
    private static void skillPoseSuite() {
        ServantType[][] skillRows = {
                {ServantType.ARTHUR, ServantType.KARNA, ServantType.MASH, ServantType.JACK, ServantType.GILGAMESH},
                {ServantType.ALCIDES, ServantType.NERO, ServantType.SHIKI_TOHNO, ServantType.ENKIDU, ServantType.SEMIRAMIS},
                {ServantType.ISKANDAR, ServantType.HASSAN_TRUE, ServantType.TOUKO_AOZAKI, ServantType.FRAN, ServantType.ASTOLFO}};
        ServantType[][] npRows = {
                {ServantType.ARTHUR, ServantType.SIEGFRIED, ServantType.MASH, ServantType.ASSASSIN_ALAMUT, ServantType.ALCIDES},
                {ServantType.GILGAMESH, ServantType.ARCUEID, ServantType.OBERON, ServantType.HASSAN_TRUE, ServantType.NERO}};
        double x = 24, z = 24;
        List<ServantEntity> actors = new ArrayList<>();
        List<Object[]> rows = new ArrayList<>();
        for (ServantType[] r : skillRows) rows.add(new Object[]{r, new String[]{"skill1", "skill2", "skill3"}});
        for (ServantType[] r : npRows) rows.add(new Object[]{r, new String[]{"np"}});
        for (int g = 0; g < rows.size(); g++) {
            ServantType[] picks = (ServantType[]) rows.get(g)[0];
            String[] keys = (String[]) rows.get(g)[1];
            int group = g;
            step(g == 0 ? 65 : 20, () -> server(sl -> {
                actors.forEach(ServantEntity::discard);
                actors.clear();
                for (int i = 0; i < picks.length; i++) {
                    ServantEntity actor = picks[i].entityType().create(sl);
                    if (actor == null) throw new IllegalStateException("Pose actor creation failed for " + picks[i].id);
                    // three-quarters toward the camera, so arms thrown forward and arms raised both read
                    actor.moveTo(x + (i - 2) * 2.1, groundY, z, -40, 0);
                    actor.setYBodyRot(-40);
                    actor.setYHeadRot(-40);
                    actor.devStripAi();
                    actor.setInvulnerable(true);
                    if (!sl.addFreshEntity(actor)) throw new IllegalStateException("Pose actor rejected");
                    actors.add(actor);
                }
                LOG.info("[AutoTest] Pose row {}: {}", group, actors.stream().map(a -> a.servantType().id).toList());
            }));
            camera(0, x, z, 0, 1.2, 5.6, 0, 1.0, 0);
            for (String key : keys) {
                // when each actor must start so all reach their decisive frame together
                int[][] timing = new int[picks.length][];
                int release = 0, longest = 0;
                for (int i = 0; i < picks.length; i++) {
                    timing[i] = animTiming(picks[i], key);
                    release = Math.max(release, timing[i][0]);
                    longest = Math.max(longest, timing[i][1] - timing[i][0]);
                }
                boolean np = key.equals("np");
                int before = np ? 14 : 4, after = np ? 10 : 5;
                java.util.TreeMap<Integer, List<Runnable>> timeline = new java.util.TreeMap<>();
                for (int i = 0; i < picks.length; i++) {
                    int index = i;
                    timeline.computeIfAbsent(release - timing[i][0], k -> new ArrayList<>()).add(() -> server(sl ->
                            actors.get(index).triggerAnim("action", key)));
                }
                String tag = "pose_g" + g + "_" + key;
                timeline.computeIfAbsent(Math.max(0, release - before) + 1, k -> new ArrayList<>()).add(() -> shotNow(tag + "_a_before"));
                timeline.computeIfAbsent(release + 1, k -> new ArrayList<>()).add(() -> shotNow(tag + "_b_release"));
                timeline.computeIfAbsent(release + after + 1, k -> new ArrayList<>()).add(() -> shotNow(tag + "_c_after"));
                int at = 0;
                boolean first = true;
                for (var e : timeline.entrySet()) {
                    List<Runnable> todo = e.getValue();
                    step(first ? 20 : e.getKey() - at, () -> todo.forEach(Runnable::run));
                    at = e.getKey();
                    first = false;
                }
                step(longest + 8, () -> {});
            }
        }
        step(10, () -> server(sl -> {
            actors.forEach(ServantEntity::discard);
            LOG.info("[AutoTest] Every skill pose was captured");
        }));
    }

    /** One Servant of each fighting style standing at rest, arriving at a summoning, then walking and running past the camera. */
    private static void stanceSuite() {
        ServantType[] picks = {ServantType.ARTHUR, ServantType.KARNA, ServantType.ARAYA_SOUREN, ServantType.JACK,
                ServantType.AOKO, ServantType.ROBIN_HOOD};
        double x = 24, z = 24;
        List<ServantEntity> actors = new ArrayList<>();
        Runnable place = () -> server(sl -> {
            actors.forEach(ServantEntity::discard);
            actors.clear();
            for (int i = 0; i < picks.length; i++) {
                ServantEntity actor = picks[i].entityType().create(sl);
                if (actor == null) throw new IllegalStateException("Stance actor creation failed for " + picks[i].id);
                actor.moveTo(x + (i - 2.5) * 2.2, groundY, z, -40, 0);
                actor.setYBodyRot(-40);
                actor.setYHeadRot(-40);
                actor.devStripAi();
                actor.setInvulnerable(true);
                if (!sl.addFreshEntity(actor)) throw new IllegalStateException("Stance actor rejected");
                actors.add(actor);
            }
        });
        step(65, place);
        camera(0, x, z, 0, 1.2, 6.2, 0, 1.0, 0);
        shot(30, "stance_idle_a");
        shot(30, "stance_idle_b");
        // something to do at rest
        step(10, () -> server(sl -> actors.forEach(a -> a.triggerAnim("hurt", "fidget"))));
        shot(10, "stance_fidget_a");
        shot(10, "stance_fidget_b");
        shot(10, "stance_fidget_c");
        step(40, () -> {});
        // the pose each style strikes on arriving at its summoning
        step(10, () -> server(sl -> actors.forEach(a -> a.triggerAnim("action", "summon"))));
        shot(10, "stance_summon_a_crouch");
        shot(22, "stance_summon_b_pose");
        shot(20, "stance_summon_c_held");
        // a blow taken at rest
        step(20, () -> server(sl -> {
            for (ServantEntity a : actors) {
                a.setInvulnerable(false);
                a.hurt(sl.damageSources().generic(), 3f);
                a.setHealth(a.getMaxHealth());
                a.setInvulnerable(true);
            }
        }));
        shot(3, "stance_flinch");
        String[] gaits = {"walk", "run"};
        double[] speeds = {1.0, 2.0};
        for (int k = 0; k < gaits.length; k++) {
            double speed = speeds[k];
            String gait = gaits[k];
            step(10, () -> server(sl -> {
                // a column abreast, walking across in front of a raised camera, side-on
                for (int i = 0; i < actors.size(); i++) {
                    ServantEntity a = actors.get(i);
                    a.moveTo(x - 6, groundY, z - 6 + i * 2.4, -90, 0);
                    a.setYBodyRot(-90);
                    a.setYHeadRot(-90);
                    a.getNavigation().moveTo(x + 30, groundY, z - 6 + i * 2.4, speed);
                }
            }));
            camera(0, x, z, -1, 6.5, 13, 1, 0.5, 0);
            shot(k == 0 ? 34 : 10, "stance_" + gait + "_a");
            shot(4, "stance_" + gait + "_b");
            shot(4, "stance_" + gait + "_c");
            step(1, () -> server(sl -> LOG.info("[AutoTest] Stance {} speeds: {}", gait, actors.stream()
                    .map(a -> a.servantType().id + "=" + String.format("%.2f", a.getDeltaMovement().horizontalDistance())).toList())));
        }
        // standing over a fallen foe: each brings down a tough husk of its own
        step(10, place);
        camera(0, x, z, 0, 1.2, 6.2, 0, 1.0, 0);
        step(20, () -> server(sl -> {
            for (ServantEntity a : actors) {
                var foe = EntityType.HUSK.create(sl);
                if (foe == null) throw new IllegalStateException("Could not place a foe");
                foe.moveTo(a.getX() - 1.5, groundY, a.getZ() - 1.5, 0, 0);
                foe.setNoAi(true);
                foe.setInvisible(true);
                foe.setSilent(true);
                var hp = foe.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
                if (hp != null) hp.setBaseValue(100);
                foe.setHealth(100);
                sl.addFreshEntity(foe);
                foe.hurt(sl.damageSources().mobAttack(a), 9999f);
            }
        }));
        shot(14, "stance_victory_a_flourish");
        shot(14, "stance_victory_b_pose");
        // the last blow: back in a row, and every one of them falls at once
        step(40, place);
        step(20, () -> server(sl -> {
            for (ServantEntity a : actors) {
                a.setInvulnerable(false);
                a.hurt(sl.damageSources().generic(), 9999f);
            }
        }));
        shot(4, "stance_fall_a_struck");
        shot(6, "stance_fall_b_kneel");
        shot(12, "stance_fall_c_fade");
        step(16, () -> server(sl -> {
            long left = actors.stream().filter(a -> !a.isRemoved()).count();
            if (left > 0) throw new IllegalStateException(left + " fallen Servants never faded away");
            actors.clear();
            LOG.info("[AutoTest] Every style stood, walked, ran and fell");
        }));
    }

    /** The Master hands their Servant something to eat: the meal is taken, eaten, and answered with a line. */
    private static com.grailwar.entity.master.RivalMasterEntity rival;

    /** Rival Masters: the five of them in a row, one fighting, spending a seal, yielding, and one losing their Servant. */
    // ================================================================== shots meeting in the air
    private static ServantEntity clashRogue(ServerLevel sl, com.grailwar.core.ServantType type, Vec3 at, float yaw) {
        ServantEntity s = type.entityType().create(sl);
        if (s == null) throw new IllegalStateException("No " + type);
        s.moveTo(at.x, at.y, at.z, yaw, 0);
        s.finalizeSpawn(sl, sl.getCurrentDifficultyAt(s.blockPosition()), net.minecraft.world.entity.MobSpawnType.EVENT, null);
        s.devStripAi();
        s.setYHeadRot(yaw);
        s.setYBodyRot(yaw);
        sl.addFreshEntity(s);
        return s;
    }

    private static com.grailwar.entity.proj.SpellBoltEntity clashBolt(ServerLevel sl, net.minecraft.world.entity.LivingEntity owner, float damage,
                                                                       Vec3 from, Vec3 dir, float speed) {
        var b = new com.grailwar.entity.proj.SpellBoltEntity(sl, owner, com.grailwar.entity.proj.SpellBoltEntity.GANDR, damage, 1, 0xFF5A1020);
        b.setPos(from);
        b.shoot(dir, speed);
        sl.addFreshEntity(b);
        return b;
    }

    private static void clashSuite() {
        double x = 60, z = 60;
        Minecraft mc = Minecraft.getInstance();
        int[] base = new int[1];
        float[] hp = new float[1];
        var bolts = new com.grailwar.entity.proj.SpellBoltEntity[2];
        ServantEntity[] duel = new ServantEntity[2];
        step(65, () -> server(sl -> {
            ServerPlayer p = player(sl);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.getAbilities().mayfly = true;
            p.onUpdateAbilities();
            run(sl, "time set midnight");
            run(sl, "gamerule doDaylightCycle false");
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 20 * 600, 0, false, false));
            java.util.Objects.requireNonNull(p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH)).setBaseValue(200);
            p.setHealth(p.getMaxHealth());
            rival = com.grailwar.entity.master.RivalMasterEntity.spawnPair(sl, com.grailwar.entity.master.RivalMasterEntity.Rival.RIN,
                    new Vec3(x + 0.5, groundY, z - 16), 0);
            if (rival == null) throw new IllegalStateException("Rin did not come");
            rival.setNoAi(true);
            rival.servant().devStripAi();
            rival.servant().setNoAi(true);
        }));
        step(10, () -> mc.options.hideGui = true);

        // two curses of the same weight meet head-on and both burst
        camera(0, x, z, 0, 2.6, 9, 0, 2, 0);
        step(6, () -> server(sl -> {
            base[0] = com.grailwar.combat.ProjectileClash.count;
            bolts[0] = clashBolt(sl, player(sl), 6, new Vec3(x - 9, groundY + 2, z), new Vec3(1, 0, 0), 0.9f);
            bolts[1] = clashBolt(sl, rival, 6, new Vec3(x + 9, groundY + 2, z), new Vec3(-1, 0, 0), 0.9f);
        }));
        shot(11, "clash_a_gandr");
        step(8, () -> server(sl -> {
            if (!bolts[0].isRemoved() || !bolts[1].isRemoved()) throw new IllegalStateException("Even Gandr shots flew through each other");
            if (com.grailwar.combat.ProjectileClash.count <= base[0]) throw new IllegalStateException("No clash was counted");
            LOG.info("[Clash] Two even Gandr shots broke each other");
        }));

        // a heavy curse breaks a light one and flies on, spent by what it broke
        step(4, () -> server(sl -> {
            base[0] = com.grailwar.combat.ProjectileClash.count;
            bolts[0] = clashBolt(sl, player(sl), 20, new Vec3(x - 9, groundY + 2, z), new Vec3(1, 0, 0), 0.9f);
            bolts[1] = clashBolt(sl, rival, 2, new Vec3(x + 9, groundY + 2, z), new Vec3(-1, 0, 0), 0.9f);
        }));
        step(14, () -> server(sl -> {
            if (!bolts[1].isRemoved()) throw new IllegalStateException("The light shot survived the heavy one");
            float left = bolts[0].clashWeight();
            if (bolts[0].isRemoved() || left >= 20 || left < 15) throw new IllegalStateException("The heavy shot did not fly on spent: " + left);
            bolts[0].discard();
            LOG.info("[Clash] A heavy Gandr broke a light one and flew on at {}", String.format("%.1f", left));
        }));

        // the King of Heroes answers a curse with a treasure from his Gate; the red Archer with a projected blade
        for (var type : new com.grailwar.core.ServantType[]{com.grailwar.core.ServantType.GILGAMESH, com.grailwar.core.ServantType.EMIYA}) {
            String tag = type == com.grailwar.core.ServantType.GILGAMESH ? "gilgamesh" : "emiya";
            step(4, () -> server(sl -> {
                duel[0] = clashRogue(sl, type, new Vec3(x + 0.5, groundY, z - 4), 0);
                hp[0] = duel[0].getHealth();
            }));
            camera(0, x, z, 11, 3, 3, 0, 2.2, 3);
            step(10, () -> server(sl -> {
                base[0] = com.grailwar.combat.ProjectileClash.count;
                Vec3 from = new Vec3(x + 0.5, groundY + 1.6, z + 13);
                bolts[0] = clashBolt(sl, player(sl), 6, from, duel[0].getBoundingBox().getCenter().subtract(from), 1.0f);
            }));
            shot(9, "clash_b_" + tag + "_guard");
            step(16, () -> server(sl -> {
                if (!bolts[0].isRemoved()) throw new IllegalStateException(type + " let a Gandr shot through");
                if (com.grailwar.combat.ProjectileClash.count <= base[0]) throw new IllegalStateException(type + " never shot the curse down");
                if (duel[0].getHealth() < hp[0]) throw new IllegalStateException(type + " was hit by a curse he shot at");
                duel[0].discard();
                LOG.info("[Clash] {} shot a Gandr out of the air", type);
            }));
        }

        // the Gate against the forge: a volley at the Archer, and every blade answered by another
        step(4, () -> server(sl -> {
            duel[0] = clashRogue(sl, com.grailwar.core.ServantType.GILGAMESH, new Vec3(x + 0.5, groundY, z - 9), 0);
            duel[1] = clashRogue(sl, com.grailwar.core.ServantType.EMIYA, new Vec3(x + 0.5, groundY, z + 9), 180);
            if (!duel[0].isHostileTo(duel[1])) throw new IllegalStateException("The King and the Archer would not fight as strays");
            hp[0] = duel[1].getHealth();
        }));
        camera(0, x, z, 15, 4, 0, 0, 2.6, 0);
        step(10, () -> server(sl -> {
            base[0] = com.grailwar.combat.ProjectileClash.count;
            ServantEntity gil = duel[0], archer = duel[1];
            Vec3 aim = archer.getBoundingBox().getCenter();
            for (int i = 0; i < 6; i++) {
                double slot = i - 2.5;
                Vec3 origin = gil.position().add(slot * 1.1, 2.2 + (i % 2) * 0.9, -0.6);
                var w = new com.grailwar.entity.proj.GateWeaponEntity(sl, gil, i % com.grailwar.entity.proj.GateWeaponEntity.WEAPON_TYPES, 8, null, 6 + i * 3);
                w.setPos(origin);
                w.setAimPoint(aim);
                w.aimAt(aim);
                sl.addFreshEntity(w);
            }
        }));
        shot(14, "clash_c_gate_forge_1");
        shot(5, "clash_c_gate_forge_2");
        step(40, () -> server(sl -> {
            int met = com.grailwar.combat.ProjectileClash.count - base[0];
            float taken = hp[0] - duel[1].getHealth();
            LOG.info("[Clash] The Gate's volley met {} blades in the air; the Archer took {}", met, String.format("%.1f", taken));
            if (met < 4) throw new IllegalStateException("Too few of the Gate's treasures were answered: " + met);
            duel[0].discard();
            duel[1].discard();
        }));

        // the spear that has already struck goes through whatever meets it
        step(4, () -> server(sl -> {
            duel[0] = clashRogue(sl, com.grailwar.core.ServantType.CU_CHULAINN, new Vec3(x + 30.5, groundY, z - 4), 270);
            base[0] = com.grailwar.combat.ProjectileClash.count;
            var spear = new com.grailwar.entity.proj.ThrownSpearEntity(sl, duel[0], 40);
            spear.setPos(new Vec3(x - 12, groundY + 2, z - 4));
            spear.shoot(new Vec3(1, 0, 0), 2.0f);
            sl.addFreshEntity(spear);
            thrown = spear;
            bolts[0] = clashBolt(sl, player(sl), 12, new Vec3(x + 12, groundY + 2, z - 4), new Vec3(-1, 0, 0), 1.0f);
        }));
        step(10, () -> server(sl -> {
            if (!bolts[0].isRemoved()) throw new IllegalStateException("The Gandr shot was not broken by the spear");
            if (thrown.isRemoved()) throw new IllegalStateException("Something stopped the thrown spear in the air");
            if (com.grailwar.combat.ProjectileClash.count <= base[0]) throw new IllegalStateException("The spear never met the curse");
            thrown.discard();
            duel[0].discard();
            LOG.info("[Clash] The thrown spear broke a Gandr and flew on");
        }));

        // a field of stillness: Rin's curse flies into it and hangs in the air until the field lifts
        step(4, () -> server(sl -> {
            ServerPlayer p = player(sl);
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
            p.teleportTo(sl, x + 0.5, groundY, z + 6.5, 180, 22);
            p.setDeltaMovement(Vec3.ZERO);
            p.setHealth(p.getMaxHealth());
            hp[0] = p.getHealth();
            com.grailwar.magus.MagusManager.forget(p);
            magusFor(p, com.grailwar.magus.Spell.STASIS);
            if (!com.grailwar.magus.MagusManager.cast(p, com.grailwar.magus.Spell.STASIS, false)) throw new IllegalStateException("Could not raise the field of stillness");
        }));
        step(12, () -> server(sl -> {
            ServerPlayer p = player(sl);
            if (!com.grailwar.magus.MagusManager.stillnessHeld(p)) throw new IllegalStateException("The field of stillness never stood");
            Vec3 from = new Vec3(x + 0.5, groundY + 1.5, z - 14);
            bolts[1] = clashBolt(sl, rival, 6, from, p.getEyePosition().subtract(from), 0.9f);
        }));
        step(22, () -> server(sl -> {
            var b = bolts[1];
            if (b.isRemoved()) throw new IllegalStateException("Rin's curse did not survive into the field");
            if (b.getDeltaMovement().lengthSqr() > 1.0E-4 || b.getZ() > z + 6) throw new IllegalStateException("Rin's curse was not stopped: " + b.position());
            if (player(sl).getHealth() < hp[0]) throw new IllegalStateException("The curse reached the player through the field");
            LOG.info("[Clash] The field of stillness stopped Rin's curse in the air at {}", String.format("%.1f", b.getZ() - z));
        }));
        shot(0, "clash_d_stillness");
        step(90, () -> server(sl -> {
            ServerPlayer p = player(sl);
            if (com.grailwar.magus.MagusManager.stillnessHeld(p)) throw new IllegalStateException("The field of stillness never lifted");
            if (!bolts[1].isRemoved()) throw new IllegalStateException("The stopped curse outlived the field");
            if (p.getHealth() < hp[0]) throw new IllegalStateException("The stopped curse still struck the player");
            LOG.info("[Clash] The field lifted and the curse it held fell apart");
        }));

        // the Sajyou offering: blood for mana, and the next craft carries it
        step(4, () -> server(sl -> {
            ServerPlayer p = player(sl);
            com.grailwar.magus.MagusManager.forget(p);
            magusFor(p, com.grailwar.magus.Spell.BLOOD_OFFERING);
            var md = com.grailwar.master.MasterManager.data(p);
            md.setMana(0);
            p.setHealth(p.getMaxHealth());
            hp[0] = p.getHealth();
            if (!com.grailwar.magus.MagusManager.cast(p, com.grailwar.magus.Spell.BLOOD_OFFERING, false)) throw new IllegalStateException("Could not offer blood");
            if (hp[0] - p.getHealth() < 3.9f) throw new IllegalStateException("The offering cost no blood: " + (hp[0] - p.getHealth()));
            if (md.mana() < 30) throw new IllegalStateException("The offering gave back too little mana: " + md.mana());
            if (!com.grailwar.magus.MagusManager.offeringReady(p)) throw new IllegalStateException("The offering was not held for the next craft");
            md.setSpellCooldown(com.grailwar.magus.Spell.GANDR, 0);
            if (!com.grailwar.magus.MagusManager.cast(p, com.grailwar.magus.Spell.GANDR, false)) throw new IllegalStateException("Could not cast after the offering");
            if (com.grailwar.magus.MagusManager.offeringReady(p)) throw new IllegalStateException("The next craft did not spend the offering");
            LOG.info("[Clash] Blood offered for {} mana and spent on the next Gandr", (int) md.mana());
        }));

        // the Fraga house's Answerer: it strikes before a Noble Phantasm can land, and the Phantasm is never finished
        ServantEntity[] lancer = new ServantEntity[1];
        step(4, () -> {
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
            server(sl -> {
                ServerPlayer p = player(sl);
                com.grailwar.magus.MagusManager.forget(p);
                p.getAbilities().flying = false;
                p.onUpdateAbilities();
                p.teleportTo(sl, x + 0.5, groundY, z + 0.5, 0, 8);
                p.setDeltaMovement(Vec3.ZERO);
                magusFor(p, com.grailwar.magus.Spell.FRAGARACH);
                p.setHealth(p.getMaxHealth());
                lancer[0] = clashRogue(sl, ServantType.CU_CHULAINN, new Vec3(x + 0.5, groundY, z + 6.5), 180);
                lancer[0].setRogue(true);
                if (!com.grailwar.magus.MagusManager.cast(p, com.grailwar.magus.Spell.FRAGARACH, false)) throw new IllegalStateException("Could not set the Answerer");
            });
        });
        float[] fraga = new float[3];
        step(10, () -> server(sl -> {
            ServerPlayer p = player(sl);
            ServantEntity cu = lancer[0];
            // a light blow is not worth the Answerer
            fraga[0] = p.getHealth();
            p.invulnerableTime = 0;
            p.hurt(sl.damageSources().mobAttack(cu), 3);
            if (p.getHealth() > fraga[0] - 1f) throw new IllegalStateException("The Answerer rose to a light blow");
            var np = cu.actionList().stream().filter(a -> a.name.equals("np")).findFirst().orElseThrow();
            if (!cu.startAction(np, p) || !cu.performingNoblePhantasm()) throw new IllegalStateException("The Lancer did not begin his Noble Phantasm");
            fraga[0] = p.getHealth();
            fraga[1] = cu.getHealth();
            p.invulnerableTime = 0;
            p.hurt(com.grailwar.registry.GWDamage.source(sl, com.grailwar.registry.GWDamage.NOBLE_PHANTASM, cu, cu), 30);
            if (p.getHealth() < fraga[0]) throw new IllegalStateException("The Noble Phantasm landed through the Answerer");
            fraga[2] = fraga[1] - cu.getHealth();
            if (fraga[2] < 10) throw new IllegalStateException("The Answerer did not strike first: " + fraga[2]);
            if (cu.performingNoblePhantasm()) throw new IllegalStateException("The Noble Phantasm went on after the Answerer struck");
        }));
        shot(1, "clash_e_fragarach");
        step(4, () -> server(sl -> {
            ServerPlayer p = player(sl);
            float before = p.getHealth();
            p.invulnerableTime = 0;
            p.hurt(com.grailwar.registry.GWDamage.source(sl, com.grailwar.registry.GWDamage.NOBLE_PHANTASM, lancer[0], lancer[0]), 4);
            if (p.getHealth() >= before) throw new IllegalStateException("The Answerer answered a second time");
            LOG.info("[Clash] Fragarach struck the Lancer for {} before his Phantasm landed, and was spent", String.format("%.1f", fraga[2]));
            lancer[0].discard();
        }));

        // the Tohno hair: Plunder takes the heat out of a foe and gives it back as mana
        net.minecraft.world.entity.monster.Husk[] cold = new net.minecraft.world.entity.monster.Husk[1];
        float[] plunder = new float[2];
        step(4, () -> server(sl -> {
            ServerPlayer p = player(sl);
            com.grailwar.magus.MagusManager.forget(p);
            p.teleportTo(sl, x + 0.5, groundY, z + 0.5, 40, 8);
            magusFor(p, com.grailwar.magus.Spell.PLUNDER);
            var husk = net.minecraft.world.entity.EntityType.HUSK.create(sl);
            if (husk == null) throw new IllegalStateException("No husk");
            husk.moveTo(x + 0.5, groundY, z + 7.5, 180, 0);
            husk.setNoAi(true);
            sl.addFreshEntity(husk);
            cold[0] = husk;
            var md = com.grailwar.master.MasterManager.data(p);
            md.setMana(40);
            if (!com.grailwar.magus.MagusManager.cast(p, com.grailwar.magus.Spell.PLUNDER, false)) throw new IllegalStateException("Could not cast Plunder");
            plunder[0] = md.mana();
            plunder[1] = husk.getHealth();
        }));
        shot(9, "clash_f_plunder");
        step(16, () -> server(sl -> {
            var husk = cold[0];
            var md = com.grailwar.master.MasterManager.data(player(sl));
            float dealt = plunder[1] - husk.getHealth();
            LOG.info("[Clash] Plunder froze the husk to {} ticks, dealt {} and returned {} mana", husk.getTicksFrozen(),
                    String.format("%.1f", dealt), String.format("%.1f", md.mana() - plunder[0]));
            if (husk.getTicksFrozen() < 40) throw new IllegalStateException("Plunder left the husk warm");
            if (dealt < 3) throw new IllegalStateException("Plunder did not hurt");
            if (md.mana() < plunder[0] + 3) throw new IllegalStateException("The stolen heat never came back as mana");
            husk.discard();
        }));

        // the Nanaya arts: the knife draws the eye, and the body comes down on the foe from above and behind
        net.minecraft.world.entity.monster.Husk[] mark = new net.minecraft.world.entity.monster.Husk[1];
        float[] nanaya = new float[2];
        step(4, () -> server(sl -> {
            ServerPlayer p = player(sl);
            com.grailwar.magus.MagusManager.forget(p);
            p.teleportTo(sl, x + 0.5, groundY, z + 0.5, 0, 8);
            p.setYHeadRot(0);
            magusFor(p, com.grailwar.magus.Spell.GOKUSHI);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(com.grailwar.registry.GWItems.NANAYA_KNIFE.get()));
            var husk = net.minecraft.world.entity.EntityType.HUSK.create(sl);
            if (husk == null) throw new IllegalStateException("No husk");
            husk.moveTo(x + 0.5, groundY, z + 7.5, 180, 0);
            husk.setYHeadRot(180);
            husk.setNoAi(true);
            husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);
            husk.setHealth(200);
            sl.addFreshEntity(husk);
            mark[0] = husk;
            if (!com.grailwar.magus.MagusManager.cast(p, com.grailwar.magus.Spell.GOKUSHI, false)) throw new IllegalStateException("Could not cast Gokushi");
            nanaya[0] = husk.getHealth();
        }));
        shot(8, "clash_g_gokushi");
        step(8, () -> server(sl -> {
            ServerPlayer p = player(sl);
            var husk = mark[0];
            float dealt = nanaya[0] - husk.getHealth();
            double behind = p.getZ() - husk.getZ();
            LOG.info("[Clash] Gokushi came down {} blocks behind the husk and dealt {}", String.format("%.1f", behind), String.format("%.1f", dealt));
            if (behind < 0.2) throw new IllegalStateException("Gokushi did not come from behind: " + behind);
            if (dealt < 20) throw new IllegalStateException("Gokushi barely cut: " + dealt);
        }));
        step(4, () -> server(sl -> {
            ServerPlayer p = player(sl);
            var husk = mark[0];
            husk.setHealth(200);
            p.teleportTo(sl, x + 0.5, groundY, z + 0.5, 0, 8);
            p.setYHeadRot(0);
            p.setDeltaMovement(Vec3.ZERO);
            var md = com.grailwar.master.MasterManager.data(p);
            md.setMana(md.maxMana());
            nanaya[1] = husk.getHealth();
            if (!com.grailwar.magus.MagusManager.cast(p, com.grailwar.magus.Spell.HACHITENSHO, false)) throw new IllegalStateException("Could not cast Hattenshou");
        }));
        shot(5, "clash_h_hachitensho");
        step(10, () -> server(sl -> {
            var husk = mark[0];
            float dealt = nanaya[1] - husk.getHealth();
            LOG.info("[Clash] Hattenshou cut the husk for {}", String.format("%.1f", dealt));
            if (dealt < 8) throw new IllegalStateException("The eight cuts barely landed: " + dealt);
            husk.discard();
            player(sl).setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
        }));

        // the Atlas thread: with nobody in reach it hooks a wall and draws its caster in; divided thought works a craft twice
        float[] reel = new float[3];
        step(4, () -> server(sl -> {
            ServerPlayer p = player(sl);
            com.grailwar.magus.MagusManager.forget(p);
            magusFor(p, com.grailwar.magus.Spell.ETHER_LITE);
            for (int dy = 0; dy < 6; dy++) for (int dx = -2; dx <= 2; dx++)
                sl.setBlockAndUpdate(BlockPos.containing(x + dx, groundY + dy, z + 16), Blocks.STONE_BRICKS.defaultBlockState());
            p.teleportTo(sl, x + 0.5, groundY, z + 0.5, 0, -8);
            p.setDeltaMovement(Vec3.ZERO);
            p.setYHeadRot(0);
            reel[0] = (float) p.getZ();
            if (!com.grailwar.magus.MagusManager.cast(p, com.grailwar.magus.Spell.ETHER_LITE, true)) throw new IllegalStateException("Could not cast the thread");
        }));
        shot(5, "clash_g_ether_lite");
        step(10, () -> server(sl -> {
            ServerPlayer p = player(sl);
            float moved = (float) p.getZ() - reel[0];
            LOG.info("[Clash] The thread drew the caster {} blocks toward the wall", String.format("%.1f", moved));
            if (moved < 5) throw new IllegalStateException("The thread did not draw the caster in: " + moved);
            for (int dy = 0; dy < 6; dy++) for (int dx = -2; dx <= 2; dx++)
                sl.setBlockAndUpdate(BlockPos.containing(x + dx, groundY + dy, z + 16), Blocks.AIR.defaultBlockState());
            com.grailwar.magus.MagusManager.forget(p);
            p.teleportTo(sl, x + 0.5, groundY, z + 0.5, 40, 8);
            p.setDeltaMovement(Vec3.ZERO);
            var husk = net.minecraft.world.entity.EntityType.HUSK.create(sl);
            if (husk == null) throw new IllegalStateException("No husk");
            husk.moveTo(x + 0.5, groundY, z + 6.5, 180, 0);
            husk.setNoAi(true);
            sl.addFreshEntity(husk);
            cold[0] = husk;
            var md = com.grailwar.master.MasterManager.data(p);
            md.setMana(md.maxMana());
            if (!com.grailwar.magus.MagusManager.cast(p, com.grailwar.magus.Spell.DIVIDED_THOUGHT, false)) throw new IllegalStateException("Could not divide the thought");
            reel[1] = husk.getHealth();
            md.setSpellCooldown(com.grailwar.magus.Spell.ETHER_LITE, 0);
            if (!com.grailwar.magus.MagusManager.cast(p, com.grailwar.magus.Spell.ETHER_LITE, false)) throw new IllegalStateException("Could not cast the thread at the husk");
            reel[2] = reel[1] - husk.getHealth();
            reel[1] = md.mana();
        }));
        shot(9, "clash_h_divided_thought");
        step(6, () -> server(sl -> {
            var husk = cold[0];
            var md = com.grailwar.master.MasterManager.data(player(sl));
            float total = husk.getMaxHealth() - husk.getHealth();
            LOG.info("[Clash] The thread cut the husk for {}, and the divided thought cut it again for {} in all", String.format("%.1f", reel[2]),
                    String.format("%.1f", total));
            if (reel[2] < 2) throw new IllegalStateException("The thread did not cut");
            if (total < reel[2] * 1.8f) throw new IllegalStateException("The divided thought did not work the craft a second time");
            if (md.mana() < reel[1] - 0.01f) throw new IllegalStateException("The second working cost mana");
            husk.discard();
            mc.execute(() -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
        }));
        step(4, () -> server(sl -> {
            ServerPlayer p = player(sl);
            java.util.Objects.requireNonNull(p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH)).setBaseValue(20);
            p.setHealth(20);
            if (rival != null) {
                if (rival.servant() != null) rival.servant().discard();
                rival.discard();
            }
            LOG.info("[Clash] Shots meeting in the air passed");
        }));
    }

    private static com.grailwar.entity.proj.ThrownSpearEntity thrown;

    private static void rivalSuite() {
        double x = 60, z = 60;
        Minecraft mc = Minecraft.getInstance();
        java.util.List<com.grailwar.entity.master.RivalMasterEntity> row = new java.util.ArrayList<>();
        step(65, () -> server(sl -> {
            ServerPlayer p = player(sl);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.getAbilities().mayfly = true;
            p.onUpdateAbilities();
            run(sl, "time set midnight");
            run(sl, "gamerule doDaylightCycle false");
            // the war is fought at night; the camera sees in the dark
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 20 * 600, 0, false, false));
            var values = com.grailwar.entity.master.RivalMasterEntity.Rival.values();
            for (int i = 0; i < values.length; i++) {
                var m = com.grailwar.entity.master.RivalMasterEntity.spawnPair(sl, values[i], new Vec3(x - 12 + i * 4, groundY, z - 2), 0);
                if (m == null) throw new IllegalStateException("No pair for " + values[i]);
                m.setNoAi(true);
                ServantEntity sv = m.servant();
                if (sv == null || !sv.boundToRival()) throw new IllegalStateException(values[i] + " came without a bound Servant");
                sv.devStripAi();
                if (values[i] == com.grailwar.entity.master.RivalMasterEntity.Rival.KUZUKI && m.seals() != 0)
                    throw new IllegalStateException("Kuzuki came with Command Seals");
                m.moveTo(x - 12 + i * 4 + 1.2, groundY, z + 1.2, 0, 0);
                m.setYHeadRot(0);
                m.setYBodyRot(0);
                sv.moveTo(x - 12 + i * 4 - 0.4, groundY, z + 0.4, 0, 0);
                sv.setYHeadRot(0);
                sv.setYBodyRot(0);
                row.add(m);
            }
            LOG.info("[Rivals] {} Masters stand with their Servants", values.length);
        }));
        step(10, () -> mc.options.hideGui = true);
        camera(0, x, z, 0, 3.0, 14.5, 0, 1.2, 0);
        shot(20, "rival_a_lineup");
        step(4, () -> server(sl -> {
            for (var m : row) {
                ServantEntity sv = m.servant();
                if (sv != null) sv.discard();
                m.discard();
            }
            row.clear();
        }));

        // Rin fights: Gandr at the player, a seal for Archer in trouble, and she yields when beaten
        float[] hp = new float[1];
        step(4, () -> server(sl -> {
            ServerPlayer p = player(sl);
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
            p.teleportTo(sl, x + 0.5, groundY, z + 10.5, 180, 0);
            // sturdier than a person for the test, so a few volleys of curses cannot end it
            java.util.Objects.requireNonNull(p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH)).setBaseValue(200);
            p.setHealth(p.getMaxHealth());
            hp[0] = p.getHealth();
            rival = com.grailwar.entity.master.RivalMasterEntity.spawnPair(sl, com.grailwar.entity.master.RivalMasterEntity.Rival.RIN,
                    new Vec3(x + 0.5, groundY, z - 2.5), 0);
            if (rival == null) throw new IllegalStateException("Rin did not come");
            ServantEntity sv = rival.servant();
            sv.devStripAi();
            rival.setTarget(p);
        }));
        // seen from where her curses are headed: the player's own eyes, drawn in close
        step(30, () -> {
            server(sl -> {
                ServerPlayer p = player(sl);
                if (rival.getTarget() != p) throw new IllegalStateException("Rin lost interest in the player: " + rival.getTarget());
                lookAt(p, rival.position().add(0, 1.2, 0));
            });
            mc.execute(() -> mc.options.fov().set(30));
        });
        shot(8, "rival_b_rin_cast_1");
        step(0, () -> server(sl -> lookAt(player(sl), rival.position().add(0, 1.2, 0))));
        shot(6, "rival_b_rin_cast_2");
        step(0, () -> server(sl -> lookAt(player(sl), rival.position().add(0, 1.2, 0))));
        shot(6, "rival_b_rin_cast_3");
        step(120, () -> server(sl -> {
            ServerPlayer p = player(sl);
            float taken = hp[0] - p.getHealth();
            LOG.info("[Rivals] Rin's craft took {} from the player", String.format("%.1f", taken));
            if (taken < 1) throw new IllegalStateException("Rin's craft never reached the player");
            p.setHealth(p.getMaxHealth());
            // Archer in trouble: the seal is spent
            ServantEntity sv = rival.servant();
            sv.setHealth(sv.getMaxHealth() * 0.2f);
            sv.setTarget(p);
        }));
        step(6, () -> server(sl -> {
            if (rival.seals() != 2) throw new IllegalStateException("Rin kept her seals with Archer at a fifth of his health: " + rival.seals());
            ServantEntity sv = rival.servant();
            sv.setTarget(null);
            // her Servant turns a contract down while she stands
            ServerPlayer p = player(sl);
            p.setShiftKeyDown(true);
            sv.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
            p.setShiftKeyDown(false);
            if (sv.isContracted()) throw new IllegalStateException("Archer took a contract while Rin stood");
            LOG.info("[Rivals] Rin spent a seal and Archer refused a new Master");
        }));
        step(4, () -> server(sl -> {
            ServerPlayer p = player(sl);
            rival.hurt(sl.damageSources().playerAttack(p), 999);
            if (!rival.isAlive() || !rival.yielded()) throw new IllegalStateException("Rin did not yield");
            ServantEntity sv = rival.servant();
            if (sv != null) throw new IllegalStateException("Rin still held Archer after yielding");
            lookAt(p, rival.position().add(0, 0.9, 0));
        }));
        shot(6, "rival_c_rin_yield");
        step(0, () -> mc.execute(() -> mc.options.fov().set(70)));
        step(70, () -> server(sl -> {
            if (!rival.isRemoved()) throw new IllegalStateException("Rin never left");
            var strays = sl.getEntitiesOfClass(ServantEntity.class, new net.minecraft.world.phys.AABB(x - 20, groundY - 5, z - 20, x + 20, groundY + 10, z + 20),
                    sv -> sv.servantType() == com.grailwar.core.ServantType.EMIYA);
            if (strays.isEmpty() || strays.get(0).boundToRival() || !strays.get(0).isRogue()) throw new IllegalStateException("Archer was not left free");
            strays.forEach(net.minecraft.world.entity.Entity::discard);
            LOG.info("[Rivals] Rin yielded and fled, and Archer was left free");
        }));

        // Kirei loses his Servant and withdraws
        step(4, () -> server(sl -> {
            rival = com.grailwar.entity.master.RivalMasterEntity.spawnPair(sl, com.grailwar.entity.master.RivalMasterEntity.Rival.KIREI,
                    new Vec3(x + 0.5, groundY, z - 2.5), 0);
            if (rival == null) throw new IllegalStateException("Kirei did not come");
            rival.servant().devStripAi();
        }));
        step(10, () -> server(sl -> {
            ServerPlayer p = player(sl);
            ServantEntity sv = rival.servant();
            sv.hurt(sl.damageSources().playerAttack(p), 99999);
        }));
        step(100, () -> server(sl -> {
            if (!rival.isRemoved()) throw new IllegalStateException("Kirei stayed after his Servant fell");
            LOG.info("[Rivals] Kirei withdrew after Archer fell");
        }));

        // the Einzbern castle: the girl waits in the courtyard with her giant
        step(4, () -> server(sl -> {
            ServerPlayer p = player(sl);
            com.grailwar.world.StructureEncounters.guardian(p);
            var found = sl.getEntitiesOfClass(com.grailwar.entity.master.RivalMasterEntity.class, p.getBoundingBox().inflate(32));
            if (found.isEmpty() || found.get(0).rival() != com.grailwar.entity.master.RivalMasterEntity.Rival.ILLYA)
                throw new IllegalStateException("No Illya in the courtyard");
            rival = found.get(0);
            ServantEntity sv = rival.servant();
            if (sv == null || sv.servantType() != com.grailwar.core.ServantType.HERACLES) throw new IllegalStateException("Illya came without Berserker");
            sv.devStripAi();
            rival.setNoAi(true);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            // in front of the pair, where they face, a little to one side
            Vec3 mid = sv.position().add(rival.position()).scale(0.5);
            Vec3 fwd = Vec3.directionFromRotation(0, sv.getYRot());
            Vec3 eye = mid.add(fwd.scale(7)).add(new Vec3(-fwd.z, 0, fwd.x).scale(2)).add(0, 2.2, 0);
            Vec3 look = mid.add(0, 1.4, 0).subtract(eye);
            p.teleportTo(sl, eye.x, eye.y - p.getEyeHeight(), eye.z,
                    (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90f,
                    (float) -(Mth.atan2(look.y, Math.sqrt(look.x * look.x + look.z * look.z)) * Mth.RAD_TO_DEG));
        }));
        shot(20, "rival_d_illya");
        step(4, () -> server(sl -> {
            ServantEntity sv = rival.servant();
            if (sv != null) sv.discard();
            rival.discard();
            LOG.info("[Rivals] Illya stood in the courtyard with Berserker");
        }));

        // dawn sends Waver home, and Rider with him
        step(4, () -> server(sl -> {
            run(sl, "time set 1000");
            rival = com.grailwar.entity.master.RivalMasterEntity.spawnPair(sl, com.grailwar.entity.master.RivalMasterEntity.Rival.WAVER,
                    new Vec3(x + 0.5, groundY, z - 2.5), 0);
            if (rival == null) throw new IllegalStateException("Waver did not come");
            rival.servant().devStripAi();
        }));
        step(220, () -> server(sl -> {
            if (!rival.isRemoved()) throw new IllegalStateException("Waver stayed past dawn");
            var riders = sl.getEntitiesOfClass(ServantEntity.class, new net.minecraft.world.phys.AABB(x - 20, groundY - 5, z - 20, x + 20, groundY + 10, z + 20),
                    sv -> sv.servantType() == com.grailwar.core.ServantType.ISKANDAR);
            if (!riders.isEmpty()) throw new IllegalStateException("Rider stayed behind at dawn");
            ServerPlayer p = player(sl);
            java.util.Objects.requireNonNull(p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH)).setBaseValue(20);
            mc.execute(() -> mc.options.hideGui = false);
            LOG.info("[Rivals] Rival Masters passed");
        }));
    }

    /** Turn a player (the camera) to look at a point. */
    private static void lookAt(ServerPlayer p, Vec3 at) {
        Vec3 d = at.subtract(p.getEyePosition());
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90f;
        float pitch = (float) -(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG);
        p.connection.teleport(p.getX(), p.getY(), p.getZ(), yaw, pitch);
    }

    private static void mealSuite() {
        double x = 40, z = 40;
        Minecraft mc = Minecraft.getInstance();
        float[] before = new float[2];
        step(65, () -> server(sl -> {
            ServerPlayer p = player(sl);
            // a survival Master, so the meal really leaves the hand; still able to hover for the camera
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.getAbilities().mayfly = true;
            p.onUpdateAbilities();
            ServantEntity s = ServantType.ARTORIA_ALTER.entityType().create(sl);
            if (s == null) throw new IllegalStateException("Artoria could not be made");
            s.moveTo(x + 0.5, groundY, z + 0.5, 0, 0);
            s.devStripAi();
            if (!sl.addFreshEntity(s)) throw new IllegalStateException("Artoria was refused");
            s.setOwnerUUID(p.getUUID());
            MasterManager.data(p).bind(ServantType.ARTORIA_ALTER);
            MasterManager.data(p).setServantUuid(s.getUUID());
            servant = s;
        }));
        step(10, () -> mc.options.hideGui = true);
        camera(0, x, z, 1.6, 1.7, 2.6, 0.5, 1.5, 0.5);
        step(10, () -> server(sl -> {
            ServerPlayer p = player(sl);
            // spoiled food is turned down and stays in the hand
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.ROTTEN_FLESH, 2));
            servant.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
            if (p.getMainHandItem().getCount() != 2) throw new IllegalStateException("Artoria ate rotten flesh");
            // a proper meal after a hard fight
            servant.setHealth(servant.getMaxHealth() * 0.5f);
            before[0] = servant.getHealth();
            before[1] = MasterManager.data(p).bond();
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(com.grailwar.registry.GWItems.EMIYA_BENTO.get(), 2));
            servant.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
            if (p.getMainHandItem().getCount() != 1) throw new IllegalStateException("The bento was not handed over");
        }));
        shot(10, "meal_a_bite");
        shot(10, "meal_b_chew");
        step(20, () -> server(sl -> {
            ServerPlayer p = player(sl);
            float healed = servant.getHealth() - before[0];
            float bond = MasterManager.data(p).bond() - before[1];
            if (healed < 10) throw new IllegalStateException("The meal healed only " + healed);
            if (bond < 80) throw new IllegalStateException("The favourite meal added only " + bond + " bond");
            LOG.info("[AutoTest] Artoria ate the bento: healed {}, bond +{}", (int) healed, (int) bond);
        }));
        shot(2, "meal_c_content");
        // strawberry ice cream for the girl who never turns it down: a favourite, so twice the bond
        step(10, () -> server(sl -> {
            ServerPlayer p = player(sl);
            servant.discard();
            ServantEntity s = ServantType.SHIKI_RYOUGI.entityType().create(sl);
            if (s == null) throw new IllegalStateException("Shiki could not be made");
            s.moveTo(x + 0.5, groundY, z + 0.5, 0, 0);
            s.devStripAi();
            if (!sl.addFreshEntity(s)) throw new IllegalStateException("Shiki was refused");
            s.setOwnerUUID(p.getUUID());
            MasterManager.data(p).bind(ServantType.SHIKI_RYOUGI);
            MasterManager.data(p).setServantUuid(s.getUUID());
            servant = s;
        }));
        step(10, () -> server(sl -> {
            ServerPlayer p = player(sl);
            before[1] = MasterManager.data(p).bond();
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(com.grailwar.registry.GWItems.ICE_CREAM.get(), 1));
            servant.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
            if (!p.getMainHandItem().isEmpty()) throw new IllegalStateException("The ice cream was not handed over");
        }));
        shot(14, "meal_d_shiki");
        step(30, () -> server(sl -> {
            ServerPlayer p = player(sl);
            float bond = MasterManager.data(p).bond() - before[1];
            if (bond < 50) throw new IllegalStateException("Shiki treated the ice cream as an ordinary meal: bond +" + bond);
            LOG.info("[AutoTest] Shiki ate the strawberry ice cream: bond +{}", (int) bond);
        }));
        step(10, () -> server(sl -> {
            servant.discard();
            mc.execute(() -> mc.options.hideGui = false);
            LOG.info("[AutoTest] Meals passed");
        }));
    }

    private static void shotNow(String name) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, "gwtest/" + name + ".png", mc.getMainRenderTarget(), c -> {});
        LOG.info("[Shot] {}", name);
        shotIndex++;
    }

    /** {decisive tick, length in ticks} of a Servant's animation, read from its animation file. */
    private static int[] animTiming(ServantType type, String anim) {
        var file = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("grailwar", "animations/entity/" + type.id + ".animation.json");
        try (var reader = Minecraft.getInstance().getResourceManager().openAsReader(file)) {
            var root = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
            var a = root.getAsJsonObject("animations").getAsJsonObject(anim);
            double length = a.has("animation_length") ? a.get("animation_length").getAsDouble() : 0;
            double release = -1;
            var bones = a.getAsJsonObject("bones");
            for (String bone : new String[]{"arm_r", "torso", "arm_l"}) {
                if (!bones.has(bone) || !bones.getAsJsonObject(bone).has("rotation") || !bones.getAsJsonObject(bone).get("rotation").isJsonObject()) continue;
                for (var e : bones.getAsJsonObject(bone).getAsJsonObject("rotation").entrySet()) {
                    double time = Double.parseDouble(e.getKey());
                    length = Math.max(length, time);
                    if (release < 0 && e.getValue().isJsonObject() && e.getValue().getAsJsonObject().has("easing")
                            && e.getValue().getAsJsonObject().get("easing").getAsString().equals("easeoutexpo")) {
                        release = time;
                    }
                }
                if (release >= 0) break;
            }
            if (release < 0) release = length * 0.45;
            return new int[]{(int) Math.round(release * 20), (int) Math.ceil(length * 20)};
        } catch (Exception ex) {
            throw new IllegalStateException("Could not read the " + anim + " animation of " + type.id, ex);
        }
    }

    /** The same Servants drawn with a flat outer layer and with it built from voxels, from the front, the side and behind. */
    private static void voxelSuite() {
        ServantType[] picks = {ServantType.ARTHUR, ServantType.HERACLES, ServantType.CU_CHULAINN, ServantType.EMIYA,
                ServantType.AOKO, ServantType.GILGAMESH, ServantType.MEDUSA, ServantType.ARTORIA_ALTER};
        double x = 24, z = 24;
        for (int start = 0; start < picks.length; start += 4) {
            int first = start;
            step(start == 0 ? 65 : 8, () -> server(sl -> {
                rosterPreview.forEach(ServantEntity::discard);
                rosterPreview.clear();
                for (int index = first; index < first + 4; index++) {
                    ServantEntity actor = picks[index].entityType().create(sl);
                    if (actor == null) throw new IllegalStateException("Preview entity creation failed for " + picks[index].id);
                    actor.prepareSceneActor();
                    actor.moveTo(x - 3.3 + (index - first) * 2.2, groundY, z, 0, 0);
                    if (!sl.addFreshEntity(actor)) throw new IllegalStateException("Preview spawn failed for " + picks[index].id);
                    rosterPreview.add(actor);
                }
            }));
            for (boolean voxel : new boolean[]{false, true}) {
                String tag = (voxel ? "voxel" : "flat") + "_" + first;
                step(2, () -> com.grailwar.GWConfig.VOXEL_MODELS.set(voxel));
                camera(0, x, z, 0, 1.5, 6.2, 0, 1.0, 0);
                shot(20, tag + "_a_front");
                camera(0, x, z, 4.6, 2.3, 4.2, 0, 1.0, 0);
                shot(10, tag + "_b_side");
                camera(0, x, z, 0, 1.9, -6.2, 0, 1.0, 0);
                shot(10, tag + "_c_back");
                camera(0, x, z, -3.3, 1.75, 1.9, -3.3, 1.55, 0);
                shot(10, tag + "_d_face");
            }
        }
        step(8, () -> {
            com.grailwar.GWConfig.VOXEL_MODELS.set(true);
            server(sl -> {
                rosterPreview.forEach(ServantEntity::discard);
                rosterPreview.clear();
            });
            LOG.info("[AutoTest] Voxel comparison captured");
        });
    }

    private static void rosterSuite(ServantType[] types) {
        camera(0, 24, 24, 0, 2, 12, 0, 1, 0);
        for (int start = 0; start < types.length; start += 5) {
            int first = start;
            step(start == 0 ? 65 : 8, () -> server(sl -> {
                rosterPreview.forEach(ServantEntity::discard);
                rosterPreview.clear();
                for (int index = first; index < Math.min(first + 5, types.length); index++) {
                    ServantType type = types[index];
                    ServantEntity actor = type.entityType().create(sl);
                    if (actor == null) throw new IllegalStateException("Preview entity creation failed for " + type.id);
                    actor.prepareSceneActor();
                    actor.moveTo(17.6 + (index - first) * 3.2, groundY, 24, 0, 0);
                    if (!sl.addFreshEntity(actor)) throw new IllegalStateException("Preview spawn failed for " + type.id);
                    rosterPreview.add(actor);
                }
                LOG.info("[AutoTest] Roster preview {}: {}", first, rosterPreview.stream().map(actor -> actor.servantType().id).toList());
            }));
            shot(40, String.format("roster_%02d", start));
        }
        step(8, () -> server(sl -> {
            rosterPreview.forEach(ServantEntity::discard);
            rosterPreview.clear();
        }));
    }

    private static void referenceSuite() {
        double x = 24, z = 24;
        camera(0, x, z, -0.45, 1.45, 4.35, 0, 1, 0);
        step(65, () -> server(sl -> {
            var gilgamesh = GWEntities.GILGAMESH.get().create(sl);
            var enkidu = GWEntities.ENKIDU.get().create(sl);
            if (gilgamesh == null || enkidu == null) throw new IllegalStateException("Reference actors unavailable");
            gilgamesh.prepareSceneActor();
            enkidu.prepareSceneActor();
            gilgamesh.moveTo(x - 1.15, groundY, z, -10, 0);
            enkidu.moveTo(x + 1.15, groundY, z, 10, 0);
            if (!sl.addFreshEntity(gilgamesh) || !sl.addFreshEntity(enkidu)) throw new IllegalStateException("Reference spawn failed");
            servant = gilgamesh;
        }));
        shot(25, "gilgamesh_enkidu_front");
        camera(0, x, z, 0, 1.85, -4.3, 0, 1, 0);
        shot(15, "gilgamesh_enkidu_back");
        step(4, () -> server(sl -> {
            var action = servant.actionList().stream().filter(candidate -> candidate.name.equals("attack1")).findFirst().orElseThrow();
            servant.startAction(action, null);
        }));
        step(7, () -> server(sl -> {
            var bolts = sl.getEntities(GWEntities.GATE_WEAPON.get(), new AABB(servant.blockPosition()).inflate(10), bolt -> true);
            if (bolts.isEmpty()) throw new IllegalStateException("Aimed Gate of Babylon attack failed to spawn a weapon");
            long falseCount = Arrays.stream(ServantType.values()).filter(ServantType::answersCounterfeitGrail).count();
            if (falseCount != 6 || ServantType.RICHARD.answersCounterfeitGrail() || !ServantType.GILGAMESH.answersCounterfeitGrail()) {
                throw new IllegalStateException("Snowfield counterfeit roster is incorrect");
            }
            LOG.info("[AutoTest] Aimed Gate of Babylon shot and six-class false roster verified");
        }));
        shot(1, "gilgamesh_gate_weapon");
    }

    private static void duelSuite() {
        Minecraft.getInstance().options.hideGui = false;
        double x = 44.5, z = 44.5;
        camera(0, x, z, -1, 3.4, 11, 0, 1.5, 0);
        step(65, () -> server(sl -> {
            placeDuelActors(sl, ServantType.GILGAMESH, ServantType.ENKIDU, x, z, 100);
            if (ONLY.equals("duel")) run(sl, "clear @a");
        }));
        if (ONLY.equals("duel")) {
            step(9, () -> server(sl -> {
                var actor = rosterPreview.getLast();
                if (!actor.getNavigation().moveTo(x + 2, groundY, z + 4, 1)) {
                    throw new IllegalStateException("Could not create the walk-turn path");
                }
                actor.getLookControl().setLookAt(x + 12, groundY + 2, z, 120, 60);
            }));
            shot(14, "duel_walk");
            step(2, () -> {
                var level = Minecraft.getInstance().level;
                var dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
                boolean tested = false;
                for (var entity : level.entitiesForRendering()) {
                    if (!(entity instanceof ServantEntity actor) || actor.servantType() != ServantType.ENKIDU) continue;
                    if (!(dispatcher.getRenderer(actor) instanceof ServantRenderer<?> renderer)) continue;
                    var neck = renderer.getGeoModel().getAnimationProcessor().getBone("head_tracking");
                    if (neck == null) throw new IllegalStateException("Head tracking bone was not loaded");
                    if (Math.abs(neck.getRotY()) > 42 * Mth.DEG_TO_RAD + 0.01f || Math.abs(neck.getRotX()) > 24 * Mth.DEG_TO_RAD + 0.01f) {
                        throw new IllegalStateException("Walking head pose is unbounded");
                    }
                    if (actor.getX() >= x + 7.9) throw new IllegalStateException("Walking actor did not move: " + actor.position());
                    tested = true;
                }
                if (!tested) throw new IllegalStateException("Walking actor was not rendered");
                LOG.info("[AutoTest] Moving Enkidu rendered with bounded independent head tracking");
            });
            step(1, () -> server(sl -> {
                var actor = rosterPreview.getLast();
                actor.getNavigation().stop();
                actor.moveTo(x + 8, groundY, z, 90, 0);
                actor.setDeltaMovement(Vec3.ZERO);
            }));
        }
        shot(15, "duel_ready");
        step(3, () -> server(sl -> startDuel()));
        if (ONLY.equals("duel")) {
            step(9, () -> server(sl -> {
                var defender = rosterPreview.getLast();
                if (defender.getNp() != 0 || defender.currentAction() == null) {
                    throw new IllegalStateException("Enkidu did not spend charge on the counter NP");
                }
            }));
            shot(14, "duel_charge");
        }
        shot(ONLY.equals("duel") ? 10 : 38, "duel_impact");
        if (ONLY.equals("duel")) camera(1, x, z, -3, 6.4, 28, 0, 6.4, 0);
        shot(ONLY.equals("duel") ? 12 : 13, "duel_after");
        if (!ONLY.equals("duel")) return;
        step(1, () -> Minecraft.getInstance().gui.getChat().clearMessages(false));
        step(1, () -> server(sl -> {
            var attacker = rosterPreview.getFirst();
            var defender = rosterPreview.getLast();
            if (attacker.currentAction() != null || defender.currentAction() != null
                    || attacker.getHealth() != attacker.getMaxHealth() || defender.getHealth() != defender.getMaxHealth()) {
                throw new IllegalStateException("Enuma clash did not stop both damage routines");
            }
            LOG.info("[AutoTest] Both Enuma Elish casts canceled without damage");
            placeDuelActors(sl, ServantType.CU_CHULAINN, ServantType.EMIYA, x, z, 100);
            startDuel();
        }));
        camera(1, x, z, 1.8, 2.5, 6.8, 6.3, 1.2, 0);
        shot(12, "duel_rho_aias_cast");
        shot(10, "duel_rho_aias");
        step(1, () -> Minecraft.getInstance().gui.getChat().clearMessages(false));
        step(1, () -> server(sl -> {
            var attacker = rosterPreview.getFirst();
            var defender = rosterPreview.getLast();
            if (attacker.currentAction() != null || defender.currentAction() == null
                    || !defender.currentAction().name.equals("counter_aias") || defender.getHealth() != defender.getMaxHealth()) {
                throw new IllegalStateException("Rho Aias did not intercept Gae Bolg");
            }
            LOG.info("[AutoTest] EMIYA blocked Gae Bolg with Rho Aias");
            placeDuelActors(sl, ServantType.GILGAMESH, ServantType.ENKIDU, x, z, 0);
            startDuel();
        }));
        camera(0, x, z, -1, 3.4, 11, 0, 1.5, 0);
        shot(38, "duel_unanswered");
        step(2, () -> server(sl -> {
            var defender = rosterPreview.getLast();
            if (defender.getHealth() >= defender.getMaxHealth()) {
                throw new IllegalStateException("Unanswered Enuma Elish did not hit");
            }
            LOG.info("[AutoTest] Unanswered Enuma Elish still damages its target");
        }));
        step(10, () -> server(sl -> {
            rosterPreview.forEach(ServantEntity::discard);
            rosterPreview.clear();
            for (ServantType type : List.of(ServantType.ENKIDU, ServantType.RICHARD)) {
                var actor = type.entityType().create(sl);
                if (actor == null) throw new IllegalStateException("Rogue rival unavailable");
                actor.moveTo(x + (rosterPreview.isEmpty() ? -5 : 5), groundY, z, 0, 0);
                actor.setRogue(true);
                if (!sl.addFreshEntity(actor)) throw new IllegalStateException("Rogue rival spawn failed");
                rosterPreview.add(actor);
            }
        }));
        step(45, () -> server(sl -> {
            var first = rosterPreview.getFirst();
            var second = rosterPreview.getLast();
            if (first.getTarget() != second || second.getTarget() != first) {
                throw new IllegalStateException("Unexpected rogue targets: " + first.getTarget() + " / " + second.getTarget());
            }
            LOG.info("[AutoTest] Enkidu and Richard entered combat through their normal rogue AI");
        }));
        shot(7, "duel_rogue_rivals");
    }

    private static void placeDuelActors(ServerLevel level, ServantType type, ServantType opponent, double x, double z, int counterCharge) {
        rosterPreview.forEach(ServantEntity::discard);
        rosterPreview.clear();
        var attacker = type.entityType().create(level);
        var defender = opponent.entityType().create(level);
        if (attacker == null || defender == null) throw new IllegalStateException("Duel actors unavailable");
        attacker.moveTo(x - 8, groundY, z, -90, 0);
        defender.moveTo(x + 8, groundY, z, 90, 0);
        attacker.setNp(100);
        defender.setNp(counterCharge);
        attacker.devStripAi();
        defender.devStripAi();
        if (!level.addFreshEntity(attacker) || !level.addFreshEntity(defender)) throw new IllegalStateException("Duel spawn failed");
        rosterPreview.add(attacker);
        rosterPreview.add(defender);
    }

    private static void emiyaShowcase() {
        int x = 13;
        int z = 49;
        step(0, () -> Minecraft.getInstance().gui.getChat().clearMessages(false));
        camera(0, x, z, -3.4, 2.5, 3.9, 0, 1.3, 1.2);
        step(20, () -> server(sl -> {
            rosterPreview.forEach(ServantEntity::discard);
            rosterPreview.clear();
            run(sl, "time set noon");
            servant = GWEntities.EMIYA.get().create(sl);
            dummy = EntityType.HUSK.create(sl);
            if (servant == null || dummy == null) throw new IllegalStateException("Projection actors unavailable");
            servant.moveTo(x, groundY, z, 0, 0);
            dummy.moveTo(x, groundY, z + 7, 180, 0);
            servant.devStripAi();
            dummy.setNoAi(true);
            dummy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
            dummy.setHealth(100);
            if (!sl.addFreshEntity(servant) || !sl.addFreshEntity(dummy)) throw new IllegalStateException("Projection actors could not spawn");
            servant.setTarget(dummy);
            if (servant.orderSkill(0, dummy, null) != ServantEntity.Order.STARTED) {
                throw new IllegalStateException("Projection skill could not start");
            }
        }));
        shot(8, "emiya_projection_wires");
        step(5, () -> server(sl -> {
            var swords = sl.getEntitiesOfClass(GateWeaponEntity.class, new AABB(servant.blockPosition()).inflate(14));
            if (swords.size() != 3 || swords.stream().anyMatch(sword -> !sword.projected())) {
                throw new IllegalStateException("Projection did not launch three swords: " + swords.size());
            }
        }));
        camera(17, x, z, -10, 4, 4, 2, 3, 7);
        step(0, () -> Minecraft.getInstance().gui.getChat().clearMessages(false));
        step(6, () -> server(sl -> {
            dummy.setHealth(100);
            servant.setNp(100);
            if (!servant.releaseNoblePhantasmNow(dummy)) throw new IllegalStateException("Unlimited Blade Works could not start");
        }));
        shot(46, "emiya_ubw_field");
        shot(28, "emiya_ubw_volley");
        step(20, () -> server(sl -> {
            if (dummy.getHealth() >= 100) throw new IllegalStateException("Unlimited Blade Works volley did not hit");
            LOG.info("[AutoTest] Projection launched three swords and Unlimited Blade Works damaged its target");
        }));
        shot(67, "emiya_ubw_closed");
        camera(0, x, z, 2.5, 2.6, 6, 0, 1.4, 1.1);
        step(10, () -> server(sl -> {
            var shield = servant.actionList().stream().filter(action -> action.name.equals("counter_aias")).findFirst().orElseThrow();
            if (!servant.startAction(shield, dummy.isAlive() ? dummy : null)) throw new IllegalStateException("Rho Aias could not start");
        }));
        shot(6, "emiya_aias_opening");
        shot(12, "emiya_aias_bloom");
    }

    /**
     * Every Servant type, met as a stray, refuses a contract at full strength, accepts once beaten below half, and waits
     * in reserve when the next one is bound; switching, release and a save round trip keep the roster intact.
     */
    // =================================================================== the player as a magus
    private static final java.util.List<net.minecraft.world.entity.LivingEntity> DUMMIES = new java.util.ArrayList<>();

    /** Gives the player a birth that knows {@code s}. */
    private static void magusFor(ServerPlayer p, com.grailwar.magus.Spell s) {
        var md = com.grailwar.master.MasterManager.data(p);
        com.grailwar.magus.Bloodline line = com.grailwar.magus.Bloodline.TOHSAKA;
        com.grailwar.magus.Element el = com.grailwar.magus.Element.AVERAGE_ONE;
        com.grailwar.magus.Origin og = com.grailwar.magus.Origin.DORMANT;
        switch (s) {
            case PROJECTION, UNLIMITED_BLADE_WORKS -> {
                line = com.grailwar.magus.Bloodline.EMIYA;
                el = com.grailwar.magus.Element.SWORD;
                og = com.grailwar.magus.Origin.SWORD;
            }
            case ORIGIN_BULLET -> {
                line = com.grailwar.magus.Bloodline.EMIYA;
                el = com.grailwar.magus.Element.FIRE;
                og = com.grailwar.magus.Origin.SEVER_BIND;
            }
            case MYSTIC_EYES -> {
                line = com.grailwar.magus.Bloodline.RYOUGI;
                el = com.grailwar.magus.Element.VOID;
                og = com.grailwar.magus.Origin.NOTHINGNESS;
            }
            case SHADOW_BIND -> el = com.grailwar.magus.Element.IMAGINARY;
            case STASIS -> og = com.grailwar.magus.Origin.STILLNESS;
            default -> {
                if (s.kind == com.grailwar.magus.Spell.Kind.FAMILY) {
                    for (var b : com.grailwar.magus.Bloodline.values()) {
                        if (b.crest.contains(s)) {
                            line = b;
                            el = b.elements.get(0);
                            break;
                        }
                    }
                }
            }
        }
        md.setBirth(line, line.circuitsMax, line.quality, el, og);
        while (s == com.grailwar.magus.Spell.UNLIMITED_BLADE_WORKS && md.spellCasts(com.grailwar.magus.Spell.PROJECTION) < com.grailwar.magus.MagusManager.MARBLE_PRACTICE) {
            md.addSpellCast(com.grailwar.magus.Spell.PROJECTION);
        }
        md.setMana(md.maxMana());
        md.setSpellCooldown(s, 0);
    }

    private static void dummies(ServerLevel sl, int x, int z) {
        for (var d : DUMMIES) if (d.isAlive()) d.discard();
        DUMMIES.clear();
        for (var bolt : sl.getEntitiesOfClass(com.grailwar.entity.proj.SpellBoltEntity.class, new net.minecraft.world.phys.AABB(x - 40, groundY - 10, z - 40, x + 40, groundY + 40, z + 40))) bolt.discard();
        for (int i = -1; i <= 1; i++) {
            var husk = net.minecraft.world.entity.EntityType.HUSK.create(sl);
            if (husk == null) continue;
            husk.moveTo(x + 0.5 + i * 1.6, groundY, z + 7.5, 180, 0);
            husk.setNoAi(true);
            husk.setPersistenceRequired();
            sl.addFreshEntity(husk);
            DUMMIES.add(husk);
        }
    }

    private static float dummyDamage() {
        float dealt = 0;
        for (var d : DUMMIES) dealt += d.isAlive() ? d.getMaxHealth() - d.getHealth() : d.getMaxHealth();
        return dealt;
    }

    /** The casting poses, filmed from the front: each craft moves the arms its own way. */
    private static void poses() {
        int x = 60, z = 20;
        Minecraft mc = Minecraft.getInstance();
        step(90, () -> {
            mc.options.hideGui = true;
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
        });
        step(2, () -> server(sl -> {
            ServerPlayer p = player(sl);
            if (p == null) throw new IllegalStateException("Missing player");
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.getAbilities().flying = false;
            run(sl, "time set noon");
            run(sl, "weather clear");
        }));
        com.grailwar.magus.Spell[] crafts = {com.grailwar.magus.Spell.GANDR, com.grailwar.magus.Spell.JEWEL, com.grailwar.magus.Spell.FINN_SHOT,
                com.grailwar.magus.Spell.REINFORCEMENT, com.grailwar.magus.Spell.HACHITENSHO, com.grailwar.magus.Spell.BAJIQUAN,
                com.grailwar.magus.Spell.MYSTIC_EYES, com.grailwar.magus.Spell.WORM_SWARM};
        int[] wait = {3, 4, 6, 5, 3, 2, 6, 6};
        for (int i = 0; i < crafts.length; i++) {
            var spell = crafts[i];
            step(6, () -> server(sl -> {
                ServerPlayer p = player(sl);
                com.grailwar.magus.MagusManager.forget(p);
                p.teleportTo(sl, x + 0.5, groundY, z + 0.5, 0, 0);
                p.setYHeadRot(0);
                p.setDeltaMovement(Vec3.ZERO);
                p.setHealth(p.getMaxHealth() - 6);
                magusFor(p, spell);
                if (spell == com.grailwar.magus.Spell.JEWEL) p.getInventory().add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 2));
                if (!com.grailwar.magus.MagusManager.cast(p, spell, false)) throw new IllegalStateException("Could not cast " + spell.id);
            }));
            shot(spell.chant > 0 ? spell.chant / 2 : wait[i], "pose_" + spell.id);
            step(spell.chant + 18, () -> server(sl -> {
                for (var e : sl.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, player(sl).getBoundingBox().inflate(30),
                        e -> !(e instanceof ServerPlayer))) e.discard();
            }));
        }
        step(10, () -> {
            mc.options.hideGui = false;
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
        });
        step(2, () -> server(sl -> {
            player(sl).setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            LOG.info("[Poses] Every pose was filmed");
        }));
    }

    /** The skill wheel: the Master's crafts first, then a Servant's techniques, each chosen by letting go over a wedge. */
    private static void wheelSuite() {
        Minecraft mc = Minecraft.getInstance();
        double x = 40.5, z = 40.5;
        int[] chosen = new int[1], foe = {-1};
        step(80, () -> server(sl -> {
            ServerPlayer p = player(sl);
            restoreGround(sl, x, z);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
            p.teleportTo(sl, x, groundY, z, 0, 4);
            var md = com.grailwar.master.MasterManager.data(p);
            com.grailwar.magus.MagusManager.birth(p, com.grailwar.magus.Bloodline.TOHSAKA, false);
            md.setMana(md.maxMana() * 0.5f);
            com.grailwar.master.MasterManager.sync(p, md, null);
            run(sl, "title @a clear");
        }));
        step(30, () -> {
            mc.options.hideGui = false;
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            mc.player.setYRot(0);
            mc.player.setXRot(4);
            mc.gui.getChat().clearMessages(false);
        });
        shot(6, "wheel_00_hud");
        step(2, () -> com.grailwar.client.gui.SkillWheel.devHold(com.grailwar.client.gui.SkillWheel.Mode.CRAFTS, -1));
        shot(1, "wheel_01_opening");
        shot(8, "wheel_02_crafts");
        step(2, () -> com.grailwar.client.gui.SkillWheel.devHold(com.grailwar.client.gui.SkillWheel.Mode.CRAFTS, 3));
        shot(8, "wheel_03_crafts_lean");
        step(1, () -> {
            var known = com.grailwar.magus.MagusManager.known(mc.player.getData(com.grailwar.registry.GWAttachments.MASTER));
            chosen[0] = known.get(3).ordinal();
            if (com.grailwar.client.gui.SkillWheel.devCount() != known.size()) throw new IllegalStateException("The wheel does not hold every craft");
            com.grailwar.client.gui.SkillWheel.devRelease();
        });
        shot(2, "wheel_04_released");
        step(8, () -> server(sl -> {
            int now = com.grailwar.master.MasterManager.data(player(sl)).selectedSpell();
            if (now != chosen[0]) throw new IllegalStateException("Letting go did not ready the craft: " + now + " instead of " + chosen[0]);
            LOG.info("[Wheel] The craft under the pointer is ready");
        }));
        step(2, () -> com.grailwar.client.gui.SkillWheel.devHold(com.grailwar.client.gui.SkillWheel.Mode.CRAFTS, -1));
        step(5, com.grailwar.client.gui.SkillWheel::cancel);
        step(8, () -> server(sl -> {
            if (com.grailwar.master.MasterManager.data(player(sl)).selectedSpell() != chosen[0]) throw new IllegalStateException("Leaving the wheel changed the craft");
        }));
        step(2, () -> server(sl -> {
            com.grailwar.master.MasterManager.contract(player(sl), ServantType.ARTHUR, new Vec3(x - 3, groundY, z + 2));
            run(sl, "title @a clear");
            net.minecraft.world.entity.animal.IronGolem d = net.minecraft.world.entity.EntityType.IRON_GOLEM.create(sl);
            d.moveTo(x, groundY, z + 9, 180, 0);
            d.setNoAi(true);
            sl.addFreshEntity(d);
            foe[0] = d.getId();
        }));
        step(90, () -> {
            mc.options.hideGui = false;
            mc.gui.getChat().clearMessages(false);
            server(sl -> run(sl, "title @a clear"));
        });
        shot(6, "wheel_05_master_hud");
        step(2, () -> com.grailwar.client.gui.SkillWheel.devHold(com.grailwar.client.gui.SkillWheel.Mode.SERVANT, 1));
        shot(9, "wheel_06_servant");
        step(1, () -> com.grailwar.client.gui.SkillWheel.devRelease());
        step(4, () -> server(sl -> {
            ServantEntity s = com.grailwar.master.MasterManager.findServant(player(sl));
            var a = s == null ? null : s.currentAction();
            LOG.info("[Wheel] After the order the Servant is doing {}", a == null ? "nothing" : a.name);
            if (s == null || s.cooldownLeft(s.skillSlots().get(1).action()) <= 0) throw new IllegalStateException("The order from the wheel never reached the Servant");
        }));
        shot(4, "wheel_07_ordered");
        step(20, () -> com.grailwar.client.gui.SkillWheel.devHold(com.grailwar.client.gui.SkillWheel.Mode.SERVANT, 1));
        shot(9, "wheel_08_cooling");
        step(1, com.grailwar.client.gui.SkillWheel::cancel);
        step(2, () -> net.minecraft.client.KeyMapping.click(com.grailwar.client.Keys.POSSESS.getKey()));
        shot(30, "wheel_09_possessed");
        step(1, () -> com.grailwar.client.gui.SkillWheel.devHold(com.grailwar.client.gui.SkillWheel.Mode.SERVANT, 0));
        shot(9, "wheel_10_possessed_wheel");
        step(1, com.grailwar.client.gui.SkillWheel::devRelease);
        step(10, () -> net.minecraft.client.KeyMapping.click(com.grailwar.client.Keys.POSSESS.getKey()));
    }

    private static void magecraft() {
        int x = 60, z = 20;
        Minecraft mc = Minecraft.getInstance();
        java.util.List<String> silent = new java.util.ArrayList<>();
        step(90, () -> {
            mc.options.hideGui = true;
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
        });
        step(2, () -> server(sl -> {
            ServerPlayer p = player(sl);
            if (p == null) throw new IllegalStateException("Missing player");
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
            var md = com.grailwar.master.MasterManager.data(p);
            if (!md.born()) throw new IllegalStateException("The player's circuits never opened on joining");
            LOG.info("[Magecraft] Born into {} with {} circuits, quality {}, element {}, origin {}", md.bloodline().id, md.circuits(),
                    md.quality(), md.element().id, md.origin().id);
            for (var line : com.grailwar.magus.Bloodline.values()) {
                com.grailwar.magus.MagusManager.birth(p, line, false);
                var known = com.grailwar.magus.MagusManager.known(md);
                if (md.bloodline() != line || md.circuits() < line.circuitsMin || md.circuits() > line.circuitsMax)
                    throw new IllegalStateException(line.id + " was born with the wrong circuits");
                for (var c : line.crest) if (!known.contains(c)) throw new IllegalStateException(line.id + " lost its crest craft " + c.id);
                for (var c : com.grailwar.magus.Spell.values())
                    if (c.kind == com.grailwar.magus.Spell.Kind.COMMON && !known.contains(c)) throw new IllegalStateException(line.id + " cannot use " + c.id);
                if (known.contains(com.grailwar.magus.Spell.UNLIMITED_BLADE_WORKS)) throw new IllegalStateException("A newborn knew the Reality Marble");
                LOG.info("[Magecraft] {}: {} circuits, max mana {}, regen {}/s, crafts {}", line.id, md.circuits(), (int) md.maxMana(),
                        String.format("%.2f", md.circuitRegen() * 20), known.stream().map(k -> k.id).toList());
            }
            magusFor(p, com.grailwar.magus.Spell.UNLIMITED_BLADE_WORKS);
            var restored = new com.grailwar.master.MasterData();
            restored.deserializeNBT(sl.registryAccess(), md.serializeNBT(sl.registryAccess()));
            if (!restored.born() || restored.bloodline() != com.grailwar.magus.Bloodline.EMIYA || restored.origin() != com.grailwar.magus.Origin.SWORD
                    || !com.grailwar.magus.MagusManager.marbleOpen(restored))
                throw new IllegalStateException("The birth or the practice did not survive saving");
            md.setMana(5);
            if (com.grailwar.magus.MagusManager.cast(p, com.grailwar.magus.Spell.FINN_SHOT, false))
                throw new IllegalStateException("A craft outside the birth was cast");
            if (com.grailwar.magus.MagusManager.cast(p, com.grailwar.magus.Spell.PROJECTION, false))
                throw new IllegalStateException("A craft was cast without the mana for it");
            LOG.info("[Magecraft] All {} houses were born with their crests; saving and mana checks passed", com.grailwar.magus.Bloodline.values().length);
        }));
        java.util.List<com.grailwar.magus.Spell> order = new java.util.ArrayList<>(java.util.List.of(com.grailwar.magus.Spell.values()));
        order.remove(com.grailwar.magus.Spell.BOUNDED_FIELD);
        order.remove(com.grailwar.magus.Spell.UNLIMITED_BLADE_WORKS);
        order.add(com.grailwar.magus.Spell.BOUNDED_FIELD);
        order.add(com.grailwar.magus.Spell.UNLIMITED_BLADE_WORKS);
        java.util.Set<com.grailwar.magus.Spell> harmless = java.util.EnumSet.of(com.grailwar.magus.Spell.REINFORCEMENT, com.grailwar.magus.Spell.ANALYSIS,
                com.grailwar.magus.Spell.HEALING, com.grailwar.magus.Spell.SUGGESTION, com.grailwar.magus.Spell.BOUNDED_FIELD,
                com.grailwar.magus.Spell.TIME_ALTER, com.grailwar.magus.Spell.MYSTIC_EYES, com.grailwar.magus.Spell.PROJECTION,
                com.grailwar.magus.Spell.FAMILIAR, com.grailwar.magus.Spell.GOLEM, com.grailwar.magus.Spell.STASIS,
                com.grailwar.magus.Spell.BLOOD_OFFERING, com.grailwar.magus.Spell.FRAGARACH, com.grailwar.magus.Spell.DIVIDED_THOUGHT);
        ServantEntity[] scouted = new ServantEntity[1];
        for (var spell : order) {
            boolean[] alts = spell == com.grailwar.magus.Spell.PROJECTION ? new boolean[]{false, true} : new boolean[]{false};
            for (boolean alt : alts) {
                step(4, () -> server(sl -> {
                    ServerPlayer p = player(sl);
                    com.grailwar.magus.MagusManager.forget(p);
                    p.teleportTo(sl, x + 0.5, groundY, z + 0.5, 0, 6);
                    p.setDeltaMovement(Vec3.ZERO);
                    p.setHealth(p.getMaxHealth() - 6);
                    magusFor(p, spell);
                    if (spell == com.grailwar.magus.Spell.JEWEL) p.getInventory().add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 2));
                    dummies(sl, x, z);
                    if (spell == com.grailwar.magus.Spell.FAMILIAR) {
                        // a stray Servant out of sight for the familiar to find
                        var stray = ServantType.HERACLES.entityType().create(sl);
                        if (stray == null) throw new IllegalStateException("Could not place a Servant for the familiar");
                        stray.moveTo(x + 30.5, groundY, z - 25.5, 0, 0);
                        stray.devStripAi();
                        stray.setInvulnerable(true);
                        stray.setRogue(true);
                        sl.addFreshEntity(stray);
                        scouted[0] = stray;
                    }
                    if (!com.grailwar.magus.MagusManager.cast(p, spell, alt)) throw new IllegalStateException("Could not cast " + spell.id);
                    if (spell.chant == 0 && (alt || java.util.EnumSet.of(com.grailwar.magus.Spell.GANDR, com.grailwar.magus.Spell.JEWEL,
                            com.grailwar.magus.Spell.RUNE_FIRE, com.grailwar.magus.Spell.MAGIC_BULLET, com.grailwar.magus.Spell.BLACK_KEYS,
                            com.grailwar.magus.Spell.PLOY).contains(spell))) {
                        // turn the camera aside once the craft is thrown, so its flight crosses the frame
                        p.teleportTo(sl, x + 0.5, groundY, z + 0.5, 42, 8);
                    }
                    if (spell == com.grailwar.magus.Spell.MYSTIC_EYES) {
                        // the eyes are open: strike the middle dummy once
                        p.attack(DUMMIES.get(1));
                    }
                }));
                String name = "magecraft_" + spell.id + (alt ? "_alt" : "");
                boolean flies = java.util.EnumSet.of(com.grailwar.magus.Spell.GANDR, com.grailwar.magus.Spell.JEWEL, com.grailwar.magus.Spell.FINN_SHOT,
                        com.grailwar.magus.Spell.RUNE_FIRE, com.grailwar.magus.Spell.MAGIC_BULLET, com.grailwar.magus.Spell.BLACK_KEYS,
                        com.grailwar.magus.Spell.PLOY, com.grailwar.magus.Spell.ORIGIN_BULLET).contains(spell) || alt;
                shot(spell.chant + (spell == com.grailwar.magus.Spell.UNLIMITED_BLADE_WORKS ? 30 : flies ? 2 : 7), name);
                step(spell == com.grailwar.magus.Spell.STORCH_RITTER || spell == com.grailwar.magus.Spell.WORM_SWARM ? 30 : 16, () -> server(sl -> {
                    float dealt = dummyDamage();
                    LOG.info("[Magecraft] {}{} dealt {} to the dummies", spell.id, alt ? " (alt)" : "", String.format("%.1f", dealt));
                    boolean shouldHurt = !harmless.contains(spell) || alt || spell == com.grailwar.magus.Spell.MYSTIC_EYES;
                    if (shouldHurt && dealt <= 0.5f) silent.add(spell.id + (alt ? "_alt" : ""));
                    if (spell == com.grailwar.magus.Spell.FAMILIAR) {
                        ServantEntity stray = scouted[0];
                        boolean marked = stray != null && stray.hasEffect(net.minecraft.world.effect.MobEffects.GLOWING);
                        if (stray != null) stray.discard();
                        if (!marked) throw new IllegalStateException("The familiar did not find the Servant 39 blocks away");
                        LOG.info("[Magecraft] The familiar found and marked a Servant 39 blocks away");
                    }
                    if (spell == com.grailwar.magus.Spell.GOLEM) {
                        ServerPlayer p = player(sl);
                        var golems = sl.getEntitiesOfClass(net.minecraft.world.entity.animal.IronGolem.class, p.getBoundingBox().inflate(12));
                        if (golems.isEmpty()) throw new IllegalStateException("The golem craft raised nothing");
                        LOG.info("[Magecraft] The golem rose with {} health", (int) golems.get(0).getMaxHealth());
                        golems.forEach(net.minecraft.world.entity.Entity::discard);
                    }
                    if (spell == com.grailwar.magus.Spell.PROJECTION && !alt) {
                        ServerPlayer p = player(sl);
                        boolean held = false;
                        for (int i = 0; i < p.getInventory().getContainerSize(); i++)
                            held |= p.getInventory().getItem(i).is(com.grailwar.registry.GWItems.PROJECTED_BLADE.get());
                        if (!held) throw new IllegalStateException("Projection left nothing in the hand");
                    }
                }));
            }
        }
        // the elemental craft, once in each of the five elements
        for (var el : new com.grailwar.magus.Element[]{com.grailwar.magus.Element.FIRE, com.grailwar.magus.Element.WATER,
                com.grailwar.magus.Element.EARTH, com.grailwar.magus.Element.WIND, com.grailwar.magus.Element.ETHER}) {
            step(4, () -> server(sl -> {
                ServerPlayer p = player(sl);
                com.grailwar.magus.MagusManager.forget(p);
                p.teleportTo(sl, x + 0.5, groundY, z + 0.5, 0, 6);
                p.setDeltaMovement(Vec3.ZERO);
                var md = com.grailwar.master.MasterManager.data(p);
                md.setBirth(com.grailwar.magus.Bloodline.COMMONER, 20, 3, el, com.grailwar.magus.Origin.DORMANT);
                md.setMana(md.maxMana());
                md.setSpellCooldown(com.grailwar.magus.Spell.ELEMENTAL, 0);
                dummies(sl, x, z);
                if (!com.grailwar.magus.MagusManager.known(md).contains(com.grailwar.magus.Spell.ELEMENTAL))
                    throw new IllegalStateException("A magus of " + el.id + " has no elemental craft");
                if (!com.grailwar.magus.MagusManager.cast(p, com.grailwar.magus.Spell.ELEMENTAL, false))
                    throw new IllegalStateException("Could not cast the elemental craft of " + el.id);
            }));
            shot(3, "magecraft_elemental_" + el.id);
            step(16, () -> server(sl -> {
                float dealt = dummyDamage();
                LOG.info("[Magecraft] elemental ({}) dealt {} to the dummies", el.id, String.format("%.1f", dealt));
                if (dealt <= 0.5f) silent.add("elemental_" + el.id);
            }));
        }
        step(30, () -> server(sl -> {
            if (!silent.isEmpty()) throw new IllegalStateException("These crafts never touched the dummies: " + silent);
            LOG.info("[Magecraft] Every craft was cast and the harmful ones landed");
        }));
        step(10, () -> {
            mc.options.hideGui = false;
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
        });
        step(2, () -> server(sl -> {
            ServerPlayer p = player(sl);
            com.grailwar.magus.MagusManager.forget(p);
            magusFor(p, com.grailwar.magus.Spell.UNLIMITED_BLADE_WORKS);
            com.grailwar.master.MasterManager.data(p).setSelectedSpell(com.grailwar.magus.Spell.PROJECTION.ordinal());
            com.grailwar.master.MasterManager.data(p).setSpellCooldown(com.grailwar.magus.Spell.GANDR, 140);
        }));
        step(2, () -> mc.getToasts().clear());
        shot(12, "magecraft_hud");
        step(2, () -> {
            mc.getToasts().clear();
            mc.setScreen(new com.grailwar.client.screen.SpellScreen());
        });
        shot(14, "magecraft_screen");
        step(2, () -> mc.setScreen(null));
    }

    // =================================================================== shared combat maneuvers
    private static void maneuvers() {
        int x = 100, z = 20;
        Minecraft mc = Minecraft.getInstance();
        step(30, () -> mc.options.hideGui = true);
        // --- each maneuver forced once against a dummy, photographed mid-move
        record Pose(String move, int distance, int[] shots) {}
        Pose[] poses = {
                new Pose("dash", 13, new int[]{3, 6}),
                new Pose("evade", 4, new int[]{2}),
                new Pose("leap", 9, new int[]{9, 20}),
                new Pose("air_raid", 2, new int[]{5, 12, 20}),
        };
        double[] start = new double[3];
        float[] peak = new float[2];
        for (Pose pose : poses) {
            camera(10, x, z, 9, 3.2, pose.distance() / 2.0, 0, 1.6, pose.distance() / 2.0);
            canonCast(ServantType.ARTORIA_ALTER, pose.move(), x, z, pose.distance());
            step(0, () -> server(sl -> {
                // a dummy without AI cannot be moved at all; this one keeps its body but loses its will
                dummy.setNoAi(false);
                dummy.goalSelector.removeAllGoals(g -> true);
                dummy.targetSelector.removeAllGoals(g -> true);
                start[0] = servant.getX();
                start[1] = servant.getZ();
                start[2] = dummy.getHealth();
                peak[0] = 0;
                peak[1] = 0;
            }));
            int at = 0;
            for (int t = 0; t <= 28; t++) {
                final int tick = t;
                step(1, () -> server(sl -> {
                    peak[0] = Math.max(peak[0], (float) (servant.getY() - groundY));
                    peak[1] = Math.max(peak[1], (float) (dummy.getY() - groundY));
                }));
                for (int s : pose.shots()) if (s == t) shot(0, "maneuver_" + pose.move() + "_" + t);
            }
            step(2, () -> server(sl -> {
                double moved = Math.hypot(servant.getX() - start[0], servant.getZ() - start[1]);
                float dealt = (float) start[2] - dummy.getHealth();
                LOG.info("[Maneuvers] {}: moved {} blocks, rose {} (target rose {}), dealt {}", pose.move(), String.format("%.1f", moved),
                        String.format("%.1f", peak[0]), String.format("%.1f", peak[1]), String.format("%.1f", dealt));
                switch (pose.move()) {
                    case "dash" -> {
                        if (moved < 7) throw new IllegalStateException("The flash step covered only " + moved + " blocks");
                    }
                    case "evade" -> {
                        if (moved < 2) throw new IllegalStateException("The side hop moved only " + moved + " blocks");
                    }
                    case "leap" -> {
                        if (peak[0] < 2.5 || dealt <= 0) throw new IllegalStateException("The leap did not rise and land on its target");
                    }
                    case "air_raid" -> {
                        if (peak[1] < 2.5 || dealt <= 0) throw new IllegalStateException("The launcher did not carry its target into the air");
                    }
                    default -> {
                    }
                }
            }));
        }
        // --- blades meeting: both swing in the same instant
        ServantEntity[] pair = new ServantEntity[2];
        int[] clashes = new int[1], lastClash = new int[1];
        for (int round = 0; round < 8; round++) {
            final int r = round;
            step(r == 0 ? 10 : 30, () -> server(sl -> {
                if (servant != null) servant.discard();
                if (dummy != null) dummy.discard();
                for (ServantEntity s : pair) if (s != null) s.discard();
                ServerPlayer p = player(sl);
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                ServantType[] types = {ServantType.ARTORIA_ALTER, ServantType.HERACLES};
                for (int i = 0; i < 2; i++) {
                    ServantEntity s = com.grailwar.master.MasterManager.spawnRogueNear(p, types[i]);
                    if (s == null) throw new IllegalStateException("Could not call " + types[i]);
                    s.devStripAi();
                    s.devCooldown("evade", 200); // nobody steps aside: this is about the blades meeting
                    s.moveTo(x + 0.5 + (i == 0 ? -1.3 : 1.3), groundY, z + 50.5, i == 0 ? -90 : 90, 0);
                    s.setYHeadRot(i == 0 ? -90 : 90);
                    s.setYBodyRot(i == 0 ? -90 : 90);
                    pair[i] = s;
                }
            }));
            if (round == 0) camera(1, x, z + 50, 0, 2.2, -6, 0, 1.2, 0);
            step(2, () -> server(sl -> {
                for (int i = 0; i < 2; i++) {
                    ServantEntity s = pair[i], o = pair[1 - i];
                    s.setTarget(o);
                    var basic = s.actionList().stream().filter(a -> a.name.equals("attack1")).findFirst().orElseThrow();
                    if (!s.startAction(basic, o)) throw new IllegalStateException("Could not swing " + s.servantType());
                }
                lastClash[0] = 0;
            }));
            for (int t = 0; t < 12; t++) {
                final int tick = t;
                step(1, () -> server(sl -> {
                    int v = Math.max(pair[0].cooldownLeft("blade_clash"), pair[1].cooldownLeft("blade_clash"));
                    if (v > lastClash[0]) clashes[0]++;
                    lastClash[0] = v;
                }));
                if (r == 0 && (t == 6 || t == 10)) shot(0, "maneuver_clash_" + t);
            }
            step(1, () -> server(sl -> {
                if (pair[0].bindPartnerForTest() != null) LOG.info("[Maneuvers] The blades locked in round {}", r);
            }));
        }
        step(2, () -> server(sl -> {
            LOG.info("[Maneuvers] Blades met {} times in 8 simultaneous exchanges", clashes[0]);
            if (clashes[0] < 3) throw new IllegalStateException("Simultaneous swings met blade to blade only " + clashes[0] + " times");
            for (ServantEntity s : pair) if (s != null) s.discard();
        }));

        // --- an exchange of cuts: Archer and Lancer turn about each other trading blows until one gets through
        ServantEntity[] duo = new ServantEntity[2];
        double[] turn = new double[3];
        step(10, () -> server(sl -> {
            ServerPlayer p = player(sl);
            ServantType[] types = {ServantType.EMIYA, ServantType.CU_CHULAINN};
            for (int i = 0; i < 2; i++) {
                ServantEntity s = com.grailwar.master.MasterManager.spawnRogueNear(p, types[i]);
                if (s == null) throw new IllegalStateException("Could not call " + types[i]);
                s.devStripAi();
                s.devCooldown("evade", 200);
                s.moveTo(x + 0.5 + (i == 0 ? -1.2 : 1.2), groundY, z + 90.5, i == 0 ? -90 : 90, 0);
                s.setYHeadRot(i == 0 ? -90 : 90);
                s.setYBodyRot(i == 0 ? -90 : 90);
                duo[i] = s;
            }
            duo[0].setTarget(duo[1]);
            duo[1].setTarget(duo[0]);
            turn[0] = Math.atan2(duo[1].getZ() - duo[0].getZ(), duo[1].getX() - duo[0].getX());
            turn[1] = duo[0].getHealth() + duo[1].getHealth();
            duo[0].devExchange(duo[1]);
            if (duo[0].bindPartnerForTest() != duo[1]) throw new IllegalStateException("The exchange did not begin");
        }));
        camera(1, x, z + 90, 0, 2.4, -6.5, 0, 1.2, 0);
        int[] sparks = new int[1];
        for (int t = 0; t < 34; t++) {
            final int tick = t;
            step(1, () -> server(sl -> {
                if (duo[0].bindPartnerForTest() != null) {
                    double a = Math.atan2(duo[1].getZ() - duo[0].getZ(), duo[1].getX() - duo[0].getX());
                    double d = Math.abs(Mth.wrapDegrees(Math.toDegrees(a - turn[0])));
                    turn[2] = Math.max(turn[2], d);
                    if (tick % 3 == 0) sparks[0]++;
                }
            }));
            if (t == 6) shot(0, "maneuver_exchange_" + t);
        }
        step(4, () -> server(sl -> {
            float lost = (float) turn[1] - duo[0].getHealth() - duo[1].getHealth();
            double gap = duo[0].distanceTo(duo[1]);
            LOG.info("[Maneuvers] Archer and Lancer turned {} degrees about each other; {} was lost and they ended {} apart",
                    String.format("%.0f", turn[2]), String.format("%.1f", lost), String.format("%.1f", gap));
            if (duo[0].bindPartnerForTest() != null || duo[0].currentAction() != null) throw new IllegalStateException("The exchange never ended");
            if (turn[2] < 60) throw new IllegalStateException("The pair did not turn about each other: " + turn[2]);
            if (lost <= 0 && gap < 2.6) throw new IllegalStateException("The exchange ended with neither a cut nor a parting");
            for (ServantEntity s : duo) s.discard();
        }));

        // --- a slipped blow answered: Lancer rounds behind Archer and cuts
        double[] behind = new double[2];
        step(4, () -> server(sl -> {
            ServerPlayer p = player(sl);
            ServantType[] types = {ServantType.CU_CHULAINN, ServantType.EMIYA};
            for (int i = 0; i < 2; i++) {
                ServantEntity s = com.grailwar.master.MasterManager.spawnRogueNear(p, types[i]);
                if (s == null) throw new IllegalStateException("Could not call " + types[i]);
                s.devStripAi();
                s.devCooldown("evade", 200);
                s.moveTo(x + 0.5 + (i == 0 ? -2.2 : 1.2), groundY, z + 110.5, i == 0 ? -90 : 90, 0);
                s.setYHeadRot(i == 0 ? -90 : 90);
                s.setYBodyRot(i == 0 ? -90 : 90);
                duo[i] = s;
            }
            duo[0].setTarget(duo[1]);
            duo[1].setTarget(duo[0]);
            behind[0] = duo[1].getHealth();
            if (!duo[0].devRiposte(duo[1])) throw new IllegalStateException("Lancer would not answer");
        }));
        camera(1, x, z + 110, 2, 2.6, -6.5, 0, 1.2, 0);
        shot(1, "maneuver_riposte_1");
        shot(2, "maneuver_riposte_3");
        step(8, () -> server(sl -> {
            ServantEntity cu = duo[0], her = duo[1];
            Vec3 rel = cu.position().subtract(her.position()).multiply(1, 0, 1);
            Vec3 facing = her.getLookAngle().multiply(1, 0, 1).normalize();
            double dot = rel.normalize().dot(facing);
            float dealt = (float) behind[0] - her.getHealth();
            LOG.info("[Maneuvers] Lancer answered from {} Archer (facing {}) and cut him for {}", dot < -0.3 ? "behind" : dot < 0.3 ? "the flank of" : "in front of",
                    String.format("%.2f", dot), String.format("%.1f", dealt));
            if (dot > 0.3) throw new IllegalStateException("The riposte came from the front");
            if (dealt <= 0) throw new IllegalStateException("The riposte did not cut");
            for (ServantEntity s : duo) s.discard();
        }));

        // --- the chase: Archer is sent flying, Lancer overtakes him in the air and drives him into the ground
        double[] chase = new double[4];
        step(4, () -> server(sl -> {
            ServerPlayer p = player(sl);
            ServantType[] types = {ServantType.CU_CHULAINN, ServantType.EMIYA};
            for (int i = 0; i < 2; i++) {
                ServantEntity s = com.grailwar.master.MasterManager.spawnRogueNear(p, types[i]);
                if (s == null) throw new IllegalStateException("Could not call " + types[i]);
                s.devStripAi();
                s.devCooldown("evade", 200);
                s.moveTo(x + 0.5 + (i == 0 ? -4 : 0), groundY, z + 130.5, i == 0 ? -90 : 90, 0);
                duo[i] = s;
            }
            duo[0].setTarget(duo[1]);
            duo[1].setTarget(duo[0]);
            duo[1].setDeltaMovement(0.75, 0.95, 0);
            duo[1].hurtMarked = true;
            chase[0] = duo[1].getHealth();
            chase[1] = duo[1].getX();
            if (!duo[0].devPursuit(duo[1])) throw new IllegalStateException("Lancer would not give chase");
        }));
        camera(1, x, z + 130, 4, 3.2, -9, 4, 2.2, 0);
        shot(3, "maneuver_pursuit_3");
        step(1, () -> server(sl -> chase[2] = Math.max(chase[2], duo[1].getY() - groundY)));
        shot(6, "maneuver_pursuit_10");
        step(16, () -> server(sl -> {
            ServantEntity cu = duo[0], him = duo[1];
            float dealt = (float) chase[0] - him.getHealth();
            double travelled = cu.getX() - (x + 0.5 - 4);
            LOG.info("[Maneuvers] Lancer ran Archer down {} blocks away, {} up, and cut him for {}; he landed {}",
                    String.format("%.1f", travelled), String.format("%.1f", chase[2]), String.format("%.1f", dealt), him.onGround() ? "hard" : "still falling");
            if (dealt <= 0) throw new IllegalStateException("The chase never caught him");
            if (travelled < 2.5) throw new IllegalStateException("Lancer did not give chase: " + travelled);
            if (!him.onGround()) throw new IllegalStateException("Archer was never brought down");
            if (cu.currentAction() != null) throw new IllegalStateException("The chase never ended");
            for (ServantEntity s : duo) s.discard();
        }));

        // --- the stand-off: Saber circles Lancer at the edge of reach, keeping the gap
        double[] circle = new double[3];
        step(4, () -> server(sl -> {
            ServerPlayer p = player(sl);
            ServantType[] types = {ServantType.ARTHUR, ServantType.CU_CHULAINN};
            for (int i = 0; i < 2; i++) {
                ServantEntity s = com.grailwar.master.MasterManager.spawnRogueNear(p, types[i]);
                if (s == null) throw new IllegalStateException("Could not call " + types[i]);
                s.devStripAi();
                s.moveTo(x + 0.5 + (i == 0 ? -5.5 : 0), groundY, z + 150.5, i == 0 ? -90 : 90, 0);
                duo[i] = s;
            }
            duo[0].setTarget(duo[1]);
            duo[1].setTarget(duo[0]);
            circle[0] = Math.atan2(duo[0].getZ() - duo[1].getZ(), duo[0].getX() - duo[1].getX());
            if (!duo[0].devStandoff(duo[1])) throw new IllegalStateException("Saber would not take the measure of her foe");
        }));
        camera(1, x, z + 150, -2.5, 3.0, -8, -2.5, 1.2, 0);
        shot(12, "maneuver_standoff");
        step(16, () -> server(sl -> {
            ServantEntity saber = duo[0], cu = duo[1];
            double angle = Math.atan2(saber.getZ() - cu.getZ(), saber.getX() - cu.getX());
            double turned = Math.toDegrees(Math.abs(Math.atan2(Math.sin(angle - circle[0]), Math.cos(angle - circle[0]))));
            double gap = saber.distanceTo(cu);
            LOG.info("[Maneuvers] Saber circled Lancer through {} degrees, {} apart", String.format("%.0f", turned), String.format("%.1f", gap));
            if (turned < 25) throw new IllegalStateException("Saber barely circled: " + turned);
            if (gap < 3.8 || gap > 7.5) throw new IllegalStateException("The stand-off lost its distance: " + gap);
            for (ServantEntity s : duo) s.discard();
        }));

        // --- two beams meeting head-on push against each other
        ServantEntity[] beams = new ServantEntity[2];
        boolean[] seen = new boolean[2];
        step(10, () -> server(sl -> {
            ServerPlayer p = player(sl);
            ServantType[] types = {ServantType.KARNA, ServantType.SIEGFRIED};
            for (int i = 0; i < 2; i++) {
                ServantEntity s = com.grailwar.master.MasterManager.spawnRogueNear(p, types[i]);
                if (s == null) throw new IllegalStateException("Could not call " + types[i]);
                s.devStripAi();
                s.moveTo(x + 0.5 + (i == 0 ? -11 : 11), groundY, z + 70.5, i == 0 ? -90 : 90, 0);
                s.setYHeadRot(i == 0 ? -90 : 90);
                s.setYBodyRot(i == 0 ? -90 : 90);
                s.setNp(100);
                beams[i] = s;
            }
            beams[0].setTarget(beams[1]);
            beams[1].setTarget(beams[0]);
        }));
        camera(2, x, z + 70, 0, 5, -13, 0, 2, 0);
        step(2, () -> server(sl -> {
            var np = beams[0].actionList().stream().filter(a -> a.name.equals("np")).findFirst().orElseThrow();
            if (!beams[0].startAction(np, beams[1])) throw new IllegalStateException("Karna could not begin her Noble Phantasm");
        }));
        for (int t = 0; t < 260; t++) {
            final int tick = t;
            step(1, () -> server(sl -> {
                boolean on = com.grailwar.combat.NPClashSystem.struggling(beams[0]);
                if (on && !seen[0]) {
                    seen[0] = true;
                    LOG.info("[Maneuvers] The beams locked at tick {}", tick);
                }
                if (seen[0] && !on && !seen[1]) {
                    seen[1] = true;
                    LOG.info("[Maneuvers] The struggle ended at tick {}: Karna {} / Siegfried {}", tick,
                            String.format("%.0f", beams[0].getHealth()), String.format("%.0f", beams[1].getHealth()));
                }
            }));
            if (t == 18 || t == 30 || t == 44 || t == 60 || t == 80) shot(0, "maneuver_struggle_" + t);
        }
        step(2, () -> server(sl -> {
            if (!seen[0]) throw new IllegalStateException("The two Noble Phantasms never pushed against each other");
            if (!seen[1]) throw new IllegalStateException("The beam struggle never resolved");
            for (ServantEntity s : beams) if (s != null) s.discard();
        }));

        // --- two strays who hate each other, left to fight on their own
        java.util.Set<String> used = new java.util.TreeSet<>();
        ServantEntity[] duel = new ServantEntity[2];
        step(10, () -> server(sl -> {
            if (servant != null) servant.discard();
            if (dummy != null) dummy.discard();
            ServerPlayer p = player(sl);
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            ServantType[] rivals = {ServantType.ARTORIA_ALTER, ServantType.HERACLES};
            for (int i = 0; i < 2; i++) {
                ServantEntity s = com.grailwar.master.MasterManager.spawnRogueNear(p, rivals[i]);
                if (s == null) throw new IllegalStateException("Could not call " + rivals[i]);
                s.moveTo(x + 0.5 + (i == 0 ? -9 : 9), groundY, z + 30.5, i == 0 ? -90 : 90, 0);
                duel[i] = s;
            }
            duel[0].setTarget(duel[1]);
            duel[1].setTarget(duel[0]);
        }));
        camera(2, x, z + 30, 0, 9, -16, 0, 1, 0);
        for (int t = 0; t < 900; t++) {
            final int tick = t;
            step(1, () -> server(sl -> {
                for (ServantEntity s : duel) {
                    if (s == null || !s.isAlive()) continue;
                    if (s.currentAction() != null) used.add(s.currentAction().name);
                    // keep them on each other, not on the watching player
                    ServantEntity other = s == duel[0] ? duel[1] : duel[0];
                    if (other != null && other.isAlive() && s.getTarget() != other) s.setTarget(other);
                    if (s.getHealth() < s.getMaxHealth() * 0.3f) s.setHealth(s.getMaxHealth());
                }
            }));
            if (t % 150 == 75) shot(0, "maneuver_duel_" + t);
        }
        step(2, () -> server(sl -> {
            LOG.info("[Maneuvers] The duel used: {}", used);
            java.util.Set<String> shared = new java.util.TreeSet<>(used);
            shared.retainAll(java.util.Set.of("dash", "evade", "leap", "air_raid"));
            if (shared.size() < 2) throw new IllegalStateException("The strays fought without moving between blows: " + used);
            for (ServantEntity s : duel) if (s != null) s.discard();
            LOG.info("[Maneuvers] Shared maneuvers seen in a free fight: {}", shared);
        }));
    }

    // =================================================================== food and weapons from the stories
    private static void provisions() {
        int x = 140, z = 20;
        Minecraft mc = Minecraft.getInstance();
        step(30, () -> mc.options.hideGui = true);
        // every recipe loads
        step(2, () -> server(sl -> {
            String[] names = {"mapo_tofu", "emiya_bento", "ciel_curry", "kohaku_medicine", "kings_wine", "hamburger", "obanyaki",
                    "strawberry_ice_cream", "black_tea", "contender", "contender_round", "calico_m950", "parabellum_rounds", "azoth_sword", "black_key", "kanshou_bakuya", "nanaya_knife", "tiger_shinai", "hisui_cooking", "mystic_eye_killer"};
            for (String n : names) {
                if (sl.getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("grailwar", n)).isEmpty()) {
                    throw new IllegalStateException("Missing recipe " + n);
                }
            }
            LOG.info("[Provisions] All {} recipes are loaded", names.length);
        }));
        // a row of everything, standing on display
        step(2, () -> server(sl -> {
            ServerPlayer p = player(sl);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            String[] shown = {"mapo_tofu", "emiya_bento", "ciel_curry", "kohaku_medicine", "kings_wine", "hamburger", "obanyaki",
                    "strawberry_ice_cream", "black_tea", "azoth_sword", "black_key", "kanshou_bakuya", "nanaya_knife", "tiger_shinai", "jewel_sword"};
            for (int i = 0; i < shown.length; i++) {
                run(sl, String.format(java.util.Locale.ROOT, "summon item_display %.2f %.1f %d {item:{id:\"grailwar:%s\",count:1},billboard:\"fixed\",transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.9f,0.9f,0.9f]},Tags:[\"gw_showcase\"]}",
                        x - 6.2 + i * 0.95 + 0.5, groundY + 2, z + 4, shown[i]));
            }
        }));
        camera(4, x + 0.5, z + 4, 0, 2.1, -5.8, 0, 2, 0);
        shot(6, "provisions_showcase");
        step(2, () -> server(sl -> run(sl, "kill @e[tag=gw_showcase]")));

        // eating
        String[] foods = {"mapo_tofu", "emiya_bento", "ciel_curry", "kohaku_medicine", "kings_wine", "hamburger", "obanyaki",
                "strawberry_ice_cream", "black_tea"};
        for (String food : foods) {
            step(3, () -> server(sl -> {
                ServerPlayer p = player(sl);
                p.removeAllEffects();
                p.getFoodData().setFoodLevel(6);
                var md = com.grailwar.master.MasterManager.data(p);
                if (!md.born()) com.grailwar.magus.MagusManager.birth(p, com.grailwar.magus.Bloodline.TOHSAKA, false);
                md.setMana(10);
                var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("grailwar", food));
                var stack = new net.minecraft.world.item.ItemStack(item);
                var left = stack.finishUsingItem(sl, p);
                float mana = md.mana();
                var effects = p.getActiveEffects().stream().map(e -> e.getEffect().getRegisteredName()).toList();
                LOG.info("[Provisions] {}: food {} mana {} effects {} left {}", food, p.getFoodData().getFoodLevel(), String.format("%.0f", mana), effects, left);
                switch (food) {
                    case "mapo_tofu" -> {
                        if (!p.hasEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST) || !p.hasEffect(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE)
                                || !left.is(net.minecraft.world.item.Items.BOWL)) throw new IllegalStateException("The mapo did nothing");
                    }
                    case "emiya_bento" -> {
                        if (mana < 39 || !p.hasEffect(net.minecraft.world.effect.MobEffects.REGENERATION)) throw new IllegalStateException("The lunch did not restore anything");
                    }
                    case "ciel_curry" -> {
                        if (!p.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED)) throw new IllegalStateException("The curry had no effect");
                    }
                    case "kohaku_medicine" -> {
                        if (effects.isEmpty() && mana < 20) throw new IllegalStateException("The remedy had no effect at all");
                        if (!left.is(net.minecraft.world.item.Items.GLASS_BOTTLE)) throw new IllegalStateException("The remedy kept its bottle");
                    }
                    case "hamburger" -> {
                        if (!p.hasEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST) || p.getFoodData().getFoodLevel() < 14)
                            throw new IllegalStateException("The burger did not fill");
                    }
                    case "obanyaki" -> {
                        if (!p.hasEffect(net.minecraft.world.effect.MobEffects.REGENERATION) || !p.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED))
                            throw new IllegalStateException("The oban-yaki did nothing");
                    }
                    case "strawberry_ice_cream" -> {
                        if (!p.hasEffect(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE)) throw new IllegalStateException("The ice cream did not cool");
                    }
                    case "black_tea" -> {
                        if (mana < 29 || !p.hasEffect(net.minecraft.world.effect.MobEffects.REGENERATION) || !left.is(net.minecraft.world.item.Items.BOWL))
                            throw new IllegalStateException("The tea settled nothing");
                    }
                    default -> {
                        if (p.getEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST) == null
                                || p.getEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST).getAmplifier() < 1) throw new IllegalStateException("The wine was weak");
                    }
                }
            }));
        }

        // Black Keys: one, then three at once
        for (int volley = 0; volley < 2; volley++) {
            final boolean three = volley == 1;
            step(4, () -> server(sl -> {
                ServerPlayer p = player(sl);
                p.removeAllEffects();
                p.teleportTo(sl, x + 0.5, groundY, z + 0.5, 0, 4);
                dummies(sl, x, z);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(com.grailwar.registry.GWItems.BLACK_KEY.get(), 16));
                p.setShiftKeyDown(three);
                p.getMainHandItem().use(sl, p, net.minecraft.world.InteractionHand.MAIN_HAND);
                p.setShiftKeyDown(false);
                int left = p.getMainHandItem().getCount();
                if (left != (three ? 13 : 15)) throw new IllegalStateException("Throwing Black Keys left " + left);
            }));
            shot(2, three ? "provisions_black_keys_three" : "provisions_black_key");
            step(14, () -> server(sl -> {
                float dealt = dummyDamage();
                LOG.info("[Provisions] Black Key {} dealt {}", three ? "volley" : "throw", String.format("%.1f", dealt));
                if (dealt <= 0) throw new IllegalStateException("The Black Key missed");
                player(sl).getCooldowns().removeCooldown(com.grailwar.registry.GWItems.BLACK_KEY.get());
            }));
        }

        // Kanshou and Bakuya: thrown out wide, curving back in on the same husk
        camera(4, x + 0.5, z + 0.5, 5, 3, 2, 0, 1.2, 4);
        step(2, () -> server(sl -> {
            ServerPlayer p = player(sl);
            p.teleportTo(sl, x + 0.5, groundY, z + 0.5, 0, 4);
            dummies(sl, x, z);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(com.grailwar.registry.GWItems.KANSHOU_BAKUYA.get()));
            p.getMainHandItem().use(sl, p, net.minecraft.world.InteractionHand.MAIN_HAND);
            p.teleportTo(sl, x + 5.5, groundY + 3 - p.getEyeHeight(), z + 2.5, 135, 25);
        }));
        shot(2, "provisions_kanshou_bakuya");
        step(18, () -> server(sl -> {
            float dealt = dummyDamage();
            LOG.info("[Provisions] Kanshou and Bakuya dealt {}", String.format("%.1f", dealt));
            if (dealt < 10) throw new IllegalStateException("The married blades did not both land");
        }));

        // the Azoth dagger: the same craft costs less through it
        step(4, () -> server(sl -> {
            ServerPlayer p = player(sl);
            p.teleportTo(sl, x + 0.5, groundY, z + 0.5, 0, 4);
            dummies(sl, x, z);
            magusFor(p, com.grailwar.magus.Spell.GANDR);
            var md = com.grailwar.master.MasterManager.data(p);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
            md.setMana(md.maxMana());
            float before = md.mana();
            com.grailwar.magus.MagusManager.cast(p, com.grailwar.magus.Spell.GANDR, false);
            float plain = before - md.mana();
            md.setSpellCooldown(com.grailwar.magus.Spell.GANDR, 0);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(com.grailwar.registry.GWItems.AZOTH_SWORD.get()));
            md.setMana(md.maxMana());
            com.grailwar.magus.MagusManager.cast(p, com.grailwar.magus.Spell.GANDR, false);
            float through = md.maxMana() - md.mana();
            LOG.info("[Provisions] Gandr costs {} bare-handed and {} through the Azoth dagger", plain, through);
            if (through >= plain) throw new IllegalStateException("The Azoth dagger saved no mana");
        }));

        // the Contender: a plain round, then the same gun in the hands of an origin of severing and binding
        for (int k = 0; k < 2; k++) {
            final boolean origin = k == 1;
            step(4, () -> server(sl -> {
                ServerPlayer p = player(sl);
                p.teleportTo(sl, x + 0.5, groundY, z + 0.5, 0, 4);
                dummies(sl, x, z);
                magusFor(p, origin ? com.grailwar.magus.Spell.ORIGIN_BULLET : com.grailwar.magus.Spell.GANDR);
                p.getInventory().clearContent();
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(com.grailwar.registry.GWItems.CONTENDER.get()));
                p.getInventory().add(new net.minecraft.world.item.ItemStack(com.grailwar.registry.GWItems.CONTENDER_ROUND.get(), 3));
                p.getCooldowns().removeCooldown(com.grailwar.registry.GWItems.CONTENDER.get());
                p.getMainHandItem().use(sl, p, net.minecraft.world.InteractionHand.MAIN_HAND);
                int rounds = p.getInventory().countItem(com.grailwar.registry.GWItems.CONTENDER_ROUND.get());
                if (rounds != 2) throw new IllegalStateException("The Contender used " + (3 - rounds) + " rounds for one shot");
                // the recoil lifts the muzzle and nothing else: the shooter stays where they stand
                if (p.distanceToSqr(x + 0.5, groundY, z + 0.5) > 0.25) throw new IllegalStateException("The Contender's recoil moved the shooter to " + p.position());
                if (p.getXRot() > -1) throw new IllegalStateException("The Contender's recoil did not lift the view: " + p.getXRot());
            }));
            shot(1, origin ? "provisions_contender_origin" : "provisions_contender");
            step(10, () -> server(sl -> {
                float dealt = dummyDamage();
                LOG.info("[Provisions] The Contender's {} dealt {}", origin ? "Origin Bullet" : "round", String.format("%.1f", dealt));
                if (dealt < 8) throw new IllegalStateException("The Contender missed");
                // a husk has no circuits: the Origin Bullet hits it softer than a plain round, so the two are told apart
                if (!origin) contenderPlain[0] = dealt;
                else if (dealt >= contenderPlain[0] - 2) throw new IllegalStateException("The origin of severing and binding changed nothing");
            }));
        }
        step(2, () -> server(sl -> {
            // out of rounds: a dry click and nothing fired
            ServerPlayer p = player(sl);
            p.getInventory().clearContent();
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(com.grailwar.registry.GWItems.CONTENDER.get()));
            p.getCooldowns().removeCooldown(com.grailwar.registry.GWItems.CONTENDER.get());
            int before = sl.getEntitiesOfClass(com.grailwar.entity.proj.SpellBoltEntity.class, p.getBoundingBox().inflate(6)).size();
            p.getMainHandItem().use(sl, p, net.minecraft.world.InteractionHand.MAIN_HAND);
            int after = sl.getEntitiesOfClass(com.grailwar.entity.proj.SpellBoltEntity.class, p.getBoundingBox().inflate(6)).size();
            if (after > before) throw new IllegalStateException("The empty Contender still fired");
        }));

        // the Calico: a held trigger empties rounds into a husk, and only sparks off a Servant
        ServantEntity[] target = new ServantEntity[1];
        float[] servantHp = new float[1];
        // the trigger is held on the client, as a player holds it, once the client has turned to face the husks
        step(4, () -> server(sl -> {
            ServerPlayer p = player(sl);
            p.teleportTo(sl, x + 0.5, groundY, z + 0.5, 0, 4);
            dummies(sl, x, z);
            p.getInventory().clearContent();
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(com.grailwar.registry.GWItems.CALICO.get()));
            p.getInventory().add(new net.minecraft.world.item.ItemStack(com.grailwar.registry.GWItems.PARABELLUM_ROUNDS.get(), 30));
            p.getCooldowns().removeCooldown(com.grailwar.registry.GWItems.CALICO.get());
        }));
        // the trigger held down for twenty ticks, a tick at a time
        for (int t = 0; t < 20; t++) {
            final int held = t;
            step(1, () -> server(sl -> calicoTick(player(sl), held)));
            if (t == 9) shot(0, "provisions_calico");
        }
        step(6, () -> server(sl -> {
            ServerPlayer p = player(sl);
            int spent = 30 - p.getInventory().countItem(com.grailwar.registry.GWItems.PARABELLUM_ROUNDS.get());
            float dealt = dummyDamage();
            LOG.info("[Provisions] The Calico fired {} rounds and dealt {}", spent, String.format("%.1f", dealt));
            if (spent < 6) throw new IllegalStateException("The Calico fired only " + spent + " rounds in a second");
            if (p.distanceToSqr(x + 0.5, groundY, z + 0.5) > 0.25) throw new IllegalStateException("The Calico's recoil moved the shooter to " + p.position());
            if (dealt < 6) throw new IllegalStateException("The Calico's burst missed the husks");
            for (var d : DUMMIES) d.discard();
            DUMMIES.clear();
            // a Servant in the line of fire
            var sv = com.grailwar.core.ServantType.ARTHUR.entityType().create(sl);
            if (sv == null) throw new IllegalStateException("No Servant to shoot at");
            sv.moveTo(x + 0.5, groundY, z + 7.5, 180, 0);
            sv.devStripAi();
            sv.setRogue(true);
            sl.addFreshEntity(sv);
            target[0] = sv;
            servantHp[0] = sv.getHealth();
            p.getCooldowns().removeCooldown(com.grailwar.registry.GWItems.CALICO.get());
            p.teleportTo(sl, x + 0.5, groundY, z + 0.5, 0, 4);
        }));
        for (int t = 0; t < 16; t++) {
            final int held = t;
            step(1, () -> server(sl -> calicoTick(player(sl), held)));
        }
        step(6, () -> server(sl -> {
            ServerPlayer p = player(sl);
            float lost = servantHp[0] - target[0].getHealth();
            target[0].discard();
            if (lost > 0.01f) throw new IllegalStateException("Ordinary bullets hurt a Servant: " + lost);
            LOG.info("[Provisions] The Calico's rounds only sparked off a Servant");
        }));

        // the tiger shinai sends people flying
        step(10, () -> server(sl -> {
            ServerPlayer p = player(sl);
            p.teleportTo(sl, x + 0.5, groundY, z + 5.5, 0, 4);
            dummies(sl, x, z);
            var husk = (net.minecraft.world.entity.Mob) DUMMIES.get(1);
            husk.setNoAi(false);
            husk.goalSelector.removeAllGoals(g -> true);
            husk.targetSelector.removeAllGoals(g -> true);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(com.grailwar.registry.GWItems.TIGER_SHINAI.get()));
            p.resetAttackStrengthTicker();
            start3[0] = husk.getZ();
            p.attack(husk);
        }));
        step(8, () -> server(sl -> {
            double flew = DUMMIES.get(1).getZ() - start3[0];
            LOG.info("[Provisions] The shinai knocked the husk back {} blocks", String.format("%.1f", flew));
            if (flew < 1.5) throw new IllegalStateException("The shinai barely moved its target");
            for (var d : DUMMIES) d.discard();
        }));

        // the jewel sword: a Tohsaka lets the next world's light through and keeps some of its mana
        var jewel = new net.minecraft.world.item.ItemStack[1];
        step(10, () -> server(sl -> {
            ServerPlayer p = player(sl);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.setHealth(p.getMaxHealth());
            com.grailwar.magus.MagusManager.birth(p, com.grailwar.magus.Bloodline.TOHSAKA, false);
            p.teleportTo(sl, x + 0.5, groundY, z + 0.5, 0, 3);
            p.setYHeadRot(0);
            dummies(sl, x, z);
            jewel[0] = new net.minecraft.world.item.ItemStack(com.grailwar.registry.GWItems.JEWEL_SWORD.get());
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, jewel[0]);
            var md = com.grailwar.master.MasterManager.data(p);
            md.setMana(0);
            int struck = com.grailwar.item.MysticWeaponItem.kaleidoscope(p, jewel[0], net.minecraft.world.InteractionHand.MAIN_HAND);
            float dealt = dummyDamage();
            LOG.info("[Provisions] The jewel sword's light struck {} for {}, returned {} mana, wore {}", struck, dealt, md.mana(), jewel[0].getDamageValue());
            if (struck < 1 || dealt < 20) throw new IllegalStateException("The jewel sword's light missed: " + struck + " / " + dealt);
            if (md.mana() < 11.9f) throw new IllegalStateException("No mana came through the jewel sword: " + md.mana());
            if (jewel[0].getDamageValue() != 1) throw new IllegalStateException("The jewel sword did not wear as it should: " + jewel[0].getDamageValue());
            if (p.getHealth() < p.getMaxHealth()) throw new IllegalStateException("A Tohsaka was hurt by the jewel sword");
        }));
        shot(2, "provisions_jewel_sword");
        camera(1, x + 0.5, z + 0.5, -7, 3.2, 2, 0, 1.4, 9);
        shot(1, "provisions_jewel_sword_side");
        // anyone else pays for the draught with their own body; held in hand, the blade keeps mana seeping through
        step(20, () -> server(sl -> {
            ServerPlayer p = player(sl);
            com.grailwar.magus.MagusManager.birth(p, com.grailwar.magus.Bloodline.COMMONER, false);
            p.invulnerableTime = 0;
            float before = p.getHealth();
            com.grailwar.item.MysticWeaponItem.kaleidoscope(p, jewel[0], net.minecraft.world.InteractionHand.MAIN_HAND);
            float lost = before - p.getHealth();
            if (lost < 1.5f) throw new IllegalStateException("The jewel sword cost an outsider nothing: " + lost);
            if (!p.hasEffect(net.minecraft.world.effect.MobEffects.CONFUSION)) throw new IllegalStateException("An outsider kept a steady head");
            if (jewel[0].getDamageValue() != 3) throw new IllegalStateException("An outsider's swing did not wear the blade harder: " + jewel[0].getDamageValue());
            LOG.info("[Provisions] An outsider paid {} health for the jewel sword's light", lost);
            com.grailwar.master.MasterManager.data(p).setMana(0);
        }));
        step(45, () -> server(sl -> {
            ServerPlayer p = player(sl);
            float mana = com.grailwar.master.MasterManager.data(p).mana();
            LOG.info("[Provisions] Holding the jewel sword drew {} mana from the next world", mana);
            if (mana < 2.9f) throw new IllegalStateException("Holding the jewel sword drew no mana: " + mana);
            p.removeAllEffects();
            p.setHealth(p.getMaxHealth());
            for (var d : DUMMIES) d.discard();
        }));
        // Hisui's cooking: whatever happens, something does
        step(4, () -> server(sl -> {
            ServerPlayer p = player(sl);
            int[] seen = new int[2];
            for (int i = 0; i < 12; i++) {
                p.removeAllEffects();
                var dish = new net.minecraft.world.item.ItemStack(com.grailwar.registry.GWItems.HISUI_COOKING.get());
                dish.getItem().finishUsingItem(dish, sl, p);
                boolean bad = p.hasEffect(net.minecraft.world.effect.MobEffects.CONFUSION) || p.hasEffect(net.minecraft.world.effect.MobEffects.POISON)
                        || p.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS);
                boolean good = p.hasEffect(net.minecraft.world.effect.MobEffects.ABSORPTION);
                if (bad == good) throw new IllegalStateException("Hisui's cooking did neither harm nor good");
                seen[bad ? 0 : 1]++;
            }
            LOG.info("[Provisions] Twelve plates of Hisui's cooking: {} went badly, {} were somehow good", seen[0], seen[1]);
            if (seen[0] == 0) throw new IllegalStateException("Hisui's cooking was never bad, which is not believable");
            p.removeAllEffects();
            p.getFoodData().setFoodLevel(20);
        }));
        // the Mystic Eye Killer: worn, the eyes rest; opening them takes the glasses off
        step(4, () -> {
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
            server(sl -> {
                ServerPlayer p = player(sl);
                com.grailwar.magus.MagusManager.forget(p);
                com.grailwar.magus.MagusManager.birth(p, com.grailwar.magus.Bloodline.RYOUGI, false);
                p.teleportTo(sl, x + 0.5, groundY, z + 0.5, 0, 0);
                p.setYHeadRot(0);
                p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(com.grailwar.registry.GWItems.MYSTIC_EYE_KILLER.get()));
                com.grailwar.master.MasterManager.data(p).setSpellCooldown(com.grailwar.magus.Spell.MYSTIC_EYES, 200);
            });
        });
        shot(20, "provisions_glasses");
        step(4, () -> server(sl -> {
            ServerPlayer p = player(sl);
            var md = com.grailwar.master.MasterManager.data(p);
            int cd = md.spellCooldown(com.grailwar.magus.Spell.MYSTIC_EYES);
            LOG.info("[Provisions] Behind the glasses the eyes rested: cooldown 200 -> {} in about 24 ticks", cd);
            if (cd > 200 - 40) throw new IllegalStateException("The eyes did not rest behind the glasses: " + cd);
            md.setSpellCooldown(com.grailwar.magus.Spell.MYSTIC_EYES, 0);
            md.setMana(md.maxMana());
            if (!com.grailwar.magus.MagusManager.cast(p, com.grailwar.magus.Spell.MYSTIC_EYES, false)) throw new IllegalStateException("Could not open the eyes");
            if (com.grailwar.item.MysticEyeKillerItem.worn(p)) throw new IllegalStateException("The eyes opened behind the glasses");
            boolean pocketed = p.getInventory().contains(new net.minecraft.world.item.ItemStack(com.grailwar.registry.GWItems.MYSTIC_EYE_KILLER.get()));
            if (!pocketed) throw new IllegalStateException("The glasses were lost when the eyes opened");
            LOG.info("[Provisions] Opening the eyes took the glasses off and put them away");
            com.grailwar.magus.MagusManager.forget(p);
            p.getInventory().clearContent();
        }));
        step(10, () -> {
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            server(sl -> {
                ServerPlayer p = player(sl);
                p.removeAllEffects();
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                LOG.info("[Provisions] Every food and weapon worked");
            });
        });
    }

    private static final double[] start3 = new double[1];

    /** One tick of the Calico's trigger held down, as the game calls it while the use key is held. */
    private static void calicoTick(ServerPlayer p, int held) {
        var gun = p.getMainHandItem();
        gun.getItem().onUseTick(p.level(), p, gun, gun.getUseDuration(p) - held);
    }
    private static final float[] contenderPlain = new float[1];

    // =================================================================== structures of the open world
    /** The Association's broker comes by, walks up to the player and lays out his wares; a purchase goes through. */
    private static void broker() {
        Minecraft mc = Minecraft.getInstance();
        com.grailwar.entity.npc.MagusBrokerEntity[] b = new com.grailwar.entity.npc.MagusBrokerEntity[1];
        step(60, () -> mc.options.hideGui = true);
        step(4, () -> server(sl -> {
            ServerPlayer p = player(sl);
            run(sl, "time set noon");
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.teleportTo(sl, 40.5, groundY, 0.5, 90, 10);
            p.setYHeadRot(90);
            b[0] = com.grailwar.war.Brokers.arrive(p, 5);
            if (b[0] == null) throw new IllegalStateException("No broker arrived");
            b[0].moveTo(36.5, groundY, 0.5, -90, 0);
            b[0].setYHeadRot(-90);
        }));
        shot(30, "broker_arrives");
        step(4, () -> server(sl -> {
            ServerPlayer p = player(sl);
            var offers = b[0].getOffers();
            long relics = offers.stream().filter(o -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(o.getResult().getItem()).getPath().startsWith("catalyst_")).count();
            LOG.info("[Broker] {} offers, {} relics: {}", offers.size(), relics, offers.stream()
                    .map(o -> o.getCostA().getCount() + " " + o.getCostA().getItem() + " -> " + o.getResult().getCount() + " " + o.getResult().getItem()).toList());
            if (offers.size() < 9) throw new IllegalStateException("The broker brought too little: " + offers.size());
            if (relics != 2) throw new IllegalStateException("The broker should carry two relics, carried " + relics);
            // buy a bottle of seal ink the way the trading screen does
            p.getInventory().add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD, 16));
            var ink = offers.get(0);
            var costs = p.getInventory();
            costs.clearOrCountMatchingItems(s -> s.is(net.minecraft.world.item.Items.EMERALD), ink.getCostA().getCount(), p.inventoryMenu.getCraftSlots());
            b[0].notifyTrade(ink);
            p.getInventory().add(ink.assemble());
            boolean got = p.getInventory().contains(new net.minecraft.world.item.ItemStack(com.grailwar.registry.GWItems.SEAL_INK.get()));
            if (!got || ink.getUses() != 1) throw new IllegalStateException("The purchase did not go through");
            b[0].setTradingPlayer(p);
            b[0].openTradingScreen(p, b[0].getDisplayName(), 1);
        }));
        step(10, () -> mc.options.hideGui = false);
        shot(20, "broker_wares");
        step(10, () -> {
            if (mc.player != null) mc.player.closeContainer();
            mc.options.hideGui = true;
        });
        step(4, () -> server(sl -> {
            b[0].discard();
            player(sl).setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            LOG.info("[Broker] The broker came, sold and went");
        }));
        step(4, () -> mc.options.hideGui = false);
    }

    /** The houses generated as worldgen does, through their template pools: each one's paintings hang on its walls. */
    private static void paintings() {
        Minecraft mc = Minecraft.getInstance();
        // a single-piece house is turned at random as it is placed, so load far enough round the player for any turn
        step(30, () -> {
            mc.options.hideGui = true;
            farView(10);
        });
        String[] houses = {"tohsaka_mansion", "einzbern_castle", "church_chapel", "tohno_mansion", "emiya_residence", "matou_mansion",
                "magus_workshop", "kuonji_mansion"};
        int[] expected = {3, 3, 1, 3, 2, 2, 1, 3};
        java.util.List<net.minecraft.world.entity.decoration.Painting> hung = new java.util.ArrayList<>();
        for (int i = 0; i < houses.length; i++) {
            String house = houses[i];
            int want = expected[i];
            int x = 3000 + i * 400;
            step(4, () -> server(sl -> {
                // stand over the site first, so its chunks load around the player as they do in play
                ServerPlayer p = player(sl);
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
                p.teleportTo(sl, x + 0.5, groundY + 30, 0.5, 0, 30);
            }));
            step(100, () -> server(sl -> runLogged(sl, "place structure grailwar:" + house + " " + x + " " + (int) groundY + " 0")));
            // the command refuses a site whose chunks are still loading: if nothing was placed, wait and place it again
            step(60, () -> server(sl -> {
                var placed = sl.getEntitiesOfClass(net.minecraft.world.entity.decoration.Painting.class, new AABB(x - 180, -64, -180, x + 180, 320, 180));
                if (placed.isEmpty()) runLogged(sl, "place structure grailwar:" + house + " " + x + " " + (int) groundY + " 0");
            }));
            step(10, () -> server(sl -> {
                var found = sl.getEntitiesOfClass(net.minecraft.world.entity.decoration.Painting.class,
                        new AABB(x - 180, -64, -180, x + 180, 320, 180),
                        e -> e.getVariant().unwrapKey().map(k -> k.location().getNamespace().equals("grailwar")).orElse(false));
                LOG.info("[Paintings] {} hung {}: {}", house, found.size(), found.stream().map(e -> e.getVariant().unwrapKey().get().location().getPath()
                        + "@" + e.getPos().toShortString() + "/" + e.getDirection()).toList());
                if (found.size() != want) throw new IllegalStateException(house + " should hang " + want + " paintings, hung " + found.size());
                for (var e : found) {
                    if (!e.survives()) throw new IllegalStateException(house + "'s painting at " + e.getPos() + " has no wall behind it");
                }
                hung.addAll(found);
            }));
        }
        step(4, () -> server(sl -> {
            run(sl, "time set noon");
            ServerPlayer p = player(sl);
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 20000, 0, false, false));
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
        }));
        for (int i = 0; i < 6; i++) {
            int n = i;
            step(6, () -> server(sl -> {
                var e = hung.get(n * 3 % hung.size());
                var d = e.getDirection();
                Vec3 c = e.getBoundingBox().getCenter();
                double back = 1.6 + 0.9 * Math.max(e.getVariant().value().width(), e.getVariant().value().height());
                Vec3 eye = c.add(d.getStepX() * back, 0, d.getStepZ() * back);
                float yaw = (float) Math.toDegrees(Math.atan2(d.getStepX(), -d.getStepZ()));
                ServerPlayer p = player(sl);
                p.teleportTo(sl, eye.x, eye.y - p.getEyeHeight(), eye.z, yaw, 0);
                p.setYHeadRot(yaw);
                p.setDeltaMovement(Vec3.ZERO);
            }));
            // the client needs a few seconds to receive and build the chunks so far from where it stood
            shot(90, "painting_" + i);
        }
        step(10, () -> mc.options.hideGui = false);
        step(2, () -> server(sl -> {
            ServerPlayer p = player(sl);
            p.removeEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION);
            LOG.info("[Paintings] Every house hung its paintings: {}", hung.size());
        }));
    }

    private static void wilds() {
        Minecraft mc = Minecraft.getInstance();
        step(30, () -> mc.options.hideGui = true);
        BlockPos castle = new BlockPos(260, (int) groundY - 4, 0);
        BlockPos workshop = new BlockPos(380, (int) groundY - 4, 0);
        BlockPos chapel = new BlockPos(420, (int) groundY - 4, 0);
        step(5, () -> server(sl -> {
            for (int cx = 15; cx <= 28; cx++) for (int cz = -1; cz <= 7; cz++) sl.getChunk(cx, cz);
            var reg = sl.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            for (String n : new String[]{"einzbern_castle", "magus_workshop", "church_chapel"}) {
                if (reg.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("grailwar", n)) == null) {
                    throw new IllegalStateException("Structure " + n + " is not registered for world generation");
                }
            }
            placeTemplate(sl, "einzbern_castle", castle);
            placeTemplate(sl, "magus_workshop", workshop);
            placeTemplate(sl, "church_chapel", chapel);
            run(sl, "time set 1000");
            int chests = 0;
            for (BlockPos pos : BlockPos.betweenClosed(castle.offset(-2, 0, -2), chapel.offset(24, 50, 34))) {
                if (sl.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity c && c.getLootTable() != null) chests++;
            }
            for (String table : new String[]{"einzbern_castle", "magus_workshop", "church_chapel"}) {
                var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                        net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("grailwar", "chests/" + table));
                if (sl.getServer().reloadableRegistries().getLootTable(key) == net.minecraft.world.level.storage.loot.LootTable.EMPTY) {
                    throw new IllegalStateException("Loot table " + table + " did not load");
                }
            }
            LOG.info("[Wilds] Placed the castle, the workshop and the chapel with {} loot chests", chests);
            if (chests < 4) throw new IllegalStateException("Expected at least four loot chests, found " + chests);
            if (!sl.getBlockState(castle.offset(48, 6, 13)).is(GWBlocks.LEYLINE_ANCHOR.get())) throw new IllegalStateException("The castle's ritual anchor is missing");
            if (!sl.getBlockState(chapel.offset(15, 3 + 19, 40)).is(Blocks.BELL)) throw new IllegalStateException("The chapel bell is missing");
        }));
        camera(30, castle.getX(), castle.getZ(), 48.5, 34, 120, 48, 16, 40);
        shot(160, "wilds_castle_front");
        camera(5, castle.getX(), castle.getZ(), 48.5, 3.6, 47.5, 48, 8, 25);
        shot(25, "wilds_castle_hall");
        camera(5, workshop.getX(), workshop.getZ(), 12, 16, 32, 12, 4, 12);
        shot(25, "wilds_workshop");
        camera(5, chapel.getX(), chapel.getZ(), 38, 14, 60, 15, 12, 26);
        shot(25, "wilds_chapel");
        camera(5, chapel.getX(), chapel.getZ(), -6, 10, 34, 12, 6, 24);
        shot(25, "wilds_chapel_yard");
        camera(5, chapel.getX(), chapel.getZ(), 15.5, 1.7, 35.5, 15, 4, 12);
        shot(25, "wilds_chapel_inside");
        camera(5, chapel.getX(), chapel.getZ(), 15.5, 6.7, 33.5, 15, 3, 14);
        shot(25, "wilds_chapel_loft");
        camera(5, chapel.getX(), chapel.getZ(), 15.5, 2.7, 18.5, 15, 5, 36);
        shot(25, "wilds_chapel_back");
        // the castle's guardian
        step(5, () -> server(sl -> {
            ServerPlayer p = player(sl);
            p.teleportTo(sl, castle.getX() + 48.5, groundY, castle.getZ() + 70.5, 0, 0);
            com.grailwar.world.StructureEncounters.guardian(p);
            var found = sl.getEntitiesOfClass(ServantEntity.class, p.getBoundingBox().inflate(30),
                    s -> s.servantType() == ServantType.HERACLES && s.isRogue());
            if (found.isEmpty()) throw new IllegalStateException("The Einzbern castle's guardian did not appear");
            LOG.info("[Wilds] The castle's guardian rose");
            found.forEach(Entity::discard);
        }));
        // the workshop's Caster and the chapel's executor
        step(5, () -> server(sl -> {
            ServerPlayer p = player(sl);
            p.teleportTo(sl, workshop.getX() + 12.5, groundY, workshop.getZ() + 30.5, 0, 0);
            com.grailwar.world.StructureEncounters.workshopCaster(p);
            var caster = sl.getEntitiesOfClass(ServantEntity.class, p.getBoundingBox().inflate(30),
                    s -> s.servantType().servantClass == com.grailwar.core.ServantClass.CASTER && s.isRogue());
            if (caster.isEmpty()) throw new IllegalStateException("No Caster haunted the workshop");
            String casterId = caster.get(0).servantType().id;
            caster.forEach(Entity::discard);
            p.teleportTo(sl, chapel.getX() + 10.5, groundY, chapel.getZ() + 36.5, 0, 0);
            com.grailwar.world.StructureEncounters.executor(p);
            var ciel = sl.getEntitiesOfClass(ServantEntity.class, p.getBoundingBox().inflate(30),
                    s -> s.servantType() == ServantType.CIEL && s.isRogue());
            if (ciel.isEmpty()) throw new IllegalStateException("No executor waited in the chapel");
            ciel.forEach(Entity::discard);
            LOG.info("[Wilds] {} haunted the workshop and the executor waited in the chapel", casterId);
            // the temple's gatekeeper, the puppeteer and Snowfield's false Servant
            com.grailwar.world.StructureEncounters.gatekeeper(p);
            com.grailwar.world.StructureEncounters.puppeteer(p);
            com.grailwar.world.StructureEncounters.falseServant(p);
            var met = sl.getEntitiesOfClass(ServantEntity.class, p.getBoundingBox().inflate(30), ServantEntity::isRogue);
            boolean kojiro = met.stream().anyMatch(s -> s.servantType() == ServantType.KOJIRO);
            boolean touko = met.stream().anyMatch(s -> s.servantType() == ServantType.TOUKO_AOZAKI);
            var fake = met.stream().filter(s -> s.servantType().answersCounterfeitGrail()).findFirst();
            met.forEach(Entity::discard);
            if (!kojiro) throw new IllegalStateException("No Assassin kept the temple gate");
            if (!touko) throw new IllegalStateException("No puppeteer kept the puppet workshop");
            if (fake.isEmpty()) throw new IllegalStateException("No false Servant answered at the Snowfield outpost");
            LOG.info("[Wilds] The gatekeeper, the puppeteer and the false Servant {} all appeared", fake.get().servantType().id);
        }));

        // Fuyuki's two old houses, out in the open world
        BlockPos tohsaka = new BlockPos(480, (int) groundY - 4, 0);
        // the test world's floor is at -64, too shallow for the whole cellar: the house stands a little proud of the grass
        BlockPos matou = new BlockPos(600, (int) groundY - 4, 0);
        BlockPos[] cellarChest = new BlockPos[1];
        step(5, () -> server(sl -> {
            for (int cx = 29; cx <= 43; cx++) for (int cz = -1; cz <= 7; cz++) sl.getChunk(cx, cz);
            var reg = sl.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            for (String n : new String[]{"tohsaka_mansion", "matou_mansion"}) {
                if (reg.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("grailwar", n)) == null)
                    throw new IllegalStateException("Structure " + n + " is not registered for world generation");
                var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                        net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("grailwar", "chests/" + n));
                if (sl.getServer().reloadableRegistries().getLootTable(key) == net.minecraft.world.level.storage.loot.LootTable.EMPTY)
                    throw new IllegalStateException("Loot table " + n + " did not load");
            }
            placeTemplate(sl, "tohsaka_mansion", tohsaka);
            placeTemplate(sl, "matou_mansion", matou);
            String[] found = new String[2];
            for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(tohsaka.getX(), matou.getY(), tohsaka.getZ()), matou.offset(90, 45, 100))) {
                if (sl.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity c && c.getLootTable() != null) {
                    String table = c.getLootTable().location().getPath();
                    if (table.equals("chests/tohsaka_mansion")) found[0] = pos.toShortString();
                    if (table.equals("chests/matou_mansion")) {
                        found[1] = pos.toShortString();
                        cellarChest[0] = pos.immutable();
                    }
                }
            }
            if (found[0] == null || found[1] == null) throw new IllegalStateException("A house is missing its chest: " + java.util.Arrays.toString(found));
            if (cellarChest[0].getY() >= matou.getY() + 6) throw new IllegalStateException("The Matou chest is not down in the cellar: " + cellarChest[0]);
            int ladders = 0;
            for (BlockPos pos : BlockPos.betweenClosed(cellarChest[0].offset(-2, 0, -10), cellarChest[0].offset(12, 12, 10)))
                if (sl.getBlockState(pos).is(Blocks.LADDER)) ladders++;
            if (ladders < 3) throw new IllegalStateException("There is no way down into the Matou cellar");
            LOG.info("[Wilds] The Tohsaka house's chest at {} and the Matou cellar's at {}, {} rungs down", found[0], found[1], ladders);
        }));
        camera(30, tohsaka.getX(), tohsaka.getZ(), -30, 34, 50, 45, 8, 50);
        shot(30, "wilds_tohsaka");
        camera(5, matou.getX(), matou.getZ(), -26, 30, 36, 40, 10, 36);
        shot(30, "wilds_matou");
        step(5, () -> server(sl -> {
            ServerPlayer p = player(sl);
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 400, 0, false, false));
        }));
        // the cellar lies under the house's middle: the pit round (62, 33), the walkway's top at y 2 (oy -2 here)
        camera(5, matou.getX(), matou.getZ(), 67.5, 1.2, 33.5, 56, -1, 32);
        shot(25, "wilds_matou_cellar");
        camera(5, matou.getX(), matou.getZ(), 66.5, 3.5, 39.5, 61, -4, 30);
        shot(25, "wilds_matou_pit");
        step(5, () -> server(sl -> {
            ServerPlayer p = player(sl);
            p.teleportTo(sl, tohsaka.getX() + 4.5, groundY + 4, tohsaka.getZ() + 50.5, 270, 0);
            com.grailwar.world.StructureEncounters.heiress(p);
            var rin = sl.getEntitiesOfClass(com.grailwar.entity.master.RivalMasterEntity.class, p.getBoundingBox().inflate(30),
                    m -> m.rival() == com.grailwar.entity.master.RivalMasterEntity.Rival.RIN);
            if (rin.isEmpty()) throw new IllegalStateException("Nobody kept watch over the Tohsaka house");
            rin.forEach(m -> {
                if (m.servant() != null) m.servant().discard();
                m.discard();
            });
            p.teleportTo(sl, matou.getX() + 4.5, matou.getY() + 8, matou.getZ() + 36.5, 270, 0);
            com.grailwar.world.StructureEncounters.matouDaughter(p);
            var sakura = sl.getEntitiesOfClass(com.grailwar.entity.master.RivalMasterEntity.class, p.getBoundingBox().inflate(30),
                    m -> m.rival() == com.grailwar.entity.master.RivalMasterEntity.Rival.SAKURA);
            if (sakura.isEmpty()) throw new IllegalStateException("Nobody came up from the Matou cellar");
            sakura.forEach(m -> {
                if (m.servant() != null) m.servant().discard();
                m.discard();
            });
            LOG.info("[Wilds] Rin kept the Tohsaka gate and Sakura came up from the Matou cellar");
        }));

        // the Emiya house: its storehouse keeps a circle on the floor, a knight by night and a tiger in the dojo by day
        BlockPos emiya = new BlockPos(740, (int) groundY - 4, 0);
        step(5, () -> server(sl -> {
            for (int cx = 45; cx <= 55; cx++) for (int cz = -1; cz <= 7; cz++) sl.getChunk(cx, cz);
            if (sl.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                    .get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("grailwar", "emiya_residence")) == null)
                throw new IllegalStateException("The Emiya house is not registered for world generation");
            placeTemplate(sl, "emiya_residence", emiya);
            BlockPos loot = null, anchor = null;
            for (BlockPos pos : BlockPos.betweenClosed(emiya, emiya.offset(120, 24, 108))) {
                if (sl.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity c && c.getLootTable() != null
                        && c.getLootTable().location().getPath().equals("chests/emiya_residence")) loot = pos.immutable();
                if (sl.getBlockState(pos).is(GWBlocks.LEYLINE_ANCHOR.get())) anchor = pos.immutable();
            }
            if (loot == null) throw new IllegalStateException("The storehouse has no chest worth opening");
            if (anchor == null) throw new IllegalStateException("The storehouse lost its circle");
            if (loot.distManhattan(anchor) > 16) throw new IllegalStateException("The chest is not in the storehouse: " + loot + " / " + anchor);
            LOG.info("[Wilds] The Emiya storehouse keeps its circle at {} and its chest at {}", anchor.toShortString(), loot.toShortString());
        }));
        camera(30, emiya.getX(), emiya.getZ(), 60, 40, -30, 60, 6, 50);
        shot(30, "wilds_emiya");
        // the sky darkens on the tick after the clock is set, so the visit comes a few ticks later
        step(5, () -> server(sl -> run(sl, "time set 18000")));
        step(5, () -> server(sl -> {
            ServerPlayer p = player(sl);
            p.teleportTo(sl, emiya.getX() + 99.5, emiya.getY() + 5, emiya.getZ() + 30.5, 0, 0);
            com.grailwar.world.StructureEncounters.emiyaHouse(p);
            var knight = sl.getEntitiesOfClass(ServantEntity.class, p.getBoundingBox().inflate(30),
                    s -> s.servantType() == ServantType.ARTHUR && s.isRogue());
            if (knight.isEmpty()) throw new IllegalStateException("Nobody waited in the storehouse at night");
            knight.forEach(Entity::discard);
            run(sl, "time set 1000");
        }));
        step(5, () -> server(sl -> {
            ServerPlayer p = player(sl);
            com.grailwar.world.StructureEncounters.emiyaHouse(p);
            var tiger = sl.getEntitiesOfClass(ServantEntity.class, p.getBoundingBox().inflate(30),
                    s -> s.servantType() == ServantType.TAIGA && s.isRogue());
            if (tiger.isEmpty()) throw new IllegalStateException("The dojo was empty by day");
            tiger.forEach(Entity::discard);
            LOG.info("[Wilds] A knight waited in the Emiya storehouse by night, and the tiger held the dojo by day");
        }));

        // the Tohno house: a mansion deep in its own forest; the princess by night, the eldest son by day
        BlockPos tohno = new BlockPos(880, (int) groundY - 4, 0);
        step(5, () -> server(sl -> {
            for (int cx = 54; cx <= 63; cx++) for (int cz = -1; cz <= 8; cz++) sl.getChunk(cx, cz);
            if (sl.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                    .get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("grailwar", "tohno_mansion")) == null)
                throw new IllegalStateException("The Tohno house is not registered for world generation");
            placeTemplate(sl, "tohno_mansion", tohno);
            BlockPos loot = null;
            int trunks = 0, carpet = 0;
            for (BlockPos pos : BlockPos.betweenClosed(tohno, tohno.offset(116, 29, 122))) {
                if (sl.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity c && c.getLootTable() != null
                        && c.getLootTable().location().getPath().equals("chests/tohno_mansion")) loot = pos.immutable();
                var st = sl.getBlockState(pos);
                if (st.is(net.minecraft.world.level.block.Blocks.DARK_OAK_LOG) || st.is(net.minecraft.world.level.block.Blocks.OAK_LOG)) trunks++;
                if (st.is(net.minecraft.world.level.block.Blocks.RED_CARPET)) carpet++;
            }
            if (loot == null) throw new IllegalStateException("The Tohno house has no chest");
            if (trunks < 200) throw new IllegalStateException("The Tohno forest is thin: " + trunks + " logs");
            if (carpet < 10) throw new IllegalStateException("The mansion has no hall: " + carpet);
            LOG.info("[Wilds] The Tohno house's chest is at {}, among {} logs of forest", loot.toShortString(), trunks);
        }));
        camera(30, tohno.getX(), tohno.getZ(), 58, 46, 150, 58, 6, 40);
        shot(30, "wilds_tohno");
        step(5, () -> server(sl -> run(sl, "time set 18000")));
        step(5, () -> server(sl -> {
            ServerPlayer p = player(sl);
            p.teleportTo(sl, tohno.getX() + 58.5, tohno.getY() + 5, tohno.getZ() + 100.5, 180, 0);
            com.grailwar.world.StructureEncounters.tohnoHouse(p);
            var princess = sl.getEntitiesOfClass(ServantEntity.class, p.getBoundingBox().inflate(30),
                    s -> s.servantType() == ServantType.ARCUEID && s.isRogue());
            if (princess.isEmpty()) throw new IllegalStateException("Nobody sat on the windowsill at night");
            princess.forEach(Entity::discard);
            run(sl, "time set 1000");
        }));
        step(5, () -> server(sl -> {
            ServerPlayer p = player(sl);
            com.grailwar.world.StructureEncounters.tohnoHouse(p);
            var son = sl.getEntitiesOfClass(ServantEntity.class, p.getBoundingBox().inflate(30),
                    s -> s.servantType() == ServantType.SHIKI_TOHNO && s.isRogue());
            if (son.isEmpty()) throw new IllegalStateException("Nobody came along the forest path by day");
            son.forEach(Entity::discard);
            LOG.info("[Wilds] The princess sat on the Tohno windowsill by night, and the eldest son walked the forest by day");
        }));

        // the Kuonji house: an old mansion on a wooded hill, tea laid in the garden pavilion
        BlockPos kuonji = new BlockPos(1040, (int) groundY - 4, 0);
        step(5, () -> server(sl -> {
            for (int cx = 64; cx <= 73; cx++) for (int cz = -1; cz <= 7; cz++) sl.getChunk(cx, cz);
            if (sl.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                    .get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("grailwar", "kuonji_mansion")) == null)
                throw new IllegalStateException("The Kuonji house is not registered for world generation");
            placeTemplate(sl, "kuonji_mansion", kuonji);
            BlockPos loot = null;
            int trunks = 0, carpet = 0, pillars = 0, records = 0;
            for (BlockPos pos : BlockPos.betweenClosed(kuonji, kuonji.offset(111, 40, 111))) {
                if (sl.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity c && c.getLootTable() != null
                        && c.getLootTable().location().getPath().equals("chests/kuonji_mansion")) loot = pos.immutable();
                var st = sl.getBlockState(pos);
                if (st.is(net.minecraft.world.level.block.Blocks.DARK_OAK_LOG) || st.is(net.minecraft.world.level.block.Blocks.OAK_LOG)
                        || st.is(net.minecraft.world.level.block.Blocks.BIRCH_LOG)) trunks++;
                if (st.is(net.minecraft.world.level.block.Blocks.BLUE_CARPET)) carpet++;
                if (st.is(net.minecraft.world.level.block.Blocks.QUARTZ_PILLAR)) pillars++;
                if (st.is(net.minecraft.world.level.block.Blocks.JUKEBOX)) records++;
            }
            if (loot == null) throw new IllegalStateException("The Kuonji house has no chest");
            if (trunks < 150) throw new IllegalStateException("The Kuonji wood is thin: " + trunks + " logs");
            if (carpet < 10) throw new IllegalStateException("The mansion has no hall: " + carpet);
            if (pillars < 24) throw new IllegalStateException("The garden pavilion is missing: " + pillars);
            if (records != 1) throw new IllegalStateException("The salon has no gramophone");
            // the house stands on a hill: its floor is well above the gate at the foot of the slope
            int top = sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, kuonji.getX() + 22, kuonji.getZ() + 46);
            int foot = sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, kuonji.getX() + 60, kuonji.getZ() + 109);
            if (top - foot < 5) throw new IllegalStateException("The Kuonji house is not on a hill: " + top + " vs " + foot);
            LOG.info("[Wilds] The Kuonji house's chest is at {}, the hill rises {} blocks, among {} logs of wood", loot.toShortString(), top - foot, trunks);
            player(sl).addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 2400, 0, false, false));
        }));
        camera(30, kuonji.getX(), kuonji.getZ(), 118, 44, 150, 55, 6, 44);
        shot(40, "wilds_kuonji");
        camera(5, kuonji.getX(), kuonji.getZ(), 34, 11, 62, 22, 7, 46);
        shot(40, "wilds_kuonji_pavilion");
        // the facade, then every room of the house, downstairs and up
        camera(5, kuonji.getX(), kuonji.getZ(), 55.5, 9, 62.5, 55.5, 12, 40);
        shot(40, "wilds_kuonji_facade");
        camera(5, kuonji.getX(), kuonji.getZ(), 55.5, 9.4, 45.5, 55.5, 8.5, 28);
        shot(30, "wilds_kuonji_hall");
        camera(5, kuonji.getX(), kuonji.getZ(), 38.5, 7.6, 33.5, 37.5, 6.5, 27);
        shot(30, "wilds_kuonji_salon");
        camera(5, kuonji.getX(), kuonji.getZ(), 46.5, 7.6, 41.5, 46, 6.5, 29);
        shot(30, "wilds_kuonji_dining");
        camera(5, kuonji.getX(), kuonji.getZ(), 65.5, 7.6, 41.5, 65, 6.5, 27);
        shot(30, "wilds_kuonji_kitchen");
        camera(5, kuonji.getX(), kuonji.getZ(), 69.5, 7.6, 41.5, 76, 6.5, 30);
        shot(30, "wilds_kuonji_library");
        camera(5, kuonji.getX(), kuonji.getZ(), 38.5, 13.6, 33.5, 37.5, 12.5, 26.5);
        shot(30, "wilds_kuonji_bedroom");
        camera(5, kuonji.getX(), kuonji.getZ(), 65.5, 13.6, 41.5, 65, 12.5, 28);
        shot(30, "wilds_kuonji_study");
        camera(5, kuonji.getX(), kuonji.getZ(), 51.5, 13.6, 41.5, 55.5, 12, 30);
        shot(30, "wilds_kuonji_gallery");
        camera(5, kuonji.getX(), kuonji.getZ(), 48.5, 5, 124, 53, 9, 70);
        shot(40, "wilds_kuonji_gate");
        step(5, () -> server(sl -> {
            ServerPlayer p = player(sl);
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
            p.teleportTo(sl, kuonji.getX() + 30.5, groundY + 6, kuonji.getZ() + 60.5, 90, 0);
            run(sl, "time set 1000");
            com.grailwar.world.StructureEncounters.kuonjiHouse(p);
            var mistress = sl.getEntitiesOfClass(ServantEntity.class, p.getBoundingBox().inflate(30),
                    s -> s.servantType() == ServantType.ALICE_KUONJI && s.isRogue());
            if (mistress.isEmpty()) throw new IllegalStateException("Nobody took tea in the pavilion by day");
            mistress.forEach(Entity::discard);
            run(sl, "time set 18000");
        }));
        step(5, () -> server(sl -> {
            ServerPlayer p = player(sl);
            com.grailwar.world.StructureEncounters.kuonjiHouse(p);
            var lodger = sl.getEntitiesOfClass(ServantEntity.class, p.getBoundingBox().inflate(30),
                    s -> s.servantType() == ServantType.AOKO && s.isRogue());
            if (lodger.isEmpty()) throw new IllegalStateException("Nobody came up the slope by night");
            lodger.forEach(Entity::discard);
            run(sl, "time set 1000");
            p.removeAllEffects();
            LOG.info("[Wilds] The mistress took tea in the Kuonji pavilion by day, and the lodger came home up the slope by night");
        }));
    }

    private static void rogueContracts() {
        int x = 20, z = 20;
        Minecraft mc = Minecraft.getInstance();
        camera(0, x, z, 0, 3.2, 7, 0, 1.4, 0);
        java.util.List<ServantType> bound = new java.util.ArrayList<>();
        step(30, () -> server(sl -> {
            ServerPlayer owner = player(sl);
            if (owner == null) throw new IllegalStateException("Missing master");
            owner.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            owner.teleportTo(x + 0.5, groundY, z + 0.5);
            var md = com.grailwar.master.MasterManager.data(owner);
            if (md.hasServant()) com.grailwar.master.MasterManager.releaseContract(owner);
            ServantEntity first = com.grailwar.master.MasterManager.spawnRogueNear(owner, ServantType.ARTHUR);
            if (first == null) throw new IllegalStateException("Could not call a stray Saber");
            first.moveTo(x + 0.5, groundY, z + 3.5, 180, 0);
            first.devStripAi();
            if (com.grailwar.master.MasterManager.contractRogue(owner, first.getId(), false) || first.isContracted() || !first.isRogue())
                throw new IllegalStateException("A stray at full strength accepted a contract");
            first.setHealth(first.getMaxHealth() * 0.4f);
            if (!com.grailwar.master.MasterManager.contractRogue(owner, first.getId(), false))
                throw new IllegalStateException("A beaten stray refused the contract");
            if (!owner.getUUID().equals(first.getOwnerUUID()) || first.isRogue()
                    || Math.abs(first.getMaxHealth() - ServantType.ARTHUR.maxHealth) > 0.01f)
                throw new IllegalStateException("The contracted stray kept a rogue's state or health");
            bound.add(ServantType.ARTHUR);
        }));
        step(10, () -> server(sl -> {
            ServerPlayer owner = player(sl);
            int refused = 0;
            for (ServantType type : ServantType.values()) {
                if (type == ServantType.ARTHUR) continue;
                ServantEntity stray = com.grailwar.master.MasterManager.spawnRogueNear(owner, type);
                if (stray == null) {
                    LOG.warn("[RogueContracts] {} could not appear as a stray", type.id);
                    refused++;
                    continue;
                }
                stray.moveTo(x + 0.5, groundY, z + 3.5, 180, 0);
                stray.devStripAi();
                stray.setHealth(stray.getMaxHealth() * 0.4f);
                if (!com.grailwar.master.MasterManager.contractRogue(owner, stray.getId(), false)) {
                    LOG.warn("[RogueContracts] {} refused a beaten contract", type.id);
                    refused++;
                    stray.discard();
                    continue;
                }
                bound.add(type);
            }
            var md = com.grailwar.master.MasterManager.data(owner);
            if (refused > 0) throw new IllegalStateException(refused + " Servant types could not be contracted as strays");
            if (md.contractCount() != ServantType.values().length || md.reserve().size() != ServantType.values().length - 1)
                throw new IllegalStateException("Roster holds " + md.contractCount() + " of " + ServantType.values().length);
            var again = com.grailwar.master.MasterManager.spawnRogueNear(owner, ServantType.MEDUSA);
            again.setHealth(1);
            if (com.grailwar.master.MasterManager.contractRogue(owner, again.getId(), false))
                throw new IllegalStateException("The same Heroic Spirit was bound twice");
            again.discard();
            LOG.info("[RogueContracts] All {} Servant types were contracted as strays", bound.size());
        }));
        step(20, () -> server(sl -> {
            ServerPlayer owner = player(sl);
            var md = com.grailwar.master.MasterManager.data(owner);
            ServantType last = md.servant();
            if (!com.grailwar.master.MasterManager.switchServant(owner, 0))
                throw new IllegalStateException("Could not call back the first Servant");
            ServantEntity now = com.grailwar.master.MasterManager.findServant(owner);
            if (md.servant() != ServantType.ARTHUR || now == null || now.servantType() != ServantType.ARTHUR
                    || md.reserve().get(md.reserve().size() - 1).type() != last || md.contractCount() != ServantType.values().length)
                throw new IllegalStateException("Switching lost or misplaced a Servant");
            var restored = new com.grailwar.master.MasterData();
            restored.deserializeNBT(sl.registryAccess(), md.serializeNBT(sl.registryAccess()));
            if (restored.reserve().size() != md.reserve().size() || restored.servant() != md.servant())
                throw new IllegalStateException("The reserve did not survive saving");
            LOG.info("[RogueContracts] Switching and saving kept all {} contracts", md.contractCount());
        }));
        step(20, () -> mc.options.hideGui = false);
        step(2, () -> mc.setScreen(new com.grailwar.client.screen.RosterScreen()));
        shot(12, "roster_screen");
        step(2, () -> {
            mc.setScreen(null);
            mc.options.hideGui = true;
        });
        step(4, () -> server(sl -> {
            ServerPlayer owner = player(sl);
            var md = com.grailwar.master.MasterManager.data(owner);
            int before = md.contractCount();
            com.grailwar.master.MasterManager.releaseContract(owner);
            if (md.contractCount() != before - 1 || md.servant() == null)
                throw new IllegalStateException("Releasing one contract did not hand over to the reserve");
            LOG.info("[RogueContracts] Release handed over to {}", md.servant().id);
        }));
        shot(30, "roster_after_release");
    }

    private static void medeaContractReview() {
        int x = 13, z = 49;
        ServantEntity[] victim = new ServantEntity[1];
        int[] seals = new int[1];
        float[] health = new float[2];
        step(20, () -> server(sl -> {
            ServerPlayer owner = player(sl);
            if (owner == null) throw new IllegalStateException("Missing master");
            victim[0] = com.grailwar.master.MasterManager.contract(owner, ServantType.ARTHUR,
                    new Vec3(x, groundY, z + 3));
            servant = GWEntities.MEDEA.get().create(sl);
            if (victim[0] == null || servant == null) throw new IllegalStateException("Missing contract review actors");
            victim[0].endAction();
            victim[0].devStripAi();
            victim[0].setHealth(victim[0].getMaxHealth() * 0.6f);
            health[0] = victim[0].getHealth();
            health[1] = victim[0].getMaxHealth();
            servant.moveTo(x, groundY, z, 0, 0);
            servant.devStripAi();
            sl.addFreshEntity(servant);
            servant.setTarget(victim[0]);
            victim[0].setTarget(servant);
            var md = com.grailwar.master.MasterManager.data(owner);
            seals[0] = md.seals();
            var stale = GWEntities.ARTHUR.get().create(sl);
            if (stale == null) throw new IllegalStateException("Missing stale servant");
            stale.setOwnerUUID(owner.getUUID());
            if (com.grailwar.master.MasterManager.severContract(stale) || !victim[0].getUUID().equals(md.servantUuid()))
                throw new IllegalStateException("Stale servant altered the master's active contract");
            if (!owner.startRiding(victim[0], true)) throw new IllegalStateException("Could not test possession ejection");
            servant.setNp(100);
            if (!servant.releaseNoblePhantasmNow(victim[0])) throw new IllegalStateException("Rule Breaker could not start");
        }));
        step(30, () -> server(sl -> {
            ServerPlayer owner = player(sl);
            var md = com.grailwar.master.MasterManager.data(owner);
            if (victim[0].isRemoved() || victim[0].isContracted() || !victim[0].isRogue()
                    || owner.getVehicle() == victim[0] || md.hasServant() || md.servantUuid() != null
                    || !md.isSpirit() || !md.snapshot().isEmpty() || md.seals() != seals[0]
                    || victim[0].getHealth() >= health[0] || victim[0].getHealth() <= 0
                    || victim[0].getMaxHealth() != health[1])
                throw new IllegalStateException("Contract severing left inconsistent owner, passenger, health, or master state");
            var restored = new com.grailwar.master.MasterData();
            restored.deserializeNBT(sl.registryAccess(), md.serializeNBT(sl.registryAccess()));
            if (restored.hasServant() || restored.servantUuid() != null || !restored.isSpirit())
                throw new IllegalStateException("Severed contract returned after serialization");
            var savedServant = new net.minecraft.nbt.CompoundTag();
            if (!victim[0].shouldBeSaved() || !victim[0].save(savedServant))
                throw new IllegalStateException("Released servant could not be saved in its chunk");
            var reloaded = GWEntities.ARTHUR.get().create(sl);
            if (reloaded == null) throw new IllegalStateException("Could not reload released servant");
            reloaded.load(savedServant);
            if (reloaded.isContracted() || !reloaded.isRogue() || Math.abs(reloaded.getHealth() - victim[0].getHealth()) > 0.01f)
                throw new IllegalStateException("Released servant changed ownership or health after loading");
            owner.getInventory().add(new net.minecraft.world.item.ItemStack(com.grailwar.registry.GWItems.SPIRIT_ORIGIN.get()));
            com.grailwar.master.MasterManager.contractRogue(owner, victim[0].getId());
            if (!owner.getUUID().equals(victim[0].getOwnerUUID()) || !victim[0].getUUID().equals(md.servantUuid()) || victim[0].isRogue())
                throw new IllegalStateException("Severed servant could not be contracted again");
            LOG.info("[MedeaContractReview] Stale guard, ejection, health, persistence and recontract passed");
        }));
        step(35, () -> server(sl -> {
            servant.moveTo(x, groundY, z, 0, 0);
            servant.setDeltaMovement(0, 0, 0);
            victim[0].moveTo(x, groundY, z + 3, 180, 0);
            victim[0].setDeltaMovement(0, 0, 0);
            victim[0].invulnerableTime = 0;
            // Avalon already spent: otherwise it rightly turns the killing blow aside
            victim[0].devCooldown("skill3", 2400);
            servant.setTarget(victim[0]);
            victim[0].setTarget(servant);
            servant.setNp(100);
            if (!servant.releaseNoblePhantasmNow(victim[0])) throw new IllegalStateException("Lethal Rule Breaker could not start");
        }));
        // after the barrage of divine words, just before the dagger: one more wound and it falls
        step(19, () -> server(sl -> {
            victim[0].setHealth(1);
            victim[0].invulnerableTime = 0;
        }));
        step(11, () -> server(sl -> {
            ServerPlayer owner = player(sl);
            var md = com.grailwar.master.MasterManager.data(owner);
            if (victim[0].isAlive() || victim[0].isRogue() || victim[0].getOwnerUUID() != null
                    || md.hasServant() || md.servantUuid() != null || !md.isSpirit() || md.respawnCooldown() != 0)
                throw new IllegalStateException("Lethal Rule Breaker left a contract or rogue corpse: alive=" + victim[0].isAlive()
                        + " rogue=" + victim[0].isRogue() + " owner=" + victim[0].getOwnerUUID() + " hasServant=" + md.hasServant()
                        + " uuid=" + md.servantUuid() + " spirit=" + md.isSpirit() + " respawn=" + md.respawnCooldown()
                        + " hp=" + victim[0].getHealth());
            var restored = new com.grailwar.master.MasterData();
            restored.deserializeNBT(sl.registryAccess(), md.serializeNBT(sl.registryAccess()));
            if (restored.hasServant() || restored.servantUuid() != null || !restored.isSpirit())
                throw new IllegalStateException("Lethal severed contract returned after serialization");
            var ordinary = com.grailwar.master.MasterManager.contract(owner, ServantType.ARTHUR,
                    new Vec3(x + 5, groundY, z + 3));
            if (ordinary == null) throw new IllegalStateException("Could not create ordinary death control");
            ordinary.endAction();
            ordinary.devStripAi();
            ordinary.setHealth(1);
            ordinary.hurt(sl.damageSources().generic(), 100);
            if (ordinary.isAlive() || !md.hasServant() || !md.isSpirit() || md.respawnCooldown() <= 0)
                throw new IllegalStateException("Ordinary death no longer preserves the respawn contract");
            LOG.info("[MedeaContractReview] Lethal sever, serialization and ordinary death control passed");
        }));
    }

    private static void medeaReview() {
        int x = 13, z = 49;
        net.minecraft.world.entity.LivingEntity[] ally = new net.minecraft.world.entity.LivingEntity[1];
        camera(0, x, z, -7, 3.6, 5, 0, 1.4, 3);
        step(20, () -> server(sl -> {
            servant = GWEntities.MEDEA.get().create(sl);
            dummy = EntityType.HUSK.create(sl);
            ally[0] = EntityType.VILLAGER.create(sl);
            if (servant == null || dummy == null || ally[0] == null) throw new IllegalStateException("Missing Medea review actors");
            servant.moveTo(x, groundY, z, 0, 0);
            servant.devStripAi();
            dummy.moveTo(x, groundY, z + 8, 180, 0);
            dummy.setNoAi(true);
            dummy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
            dummy.setHealth(500);
            ally[0].moveTo(x + 2, groundY, z + 3, 0, 0);
            ((net.minecraft.world.entity.Mob) ally[0]).setNoAi(true);
            ally[0].addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400));
            sl.addFreshEntity(servant);
            sl.addFreshEntity(dummy);
            sl.addFreshEntity(ally[0]);
            servant.setTarget(dummy);
            var attack = servant.actionList().stream().filter(a -> a.name.equals("attack1")).findFirst().orElseThrow();
            if (!servant.startAction(attack, dummy)) throw new IllegalStateException("Medea magic bolt did not start");
        }));
        step(20, () -> server(sl -> {
            if (dummy.getHealth() >= 500) throw new IllegalStateException("Medea magic bolt missed");
            dummy.setHealth(500);
            dummy.invulnerableTime = 0;
            servant.setNp(0);
            var skill = servant.actionList().stream().filter(a -> a.name.equals("skill1")).findFirst().orElseThrow();
            if (!servant.startAction(skill, dummy)) throw new IllegalStateException("Divine Words did not start");
        }));
        step(22, () -> server(sl -> {
            if (servant.getNp() < 80 || dummy.getHealth() < 500) throw new IllegalStateException("Divine Words failed to charge NP");
            dummy.moveTo(x, groundY, z + 3, 180, 0);
            dummy.setDeltaMovement(0, 0, 0);
            dummy.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200));
            dummy.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.WEAKNESS, 200));
            servant.setNp(100);
            if (!servant.releaseNoblePhantasmNow(dummy)) throw new IllegalStateException("Rule Breaker did not start");
        }));
        shot(27, "medea_rule_breaker_review");
        step(3, () -> server(sl -> {
            if (dummy.getHealth() >= 500 || dummy.hasEffect(MobEffects.MOVEMENT_SPEED)
                    || !dummy.hasEffect(MobEffects.WEAKNESS) || servant.getNp() < 20
                    || !ally[0].hasEffect(MobEffects.MOVEMENT_SPEED))
                throw new IllegalStateException("Rule Breaker hit, selective dispel, or recharge failed");
            LOG.info("[MedeaReview] Bolt, Divine Words and targeted Rule Breaker dispel passed");
        }));
        step(35, () -> server(sl -> {
            servant.moveTo(x, groundY, z, 0, 0);
            servant.setDeltaMovement(0, 0, 0);
            dummy.moveTo(x, groundY, z + 4, 180, 0);
            dummy.setDeltaMovement(0, 0, 0);
            dummy.setHealth(500);
            dummy.invulnerableTime = 0;
            dummy.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200));
            for (int dx = -3; dx <= 3; dx++) for (int dy = 0; dy < 4; dy++)
                sl.setBlockAndUpdate(BlockPos.containing(x + dx, groundY + dy, z + 2), Blocks.OBSIDIAN.defaultBlockState());
            servant.setNp(100);
            if (!servant.releaseNoblePhantasmNow(dummy)) throw new IllegalStateException("Rule Breaker wall test did not start");
        }));
        step(30, () -> server(sl -> {
            if (dummy.getHealth() < 500 || !dummy.hasEffect(MobEffects.MOVEMENT_SPEED))
                throw new IllegalStateException("Rule Breaker affected target through a wall");
            LOG.info("[MedeaReview] Wall blocked Rule Breaker");
        }));
    }

    private static void semiramisReview() {
        int x = 13, z = 49;
        net.minecraft.world.entity.animal.Pig[] victim = new net.minecraft.world.entity.animal.Pig[1];
        net.minecraft.world.entity.LivingEntity[] ally = new net.minecraft.world.entity.LivingEntity[1];
        camera(0, x, z, 18, 10, 18, 0, 7.5, 1);
        step(20, () -> server(sl -> {
            servant = GWEntities.SEMIRAMIS.get().create(sl);
            victim[0] = EntityType.PIG.create(sl);
            ally[0] = EntityType.VILLAGER.create(sl);
            if (servant == null || victim[0] == null || ally[0] == null) throw new IllegalStateException("Missing Semiramis review actors");
            servant.moveTo(x, groundY, z, 0, 0);
            servant.devStripAi();
            victim[0].moveTo(x, groundY, z + 8, 180, 0);
            victim[0].setNoAi(true);
            victim[0].getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
            victim[0].setHealth(500);
            ally[0].moveTo(x + 3, groundY, z + 2, 0, 0);
            ((net.minecraft.world.entity.Mob) ally[0]).setNoAi(true);
            ally[0].addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.MOVEMENT_SPEED, 800));
            sl.addFreshEntity(servant);
            sl.addFreshEntity(victim[0]);
            sl.addFreshEntity(ally[0]);
            servant.setTarget(victim[0]);
            var attack = servant.actionList().stream().filter(a -> a.name.equals("attack1")).findFirst().orElseThrow();
            if (!servant.startAction(attack, victim[0])) throw new IllegalStateException("Poison bolt did not start");
        }));
        step(18, () -> server(sl -> {
            if (victim[0].getHealth() >= 500 || !victim[0].hasEffect(MobEffects.POISON))
                throw new IllegalStateException("Normal magic bolt did not damage and poison");
            victim[0].removeAllEffects();
            victim[0].setHealth(500);
            victim[0].invulnerableTime = 0;
            victim[0].moveTo(x, groundY, z + 8, 180, 0);
            victim[0].setDeltaMovement(0, 0, 0);
            servant.setNp(0);
            var skill = servant.actionList().stream().filter(a -> a.name.equals("skill1")).findFirst().orElseThrow();
            if (!servant.startAction(skill, victim[0])) throw new IllegalStateException("Familiar did not start");
            LOG.info("[SemiramisReview] Poison projectile hit and applied poison");
        }));
        step(28, () -> server(sl -> {
            if (servant.getNp() < 25 || victim[0].getHealth() < 500 || !ally[0].hasEffect(MobEffects.MOVEMENT_SPEED))
                throw new IllegalStateException("Familiar gauge or ally preservation failed");
            servant.setNp(100);
            if (!servant.releaseNoblePhantasmNow(victim[0])) throw new IllegalStateException("Hanging Gardens did not start");
        }));
        shot(40, "semiramis_gardens_review");
        shot(20, "semiramis_artillery_review");
        step(3, () -> server(sl -> {
            if (victim[0].getHealth() >= 500 || victim[0].hasEffect(MobEffects.POISON)
                    || !ally[0].hasEffect(MobEffects.DAMAGE_RESISTANCE) || !ally[0].hasEffect(MobEffects.MOVEMENT_SPEED))
                throw new IllegalStateException("Garden bombardment or party protection failed");
            LOG.info("[SemiramisReview] Garden hit target and protected ally without clearing buffs");
        }));
        step(100, () -> server(sl -> {
            victim[0].setHealth(500);
            victim[0].invulnerableTime = 0;
        }));
        step(100, () -> server(sl -> {
            if (victim[0].getHealth() < 500 || victim[0].hasEffect(MobEffects.POISON))
                throw new IllegalStateException("Expired garden continued to damage or poison");
            servant.moveTo(x, groundY, z, 0, 0);
            servant.setDeltaMovement(0, 0, 0);
            victim[0].moveTo(x, groundY, z + 6, 180, 0);
            victim[0].setDeltaMovement(0, 0, 0);
            for (int dx = -7; dx <= 7; dx++) for (int dz = -2; dz <= 10; dz++)
                sl.setBlockAndUpdate(BlockPos.containing(x + dx, groundY + 4, z + dz), Blocks.OBSIDIAN.defaultBlockState());
            servant.setNp(100);
            if (!servant.releaseNoblePhantasmNow(victim[0])) throw new IllegalStateException("Roof test garden did not start");
            LOG.info("[SemiramisReview] Garden expired without persistent poison");
        }));
        step(65, () -> server(sl -> {
            if (victim[0].getHealth() < 500) throw new IllegalStateException("Garden bombardment penetrated a roof");
            LOG.info("[SemiramisReview] Roof blocked bombardment");
        }));
        step(70, () -> server(sl -> {
            for (int dx = -7; dx <= 7; dx++) for (int dz = -2; dz <= 10; dz++)
                sl.setBlockAndUpdate(BlockPos.containing(x + dx, groundY + 4, z + dz), Blocks.AIR.defaultBlockState());
            for (int dx = -3; dx <= 3; dx++) for (int dy = 0; dy < 4; dy++)
                sl.setBlockAndUpdate(BlockPos.containing(x + dx, groundY + dy, z + 4), Blocks.OBSIDIAN.defaultBlockState());
            victim[0].moveTo(x, groundY, z + 5.8, 180, 0);
            victim[0].setDeltaMovement(0, 0, 0);
            victim[0].setHealth(500);
            victim[0].removeAllEffects();
            servant.setTarget(victim[0]);
            var attack = servant.actionList().stream().filter(a -> a.name.equals("attack1")).findFirst().orElseThrow();
            if (!servant.startAction(attack, victim[0])) throw new IllegalStateException("Poison bolt wall test did not start");
        }));
        step(18, () -> server(sl -> {
            if (victim[0].getHealth() < 500 || victim[0].hasEffect(MobEffects.POISON))
                throw new IllegalStateException("Poison bolt splash penetrated a wall");
            LOG.info("[SemiramisReview] Wall blocked poison bolt splash");
            var skill = servant.actionList().stream().filter(a -> a.name.equals("skill2")).findFirst().orElseThrow();
            if (!servant.startAction(skill, victim[0])) throw new IllegalStateException("Sikera wall test did not start");
        }));
        step(16, () -> server(sl -> {
            if (victim[0].getHealth() < 500 || victim[0].hasEffect(MobEffects.WITHER))
                throw new IllegalStateException("Sikera Usum hit through a wall");
            LOG.info("[SemiramisReview] Wall blocked Sikera Usum");
        }));
    }

    private static void neroReview() {
        int x = 13, z = 49;
        Husk[] second = new Husk[1];
        net.minecraft.world.entity.LivingEntity[] ally = new net.minecraft.world.entity.LivingEntity[1];
        camera(0, x, z, -13, 5.5, 5, 0, 2, 5);
        step(20, () -> server(sl -> {
            servant = GWEntities.NERO.get().create(sl);
            dummy = EntityType.HUSK.create(sl);
            second[0] = EntityType.HUSK.create(sl);
            ally[0] = EntityType.VILLAGER.create(sl);
            if (servant == null || dummy == null || second[0] == null || ally[0] == null)
                throw new IllegalStateException("Missing Nero review actors");
            servant.moveTo(x, groundY, z, 0, 0);
            servant.devStripAi();
            dummy.moveTo(x, groundY, z + 7, 180, 0);
            second[0].moveTo(x + 1.4, groundY, z + 7, 180, 0);
            ally[0].moveTo(x - 1.8, groundY, z + 7, 180, 0);
            dummy.setNoAi(true);
            second[0].setNoAi(true);
            ((net.minecraft.world.entity.Mob) ally[0]).setNoAi(true);
            for (var victim : new net.minecraft.world.entity.Mob[] {dummy, second[0]}) {
                victim.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
                victim.setHealth(500);
            }
            dummy.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 2));
            sl.addFreshEntity(servant);
            sl.addFreshEntity(dummy);
            sl.addFreshEntity(second[0]);
            sl.addFreshEntity(ally[0]);
            servant.setTarget(dummy);
            second[0].setTarget(servant);
            servant.setNp(100);
            if (!servant.releaseNoblePhantasmNow(dummy)) throw new IllegalStateException("Golden Theater did not start");
        }));
        shot(27, "nero_golden_theater_review");
        camera(0, x, z, -7, 3.6, 3, 0, 1.3, 6);
        shot(48, "nero_laus_saint_claudius_review");
        step(4, () -> server(sl -> {
            float defendedDamage = 500 - dummy.getHealth();
            float plainDamage = 500 - second[0].getHealth();
            if (defendedDamage <= 0 || plainDamage <= 0 || Math.abs(defendedDamage - plainDamage) > 1.0f
                    || !dummy.hasEffect(MobEffects.DAMAGE_RESISTANCE)
                    || !dummy.hasEffect(com.grailwar.registry.GWEffects.DEFENSE_DOWN)
                    || !second[0].hasEffect(com.grailwar.registry.GWEffects.DEFENSE_DOWN))
                throw new IllegalStateException("Laus area damage or defense effects failed: " + defendedDamage + " vs " + plainDamage);
            if (ally[0].getHealth() != ally[0].getMaxHealth()) throw new IllegalStateException("Laus harmed an ally");
            LOG.info("[NeroReview] Laus hit two enemies, bypassed resistance without removing it, and spared the ally");
        }));
        step(50, () -> server(sl -> {
            second[0].discard();
            ally[0].discard();
            dummy.removeAllEffects();
            dummy.setHealth(500);
            dummy.invulnerableTime = 0;
            var source = com.grailwar.registry.GWDamage.source(sl, com.grailwar.registry.GWDamage.NERO_LAUS, servant, servant);
            dummy.hurt(source, 20);
            float normal = 500 - dummy.getHealth();
            dummy.setHealth(500);
            dummy.invulnerableTime = 0;
            servant.addEffect(new net.minecraft.world.effect.MobEffectInstance(com.grailwar.registry.GWEffects.NP_POWER_UP, 200));
            dummy.hurt(source, 20);
            float boosted = 500 - dummy.getHealth();
            if (boosted < normal * 1.25f) throw new IllegalStateException("Laus did not receive NP power buff");
            servant.moveTo(x, groundY, z, 0, 0);
            servant.setDeltaMovement(0, 0, 0);
            dummy.moveTo(x, groundY, z + 4, 180, 0);
            dummy.setDeltaMovement(0, 0, 0);
            dummy.setHealth(500);
            dummy.invulnerableTime = 0;
            for (int dx = -4; dx <= 4; dx++) for (int dy = 0; dy < 4; dy++)
                sl.setBlockAndUpdate(BlockPos.containing(x + dx, groundY + dy, z + 2), Blocks.OBSIDIAN.defaultBlockState());
            servant.setTarget(dummy);
            servant.setNp(100);
            if (!servant.releaseNoblePhantasmNow(dummy)) throw new IllegalStateException("Wall test Golden Theater did not start");
            LOG.info("[NeroReview] Laus receives Noble Phantasm damage buffs");
        }));
        step(75, () -> server(sl -> {
            if (dummy.getHealth() < 500) throw new IllegalStateException("Laus struck through a wall");
            LOG.info("[NeroReview] Laus stopped at the wall");
        }));
    }

    private static void robinReview() {
        int x = 13, z = 49;
        ServantEntity[] archers = new ServantEntity[2];
        net.minecraft.world.entity.animal.Pig[] victims = new net.minecraft.world.entity.animal.Pig[2];
        Husk[] observer = new Husk[1];
        float[] before = new float[2];
        camera(0, x, z, -12, 5, 4, 0, 2.7, 9);
        step(20, () -> server(sl -> {
            for (int i = 0; i < 2; i++) {
                archers[i] = ServantType.ROBIN_HOOD.entityType().create(sl);
                victims[i] = EntityType.PIG.create(sl);
                if (archers[i] == null || victims[i] == null) throw new IllegalStateException("Missing Robin review actors");
                archers[i].moveTo(x + i * 26, groundY, z, 0, 0);
                archers[i].devStripAi();
                victims[i].moveTo(x + i * 26, groundY, z + 10, 180, 0);
                victims[i].setNoAi(true);
                victims[i].getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
                victims[i].setHealth(500);
                sl.addFreshEntity(archers[i]);
                sl.addFreshEntity(victims[i]);
                archers[i].setTarget(victims[i]);
            }
            observer[0] = EntityType.HUSK.create(sl);
            if (observer[0] == null) throw new IllegalStateException("Missing Robin bystander");
            observer[0].moveTo(x + 2.3, groundY, z + 10, 180, 0);
            observer[0].setNoAi(true);
            sl.addFreshEntity(observer[0]);
            victims[0].addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.POISON, 800, 0));
            for (int i = 0; i < 2; i++) {
                archers[i].setNp(100);
                if (!archers[i].releaseNoblePhantasmNow(victims[i])) throw new IllegalStateException("Yew Bow did not start");
            }
        }));
        step(20, () -> server(sl -> {
            for (int i = 0; i < 2; i++) before[i] = victims[i].getHealth();
        }));
        shot(17, "robin_yew_tree_review");
        step(3, () -> server(sl -> {
            float poisoned = before[0] - victims[0].getHealth();
            float normal = before[1] - victims[1].getHealth();
            if (normal <= 0 || poisoned < normal * 1.65f || !victims[0].hasEffect(MobEffects.POISON))
                throw new IllegalStateException("Yew Bow poison multiplier or persistence failed: " + poisoned + " vs " + normal);
            if (observer[0].hasEffect(MobEffects.POISON) || observer[0].getHealth() < observer[0].getMaxHealth())
                throw new IllegalStateException("Yew Bow affected a nearby bystander");
            LOG.info("[RobinReview] Poisoned {} versus normal {}, poison preserved and bystander unaffected", poisoned, normal);
        }));
        step(35, () -> server(sl -> {
            victims[0].removeEffect(MobEffects.POISON);
            victims[0].setHealth(500);
            victims[0].invulnerableTime = 0;
            victims[0].moveTo(x, groundY, z + 8, 180, 0);
            victims[0].setDeltaMovement(0, 0, 0);
            for (int dx = -3; dx <= 3; dx++) for (int dy = 0; dy < 4; dy++)
                sl.setBlockAndUpdate(BlockPos.containing(x + dx, groundY + dy, z + 5), Blocks.OBSIDIAN.defaultBlockState());
            archers[0].setTarget(victims[0]);
            archers[0].setNp(100);
            if (!archers[0].releaseNoblePhantasmNow(victims[0])) throw new IllegalStateException("Yew Bow wall test did not start");
        }));
        step(30, () -> server(sl -> {
            if (victims[0].getHealth() < 500) throw new IllegalStateException("Yew Bow hit through a wall");
            LOG.info("[RobinReview] Yew Bow stopped at the wall");
        }));
        step(40, () -> server(sl -> {
            for (int dx = -3; dx <= 3; dx++) for (int dy = 0; dy < 4; dy++)
                sl.setBlockAndUpdate(BlockPos.containing(x + dx, groundY + dy, z + 5), Blocks.AIR.defaultBlockState());
            var skill = archers[0].actionList().stream().filter(a -> a.name.equals("skill1")).findFirst().orElseThrow();
            if (!archers[0].startAction(skill, victims[0])) throw new IllegalStateException("Sabotage did not start");
        }));
        step(16, () -> server(sl -> {
            if (!victims[0].hasEffect(MobEffects.POISON) || !victims[0].hasEffect(MobEffects.WEAKNESS))
                throw new IllegalStateException("Sabotage did not prepare Yew Bow's poison condition");
            LOG.info("[RobinReview] Sabotage poisoned and weakened the target");
        }));
    }

    private static void alteraReview() {
        int x = 13, z = 49;
        net.minecraft.world.entity.LivingEntity[] ally = new net.minecraft.world.entity.LivingEntity[1];
        float[] baseline = new float[2];
        camera(0, x, z, 12, 5.1, 4, 0, 2, 7);
        step(20, () -> server(sl -> {
            servant = GWEntities.ALTERA.get().create(sl);
            dummy = EntityType.HUSK.create(sl);
            ally[0] = EntityType.VILLAGER.create(sl);
            if (servant == null || dummy == null || ally[0] == null) throw new IllegalStateException("Missing Altera review actors");
            servant.moveTo(x, groundY, z, 0, 0);
            servant.devStripAi();
            dummy.moveTo(x, groundY, z + 10, 180, 0);
            dummy.setNoAi(true);
            dummy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
            dummy.setHealth(500);
            dummy.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 0));
            ally[0].moveTo(x + 4, groundY, z, 0, 0);
            ((net.minecraft.world.entity.Mob) ally[0]).setNoAi(true);
            sl.addFreshEntity(servant);
            sl.addFreshEntity(dummy);
            sl.addFreshEntity(ally[0]);
            servant.setTarget(dummy);
            dummy.hurt(servant.npSource(), 20);
            baseline[0] = 500 - dummy.getHealth();
            dummy.setHealth(500);
            dummy.invulnerableTime = 0;
            dummy.hurt(servant.meleeSource(), 20);
            baseline[1] = 500 - dummy.getHealth();
            dummy.setHealth(500);
            dummy.invulnerableTime = 0;
            var skill = servant.actionList().stream().filter(a -> a.name.equals("skill1")).findFirst().orElseThrow();
            if (!servant.startAction(skill, dummy)) throw new IllegalStateException("Military Tactics did not start");
        }));
        step(25, () -> server(sl -> {
            if (dummy.getHealth() != 500 || !servant.hasEffect(com.grailwar.registry.GWEffects.NP_POWER_UP)
                    || !ally[0].hasEffect(com.grailwar.registry.GWEffects.NP_POWER_UP))
                throw new IllegalStateException("Military Tactics did not buff the party without damaging the enemy");
            dummy.hurt(servant.npSource(), 20);
            float boosted = 500 - dummy.getHealth();
            dummy.setHealth(500);
            dummy.invulnerableTime = 0;
            dummy.hurt(servant.meleeSource(), 20);
            float normal = 500 - dummy.getHealth();
            if (boosted < baseline[0] * 1.25f || Math.abs(normal - baseline[1]) > 0.1f)
                throw new IllegalStateException("Military Tactics did not selectively empower NP damage");
            dummy.setHealth(500);
            dummy.invulnerableTime = 0;
            servant.setNp(100);
            if (!servant.releaseNoblePhantasmNow(dummy)) throw new IllegalStateException("Photon Ray did not start");
        }));
        shot(15, "altera_photon_blade_review");
        shot(19, "altera_photon_dash_review");
        step(6, () -> server(sl -> {
            if (dummy.getHealth() >= 500 || !dummy.hasEffect(MobEffects.DAMAGE_RESISTANCE)
                    || !dummy.hasEffect(com.grailwar.registry.GWEffects.DEFENSE_DOWN))
                throw new IllegalStateException("Photon Ray damage or defense debuff failed");
            dummy.setHealth(500);
            dummy.invulnerableTime = 0;
            dummy.hurt(servant.meleeSource(), 20);
            float weakened = 500 - dummy.getHealth();
            if (weakened <= baseline[1] * 1.15f) throw new IllegalStateException("Defense down did not increase damage");
            LOG.info("[AlteraReview] Party NP boost, Photon Ray, preserved resistance and defense down passed");
        }));
        step(45, () -> server(sl -> {
            servant.setHealth(servant.getMaxHealth() * 0.5f);
            servant.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.WEAKNESS, 200));
            servant.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.POISON, 200));
            baseline[0] = servant.getHealth();
            var skill = servant.actionList().stream().filter(a -> a.name.equals("skill2")).findFirst().orElseThrow();
            if (!servant.startAction(skill, null)) throw new IllegalStateException("Natural Body did not start");
        }));
        step(23, () -> server(sl -> {
            if (servant.hasEffect(MobEffects.WEAKNESS) || !servant.hasEffect(MobEffects.POISON)
                    || servant.getHealth() <= baseline[0]) throw new IllegalStateException("Natural Body failed");
            servant.removeEffect(MobEffects.POISON);
            servant.setNp(0);
            var skill = servant.actionList().stream().filter(a -> a.name.equals("skill3")).findFirst().orElseThrow();
            if (!servant.startAction(skill, null)) throw new IllegalStateException("Star Crest did not start");
        }));
        step(23, () -> server(sl -> {
            if (servant.getNp() < 20 || !servant.hasEffect(MobEffects.DAMAGE_BOOST)) throw new IllegalStateException("Star Crest failed");
            servant.moveTo(x, groundY, z, 0, 0);
            servant.setDeltaMovement(0, 0, 0);
            dummy.moveTo(x, groundY, z + 6, 180, 0);
            dummy.setDeltaMovement(0, 0, 0);
            dummy.setHealth(500);
            for (int dx = -3; dx <= 3; dx++) for (int dy = 0; dy < 4; dy++)
                sl.setBlockAndUpdate(BlockPos.containing(x + dx, groundY + dy, z + 4), Blocks.OBSIDIAN.defaultBlockState());
            servant.setTarget(dummy);
            servant.setNp(100);
            if (!servant.releaseNoblePhantasmNow(dummy)) throw new IllegalStateException("Wall test Photon Ray did not start");
        }));
        step(42, () -> server(sl -> {
            if (dummy.getHealth() < 500) throw new IllegalStateException("Photon Ray hit through a wall");
            LOG.info("[AlteraReview] Natural Body, Star Crest and wall obstruction passed");
        }));
    }

    private static void siegfriedReview() {
        int x = 13, z = 49;
        ServantEntity[] dragon = new ServantEntity[1];
        Husk[] rear = new Husk[1];
        float[] baseline = new float[1];
        camera(0, x, z, -10, 5, 4, 0, 1.6, 9);
        step(20, () -> server(sl -> {
            servant = GWEntities.SIEGFRIED.get().create(sl);
            dummy = EntityType.HUSK.create(sl);
            rear[0] = EntityType.HUSK.create(sl);
            dragon[0] = GWEntities.MORDRED.get().create(sl);
            if (servant == null || dummy == null || rear[0] == null || dragon[0] == null)
                throw new IllegalStateException("Missing Siegfried review actors");
            servant.moveTo(x, groundY, z, 0, 0);
            servant.devStripAi();
            dummy.moveTo(x, groundY, z + 4, 180, 0);
            rear[0].moveTo(x, groundY, z - 4, 0, 0);
            dummy.setNoAi(true);
            rear[0].setNoAi(true);
            dummy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
            dummy.setHealth(500);
            dragon[0].moveTo(x + 8, groundY, z, 180, 0);
            dragon[0].devStripAi();
            sl.addFreshEntity(servant);
            sl.addFreshEntity(dummy);
            sl.addFreshEntity(rear[0]);
            sl.addFreshEntity(dragon[0]);
            float hp = servant.getHealth();
            if (!servant.hurt(sl.damageSources().mobAttack(dummy), 20)) throw new IllegalStateException("Front hit failed");
            float frontDamage = hp - servant.getHealth();
            servant.setHealth(hp);
            servant.invulnerableTime = 0;
            if (!servant.hurt(sl.damageSources().mobAttack(rear[0]), 20)) throw new IllegalStateException("Rear hit failed");
            float rearDamage = hp - servant.getHealth();
            if (frontDamage <= 0 || rearDamage < frontDamage * 2.5f)
                throw new IllegalStateException("Blood armor front/rear mismatch: " + frontDamage + " vs " + rearDamage);
            servant.setHealth(hp);
            servant.invulnerableTime = 0;
            if (!dragon[0].getType().is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE,
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("grailwar", "dragons"))))
                throw new IllegalStateException("Dragon trait tag did not load");
            servant.setTarget(dragon[0]);
            float dragonHp = dragon[0].getHealth();
            if (!servant.strike(dragon[0], 20, servant.meleeSource(), 0, true)) throw new IllegalStateException("Baseline dragon strike failed");
            baseline[0] = dragonHp - dragon[0].getHealth();
            dragon[0].setHealth(dragonHp);
            dragon[0].invulnerableTime = 0;
            var skill = servant.actionList().stream().filter(a -> a.name.equals("skill3")).findFirst().orElseThrow();
            if (!servant.startAction(skill, dragon[0])) throw new IllegalStateException("Dragon Slayer did not start");
            LOG.info("[SiegfriedReview] Passive armor front {} rear {}", frontDamage, rearDamage);
        }));
        step(22, () -> server(sl -> {
            float hp = dragon[0].getHealth();
            if (!servant.strike(dragon[0], 20, servant.meleeSource(), 0, true)) throw new IllegalStateException("Dragon Slayer strike failed");
            float boosted = hp - dragon[0].getHealth();
            if (boosted <= baseline[0] * 1.3f) throw new IllegalStateException("Dragon Slayer did not strengthen dragon damage");
            LOG.info("[SiegfriedReview] Dragon Slayer damage {} vs {}", boosted, baseline[0]);
            dragon[0].discard();
            rear[0].discard();
            servant.setTarget(dummy);
            servant.setNp(100);
            if (!servant.releaseNoblePhantasmNow(dummy)) throw new IllegalStateException("Balmung did not start");
        }));
        shot(27, "siegfried_balmung_review");
        step(5, () -> server(sl -> {
            if (dummy.getHealth() >= 500) throw new IllegalStateException("Balmung missed its target");
            LOG.info("[SiegfriedReview] Balmung hit the target");
        }));
        step(55, () -> server(sl -> {
            servant.setTarget(null);
            servant.setNp(0);
            servant.addNp(10);
            baseline[0] = servant.getNp();
            servant.setNp(0);
            var skill = servant.actionList().stream().filter(a -> a.name.equals("skill1")).findFirst().orElseThrow();
            if (!servant.startAction(skill, null)) throw new IllegalStateException("Golden Rule did not start");
        }));
        step(22, () -> server(sl -> {
            servant.setNp(0);
            servant.addNp(10);
            if (servant.getNp() <= baseline[0] * 1.4f) throw new IllegalStateException("Golden Rule did not improve NP gain");
            servant.setHealth(servant.getMaxHealth() * 0.5f);
            servant.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.POISON, 200, 0));
            servant.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 0));
            baseline[0] = servant.getHealth();
            var skill = servant.actionList().stream().filter(a -> a.name.equals("skill2")).findFirst().orElseThrow();
            if (!servant.startAction(skill, null)) throw new IllegalStateException("Disengage did not start");
        }));
        step(15, () -> server(sl -> {
            if (servant.hasEffect(MobEffects.POISON) || !servant.hasEffect(MobEffects.MOVEMENT_SPEED)
                    || servant.getHealth() <= baseline[0]) throw new IllegalStateException("Disengage healing or effect removal failed");
            LOG.info("[SiegfriedReview] Golden Rule and Disengage passed");
        }));
    }

    private static void franReview() {
        int x = 13, z = 49;
        ServantEntity[] frans = new ServantEntity[2];
        Husk[] targets = new Husk[2];
        camera(0, x, z, -10, 6, 8, 0, 2, 1);
        step(20, () -> server(sl -> {
            for (int i = 0; i < 2; i++) {
                frans[i] = ServantType.FRAN.entityType().create(sl);
                targets[i] = EntityType.HUSK.create(sl);
                if (frans[i] == null || targets[i] == null) throw new IllegalStateException("Missing Fran review actors");
                frans[i].moveTo(x + i * 24, groundY, z, 0, 0);
                frans[i].devStripAi();
                targets[i].moveTo(x + i * 24, groundY, z + 4, 180, 0);
                targets[i].setNoAi(true);
                targets[i].getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
                targets[i].setHealth(500);
                sl.addFreshEntity(frans[i]);
                sl.addFreshEntity(targets[i]);
            }
            var skill = frans[0].actionList().stream().filter(a -> a.name.equals("skill3")).findFirst().orElseThrow();
            if (!frans[0].startAction(skill, targets[0])) throw new IllegalStateException("Overload could not start");
        }));
        shot(15, "fran_overload");
        step(18, () -> server(sl -> {
            if (targets[0].getHealth() != 500) throw new IllegalStateException("Overload damaged an enemy");
            for (int i = 0; i < 2; i++) {
                frans[i].setNp(100);
                if (!frans[i].releaseNoblePhantasmNow(targets[i])) throw new IllegalStateException("Fran NP could not start");
            }
        }));
        shot(26, "fran_blasted_tree_overload");
        step(8, () -> server(sl -> {
            float empowered = 500 - targets[0].getHealth();
            float normal = 500 - targets[1].getHealth();
            if (normal <= 0 || empowered <= normal * 1.3f)
                throw new IllegalStateException("Overload failed to empower NP: " + empowered + " vs " + normal);
            LOG.info("[FranReview] Overload caused no enemy damage and empowered Blasted Tree: {} vs {}", empowered, normal);
        }));
    }

    private static void shirouProjectionReview() {
        int x = 13, z = 49;
        camera(0, x, z, -3.4, 2.5, 3.9, 0, 1.3, 1.2);
        step(20, () -> server(sl -> {
            shirou = GWEntities.SHIROU.get().create(sl);
            dummy = EntityType.HUSK.create(sl);
            if (shirou == null || dummy == null) throw new IllegalStateException("Projection actors unavailable");
            shirou.moveTo(x, groundY, z, 0, 0);
            dummy.moveTo(x, groundY, z + 9, 180, 0);
            shirou.setNoAi(true);
            dummy.setNoAi(true);
            dummy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
            dummy.setHealth(100);
            if (!sl.addFreshEntity(shirou) || !sl.addFreshEntity(dummy)) throw new IllegalStateException("Projection actors could not spawn");
            var action = shirou.actionList().stream().filter(a -> a.name.equals("skill1")).findFirst().orElseThrow();
            if (!shirou.startAction(action, dummy)) throw new IllegalStateException("Projection could not start");
        }));
        shot(6, "shirou_trace_on");
        step(6, () -> server(sl -> {
            var blades = sl.getEntitiesOfClass(GateWeaponEntity.class, new AABB(shirou.blockPosition()).inflate(12));
            if (blades.size() != 2 || blades.stream().anyMatch(blade -> !blade.projected() || blade.getOwner() != shirou))
                throw new IllegalStateException("Expected two projected blades owned by Shirou: " + blades.size());
            if (dummy.getHealth() != 100) throw new IllegalStateException("Projection damaged the target before the blades launched");
        }));
        shot(2, "shirou_projected_blades");
        step(20, () -> server(sl -> {
            if (dummy.getHealth() >= 100) throw new IllegalStateException("Projected blades did not damage the target");
            LOG.info("[AutoTest] Shirou projected two blades and hit the target");
        }));
    }

    private static void aokoReview() {
        int x = 13, z = 49;
        camera(0, x, z, -5, 3.3, 5, 0, 1.5, 1);
        canonCast(ServantType.AOKO, "np", x, z, 15);
        shot(17, "aoko_unfinished_blue");
        shot(19, "aoko_transform");
        step(30, () -> server(sl -> {
            if (!(servant instanceof AokoEntity aoko) || !aoko.isSuperAoko())
                throw new IllegalStateException("Unfinished Blue did not transform Aoko");
            if (dummy.getHealth() != 160) throw new IllegalStateException("Transformation damaged the target");
            var save = new net.minecraft.nbt.CompoundTag();
            aoko.addAdditionalSaveData(save);
            var restored = GWEntities.AOKO.get().create(sl);
            if (restored == null) throw new IllegalStateException("Could not create Aoko for persistence test");
            restored.readAdditionalSaveData(save);
            if (!restored.isSuperAoko()) throw new IllegalStateException("Super Aoko state was not saved");
            aokoBystander = EntityType.HUSK.create(sl);
            if (aokoBystander == null) throw new IllegalStateException("Missing bystander");
            aokoBystander.moveTo(x + 8, groundY, z + 12, 0, 0);
            aokoBystander.setNoAi(true);
            sl.addFreshEntity(aokoBystander);
            aoko.setNp(100);
            if (!aoko.releaseNoblePhantasmNow(dummy) || !"np_starbow".equals(aoko.currentAction().name))
                throw new IllegalStateException("Super Aoko did not select Earthlight Starbow");
        }));
        camera(0, x, z, -9, 5, 4, 0, 2, 10);
        shot(30, "aoko_starbow_circles");
        shot(18, "aoko_starbow_release");
        step(5, () -> server(sl -> {
            if (dummy.getHealth() >= 160) throw new IllegalStateException("Earthlight Starbow missed its target");
            if (aokoBystander.getHealth() < aokoBystander.getMaxHealth())
                throw new IllegalStateException("Earthlight Starbow struck a bystander outside its firing lane");
            LOG.info("[AokoReview] Transformation, persisted form and Starbow firing lane passed");
        }));
        step(35, () -> server(sl -> {
            dummy.setHealth(160);
            for (int dx = -4; dx <= 4; dx++) for (int dy = 0; dy < 7; dy++)
                sl.setBlockAndUpdate(BlockPos.containing(x + dx, groundY + dy, z + 6), Blocks.OBSIDIAN.defaultBlockState());
            servant.setNp(100);
            if (!servant.releaseNoblePhantasmNow(dummy)) throw new IllegalStateException("Second Starbow could not start");
        }));
        step(50, () -> server(sl -> {
            if (dummy.getHealth() < 160) throw new IllegalStateException("Earthlight Starbow passed through a wall");
            LOG.info("[AokoReview] Starbow stopped at the wall");
        }));
    }

    private static void karnaReview() {
        int x = 13, z = 49;
        camera(0, x, z, 11, 5, 4, 0, 1.8, 5);
        step(15, () -> server(sl -> {
            servant = GWEntities.KARNA.get().create(sl);
            dummy = EntityType.HUSK.create(sl);
            if (!(servant instanceof KarnaEntity karna) || dummy == null) throw new IllegalStateException("Missing Karna review actors");
            karna.moveTo(x, groundY, z, 0, 0);
            dummy.moveTo(x, groundY, z + 17, 180, 0);
            karna.devStripAi();
            dummy.setNoAi(true);
            dummy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(160);
            dummy.setHealth(160);
            sl.addFreshEntity(karna);
            sl.addFreshEntity(dummy);
            float before = karna.getHealth();
            if (!karna.hurt(sl.damageSources().generic(), 20)) throw new IllegalStateException("Armored damage test failed");
            karnaArmoredDamage = before - karna.getHealth();
            karna.setHealth(karna.getMaxHealth());
            karna.invulnerableTime = 0;
            karna.setNp(100);
            var action = karna.prepareNoblePhantasm(dummy);
            if (action == null || !karna.armorActive()) throw new IllegalStateException("Selecting the NP consumed armor");
            if (!karna.startAction(action, dummy)) throw new IllegalStateException("Vasavi Shakti failed to start");
        }));
        shot(8, "karna_armor_before_sacrifice");
        step(1, () -> server(sl -> {
            if (!((KarnaEntity) servant).armorActive()) throw new IllegalStateException("Armor disappeared too early");
        }));
        shot(10, "karna_armor_sacrifice");
        shot(11, "karna_spear_and_molten_ground");
        shot(10, "karna_spear_flight");
        camera(0, x, z, 13, 7, 24, 0, 3, 17);
        shot(8, "karna_spear_impact");
        step(55, () -> server(sl -> {
            KarnaEntity karna = (KarnaEntity) servant;
            if (karna.armorActive()) throw new IllegalStateException("Armor was not sacrificed");
            if (dummy.getHealth() >= 160) throw new IllegalStateException("Vasavi Shakti did not hit its target");
            var saved = new net.minecraft.nbt.CompoundTag();
            karna.addAdditionalSaveData(saved);
            KarnaEntity restored = GWEntities.KARNA.get().create(sl);
            if (restored == null) throw new IllegalStateException("Could not create persistence test actor");
            restored.readAdditionalSaveData(saved);
            if (restored.armorActive()) throw new IllegalStateException("Sacrificed armor returned after loading");
            if (karna.orderSkill(0, dummy, null) != ServantEntity.Order.COOLDOWN)
                throw new IllegalStateException("Sacrificed armor could be restored by skill");
            karna.setNp(100);
            if (karna.releaseNoblePhantasmNow(dummy) || karna.getNp() < 100)
                throw new IllegalStateException("Consumed Vasavi Shakti could be used again or spent NP");
            karna.setHealth(karna.getMaxHealth());
            karna.invulnerableTime = 0;
            float before = karna.getHealth();
            if (!karna.hurt(sl.damageSources().generic(), 20)) throw new IllegalStateException("Unarmored damage test failed");
            float unarmoredDamage = before - karna.getHealth();
            if (unarmoredDamage < karnaArmoredDamage * 5) throw new IllegalStateException("Armor did not reduce incoming damage");
            LOG.info("[KarnaReview] Armor sacrifice, persistence, one use and damage reduction passed ({} vs {})", karnaArmoredDamage, unarmoredDamage);
        }));
    }

    private static void newServantsReview() {
        int x = 13, z = 49;
        camera(0, x, z, 8, 4, 7, 0, 1.4, 0);
        canonCast(ServantType.LORD_LOGRES, "np", x, z, 16);
        step(1, () -> server(sl -> {
            if (GWItems.SPAWN_EGGS.get(ServantType.LORD_LOGRES) == null || ServantType.LORD_LOGRES.catalyst() == null)
                throw new IllegalStateException("Lord Logres summon items missing");
            if (!(ServantType.LORD_LOGRES.catalyst() instanceof com.grailwar.item.CatalystItem c) || c.servant() != ServantType.LORD_LOGRES)
                throw new IllegalStateException("Lord Logres catalyst resolved to the wrong servant");
            supportAlly = GWEntities.EMIYA.get().create(sl);
            if (supportAlly == null) throw new IllegalStateException("Support ally missing");
            supportAlly.moveTo(x + 4, groundY, z, 0, 0);
            supportAlly.devStripAi();
            sl.addFreshEntity(supportAlly);
            supportAlly.setHealth(supportAlly.getMaxHealth() * 0.5f);
            supportAlly.setNp(0);
        }));
        shot(26, "logres_charge");
        shot(23, "logres_excalibur_excelsus");
        step(2, () -> server(sl -> {
            assertCanonDamage("Excalibur Excelsus");
            if (supportAlly.getNp() < 20 || supportAlly.getHealth() <= supportAlly.getMaxHealth() * 0.5f
                    || !supportAlly.hasEffect(MobEffects.DAMAGE_BOOST))
                throw new IllegalStateException("Lord Logres did not support a nearby ally");
            LOG.info("[NewServants] Lord Logres attack and ally support passed");
            supportAlly.discard();
        }));
        camera(0, x, z, 7, 3.5, 6, 0, 1.2, 2);
        canonCast(ServantType.KAWAKAMI_GENSAI, "np", x, z, 8);
        step(1, () -> server(sl -> {
            if (GWItems.SPAWN_EGGS.get(ServantType.KAWAKAMI_GENSAI) == null || ServantType.KAWAKAMI_GENSAI.catalyst() == null)
                throw new IllegalStateException("Kawakami Gensai summon items missing");
            if (!(ServantType.KAWAKAMI_GENSAI.catalyst() instanceof com.grailwar.item.CatalystItem c) || c.servant() != ServantType.KAWAKAMI_GENSAI)
                throw new IllegalStateException("Gensai catalyst resolved to the wrong servant");
            chariotBystander = EntityType.HUSK.create(sl);
            if (chariotBystander == null) throw new IllegalStateException("Bystander missing");
            chariotBystander.moveTo(x + 2, groundY, z + 8, 0, 0);
            chariotBystander.setNoAi(true);
            sl.addFreshEntity(chariotBystander);
        }));
        shot(13, "gensai_iaijutsu_ready");
        shot(12, "gensai_battou_kamui");
        step(4, () -> server(sl -> {
            assertCanonDamage("Battou Kamui");
            gensaiBaselineDamage = 160 - dummy.getHealth();
            if (chariotBystander.getHealth() < chariotBystander.getMaxHealth())
                throw new IllegalStateException("Battou Kamui damaged a second target");
            LOG.info("[NewServants] Kawakami Gensai single-target strike passed");
            chariotBystander.discard();
        }));
        canonCast(ServantType.KAWAKAMI_GENSAI, "skill2", x, z, 8);
        step(20, () -> server(sl -> {
            servant.setNp(100);
            if (!servant.releaseNoblePhantasmNow(dummy)) throw new IllegalStateException("Sheathed Gensai could not release the NP");
        }));
        step(30, () -> server(sl -> {
            float damage = 160 - dummy.getHealth();
            if (damage <= gensaiBaselineDamage * 1.15f) throw new IllegalStateException("Sheathed stance did not enhance Battou Kamui");
            LOG.info("[NewServants] Sheathed stance increased strike damage ({} to {})", gensaiBaselineDamage, damage);
        }));
    }

    private static void mordredReview() {
        int x = 13, z = 49;
        camera(0, x, z, 5, 2.8, 6, 0, 1.4, 0);
        canonCast(ServantType.MORDRED, "skill2", x, z, 14);
        step(1, () -> server(sl -> {
            servant.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.POISON, 100, 0));
            servant.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.DAMAGE_BOOST, 100, 0));
        }));
        shot(5, "mordred_helmet");
        step(1, () -> server(sl -> {
            if (((MordredEntity) servant).helmRemoved()) throw new IllegalStateException("Helmet was removed too early");
        }));
        shot(10, "mordred_helmet_removed");
        step(2, () -> server(sl -> {
            MordredEntity mordred = (MordredEntity) servant;
            if (!mordred.helmRemoved() || !mordred.hasEffect(MobEffects.DAMAGE_RESISTANCE)
                    || mordred.hasEffect(MobEffects.POISON) || !mordred.hasEffect(MobEffects.DAMAGE_BOOST))
                throw new IllegalStateException("Secret of Pedigree did not reveal or protect Mordred");
            var tag = new net.minecraft.nbt.CompoundTag();
            mordred.addAdditionalSaveData(tag);
            var restored = GWEntities.MORDRED.get().create(sl);
            if (restored == null) throw new IllegalStateException("Persistence actor unavailable");
            restored.readAdditionalSaveData(tag);
            if (!restored.helmRemoved()) throw new IllegalStateException("Helmet state did not persist");
        }));
        camera(13, x, z, 10, 5, 5, 0, 1.6, 5);
        step(1, () -> server(sl -> {
            servant.setNp(100);
            if (!servant.releaseNoblePhantasmNow(dummy)) throw new IllegalStateException("Clarent failed to start");
        }));
        shot(27, "mordred_clarent_release");
        step(3, () -> server(sl -> {
            assertCanonDamage("Clarent Blood Arthur");
            LOG.info("[MordredReview] Helmet timing, persistence and unobstructed strike passed");
        }));
        canonCast(ServantType.MORDRED, "np", x, z, 14);
        step(2, () -> server(sl -> {
            if (!((MordredEntity) servant).helmRemoved()) throw new IllegalStateException("NP did not remove the helmet");
            for (int dx = -4; dx <= 4; dx++) for (int dy = 0; dy < 6; dy++)
                sl.setBlockAndUpdate(BlockPos.containing(x + dx, groundY + dy, z + 6), Blocks.OBSIDIAN.defaultBlockState());
        }));
        shot(27, "mordred_clarent_wall");
        step(3, () -> server(sl -> {
            if (dummy.getHealth() < 160) throw new IllegalStateException("Clarent hit through a wall");
            LOG.info("[MordredReview] Clarent stopped at the wall");
        }));
    }

    private static void fuyukiExpansionReview() {
        fuyukiDistrict();
    }

    /** District corners; y keeps the river and lake beds above the flat world's bedrock. */
    private static final BlockPos FUYUKI_DISTRICT = new BlockPos(1024, -53, 1024);
    private static final BlockPos SNOWFIELD_DISTRICT = new BlockPos(2048, -53, 1024);

    /**
     * Builds a tiled district through /grailwar district at the given corner, waits for it, checks that every
     * listed leyline anchor stands at its landmark and runs the extra check. groundY is left at street level.
     */
    private static DistrictPlacer.Manifest buildDistrict(String name, BlockPos o, List<String> anchors,
                                                         Consumer<ServerLevel> check) {
        DistrictPlacer.Manifest map = DistrictPlacer.manifest(Minecraft.getInstance().getSingleplayerServer(), name);
        if (map == null) throw new IllegalStateException(name + " district manifest missing");
        int[] spawn = map.landmarks().get("spawn");
        int[] before = new int[1];
        step(0, () -> {
            groundY = o.getY() + 1;
            // a paused integrated server stops ticking, which would stall the placement and the leyline checks
            Minecraft.getInstance().options.pauseOnLostFocus = false;
            unpause();
        });
        camera(0, o.getX(), o.getZ(), spawn[0], 30, spawn[2], spawn[0] + 40, 0, spawn[2]);
        step(20, () -> {
            before[0] = DistrictPlacer.finishedCount();
            server(sl -> {
                run(sl, "time set noon");
                run(sl, "grailwar district " + name + " " + o.getX() + " " + o.getY() + " " + o.getZ());
                if (!DistrictPlacer.busy()) throw new IllegalStateException(name + " district placement did not start");
            });
        });
        waitUntil(() -> DistrictPlacer.finishedCount() > before[0], 12000, name + " district");
        step(5, () -> server(sl -> {
            BlockPos origin = DistrictPlacer.Sites.get(sl).origin(name);
            if (!o.equals(origin)) throw new IllegalStateException(name + " district origin was " + origin);
            for (String key : anchors) {
                if (!sl.getBlockState(map.landmark(o, key)).is(GWBlocks.LEYLINE_ANCHOR.get())) {
                    throw new IllegalStateException(name + " leyline anchor missing: " + key);
                }
            }
            check.accept(sl);
            LOG.info("[AutoTest] {} district placed: {} landmarks verified", name, map.landmarks().size());
        }));
        return map;
    }

    /** Photographs a district from fixed viewpoints: name, eye x/y/z, look x/y/z (grid; y above street level). */
    private static void districtViews(BlockPos o, String[][] views) {
        step(0, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.options.hideGui = true;
            farView(20);
        });
        for (int k = 0; k < views.length; k++) {
            String[] v = views[k];
            double[] c = new double[6];
            for (int i = 0; i < 6; i++) c[i] = Double.parseDouble(v[i + 1]);
            camera(0, o.getX(), o.getZ(), c[0], c[1], c[2], c[3], c[4], c[5]);
            shot(k == 0 ? 260 : 120, v[0]);
        }
        step(0, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.options.hideGui = false;
            farView(12);
        });
    }

    /** Sets the render distance and tells the server, which otherwise keeps sending chunks for the old distance. */
    private static void farView(int chunks) {
        Minecraft mc = Minecraft.getInstance();
        mc.options.renderDistance().set(chunks);
        mc.options.broadcastOptions();
    }

    /** Enlarged Fuyuki: returns the Emiya storehouse leyline anchor. */
    private static BlockPos fuyukiDistrict() {
        BlockPos o = FUYUKI_DISTRICT;
        DistrictPlacer.Manifest map = buildDistrict("fuyuki", o, List.of("leyline_emiya", "leyline_ryuudou", "leyline_church"),
                sl -> {
                    // river channel, bridge deck over it and the sea by the harbour
                    if (!sl.getBlockState(o.offset(328, -4, 100)).is(Blocks.WATER)
                            || sl.getBlockState(o.offset(328, 0, 200)).isAir()
                            || !sl.getBlockState(o.offset(640 - 30, -4, 300)).is(Blocks.WATER)) {
                        throw new IllegalStateException("Fuyuki river, bridge or sea did not place");
                    }
                });
        districtViews(o, new String[][]{
                {"fuyuki_overview", "330", "185", "640", "330", "0", "300"},
                {"fuyuki_bridge", "250", "38", "262", "330", "14", "200"},
                {"fuyuki_ryuudou_temple", "95", "75", "250", "95", "32", "120"},
                {"fuyuki_tohsaka_matou", "185", "45", "190", "255", "6", "100"},
                {"fuyuki_academy", "100", "55", "372", "90", "0", "262"},
                {"fuyuki_arcade", "208", "4", "265.5", "290", "3", "265.5"},
                {"fuyuki_street", "210", "2.6", "336.5", "120", "2", "336.5"},
                {"fuyuki_emiya_residence", "64", "32", "600", "64", "0", "512"},
                {"fuyuki_shinto_station", "395", "42", "235", "452", "14", "155"},
                {"fuyuki_shinto_towers", "420", "70", "262", "495", "45", "90"},
                {"fuyuki_central_park", "450", "62", "505", "450", "0", "405"},
                {"fuyuki_church", "530", "42", "150", "569", "24", "55"},
                {"fuyuki_harbour", "555", "55", "330", "615", "8", "412"},
        });
        return map.landmark(o, "leyline_emiya");
    }

    /** Snowfield at about 1:1: returns the desert scar marker that starts the Gilgamesh and Enkidu echo. */
    private static BlockPos snowfieldDistrict() {
        BlockPos o = SNOWFIELD_DISTRICT;
        DistrictPlacer.Manifest map = buildDistrict("snowfield", o,
                List.of("leyline_police", "leyline_hospital", "leyline_casino", "leyline_forest"), sl -> {});
        BlockPos scar = map.landmark(o, "desert_scar");
        BlockPos lake = map.landmark(o, "snowfield_lake");
        step(1, () -> server(sl -> {
            if (!sl.getBlockState(scar).is(GWBlocks.SNOWFIELD_MARKER.get()) || !sl.getBlockState(lake).is(Blocks.WATER)) {
                throw new IllegalStateException("Snowfield scar marker or lake missing");
            }
            // every landmark is reachable with goto and leaves the player standing in the open
            ServerPlayer p = player(sl);
            var source = p.createCommandSourceStack().withSuppressedOutput().withPermission(4);
            var dispatcher = sl.getServer().getCommands().getDispatcher();
            try {
                for (String key : map.landmarks().keySet()) {
                    BlockPos mark = map.landmark(o, key);
                    if (dispatcher.execute("grailwar district goto snowfield " + key, source) != 1) {
                        throw new IllegalStateException("goto snowfield " + key + " failed");
                    }
                    BlockPos feet = p.blockPosition();
                    if (feet.getX() != mark.getX() || feet.getZ() != mark.getZ()
                            || feet.getY() < mark.getY() || feet.getY() > mark.getY() + 3
                            || !sl.getBlockState(feet).getCollisionShape(sl, feet).isEmpty()
                            || !sl.getBlockState(feet.above()).getCollisionShape(sl, feet.above()).isEmpty()) {
                        throw new IllegalStateException("goto snowfield " + key + " left the player at " + feet);
                    }
                }
                if (dispatcher.execute("grailwar district goto snowfield no_such_place", source) != 0) {
                    throw new IllegalStateException("goto accepted an unknown landmark");
                }
            } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
                throw new IllegalStateException("goto command rejected: " + e.getMessage());
            }
            LOG.info("[AutoTest] snowfield goto reached all {} landmarks", map.landmarks().size());
        }));
        // let the far blocks load around the overview eye before the first shot
        step(0, () -> farView(20));
        camera(0, o.getX(), o.getZ(), 352, 150, 470, 340, 0, 250);
        step(300, () -> {});
        districtViews(o, new String[][]{
                {"snowfield_overview", "352", "150", "470", "340", "0", "250"},
                {"snowfield_downtown", "470", "70", "380", "300", "40", "240"},
                {"snowfield_grand_hotel", "475", "60", "170", "405", "70", "230"},
                {"snowfield_police", "276", "30", "286", "276", "8", "335"},
                {"snowfield_city_hall", "338", "16", "357.5", "380", "14", "357.5"},
                {"snowfield_hospital", "508", "35", "170", "508", "15", "222"},
                {"snowfield_church", "166", "22", "205", "166", "12", "150"},
                {"snowfield_suburb", "175", "20", "300", "175", "2", "262"},
                {"snowfield_high_school", "509", "35", "195", "509", "0", "140"},
                {"snowfield_lake", "575", "40", "320", "650", "0", "280"},
                {"snowfield_forest", "100", "35", "232", "62", "5", "200"},
                {"snowfield_canyon", "340.5", "20", "112", "340.5", "15", "20"},
                {"snowfield_desert", "300", "30", "540", "390", "5", "548"},
                {"snowfield_railway", "235", "12", "522", "150", "4", "507"},
                {"snowfield_scar", "196", "35", "632", "196", "0", "585"},
        });
        step(0, () -> server(sl -> run(sl, "time set 13100")));
        districtViews(o, new String[][]{
                {"snowfield_casino_strip_dusk", "340.5", "6", "500", "340.5", "8", "420"},
        });
        return scar;
    }

    /** Closes the pause menu that opens when the test window loses focus. */
    private static void unpause() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen) mc.setScreen(null);
    }

    /** Holds the script until the condition holds (checked every tick), or gives up after maxTicks. */
    private static void waitUntil(java.util.function.BooleanSupplier done, int maxTicks, String what) {
        int[] left = {maxTicks};
        Runnable[] check = new Runnable[1];
        check[0] = () -> {
            unpause();
            if (done.getAsBoolean()) return;
            if (--left[0] <= 0) {
                LOG.error("[AutoTest] timed out waiting for {}", what);
                return;
            }
            QUEUE.addFirst(new Step(1, check[0]));
        };
        step(1, check[0]);
    }

    private static void startDuel() {
        var attacker = rosterPreview.getFirst();
        var defender = rosterPreview.getLast();
        attacker.setTarget(defender);
        defender.setTarget(attacker);
        if (!attacker.releaseNoblePhantasmNow(defender)) throw new IllegalStateException("Duel NP could not start");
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
        else if (type == ServantType.AOKO && action.equals("np")) camera(0, bx, bz, -5.8, 2.7, 3.4, 0, 1.4, 0.6);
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

    /** Runs a command and writes what it answers to the log, for commands whose failure would otherwise pass unseen. */
    private static void runLogged(ServerLevel sl, String cmd) {
        MinecraftServer srv = sl.getServer();
        net.minecraft.commands.CommandSource logger = new net.minecraft.commands.CommandSource() {
            @Override
            public void sendSystemMessage(net.minecraft.network.chat.Component message) {
                LOG.info("[Command] /{} -> {}", cmd, message.getString());
            }

            @Override
            public boolean acceptsSuccess() {
                return true;
            }

            @Override
            public boolean acceptsFailure() {
                return true;
            }

            @Override
            public boolean shouldInformAdmins() {
                return false;
            }
        };
        srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack().withSource(logger).withLevel(sl), cmd);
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
    /** The Einzbern castle, outside and room by room. */
    private static void castleSuite() {
        Minecraft mc = Minecraft.getInstance();
        BlockPos castle = new BlockPos(260, (int) groundY - 4, 0);
        step(40, () -> {
            mc.options.hideGui = true;
            farView(12);
        });
        step(5, () -> server(sl -> {
            for (int cx = 15; cx <= 23; cx++) for (int cz = -1; cz <= 7; cz++) sl.getChunk(cx, cz);
            placeTemplate(sl, "einzbern_castle", castle);
            run(sl, "time set 5000");
            run(sl, "gamerule doDaylightCycle false");
            run(sl, "weather clear");
            if (!sl.getBlockState(castle.offset(48, 6, 13)).is(GWBlocks.LEYLINE_ANCHOR.get())) throw new IllegalStateException("The castle's ritual anchor is missing");
            int chests = 0;
            for (BlockPos pos : BlockPos.betweenClosed(castle, castle.offset(96, 60, 107))) {
                if (sl.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity c && c.getLootTable() != null) chests++;
            }
            LOG.info("[Castle] {} loot chests", chests);
            if (chests != 3) throw new IllegalStateException("Expected three loot chests in the castle, found " + chests);
        }));
        camera(5, castle.getX(), castle.getZ(), 48.5, 34, 130, 48, 16, 40);
        step(150, () -> {});
        String[][] views = {
                {"front", "48.5", "34", "130", "48", "16", "40"},
                {"court", "48.5", "4", "84", "48", "14", "44"},
                {"corner", "100", "26", "96", "48", "14", "40"},
                {"back", "-18", "40", "-22", "48", "12", "30"},
                {"hall", "48.5", "3.6", "47.5", "48", "8", "25"},
                {"gallery", "36.5", "11.6", "42.5", "55", "7", "26"},
                {"stair", "38.5", "11.6", "33.5", "52", "4", "30"},
                {"hall_back", "48.5", "7.6", "25.5", "48", "5", "48"},
                {"ritual", "48.5", "3.6", "10.5", "48", "5", "21"},
                {"ritual_top", "48.5", "7.6", "21.5", "48", "1", "11"},
                {"dining", "30.5", "3.6", "42.5", "22", "3", "28"},
                {"library", "66.5", "3.6", "33.5", "75", "2.5", "29"},
                {"bedroom", "30.5", "11.6", "42.5", "24", "10.5", "24"},
                {"study", "67.5", "11.6", "40.5", "72", "10.5", "24"},
                {"kitchen", "30.5", "3.6", "59.5", "24", "3", "70"},
                {"servants", "30.5", "3.6", "46.5", "22", "3", "56"},
                {"salon", "66.5", "3.6", "46.5", "74", "3", "55"},
                {"winter", "66.5", "3.6", "60.5", "73", "3", "70"},
                {"maids", "30.5", "11.6", "56.5", "23", "11", "46"},
                {"guest", "66.5", "11.6", "56.5", "73", "11", "46"},
                {"front", "48.5", "34", "130", "48", "16", "40"},
        };
        for (String[] v : views) {
            camera(5, castle.getX(), castle.getZ(), Double.parseDouble(v[1]), Double.parseDouble(v[2]), Double.parseDouble(v[3]),
                    Double.parseDouble(v[4]), Double.parseDouble(v[5]), Double.parseDouble(v[6]));
            shot(40, "castle_" + v[0]);
        }
        step(5, () -> server(sl -> run(sl, "gamerule doDaylightCycle true")));
    }

    /** The world shader: each scene is shot with it and without it, at the Kuonji house among its trees. */
    private static void shaderSuite() {
        Minecraft mc = Minecraft.getInstance();
        BlockPos house = new BlockPos(1040, (int) groundY - 4, 0);
        step(40, () -> {
            mc.options.hideGui = true;
            farView(12);
            com.grailwar.GWConfig.WORLD_SHADER.set(true);
        });
        step(5, () -> server(sl -> {
            for (int cx = 62; cx <= 75; cx++) for (int cz = -3; cz <= 9; cz++) sl.getChunk(cx, cz);
            placeTemplate(sl, "kuonji_mansion", house);
            run(sl, "weather clear");
            run(sl, "gamerule doDaylightCycle false");
        }));
        camera(5, house.getX(), house.getZ(), -12, 9, 40, 55, 24, 44);
        step(200, () -> {});
        record Scene(String name, int time, double ox, double oy, double oz, double lx, double ly, double lz) {}
        Scene[] scenes = {
                new Scene("morning", 1300, -12, 9, 40, 55, 24, 44),
                new Scene("noon", 6000, 118, 30, 150, 55, 6, 44),
                new Scene("sunset", 12100, 124, 11, 44, 55, 17, 44),
                new Scene("night", 18000, 55.5, 9, 62.5, 55.5, 12, 40),
                new Scene("hall_night", 18000, 55.5, 9.4, 45.5, 55.5, 8.5, 28),
                new Scene("hall_day", 6000, 38.5, 7.6, 33.5, 37.5, 6.5, 27),
        };
        for (Scene s : scenes) {
            step(5, () -> server(sl -> run(sl, "time set " + s.time())));
            camera(5, house.getX(), house.getZ(), s.ox(), s.oy(), s.oz(), s.lx(), s.ly(), s.lz());
            step(60, () -> {
                if (!com.grailwar.client.vfx.WorldShader.active()) throw new IllegalStateException("The world shader is not running");
                LOG.info("[Shader] {}: {}", s.name(), com.grailwar.client.vfx.WorldShader.lastUniforms);
            });
            shot(5, "shader_" + s.name() + "_on");
            step(5, () -> com.grailwar.GWConfig.WORLD_SHADER.set(false));
            shot(10, "shader_" + s.name() + "_off");
            step(5, () -> com.grailwar.GWConfig.WORLD_SHADER.set(true));
        }
        step(5, () -> server(sl -> run(sl, "gamerule doDaylightCycle true")));
    }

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
            if (mc.player != null) LOG.info("[Shot] {} eye {}", name, mc.player.getEyePosition());
            shotIndex++;
        });
    }
}
