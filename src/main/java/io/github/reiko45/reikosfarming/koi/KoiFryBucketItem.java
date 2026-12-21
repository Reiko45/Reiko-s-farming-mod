package io.github.reiko45.reikosfarming.koi;

import io.github.reiko45.reikosfarming.fishfarm.FryBucketItem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A Bucket of Koi Fry: a trader's holds three fry of common varieties, each at random; one scooped up from a pond keeps its
 * fry's variety, and says which.
 */
public class KoiFryBucketItem extends FryBucketItem {
    public KoiFryBucketItem(Properties properties) {
        super(KoiPonds.KOI, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        KoiVariety variety = KoiBucketItem.variety(stack);
        tooltip.add(variety == null
                ? Component.translatable("item.reikosfarming.koi_fry_bucket.mixed").withStyle(ChatFormatting.GRAY)
                : Component.translatable("item.reikosfarming.koi_fry_bucket.variety", variety.displayName(), variety.rarity().displayName())
                        .withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
