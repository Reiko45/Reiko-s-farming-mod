package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.river.EelTankBlock;
import io.github.reiko45.reikosfarming.river.EelTankBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

/** Draws the electric eel in an Eel Tank, swimming round and round in it: briskly as long as it's fed, and hardly at all when it's flat. */
public class EelTankRenderer implements BlockEntityRenderer<EelTankBlockEntity> {
    private static final RenderType TEXTURE = RenderType.entityCutoutNoCull(ReikosFarming.id("textures/entity/electric_eel/eel.png"));
    /** Small enough to go round in there without touching the glass. */
    private static final float SIZE = 0.4F;

    private final ElectricEelModel model;

    public EelTankRenderer(BlockEntityRendererProvider.Context context) {
        model = new ElectricEelModel(context.bakeLayer(ElectricEelModel.LAYER));
    }

    @Override
    public void render(EelTankBlockEntity tank, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (tank.getLevel() == null || !tank.getBlockState().hasProperty(EelTankBlock.EEL) || !tank.getBlockState().getValue(EelTankBlock.EEL)) {
            return;
        }
        BlockPos pos = tank.getBlockPos();
        boolean charged = tank.getBlockState().getValue(EelTankBlock.CHARGED);
        float age = ((tank.getLevel().getGameTime() % 72000L) + partialTick + Math.floorMod(pos.asLong() * 31L, 997) * 3.0F) * (charged ? 1.0F : 0.3F);
        pose.pushPose();
        pose.translate(0.5F, 0.45F + Mth.sin(age * 0.03F) * 0.05F, 0.5F);
        pose.mulPose(Axis.XP.rotationDegrees(Mth.sin(age * 0.021F) * 7.0F));
        pose.scale(SIZE, -SIZE, -SIZE);
        // The model's middle is this far down in it.
        pose.translate(0.0F, -14.5F / 16.0F, 0.0F);
        model.poseInTank(age);
        model.renderToBuffer(pose, buffers.getBuffer(TEXTURE), light, OverlayTexture.NO_OVERLAY, -1);
        pose.popPose();
    }
}
