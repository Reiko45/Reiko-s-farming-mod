package io.github.reiko45.reikosfarming.grain;

import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.storage.BulkContents;
import io.github.reiko45.reikosfarming.tractor.Combines;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * A burlap Grain Sack: {@value #STACKS} stacks of one threshed grain (wheat, rye, barley, oats, spelt, rice or sorghum), all of
 * one quality, so a sack of gold wheat stays gold. The tractor's combine fills them as it threshes; they fill by hand too.
 *
 * <ul>
 *   <li>Right-click it in the air to take a stack out into your inventory.</li>
 *   <li>Sneak and right-click a chest, a Grain Mill, a Silo or any other storage to pour it in.</li>
 *   <li>In your inventory it works like a bundle: right-click grain onto it to put it in, and right-click it with an empty
 *       hand to take a stack out.</li>
 * </ul>
 *
 * <p>Empty sacks stack; a filled one doesn't. What's in it is kept as {@link BulkContents}, like a Seed Bag's seeds.
 */
public class GrainSackItem extends Item {
    /** 256 wheat, for example. */
    public static final int STACKS = 4;
    private static final int BAR_COLOR = 0xE0C060;

    public GrainSackItem(Properties properties) {
        super(properties);
    }

    /** Threshed grain from the sack's tag, plain or of a quality, with no other data. */
    public static boolean canHold(ItemStack stack) {
        return !stack.isEmpty() && stack.is(Combines.SACK_GRAINS) && !(stack.getItem() instanceof GrainSackItem)
                && CropQuality.isPlainOrQuality(stack);
    }

    public static BulkContents getContents(ItemStack sack) {
        return sack.getOrDefault(ModRegistries.BULK_CONTENTS.get(), BulkContents.EMPTY);
    }

    public static boolean isEmpty(ItemStack sack) {
        return getContents(sack).isEmpty();
    }

    /** Puts {@code contents} in {@code sack}. A filled sack stops stacking; an empty one carries no data, and stacks again. */
    public static void setContents(ItemStack sack, BulkContents contents) {
        if (contents.isEmpty()) {
            sack.remove(ModRegistries.BULK_CONTENTS.get());
            // Back to the item's own stack size (removing the component would leave it at 1), so it stacks with new sacks.
            sack.set(DataComponents.MAX_STACK_SIZE, sack.getItem().components().getOrDefault(DataComponents.MAX_STACK_SIZE, 1));
        } else {
            sack.set(ModRegistries.BULK_CONTENTS.get(), contents);
            sack.set(DataComponents.MAX_STACK_SIZE, 1);
        }
    }

    /** How many more of {@code grain} fit in {@code sack}: none if it holds another grain or quality, or isn't a single sack. */
    public static int roomFor(ItemStack sack, ItemStack grain) {
        BulkContents contents = getContents(sack);
        if (sack.getCount() != 1 || !canHold(grain) || !contents.canMerge(grain)) {
            return 0;
        }
        return Math.max(0, contents.capacity(STACKS, grain) - contents.count());
    }

    /** Puts as many of {@code grain} as fit into the single {@code sack} and returns how many. Does not change {@code grain}. */
    public static int add(ItemStack sack, ItemStack grain) {
        int moved = Math.min(grain.getCount(), roomFor(sack, grain));
        if (moved > 0) {
            setContents(sack, BulkContents.of(grain, getContents(sack).count() + moved));
        }
        return moved;
    }

    /** Takes one stack of grain out of the sack. */
    public static ItemStack removeStack(ItemStack sack) {
        BulkContents contents = getContents(sack);
        ItemStack taken = contents.take(contents.maxStackSize());
        if (!taken.isEmpty()) {
            setContents(sack, contents.withCount(contents.count() - taken.getCount()));
        }
        return taken;
    }

    /** Pours as much of {@code sack} as fits into {@code storage}, and returns how many went in. */
    public static int emptyInto(ItemStack sack, IItemHandler storage) {
        int moved = 0;
        BulkContents contents = getContents(sack);
        while (!contents.isEmpty()) {
            ItemStack out = contents.take(contents.maxStackSize());
            ItemStack left = ItemHandlerHelper.insertItemStacked(storage, out, false);
            int went = out.getCount() - left.getCount();
            if (went <= 0) {
                break;
            }
            moved += went;
            contents = contents.withCount(contents.count() - went);
        }
        setContents(sack, contents);
        return moved;
    }

    // --- Using it

    /** Right-click in the air takes a stack out into your inventory. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack sack = player.getItemInHand(hand);
        if (sack.getCount() != 1 || isEmpty(sack)) {
            return InteractionResultHolder.pass(sack);
        }
        if (!level.isClientSide()) {
            ItemStack out = removeStack(sack);
            player.getInventory().placeItemBackInInventory(out);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BUNDLE_REMOVE_ONE, SoundSource.PLAYERS, 0.8F, 0.9F);
        }
        return InteractionResultHolder.sidedSuccess(sack, level.isClientSide());
    }

    /** Sneak and right-click storage to pour the sack into it. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        IItemHandler storage = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, context.getClickedFace());
        if (storage == null) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        ItemStack sack = context.getItemInHand();
        if (sack.getCount() != 1 || isEmpty(sack)) {
            player.displayClientMessage(Component.translatable("item.reikosfarming.grain_sack.nothing_to_empty"), true);
            return InteractionResult.CONSUME;
        }
        int moved = emptyInto(sack, storage);
        Component where = level.getBlockState(pos).getBlock().getName();
        if (moved > 0) {
            level.playSound(null, pos, SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.PLAYERS, 0.8F, 0.8F);
            player.displayClientMessage(Component.translatable(isEmpty(sack)
                    ? "item.reikosfarming.grain_sack.emptied" : "item.reikosfarming.grain_sack.emptied_some", moved, where), true);
        } else {
            player.displayClientMessage(Component.translatable("item.reikosfarming.grain_sack.no_room", where), true);
        }
        return InteractionResult.CONSUME;
    }

    // --- Filling and emptying in the inventory, like a bundle

    /** The sack is held on the cursor and right-clicked onto a slot. */
    @Override
    public boolean overrideStackedOnOther(ItemStack sack, Slot slot, ClickAction action, Player player) {
        if (sack.getCount() != 1 || action != ClickAction.SECONDARY) {
            return false;
        }
        ItemStack inSlot = slot.getItem();
        if (inSlot.isEmpty()) {
            ItemStack out = removeStack(sack);
            if (out.isEmpty()) {
                return false;
            }
            ItemStack left = slot.safeInsert(out);
            add(sack, left);
            player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
            return true;
        }
        if (!canHold(inSlot)) {
            return false;
        }
        int room = roomFor(sack, inSlot);
        if (room > 0) {
            ItemStack taken = slot.safeTake(inSlot.getCount(), room, player);
            if (!taken.isEmpty()) {
                add(sack, taken);
                player.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
            }
        }
        return true;
    }

    /** Something on the cursor is right-clicked onto the sack in its slot. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack sack, ItemStack other, Slot slot, ClickAction action, Player player,
            SlotAccess access) {
        if (sack.getCount() != 1 || action != ClickAction.SECONDARY || !slot.allowModification(player)) {
            return false;
        }
        if (other.isEmpty()) {
            ItemStack out = removeStack(sack);
            if (out.isEmpty()) {
                return false;
            }
            access.set(out);
            player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
            return true;
        }
        if (!canHold(other)) {
            return false;
        }
        int moved = add(sack, other);
        if (moved > 0) {
            other.shrink(moved);
            player.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
        }
        return true;
    }

    // --- Name, fill bar and tooltip

    /** "Sack of Wheat (gold)" once it has grain in it. */
    @Override
    public Component getName(ItemStack sack) {
        BulkContents contents = getContents(sack);
        return contents.isEmpty() ? super.getName(sack) : Component.translatable("item.reikosfarming.grain_sack.filled", contents.itemName());
    }

    @Override
    public boolean isBarVisible(ItemStack sack) {
        return !isEmpty(sack);
    }

    @Override
    public int getBarWidth(ItemStack sack) {
        BulkContents contents = getContents(sack);
        return Mth.clamp(Math.round(13.0F * contents.count() / contents.capacity(STACKS, ItemStack.EMPTY)), 1, 13);
    }

    @Override
    public int getBarColor(ItemStack sack) {
        return BAR_COLOR;
    }

    @Override
    public void appendHoverText(ItemStack sack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        BulkContents contents = getContents(sack);
        if (contents.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.reikosfarming.empty").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("item.reikosfarming.grain_sack.contents", contents.count(),
                    contents.capacity(STACKS, ItemStack.EMPTY)).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("item.reikosfarming.grain_sack.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
