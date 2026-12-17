package io.github.reiko45.reikosfarming.plough;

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
 * A horse-drawn tool, ready to use (see {@link HorseImplementEntity}): right-click the ground to set it down there, or a horse,
 * donkey, mule or camel to hitch it on (see {@link HorseImplements#hitch}).
 */
public class HorseImplementItem extends Item {
    private final Supplier<? extends EntityType<? extends HorseImplementEntity>> entityType;

    public HorseImplementItem(Properties properties, Supplier<? extends EntityType<? extends HorseImplementEntity>> entityType) {
        super(properties);
        this.entityType = entityType;
    }

    /** The kind of entity it is, set down or hitched. */
    public EntityType<? extends HorseImplementEntity> entityType() {
        return entityType.get();
    }

    /** Sets it down on the block clicked, raised, its front pointing the way the player looks. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        Vec3 at = Vec3.atBottomCenterOf(pos);
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        Player player = context.getPlayer();
        HorseImplementEntity tool = entityType().create(level);
        if (tool == null) {
            return InteractionResult.FAIL;
        }
        float yaw = player != null ? player.getYRot() : 0.0F;
        tool.moveTo(at.x, at.y, at.z, yaw, 0.0F);
        ItemStack stack = context.getItemInHand();
        if (!level.noCollision(tool, tool.getBoundingBox())) {
            if (player != null) {
                player.displayClientMessage(Component.translatable("wagon.reikosfarming.no_room", stack.getHoverName()), true);
            }
            return InteractionResult.FAIL;
        }
        tool.loadFromItem(stack);
        level.addFreshEntity(tool);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.WOOD_PLACE, SoundSource.NEUTRAL, 1.0F, 0.8F);
        level.gameEvent(player, GameEvent.ENTITY_PLACE, at);
        stack.consume(1, player);
        return InteractionResult.CONSUME;
    }

    /** Lists what's kept in it (a seeder's seeds), then how to use it. */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        AttachmentItem.appendContents(stack, tooltip);
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
