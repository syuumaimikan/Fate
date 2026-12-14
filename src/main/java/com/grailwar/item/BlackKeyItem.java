package com.grailwar.item;

import com.grailwar.entity.proj.SpellBoltEntity;
import com.grailwar.registry.GWSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Black Keys: the Church's throwing blades, carried as hilts. Thrown one at a time, or three at once from between the
 * fingers while crouching. Twice as sharp against the dead.
 */
public class BlackKeyItem extends Item {
    public BlackKeyItem() {
        super(new Item.Properties().rarity(Rarity.UNCOMMON).stacksTo(16));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack stack = p.getItemInHand(hand);
        int n = p.isShiftKeyDown() ? Math.min(3, stack.getCount()) : 1;
        if (!level.isClientSide) {
            Vec3 look = p.getLookAngle();
            for (int i = 0; i < n; i++) {
                double spread = n == 1 ? 0 : (i - 1) * 11.0;
                Vec3 dir = look.yRot((float) Math.toRadians(spread));
                var key = new SpellBoltEntity(level, p, SpellBoltEntity.BLACK_KEY, 8f, 1f, 0xFFE0E4F0);
                key.setPos(p.getEyePosition().add(dir.scale(0.6)).add(0, -0.15, 0));
                key.shoot(dir, 2.4f);
                level.addFreshEntity(key);
            }
            level.playSound(null, p.blockPosition(), GWSounds.THROW.get(), SoundSource.PLAYERS, 0.8f, 1.3f);
        }
        if (!p.getAbilities().instabuild) stack.shrink(n);
        p.getCooldowns().addCooldown(this, n == 1 ? 8 : 20);
        p.swing(hand, true);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.grailwar.black_key.desc").withStyle(ChatFormatting.GRAY));
    }
}
