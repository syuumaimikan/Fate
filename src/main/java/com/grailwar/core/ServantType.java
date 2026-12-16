package com.grailwar.core;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.registry.GWEntities;
import com.grailwar.registry.GWItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

import javax.annotation.Nullable;
import java.util.function.Supplier;

/**
 * Every summonable Heroic Spirit. Stats are the contracted base values; rogue servants get
 * {@link com.grailwar.GWConfig#ROGUE_HEALTH_MULTIPLIER} more health.
 * Parameter ranks: STR, END, AGI, MANA, LUCK, NP.
 */
public enum ServantType {
    // ---- Fate/stay night
    ARTHUR("arthur", ServantClass.SABER, () -> GWEntities.ARTHUR.get(), () -> GWItems.CATALYST_ARTHUR.get(),
            0xFFF4D36B, 0xFF3F6FD8, 190, 15, 12, 0.32, "B", "B", "B", "A", "B", "A++"),
    EMIYA("emiya", ServantClass.ARCHER, () -> GWEntities.EMIYA.get(), () -> GWItems.CATALYST_EMIYA.get(),
            0xFFE0B030, 0xFFC0392B, 155, 9, 8, 0.33, "D", "C", "C", "B", "E", "E~A++"),
    CU_CHULAINN("cu_chulainn", ServantClass.LANCER, () -> GWEntities.CU_CHULAINN.get(), () -> GWItems.CATALYST_CU.get(),
            0xFFE03A3A, 0xFF2B5FD9, 160, 12, 8, 0.38, "B", "C", "A", "C", "E", "B"),
    MEDUSA("medusa", ServantClass.RIDER, () -> GWEntities.MEDUSA.get(), () -> GWItems.CATALYST_MEDUSA.get(),
            0xFFB07CFF, 0xFF4A1E6E, 150, 10, 7, 0.37, "B", "D", "A", "B", "E", "A+"),
    MEDEA("medea", ServantClass.CASTER, () -> GWEntities.MEDEA.get(), () -> GWItems.CATALYST_MEDEA.get(),
            0xFFC58CFF, 0xFF3B2470, 130, 5, 5, 0.30, "E", "D", "C", "A+", "B", "C"),
    KOJIRO("kojiro", ServantClass.ASSASSIN, () -> GWEntities.KOJIRO.get(), () -> GWItems.CATALYST_KOJIRO.get(),
            0xFFDCE6FF, 0xFF3C4A7A, 145, 13, 6, 0.36, "C", "E", "A+", "E", "A", "-"),
    HASSAN("hassan", ServantClass.ASSASSIN, () -> GWEntities.HASSAN.get(), () -> GWItems.CATALYST_HASSAN.get(),
            0xFF6A7BA0, 0xFFE8E8F0, 140, 11, 7, 0.38, "B", "C", "A", "C", "E", "C"),
    HERACLES("heracles", ServantClass.BERSERKER, () -> GWEntities.HERACLES.get(), () -> GWItems.CATALYST_HERACLES.get(),
            0xFFFF3B2F, 0xFF2A1A12, 320, 22, 16, 0.30, "A+", "A", "A", "A", "B", "A"),
    GILGAMESH("gilgamesh", ServantClass.ARCHER, () -> GWEntities.GILGAMESH.get(), () -> GWItems.CATALYST_GIL.get(),
            0xFFFFD34D, 0xFFB01E1E, 175, 11, 14, 0.31, "B", "B", "B", "A", "A", "EX"),
    ANGRA_MAINYU("angra_mainyu", ServantClass.AVENGER, () -> GWEntities.ANGRA_MAINYU.get(), () -> GWItems.CATALYST_ANGRA_MAINYU.get(),
            0xFF2A2A2A, 0xFF8B0000, 120, 6, 12, 0.35, "E", "E", "A", "E", "E+", "C-"),
    // ---- Fate/strange Fake (False War)
    ENKIDU("enkidu", ServantClass.LANCER, () -> GWEntities.ENKIDU.get(), () -> GWItems.CATALYST_ENKIDU.get(),
            0xFFFFC848, 0xFF40D8A0, 175, 13, 9, 0.37, "A", "B", "A+", "A", "C", "A+"),
    RICHARD("richard", ServantClass.SABER, () -> GWEntities.RICHARD.get(), () -> GWItems.CATALYST_RICHARD.get(),
            0xFFFFC23A, 0xFFC81E28, 200, 15, 14, 0.32, "B", "C", "A", "C", "B", "A+"),
    ALCIDES("alcides", ServantClass.ARCHER, () -> GWEntities.ALCIDES.get(), () -> GWItems.CATALYST_ALCIDES.get(),
            0xFFB050FF, 0xFF2A0A3A, 230, 16, 12, 0.31, "A", "B", "A", "A", "B", "A++"),
    HIPPOLYTA("hippolyta", ServantClass.RIDER, () -> GWEntities.HIPPOLYTA.get(), () -> GWItems.CATALYST_HIPPOLYTA.get(),
            0xFFFF3828, 0xFFFFC040, 185, 14, 11, 0.36, "A", "B", "A", "B", "C", "A"),
    DUMAS("dumas", ServantClass.CASTER, () -> GWEntities.DUMAS.get(), () -> GWItems.CATALYST_DUMAS.get(),
            0xFFE0B048, 0xFF3A6AFF, 160, 12, 7, 0.30, "E", "E", "D", "C", "A", "C"),
    ASSASSIN_ALAMUT("assassin_alamut", ServantClass.ASSASSIN, () -> GWEntities.ASSASSIN_ALAMUT.get(), () -> GWItems.CATALYST_ASSASSIN_ALAMUT.get(),
            0xFFE0A830, 0xFFF4EEDC, 150, 13, 6, 0.40, "C", "D", "A", "C", "D", "B"),
    JACK("jack", ServantClass.BERSERKER, () -> GWEntities.JACK.get(), () -> GWItems.CATALYST_JACK.get(),
            0xFFD01828, 0xFF1A1820, 175, 15, 8, 0.40, "C", "D", "B", "C", "E", "C"),
    PALE_RIDER("pale_rider", ServantClass.RIDER, () -> GWEntities.PALE_RIDER.get(), () -> GWItems.CATALYST_PALE_RIDER.get(),
            0xFFA8FFB8, 0xFF1A2418, 260, 15, 12, 0.36, "E", "C", "D", "A+", "E", "EX"),
    // ---- Fate/strange Fake (True War)
    PRELATI("prelati", ServantClass.CASTER, () -> GWEntities.PRELATI.get(), () -> GWItems.CATALYST_PRELATI.get(),
            0xFF8E44AD, 0xFFB57BFF, 140, 9, 6, 0.30, "E", "E", "D", "A", "B", "A+"),
    HASSAN_TRUE("hassan_true", ServantClass.ASSASSIN, () -> GWEntities.HASSAN_TRUE.get(), () -> GWItems.CATALYST_HASSAN_TRUE.get(),
            0xFF6A7BA0, 0xFFE8E8F0, 135, 10, 7, 0.38, "C", "D", "A+", "C", "D", "B+"),
    HUMBABA("humbaba", ServantClass.BERSERKER, () -> GWEntities.HUMBABA.get(), () -> GWItems.CATALYST_HUMBABA.get(),
            0xFF8B4513, 0xFF2A2A2A, 350, 24, 14, 0.28, "A++", "A++", "B", "A", "E", "A+"),
    WATCHER("watcher", ServantClass.ASSASSIN, () -> GWEntities.WATCHER.get(), () -> GWItems.CATALYST_WATCHER.get(),
            0xFF808080, 0xFFFFFFFF, 100, 5, 5, 0.25, "E", "E", "E", "E", "E", "EX"),
    // ---- Fate/Zero
    ARTORIA_ALTER("artoria_alter", ServantClass.SABER, () -> GWEntities.ARTORIA_ALTER.get(), () -> GWItems.CATALYST_ARTORIA_ALTER.get(),
            0xFF3B1A4A, 0xFF8B0000, 210, 18, 14, 0.30, "B", "A", "B", "A", "C", "A++"),
    LANCELOT_BERSERKER("lancelot_berserker", ServantClass.BERSERKER, () -> GWEntities.LANCELOT_BERSERKER.get(), () -> GWItems.CATALYST_LANCELOT_BERSERKER.get(),
            0xFF1A1A2E, 0xFF4A1A4A, 250, 18, 15, 0.34, "A", "B", "A", "C", "E", "A++"),
    DIARMUID("diarmuid", ServantClass.LANCER, () -> GWEntities.DIARMUID.get(), () -> GWItems.CATALYST_DIARMUID.get(),
            0xFFE04848, 0xFF4AD8D8, 170, 14, 9, 0.38, "B", "C", "A", "C", "D", "B+"),
    ISKANDAR("iskandar", ServantClass.RIDER, () -> GWEntities.ISKANDAR.get(), () -> GWItems.CATALYST_ISKANDAR.get(),
            0xFFFFC848, 0xFFC03020, 280, 20, 16, 0.31, "A+", "B", "A", "B", "A", "EX"),
    GILLES("gilles", ServantClass.CASTER, () -> GWEntities.GILLES.get(), () -> GWItems.CATALYST_GILLES.get(),
            0xFF2A0A3A, 0xFF6A0A1A, 140, 8, 6, 0.28, "C", "D", "C", "A", "D", "A+"),
    KIREI_ASSASSIN("kirei_assassin", ServantClass.ASSASSIN, () -> GWEntities.KIREI_ASSASSIN.get(), () -> GWItems.CATALYST_KIREI_ASSASSIN.get(),
            0xFF1A1A1A, 0xFF8B0000, 155, 12, 10, 0.36, "B", "C", "B", "D", "C", "B"),
    // ---- Fate/Zero (Additional)
    LANCELOT_SABER("lancelot_saber", ServantClass.SABER, () -> GWEntities.LANCELOT_SABER.get(), () -> GWItems.CATALYST_LANCELOT_SABER.get(),
            0xFFE8D8C0, 0xFF2E4D9E, 200, 16, 13, 0.32, "A", "B", "A", "B", "C", "A++"),
    EMIYA_ASSASSIN("emiya_assassin", ServantClass.ASSASSIN, () -> GWEntities.EMIYA_ASSASSIN.get(), () -> GWItems.CATALYST_EMIYA_ASSASSIN.get(),
            0xFF2A1A2A, 0xFFE03030, 150, 11, 12, 0.37, "C", "C", "A", "B", "B", "A"),
    // ---- Fate/stay night (Additional - Heaven's Feel & Side Characters)
    SAKURA_ALTER("sakura_alter", ServantClass.BERSERKER, () -> GWEntities.SAKURA_ALTER.get(), () -> GWItems.CATALYST_SAKURA_ALTER.get(),
            0xFF8B008B, 0xFF4A004A, 200, 18, 12, 0.35, "A", "B", "C", "EX", "A", "EX"),
    TAIGA("taiga", ServantClass.LANCER, () -> GWEntities.TAIGA.get(), () -> GWItems.CATALYST_TAIGA.get(),
            0xFFFF8C00, 0xFFFFD700, 120, 8, 6, 0.30, "E", "D", "B", "D", "C", "C"),
    ZOUKEN("zouken", ServantClass.CASTER, () -> GWEntities.ZOUKEN.get(), () -> GWItems.CATALYST_ZOUKEN.get(),
            0xFF2A0A1A, 0xFF8B0000, 100, 6, 4, 0.20, "E", "E", "E", "A", "C", "B"),
    SHINJI("shinji", ServantClass.ASSASSIN, () -> GWEntities.SHINJI.get(), () -> GWItems.CATALYST_SHINJI.get(),
            0xFF8B4513, 0xFF4A2A1A, 90, 5, 8, 0.32, "E", "E", "C", "E", "B", "D"),
    // ---- Fate/Extra
    NERO("nero", ServantClass.SABER, () -> GWEntities.NERO.get(), () -> GWItems.CATALYST_NERO.get(),
            0xFFFFD700, 0xFFFF6B6B, 170, 12, 10, 0.33, "B", "C", "B", "A", "B", "A++"),
    TAMAMO("tamamo", ServantClass.CASTER, () -> GWEntities.TAMAMO.get(), () -> GWItems.CATALYST_TAMAMO.get(),
            0xFFFFE4B5, 0xFFFF8C00, 140, 8, 9, 0.32, "E", "D", "C", "EX", "A", "A+"),
    ALTERA("altera", ServantClass.SABER, () -> GWEntities.ALTERA.get(), () -> GWItems.CATALYST_ALTERA.get(),
            0xFF4682B4, 0xFFFFD700, 220, 16, 12, 0.31, "A", "A", "B", "A", "B", "EX"),
    GAWAIN("gawain", ServantClass.SABER, () -> GWEntities.GAWAIN.get(), () -> GWItems.CATALYST_GAWAIN.get(),
            0xFF8B0000, 0xFFFFD700, 210, 15, 11, 0.30, "A", "B", "C", "B", "C", "A+"),
    ROBIN_HOOD("robin_hood", ServantClass.ARCHER, () -> GWEntities.ROBIN_HOOD.get(), () -> GWItems.CATALYST_ROBIN_HOOD.get(),
            0xFF2E8B57, 0xFF8FBC8F, 145, 9, 12, 0.35, "D", "C", "B", "C", "B", "B+"),
    // ---- Fate/Apocrypha
    MORDRED("mordred", ServantClass.SABER, () -> GWEntities.MORDRED.get(), () -> GWItems.CATALYST_MORDRED.get(),
            0xFFDC143C, 0xFFFFD700, 190, 14, 12, 0.34, "A", "B", "B", "B", "C", "A++"),
    JEANNE("jeanne", ServantClass.RULER, () -> GWEntities.JEANNE.get(), () -> GWItems.CATALYST_JEANNE.get(),
            0xFFFFF8DC, 0xFFFFD700, 180, 11, 10, 0.30, "B", "A", "C", "A", "A", "EX"),
    SIEGFRIED("siegfried", ServantClass.SABER, () -> GWEntities.SIEGFRIED.get(), () -> GWItems.CATALYST_SIEGFRIED.get(),
            0xFF1E90FF, 0xFFFFD700, 230, 17, 14, 0.32, "B", "A", "B", "C", "D", "A+"),
    KARNA("karna", ServantClass.LANCER, () -> GWEntities.KARNA.get(), () -> GWItems.CATALYST_KARNA.get(),
            0xFFFF8C00, 0xFFFFD700, 200, 15, 13, 0.33, "B", "EX", "B", "B", "D", "EX"),
    VLAD_APOCRYPHA("vlad_apocrypha", ServantClass.LANCER, () -> GWEntities.VLAD_APOCRYPHA.get(), () -> GWItems.CATALYST_VLAD_APOCRYPHA.get(),
            0xFF8B0000, 0xFF000000, 220, 16, 12, 0.31, "A", "B", "A", "A", "C", "A+"),
    ACHILLES("achilles", ServantClass.RIDER, () -> GWEntities.ACHILLES.get(), () -> GWItems.CATALYST_ACHILLES.get(),
            0xFF4169E1, 0xFFFFD700, 190, 14, 15, 0.36, "A", "B", "A", "C", "C", "A++"),
    ASTOLFO("astolfo", ServantClass.RIDER, () -> GWEntities.ASTOLFO.get(), () -> GWItems.CATALYST_ASTOLFO.get(),
            0xFFFFB6C1, 0xFFFFFFFF, 150, 10, 12, 0.38, "D", "C", "A", "C", "B", "B"),
    FRAN("fran", ServantClass.BERSERKER, () -> GWEntities.FRAN.get(), () -> GWItems.CATALYST_FRAN.get(),
            0xFF8B0000, 0xFFFF6B6B, 170, 13, 10, 0.35, "C", "B", "B", "B", "A", "A+"),
    SEMIRAMIS("semiramis", ServantClass.ASSASSIN, () -> GWEntities.SEMIRAMIS.get(), () -> GWItems.CATALYST_SEMIRAMIS.get(),
            0xFF800080, 0xFFFFD700, 160, 11, 10, 0.30, "E", "D", "B", "A+", "C", "EX"),
    // ---- Fate/Grand Order
    MASH("mash", ServantClass.SHIELDER, () -> GWEntities.MASH.get(), () -> GWItems.CATALYST_MASH.get(),
            0xFF4682B4, 0xFFFFFFFF, 160, 10, 8, 0.30, "C", "B", "B", "B", "A", "A++"),
    ORION("orion", ServantClass.ARCHER, () -> GWEntities.ORION.get(), () -> GWItems.CATALYST_ORION.get(),
            0xFF8B4513, 0xFFFFD700, 180, 13, 11, 0.32, "B", "C", "A", "C", "B", "A+"),
    // ---- Tsukihime / Kara no Kyoukai / Mahoyo
    ARCUEID("arcueid", ServantClass.BERSERKER, () -> GWEntities.ARCUEID.get(), () -> GWItems.CATALYST_ARCUEID.get(),
            0xFFB22222, 0xFFFFD700, 250, 20, 15, 0.35, "A", "B", "A", "EX", "A", "EX"),
    SHIKI_TOHNO("shiki_tohno", ServantClass.ASSASSIN, () -> GWEntities.SHIKI_TOHNO.get(), () -> GWItems.CATALYST_SHIKI_TOHNO.get(),
            0xFF2A2A2A, 0xFF8B0000, 130, 10, 14, 0.38, "E", "E", "A", "E", "B", "A"),
    SHIKI_RYOUGI("shiki_ryougi", ServantClass.ASSASSIN, () -> GWEntities.SHIKI_RYOUGI.get(), () -> GWItems.CATALYST_SHIKI_RYOUGI.get(),
            0xFF1A1A1A, 0xFFFFFFFF, 140, 11, 13, 0.37, "E", "E", "A", "E", "B", "A+"),
    AOKO("aoko", ServantClass.CASTER, () -> GWEntities.AOKO.get(), () -> GWItems.CATALYST_AOKO.get(),
            0xFF0000FF, 0xFFFFD700, 150, 10, 9, 0.33, "E", "D", "C", "EX", "A", "EX"),
    CIEL("ciel", ServantClass.EXECUTOR, () -> GWEntities.CIEL.get(), () -> GWItems.CATALYST_CIEL.get(),
            0xFF8B0000, 0xFFFFFFFF, 140, 12, 10, 0.32, "C", "B", "B", "B", "A", "A"),
    // ---- Mahoyo / Tsukihime / KnK (Additional)
    ALICE_KUONJI("alice_kuonji", ServantClass.CASTER, () -> GWEntities.ALICE_KUONJI.get(), () -> GWItems.CATALYST_ALICE_KUONJI.get(),
            0xFFFF69B4, 0xFF8A2BE2, 140, 8, 7, 0.32, "E", "D", "C", "EX", "A", "EX"),
    TOUKO_AOZAKI("touko_aozaki", ServantClass.CASTER, () -> GWEntities.TOUKO_AOZAKI.get(), () -> GWItems.CATALYST_TOUKO_AOZAKI.get(),
            0xFF8B0000, 0xFFFFD700, 145, 10, 8, 0.30, "E", "E", "D", "EX", "A", "A+"),
    SOUJUUROU("soujuurou", ServantClass.ASSASSIN, () -> GWEntities.SOUJUUROU.get(), () -> GWItems.CATALYST_SOUJUUROU.get(),
            0xFF4169E1, 0xFF808080, 135, 12, 10, 0.38, "E", "E", "A", "E", "B", "A"),
    ARAYA_SOUREN("araya_souren", ServantClass.CASTER, () -> GWEntities.ARAYA_SOUREN.get(), () -> GWItems.CATALYST_ARAYA_SOUREN.get(),
            0xFF1A1A1A, 0xFFFFFFFF, 160, 14, 12, 0.33, "E", "E", "C", "EX", "A", "EX"),
    // ---- Fate/strange Fake (Additional)
    TSUBAKI("tsubaki", ServantClass.RULER, () -> GWEntities.TSUBAKI.get(), () -> GWItems.CATALYST_TSUBAKI.get(),
            0xFFFFB6C1, 0xFF9370DB, 150, 9, 8, 0.30, "E", "E", "D", "EX", "EX", "EX"),
    ZELRETCH("zelretch", ServantClass.CASTER, () -> GWEntities.ZELRETCH.get(), () -> GWItems.CATALYST_ZELRETCH.get(),
            0xFFFF00FF, 0xFF00BFFF, 180, 12, 11, 0.31, "E", "E", "C", "EX", "EX", "EX"),
    LORD_LOGRES("lord_logres", ServantClass.SABER, () -> GWEntities.LORD_LOGRES.get(), () -> GWItems.CATALYST_LORD_LOGRES.get(),
            0xFFFFD966, 0xFF5EB9FF, 205, 16, 12, 0.34, "B", "B", "A", "EX", "C", "A+++"),
    KAWAKAMI_GENSAI("kawakami_gensai", ServantClass.ASSASSIN, () -> GWEntities.KAWAKAMI_GENSAI.get(), () -> GWItems.CATALYST_KAWAKAMI_GENSAI.get(),
            0xFF6BCBFF, 0xFFCB3359, 145, 14, 7, 0.39, "C", "C", "A+", "C", "C", "-"),
    LILITH("lilith", ServantClass.BERSERKER, () -> GWEntities.LILITH.get(), () -> GWItems.CATALYST_LILITH.get(),
            0xFFE56AA2, 0xFF2A1F2E, 195, 15, 8, 0.38, "C", "D", "A", "B", "E", "B++"),
    METATRON_JEANNE("metatron_jeanne", ServantClass.RULER, () -> GWEntities.METATRON_JEANNE.get(), () -> GWItems.CATALYST_METATRON_JEANNE.get(),
            0xFFFFE08A, 0xFFFBF7EC, 235, 15, 14, 0.32, "B", "A", "B", "A+", "C", "EX"),
    U_OLGA_MARIE("u_olga_marie", ServantClass.UNBEAST, () -> GWEntities.U_OLGA_MARIE.get(), () -> GWItems.CATALYST_U_OLGA_MARIE.get(),
            0xFF9A7BFF, 0xFFFF8A4C, 290, 17, 13, 0.30, "A", "A", "C", "EX", "E", "EX"),
    NEMO_NOAH("nemo_noah", ServantClass.RIDER, () -> GWEntities.NEMO_NOAH.get(), () -> GWItems.CATALYST_NEMO_NOAH.get(),
            0xFF62C3FF, 0xFFE6C463, 210, 14, 11, 0.34, "B", "C", "C", "C", "A+", "A+"),
    OBERON("oberon", ServantClass.PRETENDER, () -> GWEntities.OBERON.get(), () -> GWItems.CATALYST_OBERON.get(),
            0xFFCFE6FF, 0xFF1B1E38, 185, 12, 9, 0.35, "D", "C", "A", "B", "A", "EX"),
    CASTORIA("castoria", ServantClass.CASTER, () -> GWEntities.CASTORIA.get(), () -> GWItems.CATALYST_CASTORIA.get(),
            0xFF64A8DC, 0xFFE8C45A, 175, 11, 9, 0.33, "C", "D", "B", "A", "B", "A"),
    MORGAN("morgan", ServantClass.BERSERKER, () -> GWEntities.MORGAN.get(), () -> GWItems.CATALYST_MORGAN.get(),
            0xFF8AA8E8, 0xFF121024, 245, 17, 12, 0.32, "B", "A", "C", "EX", "C", "EX"),
    // ---- Fate/Grand Order (Additional)
    SCATHACH("scathach", ServantClass.LANCER, () -> GWEntities.SCATHACH.get(), () -> GWItems.CATALYST_SCATHACH.get(),
            0xFF4A90D9, 0xFF1A1A2E, 180, 14, 13, 0.36, "B", "B", "A", "B", "A", "EX"),
    MERLIN("merlin", ServantClass.CASTER, () -> GWEntities.MERLIN.get(), () -> GWItems.CATALYST_MERLIN.get(),
            0xFFF0E68C, 0xFF1A1A2E, 140, 8, 12, 0.30, "E", "E", "C", "EX", "A+", "EX"),
    ARTORIA_LANCER("artoria_lancer", ServantClass.LANCER, () -> GWEntities.ARTORIA_LANCER.get(), () -> GWItems.CATALYST_ARTORIA_LANCER.get(),
            0xFF1E90FF, 0xFFFFD700, 220, 16, 14, 0.33, "B", "A", "A", "A", "B", "EX"),
    // ---- Fate/Apocrypha (Additional)
    AMAKUSA("amakusa", ServantClass.RULER, () -> GWEntities.AMAKUSA.get(), () -> GWItems.CATALYST_AMAKUSA.get(),
            0xFFFFF8DC, 0xFF4682B4, 170, 12, 11, 0.31, "C", "B", "B", "A", "A", "EX"),
    SHAKESPEARE("shakespeare", ServantClass.CASTER, () -> GWEntities.SHAKESPEARE.get(), () -> GWItems.CATALYST_SHAKESPEARE.get(),
            0xFF8B4513, 0xFF2A2A2A, 120, 6, 8, 0.28, "E", "E", "D", "A+", "A", "A+"),
    ATALANTA("atalanta", ServantClass.ARCHER, () -> GWEntities.ATALANTA.get(), () -> GWItems.CATALYST_ATALANTA.get(),
            0xFF2E8B57, 0xFFF0E68C, 155, 11, 12, 0.37, "D", "C", "A", "B", "B", "A"),
    CHIRON("chiron", ServantClass.ARCHER, () -> GWEntities.CHIRON.get(), () -> GWItems.CATALYST_CHIRON.get(),
            0xFF4A7C59, 0xFFFFD700, 170, 13, 10, 0.35, "C", "B", "A", "B", "A", "A+"),
    SPARTACUS("spartacus", ServantClass.BERSERKER, () -> GWEntities.SPARTACUS.get(), () -> GWItems.CATALYST_SPARTACUS.get(),
            0xFF8B0000, 0xFF1A1A1A, 280, 18, 16, 0.30, "A", "A", "A", "B", "E", "A+"),
    // ---- Fate/GO (Additional)
    KAMA("kama", ServantClass.ALTER_EGO, () -> GWEntities.KAMA.get(), () -> GWItems.CATALYST_KAMA.get(),
            0xFFFF69B4, 0xFF8A2BE2, 150, 10, 9, 0.34, "D", "C", "B", "A", "A", "EX"),
    KIARA("kiara", ServantClass.MOON_CANCER, () -> GWEntities.KIARA.get(), () -> GWItems.CATALYST_KIARA.get(),
            0xFF8A2BE2, 0xFFFF1493, 160, 9, 11, 0.32, "E", "C", "B", "EX", "A", "EX");

