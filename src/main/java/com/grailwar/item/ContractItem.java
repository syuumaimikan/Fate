package com.grailwar.item;

import com.grailwar.GrailWar;
import com.grailwar.net.GWNetwork;
import com.grailwar.registry.GWParticles;
import com.grailwar.registry.GWSounds;
import com.grailwar.util.FxUtil;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import com.grailwar.vfx.VfxMath;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Contract Item — used to bind a rogue Servant to your will. Right-click while looking at a rogue Servant
 * to attempt a contract (consumes a Catalyst or Counterfeit Shard / Spirit Origin).
 */
public class ContractItem extends Item {
    public static final double RANGE = 16.0;

    public ContractItem() {
        super(new Item.Properties().rarity(Rarity.EPIC).stacksTo(1).durability(16));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            // Client-side: show targeting preview
            LivingEntity target = findRogueTarget(player, RANGE);
            if (target != null) {
                player.displayClientMessage(Component.translatable("grailwar.contract.target_found", target.getDisplayName())
                        .withStyle(ChatFormatting.GOLD), true);
                // Visual feedback
                Vfx.of(VfxKind.CIRCLE, target.position().add(0, 0.05, 0))
                        .a(Math.max(1f, target.getBbWidth() * 1.2f)).b(8).d(4)
                        .colors(0xFFE0A030, 0xFFFFFFFF).life(30).variant(Vfx.TEX_RUNE).follow(target).send(level);
                FxUtil.particle(level, GWParticles.GLOW.get()
                        .opt(0xFFE0A030, 0.4f, 12, 0f, 0.9f, 0),
                        target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                        12, 0.3, 0.5, 0.3, 0.05);
            } else {
                player.displayClientMessage(Component.translatable("grailwar.contract.no_target").withStyle(ChatFormatting.GRAY), true);
            }
            return InteractionResultHolder.success(stack);
        }

        // Server-side: attempt contract
        LivingEntity target = findRogueTarget(player, RANGE);
        if (target instanceof com.grailwar.entity.servant.ServantEntity servant && servant.isRogue()) {
            if (servant.distanceToSqr(player) > RANGE * RANGE) {
                player.displayClientMessage(Component.translatable("grailwar.contract.too_far").withStyle(ChatFormatting.RED), true);
                return InteractionResultHolder.fail(stack);
            }
            if (servant.isContracted()) {
                player.displayClientMessage(Component.translatable("grailwar.contract.already_bound").withStyle(ChatFormatting.RED), true);
                return InteractionResultHolder.fail(stack);
            }

            // Send contract packet
            PacketDistributor.sendToServer(new GWNetwork.ContractRogue(servant.getId()));

            // Visual: contract beam
            Vfx.of(VfxKind.BEAM, player.getEyePosition().add(0, -0.4, 0))
                    .dir(servant.position().add(0, 1.2, 0).subtract(player.getEyePosition().add(0, -0.4, 0)))
                    .a(0.08f).b(1).colors(0xFFE0A030, 0xFFFFE9A0).life(12).variant(3).send(level);
            Vfx.of(VfxKind.CIRCLE, servant.position().add(0, 0.05, 0))
                    .a(1.8f).b(8).d(4).colors(0xFFE0A030, 0xFFFFFFFF).life(24)
                    .variant(Vfx.TEX_RUNE).follow(servant).send(level);

            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            return InteractionResultHolder.success(stack);
        }

        player.displayClientMessage(Component.translatable("grailwar.contract.no_target").withStyle(ChatFormatting.GRAY), true);
        return InteractionResultHolder.fail(stack);
    }

    @Nullable
    private static LivingEntity findRogueTarget(Player player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(range));
        var hit = player.level().clip(new net.minecraft.world.level.ClipContext(eye, end,
                net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.MISS) end = hit.getLocation();

        EntityHitResult entityHit = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(
                player, eye, end, new AABB(eye, end).inflate(2.0),
                e -> e instanceof com.grailwar.entity.servant.ServantEntity s && s.isRogue() && s.isAlive(),
                range * range);

        if (entityHit != null) return (LivingEntity) entityHit.getEntity();

        // Fallback: nearest rogue in crosshair cone
        LivingEntity best = null;
        double bestDist = range * range;
        for (LivingEntity e : player.level().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(range), e -> e instanceof com.grailwar.entity.servant.ServantEntity s && s.isRogue() && s.isAlive())) {
            Vec3 to = e.position().subtract(eye);
            if (to.dot(player.getLookAngle()) > 0.7 * to.length()) {
                double d = e.distanceToSqr(player);
                if (d < bestDist) {
                    bestDist = d;
                    best = e;
                }
            }
        }
        return best;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("grailwar.item.contract.desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("grailwar.item.contract.range", (int) RANGE).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("grailwar.item.contract.consume").withStyle(ChatFormatting.RED));
        super.appendHoverText(stack, context, tooltip, flag);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }
}
