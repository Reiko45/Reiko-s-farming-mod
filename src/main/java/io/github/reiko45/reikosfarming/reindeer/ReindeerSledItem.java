package io.github.reiko45.reikosfarming.reindeer;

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
 * A Reindeer Sled, ready to use: right-click the ground to set it down there, facing the way you look, or a grown reindeer to put
 * it in the sled's traces. One that was picked up keeps its load, and shows it in the tooltip.
 */
public class ReindeerSledItem extends Item {
    public ReindeerSledItem(Properties properties) {
        super(properties);
    }

    /** Sets a sled down on the block clicked, facing the way the player looks. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        Vec3 at = Vec3.atBottomCenterOf(pos);
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        Player player = context.getPlayer();
        ReindeerSledEntity sled = Reindeer.SLED.get().create(level);
        if (sled == null) {
            return InteractionResult.FAIL;
        }
        sled.moveTo(at.x, at.y, at.z, player != null ? player.getYRot() : 0.0F, 0.0F);
        ItemStack stack = context.getItemInHand();
        if (!level.noCollision(sled, sled.getBoundingBox())) {
            if (player != null) {
                player.displayClientMessage(Component.translatable("sled.reikosfarming.no_room", stack.getHoverName()), true);
            }
            return InteractionResult.FAIL;
        }
        sled.loadFromItem(stack);
        level.addFreshEntity(sled);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.WOOD_PLACE, SoundSource.NEUTRAL, 1.0F, 0.8F);
        level.gameEvent(player, GameEvent.ENTITY_PLACE, at);
        stack.consume(1, player);
        return InteractionResult.CONSUME;
    }

    /**
     * Sets the sled in {@code stack} down behind {@code reindeer} and hitches it in, for {@code player}. Tells the player if it
     * can't. Returns the new sled, or null.
     */
    public static ReindeerSledEntity hitchNew(ReindeerEntity reindeer, Player player, ItemStack stack) {
        Level level = reindeer.level();
        if (!ReindeerEntity.canPull(reindeer)) {
            String why = reindeer.isBaby() ? "sled.reikosfarming.too_young" : "sled.reikosfarming.already";
            player.displayClientMessage(Component.translatable(why, reindeer.getName()), true);
            return null;
        }
        ReindeerSledEntity sled = Reindeer.SLED.get().create(level);
        if (sled == null) {
            return null;
        }
        float yaw = reindeer.yBodyRot;
        Vec3 at = reindeer.position().subtract(ReindeerSledEntity.forward(yaw).scale(ReindeerSledEntity.TEAM_AHEAD));
        sled.moveTo(at.x, reindeer.getY(), at.z, yaw, 0.0F);
        if (!level.noCollision(sled, sled.getBoundingBox())) {
            player.displayClientMessage(Component.translatable("sled.reikosfarming.no_room", stack.getHoverName()), true);
            return null;
        }
        sled.loadFromItem(stack);
        level.addFreshEntity(sled);
        if (!sled.hitch(reindeer, player)) {
            sled.discard();
            return null;
        }
        level.gameEvent(player, GameEvent.ENTITY_PLACE, at);
        stack.consume(1, player);
        return sled;
    }

    /** A sled full of things doesn't go inside other containers (a shulker box, a bundle, another sled). */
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
