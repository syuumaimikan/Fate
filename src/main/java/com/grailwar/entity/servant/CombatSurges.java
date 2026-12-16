package com.grailwar.entity.servant;

import net.minecraft.util.Mth;
import com.grailwar.world.Terrain;

import com.grailwar.core.ServantType;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/** Adds world-space cues at an action's onset, release and first contact. */
final class CombatSurges {
    private CombatSurges() {}

    private record Appearance(int primary, int accent, int style) {}

    /** Colors and movement of the visible mana for each member of the roster. */
    private static Appearance appearance(ServantType type) {
        return switch (type) {
            case ARTHUR -> new Appearance(0xFF92D7ED, 0xFFFFDB75, 1);
            case EMIYA -> new Appearance(0xFF53E99B, 0xFFD9FFF0, 1);
            case CU_CHULAINN -> new Appearance(0xFFDD2D40, 0xFF99B9F6, 1);
            case MEDUSA -> new Appearance(0xFF83DCEA, 0xFFF8FFFF, 2);
            case MEDEA -> new Appearance(0xFF935BD1, 0xFFF3B8FF, 0);
            case KOJIRO -> new Appearance(0xFFBAC8F3, 0xFFFFFFFF, 1);
            case HASSAN -> new Appearance(0xFF524260, 0xFFD05872, 3);
            case HERACLES -> new Appearance(0xFFBF5237, 0xFFF0B06A, 2);
            case GILGAMESH -> new Appearance(0xFFFFC12D, 0xFFFFF4B8, 1);
            case ANGRA_MAINYU -> new Appearance(0xFF6F2537, 0xFFCA3850, 3);
            case ENKIDU -> new Appearance(0xFF75C767, 0xFFFFD16B, 1);
            case RICHARD -> new Appearance(0xFFEEC771, 0xFFF6F4DC, 1);
            case ALCIDES -> new Appearance(0xFF8B6E44, 0xFFB8D45B, 1);
            case HIPPOLYTA -> new Appearance(0xFFC9BDF4, 0xFFFFC46B, 1);
            case DUMAS -> new Appearance(0xFF527BC6, 0xFFEBCB81, 0);
            case ASSASSIN_ALAMUT -> new Appearance(0xFFA18EA6, 0xFFE2D8D0, 3);
            case JACK -> new Appearance(0xFF514452, 0xFFE04457, 3);
            case PALE_RIDER -> new Appearance(0xFF819477, 0xFFD5E7BA, 2);
            case PRELATI -> new Appearance(0xFF8F59BB, 0xFFECA8D4, 0);
            case HASSAN_TRUE -> new Appearance(0xFF544063, 0xFFB98AE8, 3);
            case HUMBABA -> new Appearance(0xFF598555, 0xFFC6D59B, 2);
            case WATCHER -> new Appearance(0xFF9A9BA3, 0xFFEBDDB2, 3);
            case ARTORIA_ALTER -> new Appearance(0xFF683960, 0xFFD64662, 1);
            case LANCELOT_BERSERKER -> new Appearance(0xFF61485F, 0xFFC792CF, 1);
            case DIARMUID -> new Appearance(0xFFD83445, 0xFFFFDB63, 1);
            case ISKANDAR -> new Appearance(0xFFE9B968, 0xFFA3BDF1, 2);
            case GILLES -> new Appearance(0xFF5C2E62, 0xFFC66887, 0);
            case KIREI_ASSASSIN -> new Appearance(0xFFE8DFCC, 0xFFE8C776, 1);
            case LANCELOT_SABER -> new Appearance(0xFF779DDE, 0xFFE3E9FF, 1);
            case EMIYA_ASSASSIN -> new Appearance(0xFF964A4A, 0xFFFFCB91, 3);
            case SAKURA_ALTER -> new Appearance(0xFF3F2949, 0xFF9C5478, 3);
            case TAIGA -> new Appearance(0xFFCA9248, 0xFFF5D196, 2);
            case ZOUKEN -> new Appearance(0xFF584D4F, 0xFFB3A58B, 3);
            case SHINJI -> new Appearance(0xFF647AA5, 0xFFE2E4D8, 0);
            case NERO -> new Appearance(0xFFE4B953, 0xFFD74852, 1);
            case TAMAMO -> new Appearance(0xFFFFA9BB, 0xFFFFD878, 0);
            case ALTERA -> new Appearance(0xFF79E5FF, 0xFFFFAF9A, 1);
            case GAWAIN -> new Appearance(0xFFFFC453, 0xFFFFEDB4, 1);
            case ROBIN_HOOD -> new Appearance(0xFF68B652, 0xFFD1E49B, 1);
            case MORDRED -> new Appearance(0xFFE6384B, 0xFFFFB5A9, 1);
            case JEANNE -> new Appearance(0xFFFFF1D6, 0xFFE4BE65, 0);
            case SIEGFRIED -> new Appearance(0xFF70CCD4, 0xFFFFD5A4, 1);
            case KARNA -> new Appearance(0xFFFFC35D, 0xFFFF7651, 1);
            case VLAD_APOCRYPHA -> new Appearance(0xFF713F53, 0xFFD16B70, 1);
            case ACHILLES -> new Appearance(0xFF67CDB8, 0xFFFFD67F, 2);
            case ASTOLFO -> new Appearance(0xFFFFB4CC, 0xFFBBE8FA, 2);
            case FRAN -> new Appearance(0xFFAAED59, 0xFFE7FFBD, 2);
            case SEMIRAMIS -> new Appearance(0xFF975CC5, 0xFFD5B3F1, 0);
            case MASH -> new Appearance(0xFFB8CCF4, 0xFFFFE4A5, 0);
            case ORION -> new Appearance(0xFFAFCBEE, 0xFFFFD79B, 1);
            case ARCUEID -> new Appearance(0xFFF3E9D8, 0xFFFFB874, 2);
            case SHIKI_TOHNO -> new Appearance(0xFF7794D3, 0xFFE0777E, 3);
            case SHIKI_RYOUGI -> new Appearance(0xFF9DB5DD, 0xFFF1E8E3, 3);
            case AOKO -> new Appearance(0xFF349FF3, 0xFFC0F4FF, 0);
            case CIEL -> new Appearance(0xFFEAE4C9, 0xFF9EC8E9, 1);
            case ALICE_KUONJI -> new Appearance(0xFF769C84, 0xFFE7D695, 0);
            case TOUKO_AOZAKI -> new Appearance(0xFFD0794E, 0xFFF4C774, 0);
            case SOUJUUROU -> new Appearance(0xFF8E9DA9, 0xFFE7D8AF, 2);
            case ARAYA_SOUREN -> new Appearance(0xFFB7B3A3, 0xFFD5AE6E, 0);
            case TSUBAKI -> new Appearance(0xFFB99BC0, 0xFFF0C8D5, 0);
            case ZELRETCH -> new Appearance(0xFFC986DD, 0xFFB4F1EE, 0);
            case LORD_LOGRES -> new Appearance(0xFFFFD86A, 0xFFFFF8D6, 1);
            case KAWAKAMI_GENSAI -> new Appearance(0xFF62CEFF, 0xFFF1FCFF, 1);
            case LILITH -> new Appearance(0xFFE56AA2, 0xFF3A1030, 2);
            case METATRON_JEANNE -> new Appearance(0xFFFFE08A, 0xFFFFFFFF, 1);
            case U_OLGA_MARIE -> new Appearance(0xFF9A7BFF, 0xFFFF8A4C, 0);
            case NEMO_NOAH -> new Appearance(0xFF62C3FF, 0xFFE6C463, 2);
            case OBERON -> new Appearance(0xFFCFE6FF, 0xFF6A5ACD, 2);
            case CASTORIA -> new Appearance(0xFF64A8DC, 0xFFFFF0B0, 0);
            case MORGAN -> new Appearance(0xFF8AA8E8, 0xFF2A1A4A, 1);
            case SCATHACH -> new Appearance(0xFF4A90D9, 0xFF1A1A2E, 1);
            case MERLIN -> new Appearance(0xFFF0E68C, 0xFF1A1A2E, 0);
            case ARTORIA_LANCER -> new Appearance(0xFF1E90FF, 0xFFFFD700, 1);
            case AMAKUSA -> new Appearance(0xFFFFF8DC, 0xFF4682B4, 0);
            case SHAKESPEARE -> new Appearance(0xFF8B4513, 0xFF2A2A2A, 0);
            case ATALANTA -> new Appearance(0xFF2E8B57, 0xFFF0E68C, 1);
            case CHIRON -> new Appearance(0xFF4A7C59, 0xFFFFD700, 1);
            case SPARTACUS -> new Appearance(0xFF8B0000, 0xFF1A1A1A, 2);
            case KAMA -> new Appearance(0xFFFF69B4, 0xFF8A2BE2, 0);
            case KIARA -> new Appearance(0xFF8A2BE2, 0xFFFF1493, 0);
        };
    }

