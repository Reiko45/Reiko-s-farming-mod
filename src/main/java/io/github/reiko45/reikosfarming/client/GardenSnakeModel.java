package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.reptile.GardenSnakeEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A garden snake: a small head with a flickering tongue on a long chain of short segments, each following the one in front, so it
 * slithers in waves and lies coiled to bask. A mouse shows as a lump in its middle. Texture 64x32.
 */
public class GardenSnakeModel extends HierarchicalModel<GardenSnakeEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("garden_snake"), "main");
    /** How many segments its body has behind the head, the last two tapering to the tail. */
    private static final int SEGMENTS = 11;
    private static final float LENGTH = 3.0F;
    /** Which segment has the mouse in it. */
    private static final int BELLY = 4;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart tongue;
    private final ModelPart[] segments = new ModelPart[SEGMENTS];

    public GardenSnakeModel(ModelPart root) {
        this.root = root;
        ModelPart part = root.getChild("neck");
        this.head = part.getChild("head");
        this.tongue = head.getChild("tongue");
        segments[0] = part;
        for (int i = 1; i < SEGMENTS; i++) {
            part = part.getChild("segment_" + i);
            segments[i] = part;
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition part = mesh.getRoot().addOrReplaceChild("neck", segment(0),
                PartPose.offset(0.0F, 23.0F, -LENGTH * SEGMENTS / 2.0F));
        PartDefinition head = part.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.0F, -1.0F, -4.0F, 4.0F, 2.0F, 4.0F)
                        .texOffs(16, 0).addBox(-1.5F, -1.0F, -5.0F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.0F, -0.2F, 0.0F)),
                PartPose.offset(0.0F, 0.0F, 0.3F));
        head.addOrReplaceChild("tongue", CubeListBuilder.create().texOffs(24, 0).addBox(-1.0F, 0.0F, -3.0F, 2.0F, 0.0F, 3.0F),
                PartPose.offset(0.0F, 0.4F, -4.9F));
        for (int i = 1; i < SEGMENTS; i++) {
            part = part.addOrReplaceChild("segment_" + i, segment(i), PartPose.offset(0.0F, 0.0F, LENGTH));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    private static CubeListBuilder segment(int i) {
        CubeListBuilder builder = CubeListBuilder.create();
        if (i < SEGMENTS - 2) {
            // Two patterns by turns, so blotches and bands fall between one another.
            return builder.texOffs(i % 2 == 0 ? 0 : 12, 6).addBox(-1.5F, -1.0F, 0.0F, 3.0F, 2.0F, LENGTH, new CubeDeformation(0.0F, 0.0F, 0.2F));
        }
        return i == SEGMENTS - 2
                ? builder.texOffs(24, 6).addBox(-1.5F, -0.75F, 0.0F, 3.0F, 2.0F, LENGTH, new CubeDeformation(-0.45F, -0.25F, 0.2F))
                : builder.texOffs(36, 6).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 1.0F, LENGTH);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(GardenSnakeEntity snake, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partialTick = Mth.frac(ageInTicks);
        float moving = Math.min(1.0F, limbSwingAmount * 2.0F);
        float bask = snake.getBask(partialTick);

        // Slithering: a wave runs back along it from the head; at rest it keeps the last of its curves.
        float phase = limbSwing * 1.1F + Mth.sin(ageInTicks * 0.03F) * 0.2F;
        for (int i = 0; i < SEGMENTS; i++) {
            float wave = Mth.cos(phase - i * 0.95F) * Mth.lerp(moving, 0.42F, 0.62F);
            // Coiled: every joint bent the same way, tighter towards the head, the head laid on top.
            float coil = i == 0 ? 0.0F : 1.02F - i * 0.045F;
            segments[i].yRot = Mth.lerp(bask, wave * (i == 0 ? 0.5F : 1.0F), coil);
        }
        ModelPart neck = segments[0];
        neck.x = -2.6F * bask;
        neck.z = Mth.lerp(bask, neck.z, -1.5F);
        neck.y -= 1.6F * bask;
        // The coil winds down to the ground from there.
        for (int i = 1; i < SEGMENTS; i++) {
            segments[i].y += i < 6 ? 0.32F * bask : 0.0F;
        }
        // The head keeps pointing the way it's going, whatever the neck does.
        head.yRot = -neck.yRot * (1.0F - bask) + netHeadYaw * Mth.DEG_TO_RAD * 0.4F;
        head.xRot = -0.12F + headPitch * Mth.DEG_TO_RAD * 0.3F - 0.2F * bask;

        // The tongue flicks out, twice in a while.
        float flick = (ageInTicks + snake.getId() * 13) % 46.0F;
        tongue.visible = flick < 8.0F;
        tongue.xRot = Mth.sin(flick * 1.6F) * 0.45F;

        if (snake.isFull()) {
            swell(segments[BELLY], 1.75F);
            swell(segments[BELLY + 1], 1.0F / 1.75F * 1.3F);
            swell(segments[BELLY + 2], 1.0F / 1.3F);
        }
        if (young) {
            head.xScale = 1.2F;
            head.yScale = 1.2F;
            head.zScale = 1.2F;
        }
    }

    /** Makes {@code segment} fatter (and, since they're linked one to the next, everything behind it, till that's undone). */
    private static void swell(ModelPart segment, float by) {
        segment.xScale = by;
        segment.yScale = by;
    }
}
