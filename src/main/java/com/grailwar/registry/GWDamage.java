package com.grailwar.registry;

import com.grailwar.GrailWar;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/** Data-driven damage types (see data/grailwar/damage_type). */
public final class GWDamage {
    public static final ResourceKey<DamageType> SERVANT = key("servant");
    public static final ResourceKey<DamageType> NOBLE_PHANTASM = key("noble_phantasm");
    public static final ResourceKey<DamageType> NERO_LAUS = key("nero_laus");
    public static final ResourceKey<DamageType> RULE_BREAKER = key("rule_breaker");
    public static final ResourceKey<DamageType> MYSTIC_DEATH = key("mystic_death");
    public static final ResourceKey<DamageType> MAGECRAFT = key("magecraft");
    public static final ResourceKey<DamageType> CURSE = key("curse");
    public static final ResourceKey<DamageType> PHYSICAL = key("physical");

    private static ResourceKey<DamageType> key(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, GrailWar.id(name));
    }

    public static DamageSource source(Level level, ResourceKey<DamageType> key, @Nullable Entity direct, @Nullable Entity cause) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key), direct, cause);
    }

    private GWDamage() {}
}
