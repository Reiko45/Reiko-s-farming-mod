package io.github.reiko45.reikosfarming.heirloom;

import io.github.reiko45.reikosfarming.feature.SeedMaking;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Seed saving: seed dried on a sheet of Paper and kept back for next year becomes heirloom seed.
 *
 * <ul>
 *   <li>Paper and up to {@value #MAX_SEEDS} of one seed (or of a crop that plants itself, like carrots and potatoes) give as
 *       many Heirloom seeds, with no traits yet.</li>
 *   <li>Paper and one gold-quality crop give {@value #FROM_GOLD} Heirloom seeds of its seed, already Flavorful at the first
 *       level: seed saved from the best of the harvest.</li>
 * </ul>
 *
 * Only plain seed is saved this way, and only of crops in {@code reikosfarming:heirloom_crops} (see {@link Heirlooms#canSave}).
 */
public class SeedSavingRecipe extends CustomRecipe {
    /** The most seeds one sheet of Paper saves. */
    public static final int MAX_SEEDS = 8;
    /** Heirloom seeds saved from one gold-quality crop. */
    public static final int FROM_GOLD = 2;

    public SeedSavingRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !assembleFrom(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return assembleFrom(input);
    }

    private static ItemStack assembleFrom(CraftingInput input) {
        int paper = 0;
        ItemStack first = ItemStack.EMPTY;
        int others = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.is(Items.PAPER)) {
                paper++;
            } else if (first.isEmpty()) {
                first = stack;
                others = 1;
            } else if (ItemStack.isSameItemSameComponents(first, stack)) {
                others++;
            } else {
                return ItemStack.EMPTY;
            }
        }
        if (paper != 1 || first.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (first.isComponentsPatchEmpty() && Heirlooms.canSave(first.getItem())) {
            return others <= MAX_SEEDS ? Heirlooms.seed(first.getItem(), others, HeirloomTraits.NONE) : ItemStack.EMPTY;
        }
        if (others == 1 && CropQuality.get(first) == Quality.GOLD) {
            Item seed = seedFromCrop(first);
            if (seed != null) {
                return Heirlooms.seed(seed, FROM_GOLD, HeirloomTraits.NONE.with(HeirloomTrait.FLAVOR, 1));
            }
        }
        return ItemStack.EMPTY;
    }

    /** The seed a crop is saved as: the seed it's grown from (a tomato's tomato seeds), or itself if it plants itself (a carrot). */
    private static Item seedFromCrop(ItemStack crop) {
        Item seed = SeedMaking.seedFor(crop);
        if (seed != Items.AIR && Heirlooms.canSave(seed)) {
            return seed;
        }
        return Heirlooms.canSave(crop.getItem()) ? crop.getItem() : null;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Heirlooms.SEED_SAVING.get();
    }
}
