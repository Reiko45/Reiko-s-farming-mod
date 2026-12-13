package io.github.reiko45.reikosfarming.textiles;

import io.github.reiko45.reikosfarming.llama.LlamaFleece;
import io.github.reiko45.reikosfarming.silk.Sericulture;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;

/**
 * What a Weaving Loom shows woven on its warp: nothing, linen (pale flax), cotton (white), wool (thick and soft), silk
 * (smooth and shiny) or llama (fluffy and cream).
 */
public enum LoomCloth implements StringRepresentable {
    NONE("none"),
    LINEN("linen"),
    COTTON("cotton"),
    WOOL("wool"),
    SILK("silk"),
    LLAMA("llama");

    private final String name;

    LoomCloth(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** How cloth that weaves into {@code result} looks on the loom. Anything a data pack adds looks like linen. */
    public static LoomCloth of(ItemStack result) {
        if (result.isEmpty()) {
            return NONE;
        }
        if (result.is(Textiles.WOOLEN_CLOTH.get())) {
            return WOOL;
        }
        if (result.is(Sericulture.SILK_CLOTH.get())) {
            return SILK;
        }
        if (result.is(LlamaFleece.LLAMA_CLOTH.get())) {
            return LLAMA;
        }
        return result.is(Textiles.COTTON_CLOTH.get()) ? COTTON : LINEN;
    }
}
