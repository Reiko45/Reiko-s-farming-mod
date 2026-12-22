package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.plains.CrocodileEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * A crocodile: it crawls on legs that stick out sideways, swims with its tail, lies with its jaws open and a plover hopping about in
 * them, and rolls over and over with what it has caught. Drawn at {@value #SCALE}.
 */
class CrocodileModel extends SafariModel<CrocodileEntity> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("crocodile"), "main");
    static final float SCALE = 0.8F;
    /** The height it rolls about, down from the top of the model. */
    private static final float MIDDLE = 17.0F;

    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart plover;
    private final ModelPart ploverHead;
    private final ModelPart[] tail;

    CrocodileModel(ModelPart root) {
        super(root);
        this.head = root.getChild("head");
        this.jaw = head.getChild("jaw");
        this.plover = jaw.getChild("plover");
        this.ploverHead = plover.getChild("plover_head");
        ModelPart first = body.getChild("tail");
        ModelPart second = first.getChild("tail2");
        ModelPart third = second.getChild("tail3");
        this.tail = new ModelPart[] {first, second, third, third.getChild("tail4")};
    }

    @Override
    protected void pose(CrocodileEntity crocodile, float walked, float speed, float age, float yaw, float pitch, float partialTick) {
        if (young) {
            bigger(head, 1.15F);
        }
        float stride = walked * 0.75F;
        boolean afloat = crocodile.isInWater() && !crocodile.onGround();
        if (afloat) {
            // Swimming, it tucks its legs back along its sides.
            rightFrontLeg.yRot += 0.9F;
            rightHindLeg.yRot += 0.5F;
            leftFrontLeg.yRot -= 0.9F;
            leftHindLeg.yRot -= 0.5F;
        } else {
            crawl(rightFrontLeg, stride, speed, 1.0F);
            crawl(leftFrontLeg, stride + Mth.PI, speed, -1.0F);
            crawl(rightHindLeg, stride + Mth.PI, speed, 1.0F);
            crawl(leftHindLeg, stride, speed, -1.0F);
        }
        body.yRot = Mth.sin(stride) * 0.06F * speed;
        float sweep = afloat ? 0.12F + 0.2F * speed : 0.03F + 0.14F * speed;
        float beat = afloat ? age * 0.12F + walked * 0.5F : stride;
        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot = Mth.sin(beat - i * 0.75F) * sweep * (1.0F + i * 0.25F);
        }
        head.yRot = yaw * 0.45F - body.yRot;
        head.xRot += pitch * 0.25F;

        float bask = crocodile.getBask(partialTick);
        head.xRot -= 0.4F * bask;
        jaw.xRot += 0.5F * bask;
        float warning = crocodile.getWarning(partialTick);
        head.xRot -= 0.25F * warning;
        jaw.xRot += (0.42F + Mth.sin(age * 0.7F) * 0.03F) * warning;
        tail[2].yRot += Mth.sin(age * 0.4F) * 0.3F * warning;
        float blow = crocodile.getBlow(partialTick);
        head.xRot -= 0.4F * blow;
        jaw.xRot += 0.8F * blow;
        if (crocodile.isVehicle()) {
            jaw.xRot += 0.45F;
            head.xRot -= 0.12F;
        }

        float roll = crocodile.getRoll(partialTick);
        if (roll != 0.0F) {
            root.zRot = roll;
            root.x = MIDDLE * Mth.sin(roll);
            root.y = MIDDLE - MIDDLE * Mth.cos(roll);
        }

        // The plover: pecking about between its teeth, or away over your head.
        float gone = young ? 1.0F : crocodile.getPloverGone(partialTick);
        plover.visible = gone < 1.0F;
        if (gone <= 0.0F) {
            ploverHead.xRot += Math.max(0.0F, Mth.sin(age * 0.45F)) * (Mth.sin(age * 0.06F) > 0.0F ? 0.9F : 0.1F);
            ploverHead.yRot = Mth.sin(age * 0.08F) * 0.6F;
            float hop = age % 90.0F;
            plover.y -= hop < 5.0F ? Mth.sin(hop / 5.0F * Mth.PI) * 1.5F : 0.0F;
        } else {
            plover.y -= 55.0F * gone - Mth.sin(age * 1.7F) * 1.5F;
            plover.x += 40.0F * gone;
            plover.zRot = Mth.sin(age * 1.7F) * 0.5F;
        }
    }

    /** Swings a leg that sticks out to the side: forward through the air, and back along the ground. {@code side} is 1 for a right leg. */
    private static void crawl(ModelPart leg, float stride, float speed, float side) {
        leg.yRot += Mth.cos(stride) * 0.5F * speed;
        leg.zRot += Math.max(0.0F, Mth.sin(stride)) * 0.35F * speed * side;
    }
}
