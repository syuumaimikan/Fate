package com.grailwar.item;

import com.grailwar.entity.proj.SpellBoltEntity;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/** Blades from the stories that a person (not a Servant) could plausibly carry. */
public class MysticWeaponItem extends SwordItem {
    public enum Kind {
        /** The ritual dagger with a jewel in its pommel: magecraft drawn through it costs less. */
        AZOTH_SWORD(Tiers.IRON, 1, -1.6f, Rarity.RARE),
        /** The married falchions: thrown, the pair curves in on the same target from both sides. */
        KANSHOU_BAKUYA(Tiers.DIAMOND, 3, -2.0f, Rarity.EPIC),
        /** A plain folding knife, light and quick; in the hands of someone who sees death it is the sharpest thing alive. */
        NANAYA_KNIFE(Tiers.IRON, 0, -1.2f, Rarity.RARE),
        /** A bamboo practice sword with a tiger strap. It hits harder than it has any right to. */
        TIGER_SHINAI(Tiers.WOOD, 3, -2.2f, Rarity.UNCOMMON);

        final Tier tier;
        final int damage;
        final float speed;
        final Rarity rarity;

        Kind(Tier tier, int damage, float speed, Rarity rarity) {
            this.tier = tier;
            this.damage = damage;
            this.speed = speed;
            this.rarity = rarity;
        }

        String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private final Kind kind;

    public MysticWeaponItem(Kind kind) {
        super(kind.tier, new Item.Properties().rarity(kind.rarity).attributes(SwordItem.createAttributes(kind.tier, kind.damage, kind.speed)));
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    /** True if this entity is holding the given kind of blade in either hand. */
    public static boolean holding(LivingEntity e, Kind k) {
        return e.getMainHandItem().getItem() instanceof MysticWeaponItem m && m.kind == k
                || e.getOffhandItem().getItem() instanceof MysticWeaponItem o && o.kind == k;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack stack = p.getItemInHand(hand);
        if (kind != Kind.KANSHOU_BAKUYA) return super.use(level, p, hand);
        if (!level.isClientSide) throwPair(level, p);
        p.getCooldowns().addCooldown(this, 40);
        p.swing(hand, true);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** Both blades leave the hands outward and swing back in on whatever the thrower is looking at. */
    private static void throwPair(Level level, Player p) {
        LivingEntity target = looked(p, 28);
        Vec3 look = p.getLookAngle();
        Vec3 side = new Vec3(-look.z, 0, look.x);
        side = side.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : side.normalize();
        for (int i = 0; i < 2; i++) {
            double s = i == 0 ? 1 : -1;
            var blade = new SpellBoltEntity(level, p, SpellBoltEntity.FALCHION, 9f, 1f, i == 0 ? 0xFFD0302C : 0xFF4A7CC0);
            blade.variant(i == 0 ? 1 : 2).homing(target).maxAge(50);
            blade.setPos(p.getEyePosition().add(side.scale(0.5 * s)).add(0, -0.2, 0));
            blade.shoot(look.scale(0.8).add(side.scale(0.85 * s)).normalize(), 1.6f);
            level.addFreshEntity(blade);
        }
        level.playSound(null, p.blockPosition(), GWSounds.THROW.get(), SoundSource.PLAYERS, 0.9f, 1.1f);
        level.playSound(null, p.blockPosition(), GWSounds.SHING.get(), SoundSource.PLAYERS, 0.6f, 1.4f);
    }

    @Nullable
    private static LivingEntity looked(Player p, double range) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        LivingEntity best = null;
        double bestScore = 0.93;
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, new AABB(eye, eye.add(look.scale(range))).inflate(3),
                e -> e != p && e.isAlive() && !e.isSpectator())) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double score = to.normalize().dot(look);
            if (score > bestScore && to.length() < range && p.hasLineOfSight(e)) {
                best = e;
                bestScore = score;
            }
        }
        return best;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean r = super.hurtEnemy(stack, target, attacker);
        if (kind == Kind.TIGER_SHINAI && !attacker.level().isClientSide) {
            Vec3 away = target.position().subtract(attacker.position());
            target.knockback(1.1, -away.x, -away.z);
            attacker.level().playSound(null, target.blockPosition(), GWSounds.SLAM.get(), SoundSource.PLAYERS, 0.7f, 1.3f);
            Vfx.burst(attacker.level(), target.getBoundingBox().getCenter(), Vfx.P_SPARK, 6, 0.3f, 0.14f, 0xFFF0B020, 8);
        }
        return r;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.grailwar." + kind.id() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
