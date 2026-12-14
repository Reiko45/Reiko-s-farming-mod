package io.github.reiko45.reikosfarming.baker;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.bakery.OvenRecipes;
import io.github.reiko45.reikosfarming.hearth.Hearth;
import io.github.reiko45.reikosfarming.hearth.HearthBakingRecipe;
import io.github.reiko45.reikosfarming.proofing.BreadQuality;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.sourdough.Sourdough;
import io.github.reiko45.reikosfarming.sourdough.StarterState;
import io.github.reiko45.reikosfarming.villager.QualityCropTrades;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPredicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;

/** The Baker's offers: bread to buy, and flours and sourdough starters to sell. */
public final class BakerTrades {
    /** Price changes with demand and reputation, the same as vanilla villagers' offers. */
    private static final float PRICE_MULTIPLIER = 0.05F;
    /** The vigor a starter sold for bronze, silver or gold levain has when the config turns that levain quality off. */
    private static final int[] FALLBACK_VIGOR = {6, 12, 24};

    private BakerTrades() {
    }

    /**
     * Buys {@code count} of one bake of {@code quality} for {@code emeralds} emeralds. The bake is picked at random from
     * {@code kinds}, leaving out what this villager already buys, so its offers are all different. With bread quality turned off in
     * the config, plain bread is bought instead.
     */
    public record BuyBread(TagKey<Item> kinds, Quality quality, int count, int emeralds, int maxUses, int villagerXp)
            implements VillagerTrades.ItemListing {
        @Nullable
        @Override
        public MerchantOffer getOffer(Entity trader, RandomSource random) {
            List<Item> choices = new ArrayList<>(wantedBakes(trader.level(), kinds));
            if (trader instanceof AbstractVillager villager) {
                choices.removeAll(alreadyBought(villager));
            }
            if (choices.isEmpty()) {
                return null;
            }
            Item bake = choices.get(random.nextInt(choices.size()));
            DataComponentPredicate components = BreadQuality.enabled() ? QualityCropTrades.qualityPredicate(quality) : DataComponentPredicate.EMPTY;
            ItemCost cost = new ItemCost(bake.builtInRegistryHolder(), count, components);
            return new MerchantOffer(cost, new ItemStack(Items.EMERALD, emeralds), maxUses, villagerXp, PRICE_MULTIPLIER);
        }
    }

    /** Sells {@code count} of one flour from {@code flours} for {@code emeralds} emeralds, one the villager doesn't sell already. */
    public record SellFlour(TagKey<Item> flours, int emeralds, int count, int maxUses, int villagerXp) implements VillagerTrades.ItemListing {
        @Nullable
        @Override
        public MerchantOffer getOffer(Entity trader, RandomSource random) {
            List<Item> choices = new ArrayList<>();
            BuiltInRegistries.ITEM.getTagOrEmpty(flours).forEach(holder -> choices.add(holder.value()));
            if (trader instanceof AbstractVillager villager) {
                choices.removeAll(alreadySold(villager));
            }
            if (choices.isEmpty()) {
                return null;
            }
            Item flour = choices.get(random.nextInt(choices.size()));
            return new MerchantOffer(new ItemCost(Items.EMERALD, emeralds), new ItemStack(flour, count), maxUses, villagerXp,
                    PRICE_MULTIPLIER);
        }
    }

    /** Sells a lively Sourdough Starter whose levain comes out {@code levain}, for {@code emeralds} emeralds. */
    public record SellStarter(Quality levain, int emeralds, int maxUses, int villagerXp) implements VillagerTrades.ItemListing {
        @Override
        public MerchantOffer getOffer(Entity trader, RandomSource random) {
            return new MerchantOffer(new ItemCost(Items.EMERALD, emeralds), starter(levain), maxUses, villagerXp, PRICE_MULTIPLIER);
        }
    }

