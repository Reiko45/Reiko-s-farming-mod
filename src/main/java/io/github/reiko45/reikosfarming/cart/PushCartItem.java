package io.github.reiko45.reikosfarming.cart;

import io.github.reiko45.reikosfarming.tractor.AttachmentItem;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/**
 * A hand-pushed cart, ready to use (the Seed Drill or the Wheelbarrow): right-click the ground to stand it there, facing
 * the way you look (see {@link PushCartEntity}). One that was picked up keeps what it carried, and shows it in the tooltip.
 */
public class PushCartItem extends Item {
    private final Supplier<? extends EntityType<? extends PushCartEntity>> entityType;

    public PushCartItem(Properties properties, Supplier<? extends EntityType<? extends PushCartEntity>> entityType) {
        super(properties);
        this.entityType = entityType;
    }

    /** Stands a cart on the block clicked, facing the way the player looks, its handles towards them. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        Vec3 at = Vec3.atBottomCenterOf(pos);
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        Player player = context.getPlayer();
        PushCartEntity cart = entityType.get().create(level);
        if (cart == null) {
            return InteractionResult.FAIL;
        }
        float yaw = player != null ? player.getYRot() : 0.0F;
        cart.moveTo(at.x, at.y, at.z, yaw, 0.0F);
        ItemStack stack = context.getItemInHand();
        if (!level.noCollision(cart, cart.getBoundingBox())) {
            if (player != null) {
                player.displayClientMessage(Component.translatable("wagon.reikosfarming.no_room", stack.getHoverName()), true);
            }
            return InteractionResult.FAIL;
        }
        cart.loadFromItem(stack);
        level.addFreshEntity(cart);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.WOOD_PLACE, SoundSource.NEUTRAL, 1.0F, 0.9F);
        level.gameEvent(player, GameEvent.ENTITY_PLACE, at);
        stack.consume(1, player);
        return InteractionResult.CONSUME;
    }

    /** A cart with things in it doesn't go inside other containers (a shulker box, a bundle). */
    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        AttachmentItem.appendContents(stack, tooltip);
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
