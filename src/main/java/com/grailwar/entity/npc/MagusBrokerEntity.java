package com.grailwar.entity.npc;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.InteractGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.LookAtTradingPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.TradeWithPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A broker for the Mage's Association, travelling between the families who still keep a workshop: chalk, ink and
 * grimoires for the craft, Mystic Codes for the war, and now and then a relic that could call a Heroic Spirit. He takes
 * emeralds, and buys back the gems the jewel-casters need.
 */
public class MagusBrokerEntity extends WanderingTrader {
    public MagusBrokerEntity(EntityType<? extends WanderingTrader> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MOVEMENT_SPEED, 0.5).add(Attributes.MAX_HEALTH, 24);
    }

    @Override
    protected void registerGoals() {
        // a magus has no need of the vanilla trader's potions: he simply keeps his distance from what bites
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Monster.class, 10f, 0.5, 0.6));
        goalSelector.addGoal(1, new PanicGoal(this, 0.55));
        goalSelector.addGoal(1, new LookAtTradingPlayerGoal(this));
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.3));
        goalSelector.addGoal(9, new InteractGoal(this, Player.class, 4f, 1f));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Mob.class, 8f));
    }

    @Override
    protected void updateTrades() {
        MerchantOffers offers = getOffers();
        // the craft's daily needs
        offers.add(sell(item("seal_ink"), 2, 3, 8));
        offers.add(sell(item("mercury_chalk"), 1, 4, 8));
        offers.add(sell(item("master_grimoire"), 1, 10, 3));
        offers.add(sell(item("black_tea"), 2, 2, 8));
        // what a Master in the war might want, three of them on any visit
        List<MerchantOffer> war = new ArrayList<>(List.of(
                sell(item("black_key"), 4, 6, 4),
                sell(item("contender_round"), 4, 6, 4),
                sell(item("kohaku_medicine"), 2, 3, 6),
                sell(item("contract"), 1, 18, 1),
                sell(item("spirit_origin"), 1, 16, 2),
                sell(item("azoth_sword"), 1, 24, 1)));
        java.util.Collections.shuffle(war, new java.util.Random(getRandom().nextLong()));
        offers.addAll(war.subList(0, 3));
        // two relics of Heroic Spirits, dear, and only one of each
        List<Item> relics = BuiltInRegistries.ITEM.stream()
                .filter(i -> BuiltInRegistries.ITEM.getKey(i).getNamespace().equals("grailwar")
                        && BuiltInRegistries.ITEM.getKey(i).getPath().startsWith("catalyst_"))
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        java.util.Collections.shuffle(relics, new java.util.Random(getRandom().nextLong()));
        for (Item relic : relics.subList(0, Math.min(2, relics.size()))) {
            offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 20), Optional.of(new ItemCost(Items.DIAMOND, 1)),
                    new ItemStack(relic), 1, 10, 0.05f));
        }
        // a shard of a Grail, once in a long while
        if (getRandom().nextFloat() < 0.15f) offers.add(sell(item("grail_fragment"), 1, 40, 1));
        // the gems the jewel-casters burn through
        offers.add(new MerchantOffer(new ItemCost(Items.AMETHYST_SHARD, 4), new ItemStack(Items.EMERALD), 12, 2, 0.05f));
        offers.add(new MerchantOffer(new ItemCost(Items.GOLD_INGOT, 3), new ItemStack(Items.EMERALD), 12, 2, 0.05f));
        offers.add(new MerchantOffer(new ItemCost(Items.DIAMOND, 1), new ItemStack(Items.EMERALD, 4), 6, 5, 0.05f));
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(com.grailwar.GrailWar.id(id));
    }

    private static MerchantOffer sell(ItemLike what, int count, int emeralds, int uses) {
        return new MerchantOffer(new ItemCost(Items.EMERALD, emeralds), new ItemStack(what, count), uses, 3, 0.05f);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }

    @Override
    protected SoundEvent getTradeUpdatedSound(boolean yes) {
        return yes ? SoundEvents.BOOK_PAGE_TURN : SoundEvents.UI_LOOM_SELECT_PATTERN;
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.AMETHYST_BLOCK_CHIME;
    }
}
