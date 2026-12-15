package com.grailwar.item;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.core.ServantType;
import com.grailwar.master.MasterData;
import com.grailwar.master.MasterManager;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Things to eat and drink from the stories, each with a small effect of its own beyond filling the stomach. */
public class ProvisionItem extends Item {
    public enum Kind {
        /** The church's mapo: an unreasonable amount of chilli. */
        MAPO_TOFU(8, 0.8f, false, Rarity.UNCOMMON),
        /** Home cooking from the Emiya house: plain, careful and warm. */
        EMIYA_BENTO(10, 1.0f, false, Rarity.UNCOMMON),
        /** A plate of curry, exactly the way a certain Executor likes it. */
        CIEL_CURRY(9, 0.9f, false, Rarity.UNCOMMON),
        /** A maid's homemade remedy. Nobody knows what is in it. */
        KOHAKU_MEDICINE(0, 0f, true, Rarity.RARE),
        /** Wine poured at a banquet of kings. */
        KINGS_WINE(4, 0.6f, true, Rarity.EPIC),
        /** A drive-through burger: quick, heavy, and exactly what the black king wants. */
        HAMBURGER(8, 0.5f, false, Rarity.COMMON),
        /** A thick round cake of batter and sweet beans from the shop by the shopping street in Miyama. */
        OBANYAKI(5, 0.6f, false, Rarity.COMMON),
        /** A small tub of strawberry ice cream, the one thing a certain girl in a kimono and a leather jacket never refuses. */
        ICE_CREAM(4, 0.3f, false, Rarity.COMMON),
        /** Black tea poured in an old Western house on a hill, in a cup older than anyone drinking from it. */
        BLACK_TEA(2, 0.4f, true, Rarity.UNCOMMON),
        /** A maid's careful cooking in the Tohno house. It looks proper. It is not. */
        HISUI_COOKING(6, 0.5f, false, Rarity.UNCOMMON);

        final int nutrition;
        final float saturation;
        final boolean drink;
        final Rarity rarity;

        Kind(int nutrition, float saturation, boolean drink, Rarity rarity) {
            this.nutrition = nutrition;
            this.saturation = saturation;
            this.drink = drink;
            this.rarity = rarity;
        }

        String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private final Kind kind;

    public ProvisionItem(Kind kind) {
        super(new Item.Properties().rarity(kind.rarity).stacksTo(kind == Kind.KINGS_WINE ? 4 : 16).food(food(kind)));
        this.kind = kind;
    }

