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
 * Quilts on beds: spreading one over a bed, folding it up again, and waking up warm under it. Down Pillows go on beds here too
 * (see {@link Pillows}): a bed's right-click is handled once, for both.
 */
public final class Quilts {
    private Quilts() {
    }

    /**
     * Right-clicking a bed with a quilt spreads it over the bed, and with a Down Pillow puts the pillow at its head (before the bed
     * gets a chance to put you to sleep). Sneaking and right-clicking a bed with an empty hand folds up its quilt and hands it to
     * you, or, once it has none, its pillow.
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
        if (held.getItem() instanceof BlockItem item && item.getBlock() instanceof PillowBlock) {
            event.setCanceled(true);
            event.setCancellationResult(Pillows.putOn(level, pos, held, player) ? InteractionResult.sidedSuccess(level.isClientSide)
                    : InteractionResult.FAIL);
            return;
        }
        if (event.getHand() == InteractionHand.MAIN_HAND && player.isSecondaryUseActive() && held.isEmpty()
                && player.getOffhandItem().isEmpty() && (quiltOn(level, pos) != null || Pillows.hasPillow(level, pos))) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
            if (!level.isClientSide) {
                // The quilt comes off first, then the pillow under it.
                ItemStack taken = quiltOn(level, pos) != null ? takeOff(level, pos) : Pillows.takeOff(level, pos);
                if (!taken.isEmpty()) {
                    player.setItemInHand(InteractionHand.MAIN_HAND, taken);
                }
            }
        }
    }

    /** The foot half of the bed {@code bedPos} is part of. */
    private static BlockPos footOf(BlockPos bedPos, BlockState bed) {
        return bed.getValue(BedBlock.PART) == BedPart.FOOT ? bedPos : bedPos.relative(bed.getValue(BedBlock.FACING).getOpposite());
    }

