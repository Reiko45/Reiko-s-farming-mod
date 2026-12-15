package io.github.reiko45.reikosfarming.rootcrop;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.spice.SpicePlantBlock;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * The root crops in the field ({@link RootCrop}): ginger, turmeric, wasabi and sugar beets, with the saffron crocus, which grows
 * from a corm. Where each grows best ({@link #pace}), where they turn up wild, and what wandering traders sell of them. What's made
 * of them is in {@link RootSpices} and {@link SugarBeets}.
 */
public final class RootCrops {
    public static final DeferredBlock<RootCropBlock> GINGER_CROP = crop(RootCrop.GINGER);
    public static final DeferredBlock<RootCropBlock> TURMERIC_CROP = crop(RootCrop.TURMERIC);
    public static final DeferredBlock<RootCropBlock> WASABI_CROP = crop(RootCrop.WASABI);
    public static final DeferredBlock<RootCropBlock> SUGAR_BEET_CROP = crop(RootCrop.SUGAR_BEET);

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<WildRootCropModifier>> WILD_ROOT_CROPS =
            ModRegistries.LOOT_MODIFIERS.register("wild_root_crops", () -> WildRootCropModifier.CODEC);

    /** Emeralds a wandering trader asks for two saffron corms: dear, like the spice. */
    public static final int CORM_PRICE = 3;
    public static final int CORM_COUNT = 2;
    /** Biome base temperature under which it's cool enough for sugar beets to grow faster: taigas, hills, snowy lands. */
    public static final float COOL_BELOW = 0.5F;
    /** Biome base temperature from which it's too hot for sugar beets: deserts, savannas, badlands. */
    public static final float HOT_FROM = 1.0F;

    private RootCrops() {
    }

    private static DeferredBlock<RootCropBlock> crop(RootCrop kind) {
        return ModRegistries.BLOCKS.register(kind.getSerializedName() + "_crop",
                () -> new RootCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.POTATOES), kind));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(RootCrops::onWandererTrades);
    }

    /** The crop blocks, in the order of {@link RootCrop}. */
    public static List<RootCropBlock> cropBlocks() {
        return List.of(GINGER_CROP.get(), TURMERIC_CROP.get(), WASABI_CROP.get(), SUGAR_BEET_CROP.get());
    }

    /** The crop block of {@code kind}. */
    public static RootCropBlock block(RootCrop kind) {
        return cropBlocks().get(kind.ordinal());
    }

    // --- Where they grow

    /** How warm it is for a sugar beet. */
    public enum Climate {
        /** Taigas, hills and snowy lands: sugar beets grow faster. */
        COOL,
        MILD,
        /** Deserts, savannas and badlands: sugar beets grow slower. */
        HOT
    }

    /** How warm it is at {@code pos}: cool where the biome is cold or it snows there, hot in deserts, savannas and badlands. */
    public static Climate climate(Level level, BlockPos pos) {
        Biome biome = level.getBiome(pos).value();
        if (biome.getBaseTemperature() < COOL_BELOW || biome.coldEnoughToSnow(pos)) {
            return Climate.COOL;
        }
        return biome.getBaseTemperature() >= HOT_FROM ? Climate.HOT : Climate.MILD;
    }

    /**
     * How fast a root crop at {@code pos} grows, as a share of an ordinary crop's pace: 0 when it can't grow there at all.
     *
     * <ul>
     *   <li>Ginger and turmeric: not at all where it's cold enough to snow, unless under Greenhouse Glass ({@code spiceNeedsWarmth}).</li>
     *   <li>Wasabi: not at all without water right beside it or its farmland; {@code wasabiSunGrowth} out in the open sun, full
     *       pace in the shade of a roof or trees.</li>
     *   <li>Sugar beets: {@code 1 + sugarBeetCoolBoost} where it's cool, {@code sugarBeetHeatGrowth} where it's hot.</li>
     * </ul>
     */
    public static double pace(Level level, BlockPos pos, RootCrop kind) {
        return switch (kind) {
            case GINGER, TURMERIC -> SpicePlantBlock.isWarmEnough(level, pos) ? 1.0 : 0.0;
            case WASABI -> !hasWaterBeside(level, pos) ? 0.0 : isShaded(level, pos) ? 1.0 : Config.WASABI_SUN_GROWTH.get();
            case SUGAR_BEET -> switch (climate(level, pos)) {
                case COOL -> 1.0 + Config.SUGAR_BEET_COOL_BOOST.get();
                case HOT -> Config.SUGAR_BEET_HEAT_GROWTH.get();
                case MILD -> 1.0;
            };
        };
    }

    /** Whether there's water right beside a plant at {@code pos}, or beside the farmland it grows in: a stream, a pond's edge. */
    public static boolean hasWaterBeside(LevelReader level, BlockPos pos) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (level.getFluidState(pos.relative(side)).is(FluidTags.WATER) || level.getFluidState(pos.below().relative(side)).is(FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }

    /** Whether a plant at {@code pos} is in the shade: something over it (a roof, leaves) keeps the open sky off it. */
    public static boolean isShaded(Level level, BlockPos pos) {
        return !level.canSeeSky(pos);
    }

    // --- In the wild, and from traders

    /** What grass in {@code biome} now and then gives to plant: roots, beet seeds or saffron corms (HarvestCraft's ginger seed). */
    public static List<Item> wildIn(Holder<Biome> biome) {
        List<Item> wild = new ArrayList<>();
        for (RootCrop kind : RootCrop.values()) {
            if (biome.is(kind.wildBiomes())) {
                wild.add(kind.wildCrop());
            }
        }
        if (biome.is(RootSpices.WILD_SAFFRON_BIOMES)) {
            wild.add(RootSpices.SAFFRON_CORM.get());
        }
        return wild;
    }

    /**
     * Wandering traders sell a few of one root crop to plant (HarvestCraft's ginger seed, when its ginger replaces this mod's), or
     * two saffron corms.
     */
    private static void onWandererTrades(WandererTradesEvent event) {
        event.getGenericTrades().add((trader, random) -> {
            int pick = random.nextInt(RootCrop.values().length + 1);
            if (pick == RootCrop.values().length) {
                return new MerchantOffer(new ItemCost(Items.EMERALD, CORM_PRICE), new ItemStack(RootSpices.SAFFRON_CORM.get(), CORM_COUNT), 6, 1, 0.05F);
            }
            RootCrop kind = RootCrop.values()[pick];
            return new MerchantOffer(new ItemCost(Items.EMERALD, kind.traderPrice()), new ItemStack(kind.wildCrop(), kind.traderCount()), 8, 1,
                    0.05F);
        });
    }
}
