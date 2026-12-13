package io.github.reiko45.reikosfarming.drill;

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
 * A Seed Drill, ready to use: right-click the ground to stand it there, facing the way you look (see
 * {@link SeedDrillEntity}). One that was picked up keeps its seeds, and shows them in the tooltip.
 */
public class SeedDrillItem extends Item {
    public SeedDrillItem(Properties properties) {
        super(properties);
    }

    /** Stands a drill on the block clicked, facing the way the player looks, its handles towards them. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        Vec3 at = Vec3.atBottomCenterOf(pos);
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        Player player = context.getPlayer();
        SeedDrillEntity drill = SeedDrills.ENTITY.get().create(level);
        if (drill == null) {
            return InteractionResult.FAIL;
        }
        float yaw = player != null ? player.getYRot() : 0.0F;
        drill.moveTo(at.x, at.y, at.z, yaw, 0.0F);
        ItemStack stack = context.getItemInHand();
        if (!level.noCollision(drill, drill.getBoundingBox())) {
            if (player != null) {
                player.displayClientMessage(Component.translatable("wagon.reikosfarming.no_room", stack.getHoverName()), true);
            }
            return InteractionResult.FAIL;
        }
        drill.loadFromItem(stack);
        level.addFreshEntity(drill);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.WOOD_PLACE, SoundSource.NEUTRAL, 1.0F, 0.9F);
        level.gameEvent(player, GameEvent.ENTITY_PLACE, at);
        stack.consume(1, player);
        return InteractionResult.CONSUME;
    }

    /** A drill full of seeds doesn't go inside other containers (a shulker box, a bundle). */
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
