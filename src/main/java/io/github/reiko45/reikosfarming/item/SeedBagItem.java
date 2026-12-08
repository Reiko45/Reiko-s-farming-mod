package io.github.reiko45.reikosfarming.item;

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
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * A leather bag that holds up to {@link #STACKS} stacks of one kind of seed and plants a 3x3
 * patch in one click.
 *
 * <p>Fill it like a bundle: in your inventory, pick up seeds and right-click them onto the bag,
 * or pick up the bag and right-click it onto seeds. Right-clicking the bag with nothing held
 * takes a stack back out. Then use it on farmland (or on a crop growing in farmland) to plant
 * every empty spot around it.
 */
public class SeedBagItem extends Item {
    /** 512 wheat seeds, for example. */
    public static final int STACKS = 8;
    /** Plants a (2 * RADIUS + 1) square: 3x3. */
    public static final int RADIUS = 1;
    private static final int BAR_COLOR = 0x8CB33F;

    public SeedBagItem(Properties properties) {
        super(properties);
    }

    /** Seeds from the seed bag tag that plant a block and have no extra data. */
    public static boolean canHold(ItemStack stack) {
        return !stack.isEmpty()
                && stack.is(ModTags.Items.SEED_BAG_SEEDS)
                && stack.getItem() instanceof BlockItem
                && stack.isComponentsPatchEmpty();
    }

    public static BulkContents getContents(ItemStack bag) {
        return bag.getOrDefault(ModRegistries.BULK_CONTENTS.get(), BulkContents.EMPTY);
    }

    public static void setContents(ItemStack bag, BulkContents contents) {
        if (contents.isEmpty()) {
            // Empty bags carry no data, so they all look the same and stack in creative menus.
            bag.remove(ModRegistries.BULK_CONTENTS.get());
        } else {
            bag.set(ModRegistries.BULK_CONTENTS.get(), contents);
        }
    }

    /** Puts as many of {@code seeds} as fit into the bag and returns how many. Does not change {@code seeds}. */
    public static int add(ItemStack bag, ItemStack seeds) {
        BulkContents contents = getContents(bag);
        if (!canHold(seeds) || !contents.canMerge(seeds)) {
            return 0;
        }
        int moved = Math.min(seeds.getCount(), contents.capacity(STACKS, seeds) - contents.count());
        if (moved > 0) {
            setContents(bag, BulkContents.of(seeds.getItem(), contents.count() + moved));
        }
        return Math.max(moved, 0);
    }

    /** Takes one stack of seeds out of the bag. */
    public static ItemStack removeStack(ItemStack bag) {
        BulkContents contents = getContents(bag);
        ItemStack taken = contents.take(contents.maxStackSize());
        if (!taken.isEmpty()) {
            setContents(bag, contents.withCount(contents.count() - taken.getCount()));
        }
        return taken;
    }

    // --- Filling and emptying in the inventory, like a bundle

    /** The bag is held on the cursor and right-clicked onto a slot. */
    @Override
    public boolean overrideStackedOnOther(ItemStack bag, Slot slot, ClickAction action, Player player) {
        if (bag.getCount() != 1 || action != ClickAction.SECONDARY) {
            return false;
        }
        ItemStack inSlot = slot.getItem();
        if (inSlot.isEmpty()) {
            // Empty slot: put a stack of seeds into it. An empty bag is put down as usual.
            ItemStack out = removeStack(bag);
            if (out.isEmpty()) {
                return false;
            }
            ItemStack left = slot.safeInsert(out);
            add(bag, left);
            playRemoveSound(player);
            return true;
        }
        if (!canHold(inSlot)) {
            // Anything else: normal inventory behaviour (swap).
            return false;
        }
        BulkContents contents = getContents(bag);
        if (contents.canMerge(inSlot)) {
            int space = contents.capacity(STACKS, inSlot) - contents.count();
            ItemStack taken = slot.safeTake(inSlot.getCount(), space, player);
            if (!taken.isEmpty()) {
                add(bag, taken);
                playInsertSound(player);
            }
        }
        // Different seeds than the bag holds: do nothing rather than swap them.
        return true;
    }

    /** Something on the cursor is right-clicked onto the bag in its slot. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack bag, ItemStack other, Slot slot, ClickAction action,
            Player player, SlotAccess access) {
        if (bag.getCount() != 1 || action != ClickAction.SECONDARY || !slot.allowModification(player)) {
            return false;
        }
        if (other.isEmpty()) {
            // Empty cursor: take a stack out. An empty bag is picked up as usual.
            ItemStack out = removeStack(bag);
            if (out.isEmpty()) {
                return false;
            }
            access.set(out);
            playRemoveSound(player);
            return true;
        }
        if (!canHold(other)) {
            return false;
        }
        int moved = add(bag, other);
        if (moved > 0) {
            other.shrink(moved);
            playInsertSound(player);
        }
        return true;
    }

    // --- Planting

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        ItemStack bag = context.getItemInHand();
        BulkContents contents = getContents(bag);
        if (contents.isEmpty() || !(contents.item() instanceof BlockItem seed)) {
            return InteractionResult.PASS;
        }
        BlockState plant = seed.getBlock().defaultBlockState();
        @Nullable Player player = context.getPlayer();

        // Plant on the clicked block, or on the soil under the plant that was clicked.
        BlockPos center = context.getClickedPos();
        if (level.getBlockState(center).getBlock() instanceof BushBlock) {
            center = center.below();
        }

        List<BlockPos> spots = plantableSpots(level, center, plant, player, bag);
        if (spots.isEmpty()) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        boolean free = player != null && player.hasInfiniteMaterials();
        int left = contents.count();
        int planted = 0;
        for (BlockPos pos : spots) {
            if (!free && left <= 0) {
                break;
            }
            level.setBlock(pos, plant, 11);
            level.gameEvent(GameEvent.BLOCK_PLACE, pos, GameEvent.Context.of(player, plant));
            planted++;
            if (!free) {
                left--;
            }
        }
        setContents(bag, contents.withCount(left));

        SoundType sound = plant.getSoundType(level, spots.getFirst(), player);
        level.playSound(null, context.getClickedPos(), sound.getPlaceSound(), SoundSource.BLOCKS,
                (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
        if (player != null) {
            player.awardStat(Stats.ITEM_USED.get(this));
        }
        return planted > 0 ? InteractionResult.CONSUME : InteractionResult.PASS;
    }

    /**
     * The empty spots in the square around {@code center} where {@code plant} can grow, nearest
     * the middle first, so a nearly empty bag plants the middle.
     */
    public static List<BlockPos> plantableSpots(Level level, BlockPos center, BlockState plant,
            @Nullable Player player, ItemStack bag) {
        List<BlockPos> spots = new ArrayList<>();
        for (BlockPos soil : BlockPos.betweenClosed(center.offset(-RADIUS, 0, -RADIUS), center.offset(RADIUS, 0, RADIUS))) {
            BlockPos pos = soil.above();
            if (level.isEmptyBlock(pos)
                    && (player == null || player.mayUseItemAt(pos, Direction.UP, bag))
                    && plant.canSurvive(level, pos)) {
                spots.add(pos.immutable());
            }
        }
        spots.sort(Comparator.comparingInt(pos -> Math.abs(pos.getX() - center.getX()) + Math.abs(pos.getZ() - center.getZ())));
        return spots;
    }

    // --- Fill bar and tooltip

    @Override
    public boolean isBarVisible(ItemStack bag) {
        return !getContents(bag).isEmpty();
    }

    @Override
    public int getBarWidth(ItemStack bag) {
        BulkContents contents = getContents(bag);
        return Mth.clamp(Math.round(13.0F * contents.count() / contents.capacity(STACKS, ItemStack.EMPTY)), 1, 13);
    }

    @Override
    public int getBarColor(ItemStack bag) {
        return BAR_COLOR;
    }

    @Override
    public void appendHoverText(ItemStack bag, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        BulkContents contents = getContents(bag);
        if (contents.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.reikosfarming.empty").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("item.reikosfarming.seed_bag.contents",
                    contents.itemName(), contents.count(), contents.capacity(STACKS, ItemStack.EMPTY))
                    .withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("item.reikosfarming.seed_bag.hint").withStyle(ChatFormatting.DARK_GRAY));
    }

    private static void playInsertSound(Player player) {
        player.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
    }

    private static void playRemoveSound(Player player) {
        player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
    }
}
