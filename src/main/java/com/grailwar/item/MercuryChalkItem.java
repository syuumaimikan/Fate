package com.grailwar.item;

import com.grailwar.registry.GWBlocks;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Quicksilver mixed with ground gems: draws the summoning circle on any solid floor. */
public class MercuryChalkItem extends Item {
    public MercuryChalkItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (ctx.getClickedFace() != Direction.UP) return InteractionResult.PASS;
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos().above();
        BlockState here = level.getBlockState(pos);
        if (!here.canBeReplaced()) return InteractionResult.FAIL;
        BlockState circle = GWBlocks.SUMMONING_CIRCLE.get().defaultBlockState();
        if (!circle.canSurvive(level, pos)) return InteractionResult.FAIL;
        if (!level.isClientSide) {
            level.setBlock(pos, circle, 3);
            level.playSound(null, pos, GWSounds.CIRCLE_DRAW.get(), SoundSource.BLOCKS, 1f, 1f);
            Vec3 c = Vec3.atBottomCenterOf(pos).add(0, 0.07, 0);
            Vfx.of(VfxKind.CIRCLE, c).a(2.5f).b(0).d(30).colors(0xFFDDE8FF, 0xFFFFFFFF).life(40).variant(Vfx.TEX_SUMMON).send(level);
            Vfx.burst(level, c, Vfx.P_GLOW, 24, 0.06f, 0.12f, 0xFFDDE8FF, 30);
            Player p = ctx.getPlayer();
            ItemStack stack = ctx.getItemInHand();
            if (p != null) stack.hurtAndBreak(1, p, EquipmentSlot.MAINHAND);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("item.grailwar.mercury_chalk.desc").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
