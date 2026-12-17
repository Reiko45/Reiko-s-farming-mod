package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.reiko45.reikosfarming.ReikosFarming;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A Horse Harrow: a lever harrow of two square sections side by side, three blocks across. Each section is four ash tine bars
 * bristling with iron spikes, held together by three flat iron straps over the top, with a lever that turns the bars: forward, the
 * tines stand straight down into the soil; back, they lie flat and the harrow rides over the ground on its bars. Short chains run
 * forward from the corners of each section to a draw bar, and two more from the draw bar to the whippletree the traces hook on.
 *
 * <p>Drawn as the Horse Plough is (see {@link HorsePloughModel}): facing +z, with -y up and +x to its right, the origin on the
 * ground under its middle.
 */
public class HorseHarrowModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("horse_harrow"), "main");
    public static final int TEXTURE_WIDTH = 128;
    public static final int TEXTURE_HEIGHT = 64;
    /** Where the traces hook onto the ends of the whippletree: how far ahead of its middle, out to either side and up, in pixels. */
    public static final float WHIPPLETREE_FORWARD = 26.5F;
    public static final float WHIPPLETREE_SIDE = 7.5F;
    public static final float WHIPPLETREE_HEIGHT = 5.0F;
    /** Where on the texture the traces' leather is: an 8 by 4 patch. */
    public static final int STRAP_U = 112;
    public static final int STRAP_V = 56;
    /** How high the middle of the tine bars is off the ground, in pixels, with the tines standing in the soil. */
    public static final float BAR_HEIGHT = 4.0F;
    /** How far the tines lie back when the lever's pulled back, in radians. */
    private static final float TINES_BACK = -1.25F;
    /** Where each section's middle is, across from the harrow's, in pixels. */
    private static final float[] SECTIONS = {-12.0F, 12.0F};
    /** Where each section's tine bars are, along it, in pixels. */
    private static final float[] BARS = {-7.5F, -2.5F, 2.5F, 7.5F};
    /** The draw bar's place ahead of the middle, and its height, in pixels. */
    private static final float DRAW_BAR_FORWARD = 18.0F;
    private static final float DRAW_BAR_HEIGHT = 3.5F;

    private final ModelPart root;
    private final List<ModelPart> bars = new ArrayList<>();
    private final List<ModelPart> levers = new ArrayList<>();

    public HorseHarrowModel(ModelPart root) {
        this.root = root;
        for (int section = 0; section < SECTIONS.length; section++) {
            for (int bar = 0; bar < BARS.length; bar++) {
                bars.add(root.getChild("bar_" + section + "_" + bar));
            }
            levers.add(root.getChild("lever_" + section));
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        for (int section = 0; section < SECTIONS.length; section++) {
            float middle = SECTIONS[section];
            for (int bar = 0; bar < BARS.length; bar++) {
                // A tine bar, and its six tines, staggered from bar to bar so no tine follows another down the same line.
                CubeListBuilder cubes = CubeListBuilder.create().texOffs(0, 0).addBox(-11.0F, -0.75F, -0.75F, 22.0F, 1.5F, 1.5F);
                float stagger = (bar % 2 == 0 ? -0.9F : 0.9F) * (section == 0 ? 1.0F : -1.0F);
                for (int tine = 0; tine < 6; tine++) {
                    float x = -9.25F + tine * 3.7F + stagger;
                    cubes.texOffs(0, 8).addBox(x - 0.4F, 0.75F, -0.4F, 0.8F, BAR_HEIGHT - 0.25F, 0.8F);
                }
                root.addOrReplaceChild("bar_" + section + "_" + bar, cubes, PartPose.offset(middle, -BAR_HEIGHT, BARS[bar]));
            }
            // Three flat iron straps over the bars, holding them together, and the lever's quadrant at the middle one.
            CubeListBuilder frame = CubeListBuilder.create();
            for (float strap = -9.0F; strap <= 9.0F; strap += 9.0F) {
                frame.texOffs(0, 16).addBox(middle + strap - 0.75F, -BAR_HEIGHT - 1.25F, -9.0F, 1.5F, 0.5F, 18.0F);
            }
            frame.texOffs(48, 8).addBox(middle - 0.25F, -BAR_HEIGHT - 4.25F, -2.5F, 0.5F, 3.0F, 5.0F);
            // The short chains from the front corners of the section to the draw bar.
            frame.texOffs(64, 0).addBox(middle - 10.4F, -DRAW_BAR_HEIGHT - 0.4F, 7.5F, 0.8F, 0.8F, DRAW_BAR_FORWARD - 7.5F);
            frame.texOffs(64, 0).addBox(middle + 9.6F, -DRAW_BAR_HEIGHT - 0.4F, 7.5F, 0.8F, 0.8F, DRAW_BAR_FORWARD - 7.5F);
            root.addOrReplaceChild("frame_" + section, frame, PartPose.ZERO);
            // The lever, pivoting on its quadrant: forward stands the tines up, back lays them down.
            root.addOrReplaceChild("lever_" + section, CubeListBuilder.create()
                            .texOffs(48, 18).addBox(-0.5F, -9.0F, -0.5F, 1.0F, 9.0F, 1.0F)
                            .texOffs(56, 18).addBox(-0.75F, -10.5F, -0.75F, 1.5F, 1.5F, 1.5F),
                    PartPose.offset(middle, -BAR_HEIGHT - 1.25F, 0.0F));
        }
        // The draw bar across the front, the two chains from it to the whippletree, and the whippletree.
        root.addOrReplaceChild("draw_bar", CubeListBuilder.create()
                        .texOffs(0, 40).addBox(-23.0F, -0.75F, -0.75F, 46.0F, 1.5F, 1.5F),
                PartPose.offset(0.0F, -DRAW_BAR_HEIGHT, DRAW_BAR_FORWARD));
        float run = WHIPPLETREE_FORWARD - 1.0F - DRAW_BAR_FORWARD;
        float across = 10.0F;
        float length = Mth.sqrt(run * run + across * across);
        float angle = (float) Math.atan2(across, run);
        float rise = (WHIPPLETREE_HEIGHT - DRAW_BAR_HEIGHT);
        float pitch = (float) Math.atan2(rise, length);
        CubeListBuilder chain = CubeListBuilder.create().texOffs(64, 12).addBox(-0.4F, -0.4F, 0.0F, 0.8F, 0.8F, length);
        root.addOrReplaceChild("right_chain", chain, PartPose.offsetAndRotation(across, -DRAW_BAR_HEIGHT, DRAW_BAR_FORWARD, pitch, -angle, 0.0F));
        root.addOrReplaceChild("left_chain", chain, PartPose.offsetAndRotation(-across, -DRAW_BAR_HEIGHT, DRAW_BAR_FORWARD, pitch, angle, 0.0F));
        root.addOrReplaceChild("whippletree", CubeListBuilder.create()
                        .texOffs(0, 48).addBox(-8.0F, -0.75F, -0.75F, 16.0F, 1.5F, 1.5F)
                        .texOffs(40, 48).addBox(-0.75F, -0.75F, -1.75F, 1.5F, 1.5F, 1.0F),
                PartPose.offset(0.0F, -WHIPPLETREE_HEIGHT, WHIPPLETREE_FORWARD));
        return LayerDefinition.create(mesh, TEXTURE_WIDTH, TEXTURE_HEIGHT);
    }

    /** Poses it: {@code raised} is how far its tines are laid back, 0 standing in the soil to 1 lying flat. */
    public void setupAnim(float raised) {
        for (ModelPart bar : bars) {
            bar.xRot = TINES_BACK * raised;
        }
        for (ModelPart lever : levers) {
            lever.xRot = Mth.lerp(raised, 0.35F, -0.55F);
        }
    }

    public void render(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay) {
        root.render(poseStack, buffer, packedLight, packedOverlay);
    }
}
