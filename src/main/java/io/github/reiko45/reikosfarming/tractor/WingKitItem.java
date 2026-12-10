package io.github.reiko45.reikosfarming.tractor;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A Wing Kit: a pair of folding wings for a tractor attachment, each a block of toolbar with one more row of blades,
 * openers or cutter on it. Right-click a hitched Plow, Seeder or Harvester with it (or the tractor it's on) to bolt them
 * on, and it works five rows wide instead of three ({@link AttachmentEntity#fitWings}). The wings stay on the attachment,
 * and fold up when it's raised.
 */
public class WingKitItem extends Item {
    public WingKitItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
