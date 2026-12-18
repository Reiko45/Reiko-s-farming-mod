package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.guinea.GuineaFowlEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Draws a guinea fowl in its colour (or, of a breed, in its breed's: a Vulturine with no casque, a Crested with a black tuft for
 * one), at 0.8 size. Keets are half that, striped brown, whatever colour they'll grow into. One roosting on a fence or a wall
 * sits on its rail.
 */
public class GuineaFowlRenderer extends MobRenderer<GuineaFowlEntity, GuineaFowlModel> {
    private static final Map<GuineaFowlEntity.Variant, ResourceLocation> PLUMAGES = new EnumMap<>(GuineaFowlEntity.Variant.class);
    private static final ResourceLocation KEET = ReikosFarming.id("textures/entity/guinea_fowl/keet.png");
    private static final float SCALE = 0.8F;

    static {
        for (GuineaFowlEntity.Variant variant : GuineaFowlEntity.Variant.values()) {
            PLUMAGES.put(variant, ReikosFarming.id("textures/entity/guinea_fowl/" + variant.getSerializedName() + ".png"));
        }
    }

    public GuineaFowlRenderer(EntityRendererProvider.Context context) {
        super(context, new GuineaFowlModel(context.bakeLayer(GuineaFowlModel.LAYER)), 0.3F);
    }

    @Override
    public ResourceLocation getTextureLocation(GuineaFowlEntity guinea) {
        if (guinea.isBaby()) {
            return KEET;
        }
        ResourceLocation breed = BreedTextures.skin(guinea);
        return breed != null ? breed : PLUMAGES.get(guinea.getVariant());
    }

    @Override
    protected void scale(GuineaFowlEntity guinea, PoseStack pose, float partialTick) {
        float scale = guinea.isBaby() ? SCALE * 0.5F : SCALE;
        pose.scale(scale, scale, scale);
    }

    /** How far its wings are raised: they beat while it's in the air, as a hen's do. */
    @Override
    protected float getBob(GuineaFowlEntity guinea, float partialTick) {
        float flap = Mth.lerp(partialTick, guinea.oFlap, guinea.flap);
        float flapSpeed = Mth.lerp(partialTick, guinea.oFlapSpeed, guinea.flapSpeed);
        return (Mth.sin(flap) + 1.0F) * flapSpeed;
    }

    @Override
    public void render(GuineaFowlEntity guinea, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = guinea.isBaby() ? 0.15F : 0.3F;
        double drop = perchDrop(guinea);
        if (drop <= 0.0) {
            super.render(guinea, entityYaw, partialTick, pose, buffers, light);
            return;
        }
        // Sat on a fence or a wall: drawn on its top rail, not on the taller edge it stands on (where it would seem to hover).
        pose.pushPose();
        pose.translate(0.0, -drop, 0.0);
        super.render(guinea, entityYaw, partialTick, pose, buffers, light);
        pose.popPose();
    }

    /**
     * How far below where it stands to draw a guinea fowl standing on a block whose top is drawn lower than it stops you: a
     * fence, a wall or a fence gate, half a block taller to stand on than it looks. 0 anywhere else. Peafowl on a fence too.
     */
    static double perchDrop(Entity guinea) {
        Level level = guinea.level();
        BlockPos below = BlockPos.containing(guinea.getX(), guinea.getY() - 0.6, guinea.getZ());
        BlockState state = level.getBlockState(below);
        if (!state.is(BlockTags.FENCES) && !state.is(BlockTags.WALLS) && !state.is(BlockTags.FENCE_GATES)) {
            return 0.0;
        }
        VoxelShape collision = state.getCollisionShape(level, below);
        VoxelShape outline = state.getShape(level, below);
        if (collision.isEmpty() || outline.isEmpty()) {
            return 0.0;
        }
        double top = below.getY() + collision.max(Direction.Axis.Y);
        if (Math.abs(guinea.getY() - top) > 0.05) {
            return 0.0; // not standing on it
        }
        return Math.max(0.0, collision.max(Direction.Axis.Y) - outline.max(Direction.Axis.Y));
    }
}
