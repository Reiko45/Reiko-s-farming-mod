package io.github.reiko45.reikosfarming.icehouse;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * A long-toothed saw for cutting blocks out of a frozen pond. Right-click ice to cut it out as a block of ice: the water
 * underneath stays, so where it's cold enough to snow the pond freezes over again and can be cut again. Packed ice and blue
 * ice cut out whole too. Each cut wears the saw by one.
 */
public class IceSawItem extends Item {
    public IceSawItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (!state.is(IceHouse.SAWABLE_ICE)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            cut(level, pos, state, context.getPlayer());
            Player player = context.getPlayer();
            if (player != null) {
                context.getItemInHand().hurtAndBreak(1, player, LivingEntity.getSlotForHand(context.getHand()));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * Cuts the ice at {@code pos} out as an item, leaving water where plain ice had water or ground under it (as breaking it
     * would), and air otherwise. Returns the block of ice cut out.
     */
    public static ItemStack cut(Level level, BlockPos pos, BlockState state, Player player) {
        ItemStack block = new ItemStack(state.getBlock().asItem());
        if (block.isEmpty()) {
            block = new ItemStack(Items.ICE);
        }
        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(state));
        BlockState below = level.getBlockState(pos.below());
        boolean water = state.is(Blocks.ICE) && !level.dimensionType().ultraWarm() && (below.blocksMotion() || below.liquid());
        level.setBlockAndUpdate(pos, water ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState());
        level.gameEvent(player, GameEvent.BLOCK_DESTROY, pos);
        level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.4F, 1.6F);
        Block.popResource(level, pos, block.copy());
        return block;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.ice_saw.hint").withStyle(ChatFormatting.GRAY));
    }
}
