package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bakery.BakingRecipe;
import io.github.reiko45.reikosfarming.canning.Canning;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.cellar.RootCellars;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.corn.CornDrying;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.felt.Felting;
import io.github.reiko45.reikosfarming.hearth.HearthBakingRecipe;
import io.github.reiko45.reikosfarming.hearth.HeatLevel;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.peafowl.HatPlumeRecipe;
import io.github.reiko45.reikosfarming.peafowl.Peafowl;
import io.github.reiko45.reikosfarming.potato.PotatoCropBlock;
import io.github.reiko45.reikosfarming.potato.PotatoDishes;
import io.github.reiko45.reikosfarming.potato.PotatoVariety;
import io.github.reiko45.reikosfarming.potato.Potatoes;
import io.github.reiko45.reikosfarming.preserve.HerbPreserves;
import io.github.reiko45.reikosfarming.ratite.Ratites;
import io.github.reiko45.reikosfarming.soil.SoilAcidity;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SpecialRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.SmokingRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.common.conditions.NotCondition;

/**
 * Recipes, tags and models for potato varieties (baking them, the four potato dishes, the Chitting Tray, which dishes each
 * variety is best for) and peafowl (what they eat and roost on, the Peacock Fan and hat plumes). Kept apart from the providers
 * so they stay readable; they call {@link #recipes}, {@link #items}, {@link #blocks}, {@link #entities} and {@link #models}.
 * (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class PotatoPeafowlData extends RecipeProvider {
    /** Ticks a potato takes to bake: the same as vanilla's, in a furnace, smoker, over a campfire and in the hearth. */
    private static final int SMELT_TIME = 200;
    private static final int SMOKE_TIME = 100;
    private static final int CAMPFIRE_TIME = 600;
    private static final int HEARTH_TIME = 400;
    private static final float BAKE_XP = 0.35F;
    /** Roast potatoes a Bakery Oven batch makes, and how long they take. */
    private static final int ROAST_COUNT = 3;
    private static final int ROAST_TIME = 500;

    private PotatoPeafowlData() {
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
        potatoes(output);
        dishes(output);
        peafowl(output);
    }

    private static void potatoes(RecipeOutput output) {
        // The Chitting Tray: an egg-box of slabs with a paper lining.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Potatoes.CHITTING_TRAY_ITEM.get())
                .pattern("#P#")
                .pattern("###")
                .define('#', ItemTags.WOODEN_SLABS)
                .define('P', Items.PAPER)
                .unlockedBy("has_potato", has(Potatoes.CHITTABLE))
                .save(output);
        // Each variety bakes into a baked potato that remembers what it was (a russet's comes out silver), wherever vanilla's
        // potato bakes.
        for (PotatoVariety variety : PotatoVariety.values()) {
            String name = variety.getSerializedName();
            Ingredient potato = Ingredient.of(variety.potato());
            ItemStack baked = PotatoDishes.bakedPotato(variety);
            output.accept(ReikosFarming.id("cooking/baked_" + name + "_potato"),
                    new SmeltingRecipe("baked_potato", CookingBookCategory.FOOD, potato, baked, BAKE_XP, SMELT_TIME), null);
            output.accept(ReikosFarming.id("cooking/baked_" + name + "_potato_smoking"),
                    new SmokingRecipe("baked_potato", CookingBookCategory.FOOD, potato, baked, BAKE_XP, SMOKE_TIME), null);
            output.accept(ReikosFarming.id("cooking/baked_" + name + "_potato_campfire_cooking"),
                    new CampfireCookingRecipe("baked_potato", CookingBookCategory.FOOD, potato, baked, BAKE_XP, CAMPFIRE_TIME), null);
            output.accept(ReikosFarming.id("hearth_baking/baked_" + name + "_potato"),
                    new HearthBakingRecipe(potato, baked, HeatLevel.WARM, HEARTH_TIME), null);
        }
    }

    private static void dishes(RecipeOutput output) {
        var foodCoreLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE);
        var foodExtendedLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_EXTENDED);
        RecipeOutput foodCore = output.withConditions(foodCoreLoaded);
        RecipeOutput noFoodCore = output.withConditions(new NotCondition(foodCoreLoaded));
        RecipeOutput foodExtended = output.withConditions(foodExtendedLoaded);
        RecipeOutput noFoodExtended = output.withConditions(new NotCondition(foodExtendedLoaded));
        // HarvestCraft's own mashed potatoes, potato salad, roast potatoes and chips take over from ours when its Food Core or
        // Food Extended is loaded: these recipes make theirs instead.
        for (boolean harvestCraft : new boolean[] {false, true}) {
            String suffix = harvestCraft ? "_harvestcraft" : "";
            // Mashed Potatoes: two baked potatoes mashed with butter and milk, in a bowl.
            Item mashed = harvestCraft ? harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "mashedpotatoesitem") : PotatoDishes.MASHED_POTATOES.get();
            ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, mashed)
                    .requires(Items.BOWL)
                    .requires(Items.BAKED_POTATO, 2)
                    .requires(ModTags.Items.BUTTER)
                    .requires(ModTags.Items.MILK)
                    .unlockedBy("has_baked_potato", has(Items.BAKED_POTATO))
                    .save(harvestCraft ? foodCore : noFoodCore, ReikosFarming.id("mashed_potatoes" + suffix));
            // Potato Salad: two potatoes with an egg and a dressing of oil, in a bowl.
            Item salad = harvestCraft ? harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "potatosaladitem") : PotatoDishes.POTATO_SALAD.get();
            ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, salad)
                    .requires(Items.BOWL)
                    .requires(Tags.Items.CROPS_POTATO)
                    .requires(Tags.Items.CROPS_POTATO)
                    .requires(Tags.Items.EGGS)
                    .requires(ModTags.Items.COOKING_OIL)
                    .unlockedBy("has_potato", has(Tags.Items.CROPS_POTATO))
                    .save(harvestCraft ? foodExtended : noFoodExtended, ReikosFarming.id("potato_salad" + suffix));
            // Potato Chips: a potato sliced thin and crisped in oil, salted.
            Item chips = harvestCraft ? harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "potatochipsitem") : PotatoDishes.POTATO_CHIPS.get();
            ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, chips, 2)
                    .requires(Tags.Items.CROPS_POTATO)
                    .requires(ModTags.Items.COOKING_OIL)
                    .requires(HerbPreserves.C_SALT)
                    .unlockedBy("has_potato", has(Tags.Items.CROPS_POTATO))
                    .save(harvestCraft ? foodCore : noFoodCore, ReikosFarming.id("potato_chips" + suffix));
            // Roast Potatoes: two potatoes tossed in oil and herbs, roasted in the Bakery Oven.
            Item roast = harvestCraft ? harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "roastpotatoesitem") : PotatoDishes.ROAST_POTATOES.get();
            (harvestCraft ? foodExtended : noFoodExtended).accept(ReikosFarming.id("baking/roast_potatoes" + suffix), new BakingRecipe(
                    List.of(Ingredient.of(Tags.Items.CROPS_POTATO), Ingredient.of(Tags.Items.CROPS_POTATO), Ingredient.of(ModTags.Items.COOKING_OIL),
                            Ingredient.of(common("herbs"))), new ItemStack(roast, ROAST_COUNT), ROAST_TIME), null);
        }
    }

    private static void peafowl(RecipeOutput output) {
        // A Peacock Fan: five train feathers on a stick, a White Peacock Fan from a white peacock's.
        fan(output, Peafowl.PEACOCK_FAN.get(), Peafowl.PEACOCK_FEATHER.get());
        fan(output, Peafowl.WHITE_PEACOCK_FAN.get(), Peafowl.WHITE_PEACOCK_FEATHER.get());
        // A plume into a hat, or out of it again.
        SpecialRecipeBuilder.special(HatPlumeRecipe::new).save(output, ReikosFarming.id("hat_plume"));
    }

    private static void fan(RecipeOutput output, Item fan, Item feather) {
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, fan)
                .pattern("FFF")
                .pattern("FSF")
                .define('F', feather)
                .define('S', Items.STICK)
                .unlockedBy("has_" + BuiltInRegistries.ITEM.getKey(feather).getPath(), has(feather))
                .save(output);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // The varieties are potatoes to every recipe, machine and animal that takes potatoes, and keep in a root cellar.
        for (PotatoVariety variety : PotatoVariety.values()) {
            Item potato = variety.potato();
            tag.apply(Tags.Items.CROPS_POTATO).add(potato);
            tag.apply(Tags.Items.FOODS_VEGETABLE).add(potato);
            tag.apply(RootCellars.CELLAR_PRODUCE).add(potato);
            tag.apply(Canning.CANNING_VEGETABLES).add(potato);
            tag.apply(ModTags.Items.CRATE_STORABLE).add(potato, variety.chitted());
            tag.apply(ItemTags.PIG_FOOD).add(potato);
            tag.apply(ItemTags.VILLAGER_PLANTABLE_SEEDS).add(potato);
        }
        tag.apply(ModTags.Items.CRATE_STORABLE).add(Potatoes.CHITTED_POTATO.get());
        // What sprouts on a Chitting Tray, and the potatoes (raw or baked) that count towards a dish's variety.
        tag.apply(Potatoes.CHITTABLE).add(Items.POTATO).add(Potatoes.POTATOES.stream().map(potato -> (Item) potato.get()).toArray(Item[]::new));
        tag.apply(PotatoDishes.DISH_POTATOES).addTag(Tags.Items.CROPS_POTATO).add(Items.BAKED_POTATO);
        PotatoDishes.DISHES.forEach(dish -> tag.apply(Tags.Items.FOODS).add(dish.get()));

        // Which dishes each variety is best for. A floury russet bakes, mashes and fries; a waxy red holds together in salads,
        // stews and soups; a purple roasts and crisps, and keeps its colour.
        String core = HarvestCraftCompat.FOOD_CORE;
        String extended = HarvestCraftCompat.FOOD_EXTENDED;
        tag.apply(PotatoVariety.RUSSET.dishes())
                .add(Items.BAKED_POTATO, PotatoDishes.MASHED_POTATOES.get(), io.github.reiko45.reikosfarming.fryer.Frying.FRIES.get(),
                        io.github.reiko45.reikosfarming.dairy.CulturedDairy.LOADED_BAKED_POTATO.get())
                .addOptional(ResourceLocation.fromNamespaceAndPath(core, "friesitem"))
                .addOptional(ResourceLocation.fromNamespaceAndPath(core, "mashedpotatoesitem"))
                .addOptional(ResourceLocation.fromNamespaceAndPath(core, "butteredbakedpotatoitem"))
                .addOptional(ResourceLocation.fromNamespaceAndPath(core, "fishandchipsitem"))
                .addOptional(ResourceLocation.fromNamespaceAndPath(extended, "garlicmashedpotatoesitem"))
                .addOptional(ResourceLocation.fromNamespaceAndPath(extended, "bangersandmashitem"))
                .addOptional(ResourceLocation.fromNamespaceAndPath(extended, "potatoskinsitem"))
                .addOptional(ResourceLocation.fromNamespaceAndPath(extended, "loadedbakedpotatoitem"))
                .addOptional(ResourceLocation.fromNamespaceAndPath(extended, "scallionbakedpotatoitem"))
                .addOptional(ResourceLocation.fromNamespaceAndPath(extended, "steakandchipsitem"));
        tag.apply(PotatoVariety.RED.dishes())
                .add(PotatoDishes.POTATO_SALAD.get(), io.github.reiko45.reikosfarming.deer.Deer.VENISON_STEW.get(),
                        io.github.reiko45.reikosfarming.traps.FishTraps.CRAYFISH_BOIL.get())
                .addOptional(ResourceLocation.fromNamespaceAndPath(core, "potatosoupitem"))
                .addOptional(ResourceLocation.fromNamespaceAndPath(extended, "potatosaladitem"))
                .addOptional(ResourceLocation.fromNamespaceAndPath(extended, "potatoandleeksoupitem"))
                .addOptional(ResourceLocation.fromNamespaceAndPath(extended, "potatoesobrienitem"))
                .addOptional(ResourceLocation.fromNamespaceAndPath(extended, "cornedbeefandcabbageitem"));
        tag.apply(PotatoVariety.PURPLE.dishes())
                .add(PotatoDishes.ROAST_POTATOES.get(), PotatoDishes.POTATO_CHIPS.get())
                .addOptional(ResourceLocation.fromNamespaceAndPath(core, "potatochipsitem"))
                .addOptional(ResourceLocation.fromNamespaceAndPath(extended, "roastpotatoesitem"))
                .addOptional(ResourceLocation.fromNamespaceAndPath(extended, "bbqpotatochipsitem"))
                .addOptional(ResourceLocation.fromNamespaceAndPath(extended, "cheddarandsourcreampotatochipsitem"))
                .addOptional(ResourceLocation.fromNamespaceAndPath(extended, "sourcreamandonionpotatochipsitem"));

        // Peafowl eat seeds and corn kernels, like the other farm birds.
        tag.apply(Peafowl.FOOD).addTag(ModTags.Items.SEEDS).add(CornDrying.CORN_KERNELS.get());
        // Their feathers are feathers; a hat takes a peacock's, an ostrich's plume or a plain feather.
        tag.apply(Tags.Items.FEATHERS).add(Peafowl.PEACOCK_FEATHER.get(), Peafowl.WHITE_PEACOCK_FEATHER.get());
        tag.apply(Peafowl.PLUMES).add(Peafowl.PEACOCK_FEATHER.get(), Peafowl.WHITE_PEACOCK_FEATHER.get(), Ratites.OSTRICH_PLUME.get(),
                Items.FEATHER);
        tag.apply(Peafowl.PLUMED_HATS).add(Felting.FELT_HAT.get(), Knitting.KNIT_CAP.get(), Items.LEATHER_HELMET, Items.CHAINMAIL_HELMET,
                Items.IRON_HELMET, Items.GOLDEN_HELMET, Items.DIAMOND_HELMET, Items.NETHERITE_HELMET, Items.TURTLE_HELMET);
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        // The varieties grow like potatoes: crops that keep their farmland, and like acid soil.
        for (PotatoVariety variety : PotatoVariety.values()) {
            Block crop = variety.crop();
            tag.apply(BlockTags.CROPS).add(crop);
            tag.apply(BlockTags.MAINTAINS_FARMLAND).add(crop);
            tag.apply(SoilAcidity.ACID_LOVING_CROPS).add(crop);
        }
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(Potatoes.CHITTING_TRAY.get());
        // Peafowl fly up to roost on fences, walls and in the leaves of trees.
        tag.apply(Peafowl.PERCHES).addTag(BlockTags.FENCES).addTag(BlockTags.WALLS).addTag(BlockTags.LEAVES);
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        EntityType<?> peafowl = Peafowl.ENTITY.get();
        // A peafowl is a farm bird like a guinea fowl: fed at troughs, herded by the dog, cared for, leaving manure and riding in a
        // livestock trailer.
        tag.apply(ModTags.EntityTypes.EATS_ANIMAL_FEED).add(peafowl);
        tag.apply(FarmDogs.HERDS).add(peafowl);
        tag.apply(AnimalCare.CARED_FOR).add(peafowl);
        tag.apply(Composting.MAKES_MANURE).add(peafowl);
        tag.apply(com.reiko.cars.trailer.Livestock.TAG).add(peafowl);
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        var models = provider.models();
        var items = provider.itemModels();
        for (PotatoVariety variety : PotatoVariety.values()) {
            String name = variety.getSerializedName() + "_potato";
            provider.getVariantBuilder(variety.crop()).forAllStates(state -> {
                String stage = name + "_stage" + PotatoCropBlock.stage(state.getValue(CropBlock.AGE));
                return ConfiguredModel.builder().modelFile(models.crop(stage, provider.modLoc("block/" + stage)).renderType("cutout")).build();
            });
        }
        Potatoes.POTATOES.forEach(item -> items.basicItem(item.get()));
        Potatoes.CHITTED.forEach(item -> items.basicItem(item.get()));
        PotatoDishes.DISHES.forEach(item -> items.basicItem(item.get()));
        chittingTray(provider);

        items.withExistingParent(Peafowl.SPAWN_EGG.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
        items.basicItem(Peafowl.PEACOCK_FEATHER.get());
        items.basicItem(Peafowl.WHITE_PEACOCK_FEATHER.get());
        items.handheldItem(Peafowl.PEACOCK_FAN.get());
        items.handheldItem(Peafowl.WHITE_PEACOCK_FAN.get());
    }

    /**
     * The Chitting Tray, facing north: a low egg-box, its six cups (three across, two along) parted by thin dividers. The cups
     * are drawn in by {@code ChittingTrayRenderer} at x 4, 8, 12 and z 6, 10.
     */
    private static void chittingTray(BlockStateProvider provider) {
        String texture = "tray";
        BlockModelBuilder tray = provider.models().getBuilder("block/chitting_tray")
                .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                .texture("particle", provider.modLoc("block/chitting_tray"))
                .texture(texture, provider.modLoc("block/chitting_tray"));
        box(tray, 1, 0, 3, 15, 1, 13, texture);
        box(tray, 1, 1, 3, 15, 3, 4, texture);
        box(tray, 1, 1, 12, 15, 3, 13, texture);
        box(tray, 1, 1, 4, 2, 3, 12, texture);
        box(tray, 14, 1, 4, 15, 3, 12, texture);
        box(tray, 5.7F, 1, 4, 6.3F, 2.5F, 12, texture);
        box(tray, 9.7F, 1, 4, 10.3F, 2.5F, 12, texture);
        box(tray, 2, 1, 7.7F, 14, 2.5F, 8.3F, texture);
        provider.horizontalBlock(Potatoes.CHITTING_TRAY.get(), tray);
        provider.itemModels().withExistingParent(Potatoes.CHITTING_TRAY_ITEM.getId().getPath(), provider.modLoc("block/chitting_tray"));
    }

    private static void box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture) {
        model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> {
            switch (side) {
                case UP, DOWN -> face.texture("#" + texture).uvs(x1, z1, x2, z2);
                case NORTH, SOUTH -> face.texture("#" + texture).uvs(x1, 16 - y2, x2, 16 - y1);
                default -> face.texture("#" + texture).uvs(z1, 16 - y2, z2, 16 - y1);
            }
            if (side == Direction.DOWN && y1 == 0) {
                face.cullface(Direction.DOWN);
            }
        }).end();
    }
}
