package io.github.reiko45.reikosfarming.holiday;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Holiday breads, which bake in a Bakery Oven only in their season, or by festive decorations.
 *
 * <ul>
 *   <li>Hot Cross Buns, spiced fruit buns marked with a cross, for Lent and Easter: from Ash Wednesday to Easter Monday.</li>
 *   <li>Stollen, a German loaf of fruit, nuts and butter under a snow of sugar, and Panettone, a tall Italian dome of sourdough with
 *       candied citrus and raisins, for Christmas: from 1 December to 6 January. Stollen keeps for weeks: it never goes stale.</li>
 *   <li>King Cake, a ring of cinnamon brioche in purple, green and gold, for Carnival: from Epiphany, 6 January, to Mardi Gras.
 *       Set down, it's eaten a slice at a time, and one slice hides a tiny baby: whoever finds it gets a Paper Crown.</li>
 * </ul>
 *
 * <p>The seasons go by the real calendar (the server's date; config {@code holidayCalendar}). Out of season, a holiday's bread
 * still bakes in an oven with enough of that holiday's decorations near it ({@code holidayDecorations} within
 * {@code holidayDecorationRange}): Evergreen Garlands or Wreaths for Christmas, Spring Garlands for Easter, Carnival Garlands for
 * Carnival (block tags {@code reikosfarming:festive_decorations/<holiday>}). What's a holiday bread is the item tag
 * {@code reikosfarming:holiday_bakes/<holiday>}, so a data pack can add its own.
 */
public final class HolidayBreads {
    // --- The breads

    /** Sweet dough with dried fruit and cinnamon, shaped into buns and marked with a cross of flour paste. */
    public static final DeferredItem<HolidayDoughItem> HOT_CROSS_BUN_DOUGH = dough("hot_cross_bun_dough", Holiday.EASTER);
    /** A soft, spiced fruit bun with a white cross on top, glazed sticky. Best toasted once it's a day old. */
    public static final DeferredItem<Item> HOT_CROSS_BUN = food("hot_cross_bun", 5, 0.6F);
    /** Rich dough of butter, dried fruit and nuts, folded over into a loaf. */
    public static final DeferredItem<HolidayDoughItem> STOLLEN_DOUGH = dough("stollen_dough", Holiday.CHRISTMAS);
    /** A German Christmas loaf of fruit, nuts and butter under a thick snow of sugar. It keeps for weeks: it never goes stale. */
    public static final DeferredItem<Item> STOLLEN = food("stollen", 9, 0.9F);
    /** Sourdough enriched with eggs and butter, full of candied citrus and raisins, in a tall paper case. */
    public static final DeferredItem<HolidayDoughItem> PANETTONE_DOUGH = dough("panettone_dough", Holiday.CHRISTMAS);
    /** A tall, light, golden Italian Christmas bread, full of candied citrus and raisins. */
    public static final DeferredItem<Item> PANETTONE = food("panettone", 9, 0.8F);
    /** Brioche dough with butter and cinnamon, twisted into a ring. */
    public static final DeferredItem<HolidayDoughItem> KING_CAKE_RING = dough("king_cake_ring", Holiday.CARNIVAL);

