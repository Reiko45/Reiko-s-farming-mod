package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.pottery.PotteryRecipe;
import io.github.reiko45.reikosfarming.pottery.PottersWheelBlockEntity;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * Draws a Potter's Wheel's head (the model {@code reikosfarming:block/potters_wheel_head}) spinning after each kick, with what's
 * on it turning with it: a lump of clay, growing with the clay on the wheel, or once throwing has begun, the pot taking shape,
 * growing to its full size as the kicks go on.
 */
public class PottersWheelRenderer implements BlockEntityRenderer<PottersWheelBlockEntity> {
    public static final ModelResourceLocation HEAD = ModelResourceLocation.standalone(ReikosFarming.id("block/potters_wheel_head"));
    /** The top of the wheel head, in the model. */
    private static final float HEAD_TOP = 13.0F / 16.0F;

    private final ItemRenderer itemRenderer;

    public PottersWheelRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(PottersWheelBlockEntity wheel, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        BakedModel head = Minecraft.getInstance().getModelManager().getModel(HEAD);
        float angle = wheel.getAngle(partialTick);
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(angle));
        pose.translate(-0.5F, 0.0F, -0.5F);
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(pose.last(),
                buffers.getBuffer(Sheets.cutoutBlockSheet()), null, head, 1.0F, 1.0F, 1.0F, packedLight, packedOverlay);
        pose.popPose();

        if (wheel.getLevel() == null || wheel.getClay() <= 0) {
            return;
        }
        ItemStack shown;
        float scale;
        float progress = wheel.progress();
        Optional<RecipeHolder<PotteryRecipe>> shape = wheel.currentShape();
        if (progress > 0.0F && shape.isPresent()) {
            shown = shape.get().value().result();
            scale = 0.25F + 0.25F * progress;
        } else {
            shown = new ItemStack(Items.CLAY);
            scale = 0.12F + 0.02F * wheel.getClay();
        }
        pose.pushPose();
        pose.translate(0.5F, HEAD_TOP, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(angle));
        BakedModel model = itemRenderer.getModel(shown, wheel.getLevel(), null, 0);
        ShownItems.standInMiddle(pose, model, scale);
        itemRenderer.renderStatic(shown, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, pose, buffers, wheel.getLevel(),
                (int) wheel.getBlockPos().asLong());
        pose.popPose();
    }
}
