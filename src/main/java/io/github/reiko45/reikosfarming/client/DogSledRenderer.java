package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.dog.FarmDogEntity;
import io.github.reiko45.reikosfarming.petdog.DogSledEntity;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a Dog Sled, and its lines: the gangline from the foot of the brush bow up the middle of the team, and from that a tugline to the
 * harness on each dog's back and a neckline to its collar.
 */
public class DogSledRenderer extends EntityRenderer<DogSledEntity> {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/dog_sled.png");
    /** How far behind a pair of dogs their tuglines leave the gangline, in blocks. */
    private static final double TUG_BEHIND = 0.75;
    /** How high the gangline runs between the dogs. */
    private static final double GANGLINE_HEIGHT = 0.34;

    private final DogSledModel model;

    public DogSledRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new DogSledModel(context.bakeLayer(DogSledModel.LAYER));
        this.shadowRadius = 0.6F;
    }

    @Override
    public void render(DogSledEntity sled, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight) {
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        float yaw = Mth.rotLerp(partialTick, sled.yRotO, sled.getYRot());
        renderLines(sled, yaw, partialTick, pose, buffer, packedLight);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-yaw)); // +z forward, +x to its left, +y up
        pose.scale(-1.0F, -1.0F, 1.0F); // model space: -y up
        model.render(pose, buffer, packedLight, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(sled, entityYaw, partialTick, pose, buffers, packedLight);
    }

    /** Draws the lines, from the sled's middle (where the pose is): row by row of the team, from the sled forward. */
    private static void renderLines(DogSledEntity sled, float yaw, float partialTick, PoseStack pose, VertexConsumer buffer, int light) {
        List<FarmDogEntity> team = sled.team();
        Vec3 middle = sled.getPosition(partialTick);
        Vec3 at = DogSledEntity.forward(yaw).scale(DogSledModel.TIED_AHEAD).add(0.0, DogSledModel.TIED_UP, 0.0);
        // The first ones hitched lead, two by two, and an odd one leads alone: so the last two are always the pair next to the sled.
        for (int end = team.size(); end > 0; end -= 2) {
            List<FarmDogEntity> row = team.subList(Math.max(0, end - 2), end);
            Vec3 between = Vec3.ZERO;
            Vec3 forward = Vec3.ZERO;
            for (FarmDogEntity dog : row) {
                between = between.add(dog.getPosition(partialTick).subtract(middle).scale(1.0 / row.size()));
                forward = forward.add(DogSledEntity.forward(Mth.rotLerp(partialTick, dog.yBodyRotO, dog.yBodyRot)).scale(1.0 / row.size()));
            }
            Vec3 knot = between.add(forward.scale(-TUG_BEHIND)).add(0.0, GANGLINE_HEIGHT, 0.0);
            Vec3 front = between.add(forward.scale(0.3)).add(0.0, row.size() == 1 ? 0.6 : GANGLINE_HEIGHT + 0.1, 0.0);
            DogSledModel.LINE.draw(pose, buffer, light, at, knot);
            if (end > 2) {
                DogSledModel.LINE.draw(pose, buffer, light, knot, front); // on to the next pair
            }
            for (FarmDogEntity dog : row) {
                Vec3 spot = dog.getPosition(partialTick).subtract(middle);
                Vec3 ahead = DogSledEntity.forward(Mth.rotLerp(partialTick, dog.yBodyRotO, dog.yBodyRot));
                double back = dog.getBbHeight() * 0.72;
                DogSledModel.LINE.draw(pose, buffer, light, knot, spot.add(ahead.scale(-0.36)).add(0.0, back, 0.0));
                if (end > 2) {
                    DogSledModel.LINE.draw(pose, buffer, light, front, spot.add(ahead.scale(0.36)).add(0.0, back, 0.0));
                }
            }
            at = front;
        }
    }

    @Override
    public ResourceLocation getTextureLocation(DogSledEntity sled) {
        return TEXTURE;
    }
}
