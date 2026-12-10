package io.github.reiko45.reikosfarming.fertilizer;

import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The Growth, Quality and Yield Fertilizers, and the fertilized farmland they make. The plain
 * Fertilizer from the Compost Bin (which grows a patch at once, like bone meal) is in
 * {@link ModRegistries#FERTILIZER}; it is also what these three are made from. How they work is
 * in {@link SoilFertilizers}.
 */
public final class Fertilizers {
    /** Same properties as vanilla farmland. */
    public static final DeferredBlock<FertilizedFarmlandBlock> FERTILIZED_FARMLAND = ModRegistries.BLOCKS.register("fertilized_farmland",
            () -> new FertilizedFarmlandBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIRT)
                    .randomTicks()
                    .strength(0.6F)
                    .sound(SoundType.GRAVEL)
                    .isViewBlocking((state, level, pos) -> true)
                    .isSuffocating((state, level, pos) -> true)));

    public static final DeferredItem<SoilFertilizerItem> GROWTH_FERTILIZER = register(FertilizerType.GROWTH);
    public static final DeferredItem<SoilFertilizerItem> QUALITY_FERTILIZER = register(FertilizerType.QUALITY);
    public static final DeferredItem<SoilFertilizerItem> YIELD_FERTILIZER = register(FertilizerType.YIELD);

    /** All three, in the order of {@link FertilizerType}. */
    public static final List<DeferredItem<SoilFertilizerItem>> ALL = List.of(GROWTH_FERTILIZER, QUALITY_FERTILIZER, YIELD_FERTILIZER);

    private Fertilizers() {
    }

    /** Called while the mod loads, so these are registered with everything else. */
    public static void bootstrap() {
    }

    public static DeferredItem<SoilFertilizerItem> item(FertilizerType type) {
        return ALL.get(type.ordinal());
    }

    private static DeferredItem<SoilFertilizerItem> register(FertilizerType type) {
        return ModRegistries.ITEMS.register(type.getSerializedName() + "_fertilizer",
                () -> new SoilFertilizerItem(type, new Item.Properties()));
    }
}
