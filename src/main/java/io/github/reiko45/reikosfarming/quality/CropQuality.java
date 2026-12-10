package io.github.reiko45.reikosfarming.quality;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Crop quality. When a ripe crop from {@code reikosfarming:quality_crops} is harvested (by hand,
 * sickle, right-click or Auto-Harvester), each edible item it drops has a
 * {@code cropQualityGoldChance} chance to be gold quality and a {@code cropQualitySilverChance}
 * chance to be silver. Quality produce fills you up more.
 *
 * <p>A quality item carries the {@code reikosfarming:quality} component and its own, bigger
 * {@code minecraft:food} component, so eating it works everywhere and food mods show the right
 * numbers. Items of the same kind and quality stack together.
 */
public final class CropQuality {
    private CropQuality() {
    }

    @Nullable
    public static Quality get(ItemStack stack) {
        return stack.get(ModRegistries.QUALITY.get());
    }

    /** Whether a harvested stack can roll for quality: plain, edible produce with no side effects. */
    public static boolean canHaveQuality(ItemStack stack) {
        if (stack.isEmpty() || !stack.isComponentsPatchEmpty()) {
            return false;
        }
        FoodProperties food = stack.getItem().components().get(DataComponents.FOOD);
        return food != null && food.nutrition() > 0 && food.effects().isEmpty() && food.usingConvertsTo().isEmpty();
    }

    /** Whether a block is a ripe crop that can give quality produce. */
    public static boolean isQualityCrop(BlockState state) {
        return isRipeCrop(state) && state.is(ModTags.Blocks.QUALITY_CROPS);
    }

    /** Whether a block is a fully grown crop. */
    public static boolean isRipeCrop(BlockState state) {
        return state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state);
    }

    /** A copy of {@code stack} with {@code quality} and the better food that goes with it. */
    public static ItemStack withQuality(ItemStack stack, Quality quality) {
        ItemStack copy = stack.copy();
        copy.set(ModRegistries.QUALITY.get(), quality);
        FoodProperties food = stack.getItem().components().get(DataComponents.FOOD);
        if (food != null) {
            copy.set(DataComponents.FOOD, betterFood(food, quality));
        }
        return copy;
    }

    public static FoodProperties betterFood(FoodProperties food, Quality quality) {
        int nutrition = Math.max(food.nutrition() + quality.minExtraNutrition(), Mth.ceil(food.nutrition() * quality.foodMultiplier()));
        return new FoodProperties(nutrition, food.saturation() * quality.foodMultiplier(), food.canAlwaysEat(),
                food.eatSeconds(), food.usingConvertsTo(), food.effects());
    }

    /**
     * Whether a stack is plain, or exactly what {@link #withQuality} makes: what produce crates
     * accept. Anything else extra (a name, other data) is not stored in bulk.
     */
    public static boolean isPlainOrQuality(ItemStack stack) {
        if (stack.isComponentsPatchEmpty()) {
            return true;
        }
        Quality quality = get(stack);
        return quality != null && ItemStack.isSameItemSameComponents(stack, withQuality(stack.getItem().getDefaultInstance(), quality));
    }

    /**
     * Rolls quality for each item in {@code stack} and returns it split into plain, silver and
     * gold stacks (plain first, so replanting uses a plain one).
     */
    public static List<ItemStack> roll(ItemStack stack, RandomSource random, double silverChance, double goldChance) {
        int silver = 0;
        int gold = 0;
        for (int i = 0; i < stack.getCount(); i++) {
            double roll = random.nextDouble();
            if (roll < goldChance) {
                gold++;
            } else if (roll < goldChance + silverChance) {
                silver++;
            }
        }
        List<ItemStack> result = new ArrayList<>(3);
        int plain = stack.getCount() - silver - gold;
        if (plain > 0) {
            result.add(stack.copyWithCount(plain));
        }
        if (silver > 0) {
            result.add(withQuality(stack.copyWithCount(silver), Quality.SILVER));
        }
        if (gold > 0) {
            result.add(withQuality(stack.copyWithCount(gold), Quality.GOLD));
        }
        return result;
    }

    public static double silverChance() {
        return Config.CROP_QUALITY_SILVER_CHANCE.get();
    }

    public static double goldChance() {
        return Config.CROP_QUALITY_GOLD_CHANCE.get();
    }
}