    public final String id;
    public final ServantClass servantClass;
    private final Supplier<EntityType<? extends ServantEntity>> entity;
    private final Supplier<Item> catalyst;
    /** Primary VFX color (ARGB). */
    public final int color;
    /** Secondary VFX color (ARGB). */
    public final int color2;
    public final float maxHealth;
    public final float attack;
    public final float armor;
    public final double speed;
    public final String[] ranks;

    ServantType(String id, ServantClass cls, Supplier<EntityType<? extends ServantEntity>> entity, Supplier<Item> catalyst,
                int color, int color2, float hp, float atk, float armor, double speed, String... ranks) {
        this.id = id;
        this.servantClass = cls;
        this.entity = entity;
        this.catalyst = catalyst;
        this.color = color;
        this.color2 = color2;
        this.maxHealth = hp;
        this.attack = atk;
        this.armor = armor;
        this.speed = speed;
        this.ranks = ranks;
    }

    public EntityType<? extends ServantEntity> entityType() {
        return entity.get();
    }

    public Item catalyst() {
        return catalyst.get();
    }

    /** Render scale of the model (built at human scale). */
    public float modelScale() {
        return switch (this) {
            case HERACLES -> 1.6f;
            case ALCIDES -> 1.15f;
            case PALE_RIDER -> 1.3f;
            case HUMBABA -> 2.0f;
            case WATCHER -> 1.2f;
            case ISKANDAR -> 1.5f;
            case GILLES -> 1.3f;
            case ARCUEID -> 1.5f;
            case ALTERA -> 1.4f;
            case SIEGFRIED -> 1.4f;
            case VLAD_APOCRYPHA -> 1.4f;
            case MORDRED -> 1.1f;
            case TSUBAKI -> 1.0f;
            case ZELRETCH -> 1.1f;
            case ARAYA_SOUREN -> 1.2f;
            case U_OLGA_MARIE -> 1.45f;
            case SCATHACH -> 1.2f;
            case MERLIN -> 1.0f;
            case ARTORIA_LANCER -> 1.4f;
            case AMAKUSA -> 1.1f;
            case SHAKESPEARE -> 1.0f;
            case ATALANTA -> 1.0f;
            case CHIRON -> 1.15f;
            case SPARTACUS -> 1.6f;
            case KAMA -> 1.0f;
            case KIARA -> 1.0f;
            default -> 1f;
        };
    }

