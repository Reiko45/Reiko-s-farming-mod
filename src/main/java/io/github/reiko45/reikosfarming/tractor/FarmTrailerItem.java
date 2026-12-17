package io.github.reiko45.reikosfarming.tractor;

import java.util.List;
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
 * A Farm Trailer, ready to use: right-click a Farm Tractor with it to hitch it on (see {@link FarmTrailers}), or the
 * ground to park it there. One that was picked up keeps its load, and shows it in the tooltip.
 */
public class FarmTrailerItem extends Item {
    public FarmTrailerItem(Properties properties) {
        super(properties);
    }

    /** What it makes when it's hitched or parked: a Farm Trailer (or, for a Grain Cart's item, a Grain Cart). */
    public EntityType<? extends FarmTrailerEntity> entityType() {
        return FarmTrailers.ENTITY.get();
    }

    /** Parks a trailer on the block clicked, facing the way the player looks. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        Vec3 at = Vec3.atBottomCenterOf(pos);
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        Player player = context.getPlayer();
        FarmTrailerEntity trailer = entityType().create(level);
        if (trailer == null) {
            return InteractionResult.FAIL;
        }
        float yaw = player != null ? player.getYRot() : 0.0F;
        trailer.moveTo(at.x, at.y, at.z, yaw, 0.0F);
        if (!level.noCollision(trailer, trailer.getBoundingBox())) {
            if (player != null) {
                player.displayClientMessage(Component.translatable("trailer.reikosfarming.no_room", getName(context.getItemInHand())), true);
            }
            return InteractionResult.FAIL;
        }
        ItemStack stack = context.getItemInHand();
        trailer.loadFromItem(stack);
        level.addFreshEntity(trailer);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.WOOD_PLACE, SoundSource.NEUTRAL, 1.0F, 0.8F);
        level.gameEvent(player, GameEvent.ENTITY_PLACE, at);
        stack.consume(1, player);
        return InteractionResult.CONSUME;
    }

    /** A trailer full of things doesn't go inside other containers (a shulker box, a bundle, another trailer). */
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
