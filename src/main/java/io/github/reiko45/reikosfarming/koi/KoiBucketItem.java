package io.github.reiko45.reikosfarming.koi;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.material.Fluids;

/**
 * A Bucket of Koi: one grown koi in water, named by its variety ("Bucket of Tancho Koi"). It keeps the koi's variety, lets it
 * out where it's emptied, and sells at a Market Stall: the rarer the variety, the dearer (see {@link KoiVariety.Rarity}).
 */
public class KoiBucketItem extends MobBucketItem {
    public KoiBucketItem(Properties properties) {
        super(KoiPonds.KOI.get(), Fluids.WATER, SoundEvents.BUCKET_EMPTY_FISH, properties);
    }

    /** The variety of the koi in {@code stack} (a Bucket of Koi or of Koi Fry), or null if it doesn't say. */
    @Nullable
    public static KoiVariety variety(ItemStack stack) {
        CustomData data = stack.get(DataComponents.BUCKET_ENTITY_DATA);
        return data == null ? null : KoiVariety.byName(data.copyTag().getString(KoiEntity.VARIETY_TAG));
    }

    /** A Bucket of Koi holding a grown koi of {@code variety}. */
    public static ItemStack of(KoiVariety variety) {
        ItemStack stack = new ItemStack(KoiPonds.KOI_BUCKET.get());
        CustomData.update(DataComponents.BUCKET_ENTITY_DATA, stack, tag -> tag.putString(KoiEntity.VARIETY_TAG, variety.getSerializedName()));
        return stack;
    }

    /** How many times a common koi's market price the koi in {@code stack} fetches; 1 for anything that isn't a Bucket of Koi. */
    public static double priceFactor(ItemStack stack) {
        if (!stack.is(KoiPonds.KOI_BUCKET.get())) {
            return 1.0;
        }
        KoiVariety variety = variety(stack);
        return variety == null ? 1.0 : variety.rarity().priceFactor();
    }

    @Override
    public Component getName(ItemStack stack) {
        KoiVariety variety = variety(stack);
        return variety == null ? super.getName(stack) : Component.translatable("item.reikosfarming.koi_bucket.named", variety.displayName());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        KoiVariety variety = variety(stack);
        if (variety != null) {
            tooltip.add(variety.rarity().displayName());
        }
        tooltip.add(Component.translatable("item.reikosfarming.koi_bucket.hint").withStyle(ChatFormatting.GRAY));
    }
}
