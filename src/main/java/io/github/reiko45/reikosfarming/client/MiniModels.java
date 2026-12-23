package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.reiko45.reikosfarming.mini.MiniCowEntity;
import io.github.reiko45.reikosfarming.mini.MiniGoatEntity;
import io.github.reiko45.reikosfarming.mini.MiniPigEntity;
import net.minecraft.client.model.CowModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.GoatModel;
import net.minecraft.client.model.PigModel;
import net.minecraft.client.model.geom.ModelPart;

/**
 * The models of the mini cows, goats and pigs: the vanilla cow, goat and pig models with shorter legs, a bigger head and a
 * rounder body, so a mini reads as a stocky little breed of its own and not just a smaller animal. The whole animal is drawn
 * lower by what its legs lost, so its hooves stay on the ground; the entity's own scale then shrinks the lot.
 */
final class MiniModels {
    private MiniModels() {
    }

    /** Shortens the four legs to {@code legScale} of their length, and sizes the head and the body's girth. */
    private static void proportion(ModelPart head, float headScale, ModelPart body, float girth, float legScale, ModelPart... legs) {
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        body.xScale = girth;
        for (ModelPart leg : legs) {
            leg.yScale = legScale;
        }
    }

    /** A mini's model, drawn lower than its parts' places by what its legs lost. */
    interface Lowered {
        /** How many pixels lower the model is drawn: half as many for a young one, drawn half size. */
        float drop();
    }

    /**
     * How many pixels lower {@code model} is drawn than its parts say, so a layer that draws on a part by itself (an ear tag
     * on the head) can follow: 0 for any model but a mini's.
     */
    static float dropOf(EntityModel<?> model) {
        return model instanceof Lowered lowered ? lowered.drop() : 0.0F;
    }

    private static float drop(boolean young, float drop) {
        return young ? drop * 0.5F : drop;
    }

    /** Draws the model {@code drop} pixels lower. */
    private static void lowered(PoseStack pose, float drop, Runnable draw) {
        pose.pushPose();
        pose.translate(0.0F, drop / 16.0F, 0.0F);
        draw.run();
        pose.popPose();
    }

    /** A mini cow: a Dexter-like little cow on short legs, with a broad head and a deep body. */
    static final class Cow extends CowModel<MiniCowEntity> implements Lowered {
        private static final float LEGS = 0.55F;
        /** The cow's legs are 12 pixels long. */
        private static final float DROP = 12.0F * (1.0F - LEGS);
        /** Short legs take quicker steps. */
        private static final float STEP = 1.4F;

        Cow(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(MiniCowEntity cow, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(cow, limbSwing * STEP, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            proportions(head, body, rightHindLeg, leftHindLeg, rightFrontLeg, leftFrontLeg);
        }

        static void proportions(ModelPart head, ModelPart body, ModelPart... legs) {
            proportion(head, 1.15F, body, 1.08F, LEGS, legs);
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
            lowered(pose, drop(), () -> super.renderToBuffer(pose, buffer, light, overlay, color));
        }

        @Override
        public float drop() {
            return MiniModels.drop(young, DROP);
        }
    }

    /** What a mini cow has over the cow's body (ears, horns, a tail), in its proportions. */
    static final class CowFeatures extends CattleFeaturesModel<MiniCowEntity> {
        CowFeatures(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(MiniCowEntity cow, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(cow, limbSwing * Cow.STEP, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            Cow.proportions(head, body, rightHindLeg, leftHindLeg, rightFrontLeg, leftFrontLeg);
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
            lowered(pose, MiniModels.drop(young, Cow.DROP), () -> super.renderToBuffer(pose, buffer, light, overlay, color));
        }
    }

    /** A mini goat: a pygmy goat, stocky and round-bellied on short legs. */
    static final class Goat extends GoatModel<MiniGoatEntity> implements Lowered {
        private static final float LEGS = 0.7F;
        /** The goat's legs reach 10 pixels below their pivot. */
        private static final float DROP = 10.0F * (1.0F - LEGS);
        /** Short legs take quicker steps. */
        private static final float STEP = 1.3F;

        Goat(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(MiniGoatEntity goat, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(goat, limbSwing * STEP, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            proportions(head, body, rightHindLeg, leftHindLeg, rightFrontLeg, leftFrontLeg);
        }

        static void proportions(ModelPart head, ModelPart body, ModelPart... legs) {
            proportion(head, 1.1F, body, 1.1F, LEGS, legs);
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
            lowered(pose, drop(), () -> super.renderToBuffer(pose, buffer, light, overlay, color));
        }

        @Override
        public float drop() {
            return MiniModels.drop(young, DROP);
        }
    }

    /** What a mini goat has over the goat's body (ears, horns, a tail), in its proportions. */
    static final class GoatFeatures extends GoatFeaturesModel<MiniGoatEntity> {
        GoatFeatures(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(MiniGoatEntity goat, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(goat, limbSwing * Goat.STEP, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            Goat.proportions(head, body, rightHindLeg, leftHindLeg, rightFrontLeg, leftFrontLeg);
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
            lowered(pose, MiniModels.drop(young, Goat.DROP), () -> super.renderToBuffer(pose, buffer, light, overlay, color));
        }
    }

    /** A mini pig: a pot-bellied little pig on short legs, with a big round head. */
    static final class Pig extends PigModel<MiniPigEntity> implements Lowered {
        private static final float LEGS = 0.7F;
        /** The pig's legs are 6 pixels long. */
        private static final float DROP = 6.0F * (1.0F - LEGS);
        /** Short legs take quicker steps. */
        private static final float STEP = 1.3F;

        Pig(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(MiniPigEntity pig, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(pig, limbSwing * STEP, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            proportions(head, body, rightHindLeg, leftHindLeg, rightFrontLeg, leftFrontLeg);
        }

        static void proportions(ModelPart head, ModelPart body, ModelPart... legs) {
            proportion(head, 1.12F, body, 1.15F, LEGS, legs);
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
            lowered(pose, drop(), () -> super.renderToBuffer(pose, buffer, light, overlay, color));
        }

        @Override
        public float drop() {
            return MiniModels.drop(young, DROP);
        }
    }

    /** What a mini pig has over the pig's body (ears, a snout, hams), in its proportions. */
    static final class PigFeatures extends PigFeaturesModel<MiniPigEntity> {
        PigFeatures(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(MiniPigEntity pig, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(pig, limbSwing * Pig.STEP, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            Pig.proportions(head, body, rightHindLeg, leftHindLeg, rightFrontLeg, leftFrontLeg);
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
            lowered(pose, MiniModels.drop(young, Pig.DROP), () -> super.renderToBuffer(pose, buffer, light, overlay, color));
        }
    }
}
