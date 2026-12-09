package com.grailwar.registry;

import com.grailwar.GrailWar;
import com.grailwar.block.SummoningCircleBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class GWBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, GrailWar.MODID);

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SummoningCircleBlockEntity>> SUMMONING_CIRCLE =
            BLOCK_ENTITIES.register("summoning_circle",
                    () -> BlockEntityType.Builder.of(SummoningCircleBlockEntity::new, GWBlocks.SUMMONING_CIRCLE.get()).build(null));

    private GWBlockEntities() {}
}
