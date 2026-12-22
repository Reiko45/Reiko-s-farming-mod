package io.github.reiko45.reikosfarming.crawly;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.phys.Vec3;

/**
 * Climbing Boots, soled with the feet of tarantulas' molts: ten thousand little hairs that hold on to anything. Walk into a wall, and you
 * walk up it. Crouch, and you hold on where you are; let go, and you slide down no faster than a cat down a tree.
 */
public class ClimbingBootsItem extends ArmorItem {
    /** How fast they climb, and how fast they let you down, in blocks a tick. */
    public static final double CLIMB = 0.13;
    public static final double SLIDE = 0.12;

    public ClimbingBootsItem(Holder<ArmorMaterial> material, Properties properties) {
        super(material, Type.BOOTS, properties);
    }

    /** Whether {@code player} has them on and is up against something to climb. */
    public static boolean grips(Player player) {
        return player.horizontalCollision && player.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof ClimbingBootsItem && !player.isInWater() && !player.isPassenger()
                && !player.getAbilities().flying && !player.isFallFlying() && !player.isSpectator();
    }

    /** Where someone's off to who's holding on to a wall, instead of {@code going}: up if they walk into it, and down only slowly if not. */
    public static Vec3 climbing(Vec3 going, boolean forward, boolean crouching) {
        return new Vec3(going.x, crouching ? Math.max(0.0, going.y) : Math.max(going.y, forward ? CLIMB : -SLIDE), going.z);
    }

    /** Each tick, for each player, client side as well: it's the player's own client that knows where they're going. */
    static void climb(Player player) {
        if (!grips(player)) {
            return;
        }
        if (player.level().isClientSide()) {
            boolean forward = player.zza > 0.0F;
            if (!player.onGround() || forward && !player.isShiftKeyDown()) {
                player.setDeltaMovement(climbing(player.getDeltaMovement(), forward, player.isShiftKeyDown()));
            }
        }
        if (!player.onGround()) {
            player.resetFallDistance();
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
