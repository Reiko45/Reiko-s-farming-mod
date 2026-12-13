package io.github.reiko45.reikosfarming.wagon;

import io.github.reiko45.reikosfarming.tractor.AttachmentItem;
import java.util.List;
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
 * A Farm Wagon, ready to use: right-click the ground to park it there, or a horse, donkey, mule or camel to hitch it on
 * (see {@link FarmWagons}). One that was picked up keeps its load, and shows it in the tooltip.
 */
public class FarmWagonItem extends Item {
    public FarmWagonItem(Properties properties) {
        super(properties);
    }

    /** Parks a wagon on the block clicked, its shafts pointing the way the player looks. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        Vec3 at = Vec3.atBottomCenterOf(pos);
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        Player player = context.getPlayer();
        FarmWagonEntity wagon = FarmWagons.ENTITY.get().create(level);
        if (wagon == null) {
            return InteractionResult.FAIL;
        }
        float yaw = player != null ? player.getYRot() : 0.0F;
        wagon.moveTo(at.x, at.y, at.z, yaw, 0.0F);
        ItemStack stack = context.getItemInHand();
        if (!level.noCollision(wagon, wagon.getBoundingBox())) {
            if (player != null) {
                player.displayClientMessage(Component.translatable("wagon.reikosfarming.no_room", stack.getHoverName()), true);
            }
            return InteractionResult.FAIL;
        }
        wagon.loadFromItem(stack);
        level.addFreshEntity(wagon);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.WOOD_PLACE, SoundSource.NEUTRAL, 1.0F, 0.8F);
        level.gameEvent(player, GameEvent.ENTITY_PLACE, at);
        stack.consume(1, player);
        return InteractionResult.CONSUME;
    }

    /** A wagon full of things doesn't go inside other containers (a shulker box, a bundle, another wagon). */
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
