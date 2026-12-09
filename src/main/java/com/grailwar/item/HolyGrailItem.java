package com.grailwar.item;

import com.grailwar.master.MasterManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** The omnipotent wish-granting vessel, assembled from the fragments of fallen heroic spirits. */
public class HolyGrailItem extends Item {
    public HolyGrailItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!MasterManager.data(player).isMaster()) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("grailwar.msg.grail_rejects").withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.fail(stack);
        }
        if (level.isClientSide) com.grailwar.client.ClientHooks.openGrailScreen();
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide && selected && level.random.nextInt(3) == 0) {
            com.grailwar.client.ClientHooks.grailSparkle(entity);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("item.grailwar.holy_grail.desc").withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }
}
