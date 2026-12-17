package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.felt.FeltingTableBlock;
import io.github.reiko45.reikosfarming.felt.FeltingTableBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Draws what's on a Felting Table: the batt of fiber laid out on the mat ({@code reikosfarming:block/felting_table_fiber}) and
 * the folded felt beside it ({@code felting_table_felt}), each in its colour, and the rolling pin ({@code felting_table_pin}),
 * which rolls forward over the fiber and back each time the table is worked.
 */
public class FeltingTableRenderer implements BlockEntityRenderer<FeltingTableBlockEntity> {
    public static final ModelResourceLocation FIBER = ModelResourceLocation.standalone(ReikosFarming.id("block/felting_table_fiber"));
    public static final ModelResourceLocation FELT = ModelResourceLocation.standalone(ReikosFarming.id("block/felting_table_felt"));
    public static final ModelResourceLocation PIN = ModelResourceLocation.standalone(ReikosFarming.id("block/felting_table_pin"));
    /** Where the pin's axis runs at rest, in the model: along x, at y 14.25 and z 12.5. */
    private static final float PIN_Y = 14.25F / 16.0F;
    private static final float PIN_Z = 12.5F / 16.0F;
    /** How far the pin rolls toward the felter, in blocks, and its radius. */
    private static final float ROLL_DISTANCE = 7.0F / 16.0F;
    private static final float PIN_RADIUS = 1.0F / 16.0F;

    public FeltingTableRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(FeltingTableBlockEntity table, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        BlockState state = table.getBlockState();
        Direction facing = state.hasProperty(FeltingTableBlock.FACING) ? state.getValue(FeltingTableBlock.FACING) : Direction.NORTH;
        pose.pushPose();
        // Turned like the block model: drawn facing north, turned clockwise to face the way the block does.
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-BlockModelRotation.yRotation(facing)));
        pose.translate(-0.5F, 0.0F, -0.5F);

        Integer fiber = table.fiberColor();
        if (fiber != null) {
            draw(pose, buffers, FIBER, fiber, packedLight, packedOverlay);
        }
        Integer felt = table.feltColor();
        if (felt != null) {
            draw(pose, buffers, FELT, felt, packedLight, packedOverlay);
        }

        // The pin rolls toward the front (north, in the model) and back, turning as it goes.
        float rolled = table.rollProgress(partialTick) * ROLL_DISTANCE;
        pose.translate(0.0F, PIN_Y, PIN_Z - rolled);
        pose.mulPose(Axis.XP.rotation(-rolled / PIN_RADIUS));
        pose.translate(0.0F, -PIN_Y, -PIN_Z);
        draw(pose, buffers, PIN, 0xFFFFFF, packedLight, packedOverlay);
        pose.popPose();
    }

    private static void draw(PoseStack pose, MultiBufferSource buffers, ModelResourceLocation location, int color, int light, int overlay) {
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(location);
        float red = (color >> 16 & 0xFF) / 255.0F;
        float green = (color >> 8 & 0xFF) / 255.0F;
        float blue = (color & 0xFF) / 255.0F;
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(pose.last(),
                buffers.getBuffer(Sheets.cutoutBlockSheet()), null, model, red, green, blue, light, overlay);
    }
}
