package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bison.Bison;
import io.github.reiko45.reikosfarming.butchery.Butchery;
import io.github.reiko45.reikosfarming.butchery.ButcheringRecipe;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.drying.DryingRecipe;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.grazing.RotationalGrazing;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.knitting.SpinningRecipe;
import io.github.reiko45.reikosfarming.leather.Tanning;
import io.github.reiko45.reikosfarming.owl.BarnOwls;
import io.github.reiko45.reikosfarming.owl.OwlBoxBlock;
import io.github.reiko45.reikosfarming.pepper.HotPeppers;
import io.github.reiko45.reikosfarming.shearing.Shearing;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import io.github.reiko45.reikosfarming.textiles.WeavingRecipe;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.component.DataComponentPredicate;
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
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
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
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.common.conditions.NotCondition;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;

/**
 * Recipes, tags and models for the bison ranch (bison meat, burgers and chili, Bison Wool spun into Bison Yarn, and the Bison
 * Robe) and for barn owls (the Owl Box and Owl Pellets). Kept apart from the providers so they stay readable; they call
 * {@link #recipes}, {@link #items}, {@link #blocks}, {@link #entities} and {@link #models}. (It's a recipe provider only to share
 * its helpers; it's never run on its own.)
 */
final class BisonOwlData extends RecipeProvider {
    /** How many Bison Wool spin into Bison Yarn at a time, and how much yarn they make. */
    static final int WOOL_PER_SPIN = 2;
    /** How many Bison Wool make a block of wool, like llama and yak fiber. */
    static final int WOOL_PER_BLOCK = 4;
    /** How many Bison Wool weave into a Woolen Cloth on the loom. */
    static final int WOOL_PER_CLOTH = 2;
    /** How much bone meal an Owl Pellet (the little bones of a mouse) crumbles into. */
    static final int BONE_MEAL_PER_PELLET = 2;

