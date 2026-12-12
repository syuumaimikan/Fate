package com.grailwar.registry;

import com.grailwar.GrailWar;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class GWEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, GrailWar.MODID);

    /** Wound of the crimson thorn: prevents all healing. */
    public static final DeferredHolder<MobEffect, MobEffect> THORN_CURSE = EFFECTS.register("thorn_curse",
            () -> new SimpleEffect(MobEffectCategory.HARMFUL, 0x8B0000));
    /** Mystic eyes: the body turns to stone. */
    public static final DeferredHolder<MobEffect, MobEffect> PETRIFIED = EFFECTS.register("petrified",
            () -> new SimpleEffect(MobEffectCategory.HARMFUL, 0x9A9A9A)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, GrailWar.id("petrified_speed"), -0.85, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.ATTACK_SPEED, GrailWar.id("petrified_attack"), -0.7, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.JUMP_STRENGTH, GrailWar.id("petrified_jump"), -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    /** Chains of heaven: fully restrained. */
    public static final DeferredHolder<MobEffect, MobEffect> BOUND = EFFECTS.register("bound",
            () -> new SimpleEffect(MobEffectCategory.HARMFUL, 0xFFD34D)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, GrailWar.id("bound_speed"), -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.JUMP_STRENGTH, GrailWar.id("bound_jump"), -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    /** Command-seal empowerment (purely cosmetic marker; stats are applied by the servant). */
    public static final DeferredHolder<MobEffect, MobEffect> EMPOWERED = EFFECTS.register("empowered",
            () -> new SimpleEffect(MobEffectCategory.BENEFICIAL, 0xE0182D));
    public static final DeferredHolder<MobEffect, MobEffect> NP_POWER_UP = EFFECTS.register("np_power_up",
            () -> new SimpleEffect(MobEffectCategory.BENEFICIAL, 0xEBC965));
    public static final DeferredHolder<MobEffect, MobEffect> DEFENSE_DOWN = EFFECTS.register("defense_down",
            () -> new SimpleEffect(MobEffectCategory.HARMFUL, 0x706DE2));

    public static class SimpleEffect extends MobEffect {
        public SimpleEffect(MobEffectCategory cat, int color) {
            super(cat, color);
        }
    }

    private GWEffects() {}
}
