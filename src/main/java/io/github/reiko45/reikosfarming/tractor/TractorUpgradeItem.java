package io.github.reiko45.reikosfarming.tractor;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * An upgrade for a Farm Tractor, ready to fit: right-click the tractor with it (see {@link TractorUpgrades#fit}). Once
 * on, it's a {@link TractorPartEntity}: the {@link FrontTankEntity Front Tank} or the {@link ToolboxEntity Tractor
 * Toolbox}. One that came off keeps its fuel or what it held (a toolbox's things, a Front Loader's load), and shows it in
 * the tooltip.
 */
public class TractorUpgradeItem extends Item {
    private final Supplier<? extends EntityType<? extends TractorPartEntity>> entityType;

    public TractorUpgradeItem(Properties properties, Supplier<? extends EntityType<? extends TractorPartEntity>> entityType) {
        super(properties);
        this.entityType = entityType;
    }

    /** A new upgrade of this item's kind, not yet fitted or in the level. */
    public TractorPartEntity create(Level level) {
        return entityType.get().create(level);
    }

    /** A toolbox full of things doesn't go inside other containers (a shulker box, a bundle, another toolbox). */
    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Double fuel = stack.get(TractorUpgrades.TANK_FUEL.get());
        if (fuel != null) {
            tooltip.add(Component.translatable("item.reikosfarming.front_tank.fuel", FrontTankEntity.buckets(fuel), FrontTankEntity.CAPACITY_BUCKETS,
                    FrontTankEntity.fuelType().displayName()).withStyle(ChatFormatting.GRAY));
        }
        AttachmentItem.appendContents(stack, tooltip);
        // The Front Loader's hint names the key that works it; the others don't use it.
        tooltip.add(Component.translatable(getDescriptionId() + ".hint", Component.keybind(FrontLoaders.KEY_NAME)).withStyle(ChatFormatting.DARK_GRAY));
    }
}
