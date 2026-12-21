package io.github.reiko45.reikosfarming.critter;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;

/** A Live Trap as an item: with an animal in it, it says which, and puts it back in the trap when it's placed. */
public class LiveTrapItem extends BlockItem {
    public LiveTrapItem(Block block, Properties properties) {
        super(block, properties);
    }

    /** The saved animal {@code stack} holds, or an empty tag. */
    public static CompoundTag trapped(ItemStack stack) {
        CustomData data = stack.get(NightCritters.TRAPPED_ANIMAL.get());
        return data == null ? new CompoundTag() : data.copyTag();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        EntityType<?> type = LiveTrapBlockEntity.typeOf(trapped(stack));
        if (type != null) {
            tooltip.add(Component.translatable("item.reikosfarming.live_trap.holds", type.getDescription()).withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("item.reikosfarming.live_trap.release").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
