package com.grailwar.entity.servant;

import com.grailwar.core.ServantType;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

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
        };
    }

    static void windup(ServantEntity actor, ServantAction action, int tick) {
        boolean charged = action.name.startsWith("np");
        boolean skill = action.name.startsWith("skill");
        if (!charged && !skill) return;
        ServantAction.Clash clash = action.clash();
        boolean release = clash != null && tick == clash.releaseTick();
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
    }
}
