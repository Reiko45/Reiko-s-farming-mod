package io.github.reiko45.reikosfarming.curing;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cellar.CellarScan;
import io.github.reiko45.reikosfarming.cellar.RootCellars;
import io.github.reiko45.reikosfarming.dairy.CheeseWheelBlock;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SimpleCookingSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The curing cellar: hams rubbed with salt and sausages stuffed with salt and spice, hung up somewhere cool and dark to cure
 * slowly into prosciutto, salami and pepperoni.
 *
 * <ul>
 *   <li>A Fresh Ham is three raw porkchops tied up with string. Rubbed with two salt it's a Salted Ham. A casing stuffed with two
 *       ground meat, salt and garlic or black pepper is a Raw Salami; with a hot pepper instead, a Raw Pepperoni.</li>
 *   <li>They cure hung on a Curing Rack under a ceiling (see {@link CuringRecipe} for how long). Meat only cures in the dark (as
 *       dark as a cheese cellar), and never near a fire or a lit furnace or in the Nether: it's too warm there. In a root cellar
 *       (see {@link RootCellars}) it cures twice as fast and comes out silver.</li>
 *   <li>Cured meat left hanging in a root cellar keeps ageing: after {@code curedMeatAgingTime} more it goes up a quality, silver
 *       to gold. A rack there keeps it hanging until it's gold, unless you sneak to take it down sooner.</li>
 *   <li>Prosciutto, salami and pepperoni slice on a Butchery Block (prosciutto into eight slices, a salami or pepperoni into four),
 *       keeping their quality. The slices go on sandwiches and pizzas, pepperoni wherever pepperoni is asked for, and with
 *       cheese and bread they make a Charcuterie Board.</li>
 * </ul>
 */
public final class Curing {
    // --- The Curing Rack

