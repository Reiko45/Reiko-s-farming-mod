package io.github.reiko45.reikosfarming.dairysheep;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.dairy.AgedCheeseWheelBlock;
import io.github.reiko45.reikosfarming.dairy.CheeseWheelBlock;
import io.github.reiko45.reikosfarming.parlor.MilkBottleItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MilkBucketItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Dairy sheep and their cheeses: sheep milk from East Friesian, Lacaune and Awassi ewes, and the three great sheep's milk cheeses.
 *
 * <ul>
 *   <li><b>Sheep milk.</b> A bucket milks a grown dairy sheep (no other sheep gives milk), and so does a Milking Machine; once
 *       milked she needs a graze (grass, or a Feeding Trough's feed) or {@code sheepMilkRefillTime} ticks before she has milk again
 *       ({@link SheepMilking}). It drinks like milk and goes wherever milk does, bottles too.</li>
 *   <li><b>Pecorino.</b> Four buckets of sheep milk in a Cheese Press make a Pecorino Wheel, which ages like any cheese wheel into an
 *       Aged Pecorino Wheel and four slices of hard, salty Pecorino.</li>
 *   <li><b>Feta.</b> Sheep milk set into curds in a Cheese Kettle ladles out as Sheep's Milk Curds. Two of them pressed with Salt make
 *       a Fresh Feta, which brines in a Fermentation Crock of water into Feta.</li>
 *   <li><b>Roquefort.</b> Two Sheep's Milk Curds and Blue Mold make a Fresh Roquefort, a blue cheese that only ripens in a cave: set
 *       down on natural stone somewhere dark, and pierced like any blue (see {@link io.github.reiko45.reikosfarming.softcheese}).</li>
 * </ul>
 *
 * <p>The cheeses are cheese to every recipe that asks for it ({@code c:cheese}), and make a Greek Salad and Cacio e Pepe.
 */
public final class DairySheep {
    // --- Milk

    /** What a dairy sheep gives when milked: drinks like milk, and counts as milk in every recipe that takes {@code c:buckets/milk}. */
    public static final DeferredItem<MilkBucketItem> SHEEP_MILK_BUCKET = ModRegistries.ITEMS.register("sheep_milk_bucket",
            () -> new MilkBucketItem(new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    /** A quarter of a bucket of sheep milk, in a glass bottle. */
    public static final DeferredItem<MilkBottleItem> SHEEP_MILK_BOTTLE = ModRegistries.ITEMS.register("sheep_milk_bottle",
            () -> new MilkBottleItem(new Item.Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE)));

    /** When a milked dairy sheep has her milk back by itself, as a game time; 0 (and not saved) if she has milk now. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> MILK_BACK =
            ModRegistries.ATTACHMENT_TYPES.register("sheep_milk_back",
                    () -> AttachmentType.builder(() -> 0L).serialize(Codec.LONG, time -> time != 0L).build());

    // --- Curds and feta

    /** Curds ladled from a Cheese Kettle of sheep milk: rich and sweet, eaten from the bowl, or made into feta and Roquefort. */
    public static final DeferredItem<Item> SHEEP_MILK_CURDS = ModRegistries.ITEMS.register("sheep_milk_curds",
            () -> new Item(new Item.Properties().stacksTo(16).craftRemainder(Items.BOWL)
                    .food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.5F).usingConvertsTo(Items.BOWL).build())));
    /** Sheep's milk curds pressed into a salted block, ready to brine in a Fermentation Crock. */
    public static final DeferredItem<io.github.reiko45.reikosfarming.item.HintedItem> FRESH_FETA = ModRegistries.ITEMS.register("fresh_feta",
            () -> new io.github.reiko45.reikosfarming.item.HintedItem(new Item.Properties()));
    /** Brined feta: white, crumbly and salty. */
    public static final DeferredItem<Item> FETA = food("feta", 3, 0.6F);

    // --- Pecorino: pressed from sheep milk, aged like a cheese wheel

    public static final DeferredItem<Item> PECORINO = food("pecorino", 4, 0.9F);
    public static final DeferredBlock<AgedCheeseWheelBlock> AGED_PECORINO_WHEEL = ModRegistries.BLOCKS.register("aged_pecorino_wheel",
            () -> new AgedCheeseWheelBlock(cheeseProperties(MapColor.TERRACOTTA_BROWN), () -> PECORINO.get()));
    public static final DeferredItem<BlockItem> AGED_PECORINO_WHEEL_ITEM = blockItem(AGED_PECORINO_WHEEL);
    public static final DeferredBlock<CheeseWheelBlock> PECORINO_WHEEL = ModRegistries.BLOCKS.register("pecorino_wheel",
            () -> new CheeseWheelBlock(cheeseProperties(MapColor.TERRACOTTA_WHITE), () -> AGED_PECORINO_WHEEL.get()));
    public static final DeferredItem<BlockItem> PECORINO_WHEEL_ITEM = blockItem(PECORINO_WHEEL);

    // --- Dishes

    /** Feta and olives with fresh vegetables. */
    public static final DeferredItem<Item> GREEK_SALAD = bowlFood("greek_salad", 7, 0.7F);
    /** Pasta tossed with grated pecorino and black pepper. */
    public static final DeferredItem<Item> CACIO_E_PEPE = bowlFood("cacio_e_pepe", 9, 0.8F);

    // --- Tags

    /** Sheep milk, in buckets and bottles. Four buckets of it in a Cheese Press make Pecorino; in a Cheese Kettle, Sheep's Milk Curds. */
    public static final TagKey<Item> SHEEP_MILK = ItemTags.create(ReikosFarming.id("sheep_milk"));
    /** What goes in a Greek Salad besides the feta and olives: tomatoes, cucumbers, onions, lettuce, peppers, or any vegetable. */
    public static final TagKey<Item> SALAD_VEGETABLES = ItemTags.create(ReikosFarming.id("greek_salad_vegetables"));

    /** The milk, after the camel's and reindeer's in the creative tab. */
    public static final List<DeferredItem<? extends Item>> MILK = List.of(SHEEP_MILK_BUCKET, SHEEP_MILK_BOTTLE);
    /** The curds, feta, pecorino and the dishes, right after the soft cheeses. */
    public static final List<DeferredItem<? extends Item>> CHEESES = List.of(SHEEP_MILK_CURDS, FRESH_FETA, FETA, PECORINO_WHEEL_ITEM,
            AGED_PECORINO_WHEEL_ITEM, PECORINO, GREEK_SALAD, CACIO_E_PEPE);

    private DairySheep() {
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.register(name, () -> new Item(new Item.Properties()
                .food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build())));
    }

    private static DeferredItem<Item> bowlFood(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.register(name, () -> new Item(new Item.Properties().stacksTo(16).craftRemainder(Items.BOWL)
                .food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).usingConvertsTo(Items.BOWL).build())));
    }

    private static DeferredItem<BlockItem> blockItem(DeferredBlock<?> block) {
        return ModRegistries.ITEMS.register(block.getId().getPath(), () -> new BlockItem(block.get(), new Item.Properties().stacksTo(16)));
    }

    private static BlockBehaviour.Properties cheeseProperties(MapColor color) {
        return BlockBehaviour.Properties.of()
                .mapColor(color)
                .forceSolidOn()
                .strength(0.5F)
                .sound(SoundType.WOOL)
                .pushReaction(PushReaction.DESTROY);
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(SheepMilking::onEntityInteract);
    }
}
