package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.alligator.Alligators;
import io.github.reiko45.reikosfarming.badger.Badgers;
import io.github.reiko45.reikosfarming.bamboo.BambooGrove;
import io.github.reiko45.reikosfarming.bear.BearDenBlock;
import io.github.reiko45.reikosfarming.bear.Bears;
import io.github.reiko45.reikosfarming.beaver.Beavers;
import io.github.reiko45.reikosfarming.boar.WildBoars;
import io.github.reiko45.reikosfarming.critter.NightCritters;
import io.github.reiko45.reikosfarming.deer.Deer;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.dog.HerdingDogs;
import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.fruit.GreenhouseFruits;
import io.github.reiko45.reikosfarming.gamebird.GameBirds;
import io.github.reiko45.reikosfarming.goose.Geese;
import io.github.reiko45.reikosfarming.guinea.GuineaFowl;
import io.github.reiko45.reikosfarming.guineapig.GuineaPigs;
import io.github.reiko45.reikosfarming.hedge.Hedgerows;
import io.github.reiko45.reikosfarming.hedgehog.Hedgehogs;
import io.github.reiko45.reikosfarming.leather.Tanning;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.mini.MiniAnimals;
import io.github.reiko45.reikosfarming.muskox.MuskOxen;
import io.github.reiko45.reikosfarming.otter.Otters;
import io.github.reiko45.reikosfarming.pepper.HotPeppers;
import io.github.reiko45.reikosfarming.pigeon.Pigeons;
import io.github.reiko45.reikosfarming.predator.Predators;
import io.github.reiko45.reikosfarming.quail.Quails;
import io.github.reiko45.reikosfarming.silk.Sericulture;
import io.github.reiko45.reikosfarming.songbird.Songbirds;
import io.github.reiko45.reikosfarming.squirrel.Squirrels;
import io.github.reiko45.reikosfarming.swan.Swans;
import io.github.reiko45.reikosfarming.turkey.Turkeys;
import io.github.reiko45.reikosfarming.vineyard.Vineyard;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;

