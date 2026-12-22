package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.reef.JellyfishEntity;
import io.github.reiko45.reikosfarming.reef.JellyfishLampBlock;
import io.github.reiko45.reikosfarming.reef.JellyfishLampBlockEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

/** Draws the jellyfish in a Jellyfish Lamp, drifting up and down in the glass and shining. */
public class JellyfishLampRenderer implements BlockEntityRenderer<JellyfishLampBlockEntity> {
    /** Small enough for the longest of them to turn round in there. */
    private static final float SIZE = 0.38F;
    /** How long its tentacles may be (see {@link JellyfishModel#pose}): a lion's mane's would hang out of the bottom. */
    private static final float LONGEST = 0.5F;
    /** How long it is from one beat of its bell to the next, in ticks. */
    private static final float BEAT = 46.0F;

    private final JellyfishModel model;

    public JellyfishLampRenderer(BlockEntityRendererProvider.Context context) {
        model = new JellyfishModel(context.bakeLayer(JellyfishModel.LAYER));
    }

    @Override
    public void render(JellyfishLampBlockEntity lamp, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        JellyfishEntity.Kind kind = lamp.getBlockState().getValue(JellyfishLampBlock.GUEST).kind();
        if (kind == null || lamp.getLevel() == null) {
            return;
        }
        BlockPos pos = lamp.getBlockPos();
        float age = (lamp.getLevel().getGameTime() % 72000L) + partialTick + Math.floorMod(pos.asLong() * 31L, 997) * 3.0F;
        float beat = Math.min(1.0F, age % BEAT / JellyfishEntity.PULSE_TIME);
        pose.pushPose();
        // The rim of its bell is a bit over the middle of the glass.
        pose.translate(0.5F, 0.53F + Mth.sin(age * 0.018F) * 0.025F, 0.5F);
        pose.scale(SIZE, -SIZE, -SIZE);
        pose.translate(0.0F, -10.0F / 16.0F, 0.0F);
        model.pose(kind, beat, age, LONGEST);
        model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(ReikosFarming.id("textures/entity/jellyfish/" + kind.getSerializedName() + ".png"))),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
        pose.popPose();
    }
}
