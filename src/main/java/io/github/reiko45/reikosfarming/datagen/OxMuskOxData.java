package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.beef.Feedlots;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.grazing.RotationalGrazing;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.knitting.SpinningRecipe;
import io.github.reiko45.reikosfarming.leather.Tanning;
import io.github.reiko45.reikosfarming.muskox.MuskOxen;
import io.github.reiko45.reikosfarming.ox.Oxen;
import io.github.reiko45.reikosfarming.pack.MillSweeps;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import io.github.reiko45.reikosfarming.wagon.FarmWagons;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.component.DataComponentPredicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;

/**
 * Recipes, tags and models for oxen (the Ox Halter) and musk oxen (Qiviut, the Qiviut Comb and Qiviut Yarn). Kept apart from the
 * providers so they stay readable; they call {@link #recipes}, {@link #items}, {@link #blocks}, {@link #entities} and
 * {@link #models}. (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class OxMuskOxData extends RecipeProvider {
    /** How many Qiviut make a block of wool, like the other fibers. */
    static final int QIVIUT_PER_BLOCK = 4;

    private OxMuskOxData() {
        super(null, null);
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // The Ox Halter: rope round the head and the muzzle, with an iron ring under the chin for the lead.
        Item rope = Textiles.ROPE_ITEM.get();
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Oxen.OX_HALTER.get())
                .pattern("RNR")
                .pattern("R R")
                .define('R', rope)
                .define('N', Tags.Items.NUGGETS_IRON)
                .unlockedBy("has_rope", has(rope))
                .save(output);
        // The Qiviut Comb: a row of bone teeth set in a wooden handle.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, MuskOxen.QIVIUT_COMB.get())
                .pattern("BBB")
                .pattern(" S ")
                .define('B', Items.BONE)
                .define('S', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_bone", has(Items.BONE))
                .save(output);
        // Qiviut is very fine: one spins into two Qiviut Yarn, in its colour (or its dye).
        Item qiviut = MuskOxen.QIVIUT.get();
        output.accept(ReikosFarming.id("spinning/qiviut_yarn"), new SpinningRecipe(Ingredient.of(qiviut), 1,
                SpinningRecipe.DEFAULT_SPINS, new ItemStack(Knitting.QIVIUT_YARN.get(), MuskOxen.YARN_PER_QIVIUT)), null);
        // Four make a block of wool: brown from the natural (undyed) qiviut, or the colour it was dyed.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.BUILDING_BLOCKS, Items.BROWN_WOOL)
                .requires(DataComponentIngredient.of(true, DataComponentPredicate.EMPTY, qiviut), QIVIUT_PER_BLOCK)
                .group("wool_from_qiviut")
                .unlockedBy("has_qiviut", has(qiviut))
                .save(output, ReikosFarming.id("brown_wool_from_qiviut"));
        for (DyeColor color : DyeColor.values()) {
            Item block = BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(color.getName() + "_wool"));
            ShapelessRecipeBuilder.shapeless(RecipeCategory.BUILDING_BLOCKS, block)
                    .requires(DataComponentIngredient.of(false, Dyeing.DYE_COLOR.get(), color, qiviut), QIVIUT_PER_BLOCK)
                    .group("wool_from_qiviut")
                    .unlockedBy("has_qiviut", has(qiviut))
                    .save(output, ReikosFarming.id(color.getName() + "_wool_from_" + color.getName() + "_qiviut"));
        }
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // What oxen eat: wheat and hay. Musk oxen: wheat, and barley where there is any.
        tag.apply(Oxen.FOOD).add(Items.WHEAT, Items.HAY_BLOCK);
        tag.apply(MuskOxen.FOOD).add(Items.WHEAT).addOptionalTag(common("crops/barley"));
        // Qiviut takes dye in the Dye Vat and keeps in Produce Crates, like the other fibers.
        tag.apply(Dyeing.VAT_DYEABLE).add(MuskOxen.QIVIUT.get());
        tag.apply(ModTags.Items.CRATE_STORABLE).add(MuskOxen.QIVIUT.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        // Musk oxen spawn on grass and on the snow of the tundra.
        tag.apply(MuskOxen.SPAWNS_ON).addTag(BlockTags.ANIMALS_SPAWNABLE_ON).add(Blocks.SNOW, Blocks.SNOW_BLOCK);
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        EntityType<?> ox = Oxen.ENTITY.get();
        EntityType<?> muskOx = MuskOxen.ENTITY.get();
        // An ox is a cow calf trained up to work: it pulls a Farm Wagon and the horse tools, and walks a mill sweep.
        tag.apply(Oxen.TRAINABLE).add(EntityType.COW);
        tag.apply(FarmWagons.PULLERS).add(ox);
        tag.apply(MillSweeps.MILL_WALKERS).add(ox);
        // Both are farm stock like a cow: fed at troughs, herded by the dog, cared for, grazing paddocks and leaving manure. Too
        // big for a livestock trailer. An ox's hide makes two Raw Hides, and an old ox can be finished for beef at the Feed Bunk.
        for (EntityType<?> animal : List.of(ox, muskOx)) {
            tag.apply(ModTags.EntityTypes.EATS_ANIMAL_FEED).add(animal);
            tag.apply(FarmDogs.HERDS).add(animal);
            tag.apply(AnimalCare.CARED_FOR).add(animal);
            tag.apply(Composting.MAKES_MANURE).add(animal);
            tag.apply(RotationalGrazing.GRAZERS).add(animal);
            tag.apply(Tanning.HIDE_ANIMALS).add(animal);
        }
        tag.apply(Tanning.BIG_HIDE_ANIMALS).add(ox);
        tag.apply(Feedlots.BEEF_CATTLE).add(ox);
        // What sends a herd of musk oxen into a ring round their calves.
        tag.apply(MuskOxen.PREDATORS).add(EntityType.WOLF, EntityType.POLAR_BEAR);
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        var items = provider.itemModels();
        for (var egg : List.of(Oxen.SPAWN_EGG, MuskOxen.SPAWN_EGG)) {
            items.withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
        }
        items.basicItem(Oxen.OX_HALTER.get());
        items.basicItem(MuskOxen.QIVIUT.get());
        items.withExistingParent(MuskOxen.QIVIUT_COMB.getId().getPath(), provider.mcLoc("item/handheld"))
                .texture("layer0", provider.modLoc("item/" + MuskOxen.QIVIUT_COMB.getId().getPath()));
    }
}
