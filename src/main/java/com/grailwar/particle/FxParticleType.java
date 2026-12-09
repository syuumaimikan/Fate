package com.grailwar.particle;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

public class FxParticleType extends ParticleType<FxOptions> {
    private final MapCodec<FxOptions> codec;
    private final StreamCodec<RegistryFriendlyByteBuf, FxOptions> stream;

    public FxParticleType() {
        super(true);
        this.codec = FxOptions.codec(this);
        this.stream = FxOptions.streamCodec(this);
    }

    @Override
    public MapCodec<FxOptions> codec() {
        return codec;
    }

    @Override
    public StreamCodec<? super RegistryFriendlyByteBuf, FxOptions> streamCodec() {
        return stream;
    }

    /** Convenience factory. */
    public FxOptions opt(int argb, float size, int life) {
        return new FxOptions(this, argb, size, life, 0f, 0.92f, FxOptions.GLOWY);
    }

    public FxOptions opt(int argb, float size, int life, float gravity, float drag, int flags) {
        return new FxOptions(this, argb, size, life, gravity, drag, flags);
    }
}
