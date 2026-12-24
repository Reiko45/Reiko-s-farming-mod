package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.alligator.Alligators;
import io.github.reiko45.reikosfarming.alligator.NestMoundBlock;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.clippings.Clippings;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.frog.FrogPonds;
import io.github.reiko45.reikosfarming.fryer.FryingRecipe;
import io.github.reiko45.reikosfarming.gamefence.GameFences;
import io.github.reiko45.reikosfarming.ratite.Ratites;
import io.github.reiko45.reikosfarming.ratite.Rheas;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.tractor.HayBaling;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.common.Tags;

/**
 * Recipes, tags and models for rheas (their eggs, feathers and meat) and the alligator farm (the Nest Mound, alligator meat and
 * Gator Bites, and alligator leather and its boots). Kept apart from the providers so they stay readable; they call
 * {@link #recipes}, {@link #items}, {@link #blocks}, {@link #entities} and {@link #models}. (It's a recipe provider only to share
 * its helpers; it's never run on its own.)
 */
final class AlligatorRheaData extends RecipeProvider {
    /** How many feathers a Rhea Feather pulls apart into. */
    static final int FEATHERS_PER_RHEA_FEATHER = 2;

    private AlligatorRheaData() {
        super(null, null);
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // Rhea and alligator meat cook like any meat.
        cook(output, Rheas.RAW_RHEA.get(), Rheas.RHEA_STEAK.get(), "has_raw_rhea");
        cook(output, Alligators.RAW_ALLIGATOR.get(), Alligators.ALLIGATOR_STEAK.get(), "has_raw_alligator");
        // A Rhea Feather pulls apart into feathers (and makes a Feather Duster as an ostrich's plume does: see RatiteDeerData).
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.FEATHER, FEATHERS_PER_RHEA_FEATHER)
                .requires(Rheas.RHEA_FEATHER.get())
                .unlockedBy("has_rhea_feather", has(Rheas.RHEA_FEATHER.get()))
                .save(output, ReikosFarming.id("feathers_from_rhea_feather"));
        // Gator Bites: alligator tail, battered and fried in the Fryer.
        output.accept(ReikosFarming.id("frying/gator_bites"), new FryingRecipe("", CookingBookCategory.FOOD,
                Ingredient.of(Alligators.RAW_ALLIGATOR.get()), new ItemStack(Alligators.GATOR_BITES.get()), 0.1F, 120), null);
        // A Nest Mound: leaves heaped on mud, as a mother alligator heaps her own.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, Alligators.NEST_MOUND_ITEM.get())
                .pattern("LLL")
                .pattern("MMM")
                .define('L', ItemTags.LEAVES)
                .define('M', Items.MUD)
                .unlockedBy("has_alligator_egg", has(Alligators.ALLIGATOR_EGG.get()))
                .unlockedBy("has_mud", has(Items.MUD))
                .save(output);
        // Alligator Leather Boots, made as leather boots are.
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, Alligators.ALLIGATOR_LEATHER_BOOTS.get())
                .pattern("L L")
                .pattern("L L")
                .define('L', Alligators.ALLIGATOR_LEATHER.get())
                .unlockedBy("has_alligator_leather", has(Alligators.ALLIGATOR_LEATHER.get()))
                .save(output);
    }

    private static void cook(RecipeOutput output, Item raw, Item cooked, String unlock) {
        Ingredient ingredient = Ingredient.of(raw);
        String name = BuiltInRegistries.ITEM.getKey(cooked).getPath();
        SimpleCookingRecipeBuilder.smelting(ingredient, RecipeCategory.FOOD, cooked, 0.35F, 200)
                .unlockedBy(unlock, has(raw))
                .save(output);
        SimpleCookingRecipeBuilder.smoking(ingredient, RecipeCategory.FOOD, cooked, 0.35F, 100)
                .unlockedBy(unlock, has(raw))
                .save(output, ReikosFarming.id(name + "_from_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(ingredient, RecipeCategory.FOOD, cooked, 0.35F, 600)
                .unlockedBy(unlock, has(raw))
                .save(output, ReikosFarming.id(name + "_from_campfire_cooking"));
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // A Rhea Egg is a giant egg, and an egg wherever eggs go (HarvestCraft reads c:egg); its feather is a feather, and ties a
        // Feather Duster as an ostrich's plume does. (An alligator egg is for hatching, in a Nest Mound, not for cooking.)
        Item rheaEgg = Rheas.RHEA_EGG.get();
        tag.apply(Ratites.GIANT_EGGS).add(rheaEgg);
        tag.apply(Tags.Items.EGGS).add(rheaEgg);
        tag.apply(common("egg")).add(rheaEgg);
        tag.apply(Tags.Items.FEATHERS).add(Rheas.RHEA_FEATHER.get());
        tag.apply(Rheas.DUSTER_PLUMES).add(Ratites.OSTRICH_PLUME.get(), Rheas.RHEA_FEATHER.get());

        // The meats, raw and cooked, under the names other mods look for them by.
        meat(tag, "rhea", Rheas.RAW_RHEA.get(), Rheas.RHEA_STEAK.get());
        meat(tag, "alligator", Alligators.RAW_ALLIGATOR.get(), Alligators.ALLIGATOR_STEAK.get());
        tag.apply(ItemTags.MEAT).add(Alligators.GATOR_BITES.get());
        tag.apply(Tags.Items.FOODS_COOKED_MEAT).add(Alligators.GATOR_BITES.get());

        // Alligators eat fish, chicken, rabbit and frog legs: what they catch at the water's edge.
        tag.apply(Alligators.FOOD).addTag(Tags.Items.FOODS_RAW_FISH).add(Items.CHICKEN, Items.RABBIT, FrogPonds.RAW_FROG_LEGS.get());
        // What rots down in a Nest Mound to warm the eggs: leaves, grass, ferns, vines, moss and mulch, and hay, nine to a bale.
        tag.apply(Alligators.MOUND_FILLINGS).addTag(ItemTags.LEAVES).addTag(HayBaling.HAY_BALES)
                .add(Items.SHORT_GRASS, Items.TALL_GRASS, Items.FERN, Items.LARGE_FERN, Items.VINE, Items.MOSS_CARPET, Items.HAY_BLOCK,
                        Clippings.MULCH.get());

        // Alligator leather is leather for anything made from leather, and its boots are boots.
        tag.apply(Tags.Items.LEATHERS).add(Alligators.ALLIGATOR_LEATHER.get());
        tag.apply(ItemTags.FOOT_ARMOR).add(Alligators.ALLIGATOR_LEATHER_BOOTS.get());
    }

    private static void meat(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag, String name,
            Item raw, Item cooked) {
        tag.apply(ItemTags.MEAT).add(raw, cooked);
        tag.apply(Tags.Items.FOODS_RAW_MEAT).add(raw);
        tag.apply(Tags.Items.FOODS_COOKED_MEAT).add(cooked);
        tag.apply(common("rawmeats/raw" + name)).add(raw);
        tag.apply(common("rawmeats")).addTag(common("rawmeats/raw" + name));
        tag.apply(common("raw" + name)).add(raw);
        tag.apply(common("cooked" + name)).add(cooked);
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        // Alligators spawn on grass, as other animals do, and on the mud, clay and sand of swamp banks.
        tag.apply(Alligators.SPAWNS_ON).addTag(BlockTags.ANIMALS_SPAWNABLE_ON)
                .add(Blocks.MUD, Blocks.MUDDY_MANGROVE_ROOTS, Blocks.CLAY, Blocks.SAND, Blocks.PODZOL);
        // Where a mother alligator heaps a mound: on earth, mud, clay or sand.
        tag.apply(Alligators.MOUND_GROUND).addTag(BlockTags.DIRT).addTag(BlockTags.SAND).add(Blocks.CLAY);
        tag.apply(BlockTags.MINEABLE_WITH_SHOVEL).add(Alligators.NEST_MOUND.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        EntityType<?> rhea = Rheas.RHEA.get();
        EntityType<?> alligator = Alligators.ENTITY.get();
        // A rhea is farm stock like the other big birds: it leaps ordinary fences when it's frightened, is fed at troughs, herded
        // by the dog, cared for and leaves manure, and rides in a livestock trailer.
        tag.apply(GameFences.LEAPERS).add(rhea);
        tag.apply(ModTags.EntityTypes.EATS_ANIMAL_FEED).add(rhea);
        tag.apply(FarmDogs.HERDS).add(rhea);
        tag.apply(Composting.MAKES_MANURE).add(rhea);
        tag.apply(com.reiko.cars.trailer.Livestock.TAG).add(rhea);
        // Both are cared for. An alligator holds its breath as long as it likes under the water, and finds its own food in it,
        // so it's no trough animal; no dog herds it, and no trailer takes it.
        tag.apply(AnimalCare.CARED_FOR).add(rhea, alligator);
        tag.apply(EntityTypeTags.CAN_BREATHE_UNDER_WATER).add(alligator);
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        new Models(provider).generate();
    }

    private static final class Models {
        private final BlockStateProvider provider;

        Models(BlockStateProvider provider) {
            this.provider = provider;
        }

        void generate() {
            nestMound();
            var items = provider.itemModels();
            for (var egg : List.of(Rheas.SPAWN_EGG, Alligators.SPAWN_EGG)) {
                items.withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
            }
            for (var item : Rheas.GOODS) {
                items.basicItem(item.get());
            }
            for (var item : Alligators.GOODS) {
                items.basicItem(item.get());
            }
            for (var item : Alligators.LEATHER_GOODS) {
                items.basicItem(item.get());
            }
        }

        /**
         * The Nest Mound: a low heap of rotting leaves on the mud, steaming green-brown while it's fresh and dried dark once it's
         * spent, with the tops of a few white eggs showing in its crown when there are eggs in it.
         */
        private void nestMound() {
            // Each model is built once: asking the builder for a model by name again would add its elements a second time.
            Map<String, BlockModelBuilder> models = new HashMap<>();
            provider.getVariantBuilder(Alligators.NEST_MOUND.get()).forAllStates(state -> {
                boolean fresh = state.getValue(NestMoundBlock.FRESH);
                boolean eggs = state.getValue(NestMoundBlock.EGGS);
                BlockModelBuilder model = models.computeIfAbsent(fresh + "/" + eggs, key -> moundModel(fresh, eggs));
                return ConfiguredModel.builder().modelFile(model).build();
            });
            provider.simpleBlockItem(Alligators.NEST_MOUND.get(), models.get("true/false"));
        }

        private BlockModelBuilder moundModel(boolean fresh, boolean eggs) {
            String state = fresh ? "" : "_spent";
            String name = "nest_mound" + state + (eggs ? "_eggs" : "");
            BlockModelBuilder model = provider.models().getBuilder(name)
                    .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                    .texture("particle", provider.modLoc("block/nest_mound_side" + state))
                    .texture("side", provider.modLoc("block/nest_mound_side" + state))
                    .texture("top", provider.modLoc("block/nest_mound_top" + state))
                    .texture("crown", provider.modLoc("block/nest_mound_top" + state + (eggs ? "_eggs" : "")))
                    .texture("bottom", provider.mcLoc("block/mud"));
            // The skirt of the heap, then its crown.
            model.element().from(0, 0, 0).to(16, 5, 16).allFaces((side, face) -> {
                switch (side) {
                    case UP -> face.texture("#top").uvs(0, 0, 16, 16);
                    case DOWN -> face.texture("#bottom").uvs(0, 0, 16, 16).cullface(side);
                    default -> face.texture("#side").uvs(0, 11, 16, 16).cullface(side);
                }
            }).end();
            model.element().from(2, 5, 2).to(14, 9, 14).allFaces((side, face) -> {
                switch (side) {
                    case UP -> face.texture("#crown").uvs(2, 2, 14, 14);
                    case DOWN -> face.texture("#top").uvs(2, 2, 14, 14);
                    default -> face.texture("#side").uvs(2, 7, 14, 11);
                }
            }).end();
            return model;
        }
    }
}
