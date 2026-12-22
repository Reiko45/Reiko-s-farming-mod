package io.github.reiko45.reikosfarming.river;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;

/** The better the roe, the better the caviar, and the better what's made with it: its quality goes along into what's crafted from it. */
public final class Caviar {
    /** Roe and caviar: what gives its quality, and what takes it. */
    public static final TagKey<Item> KEEPS_ROE_QUALITY = ItemTags.create(ReikosFarming.id("keeps_roe_quality"));

    private Caviar() {
    }

    /** {@code result}, crafted from {@code input}, with the quality of the worst of the roe or caviar in it. */
    public static ItemStack crafted(ItemStack result, CraftingInput input) {
        if (result.isEmpty() || !result.is(KEEPS_ROE_QUALITY) || CropQuality.get(result) != null) {
            return result;
        }
        Quality worst = null;
        for (ItemStack stack : input.items()) {
            if (!stack.is(KEEPS_ROE_QUALITY)) {
                continue;
            }
            Quality quality = CropQuality.get(stack);
            if (quality == null) {
                return result;
            }
            worst = worst == null || quality.compareTo(worst) < 0 ? quality : worst;
        }
        return worst == null ? result : CropQuality.withQuality(result, worst);
    }
}
