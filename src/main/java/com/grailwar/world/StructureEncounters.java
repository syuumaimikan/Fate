package com.grailwar.world;

import com.grailwar.GrailWar;
import com.grailwar.core.ServantType;
import com.grailwar.master.MasterManager;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Places in the world that are not empty: the first Master to walk into an Einzbern castle finds that its Berserker
 * never left, a ruined workshop still has a Caster haunting it, a chapel has an executor hunting heretics, the temple's
 * gate has its Assassin, the puppet workshop its puppeteer, and Snowfield's outpost has caught a false Servant.
 */
public final class StructureEncounters {
    public static final ResourceKey<Structure> EINZBERN_CASTLE = ResourceKey.create(Registries.STRUCTURE,
            ResourceLocation.fromNamespaceAndPath(GrailWar.MODID, "einzbern_castle"));

    public static final ResourceKey<Structure> MAGUS_WORKSHOP = ResourceKey.create(Registries.STRUCTURE,
            ResourceLocation.fromNamespaceAndPath(GrailWar.MODID, "magus_workshop"));
    public static final ResourceKey<Structure> CHURCH_CHAPEL = ResourceKey.create(Registries.STRUCTURE,
            ResourceLocation.fromNamespaceAndPath(GrailWar.MODID, "church_chapel"));
    public static final ResourceKey<Structure> RYUUDOU_TEMPLE = ResourceKey.create(Registries.STRUCTURE,
            ResourceLocation.fromNamespaceAndPath(GrailWar.MODID, "ryuudou_temple"));
    public static final ResourceKey<Structure> PUPPET_WORKSHOP = ResourceKey.create(Registries.STRUCTURE,
            ResourceLocation.fromNamespaceAndPath(GrailWar.MODID, "misaki_puppet_workshop"));
    public static final ResourceKey<Structure> SNOWFIELD_OUTPOST = ResourceKey.create(Registries.STRUCTURE,
            ResourceLocation.fromNamespaceAndPath(GrailWar.MODID, "snowfield_outpost"));
    public static final ResourceKey<Structure> TOHSAKA_MANSION = ResourceKey.create(Registries.STRUCTURE,
            ResourceLocation.fromNamespaceAndPath(GrailWar.MODID, "tohsaka_mansion"));
    public static final ResourceKey<Structure> MATOU_MANSION = ResourceKey.create(Registries.STRUCTURE,
            ResourceLocation.fromNamespaceAndPath(GrailWar.MODID, "matou_mansion"));
    public static final ResourceKey<Structure> EMIYA_RESIDENCE = ResourceKey.create(Registries.STRUCTURE,
            ResourceLocation.fromNamespaceAndPath(GrailWar.MODID, "emiya_residence"));
    public static final ResourceKey<Structure> TOHNO_MANSION = ResourceKey.create(Registries.STRUCTURE,
            ResourceLocation.fromNamespaceAndPath(GrailWar.MODID, "tohno_mansion"));
    public static final ResourceKey<Structure> KUONJI_MANSION = ResourceKey.create(Registries.STRUCTURE,
            ResourceLocation.fromNamespaceAndPath(GrailWar.MODID, "kuonji_mansion"));

    private StructureEncounters() {
    }

    public static void tick(ServerPlayer p) {
        if (p.tickCount % 40 != 7 || p.isSpectator()) return;
        if (entered(p, EINZBERN_CASTLE, 0)) guardian(p);
        else if (entered(p, MAGUS_WORKSHOP, 1)) workshopCaster(p);
        else if (entered(p, CHURCH_CHAPEL, 2)) executor(p);
        else if (entered(p, RYUUDOU_TEMPLE, 3)) gatekeeper(p);
        else if (entered(p, PUPPET_WORKSHOP, 4)) puppeteer(p);
        else if (entered(p, SNOWFIELD_OUTPOST, 5)) falseServant(p);
        else if (entered(p, TOHSAKA_MANSION, 6)) heiress(p);
        else if (entered(p, MATOU_MANSION, 7)) matouDaughter(p);
        else if (entered(p, EMIYA_RESIDENCE, 8)) emiyaHouse(p);
        else if (entered(p, TOHNO_MANSION, 9)) tohnoHouse(p);
        else if (entered(p, KUONJI_MANSION, 10)) kuonjiHouse(p);
    }

