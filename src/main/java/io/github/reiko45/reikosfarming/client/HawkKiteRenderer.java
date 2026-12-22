package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.shorebird.HawkKiteBlockEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Draws a Hawk Kite's kite, hovering over its stake with its string running down to it, tugging and tilting in the wind. */
public class HawkKiteRenderer implements BlockEntityRenderer<HawkKiteBlockEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("hawk_kite"), "main");
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/shorebird/hawk_kite.png");
    /** How high it flies over its block, and where on the stake the string's tied, in blocks. */
    private static final double HEIGHT = 3.4;
    private static final double KNOT = 0.86;

    private final ModelPart kite;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart tail;

    public HawkKiteRenderer(BlockEntityRendererProvider.Context context) {
        kite = context.bakeLayer(LAYER);
        rightWing = kite.getChild("body").getChild("right_wing");
        leftWing = kite.getChild("body").getChild("left_wing");
        tail = kite.getChild("body").getChild("tail");
    }

    public static LayerDefinition createKiteLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.5F, -1.0F, -6.0F, 3.0F, 2.0F, 12.0F)
                        .texOffs(48, 14).addBox(-1.5F, -1.5F, -9.0F, 3.0F, 3.0F, 3.0F)
                        .texOffs(0, 23).addBox(-0.5F, -0.2F, -10.5F, 1.0F, 1.0F, 2.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        body.addOrReplaceChild("right_wing", CubeListBuilder.create()
                        .texOffs(0, 14).addBox(-15.0F, 0.0F, 0.0F, 15.0F, 0.0F, 9.0F),
                PartPose.offset(-1.5F, 0.0F, -4.0F));
        body.addOrReplaceChild("left_wing", CubeListBuilder.create().mirror()
                        .texOffs(0, 14).addBox(0.0F, 0.0F, 0.0F, 15.0F, 0.0F, 9.0F),
                PartPose.offset(1.5F, 0.0F, -4.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(30, 0).addBox(-4.0F, 0.0F, 0.0F, 8.0F, 0.0F, 8.0F),
                PartPose.offset(0.0F, 0.0F, 5.5F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void render(HawkKiteBlockEntity block, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (block.getLevel() == null) {
            return;
        }
        BlockPos pos = block.getBlockPos();
        float age = (block.getLevel().getGameTime() % 72000L) + partialTick + (pos.asLong() % 997L) * 3.0F;
        // It leans downwind on its string, and the wind goes round.
        float wind = age * 0.004F + Mth.sin(age * 0.021F) * 0.5F;
        double out = 1.3 + Mth.sin(age * 0.033F) * 0.35;
        Vec3 at = new Vec3(0.5 + Mth.sin(wind) * out, HEIGHT + Mth.sin(age * 0.05F) * 0.25, 0.5 + Mth.cos(wind) * out);
        string(pose, buffers.getBuffer(RenderType.lines()), new Vec3(0.5, KNOT, 0.5), at);
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        // Its head's into the wind: over the stake.
        pose.mulPose(Axis.YP.rotation(wind));
        pose.mulPose(Axis.ZP.rotation(Mth.sin(age * 0.07F) * 0.22F));
        pose.mulPose(Axis.XP.rotation(0.25F + Mth.sin(age * 0.05F + 1.0F) * 0.1F));
        pose.scale(1.0F, -1.0F, -1.0F);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F));
        float flutter = Mth.sin(age * 0.6F) * 0.06F;
        rightWing.zRot = 0.16F + flutter;
        leftWing.zRot = -0.16F - flutter;
        tail.xRot = Mth.sin(age * 0.45F) * 0.12F;
        int up = LevelRenderer.getLightColor(block.getLevel(), pos.above(3));
        kite.render(pose, buffers.getBuffer(RenderType.entityCutout(TEXTURE)), up, overlay);
        pose.popPose();
    }

    /** The string, hanging in a slight curve. */
    private static void string(PoseStack pose, VertexConsumer lines, Vec3 from, Vec3 to) {
        Vec3 last = from;
        for (int i = 1; i <= 8; i++) {
            float along = i / 8.0F;
            Vec3 next = from.lerp(to, along).add(0.0, -Mth.sin(along * Mth.PI) * 0.18, 0.0);
            Vec3 way = next.subtract(last).normalize();
            for (Vec3 end : new Vec3[] {last, next}) {
                lines.addVertex(pose.last(), (float) end.x, (float) end.y, (float) end.z).setColor(225, 218, 200, 255)
                        .setNormal(pose.last(), (float) way.x, (float) way.y, (float) way.z);
            }
            last = next;
        }
    }

    @Override
    public AABB getRenderBoundingBox(HawkKiteBlockEntity block) {
        return new AABB(block.getBlockPos()).inflate(3.0, 0.0, 3.0).expandTowards(0.0, 4.5, 0.0);
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}
