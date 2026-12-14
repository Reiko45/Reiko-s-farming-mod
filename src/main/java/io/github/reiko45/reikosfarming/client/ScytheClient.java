package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.scythe.ScytheItem;
import io.github.reiko45.reikosfarming.scythe.Scythes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;
import net.neoforged.neoforge.client.IArmPoseTransformer;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * How a scythe is held, on the client: in both hands, the main hand low on the snath and the other reaching across to its
 * grip, and swung back to that side while it's wound up for a sweep. In first person the blade comes back over the shoulder
 * as it's wound up, and trembles a little once it's ready.
 */
public final class ScytheClient {
    /** The two-handed arm pose, added to vanilla's arm poses (see {@code META-INF/enumextensions.json}). */
    public static final EnumProxy<HumanoidModel.ArmPose> POSE = new EnumProxy<>(HumanoidModel.ArmPose.class, true,
            (IArmPoseTransformer) ScytheClient::pose);

    private ScytheClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(ScytheClient::registerExtensions);
    }

    private static void registerExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
                return hand == InteractionHand.MAIN_HAND ? POSE.getValue() : null;
            }

            @Override
            public boolean applyForgeHandTransform(PoseStack poseStack, LocalPlayer player, HumanoidArm arm, ItemStack itemInHand,
                    float partialTick, float equipProcess, float swingProcess) {
                if (!player.isUsingItem() || player.getUseItem() != itemInHand) {
                    return false; // held or swung like any tool
                }
                windUpInHand(poseStack, player, arm, partialTick, equipProcess);
                return true;
            }
        }, Scythes.ALL.stream().map(DeferredItem::get).toArray(Item[]::new));
    }

    /**
     * Poses both arms for a scythe held in the hand on {@code arm}'s side: that arm forward and down, low on the snath, and
     * the other reaching across to its grip; both swung back to that side as it's wound up.
     */
    private static void pose(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        float windUp = ScytheItem.windUp(entity, Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true));
        boolean right = arm == HumanoidArm.RIGHT;
        float side = right ? 1.0F : -1.0F;
        ModelPart main = right ? model.rightArm : model.leftArm;
        ModelPart other = right ? model.leftArm : model.rightArm;
        // A little of the walking swing stays, so they don't march stiff-armed. The main hand holds the lower nib, out in
        // front; the scythe's model leans its snath from there down to the blade on the ground (item/scythe_in_hand).
        main.xRot = main.xRot * 0.2F - 0.7F - 0.1F * windUp;
        main.yRot = side * (-0.2F + 0.9F * windUp);
        main.zRot = 0.0F;
        // The other hand reaches across to the upper nib, with a roll rather than a turn: an empty hand's own pose resets
        // its turn while the scythe's being wound up, but not its roll.
        other.xRot = other.xRot * 0.2F - 0.43F + 0.05F * windUp;
        other.yRot = 0.0F;
        other.zRot = side * (1.12F + 0.19F * windUp);
    }

    /**
     * In first person: swings the scythe back to that side about the hands, lifting the blade a little, and holds it there,
     * trembling, once it's ready.
     */
    private static void windUpInHand(PoseStack poseStack, LocalPlayer player, HumanoidArm arm, float partialTick, float equipProcess) {
        float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        float windUp = ScytheItem.windUp(player, partialTick);
        // Where an item's held in that hand, as vanilla places it, then about the hands on the snath (see item/scythe_in_hand).
        poseStack.translate(side * 0.56F, -0.52F + equipProcess * -0.6F, -0.72F);
        poseStack.translate(side * -0.14F, -0.09F, 0.05F);
        poseStack.mulPose(Axis.YP.rotationDegrees(side * -55.0F * windUp));
        poseStack.mulPose(Axis.XP.rotationDegrees(15.0F * windUp));
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * -10.0F * windUp));
        if (windUp >= 1.0F) {
            float shake = Mth.sin((player.getTicksUsingItem() + partialTick) * 1.3F) * 0.006F;
            poseStack.translate(shake, shake * 0.5F, 0.0F);
        }
        poseStack.translate(side * 0.14F, 0.09F, -0.05F);
    }
}
