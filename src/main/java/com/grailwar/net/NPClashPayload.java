package com.grailwar.net;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import com.grailwar.GrailWar;

/** Server -> client: triggers the NP clash split-screen cinematic. */
public record NPClashPayload(
        int servantA, int servantB,
        double ax, double ay, double az,
        double bx, double by, double bz,
        int colorA, int colorB,
        int phase, // 0 = start, 1 = struggle, 2 = resolve (winner), 3 = resolve (draw)
        int winner, // servant id of winner, -1 for draw
        float front, // beam front position 0-1
        int duration,
        boolean enuma
) implements CustomPacketPayload {
    public static final Type<NPClashPayload> TYPE = new Type<>(GrailWar.id("np_clash"));

    // Split into three composites to work around StreamCodec.composite arity limit (max 6 fields)
    private record Data1a(int servantA, int servantB, double ax, double ay, double az) {}
    private record Data1b(double bx, double by, double bz, int colorA, int colorB) {}
    private record Data2(int phase, int winner, float front, int duration, boolean enuma) {}

    private static final StreamCodec<ByteBuf, Data1a> CODEC1A = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Data1a::servantA,
            ByteBufCodecs.VAR_INT, Data1a::servantB,
            ByteBufCodecs.DOUBLE, Data1a::ax,
            ByteBufCodecs.DOUBLE, Data1a::ay,
            ByteBufCodecs.DOUBLE, Data1a::az,
            Data1a::new
    );

    private static final StreamCodec<ByteBuf, Data1b> CODEC1B = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, Data1b::bx,
            ByteBufCodecs.DOUBLE, Data1b::by,
            ByteBufCodecs.DOUBLE, Data1b::bz,
            ByteBufCodecs.INT, Data1b::colorA,
            ByteBufCodecs.INT, Data1b::colorB,
            Data1b::new
    );

    private static final StreamCodec<ByteBuf, Data2> CODEC2 = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Data2::phase,
            ByteBufCodecs.VAR_INT, Data2::winner,
            ByteBufCodecs.FLOAT, Data2::front,
            ByteBufCodecs.VAR_INT, Data2::duration,
            ByteBufCodecs.BOOL, Data2::enuma,
            Data2::new
    );

    public static final StreamCodec<ByteBuf, NPClashPayload> CODEC = StreamCodec.composite(
            CODEC1A, NPClashPayload::data1a,
            CODEC1B, NPClashPayload::data1b,
            CODEC2, NPClashPayload::data2,
            (d1a, d1b, d2) -> new NPClashPayload(
                    d1a.servantA(), d1a.servantB(),
                    d1a.ax(), d1a.ay(), d1a.az(),
                    d1b.bx(), d1b.by(), d1b.bz(),
                    d1b.colorA(), d1b.colorB(),
                    d2.phase(), d2.winner(),
                    d2.front(), d2.duration(),
                    d2.enuma()
            )
    );

    private Data1a data1a() {
        return new Data1a(servantA, servantB, ax, ay, az);
    }

    private Data1b data1b() {
        return new Data1b(bx, by, bz, colorA, colorB);
    }

    private Data2 data2() {
        return new Data2(phase, winner, front, duration, enuma);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