    private BisonOwlData() {
        super(null, null);
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    /** One of HarvestCraft's items. Data generation runs with HarvestCraft loaded, so it must be there. */
    private static Item harvestCraftItem(String mod, String name) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(mod, name);
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item == Items.AIR) {
            throw new IllegalStateException("HarvestCraft item " + id + " is missing");
        }
        return item;
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        meat(output);
        wool(output);
        owls(output);
    }

    private static void meat(RecipeOutput output) {
        Item raw = Bison.RAW_BISON.get();
        Item steak = Bison.BISON_STEAK.get();
        // Bison steak, cooked like any meat; jerky dried on a Drying Rack, the way bison meat was kept for winter.
        Ingredient rawBison = Ingredient.of(raw);
        String name = "bison_steak";
        SimpleCookingRecipeBuilder.smelting(rawBison, RecipeCategory.FOOD, steak, 0.35F, 200)
                .unlockedBy("has_raw_bison", has(raw))
                .save(output);
        SimpleCookingRecipeBuilder.smoking(rawBison, RecipeCategory.FOOD, steak, 0.35F, 100)
                .unlockedBy("has_raw_bison", has(raw))
                .save(output, ReikosFarming.id(name + "_from_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(rawBison, RecipeCategory.FOOD, steak, 0.35F, 600)
                .unlockedBy("has_raw_bison", has(raw))
                .save(output, ReikosFarming.id(name + "_from_campfire_cooking"));
        output.accept(ReikosFarming.id("drying/bison_jerky"),
                new DryingRecipe("", CookingBookCategory.FOOD, rawBison, new ItemStack(Bison.BISON_JERKY.get()), 0.0F, 3600), null);
        // A Bison Burger: a steak in bread. Bison Chili: a steak cooked down with hot peppers and vegetables, in a bowl.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Bison.BISON_BURGER.get())
                .requires(Tags.Items.FOODS_BREAD)
                .requires(steak)
                .unlockedBy("has_bison_steak", has(steak))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Bison.BISON_CHILI.get())
                .requires(steak)
                .requires(HotPeppers.HOT_PEPPERS)
                .requires(Tags.Items.FOODS_VEGETABLE)
                .requires(Items.BOWL)
                .unlockedBy("has_bison_steak", has(steak))
                .save(output);
        // On the Butchery Block, raw bison cuts like beef: a ribeye, the ribs and some ground meat (HarvestCraft's ground beef
        // when Food Core is loaded).
        var foodCoreLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE);
        for (boolean harvestCraft : new boolean[] {false, true}) {
            RecipeOutput out = output.withConditions(harvestCraft ? foodCoreLoaded : new NotCondition(foodCoreLoaded));
            Item ground = harvestCraft ? harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "groundbeefitem") : Butchery.GROUND_MEAT.get();
            out.accept(ReikosFarming.id("butchering/bison" + (harvestCraft ? "_harvestcraft" : "")), new ButcheringRecipe(rawBison, 4,
                    List.of(cut(Butchery.RAW_RIBEYE.get(), 1, 1.0F), cut(Butchery.RAW_RIBS.get(), 1, 1.0F), cut(ground, 2, 1.0F))), null);
        }
    }

    private static ButcheringRecipe.Cut cut(Item item, int count, float chance) {
        return new ButcheringRecipe.Cut(new ItemStack(item, count), chance);
    }

    private static void wool(RecipeOutput output) {
        Item wool = Bison.BISON_WOOL.get();
        // Two Bison Wool spin into two Bison Yarn, in the wool's colour.
        output.accept(ReikosFarming.id("spinning/bison_yarn"), new SpinningRecipe(Ingredient.of(wool), WOOL_PER_SPIN,
                SpinningRecipe.DEFAULT_SPINS, new ItemStack(Knitting.BISON_YARN.get(), WOOL_PER_SPIN)), null);
        // Two weave into a Woolen Cloth of their colour on the Weaving Loom.
        output.accept(ReikosFarming.id("weaving/woolen_cloth_from_bison_wool"), new WeavingRecipe(Ingredient.of(wool), WOOL_PER_CLOTH,
                WeavingRecipe.DEFAULT_PASSES, new ItemStack(Textiles.WOOLEN_CLOTH.get())), null);
        // Four make a block of wool: brown from the natural (undyed) wool, or the colour they were dyed.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.BUILDING_BLOCKS, Items.BROWN_WOOL)
                .requires(DataComponentIngredient.of(true, DataComponentPredicate.EMPTY, wool), WOOL_PER_BLOCK)
                .group("wool_from_bison_wool")
                .unlockedBy("has_bison_wool", has(wool))
                .save(output, ReikosFarming.id("brown_wool_from_bison_wool"));
        for (DyeColor color : DyeColor.values()) {
            Item block = BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(color.getName() + "_wool"));
            ShapelessRecipeBuilder.shapeless(RecipeCategory.BUILDING_BLOCKS, block)
                    .requires(DataComponentIngredient.of(false, Dyeing.DYE_COLOR.get(), color, wool), WOOL_PER_BLOCK)
                    .group("wool_from_bison_wool")
                    .unlockedBy("has_bison_wool", has(wool))
                    .save(output, ReikosFarming.id(color.getName() + "_wool_from_" + color.getName() + "_bison_wool"));
        }
        // The Bison Robe: two tanned pelts, hair and all, lined and edged with Bison Wool.
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, Bison.BISON_ROBE.get())
                .pattern("W W")
                .pattern("PWP")
                .define('W', wool)
                .define('P', Tanning.TANNED_PELT.get())
                .unlockedBy("has_bison_wool", has(wool))
                .save(output);
    }

    private static void owls(RecipeOutput output) {
        // The Owl Box: a plank box with a door hole, under a slab roof.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, BarnOwls.OWL_BOX_ITEM.get())
                .pattern("SSS")
                .pattern("P P")
                .pattern("PPP")
                .define('S', ItemTags.WOODEN_SLABS)
                .define('P', ItemTags.PLANKS)
                .unlockedBy("has_planks", has(ItemTags.PLANKS))
                .save(output);
        // An Owl Pellet crumbles into bone meal.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.BONE_MEAL, BONE_MEAL_PER_PELLET)
                .requires(BarnOwls.OWL_PELLET.get())
                .unlockedBy("has_owl_pellet", has(BarnOwls.OWL_PELLET.get()))
                .save(output, ReikosFarming.id("bone_meal_from_owl_pellet"));
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // What bison eat: wheat, and oats where there are any.
        tag.apply(Bison.FOOD).add(Items.WHEAT).addOptionalTag(common("crops/oat"));

        // The meat, raw and cooked, under the names other mods look for it by.
        Item raw = Bison.RAW_BISON.get();
        Item steak = Bison.BISON_STEAK.get();
        tag.apply(ItemTags.MEAT).add(raw, steak, Bison.BISON_JERKY.get());
        tag.apply(Tags.Items.FOODS_RAW_MEAT).add(raw);
        tag.apply(Tags.Items.FOODS_COOKED_MEAT).add(steak);
        tag.apply(common("rawmeats/rawbison")).add(raw);
        tag.apply(common("rawmeats")).addTag(common("rawmeats/rawbison"));
        tag.apply(common("rawbison")).add(raw);
        tag.apply(common("cookedbison")).add(steak);
        tag.apply(Tags.Items.FOODS_SOUP).add(Bison.BISON_CHILI.get());
        tag.apply(Tags.Items.FOODS).add(Bison.BISON_JERKY.get(), Bison.BISON_BURGER.get(), Bison.BISON_CHILI.get());

        // Bison Wool takes dye in the Dye Vat and keeps in Produce Crates, like the other fibers.
        tag.apply(Dyeing.VAT_DYEABLE).add(Bison.BISON_WOOL.get());
        tag.apply(ModTags.Items.CRATE_STORABLE).add(Bison.BISON_WOOL.get());
        // The Bison Robe is chest armour, and it keeps powder snow off you like leather.
        tag.apply(ItemTags.CHEST_ARMOR).add(Bison.BISON_ROBE.get());
        tag.apply(ItemTags.FREEZE_IMMUNE_WEARABLES).add(Bison.BISON_ROBE.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        // Bison spawn on grass, and on the snow of the snowy plains.
        tag.apply(Bison.SPAWNS_ON).addTag(BlockTags.ANIMALS_SPAWNABLE_ON).add(Blocks.SNOW, Blocks.SNOW_BLOCK);
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(BarnOwls.OWL_BOX.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        EntityType<?> bison = Bison.ENTITY.get();
        // A bison is farm stock like a cow: fed at troughs, herded by the dog, sheared by the Shearing Station, cared for,
        // grazing paddocks and leaving manure. Too big for a livestock trailer. Its hide makes two Raw Hides.
        tag.apply(ModTags.EntityTypes.EATS_ANIMAL_FEED).add(bison);
        tag.apply(Tanning.HIDE_ANIMALS).add(bison);
        tag.apply(Tanning.BIG_HIDE_ANIMALS).add(bison);
        tag.apply(FarmDogs.HERDS).add(bison);
        tag.apply(Shearing.SHEARS).add(bison);
        tag.apply(AnimalCare.CARED_FOR).add(bison);
        tag.apply(Composting.MAKES_MANURE).add(bison);
        tag.apply(RotationalGrazing.GRAZERS).add(bison);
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
            owlBox();
            var items = provider.itemModels();
            for (var egg : List.of(Bison.SPAWN_EGG, BarnOwls.SPAWN_EGG)) {
                items.withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
            }
            for (var item : Bison.GOODS) {
                items.basicItem(item.get());
            }
            items.basicItem(BarnOwls.OWL_PELLET.get());
        }

        /** A box with each face cut from its texture where it lies in the block. */
        private static void box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture) {
            model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> {
                switch (side) {
                    case UP, DOWN -> face.texture(texture).uvs(x1, z1, x2, z2);
                    case NORTH, SOUTH -> face.texture(texture).uvs(x1, 16 - y2, x2, 16 - y1);
                    default -> face.texture(texture).uvs(z1, 16 - y2, z2, 16 - y1);
                }
            }).end();
        }

        /**
         * The Owl Box, facing north: a tall plank box with a round door hole in its front (dark, or with an owl's pale face in it
         * when one is roosting), a perch ledge under the door, and an overhanging roof. Turned to face the way it was placed.
         */
        private void owlBox() {
            ModelFile[] models = new ModelFile[2];
            for (int owl = 0; owl < 2; owl++) {
                BlockModelBuilder model = provider.models().getBuilder(owl == 1 ? "owl_box_owl" : "owl_box")
                        .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                        .texture("particle", provider.modLoc("block/owl_box_side"))
                        .texture("side", provider.modLoc("block/owl_box_side"))
                        .texture("front", provider.modLoc("block/owl_box_front" + (owl == 1 ? "_owl" : "")))
                        .texture("top", provider.modLoc("block/owl_box_top"));
                // The body, its front face showing the door.
                model.element().from(2, 0, 3).to(14, 12, 15).allFaces((side, face) -> {
                    switch (side) {
                        case NORTH -> face.texture("#front").uvs(2, 4, 14, 16);
                        case UP, DOWN -> face.texture("#top").uvs(2, 3, 14, 15);
                        case SOUTH -> face.texture("#side").uvs(2, 4, 14, 16);
                        default -> face.texture("#side").uvs(3, 4, 15, 16);
                    }
                }).end();
                box(model, 1, 12, 2, 15, 14, 16, "#top");
                box(model, 5, 3, 0, 11, 4, 3, "#top");
                models[owl] = model;
            }
            provider.getVariantBuilder(BarnOwls.OWL_BOX.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(models[state.getValue(OwlBoxBlock.OWL) ? 1 : 0])
                    .rotationY(((int) state.getValue(OwlBoxBlock.FACING).toYRot() + 180) % 360)
                    .build());
            provider.simpleBlockItem(BarnOwls.OWL_BOX.get(), models[0]);
        }
    }
}
