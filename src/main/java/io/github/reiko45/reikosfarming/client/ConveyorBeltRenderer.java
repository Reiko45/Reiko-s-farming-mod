package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.conveying.BeltPath;
import io.github.reiko45.reikosfarming.conveying.ConveyorBeltBlock;
import io.github.reiko45.reikosfarming.conveying.ConveyorBeltBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Draws what rides on a Conveyor Belt the way dropped items look, lying on the belt and sliding along it (or in from the side it
 * came on from, or round its corner, or on a sorter or splitter out through the side it leaves by), smoothly between ticks.
 */
public class ConveyorBeltRenderer<T extends ConveyorBeltBlockEntity> implements BlockEntityRenderer<T> {
    private static final float SURFACE = ConveyorBeltBlock.HEIGHT / 16.0F;

    private final ItemRenderer itemRenderer;
    private final RandomSource random = RandomSource.create();

    public ConveyorBeltRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(T belt, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        if (belt.getLevel() == null || belt.lots().isEmpty()) {
            return;
        }
        BlockState state = belt.getBlockState();
        for (ConveyorBeltBlockEntity.Lot lot : belt.lots()) {
            ItemStack stack = lot.stack();
            float progress = lot.progress(partialTick);
            Vec3 at = BeltPath.at(state, progress, lot.side(partialTick), lot.exit());
            Vec3 heading = BeltPath.headingAt(state, progress, lot.exit());
            pose.pushPose();
            pose.translate(at.x, SURFACE, at.z);
            BakedModel model = itemRenderer.getModel(stack, belt.getLevel(), null, 0);
            pose.translate(0.0F, 0.25F * model.getTransforms().getTransform(ItemDisplayContext.GROUND).scale.y() - 0.1F, 0.0F);
            pose.mulPose(Axis.YP.rotation((float) -Math.atan2(-heading.x, heading.z)));
            random.setSeed(ItemEntityRenderer.getSeedForItemStack(stack));
            ItemEntityRenderer.renderMultipleFromCount(itemRenderer, pose, buffers, packedLight, stack, model, model.isGui3d(), random);
            pose.popPose();
        }
    }
}
