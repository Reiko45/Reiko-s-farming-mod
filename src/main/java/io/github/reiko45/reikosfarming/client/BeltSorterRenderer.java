package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.conveying.BeltSorterBlockEntity;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws a Belt Sorter: what rides on it, as on any belt, and the items each of its gates sends off that side, like tags hung along
 * the bar over the gate, facing out (and in, on the bar's inner face, for someone looking along the belt).
 */
public class BeltSorterRenderer extends ConveyorBeltRenderer<BeltSorterBlockEntity> {
    /** How big a tag is: a little under 4 pixels across. */
    private static final float SCALE = 0.22F;
    /** How far apart the tags along a bar are, in blocks. */
    private static final float SPACING = 3.6F / 16.0F;
    /** How high the middle of the bar the tags are on is. */
    private static final float HEIGHT = 11.0F / 16.0F;
    /** How thick the bar is, from the block's edge in. */
    private static final float BAR = 2.0F / 16.0F;

    private final ItemRenderer itemRenderer;

    public BeltSorterRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(BeltSorterBlockEntity sorter, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        super.render(sorter, partialTick, pose, buffers, packedLight, packedOverlay);
        if (sorter.getLevel() == null) {
            return;
        }
        Direction facing = sorter.getFacing();
        renderGate(sorter, sorter.gate(false), facing.getCounterClockWise(), facing, pose, buffers, packedLight);
        renderGate(sorter, sorter.gate(true), facing.getClockWise(), facing, pose, buffers, packedLight);
    }

    /** Hangs {@code gate}'s items along the bar over the side {@code side}, in a row along the belt, on both faces of the bar. */
    private void renderGate(BeltSorterBlockEntity sorter, List<ItemStack> gate, Direction side, Direction facing, PoseStack pose,
            MultiBufferSource buffers, int light) {
        for (int i = 0; i < gate.size(); i++) {
            float along = (i - (gate.size() - 1) / 2.0F) * SPACING;
            for (int face = 0; face < 2; face++) {
                // The bar's outer face is the block's edge; its inner face is the bar's thickness in from that.
                float out = face == 0 ? 0.5F + 0.005F : 0.5F - BAR - 0.005F;
                Direction looking = face == 0 ? side : side.getOpposite();
                pose.pushPose();
                pose.translate(0.5F + side.getStepX() * out + facing.getStepX() * along, HEIGHT,
                        0.5F + side.getStepZ() * out + facing.getStepZ() * along);
                pose.mulPose(Axis.YP.rotationDegrees(180.0F - looking.toYRot())); // FIXED shows the front toward -z
                pose.scale(SCALE, SCALE, SCALE);
                itemRenderer.renderStatic(gate.get(i), ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers,
                        sorter.getLevel(), (int) sorter.getBlockPos().asLong() + i);
                pose.popPose();
            }
        }
    }
}
