package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.crayfish.CrayfishHideBlock;
import io.github.reiko45.reikosfarming.crayfish.CrayfishPonds;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import io.github.reiko45.reikosfarming.frog.FrogPonds;
import io.github.reiko45.reikosfarming.frog.PondLampBlock;
import io.github.reiko45.reikosfarming.fryer.FryingRecipe;
import io.github.reiko45.reikosfarming.planter.HerbKind;
import io.github.reiko45.reikosfarming.pond.FishPonds;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.spread.Spreads;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.traps.FishTraps;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.resources.ResourceKey;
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
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.EnchantedCountIncreaseFunction;
import net.minecraft.world.level.storage.loot.functions.SmeltItemFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemEntityPropertyCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.minecraft.advancements.critereon.EntityFlagsPredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.world.level.storage.loot.LootContext;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.common.Tags;

/**
 * Recipes, tags, loot and models for crayfish ponds (the Crayfish Hide, the Bucket of Crayfish and the Crayfish Étouffée) and
 * frog ponds (frog legs and their dishes, and the Pond Lamp). Kept apart from the providers so they stay readable; they call
 * {@link #recipes}, {@link #items}, {@link #blocks}, {@link #entities} and {@link #models}, and {@link Loot} writes the frog's
 * legs. (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class FrogCrayfishData extends RecipeProvider {
    private FrogCrayfishData() {
        super(null, null);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // A Crayfish Hide: bricks fired into a short length of pipe, two at a time.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, CrayfishPonds.CRAYFISH_HIDE_ITEM.get(), 2)
                .pattern("BBB")
                .pattern("B B")
                .define('B', Items.BRICK)
                .unlockedBy("has_brick", has(Items.BRICK))
                .save(output);
        // A Pond Lamp: a lantern hung from a stick arm on top of a fence post.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, FrogPonds.POND_LAMP_ITEM.get())
                .pattern("SS")
                .pattern("FL")
                .pattern("F ")
                .define('S', Tags.Items.RODS_WOODEN)
                .define('F', ItemTags.WOODEN_FENCES)
                .define('L', Ingredient.of(Items.LANTERN, Items.SOUL_LANTERN))
                .unlockedBy("has_lantern", has(Items.LANTERN))
                .save(output);

        // Crayfish Étouffée: crayfish tails smothered in butter over rice, in a bowl.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, CrayfishPonds.CRAYFISH_ETOUFFEE.get())
                .requires(Items.BOWL)
                .requires(FishTraps.COOKED_CRAYFISH.get(), 2)
                .requires(ModTags.Items.BUTTER)
                .requires(ModTags.Items.crop("rice"))
                .unlockedBy("has_cooked_crayfish", has(FishTraps.COOKED_CRAYFISH.get()))
                .save(output);

        // Frog legs cook like any meat, over a campfire, in a smoker or in a furnace, and fry crisp in the Fryer.
        Ingredient raw = Ingredient.of(FrogPonds.RAW_FROG_LEGS.get());
        var hasRaw = has(FrogPonds.RAW_FROG_LEGS.get());
        SimpleCookingRecipeBuilder.smelting(raw, RecipeCategory.FOOD, FrogPonds.COOKED_FROG_LEGS.get(), 0.35F, 200)
                .unlockedBy("has_raw_frog_legs", hasRaw)
                .save(output, ReikosFarming.id("cooking/cooked_frog_legs"));
        SimpleCookingRecipeBuilder.smoking(raw, RecipeCategory.FOOD, FrogPonds.COOKED_FROG_LEGS.get(), 0.35F, 100)
                .unlockedBy("has_raw_frog_legs", hasRaw)
                .save(output, ReikosFarming.id("cooking/cooked_frog_legs_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(raw, RecipeCategory.FOOD, FrogPonds.COOKED_FROG_LEGS.get(), 0.35F, 600)
                .unlockedBy("has_raw_frog_legs", hasRaw)
                .save(output, ReikosFarming.id("cooking/cooked_frog_legs_campfire_cooking"));
        output.accept(ReikosFarming.id("frying/fried_frog_legs"),
                new FryingRecipe("", CookingBookCategory.FOOD, raw, new ItemStack(FrogPonds.FRIED_FROG_LEGS.get()), 0.1F, 120), null);
        // Frog Legs Provençale: sautéed in garlic butter, with parsley.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, FrogPonds.FROG_LEGS_PROVENCALE.get())
                .requires(FrogPonds.COOKED_FROG_LEGS.get(), 2)
                .requires(Spreads.GARLIC_BUTTER.get())
                .requires(HerbKind.PARSLEY.cropTag())
                .unlockedBy("has_cooked_frog_legs", has(FrogPonds.COOKED_FROG_LEGS.get()))
                .save(output);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Crayfish eat Fish Food, worms, grain, rice and kelp: what's fed to them in a pond, and what they pick off the bottom.
        tag.apply(CrayfishPonds.FOOD).addTag(FishFarming.FRY_FOOD).add(Soils.EARTHWORM.get(), Items.WHEAT, Items.KELP, Items.DRIED_KELP)
                .addOptionalTag(ModTags.Items.crop("rice"));
        // Frogs breed, and tadpoles grow, on Earthworms as well as slime balls.
        tag.apply(ItemTags.FROG_FOOD).add(Soils.EARTHWORM.get());
        // Frog legs are meat, raw and cooked, and HarvestCraft's raw meat recipes take them.
        Item raw = FrogPonds.RAW_FROG_LEGS.get();
        tag.apply(ItemTags.MEAT).add(raw, FrogPonds.COOKED_FROG_LEGS.get());
        tag.apply(Tags.Items.FOODS_RAW_MEAT).add(raw);
        tag.apply(Tags.Items.FOODS_COOKED_MEAT).add(FrogPonds.COOKED_FROG_LEGS.get(), FrogPonds.FRIED_FROG_LEGS.get(),
                FrogPonds.FROG_LEGS_PROVENCALE.get());
        tag.apply(common("rawmeats/rawfroglegs")).add(raw);
        tag.apply(common("rawmeats")).addTag(common("rawmeats/rawfroglegs"));
        tag.apply(Tags.Items.FOODS_SOUP).add(CrayfishPonds.CRAYFISH_ETOUFFEE.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_PICKAXE).add(CrayfishPonds.CRAYFISH_HIDE.get());
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(FrogPonds.POND_LAMP.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        EntityType<?> crayfish = CrayfishPonds.ENTITY.get();
        // A crayfish breathes under water, is a water creature for Impaling, and breeds at a Fish Feeder like the pond's fish.
        tag.apply(EntityTypeTags.CAN_BREATHE_UNDER_WATER).add(crayfish);
        tag.apply(EntityTypeTags.AQUATIC).add(crayfish);
        tag.apply(FishPonds.POND_FISH).add(crayfish);
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    // --- Loot

    /** What a frog drops (added to vanilla's frog loot by the frog_legs loot modifier), and the crayfish's own loot. */
    record Loot(HolderLookup.Provider registries) implements LootTableSubProvider {
        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
            // A pair of frog legs, cooked if it died on fire, and another with Looting now and then.
            output.accept(FrogPonds.FROG_LEGS, LootTable.lootTable()
                    .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                            .add(LootItem.lootTableItem(FrogPonds.RAW_FROG_LEGS.get())
                                    .apply(SmeltItemFunction.smelted().when(LootItemEntityPropertyCondition.hasProperties(
                                            LootContext.EntityTarget.THIS,
                                            EntityPredicate.Builder.entity().flags(EntityFlagsPredicate.Builder.flags().setOnFire(true)))))
                                    .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))));
        }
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
            hide();
            lamp();
            var items = provider.itemModels();
            items.withExistingParent(CrayfishPonds.SPAWN_EGG.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
            items.basicItem(CrayfishPonds.CRAYFISH_BUCKET.get());
            items.basicItem(CrayfishPonds.CRAYFISH_ETOUFFEE.get());
            for (var item : FrogPonds.GOODS) {
                items.basicItem(item.get());
            }
        }

        /** A box with each face cut from {@code texture} where it lies in the block. */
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
         * The Crayfish Hide, running north to south: a fired clay pipe, eight-sided across, lying on the bottom and open at both
         * ends, with a little green weed on it.
         */
        private void hide() {
            BlockModelBuilder hide = provider.models().getBuilder("crayfish_hide")
                    .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                    .texture("particle", provider.modLoc("block/crayfish_hide"))
                    .texture("pipe", provider.modLoc("block/crayfish_hide"))
                    .texture("inside", provider.modLoc("block/crayfish_hide_inside"));
            box(hide, 4, 0, 0, 12, 1, 16, "#pipe");
            box(hide, 3, 1, 0, 4, 7, 16, "#pipe");
            box(hide, 12, 1, 0, 13, 7, 16, "#pipe");
            box(hide, 4, 7, 0, 12, 8, 16, "#pipe");
            // The inside corners, rounding the bore off, in the darker clay of the inside.
            for (float[] corner : new float[][] {{4, 1}, {11, 1}, {4, 6}, {11, 6}}) {
                box(hide, corner[0], corner[1], 0.5F, corner[0] + 1, corner[1] + 1, 15.5F, "#inside");
            }
            provider.getVariantBuilder(CrayfishPonds.CRAYFISH_HIDE.get()).forAllStatesExcept(state -> ConfiguredModel.builder()
                    .modelFile(hide)
                    .rotationY(state.getValue(CrayfishHideBlock.AXIS) == Direction.Axis.X ? 90 : 0)
                    .build(), CrayfishHideBlock.WATERLOGGED);
            provider.simpleBlockItem(CrayfishPonds.CRAYFISH_HIDE.get(), hide);
        }

        /**
         * The Pond Lamp, facing north: a spruce post at the back, an arm out over the top, and a lantern hanging from it, lit (the
         * lantern's own glow) or dark.
         */
        private void lamp() {
            BlockModelBuilder unlit = lampModel("pond_lamp", provider.modLoc("block/pond_lamp_lantern"));
            BlockModelBuilder lit = lampModel("pond_lamp_lit", provider.mcLoc("block/lantern"));
            provider.horizontalBlock(FrogPonds.POND_LAMP.get(), state -> state.getValue(PondLampBlock.LIT) ? lit : unlit);
            provider.simpleBlockItem(FrogPonds.POND_LAMP.get(), unlit);
        }

        private BlockModelBuilder lampModel(String name, ResourceLocation lantern) {
            BlockModelBuilder model = provider.models().getBuilder(name)
                    .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                    .texture("particle", provider.mcLoc("block/spruce_log"))
                    .texture("post", provider.mcLoc("block/spruce_log"))
                    .texture("post_end", provider.mcLoc("block/spruce_log_top"))
                    .texture("lantern", lantern);
            // The post, at the back.
            model.element().from(7, 0, 12).to(9, 16, 14).allFaces((side, face) -> {
                switch (side) {
                    case UP, DOWN -> face.texture("#post_end").uvs(7, 7, 9, 9);
                    default -> face.texture("#post").uvs(7, 0, 9, 16);
                }
            }).end();
            // The arm out over the pond.
            model.element().from(7.5F, 14, 6).to(8.5F, 15, 12).allFaces((side, face) -> {
                switch (side) {
                    case NORTH, SOUTH -> face.texture("#post_end").uvs(7.5F, 7.5F, 8.5F, 8.5F);
                    default -> face.texture("#post").uvs(6, 1, 12, 2);
                }
            }).end();
            // The lantern hanging from it, laid out as vanilla's lantern is, four blocks up: its body, its cap, and its handle.
            model.element().from(5, 4, 5).to(11, 11, 11).allFaces((side, face) -> {
                switch (side) {
                    case UP, DOWN -> face.texture("#lantern").uvs(0, 9, 6, 15);
                    default -> face.texture("#lantern").uvs(0, 2, 6, 9);
                }
            }).end();
            model.element().from(6, 11, 6).to(10, 13, 10)
                    .face(Direction.UP).texture("#lantern").uvs(1, 10, 5, 14).end()
                    .face(Direction.NORTH).texture("#lantern").uvs(1, 0, 5, 2).end()
                    .face(Direction.SOUTH).texture("#lantern").uvs(1, 0, 5, 2).end()
                    .face(Direction.WEST).texture("#lantern").uvs(1, 0, 5, 2).end()
                    .face(Direction.EAST).texture("#lantern").uvs(1, 0, 5, 2).end()
                    .end();
            model.element().from(6.5F, 13, 8).to(9.5F, 15, 8).rotation().origin(8, 8, 8).axis(Direction.Axis.Y).angle(45).end().shade(false)
                    .face(Direction.NORTH).texture("#lantern").uvs(14, 1, 11, 3).end()
                    .face(Direction.SOUTH).texture("#lantern").uvs(11, 1, 14, 3).end()
                    .end();
            model.element().from(8, 13, 6.5F).to(8, 15, 9.5F).rotation().origin(8, 8, 8).axis(Direction.Axis.Y).angle(45).end().shade(false)
                    .face(Direction.WEST).texture("#lantern").uvs(14, 10, 11, 12).end()
                    .face(Direction.EAST).texture("#lantern").uvs(11, 10, 14, 12).end()
                    .end();
            return model;
        }
    }
}
