package io.github.reiko45.reikosfarming.sewing;

import io.github.reiko45.reikosfarming.Config;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * Down Pillows on beds: putting one at the head of a bed, taking it off again, and waking up well rested on it. A pillow on a bed
 * is a {@link PillowBlock} in the space over the bed's head half, or, when a quilt is spread over the bed, part of the quilt's
 * head half ({@link QuiltBlock#PILLOW}); right-clicking and sneak-right-clicking the bed are handled in {@link Quilts}.
 */
public final class Pillows {
    private Pillows() {
    }

    /** The head half of the bed {@code bedPos} is part of. */
    private static BlockPos headOf(BlockPos bedPos, BlockState bed) {
        return bed.getValue(BedBlock.PART) == BedPart.HEAD ? bedPos : bedPos.relative(bed.getValue(BedBlock.FACING));
    }

    /**
     * Puts a pillow (in the colours on {@code stack}) at the head of the bed at {@code bedPos}, using one up unless {@code player}
     * is in creative. Fails if the bed already has one, or there's something else in the way. Returns whether it put it there.
     */
    public static boolean putOn(Level level, BlockPos bedPos, ItemStack stack, @Nullable Player player) {
        BlockState bed = level.getBlockState(bedPos);
        if (!(bed.getBlock() instanceof BedBlock)) {
            return false;
        }
        Direction facing = bed.getValue(BedBlock.FACING);
        BlockPos head = headOf(bedPos, bed);
        if (!(level.getBlockState(head).getBlock() instanceof BedBlock)) {
            return false;
        }
        BlockPos space = head.above();
        BlockState there = level.getBlockState(space);
        boolean quilted = QuiltBlock.isSpread(there) && there.getValue(QuiltBlock.PART) == QuiltBlock.Part.HEAD;
        if (quilted ? there.getValue(QuiltBlock.PILLOW) : !there.canBeReplaced()) {
            return false;
        }
        if (player != null && (!player.mayUseItemAt(space, Direction.UP, stack) || !level.mayInteract(player, bedPos))) {
            return false;
        }
        if (level.isClientSide) {
            return true;
        }
        FabricColors colors = FabricColors.of(stack);
        if (quilted) {
            level.setBlock(space, there.setValue(QuiltBlock.PILLOW, true), Block.UPDATE_ALL);
            if (level.getBlockEntity(space) instanceof FabricBlockEntity quilt) {
                quilt.setPillow(colors);
            }
        } else {
            level.setBlock(space, Sewing.PILLOW.get().defaultBlockState().setValue(PillowBlock.FACING, facing)
                    .setValue(PillowBlock.PART, PillowBlock.Part.BED), Block.UPDATE_ALL);
            if (level.getBlockEntity(space) instanceof FabricBlockEntity pillow) {
                pillow.setColors(colors);
            }
        }
        level.playSound(null, space, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 1.0F, 1.1F);
        level.gameEvent(player, GameEvent.BLOCK_PLACE, space);
        if (player == null || !player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return true;
    }

    /** The colours of the pillow at the head of the bed at {@code bedPos}, or null if it has none. */
    @Nullable
    public static FabricColors pillowOn(Level level, BlockPos bedPos) {
        BlockState bed = level.getBlockState(bedPos);
        if (!(bed.getBlock() instanceof BedBlock)) {
            return null;
        }
        BlockPos space = headOf(bedPos, bed).above();
        BlockState there = level.getBlockState(space);
        if (!(level.getBlockEntity(space) instanceof FabricBlockEntity fabric)) {
            return null;
        }
        if (PillowBlock.isOnBed(there)) {
            return fabric.getColors();
        }
        return QuiltBlock.isSpread(there) && there.getValue(QuiltBlock.PILLOW) ? fabric.getPillow() : null;
    }

    /** Whether the bed at {@code bedPos} has a pillow at its head. */
    public static boolean hasPillow(Level level, BlockPos bedPos) {
        return pillowOn(level, bedPos) != null;
    }

    /** Takes the pillow off the head of the bed at {@code bedPos} and returns it, or nothing if the bed has none. */
    public static ItemStack takeOff(Level level, BlockPos bedPos) {
        FabricColors colors = pillowOn(level, bedPos);
        if (colors == null) {
            return ItemStack.EMPTY;
        }
        BlockState bed = level.getBlockState(bedPos);
        BlockPos space = headOf(bedPos, bed).above();
        BlockState there = level.getBlockState(space);
        if (PillowBlock.isOnBed(there)) {
            level.setBlock(space, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        } else if (level.getBlockEntity(space) instanceof FabricBlockEntity quilt) {
            quilt.setPillow(null);
            level.setBlock(space, there.setValue(QuiltBlock.PILLOW, false), Block.UPDATE_ALL);
        }
        level.playSound(null, space, SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 1.0F, 1.2F);
        return PillowBlock.item(colors);
    }

    /**
     * Gives {@code player} the rest of a night on a Down Pillow: {@link WellRestedEffect Well Rested} for {@code pillowRestTime},
     * saying so if {@code say}. Waking up in the morning in a bed with a pillow on it does this (see {@link Quilts#onWakeUp}).
     * Returns whether it did: not if pillows are turned off.
     */
    public static boolean rest(Player player, boolean say) {
        int time = Config.PILLOW_REST_TIME.get();
        if (time <= 0) {
            return false;
        }
        player.addEffect(new MobEffectInstance(Sewing.WELL_RESTED, time, 0));
        if (say) {
            player.displayClientMessage(Component.translatable("block.reikosfarming.down_pillow.rested"), true);
        }
        return true;
    }
}
