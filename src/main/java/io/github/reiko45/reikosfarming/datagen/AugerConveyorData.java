package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.conveying.ConveyorBeltBlock;
import io.github.reiko45.reikosfarming.conveying.Conveying;
import io.github.reiko45.reikosfarming.conveying.GrainAugerBlock;
import io.github.reiko45.reikosfarming.livestock.Livestock;
import io.github.reiko45.reikosfarming.mill.Milling;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;

/**
 * Recipes, tags and models for the Grain Auger and the Conveyor Belt. Kept apart from the providers so they stay readable. (It's a
 * recipe provider only to share its helpers; it's never run on its own.)
 */
final class AugerConveyorData extends RecipeProvider {
    private AugerConveyorData() {
        super(null, null);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // Four lengths of auger: an iron tube round a Mill Shaft, the screw's axle.
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, Conveying.GRAIN_AUGER_ITEM.get(), 4)
                .pattern(" I ")
                .pattern("ISI")
                .pattern(" I ")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('S', Milling.MILL_SHAFT_ITEM.get())
                .unlockedBy("has_silo", has(Livestock.SILO_ITEM.get()))
                .unlockedBy("has_mill_shaft", has(Milling.MILL_SHAFT_ITEM.get()))
                .save(output);
        // Six belts: leather over a Mill Shaft roller, in an iron frame.
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, Conveying.CONVEYOR_BELT_ITEM.get(), 6)
                .pattern("LLL")
                .pattern("ISI")
                .define('L', Tags.Items.LEATHERS)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('S', Milling.MILL_SHAFT_ITEM.get())
                .unlockedBy("has_silo", has(Livestock.SILO_ITEM.get()))
                .unlockedBy("has_mill_shaft", has(Milling.MILL_SHAFT_ITEM.get()))
                .save(output);
    }

    // --- Tags

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_PICKAXE).add(Conveying.GRAIN_AUGER.get(), Conveying.CONVEYOR_BELT.get());
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        grainAuger(provider);
        conveyorBelt(provider);
    }

    /**
     * The Grain Auger, modelled pointing up (items going up the tube), and turned to face each way: a steel tube, with the intake's
     * funnel (the screw turning in its mouth) at the bottom of the auger's first length and a collar round the spout at the top of
     * its last. The tube has no ends where one length runs on into the next.
     */
    private static void grainAuger(BlockStateProvider provider) {
        ModelFile[][] models = new ModelFile[2][2];
        for (int intake = 0; intake < 2; intake++) {
            for (int spout = 0; spout < 2; spout++) {
                String name = "grain_auger" + (intake == 1 ? "_intake" : "") + (spout == 1 ? "_spout" : "");
                BlockModelBuilder model = provider.models().getBuilder(name)
                        .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                        .texture("particle", provider.modLoc("block/grain_auger_tube"))
                        .texture("tube", provider.modLoc("block/grain_auger_tube"))
                        .texture("funnel", provider.modLoc("block/grain_auger_funnel"))
                        .texture("mouth", provider.modLoc("block/grain_auger_mouth"))
                        .texture("end", provider.modLoc("block/grain_auger_end"));
                float tubeBottom = intake == 1 ? 6 : 0;
                float tubeTop = spout == 1 ? 12 : 16;
                part(model, 4, tubeBottom, 4, 12, tubeTop, 12, face -> face.getAxis().isHorizontal() ? "#tube" : null);
                if (intake == 1) {
                    // The funnel: a wide rim round the mouth, stepping in to the tube.
                    part(model, 1, 0, 1, 15, 2, 15, face -> face == Direction.DOWN ? "#mouth" : "#funnel");
                    part(model, 2, 2, 2, 14, 4, 14, face -> face == Direction.DOWN ? null : "#funnel");
                    part(model, 3, 4, 3, 13, 6, 13, face -> face == Direction.DOWN ? null : "#funnel");
                }
                if (spout == 1) {
                    // A collar round the open end of the tube.
                    part(model, 3, 12, 3, 13, 16, 13, face -> face == Direction.UP ? "#end" : "#funnel");
                }
                models[intake][spout] = model;
            }
        }
        provider.getVariantBuilder(Conveying.GRAIN_AUGER.get()).forAllStates(state -> {
            Direction facing = state.getValue(GrainAugerBlock.FACING);
            return ConfiguredModel.builder()
                    .modelFile(models[state.getValue(GrainAugerBlock.INTAKE) ? 1 : 0][state.getValue(GrainAugerBlock.SPOUT) ? 1 : 0])
                    .rotationX(facing == Direction.DOWN ? 180 : facing.getAxis().isHorizontal() ? 90 : 0)
                    .rotationY(facing.getAxis().isVertical() ? 0 : ((int) facing.toYRot() + 180) % 360)
                    .build();
        });
        provider.simpleBlockItem(Conveying.GRAIN_AUGER.get(), models[1][1]);
    }

    /**
     * The Conveyor Belt, facing north (carrying things north): a leather belt with cleats across it, running over rollers between
     * two low iron rails. The belt's texture is animated, running north as fast as things on it move.
     */
    private static void conveyorBelt(BlockStateProvider provider) {
        BlockModelBuilder model = provider.models().getBuilder("conveyor_belt")
                .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                .texture("particle", provider.modLoc("block/conveyor_belt_side"))
                .texture("belt", provider.modLoc("block/conveyor_belt_top"))
                .texture("frame", provider.modLoc("block/conveyor_belt_side"))
                .texture("roller", provider.modLoc("block/conveyor_belt_end"));
        float height = ConveyorBeltBlock.HEIGHT;
        part(model, 1, 0, 0, 15, height, 16, face -> switch (face) {
            case UP -> "#belt";
            case NORTH, SOUTH -> "#roller";
            case DOWN -> "#frame";
            default -> null;
        });
        part(model, 0, 0, 0, 1, height + 2, 16, face -> "#frame");
        part(model, 15, 0, 0, 16, height + 2, 16, face -> "#frame");
        provider.horizontalBlock(Conveying.CONVEYOR_BELT.get(), model);
        provider.simpleBlockItem(Conveying.CONVEYOR_BELT.get(), model);
    }

    /**
     * A box with each face textured by {@code texture} (no face where it gives null), its UVs following its place in the block, and
     * faces on the block's edge culled against a solid neighbour.
     */
    private static void part(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2,
            Function<Direction, String> texture) {
        var element = model.element().from(x1, y1, z1).to(x2, y2, z2);
        for (Direction face : Direction.values()) {
            String name = texture.apply(face);
            if (name == null) {
                continue;
            }
            float[] uv = switch (face) {
                case UP, DOWN -> new float[] {x1, z1, x2, z2};
                case NORTH, SOUTH -> new float[] {16 - x2, 16 - y2, 16 - x1, 16 - y1};
                case EAST, WEST -> new float[] {16 - z2, 16 - y2, 16 - z1, 16 - y1};
            };
            var builder = element.face(face).texture(name).uvs(uv[0], uv[1], uv[2], uv[3]);
            boolean onEdge = switch (face) {
                case DOWN -> y1 == 0;
                case UP -> y2 == 16;
                case NORTH -> z1 == 0;
                case SOUTH -> z2 == 16;
                case WEST -> x1 == 0;
                case EAST -> x2 == 16;
            };
            if (onEdge) {
                builder.cullface(face);
            }
        }
    }
}
