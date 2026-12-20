package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.pony.PonyEntity;
import net.minecraft.client.model.HorseModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * A pony: vanilla's horse, so it wears horse coats, markings, saddles and the mod's harness and saddle pads, but built like a
 * pony. Its legs are shorter (the body, neck and head drawn lower by what they lost), its mane and tail thick and bushy, with a
 * forelock over its brow, and each breed has its own build: a Shetland short-legged and round as a barrel with a huge mane, an
 * Exmoor stocky, a Welsh fine and a Connemara the most like a little horse. A foal is drawn as a horse's foal is.
 */
public class PonyModel extends HorseModel<PonyEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("pony"), "main");

    /** The leg pivots' height in vanilla's horse, and how far below them the hooves reach. */
    private static final float LEG_TOP = 14.0F;
    private static final float LEG_LENGTH = 10.0F;
    private static final float BODY_Y = 11.0F;

    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart mane;
    private final ModelPart tail;

    public PonyModel(ModelPart root) {
        super(root);
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.mane = headParts.getChild("mane");
        this.tail = body.getChild("tail");
    }

    /** Vanilla's horse with a thick mane and forelock and a bushy tail. Texture 64x64, as the horse's. */
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = HorseModel.createBodyMesh(CubeDeformation.NONE);
        PartDefinition root = mesh.getRoot();
        PartDefinition headParts = root.getChild("head_parts");
        headParts.addOrReplaceChild("mane", CubeListBuilder.create()
                        .texOffs(56, 36).addBox(-1.0F, -11.0F, 5.01F, 2.0F, 16.0F, 2.0F, new CubeDeformation(0.7F, 0.3F, 0.5F)),
                PartPose.ZERO);
        // The forelock, lying forward over the brow from between the ears.
        headParts.getChild("head").addOrReplaceChild("forelock", CubeListBuilder.create()
                        .texOffs(56, 36).addBox(-1.0F, -11.6F, -1.5F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.6F, 0.3F, 1.6F)),
                PartPose.ZERO);
        root.getChild("body").addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(42, 36).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 14.0F, 4.0F, new CubeDeformation(0.5F, 0.3F, 0.4F)),
                PartPose.offsetAndRotation(0.0F, -5.0F, 2.0F, (float) (Math.PI / 6), 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** How long a pony of {@code breed}'s legs are, against a horse's. */
    public static float legScale(AnimalBreed breed) {
        return switch (breed) {
            case SHETLAND -> 0.68F;
            case EXMOOR -> 0.78F;
            case WELSH -> 0.86F;
            case CONNEMARA -> 0.9F;
            default -> 0.84F;
        };
    }

    /** How much broader than a horse a pony of {@code breed} is through the barrel. */
    public static float girth(AnimalBreed breed) {
        return switch (breed) {
            case SHETLAND -> 1.18F;
            case EXMOOR -> 1.1F;
            case WELSH -> 0.98F;
            default -> 1.04F;
        };
    }

    /** How much bushier than a pony's usual mane a pony of {@code breed}'s is, across. */
    public static float maneScale(AnimalBreed breed) {
        return switch (breed) {
            case SHETLAND -> 1.5F;
            case EXMOOR -> 1.25F;
            default -> 1.0F;
        };
    }

    @Override
    public void setupAnim(PonyEntity pony, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(pony, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        AnimalBreed breed = pony.breed();
        float legs = young ? 1.0F : legScale(breed);
        float drop = LEG_LENGTH * (1.0F - legs);
        for (ModelPart leg : new ModelPart[] {rightHindLeg, leftHindLeg, rightFrontLeg, leftFrontLeg}) {
            leg.yScale = legs;
        }
        // The hind legs' pivots aren't moved by the horse's own animation; the front legs' are (when it rears), so those shift.
        rightHindLeg.y = LEG_TOP + drop;
        leftHindLeg.y = LEG_TOP + drop;
        rightFrontLeg.y += drop;
        leftFrontLeg.y += drop;
        body.y = BODY_Y + drop;
        headParts.y += drop;
        float girth = young ? 1.0F : girth(breed);
        body.xScale = girth;
        body.yScale = young ? 1.0F : 1.0F + (girth - 1.0F) * 0.5F;
        // A pony's back is short for its size.
        body.zScale = young ? 1.0F : 0.93F;
        float mane = young ? 1.0F : maneScale(breed);
        this.mane.xScale = mane;
        this.mane.zScale = 1.0F + (mane - 1.0F) * 0.6F;
        tail.xScale = mane;
        tail.zScale = mane;
    }
}
