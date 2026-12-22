package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.critter.KeptAnimal;
import io.github.reiko45.reikosfarming.smallpet.HamsterCageBlock;
import io.github.reiko45.reikosfarming.smallpet.HamsterCageBlockEntity;
import io.github.reiko45.reikosfarming.smallpet.HamsterEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** The wheel in a Hamster Cage, and the hamster: running in it, asleep in a corner, or up at the bars to see who's there. */
public class HamsterCageRenderer implements BlockEntityRenderer<HamsterCageBlockEntity> {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/hamster_wheel/wheel.png");
    /** Where the middle of the wheel is, in pixels, in a cage that faces north, and how far below it the hamster's feet are. */
    private static final float X = 5.9F;
    private static final float Y = 7.6F;
    private static final float Z = 9.3F;
    private static final float DOWN = 4.1F;
    private static final float FLOOR = 2.7F;
    /** How big it's drawn beside one that's out. */
    private static final float SIZE = 0.78F;

    private final ModelPart wheel;
    private final EntityRenderDispatcher dispatcher;

    public HamsterCageRenderer(BlockEntityRendererProvider.Context context) {
        this.wheel = context.bakeLayer(WoodPetLayers.HAMSTER_WHEEL).getChild("wheel");
        this.dispatcher = context.getEntityRenderer();
    }

    @Override
    public void render(HamsterCageBlockEntity cage, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - cage.getBlockState().getValue(HamsterCageBlock.FACING).toYRot()));
        pose.translate(-0.5F, 0.0F, -0.5F);
        pose.pushPose();
        pose.translate(X / 16.0F, Y / 16.0F, Z / 16.0F);
        pose.scale(-1.0F, -1.0F, 1.0F);
        wheel.zRot = -cage.turned(partialTick);
        wheel.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        HamsterEntity hamster = cage.shown();
        if (hamster != null && cage.getLevel() != null) {
            float turn;
            if (cage.isRunning()) {
                // A little up the side of it, as it never quite keeps pace.
                float lean = Mth.sin(hamster.tickCount * 0.11F) * 0.09F;
                pose.translate((X + 0.9F) / 16.0F, (Y - DOWN + 0.15F) / 16.0F, (Z - 0.2F) / 16.0F);
                pose.mulPose(Axis.ZP.rotation(0.16F + lean));
                turn = -90.0F;
            } else if (KeptAnimal.isNight(cage.getLevel())) {
                pose.translate(8.2F / 16.0F, FLOOR / 16.0F, 4.4F / 16.0F);
                turn = 165.0F;
            } else {
                pose.translate(6.6F / 16.0F, FLOOR / 16.0F, 4.6F / 16.0F);
                turn = -110.0F;
            }
            pose.scale(SIZE, SIZE, SIZE);
            KeptAnimal.face(hamster, turn, 0.0F, 0.0F);
            dispatcher.setRenderShadow(false);
            dispatcher.render(hamster, 0.0, 0.0, 0.0, turn, partialTick, pose, buffers, light);
            dispatcher.setRenderShadow(true);
        }
        pose.popPose();
    }
}