    /**
     * The world a Noble Phantasm paints around its user: zenith and horizon of the recoloured sky, cloud tint,
     * size of a low sun or moon (0 for none) and the ink of the impact frame. Taken from each phantasm's
     * own colours (the FatePhantasms look where that mod covers the hero, the game's Noble Phantasm cut-ins otherwise).
     */
    private record Stage(int zenith, int horizon, int cloud, float sun, int ink) {}

    private static Stage stage(ServantType type) {
        return switch (type) {
            case ARTHUR -> new Stage(0xFF0E1838, 0xFFFFB04A, 0xFFFFD27A, 0, Vfx.INK_GOLD);
            case EMIYA -> new Stage(0xFF04101A, 0xFF2A7A90, 0xFF8AE8FF, 0, Vfx.INK_MONO);
            case CU_CHULAINN -> new Stage(0xFF140406, 0xFFC0141A, 0xFF701010, 0, Vfx.INK_CRIMSON);
            case MEDUSA -> new Stage(0xFF050A1E, 0xFF4A7FD0, 0xFFA8CCFF, 0, Vfx.INK_MONO);
            case MEDEA -> new Stage(0xFF120620, 0xFF7A3AB0, 0xFFC890FF, 0, Vfx.INK_VIOLET);
            case KOJIRO -> new Stage(0xFF040816, 0xFF3A4E7A, 0xFFC8D4F0, 8, Vfx.INK_MONO);
            case HASSAN -> new Stage(0xFF090307, 0xFF4A1028, 0xFF702040, 0, Vfx.INK_BLOOD);
            case HERACLES -> new Stage(0xFF180906, 0xFF8A3A1A, 0xFF5A2A20, 0, Vfx.INK_MONO);
            case GILGAMESH -> new Stage(0xFF1A0606, 0xFFD89A2A, 0xFFB02020, 0, Vfx.INK_GOLD);
            case ANGRA_MAINYU -> new Stage(0xFF050203, 0xFF5A0A14, 0xFF2A0408, 0, Vfx.INK_BLOOD);
            case ENKIDU -> new Stage(0xFF06140C, 0xFF7AC070, 0xFFFFD86B, 0, Vfx.INK_GOLD);
            case RICHARD -> new Stage(0xFF1A0C06, 0xFFFF9A30, 0xFFFFD27A, 0, Vfx.INK_GOLD);
            case ALCIDES -> new Stage(0xFF080C04, 0xFF5A6A20, 0xFF8A9A40, 0, Vfx.INK_BLOOD);
            case HIPPOLYTA -> new Stage(0xFF140E26, 0xFFC0A0E0, 0xFFFFD27A, 0, Vfx.INK_GOLD);
            case DUMAS -> new Stage(0xFF0A1024, 0xFF4A70B0, 0xFFEBCB81, 0, Vfx.INK_MONO);
            case ASSASSIN_ALAMUT -> new Stage(0xFF0C0A0E, 0xFF6A5A6E, 0xFFA89AA8, 0, Vfx.INK_MONO);
            case JACK -> new Stage(0xFF0A080A, 0xFF5A4A50, 0xFF8A8088, 0, Vfx.INK_BLOOD);
            case PALE_RIDER -> new Stage(0xFF0A0E08, 0xFF708060, 0xFFA8B890, 0, Vfx.INK_MONO);
            case PRELATI -> new Stage(0xFF140820, 0xFF8F4AB0, 0xFFECA8D4, 0, Vfx.INK_VIOLET);
            case HASSAN_TRUE -> new Stage(0xFF0C0614, 0xFF5A3A80, 0xFFB98AE8, 0, Vfx.INK_VIOLET);
            case HUMBABA -> new Stage(0xFF061006, 0xFF4A7A40, 0xFFC6D59B, 0, Vfx.INK_MONO);
            case WATCHER -> new Stage(0xFF0E0E12, 0xFF8A8A92, 0xFFEBDDB2, 0, Vfx.INK_MONO);
            case ARTORIA_ALTER -> new Stage(0xFF080206, 0xFF6A1030, 0xFF300818, 0, Vfx.INK_CRIMSON);
            case LANCELOT_BERSERKER -> new Stage(0xFF0A060C, 0xFF5A3A6A, 0xFFC792CF, 0, Vfx.INK_VIOLET);
            case DIARMUID -> new Stage(0xFF140608, 0xFFC03040, 0xFFFFD86B, 0, Vfx.INK_CRIMSON);
            case ISKANDAR -> new Stage(0xFF2A6AC8, 0xFFF0D8A0, 0xFFFFFFFF, 9, Vfx.INK_GOLD);
            case GILLES -> new Stage(0xFF0C0610, 0xFF4A2A5A, 0xFF7AA070, 0, Vfx.INK_VIOLET);
            case KIREI_ASSASSIN -> new Stage(0xFF100E0C, 0xFF8A7A5A, 0xFFE8C776, 0, Vfx.INK_MONO);
            case LANCELOT_SABER -> new Stage(0xFF061026, 0xFF5A86D0, 0xFFE3E9FF, 0, Vfx.INK_CYAN);
            case EMIYA_ASSASSIN -> new Stage(0xFF0C0606, 0xFF6A2A2A, 0xFFFFCB91, 0, Vfx.INK_MONO);
            case SAKURA_ALTER -> new Stage(0xFF050205, 0xFF4A1028, 0xFF9C5478, 0, Vfx.INK_BLOOD);
            case TAIGA -> new Stage(0xFF2A1A08, 0xFFE0A050, 0xFFF5D196, 6, Vfx.INK_MONO);
            case ZOUKEN -> new Stage(0xFF080706, 0xFF4A4038, 0xFFB3A58B, 0, Vfx.INK_MONO);
            case SHINJI -> new Stage(0xFF0A0E18, 0xFF4A5A7A, 0xFFE2E4D8, 0, Vfx.INK_MONO);
            case NERO -> new Stage(0xFF2A0610, 0xFFE0A040, 0xFFD74852, 0, Vfx.INK_CRIMSON);
            case TAMAMO -> new Stage(0xFF2A1030, 0xFFFFA0B0, 0xFFFFD878, 7, Vfx.INK_MONO);
            case ALTERA -> new Stage(0xFF02040E, 0xFF3AB0E0, 0xFFFFAF9A, 0, Vfx.INK_CYAN);
            case GAWAIN -> new Stage(0xFF2A4A8A, 0xFFFFC060, 0xFFFFEDB4, 15, Vfx.INK_GOLD);
            case ROBIN_HOOD -> new Stage(0xFF061008, 0xFF4A8A40, 0xFFD1E49B, 0, Vfx.INK_MONO);
            case MORDRED -> new Stage(0xFF120406, 0xFFC02030, 0xFFFFB5A9, 0, Vfx.INK_CRIMSON);
            case JEANNE -> new Stage(0xFF4A70B0, 0xFFFFF0D0, 0xFFFFE4A0, 10, Vfx.INK_GOLD);
            case SIEGFRIED -> new Stage(0xFF061418, 0xFF50B0C0, 0xFFFFD5A4, 0, Vfx.INK_CYAN);
            case KARNA -> new Stage(0xFF2A0614, 0xFFFF6A3A, 0xFFFF9A60, 16, Vfx.INK_GOLD);
            case VLAD_APOCRYPHA -> new Stage(0xFF0A0306, 0xFF8A1A2A, 0xFFD16B70, 0, Vfx.INK_BLOOD);
            case ACHILLES -> new Stage(0xFF0A2A3A, 0xFF7AD0C0, 0xFFFFD67F, 8, Vfx.INK_GOLD);
            case ASTOLFO -> new Stage(0xFF3A2A6A, 0xFFFFB0D0, 0xFFBBE8FA, 0, Vfx.INK_MONO);
            case FRAN -> new Stage(0xFF060C06, 0xFF8AE060, 0xFFE7FFBD, 0, Vfx.INK_CYAN);
            case SEMIRAMIS -> new Stage(0xFF100618, 0xFF6A3A90, 0xFF8AC070, 0, Vfx.INK_VIOLET);
            case MASH -> new Stage(0xFF3A6AC0, 0xFFE0ECFF, 0xFFFFE4A5, 9, Vfx.INK_MONO);
            case ORION -> new Stage(0xFF060A20, 0xFF8AA0E0, 0xFFFFD79B, 0, Vfx.INK_MONO);
            case ARCUEID -> new Stage(0xFF0A0610, 0xFFB02030, 0xFFFFB874, 0, Vfx.INK_CRIMSON);
            case SHIKI_TOHNO -> new Stage(0xFF04060E, 0xFF3A4E8A, 0xFFE0777E, 0, Vfx.INK_MONO);
            case SHIKI_RYOUGI -> new Stage(0xFF060A14, 0xFF5A7AB0, 0xFFF1E8E3, 0, Vfx.INK_MONO);
            case AOKO -> new Stage(0xFF020618, 0xFF2A6AE0, 0xFFC0F4FF, 0, Vfx.INK_CYAN);
            case CIEL -> new Stage(0xFF0A1020, 0xFF8AA8C8, 0xFFEAE4C9, 0, Vfx.INK_MONO);
            case ALICE_KUONJI -> new Stage(0xFF061008, 0xFF4A7A5A, 0xFFE7D695, 0, Vfx.INK_MONO);
            case TOUKO_AOZAKI -> new Stage(0xFF140806, 0xFFD0794E, 0xFFF4C774, 0, Vfx.INK_MONO);
            case SOUJUUROU -> new Stage(0xFF0A0C0E, 0xFF6A7A88, 0xFFE7D8AF, 0, Vfx.INK_MONO);
            case ARAYA_SOUREN -> new Stage(0xFF0C0B08, 0xFF7A7660, 0xFFD5AE6E, 0, Vfx.INK_MONO);
            case TSUBAKI -> new Stage(0xFF120A14, 0xFFB99BC0, 0xFFF0C8D5, 0, Vfx.INK_MONO);
            case ZELRETCH -> new Stage(0xFF0A0614, 0xFF8A4AB0, 0xFFB4F1EE, 0, Vfx.INK_VIOLET);
            case LORD_LOGRES -> new Stage(0xFF1A2A5A, 0xFFFFD870, 0xFFFFF8D6, 12, Vfx.INK_GOLD);
            case KAWAKAMI_GENSAI -> new Stage(0xFF02081A, 0xFF3A9AE0, 0xFFF1FCFF, 0, Vfx.INK_CYAN);
            case LILITH -> new Stage(0xFF080208, 0xFF5A1038, 0xFFE56AA2, 0, Vfx.INK_CRIMSON);
            case METATRON_JEANNE -> new Stage(0xFF120E08, 0xFF8A6A2A, 0xFFD8B870, 0, Vfx.INK_GOLD);
            case U_OLGA_MARIE -> new Stage(0xFF02020A, 0xFF3A2A8A, 0xFFFF8A4C, 0, Vfx.INK_VIOLET);
            case NEMO_NOAH -> new Stage(0xFF0A1626, 0xFF4A7AA8, 0xFFDDE8F2, 0, Vfx.INK_CYAN);
            case OBERON -> new Stage(0xFF000004, 0xFF1A1E48, 0xFF8FA8FF, 0, Vfx.INK_MONO);
            case CASTORIA -> new Stage(0xFF2A4A8A, 0xFFFFE6A0, 0xFFFFFFFF, 10, Vfx.INK_GOLD);
            case MORGAN -> new Stage(0xFF04040E, 0xFF3A4A8A, 0xFFC9D6FF, 0, Vfx.INK_CYAN);
            case SCATHACH -> new Stage(0xFF02020E, 0xFF3A9AE0, 0xFFF1FCFF, 0, Vfx.INK_CYAN);
            case MERLIN -> new Stage(0xFF120E08, 0xFF8A6A2A, 0xFFD8B870, 0, Vfx.INK_GOLD);
            case ARTORIA_LANCER -> new Stage(0xFF02040E, 0xFF3AB0E0, 0xFFFFAF9A, 0, Vfx.INK_CYAN);
            case AMAKUSA -> new Stage(0xFF4A70B0, 0xFFFFF0D0, 0xFFFFE4A0, 10, Vfx.INK_GOLD);
            case SHAKESPEARE -> new Stage(0xFF140806, 0xFFD0794E, 0xFFF4C774, 0, Vfx.INK_MONO);
            case ATALANTA -> new Stage(0xFF0A2A3A, 0xFF7AD0C0, 0xFFFFD67F, 8, Vfx.INK_GOLD);
            case CHIRON -> new Stage(0xFF0A2A3A, 0xFF7AD0C0, 0xFFFFD67F, 8, Vfx.INK_GOLD);
            case SPARTACUS -> new Stage(0xFF08020A, 0xFF5A1038, 0xFFE56AA2, 0, Vfx.INK_CRIMSON);
            case KAMA -> new Stage(0xFF0A0610, 0xFFB02030, 0xFFFFB874, 0, Vfx.INK_CRIMSON);
            case KIARA -> new Stage(0xFF080208, 0xFF5A1038, 0xFFE56AA2, 0, Vfx.INK_CRIMSON);
            default -> {
                Appearance a = appearance(type);
                yield new Stage(0xFF08080C, a.primary(), a.accent(), 0, Vfx.INK_MONO);
            }
        };
    }