    /**
     * Spreads a quilt (of {@code quilt}'s pattern, in the colours on {@code stack}, down-filled if it is) over the bed at
     * {@code bedPos}, using one up unless {@code player} is in creative. Fails if there's no room over the bed or the bed already
     * has one. A Down Pillow at the head of the bed stays there, on the quilt's head half. Returns whether it spread it.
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
        BlockState overHead = level.getBlockState(head.above());
        boolean pillowed = PillowBlock.isOnBed(overHead);
        if (!level.getBlockState(foot.above()).canBeReplaced() || !pillowed && !overHead.canBeReplaced()
                || player != null && (!player.mayUseItemAt(foot.above(), Direction.UP, stack) || !level.mayInteract(player, bedPos))) {
            return false;
        }
        if (level.isClientSide) {
            return true;
        }
        FabricColors colors = FabricColors.of(stack);
        boolean down = stack.has(Sewing.DOWN_FILLED.get());
        FabricColors pillow = pillowed ? FabricBlockEntity.colorsAt(level, head.above()) : null;
        BlockState base = quilt.defaultBlockState().setValue(QuiltBlock.FACING, facing);
        level.setBlock(foot.above(), base.setValue(QuiltBlock.PART, QuiltBlock.Part.FOOT), Block.UPDATE_ALL);
        level.setBlock(head.above(), base.setValue(QuiltBlock.PART, QuiltBlock.Part.HEAD).setValue(QuiltBlock.PILLOW, pillowed),
                Block.UPDATE_ALL);
        for (BlockPos half : new BlockPos[] {foot.above(), head.above()}) {
            if (level.getBlockEntity(half) instanceof FabricBlockEntity fabric) {
                fabric.setDownFilled(down);
                fabric.setColors(colors);
            }
        }
        if (pillow != null && level.getBlockEntity(head.above()) instanceof FabricBlockEntity fabric) {
            fabric.setPillow(pillow);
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

    /**
     * Folds up the quilt over the bed at {@code bedPos} and returns it, or nothing if the bed has none. A pillow on its head half
     * stays on the bed.
     */
    public static ItemStack takeOff(Level level, BlockPos bedPos) {
        BlockPos foot = quiltOn(level, bedPos);
        if (foot == null || !(level.getBlockEntity(foot) instanceof FabricBlockEntity fabric)) {
            return ItemStack.EMPTY;
        }
        ItemStack quilt = fabric.asItem();
        BlockState state = level.getBlockState(foot);
        BlockPos head = foot.relative(QuiltBlock.pairDirection(state));
        FabricColors pillow = null;
        if (level.getBlockEntity(head) instanceof FabricBlockEntity headHalf && headHalf.getPillow() != null) {
            // Off the quilt first, so the head half doesn't drop it as it goes.
            pillow = headHalf.getPillow();
            headHalf.setPillow(null);
        }
        // Without drops: the quilt goes to whoever folded it. The foot half first, as only the foot drops the quilt: the head
        // half falls away by itself, dropping nothing.
        level.setBlock(foot, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        if (QuiltBlock.isSpread(level.getBlockState(head))) {
            level.setBlock(head, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        }
        if (pillow != null && level.getBlockState(head).canBeReplaced()) {
            // The pillow lies on at the head of the bed.
            level.setBlock(head, Sewing.PILLOW.get().defaultBlockState().setValue(PillowBlock.FACING, state.getValue(QuiltBlock.FACING))
                    .setValue(PillowBlock.PART, PillowBlock.Part.BED), Block.UPDATE_ALL);
            if (level.getBlockEntity(head) instanceof FabricBlockEntity pillowBlock) {
                pillowBlock.setColors(pillow);
            }
        } else if (pillow != null) {
            Block.popResource(level, head, PillowBlock.item(pillow));
        }
        level.playSound(null, foot, SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 1.0F, 1.1F);
        return quilt;
    }

    /** Whether the quilt spread over the bed at {@code bedPos} is filled with down. */
    public static boolean isDownQuilted(Level level, BlockPos bedPos) {
        BlockPos foot = quiltOn(level, bedPos);
        return foot != null && level.getBlockEntity(foot) instanceof FabricBlockEntity fabric && fabric.isDownFilled();
    }

    /** Whether the bed at {@code bedPos} has a quilt spread over it. */
    public static boolean isQuilted(Level level, BlockPos bedPos) {
        return quiltOn(level, bedPos) != null;
    }

    /**
     * Waking up in the morning (not getting up in the night) in a bed with a quilt on it, you're warm all through: Warmth II
     * for {@code quiltWarmthTime}, against the cold out in the snow, or Warmth III under a down-filled quilt. With a Down Pillow
     * on the bed you wake up well rested as well (see {@link Pillows#rest}).
     */
    public static void onWakeUp(PlayerWakeUpEvent event) {
        Player player = event.getEntity();
        if (event.wakeImmediately() || player.level().isClientSide) {
            return;
        }
        Optional<BlockPos> bed = player.getSleepingPos();
        if (bed.isEmpty()) {
            return;
        }
        Level level = player.level();
        boolean warm = isQuilted(level, bed.get()) && warmUp(player, isDownQuilted(level, bed.get()), false);
        boolean rested = Pillows.hasPillow(level, bed.get()) && Pillows.rest(player, false);
        if (warm || rested) {
            player.displayClientMessage(Component.translatable(warm && rested ? "block.reikosfarming.down_pillow.rested_and_warm"
                    : rested ? "block.reikosfarming.down_pillow.rested"
                    : isDownQuilted(level, bed.get()) ? "block.reikosfarming.quilt.warm_down" : "block.reikosfarming.quilt.warm"), true);
        }
    }

    /** Gives {@code player} the warmth of a night under a quilt. */
    public static void warmUp(Player player) {
        warmUp(player, false, true);
    }

    /**
     * Gives {@code player} the warmth of a night under a quilt (a down-filled one if {@code down}: a level warmer), saying so if
     * {@code say}. Returns whether it did: not if quilts are turned off.
     */
    public static boolean warmUp(Player player, boolean down, boolean say) {
        int time = Config.QUILT_WARMTH_TIME.get();
        if (time <= 0) {
            return false;
        }
        player.addEffect(new MobEffectInstance(Knitting.WARMTH, time, down ? 2 : 1));
        if (say) {
            player.displayClientMessage(Component.translatable(down ? "block.reikosfarming.quilt.warm_down" : "block.reikosfarming.quilt.warm"), true);
        }
        return true;
    }
}
