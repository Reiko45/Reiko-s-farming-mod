package io.github.reiko45.reikosfarming.datagen;

import com.reiko.cars.registry.ModItems;
import io.github.reiko45.reikosfarming.conveying.BeltDividerBlock;
import io.github.reiko45.reikosfarming.conveying.ConveyorBeltBlock;
import io.github.reiko45.reikosfarming.conveying.Conveying;
import io.github.reiko45.reikosfarming.conveying.FedFrom;
import io.github.reiko45.reikosfarming.conveying.GrainAugerBlock;
import io.github.reiko45.reikosfarming.livestock.Livestock;
import io.github.reiko45.reikosfarming.mill.Milling;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.tractor.Combines;
import io.github.reiko45.reikosfarming.tractor.FarmTrailers;
import io.github.reiko45.reikosfarming.tractor.GrainCarts;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelBuilder;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;

/**
 * Recipes, tags and models for the Grain Auger, the Conveyor Belt, the Belt Splitter and the Belt Sorter, and the Grain Cart's recipe
 * and what goes in its bin. Kept apart from the providers so they stay readable. (It's a recipe provider only to share its helpers;
 * it's never run on its own.)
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
        // A splitter: a belt under an iron frame, with a Mill Shaft for the diverter's pivot.
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, Conveying.BELT_SPLITTER_ITEM.get())
                .pattern("ISI")
                .pattern("IBI")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('S', Milling.MILL_SHAFT_ITEM.get())
                .define('B', Conveying.CONVEYOR_BELT_ITEM.get())
                .unlockedBy("has_conveyor_belt", has(Conveying.CONVEYOR_BELT_ITEM.get()))
                .save(output);
        // A sorter: a belt under an iron frame, with a comparator to tell what comes along it.
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, Conveying.BELT_SORTER_ITEM.get())
                .pattern("ICI")
                .pattern("IBI")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('C', Items.COMPARATOR)
                .define('B', Conveying.CONVEYOR_BELT_ITEM.get())
                .unlockedBy("has_conveyor_belt", has(Conveying.CONVEYOR_BELT_ITEM.get()))
                .save(output);
        // A Grain Cart: a hopper and a chest for the bin in an iron body, a Grain Auger for its unloading auger, and a tyre from the
        // car mod each side.
        ShapedRecipeBuilder.shaped(RecipeCategory.TRANSPORTATION, GrainCarts.ITEM.get())
                .pattern("IAI")
                .pattern("CHC")
                .pattern("T T")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('A', Conveying.GRAIN_AUGER_ITEM.get())
                .define('C', Tags.Items.CHESTS_WOODEN)
                .define('H', Items.HOPPER)
                .define('T', ModItems.TIRE.get())
                .unlockedBy("has_farm_trailer", has(FarmTrailers.ITEM.get()))
                .unlockedBy("has_grain_auger", has(Conveying.GRAIN_AUGER_ITEM.get()))
                .save(output);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // What a Grain Cart's bin takes: loose crops, grain and seeds (and HarvestCraft's grains, vegetables and nuts).
        tag.apply(GrainCarts.LOADS).addTag(Tags.Items.CROPS).addTag(ModTags.Items.SEED_BAG_SEEDS).addTag(Combines.SACK_GRAINS)
                .addOptionalTag(ModTags.Items.GRAIN.location())
                .addOptionalTag(ModTags.Items.VEGETABLES.location())
                .addOptionalTag(ModTags.Items.NUTS.location());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_PICKAXE).add(Conveying.GRAIN_AUGER.get(), Conveying.CONVEYOR_BELT.get(), Conveying.BELT_SPLITTER.get(),
                Conveying.BELT_SORTER.get());
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        grainAuger(provider);
        conveyorBelt(provider);
        beltDivider(provider, Conveying.BELT_SPLITTER.get(), "belt_splitter", true);
        beltDivider(provider, Conveying.BELT_SORTER.get(), "belt_sorter", false);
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
        // Elbows, also pointing up: fed from the north (stub along z) or the east (stub along x), with or without a spout.
        ModelFile[][] elbows = new ModelFile[2][2];
        for (int stub = 0; stub < 2; stub++) {
            for (int spout = 0; spout < 2; spout++) {
                elbows[stub][spout] = elbow(provider, stub == 0 ? Direction.NORTH : Direction.EAST, spout == 1);
            }
        }
        provider.getVariantBuilder(Conveying.GRAIN_AUGER.get()).forAllStates(state -> {
            Direction facing = state.getValue(GrainAugerBlock.FACING);
            int spout = state.getValue(GrainAugerBlock.SPOUT) ? 1 : 0;
            FedFrom fedFrom = state.getValue(GrainAugerBlock.FED_FROM);
            // (A length is never fed along its own axis; those states just keep the straight model.)
            if (fedFrom != FedFrom.NONE && fedFrom.direction().getAxis() != facing.getAxis()) {
                // The first turn of one of the two elbows that points the tube the right way with its stub on the right side.
                for (int stub = 0; stub < 2; stub++) {
                    for (int x = 0; x < 4; x++) {
                        for (int y = 0; y < 4; y++) {
                            if (turned(Direction.UP, x, y) == facing
                                    && turned(stub == 0 ? Direction.NORTH : Direction.EAST, x, y) == fedFrom.direction()) {
                                return ConfiguredModel.builder().modelFile(elbows[stub][spout]).rotationX(x * 90).rotationY(y * 90).build();
                            }
                        }
                    }
                }
                throw new IllegalStateException("No turn of an auger elbow fits " + state);
            }
            return ConfiguredModel.builder()
                    .modelFile(models[state.getValue(GrainAugerBlock.INTAKE) ? 1 : 0][spout])
                    .rotationX(facing == Direction.DOWN ? 180 : facing.getAxis().isHorizontal() ? 90 : 0)
                    .rotationY(facing.getAxis().isVertical() ? 0 : ((int) facing.toYRot() + 180) % 360)
                    .build();
        });
        provider.simpleBlockItem(Conveying.GRAIN_AUGER.get(), models[1][1]);
    }

    /**
     * Where a blockstate's model turn sends {@code side} of the model: {@code x} quarter turns about the x axis (up to north, north
     * to down), then {@code y} quarter turns about the vertical (north to east), as Minecraft turns models.
     */
    private static Direction turned(Direction side, int x, int y) {
        for (int i = 0; i < x; i++) {
            side = switch (side) {
                case UP -> Direction.NORTH;
                case NORTH -> Direction.DOWN;
                case DOWN -> Direction.SOUTH;
                case SOUTH -> Direction.UP;
                default -> side;
            };
        }
        for (int i = 0; i < y; i++) {
            side = side.getAxis().isHorizontal() ? side.getClockWise() : side;
        }
        return side;
    }

    /**
     * An auger elbow pointing up and fed from {@code stub} (north or east): the tube rising from a capped joint in the middle, and a
     * short stub from the joint out to the {@code stub} side, open there to meet the spout of the auger that feeds it.
     */
    private static ModelFile elbow(BlockStateProvider provider, Direction stub, boolean spout) {
        BlockModelBuilder model = provider.models().getBuilder("grain_auger_elbow" + (stub == Direction.EAST ? "_east" : "")
                        + (spout ? "_spout" : ""))
                .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                .texture("particle", provider.modLoc("block/grain_auger_tube"))
                .texture("tube", provider.modLoc("block/grain_auger_tube"))
                .texture("funnel", provider.modLoc("block/grain_auger_funnel"))
                .texture("cap", provider.modLoc("block/grain_auger_cap"))
                .texture("end", provider.modLoc("block/grain_auger_end"));
        // The rising tube, closed underneath where the joint is.
        part(model, 4, 4, 4, 12, spout ? 12 : 16, 12, face -> face == Direction.UP ? null : face == Direction.DOWN ? "#cap" : "#tube");
        // The stub, open at its end. The tube's rings run round it, so its faces take an 8 by 4 strip of the tube's texture, turned
        // wherever the texture's rings would otherwise run along the stub.
        var element = stub == Direction.NORTH ? model.element().from(4, 4, 0).to(12, 12, 4) : model.element().from(12, 4, 4).to(16, 12, 12);
        for (Direction face : Direction.values()) {
            if (face.getAxis() == stub.getAxis()) {
                continue;
            }
            var built = element.face(face).texture("#tube").uvs(4, 0, 12, 4);
            if (stub == Direction.EAST || face.getAxis() != Direction.Axis.Y) {
                built.rotation(ModelBuilder.FaceRotation.CLOCKWISE_90);
            }
        }
        if (spout) {
            part(model, 3, 12, 3, 13, 16, 13, face -> face == Direction.UP ? "#end" : "#funnel");
        }
        return model;
    }

    /**
     * The Conveyor Belt, facing north (carrying things north): a leather belt with cleats across it, running over rollers between
     * two low iron rails. The belt's texture is animated, running north as fast as things on it move. A belt fed from one side
     * curves round from it, and one fed from the side as well as from behind has no rail on that side.
     */
    private static void conveyorBelt(BlockStateProvider provider) {
        // Straight belts: with both rails, or open at the left, right or both sides where other belts or augers feed them.
        ModelFile[][] straight = new ModelFile[2][2];
        for (int left = 0; left < 2; left++) {
            for (int right = 0; right < 2; right++) {
                straight[left][right] = beltStraight(provider, left == 1, right == 1);
            }
        }
        ModelFile cornerLeft = beltCorner(provider, true);
        ModelFile cornerRight = beltCorner(provider, false);
        provider.getVariantBuilder(Conveying.CONVEYOR_BELT.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(switch (state.getValue(ConveyorBeltBlock.CORNER)) {
                    case NONE -> straight[state.getValue(ConveyorBeltBlock.OPEN_LEFT) ? 1 : 0][state.getValue(ConveyorBeltBlock.OPEN_RIGHT) ? 1 : 0];
                    case LEFT -> cornerLeft;
                    case RIGHT -> cornerRight;
                })
                .rotationY(((int) state.getValue(ConveyorBeltBlock.FACING).toYRot() + 180) % 360)
                .build());
        provider.simpleBlockItem(Conveying.CONVEYOR_BELT.get(), straight[0][0]);
    }

    /**
     * A straight Conveyor Belt facing north, its left being west. Where a side is open (fed by another belt or an auger there), the
     * belt runs out to that edge and only a post stands at each end of it, where the rails of the belt feeding it meet.
     */
    private static ModelFile beltStraight(BlockStateProvider provider, boolean openLeft, boolean openRight) {
        String name = "conveyor_belt" + (openLeft && openRight ? "_open_both" : openLeft ? "_open_left" : openRight ? "_open_right" : "");
        BlockModelBuilder model = provider.models().getBuilder(name)
                .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                .texture("particle", provider.modLoc("block/conveyor_belt_side"))
                .texture("belt", provider.modLoc("block/conveyor_belt_top"))
                .texture("frame", provider.modLoc("block/conveyor_belt_side"))
                .texture("roller", provider.modLoc("block/conveyor_belt_end"));
        float height = ConveyorBeltBlock.HEIGHT;
        part(model, openLeft ? 0 : 1, 0, 0, openRight ? 16 : 15, height, 16, face -> switch (face) {
            case UP -> "#belt";
            case NORTH, SOUTH -> "#roller";
            case DOWN -> "#frame";
            case WEST -> openLeft ? "#roller" : null;
            case EAST -> openRight ? "#roller" : null;
        });
        for (int side = 0; side < 2; side++) {
            boolean open = side == 0 ? openLeft : openRight;
            float x1 = side == 0 ? 0 : 15;
            if (open) {
                part(model, x1, 0, 0, x1 + 1, height + 2, 1, face -> "#frame");
                part(model, x1, 0, 15, x1 + 1, height + 2, 16, face -> "#frame");
            } else {
                part(model, x1, 0, 0, x1 + 1, height + 2, 16, face -> "#frame");
            }
        }
        return model;
    }

    /**
     * A Conveyor Belt turning a corner, facing north and fed from the west ({@code left}) or the east: the belt curves round from that
     * edge to the north edge (its texture is drawn curving, and animated running round), with rails along the two outer edges and a
     * post at the inner corner, where the rails of the belts before and after it meet.
     */
    private static ModelFile beltCorner(BlockStateProvider provider, boolean left) {
        BlockModelBuilder model = provider.models().getBuilder("conveyor_belt_corner_" + (left ? "left" : "right"))
                .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                .texture("particle", provider.modLoc("block/conveyor_belt_side"))
                .texture("belt", provider.modLoc("block/conveyor_belt_corner_" + (left ? "left" : "right")))
                .texture("frame", provider.modLoc("block/conveyor_belt_side"))
                .texture("roller", provider.modLoc("block/conveyor_belt_end"));
        float height = ConveyorBeltBlock.HEIGHT;
        Direction fed = left ? Direction.WEST : Direction.EAST;
        part(model, left ? 0 : 1, 0, 0, left ? 15 : 16, height, 15, face -> face == Direction.UP ? "#belt"
                : face == Direction.NORTH || face == fed ? "#roller" : face == Direction.DOWN ? "#frame" : null);
        // The outer rails, and the post at the inner corner.
        part(model, left ? 15 : 0, 0, 0, left ? 16 : 1, height + 2, 16, face -> "#frame");
        part(model, left ? 0 : 1, 0, 15, left ? 15 : 16, height + 2, 16, face -> "#frame");
        part(model, left ? 0 : 15, 0, 0, left ? 1 : 16, height + 2, 1, face -> "#frame");
        return model;
    }

    /**
     * A Belt Splitter ({@code splitter}) or Belt Sorter, facing north: a length of belt open at both sides, a post at each corner, and
     * a painted bar over each of its ways out, from post to post. The splitter's bars are over both sides and its front; the sorter's
     * are over its sides only, and taller, to hang the items it sorts on.
     */
    private static void beltDivider(BlockStateProvider provider, Block block, String name, boolean splitter) {
        BlockModelBuilder model = provider.models().getBuilder(name)
                .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                .texture("particle", provider.modLoc("block/" + name + "_frame"))
                .texture("belt", provider.modLoc("block/conveyor_belt_top"))
                .texture("frame", provider.modLoc("block/" + name + "_frame"))
                .texture("roller", provider.modLoc("block/conveyor_belt_end"));
        float height = ConveyorBeltBlock.HEIGHT;
        part(model, 0, 0, 0, 16, height, 16, face -> face == Direction.UP ? "#belt" : face == Direction.DOWN ? "#frame" : "#roller");
        float barBottom = splitter ? 10 : 9;
        float barTop = splitter ? 12 : 13;
        // The posts stand on the belt's corners, up to the bars.
        for (float x : new float[] {0, 14}) {
            for (float z : new float[] {0, 14}) {
                part(model, x, height, z, x + 2, barBottom, z + 2, face -> face == Direction.DOWN || face == Direction.UP ? null : "#frame");
            }
        }
        part(model, 0, barBottom, 0, 2, barTop, 16, face -> "#frame");
        part(model, 14, barBottom, 0, 16, barTop, 16, face -> "#frame");
        if (splitter) {
            part(model, 2, barBottom, 0, 14, barTop, 2, face -> face == Direction.WEST || face == Direction.EAST ? null : "#frame");
        }
        provider.getVariantBuilder(block).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(model)
                .rotationY(((int) state.getValue(BeltDividerBlock.FACING).toYRot() + 180) % 360)
                .build());
        provider.simpleBlockItem(block, model);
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