    /** Server tick at which each servant's current Noble Phantasm began, and whether its impact has been staged. */
    private static final Map<ServantEntity, int[]> NP_RUNS = new WeakHashMap<>();

    /** Sky, release and impact staging every Noble Phantasm gets on top of its own effects. */
    private static void stageNp(ServantEntity actor, ServantAction action, int tick, boolean release) {
        Stage stage = stage(actor.servantType());
        Level level = actor.level();
        if (tick == 0) {
            NP_RUNS.put(actor, new int[]{actor.tickCount, 0});
            float azimuth = (float) Math.toDegrees(Math.atan2(-actor.forward().z, -actor.forward().x));
            Vfx.atmosphere(level, actor.position(), stage.zenith(), stage.horizon(), stage.cloud(), 0.62f, 0.6f,
                    stage.sun(), Math.round(azimuth), action.duration + 30);
            Vfx.fovPunch(level, actor.position(), -0.08f, 26);
            // the close-up gets out of the way before the phantasm lands, so the strike itself is always seen
            ServantAction.Clash clash = action.clash();
            int landing = clash != null ? clash.releaseTick() - 3 : action.duration / 3;
            Vfx.of(VfxKind.NP_CUT_IN, actor.position()).colors(stage.horizon(), stage.zenith()).follow(actor)
                    .life(Mth.clamp(landing, 16, 30)).range(96).send(level);
        }
        if (tick == 0) signatureOpening(actor, action, level);
        if (release) {
            Vec3 eye = actor.getEyePosition();
            Vfx.speedlines(level, eye, 1.1f, 0xFFFFFFFF, 18);
            Vfx.fovPunch(level, eye, -0.2f, 16);
            Vfx.lensStreak(level, eye.add(actor.forward().scale(1.2)), 14, stage.horizon(), 0xFFFFFFFF, 14);
            ServantAction.Clash clash = action.clash();
            signatureRelease(actor, level, clash == null ? 24 : Math.max(8, clash.reach()));
        }
    }