/**
 * Recipes, tags and models for bears (their meat, Bear Spray, the Bear Bell and the Bear Den) and for coyotes and bobcats. Kept
 * apart from the providers so they stay readable; they call {@link #recipes}, {@link #items}, {@link #blocks},
 * {@link #entities} and {@link #models}. (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class BearPredatorData extends RecipeProvider {
    /** HarvestCraft's berry crops, by what's between "pam" and "crop" in their names. */
    private static final String[] BERRY_CROPS = {"blackberry", "raspberry", "blueberry", "elderberry", "huckleberry", "mulberry",
            "strawberry"};

    private BearPredatorData() {
        super(null, null);
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // Bear Spray: hot peppers in a bottle, with a nozzle.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Bears.BEAR_SPRAY.get())
                .pattern(" N ")
                .pattern("PBP")
                .define('N', Tags.Items.NUGGETS_IRON)
                .define('P', HotPeppers.HOT_PEPPERS)
                .define('B', Items.GLASS_BOTTLE)
                .unlockedBy("has_hot_pepper", has(HotPeppers.HOT_PEPPERS))
                .save(output);
        // A Bear Bell: a little iron bell on a leather strap.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Bears.BEAR_BELL.get())
                .pattern("L")
                .pattern("N")
                .pattern("N")
                .define('L', Tags.Items.LEATHERS)
                .define('N', Tags.Items.NUGGETS_IRON)
                .unlockedBy("has_leather", has(Tags.Items.LEATHERS))
                .save(output);
        // Bear cooked like any meat.
        Item raw = Bears.RAW_BEAR.get();
        Item cooked = Bears.COOKED_BEAR.get();
        Ingredient ingredient = Ingredient.of(raw);
        SimpleCookingRecipeBuilder.smelting(ingredient, RecipeCategory.FOOD, cooked, 0.35F, 200)
                .unlockedBy("has_raw_bear", has(raw))
                .save(output);
        SimpleCookingRecipeBuilder.smoking(ingredient, RecipeCategory.FOOD, cooked, 0.35F, 100)
                .unlockedBy("has_raw_bear", has(raw))
                .save(output, ReikosFarming.id("cooked_bear_from_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(ingredient, RecipeCategory.FOOD, cooked, 0.35F, 600)
                .unlockedBy("has_raw_bear", has(raw))
                .save(output, ReikosFarming.id("cooked_bear_from_campfire_cooking"));
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // The meat, raw and cooked, under the names other mods look for it by.
        Item raw = Bears.RAW_BEAR.get();
        Item cooked = Bears.COOKED_BEAR.get();
        tag.apply(ItemTags.MEAT).add(raw, cooked);
        tag.apply(Tags.Items.FOODS_RAW_MEAT).add(raw);
        tag.apply(Tags.Items.FOODS_COOKED_MEAT).add(cooked);
        tag.apply(common("rawmeats")).add(raw);
        // What a coyote or bobcat makes off with after a kill: any raw meat. A bobcat goes into a trap for chicken or rabbit.
        tag.apply(Predators.MEAT).addTag(Tags.Items.FOODS_RAW_MEAT).addTag(ItemTags.MEAT);
        tag.apply(Predators.BOBCAT_BAIT).add(Items.CHICKEN, Items.RABBIT);
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        // What a bear strips of its berries: bushes, strawberries, hedges, vines, and HarvestCraft's berry crops.
        var berries = tag.apply(Bears.BERRIES).add(Blocks.SWEET_BERRY_BUSH, GreenhouseFruits.STRAWBERRY_PLANT.get(),
                Sericulture.MULBERRY_BUSH.get(), Vineyard.GRAPE_TRELLIS.get(), BambooGrove.BAMBOO_TRELLIS.get());
        berries.addTag(Hedgerows.HEDGES_TAG);
        for (String berry : BERRY_CROPS) {
            berries.addOptional(ResourceLocation.fromNamespaceAndPath("pamhc2crops", "pam" + berry + "crop"));
        }
        // Where a bear digs its den: into earth, gravel or packed snow.
        tag.apply(Bears.DEN_DIGGABLE).add(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.ROOTED_DIRT,
                Blocks.MYCELIUM, Blocks.MOSS_BLOCK, Blocks.GRAVEL, Blocks.SNOW_BLOCK);
        tag.apply(BlockTags.MINEABLE_WITH_SHOVEL).add(Bears.DEN.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        EntityType<?> blackBear = Bears.BLACK_BEAR.get();
        EntityType<?> grizzly = Bears.GRIZZLY_BEAR.get();
        EntityType<?> coyote = Predators.COYOTE.get();
        EntityType<?> bobcat = Predators.BOBCAT.get();
        // Bear Spray sends off bears and any other wild raider.
        tag.apply(Bears.SPRAY_REPELS).add(blackBear, grizzly, coyote, bobcat, WildBoars.ENTITY.get(), NightCritters.RACCOON.get(),
                NightCritters.SKUNK.get(), NightCritters.OPOSSUM.get(), Badgers.ENTITY.get(), Alligators.ENTITY.get(), EntityType.FOX,
                EntityType.WOLF, EntityType.POLAR_BEAR);
        // A bear's hide is a big one, for the Tanning Vat.
        tag.apply(Tanning.HIDE_ANIMALS).add(blackBear, grizzly);
        tag.apply(Tanning.BIG_HIDE_ANIMALS).add(blackBear, grizzly);
        // What coyotes and bobcats hunt: farm birds and other small animals, mice, and the young of the bigger ones.
        tag.apply(Predators.PREY).add(EntityType.CHICKEN, EntityType.RABBIT, Ducks.ENTITY.get(), Turkeys.ENTITY.get(), Quails.ENTITY.get(),
                GuineaFowl.ENTITY.get(), Pigeons.ENTITY.get(), GameBirds.PHEASANT.get(), GameBirds.PARTRIDGE.get(), GuineaPigs.ENTITY.get(),
                Mice.ENTITY.get(), Squirrels.ENTITY.get());
        tag.apply(Predators.YOUNG_PREY).add(EntityType.SHEEP, EntityType.GOAT, EntityType.PIG, MiniAnimals.MINI_GOAT.get(),
                MiniAnimals.MINI_PIG.get(), Deer.ENTITY.get());
        // What they won't face.
        tag.apply(Predators.THREATS).add(FarmDogs.ENTITY.get(), HerdingDogs.BORDER_COLLIE.get(), HerdingDogs.CORGI.get(), EntityType.WOLF,
                EntityType.IRON_GOLEM, EntityType.POLAR_BEAR, blackBear, grizzly, Alligators.ENTITY.get());
        // Who stands guard over the flock, and against what.
        tag.apply(Predators.GUARDS).add(EntityType.LLAMA, EntityType.DONKEY, EntityType.MULE);
        tag.apply(Predators.LIVESTOCK_PREDATORS).add(coyote, bobcat, EntityType.FOX);
        // The Farm Dog sees all four off its fields; guinea fowl, geese and swans raise the alarm at the hunters.
        tag.apply(FarmDogs.CHASES).add(blackBear, grizzly, coyote, bobcat);
        tag.apply(GuineaFowl.INTRUDERS).add(coyote, bobcat);
        tag.apply(Geese.INTRUDERS).add(coyote, bobcat);
        tag.apply(Swans.POND_PREDATORS).add(coyote, bobcat);
        // And the other wild animals keep out of their way.
        for (var threats : List.of(NightCritters.THREATS, Beavers.THREATS, Otters.THREATS)) {
            tag.apply(threats).add(blackBear, grizzly, coyote, bobcat);
        }
        for (var threats : List.of(Hedgehogs.THREATS, Squirrels.THREATS, GameBirds.FLUSHES)) {
            tag.apply(threats).add(coyote, bobcat);
        }
        tag.apply(Songbirds.PREDATORS).add(bobcat);
        tag.apply(MuskOxen.PREDATORS).add(grizzly);
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        den(provider);
        var items = provider.itemModels();
        for (var egg : List.of(Bears.BLACK_BEAR_SPAWN_EGG, Bears.GRIZZLY_BEAR_SPAWN_EGG, Predators.COYOTE_SPAWN_EGG,
                Predators.BOBCAT_SPAWN_EGG)) {
            items.withExistingParent(egg.getId().getPath(), provider.mcLoc("item/template_spawn_egg"));
        }
        items.basicItem(Bears.RAW_BEAR.get());
        items.basicItem(Bears.COOKED_BEAR.get());
        items.basicItem(Bears.BEAR_SPRAY.get());
        items.basicItem(Bears.BEAR_BELL.get());
    }

    /**
     * A box of a mound bigger than its block, cut up where it crosses the edge of a block so that its textures ({@code top} on
     * the up side, {@code side} on the rest) carry on over it without stretching.
     */
    private static void heap(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String side, String top) {
        for (float x = x1; x < x2; x = nextEdge(x)) {
            for (float y = y1; y < y2; y = nextEdge(y)) {
                for (float z = z1; z < z2; z = nextEdge(z)) {
                    float toX = Math.min(x2, nextEdge(x));
                    float toY = Math.min(y2, nextEdge(y));
                    float toZ = Math.min(z2, nextEdge(z));
                    float u1 = x - tile(x);
                    float u2 = toX - tile(x);
                    float v1 = 16 - (toY - tile(y));
                    float v2 = 16 - (y - tile(y));
                    float w1 = z - tile(z);
                    float w2 = toZ - tile(z);
                    boolean west = x == x1;
                    boolean east = toX == x2;
                    boolean down = y == y1;
                    boolean up = toY == y2;
                    boolean north = z == z1;
                    boolean south = toZ == z2;
                    BlockModelBuilder.ElementBuilder element = model.element().from(x, y, z).to(toX, toY, toZ);
                    if (north) {
                        element.face(Direction.NORTH).texture(side).uvs(u1, v1, u2, v2);
                    }
                    if (south) {
                        element.face(Direction.SOUTH).texture(side).uvs(u1, v1, u2, v2);
                    }
                    if (west) {
                        element.face(Direction.WEST).texture(side).uvs(w1, v1, w2, v2);
                    }
                    if (east) {
                        element.face(Direction.EAST).texture(side).uvs(w1, v1, w2, v2);
                    }
                    if (up) {
                        element.face(Direction.UP).texture(top).uvs(u1, w1, u2, w2);
                    }
                    if (down) {
                        element.face(Direction.DOWN).texture(side).uvs(u1, w1, u2, w2);
                    }
                    element.end();
                }
            }
        }
    }

    private static float tile(float at) {
        return Mth.floor(at / 16.0F) * 16.0F;
    }

    private static float nextEdge(float at) {
        return tile(at) + 16.0F;
    }

    /** How much bigger the den is than it's drawn below, about the middle of its block. */
    private static final float DEN_SCALE = 1.2F;

    /** A {@link #heap} of the den, scaled up to a bear's size. */
    private static void mound(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String side, String top) {
        heap(model, 8 + (x1 - 8) * DEN_SCALE, y1 * DEN_SCALE, 8 + (z1 - 8) * DEN_SCALE, 8 + (x2 - 8) * DEN_SCALE, y2 * DEN_SCALE,
                8 + (z2 - 8) * DEN_SCALE, side, top);
    }

    /** Snow lying on the den's steps, hanging down over their edges here and there, and drifted up round the foot of it. */
    private static void snow(BlockModelBuilder model) {
        float[][] banks = {
                // Lying on top of each step.
                {2.7F, 16.2F, 3.7F, 13.3F, 17.7F, 15.3F}, {-0.3F, 14, 0.7F, 16.3F, 15.6F, 18.3F}, {-2.3F, 11, 6, 18.3F, 12.6F, 20.3F},
                {-5.3F, 7, 6, 21.3F, 8.6F, 22.3F}, {-4.3F, 6, -0.3F, 2.8F, 7.7F, 6}, {13.2F, 6, -0.3F, 20.3F, 7.7F, 6},
                {-1.2F, 10, 0.8F, 0, 11.6F, 6}, {16, 10, 0.8F, 17.2F, 11.6F, 6},
                // Hanging down over the edges: the front, the sides and the back.
                {-0.4F, 12.5F, 0.6F, 3.5F, 14, 2}, {12, 13, 0.6F, 16.4F, 14, 2}, {6, 13.2F, 0.6F, 9, 14, 2},
                {-4.4F, 4, -0.4F, -1, 6, 1}, {1, 5, -0.4F, 2.9F, 6, 1}, {15, 4.5F, -0.4F, 18, 6, 1},
                {-5.4F, 4.5F, 8, -4, 7, 13}, {-5.4F, 5.5F, 13, -4, 7, 19}, {20, 5, 7, 21.4F, 7, 11}, {20, 3.5F, 14, 21.4F, 7, 18},
                {-2.4F, 9, 9, -1, 11, 14}, {17, 9.5F, 8, 18.4F, 11, 16}, {0, 4, 21, 6, 7, 22.4F}, {11, 5, 21, 18, 7, 22.4F},
                // Drifted up round the foot of it, clear of the hole.
                {-6.5F, 0, 5, -4.9F, 2.5F, 21}, {-5.6F, 0, -1, -3.9F, 3, 5}, {20.9F, 0, 4, 22.5F, 3, 20}, {19.9F, 0, -1, 21.6F, 2, 4},
                {-4, 0, 21.9F, 20, 2.5F, 23.5F}, {-4, 0, -1.4F, 1.5F, 1.8F, 0.1F}, {14.5F, 0, -1.4F, 20, 1.4F, 0.1F}};
        for (float[] bank : banks) {
            mound(model, bank[0], bank[1], bank[2], bank[3], bank[4], bank[5], "#snow", "#snow");
        }
    }

    /**
     * The Bear Den, facing north: a broad mound of earth and leaf litter, stepped up to a round top, with a dark hole in its
     * front big enough for a bear, roots hanging over it, and a trodden lip. Where it's cold there's snow over the top.
     */
    private static void den(BlockStateProvider provider) {
        ModelFile[] models = new ModelFile[2];
        for (int snowy = 0; snowy < 2; snowy++) {
            BlockModelBuilder model = provider.models().getBuilder(snowy == 1 ? "bear_den_snowy" : "bear_den")
                    .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                    .texture("particle", provider.modLoc("block/bear_den_earth"))
                    .texture("earth", provider.modLoc("block/bear_den_earth"))
                    .texture("top", provider.modLoc("block/bear_den_top"))
                    .texture("mouth", provider.modLoc("block/bear_den_mouth"))
                    .texture("root", provider.mcLoc("block/dark_oak_log"));
            String top = "#top";
            if (snowy == 1) {
                model.texture("snow", provider.mcLoc("block/snow"));
                top = "#snow";
            }
            // The body of the mound, in steps, open at the front between its shoulders.
            mound(model, -5, 0, 6, 21, 8, 22, "#earth", top);
            mound(model, -4, 0, 0, 3, 7, 6, "#earth", top);
            mound(model, 13, 0, 0, 20, 7, 6, "#earth", top);
            mound(model, -2, 8, 5, 18, 12, 20, "#earth", top);
            mound(model, -1, 7, 1, 3, 11, 6, "#earth", top);
            mound(model, 13, 7, 1, 17, 11, 6, "#earth", top);
            mound(model, 0, 11, 1, 16, 15, 18, "#earth", top);
            mound(model, 3, 15, 4, 13, 17, 15, "#earth", top);
            // The dark inside of the hole, its sides and roof.
            mound(model, 3, 0, 5, 13, 11, 6, "#mouth", "#mouth");
            // The trodden lip in front of it, and roots hanging down over it.
            mound(model, 3, 0, -2, 13, 1, 5, "#earth", "#earth");
            mound(model, 4.5F, 8, 0.5F, 5.5F, 12, 1.5F, "#root", "#root");
            mound(model, 7.5F, 9.5F, 0.3F, 8.5F, 12, 1.3F, "#root", "#root");
            mound(model, 10.5F, 7.5F, 0.5F, 11.5F, 12, 1.5F, "#root", "#root");
            if (snowy == 1) {
                snow(model);
            }
            // It's two blocks across: drawn smaller to fit a slot or a hand.
            model.transforms()
                    .transform(ItemDisplayContext.GUI).rotation(30, 225, 0).translation(0, 0.5F, 0).scale(0.34F).end()
                    .transform(ItemDisplayContext.GROUND).translation(0, 3, 0).scale(0.17F).end()
                    .transform(ItemDisplayContext.FIXED).scale(0.3F).end()
                    .transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).rotation(75, 45, 0).translation(0, 2.5F, 0).scale(0.21F).end()
                    .transform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND).rotation(0, 45, 0).scale(0.23F).end()
                    .transform(ItemDisplayContext.FIRST_PERSON_LEFT_HAND).rotation(0, 225, 0).scale(0.23F).end()
                    .end();
            models[snowy] = model;
        }
        provider.getVariantBuilder(Bears.DEN.get()).forAllStatesExcept(state -> ConfiguredModel.builder()
                .modelFile(models[state.getValue(BearDenBlock.SNOWY) ? 1 : 0])
                .rotationY(((int) state.getValue(BearDenBlock.FACING).toYRot() + 180) % 360)
                .build(), BearDenBlock.OCCUPIED);
        provider.simpleBlockItem(Bears.DEN.get(), models[0]);
    }
}
