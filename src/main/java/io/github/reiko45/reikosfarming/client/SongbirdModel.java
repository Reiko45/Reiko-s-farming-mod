package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.songbird.SongbirdEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * A songbird, shared by the robin, the cardinal and the blue jay (their textures tell them apart): a plump little body, a round
 * head with a short beak whose lower half opens when it sings, a crest that only the cardinal and the jay raise, short rounded
 * wings (flat planes, the back colour above and paler beneath), a square tail and thin legs.
 *
 * <p>Perched, it sits a little upright with its wings folded over its back and its tail dipped. Pecking, it tips forward and
 * dips its head; a robin tugging a worm leans back with its head up. Asleep at night it sits low and fluffed up, its head drawn
 * in. In flight its body lies level and its wings beat out to the sides.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. The renderer passes the wing beat in as
 * {@code ageInTicks}, the way a parrot's is.
 */
public class SongbirdModel extends HierarchicalModel<SongbirdEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("songbird"), "main");

    /** How far a perched bird's body tips up from level, in radians. */
    private static final float PERCH_TILT = 0.35F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart crest;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart tail;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private float partialTick;

    public SongbirdModel(ModelPart root) {
        super(RenderType::entityCutout);
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.jaw = head.getChild("jaw");
        this.crest = head.getChild("crest");
        this.rightWing = root.getChild("right_wing");
        this.leftWing = root.getChild("left_wing");
        this.tail = root.getChild("tail");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -1.5F, -2.5F, 3.0F, 3.0F, 5.0F),
                PartPose.offset(0.0F, 20.5F, 0.0F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 9).addBox(-1.5F, -2.5F, -2.0F, 3.0F, 3.0F, 3.0F)
                        .texOffs(12, 9).addBox(-0.5F, -1.0F, -3.0F, 1.0F, 1.0F, 1.0F),
                PartPose.offset(0.0F, 19.5F, -2.5F));
        // The lower half of the beak, hinged at the corner of the mouth: a flat plane that drops open in song.
        head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(12, 12).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 0.0F, 1.0F),
                PartPose.offset(0.0F, 0.0F, -2.0F));
        // A crest: a flat tuft standing up from the crown and swept back.
        head.addOrReplaceChild("crest", CubeListBuilder.create().texOffs(18, 9).addBox(0.0F, -3.0F, -1.5F, 0.0F, 3.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -2.3F, -0.3F, -0.55F, 0.0F, 0.0F));
        // Each wing a flat plane hanging from the shoulder: its length runs down, its width front to back.
        root.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(16, 0).addBox(0.0F, 0.0F, -1.5F, 0.0F, 5.0F, 3.0F),
                PartPose.offset(-1.55F, 19.3F, -1.0F));
        root.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(16, 0).mirror().addBox(0.0F, 0.0F, -1.5F, 0.0F, 5.0F, 3.0F),
                PartPose.offset(1.55F, 19.3F, -1.0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 16).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 0.0F, 4.0F),
                PartPose.offset(0.0F, 19.9F, 2.3F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(24, 0).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F),
                PartPose.offset(-0.8F, 22.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(24, 0).mirror().addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F),
                PartPose.offset(0.8F, 22.0F, 0.0F));
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(SongbirdEntity bird, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void setupAnim(SongbirdEntity bird, float limbSwing, float limbSwingAmount, float wingBeat, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        // (Resetting the pose leaves visibility and scale alone, and the model is shared by all three birds.)
        rightLeg.visible = true;
        leftLeg.visible = true;
        crest.visible = bird.species() != SongbirdEntity.Species.ROBIN;
        body.xScale = 1.0F;
        body.yScale = 1.0F;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.5F;
        jaw.xRot = bird.singAmount(partialTick) * 0.7F;
        if (bird.isFlying()) {
            // Level in the air: wings out to the sides, beating; legs tucked away; the tail spread a little.
            rightWing.xRot = 0.2F;
            leftWing.xRot = 0.2F;
            rightWing.zRot = 1.2F + wingBeat * 0.55F;
            leftWing.zRot = -rightWing.zRot;
            tail.xRot = -0.05F;
            tail.xScale = 1.3F;
            rightLeg.visible = false;
            leftLeg.visible = false;
            return;
        }
        tail.xScale = 1.0F;
        // Perched: sitting a little upright, its wings folded over its back with their tips over the tail, its tail dipped.
        float tilt = PERCH_TILT;
        float peck = bird.peckAmount(partialTick);
        float tug = bird.tugAmount(partialTick);
        tilt -= peck * 0.6F;
        tilt += tug * 0.35F;
        body.xRot = -tilt;
        head.y = 19.0F + peck * 1.6F - tug * 0.3F;
        head.z = -2.3F - peck * 0.6F + tug * 0.4F;
        head.xRot += peck * 0.9F - tug * 0.5F;
        rightWing.xRot = 1.45F - tilt;
        leftWing.xRot = 1.45F - tilt;
        rightWing.zRot = 0.08F;
        leftWing.zRot = -0.08F;
        rightWing.y = 19.1F + peck * 0.5F;
        leftWing.y = rightWing.y;
        tail.y = 20.6F - peck * 0.6F;
        tail.xRot = 0.45F - peck * 0.6F + tug * 0.2F;
        rightLeg.y = 21.9F;
        leftLeg.y = 21.9F;
        if (bird.isResting()) {
            // Asleep on its roost: sat down low over its feet, fluffed out, head drawn in and the beak tucked down.
            body.y = 21.2F;
            body.xScale = 1.15F;
            body.yScale = 1.1F;
            head.y = 20.3F;
            head.z = -1.9F;
            head.xRot = 0.35F;
            head.yRot *= 0.2F;
            rightWing.y = 19.9F;
            leftWing.y = 19.9F;
            rightWing.x = -1.75F;
            leftWing.x = 1.75F;
            tail.y = 21.3F;
            rightLeg.visible = false;
            leftLeg.visible = false;
        }
    }
}