    /** Opening beats of the game's Noble Phantasm cut-ins for heroes that do not stage them themselves. */
    private static void signatureOpening(ServantEntity actor, ServantAction action, Level level) {
        switch (actor.servantType()) {
            // the banner raised under a column of heavenly light
            case JEANNE -> Vfx.of(VfxKind.SKY_PILLAR, actor.position()).a(2.4f).b(120).colors(0xFFFFE4A0, 0xFFFFFFFF)
                    .life(Math.min(action.duration, 60)).range(200).send(level);
            // the sword raised into a red lightning column before the swing
            case MORDRED -> Vfx.of(VfxKind.SKY_PILLAR, actor.position()).a(0.7f).b(60).colors(0xFFE02030, 0xFFFFB5A9)
                    .life(28).variant(1).follow(actor).range(160).send(level);
            // the sun gathered on the raised blade
            case GAWAIN -> Vfx.of(VfxKind.SUN_WHEEL, actor.position().add(0, 3.6, 0)).dir(new Vec3(0, 1, 0)).a(2.2f)
                    .colors(0xFFFFC453, 0xFFFF7A2A).life(28).follow(actor).range(140).send(level);
            // aurora rising off the blade before it is swung
            case SIEGFRIED -> Vfx.of(VfxKind.MOLTEN_FIELD, actor.position()).a(7).colors(0xFF2AA0B0, 0xFFB8FFF4)
                    .life(48).variant(1).range(120).send(level);
            // the black blade drinks the light around it
            case ARTORIA_ALTER -> Vfx.of(VfxKind.DEBRIS_LIFT, actor.position()).a(9).b(30).colors(0xFF100810, 0xFFB0103A)
                    .life(Math.min(action.duration, 80)).range(120).send(level);
            default -> {}
        }
    }

