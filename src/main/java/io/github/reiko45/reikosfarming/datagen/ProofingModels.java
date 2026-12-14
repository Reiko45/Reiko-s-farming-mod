package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.proofing.Proofing;
import io.github.reiko45.reikosfarming.proofing.ProofingBasketBlock;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;

/**
 * The Proofing Basket's models: a round, low basket of coiled cane, flour-dusted inside, with the dough in it at each stage of
 * its rise. Kept apart from {@link ModBlockStateProvider} so it stays readable; that calls {@link #generate}.
 */
final class ProofingModels {
    private final BlockStateProvider provider;

    private ProofingModels(BlockStateProvider provider) {
        this.provider = provider;
    }

    static void generate(BlockStateProvider provider) {
        new ProofingModels(provider).proofingBasket();
    }

    /**
     * The basket is an eight-sided ring of cane five pixels high round a flour-dusted floor. The dough sits low in it when just
     * shaped, comes up to the rim as it rises, domes over the rim with the basket's coils pressed into it as rings of flour once
     * it has risen, and sags back down, pale and wrinkled, when it's left too long. The item shows a risen one.
     */
    private void proofingBasket() {
        Map<ProofingBasketBlock.Look, ModelFile> models = new EnumMap<>(ProofingBasketBlock.Look.class);
        for (ProofingBasketBlock.Look look : ProofingBasketBlock.Look.values()) {
            BlockModelBuilder model = provider.models().getBuilder("proofing_basket_" + look.getSerializedName())
                    .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                    .texture("particle", provider.modLoc("block/proofing_basket_side"))
                    .texture("side", provider.modLoc("block/proofing_basket_side"))
                    .texture("inside", provider.modLoc("block/proofing_basket_inside"))
                    .texture("floor", provider.modLoc("block/proofing_basket_floor"))
                    .texture("rim", provider.modLoc("block/proofing_basket_rim"))
                    .texture("dough", provider.modLoc("block/proofing_dough"))
                    .texture("dough_top", provider.modLoc(switch (look) {
                        case RISEN -> "block/proofing_dough_risen_top";
                        case OVER -> "block/proofing_dough_over_top";
                        default -> "block/proofing_dough_top";
                    }));
            // The floor.
            model.element().from(3, 0, 3).to(13, 1, 13)
                    .allFaces((dir, face) -> {
                        face.texture(dir == Direction.UP ? "#floor" : "#side");
                        if (dir == Direction.DOWN) {
                            face.cullface(dir);
                        }
                    })
                    .end();
            // The four straight sides and the four corners that round it off: cane outside, flour-dusted inside, a rim on top.
            wall(model, 4, 2, 12, 3, Direction.NORTH);
            wall(model, 4, 13, 12, 14, Direction.SOUTH);
            wall(model, 2, 4, 3, 12, Direction.WEST);
            wall(model, 13, 4, 14, 12, Direction.EAST);
            corner(model, 3, 3);
            corner(model, 12, 3);
            corner(model, 3, 12);
            corner(model, 12, 12);
            // The dough.
            switch (look) {
                case EMPTY -> {
                }
                case SHAPED -> dough(model, 4.5F, 1.0F, 2.5F);
                case RISING -> dough(model, 4.0F, 1.0F, 4.0F);
                case RISEN -> {
                    dough(model, 4.0F, 1.0F, 5.0F);
                    dough(model, 4.75F, 5.0F, 6.25F);
                    dough(model, 6.0F, 6.25F, 6.75F);
                }
                case OVER -> dough(model, 4.0F, 1.0F, 3.0F);
            }
            models.put(look, model);
        }
        provider.getVariantBuilder(Proofing.PROOFING_BASKET.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(models.get(state.getValue(ProofingBasketBlock.LOOK)))
                .build());
        provider.simpleBlockItem(Proofing.PROOFING_BASKET.get(), models.get(ProofingBasketBlock.Look.RISEN));
    }

    /** One straight side of the basket from (x1, z1) to (x2, z2), facing {@code outside}. */
    private static void wall(BlockModelBuilder model, float x1, float z1, float x2, float z2, Direction outside) {
        model.element().from(x1, 0, z1).to(x2, 5, z2)
                .allFaces((dir, face) -> {
                    if (dir == Direction.UP) {
                        face.texture("#rim");
                    } else if (dir == outside.getOpposite()) {
                        face.texture("#inside").uvs(x1, 11, x2, 16);
                    } else if (dir == Direction.DOWN) {
                        face.texture("#side").cullface(dir);
                    } else {
                        face.texture("#side");
                    }
                })
                .end();
    }

    /** A one-pixel post at (x, z) rounding off a corner of the basket. */
    private static void corner(BlockModelBuilder model, float x, float z) {
        model.element().from(x, 0, z).to(x + 1, 5, z + 1)
                .allFaces((dir, face) -> {
                    face.texture(dir == Direction.UP ? "#rim" : "#side");
                    if (dir == Direction.DOWN) {
                        face.cullface(dir);
                    }
                })
                .end();
    }

    /** A layer of dough inset {@code inset} from each side of the block, from {@code bottom} to {@code top}. */
    private static void dough(BlockModelBuilder model, float inset, float bottom, float top) {
        float height = top - bottom;
        model.element().from(inset, bottom, inset).to(16 - inset, top, 16 - inset)
                .allFaces((dir, face) -> {
                    if (dir == Direction.UP) {
                        face.texture("#dough_top").uvs(inset, inset, 16 - inset, 16 - inset);
                    } else if (dir.getAxis().isHorizontal()) {
                        face.texture("#dough").uvs(inset, 16 - height, 16 - inset, 16);
                    } else {
                        face.texture("#dough");
                    }
                })
                .end();
    }
}
