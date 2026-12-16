package com.grailwar.registry;

import com.grailwar.GrailWar;
import com.grailwar.core.ServantType;
import com.grailwar.item.*;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.Map;

public final class GWItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(GrailWar.MODID);
    public static final DeferredItem<net.minecraft.world.item.BlockItem> SNOWFIELD_MARKER =
            ITEMS.registerSimpleBlockItem(GWBlocks.SNOWFIELD_MARKER);
    public static final DeferredItem<net.minecraft.world.item.BlockItem> LEYLINE_ANCHOR =
            ITEMS.registerSimpleBlockItem(GWBlocks.LEYLINE_ANCHOR);
    public static final DeferredItem<net.minecraft.world.item.BlockItem> PARK_MARKER =
            ITEMS.registerSimpleBlockItem(GWBlocks.PARK_MARKER);
    public static final DeferredItem<net.minecraft.world.item.BlockItem> WORKSHOP_MARKER =
            ITEMS.registerSimpleBlockItem(GWBlocks.WORKSHOP_MARKER);
    public static final DeferredItem<net.minecraft.world.item.BlockItem> MIRROR_MARKER =
            ITEMS.registerSimpleBlockItem(GWBlocks.MIRROR_MARKER);

    public static final DeferredItem<Item> MERCURY_CHALK = ITEMS.register("mercury_chalk",
            () -> new MercuryChalkItem(new Item.Properties().durability(8)));

    public static final DeferredItem<Item> CONTRACT_ITEM = ITEMS.register("contract",
            () -> new ContractItem());

    /** A blade traced by Projection; it falls apart after a while. */
    public static final DeferredItem<Item> PROJECTED_BLADE = ITEMS.register("projected_blade",
            com.grailwar.item.ProjectedBladeItem::new);

    // ---- Fate/stay night catalysts
    public static final DeferredItem<Item> CATALYST_ARTHUR = catalyst("catalyst_arthur", ServantTypeRef.ARTHUR);
    public static final DeferredItem<Item> CATALYST_EMIYA = catalyst("catalyst_emiya", ServantTypeRef.EMIYA);
    public static final DeferredItem<Item> CATALYST_CU = catalyst("catalyst_cu_chulainn", ServantTypeRef.CU_CHULAINN);
    public static final DeferredItem<Item> CATALYST_GIL = catalyst("catalyst_gilgamesh", ServantTypeRef.GILGAMESH);
    public static final DeferredItem<Item> CATALYST_MEDUSA = catalyst("catalyst_medusa", ServantTypeRef.MEDUSA);
    public static final DeferredItem<Item> CATALYST_MEDEA = catalyst("catalyst_medea", ServantTypeRef.MEDEA);
    public static final DeferredItem<Item> CATALYST_KOJIRO = catalyst("catalyst_kojiro", ServantTypeRef.KOJIRO);
    public static final DeferredItem<Item> CATALYST_HASSAN = catalyst("catalyst_hassan", ServantTypeRef.HASSAN);
    public static final DeferredItem<Item> CATALYST_HERACLES = catalyst("catalyst_heracles", ServantTypeRef.HERACLES);
    public static final DeferredItem<Item> CATALYST_ANGRA_MAINYU = catalyst("catalyst_angra_mainyu", ServantTypeRef.ANGRA_MAINYU);
    // ---- Fate/strange Fake catalysts
    public static final DeferredItem<Item> CATALYST_ENKIDU = catalyst("catalyst_enkidu", ServantTypeRef.ENKIDU);
    public static final DeferredItem<Item> CATALYST_RICHARD = catalyst("catalyst_richard", ServantTypeRef.RICHARD);
    public static final DeferredItem<Item> CATALYST_ALCIDES = catalyst("catalyst_alcides", ServantTypeRef.ALCIDES);
    public static final DeferredItem<Item> CATALYST_HIPPOLYTA = catalyst("catalyst_hippolyta", ServantTypeRef.HIPPOLYTA);
    public static final DeferredItem<Item> CATALYST_DUMAS = catalyst("catalyst_dumas", ServantTypeRef.DUMAS);
    public static final DeferredItem<Item> CATALYST_ASSASSIN_ALAMUT = catalyst("catalyst_assassin_alamut", ServantTypeRef.ASSASSIN_ALAMUT);
    public static final DeferredItem<Item> CATALYST_JACK = catalyst("catalyst_jack", ServantTypeRef.JACK);
    public static final DeferredItem<Item> CATALYST_PALE_RIDER = catalyst("catalyst_pale_rider", ServantTypeRef.PALE_RIDER);
    public static final DeferredItem<Item> CATALYST_PRELATI = catalyst("catalyst_prelati", ServantTypeRef.PRELATI);
    public static final DeferredItem<Item> CATALYST_HASSAN_TRUE = catalyst("catalyst_hassan_true", ServantTypeRef.HASSAN_TRUE);
    public static final DeferredItem<Item> CATALYST_HUMBABA = catalyst("catalyst_humbaba", ServantTypeRef.HUMBABA);
    public static final DeferredItem<Item> CATALYST_WATCHER = catalyst("catalyst_watcher", ServantTypeRef.WATCHER);
    // ---- Fate/Zero catalysts
    public static final DeferredItem<Item> CATALYST_ARTORIA_ALTER = catalyst("catalyst_artoria_alter", ServantTypeRef.ARTORIA_ALTER);
    public static final DeferredItem<Item> CATALYST_LANCELOT_BERSERKER = catalyst("catalyst_lancelot_berserker", ServantTypeRef.LANCELOT_BERSERKER);
    public static final DeferredItem<Item> CATALYST_DIARMUID = catalyst("catalyst_diarmuid", ServantTypeRef.DIARMUID);
    public static final DeferredItem<Item> CATALYST_ISKANDAR = catalyst("catalyst_iskandar", ServantTypeRef.ISKANDAR);
    public static final DeferredItem<Item> CATALYST_GILLES = catalyst("catalyst_gilles", ServantTypeRef.GILLES);
    public static final DeferredItem<Item> CATALYST_KIREI_ASSASSIN = catalyst("catalyst_kirei_assassin", ServantTypeRef.KIREI_ASSASSIN);
    public static final DeferredItem<Item> CATALYST_LANCELOT_SABER = catalyst("catalyst_lancelot_saber", ServantTypeRef.LANCELOT_SABER);
    public static final DeferredItem<Item> CATALYST_EMIYA_ASSASSIN = catalyst("catalyst_emiya_assassin", ServantTypeRef.EMIYA_ASSASSIN);
    // ---- Fate/stay night (Additional) catalysts
    public static final DeferredItem<Item> CATALYST_SAKURA_ALTER = catalyst("catalyst_sakura_alter", ServantTypeRef.SAKURA_ALTER);
    public static final DeferredItem<Item> CATALYST_TAIGA = catalyst("catalyst_taiga", ServantTypeRef.TAIGA);
    public static final DeferredItem<Item> CATALYST_ZOUKEN = catalyst("catalyst_zouken", ServantTypeRef.ZOUKEN);
    public static final DeferredItem<Item> CATALYST_SHINJI = catalyst("catalyst_shinji", ServantTypeRef.SHINJI);
    // ---- Fate/Extra catalysts
    public static final DeferredItem<Item> CATALYST_NERO = catalyst("catalyst_nero", ServantTypeRef.NERO);
    public static final DeferredItem<Item> CATALYST_TAMAMO = catalyst("catalyst_tamamo", ServantTypeRef.TAMAMO);
    public static final DeferredItem<Item> CATALYST_ALTERA = catalyst("catalyst_altera", ServantTypeRef.ALTERA);
    public static final DeferredItem<Item> CATALYST_GAWAIN = catalyst("catalyst_gawain", ServantTypeRef.GAWAIN);
    public static final DeferredItem<Item> CATALYST_ROBIN_HOOD = catalyst("catalyst_robin_hood", ServantTypeRef.ROBIN_HOOD);
    // ---- Fate/Apocrypha catalysts
    public static final DeferredItem<Item> CATALYST_MORDRED = catalyst("catalyst_mordred", ServantTypeRef.MORDRED);
    public static final DeferredItem<Item> CATALYST_JEANNE = catalyst("catalyst_jeanne", ServantTypeRef.JEANNE);
    public static final DeferredItem<Item> CATALYST_SIEGFRIED = catalyst("catalyst_siegfried", ServantTypeRef.SIEGFRIED);
    public static final DeferredItem<Item> CATALYST_KARNA = catalyst("catalyst_karna", ServantTypeRef.KARNA);
    public static final DeferredItem<Item> CATALYST_VLAD_APOCRYPHA = catalyst("catalyst_vlad_apocrypha", ServantTypeRef.VLAD_APOCRYPHA);
    public static final DeferredItem<Item> CATALYST_ACHILLES = catalyst("catalyst_achilles", ServantTypeRef.ACHILLES);
    public static final DeferredItem<Item> CATALYST_ASTOLFO = catalyst("catalyst_astolfo", ServantTypeRef.ASTOLFO);
    public static final DeferredItem<Item> CATALYST_FRAN = catalyst("catalyst_fran", ServantTypeRef.FRAN);
    public static final DeferredItem<Item> CATALYST_SEMIRAMIS = catalyst("catalyst_semiramis", ServantTypeRef.SEMIRAMIS);
    // ---- Fate/Grand Order catalysts
    public static final DeferredItem<Item> CATALYST_MASH = catalyst("catalyst_mash", ServantTypeRef.MASH);
    public static final DeferredItem<Item> CATALYST_ORION = catalyst("catalyst_orion", ServantTypeRef.ORION);
    // ---- Tsukihime / Kara no Kyoukai / Mahoyo catalysts
    public static final DeferredItem<Item> CATALYST_ARCUEID = catalyst("catalyst_arcueid", ServantTypeRef.ARCUEID);
    public static final DeferredItem<Item> CATALYST_SHIKI_TOHNO = catalyst("catalyst_shiki_tohno", ServantTypeRef.SHIKI_TOHNO);
    public static final DeferredItem<Item> CATALYST_SHIKI_RYOUGI = catalyst("catalyst_shiki_ryougi", ServantTypeRef.SHIKI_RYOUGI);
    public static final DeferredItem<Item> CATALYST_AOKO = catalyst("catalyst_aoko", ServantTypeRef.AOKO);
    public static final DeferredItem<Item> CATALYST_CIEL = catalyst("catalyst_ciel", ServantTypeRef.CIEL);
    // ---- Mahoyo / KnK (Additional) catalysts
    public static final DeferredItem<Item> CATALYST_ALICE_KUONJI = catalyst("catalyst_alice_kuonji", ServantTypeRef.ALICE_KUONJI);
    public static final DeferredItem<Item> CATALYST_TOUKO_AOZAKI = catalyst("catalyst_touko_aozaki", ServantTypeRef.TOUKO_AOZAKI);
    public static final DeferredItem<Item> CATALYST_SOUJUUROU = catalyst("catalyst_soujuurou", ServantTypeRef.SOUJUUROU);
    public static final DeferredItem<Item> CATALYST_ARAYA_SOUREN = catalyst("catalyst_araya_souren", ServantTypeRef.ARAYA_SOUREN);
    // ---- Fate/strange Fake (Additional) catalysts
    public static final DeferredItem<Item> CATALYST_TSUBAKI = catalyst("catalyst_tsubaki", ServantTypeRef.TSUBAKI);
    public static final DeferredItem<Item> CATALYST_ZELRETCH = catalyst("catalyst_zelretch", ServantTypeRef.ZELRETCH);
    public static final DeferredItem<Item> CATALYST_LORD_LOGRES = catalyst("catalyst_lord_logres", ServantTypeRef.LORD_LOGRES);
    public static final DeferredItem<Item> CATALYST_KAWAKAMI_GENSAI = catalyst("catalyst_kawakami_gensai", ServantTypeRef.KAWAKAMI_GENSAI);
    public static final DeferredItem<Item> CATALYST_LILITH = catalyst("catalyst_lilith", ServantTypeRef.LILITH);
    public static final DeferredItem<Item> CATALYST_METATRON_JEANNE = catalyst("catalyst_metatron_jeanne", ServantTypeRef.METATRON_JEANNE);
    public static final DeferredItem<Item> CATALYST_U_OLGA_MARIE = catalyst("catalyst_u_olga_marie", ServantTypeRef.U_OLGA_MARIE);
    public static final DeferredItem<Item> CATALYST_NEMO_NOAH = catalyst("catalyst_nemo_noah", ServantTypeRef.NEMO_NOAH);
    public static final DeferredItem<Item> CATALYST_OBERON = catalyst("catalyst_oberon", ServantTypeRef.OBERON);
    public static final DeferredItem<Item> CATALYST_CASTORIA = catalyst("catalyst_castoria", ServantTypeRef.CASTORIA);
    public static final DeferredItem<Item> CATALYST_MORGAN = catalyst("catalyst_morgan", ServantTypeRef.MORGAN);
    // ---- Fate/Grand Order (Additional) catalysts
    public static final DeferredItem<Item> CATALYST_SCATHACH = catalyst("catalyst_scathach", ServantTypeRef.SCATHACH);
    public static final DeferredItem<Item> CATALYST_MERLIN = catalyst("catalyst_merlin", ServantTypeRef.MERLIN);
    public static final DeferredItem<Item> CATALYST_ARTORIA_LANCER = catalyst("catalyst_artoria_lancer", ServantTypeRef.ARTORIA_LANCER);
    // ---- Fate/Apocrypha (Additional) catalysts
    public static final DeferredItem<Item> CATALYST_AMAKUSA = catalyst("catalyst_amakusa", ServantTypeRef.AMAKUSA);
    public static final DeferredItem<Item> CATALYST_SHAKESPEARE = catalyst("catalyst_shakespeare", ServantTypeRef.SHAKESPEARE);
    public static final DeferredItem<Item> CATALYST_ATALANTA = catalyst("catalyst_atalanta", ServantTypeRef.ATALANTA);
    public static final DeferredItem<Item> CATALYST_CHIRON = catalyst("catalyst_chiron", ServantTypeRef.CHIRON);
    public static final DeferredItem<Item> CATALYST_SPARTACUS = catalyst("catalyst_spartacus", ServantTypeRef.SPARTACUS);
    // ---- Fate/GO (Additional) catalysts
    public static final DeferredItem<Item> CATALYST_KAMA = catalyst("catalyst_kama", ServantTypeRef.KAMA);
    public static final DeferredItem<Item> CATALYST_KIARA = catalyst("catalyst_kiara", ServantTypeRef.KIARA);

    public static final DeferredItem<Item> SPIRIT_ORIGIN = ITEMS.register("spirit_origin",
            () -> new Item(new Item.Properties().rarity(Rarity.RARE)));
    public static final DeferredItem<Item> GRAIL_FRAGMENT = ITEMS.register("grail_fragment",
            () -> new LoreItem(new Item.Properties().rarity(Rarity.EPIC), "grail_fragment"));
    public static final DeferredItem<Item> COUNTERFEIT_SHARD = ITEMS.register("counterfeit_grail_shard",
            () -> new LoreItem(new Item.Properties().rarity(Rarity.EPIC).stacksTo(16), "counterfeit_grail_shard"));
    public static final DeferredItem<Item> HOLY_GRAIL = ITEMS.register("holy_grail",
            () -> new HolyGrailItem(new Item.Properties().rarity(Rarity.EPIC).stacksTo(1).fireResistant()));
    public static final DeferredItem<Item> GRIMOIRE = ITEMS.register("master_grimoire",
            () -> new GrimoireItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> SEAL_INK = ITEMS.register("seal_ink",
            () -> new SealInkItem(new Item.Properties().rarity(Rarity.RARE).stacksTo(16)));

    /** Display-only items used to render treasury weapons, the thrown spear, etc. */
    public static final DeferredItem<Item> GATE_SWORD = display("gate_sword");
    public static final DeferredItem<Item> GATE_SPEAR = display("gate_spear");
    public static final DeferredItem<Item> GATE_AXE = display("gate_axe");
    public static final DeferredItem<Item> GATE_GREATSWORD = display("gate_greatsword");
    public static final DeferredItem<Item> GATE_DAGGER = display("gate_dagger");
    public static final DeferredItem<Item> CRIMSON_SPEAR = display("crimson_spear");
    public static final DeferredItem<Item> CALADBOLG_II = display("caladbolg_ii");
    public static final DeferredItem<Item> KANSHOU = display("kanshou");
    public static final DeferredItem<Item> BAKUYA = display("bakuya");

    // ---- food and drink from the stories
    public static final DeferredItem<Item> MAPO_TOFU = ITEMS.register("mapo_tofu",
            () -> new com.grailwar.item.ProvisionItem(com.grailwar.item.ProvisionItem.Kind.MAPO_TOFU));
    public static final DeferredItem<Item> EMIYA_BENTO = ITEMS.register("emiya_bento",
            () -> new com.grailwar.item.ProvisionItem(com.grailwar.item.ProvisionItem.Kind.EMIYA_BENTO));
    public static final DeferredItem<Item> CIEL_CURRY = ITEMS.register("ciel_curry",
            () -> new com.grailwar.item.ProvisionItem(com.grailwar.item.ProvisionItem.Kind.CIEL_CURRY));
    public static final DeferredItem<Item> KOHAKU_MEDICINE = ITEMS.register("kohaku_medicine",
            () -> new com.grailwar.item.ProvisionItem(com.grailwar.item.ProvisionItem.Kind.KOHAKU_MEDICINE));
    public static final DeferredItem<Item> KINGS_WINE = ITEMS.register("kings_wine",
            () -> new com.grailwar.item.ProvisionItem(com.grailwar.item.ProvisionItem.Kind.KINGS_WINE));
    public static final DeferredItem<Item> HAMBURGER = ITEMS.register("hamburger",
            () -> new com.grailwar.item.ProvisionItem(com.grailwar.item.ProvisionItem.Kind.HAMBURGER));
    public static final DeferredItem<Item> OBANYAKI = ITEMS.register("obanyaki",
            () -> new com.grailwar.item.ProvisionItem(com.grailwar.item.ProvisionItem.Kind.OBANYAKI));
    public static final DeferredItem<Item> ICE_CREAM = ITEMS.register("strawberry_ice_cream",
            () -> new com.grailwar.item.ProvisionItem(com.grailwar.item.ProvisionItem.Kind.ICE_CREAM));
    public static final DeferredItem<Item> BLACK_TEA = ITEMS.register("black_tea",
            () -> new com.grailwar.item.ProvisionItem(com.grailwar.item.ProvisionItem.Kind.BLACK_TEA));
    public static final DeferredItem<Item> HISUI_COOKING = ITEMS.register("hisui_cooking",
            () -> new com.grailwar.item.ProvisionItem(com.grailwar.item.ProvisionItem.Kind.HISUI_COOKING));
    public static final DeferredItem<Item> MYSTIC_EYE_KILLER = ITEMS.register("mystic_eye_killer", com.grailwar.item.MysticEyeKillerItem::new);

    // ---- weapons a human can carry
    public static final DeferredItem<Item> AZOTH_SWORD = ITEMS.register("azoth_sword",
            () -> new com.grailwar.item.MysticWeaponItem(com.grailwar.item.MysticWeaponItem.Kind.AZOTH_SWORD));
    public static final DeferredItem<Item> BLACK_KEY = ITEMS.register("black_key", com.grailwar.item.BlackKeyItem::new);
    public static final DeferredItem<Item> CONTENDER = ITEMS.register("contender", com.grailwar.item.ContenderItem::new);
    public static final DeferredItem<Item> CONTENDER_ROUND = ITEMS.register("contender_round",
            () -> new Item(new Item.Properties().stacksTo(32)));
    public static final DeferredItem<Item> CALICO = ITEMS.register("calico_m950", com.grailwar.item.CalicoItem::new);
    public static final DeferredItem<Item> PARABELLUM_ROUNDS = ITEMS.register("parabellum_rounds",
            () -> new Item(new Item.Properties().stacksTo(64)));
    public static final DeferredItem<Item> KANSHOU_BAKUYA = ITEMS.register("kanshou_bakuya",
            () -> new com.grailwar.item.MysticWeaponItem(com.grailwar.item.MysticWeaponItem.Kind.KANSHOU_BAKUYA));
    public static final DeferredItem<Item> NANAYA_KNIFE = ITEMS.register("nanaya_knife",
            () -> new com.grailwar.item.MysticWeaponItem(com.grailwar.item.MysticWeaponItem.Kind.NANAYA_KNIFE));
    public static final DeferredItem<Item> TIGER_SHINAI = ITEMS.register("tiger_shinai",
            () -> new com.grailwar.item.MysticWeaponItem(com.grailwar.item.MysticWeaponItem.Kind.TIGER_SHINAI));
    public static final DeferredItem<Item> JEWEL_SWORD = ITEMS.register("jewel_sword",
            () -> new com.grailwar.item.MysticWeaponItem(com.grailwar.item.MysticWeaponItem.Kind.JEWEL_SWORD));

    public static final Map<ServantType, DeferredItem<Item>> SPAWN_EGGS = new EnumMap<>(ServantType.class);

    static {
        // Fate/stay night
        egg(ServantType.ARTHUR, 0x2E4D9E, 0xF4D36B);
        egg(ServantType.EMIYA, 0xB01E1E, 0xE0B030);
        egg(ServantType.CU_CHULAINN, 0x1D3A8A, 0xD62E2E);
        egg(ServantType.MEDUSA, 0x2A1838, 0xB07CFF);
        egg(ServantType.MEDEA, 0x3B2470, 0xC58CFF);
        egg(ServantType.KOJIRO, 0x3C4A7A, 0xDCE6FF);
        egg(ServantType.HASSAN, 0x3A4050, 0xE8E8F0);
        egg(ServantType.HERACLES, 0x2A2420, 0xFF3B2F);
        egg(ServantType.GILGAMESH, 0xE8B92E, 0xB01E1E);
        egg(ServantType.ANGRA_MAINYU, 0x1A1A1A, 0x8B0000);
        // Fate/strange Fake
        egg(ServantType.ENKIDU, 0xA87850, 0xFFC848);
        egg(ServantType.RICHARD, 0xB01820, 0xFFC23A);
        egg(ServantType.ALCIDES, 0x2A2230, 0xB050FF);
        egg(ServantType.HIPPOLYTA, 0xC08A3A, 0xFF3828);
        egg(ServantType.DUMAS, 0x6A1424, 0xE0B048);
        egg(ServantType.ASSASSIN_ALAMUT, 0xECE6D8, 0xE0A830);
        egg(ServantType.JACK, 0x16141A, 0xD01828);
        egg(ServantType.PALE_RIDER, 0xB8C2AE, 0x1A2418);
        egg(ServantType.PRELATI, 0x3B2470, 0xC58CFF);
        egg(ServantType.HASSAN_TRUE, 0x2A3040, 0xE8E8F0);
        egg(ServantType.HUMBABA, 0x3A2A1A, 0x8B4513);
        egg(ServantType.WATCHER, 0x404040, 0xFFFFFF);
        // Fate/Zero
        egg(ServantType.ARTORIA_ALTER, 0x1A0A1A, 0x8B0000);
        egg(ServantType.LANCELOT_BERSERKER, 0x0A0A1A, 0x4A1A4A);
        egg(ServantType.DIARMUID, 0x4A1A1A, 0x1AD8D8);
        egg(ServantType.ISKANDAR, 0x6A4A1A, 0xC03020);
        egg(ServantType.GILLES, 0x1A0A1A, 0x6A0A1A);
        egg(ServantType.KIREI_ASSASSIN, 0x0A0A0A, 0x8B0000);
        egg(ServantType.LANCELOT_SABER, 0x8A7A6A, 0x1E3D7E);
        egg(ServantType.EMIYA_ASSASSIN, 0x1A1A1A, 0xE03030);
        // Fate/stay night (Additional)
        egg(ServantType.SAKURA_ALTER, 0x4A004A, 0x8B008B);
        egg(ServantType.TAIGA, 0x8B6C00, 0xFFFF8C00);
        egg(ServantType.ZOUKEN, 0x1A0A0A, 0x8B0000);
        egg(ServantType.SHINJI, 0x4A2A1A, 0x8B4513);
        // Fate/Extra
        egg(ServantType.NERO, 0xB8860B, 0xFFFFD700);
        egg(ServantType.TAMAMO, 0x8B6C00, 0xFFFFE4B5);
        egg(ServantType.ALTERA, 0x2E5A8A, 0xFF4682B4);
        egg(ServantType.GAWAIN, 0x8B0000, 0xFFFFD700);
        egg(ServantType.ROBIN_HOOD, 0x4A7A4A, 0xFF2E8B57);
        // Fate/Apocrypha
        egg(ServantType.MORDRED, 0xB81A1A, 0xFFDC143C);
        egg(ServantType.JEANNE, 0xE8E0A8, 0xFFFFF8DC);
        egg(ServantType.SIEGFRIED, 0x1E4A8A, 0xFF1E90FF);
        egg(ServantType.KARNA, 0x8A5A1A, 0xFFFF8C00);
        egg(ServantType.VLAD_APOCRYPHA, 0x0A0A0A, 0x8B0000);
        egg(ServantType.ACHILLES, 0x2A3A6A, 0xFF4169E1);
        egg(ServantType.ASTOLFO, 0xFFF0F8F0, 0xFFFFB6C1);
        egg(ServantType.FRAN, 0x8B1A1A, 0xFF8B0000);
        egg(ServantType.SEMIRAMIS, 0x4A0A4A, 0x800080);
        // Fate/Grand Order
        egg(ServantType.MASH, 0xFFFFFF, 0x4682B4);
        egg(ServantType.ORION, 0x8A5A2A, 0xFF8B4513);
        // Tsukihime / KnK / Mahoyo
        egg(ServantType.ARCUEID, 0x8B0000, 0xFFB22222);
        egg(ServantType.SHIKI_TOHNO, 0x8B0000, 0x2A2A2A);
        egg(ServantType.SHIKI_RYOUGI, 0xFFFFFF, 0x1A1A1A);
        egg(ServantType.AOKO, 0xFFD700, 0x0000FF);
        egg(ServantType.CIEL, 0xFFFFFF, 0x8B0000);
        // Mahoyo / KnK (Additional)
        egg(ServantType.ALICE_KUONJI, 0x8A2BE2, 0xFF69B4);
        egg(ServantType.TOUKO_AOZAKI, 0xFFD700, 0x8B0000);
        egg(ServantType.SOUJUUROU, 0x808080, 0x4169E1);
        egg(ServantType.ARAYA_SOUREN, 0xFFFFFF, 0x1A1A1A);
        // Fate/strange Fake (Additional)
        egg(ServantType.TSUBAKI, 0x9370DB, 0xFFB6C1);
        egg(ServantType.ZELRETCH, 0x00BFFF, 0xFF00FF);
        egg(ServantType.LORD_LOGRES, 0xE7D6B0, 0xD2A532);
        egg(ServantType.KAWAKAMI_GENSAI, 0x232637, 0xC54A59);
        egg(ServantType.LILITH, 0x2A1F2E, 0xE56AA2);
        egg(ServantType.METATRON_JEANNE, 0xF4F1E8, 0xF0C24A);
        egg(ServantType.U_OLGA_MARIE, 0xF2F0F6, 0x9A7BFF);
        egg(ServantType.NEMO_NOAH, 0x20365A, 0x62C3FF);
        egg(ServantType.OBERON, 0x1B1E38, 0xCFE6FF);
        egg(ServantType.CASTORIA, 0xF3F0E6, 0x64A8DC);
        egg(ServantType.MORGAN, 0x121024, 0x8AA8E8);
        // Fate/Grand Order (Additional)
        egg(ServantType.SCATHACH, 0x1A1A2E, 0x4A90D9);
        egg(ServantType.MERLIN, 0x1A1A2E, 0xFFF0E68C);
        egg(ServantType.ARTORIA_LANCER, 0xFFFFD700, 0x1E90FF);
        egg(ServantType.KAMA, 0x8A2BE2, 0xFF69B4);
        egg(ServantType.KIARA, 0xFFFF1493, 0x8A2BE2);
        // Fate/Apocrypha (Additional)
        egg(ServantType.AMAKUSA, 0x4682B4, 0xFFFFF8DC);
        egg(ServantType.SHAKESPEARE, 0x2A2A2A, 0x8B4513);
        egg(ServantType.ATALANTA, 0xFFF0E68C, 0x2E8B57);
        egg(ServantType.CHIRON, 0xFFFFD700, 0x4A7C59);
        egg(ServantType.SPARTACUS, 0x1A1A1A, 0x8B0000);
    }

    private static void egg(ServantType type, int bg, int fg) {
        SPAWN_EGGS.put(type, ITEMS.register("rogue_" + type.id + "_spawn_egg",
                () -> new DeferredSpawnEggItem(type::entityType, bg, fg, new Item.Properties())));
    }

    private static DeferredItem<Item> catalyst(String name, ServantTypeRef ref) {
        return ITEMS.register(name, () -> new CatalystItem(new Item.Properties().rarity(Rarity.EPIC).stacksTo(1), ref.id));
    }

    private static DeferredItem<Item> display(String name) {
        return ITEMS.register(name, () -> new Item(new Item.Properties().stacksTo(1)));
    }

    /** Avoids a class-init cycle between ServantType and GWItems. */
    private enum ServantTypeRef {
        ARTHUR("arthur"), EMIYA("emiya"), CU_CHULAINN("cu_chulainn"), GILGAMESH("gilgamesh"), MEDUSA("medusa"), MEDEA("medea"),
        KOJIRO("kojiro"), HASSAN("hassan"), HERACLES("heracles"), ANGRA_MAINYU("angra_mainyu"),
        ENKIDU("enkidu"), RICHARD("richard"), ALCIDES("alcides"), HIPPOLYTA("hippolyta"), DUMAS("dumas"),
        ASSASSIN_ALAMUT("assassin_alamut"), JACK("jack"), PALE_RIDER("pale_rider"),
        PRELATI("prelati"), HASSAN_TRUE("hassan_true"), HUMBABA("humbaba"), WATCHER("watcher"),
        ARTORIA_ALTER("artoria_alter"), LANCELOT_BERSERKER("lancelot_berserker"), DIARMUID("diarmuid"),
        ISKANDAR("iskandar"), GILLES("gilles"), KIREI_ASSASSIN("kirei_assassin"),
        LANCELOT_SABER("lancelot_saber"), EMIYA_ASSASSIN("emiya_assassin"),
        SAKURA_ALTER("sakura_alter"), TAIGA("taiga"), ZOUKEN("zouken"), SHINJI("shinji"),
        NERO("nero"), TAMAMO("tamamo"), ALTERA("altera"), GAWAIN("gawain"), ROBIN_HOOD("robin_hood"),
        MORDRED("mordred"), JEANNE("jeanne"), SIEGFRIED("siegfried"), KARNA("karna"),
        VLAD_APOCRYPHA("vlad_apocrypha"), ACHILLES("achilles"), ASTOLFO("astolfo"),
        FRAN("fran"), SEMIRAMIS("semiramis"),
        MASH("mash"), ORION("orion"),
        ARCUEID("arcueid"), SHIKI_TOHNO("shiki_tohno"), SHIKI_RYOUGI("shiki_ryougi"),
        AOKO("aoko"), CIEL("ciel"),
        // Mahoyo / KnK (Additional)
        ALICE_KUONJI("alice_kuonji"), TOUKO_AOZAKI("touko_aozaki"), SOUJUUROU("soujuurou"), ARAYA_SOUREN("araya_souren"),
        // Fate/strange Fake (Additional)
        TSUBAKI("tsubaki"), ZELRETCH("zelretch"), LORD_LOGRES("lord_logres"), KAWAKAMI_GENSAI("kawakami_gensai"),
        // Fate/Grand Order (Lostbelt 6, the Ordeal Call chapters, Arcade)
        LILITH("lilith"), METATRON_JEANNE("metatron_jeanne"), U_OLGA_MARIE("u_olga_marie"), NEMO_NOAH("nemo_noah"), OBERON("oberon"), CASTORIA("castoria"), MORGAN("morgan"),
        // Fate/Grand Order (Additional)
        SCATHACH("scathach"), MERLIN("merlin"), ARTORIA_LANCER("artoria_lancer"), KAMA("kama"), KIARA("kiara"),
        // Fate/Apocrypha (Additional)
        AMAKUSA("amakusa"), SHAKESPEARE("shakespeare"), ATALANTA("atalanta"), CHIRON("chiron"), SPARTACUS("spartacus");
        final String id;

        ServantTypeRef(String id) {
            this.id = id;
        }
    }

    private GWItems() {}
}
