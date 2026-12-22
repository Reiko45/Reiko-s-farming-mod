package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.deepsea.DeepSea;
import io.github.reiko45.reikosfarming.deepsea.LobsterEntity;
import io.github.reiko45.reikosfarming.deepsea.LobsterItem;
import io.github.reiko45.reikosfarming.deepsea.LobsterPotBlock;
import io.github.reiko45.reikosfarming.deepsea.LobsterPotBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Draws what's in a Lobster Pot: live lobsters, in their own colours, sitting about in it with their feelers going, and whatever else has walked in. */
public class LobsterPotRenderer implements BlockEntityRenderer<LobsterPotBlockEntity> {
    /** Small enough for two to sit side by side. */
    private static final float SIZE = 0.2F;
    /** Where the first few sit: across, up, along, and which way they face. */
    private static final float[][] PLACES = {{-0.2F, 0.07F, 0.03F, 24.0F}, {0.2F, 0.07F, -0.03F, 196.0F}, {-0.12F, 0.24F, -0.06F, 160.0F}, {0.16F, 0.24F, 0.05F, 340.0F}};

    private final LobsterModel model;
    private final ItemRenderer items;

    public LobsterPotRenderer(BlockEntityRendererProvider.Context context) {
        model = new LobsterModel(context.bakeLayer(LobsterModel.LAYER));
        items = context.getItemRenderer();
    }

    @Override
    public void render(LobsterPotBlockEntity pot, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = pot.getBlockState();
        if (pot.getLevel() == null || !(state.getBlock() instanceof LobsterPotBlock)) {
            return;
        }
        float age = (pot.getLevel().getGameTime() % 72000L) + partialTick + Math.floorMod(pot.getBlockPos().asLong() * 31L, 997);
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-state.getValue(LobsterPotBlock.FACING).toYRot()));
        int place = 0;
        for (ItemStack stack : pot.catches()) {
            for (int one = 0; one < stack.getCount() && place < PLACES.length; one++, place++) {
                draw(stack, PLACES[place], age + place * 37.0F, pose, buffers, light);
            }
        }
        pose.popPose();
    }

    private void draw(ItemStack stack, float[] at, float age, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(at[0], at[1], at[2]);
        pose.mulPose(Axis.YP.rotationDegrees(at[3]));
        if (stack.is(DeepSea.LOBSTER_ITEM.get())) {
            LobsterEntity.Variant variant = LobsterItem.variant(stack);
            pose.scale(SIZE, -SIZE, -SIZE);
            pose.translate(0.0F, -1.5F, 0.0F);
            model.poseInPot(variant, LobsterItem.isBerried(stack), age);
            model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(ReikosFarming.id("textures/entity/lobster/" + variant.getSerializedName() + ".png"))), light,
                    OverlayTexture.NO_OVERLAY, -1);
        } else {
            pose.translate(0.0F, 0.02F, 0.0F);
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            pose.scale(0.36F, 0.36F, 0.36F);
            items.renderStatic(stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, null, 0);
        }
        pose.popPose();
    }
}