    /** Release beats of the game's Noble Phantasm cut-ins, aimed along the phantasm's own reach. */
    private static void signatureRelease(ServantEntity actor, Level level, float reach) {
        Vec3 from = actor.getEyePosition().add(0, -0.3, 0).add(actor.forward().scale(1.0));
        Vec3 path = actor.aimDir().scale(reach);
        switch (actor.servantType()) {
            case GAWAIN -> river(level, from, path, 3.2f, 0xFFFFB04A, 0xFFFFF0B0, 0);
            case MORDRED -> river(level, from, path, 2.8f, 0xFFE02030, 0xFFFFB5A9, 1);
            case SIEGFRIED -> river(level, from, path, 3.0f, 0xFF50D0D0, 0xFFFFD5A4, 0);
            case ARTORIA_ALTER -> river(level, from, path, 3.6f, 0xFFB0103A, 0xFF6A1030, 1);
            case LANCELOT_SABER -> river(level, from, path, 2.6f, 0xFF5A86D0, 0xFFE3E9FF, 0);
            case LORD_LOGRES -> river(level, from, path, 3.4f, 0xFFFFD870, 0xFFFFF8D6, 0);
            case MEDUSA -> rings(level, from, path, 0xFF9CC8FF, 0xFFFFFFFF);
            case CU_CHULAINN -> rings(level, from, path, 0xFFB0162A, 0xFFFFA0A8);
            case ENKIDU -> rings(level, from, path, 0xFFFFD86B, 0xFFC8FFB0);
            case DIARMUID -> rings(level, from, path, 0xFFD83445, 0xFFFFDB63);
            default -> {}
        }
    }

