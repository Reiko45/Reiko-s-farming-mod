package io.github.reiko45.reikosfarming.scarecrow;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A hat or coat for a Scarecrow. Right-click a scarecrow with it to dress it; what each one does
 * is described in {@link ScarecrowOutfits}.
 */
public class ScarecrowOutfitItem extends Item {
    @Nullable
    private final ScarecrowOutfits.Hat hat;
    @Nullable
    private final ScarecrowOutfits.Coat coat;

    /** Exactly one of {@code hat} and {@code coat} is given: the one this outfit is. */
    public ScarecrowOutfitItem(Properties properties, @Nullable ScarecrowOutfits.Hat hat, @Nullable ScarecrowOutfits.Coat coat) {
        super(properties);
        if ((hat == null) == (coat == null)) {
            throw new IllegalArgumentException("An outfit is either a hat or a coat");
        }
        this.hat = hat;
        this.coat = coat;
    }

    @Nullable
    public ScarecrowOutfits.Hat hat() {
        return hat;
    }

    @Nullable
    public ScarecrowOutfits.Coat coat() {
        return coat;
    }

    /** Whether a scarecrow in {@code state} already wears this. */
    public boolean isWornBy(BlockState state) {
        return hat != null ? ScarecrowOutfits.hat(state) == hat : ScarecrowOutfits.coat(state) == coat;
    }

    /** The scarecrow dressed in this, in place of the hat or coat it wore. */
    public BlockState putOn(BlockState state) {
        return hat != null ? state.setValue(ScarecrowOutfits.HAT, hat) : state.setValue(ScarecrowOutfits.COAT, coat);
    }

    /** What the scarecrow wears now where this goes, as an item: what comes back when this is put on. */
    public ItemStack replaces(BlockState state) {
        return hat != null ? ScarecrowOutfits.itemFor(ScarecrowOutfits.hat(state)) : ScarecrowOutfits.itemFor(ScarecrowOutfits.coat(state));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".effect").withStyle(ChatFormatting.DARK_AQUA));
        tooltip.add(Component.translatable("item.reikosfarming.scarecrow_outfit.hint").withStyle(ChatFormatting.GRAY));
    }
}
