package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.drinks.Drinks;
import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import io.github.reiko45.reikosfarming.drinkware.DrinkwareBlockEntity;
import io.github.reiko45.reikosfarming.drinkware.DrinkwareKind;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.RotationSegment;

/**
 * Draws the glasses standing on a table, each in its corner and turned the way it was set down: the glass itself (the model
 * {@code reikosfarming:block/drinkware_<kind>}), and whatever's poured in it ({@code drinkware_<kind>_liquid}) tinted the
 * drink's colour, with a head of foam on a mug of beer.
 */
public class DrinkwareRenderer implements BlockEntityRenderer<DrinkwareBlockEntity> {
    private static final Map<DrinkwareKind, ModelResourceLocation> GLASSES = new EnumMap<>(DrinkwareKind.class);
    private static final Map<DrinkwareKind, ModelResourceLocation> LIQUIDS = new EnumMap<>(DrinkwareKind.class);
    public static final ModelResourceLocation FOAM = ModelResourceLocation.standalone(ReikosFarming.id("block/drinkware_mug_foam"));

    static {
        for (DrinkwareKind kind : DrinkwareKind.values()) {
            GLASSES.put(kind, ModelResourceLocation.standalone(ReikosFarming.id("block/drinkware_" + kind.getSerializedName())));
            LIQUIDS.put(kind, ModelResourceLocation.standalone(ReikosFarming.id("block/drinkware_" + kind.getSerializedName() + "_liquid")));
        }
    }

    public DrinkwareRenderer(BlockEntityRendererProvider.Context context) {
    }

    /** Every model the renderer draws, to load with the others. */
    public static List<ModelResourceLocation> models() {
        List<ModelResourceLocation> models = new java.util.ArrayList<>(GLASSES.values());
        models.addAll(LIQUIDS.values());
        models.add(FOAM);
        return models;
    }

    @Override
    public void render(DrinkwareBlockEntity table, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        ModelBlockRenderer renderer = Minecraft.getInstance().getBlockRenderer().getModelRenderer();
        var models = Minecraft.getInstance().getModelManager();
        for (int slot = 0; slot < DrinkwareBlockEntity.SLOTS; slot++) {
            ItemStack glass = table.get(slot);
            DrinkwareKind kind = Drinkware.kindOf(glass);
            if (kind == null) {
                continue;
            }
            pose.pushPose();
            pose.translate(DrinkwareBlockEntity.slotX(slot), 0.0F, DrinkwareBlockEntity.slotZ(slot));
            pose.mulPose(Axis.YP.rotationDegrees(-RotationSegment.convertToDegrees(table.rotation(slot))));
            pose.translate(-0.5F, 0.0F, -0.5F);
            Item drink = Drinkware.drinkIn(glass);
            if (drink != null) {
                int color = Drinkware.colorOf(drink);
                BakedModel liquid = models.getModel(LIQUIDS.get(kind));
                renderer.renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()), null, liquid,
                        (color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, packedLight, packedOverlay);
                if (kind == DrinkwareKind.MUG && isBeer(drink)) {
                    renderer.renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()), null, models.getModel(FOAM),
                            1.0F, 1.0F, 1.0F, packedLight, packedOverlay);
                }
            }
            renderer.renderModel(pose.last(), buffers.getBuffer(Sheets.translucentCullBlockSheet()), null, models.getModel(GLASSES.get(kind)),
                    1.0F, 1.0F, 1.0F, packedLight, packedOverlay);
            pose.popPose();
        }
    }

    /** Whether {@code drink} is a beer, which stands in its mug with a head of foam. */
    @SuppressWarnings("deprecation")
    private static boolean isBeer(Item drink) {
        var holder = drink.builtInRegistryHolder();
        return holder.is(Brewing.ALES) || holder.is(Drinks.BEERS);
    }
}