    /** Whether the player stands in a structure of this kind that nobody has set foot in before. */
    private static boolean entered(ServerPlayer p, ResourceKey<Structure> key, int kind) {
        ServerLevel level = p.serverLevel();
        var structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(key);
        if (structure == null) return false;
        StructureStart start = level.structureManager().getStructureWithPieceAt(p.blockPosition(), structure);
        if (!start.isValid()) return false;
        // the castle keeps the bare chunk key it has always used; the others are told apart by their kind
        return Claimed.get(level).claim(start.getChunkPos().toLong() ^ ((long) kind << 61));
    }

    /** A Caster whose Master is long gone still keeps the workshop's ritual circle. */
    public static void workshopCaster(ServerPlayer p) {
        var md = MasterManager.data(p);
        java.util.List<ServantType> casters = java.util.Arrays.stream(ServantType.values())
                .filter(t -> t.servantClass == com.grailwar.core.ServantClass.CASTER && !md.holds(t) && !t.answersCounterfeitGrail())
                .toList();
        if (casters.isEmpty()) return;
        ServantType type = casters.get(p.getRandom().nextInt(casters.size()));
        p.displayClientMessage(Component.translatable("grailwar.encounter.workshop").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC), false);
        MasterManager.spawnRogueNear(p, type);
    }

    /** The Church has sent its executor ahead of the Master. */
    public static void executor(ServerPlayer p) {
        if (MasterManager.data(p).holds(ServantType.CIEL)) return;
        p.displayClientMessage(Component.translatable("grailwar.encounter.chapel").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), false);
        MasterManager.spawnRogueNear(p, ServantType.CIEL);
    }

    /** The Assassin bound to the temple's mountain gate bars the stone steps. */
    public static void gatekeeper(ServerPlayer p) {
        if (MasterManager.data(p).holds(ServantType.KOJIRO)) return;
        p.displayClientMessage(Component.translatable("grailwar.encounter.temple").withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC), false);
        MasterManager.spawnRogueNear(p, ServantType.KOJIRO);
    }

    /** The puppeteer who keeps the workshop was never only one of her dolls. */
    public static void puppeteer(ServerPlayer p) {
        if (MasterManager.data(p).holds(ServantType.TOUKO_AOZAKI)) return;
        p.displayClientMessage(Component.translatable("grailwar.encounter.puppets").withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC), false);
        MasterManager.spawnRogueNear(p, ServantType.TOUKO_AOZAKI);
    }

    /** The outpost's instruments caught a false Servant answering the counterfeit Grail. */
    public static void falseServant(ServerPlayer p) {
        var md = MasterManager.data(p);
        java.util.List<ServantType> fakes = java.util.Arrays.stream(ServantType.values())
                .filter(t -> t.answersCounterfeitGrail() && !md.holds(t))
                .toList();
        if (fakes.isEmpty()) return;
        p.displayClientMessage(Component.translatable("grailwar.encounter.outpost").withStyle(ChatFormatting.RED, ChatFormatting.ITALIC), false);
        MasterManager.spawnRogueNear(p, fakes.get(p.getRandom().nextInt(fakes.size())));
    }

    /** The castle's guardian rises in the courtyard, and the little lady of the house is with him. */
    public static void guardian(ServerPlayer p) {
        if (MasterManager.data(p).holds(ServantType.HERACLES)) return;
        p.displayClientMessage(Component.translatable("grailwar.encounter.einzbern").withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC), false);
        if (com.grailwar.war.RivalMasters.appear(p, com.grailwar.entity.master.RivalMasterEntity.Rival.ILLYA, 12) == null) {
            MasterManager.spawnRogueNear(p, ServantType.HERACLES);
        }
    }

    /** The heir of the house has been watching the gate from the roof, with her Archer beside her. */
    public static void heiress(ServerPlayer p) {
        if (MasterManager.data(p).holds(ServantType.EMIYA)) return;
        p.displayClientMessage(Component.translatable("grailwar.encounter.tohsaka").withStyle(ChatFormatting.RED, ChatFormatting.ITALIC), false);
        if (com.grailwar.war.RivalMasters.appear(p, com.grailwar.entity.master.RivalMasterEntity.Rival.RIN, 10) == null) {
            MasterManager.spawnRogueNear(p, ServantType.EMIYA);
        }
    }

    /** The house's daughter comes up from the cellar, and her Rider with her. */
    public static void matouDaughter(ServerPlayer p) {
        if (MasterManager.data(p).holds(ServantType.MEDUSA)) return;
        p.displayClientMessage(Component.translatable("grailwar.encounter.matou").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC), false);
        if (com.grailwar.war.RivalMasters.appear(p, com.grailwar.entity.master.RivalMasterEntity.Rival.SAKURA, 10) == null) {
            MasterManager.spawnRogueNear(p, ServantType.MEDUSA);
        }
    }

    /**
     * The Emiya house. By night the storehouse door stands open and a knight in silver and blue waits in the old
     * circle; by day the only one about is the tiger in the dojo.
     */
    public static void emiyaHouse(ServerPlayer p) {
        boolean night = p.level().isNight();
        ServantType who = night ? ServantType.ARTHUR : ServantType.TAIGA;
        if (MasterManager.data(p).holds(who)) return;
        p.displayClientMessage(Component.translatable(night ? "grailwar.encounter.emiya.night" : "grailwar.encounter.emiya.day")
                .withStyle(night ? ChatFormatting.AQUA : ChatFormatting.GOLD, ChatFormatting.ITALIC), false);
        MasterManager.spawnRogueNear(p, who);
    }

    /**
     * The Tohno house. By day the eldest son walks the forest path from the annex, a folding knife turning in his
     * fingers; by night a woman in white sits on his windowsill, as she has a habit of doing.
     */
    public static void tohnoHouse(ServerPlayer p) {
        boolean night = p.level().isNight();
        ServantType who = night ? ServantType.ARCUEID : ServantType.SHIKI_TOHNO;
        if (MasterManager.data(p).holds(who)) return;
        p.displayClientMessage(Component.translatable(night ? "grailwar.encounter.tohno.night" : "grailwar.encounter.tohno.day")
                .withStyle(night ? ChatFormatting.WHITE : ChatFormatting.BLUE, ChatFormatting.ITALIC), false);
        MasterManager.spawnRogueNear(p, who);
    }

    /**
     * The Kuonji house on the hill. By day its young mistress takes her tea in the garden pavilion; by night the
     * lodger comes home up the slope. Whoever is not about, the boy who came to live there last is.
     */
    public static void kuonjiHouse(ServerPlayer p) {
        boolean night = p.level().isNight();
        var md = MasterManager.data(p);
        ServantType who = night ? ServantType.AOKO : ServantType.ALICE_KUONJI;
        String line = night ? "grailwar.encounter.kuonji.night" : "grailwar.encounter.kuonji.day";
        if (md.holds(who)) {
            who = ServantType.SOUJUUROU;
            line = "grailwar.encounter.kuonji.lodger";
            if (md.holds(who)) return;
        }
        p.displayClientMessage(Component.translatable(line).withStyle(night ? ChatFormatting.AQUA : ChatFormatting.BLUE, ChatFormatting.ITALIC), false);
        MasterManager.spawnRogueNear(p, who);
    }

    /** Structures whose encounter has already happened, by the chunk their structure starts in. */
    static final class Claimed extends SavedData {
        private final LongOpenHashSet chunks = new LongOpenHashSet();

        static Claimed get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Claimed::new, Claimed::load, null), "grailwar_encounters");
        }

        static Claimed load(CompoundTag tag, HolderLookup.Provider lookup) {
            Claimed c = new Claimed();
            for (long l : tag.getLongArray("Claimed")) c.chunks.add(l);
            return c;
        }

        boolean claim(long chunk) {
            if (!chunks.add(chunk)) return false;
            setDirty();
            return true;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
            tag.put("Claimed", new LongArrayTag(chunks.toLongArray()));
            return tag;
        }
    }
}
