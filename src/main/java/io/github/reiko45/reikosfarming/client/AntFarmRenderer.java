package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.crawly.AntColonyBlockEntity;
import io.github.reiko45.reikosfarming.crawly.AntFarmBlock;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Draws the ants in an {@link AntFarmBlock Ant Farm}, up and down their tunnels behind the glass. A Leafcutter Nest has none to show. */
public class AntFarmRenderer implements BlockEntityRenderer<AntColonyBlockEntity> {
    /** The tunnels, as they're painted on the earth, in pixels from the bottom left corner. */
    private static final float[][] TUNNEL = {{1.5F, 13.6F}, {4.6F, 12.4F}, {6.4F, 9.8F}, {9.6F, 9.2F}, {11.4F, 6.4F}, {8.6F, 4.4F}, {5.0F, 5.2F}, {3.0F, 3.0F}};
    private static final float[][] BRANCH = {{1.5F, 13.6F}, {4.6F, 12.4F}, {6.4F, 9.8F}, {9.6F, 9.2F}, {12.8F, 11.2F}, {14.2F, 13.2F}};
    /** How many to each side of it, how big they are, and how far they get in a tick, in pixels. */
    private static final int ANTS = 5;
    private static final float SIZE = 0.092F;
    private static final float PACE = 0.09F;
    /** How far round each is from the one before it, so that they never all set off together. */
    private static final float SPREAD = 0.382F;
    /** How far out from the middle the earth is. */
    private static final float EARTH = 2.55F / 16.0F;
    private static final Vec3 OUT = new Vec3(0.0, 0.0, 1.0);

    private final LeafcutterAntModel model;

    public AntFarmRenderer(BlockEntityRendererProvider.Context context) {
        model = new LeafcutterAntModel(context.bakeLayer(LeafcutterAntModel.LAYER));
    }

    @Override
    public void render(AntColonyBlockEntity colony, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = colony.getBlockState();
        if (colony.getLevel() == null || !state.hasProperty(AntFarmBlock.COLONY) || !state.getValue(AntFarmBlock.COLONY)) {
            return;
        }
        float time = colony.getLevel().getGameTime() % 240_000L + partialTick;
        Direction front = state.getValue(AntFarmBlock.FACING);
        for (int side = 0; side < 2; side++) {
            pose.pushPose();
            pose.translate(0.5F, 0.0F, 0.5F);
            pose.mulPose(Axis.YP.rotationDegrees((side == 0 ? 0.0F : 180.0F) - front.toYRot()));
            for (int ant = 0; ant < ANTS; ant++) {
                renderAnt(side * ANTS + ant, time, pose, buffers, light);
            }
            pose.popPose();
        }
    }

    /** Each goes to the end of a tunnel and back again, at its own pace. */
    private void renderAnt(int ant, float time, PoseStack pose, MultiBufferSource buffers, int light) {
        float[][] way = ant % 3 == 1 ? BRANCH : TUNNEL;
        float length = 0.0F;
        for (int i = 1; i < way.length; i++) {
            length += far(way, i);
        }
        float pace = PACE * (0.75F + ant * 37 % 10 * 0.05F);
        float gone = (time * pace / (length * 2.0F) + ant * SPREAD) % 1.0F * length * 2.0F;
        boolean back = gone > length;
        float left = back ? length * 2.0F - gone : gone;
        int leg = 1;
        while (leg < way.length - 1 && left > far(way, leg)) {
            left -= far(way, leg);
            leg++;
        }
        float along = left / far(way, leg);
        float x = way[leg - 1][0] + (way[leg][0] - way[leg - 1][0]) * along;
        float y = way[leg - 1][1] + (way[leg][1] - way[leg - 1][1]) * along;
        Vec3 heading = new Vec3(way[leg][0] - way[leg - 1][0], way[leg][1] - way[leg - 1][1], 0.0).normalize().scale(back ? -1.0 : 1.0);
        pose.pushPose();
        pose.translate(x / 16.0F - 0.5F, y / 16.0F, EARTH);
        LeafcutterAntRenderer.stand(pose, OUT, heading);
        LeafcutterAntRenderer.toModel(pose, SIZE);
        model.pose(time * pace * 2.2F, time + ant * 11.0F, ant % ANTS == 4, false, false);
        model.renderToBuffer(pose, buffers.getBuffer(model.renderType(LeafcutterAntRenderer.TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    private static float far(float[][] way, int leg) {
        float x = way[leg][0] - way[leg - 1][0];
        float y = way[leg][1] - way[leg - 1][1];
        return (float) Math.sqrt(x * x + y * y);
    }
}
