package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.tractor.BaleWrapperEntity;
import io.github.reiko45.reikosfarming.tractor.BaleWrapping;
import io.github.reiko45.reikosfarming.tractor.WrapColor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Draws a Bale Wrapper beside its tractor: its satellite arm swinging round while it wraps, its roll of film in the film's colour,
 * and the bale on its table, hay until the arm has been round it a while and wrapped from then on.
 */
public class BaleWrapperRenderer extends EntityRenderer<BaleWrapperEntity> {
    /** How big the bale on the table is drawn, in blocks. */
    private static final float BALE_SCALE = 0.8F;

    private final BaleWrapperModel model;
    private final ResourceLocation texture = ReikosFarming.id("textures/entity/bale_wrapper.png");

    public BaleWrapperRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new BaleWrapperModel(context.bakeLayer(BaleWrapperModel.LAYER));
        this.shadowRadius = 1.0F;
    }

    @Override
    public void render(BaleWrapperEntity wrapper, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
            int packedLight) {
        poseStack.pushPose();
        AttachmentRenderer.turnToModel(wrapper, entityYaw, partialTick, poseStack);
        model.setupAnim(wrapper.lift(partialTick), wrapper.spin(partialTick), false);
        model.pose(wrapper.armAngle(partialTick), wrapper.spin(partialTick));
        WrapColor film = wrapper.film();
        model.render(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), packedLight, OverlayTexture.NO_OVERLAY,
                film == null ? -1 : film.rgb());
        BaleWrapperEntity.Table table = wrapper.table();
        if (table != BaleWrapperEntity.Table.EMPTY) {
            BlockState bale = wrapper.looksWrapped() ? BaleWrapping.wrapped(wrapper.table() == BaleWrapperEntity.Table.WRAPPED
                    ? wrapper.tableWrap() : film == null ? WrapColor.WHITE : film) : Blocks.HAY_BLOCK.defaultBlockState();
            poseStack.pushPose();
            model.frame().translateAndRotate(poseStack);
            poseStack.translate(BaleWrapperModel.TABLE_X / 16.0F, BaleWrapperModel.TABLE_Y / 16.0F, BaleWrapperModel.TABLE_Z / 16.0F);
            poseStack.scale(-1.0F, -1.0F, 1.0F); // back from model space, with -y up, to the world's
            poseStack.translate(-BALE_SCALE / 2.0F, 0.0F, -BALE_SCALE / 2.0F);
            poseStack.scale(BALE_SCALE, BALE_SCALE, BALE_SCALE);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(bale, poseStack, buffers, packedLight, OverlayTexture.NO_OVERLAY,
                    ModelData.EMPTY, null);
            poseStack.popPose();
        }
        poseStack.popPose();
        super.render(wrapper, entityYaw, partialTick, poseStack, buffers, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(BaleWrapperEntity wrapper) {
        return texture;
    }
}
