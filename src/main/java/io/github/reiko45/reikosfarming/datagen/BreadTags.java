package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.bakery.Bakery;
import io.github.reiko45.reikosfarming.breadbox.BreadBoxes;
import io.github.reiko45.reikosfarming.butchery.Butchery;
import io.github.reiko45.reikosfarming.caskwood.CaskWoods;
import io.github.reiko45.reikosfarming.cellar.RootCellars;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.hearth.Hearth;
import io.github.reiko45.reikosfarming.kombucha.KombuchaAndKvass;
import io.github.reiko45.reikosfarming.pantry.Pantry;
import io.github.reiko45.reikosfarming.quail.Quails;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.turkey.Turkeys;
import io.github.reiko45.reikosfarming.woodlot.Woodlot;
import java.util.List;
import java.util.function.Function;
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
 * Item and block tags for the Stone Hearth Oven and the Bread Boxes. Kept apart from {@link ModItemTagsProvider} and
 * {@link ModBlockTagsProvider} so they stay readable; those call {@link #items} and {@link #blocks} with their {@code tag}.
 */
final class BreadTags {
    /** HarvestCraft's breads (Food Extended), which go stale like any other. */
    private static final List<String> HARVESTCRAFT_BREADS = List.of("cornbreaditem", "garlicbreaditem", "cinnamonbreaditem",
            "banananutbreaditem", "briochebunitem", "fairybreaditem", "festivalbreaditem");

    private BreadTags() {
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // The hearth burns Firewood and charcoal (and other mods' blocks of charcoal).
        tag.apply(Hearth.HEARTH_FUELS).add(Woodlot.FIREWOOD.get()).addTag(Woodlot.BRAZIER_FUELS);
        tag.apply(Hearth.PIZZA_MEATS).add(Butchery.COOKED_SAUSAGE.get(), Butchery.SMOKED_SAUSAGE.get(), Butchery.COOKED_BACON.get(),
                Butchery.SMOKED_BACON.get()).addOptionalTag(common("pepperoni"));
        var pizzas = tag.apply(Hearth.PIZZAS);
        for (Hearth.Pizza pizza : Hearth.Pizza.values()) {
            pizzas.add(pizza.item().get());
        }
        // The hearth's loaves are bread, for HarvestCraft's sandwiches and toast and for kvass.
        var bread = tag.apply(Tags.Items.FOODS_BREAD);
        var hcBread = tag.apply(common("bread"));
        Hearth.LOAVES.forEach(loaf -> {
            bread.add(loaf.get());
            hcBread.add(loaf.get());
        });

        // Bread goes stale: all of c:foods/bread, and HarvestCraft's breads.
        var stale = tag.apply(BreadBoxes.GOES_STALE).addTag(Tags.Items.FOODS_BREAD);
        for (String name : HARVESTCRAFT_BREADS) {
            stale.addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_EXTENDED, name));
        }
        tag.apply(BreadBoxes.NEVER_STALE);
        // A Bread Box keeps bread, stale or fresh, and pies, cookies, cakes and what's made from stale bread.
        tag.apply(BreadBoxes.BREAD_BOX_GOODS).addTag(BreadBoxes.GOES_STALE).addTag(common("bread")).addTag(Tags.Items.FOODS_COOKIE)
                .add(BreadBoxes.STALE_BREAD.get(), BreadBoxes.CROUTONS.get(), BreadBoxes.BREADCRUMBS.get(), BreadBoxes.BREAD_PUDDING.get())
                .add(Items.PUMPKIN_PIE, Items.CAKE, Bakery.APPLE_PIE.get(), Bakery.SWEET_BERRY_PIE.get());
        tag.apply(Tags.Items.FOODS).add(BreadBoxes.STALE_BREAD.get(), BreadBoxes.CROUTONS.get(), BreadBoxes.BREAD_SALAD.get(),
                BreadBoxes.BREAD_PUDDING.get(), BreadBoxes.SCHNITZEL.get());
        // Stale bread is just what kvass is made from.
        tag.apply(KombuchaAndKvass.KVASS_BREADS).add(BreadBoxes.STALE_BREAD.get());
        // Birds love breadcrumbs.
        Item crumbs = BreadBoxes.BREADCRUMBS.get();
        tag.apply(ItemTags.CHICKEN_FOOD).add(crumbs);
        tag.apply(Ducks.FOOD).add(crumbs);
        tag.apply(Turkeys.FOOD).add(crumbs);
        tag.apply(Quails.FOOD).add(crumbs);
        tag.apply(Pantry.PANTRY_GOODS).add(crumbs);
        tag.apply(ModTags.Items.CRATE_STORABLE).add(BreadBoxes.STALE_BREAD.get(), crumbs, BreadBoxes.CROUTONS.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        Block oven = Hearth.HEARTH_OVEN.get();
        tag.apply(BlockTags.MINEABLE_WITH_PICKAXE).add(oven);
        // A lit hearth warms a cask or a crock beside it, and spoils a root cellar.
        tag.apply(CaskWoods.CASK_WARMERS).add(oven);
        tag.apply(RootCellars.CELLAR_HEAT_SOURCES).add(oven);
        var axe = tag.apply(BlockTags.MINEABLE_WITH_AXE);
        BreadBoxes.BOXES.forEach(box -> axe.add(box.get()));
    }
}
