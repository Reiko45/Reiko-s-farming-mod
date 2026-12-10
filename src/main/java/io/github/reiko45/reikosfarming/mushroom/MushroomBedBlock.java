package io.github.reiko45.reikosfarming.mushroom;

import io.github.reiko45.reikosfarming.Config;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A wooden box of dark compost that mushrooms and Black Truffles grow on, in a cellar or any other
 * dark room. Right-click it with a brown or red mushroom or a Black Truffle to plant it on top.
 * Right-click it with an empty hand to see whether it is dark enough.
 */
public class MushroomBedBlock extends Block {
    public MushroomBedBlock(Properties properties) {
        super(properties);
    }

    /** Plants the mushroom or truffle in hand on top, if there is room. Other items are used as usual. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        MushroomCropBlock crop = MushroomFarm.cropFor(stack);
        if (crop == null) {
            // An empty hand shows the light; anything else (a torch, a block) is placed or used as usual.
            return stack.isEmpty() ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        BlockPos above = pos.above();
        if (!level.isEmptyBlock(above) || !player.mayUseItemAt(above, hit.getDirection(), stack)) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            BlockState planted = crop.getStateForAge(0);
            level.setBlock(above, planted, Block.UPDATE_ALL);
            level.playSound(null, above, SoundEvents.FUNGUS_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.gameEvent(GameEvent.BLOCK_PLACE, above, GameEvent.Context.of(player, planted));
            player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
            stack.consume(1, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Says how bright it is above the bed, and how dark mushrooms and truffles need it. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            player.displayClientMessage(Component.translatable("block.reikosfarming.mushroom_bed.light",
                    MushroomCropBlock.lightAt(level, pos.above()), Config.MUSHROOM_MAX_LIGHT.get(), Config.TRUFFLE_MAX_LIGHT.get()), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.mushroom_bed.hint").withStyle(ChatFormatting.GRAY));
    }
}
