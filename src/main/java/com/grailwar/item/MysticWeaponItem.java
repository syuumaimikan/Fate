package com.grailwar.item;

import com.grailwar.entity.proj.SpellBoltEntity;
import com.grailwar.magus.Bloodline;
import com.grailwar.magus.MagusManager;
import com.grailwar.master.MasterData;
import com.grailwar.master.MasterManager;
import com.grailwar.registry.GWDamage;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.HitResult;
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
        TIGER_SHINAI(Tiers.WOOD, 3, -2.2f, Rarity.UNCOMMON),
        /**
         * The jewel sword of the old wizard's school: a blade cut like a gem, each facet a door to a neighbouring world.
         * Swung, it lets that world's mana through as light. Brittle, as anything copied from a wonder must be.
         */
        JEWEL_SWORD(new JewelTier(), 4, -2.4f, Rarity.EPIC);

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

    /** Gem-cut and brittle: it holds a few dozen swings of light before it shatters, and is mended with jewels. */
    private static final class JewelTier implements Tier {
        @Override public int getUses() { return 96; }
        @Override public float getSpeed() { return 6f; }
        @Override public float getAttackDamageBonus() { return 3f; }
        @Override public TagKey<Block> getIncorrectBlocksForDrops() { return BlockTags.INCORRECT_FOR_IRON_TOOL; }
        @Override public int getEnchantmentValue() { return 22; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(Items.DIAMOND, Items.EMERALD, Items.AMETHYST_SHARD); }
    }

    /** The colours white light breaks into through a cut stone. */
    private static final int[] PRISM = {0xFFFF8AA8, 0xFFFFD27A, 0xFFB8F0A0, 0xFF8AD8FF, 0xFFB08AFF};

    /** Students of the wizard's line (the Tohsaka and their rivals the Edelfelt) know how to hold the door open. */
    public static boolean kaleidoscopeStudent(Player p) {
        Bloodline b = MasterManager.data(p).bloodline();
        return b == Bloodline.TOHSAKA || b == Bloodline.EDELFELT;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack stack = p.getItemInHand(hand);
        if (kind == Kind.JEWEL_SWORD) {
            if (p instanceof ServerPlayer sp) kaleidoscope(sp, stack, hand);
            p.getCooldowns().addCooldown(this, 24);
            p.swing(hand, true);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        if (kind != Kind.KANSHOU_BAKUYA) return super.use(level, p, hand);
        if (!level.isClientSide) throwPair(level, p);
        p.getCooldowns().addCooldown(this, 40);
        p.swing(hand, true);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /**
     * One swing of the jewel sword: the mana of the world next door pours through the blade as a cut of white light that
     * runs until it meets a wall. Part of that mana stays with the one holding the door. Someone who never studied how to
     * hold it pays for the draught with their own body.
     */
    public static int kaleidoscope(ServerPlayer p, ItemStack stack, InteractionHand hand) {
        ServerLevel level = p.serverLevel();
        boolean student = kaleidoscopeStudent(p);
        Vec3 from = p.getEyePosition().add(0, -0.25, 0);
        Vec3 look = p.getLookAngle();
        double range = 32;
        HitResult wall = level.clip(new ClipContext(from, from.add(look.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        double len = wall.getType() == HitResult.Type.MISS ? range : wall.getLocation().distanceTo(from);
        Vec3 to = from.add(look.scale(len));
        float damage = student ? 24f : 16f;
        int struck = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(2.5), e -> MagusManager.hostile(p, e, false))) {
            Vec3 c = e.getBoundingBox().getCenter();
            double t = c.subtract(from).dot(look);
            if (t < 0 || t > len + 1) continue;
            if (c.subtract(from.add(look.scale(t))).length() > 1.6 + e.getBbWidth() * 0.5) continue;
            if (e.hurt(GWDamage.source(level, GWDamage.MAGECRAFT, p, p), damage)) {
                e.knockback(0.8, -look.x, -look.z);
                struck++;
            }
            Vfx.burst(level, c, Vfx.P_GLOW, 10, 0.35f, 0.25f, PRISM[Math.floorMod(e.getId(), PRISM.length)], 14);
        }
        // a white core leaves the blade, and around it the light fans out into the colours a prism breaks it into
        Vec3 side = new Vec3(-look.z, 0, look.x);
        side = side.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 up = side.cross(look).normalize();
        Vec3 start = MagusManager.hand(p).add(look.scale(0.9));
        Vec3 span = to.subtract(start);
        Vfx.of(VfxKind.BEAM, start).dir(span).a(0.45f).b(3).colors(0xFFB8E8FF, 0xFFFFFFFF).life(14).variant(0).send(level);
        for (int i = 0; i < PRISM.length; i++) {
            double spread = (i - (PRISM.length - 1) / 2.0) * 0.75;
            Vec3 end = to.add(side.scale(spread)).add(up.scale(Math.abs(spread) * 0.3));
            Vfx.of(VfxKind.BEAM, start).dir(end.subtract(start)).a(0.12f).b(4 + i).colors(PRISM[i], 0xFFFFFFFF).life(12).variant(0).send(level);
        }
        for (int i = 1; i <= 6; i++) {
            Vfx.burst(level, start.add(span.scale(i / 6.0)), Vfx.P_SPARK, 5, 0.3f, 0.14f, PRISM[i % PRISM.length], 12);
        }
        Vfx.slash(level, start.add(look.scale(2.2)), side, 1.3f, 140, -70, 0xFFC8B0FF, 0xFFFFFFFF, 7);
        Vfx.lensStreak(level, start, 5f, 0xFFC8B0FF, 0xFFFFFFFF, 10);
        Vfx.flash(level, start, 0.18f, 24, 0xFFE8F4FF, 5);
        Vfx.shake(level, from, 0.3f, 16, 8);
        level.playSound(null, p.blockPosition(), GWSounds.BEAM_ROAR.get(), SoundSource.PLAYERS, 0.9f, 1.5f);
        level.playSound(null, p.blockPosition(), GWSounds.GLASS_BELL.get(), SoundSource.PLAYERS, 1.0f, 1.2f);
        // the next world's mana spills into this one, and some of it stays
        MasterData md = MasterManager.data(p);
        md.setMana(md.mana() + (student ? 12 : 6));
        if (!student) {
            p.hurt(GWDamage.source(level, GWDamage.MAGECRAFT, null, null), 3f);
            p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0));
        }
        stack.hurtAndBreak(student ? 1 : 2, p, LivingEntity.getSlotForHand(hand));
        return struck;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity e, int slot, boolean selected) {
        // held in hand, the blade keeps a crack open on the next world and its mana seeps through
        if (kind != Kind.JEWEL_SWORD || level.isClientSide || !selected || !(e instanceof ServerPlayer p) || p.tickCount % 10 != 0) return;
        MasterData md = MasterManager.data(p);
        if (md.mana() >= md.maxMana()) return;
        md.setMana(md.mana() + (kaleidoscopeStudent(p) ? 2f : 1f));
        if (p.tickCount % 40 == 0) {
            Vfx.burst(level, p.position().add(0, 1.0, 0), Vfx.P_GLOW, 3, 0.08f, 0.14f, PRISM[(p.tickCount / 40) % PRISM.length], 16);
        }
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
        if (kind == Kind.JEWEL_SWORD && !attacker.level().isClientSide) {
            Vfx.burst(attacker.level(), target.getBoundingBox().getCenter(), Vfx.P_SPARK, 8, 0.3f, 0.14f,
                    PRISM[attacker.getRandom().nextInt(PRISM.length)], 10);
            attacker.level().playSound(null, target.blockPosition(), GWSounds.GLASS_BELL.get(), SoundSource.PLAYERS, 0.4f, 1.8f);
        }
        return r;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.grailwar." + kind.id() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
