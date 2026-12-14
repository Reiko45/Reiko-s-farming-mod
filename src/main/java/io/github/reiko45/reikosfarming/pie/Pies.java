package io.github.reiko45.reikosfarming.pie;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Pies and quiches of whatever the farm grows, baked in the Bakery Oven or on the Stone Hearth, and set down whole to eat a slice
 * at a time.
 *
 * <ul>
 *   <li>Shortcrust Pastry (flour and butter) lines the dish. Made up at the crafting table, a pie takes what's in it: three of
 *       one fruit and a sweetener under a second crust for a Fruit Pie, two of one meat and a vegetable for a Meat Pie, or eggs,
 *       cheese and a filling in one crust for a Quiche. Each is named for its filling (a Cherry Pie, a Beef Pie, a Mushroom
 *       Quiche, a Quiche Lorraine of bacon) and drawn in its colours (see {@link PieFillings}).</li>
 *   <li>Where there's a pie of that filling already (HarvestCraft's Cherry Pie or Beef Pot Pie, or the oven's own Apple Pie),
 *       that's what comes out of the oven instead.</li>
 *   <li>Set down, a pie is cut in four and eaten a slice at a time, like a cake ({@link PieBlock}).</li>
 * </ul>
 */
public final class Pies {
    /** What a pie is filled with: the fruit, meat or vegetable it was made from. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Item>> FILLING =
            ModRegistries.DATA_COMPONENTS.registerComponentType("pie_filling",
                    builder -> builder.persistent(BuiltInRegistries.ITEM.byNameCodec()).networkSynchronized(ByteBufCodecs.registry(Registries.ITEM)));

    /** Flour rubbed into butter and pressed together: what pie dishes are lined with. */
    public static final DeferredItem<Item> SHORTCRUST_PASTRY = ModRegistries.ITEMS.registerSimpleItem("shortcrust_pastry");

    static final Map<PieKind, DeferredItem<RawPieItem>> RAW = new EnumMap<>(PieKind.class);
    static final Map<PieKind, DeferredBlock<PieBlock>> BLOCKS = new EnumMap<>(PieKind.class);
    static final Map<PieKind, DeferredItem<PieItem>> ITEMS = new EnumMap<>(PieKind.class);

    static {
        for (PieKind kind : PieKind.values()) {
            RAW.put(kind, ModRegistries.ITEMS.register("raw_" + kind.id(), () -> new RawPieItem(kind, new Item.Properties().stacksTo(16))));
            DeferredBlock<PieBlock> block = ModRegistries.BLOCKS.register(kind.id(),
                    () -> new PieBlock(kind, BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_ORANGE)
                            .strength(0.5F)
                            .sound(SoundType.WOOL)
                            .forceSolidOn()
                            .pushReaction(PushReaction.DESTROY)));
            BLOCKS.put(kind, block);
            ITEMS.put(kind, ModRegistries.ITEMS.register(kind.id(), () -> new PieItem(kind, block.get(), new Item.Properties().stacksTo(16))));
        }
    }

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PieBlockEntity>> PIE_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("pie", () -> BlockEntityType.Builder.of(PieBlockEntity::new,
                    PieKind.FRUIT.block().get(), PieKind.MEAT.block().get(), PieKind.QUICHE.block().get()).build(null));

    /** Crafting recipes that make up a raw pie and fill it with what's in it ({@link PieRecipe}). */
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<PieRecipe>> PIE_RECIPE_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("filled_pie", PieRecipe.Serializer::new);

    // --- Tags

    /** What lines a pie dish: Shortcrust Pastry, or Puff Pastry. */
    public static final TagKey<Item> PIE_CRUSTS = ItemTags.create(ReikosFarming.id("pie_crusts"));
    /** What fills a Fruit Pie: any fruit or berry. */
    public static final TagKey<Item> PIE_FRUITS = ItemTags.create(ReikosFarming.id("pie_fruits"));
    /** What fills a Meat Pie: any meat or fish but pufferfish, raw or cooked. */
    public static final TagKey<Item> PIE_MEATS = ItemTags.create(ReikosFarming.id("pie_meats"));
    /** What goes into a Meat Pie with the meat: any vegetable. */
    public static final TagKey<Item> PIE_VEGETABLES = ItemTags.create(ReikosFarming.id("pie_vegetables"));
    /** What fills a Quiche: vegetables, mushrooms, herbs, bacon, ham or fish. */
    public static final TagKey<Item> QUICHE_FILLINGS = ItemTags.create(ReikosFarming.id("quiche_fillings"));
    /** What makes a Quiche a Quiche Lorraine: bacon. */
    public static final TagKey<Item> QUICHE_LORRAINE = ItemTags.create(ReikosFarming.id("quiche_lorraine"));
    /** Every pie and quiche, raw or baked. */
    public static final TagKey<Item> PIES = ItemTags.create(ReikosFarming.id("pies"));

    private Pies() {
    }

    /** The pastry, then each raw pie and its baked pie, in the creative tab after the other pastries. */
    public static List<DeferredItem<? extends Item>> goods() {
        List<DeferredItem<? extends Item>> goods = new ArrayList<>();
        goods.add(SHORTCRUST_PASTRY);
        for (PieKind kind : PieKind.values()) {
            goods.add(kind.raw());
            goods.add(kind.item());
        }
        return goods;
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void bootstrap() {
    }
}
