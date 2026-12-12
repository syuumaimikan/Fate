package com.grailwar.registry;

import com.grailwar.GrailWar;
import com.grailwar.particle.FxParticleType;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class GWParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, GrailWar.MODID);

    public static final DeferredHolder<ParticleType<?>, FxParticleType> GLOW = reg("glow");
    public static final DeferredHolder<ParticleType<?>, FxParticleType> SPARK = reg("spark");
    public static final DeferredHolder<ParticleType<?>, FxParticleType> EMBER = reg("ember");
    public static final DeferredHolder<ParticleType<?>, FxParticleType> SMOKE = reg("smoke");
    public static final DeferredHolder<ParticleType<?>, FxParticleType> RING = reg("ring");
    public static final DeferredHolder<ParticleType<?>, FxParticleType> PETAL = reg("petal");
    public static final DeferredHolder<ParticleType<?>, FxParticleType> FEATHER = reg("feather");
    public static final DeferredHolder<ParticleType<?>, FxParticleType> RUNE = reg("rune");
    public static final DeferredHolder<ParticleType<?>, FxParticleType> SHARD = reg("shard");
    public static final DeferredHolder<ParticleType<?>, FxParticleType> FLAME = reg("flame");
    public static final DeferredHolder<ParticleType<?>, FxParticleType> WIND = reg("wind");
    public static final DeferredHolder<ParticleType<?>, FxParticleType> SLASH = reg("slash");

    // New cinematic particle types
    public static final DeferredHolder<ParticleType<?>, FxParticleType> MAGIC_RUNE_3D = reg("magic_rune_3d");
    public static final DeferredHolder<ParticleType<?>, FxParticleType> REALITY_TEAR = reg("reality_tear");
    public static final DeferredHolder<ParticleType<?>, FxParticleType> DIVINE_LIGHT = reg("divine_light");
    public static final DeferredHolder<ParticleType<?>, FxParticleType> CURSED_MUD = reg("cursed_mud");
    public static final DeferredHolder<ParticleType<?>, FxParticleType> HOLY_FEATHER = reg("holy_feather");
    public static final DeferredHolder<ParticleType<?>, FxParticleType> CHAIN_LINK = reg("chain_link");
    public static final DeferredHolder<ParticleType<?>, FxParticleType> SWORD_RIBBON = reg("sword_ribbon");
    public static final DeferredHolder<ParticleType<?>, FxParticleType> BLOOD_ROSE = reg("blood_rose");
    public static final DeferredHolder<ParticleType<?>, FxParticleType> STAR_FRAGMENT = reg("star_fragment");
    public static final DeferredHolder<ParticleType<?>, FxParticleType> VOID_PARTICLE = reg("void_particle");

    private static DeferredHolder<ParticleType<?>, FxParticleType> reg(String name) {
        return PARTICLES.register(name, FxParticleType::new);
    }

    private GWParticles() {}
}
