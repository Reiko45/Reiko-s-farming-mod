package io.github.reiko45.reikosfarming.paper;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.storage.BulkContents;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * A paper packet sealed round a handful of seeds of one kind, pressed on a Paper Press with the packet frame. Packets of the
 * same seeds stack, so a slot of them holds far more seeds than a slot of seeds does. The seeds are printed on the front.
 *
 * <ul>
 *   <li>Right-click to tear it open and take the seeds out.</li>
 *   <li>Use it on farmland to scatter the whole packet over the patch around it ({@code seedPacketRadius}: 5 by 5), nearest
 *       the middle first. Any seeds left over come back to you.</li>
 * </ul>
 *
 * <p>What's inside is kept in {@code reikosfarming:bulk_contents}, as in a Seed Bag; packets hold anything a Seed Bag holds.
 */
public class SeedPacketItem extends Item {
    public SeedPacketItem(Properties properties) {
        super(properties);
    }

    /** Seeds from the seed bag tag that plant a block and have no extra data: what a packet can hold. */
    public static boolean canHold(ItemStack stack) {
        return !stack.isEmpty()
                && stack.is(ModTags.Items.SEED_BAG_SEEDS)
                && stack.getItem() instanceof BlockItem
                && stack.isComponentsPatchEmpty();
    }

    /** The seeds sealed in {@code packet}, or {@link BulkContents#EMPTY}. */
    public static BulkContents contents(ItemStack packet) {
        return packet.getOrDefault(ModRegistries.BULK_CONTENTS.get(), BulkContents.EMPTY);
    }

    /** {@code packets} packets, each holding {@code seedsEach} of the seeds in {@code seeds}. */
    public static ItemStack packet(ItemStack seeds, int seedsEach, int packets) {
        return packet(BulkContents.of(seeds.getItem(), seedsEach), packets);
    }

    /** {@code packets} packets, each holding {@code contents}. */
    public static ItemStack packet(BulkContents contents, int packets) {
        ItemStack stack = new ItemStack(Papermaking.SEED_PACKET.get(), packets);
        if (!contents.isEmpty()) {
            stack.set(ModRegistries.BULK_CONTENTS.get(), contents);
        }
        return stack;
    }

    /** "Packet of Wheat Seeds". */
    @Override
    public Component getName(ItemStack stack) {
        BulkContents contents = contents(stack);
        if (contents.isEmpty()) {
            return super.getName(stack);
        }
        return Component.translatable("item.reikosfarming.seed_packet.of", contents.stack(1).getHoverName());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        BulkContents contents = contents(stack);
        if (!contents.isEmpty()) {
            tooltip.add(Component.translatable("item.reikosfarming.seed_packet.count", contents.count()).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("item.reikosfarming.seed_packet.hint").withStyle(ChatFormatting.GRAY));
    }

    // --- Tearing it open

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack packet = player.getItemInHand(hand);
        BulkContents contents = contents(packet);
        if (contents.isEmpty()) {
            return InteractionResultHolder.pass(packet);
        }
        if (!level.isClientSide()) {
            giveBack(player, contents, contents.count());
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.3F);
            player.awardStat(Stats.ITEM_USED.get(this));
            packet.consume(1, player);
        }
        return InteractionResultHolder.sidedSuccess(packet, level.isClientSide());
    }

    /** Hands {@code count} of the packet's seeds to {@code player}, a stack at a time, dropping what doesn't fit. */
    private static void giveBack(Player player, BulkContents contents, int count) {
        int left = count;
        while (left > 0) {
            int amount = Math.min(left, contents.maxStackSize());
            player.getInventory().placeItemBackInInventory(contents.stack(amount));
            left -= amount;
        }
    }

    // --- Sowing a patch

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        ItemStack packet = context.getItemInHand();
        BulkContents contents = contents(packet);
        if (contents.isEmpty() || !(contents.item() instanceof BlockItem seed)) {
            return InteractionResult.PASS;
        }
        BlockState plant = seed.getBlock().defaultBlockState();
        @Nullable Player player = context.getPlayer();

        // Sow round the clicked soil, or the soil under the plant that was clicked.
        BlockPos center = context.getClickedPos();
        BlockState clicked = level.getBlockState(center);
        boolean onCrop = clicked.getBlock() instanceof BushBlock;
        if (onCrop) {
            center = center.below();
        }
        List<BlockPos> spots = plantableSpots(level, center, plant, player, packet);
        if (spots.isEmpty()) {
            // Clicking a field with no room left does nothing, rather than tearing the packet open.
            return onCrop || clicked.getBlock() instanceof FarmBlock ? InteractionResult.FAIL : InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        int left = contents.count();
        for (BlockPos pos : spots) {
            if (left <= 0) {
                break;
            }
            level.setBlock(pos, plant, Block.UPDATE_ALL_IMMEDIATE);
            level.gameEvent(GameEvent.BLOCK_PLACE, pos, GameEvent.Context.of(player, plant));
            left--;
        }
        if (player != null) {
            if (left > 0) {
                giveBack(player, contents, left);
            }
            player.awardStat(Stats.ITEM_USED.get(this));
        }
        packet.consume(1, player);
        SoundType sound = plant.getSoundType(level, spots.getFirst(), player);
        level.playSound(null, context.getClickedPos(), sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1.0F) / 2.0F,
                sound.getPitch() * 0.8F);
        level.playSound(null, context.getClickedPos(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8F, 1.3F);
        return InteractionResult.CONSUME;
    }

    /**
     * The empty spots in the square around {@code center} ({@code seedPacketRadius} each way) where {@code plant} can grow,
     * nearest the middle first.
     */
    public static List<BlockPos> plantableSpots(Level level, BlockPos center, BlockState plant, @Nullable Player player, ItemStack packet) {
        int radius = Config.SEED_PACKET_RADIUS.get();
        List<BlockPos> spots = new ArrayList<>();
        for (BlockPos soil : BlockPos.betweenClosed(center.offset(-radius, 0, -radius), center.offset(radius, 0, radius))) {
            BlockPos pos = soil.above();
            if (level.isEmptyBlock(pos)
                    && (player == null || player.mayUseItemAt(pos, Direction.UP, packet))
                    && plant.canSurvive(level, pos)) {
                spots.add(pos.immutable());
            }
        }
        spots.sort(Comparator.comparingInt(pos -> Math.abs(pos.getX() - center.getX()) + Math.abs(pos.getZ() - center.getZ())));
        return spots;
    }
}
