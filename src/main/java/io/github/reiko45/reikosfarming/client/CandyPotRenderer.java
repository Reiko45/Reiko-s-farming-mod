package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.candy.CandyPotBlock;
import io.github.reiko45.reikosfarming.candy.CandyPotBlockEntity;
import io.github.reiko45.reikosfarming.candy.CandyRecipe;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Draws what's in a Candy Pot and its thermometer. The syrup rises with each thing put in, and darkens as it cooks: creamy, then
 * pale gold past boiling, amber, and brown, the way sugar does; burnt, it's a black crust. The thermometer on the pot's front shows
 * the temperature in red from 20 to 180 degrees, with a gold mark where the candy in it wants pouring.
 */
public class CandyPotRenderer implements BlockEntityRenderer<CandyPotBlockEntity> {
    /** A pale, slightly mottled texture, tinted to colour the syrup and the thermometer. */
    public static final ResourceLocation TEXTURE = ReikosFarming.id("textures/block/candy_syrup.png");
    /** The lowest and highest the thermometer reads, in degrees. */
    private static final float SCALE_LOW = 20.0F;
    private static final float SCALE_HIGH = 180.0F;
    /** Where the thermometer's column runs, in pixels up the pot. */
    private static final float COLUMN_BOTTOM = 2.0F;
    private static final float COLUMN_TOP = 11.0F;

    public CandyPotRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(CandyPotBlockEntity pot, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        VertexConsumer buffer = buffers.getBuffer(RenderType.entitySolid(TEXTURE));
        int count = pot.contents().size();
        if (pot.isBurnt()) {
            flat(buffer, pose, 2.0F, 0xFF241710, packedLight, packedOverlay);
        } else if (count > 0) {
            flat(buffer, pose, 1.0F + count, syrupColor(pot.temperature()), packedLight, packedOverlay);
        }

        BlockState state = pot.getBlockState();
        if (!state.hasProperty(CandyPotBlock.FACING)) {
            return;
        }
        Direction facing = state.getValue(CandyPotBlock.FACING);
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - facing.toYRot()));
        pose.translate(-0.5F, -0.5F, -0.5F);
        // Drawn facing north, just off the front of the pot (its wall is at z = 2), a little right of the middle.
        PoseStack.Pose last = pose.last();
        float z = 1.5F / 16.0F;
        float centre = 5.0F;
        // The glass tube and its bulb.
        front(buffer, last, centre - 1.0F, COLUMN_BOTTOM - 1.0F, centre + 1.0F, COLUMN_TOP + 0.5F, z, 0xFFE8EEF0, packedLight, packedOverlay);
        // The red column, as high as it's hot.
        float hot = Mth.clamp(((float) pot.temperature() - SCALE_LOW) / (SCALE_HIGH - SCALE_LOW), 0.0F, 1.0F);
        front(buffer, last, centre - 0.5F, COLUMN_BOTTOM - 0.5F, centre + 0.5F, COLUMN_BOTTOM + hot * (COLUMN_TOP - COLUMN_BOTTOM), z - 0.001F,
                0xFFD8262A, packedLight, packedOverlay);
        // The candy's temperature, a gold mark across the tube.
        if (pot.target() > 0) {
            float mark = COLUMN_BOTTOM + Mth.clamp((pot.target() - SCALE_LOW) / (SCALE_HIGH - SCALE_LOW), 0.0F, 1.0F)
                    * (COLUMN_TOP - COLUMN_BOTTOM);
            front(buffer, last, centre - 1.5F, mark - 0.25F, centre + 1.5F, mark + 0.25F, z - 0.002F, 0xFFF2B829, packedLight,
                    packedOverlay);
        }
        pose.popPose();
    }

    /** The colour of syrup at {@code temperature}: cream when cool, gold, amber, then brown as it cooks past boiling. */
    public static int syrupColor(double temperature) {
        int[] stops = {0xF3EAD3, 0xF1D488, 0xDDA048, 0xB8691F, 0x6B3311};
        double[] at = {CandyPotBlockEntity.BOILING / 10.0, 110.0, 125.0, 150.0, CandyRecipe.MAX_TEMPERATURE - 20.0};
        if (temperature <= at[0]) {
            return 0xFF000000 | stops[0];
        }
        for (int i = 1; i < at.length; i++) {
            if (temperature <= at[i]) {
                float t = (float) ((temperature - at[i - 1]) / (at[i] - at[i - 1]));
                return 0xFF000000 | FastColor.ARGB32.lerp(t, stops[i - 1], stops[i]) & 0xFFFFFF;
            }
        }
        return 0xFF000000 | stops[stops.length - 1];
    }

    /** The syrup's surface inside the pot, {@code height} pixels up. */
    private static void flat(VertexConsumer buffer, PoseStack pose, float height, int color, int light, int overlay) {
        PoseStack.Pose last = pose.last();
        float y = height / 16.0F;
        float lo = 3.0F / 16.0F;
        float hi = 13.0F / 16.0F;
        buffer.addVertex(last, lo, y, lo).setColor(color).setUv(lo, lo).setOverlay(overlay).setLight(light).setNormal(last, 0, 1, 0);
        buffer.addVertex(last, lo, y, hi).setColor(color).setUv(lo, hi).setOverlay(overlay).setLight(light).setNormal(last, 0, 1, 0);
        buffer.addVertex(last, hi, y, hi).setColor(color).setUv(hi, hi).setOverlay(overlay).setLight(light).setNormal(last, 0, 1, 0);
        buffer.addVertex(last, hi, y, lo).setColor(color).setUv(hi, lo).setOverlay(overlay).setLight(light).setNormal(last, 0, 1, 0);
    }

    /** A rectangle facing north at depth {@code z}, from pixel {@code x0, y0} to {@code x1, y1} as seen from the front. */
    private static void front(VertexConsumer buffer, PoseStack.Pose pose, float x0, float y0, float x1, float y1, float z, int color,
            int light, int overlay) {
        // Seen from the north, the left is east: pixel x counts from x = 1 down.
        float left = 1.0F - x0 / 16.0F;
        float right = 1.0F - x1 / 16.0F;
        float bottom = y0 / 16.0F;
        float top = y1 / 16.0F;
        buffer.addVertex(pose, left, bottom, z).setColor(color).setUv(0.0F, 1.0F).setOverlay(overlay).setLight(light).setNormal(pose, 0, 0, -1);
        buffer.addVertex(pose, right, bottom, z).setColor(color).setUv(1.0F, 1.0F).setOverlay(overlay).setLight(light).setNormal(pose, 0, 0, -1);
        buffer.addVertex(pose, right, top, z).setColor(color).setUv(1.0F, 0.0F).setOverlay(overlay).setLight(light).setNormal(pose, 0, 0, -1);
        buffer.addVertex(pose, left, top, z).setColor(color).setUv(0.0F, 0.0F).setOverlay(overlay).setLight(light).setNormal(pose, 0, 0, -1);
    }
}
