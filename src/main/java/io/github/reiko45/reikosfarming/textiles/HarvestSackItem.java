package io.github.reiko45.reikosfarming.textiles;

import io.github.reiko45.reikosfarming.quality.CropQuality;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * A cloth sack tied with rope that you carry while you harvest: while it's open, the produce you pick up goes into it
 * instead of filling your inventory. It holds {@link #STACKS} stacks of any mix of produce (crops, fruit, vegetables,
 * fiber, in the {@code reikosfarming:harvest_sack_produce} item tag), silver and gold quality too. Seeds aren't produce,
 * so they still land in your inventory for replanting.
 *
 * <ul>
 *   <li>Right-click it in the air to tie it shut (it stops picking things up) or open it again.</li>
 *   <li>Sneak and right-click a chest, barrel, Produce Crate, Seed Vault or any other storage to empty it into that.</li>
 *   <li>In your inventory it works like a bundle: right-click produce onto it to put it in, and right-click it with an
 *       empty hand to take the last stack out.</li>
 * </ul>
 *
 * <p>What's in it is kept in the vanilla {@code minecraft:container} component, like a shulker box's contents.
 */
public class HarvestSackItem extends Item {
    /** 576 carrots, for example: a row of a chest. */
    public static final int STACKS = 9;
    private static final int BAR_COLOR = 0xC9A86A;
    /** Tooltip lines for what's inside before "and N more". */
    private static final int TOOLTIP_LINES = 4;

    public HarvestSackItem(Properties properties) {
        super(properties);
    }

    /** Produce from the sack's tag, plain or silver or gold, with no other data (so nothing like a name is lost). */
    public static boolean canHold(ItemStack stack) {
        return !stack.isEmpty() && stack.is(Textiles.HARVEST_SACK_PRODUCE) && !(stack.getItem() instanceof HarvestSackItem)
                && stack.getItem().canFitInsideContainerItems() && CropQuality.isPlainOrQuality(stack);
    }

    /** Whether it's open, picking up produce. A new sack is open. */
    public static boolean isOpen(ItemStack sack) {
        return !sack.has(Textiles.SACK_TIED.get());
    }

    public static void setOpen(ItemStack sack, boolean open) {
        if (open) {
            sack.remove(Textiles.SACK_TIED.get());
        } else {
            sack.set(Textiles.SACK_TIED.get(), Unit.INSTANCE);
        }
    }