    private static FoodProperties food(Kind k) {
        var b = new FoodProperties.Builder().nutrition(k.nutrition).saturationModifier(k.saturation).alwaysEdible();
        switch (k) {
            case MAPO_TOFU -> b.effect(() -> new MobEffectInstance(MobEffects.DAMAGE_BOOST, 1800, 0), 1f)
                    .effect(() -> new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 1200, 0), 1f)
                    .effect(() -> new MobEffectInstance(MobEffects.CONFUSION, 120, 0), 1f);
            case EMIYA_BENTO -> b.effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 200, 1), 1f)
                    .effect(() -> new MobEffectInstance(MobEffects.ABSORPTION, 1200, 0), 1f);
            case CIEL_CURRY -> b.effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1800, 0), 1f)
                    .effect(() -> new MobEffectInstance(MobEffects.DIG_SPEED, 1800, 0), 1f);
            case KINGS_WINE -> b.effect(() -> new MobEffectInstance(MobEffects.DAMAGE_BOOST, 2400, 1), 1f)
                    .effect(() -> new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 2400, 0), 1f)
                    .effect(() -> new MobEffectInstance(MobEffects.CONFUSION, 200, 0), 1f);
            case HAMBURGER -> b.fast().effect(() -> new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 0), 1f);
            case OBANYAKI -> b.fast().effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 100, 0), 1f)
                    .effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 0), 1f);
            case ICE_CREAM -> b.fast().effect(() -> new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 0), 1f);
            case BLACK_TEA -> b.fast().effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 160, 0), 1f);
            default -> {
            }
        }
        return b.build();
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return kind.drink ? UseAnim.DRINK : UseAnim.EAT;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
        ItemStack left = super.finishUsingItem(stack, level, eater);
        if (!level.isClientSide && eater instanceof ServerPlayer p) after(p);
        ItemStack vessel = switch (kind) {
            case MAPO_TOFU, CIEL_CURRY, BLACK_TEA, HISUI_COOKING -> new ItemStack(Items.BOWL);
            case KOHAKU_MEDICINE -> new ItemStack(Items.GLASS_BOTTLE);
            default -> ItemStack.EMPTY;
        };
        if (vessel.isEmpty() || eater instanceof Player pl && pl.getAbilities().instabuild) return left;
        if (left.isEmpty()) return vessel;
        if (eater instanceof Player pl && !pl.getInventory().add(vessel)) pl.drop(vessel, false);
        return left;
    }

    private void after(ServerPlayer p) {
        Vec3 mouth = p.getEyePosition().add(p.getLookAngle().scale(0.4)).add(0, -0.15, 0);
        switch (kind) {
            case MAPO_TOFU -> {
                // it really is that hot
                Vfx.burst(p.level(), mouth, Vfx.P_FLAME, 16, 0.18f, 0.25f, 0xFFFF5A20, 14);
                p.level().playSound(null, p.blockPosition(), GWSounds.EXPLOSION.get(), SoundSource.PLAYERS, 0.4f, 1.8f);
                say(p, "mapo_tofu", ChatFormatting.RED);
            }
            case EMIYA_BENTO -> {
                MasterData md = MasterManager.data(p);
                md.setMana(Math.min(md.maxMana(), md.mana() + 30));
                Vfx.burst(p.level(), p.position().add(0, 1, 0), Vfx.P_GLOW, 10, 0.08f, 0.2f, 0xFFFFD9A0, 20);
                say(p, "emiya_bento", ChatFormatting.GOLD);
            }
            case CIEL_CURRY -> {
                boolean executor = !p.level().getEntitiesOfClass(ServantEntity.class, p.getBoundingBox().inflate(16),
                        s -> s.servantType() == ServantType.CIEL && s.isAlive()).isEmpty();
                say(p, executor ? "ciel_curry.noticed" : "ciel_curry", ChatFormatting.YELLOW);
            }
            case KOHAKU_MEDICINE -> remedy(p);
            case KINGS_WINE -> {
                Vfx.burst(p.level(), p.position().add(0, 1.2, 0), Vfx.P_GLOW, 18, 0.12f, 0.24f, 0xFFF2C84B, 24);
                p.level().playSound(null, p.blockPosition(), GWSounds.GLASS_BELL.get(), SoundSource.PLAYERS, 0.8f, 0.8f);
                say(p, "kings_wine", ChatFormatting.GOLD);
            }
            case HAMBURGER -> say(p, "hamburger", ChatFormatting.YELLOW);
            case OBANYAKI -> say(p, "obanyaki", ChatFormatting.GOLD);
            case ICE_CREAM -> say(p, "ice_cream", ChatFormatting.LIGHT_PURPLE);
            case HISUI_COOKING -> hisui(p, mouth);
            case BLACK_TEA -> {
                // a quiet cup settles the head: the circuits cool and a little of the spent mana comes back
                MasterData md = MasterManager.data(p);
                md.setMana(Math.min(md.maxMana(), md.mana() + 20));
                p.removeEffect(MobEffects.CONFUSION);
                p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                Vfx.burst(p.level(), mouth, Vfx.P_GLOW, 6, 0.05f, 0.12f, 0xFFF4E6D0, 18);
                say(p, "black_tea", ChatFormatting.GOLD);
            }
        }
    }

    /** Every dish is made with complete sincerity, and three times in four it shows. */
    private static void hisui(ServerPlayer p, Vec3 mouth) {
        int roll = p.getRandom().nextInt(4);
        switch (roll) {
            case 0 -> {
                p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 260, 0));
                p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 400, 1));
            }
            case 1 -> {
                p.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0));
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 1));
            }
            case 2 -> {
                p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
                p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 0));
            }
            // and once in a while, against all expectation, it is simply good
            default -> {
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
                p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 1200, 1));
            }
        }
        Vfx.burst(p.level(), mouth, roll < 3 ? Vfx.P_SMOKE : Vfx.P_GLOW, 10, 0.08f, 0.2f, roll < 3 ? 0xFF8AB04A : 0xFFF4E6D0, 18);
        p.level().playSound(null, p.blockPosition(), roll < 3 ? net.minecraft.sounds.SoundEvents.PLAYER_BURP : net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL.value(),
                SoundSource.PLAYERS, 0.8f, roll < 3 ? 0.6f : 1.4f);
        say(p, "hisui_cooking." + roll, roll < 3 ? ChatFormatting.DARK_GREEN : ChatFormatting.GOLD);
    }

    /** One of six things happens. Some of them are good. */
    private static void remedy(ServerPlayer p) {
        int roll = p.getRandom().nextInt(6);
        switch (roll) {
            case 0 -> p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 300, 2));
            case 1 -> {
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 2));
                p.addEffect(new MobEffectInstance(MobEffects.JUMP, 600, 2));
            }
            case 2 -> {
                MasterData md = MasterManager.data(p);
                md.setMana(md.maxMana());
            }
            case 3 -> {
                p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 300, 0));
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 300, 1));
            }
            case 4 -> p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 60, 0));
            default -> {
                p.addEffect(new MobEffectInstance(MobEffects.GLOWING, 600, 0));
                p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600, 0));
            }
        }
        Vfx.burst(p.level(), p.position().add(0, 1.2, 0), Vfx.P_GLOW, 14, 0.15f, 0.2f, roll < 3 ? 0xFF7CF0A0 : 0xFFD44AA8, 20);
        p.level().playSound(null, p.blockPosition(), GWSounds.MAGIC.get(), SoundSource.PLAYERS, 0.6f, roll < 3 ? 1.5f : 0.6f);
        say(p, "kohaku_medicine." + roll, roll < 3 ? ChatFormatting.GREEN : ChatFormatting.LIGHT_PURPLE);
    }

    private static void say(ServerPlayer p, String key, ChatFormatting style) {
        p.displayClientMessage(Component.translatable("grailwar.food." + key).withStyle(style), true);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.grailwar." + kind.id() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
