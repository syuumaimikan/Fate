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
 * never left.
 */
public final class StructureEncounters {
    public static final ResourceKey<Structure> EINZBERN_CASTLE = ResourceKey.create(Registries.STRUCTURE,
            ResourceLocation.fromNamespaceAndPath(GrailWar.MODID, "einzbern_castle"));

    private StructureEncounters() {
    }

    public static void tick(ServerPlayer p) {
        if (p.tickCount % 40 != 7 || p.isSpectator()) return;
        ServerLevel level = p.serverLevel();
        var structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(EINZBERN_CASTLE);
        if (structure == null) return;
        StructureStart start = level.structureManager().getStructureWithPieceAt(p.blockPosition(), structure);
        if (!start.isValid()) return;
        Claimed claimed = Claimed.get(level);
        if (!claimed.claim(start.getChunkPos().toLong())) return;
        guardian(p);
    }

    /** The castle's guardian rises in the courtyard. */
    public static void guardian(ServerPlayer p) {
        if (MasterManager.data(p).holds(ServantType.HERACLES)) return;
        p.displayClientMessage(Component.translatable("grailwar.encounter.einzbern").withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC), false);
        MasterManager.spawnRogueNear(p, ServantType.HERACLES);
    }

    /** Castles whose guardian has already risen, by the chunk their structure starts in. */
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
