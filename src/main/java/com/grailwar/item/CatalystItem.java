package com.grailwar.item;

import com.grailwar.core.ServantType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import javax.annotation.Nullable;
import java.util.List;

/** A relic tied to a heroic spirit's legend. Placed on a summoning circle, it guarantees that hero answers. */
public class CatalystItem extends Item {
    private final String servantId;

    public CatalystItem(Properties props, String servantId) {
        super(props);
        this.servantId = servantId;
    }

    public String servantId() {
        return servantId;
    }

    @Nullable
    public ServantType servant() {
        return ServantType.byId(servantId);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("item.grailwar.catalyst_" + servantId + ".desc").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        ServantType t = servant();
        if (t != null) {
            tip.add(Component.translatable("grailwar.tip.catalyst_class", t.servantClass.displayName())
                    .withStyle(s -> s.withColor(t.color & 0xFFFFFF)));
        }
        tip.add(Component.translatable("grailwar.tip.catalyst_use").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }
}
