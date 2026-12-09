package com.grailwar.item;

import com.grailwar.master.MasterData;
import com.grailwar.master.MasterManager;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Crystallised prana from a fallen servant: re-inscribes one spent Command Seal. */
public class SealInkItem extends Item {
    public SealInkItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        MasterData md = MasterManager.data(player);
        if (!md.isMaster() || md.seals() >= MasterData.MAX_SEALS) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("grailwar.msg.seals_full").withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.fail(stack);
        }
        if (player instanceof ServerPlayer sp) {
            md.setSeals(md.seals() + 1);
            stack.consume(1, player);
            level.playSound(null, player.blockPosition(), GWSounds.SEAL.get(), SoundSource.PLAYERS, 1f, 1.3f);
            Vfx.of(VfxKind.AURA, player.position()).a(0.8f).color(MasterManager.SEAL_RED).life(30).follow(player).variant(Vfx.P_SPARK).send(level);
            Vfx.burst(level, player.position().add(0, 1, 0), Vfx.P_RUNE, 16, 0.12f, 0.16f, MasterManager.SEAL_RED, 30);
            player.displayClientMessage(Component.translatable("grailwar.msg.seal_restored").withStyle(ChatFormatting.RED), true);
            MasterManager.sync(sp, md, MasterManager.findServant(sp));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("item.grailwar.seal_ink.desc").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
