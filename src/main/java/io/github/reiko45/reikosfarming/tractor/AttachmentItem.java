package io.github.reiko45.reikosfarming.tractor;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;

/**
 * A tractor attachment, ready to hitch: right-click a Farm Tractor from Reiko's Car Mod with it (see
 * {@link AttachmentHitching}). Once on, it's an {@link AttachmentEntity}. A seeder or harvester that came off keeps what
 * it held, and shows it in the tooltip, and any attachment keeps its wings.
 */
public class AttachmentItem extends Item {
    /** How many kinds of item the tooltip lists before "and more". */
    private static final int TOOLTIP_LINES = 3;

    private final Supplier<? extends EntityType<? extends AttachmentEntity>> entityType;

    public AttachmentItem(Properties properties, Supplier<? extends EntityType<? extends AttachmentEntity>> entityType) {
        super(properties);
        this.entityType = entityType;
    }

    /** A new attachment of this item's kind, not yet hitched or in the level. */
    public AttachmentEntity create(Level level) {
        return entityType.get().create(level);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (stack.has(TractorUpgrades.WINGS.get())) {
            tooltip.add(Component.translatable("item.reikosfarming.attachment.wings", wingedRows()).withStyle(ChatFormatting.BLUE));
        }
        appendContents(stack, tooltip);
        tooltip.add(Component.translatable(getDescriptionId() + ".hint", Component.keybind(AttachmentControls.KEY_NAME))
                .withStyle(ChatFormatting.DARK_GRAY));
    }

    /** How many rows it works with wings on: five for the plow, seeder and harvester. */
    protected int wingedRows() {
        return 5;
    }

    /** Lists what's kept in {@code stack} (a seeder's seeds, a harvester's crops, a toolbox's things), a few kinds at most. */
    public static void appendContents(ItemStack stack, List<Component> tooltip) {
        ItemContainerContents contents = stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        int shown = 0;
        int more = 0;
        for (ItemStack held : contents.nonEmptyItems()) {
            if (shown < TOOLTIP_LINES) {
                tooltip.add(Component.translatable("item.reikosfarming.attachment.holds", held.getHoverName(), held.getCount())
                        .withStyle(ChatFormatting.GRAY));
                shown++;
            } else {
                more++;
            }
        }
        if (more > 0) {
            tooltip.add(Component.translatable("item.reikosfarming.attachment.more", more).withStyle(ChatFormatting.GRAY));
        }
    }
}
