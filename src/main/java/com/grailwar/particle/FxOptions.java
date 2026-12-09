package com.grailwar.particle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Generic tintable particle options shared by every Grail War particle type.
 *
 * @param color ARGB
 * @param size  quad size in blocks
 * @param life  lifetime in ticks
 * @param gravity gravity multiplier (negative rises)
 * @param drag  velocity multiplier per tick
 * @param flags see constants
 */
public record FxOptions(ParticleType<FxOptions> type, int color, float size, int life, float gravity, float drag, int flags)
        implements ParticleOptions {
    public static final int ADDITIVE = 1;
    public static final int EMISSIVE = 2;
    public static final int SHRINK = 4;
    public static final int GROW = 8;
    public static final int SPIN = 16;
    public static final int NO_COLLIDE = 32;
    public static final int FADE_IN = 64;
    public static final int FLICKER = 128;
    public static final int ANIMATED = 256;

    public static final int GLOWY = ADDITIVE | EMISSIVE | SHRINK | NO_COLLIDE;

    @Override
    public ParticleType<?> getType() {
        return type;
    }

    public static MapCodec<FxOptions> codec(ParticleType<FxOptions> type) {
        return RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.INT.fieldOf("color").forGetter(FxOptions::color),
                Codec.FLOAT.fieldOf("size").forGetter(FxOptions::size),
                Codec.INT.fieldOf("life").forGetter(FxOptions::life),
                Codec.FLOAT.optionalFieldOf("gravity", 0f).forGetter(FxOptions::gravity),
                Codec.FLOAT.optionalFieldOf("drag", 0.92f).forGetter(FxOptions::drag),
                Codec.INT.optionalFieldOf("flags", GLOWY).forGetter(FxOptions::flags)
        ).apply(i, (c, s, l, g, d, f) -> new FxOptions(type, c, s, l, g, d, f)));
    }

    public static StreamCodec<RegistryFriendlyByteBuf, FxOptions> streamCodec(ParticleType<FxOptions> type) {
        return StreamCodec.of((buf, o) -> {
            buf.writeInt(o.color);
            buf.writeFloat(o.size);
            buf.writeVarInt(o.life);
            buf.writeFloat(o.gravity);
            buf.writeFloat(o.drag);
            buf.writeVarInt(o.flags);
        }, buf -> new FxOptions(type, buf.readInt(), buf.readFloat(), buf.readVarInt(), buf.readFloat(), buf.readFloat(), buf.readVarInt()));
    }

    @SuppressWarnings("unused")
    private static final StreamCodec<ByteBuf, Integer> UNUSED = ByteBufCodecs.VAR_INT;
}
