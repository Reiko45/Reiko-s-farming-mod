package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.baker.Baker;
import io.github.reiko45.reikosfarming.bakeshop.BakeShop;
import io.github.reiko45.reikosfarming.breadbox.BreadBoxes;
import io.github.reiko45.reikosfarming.breadstyle.BreadStyles;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.grain.Grains;
import io.github.reiko45.reikosfarming.hearth.Hearth;
import io.github.reiko45.reikosfarming.pastry.Pastries;
import io.github.reiko45.reikosfarming.sandwich.Sandwiches;
import io.github.reiko45.reikosfarming.sourdough.Sourdough;
import io.github.reiko45.reikosfarming.toast.Toasting;
import java.util.List;
import java.util.function.Function;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * Item and block tags for the Baker and the bakery shop. Kept apart from {@link ModItemTagsProvider} and
 * {@link ModBlockTagsProvider} so they stay readable; those call {@link #items} and {@link #blocks} with their {@code tag}.
 */
final class BakeShopTags {
    /** HarvestCraft's pastries (Food Extended), which go on display like ours. */
    private static final List<String> HARVESTCRAFT_PASTRIES = List.of("croissantitem", "cheesedanishitem", "cinnamonrollitem");

    private BakeShopTags() {
    }

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // On display: everything a Bread Box keeps (bread, pies, cakes, cookies), and pastries, toast and sandwiches.
        var goods = tag.apply(BakeShop.BAKERY_GOODS).addTag(BreadBoxes.BREAD_BOX_GOODS).addTag(Toasting.C_TOAST)
                .add(Pastries.CROISSANT.get(), Pastries.CHOCOLATE_CROISSANT.get(), Pastries.FRUIT_DANISH.get(),
                        Pastries.CHEESE_DANISH.get(), Pastries.CINNAMON_ROLL.get(), Pastries.BANANA_BREAD.get(),
                        Pastries.HONEY_CAKE_ITEM.get(), Sandwiches.SANDWICH.get());
        for (String name : HARVESTCRAFT_PASTRIES) {
            goods.addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_EXTENDED, name));
        }
        goods.addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_CORE, "softpretzelitem"));

        // What the Baker buys: anything on display (only what can come out of an oven with a quality is asked for), sourdough
        // bakes at expert, and hearth loaves at master. The flours the Baker sells.
        tag.apply(Baker.BAKER_BUYS).addTag(BakeShop.BAKERY_GOODS);
        var sourdough = tag.apply(Baker.BAKER_BUYS_SOURDOUGH);
        Sourdough.LOAVES.forEach(loaf -> sourdough.add(loaf.get()));
        sourdough.add(Sourdough.BAGEL.get(), Sourdough.SOFT_PRETZEL.get(), BreadStyles.PUMPERNICKEL.get(), Hearth.SOURDOUGH_BOULE.get())
                .addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_CORE, "softpretzelitem"));
        var hearth = tag.apply(Baker.BAKER_BUYS_HEARTH);
        Hearth.LOAVES.forEach(loaf -> hearth.add(loaf.get()));
        tag.apply(Baker.BAKER_FLOURS).addTag(Grains.GRAIN_FLOURS);
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        var axe = tag.apply(BlockTags.MINEABLE_WITH_AXE);
        BakeShop.SHELVES.forEach(shelf -> axe.add(shelf.get()));
        BakeShop.COUNTERS.forEach(counter -> axe.add(counter.get()));
    }
}