    /**
     * A Sourdough Starter in its jar, as a Baker sells it: awake, fed on time often enough that its levain comes out {@code levain},
     * risen and ready for its first scoop. A silver or gold one is established too, and gives two scoops a rise.
     */
    public static ItemStack starter(Quality levain) {
        int vigor = Math.min(StarterState.MAX_VIGOR, vigorFor(levain));
        int feedings = Math.max(vigor, StarterState.wakeFeedings());
        if (levain != Quality.BRONZE) {
            feedings = Math.max(feedings, Config.SOURDOUGH_ESTABLISHED_FEEDINGS.get());
        }
        ItemStack stack = new ItemStack(Sourdough.STARTER_ITEM.get());
        stack.set(Sourdough.STARTER_STATE.get(), new StarterState(StarterState.riseTime(), feedings, 0, false, vigor));
        return stack;
    }

    /** The vigor that makes levain {@code quality}, from the config. */
    private static int vigorFor(Quality quality) {
        int threshold = switch (quality) {
            case BRONZE -> Config.SOURDOUGH_BRONZE_VIGOR.get();
            case SILVER -> Config.SOURDOUGH_SILVER_VIGOR.get();
            case GOLD -> Config.SOURDOUGH_GOLD_VIGOR.get();
        };
        return threshold > 0 ? threshold : FALLBACK_VIGOR[quality.ordinal()];
    }

    /**
     * Bakes a Baker can ask for from {@code kinds}: those that come out of a Bakery Oven or a Stone Hearth Oven bronze, silver or
     * gold in this game (see {@link #qualityBakes}), in the tag's order.
     */
    public static List<Item> wantedBakes(Level level, TagKey<Item> kinds) {
        Set<Item> bakes = qualityBakes(level);
        List<Item> wanted = new ArrayList<>();
        for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(kinds)) {
            Item item = holder.value();
            if (bakes.contains(item) && !wanted.contains(item)) {
                wanted.add(item);
            }
        }
        return wanted;
    }

    /**
     * Everything that can come out of an oven with a quality: what the Bakery Oven's recipes and the Stone Hearth Oven's make from
     * dough or levain (see {@link BreadQuality#isLeavening}), as long as it's plain food that can have a quality at all. Pastries
     * from puff pastry and cakes from batter aren't bread, and always come out plain.
     */
    public static Set<Item> qualityBakes(Level level) {
        Set<Item> bakes = new LinkedHashSet<>();
        for (OvenRecipes.Bake bake : OvenRecipes.all(level)) {
            if (bake.ingredients().stream().anyMatch(BakerTrades::leavens)) {
                addIfItCanHaveQuality(bakes, bake.result());
            }
        }
        for (RecipeHolder<HearthBakingRecipe> holder : level.getRecipeManager().getAllRecipesFor(Hearth.HEARTH_BAKING_TYPE.get())) {
            if (leavens(holder.value().ingredient())) {
                addIfItCanHaveQuality(bakes, holder.value().result());
            }
        }
        return bakes;
    }

    private static boolean leavens(Ingredient ingredient) {
        return Arrays.stream(ingredient.getItems()).anyMatch(BreadQuality::isLeavening);
    }

    private static void addIfItCanHaveQuality(Set<Item> bakes, ItemStack result) {
        if (CropQuality.canHaveQuality(result.copyWithCount(1))) {
            bakes.add(result.getItem());
        }
    }

    /** Bakes the villager's existing offers already ask for. */
    private static Set<Item> alreadyBought(AbstractVillager villager) {
        Set<Item> bought = new HashSet<>();
        for (MerchantOffer offer : villager.getOffers()) {
            bought.add(offer.getItemCostA().item().value());
        }
        return bought;
    }

    /** What the villager's existing offers already sell. */
    private static Set<Item> alreadySold(AbstractVillager villager) {
        Set<Item> sold = new HashSet<>();
        for (MerchantOffer offer : villager.getOffers()) {
            sold.add(offer.getResult().getItem());
        }
        return sold;
    }
}
