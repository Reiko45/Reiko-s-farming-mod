package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.bakeshop.BakeShop;
import io.github.reiko45.reikosfarming.bakeshop.BakeryDisplayBlock;
import io.github.reiko45.reikosfarming.pantry.Pantry;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;

/**
 * Block and item models for the Bread Shelves and Bakery Counters, one of each for every wood, from two templates. Kept apart from
 * {@link ModBlockStateProvider} so it stays readable; that calls {@link #generate}.
 */
final class BakeShopModels {
    private final BlockStateProvider provider;

    private BakeShopModels(BlockStateProvider provider) {
        this.provider = provider;
    }

    static void generate(BlockStateProvider provider) {
        BakeShopModels models = new BakeShopModels(provider);
        ModelFile shelf = models.breadShelfTemplate();
        ModelFile counter = models.bakeryCounterTemplate();
        for (Pantry.Wood wood : Pantry.Wood.values()) {
            models.woodVariant(BakeShop.SHELVES.get(wood.ordinal()).get(), shelf, wood);
            models.woodVariant(BakeShop.COUNTERS.get(wood.ordinal()).get(), counter, wood);
        }
    }

    private static void box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture) {
        model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> face.texture(texture)).end();
    }

    private static int yRotation(Direction facing) {
        return ((int) facing.toYRot() + 180) % 360;
    }

    private void woodVariant(Block block, ModelFile template, Pantry.Wood wood) {
        String name = BuiltInRegistries.BLOCK.getKey(block).getPath();
        ModelFile model = provider.models().getBuilder(name).parent(template)
                .texture("planks", wood.planks().withPrefix("block/"))
                .texture("frame", wood.frameTexture())
                .texture("particle", wood.planks().withPrefix("block/"));
        provider.getVariantBuilder(block).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(model)
                .rotationY(yRotation(state.getValue(BakeryDisplayBlock.FACING)))
                .build());
        provider.simpleBlockItem(block, model);
    }

    /**
     * A Bread Shelf, facing north: a plank back, stripped-log sides and top, a plank floor, and two plank boards that slope up
     * from the front to the back at 22.5 degrees, each with a log rail along its front edge for the loaves to lean on.
     */
    private ModelFile breadShelfTemplate() {
        BlockModelBuilder shelf = provider.models().getBuilder("bread_shelf_template")
                .parent(provider.models().getExistingFile(provider.mcLoc("block/block")));
        box(shelf, 0, 0, 15, 16, 16, 16, "#planks");
        box(shelf, 0, 0, 0, 1, 16, 15, "#frame");
        box(shelf, 15, 0, 0, 16, 16, 15, "#frame");
        box(shelf, 1, 15, 0, 15, 16, 15, "#frame");
        box(shelf, 1, 0, 0, 15, 1, 15, "#planks");
        for (float y : new float[] {1.3F, 8.3F}) {
            shelf.element().from(1, y, 1).to(15, y + 1, 15)
                    .rotation().angle(-22.5F).axis(Direction.Axis.X).origin(8, y, 1).end()
                    .allFaces((side, face) -> face.texture("#planks"))
                    .end();
            box(shelf, 1, y, 0.5F, 15, y + 2, 1.5F, "#frame");
        }
        return shelf;
    }

    /**
     * A Bakery Counter, facing north: a plank cabinet on a log plinth, and on it a glass case framed in log, with a raised step
     * across its back half so the back row shows over the front one.
     */
    private ModelFile bakeryCounterTemplate() {
        BlockModelBuilder counter = provider.models().getBuilder("bakery_counter_template")
                .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                .renderType("cutout")
                .texture("glass", provider.mcLoc("block/glass"));
        // The cabinet: a plinth, the plank body with a log rail across its front, and the board the case stands on.
        box(counter, 0, 0, 0, 16, 1, 16, "#frame");
        box(counter, 0.5F, 1, 0.5F, 15.5F, 7, 15.5F, "#planks");
        box(counter, 0.5F, 3.5F, 0.25F, 15.5F, 4.5F, 0.5F, "#frame");
        box(counter, 0, 7, 0, 16, 8, 16, "#planks");
        // The raised step for the back row.
        box(counter, 1, 8, 8.5F, 15, 10, 15, "#planks");
        // The case's corner posts and the frame round its top.
        box(counter, 0, 8, 0, 1, 16, 1, "#frame");
        box(counter, 15, 8, 0, 16, 16, 1, "#frame");
        box(counter, 0, 8, 15, 1, 16, 16, "#frame");
        box(counter, 15, 8, 15, 16, 16, 16, "#frame");
        box(counter, 1, 15, 0, 15, 16, 1, "#frame");
        box(counter, 1, 15, 15, 15, 16, 16, "#frame");
        box(counter, 0, 15, 1, 1, 16, 15, "#frame");
        box(counter, 15, 15, 1, 16, 16, 15, "#frame");
        // The glass: front, back, sides and top.
        box(counter, 1, 8, 0.25F, 15, 15, 0.75F, "#glass");
        box(counter, 1, 8, 15.25F, 15, 15, 15.75F, "#glass");
        box(counter, 0.25F, 8, 1, 0.75F, 15, 15, "#glass");
        box(counter, 15.25F, 8, 1, 15.75F, 15, 15, "#glass");
        box(counter, 1, 15.25F, 1, 15, 15.75F, 15, "#glass");
        return counter;
    }
}
