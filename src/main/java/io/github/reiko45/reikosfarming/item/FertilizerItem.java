package io.github.reiko45.reikosfarming.item;

import io.github.reiko45.reikosfarming.crossbreeding.CropSticksBlock;
import io.github.reiko45.reikosfarming.crossbreeding.Crossbreeding;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.OptionalDispenseItemBehavior;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Fertilizer from the Compost Bin. One use works like bone meal on every plant in the 3×3 around
 * the one you click, so a whole patch grows at once. It only feeds plants (the
 * {@code reikosfarming:waterable} tag), so it never spreads grass or flowers. Dispensers can use it.
 *
 * <p>On Crop Sticks between two ripe crops that cross, it gives {@link Crossbreeding#FERTILIZER_TRIES}
 * tries at sprouting a hybrid.
 */
public class FertilizerItem extends Item {
    public static final int RADIUS = 1;

    public FertilizerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos clicked = context.getClickedPos();
        // Clicking the farmland under a crop works too.
        BlockPos center = isTarget(level, clicked, level.getBlockState(clicked)) ? clicked : clicked.above();
        if (level.isClientSide()) {
            return hasTarget(level, center) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (!fertilize((ServerLevel) level, center, context.getPlayer())) {
            return InteractionResult.PASS;
        }
        if (context.getPlayer() == null || !context.getPlayer().hasInfiniteMaterials()) {
            context.getItemInHand().shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    /** Whether {@code pos} holds a plant a dose would grow, or Crop Sticks it could cross. */
    public static boolean isTarget(Level level, BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof CropSticksBlock) {
            return !Crossbreeding.possibleCrosses(level, pos).isEmpty();
        }
        // Sick crops don't grow until they are sprayed.
        return state.is(ModTags.Blocks.WATERABLE)
                && state.getBlock() instanceof BonemealableBlock plant
                && plant.isValidBonemealTarget(level, pos, state)
                && !CropDiseases.isSick(level, pos);
    }

    private static boolean hasTarget(Level level, BlockPos center) {
        return hasTarget(level, center, RADIUS);
    }

    /** Whether any plant in the square {@code radius} blocks out from {@code center} could take a dose. */
    public static boolean hasTarget(Level level, BlockPos center, int radius) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, 0, -radius), center.offset(radius, 0, radius))) {
            if (isTarget(level, pos, level.getBlockState(pos))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Gives every plant in the 3×3 around {@code center} one dose of bone meal. Returns whether
     * any plant could take it (and so whether a fertilizer should be used up).
     */
    public static boolean fertilize(ServerLevel level, BlockPos center, @Nullable Player player) {
        return fertilize(level, center, player, RADIUS);
    }

    /** As {@link #fertilize(ServerLevel, BlockPos, Player)}, for the square {@code radius} blocks out from {@code center}. */
    public static boolean fertilize(ServerLevel level, BlockPos center, @Nullable Player player, int radius) {
        boolean any = false;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, 0, -radius), center.offset(radius, 0, radius))) {
            BlockPos target = pos.immutable();
            BlockState state = level.getBlockState(target);
            if (player != null && !level.mayInteract(player, target)) {
                continue;
            }
            if (!isTarget(level, target, state)) {
                continue;
            }
            any = true;
            level.levelEvent(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, target, 15);
            if (state.getBlock() instanceof CropSticksBlock) {
                Crossbreeding.tryCrossbreed(level, target, level.getRandom(), Crossbreeding.FERTILIZER_TRIES);
                continue;
            }
            BonemealableBlock plant = (BonemealableBlock) state.getBlock();
            if (plant.isBonemealSuccess(level, level.getRandom(), target, state)) {
                plant.performBonemeal(level, level.getRandom(), target, state);
            }
        }
        return any;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.fertilizer.hint").withStyle(ChatFormatting.GRAY));
    }

    /** Lets dispensers fertilize the patch in front of them, like they use bone meal. */
    public static void registerDispenserBehavior(Item fertilizer) {
        DispenserBlock.registerBehavior(fertilizer, new OptionalDispenseItemBehavior() {
            @Override
            protected ItemStack execute(BlockSource source, ItemStack stack) {
                BlockPos front = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
                setSuccess(fertilize(source.level(), front, null));
                if (isSuccess()) {
                    stack.shrink(1);
                }
                return stack;
            }
        });
    }
}
