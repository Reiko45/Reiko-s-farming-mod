package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.gamefish.FishCatch;
import io.github.reiko45.reikosfarming.gamefish.FishSize;
import io.github.reiko45.reikosfarming.gamefish.TrophyMountBlock;
import io.github.reiko45.reikosfarming.gamefish.TrophyMountBlockEntity;
import io.github.reiko45.reikosfarming.mixin.EntityWaterAccessor;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

/** The fish on a Trophy Mount, side on and as big as it was in the water, and what's on its brass plate. */
public class TrophyMountRenderer implements BlockEntityRenderer<TrophyMountBlockEntity> {
    /** How far the middle of the fish is off the wall, and where the plate is, from the middle of the block. */
    private static final float OUT = 0.24F;
    private static final float PLATE = -4.55F / 16.0F;
    private static final float PLATE_OUT = 2.56F / 16.0F;
    /** How wide the plate is, and how big its letters can be. */
    private static final float PLATE_WIDTH = 9.0F / 16.0F;
    private static final float LETTERS = 0.0092F;
    private static final int INK = 0xFF3A2408;

    private final EntityRenderDispatcher dispatcher;
    private final Font font;

    public TrophyMountRenderer(BlockEntityRendererProvider.Context context) {
        dispatcher = context.getEntityRenderer();
        font = context.getFont();
    }

    @Override
    public void render(TrophyMountBlockEntity mount, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        LivingEntity fish = mount.shown();
        FishCatch prize = FishCatch.of(mount.getFish());
        if (fish == null || prize == null) {
            return;
        }
        Direction facing = mount.getBlockState().getValue(TrophyMountBlock.FACING);
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        // From here on, z is out of the wall and x to the right as you look at it.
        pose.pushPose();
        pose.translate(0.0F, 0.1F - fish.getBbHeight() * 0.5F, -0.5F + OUT + 0.18F * fish.getBbWidth());
        ((EntityWaterAccessor) fish).reikosfarming$setInWater(true);
        // Its head to the left.
        float turn = 90.0F;
        fish.tickCount = 0;
        fish.setYRot(turn);
        fish.yRotO = turn;
        fish.yBodyRot = turn;
        fish.yBodyRotO = turn;
        fish.yHeadRot = turn;
        fish.yHeadRotO = turn;
        dispatcher.setRenderShadow(false);
        dispatcher.render(fish, 0.0, 0.0, 0.0, turn, 0.0F, pose, buffers, light);
        dispatcher.setRenderShadow(true);
        pose.popPose();
        line(pose, buffers, FishSize.shown(prize.weight()), 0.0F, light);
        line(pose, buffers, Component.literal(prize.angler()), -1.35F / 16.0F, light);
        pose.popPose();
    }

    private void line(PoseStack pose, MultiBufferSource buffers, Component text, float down, int light) {
        int width = Math.max(1, font.width(text));
        float size = Math.min(LETTERS, PLATE_WIDTH / width);
        pose.pushPose();
        pose.translate(0.0F, PLATE + down, -0.5F + PLATE_OUT);
        pose.scale(size, -size, size);
        font.drawInBatch(text, -width / 2.0F, -4.0F, INK, false, pose.last().pose(), buffers, Font.DisplayMode.POLYGON_OFFSET, 0, light);
        pose.popPose();
    }

    /** A pike's a good deal longer than the block it hangs on. */
    @Override
    public AABB getRenderBoundingBox(TrophyMountBlockEntity mount) {
        return new AABB(mount.getBlockPos()).inflate(1.5);
    }

    @Override
    public int getViewDistance() {
        return 48;
    }
}
