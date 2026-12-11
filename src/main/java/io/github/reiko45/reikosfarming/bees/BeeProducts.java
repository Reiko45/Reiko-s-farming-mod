package io.github.reiko45.reikosfarming.bees;

import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * What an Apiary gives besides honey: Beeswax, melted down from its honeycomb, and the Beeswax
 * Candles made from it.
 *
 * <p>Honey itself is the vanilla honey bottle, filled at a full Apiary. It is in {@code c:honey},
 * which every HarvestCraft 2 honey recipe asks for, so no honey item of our own is needed.
 */
public final class BeeProducts {
    /** Melted honeycomb. Waxes copper and signs like honeycomb, makes candles and seals cheese wheels. */
    public static final DeferredItem<BeeswaxItem> BEESWAX = ModRegistries.ITEMS.register("beeswax",
            () -> new BeeswaxItem(new Item.Properties()));

    /**
     * A honey-coloured candle. It is a vanilla candle in every way: up to four on a block, lit with
     * flint and steel and put out by hand or water, and one can go on a cake.
     */
    public static final DeferredBlock<CandleBlock> BEESWAX_CANDLE = ModRegistries.BLOCKS.register("beeswax_candle",
            () -> new CandleBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SAND)
                    .noOcclusion()
                    .strength(0.1F)
                    .sound(SoundType.CANDLE)
                    .lightLevel(CandleBlock.LIGHT_EMISSION)
                    .pushReaction(PushReaction.DESTROY)));

    public static final DeferredItem<BlockItem> BEESWAX_CANDLE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(BEESWAX_CANDLE);

    /**
     * A cake with a Beeswax Candle on it. Vanilla needs one of these for every kind of candle, or
     * putting the candle on a cake would fail. It has no item: it drops the cake's candle.
     */
    public static final DeferredBlock<CandleCakeBlock> BEESWAX_CANDLE_CAKE = ModRegistries.BLOCKS.register("beeswax_candle_cake",
            () -> new CandleCakeBlock(BEESWAX_CANDLE.get(), BlockBehaviour.Properties.ofLegacyCopy(Blocks.CANDLE_CAKE)));

    /** Beeswax and the candle, in the order they go in the creative tab (after the Apiary). */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(BEESWAX, BEESWAX_CANDLE_ITEM);

    private BeeProducts() {
    }

    /** Called while the mod loads, so these are registered with everything else. */
    public static void bootstrap() {
    }
}
