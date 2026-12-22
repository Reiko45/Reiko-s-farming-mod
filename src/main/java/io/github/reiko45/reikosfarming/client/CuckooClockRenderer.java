package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.woodland.CuckooClockBlock;
import io.github.reiko45.reikosfarming.woodland.CuckooClockBlockEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** What moves in a Cuckoo Clock: its hands, its pendulum, and on the hour the shutters and the cuckoo. */
public class CuckooClockRenderer implements BlockEntityRenderer<CuckooClockBlockEntity> {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/cuckoo_clock/clock.png");
    /** How far in the cuckoo waits, and how far it comes from there, in pixels. */
    private static final float IN = 2.6F;
    private static final float WAY = 5.2F;

    private final ModelPart clock;
    private final ModelPart bird;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart rightShutter;
    private final ModelPart leftShutter;
    private final ModelPart hour;
    private final ModelPart minute;
    private final ModelPart pendulum;

    public CuckooClockRenderer(BlockEntityRendererProvider.Context context) {
        this.clock = context.bakeLayer(WoodPetLayers.CUCKOO_CLOCK);
        this.bird = clock.getChild("bird");
        this.head = bird.getChild("head");
        this.jaw = head.getChild("jaw");
        this.rightWing = bird.getChild("right_wing");
        this.leftWing = bird.getChild("left_wing");
        this.rightShutter = clock.getChild("right_shutter");
        this.leftShutter = clock.getChild("left_shutter");
        this.hour = clock.getChild("hour_hand");
        this.minute = clock.getChild("minute_hand");
        this.pendulum = clock.getChild("pendulum");
    }

    @Override
    public void render(CuckooClockBlockEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (entity.getLevel() == null) {
            return;
        }
        clock.getAllParts().forEach(ModelPart::resetPose);
        long day = entity.getLevel().getDayTime() % 24000L;
        // The day starts at six.
        hour.zRot = (day / 1000.0F + 6.0F) % 12.0F / 12.0F * Mth.TWO_PI;
        minute.zRot = day % 1000L / 1000.0F * Mth.TWO_PI;
        pendulum.zRot = Mth.sin((entity.getLevel().getGameTime() % 40L + partialTick) * Mth.PI / 20.0F) * 0.3F;
        float reach = entity.reach(partialTick);
        float bow = entity.bow(partialTick);
        rightShutter.yRot = -2.2F * reach;
        leftShutter.yRot = 2.2F * reach;
        bird.visible = reach > 0.05F;
        bird.z += IN - WAY * reach;
        head.xRot = 0.5F * bow;
        jaw.xRot = 0.5F * bow;
        rightWing.zRot = 0.7F * bow;
        leftWing.zRot = -0.7F * bow;
        bird.xRot = 0.14F * bow;
        pose.pushPose();
        pose.translate(0.5F, 1.5F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - entity.getBlockState().getValue(CuckooClockBlock.FACING).toYRot()));
        pose.scale(-1.0F, -1.0F, 1.0F);
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        clock.render(pose, buffer, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
