package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.badger.Badgers;
import io.github.reiko45.reikosfarming.boar.WildBoars;
import io.github.reiko45.reikosfarming.chipmunk.Chipmunks;
import io.github.reiko45.reikosfarming.critter.NightCritters;
import io.github.reiko45.reikosfarming.deer.Deer;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.dog.HerdingDogs;
import io.github.reiko45.reikosfarming.elk.ElkMoose;
import io.github.reiko45.reikosfarming.ferret.Ferrets;
import io.github.reiko45.reikosfarming.fieldstone.FieldStones;
import io.github.reiko45.reikosfarming.hedgehog.Hedgehogs;
import io.github.reiko45.reikosfarming.mini.MiniAnimals;
import io.github.reiko45.reikosfarming.owl.BarnOwls;
import io.github.reiko45.reikosfarming.porcupine.Porcupines;
import io.github.reiko45.reikosfarming.prairiedog.PrairieDogs;
import io.github.reiko45.reikosfarming.ranch.RangeGame;
import io.github.reiko45.reikosfarming.reptile.Reptiles;
import io.github.reiko45.reikosfarming.reptile.SnakeskinBlock;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.squirrel.Squirrels;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.DataMapProvider;
import net.neoforged.neoforge.registries.datamaps.builtin.Compostable;

/**
 * Generated data for porcupines and their quills, chipmunks and prairie dogs and their burrows, and lizards and garden snakes with
 * the Rock Pile and Shed Snakeskin. Kept apart from the providers so they stay readable; they call {@link #recipes},
 * {@link #items}, {@link #blocks}, {@link #entities}, {@link #dataMaps} and {@link #models}. (It's a recipe provider only to share
 * its helpers; it's never run on its own.)
 */
