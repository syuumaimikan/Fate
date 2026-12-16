package com.grailwar.registry;

import com.grailwar.GrailWar;
import com.grailwar.core.ServantType;
import com.grailwar.entity.master.ShirouEntity;
import com.grailwar.entity.misc.PegasusEntity;
import com.grailwar.entity.misc.PhantomEntity;
import com.grailwar.entity.misc.MahoyoConstruct;
import com.grailwar.entity.misc.SpartoiEntity;
import com.grailwar.entity.misc.WispEntity;
import com.grailwar.entity.misc.ShadeEntity;
import com.grailwar.entity.misc.HomunculusEntity;
import com.grailwar.entity.misc.BoneSoldierEntity;
import com.grailwar.entity.misc.ShadowBeastEntity;
import com.grailwar.entity.misc.ElementalEntity;
import com.grailwar.entity.misc.PhantomBeastEntity;
import com.grailwar.entity.misc.DragonToothWarriorEntity;
import com.grailwar.entity.misc.EnforcerEntity;
import com.grailwar.magecraft.PuppetSystem.PuppetEntity;
import com.grailwar.magecraft.PuppetSystem.PuppetType;
import com.grailwar.entity.proj.GateWeaponEntity;
import com.grailwar.entity.proj.MagicBoltEntity;
import com.grailwar.entity.proj.ThrownSpearEntity;
import com.grailwar.entity.servant.*;
import com.grailwar.entity.servant.fake.*;
import com.grailwar.entity.servant.fate_zero.*;
import com.grailwar.entity.servant.fate_extra.*;
import com.grailwar.entity.servant.fate_apocrypha.*;
import com.grailwar.entity.servant.fate_go.*;
import com.grailwar.entity.servant.tsukihime_knk.*;
import com.grailwar.entity.servant.fate_sn_extra.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.UUID;

