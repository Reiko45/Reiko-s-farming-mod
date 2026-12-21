package io.github.reiko45.reikosfarming.pony;

import io.github.reiko45.reikosfarming.tractor.AttachmentItem;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/**
 * A Pony Cart, ready to use: right-click the ground to set it down there, facing the way you look, or a tame grown pony to put
 * it straight in the shafts. One that was picked up keeps its load, and shows it in the tooltip.
 */
public class PonyCartItem extends Item {
    public PonyCartItem(Properties properties) {
        super(properties);
    }

    /** Sets a cart down on the block clicked, facing the way the player looks. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        Vec3 at = Vec3.atBottomCenterOf(pos);
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        Player player = context.getPlayer();
        PonyCartEntity cart = Ponies.CART.get().create(level);
        if (cart == null) {
            return InteractionResult.FAIL;
        }
        cart.moveTo(at.x, at.y, at.z, player != null ? player.getYRot() : 0.0F, 0.0F);
        ItemStack stack = context.getItemInHand();
        if (!level.noCollision(cart, cart.getBoundingBox())) {
            if (player != null) {
                player.displayClientMessage(Component.translatable("pony_cart.reikosfarming.no_room", stack.getHoverName()), true);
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

    /**
     * Sets the cart in {@code stack} down behind {@code pony} and puts the pony in its shafts, for {@code player}. Tells the
     * player if it can't. Returns the new cart, or null.
     */
    @Nullable
    public static PonyCartEntity hitchNew(PonyEntity pony, Player player, ItemStack stack) {
        Level level = pony.level();
        PonyCartEntity cart = Ponies.CART.get().create(level);
        if (cart == null) {
            return null;
        }
        Component refusal = cart.whyNot(pony);
        if (refusal != null) {
            player.displayClientMessage(refusal, true);
            return null;
        }
        float yaw = pony.yBodyRot;
        Vec3 at = pony.position().subtract(PonyCartEntity.forward(yaw).scale(PonyCartEntity.PONY_AHEAD));
        cart.moveTo(at.x, pony.getY(), at.z, yaw, 0.0F);
        if (!level.noCollision(cart, cart.getBoundingBox())) {
            player.displayClientMessage(Component.translatable("pony_cart.reikosfarming.no_room", stack.getHoverName()), true);
            return null;
        }
        cart.loadFromItem(stack);
        level.addFreshEntity(cart);
        if (!cart.hitch(pony, player)) {
            cart.discard();
            return null;
        }
        level.gameEvent(player, GameEvent.ENTITY_PLACE, at);
        stack.consume(1, player);
        return cart;
    }

    /** A cart full of things doesn't go inside other containers (a shulker box, a bundle, another cart). */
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
