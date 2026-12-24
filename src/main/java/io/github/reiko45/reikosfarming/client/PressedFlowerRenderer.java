package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.florist.PressedFlowerItem;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Draws a Pressed Flower: a card of cream paper, and on it the flower it was pressed from, flattened and faded
 * ({@link FadedBuffers}). Its item model is {@code builtin/entity}, so this draws it wherever it is: in the inventory, in a hand,
 * dropped, or in a Flower Frame.
 */
public class PressedFlowerRenderer extends BlockEntityWithoutLevelRenderer {
    /** The paper card, drawn behind the flower. */
    public static final ModelResourceLocation CARD = ModelResourceLocation.standalone(ReikosFarming.id("item/pressed_flower_card"));
    /** How big the flower is drawn on the card. */
    private static final float FLOWER_SCALE = 0.78F;

    public PressedFlowerRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft minecraft = Minecraft.getInstance();
        ItemRenderer items = minecraft.getItemRenderer();
        BakedModel card = minecraft.getModelManager().getModel(CARD);
        items.renderModelLists(card, stack, light, overlay, pose, buffers.getBuffer(Sheets.translucentItemSheet()));
        pose.pushPose();
        // On the front of the card (two pixels thick about the middle), and pressed nearly flat.
        pose.translate(0.5F, 0.5F, 0.565F);
        pose.scale(FLOWER_SCALE, FLOWER_SCALE, 0.06F);
        renderFlower(new ItemStack(PressedFlowerItem.flowerOf(stack)), pose, buffers, light, overlay, minecraft.level);
        pose.popPose();
    }

    /** Draws {@code flower} faded, a block across, its back on the pose's origin and its front toward +z. */
    public static void renderFlower(ItemStack flower, PoseStack pose, MultiBufferSource buffers, int light, int overlay, @Nullable Level level) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F)); // FIXED shows the front toward -z
        Minecraft.getInstance().getItemRenderer().renderStatic(flower, ItemDisplayContext.FIXED, light, overlay, pose,
                new FadedBuffers(buffers), level, 0);
        pose.popPose();
    }
}
