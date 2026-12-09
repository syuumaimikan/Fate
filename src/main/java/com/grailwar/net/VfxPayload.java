package com.grailwar.net;

import com.grailwar.GrailWar;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** One client-side visual effect. Field meaning depends on {@code kind}; see {@link com.grailwar.vfx.VfxKind}. */
public record VfxPayload(int kind, double x, double y, double z, float dx, float dy, float dz,
                         float a, float b, float c, float d, int color, int color2, int duration,
                         int entity, int variant, String text) implements CustomPacketPayload {
    public static final Type<VfxPayload> TYPE = new Type<>(GrailWar.id("vfx"));
    public static final StreamCodec<ByteBuf, VfxPayload> CODEC = StreamCodec.of((raw, p) -> {
        FriendlyByteBuf b = new FriendlyByteBuf(raw);
        b.writeVarInt(p.kind);
        b.writeDouble(p.x);
        b.writeDouble(p.y);
        b.writeDouble(p.z);
        b.writeFloat(p.dx);
        b.writeFloat(p.dy);
        b.writeFloat(p.dz);
        b.writeFloat(p.a);
        b.writeFloat(p.b);
        b.writeFloat(p.c);
        b.writeFloat(p.d);
        b.writeInt(p.color);
        b.writeInt(p.color2);
        b.writeVarInt(p.duration);
        b.writeVarInt(p.entity);
        b.writeVarInt(p.variant);
        b.writeUtf(p.text, 256);
    }, raw -> {
        FriendlyByteBuf b = new FriendlyByteBuf(raw);
        return new VfxPayload(b.readVarInt(), b.readDouble(), b.readDouble(), b.readDouble(), b.readFloat(), b.readFloat(), b.readFloat(),
                b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readInt(), b.readInt(), b.readVarInt(), b.readVarInt(),
                b.readVarInt(), b.readUtf(256));
    });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
