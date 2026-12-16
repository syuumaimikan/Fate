package com.grailwar.net;

import com.grailwar.GrailWar;
import com.grailwar.master.MasterManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.UUID;
import java.util.Optional;
import javax.annotation.Nullable;

public final class GWNetwork {

    public static void register(RegisterPayloadHandlersEvent e) {
        PayloadRegistrar r = e.registrar("1");
        r.playToClient(MasterSync.TYPE, MasterSync.CODEC, (p, ctx) -> ctx.enqueueWork(() -> com.grailwar.client.ClientPayloads.masterSync(p)));
        r.playToClient(VfxPayload.TYPE, VfxPayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> com.grailwar.client.ClientPayloads.vfx(p)));
        r.playToClient(WarSync.TYPE, WarSync.CODEC, (p, ctx) -> ctx.enqueueWork(() -> com.grailwar.client.ClientPayloads.warSync(p)));
        r.playToClient(MusicZone.TYPE, MusicZone.CODEC, (p, ctx) -> ctx.enqueueWork(() -> com.grailwar.client.ClientPayloads.musicZone(p)));
        r.playToClient(NPClashPayload.TYPE, NPClashPayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> com.grailwar.client.ClientPayloads.npClash(p)));
        r.playToServer(ServantCommand.TYPE, ServantCommand.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) MasterManager.handleCommand(sp, p.action(), p.target());
        }));
        r.playToServer(SealOrder.TYPE, SealOrder.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) MasterManager.useCommandSeal(sp, p.order());
        }));
        r.playToServer(GrailWish.TYPE, GrailWish.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) MasterManager.grantWish(sp, p.wish());
        }));
        r.playToServer(ContractRogue.TYPE, ContractRogue.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) MasterManager.contractRogue(sp, p.servantId());
        }));
        r.playToServer(SwitchServant.TYPE, SwitchServant.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) MasterManager.switchServant(sp, p.index());
        }));
        r.playToServer(CastSpell.TYPE, CastSpell.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) {
                com.grailwar.magus.MagusManager.cast(sp, p.spell() < 0 ? null : com.grailwar.magus.Spell.byOrdinal(p.spell()), p.alt());
            }
        }));
        r.playToServer(SelectSpell.TYPE, SelectSpell.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) com.grailwar.magus.MagusManager.select(sp, p.spell());
        }));
    }

    // ------------------------------------------------------------------ payloads

    /** Which scored place the player is standing in (see {@link com.grailwar.world.MusicZones}): 0 none, 1 the Misaki amusement park. */
    public record MusicZone(int zone) implements CustomPacketPayload {
        public static final Type<MusicZone> TYPE = new Type<>(GrailWar.id("music_zone"));
        public static final StreamCodec<ByteBuf, MusicZone> CODEC = ByteBufCodecs.VAR_INT.map(MusicZone::new, MusicZone::zone);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
    public record MasterSync(CompoundTag tag) implements CustomPacketPayload {
        public static final Type<MasterSync> TYPE = new Type<>(GrailWar.id("master_sync"));
        public static final StreamCodec<ByteBuf, MasterSync> CODEC = ByteBufCodecs.COMPOUND_TAG.map(MasterSync::new, MasterSync::tag);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Client -> server servant orders. */
    public record ServantCommand(int action, int target) implements CustomPacketPayload {
        public static final int NOBLE_PHANTASM = 0, STANCE = 1, SPIRIT_FORM = 2, ATTACK = 3, SKILL_1 = 4, SKILL_2 = 5, SKILL_3 = 6,
                BASIC = 7, DASH = 8, JUMP = 9, POSSESS = 10, BASIC_ADVANCE = 11, BASIC_LEFT = 12, BASIC_RIGHT = 13;
        /** {@code SKILL_SLOT + n}: the n-th technique of the Servant, however many it has. */
        public static final int SKILL_SLOT = 100;
        public static final Type<ServantCommand> TYPE = new Type<>(GrailWar.id("servant_command"));
        public static final StreamCodec<ByteBuf, ServantCommand> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, ServantCommand::action, ByteBufCodecs.VAR_INT, ServantCommand::target, ServantCommand::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record SealOrder(int order) implements CustomPacketPayload {
        public static final int COME = 0, UNLEASH = 1, EMPOWER = 2, RESTORE = 3;
        public static final Type<SealOrder> TYPE = new Type<>(GrailWar.id("seal_order"));
        public static final StreamCodec<ByteBuf, SealOrder> CODEC = ByteBufCodecs.VAR_INT.map(SealOrder::new, SealOrder::order);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record GrailWish(int wish) implements CustomPacketPayload {
        public static final Type<GrailWish> TYPE = new Type<>(GrailWar.id("grail_wish"));
        public static final StreamCodec<ByteBuf, GrailWish> CODEC = ByteBufCodecs.VAR_INT.map(GrailWish::new, GrailWish::wish);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Client -> server: attempt to contract with a rogue servant. */
    /** Client -> server: work a craft (-1 = the selected one); {@code alt} when cast while sneaking. */
    public record CastSpell(int spell, boolean alt) implements CustomPacketPayload {
        public static final Type<CastSpell> TYPE = new Type<>(GrailWar.id("cast_spell"));
        public static final StreamCodec<ByteBuf, CastSpell> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, CastSpell::spell, ByteBufCodecs.BOOL, CastSpell::alt, CastSpell::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Client -> server: choose which craft the cast key works. */
    public record SelectSpell(int spell) implements CustomPacketPayload {
        public static final Type<SelectSpell> TYPE = new Type<>(GrailWar.id("select_spell"));
        public static final StreamCodec<ByteBuf, SelectSpell> CODEC = ByteBufCodecs.VAR_INT.map(SelectSpell::new, SelectSpell::spell);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Call back the Servant waiting at this place in the Master's reserve. */
    public record SwitchServant(int index) implements CustomPacketPayload {
        public static final Type<SwitchServant> TYPE = new Type<>(GrailWar.id("switch_servant"));
        public static final StreamCodec<ByteBuf, SwitchServant> CODEC = ByteBufCodecs.VAR_INT.map(SwitchServant::new, SwitchServant::index);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ContractRogue(int servantId) implements CustomPacketPayload {
        public static final Type<ContractRogue> TYPE = new Type<>(GrailWar.id("contract_rogue"));
        public static final StreamCodec<ByteBuf, ContractRogue> CODEC = ByteBufCodecs.VAR_INT.map(ContractRogue::new, ContractRogue::servantId);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Server -> client: Holy Grail War state sync. */
    public record WarSync(String phase, int phaseTimer, int participants, boolean grailSpawned, long grailPos, @Nullable UUID winner,
                           boolean alive, boolean servantAlive, int kills, int servantDeaths) implements CustomPacketPayload {
        public static final Type<WarSync> TYPE = new Type<>(GrailWar.id("war_sync"));
        private static final StreamCodec<ByteBuf, UUID> UUID_CODEC = new StreamCodec<>() {
            @Override
            public UUID decode(ByteBuf buf) {
                return new UUID(buf.readLong(), buf.readLong());
            }
            @Override
            public void encode(ByteBuf buf, UUID value) {
                buf.writeLong(value.getMostSignificantBits());
                buf.writeLong(value.getLeastSignificantBits());
            }
        };
        public static final StreamCodec<ByteBuf, WarSync> CODEC = new StreamCodec<>() {
            @Override
            public WarSync decode(ByteBuf buf) {
                String phase = ByteBufCodecs.STRING_UTF8.decode(buf);
                int phaseTimer = ByteBufCodecs.VAR_INT.decode(buf);
                int participants = ByteBufCodecs.VAR_INT.decode(buf);
                boolean grailSpawned = ByteBufCodecs.BOOL.decode(buf);
                long grailPos = ByteBufCodecs.VAR_LONG.decode(buf);
                Optional<UUID> winnerOpt = ByteBufCodecs.optional(UUID_CODEC).decode(buf);
                UUID winner = winnerOpt.orElse(null);
                boolean alive = ByteBufCodecs.BOOL.decode(buf);
                boolean servantAlive = ByteBufCodecs.BOOL.decode(buf);
                int kills = ByteBufCodecs.VAR_INT.decode(buf);
                int servantDeaths = ByteBufCodecs.VAR_INT.decode(buf);
                return new WarSync(phase, phaseTimer, participants, grailSpawned, grailPos, winner, alive, servantAlive, kills, servantDeaths);
            }
            @Override
            public void encode(ByteBuf buf, WarSync value) {
                ByteBufCodecs.STRING_UTF8.encode(buf, value.phase());
                ByteBufCodecs.VAR_INT.encode(buf, value.phaseTimer());
                ByteBufCodecs.VAR_INT.encode(buf, value.participants());
                ByteBufCodecs.BOOL.encode(buf, value.grailSpawned());
                ByteBufCodecs.VAR_LONG.encode(buf, value.grailPos());
                ByteBufCodecs.optional(UUID_CODEC).encode(buf, Optional.ofNullable(value.winner()));
                ByteBufCodecs.BOOL.encode(buf, value.alive());
                ByteBufCodecs.BOOL.encode(buf, value.servantAlive());
                ByteBufCodecs.VAR_INT.encode(buf, value.kills());
                ByteBufCodecs.VAR_INT.encode(buf, value.servantDeaths());
            }
        };

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    @SuppressWarnings("unused")
    private static final StreamCodec<RegistryFriendlyByteBuf, Integer> KEEP = ByteBufCodecs.VAR_INT.cast();

    private GWNetwork() {}
}
