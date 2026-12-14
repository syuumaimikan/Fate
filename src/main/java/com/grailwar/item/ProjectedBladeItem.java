package com.grailwar.item;

import com.grailwar.vfx.Vfx;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * A blade made by Projection: a copy traced from the memory of a real one. It holds together only while the mind that
 * made it does, and comes apart into light when its time is up.
 */
public class ProjectedBladeItem extends SwordItem {
    private static final String EXPIRES = "grailwar_projection_expires";

    public ProjectedBladeItem() {
        super(Tiers.DIAMOND, new Item.Properties().rarity(Rarity.UNCOMMON).stacksTo(1)
                .attributes(SwordItem.createAttributes(Tiers.DIAMOND, 4, -2.2f)));
    }

    /** Marks when the projection falls apart (game time). */
    public static void stamp(ItemStack stack, long expires) {
        CompoundTag t = new CompoundTag();
        t.putLong(EXPIRES, expires);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
    }

    private static long expires(ItemStack stack) {
        CustomData d = stack.get(DataComponents.CUSTOM_DATA);
        return d == null ? 0 : d.copyTag().getLong(EXPIRES);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
        if (level.isClientSide) return;
        long t = expires(stack);
        if (t == 0 || level.getGameTime() >= t) {
            stack.setCount(0);
            Vfx.burst(level, holder.position().add(0, 1, 0), Vfx.P_SHARD, 14, 0.15f, 0.12f, 0xFF6AB0FF, 16);
            if (holder instanceof Player p) p.displayClientMessage(Component.translatable("item.grailwar.projected_blade.faded")
                    .withStyle(ChatFormatting.GRAY), true);
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("item.grailwar.projected_blade.desc").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
