package io.github.reiko45.reikosfarming.crawly;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;

/**
 * Stick Insect Eggs look like seeds, with a little cap on that ants can't resist. Drop some by a {@link LeafcutterNestBlock Leafcutter
 * Nest}, or give them to an {@link AntFarmBlock Ant Farm}, and the ants see to the rest. An Incubator will do too.
 */
public class StickInsectEggItem extends Item {
    private static final String KIND = "StickInsect";

    public StickInsectEggItem(Properties properties) {
        super(properties);
    }

    /** One of kind {@code kind} of {@link StickInsectEntity#KINDS}. */
    public static ItemStack of(int kind) {
        ItemStack stack = new ItemStack(Crawlies.STICK_INSECT_EGG.get());
        if (kind > 0) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putByte(KIND, (byte) kind));
        }
        return stack;
    }

    /** What'll hatch from it. */
    public static int kindIn(ItemStack stack) {
        int kind = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getByte(KIND);
        return kind >= 0 && kind < StickInsectEntity.KINDS.size() ? kind : 0;
    }

    /** Called when {@code baby} hatches from {@code egg} in an Incubator: it's of the kind that laid it. */
    public static void hatchedFrom(ItemStack egg, Entity baby) {
        if (egg.getItem() instanceof StickInsectEggItem && baby instanceof StickInsectEntity insect) {
            insect.setKind(kindIn(egg));
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Crawlies.STICK_INSECT_ITEMS.get(kindIn(stack)).get().getDescription().copy().withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
