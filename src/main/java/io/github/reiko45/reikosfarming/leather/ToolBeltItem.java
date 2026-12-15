package io.github.reiko45.reikosfarming.leather;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * A Tool Belt: a wide leather belt with a brass buckle and loops for {@value #SLOTS} tools (anything in
 * {@link Leatherwork#TOOL_BELT_TOOLS}). Fill it like a bundle: in your inventory, right-click a tool onto it, or pick it up and
 * right-click it onto a tool; right-click it with nothing held to take the last tool back out.
 *
 * <p>Kept anywhere in your inventory, it hands you the right tool when you start to break a block: if your hand is empty or
 * holds a tool, and the belt has one that breaks the block faster (or one that gets its drops when yours doesn't), the two
 * swap places, so the tool you held goes back in the belt's loop.
 */
public class ToolBeltItem extends Item {
    /** How many tools it holds. */
    public static final int SLOTS = 6;

    public ToolBeltItem(Properties properties) {
        super(properties);
    }

    /** Whether {@code stack} is a tool a belt can hold. */
    public static boolean canHold(ItemStack stack) {
        return !stack.isEmpty() && stack.getCount() == 1 && stack.is(Leatherwork.TOOL_BELT_TOOLS) && !(stack.getItem() instanceof ToolBeltItem);
    }

    /** The tools in {@code belt}, in the order they went in. Copies: change them with {@link #setTools}. */
    public static List<ItemStack> tools(ItemStack belt) {
        List<ItemStack> tools = new ArrayList<>();
        belt.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItemsCopy().forEach(tools::add);
        return tools;
    }

    public static void setTools(ItemStack belt, List<ItemStack> tools) {
        if (tools.isEmpty()) {
            belt.remove(DataComponents.CONTAINER);
        } else {
            belt.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(tools));
        }
    }

    /** Puts {@code tool} in a loop of {@code belt}. Returns false (and changes nothing) if it isn't a tool or the belt is full. */
    public static boolean add(ItemStack belt, ItemStack tool) {
        List<ItemStack> tools = tools(belt);
        if (!canHold(tool) || tools.size() >= SLOTS) {
            return false;
        }
        tools.add(tool.copy());
        setTools(belt, tools);
        return true;
    }

    /** Takes the last tool out of {@code belt}, or empty if it has none. */
    public static ItemStack removeLast(ItemStack belt) {
        List<ItemStack> tools = tools(belt);
        if (tools.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = tools.removeLast();
        setTools(belt, tools);
        return taken;
    }

    /** The first Tool Belt with a tool in it in {@code player}'s inventory, or null. */
    @Nullable
    public static ItemStack beltOf(Player player) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.getItem() instanceof ToolBeltItem && stack.has(DataComponents.CONTAINER)) {
                return stack;
            }
        }
        return null;
    }

    /**
     * Hands {@code player} the belt tool that breaks {@code state} best, putting what they held back in its loop, if their hand
     * is empty or holds a tool and the belt has a better one. Returns whether it swapped.
     */
    public static boolean pickTool(Player player, BlockState state) {
        ItemStack held = player.getMainHandItem();
        if (state.isAir() || !held.isEmpty() && !canHold(held)) {
            return false;
        }
        ItemStack belt = beltOf(player);
        if (belt == null) {
            return false;
        }
        List<ItemStack> tools = tools(belt);
        int best = -1;
        boolean bestDrops = gets(held, state);
        float bestSpeed = held.getDestroySpeed(state);
        for (int i = 0; i < tools.size(); i++) {
            ItemStack tool = tools.get(i);
            boolean drops = gets(tool, state);
            float speed = tool.getDestroySpeed(state);
            if (drops && !bestDrops || drops == bestDrops && speed > bestSpeed) {
                best = i;
                bestDrops = drops;
                bestSpeed = speed;
            }
        }
        if (best < 0) {
            return false;
        }
        ItemStack picked = tools.remove(best);
        if (!held.isEmpty()) {
            tools.add(best, held.copy());
        }
        setTools(belt, tools);
        player.setItemInHand(InteractionHand.MAIN_HAND, picked);
        return true;
    }

    /** Whether breaking {@code state} with {@code tool} gets its drops. */
    private static boolean gets(ItemStack tool, BlockState state) {
        return !state.requiresCorrectToolForDrops() || tool.isCorrectToolForDrops(state);
    }

    /** Starting to break a block (in survival or adventure) picks the tool for it, on both sides alike. */
    static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        Player player = event.getEntity();
        if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START || player.isCreative() || player.isSpectator()) {
            return;
        }
        pickTool(player, event.getLevel().getBlockState(event.getPos()));
    }

    // --- Filling and emptying in the inventory, like a bundle

    /** The belt is held on the cursor and right-clicked onto a slot. */
    @Override
    public boolean overrideStackedOnOther(ItemStack belt, Slot slot, ClickAction action, Player player) {
        if (belt.getCount() != 1 || action != ClickAction.SECONDARY) {
            return false;
        }
        ItemStack inSlot = slot.getItem();
        if (inSlot.isEmpty()) {
            ItemStack out = removeLast(belt);
            if (out.isEmpty()) {
                return false;
            }
            ItemStack left = slot.safeInsert(out);
            if (!left.isEmpty()) {
                add(belt, left);
            }
            player.playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.8F, 1.2F);
            return true;
        }
        if (!canHold(inSlot)) {
            return false;
        }
        if (tools(belt).size() < SLOTS) {
            ItemStack taken = slot.safeTake(1, 1, player);
            if (!taken.isEmpty()) {
                add(belt, taken);
                player.playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.8F, 0.9F);
            }
        }
        return true;
    }

    /** Something on the cursor is right-clicked onto the belt in its slot. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack belt, ItemStack other, Slot slot, ClickAction action, Player player,
            SlotAccess access) {
        if (belt.getCount() != 1 || action != ClickAction.SECONDARY || !slot.allowModification(player)) {
            return false;
        }
        if (other.isEmpty()) {
            ItemStack out = removeLast(belt);
            if (out.isEmpty()) {
                return false;
            }
            access.set(out);
            player.playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.8F, 1.2F);
            return true;
        }
        if (!canHold(other)) {
            return false;
        }
        if (add(belt, other)) {
            other.shrink(1);
            player.playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.8F, 0.9F);
        }
        return true;
    }

    @Override
    public boolean isBarVisible(ItemStack belt) {
        return belt.has(DataComponents.CONTAINER);
    }

    @Override
    public int getBarWidth(ItemStack belt) {
        return Math.min(13, Math.round(13.0F * tools(belt).size() / SLOTS));
    }

    @Override
    public int getBarColor(ItemStack belt) {
        return 0xC8A04B;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        List<ItemStack> tools = tools(stack);
        for (ItemStack tool : tools) {
            tooltip.add(Component.literal("  ").append(tool.getHoverName()).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("item.reikosfarming.tool_belt.loops", tools.size(), SLOTS).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.reikosfarming.tool_belt.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
