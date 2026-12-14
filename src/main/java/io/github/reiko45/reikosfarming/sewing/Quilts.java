package io.github.reiko45.reikosfarming.sewing;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;

/**
 * Quilts on beds: spreading one over a bed, folding it up again, and waking up warm under it.
 */
public final class Quilts {
    private Quilts() {
    }

    /**
     * Right-clicking a bed with a quilt spreads it over the bed (before the bed gets a chance to put you to sleep). Sneaking and
     * right-clicking a bed with a quilt on it, with an empty hand, folds it up and hands it to you.
     */
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BedBlock)) {
            return;
        }
        Player player = event.getEntity();
        ItemStack held = event.getItemStack();
        if (held.getItem() instanceof BlockItem item && item.getBlock() instanceof QuiltBlock quilt) {
            event.setCanceled(true);
            event.setCancellationResult(spread(level, pos, quilt, held, player) ? InteractionResult.sidedSuccess(level.isClientSide)
                    : InteractionResult.FAIL);
            return;
        }
        if (event.getHand() == InteractionHand.MAIN_HAND && player.isSecondaryUseActive() && held.isEmpty()
                && player.getOffhandItem().isEmpty() && quiltOn(level, pos) != null) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
            if (!level.isClientSide) {
                ItemStack quilt = takeOff(level, pos);
                if (!quilt.isEmpty()) {
                    player.setItemInHand(InteractionHand.MAIN_HAND, quilt);
                }
            }
        }
    }

    /** The foot half of the bed {@code bedPos} is part of. */
    private static BlockPos footOf(BlockPos bedPos, BlockState bed) {
        return bed.getValue(BedBlock.PART) == BedPart.FOOT ? bedPos : bedPos.relative(bed.getValue(BedBlock.FACING).getOpposite());
    }

    /**
     * Spreads a quilt (of {@code quilt}'s pattern, in the colours on {@code stack}) over the bed at {@code bedPos}, using one up
     * unless {@code player} is in creative. Fails if there's no room over the bed or the bed already has one. Returns whether it
     * spread it.
     */
    public static boolean spread(Level level, BlockPos bedPos, QuiltBlock quilt, ItemStack stack, @Nullable Player player) {
        BlockState bed = level.getBlockState(bedPos);
        if (!(bed.getBlock() instanceof BedBlock)) {
            return false;
        }
        Direction facing = bed.getValue(BedBlock.FACING);
        BlockPos foot = footOf(bedPos, bed);
        BlockPos head = foot.relative(facing);
        BlockState headBed = level.getBlockState(head);
        if (!(headBed.getBlock() instanceof BedBlock) || headBed.getValue(BedBlock.PART) != BedPart.HEAD) {
            return false;
        }
        if (!level.getBlockState(foot.above()).canBeReplaced() || !level.getBlockState(head.above()).canBeReplaced()
                || player != null && (!player.mayUseItemAt(foot.above(), Direction.UP, stack) || !level.mayInteract(player, bedPos))) {
            return false;
        }
        if (level.isClientSide) {
            return true;
        }
        FabricColors colors = FabricColors.of(stack);
        BlockState base = quilt.defaultBlockState().setValue(QuiltBlock.FACING, facing);
        level.setBlock(foot.above(), base.setValue(QuiltBlock.PART, QuiltBlock.Part.FOOT), Block.UPDATE_ALL);
        level.setBlock(head.above(), base.setValue(QuiltBlock.PART, QuiltBlock.Part.HEAD), Block.UPDATE_ALL);
        for (BlockPos half : new BlockPos[] {foot.above(), head.above()}) {
            if (level.getBlockEntity(half) instanceof FabricBlockEntity fabric) {
                fabric.setColors(colors);
            }
        }
        level.playSound(null, foot, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 1.0F, 0.9F);
        level.gameEvent(player, GameEvent.BLOCK_PLACE, foot.above());
        if (player == null || !player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return true;
    }

    /** The foot half of the quilt spread over the bed at {@code bedPos}, or null if it has none. */
    @Nullable
    public static BlockPos quiltOn(Level level, BlockPos bedPos) {
        BlockState bed = level.getBlockState(bedPos);
        if (!(bed.getBlock() instanceof BedBlock)) {
            return null;
        }
        BlockPos foot = footOf(bedPos, bed).above();
        return QuiltBlock.isSpread(level.getBlockState(foot)) ? foot : null;
    }

    /** Folds up the quilt over the bed at {@code bedPos} and returns it, or nothing if the bed has none. */
    public static ItemStack takeOff(Level level, BlockPos bedPos) {
        BlockPos foot = quiltOn(level, bedPos);
        if (foot == null || !(level.getBlockEntity(foot) instanceof FabricBlockEntity fabric)) {
            return ItemStack.EMPTY;
        }
        ItemStack quilt = fabric.asItem();
        BlockState state = level.getBlockState(foot);
        BlockPos head = foot.relative(QuiltBlock.pairDirection(state));
        // Without drops: the quilt goes to whoever folded it. The foot half first, as only the foot drops the quilt: the head
        // half falls away by itself, dropping nothing.
        level.setBlock(foot, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        if (QuiltBlock.isSpread(level.getBlockState(head))) {
            level.setBlock(head, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        }
        level.playSound(null, foot, SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 1.0F, 1.1F);
        return quilt;
    }

    /** Whether the bed at {@code bedPos} has a quilt spread over it. */
    public static boolean isQuilted(Level level, BlockPos bedPos) {
        return quiltOn(level, bedPos) != null;
    }

    /**
     * Waking up in the morning (not getting up in the night) in a bed with a quilt on it, you're warm all through: Warmth II
     * for {@code quiltWarmthTime}, against the cold out in the snow.
     */
    public static void onWakeUp(PlayerWakeUpEvent event) {
        Player player = event.getEntity();
        if (event.wakeImmediately() || player.level().isClientSide) {
            return;
        }
        Optional<BlockPos> bed = player.getSleepingPos();
        if (bed.isPresent() && isQuilted(player.level(), bed.get())) {
            warmUp(player);
        }
    }

    /** Gives {@code player} the warmth of a night under a quilt. */
    public static void warmUp(Player player) {
        int time = Config.QUILT_WARMTH_TIME.get();
        if (time > 0) {
            player.addEffect(new MobEffectInstance(Knitting.WARMTH, time, 1));
            player.displayClientMessage(Component.translatable("block.reikosfarming.quilt.warm"), true);
        }
    }
}
