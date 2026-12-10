package io.github.reiko45.reikosfarming.villager;

import io.github.reiko45.reikosfarming.crossbreeding.HybridCrops;
import io.github.reiko45.reikosfarming.feature.Almanac;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPredicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;

/** The Grocer's offers. */
public final class QualityCropTrades {
    /** Price changes with demand and reputation, the same as vanilla villagers' crop offers. */
    private static final float PRICE_MULTIPLIER = 0.05F;

    private QualityCropTrades() {
    }

    /**
     * Buys {@code cropCount} crops of one quality for {@code emeralds} emeralds. The crop is picked
     * at random, leaving out crops this villager already buys, so its offers are all different.
     *
     * @param hybridsOnly pick from the hybrid crops (Sunroot, Butterspud and so on) only
     */
    public record BuyCrop(Quality quality, int cropCount, int emeralds, int maxUses, int villagerXp, boolean hybridsOnly)
            implements VillagerTrades.ItemListing {
        @Nullable
        @Override
        public MerchantOffer getOffer(Entity trader, RandomSource random) {
            List<Item> choices = new ArrayList<>(hybridsOnly ? hybridCrops() : wantedCrops(trader.level()));
            if (trader instanceof AbstractVillager villager) {
                choices.removeAll(alreadyBought(villager));
            }
            if (choices.isEmpty()) {
                return null;
            }
            Item crop = choices.get(random.nextInt(choices.size()));
            ItemCost cost = new ItemCost(crop.builtInRegistryHolder(), cropCount, qualityPredicate(quality));
            return new MerchantOffer(cost, new ItemStack(Items.EMERALD, emeralds), maxUses, villagerXp, PRICE_MULTIPLIER);
        }
    }

    /** Sells {@code count} of an item for {@code emeralds} emeralds. */
    public record Sell(Supplier<? extends Item> item, int emeralds, int count, int maxUses, int villagerXp)
            implements VillagerTrades.ItemListing {
        @Override
        public MerchantOffer getOffer(Entity trader, RandomSource random) {
            return new MerchantOffer(new ItemCost(Items.EMERALD, emeralds), new ItemStack(item.get(), count), maxUses,
                    villagerXp, PRICE_MULTIPLIER);
        }
    }

    /** Matches produce of exactly this quality. The rest of the stack (its bigger food value) is not checked. */
    public static DataComponentPredicate qualityPredicate(Quality quality) {
        return DataComponentPredicate.builder().expect(ModRegistries.QUALITY.get(), quality).build();
    }

    /**
     * Crops a Grocer can ask for: those in {@code reikosfarming:grocer_buys} that a player can
     * actually harvest in silver or gold. That leaves out crops that are not food (wheat), food
     * with side effects (Glowroot), and anything that is not the produce of a crop in
     * {@code reikosfarming:quality_crops}, such as chorus fruit.
     */
    public static List<Item> wantedCrops(LevelReader level) {
        Set<Item> harvestable = qualityProduce(level);
        List<Item> crops = new ArrayList<>();
        for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(ModTags.Items.GROCER_BUYS)) {
            Item item = holder.value();
            if (harvestable.contains(item) && !crops.contains(item) && CropQuality.canHaveQuality(new ItemStack(item))) {
                crops.add(item);
            }
        }
        return crops;
    }

    /**
     * What the crops in {@code reikosfarming:quality_crops} give when ripe, found the same way the
     * Farmer's Almanac does: the crop's seed, paired with its produce through
     * {@code c:seeds/<name>} and {@code c:crops/<name>}.
     */
    public static Set<Item> qualityProduce(LevelReader level) {
        Set<Item> produce = new LinkedHashSet<>();
        for (Holder<Block> holder : BuiltInRegistries.BLOCK.getTagOrEmpty(ModTags.Blocks.QUALITY_CROPS)) {
            if (!(holder.value() instanceof CropBlock crop)) {
                continue;
            }
            ItemStack seed = crop.getCloneItemStack(level, BlockPos.ZERO, crop.defaultBlockState());
            Item item = seed.isEmpty() ? null : Almanac.produceFor(seed.getItem());
            if (item != null) {
                produce.add(item);
            }
        }
        return produce;
    }

    /** The hybrid crops that can come out silver or gold. */
    public static List<Item> hybridCrops() {
        List<Item> crops = new ArrayList<>();
        for (HybridCrops.Hybrid hybrid : HybridCrops.ALL) {
            Item item = hybrid.produce().get();
            if (CropQuality.canHaveQuality(new ItemStack(item))) {
                crops.add(item);
            }
        }
        return crops;
    }

    /** Crops the villager's existing offers already ask for. */
    private static Set<Item> alreadyBought(AbstractVillager villager) {
        Set<Item> bought = new HashSet<>();
        for (MerchantOffer offer : villager.getOffers()) {
            bought.add(offer.getItemCostA().item().value());
        }
        return bought;
    }
}
