package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.conveying.ConveyorBeltBlock;
import io.github.reiko45.reikosfarming.conveying.ConveyorBeltBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws what rides on a Conveyor Belt the way dropped items look, lying on the belt and sliding along it (or in from the side it
 * came on from), smoothly between ticks.
 */
public class ConveyorBeltRenderer implements BlockEntityRenderer<ConveyorBeltBlockEntity> {
    private static final float SURFACE = ConveyorBeltBlock.HEIGHT / 16.0F;

    private final ItemRenderer itemRenderer;
    private final RandomSource random = RandomSource.create();

    public ConveyorBeltRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(ConveyorBeltBlockEntity belt, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        if (belt.getLevel() == null || belt.lots().isEmpty()) {
            return;
        }
        Direction facing = belt.getFacing();
        Direction right = facing.getClockWise();
        for (ConveyorBeltBlockEntity.Lot lot : belt.lots()) {
            ItemStack stack = lot.stack();
            float along = lot.progress(partialTick) - 0.5F;
            float side = lot.side(partialTick);
            pose.pushPose();
            pose.translate(0.5F + facing.getStepX() * along + right.getStepX() * side, SURFACE,
                    0.5F + facing.getStepZ() * along + right.getStepZ() * side);
            BakedModel model = itemRenderer.getModel(stack, belt.getLevel(), null, 0);
            pose.translate(0.0F, 0.25F * model.getTransforms().getTransform(ItemDisplayContext.GROUND).scale.y() - 0.1F, 0.0F);
            pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
            random.setSeed(ItemEntityRenderer.getSeedForItemStack(stack));
            ItemEntityRenderer.renderMultipleFromCount(itemRenderer, pose, buffers, packedLight, stack, model, model.isGui3d(), random);
            pose.popPose();
        }
    }
}