    /** The six classes summoned by Snowfield's imitation ritual. */
    public boolean answersCounterfeitGrail() {
        return switch (this) {
            case GILGAMESH, ENKIDU, PALE_RIDER, DUMAS, ASSASSIN_ALAMUT, JACK -> true;
            default -> false;
        };
    }

    /** Whether this servant originates from Fate/stay night (vs strange Fake). */
    public boolean stayNight() {
        return switch (this) {
            case ARTHUR, EMIYA, CU_CHULAINN, MEDUSA, MEDEA, KOJIRO, HASSAN, HERACLES, GILGAMESH, ANGRA_MAINYU,
                 SAKURA_ALTER, TAIGA, ZOUKEN, SHINJI -> true;
            default -> false;
        };
    }

    /** Whether this servant originates from Fate/Extra. */
    public boolean fateExtra() {
        return switch (this) {
            case NERO, TAMAMO, ALTERA, GAWAIN, ROBIN_HOOD -> true;
            default -> false;
        };
    }

    /** Whether this servant originates from Fate/Apocrypha. */
    public boolean fateApocrypha() {
        return switch (this) {
            case MORDRED, JEANNE, SIEGFRIED, KARNA, VLAD_APOCRYPHA, ACHILLES, ASTOLFO, FRAN, SEMIRAMIS,
                 AMAKUSA, SHAKESPEARE, ATALANTA, CHIRON, SPARTACUS -> true;
            default -> false;
        };
    }

