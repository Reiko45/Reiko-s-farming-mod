package io.github.reiko45.reikosfarming.datagen;

import com.reiko.cars.trailer.Livestock;
import io.github.reiko45.reikosfarming.chute.LoadingChuteBlock;
import io.github.reiko45.reikosfarming.chute.LoadingChutes;
import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.goose.Geese;
import io.github.reiko45.reikosfarming.quail.Quails;
import io.github.reiko45.reikosfarming.turkey.Turkeys;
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
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.common.Tags;

/**
 * Recipe, tags and models for the Loading Chute, and the farm animals this mod adds to Reiko's Car Mod's livestock
 * trailers. Kept apart from the providers so they stay readable. (It's a recipe provider only to share its helpers; it's
 * never run on its own.)
 */
final class LoadingChuteData extends RecipeProvider {
    private LoadingChuteData() {
        super(null, null);
    }

    // --- Recipe

    /** A fence gate between two fences, over three wooden slabs: the chute's sides, its gate and its floor. */
    static void recipes(RecipeOutput output) {
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, LoadingChutes.ITEM.get())
                .pattern("FGF")
                .pattern("SSS")
                .define('F', Tags.Items.FENCES_WOODEN)
                .define('G', Tags.Items.FENCE_GATES_WOODEN)
                .define('S', ItemTags.WOODEN_SLABS)
                .unlockedBy("has_feeding_trough", has(io.github.reiko45.reikosfarming.livestock.Livestock.FEEDING_TROUGH_ITEM.get()))
                .unlockedBy("has_fence_gate", has(Tags.Items.FENCE_GATES_WOODEN))
                .save(output);
    }

    // --- Tags

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(LoadingChutes.LOADING_CHUTE.get());
        tag.apply(LoadingChutes.PEN_BARRIERS).add(LoadingChutes.LOADING_CHUTE.get());
    }

    /**
     * This mod's farm animals ride in the car mod's livestock trailers too: ducks, turkeys, geese and quail, and rabbits for
     * the Rabbit Hutch. The car mod gives each the room its width needs (a chicken's, for all of these).
     */
    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        tag.apply(Livestock.TAG).add(Ducks.ENTITY.get(), Turkeys.ENTITY.get(), Geese.ENTITY.get(), Quails.ENTITY.get(), EntityType.RABBIT);
    }

    // --- Models

    /**
     * The Loading Chute, facing north (its mouth to the north, the pen to the south): a spruce plank floor with three cleats
     * across it for footing, a stripped-spruce post at each corner a fence and a half high, three boards along each side, a
     * bar across the top of the mouth, and an oak gate at the back that slides up between the back posts when it's open.
     */
    static void models(BlockStateProvider provider) {
        BlockModelBuilder shut = chute(provider, "loading_chute", 0.0F);
        BlockModelBuilder open = chute(provider, "loading_chute_open", 12.0F);
        provider.getVariantBuilder(LoadingChutes.LOADING_CHUTE.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(LoadingChuteBlock.OPEN) ? open : shut)
                .rotationY(((int) state.getValue(LoadingChuteBlock.FACING).toYRot() + 180) % 360)
                .build());
        provider.simpleBlockItem(LoadingChutes.LOADING_CHUTE.get(), shut);
    }

    private static BlockModelBuilder chute(BlockStateProvider provider, String name, float gateLift) {
        BlockModelBuilder model = provider.models().getBuilder(name)
                .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                .texture("particle", provider.mcLoc("block/spruce_planks"))
                .texture("planks", provider.mcLoc("block/spruce_planks"))
                .texture("post", provider.mcLoc("block/stripped_spruce_log"))
                .texture("post_top", provider.mcLoc("block/stripped_spruce_log_top"))
                .texture("gate", provider.mcLoc("block/oak_planks"));
        // The floor, and three cleats across it.
        part(model, 0, 0, 0, 16, 2, 16, "#planks", "#planks");
        for (float z : new float[] {3, 7.5F, 12}) {
            part(model, 2, 2, z, 14, 2.5F, z + 1, "#gate", "#gate");
        }
        // The four corner posts.
        for (float x : new float[] {0, 14}) {
            for (float z : new float[] {0, 14}) {
                part(model, x, 2, z, x + 2, 24, z + 2, "#post", "#post_top");
            }
        }
        // Three boards along each side, between the posts.
        for (float x : new float[] {0.5F, 14.5F}) {
            for (float y : new float[] {5, 11, 17}) {
                part(model, x, y, 2, x + 1, y + 3, 14, "#planks", "#planks");
            }
        }
        // The bar across the top of the mouth.
        part(model, 2, 21, 0.5F, 14, 23, 1.5F, "#planks", "#planks");
        // The gate: three boards and a brace, slid up out of the way when it's open.
        for (float y : new float[] {3, 8, 13}) {
            part(model, 2, y + gateLift, 14.5F, 14, y + 3 + gateLift, 15.5F, "#gate", "#gate");
        }
        part(model, 7, 3 + gateLift, 14, 9, 16 + gateLift, 14.5F, "#gate", "#gate");
        return model;
    }

    /**
     * A box with {@code side} on its sides and {@code end} on its top and bottom. Its faces take their pictures from where they
     * are in the block, as vanilla does, but kept within the picture for the parts that stand above the block.
     */
    private static void part(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String side, String end) {
        model.element().from(x1, y1, z1).to(x2, y2, z2)
                .allFaces((face, builder) -> {
                    float[] uv = switch (face) {
                        case UP, DOWN -> new float[] {x1, z1, x2, z2};
                        case NORTH, SOUTH -> new float[] {16 - x2, 0, 16 - x1, 0};
                        case EAST, WEST -> new float[] {16 - z2, 0, 16 - z1, 0};
                    };
                    if (face.getAxis() != Direction.Axis.Y) {
                        float height = y2 - y1;
                        float top = height >= 16 ? 0 : y2 <= 16 ? 16 - y2 : 16 - height;
                        uv[1] = top;
                        uv[3] = Math.min(16, top + height);
                    }
                    builder.texture(face.getAxis() == Direction.Axis.Y ? end : side).uvs(uv[0], uv[1], uv[2], uv[3]);
                    boolean onEdge = switch (face) {
                        case DOWN -> y1 == 0;
                        case UP -> y2 == 16;
                        case NORTH -> z1 == 0;
                        case SOUTH -> z2 == 16;
                        case WEST -> x1 == 0;
                        case EAST -> x2 == 16;
                    };
                    if (onEdge && (face.getAxis() == Direction.Axis.Y || y2 <= 16)) { // a post standing above it shows
                        builder.cullface(face);
                    }
                })
                .end();
    }
}
