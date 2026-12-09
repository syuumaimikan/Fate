package com.grailwar.entity.master;

import com.grailwar.GrailWar;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class MasterEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, GrailWar.MODID);

    // Fate/stay night Masters
    public static final DeferredHolder<EntityType<?>, EntityType<ShirouEntity>> SHIROU = master("shirou", ShirouEntity::new, 0.6f, 1.75f);
    public static final DeferredHolder<EntityType<?>, EntityType<RinEntity>> RIN = master("rin", RinEntity::new, 0.6f, 1.65f);
    public static final DeferredHolder<EntityType<?>, EntityType<KiritsuguEntity>> KIRITSUGU = master("kiritsugu", KiritsuguEntity::new, 0.6f, 1.75f);
    public static final DeferredHolder<EntityType<?>, EntityType<WaverEntity>> WAVER = master("waver", WaverEntity::new, 0.6f, 1.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<SakuraEntity>> SAKURA = master("sakura", SakuraEntity::new, 0.6f, 1.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<IllyaEntity>> ILLYA = master("illya", IllyaEntity::new, 0.5f, 1.4f);
    public static final DeferredHolder<EntityType<?>, EntityType<KireiEntity>> KIREI = master("kirei", KireiEntity::new, 0.6f, 1.85f);
    public static final DeferredHolder<EntityType<?>, EntityType<ZoukenMasterEntity>> ZOUKEN_MASTER = master("zouken_master", ZoukenMasterEntity::new, 0.6f, 1.5f);
    public static final DeferredHolder<EntityType<?>, EntityType<ShinjiMasterEntity>> SHINJI_MASTER = master("shinji_master", ShinjiMasterEntity::new, 0.6f, 1.65f);
    public static final DeferredHolder<EntityType<?>, EntityType<BazettEntity>> BAZETT = master("bazett", BazettEntity::new, 0.6f, 1.7f);
    public static final DeferredHolder<EntityType<?>, EntityType<LuviaEntity>> LUVIA = master("luvia", LuviaEntity::new, 0.6f, 1.65f);

    // Fate/Zero Masters
    public static final DeferredHolder<EntityType<?>, EntityType<KaynethEntity>> KAYNETH = master("kayneth", KaynethEntity::new, 0.6f, 1.8f);
    public static final DeferredHolder<EntityType<?>, EntityType<SolaEntity>> SOLA = master("sola", SolaEntity::new, 0.6f, 1.65f);
    public static final DeferredHolder<EntityType<?>, EntityType<UryuuEntity>> URYUU = master("uryuu", UryuuEntity::new, 0.6f, 1.75f);
    public static final DeferredHolder<EntityType<?>, EntityType<CasterMasterEntity>> CASTER_MASTER = master("caster_master", CasterMasterEntity::new, 0.6f, 1.75f);

    // Fate/Apocrypha Masters
    public static final DeferredHolder<EntityType<?>, EntityType<DarnicEntity>> DARNIC = master("darnic", DarnicEntity::new, 0.6f, 1.7f);
    public static final DeferredHolder<EntityType<?>, EntityType<FioreEntity>> FIORE = master("fiore", FioreEntity::new, 0.5f, 1.5f);
    public static final DeferredHolder<EntityType<?>, EntityType<CaulesEntity>> CAULES = master("caules", CaulesEntity::new, 0.6f, 1.7f);
    public static final DeferredHolder<EntityType<?>, EntityType<GordesEntity>> GORDES = master("gordes", GordesEntity::new, 0.7f, 1.85f);
    public static final DeferredHolder<EntityType<?>, EntityType<RocheEntity>> ROCHE = master("roche", RocheEntity::new, 0.6f, 1.75f);

    // Fate/Extra Masters
    public static final DeferredHolder<EntityType<?>, EntityType<HakunoEntity>> HAKUNO = master("hakuno", HakunoEntity::new, 0.6f, 1.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<LeonardoEntity>> LEONARDO = master("leonardo", LeonardoEntity::new, 0.6f, 1.7f);
    public static final DeferredHolder<EntityType<?>, EntityType<GatouEntity>> GATOU = master("gatou", GatouEntity::new, 0.7f, 1.85f);
    public static final DeferredHolder<EntityType<?>, EntityType<JuliusEntity>> JULIUS = master("julius", JuliusEntity::new, 0.6f, 1.8f);
    public static final DeferredHolder<EntityType<?>, EntityType<AliceEntity>> ALICE = master("alice", AliceEntity::new, 0.5f, 1.4f);

    // Fate/strange Fake Masters
    public static final DeferredHolder<EntityType<?>, EntityType<AyakaEntity>> AYAKA = master("ayaka", AyakaEntity::new, 0.6f, 1.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<FlatEntity>> FLAT = master("flat", FlatEntity::new, 0.5f, 1.5f);
    public static final DeferredHolder<EntityType<?>, EntityType<OrlandoEntity>> ORLANDO = master("orlando", OrlandoEntity::new, 0.6f, 1.85f);
    public static final DeferredHolder<EntityType<?>, EntityType<HansEntity>> HANS = master("hans", HansEntity::new, 0.6f, 1.7f);
    public static final DeferredHolder<EntityType<?>, EntityType<JohnEntity>> JOHN = master("john", JohnEntity::new, 0.6f, 1.8f);
    public static final DeferredHolder<EntityType<?>, EntityType<SigmaEntity>> SIGMA = master("sigma", SigmaEntity::new, 0.6f, 1.65f);

    // Tsukihime/KnK Masters
    public static final DeferredHolder<EntityType<?>, EntityType<ShikiMasterEntity>> SHIKI_MASTER = master("shiki_master", ShikiMasterEntity::new, 0.6f, 1.75f);
    public static final DeferredHolder<EntityType<?>, EntityType<AokoMasterEntity>> AOKO_MASTER = master("aoko_master", AokoMasterEntity::new, 0.6f, 1.65f);
    public static final DeferredHolder<EntityType<?>, EntityType<ToukoEntity>> TOUKO = master("touko", ToukoEntity::new, 0.6f, 1.7f);

    private static <T extends MasterEntity> DeferredHolder<EntityType<?>, EntityType<T>> master(String name, EntityType.EntityFactory<T> f, float w, float h) {
        return ENTITIES.register(name, () -> EntityType.Builder.of(f, MobCategory.MISC).sized(w, h)
                .clientTrackingRange(16).updateInterval(2).build(name));
    }

    public static void registerAttributes(net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent e) {
        e.put(SHIROU.get(), ShirouEntity.createMasterAttributes().build());
        e.put(RIN.get(), RinEntity.createMasterAttributes().build());
        e.put(KIRITSUGU.get(), KiritsuguEntity.createMasterAttributes().build());
        e.put(WAVER.get(), WaverEntity.createMasterAttributes().build());
        e.put(SAKURA.get(), SakuraEntity.createMasterAttributes().build());
        e.put(ILLYA.get(), IllyaEntity.createMasterAttributes().build());
        e.put(KIREI.get(), KireiEntity.createMasterAttributes().build());
        e.put(ZOUKEN_MASTER.get(), ZoukenMasterEntity.createMasterAttributes().build());
        e.put(SHINJI_MASTER.get(), ShinjiMasterEntity.createMasterAttributes().build());
        e.put(BAZETT.get(), BazettEntity.createMasterAttributes().build());
        e.put(LUVIA.get(), LuviaEntity.createMasterAttributes().build());
        e.put(KAYNETH.get(), KaynethEntity.createMasterAttributes().build());
        e.put(SOLA.get(), SolaEntity.createMasterAttributes().build());
        e.put(URYUU.get(), UryuuEntity.createMasterAttributes().build());
        e.put(CASTER_MASTER.get(), CasterMasterEntity.createMasterAttributes().build());
        e.put(DARNIC.get(), DarnicEntity.createMasterAttributes().build());
        e.put(FIORE.get(), FioreEntity.createMasterAttributes().build());
        e.put(CAULES.get(), CaulesEntity.createMasterAttributes().build());
        e.put(GORDES.get(), GordesEntity.createMasterAttributes().build());
        e.put(ROCHE.get(), RocheEntity.createMasterAttributes().build());
        e.put(HAKUNO.get(), HakunoEntity.createMasterAttributes().build());
        e.put(LEONARDO.get(), LeonardoEntity.createMasterAttributes().build());
        e.put(GATOU.get(), GatouEntity.createMasterAttributes().build());
        e.put(JULIUS.get(), JuliusEntity.createMasterAttributes().build());
        e.put(ALICE.get(), AliceEntity.createMasterAttributes().build());
        e.put(AYAKA.get(), AyakaEntity.createMasterAttributes().build());
        e.put(FLAT.get(), FlatEntity.createMasterAttributes().build());
        e.put(ORLANDO.get(), OrlandoEntity.createMasterAttributes().build());
        e.put(HANS.get(), HansEntity.createMasterAttributes().build());
        e.put(JOHN.get(), JohnEntity.createMasterAttributes().build());
        e.put(SIGMA.get(), SigmaEntity.createMasterAttributes().build());
        e.put(SHIKI_MASTER.get(), ShikiMasterEntity.createMasterAttributes().build());
        e.put(AOKO_MASTER.get(), AokoMasterEntity.createMasterAttributes().build());
        e.put(TOUKO.get(), ToukoEntity.createMasterAttributes().build());
    }

    private MasterEntities() {}
}