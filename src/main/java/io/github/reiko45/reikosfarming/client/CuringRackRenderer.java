package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.curing.Curing;
import io.github.reiko45.reikosfarming.curing.CuringRackBlock;
import io.github.reiko45.reikosfarming.curing.CuringRackBlockEntity;
import io.github.reiko45.reikosfarming.drying.DryingRackBlockEntity;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Draws what hangs on a Curing Rack's four hooks: a ham or a sausage as a solid piece of meat ({@code
 * reikosfarming:block/curing/<item>}, hanging from its twine), raw while it cures and cured when it's done. Anything else a data
 * pack hangs there is drawn as its item, hanging like a bunch on a Drying Hook.
 */
public class CuringRackRenderer implements BlockEntityRenderer<CuringRackBlockEntity> {
    /** The hanging model of each piece of meat, by the item's id. */
    public static final Map<ResourceLocation, ModelResourceLocation> MODELS = new LinkedHashMap<>();

    static {
        for (var item : Curing.HANGING) {
            MODELS.put(item.getId(), ModelResourceLocation.standalone(ReikosFarming.id("block/curing/" + item.getId().getPath())));
        }
    }

    /** Where the hooks are, in sixteenths, the rails running along x: two on each rail. */
    private static final float[] HOOK_X = {4.0F, 12.0F, 4.0F, 12.0F};
    private static final float[] HOOK_Z = {4.0F, 4.0F, 12.0F, 12.0F};
    private static final float ITEM_SCALE = 0.4375F;
    /** The middle of an item drawn flat: its top at the hook (y 12), the rest hanging below. */
    private static final float ITEM_Y = 12.0F / 16.0F - ITEM_SCALE / 2.0F;

    private final ItemRenderer itemRenderer;

    public CuringRackRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(CuringRackBlockEntity rack, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        if (rack.getLevel() == null) {
            return;
        }
        BlockState state = rack.getBlockState();
        boolean alongZ = state.hasProperty(CuringRackBlock.AXIS) && state.getValue(CuringRackBlock.AXIS) == Direction.Axis.Z;
        pose.pushPose();
        if (alongZ) {
            // Turned like the block model, a quarter turn clockwise.
            pose.translate(0.5F, 0.0F, 0.5F);
            pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
            pose.translate(-0.5F, 0.0F, -0.5F);
        }
        int seed = (int) rack.getBlockPos().asLong();
        for (int slot = 0; slot < DryingRackBlockEntity.SLOTS; slot++) {
            ItemStack stack = rack.items().get(slot);
            if (stack.isEmpty()) {
                continue;
            }
            pose.pushPose();
            pose.translate((HOOK_X[slot] - 8.0F) / 16.0F, 0.0F, (HOOK_Z[slot] - 8.0F) / 16.0F);
            ModelResourceLocation location = MODELS.get(BuiltInRegistries.ITEM.getKey(stack.getItem()));
            if (location != null) {
                BakedModel model = Minecraft.getInstance().getModelManager().getModel(location);
                Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(pose.last(),
                        buffers.getBuffer(Sheets.cutoutBlockSheet()), null, model, 1.0F, 1.0F, 1.0F, packedLight, packedOverlay);
            } else {
                pose.translate(0.5F, ITEM_Y, 0.5F);
                pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
                pose.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
                itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, pose, buffers,
                        rack.getLevel(), seed + slot);
            }
            pose.popPose();
        }
        pose.popPose();
    }
}
