package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.deepsea.DeepSea;
import io.github.reiko45.reikosfarming.deepsea.LobsterBuoyBlock;
import io.github.reiko45.reikosfarming.deepsea.LobsterBuoyBlockEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

/** Draws a Lobster Pot's buoy: a float with a stick, a flag and a bell, bobbing on the water, and the rope that goes down to the pot. */
public class LobsterBuoyRenderer implements BlockEntityRenderer<LobsterBuoyBlockEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("lobster_buoy"), "main");
    private static final RenderType PLAIN = RenderType.entityCutout(ReikosFarming.id("textures/entity/lobster_buoy/plain.png"));
    /** The bands that are painted in its owner's colour. */
    private static final RenderType BANDS = RenderType.entityCutout(ReikosFarming.id("textures/entity/lobster_buoy/bands.png"));
    /** How high the water stands in its block, and how high the top of the pot does. */
    private static final float WATER = 0.875F;
    private static final float POT = 0.6F;
    /** Half as thick as the rope is, in blocks. */
    private static final float ROPE = 0.028F;
    /** How far the rope gives with the water, in blocks. */
    private static final float GIVE = 0.12F;

    private final ModelPart root;
    private final ModelPart buoy;
    private final ModelPart flag;
    private final ModelPart bell;

    public LobsterBuoyRenderer(BlockEntityRendererProvider.Context context) {
        root = context.bakeLayer(LAYER);
        buoy = root.getChild("buoy");
        flag = buoy.getChild("flag");
        bell = buoy.getChild("bell");
    }

    public static LayerDefinition createBuoyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition buoy = parts.addOrReplaceChild("buoy", CubeListBuilder.create()
                        .texOffs(0, 14).addBox(-3.0F, -5.75F, -3.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(0.0F, -0.25F, 0.0F))
                        .texOffs(8, 0).addBox(-3.5F, -2.0F, -3.5F, 7.0F, 4.0F, 7.0F)
                        .texOffs(24, 14).addBox(-3.0F, 1.75F, -3.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(0.0F, -0.25F, 0.0F))
                        .texOffs(0, 0).addBox(-1.0F, -17.5F, -1.0F, 2.0F, 12.0F, 2.0F, new CubeDeformation(-0.3F, 0.0F, -0.3F))
                        .texOffs(50, 0).addBox(-1.0F, 5.5F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F)),
                PartPose.offset(0.0F, 18.0F, 0.0F));
        buoy.addOrReplaceChild("flag", CubeListBuilder.create()
                        .texOffs(36, 0).addBox(-0.5F, -0.25F, 0.0F, 1.0F, 5.0F, 6.0F, new CubeDeformation(-0.15F, -0.25F, 0.0F)),
                PartPose.offset(0.0F, -16.8F, 0.6F));
        buoy.addOrReplaceChild("bell", CubeListBuilder.create()
                        .texOffs(50, 5).addBox(-1.0F, 0.0F, -2.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.4F, 0.0F))
                        .texOffs(58, 0).addBox(-0.5F, -0.4F, -1.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.1F, 0.0F, -0.1F)),
                PartPose.offset(0.0F, -10.2F, -0.9F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void render(LobsterBuoyBlockEntity block, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = block.getBlockState();
        if (block.getLevel() == null || !state.is(DeepSea.LOBSTER_BUOY.get())) {
            return;
        }
        BlockPos pos = block.getBlockPos();
        float rough = 1.0F + block.getLevel().getRainLevel(partialTick);
        float age = (block.getLevel().getGameTime() % 72000L) + partialTick + Math.floorMod(pos.asLong() * 31L, 997) * 3.0F;
        float bob = WATER + Mth.sin(age * 0.07F) * 0.05F * rough;
        root.getAllParts().forEach(ModelPart::resetPose);
        buoy.xRot = Mth.sin(age * 0.053F) * 0.09F * rough;
        buoy.zRot = Mth.sin(age * 0.041F + 1.0F) * 0.09F * rough;
        flag.yRot = Mth.sin(age * 0.19F) * 0.22F * rough;
        bell.xRot = Mth.sin(age * 0.11F) * 0.2F * rough;
        bell.zRot = Mth.sin(age * 0.13F) * 0.2F * rough;
        pose.pushPose();
        pose.translate(0.5F, bob, 0.5F);
        pose.mulPose(Axis.YP.rotation(Math.floorMod(pos.asLong() * 17L, 628) / 100.0F + Mth.sin(age * 0.013F) * 0.4F));
        pose.scale(1.0F, -1.0F, -1.0F);
        // It floats up to its middle.
        pose.translate(0.0F, -18.0F / 16.0F, 0.0F);
        root.render(pose, buffers.getBuffer(PLAIN), light, overlay);
        root.render(pose, buffers.getBuffer(BANDS), light, overlay, state.getValue(LobsterBuoyBlock.COLOUR).getTextureDiffuseColor());
        pose.popPose();
        if (block.rope() > 0) {
            rope(block, block.rope(), bob - 0.5F, age, pose, buffers);
        }
    }

    /** From {@code top} down to the pot {@code depth} blocks below, a block at a time, swaying in the middle. */
    private static void rope(LobsterBuoyBlockEntity block, int depth, float top, float age, PoseStack pose, MultiBufferSource buffers) {
        float bottom = POT - depth;
        int pieces = Math.max(2, depth * 2);
        VertexConsumer buffer = buffers.getBuffer(RenderType.leash());
        Matrix4f matrix = pose.last().pose();
        // Two strips, crossed: it reads as a round rope from any side.
        for (int strip = 0; strip < 2; strip++) {
            float across = strip == 0 ? ROPE : 0.0F;
            float along = strip == 0 ? 0.0F : ROPE;
            for (int piece = 0; piece <= pieces; piece++) {
                float at = (float) (strip == 0 ? piece : pieces - piece) / pieces;
                float y = Mth.lerp(at, top, bottom);
                float give = GIVE * Mth.sin(at * Mth.PI) * Math.min(1.0F, depth / 6.0F);
                float x = 0.5F + Mth.sin(age * 0.03F + at * 5.0F) * give;
                float z = 0.5F + Mth.sin(age * 0.025F + at * 4.0F + 2.0F) * give;
                int light = LevelRenderer.getLightColor(block.getLevel(), block.getBlockPos().offset(0, Mth.floor(y), 0));
                float shade = piece % 2 == 0 ? 1.0F : 0.78F;
                buffer.addVertex(matrix, x - across, y, z - along).setColor(0.70F * shade, 0.58F * shade, 0.36F * shade, 1.0F).setLight(light);
                buffer.addVertex(matrix, x + across, y, z + along).setColor(0.70F * shade, 0.58F * shade, 0.36F * shade, 1.0F).setLight(light);
            }
        }
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    @Override
    public AABB getRenderBoundingBox(LobsterBuoyBlockEntity block) {
        return new AABB(block.getBlockPos()).inflate(0.5, 1.0, 0.5).expandTowards(0.0, -block.rope(), 0.0);
    }
}
