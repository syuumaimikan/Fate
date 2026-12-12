package com.grailwar.registry;

import com.grailwar.GrailWar;
import com.grailwar.block.LeylineAnchorBlock;
import com.grailwar.block.MahoyoMarkerBlock;
import com.grailwar.block.SummoningCircleBlock;
import com.grailwar.block.SnowfieldMarkerBlock;
import com.grailwar.event.MahoyoEncounter;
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

    public static final DeferredBlock<Block> SNOWFIELD_MARKER = BLOCKS.register("snowfield_marker",
            () -> new SnowfieldMarkerBlock(BlockBehaviour.Properties.of()
                    .strength(3).noOcclusion().sound(SoundType.COPPER).lightLevel(s -> 7)));

    public static final DeferredBlock<Block> LEYLINE_ANCHOR = BLOCKS.register("leyline_anchor",
            () -> new LeylineAnchorBlock(BlockBehaviour.Properties.of()
                    .strength(3, 1200).sound(SoundType.AMETHYST).lightLevel(s -> 8).pushReaction(PushReaction.BLOCK)));

    public static final DeferredBlock<Block> PARK_MARKER = BLOCKS.register("park_marker",
            () -> new MahoyoMarkerBlock(BlockBehaviour.Properties.of()
                    .strength(3).sound(SoundType.AMETHYST).lightLevel(s -> 9).pushReaction(PushReaction.BLOCK), MahoyoEncounter.Kind.PARK));

    public static final DeferredBlock<Block> WORKSHOP_MARKER = BLOCKS.register("workshop_marker",
            () -> new MahoyoMarkerBlock(BlockBehaviour.Properties.of()
                    .strength(3).sound(SoundType.COPPER).lightLevel(s -> 8).pushReaction(PushReaction.BLOCK), MahoyoEncounter.Kind.WORKSHOP));

    public static final DeferredBlock<Block> MIRROR_MARKER = BLOCKS.register("mirror_marker",
            () -> new MahoyoMarkerBlock(BlockBehaviour.Properties.of()
                    .strength(3).sound(SoundType.GLASS).lightLevel(s -> 7).pushReaction(PushReaction.BLOCK), MahoyoEncounter.Kind.MIRROR));

    private GWBlocks() {}
}
