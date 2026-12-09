package com.grailwar.registry;

import com.grailwar.GrailWar;
import com.grailwar.block.SummoningCircleBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class GWBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(GrailWar.MODID);

    public static final DeferredBlock<Block> SUMMONING_CIRCLE = BLOCKS.register("summoning_circle",
            () -> new SummoningCircleBlock(BlockBehaviour.Properties.of()
                    .noCollission().instabreak().noOcclusion().sound(SoundType.SAND)
                    .pushReaction(PushReaction.DESTROY).lightLevel(s -> 6)));

    private GWBlocks() {}
}
