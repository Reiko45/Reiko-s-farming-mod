package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.bakeshop.BakeShop;
import io.github.reiko45.reikosfarming.breadbox.BreadBoxes;
import io.github.reiko45.reikosfarming.cake.Cakes;
import io.github.reiko45.reikosfarming.cake.SpongeFlavor;
import io.github.reiko45.reikosfarming.cane.CanePressing;
import io.github.reiko45.reikosfarming.cookie.CookieKind;
import io.github.reiko45.reikosfarming.cookie.Cookies;
import io.github.reiko45.reikosfarming.meadow.Meadows;
import io.github.reiko45.reikosfarming.pastry.Pastries;
import io.github.reiko45.reikosfarming.spice.SpiceGarden;
import java.util.function.Function;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.Tags;

/**
 * Item tags for the cakes and cookies. Kept apart from {@link ModItemTagsProvider} so it stays readable; that calls {@link #items}
 * with its {@code tag}.
 */
final class CakeTags {
    private CakeTags() {
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // The cakes, and the ones a Cake Stand takes: those eaten a slice at a time from the side.
        tag.apply(Cakes.CAKE_STAND_CAKES).add(Items.CAKE, Pastries.HONEY_CAKE_ITEM.get(), Cakes.LAYER_CAKE_ITEM.get());
        tag.apply(Cakes.CAKES).addTag(Cakes.CAKE_STAND_CAKES).add(Cakes.BIRTHDAY_CAKE_ITEM.get(), Cakes.WEDDING_CAKE_ITEM.get());

        // Food: the sponges and slices, and the cookies (c:foods/cookie, which c:foods takes in).
        var foods = tag.apply(Tags.Items.FOODS);
        for (SpongeFlavor flavor : SpongeFlavor.values()) {
            foods.add(flavor.sponge().get());
        }
        foods.add(Cakes.CAKE_SLICE.get(), Cakes.LAYER_CAKE_ITEM.get(), Cakes.BIRTHDAY_CAKE_ITEM.get(), Cakes.WEDDING_CAKE_ITEM.get());
        var cookies = tag.apply(Tags.Items.FOODS_COOKIE);
        var doughs = tag.apply(Cookies.COOKIE_DOUGHS);
        for (CookieKind kind : CookieKind.values()) {
            cookies.add(kind.baked().get());
            doughs.add(kind.dough().get(), kind.unbaked().get());
        }
        // Gingerbread takes ginger (HarvestCraft's) or cinnamon, and molasses or honey.
        tag.apply(Cookies.GINGERBREAD_SPICES).addTag(SpiceGarden.SPICES_GROUND_CINNAMON).addOptionalTag(common("crops/ginger").location());
        tag.apply(Cookies.GINGERBREAD_SYRUPS).add(CanePressing.MOLASSES.get()).addTag(Meadows.HONEY_BOTTLES);

        // Cakes keep in a Bread Box (cookies already do), and go on display in a bakery, cookies, slices and gingerbread houses too.
        tag.apply(BreadBoxes.BREAD_BOX_GOODS).addTag(Cakes.CAKES).add(Cakes.CAKE_SLICE.get());
        tag.apply(BakeShop.BAKERY_GOODS).addTag(Cakes.CAKES).addTag(Tags.Items.FOODS_COOKIE)
                .add(Cakes.CAKE_SLICE.get(), Cookies.GINGERBREAD_HOUSE_ITEM.get());
    }
}
