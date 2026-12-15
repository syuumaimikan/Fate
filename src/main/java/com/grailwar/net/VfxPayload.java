package com.grailwar.net;

import com.grailwar.GrailWar;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** One client-side visual effect. Field meaning depends on {@code kind}; see {@link com.grailwar.vfx.VfxKind}. */
public record VfxPayload(int kind, double x, double y, double z, float dx, float dy, float dz,
                         float a, float b, float c, float d, int color, int color2, int duration,
                         int entity, int variant, String text,
                         // Screen effect parameters (optional, default 0)
                         float screenShake, float timeScale, float chromaticAberration, float vignetteStrength,
                         float radialDistortion, float directionalDistortion, float distortionCenterX, float distortionCenterY,
                         float hitPause, float screenFlash, float numberPopup, int soundLayer,
                         // size multiplier for the whole effect (Noble Phantasm scale), 1 = as authored
                         float scale) implements CustomPacketPayload {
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
        // Screen effects
        b.writeFloat(p.screenShake);
        b.writeFloat(p.timeScale);
        b.writeFloat(p.chromaticAberration);
        b.writeFloat(p.vignetteStrength);
        b.writeFloat(p.radialDistortion);
        b.writeFloat(p.directionalDistortion);
        b.writeFloat(p.distortionCenterX);
        b.writeFloat(p.distortionCenterY);
        b.writeFloat(p.hitPause);
        b.writeFloat(p.screenFlash);
        b.writeFloat(p.numberPopup);
        b.writeVarInt(p.soundLayer);
        b.writeFloat(p.scale);
    }, raw -> {
        FriendlyByteBuf b = new FriendlyByteBuf(raw);
        return new VfxPayload(
                b.readVarInt(), b.readDouble(), b.readDouble(), b.readDouble(),
                b.readFloat(), b.readFloat(), b.readFloat(),
                b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(),
                b.readInt(), b.readInt(), b.readVarInt(), b.readVarInt(),
                b.readVarInt(), b.readUtf(256),
                b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(),
                b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(),
                b.readFloat(), b.readFloat(), b.readFloat(), b.readVarInt(),
                b.readFloat()
        );
    });

    // Backward compatibility constructor
    public VfxPayload(int kind, double x, double y, double z, float dx, float dy, float dz,
                      float a, float b, float c, float d, int color, int color2, int duration,
                      int entity, int variant, String text) {
        this(kind, x, y, z, dx, dy, dz, a, b, c, d, color, color2, duration, entity, variant, text,
                0, 1, 0, 0, 0, 0, 0.5f, 0.5f, 0, 0, 0, 0, 1f);
    }

    /** The same effect drawn {@code s} times larger about its origin. */
    public VfxPayload scaled(float s) {
        return new VfxPayload(kind, x, y, z, dx, dy, dz, a, b, c, d, color, color2, duration, entity, variant, text,
                screenShake, timeScale, chromaticAberration, vignetteStrength, radialDistortion, directionalDistortion,
                distortionCenterX, distortionCenterY, hitPause, screenFlash, numberPopup, soundLayer, s);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
