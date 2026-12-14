package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.breadbox.BreadBoxes;
import io.github.reiko45.reikosfarming.butchery.Butchery;
import io.github.reiko45.reikosfarming.corn.CornDrying;
import io.github.reiko45.reikosfarming.pastry.Pastries;
import io.github.reiko45.reikosfarming.pie.PieKind;
import io.github.reiko45.reikosfarming.pie.Pies;
import io.github.reiko45.reikosfarming.planter.KitchenHerbs;
import io.github.reiko45.reikosfarming.proofing.Proofing;
import io.github.reiko45.reikosfarming.smokehouse.Smokehouse;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.toast.Toasting;
import io.github.reiko45.reikosfarming.worldbread.WorldBreads;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.component.DataComponents;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.Tags;

/**
 * Item and block tags for the Griddle, the Bamboo Steamer, the breads from around the world, and the pies and quiches. Kept apart
 * from {@link ModItemTagsProvider} and {@link ModBlockTagsProvider} so they stay readable; those call {@link #items} and
 * {@link #blocks} with their {@code tag}.
 */
final class WorldBreadTags {
    private WorldBreadTags() {
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        tag.apply(WorldBreads.C_TORTILLA).add(WorldBreads.CORN_TORTILLA.get(), WorldBreads.FLOUR_TORTILLA.get());
        tag.apply(WorldBreads.MASA_CORN).add(CornDrying.CORN_KERNELS.get());
        tag.apply(WorldBreads.TACO_FILLINGS).addTag(Tags.Items.FOODS_COOKED_MEAT).addTag(Tags.Items.FOODS_COOKED_FISH);
        tag.apply(WorldBreads.PORK_BUN_MEATS).add(Items.PORKCHOP, Items.COOKED_PORKCHOP).addOptionalTag(common("rawpork"))
                .addOptionalTag(common("cookedpork"));
        tag.apply(WorldBreads.DUMPLING_FILLINGS).add(Items.COD, Items.SALMON).addTag(Tags.Items.FOODS_RAW_MEAT)
                .addOptionalTag(common("groundmeats")).addTag(Tags.Items.MUSHROOMS);
        tag.apply(WorldBreads.TAMALE_FILLINGS).addTag(Tags.Items.FOODS_RAW_MEAT).addTag(Tags.Items.FOODS_COOKED_MEAT).addTag(ModTags.Items.CHEESE);

        // The loaves are bread, for HarvestCraft's sandwiches and toast; and all of these are bread, so they go stale out of a
        // Bread Box, and ferment into kvass.
        var loaves = tag.apply(common("bread"));
        WorldBreads.LOAVES.forEach(loaf -> loaves.add(loaf.get()));
        var bread = tag.apply(Tags.Items.FOODS_BREAD);
        for (var item : List.of(WorldBreads.CORN_TORTILLA, WorldBreads.FLOUR_TORTILLA, WorldBreads.STEAMED_BUN, WorldBreads.CHALLAH,
                WorldBreads.SODA_BREAD, WorldBreads.SODA_FARL, WorldBreads.HONEY_CORNBREAD, WorldBreads.JALAPENO_CORNBREAD,
                WorldBreads.CORN_MUFFIN, WorldBreads.JOHNNYCAKE, WorldBreads.CRUMPET)) {
            bread.add(item.get());
        }
        var foods = tag.apply(Tags.Items.FOODS);
        for (var item : WorldBreads.GOODS) {
            if (item.get().components().has(DataComponents.FOOD)) {
                foods.add(item.get());
            }
        }
        // A braid of egg dough rises in a Proofing Basket, and bakes better for it.
        tag.apply(Proofing.PROOFABLE).add(WorldBreads.CHALLAH_BRAID.get());

        // Pies.
        tag.apply(Pies.PIE_CRUSTS).add(Pies.SHORTCRUST_PASTRY.get(), Pastries.PUFF_PASTRY.get());
        tag.apply(Pies.PIE_FRUITS).addTag(Tags.Items.FOODS_FRUIT).addTag(Tags.Items.FOODS_BERRY).addOptionalTag(ModTags.Items.FRUITS)
                .addOptionalTag(ModTags.Items.BERRIES);
        tag.apply(Pies.PIE_MEATS).add(Items.COD, Items.SALMON, Items.COOKED_COD, Items.COOKED_SALMON).addTag(Tags.Items.FOODS_RAW_MEAT)
                .addTag(Tags.Items.FOODS_COOKED_MEAT);
        tag.apply(Pies.PIE_VEGETABLES).addTag(Tags.Items.FOODS_VEGETABLE).addOptionalTag(ModTags.Items.VEGETABLES);
        tag.apply(Pies.QUICHE_LORRAINE).add(Butchery.RAW_BACON.get(), Butchery.COOKED_BACON.get(), Butchery.SMOKED_BACON.get());
        tag.apply(Pies.QUICHE_FILLINGS).add(Smokehouse.SMOKED_HAM.get(), Items.COOKED_SALMON).addTag(Tags.Items.FOODS_VEGETABLE)
                .addOptionalTag(ModTags.Items.VEGETABLES).addTag(Tags.Items.MUSHROOMS).addTag(KitchenHerbs.FRESH_HERBS).addTag(Pies.QUICHE_LORRAINE);
        var pies = tag.apply(Pies.PIES);
        for (PieKind kind : PieKind.values()) {
            pies.add(kind.raw().get(), kind.item().get());
            tag.apply(Tags.Items.FOODS_PIE).add(kind.item().get());
        }
        // A Bread Box keeps pies too.
        tag.apply(BreadBoxes.BREAD_BOX_GOODS).addTag(Pies.PIES);
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_PICKAXE).add(WorldBreads.GRIDDLE.get());
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(WorldBreads.BAMBOO_STEAMER.get());
        // What heats a Toaster Rack heats a Griddle, and boils the water under a Bamboo Steamer.
        tag.apply(WorldBreads.GRIDDLE_HEAT_SOURCES).addTag(Toasting.HEAT_SOURCES);
        tag.apply(WorldBreads.STEAMER_HEAT_SOURCES).addTag(Toasting.HEAT_SOURCES);
    }
}