    /** Whether this servant originates from Fate/Grand Order. */
    public boolean fateGO() {
        return switch (this) {
            case MASH, ORION, LORD_LOGRES, KAWAKAMI_GENSAI,
                 LILITH, METATRON_JEANNE, U_OLGA_MARIE, NEMO_NOAH, OBERON, CASTORIA, MORGAN,
                 SCATHACH, MERLIN, ARTORIA_LANCER, KAMA, KIARA -> true;
            default -> false;
        };
    }

    /** Whether this servant originates from Tsukihime/Kara no Kyoukai/Mahoyo. */
    public boolean tsukihimeKnK() {
        return switch (this) {
            case ARCUEID, SHIKI_TOHNO, SHIKI_RYOUGI, AOKO, CIEL,
                 ALICE_KUONJI, TOUKO_AOZAKI, SOUJUUROU, ARAYA_SOUREN -> true;
            default -> false;
        };
    }

    /** Whether this servant originates from Fate/Zero. */
    public boolean fateZero() {
        return switch (this) {
            case ARTORIA_ALTER, LANCELOT_BERSERKER, DIARMUID, ISKANDAR, GILLES, KIREI_ASSASSIN,
                 LANCELOT_SABER, EMIYA_ASSASSIN -> true;
            default -> false;
        };
    }

    public Component trueName() {
        return Component.translatable("grailwar.servant." + id);
    }

    public Component epithet() {
        return Component.translatable("grailwar.servant." + id + ".epithet");
    }

    public boolean usesChargedTechnique() {
        return switch (this) {
            case KOJIRO, WATCHER, HUMBABA, KIREI_ASSASSIN, SAKURA_ALTER, TAIGA, ZOUKEN, SHINJI,
                    SHIKI_TOHNO, CIEL, ARAYA_SOUREN, TSUBAKI, ZELRETCH -> true;
            default -> false;
        };
    }

    public Component npName() {
        return Component.translatable("grailwar.np." + id);
    }

    @Nullable
    public static ServantType byId(String id) {
        for (ServantType t : values()) if (t.id.equals(id)) return t;
        return null;
    }

    @Nullable
    public static ServantType byCatalyst(Item item) {
        for (ServantType t : values()) if (t.catalyst() == item) return t;
        return null;
    }
}
