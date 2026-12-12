package com.grailwar.block;

import com.grailwar.event.GilgameshEnkiduBattleEvent;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class SnowfieldMarkerBlock extends HorizontalDirectionalBlock {
    private static final MapCodec<SnowfieldMarkerBlock> CODEC = simpleCodec(SnowfieldMarkerBlock::new);
    private static final VoxelShape SHAPE = box(2, 0, 2, 14, 14, 14);

    public SnowfieldMarkerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<SnowfieldMarkerBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            var facing = state.getValue(FACING);
            if (!GilgameshEnkiduBattleEvent.start(server, pos.relative(facing, 10).above(), facing)) {
                player.displayClientMessage(Component.translatable("grailwar.snowfield.unavailable"), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