    /** What's in it, a copy of each stack, fullest first as they went in. */
    public static List<ItemStack> getContents(ItemStack sack) {
        List<ItemStack> stacks = new ArrayList<>();
        sack.getOrDefault(net.minecraft.core.component.DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItemsCopy()
                .forEach(stacks::add);
        return stacks;
    }

    public static void setContents(ItemStack sack, List<ItemStack> stacks) {
        List<ItemStack> kept = stacks.stream().filter(stack -> !stack.isEmpty()).toList();
        if (kept.isEmpty()) {
            // Empty sacks carry no contents, so they all look the same.
            sack.remove(net.minecraft.core.component.DataComponents.CONTAINER);
        } else {
            sack.set(net.minecraft.core.component.DataComponents.CONTAINER, ItemContainerContents.fromItems(kept));
        }
    }

    /** How many items are in it. */
    public static int count(ItemStack sack) {
        return getContents(sack).stream().mapToInt(ItemStack::getCount).sum();
    }

    /** How full it is, from 0 to 1: each slot counts by how full its stack is. */
    public static float fullness(ItemStack sack) {
        float full = 0;
        for (ItemStack stack : getContents(sack)) {
            full += (float) stack.getCount() / stack.getMaxStackSize();
        }
        return Mth.clamp(full / STACKS, 0.0F, 1.0F);
    }

    /** Puts as many of {@code produce} as fit into the sack and returns how many. Does not change {@code produce}. */
    public static int add(ItemStack sack, ItemStack produce) {
        if (!canHold(produce) || sack.getCount() != 1) {
            return 0;
        }
        List<ItemStack> stacks = getContents(sack);
        int left = produce.getCount();
        // Topping up the stacks already there first, then a new stack if there's a free slot.
        for (ItemStack stack : stacks) {
            if (left > 0 && ItemStack.isSameItemSameComponents(stack, produce)) {
                int moved = Math.min(left, stack.getMaxStackSize() - stack.getCount());
                stack.grow(moved);
                left -= moved;
            }
        }
        while (left > 0 && stacks.size() < STACKS) {
            int moved = Math.min(left, produce.getMaxStackSize());
            stacks.add(produce.copyWithCount(moved));
            left -= moved;
        }
        int added = produce.getCount() - left;
        if (added > 0) {
            setContents(sack, stacks);
        }
        return added;
    }

    /** Takes the last stack out of the sack. */
    public static ItemStack removeStack(ItemStack sack) {
        List<ItemStack> stacks = getContents(sack);
        if (stacks.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = stacks.removeLast();
        setContents(sack, stacks);
        return taken;
    }

    /**
     * Empties the sack into {@code storage}, as much as it takes, and returns how many items went in. Anything that
     * doesn't fit stays in the sack.
     */
    public static int emptyInto(ItemStack sack, IItemHandler storage) {
        List<ItemStack> left = new ArrayList<>();
        int moved = 0;
        for (ItemStack stack : getContents(sack)) {
            ItemStack rest = ItemHandlerHelper.insertItemStacked(storage, stack, false);
            moved += stack.getCount() - rest.getCount();
            left.add(rest);
        }
        if (moved > 0) {
            setContents(sack, left);
        }
        return moved;
    }

    // --- Opening, tying and emptying

    /** Right-click in the air: tie it shut, or open it. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack sack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            boolean open = !isOpen(sack);
            setOpen(sack, open);
            player.displayClientMessage(Component.translatable(open ? "item.reikosfarming.harvest_sack.opened"
                    : "item.reikosfarming.harvest_sack.tied"), true);
            level.playSound(null, player.blockPosition(), open ? SoundEvents.BUNDLE_DROP_CONTENTS : SoundEvents.LEASH_KNOT_PLACE,
                    SoundSource.PLAYERS, 0.8F, 1.0F);
        }
        return InteractionResultHolder.sidedSuccess(sack, level.isClientSide());
    }

    /** Sneak and right-click storage to empty the sack into it. Anywhere else, it opens or ties the sack. */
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
        if (getContents(sack).isEmpty()) {
            player.displayClientMessage(Component.translatable("item.reikosfarming.harvest_sack.nothing_to_empty"), true);
            return InteractionResult.CONSUME;
        }
        int moved = emptyInto(sack, storage);
        Component where = level.getBlockState(pos).getBlock().getName();
        if (moved > 0) {
            level.playSound(null, pos, SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.PLAYERS, 0.8F, 0.9F);
            player.displayClientMessage(Component.translatable(getContents(sack).isEmpty()
                    ? "item.reikosfarming.harvest_sack.emptied" : "item.reikosfarming.harvest_sack.emptied_some", moved, where), true);
        } else {
            player.displayClientMessage(Component.translatable("item.reikosfarming.harvest_sack.no_room", where), true);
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
            // Empty slot: put the last stack into it. An empty sack is put down as usual.
            ItemStack out = removeStack(sack);
            if (out.isEmpty()) {
                return false;
            }
            ItemStack left = slot.safeInsert(out);
            add(sack, left);
            playRemoveSound(player);
            return true;
        }
        if (!canHold(inSlot)) {
            return false; // anything else: normal inventory behaviour (swap)
        }
        int fits = add(sack.copy(), inSlot);
        if (fits > 0) {
            ItemStack taken = slot.safeTake(inSlot.getCount(), fits, player);
            add(sack, taken);
            playInsertSound(player);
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
            // Empty cursor: take the last stack out. An empty sack is picked up as usual.
            ItemStack out = removeStack(sack);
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
        int moved = add(sack, other);
        if (moved > 0) {
            other.shrink(moved);
            playInsertSound(player);
        }
        return true;
    }

    /** A sack that burns or falls in the void spills what's in it, like a bundle. */
    @Override
    public void onDestroyed(ItemEntity entity) {
        List<ItemStack> contents = getContents(entity.getItem());
        if (!contents.isEmpty()) {
            setContents(entity.getItem(), List.of());
            ItemUtils.onContainerDestroyed(entity, contents);
        }
    }

    // --- Fill bar and tooltip

    @Override
    public boolean isBarVisible(ItemStack sack) {
        return sack.has(net.minecraft.core.component.DataComponents.CONTAINER);
    }

    @Override
    public int getBarWidth(ItemStack sack) {
        return Mth.clamp(Math.round(13.0F * fullness(sack)), 1, 13);
    }

    @Override
    public int getBarColor(ItemStack sack) {
        return BAR_COLOR;
    }

    @Override
    public void appendHoverText(ItemStack sack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(isOpen(sack) ? "item.reikosfarming.harvest_sack.open" : "item.reikosfarming.harvest_sack.closed")
                .withStyle(isOpen(sack) ? ChatFormatting.GREEN : ChatFormatting.GOLD));
        List<ItemStack> contents = getContents(sack);
        if (contents.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.reikosfarming.empty").withStyle(ChatFormatting.GRAY));
        } else {
            for (int i = 0; i < Math.min(contents.size(), TOOLTIP_LINES); i++) {
                ItemStack stack = contents.get(i);
                tooltip.add(Component.translatable("item.reikosfarming.harvest_sack.line", stack.getCount(), stack.getHoverName())
                        .withStyle(ChatFormatting.GRAY));
            }
            if (contents.size() > TOOLTIP_LINES) {
                tooltip.add(Component.translatable("item.reikosfarming.harvest_sack.more", contents.size() - TOOLTIP_LINES)
                        .withStyle(ChatFormatting.GRAY));
            }
            tooltip.add(Component.translatable("item.reikosfarming.harvest_sack.slots", contents.size(), STACKS)
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        tooltip.add(Component.translatable("item.reikosfarming.harvest_sack.hint").withStyle(ChatFormatting.DARK_GRAY));
    }

    private static void playInsertSound(Player player) {
        player.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
    }

    private static void playRemoveSound(Player player) {
        player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
    }

    /** The first open sack {@code player} carries that has room for {@code produce}, or null. */
    @Nullable
    public static ItemStack openSackFor(Player player, ItemStack produce) {
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.getItem() instanceof HarvestSackItem && isOpen(stack) && add(stack.copy(), produce) > 0) {
                return stack;
            }
        }
        return null;
    }
}