    private static void river(Level level, Vec3 from, Vec3 path, float width, int color, int trail, int variant) {
        Vfx.of(VfxKind.TORRENT, from).dir(path).a(width).colors(color, trail).life(28).variant(variant).range(192).send(level);
        Vfx.of(VfxKind.MACH_RINGS, from).dir(path.scale(0.5)).a(width * 1.6f).b(6).colors(color, 0xFFFFFFFF).life(22).range(160).send(level);
    }

    private static void rings(Level level, Vec3 from, Vec3 path, int color, int core) {
        Vfx.of(VfxKind.MACH_RINGS, from).dir(path).a(2.6f).b(7).colors(color, core).life(20).range(140).send(level);
    }

    static void windup(ServantEntity actor, ServantAction action, int tick) {
        boolean charged = action.name.startsWith("np");
        boolean skill = action.name.startsWith("skill");
        if (!charged && !skill) return;
        ServantAction.Clash clash = action.clash();
        boolean release = clash != null && tick == clash.releaseTick();
        if (charged) NpChoreography.tick(actor, action, tick);
        if (charged && (tick == 0 || release)) stageNp(actor, action, tick, release);
        if (tick != 0 && !release) return;
        ServantType type = actor.servantType();
        Appearance appearance = appearance(type);
        int style = appearance.style();
        Vec3 center = actor.position().add(0, 0.09, 0);
        float size = (charged ? 2.15f : 1.1f) + actor.getBbWidth() * 0.35f;
        if (release) {
            size *= 1.7f;
            center = center.add(actor.forward().scale(0.85));
        }
        int lifetime = release ? 19 : charged ? 25 : 15;
        if (release) {
            actor.sound(GWSounds.WIND_BURST, 0.42f, 0.82f);
        } else if (charged) {
            switch (style) {
                case 0 -> actor.sound(GWSounds.CHIME_ECHO, 0.36f, 1.25f);
                case 1 -> actor.sound(GWSounds.SHING, 0.28f, 0.9f);
                case 2 -> actor.sound(GWSounds.HEARTBEAT, 0.34f, 0.92f);
                default -> actor.sound(GWSounds.WHOOSH, 0.29f, 0.82f);
            }
        }
        Vfx.of(VfxKind.COMBAT_SURGE, center).dir(actor.forward()).a(size)
                .b(release ? 2 : charged ? 1 : 0.55f).colors(appearance.primary(), appearance.accent())
                .life(lifetime).variant(style).range(charged ? 86 : 42).send(actor.level());
    }