public final class GWEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, GrailWar.MODID);
    public static final DeferredHolder<EntityType<?>, EntityType<ShirouEntity>> SHIROU = ENTITIES.register("shirou",
            () -> EntityType.Builder.of(ShirouEntity::new, MobCategory.MISC).sized(0.6f, 1.75f)
                    .clientTrackingRange(16).updateInterval(2).build("shirou"));

    // ---- Fate/stay night
    public static final DeferredHolder<EntityType<?>, EntityType<ArthurEntity>> ARTHUR = servant("arthur", ArthurEntity::new, 0.6f, 1.85f);
    public static final DeferredHolder<EntityType<?>, EntityType<EmiyaEntity>> EMIYA = servant("emiya", EmiyaEntity::new, 0.6f, 1.85f);
    public static final DeferredHolder<EntityType<?>, EntityType<CuChulainnEntity>> CU_CHULAINN = servant("cu_chulainn", CuChulainnEntity::new, 0.6f, 1.9f);
    public static final DeferredHolder<EntityType<?>, EntityType<GilgameshEntity>> GILGAMESH = servant("gilgamesh", GilgameshEntity::new, 0.6f, 1.9f);
    public static final DeferredHolder<EntityType<?>, EntityType<MedusaEntity>> MEDUSA = servant("medusa", MedusaEntity::new, 0.6f, 1.95f);
    public static final DeferredHolder<EntityType<?>, EntityType<MedeaEntity>> MEDEA = servant("medea", MedeaEntity::new, 0.6f, 1.85f);
    public static final DeferredHolder<EntityType<?>, EntityType<KojiroEntity>> KOJIRO = servant("kojiro", KojiroEntity::new, 0.6f, 1.9f);
    public static final DeferredHolder<EntityType<?>, EntityType<HassanEntity>> HASSAN = servant("hassan", HassanEntity::new, 0.6f, 1.9f);
    public static final DeferredHolder<EntityType<?>, EntityType<HeraclesEntity>> HERACLES = servant("heracles", HeraclesEntity::new, 1.3f, 3.2f);
    public static final DeferredHolder<EntityType<?>, EntityType<AngraMainyuEntity>> ANGRA_MAINYU = servant("angra_mainyu", AngraMainyuEntity::new, 0.6f, 1.85f);
    // ---- Fate/strange Fake (False War)
    public static final DeferredHolder<EntityType<?>, EntityType<com.grailwar.entity.servant.fake.EnkiduEntity>> ENKIDU = servant("enkidu", com.grailwar.entity.servant.fake.EnkiduEntity::new, 0.6f, 1.9f);
    public static final DeferredHolder<EntityType<?>, EntityType<com.grailwar.entity.servant.fake.RichardEntity>> RICHARD = servant("richard", com.grailwar.entity.servant.fake.RichardEntity::new, 0.6f, 1.9f);
    public static final DeferredHolder<EntityType<?>, EntityType<AlcidesEntity>> ALCIDES = servant("alcides", AlcidesEntity::new, 0.7f, 2.2f);
    public static final DeferredHolder<EntityType<?>, EntityType<HippolytaEntity>> HIPPOLYTA = servant("hippolyta", HippolytaEntity::new, 0.6f, 1.9f);
    public static final DeferredHolder<EntityType<?>, EntityType<DumasEntity>> DUMAS = servant("dumas", DumasEntity::new, 0.7f, 1.95f);
    public static final DeferredHolder<EntityType<?>, EntityType<AssassinAlamutEntity>> ASSASSIN_ALAMUT = servant("assassin_alamut", AssassinAlamutEntity::new, 0.6f, 1.9f);
    public static final DeferredHolder<EntityType<?>, EntityType<JackEntity>> JACK = servant("jack", JackEntity::new, 0.6f, 2.1f);
    public static final DeferredHolder<EntityType<?>, EntityType<PaleRiderEntity>> PALE_RIDER = servant("pale_rider", PaleRiderEntity::new, 1.3f, 2.6f);
    // ---- Fate/strange Fake (True War)
    public static final DeferredHolder<EntityType<?>, EntityType<PrelatiEntity>> PRELATI = servant("prelati", PrelatiEntity::new, 0.6f, 1.9f);
    public static final DeferredHolder<EntityType<?>, EntityType<HassanTrueEntity>> HASSAN_TRUE = servant("hassan_true", HassanTrueEntity::new, 0.6f, 1.9f);
    public static final DeferredHolder<EntityType<?>, EntityType<HumbabaEntity>> HUMBABA = servant("humbaba", HumbabaEntity::new, 1.5f, 3.5f);
    public static final DeferredHolder<EntityType<?>, EntityType<WatcherEntity>> WATCHER = servant("watcher", WatcherEntity::new, 0.6f, 1.8f);
    // ---- Fate/Zero
    public static final DeferredHolder<EntityType<?>, EntityType<ArtoriaAlterEntity>> ARTORIA_ALTER = servant("artoria_alter", ArtoriaAlterEntity::new, 0.6f, 1.85f);
    public static final DeferredHolder<EntityType<?>, EntityType<LancelotBerserkerEntity>> LANCELOT_BERSERKER = servant("lancelot_berserker", LancelotBerserkerEntity::new, 0.7f, 2.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<DiarmuidEntity>> DIARMUID = servant("diarmuid", DiarmuidEntity::new, 0.6f, 1.9f);
    public static final DeferredHolder<EntityType<?>, EntityType<IskandarEntity>> ISKANDAR = servant("iskandar", IskandarEntity::new, 1.2f, 2.4f);
    public static final DeferredHolder<EntityType<?>, EntityType<GillesEntity>> GILLES = servant("gilles", GillesEntity::new, 0.7f, 2.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<KireiAssassinEntity>> KIREI_ASSASSIN = servant("kirei_assassin", KireiAssassinEntity::new, 0.6f, 1.85f);
    public static final DeferredHolder<EntityType<?>, EntityType<LancelotSaberEntity>> LANCELOT_SABER = servant("lancelot_saber", LancelotSaberEntity::new, 0.6f, 1.9f);
    public static final DeferredHolder<EntityType<?>, EntityType<EmiyaAssassinEntity>> EMIYA_ASSASSIN = servant("emiya_assassin", EmiyaAssassinEntity::new, 0.6f, 1.85f);
    // ---- Fate/stay night (Additional - Heaven's Feel & Side Characters)
    public static final DeferredHolder<EntityType<?>, EntityType<SakuraAlterEntity>> SAKURA_ALTER = servant("sakura_alter", SakuraAlterEntity::new, 0.6f, 1.85f);
    public static final DeferredHolder<EntityType<?>, EntityType<TaigaEntity>> TAIGA = servant("taiga", TaigaEntity::new, 0.6f, 1.75f);
    public static final DeferredHolder<EntityType<?>, EntityType<ZoukenEntity>> ZOUKEN = servant("zouken", ZoukenEntity::new, 0.6f, 1.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<ShinjiEntity>> SHINJI = servant("shinji", ShinjiEntity::new, 0.6f, 1.7f);
    // ---- Fate/Extra
    public static final DeferredHolder<EntityType<?>, EntityType<NeroEntity>> NERO = servant("nero", NeroEntity::new, 0.6f, 1.85f);
    public static final DeferredHolder<EntityType<?>, EntityType<TamamoEntity>> TAMAMO = servant("tamamo", TamamoEntity::new, 0.6f, 1.85f);
    public static final DeferredHolder<EntityType<?>, EntityType<AlteraEntity>> ALTERA = servant("altera", AlteraEntity::new, 1.0f, 2.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<GawainEntity>> GAWAIN = servant("gawain", GawainEntity::new, 0.6f, 1.9f);
    public static final DeferredHolder<EntityType<?>, EntityType<RobinHoodEntity>> ROBIN_HOOD = servant("robin_hood", RobinHoodEntity::new, 0.6f, 1.9f);
    // ---- Fate/Apocrypha
    public static final DeferredHolder<EntityType<?>, EntityType<MordredEntity>> MORDRED = servant("mordred", MordredEntity::new, 0.6f, 1.85f);
    public static final DeferredHolder<EntityType<?>, EntityType<JeanneEntity>> JEANNE = servant("jeanne", JeanneEntity::new, 0.6f, 1.9f);
    public static final DeferredHolder<EntityType<?>, EntityType<SiegfriedEntity>> SIEGFRIED = servant("siegfried", SiegfriedEntity::new, 0.7f, 2.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<KarnaEntity>> KARNA = servant("karna", KarnaEntity::new, 0.6f, 1.95f);
    public static final DeferredHolder<EntityType<?>, EntityType<VladApocryphaEntity>> VLAD_APOCRYPHA = servant("vlad_apocrypha", VladApocryphaEntity::new, 0.7f, 2.1f);
    public static final DeferredHolder<EntityType<?>, EntityType<AchillesEntity>> ACHILLES = servant("achilles", AchillesEntity::new, 0.6f, 2.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<AstolfoEntity>> ASTOLFO = servant("astolfo", AstolfoEntity::new, 0.6f, 1.85f);
    public static final DeferredHolder<EntityType<?>, EntityType<FranEntity>> FRAN = servant("fran", FranEntity::new, 0.7f, 2.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<SemiramisEntity>> SEMIRAMIS = servant("semiramis", SemiramisEntity::new, 0.6f, 1.9f);
    // ---- Fate/Grand Order
    public static final DeferredHolder<EntityType<?>, EntityType<MashEntity>> MASH = servant("mash", MashEntity::new, 0.6f, 1.85f);
    public static final DeferredHolder<EntityType<?>, EntityType<OrionEntity>> ORION = servant("orion", OrionEntity::new, 0.6f, 1.9f);
    // ---- Tsukihime / Kara no Kyoukai / Mahoyo
    public static final DeferredHolder<EntityType<?>, EntityType<ArcueidEntity>> ARCUEID = servant("arcueid", ArcueidEntity::new, 1.0f, 2.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<ShikiTohnoEntity>> SHIKI_TOHNO = servant("shiki_tohno", ShikiTohnoEntity::new, 0.6f, 1.85f);
    public static final DeferredHolder<EntityType<?>, EntityType<ShikiRyougiEntity>> SHIKI_RYOUGI = servant("shiki_ryougi", ShikiRyougiEntity::new, 0.6f, 1.85f);
    public static final DeferredHolder<EntityType<?>, EntityType<AokoEntity>> AOKO = servant("aoko", AokoEntity::new, 0.6f, 1.85f);
    public static final DeferredHolder<EntityType<?>, EntityType<CielEntity>> CIEL = servant("ciel", CielEntity::new, 0.6f, 1.85f);
    // ---- Mahoyo / KnK (Additional)
    public static final DeferredHolder<EntityType<?>, EntityType<AliceEntity>> ALICE_KUONJI = servant("alice_kuonji", AliceEntity::new, 0.6f, 1.85f);
    public static final DeferredHolder<EntityType<?>, EntityType<ToukoEntity>> TOUKO_AOZAKI = servant("touko_aozaki", ToukoEntity::new, 0.6f, 1.85f);
    public static final DeferredHolder<EntityType<?>, EntityType<SoujuurouEntity>> SOUJUUROU = servant("soujuurou", SoujuurouEntity::new, 0.6f, 1.85f);
    public static final DeferredHolder<EntityType<?>, EntityType<ArayaSourenEntity>> ARAYA_SOUREN = servant("araya_souren", ArayaSourenEntity::new, 0.7f, 2.0f);
    // ---- Fate/strange Fake (Additional)
    public static final DeferredHolder<EntityType<?>, EntityType<TsubakiEntity>> TSUBAKI = servant("tsubaki", TsubakiEntity::new, 0.6f, 1.85f);
    public static final DeferredHolder<EntityType<?>, EntityType<ZelretchEntity>> ZELRETCH = servant("zelretch", ZelretchEntity::new, 0.7f, 1.9f);
    public static final DeferredHolder<EntityType<?>, EntityType<LordLogresEntity>> LORD_LOGRES = servant("lord_logres", LordLogresEntity::new, 0.6f, 1.85f);
    public static final DeferredHolder<EntityType<?>, EntityType<KawakamiGensaiEntity>> KAWAKAMI_GENSAI = servant("kawakami_gensai", KawakamiGensaiEntity::new, 0.6f, 1.85f);
    public static final DeferredHolder<EntityType<?>, EntityType<LilithEntity>> LILITH = servant("lilith", LilithEntity::new, 0.6f, 1.8f);
    public static final DeferredHolder<EntityType<?>, EntityType<MetatronJeanneEntity>> METATRON_JEANNE = servant("metatron_jeanne", MetatronJeanneEntity::new, 0.6f, 1.85f);
    public static final DeferredHolder<EntityType<?>, EntityType<UOlgaMarieEntity>> U_OLGA_MARIE = servant("u_olga_marie", UOlgaMarieEntity::new, 0.9f, 2.75f);
    public static final DeferredHolder<EntityType<?>, EntityType<NemoNoahEntity>> NEMO_NOAH = servant("nemo_noah", NemoNoahEntity::new, 0.6f, 1.9f);
    public static final DeferredHolder<EntityType<?>, EntityType<OberonEntity>> OBERON = servant("oberon", OberonEntity::new, 0.6f, 1.85f);
    public static final DeferredHolder<EntityType<?>, EntityType<CastoriaEntity>> CASTORIA = servant("castoria", CastoriaEntity::new, 0.6f, 1.75f);
    public static final DeferredHolder<EntityType<?>, EntityType<MorganEntity>> MORGAN = servant("morgan", MorganEntity::new, 0.6f, 1.9f);
    // ---- Fate/Grand Order (Additional)
    public static final DeferredHolder<EntityType<?>, EntityType<ServantEntity>> SCATHACH = servant("scathach", (type, level) -> new GenericServantEntity(type, level) { @Override public ServantType servantType() { return ServantType.SCATHACH; } }, 0.6f, 1.85f);
    public static final DeferredHolder<EntityType<?>, EntityType<ServantEntity>> MERLIN = servant("merlin", (type, level) -> new GenericServantEntity(type, level) { @Override public ServantType servantType() { return ServantType.MERLIN; } }, 0.6f, 1.75f);
    public static final DeferredHolder<EntityType<?>, EntityType<ServantEntity>> ARTORIA_LANCER = servant("artoria_lancer", (type, level) -> new GenericServantEntity(type, level) { @Override public ServantType servantType() { return ServantType.ARTORIA_LANCER; } }, 0.6f, 1.9f);
    // ---- Fate/Apocrypha (Additional)
    public static final DeferredHolder<EntityType<?>, EntityType<ServantEntity>> AMAKUSA = servant("amakusa", (type, level) -> new GenericServantEntity(type, level) { @Override public ServantType servantType() { return ServantType.AMAKUSA; } }, 0.6f, 1.85f);
    public static final DeferredHolder<EntityType<?>, EntityType<ServantEntity>> SHAKESPEARE = servant("shakespeare", (type, level) -> new GenericServantEntity(type, level) { @Override public ServantType servantType() { return ServantType.SHAKESPEARE; } }, 0.6f, 1.7f);
    public static final DeferredHolder<EntityType<?>, EntityType<ServantEntity>> ATALANTA = servant("atalanta", (type, level) -> new GenericServantEntity(type, level) { @Override public ServantType servantType() { return ServantType.ATALANTA; } }, 0.6f, 1.85f);
    public static final DeferredHolder<EntityType<?>, EntityType<ServantEntity>> CHIRON = servant("chiron", (type, level) -> new GenericServantEntity(type, level) { @Override public ServantType servantType() { return ServantType.CHIRON; } }, 0.6f, 1.9f);
    public static final DeferredHolder<EntityType<?>, EntityType<ServantEntity>> SPARTACUS = servant("spartacus", (type, level) -> new GenericServantEntity(type, level) { @Override public ServantType servantType() { return ServantType.SPARTACUS; } }, 0.7f, 2.0f);
    // ---- Fate/GO (Additional)
    public static final DeferredHolder<EntityType<?>, EntityType<ServantEntity>> KAMA = servant("kama", (type, level) -> new GenericServantEntity(type, level) { @Override public ServantType servantType() { return ServantType.KAMA; } }, 0.6f, 1.75f);
    public static final DeferredHolder<EntityType<?>, EntityType<ServantEntity>> KIARA = servant("kiara", (type, level) -> new GenericServantEntity(type, level) { @Override public ServantType servantType() { return ServantType.KIARA; } }, 0.6f, 1.75f);

    public static final DeferredHolder<EntityType<?>, EntityType<GateWeaponEntity>> GATE_WEAPON = ENTITIES.register("gate_weapon",
            () -> EntityType.Builder.<GateWeaponEntity>of(GateWeaponEntity::new, MobCategory.MISC).sized(0.5f, 0.5f)
                    .clientTrackingRange(10).updateInterval(1).build("gate_weapon"));
    public static final DeferredHolder<EntityType<?>, EntityType<ThrownSpearEntity>> THROWN_SPEAR = ENTITIES.register("thrown_spear",
            () -> EntityType.Builder.<ThrownSpearEntity>of(ThrownSpearEntity::new, MobCategory.MISC).sized(0.5f, 0.5f)
                    .clientTrackingRange(10).updateInterval(1).build("thrown_spear"));
    public static final DeferredHolder<EntityType<?>, EntityType<MagicBoltEntity>> MAGIC_BOLT = ENTITIES.register("magic_bolt",
            () -> EntityType.Builder.<MagicBoltEntity>of(MagicBoltEntity::new, MobCategory.MISC).sized(0.4f, 0.4f)
                    .clientTrackingRange(8).updateInterval(1).build("magic_bolt"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.grailwar.entity.master.RivalMasterEntity>> RIVAL_MASTER = ENTITIES.register("rival_master",
            () -> EntityType.Builder.<com.grailwar.entity.master.RivalMasterEntity>of(com.grailwar.entity.master.RivalMasterEntity::new, MobCategory.MISC)
                    .sized(0.6f, 1.8f).clientTrackingRange(10).build("rival_master"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.grailwar.entity.npc.MagusBrokerEntity>> MAGUS_BROKER = ENTITIES.register("magus_broker",
            () -> EntityType.Builder.<com.grailwar.entity.npc.MagusBrokerEntity>of(com.grailwar.entity.npc.MagusBrokerEntity::new, MobCategory.CREATURE)
                    .sized(0.6f, 1.8f).clientTrackingRange(10).build("magus_broker"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.grailwar.entity.proj.SpellBoltEntity>> SPELL_BOLT = ENTITIES.register("spell_bolt",
            () -> EntityType.Builder.<com.grailwar.entity.proj.SpellBoltEntity>of(com.grailwar.entity.proj.SpellBoltEntity::new, MobCategory.MISC)
                    .sized(0.35f, 0.35f).clientTrackingRange(8).updateInterval(1).build("spell_bolt"));
    public static final DeferredHolder<EntityType<?>, EntityType<PegasusEntity>> PEGASUS = ENTITIES.register("pegasus",
            () -> EntityType.Builder.<PegasusEntity>of(PegasusEntity::new, MobCategory.MISC).sized(1.4f, 1.6f)
                    .clientTrackingRange(12).updateInterval(1).build("pegasus"));
    public static final DeferredHolder<EntityType<?>, EntityType<SpartoiEntity>> SPARTOI = ENTITIES.register("spartoi",
            () -> EntityType.Builder.<SpartoiEntity>of(SpartoiEntity::new, MobCategory.MISC).sized(0.6f, 1.95f)
                    .clientTrackingRange(8).build("spartoi"));

    public static final DeferredHolder<EntityType<?>, EntityType<PhantomEntity>> PHANTOM = ENTITIES.register("phantom",
            () -> EntityType.Builder.<PhantomEntity>of(PhantomEntity::new, MobCategory.MISC).sized(1.0f, 1.8f)
                    .clientTrackingRange(10).updateInterval(1).noSave().build("phantom"));
    public static final DeferredHolder<EntityType<?>, EntityType<PuppetEntity>> PUPPET = ENTITIES.register("puppet",
            () -> EntityType.Builder.<PuppetEntity>of((type, level) -> new PuppetEntity(type, level, PuppetType.KICKSHAW, new UUID(0, 0)), MobCategory.MISC).sized(0.6f, 1.8f)
                    .clientTrackingRange(10).updateInterval(2).fireImmune().build("puppet"));
    public static final DeferredHolder<EntityType<?>, EntityType<MahoyoConstruct>> MAHOYO_CONSTRUCT = ENTITIES.register("mahoyo_construct",
            () -> EntityType.Builder.<MahoyoConstruct>of(MahoyoConstruct::new, MobCategory.MISC).sized(0.9f, 1.85f)
                    .clientTrackingRange(12).updateInterval(2).noSave().build("mahoyo_construct"));
    public static final DeferredHolder<EntityType<?>, EntityType<EnforcerEntity>> ENFORCER = ENTITIES.register("enforcer",
            () -> EntityType.Builder.<EnforcerEntity>of(EnforcerEntity::new, MobCategory.MISC).sized(0.6f, 1.9f)
                    .clientTrackingRange(16).updateInterval(2).fireImmune().build("enforcer"));

    // Familiar entities
    public static final DeferredHolder<EntityType<?>, EntityType<WispEntity>> WISP = ENTITIES.register("wisp",
            () -> EntityType.Builder.<WispEntity>of(WispEntity::new, MobCategory.MISC).sized(0.4f, 0.4f)
                    .clientTrackingRange(10).updateInterval(2).noSave().fireImmune().build("wisp"));
    public static final DeferredHolder<EntityType<?>, EntityType<ShadeEntity>> SHADE = ENTITIES.register("shade",
            () -> EntityType.Builder.<ShadeEntity>of(ShadeEntity::new, MobCategory.MISC).sized(0.6f, 1.8f)
                    .clientTrackingRange(12).updateInterval(2).fireImmune().build("shade"));
    public static final DeferredHolder<EntityType<?>, EntityType<HomunculusEntity>> HOMUNCULUS = ENTITIES.register("homunculus",
            () -> EntityType.Builder.<HomunculusEntity>of(HomunculusEntity::new, MobCategory.MISC).sized(0.5f, 1.5f)
                    .clientTrackingRange(10).updateInterval(2).build("homunculus"));
    public static final DeferredHolder<EntityType<?>, EntityType<BoneSoldierEntity>> BONE_SOLDIER = ENTITIES.register("bone_soldier",
            () -> EntityType.Builder.<BoneSoldierEntity>of(BoneSoldierEntity::new, MobCategory.MISC).sized(0.6f, 1.9f)
                    .clientTrackingRange(10).updateInterval(2).build("bone_soldier"));
    public static final DeferredHolder<EntityType<?>, EntityType<ShadowBeastEntity>> SHADOW_BEAST = ENTITIES.register("shadow_beast",
            () -> EntityType.Builder.<ShadowBeastEntity>of(ShadowBeastEntity::new, MobCategory.MISC).sized(0.8f, 2.0f)
                    .clientTrackingRange(16).updateInterval(2).fireImmune().build("shadow_beast"));
    public static final DeferredHolder<EntityType<?>, EntityType<ElementalEntity>> ELEMENTAL = ENTITIES.register("elemental",
            () -> EntityType.Builder.<ElementalEntity>of(ElementalEntity::new, MobCategory.MISC).sized(0.6f, 1.8f)
                    .clientTrackingRange(12).updateInterval(2).fireImmune().build("elemental"));
    public static final DeferredHolder<EntityType<?>, EntityType<PhantomBeastEntity>> PHANTOM_BEAST = ENTITIES.register("phantom_beast",
            () -> EntityType.Builder.<PhantomBeastEntity>of(PhantomBeastEntity::new, MobCategory.MISC).sized(1.0f, 2.0f)
                    .clientTrackingRange(16).updateInterval(2).fireImmune().build("phantom_beast"));
    public static final DeferredHolder<EntityType<?>, EntityType<DragonToothWarriorEntity>> DRAGON_TOOTH_WARRIOR = ENTITIES.register("dragon_tooth_warrior",
            () -> EntityType.Builder.<DragonToothWarriorEntity>of(DragonToothWarriorEntity::new, MobCategory.MISC).sized(0.6f, 1.9f)
                    .clientTrackingRange(16).updateInterval(2).fireImmune().build("dragon_tooth_warrior"));

    private static <T extends ServantEntity> DeferredHolder<EntityType<?>, EntityType<T>> servant(String name, EntityType.EntityFactory<T> f, float w, float h) {
        return ENTITIES.register(name, () -> EntityType.Builder.of(f, MobCategory.MISC).sized(w, h)
                .clientTrackingRange(16).updateInterval(2).fireImmune().build(name));
    }

    public static void registerAttributes(EntityAttributeCreationEvent e) {
        e.put(SHIROU.get(), ShirouEntity.createMasterAttributes().build());
        e.put(RIVAL_MASTER.get(), com.grailwar.entity.master.RivalMasterEntity.createAttributes().build());
        e.put(MAGUS_BROKER.get(), com.grailwar.entity.npc.MagusBrokerEntity.createAttributes().build());
        e.put(LORD_LOGRES.get(), ServantEntity.createAttributes().build());
        e.put(KAWAKAMI_GENSAI.get(), ServantEntity.createAttributes().build());
        e.put(LILITH.get(), ServantEntity.createAttributes().build());
        e.put(METATRON_JEANNE.get(), ServantEntity.createAttributes().build());
        e.put(U_OLGA_MARIE.get(), ServantEntity.createAttributes().build());
        e.put(NEMO_NOAH.get(), ServantEntity.createAttributes().build());
        e.put(OBERON.get(), ServantEntity.createAttributes().build());
        e.put(CASTORIA.get(), ServantEntity.createAttributes().build());
        e.put(MORGAN.get(), ServantEntity.createAttributes().build());
        // Fate/Grand Order (Additional)
        e.put(SCATHACH.get(), ServantEntity.createAttributes().build());
        e.put(MERLIN.get(), ServantEntity.createAttributes().build());
        e.put(ARTORIA_LANCER.get(), ServantEntity.createAttributes().build());
        // Fate/Apocrypha (Additional)
        e.put(AMAKUSA.get(), ServantEntity.createAttributes().build());
        e.put(SHAKESPEARE.get(), ServantEntity.createAttributes().build());
        e.put(ATALANTA.get(), ServantEntity.createAttributes().build());
        e.put(CHIRON.get(), ServantEntity.createAttributes().build());
        e.put(SPARTACUS.get(), ServantEntity.createAttributes().build());
        // Fate/GO (Additional)
        e.put(KAMA.get(), ServantEntity.createAttributes().build());
        e.put(KIARA.get(), ServantEntity.createAttributes().build());
        // Fate/stay night
        e.put(ARTHUR.get(), ServantEntity.createAttributes().build());
        e.put(EMIYA.get(), ServantEntity.createAttributes().build());
        e.put(CU_CHULAINN.get(), ServantEntity.createAttributes().build());
        e.put(GILGAMESH.get(), ServantEntity.createAttributes().build());
        e.put(MEDUSA.get(), ServantEntity.createAttributes().build());
        e.put(MEDEA.get(), ServantEntity.createAttributes().build());
        e.put(KOJIRO.get(), ServantEntity.createAttributes().build());
        e.put(HASSAN.get(), ServantEntity.createAttributes().build());
        e.put(HERACLES.get(), ServantEntity.createAttributes().build());
        e.put(ANGRA_MAINYU.get(), ServantEntity.createAttributes().build());
        // Fate/strange Fake (False War)
        e.put(ENKIDU.get(), ServantEntity.createAttributes().build());
        e.put(RICHARD.get(), ServantEntity.createAttributes().build());
        e.put(ALCIDES.get(), ServantEntity.createAttributes().build());
        e.put(HIPPOLYTA.get(), ServantEntity.createAttributes().build());
        e.put(DUMAS.get(), ServantEntity.createAttributes().build());
        e.put(ASSASSIN_ALAMUT.get(), ServantEntity.createAttributes().build());
        e.put(JACK.get(), ServantEntity.createAttributes().build());
        e.put(PALE_RIDER.get(), ServantEntity.createAttributes().build());
        // Fate/strange Fake (True War)
        e.put(PRELATI.get(), ServantEntity.createAttributes().build());
        e.put(HASSAN_TRUE.get(), ServantEntity.createAttributes().build());
        e.put(HUMBABA.get(), ServantEntity.createAttributes().build());
        e.put(WATCHER.get(), ServantEntity.createAttributes().build());
        // Fate/Zero
        e.put(ARTORIA_ALTER.get(), ServantEntity.createAttributes().build());
        e.put(LANCELOT_BERSERKER.get(), ServantEntity.createAttributes().build());
        e.put(DIARMUID.get(), ServantEntity.createAttributes().build());
        e.put(ISKANDAR.get(), ServantEntity.createAttributes().build());
        e.put(GILLES.get(), ServantEntity.createAttributes().build());
        e.put(KIREI_ASSASSIN.get(), ServantEntity.createAttributes().build());
        e.put(LANCELOT_SABER.get(), ServantEntity.createAttributes().build());
        e.put(EMIYA_ASSASSIN.get(), ServantEntity.createAttributes().build());
        // Fate/stay night (Additional)
        e.put(SAKURA_ALTER.get(), ServantEntity.createAttributes().build());
        e.put(TAIGA.get(), ServantEntity.createAttributes().build());
        e.put(ZOUKEN.get(), ServantEntity.createAttributes().build());
        e.put(SHINJI.get(), ServantEntity.createAttributes().build());
        // Fate/Extra
        e.put(NERO.get(), ServantEntity.createAttributes().build());
        e.put(TAMAMO.get(), ServantEntity.createAttributes().build());
        e.put(ALTERA.get(), ServantEntity.createAttributes().build());
        e.put(GAWAIN.get(), ServantEntity.createAttributes().build());
        e.put(ROBIN_HOOD.get(), ServantEntity.createAttributes().build());
        // Fate/Apocrypha
        e.put(MORDRED.get(), ServantEntity.createAttributes().build());
        e.put(JEANNE.get(), ServantEntity.createAttributes().build());
        e.put(SIEGFRIED.get(), ServantEntity.createAttributes().build());
        e.put(KARNA.get(), ServantEntity.createAttributes().build());
        e.put(VLAD_APOCRYPHA.get(), ServantEntity.createAttributes().build());
        e.put(ACHILLES.get(), ServantEntity.createAttributes().build());
        e.put(ASTOLFO.get(), ServantEntity.createAttributes().build());
        e.put(FRAN.get(), ServantEntity.createAttributes().build());
        e.put(SEMIRAMIS.get(), ServantEntity.createAttributes().build());
        // Fate/Grand Order
        e.put(MASH.get(), ServantEntity.createAttributes().build());
        e.put(ORION.get(), ServantEntity.createAttributes().build());
        // Tsukihime / KnK / Mahoyo
        e.put(ARCUEID.get(), ServantEntity.createAttributes().build());
        e.put(SHIKI_TOHNO.get(), ServantEntity.createAttributes().build());
        e.put(SHIKI_RYOUGI.get(), ServantEntity.createAttributes().build());
        e.put(AOKO.get(), ServantEntity.createAttributes().build());
        e.put(CIEL.get(), ServantEntity.createAttributes().build());
        // Mahoyo / KnK (Additional)
        e.put(ALICE_KUONJI.get(), ServantEntity.createAttributes().build());
        e.put(TOUKO_AOZAKI.get(), ServantEntity.createAttributes().build());
        e.put(SOUJUUROU.get(), ServantEntity.createAttributes().build());
        e.put(ARAYA_SOUREN.get(), ServantEntity.createAttributes().build());
        // Fate/strange Fake (Additional)
        e.put(TSUBAKI.get(), ServantEntity.createAttributes().build());
        e.put(ZELRETCH.get(), ServantEntity.createAttributes().build());
        // Misc
        e.put(PEGASUS.get(), PegasusEntity.createAttributes().build());
        e.put(SPARTOI.get(), SpartoiEntity.createAttributes().build());
        e.put(PUPPET.get(), PuppetEntity.createAttributes(PuppetType.KICKSHAW).build());
        e.put(MAHOYO_CONSTRUCT.get(), MahoyoConstruct.attributes().build());
        e.put(ENFORCER.get(), EnforcerEntity.createAttributes().build());
        // Familiars
        e.put(WISP.get(), WispEntity.createAttributes().build());
        e.put(SHADE.get(), ShadeEntity.createAttributes().build());
        e.put(HOMUNCULUS.get(), HomunculusEntity.createAttributes().build());
        e.put(BONE_SOLDIER.get(), BoneSoldierEntity.createAttributes().build());
        e.put(SHADOW_BEAST.get(), ShadowBeastEntity.createAttributes().build());
        e.put(ELEMENTAL.get(), ElementalEntity.createAttributes().build());
        e.put(PHANTOM_BEAST.get(), PhantomBeastEntity.createAttributes(PhantomBeastEntity.BeastType.GRIFFIN).build());
        e.put(DRAGON_TOOTH_WARRIOR.get(), DragonToothWarriorEntity.createAttributes(DragonToothWarriorEntity.Rank.RECRUIT).build());
    }

    private GWEntities() {}
}
