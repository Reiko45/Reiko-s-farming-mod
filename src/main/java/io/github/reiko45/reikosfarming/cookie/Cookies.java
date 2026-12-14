package io.github.reiko45.reikosfarming.cookie;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Cookies and biscuits, cut into shapes, and gingerbread houses.
 *
 * <ul>
 *   <li>Shortbread Dough (flour, butter, sugar), Gingerbread Dough (flour, butter, molasses or honey, and ginger or cinnamon) and
 *       Oat Cookie Dough (oats, flour, butter, sugar) are mixed at the crafting table.</li>
 *   <li>A Cookie Cutter turns (right-click) between rounds, hearts, stars and little people. Crafted with a dough, it cuts four
 *       cookies of its shape and comes back out of the grid.</li>
 *   <li>The cut cookies bake in the Bakery Oven, or on a warm Stone Hearth Oven, keeping their shape: Heart Shortbread, Star Oat
 *       Cookies, a Gingerbread Man.</li>
 *   <li>Gingerbread (any shape), a Frosting and Sprinkles build a Gingerbread House to set on the table: a candle inside lights
 *       its windows, and it's eaten a piece at a time.</li>
 * </ul>
 */
public final class Cookies {
    /** The shape a cookie or a Cookie Cutter is in. None means round. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CookieShape>> SHAPE =
            ModRegistries.DATA_COMPONENTS.registerComponentType("cookie_shape",
                    builder -> builder.persistent(CookieShape.CODEC).networkSynchronized(CookieShape.STREAM_CODEC));

    static final Map<CookieKind, DeferredItem<Item>> DOUGHS = new EnumMap<>(CookieKind.class);
    static final Map<CookieKind, DeferredItem<CookieItem>> UNBAKED = new EnumMap<>(CookieKind.class);
    static final Map<CookieKind, DeferredItem<CookieItem>> BAKED = new EnumMap<>(CookieKind.class);

    static {
        for (CookieKind kind : CookieKind.values()) {
            DOUGHS.put(kind, ModRegistries.ITEMS.registerSimpleItem(kind.id() + "_dough"));
            UNBAKED.put(kind, ModRegistries.ITEMS.register("unbaked_" + kind.id(), () -> new CookieItem(kind, false, new Item.Properties())));
            BAKED.put(kind, ModRegistries.ITEMS.register(kind.id(), () -> new CookieItem(kind, true, new Item.Properties()
                    .food(new FoodProperties.Builder().nutrition(kind.nutrition()).saturationModifier(kind.saturation()).fast().build()))));
        }
    }

    /** A ring of bent iron to cut cookies with. */
    public static final DeferredItem<CookieCutterItem> COOKIE_CUTTER = ModRegistries.ITEMS.register("cookie_cutter",
            () -> new CookieCutterItem(new Item.Properties().stacksTo(1)));

    public static final DeferredBlock<GingerbreadHouseBlock> GINGERBREAD_HOUSE = ModRegistries.BLOCKS.register("gingerbread_house",
            () -> new GingerbreadHouseBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_ORANGE)
                    .strength(0.5F)
                    .sound(SoundType.WOOD)
                    .lightLevel(GingerbreadHouseBlock::lightLevel)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> GINGERBREAD_HOUSE_ITEM = ModRegistries.ITEMS.register("gingerbread_house",
            () -> new BlockItem(GINGERBREAD_HOUSE.get(), new Item.Properties().stacksTo(16)));

    // --- Tags

    /** What spices gingerbread: ginger (HarvestCraft's), or ground cinnamon. */
    public static final TagKey<Item> GINGERBREAD_SPICES = ItemTags.create(ReikosFarming.id("gingerbread_spices"));
    /** What sweetens gingerbread: molasses or honey. */
    public static final TagKey<Item> GINGERBREAD_SYRUPS = ItemTags.create(ReikosFarming.id("gingerbread_syrups"));
    /** Every cookie dough, cut or not. */
    public static final TagKey<Item> COOKIE_DOUGHS = ItemTags.create(ReikosFarming.id("cookie_doughs"));

    /** The cutter, each dough, its cut cookies and its baked ones, then the Gingerbread House, in the tab after the cakes. */
    public static final List<DeferredItem<? extends Item>> GOODS;

    static {
        List<DeferredItem<? extends Item>> goods = new ArrayList<>();
        goods.add(COOKIE_CUTTER);
        for (CookieKind kind : CookieKind.values()) {
            goods.add(kind.dough());
            goods.add(kind.unbaked());
            goods.add(kind.baked());
        }
        goods.add(GINGERBREAD_HOUSE_ITEM);
        GOODS = List.copyOf(goods);
    }

    private Cookies() {
    }

    /** The shape {@code stack} (a cookie or a cutter) is in: round if it has none. */
    public static CookieShape shapeOf(ItemStack stack) {
        return stack.getOrDefault(SHAPE.get(), CookieShape.ROUND);
    }

    /** Puts {@code stack} in {@code shape}. A round one carries no shape, so it stacks with any other round one. */
    public static void setShape(ItemStack stack, CookieShape shape) {
        if (shape == CookieShape.ROUND) {
            stack.remove(SHAPE.get());
        } else {
            stack.set(SHAPE.get(), shape);
        }
    }

    /** Whether {@code stack} comes in shapes: a cookie, cut or baked. */
    public static boolean takesShape(ItemStack stack) {
        return stack.getItem() instanceof CookieItem;
    }

    /** {@code count} cookies of {@code kind}, cut or baked, in {@code shape}. */
    public static ItemStack cookie(CookieKind kind, boolean baked, CookieShape shape, int count) {
        ItemStack stack = new ItemStack(baked ? kind.baked().get() : kind.unbaked().get(), count);
        setShape(stack, shape);
        return stack;
    }

    /**
     * What an oven makes of {@code ingredients} when its recipe makes {@code result}: cut cookies bake in the shape they were cut,
     * anything else as it is. The Bakery Oven and the Stone Hearth Oven call this.
     */
    public static ItemStack baked(ItemStack result, List<ItemStack> ingredients) {
        if (!takesShape(result)) {
            return result;
        }
        for (ItemStack ingredient : ingredients) {
            if (takesShape(ingredient)) {
                ItemStack shaped = result.copy();
                setShape(shaped, shapeOf(ingredient));
                return shaped;
            }
        }
        return result;
    }

    /** What the creative tab shows for {@code item}: the baked cookies in every shape, and everything else as itself. */
    public static List<ItemStack> tabStacks(Item item) {
        for (CookieKind kind : CookieKind.values()) {
            if (item == kind.baked().get()) {
                List<ItemStack> stacks = new ArrayList<>();
                for (CookieShape shape : CookieShape.values()) {
                    stacks.add(cookie(kind, true, shape, 1));
                }
                return stacks;
            }
        }
        return List.of(new ItemStack(item));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void bootstrap() {
    }
}