    static void impact(ServantEntity actor, LivingEntity target, ServantAction action) {
        boolean charged = action.name.startsWith("np");
        boolean skill = action.name.startsWith("skill");
        ServantType type = actor.servantType();
        Appearance appearance = appearance(type);
        Vec3 at = target.getBoundingBox().getCenter();
        Vec3 approach = at.subtract(actor.getEyePosition());
        float size = charged ? 2.1f : skill ? 1.12f : 0.67f;
        Vfx.of(VfxKind.COMBAT_SURGE, at).dir(approach).a(size + 0.22f * target.getBbWidth())
                .b(charged ? 2.3f : 1).colors(appearance.primary(), appearance.accent())
                .life(charged ? 15 : 9).variant(4).range(charged ? 76 : 35).send(actor.level());
        if (!charged) return;
        int[] run = NP_RUNS.get(actor);
        if (run == null || run[1] != 0 || actor.tickCount - run[0] > action.duration + 5) return;
        run[1] = 1;
        Stage stage = stage(type);
        Level level = actor.level();
        Vfx.impactFrame(level, at, stage.ink(), 6);
        Vfx.speedlines(level, at, 0.9f, 0xFFFFFFFF, 12);
        Vfx.fovPunch(level, at, 0.14f, 12);
        Scar scar = scar(type);
        if (scar.radius() > 0 && level instanceof net.minecraft.server.level.ServerLevel sl) {
            Terrain.crater(sl, actor, Terrain.surface(sl, target.position()), scar.radius(), scar.theme());
        }
    }

