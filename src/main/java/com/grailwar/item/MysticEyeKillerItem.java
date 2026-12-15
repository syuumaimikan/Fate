package com.grailwar.item;

import com.grailwar.registry.GWItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Mystic Eye Killer: plain-looking spectacles whose lenses seal Mystic Eyes, the wearer's own and those turned on
 * them. While they are on, a petrifying gaze slides off, and one's own eyes rest and recover twice as fast; opening
 * them means taking the glasses off.
 */
public class MysticEyeKillerItem extends Item implements Equipable {
    public MysticEyeKillerItem() {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
    }

    public static boolean worn(LivingEntity e) {
        return e.getItemBySlot(EquipmentSlot.HEAD).is(GWItems.MYSTIC_EYE_KILLER.get());
    }

    /** Takes the glasses off before the eyes open: they go back into the pack, or fall at the wearer's feet. */
    public static boolean takeOff(Player p) {
        ItemStack g = p.getItemBySlot(EquipmentSlot.HEAD);
        if (!g.is(GWItems.MYSTIC_EYE_KILLER.get())) return false;
        p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        if (!p.getInventory().add(g)) p.drop(g, false);
        p.displayClientMessage(Component.translatable("grailwar.mystic_eye_killer.off").withStyle(ChatFormatting.BLUE), true);
        return true;
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.HEAD;
    }

    @Override
    public Holder<SoundEvent> getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_GENERIC;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return swapWithEquipmentSlot(this, level, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.grailwar.mystic_eye_killer.desc").withStyle(ChatFormatting.GRAY));
    }
}