    public static final DeferredBlock<CuringRackBlock> CURING_RACK = ModRegistries.BLOCKS.register("curing_rack",
            () -> new CuringRackBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(1.0F)
                    .sound(SoundType.WOOD)
                    .noCollission()
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> CURING_RACK_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(CURING_RACK);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CuringRackBlockEntity>> CURING_RACK_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("curing_rack",
                    () -> BlockEntityType.Builder.of(CuringRackBlockEntity::new, CURING_RACK.get()).build(null));

    public static final DeferredHolder<RecipeType<?>, RecipeType<CuringRecipe>> CURING_TYPE =
            ModRegistries.RECIPE_TYPES.register("curing", () -> RecipeType.simple(ReikosFarming.id("curing")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<CuringRecipe>> CURING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("curing",
                    () -> new SimpleCookingSerializer<>(CuringRecipe::new, CuringRecipe.DEFAULT_TIME));

    // --- Hams

    /** Three raw porkchops tied up with string: a whole leg of pork, ready to salt. */
    public static final DeferredItem<Item> FRESH_HAM = food("fresh_ham", 6, 0.3F, 16);
    /** A Fresh Ham rubbed with salt, ready to hang. */
    public static final DeferredItem<Item> SALTED_HAM = item("salted_ham", 16);
    /** A Salted Ham cured on a Curing Rack: sliced on a Butchery Block. */
    public static final DeferredItem<Item> PROSCIUTTO = item("prosciutto", 16);
    public static final DeferredItem<Item> PROSCIUTTO_SLICES = food("prosciutto_slices", 3, 1.0F, 64);

    // --- Sausages

    /** A casing stuffed with ground meat, salt and garlic or black pepper, ready to hang. */
    public static final DeferredItem<Item> RAW_SALAMI = item("raw_salami", 16);
    public static final DeferredItem<Item> SALAMI = food("salami", 6, 0.9F, 16);
    public static final DeferredItem<Item> SALAMI_SLICES = food("salami_slices", 2, 0.9F, 64);
    /** A casing stuffed with ground meat, salt and hot pepper, ready to hang. */
    public static final DeferredItem<Item> RAW_PEPPERONI = item("raw_pepperoni", 16);
    public static final DeferredItem<Item> PEPPERONI = food("pepperoni", 6, 0.9F, 16);
    public static final DeferredItem<Item> PEPPERONI_SLICES = food("pepperoni_slices", 2, 0.9F, 64);

    /** Prosciutto, salami, cheese and bread on a board. */
    public static final DeferredItem<Item> CHARCUTERIE_BOARD = food("charcuterie_board", 14, 0.9F, 16);

    // --- Tags

    /** Cured meat that goes on ageing, up to gold, while it hangs in a root cellar: Prosciutto, Salami and Pepperoni. */
    public static final TagKey<Item> CURED_MEATS = ItemTags.create(ReikosFarming.id("cured_meats"));
    /** What spices a salami: garlic and black pepper. */
    public static final TagKey<Item> SALAMI_SPICES = ItemTags.create(ReikosFarming.id("salami_spices"));
    /** What spices a pepperoni: hot peppers. */
    public static final TagKey<Item> PEPPERONI_SPICES = ItemTags.create(ReikosFarming.id("pepperoni_spices"));

    /** The Curing Rack, in the creative tab right after the Cellar Shelf. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(CURING_RACK_ITEM);
    /** The hams and sausages, in the order they go in the creative tab, right after the Butchery Block's meat. */
    public static final List<DeferredItem<Item>> GOODS = List.of(FRESH_HAM, SALTED_HAM, PROSCIUTTO, PROSCIUTTO_SLICES, RAW_SALAMI, SALAMI,
            SALAMI_SLICES, RAW_PEPPERONI, PEPPERONI, PEPPERONI_SLICES, CHARCUTERIE_BOARD);
    /** What hangs on a rack: before and after curing. */
    public static final List<DeferredItem<Item>> HANGING = List.of(SALTED_HAM, PROSCIUTTO, RAW_SALAMI, SALAMI, RAW_PEPPERONI, PEPPERONI);

    private Curing() {
    }

    private static DeferredItem<Item> item(String name, int stackSize) {
        return ModRegistries.ITEMS.register(name, () -> new Item(new Item.Properties().stacksTo(stackSize)));
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation, int stackSize) {
        return ModRegistries.ITEMS.register(name, () -> new Item(new Item.Properties().stacksTo(stackSize)
                .food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build())));
    }

    // --- Where meat cures

    /** What a spot is like for curing meat, best last. */
    public enum Spot {
        /** Near a fire, a lit furnace or the like, or in the Nether: the meat doesn't cure. */
        TOO_WARM,
        /** Lighter than a cheese cellar: the meat doesn't cure. */
        TOO_BRIGHT,
        /** Dark and cool: the meat cures. */
        DARK,
        /** In a root cellar: the meat cures faster, comes out silver and goes on ageing to gold. */
        ROOT_CELLAR
    }

    /** How far from a rack a fire or a lit furnace warms it too much to cure meat, in blocks. */
    public static final int HEAT_RANGE = 2;

    /** What the spot at {@code pos} is like for curing meat. Only the server knows about root cellars. */
    public static Spot spot(Level level, BlockPos pos) {
        if (level.dimensionType().ultraWarm() || isNearHeat(level, pos)) {
            return Spot.TOO_WARM;
        }
        if (!CheeseWheelBlock.isInCellar(level, pos)) {
            return Spot.TOO_BRIGHT;
        }
        return RootCellars.isInCellar(level, pos) ? Spot.ROOT_CELLAR : Spot.DARK;
    }

    /** How fast meat cures at {@code pos}: 0 where it's too warm or bright, 1 in the dark, {@code rootCellarAgingSpeed} in a root cellar. */
    public static int speed(Level level, BlockPos pos) {
        return speed(spot(level, pos));
    }

    /** How fast meat cures in a spot like {@code spot}. */
    public static int speed(Spot spot) {
        return switch (spot) {
            case TOO_WARM, TOO_BRIGHT -> 0;
            case DARK -> 1;
            case ROOT_CELLAR -> Math.max(1, (int) Math.round(Config.ROOT_CELLAR_AGING_SPEED.get()));
        };
    }

    /** Whether a fire, lava or a lit campfire or furnace ({@code #reikosfarming:cellar_heat_sources}) is within {@link #HEAT_RANGE}. */
    public static boolean isNearHeat(Level level, BlockPos pos) {
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-HEAT_RANGE, -HEAT_RANGE, -HEAT_RANGE), pos.offset(HEAT_RANGE, HEAT_RANGE, HEAT_RANGE))) {
            if (CellarScan.isBurning(level.getBlockState(near))) {
                return true;
            }
        }
        return false;
    }

    // --- Quality

    /** Whether {@code stack} is cured meat that can still age to a better quality. */
    public static boolean canAge(ItemStack stack) {
        return stack.is(CURED_MEATS) && CropQuality.get(stack) != Quality.GOLD;
    }

    /** {@code stack} a quality better: plain or bronze to silver, silver to gold. Gold stays gold. */
    public static ItemStack betterQuality(ItemStack stack) {
        Quality quality = CropQuality.get(stack);
        Quality better = quality == Quality.SILVER || quality == Quality.GOLD ? Quality.GOLD : Quality.SILVER;
        return CropQuality.withQuality(stack.copy(), better);
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Curing::registerCapabilities);
    }

    /** Hoppers and pipes hang meat on a rack and take cured meat down (in a root cellar, once it's gold). */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CURING_RACK_BLOCK_ENTITY.get(), (rack, side) -> rack.getItemHandler());
    }
}
