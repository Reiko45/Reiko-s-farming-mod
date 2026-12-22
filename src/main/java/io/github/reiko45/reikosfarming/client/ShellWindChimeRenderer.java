package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.reef.ShellWindChimeBlockEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

/** Draws a Shell Wind Chime: two driftwood sticks crossed, and five strings of shells that swing as hard as the wind blows. */
public class ShellWindChimeRenderer implements BlockEntityRenderer<ShellWindChimeBlockEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("shell_wind_chime"), "main");
    private static final RenderType TEXTURE = RenderType.entityCutout(ReikosFarming.id("textures/entity/shell_wind_chime.png"));
    private static final int STRINGS = 5;

    private final ModelPart chime;
    private final ModelPart[] strings = new ModelPart[STRINGS];

    public ShellWindChimeRenderer(BlockEntityRendererProvider.Context context) {
        chime = context.bakeLayer(LAYER);
        for (int string = 0; string < STRINGS; string++) {
            strings[string] = chime.getChild("string_" + string);
        }
    }

    public static LayerDefinition createChimeLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        parts.addOrReplaceChild("hanger", CubeListBuilder.create()
                        .texOffs(32, 15).addBox(-6.5F, 9.1F, -1.0F, 13.0F, 2.0F, 2.0F, new CubeDeformation(-0.3F))
                        .texOffs(0, 0).addBox(-1.0F, 9.5F, -6.5F, 2.0F, 2.0F, 13.0F, new CubeDeformation(-0.4F, -0.4F, -0.3F))
                        .texOffs(24, 15).addBox(-1.0F, 8.7F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.1F, -0.3F, -0.1F))
                        .texOffs(58, 24).addBox(-0.5F, 7.5F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.1F, -0.4F, -0.1F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        parts.addOrReplaceChild("string_0", CubeListBuilder.create()
                        .texOffs(30, 0).addBox(-0.5F, -0.2F, -0.5F, 1.0F, 12.0F, 1.0F, new CubeDeformation(-0.35F, -0.2F, -0.35F))
                        .texOffs(58, 28).addBox(-0.5F, 1.6F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F, -0.4F, 0.0F))
                        .texOffs(0, 20).addBox(-1.0F, 2.8F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F, -0.3F, -0.1F))
                        .texOffs(50, 0).addBox(-1.5F, 4.15F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.3F, -0.25F, -0.3F))
                        .texOffs(8, 20).addBox(-1.0F, 6.2F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.4F))
                        .texOffs(30, 13).addBox(-1.0F, 8.7F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.4F, -0.1F, -0.2F))
                        .texOffs(10, 28).addBox(-1.5F, 9.05F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F, -0.45F, -0.15F))
                        .texOffs(8, 24).addBox(-2.0F, 10.25F, -0.5F, 4.0F, 2.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.05F)),
                PartPose.offset(0.0F, 10.4F, 0.0F));
        parts.addOrReplaceChild("string_1", CubeListBuilder.create()
                        .texOffs(38, 0).addBox(-0.5F, -0.3F, -0.5F, 1.0F, 10.0F, 1.0F, new CubeDeformation(-0.35F, -0.3F, -0.35F))
                        .texOffs(36, 13).addBox(-1.0F, 1.1F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.4F, -0.1F, -0.2F))
                        .texOffs(18, 28).addBox(-1.5F, 1.45F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F, -0.45F, -0.15F))
                        .texOffs(18, 24).addBox(-2.0F, 2.65F, -0.5F, 4.0F, 2.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.05F))
                        .texOffs(16, 20).addBox(-1.0F, 4.5F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.4F))
                        .texOffs(0, 31).addBox(-0.5F, 5.8F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F, -0.4F, 0.0F))
                        .texOffs(24, 20).addBox(-1.0F, 7.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F, -0.3F, -0.1F))
                        .texOffs(50, 5).addBox(-1.5F, 8.35F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.3F, -0.25F, -0.3F)),
                PartPose.offsetAndRotation(-5.0F, 10.4F, 0.0F, 0.0F, 0.6F, 0.0F));
        parts.addOrReplaceChild("string_2", CubeListBuilder.create()
                        .texOffs(34, 0).addBox(-0.5F, -0.4F, -0.5F, 1.0F, 11.0F, 1.0F, new CubeDeformation(-0.35F, -0.4F, -0.35F))
                        .texOffs(4, 31).addBox(-0.5F, 1.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F, -0.4F, 0.0F))
                        .texOffs(32, 20).addBox(-1.0F, 2.2F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F, -0.3F, -0.1F))
                        .texOffs(0, 15).addBox(-1.5F, 3.55F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.3F, -0.25F, -0.3F))
                        .texOffs(40, 20).addBox(-1.0F, 5.4F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.4F))
                        .texOffs(42, 13).addBox(-1.0F, 7.3F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.4F, -0.1F, -0.2F))
                        .texOffs(26, 28).addBox(-1.5F, 7.65F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F, -0.45F, -0.15F))
                        .texOffs(28, 24).addBox(-2.0F, 8.85F, -0.5F, 4.0F, 2.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.05F)),
                PartPose.offsetAndRotation(5.0F, 10.4F, 0.0F, 0.0F, 1.2F, 0.0F));
        parts.addOrReplaceChild("string_3", CubeListBuilder.create()
                        .texOffs(42, 0).addBox(-0.5F, -0.1F, -0.5F, 1.0F, 10.0F, 1.0F, new CubeDeformation(-0.35F, -0.1F, -0.35F))
                        .texOffs(48, 13).addBox(-1.0F, 1.4F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.4F, -0.1F, -0.2F))
                        .texOffs(34, 28).addBox(-1.5F, 1.75F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F, -0.45F, -0.15F))
                        .texOffs(38, 24).addBox(-2.0F, 2.95F, -0.5F, 4.0F, 2.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.05F))
                        .texOffs(48, 20).addBox(-1.0F, 4.8F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.4F))
                        .texOffs(54, 13).addBox(-1.0F, 6.9F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.4F, -0.1F, -0.2F))
                        .texOffs(42, 28).addBox(-1.5F, 7.25F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F, -0.45F, -0.15F))
                        .texOffs(48, 24).addBox(-2.0F, 8.45F, -0.5F, 4.0F, 2.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.05F)),
                PartPose.offsetAndRotation(0.0F, 10.9F, -5.0F, 0.0F, 1.8F, 0.0F));
        parts.addOrReplaceChild("string_4", CubeListBuilder.create()
                        .texOffs(46, 0).addBox(-0.5F, -0.1F, -0.5F, 1.0F, 9.0F, 1.0F, new CubeDeformation(-0.35F, -0.1F, -0.35F))
                        .texOffs(12, 31).addBox(-1.0F, 0.9F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.4F, -0.1F, -0.2F))
                        .texOffs(50, 28).addBox(-1.5F, 1.25F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F, -0.45F, -0.15F))
                        .texOffs(0, 28).addBox(-2.0F, 2.45F, -0.5F, 4.0F, 2.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.05F))
                        .texOffs(56, 20).addBox(-1.0F, 4.2F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.4F))
                        .texOffs(8, 31).addBox(-0.5F, 5.2F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F, -0.4F, 0.0F))
                        .texOffs(0, 24).addBox(-1.0F, 6.4F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F, -0.3F, -0.1F))
                        .texOffs(12, 15).addBox(-1.5F, 7.75F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.3F, -0.25F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 10.9F, 5.0F, 0.0F, 2.4F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void render(ShellWindChimeBlockEntity block, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (block.getLevel() == null) {
            return;
        }
        BlockPos pos = block.getBlockPos();
        float age = (block.getLevel().getGameTime() % 72000L) + partialTick + Math.floorMod(pos.asLong() * 31L, 997) * 3.0F;
        float swing = block.getSwing(partialTick);
        chime.getAllParts().forEach(ModelPart::resetPose);
        for (int string = 0; string < STRINGS; string++) {
            // Each to its own time, so that they knock together.
            float pace = 0.16F + 0.021F * string;
            strings[string].xRot = Mth.sin(age * pace + string * 1.7F) * 0.32F * swing;
            strings[string].zRot = Mth.cos(age * pace * 0.83F + string * 2.3F) * 0.32F * swing;
            strings[string].yRot += Mth.sin(age * 0.05F + string) * 0.6F * swing;
        }
        pose.pushPose();
        pose.translate(0.5F, 1.5F, 0.5F);
        pose.scale(1.0F, -1.0F, -1.0F);
        pose.mulPose(Axis.YP.rotation(Mth.sin(age * 0.02F) * 0.25F * swing));
        chime.render(pose, buffers.getBuffer(TEXTURE), light, overlay);
        pose.popPose();
    }
}
