package io.github.reiko45.reikosfarming.tavern;

import io.github.reiko45.reikosfarming.cocktail.Cocktails;
import io.github.reiko45.reikosfarming.liqueur.Liqueurs;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.villager.QualityCropTrades;
import io.github.reiko45.reikosfarming.winery.Winery;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;

/** The Barkeep's offers to buy drinks. */
public final class BarkeepTrades {
    /** Price changes with demand and reputation, the same as vanilla villagers' offers. */
    private static final float PRICE_MULTIPLIER = 0.05F;

    private BarkeepTrades() {
    }

    /**
     * Buys one drink of {@code quality} for {@code emeralds} emeralds. The drink is picked at random from {@code kinds}, leaving
     * out drinks this villager already buys, so its offers are all different.
     */
    public record BuyDrink(List<TagKey<Item>> kinds, Quality quality, int emeralds, int maxUses, int villagerXp)
            implements VillagerTrades.ItemListing {
        @Nullable
        @Override
        public MerchantOffer getOffer(Entity trader, RandomSource random) {
            List<Item> choices = new ArrayList<>(wantedDrinks(trader.level(), kinds));
            if (trader instanceof AbstractVillager villager) {
                choices.removeAll(alreadyBought(villager));
            }
            if (choices.isEmpty()) {
                return null;
            }
            Item drink = choices.get(random.nextInt(choices.size()));
            ItemCost cost = new ItemCost(drink.builtInRegistryHolder(), 1, QualityCropTrades.qualityPredicate(quality));
            return new MerchantOffer(cost, new ItemStack(Items.EMERALD, emeralds), maxUses, villagerXp, PRICE_MULTIPLIER);
        }
    }

    /**
     * Drinks a Barkeep can ask for from {@code kinds}: those in {@code reikosfarming:barkeep_buys} that can be made in this game.
     */
    public static List<Item> wantedDrinks(Level level, List<TagKey<Item>> kinds) {
        List<Item> drinks = new ArrayList<>();
        for (TagKey<Item> kind : kinds) {
            for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(kind)) {
                Item item = holder.value();
                if (!drinks.contains(item) && new ItemStack(item).is(Tavern.BARKEEP_BUYS) && canBeMade(level, item)) {
                    drinks.add(item);
                }
            }
        }
        return drinks;
    }

    /**
     * Whether {@code drink} can be made in this game: it isn't a fruit wine (or perry) whose fruit is missing, and if it's a
     * liqueur or cocktail, a recipe for it loaded (some cocktails need a citrus, say, that only HarvestCraft 2 grows).
     */
    public static boolean canBeMade(Level level, Item drink) {
        if (Winery.hiddenFromTab(drink)) {
            return false;
        }
        ItemStack stack = new ItemStack(drink);
        if (stack.is(Cocktails.COCKTAILS)) {
            return level.getRecipeManager().getAllRecipesFor(Cocktails.COCKTAIL_TYPE.get()).stream()
                    .anyMatch(holder -> holder.value().result().is(drink));
        }
        if (stack.is(Liqueurs.LIQUEURS)) {
            return level.getRecipeManager().getAllRecipesFor(Liqueurs.INFUSING_TYPE.get()).stream()
                    .anyMatch(holder -> holder.value().result().is(drink));
        }
        return true;
    }

    /** Drinks the villager's existing offers already ask for. */
    private static Set<Item> alreadyBought(AbstractVillager villager) {
        Set<Item> bought = new HashSet<>();
        for (MerchantOffer offer : villager.getOffers()) {
            bought.add(offer.getItemCostA().item().value());
        }
        return bought;
    }
}