final class PricklyBurrowerReptileData extends RecipeProvider {
    private PricklyBurrowerReptileData() {
        super(null, null);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // A quill makes an arrow's point as well as a flint does, and a better pen than a feather.
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, Items.ARROW, 4)
                .pattern("Q")
                .pattern("S")
                .pattern("F")
                .define('Q', Porcupines.QUILL.get())
                .define('S', Items.STICK)
                .define('F', Items.FEATHER)
                .unlockedBy("has_quill", has(Porcupines.QUILL.get()))
                .save(output, "reikosfarming:arrow_from_porcupine_quill");
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.WRITABLE_BOOK)
                .requires(Items.BOOK)
                .requires(Items.INK_SAC)
                .requires(Porcupines.QUILL.get())
                .unlockedBy("has_quill", has(Porcupines.QUILL.get()))
                .save(output, "reikosfarming:writable_book_from_porcupine_quill");
        // Quill Mats: quills stuck in thin boards.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Porcupines.QUILL_MAT_ITEM.get(), 6)
                .pattern("QQQ")
                .pattern("SSS")
                .define('Q', Porcupines.QUILL.get())
                .define('S', ItemTags.WOODEN_SLABS)
                .unlockedBy("has_quill", has(Porcupines.QUILL.get()))
                .save(output);
        // A Chipmunk Burrow: a hump of mossy earth with a few seeds left in it.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Chipmunks.BURROW_ITEM.get())
                .pattern("MSM")
                .pattern("DDD")
                .define('M', Items.MOSS_CARPET)
                .define('S', Chipmunks.FOOD)
                .define('D', ItemTags.DIRT)
                .unlockedBy("has_moss_carpet", has(Items.MOSS_CARPET))
                .save(output);
        // A Prairie Dog Mound: coarse earth heaped round a tuft of grass.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, PrairieDogs.MOUND_ITEM.get())
                .pattern(" G ")
                .pattern("CDC")
                .define('G', PrairieDogs.FOOD)
                .define('C', Items.COARSE_DIRT)
                .define('D', ItemTags.DIRT)
                .unlockedBy("has_coarse_dirt", has(Items.COARSE_DIRT))
                .save(output);
        // A Rock Pile: loose stones with a flat one on top.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Reptiles.ROCK_PILE_ITEM.get())
                .pattern(" S ")
                .pattern("RRR")
                .define('S', Ingredient.of(Items.STONE_SLAB, Items.SMOOTH_STONE_SLAB, Items.COBBLESTONE_SLAB, FieldStones.FIELDSTONE_SLAB_ITEM.get()))
                .define('R', Ingredient.of(FieldStones.FIELD_STONE.get(), Items.COBBLESTONE, Items.MOSSY_COBBLESTONE, Items.COBBLED_DEEPSLATE))
                .unlockedBy("has_cobblestone", has(Items.COBBLESTONE))
                .save(output);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Porcupines like fruit and acorns (and salt, but that's what Salt Licks are for).
        tag.apply(Porcupines.FOOD).add(Items.APPLE, Items.SWEET_BERRIES, Items.GLOW_BERRIES).addTag(Squirrels.ACORNS);
        // Chipmunks: any seeds, and everything a squirrel eats.
        tag.apply(Chipmunks.FOOD).addTag(Tags.Items.SEEDS).addTag(Squirrels.FOOD);
        // Prairie dogs graze.
        tag.apply(PrairieDogs.FOOD).add(Items.SHORT_GRASS, Items.TALL_GRASS, Items.FERN, Items.DANDELION, Items.CARROT, Items.WHEAT);
        // Lizards eat small crawling things; a garden snake worms, eggs and raw fish too.
        tag.apply(Reptiles.LIZARD_FOOD).add(Soils.EARTHWORM.get(), Items.SPIDER_EYE);
        tag.apply(Reptiles.SNAKE_FOOD).add(Soils.EARTHWORM.get()).addTag(Tags.Items.EGGS).addTag(Tags.Items.FOODS_RAW_FISH);
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        // Where a chipmunk rummages for seeds.
        tag.apply(Chipmunks.RUMMAGES_IN).add(Blocks.SHORT_GRASS, Blocks.TALL_GRASS, Blocks.FERN, Blocks.LARGE_FERN);
        // What prairie dogs dig in, and the bare earth that greens over round their mounds.
        tag.apply(PrairieDogs.DIGGABLE).add(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT, Blocks.RED_SAND,
                Blocks.TERRACOTTA);
        tag.apply(PrairieDogs.GREENS_OVER).add(Blocks.DIRT, Blocks.COARSE_DIRT);
        // Bare stone that warms up in the sun.
        tag.apply(Reptiles.BASKING_SPOTS).addTag(BlockTags.BASE_STONE_OVERWORLD).addTag(Tags.Blocks.COBBLESTONES)
                .addTag(Tags.Blocks.SANDSTONE_BLOCKS).addTag(BlockTags.STONE_BRICKS).addTag(BlockTags.TERRACOTTA)
                .add(Blocks.SMOOTH_STONE, Blocks.BRICKS, Blocks.MUD_BRICKS, Blocks.POLISHED_ANDESITE, Blocks.POLISHED_DIORITE, Blocks.POLISHED_GRANITE,
                        FieldStones.FIELDSTONE.get());
        tag.apply(Reptiles.SPAWNABLE_ON).add(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.MUD)
                .addTag(BlockTags.SAND).addTag(BlockTags.TERRACOTTA).addTag(BlockTags.BASE_STONE_OVERWORLD);
        tag.apply(BlockTags.MINEABLE_WITH_SHOVEL).add(Chipmunks.BURROW.get(), PrairieDogs.MOUND.get());
        tag.apply(BlockTags.MINEABLE_WITH_PICKAXE).add(Reptiles.ROCK_PILE.get());
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(Porcupines.QUILL_MAT.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        // What a porcupine puts its quills up at.
        tag.apply(Porcupines.THREATS).add(EntityType.WOLF, EntityType.FOX, EntityType.POLAR_BEAR, FarmDogs.ENTITY.get(),
                HerdingDogs.BORDER_COLLIE.get(), HerdingDogs.CORGI.get());
        // What sends a chipmunk down its burrow.
        tag.apply(Chipmunks.THREATS).add(EntityType.WOLF, EntityType.CAT, EntityType.OCELOT, EntityType.FOX, FarmDogs.ENTITY.get(),
                HerdingDogs.BORDER_COLLIE.get(), HerdingDogs.CORGI.get(), Ferrets.ENTITY.get(), NightCritters.RACCOON.get());
        // What prairie dogs bark at (monsters go without saying).
        tag.apply(PrairieDogs.THREATS).add(EntityType.WOLF, EntityType.CAT, EntityType.OCELOT, EntityType.FOX, FarmDogs.ENTITY.get(),
                HerdingDogs.BORDER_COLLIE.get(), HerdingDogs.CORGI.get(), Ferrets.ENTITY.get(), Badgers.ENTITY.get(),
                NightCritters.RACCOON.get());
        // What sends lizards and snakes under the stones: whatever eats them.
        tag.apply(Reptiles.THREATS).add(EntityType.CAT, EntityType.OCELOT, EntityType.FOX, Ferrets.ENTITY.get(), Badgers.ENTITY.get(),
                Hedgehogs.ENTITY.get(), NightCritters.RACCOON.get(), BarnOwls.ENTITY.get());
        // Who won't set foot on a Quill Mat: the garden's raiders, wild ones all.
        tag.apply(Porcupines.QUILL_MAT_DETERS).add(NightCritters.RACCOON.get(), NightCritters.SKUNK.get(), NightCritters.OPOSSUM.get(),
                Badgers.ENTITY.get(), WildBoars.ENTITY.get(), EntityType.RABBIT, EntityType.FOX, EntityType.WOLF, Deer.ENTITY.get(),
                RangeGame.MULE_DEER.get(), ElkMoose.ELK.get(), ElkMoose.MOOSE.get(), PrairieDogs.ENTITY.get());
        // Porcupines are mad about salt.
        tag.apply(RangeGame.SALT_LICK_VISITORS).add(Porcupines.ENTITY.get());
        // The small ones go in a Wicker Carrier, to bring home to a burrow or a Rock Pile of your own.
        tag.apply(MiniAnimals.CARRIABLE).add(Chipmunks.ENTITY.get(), PrairieDogs.ENTITY.get(), Reptiles.LIZARD.get(),
                Reptiles.GARDEN_SNAKE.get());
    }

    // --- Data maps

    static void dataMaps(DataMapProvider.Builder<Compostable, Item> compostables) {
        // A cast skin rots down; quills hardly do.
        compostables.add(Reptiles.SNAKESKIN_ITEM, new Compostable(0.5F), false);
        compostables.add(Porcupines.QUILL, new Compostable(0.3F), false);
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
            quillMat();
            burrow();
            mound();
            rockPile();
            snakeskin();
            provider.itemModels().basicItem(Porcupines.QUILL.get());
            for (var egg : List.of(Porcupines.SPAWN_EGG, Chipmunks.SPAWN_EGG, PrairieDogs.SPAWN_EGG, Reptiles.LIZARD_SPAWN_EGG,
                    Reptiles.GARDEN_SNAKE_SPAWN_EGG)) {
                provider.itemModels().withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
            }
        }

        private BlockModelBuilder model(String name, String particle) {
            return provider.models().getBuilder(name).parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                    .texture("particle", provider.modLoc(particle));
        }

        /** A box with each face cut from its texture where it lies in the block. */
        private static void box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String side,
                String top) {
            model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((face, uvs) -> {
                switch (face) {
                    case UP -> uvs.texture(top).uvs(x1, z1, x2, z2);
                    case DOWN -> uvs.texture(side).uvs(x1, z1, x2, z2);
                    case NORTH, SOUTH -> uvs.texture(side).uvs(x1, 16 - y2, x2, 16 - y1);
                    default -> uvs.texture(side).uvs(z1, 16 - y2, z2, 16 - y1);
                }
            }).end();
        }

        /** The Quill Mat: a thin board, and rows of quills standing up out of it both ways. */
        private void quillMat() {
            BlockModelBuilder model = model("quill_mat", "block/quill_mat")
                    .texture("board", provider.modLoc("block/quill_mat"))
                    .texture("quills", provider.modLoc("block/quill_mat_quills"))
                    .renderType("cutout");
            box(model, 0, 0, 0, 16, 1, 16, "#board", "#board");
            for (int row = 0; row < 4; row++) {
                float at = 2 + row * 4;
                model.element().from(0, 1, at).to(16, 5, at).shade(false)
                        .face(Direction.NORTH).uvs(0, row * 4, 16, row * 4 + 4).texture("#quills").end()
                        .face(Direction.SOUTH).uvs(0, row * 4, 16, row * 4 + 4).texture("#quills").end().end();
                model.element().from(at, 1, 0).to(at, 5, 16).shade(false)
                        .face(Direction.EAST).uvs(16, row * 4, 0, row * 4 + 4).texture("#quills").end()
                        .face(Direction.WEST).uvs(16, row * 4, 0, row * 4 + 4).texture("#quills").end().end();
            }
            provider.simpleBlockWithItem(Porcupines.QUILL_MAT.get(), model);
        }

        /** The Chipmunk Burrow: a low hump of mossy earth, stepped, with a neat hole in the top. */
        private void burrow() {
            BlockModelBuilder model = model("chipmunk_burrow", "block/chipmunk_burrow_side")
                    .texture("side", provider.modLoc("block/chipmunk_burrow_side"))
                    .texture("top", provider.modLoc("block/chipmunk_burrow_top"));
            box(model, 2, 0, 2, 14, 2, 14, "#side", "#top");
            box(model, 4, 2, 4, 12, 3, 12, "#side", "#top");
            provider.simpleBlockWithItem(Chipmunks.BURROW.get(), model);
        }

        /** The Prairie Dog Mound: a crater of packed earth, its rim round a dark hole. */
        private void mound() {
            BlockModelBuilder model = model("prairie_dog_mound", "block/prairie_dog_mound_side")
                    .texture("side", provider.modLoc("block/prairie_dog_mound_side"))
                    .texture("top", provider.modLoc("block/prairie_dog_mound_top"));
            box(model, 0, 0, 0, 16, 2, 16, "#side", "#top");
            box(model, 2, 2, 2, 14, 4, 14, "#side", "#top");
            // The rim, round a hole a little below it.
            box(model, 4, 4, 4, 12, 5, 6, "#side", "#top");
            box(model, 4, 4, 10, 12, 5, 12, "#side", "#top");
            box(model, 4, 4, 6, 6, 5, 10, "#side", "#top");
            box(model, 10, 4, 6, 12, 5, 10, "#side", "#top");
            provider.simpleBlockWithItem(PrairieDogs.MOUND.get(), model);
        }

        /** The Rock Pile: rounded stones of different sizes heaped up with gaps between, and a flat one laid across the top. */
        private void rockPile() {
            BlockModelBuilder model = model("rock_pile", "block/rock_pile")
                    .texture("stone", provider.modLoc("block/rock_pile"))
                    .texture("slab", provider.modLoc("block/rock_pile_slab"));
            box(model, 1, 0, 1, 7, 5, 7, "#stone", "#stone");
            box(model, 8, 0, 2, 15, 4, 8, "#stone", "#stone");
            box(model, 2, 0, 8, 8, 4, 15, "#stone", "#stone");
            box(model, 9, 0, 9, 14, 5, 14, "#stone", "#stone");
            box(model, 4, 0, 4, 12, 4, 12, "#stone", "#stone");
            box(model, 3, 4, 5, 8, 7, 11, "#stone", "#stone");
            box(model, 8, 4, 4, 13, 7, 9, "#stone", "#stone");
            box(model, 7, 4, 9, 12, 7, 13, "#stone", "#stone");
            box(model, 3, 7, 3, 13, 9, 13, "#slab", "#slab");
            provider.simpleBlockWithItem(Reptiles.ROCK_PILE.get(), model);
        }

        /** The Shed Snakeskin: flat against the wall it hangs on. */
        private void snakeskin() {
            ModelFile model = model("shed_snakeskin", "block/shed_snakeskin")
                    .texture("skin", provider.modLoc("block/shed_snakeskin"))
                    .renderType("cutout")
                    .element().from(0, 0, 15.5F).to(16, 16, 15.5F).shade(false)
                    .face(Direction.NORTH).uvs(0, 0, 16, 16).texture("#skin").end()
                    .face(Direction.SOUTH).uvs(16, 0, 0, 16).texture("#skin").end().end();
            provider.getVariantBuilder(Reptiles.SNAKESKIN.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(model)
                    .rotationY(((int) state.getValue(SnakeskinBlock.FACING).toYRot() + 180) % 360)
                    .build());
            provider.itemModels().withExistingParent("shed_snakeskin", provider.mcLoc("item/generated"))
                    .texture("layer0", provider.modLoc("block/shed_snakeskin"));
        }
    }
}
