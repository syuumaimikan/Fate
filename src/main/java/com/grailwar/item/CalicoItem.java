package com.grailwar.item;

import com.grailwar.entity.proj.SpellBoltEntity;
import com.grailwar.magus.MagusManager;
import com.grailwar.registry.GWItems;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The magus killer's other gun: a submachine gun with a long helical magazine lying along its top. Held down it fires a
 * stream of 9mm rounds, one round from the pack a shot. Ordinary bullets carry no mystery: they cut down a man or a
 * monster, but against a Servant they only spark.
 */
public class CalicoItem extends Item {
    /** Ticks between rounds while the trigger is held. */
    private static final int RATE = 2;

    public CalicoItem() {
        super(new Item.Properties().rarity(Rarity.UNCOMMON).stacksTo(1));
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack gun = p.getItemInHand(hand);
        if (ammo(p).isEmpty() && !p.getAbilities().instabuild) {
            dry(level, p);
            return InteractionResultHolder.fail(gun);
        }
        p.startUsingItem(hand);
        return InteractionResultHolder.consume(gun);
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack gun, int remaining) {
        if (level.isClientSide || !(user instanceof ServerPlayer p)) return;
        int held = getUseDuration(gun, user) - remaining;
        if (held % RATE != 0) return;
        ItemStack round = ammo(p);
        if (round.isEmpty() && !p.getAbilities().instabuild) {
            p.stopUsingItem();
            dry(level, p);
            return;
        }
        fire(p, held);
        if (!p.getAbilities().instabuild) round.shrink(1);
    }

    @Override
    public void releaseUsing(ItemStack gun, Level level, LivingEntity user, int remaining) {
        if (user instanceof Player p) p.getCooldowns().addCooldown(this, 6);
    }

    private static void fire(ServerPlayer p, int held) {
        Level level = p.level();
        var rng = p.getRandom();
        // the longer the burst, the more the muzzle wanders
        float spread = Math.min(4.5f, 1.2f + held * 0.08f);
        Vec3 look = p.getLookAngle();
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        right = right.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : right.normalize();
        Vec3 up = right.cross(look).normalize();
        double sx = Math.toRadians((rng.nextFloat() - 0.5f) * 2 * spread), sy = Math.toRadians((rng.nextFloat() - 0.5f) * 2 * spread);
        Vec3 dir = look.add(right.scale(Math.tan(sx))).add(up.scale(Math.tan(sy))).normalize();
        Vec3 muzzle = MagusManager.hand(p).add(look.scale(0.9));
        SpellBoltEntity b = new SpellBoltEntity(level, p, SpellBoltEntity.LEAD, 3f, 1f, 0xFFF2D890);
        b.setPos(muzzle);
        b.shoot(dir, 4.5f);
        b.maxAge(30);
        level.addFreshEntity(b);
        Vfx.flare(level, muzzle, 0.55f, 0xFFFFE0A0, 2);
        if (held % 6 == 0) Vfx.burst(level, muzzle, Vfx.P_SMOKE, 2, 0.04f, 0.14f, 0xFFB0B0B0, 14);
        level.playSound(null, p.getX(), p.getY(), p.getZ(), GWSounds.GUNSHOT.get(), SoundSource.PLAYERS, 0.6f, 1.6f + rng.nextFloat() * 0.2f);
        // each round nudges the muzzle up and a little aside
        ContenderItem.recoil(p, (rng.nextFloat() - 0.5f) * 0.4f, -0.35f);
    }

    private static void dry(Level level, Player p) {
        if (!level.isClientSide) {
            p.displayClientMessage(Component.translatable("item.grailwar.calico_m950.empty").withStyle(ChatFormatting.GRAY), true);
            level.playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.6f, 1.8f);
        }
        p.getCooldowns().addCooldown(GWItems.CALICO.get(), 10);
    }

    private static ItemStack ammo(Player p) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack st = p.getInventory().getItem(i);
            if (st.is(GWItems.PARABELLUM_ROUNDS.get())) return st;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.grailwar.calico_m950.desc").withStyle(ChatFormatting.GRAY));
    }
}
