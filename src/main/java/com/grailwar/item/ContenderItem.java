package com.grailwar.item;

import com.grailwar.entity.proj.SpellBoltEntity;
import com.grailwar.magus.MagusManager;
import com.grailwar.magus.Origin;
import com.grailwar.master.MasterManager;
import com.grailwar.registry.GWItems;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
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
 * The magus killer's pistol: a single-shot break-action that fires a rifle round. Every shot is followed by breaking it
 * open to load the next. In the hands of someone whose origin is severing and binding, the round becomes an Origin
 * Bullet: whatever it strikes that runs on magic circuits is cut and joined back wrong.
 */
public class ContenderItem extends Item {
    private static final int RELOAD = 36;

    public ContenderItem() {
        super(new Item.Properties().rarity(Rarity.RARE).stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack gun = p.getItemInHand(hand);
        ItemStack round = ammo(p);
        if (round.isEmpty() && !p.getAbilities().instabuild) {
            if (!level.isClientSide) {
                p.displayClientMessage(Component.translatable("item.grailwar.contender.empty").withStyle(ChatFormatting.GRAY), true);
                level.playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.6f, 1.6f);
            }
            p.getCooldowns().addCooldown(this, 10);
            return InteractionResultHolder.fail(gun);
        }
        if (!level.isClientSide && p instanceof ServerPlayer sp) {
            var md = MasterManager.data(sp);
            boolean origin = md.born() && md.origin() == Origin.SEVER_BIND;
            Vec3 look = p.getLookAngle();
            Vec3 muzzle = MagusManager.hand(p).add(look.scale(0.8));
            SpellBoltEntity b = new SpellBoltEntity(level, p, origin ? SpellBoltEntity.ORIGIN : SpellBoltEntity.BULLET,
                    origin ? 12f : 16f, 1f, origin ? 0xFFD84040 : 0xFFF2C86A);
            b.setPos(muzzle);
            b.shoot(look, 5f);
            b.maxAge(40);
            level.addFreshEntity(b);
            Vfx.flare(level, muzzle, 1.1f, origin ? 0xFFFF8080 : 0xFFFFE0A0, 4);
            Vfx.burst(level, muzzle, Vfx.P_SMOKE, 6, 0.06f, 0.18f, 0xFFB0B0B0, 18);
            Vfx.fovPunch(level, p.position(), 0.1f, 8);
            level.playSound(null, p.blockPosition(), GWSounds.GUNSHOT.get(), SoundSource.PLAYERS, 1.4f, origin ? 0.75f : 0.9f);
            if (!p.getAbilities().instabuild) round.shrink(1);
            // the recoil throws the muzzle up: only the pitch moves, everything else stays where it is
            recoil(sp, 0, -6f);
        }
        p.getCooldowns().addCooldown(this, RELOAD);
        p.swing(hand, true);
        return InteractionResultHolder.sidedSuccess(gun, level.isClientSide);
    }

    /**
     * Throws the view by this much from where the player is looking, and moves nothing else. The teleport takes the
     * absolute place and angles; marked relative, only the difference is sent, so the client keeps its own position.
     */
    public static void recoil(ServerPlayer p, float yaw, float pitch) {
        p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getYRot() + yaw, net.minecraft.util.Mth.clamp(p.getXRot() + pitch, -90f, 90f),
                java.util.EnumSet.allOf(net.minecraft.world.entity.RelativeMovement.class));
    }

    private static ItemStack ammo(Player p) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack st = p.getInventory().getItem(i);
            if (st.is(GWItems.CONTENDER_ROUND.get())) return st;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.grailwar.contender.desc").withStyle(ChatFormatting.GRAY));
    }
}