    /** A King Cake, set down and eaten a slice at a time: one slice hides the baby. */
    public static final DeferredBlock<KingCakeBlock> KING_CAKE = ModRegistries.BLOCKS.register("king_cake",
            () -> new KingCakeBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .forceSolidOn()
                    .strength(0.5F)
                    .sound(SoundType.WOOL)
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> KING_CAKE_ITEM = ModRegistries.ITEMS.register("king_cake",
            () -> new BlockItem(KING_CAKE.get(), new Item.Properties().stacksTo(1)));
    /** What finding the baby in a King Cake wins: a gold Paper Crown, worn on the head. */
    public static final DeferredItem<PaperCrownItem> PAPER_CROWN = ModRegistries.ITEMS.register("paper_crown",
            () -> new PaperCrownItem(new Item.Properties().stacksTo(1)));

    // --- Festive decorations

    /** Christmas: swags of spruce with red bows and gold baubles. */
    public static final DeferredBlock<GarlandBlock> EVERGREEN_GARLAND = garland("evergreen_garland", Holiday.CHRISTMAS, MapColor.COLOR_GREEN);
    /** Easter: a ribbon strung with painted eggs and spring flowers. */
    public static final DeferredBlock<GarlandBlock> SPRING_GARLAND = garland("spring_garland", Holiday.EASTER, MapColor.COLOR_PINK);
    /** Carnival: strings of purple, green and gold beads, with little masks. */
    public static final DeferredBlock<GarlandBlock> CARNIVAL_GARLAND = garland("carnival_garland", Holiday.CARNIVAL, MapColor.COLOR_PURPLE);
    public static final DeferredItem<BlockItem> EVERGREEN_GARLAND_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(EVERGREEN_GARLAND);
    public static final DeferredItem<BlockItem> SPRING_GARLAND_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(SPRING_GARLAND);
    public static final DeferredItem<BlockItem> CARNIVAL_GARLAND_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(CARNIVAL_GARLAND);
    /** Each holiday's garland. */
    public static final Map<Holiday, DeferredBlock<GarlandBlock>> GARLANDS = Map.of(Holiday.CHRISTMAS, EVERGREEN_GARLAND,
            Holiday.EASTER, SPRING_GARLAND, Holiday.CARNIVAL, CARNIVAL_GARLAND);

    /** The garlands, in the creative tab right after the Wreath. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(EVERGREEN_GARLAND_ITEM, SPRING_GARLAND_ITEM,
            CARNIVAL_GARLAND_ITEM);
    /** The breads and their doughs, and the crown, in the creative tab after the pies. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(HOT_CROSS_BUN_DOUGH, HOT_CROSS_BUN, STOLLEN_DOUGH, STOLLEN,
            PANETTONE_DOUGH, PANETTONE, KING_CAKE_RING, KING_CAKE_ITEM, PAPER_CROWN);

    // --- Tags

    /** The dried fruit of fruit breads: Dried Fruit, and HarvestCraft's Raisins. */
    public static final TagKey<Item> BREAD_FRUITS = ItemTags.create(ReikosFarming.id("bread_fruits"));
    /** The candied peel of a Panettone: oranges or lemons, any mod's. */
    public static final TagKey<Item> PANETTONE_CITRUS = ItemTags.create(ReikosFarming.id("panettone_citrus"));

    /** For tests: the date it is, instead of the server's. */
    @Nullable
    private static LocalDate testToday;

    private HolidayBreads() {
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.register(name,
                () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build())));
    }

    private static DeferredItem<HolidayDoughItem> dough(String name, Holiday holiday) {
        return ModRegistries.ITEMS.register(name, () -> new HolidayDoughItem(holiday, new Item.Properties()));
    }

    private static DeferredBlock<GarlandBlock> garland(String name, Holiday holiday, MapColor color) {
        return ModRegistries.BLOCKS.register(name, () -> new GarlandBlock(holiday, BlockBehaviour.Properties.of()
                .mapColor(color)
                .strength(0.2F)
                .sound(SoundType.AZALEA_LEAVES)
                .noCollission()
                .noOcclusion()
                .ignitedByLava()
                .pushReaction(PushReaction.DESTROY)));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
    }

    // --- When they bake

    /** Today's date, on the server's clock. */
    public static LocalDate today() {
        return testToday != null ? testToday : LocalDate.now();
    }

    /** Makes it {@code date} for the holiday breads, as a test might; null goes back to the real date. */
    public static void setToday(@Nullable LocalDate date) {
        testToday = date;
    }

    private static boolean followsCalendar() {
        return Config.SPEC.isLoaded() ? Config.HOLIDAY_CALENDAR.get() : Config.HOLIDAY_CALENDAR.getDefault();
    }

    /** Festive decorations a holiday bread needs near the oven out of season; 0 means they bake any time. */
    public static int decorationsNeeded() {
        return Config.SPEC.isLoaded() ? Config.HOLIDAY_DECORATIONS.get() : Config.HOLIDAY_DECORATIONS.getDefault();
    }

    /** Whether it's {@code holiday}'s season today, by the real calendar (and the calendar counts). */
    public static boolean inSeason(Holiday holiday) {
        return followsCalendar() && holiday.inSeason(today());
    }

    /** Whether {@code result} can bake in an oven at {@code pos}: it isn't a holiday bread, or it's its season, or it's festive there. */
    public static boolean canBake(Level level, BlockPos pos, ItemStack result) {
        Optional<Holiday> holiday = Holiday.of(result);
        return holiday.isEmpty() || inSeason(holiday.get()) || isDecorated(level, pos, holiday.get());
    }

    /** Whether there are enough of {@code holiday}'s decorations near {@code pos} to bake its breads out of season. */
    public static boolean isDecorated(Level level, BlockPos pos, Holiday holiday) {
        int needed = decorationsNeeded();
        return needed <= 0 || decorationsNear(level, pos, holiday, needed) >= needed;
    }

    /** How many of {@code holiday}'s decorations are within {@code holidayDecorationRange} of {@code pos}, counting up to {@code enough}. */
    public static int decorationsNear(Level level, BlockPos pos, Holiday holiday, int enough) {
        int range = Config.HOLIDAY_DECORATION_RANGE.get();
        int found = 0;
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-range, -range, -range), pos.offset(range, range, range))) {
            if (level.isLoaded(at) && level.getBlockState(at).is(holiday.decorations()) && ++found >= enough) {
                break;
            }
        }
        return found;
    }

    /** For a holiday dough's tooltip: when it bakes, and whether it's in season now. */
    public static List<Component> whenItBakes(Holiday holiday) {
        List<Component> lines = new ArrayList<>();
        int needed = decorationsNeeded();
        if (needed <= 0) {
            lines.add(Component.translatable("holiday.reikosfarming.any_time", holiday.displayName()).withStyle(ChatFormatting.GRAY));
            return lines;
        }
        if (followsCalendar()) {
            lines.add(Component.translatable("holiday.reikosfarming.bakes", holiday.displayName(), holiday.seasonText(), needed,
                    holiday.decorationsText()).withStyle(ChatFormatting.GRAY));
            if (holiday.inSeason(today())) {
                lines.add(Component.translatable("holiday.reikosfarming.in_season", holiday.displayName()).withStyle(ChatFormatting.GREEN));
            }
        } else {
            lines.add(Component.translatable("holiday.reikosfarming.bakes_decorated", holiday.displayName(), needed,
                    holiday.decorationsText()).withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }
}