    /** How big a crater each Noble Phantasm leaves where it first lands, and what the rim turns into. */
    record Scar(double radius, Terrain.Theme theme) {}

    static Scar scar(ServantType type) {
        return switch (type) {
            case GILGAMESH -> new Scar(9, Terrain.Theme.SHADOW);
            case U_OLGA_MARIE -> new Scar(9, Terrain.Theme.MOLTEN);
            case MORGAN -> new Scar(8, Terrain.Theme.FROST);
            case METATRON_JEANNE -> new Scar(7.5, Terrain.Theme.GLASS);
            case NEMO_NOAH, OBERON -> new Scar(6, Terrain.Theme.RUBBLE);
            case LILITH -> new Scar(4, Terrain.Theme.SHADOW);
            case KARNA -> new Scar(8.5, Terrain.Theme.MOLTEN);
            case ARTHUR, LORD_LOGRES -> new Scar(7, Terrain.Theme.GLASS);
            case ARTORIA_ALTER, ANGRA_MAINYU, SAKURA_ALTER -> new Scar(7, Terrain.Theme.SHADOW);
            case GAWAIN, SIEGFRIED, RICHARD, TOUKO_AOZAKI -> new Scar(6.5, Terrain.Theme.MOLTEN);
            case ENKIDU, ISKANDAR, ALTERA, ALCIDES, MEDUSA, MORDRED, ARCUEID, HUMBABA -> new Scar(6.5, Terrain.Theme.RUBBLE);
            case AOKO -> new Scar(7.5, Terrain.Theme.GLASS);
            case ORION, CIEL -> new Scar(5, Terrain.Theme.FROST);
            case HERACLES, LANCELOT_SABER, LANCELOT_BERSERKER, ACHILLES, ASTOLFO, FRAN, VLAD_APOCRYPHA,
                 SEMIRAMIS, HIPPOLYTA, ZELRETCH, ARAYA_SOUREN, PALE_RIDER -> new Scar(5, Terrain.Theme.RUBBLE);
            case GILLES, PRELATI, ZOUKEN, ALICE_KUONJI, MEDEA -> new Scar(4.5, Terrain.Theme.SHADOW);
            case CU_CHULAINN, DIARMUID, EMIYA, EMIYA_ASSASSIN, ROBIN_HOOD, NERO, DUMAS, TAIGA, SHINJI,
                 SOUJUUROU, WATCHER, KIREI_ASSASSIN -> new Scar(3.5, Terrain.Theme.RUBBLE);
            // assassins' precise kills, support and healing phantasms leave the ground alone
            case SCATHACH, MERLIN, ARTORIA_LANCER, AMAKUSA, ATALANTA, CHIRON -> new Scar(0, Terrain.Theme.RUBBLE);
            case SHAKESPEARE, SPARTACUS, KAMA, KIARA -> new Scar(0, Terrain.Theme.RUBBLE);
            default -> new Scar(0, Terrain.Theme.RUBBLE);
        };
    }
}
