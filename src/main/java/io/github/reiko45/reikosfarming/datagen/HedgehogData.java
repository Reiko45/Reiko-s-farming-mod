package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.alligator.Alligators;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.dog.HerdingDogs;
import io.github.reiko45.reikosfarming.ferret.Ferrets;
import io.github.reiko45.reikosfarming.harvestdecor.HarvestDecor;
import io.github.reiko45.reikosfarming.hedge.Hedgerows;
import io.github.reiko45.reikosfarming.hedgehog.HedgehogHouseBlock;
import io.github.reiko45.reikosfarming.hedgehog.Hedgehogs;
import io.github.reiko45.reikosfarming.mini.MiniAnimals;
import io.github.reiko45.reikosfarming.pigfarm.PigFarming;
import io.github.reiko45.reikosfarming.soil.Soils;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;

/**
 * Recipes, tags and models for hedgehogs and the Hedgehog House. Kept apart from the providers so they stay readable; they
 * call {@link #recipes}, {@link #items}, {@link #blocks}, {@link #entities} and {@link #models}. (It's a recipe provider only
 * to share its helpers; it's never run on its own.)
 */
final class HedgehogData extends RecipeProvider {
    private HedgehogData() {
        super(null, null);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // The Hedgehog House: a slab roof over a plank box with leaves for bedding inside and a low doorway in its front.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Hedgehogs.HOUSE_ITEM.get())
                .pattern("SSS")
                .pattern("PLP")
                .pattern("P P")
                .define('S', ItemTags.WOODEN_SLABS)
                .define('P', ItemTags.PLANKS)
                .define('L', ItemTags.LEAVES)
                .unlockedBy("has_leaves", has(ItemTags.LEAVES))
                .unlockedBy("has_earthworm", has(Soils.EARTHWORM.get()))
                .save(output);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Hedgehogs eat (and breed on) earthworms and eggs, as a gardener leaves out for them: never milk or bread.
        tag.apply(Hedgehogs.FOOD).add(Soils.EARTHWORM.get()).addTag(Tags.Items.EGGS);
        // A Hedgehog House is bedded with leaves, or whatever beds a Pigsty: wheat, and bales worth nine.
        tag.apply(Hedgehogs.BEDDING).addTag(ItemTags.LEAVES).addTag(PigFarming.BEDDING);
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        // Where a hedgehog with no house beds down by day: under or beside leaves, a hedge, a bush, ferns or long grass, a bale.
        tag.apply(Hedgehogs.COVER).addTag(BlockTags.LEAVES).addTag(Hedgerows.HEDGES_TAG)
                .add(Blocks.SWEET_BERRY_BUSH, Blocks.FERN, Blocks.LARGE_FERN, Blocks.TALL_GRASS, Blocks.AZALEA, Blocks.FLOWERING_AZALEA,
                        Blocks.HAY_BLOCK, HarvestDecor.STRAW_BALE.get());
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(Hedgehogs.HOUSE.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        // What makes a hedgehog roll up: dogs (the Farm Dog and the herders too), cats, foxes, wolves, ferrets, bears and
        // alligators.
        tag.apply(Hedgehogs.THREATS).add(EntityType.WOLF, EntityType.CAT, EntityType.OCELOT, EntityType.FOX, EntityType.POLAR_BEAR,
                FarmDogs.ENTITY.get(), HerdingDogs.BORDER_COLLIE.get(), HerdingDogs.CORGI.get(), Ferrets.ENTITY.get(),
                Alligators.ENTITY.get());
        // A hedgehog goes in a Wicker Carrier, to bring one home to the garden.
        tag.apply(MiniAnimals.CARRIABLE).add(Hedgehogs.ENTITY.get());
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
            house();
            provider.itemModels().withExistingParent(Hedgehogs.SPAWN_EGG.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
        }

        /** A box with each face cut from its texture where it lies in the block. */
        private static void box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture,
                String top) {
            model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> {
                switch (side) {
                    case UP -> face.texture(top).uvs(x1, z1, x2, z2);
                    case DOWN -> face.texture(texture).uvs(x1, z1, x2, z2);
                    case NORTH, SOUTH -> face.texture(texture).uvs(x1, 16 - y2, x2, 16 - y1);
                    default -> face.texture(texture).uvs(z1, 16 - y2, z2, 16 - y1);
                }
            }).end();
        }

        /**
         * The Hedgehog House, facing north: a low spruce box under an overhanging lid heaped with moss and fallen leaves, and a
         * short, low tunnel out of the middle of its front, its mouth dark (with leaves in it once it's bedded, and a spiny back
         * when a hedgehog's asleep inside). Turned to face the way it was placed.
         */
        private void house() {
            String[] looks = {"", "_bedded", "_occupied"};
            ModelFile[] models = new ModelFile[looks.length];
            for (int i = 0; i < looks.length; i++) {
                BlockModelBuilder model = provider.models().getBuilder("hedgehog_house" + looks[i])
                        .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                        .texture("particle", provider.mcLoc("block/spruce_planks"))
                        .texture("wood", provider.mcLoc("block/spruce_planks"))
                        .texture("front", provider.modLoc("block/hedgehog_house_front"))
                        .texture("tunnel", provider.modLoc("block/hedgehog_house_tunnel" + looks[i]))
                        .texture("roof", provider.modLoc("block/hedgehog_house_roof"))
                        .texture("roof_side", provider.modLoc("block/hedgehog_house_roof_side"));
                // The box, its front with a vent showing above the tunnel.
                model.element().from(1, 0, 4).to(15, 8, 16).allFaces((side, face) -> {
                    switch (side) {
                        case NORTH -> face.texture("#front").uvs(1, 8, 15, 16);
                        case SOUTH -> face.texture("#wood").uvs(1, 8, 15, 16);
                        case EAST, WEST -> face.texture("#wood").uvs(4, 8, 16, 16);
                        default -> face.texture("#wood").uvs(1, 4, 15, 16);
                    }
                }).end();
                // The lid, and the moss and leaves heaped on it.
                box(model, 0, 8, 3, 16, 10, 16, "#roof_side", "#roof");
                box(model, 2, 10, 5, 14, 11, 15, "#roof_side", "#roof");
                // The tunnel, its mouth at the front.
                model.element().from(5, 0, 0).to(11, 5, 4).allFaces((side, face) -> {
                    switch (side) {
                        case NORTH -> face.texture("#tunnel").uvs(5, 11, 11, 16);
                        case SOUTH -> face.texture("#wood").uvs(5, 11, 11, 16);
                        case EAST, WEST -> face.texture("#wood").uvs(0, 11, 4, 16);
                        default -> face.texture("#wood").uvs(5, 0, 11, 4);
                    }
                }).end();
                models[i] = model;
            }
            provider.getVariantBuilder(Hedgehogs.HOUSE.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(models[state.getValue(HedgehogHouseBlock.OCCUPIED) ? 2 : state.getValue(HedgehogHouseBlock.BEDDED) ? 1 : 0])
                    .rotationY(yRotation(state.getValue(HedgehogHouseBlock.FACING)))
                    .build());
            provider.simpleBlockItem(Hedgehogs.HOUSE.get(), models[1]);
        }

        private static int yRotation(Direction facing) {
            return ((int) facing.toYRot() + 180) % 360;
        }
    }
}
