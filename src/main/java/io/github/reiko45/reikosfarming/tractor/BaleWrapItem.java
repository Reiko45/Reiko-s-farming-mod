package io.github.reiko45.reikosfarming.tractor;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * A roll of Bale Wrap: stretch film that wraps {@value #WRAPS} hay bales airtight, so they ferment into haylage. Load rolls into a
 * {@link BaleWrapperEntity Bale Wrapper} with the bales, or right-click a hay bale with one to wrap it where it stands.
 */
public class BaleWrapItem extends Item {
    /** How many bales one roll wraps. */
    public static final int WRAPS = 8;

    private final WrapColor color;

    public BaleWrapItem(Properties properties, WrapColor color) {
        super(properties.durability(WRAPS));
        this.color = color;
    }

    /** The colour of its film. */
    public WrapColor color() {
        return color;
    }

    /** Right-click a hay bale with it to wrap the bale where it stands. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!level.getBlockState(pos).is(BaleWrapping.WRAPPABLE_BLOCKS)) {
            return InteractionResult.PASS;
        }
        Player player = context.getPlayer();
        ItemStack roll = context.getItemInHand();
        if (player != null && !player.mayUseItemAt(pos, context.getClickedFace(), roll)) {
            return InteractionResult.FAIL;
        }
        if (level instanceof ServerLevel serverLevel) {
            wrap(serverLevel, pos, color);
            if (player != null) {
                roll.hurtAndBreak(1, player, LivingEntity.getSlotForHand(context.getHand()));
            } else {
                roll.hurtAndBreak(1, serverLevel, null, item -> {
                });
            }
            level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Wraps the hay bale at {@code pos} in film of {@code color}: it's a Wrapped Bale now, fermenting into haylage. */
    public static void wrap(ServerLevel level, BlockPos pos, WrapColor color) {
        BlockState wrapped = BaleWrapping.wrapped(color);
        level.setBlock(pos, wrapped, Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 1.0F, 1.3F);
        level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1.0F, 0.7F);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.bale_wrap.left", stack.getMaxDamage() - stack.getDamageValue())
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.reikosfarming.bale_wrap.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
