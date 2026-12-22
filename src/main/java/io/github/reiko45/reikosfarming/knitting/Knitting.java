package io.github.reiko45.reikosfarming.knitting;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.drinks.Drinks;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * Spinning and knitting: the Spinning Wheel spins wool, Llama Fiber, silk, Yak Fiber and Bison Wool into yarn, and Knitting
 * Needles knit the yarn into warm clothes (a Knit Cap, a Scarf, a Sweater and Socks) that keep the frost off you in snowy
 * places (see {@link ColdWeather}).
 *
 * <ul>
 *   <li>Yarn keeps the colour of what it was spun from (blue wool spins blue yarn, a brown llama's fiber brown yarn), and a
 *       Dye Vat dyes it like cloth. Clothes come out in the colour of their yarn, mixed if the yarn was, and dye in the
 *       crafting grid like leather.</li>
 *   <li>What the yarn was decides how the clothes wear: llama yarn is warm, yak yarn the warmest, silk lasts twice as long,
 *       and bison yarn is both warm and hard-wearing.</li>
 * </ul>
 */
public final class Knitting {
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, ReikosFarming.MOD_ID);

    // --- The Spinning Wheel

    public static final DeferredBlock<SpinningWheelBlock> SPINNING_WHEEL = ModRegistries.BLOCKS.register("spinning_wheel",
            () -> new SpinningWheelBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> SPINNING_WHEEL_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(SPINNING_WHEEL);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SpinningWheelBlockEntity>> SPINNING_WHEEL_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("spinning_wheel",
                    () -> BlockEntityType.Builder.of(SpinningWheelBlockEntity::new, SPINNING_WHEEL.get()).build(null));

    public static final DeferredHolder<RecipeType<?>, RecipeType<SpinningRecipe>> SPINNING_TYPE =
            ModRegistries.RECIPE_TYPES.register("spinning", () -> RecipeType.simple(ReikosFarming.id("spinning")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SpinningRecipe>> SPINNING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("spinning", SpinningRecipe.Serializer::new);

    // --- Yarn

    /** Spun from wool (one makes four), in the wool's colour, or from rabbit fur. */
    public static final DeferredItem<Item> WOOL_YARN = ModRegistries.ITEMS.registerSimpleItem("wool_yarn");
    /** Spun from Llama Fiber, one for one, in the llama's colour: a warm yarn. */
    public static final DeferredItem<Item> LLAMA_YARN = ModRegistries.ITEMS.registerSimpleItem("llama_yarn");
    /** Reeled from a Silk Cocoon (two from each) or spun from Silk Thread: the strongest yarn. */
    public static final DeferredItem<Item> SILK_YARN = ModRegistries.ITEMS.registerSimpleItem("silk_yarn");
    /** Spun from Yak Fiber, one for one, in the yak's colour: the warmest yarn. */
    public static final DeferredItem<Item> YAK_YARN = ModRegistries.ITEMS.registerSimpleItem("yak_yarn");
    /** Spun from Bison Wool, one for one: a dark brown yarn, warm and hard-wearing. */
    public static final DeferredItem<Item> BISON_YARN = ModRegistries.ITEMS.registerSimpleItem("bison_yarn");
    /** Spun from Camel Hair, one for one: a tawny yarn, soft, warm and hard-wearing. */
    public static final DeferredItem<Item> CAMEL_YARN = ModRegistries.ITEMS.registerSimpleItem("camel_yarn");
    /** Spun from an Angora goat's Mohair, one for one: a lustrous yarn, warm and hard-wearing. */
    public static final DeferredItem<Item> MOHAIR_YARN = ModRegistries.ITEMS.registerSimpleItem("mohair_yarn");
    /** Spun from Alpaca Fiber, two for one: fine, soft yarn in the alpaca's natural shade. */
    public static final DeferredItem<Item> ALPACA_YARN = ModRegistries.ITEMS.register("alpaca_yarn",
            () -> new io.github.reiko45.reikosfarming.alpaca.ShadedFiberItem(new Item.Properties()));
    /** Spun from a musk ox's Qiviut, two for one: a soft greyish brown, the finest and warmest yarn. */
    public static final DeferredItem<Item> QIVIUT_YARN = ModRegistries.ITEMS.registerSimpleItem("qiviut_yarn");
    /** Spun from the wool a mountain goat rubs off, two for one: snowy white, very warm and the hardest-wearing yarn. */
    public static final DeferredItem<Item> MOUNTAIN_GOAT_YARN = ModRegistries.ITEMS.registerSimpleItem("mountain_goat_yarn");
    /** Spun from Vicuña Fiber, two for one: golden, and the finest yarn in the world. */
    public static final DeferredItem<Item> VICUNA_YARN = ModRegistries.ITEMS.registerSimpleItem("vicuna_yarn");

    // --- Knitting

    /** Two needles that knit yarn into clothes in the crafting grid, and come back a little more worn each time. */
    public static final DeferredItem<KnittingNeedlesItem> KNITTING_NEEDLES = ModRegistries.ITEMS.register("knitting_needles",
            () -> new KnittingNeedlesItem(new Item.Properties().durability(KnittingNeedlesItem.DURABILITY)));

    /** What knitted clothes are, as armour: as light as leather, a little less protective, and dyeable. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> KNIT = ARMOR_MATERIALS.register("knit", () -> new ArmorMaterial(
            Util.make(new EnumMap<>(ArmorItem.Type.class), defense -> {
                defense.put(ArmorItem.Type.BOOTS, 1);
                defense.put(ArmorItem.Type.LEGGINGS, 1);
                defense.put(ArmorItem.Type.CHESTPLATE, 2);
                defense.put(ArmorItem.Type.HELMET, 1);
                defense.put(ArmorItem.Type.BODY, 2);
            }),
            15,
            SoundEvents.ARMOR_EQUIP_LEATHER,
            () -> Ingredient.of(Knitting.YARN),
            List.of(new ArmorMaterial.Layer(ReikosFarming.id("knit"), "", true)),
            0.0F,
            0.0F));
    /** How much longer knitted clothes last than the durability their slot gives them: leather's five. */
    public static final int DURABILITY_FACTOR = 5;

    public static final DeferredItem<KnitwearItem> KNIT_CAP = knitwear("knit_cap", ArmorItem.Type.HELMET, KnitwearItem.Look.CAP);
    /** Worn in the head slot, wrapped round the neck. */
    public static final DeferredItem<KnitwearItem> SCARF = knitwear("scarf", ArmorItem.Type.HELMET, KnitwearItem.Look.SCARF);
    public static final DeferredItem<KnitwearItem> SWEATER = knitwear("sweater", ArmorItem.Type.CHESTPLATE, KnitwearItem.Look.SWEATER);
    public static final DeferredItem<KnitwearItem> SOCKS = knitwear("socks", ArmorItem.Type.BOOTS, KnitwearItem.Look.SOCKS);

    /** What a knitted piece was knitted from, which decides how warm it is and how long it lasts. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<YarnKind>> KNIT_YARN =
            ModRegistries.DATA_COMPONENTS.registerComponentType("knit_yarn",
                    builder -> builder.persistent(YarnKind.CODEC).networkSynchronized(YarnKind.STREAM_CODEC));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<KnittingRecipe>> KNITTING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("knitting", KnittingRecipe.Serializer::new);

    // --- Keeping warm

    /** Warm all through from a hot drink or a bowl of soup: two more warmth against the cold for each level. */
    public static final DeferredHolder<MobEffect, WarmthEffect> WARMTH = Drinks.MOB_EFFECTS.register("warmth", WarmthEffect::new);

    /**
     * How frozen the cold is making a player right now, as the ticks of frost it's taking them towards; worked out once a
     * second (see {@link ColdWeather}). Not saved.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> CHILL =
            ModRegistries.ATTACHMENT_TYPES.register("chill", () -> AttachmentType.builder(() -> 0).build());
    /** Whether a player has been told why they're getting cold since they joined. Not saved. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> TOLD_ABOUT_CHILL =
            ModRegistries.ATTACHMENT_TYPES.register("told_about_chill", () -> AttachmentType.builder(() -> false).build());

    // --- Tags

    /** The four yarns. Knitting Needles knit any of them, and they mend knitted clothes on an anvil. */
    public static final TagKey<Item> YARN = ItemTags.create(ReikosFarming.id("yarn"));
    /** The knitted clothes. */
    public static final TagKey<Item> KNITWEAR = ItemTags.create(ReikosFarming.id("knitwear"));
    /**
     * What warms you through when you eat or drink it, giving you {@link #WARMTH}: hot cocoa, tea, coffee, herbal teas and
     * soups. A drink chilled in an Ice Box doesn't.
     */
    public static final TagKey<Item> WARMING_FOODS = ItemTags.create(ReikosFarming.id("warming_foods"));
    /**
     * Blocks you can warm yourself at, when they're burning: campfires, fires, lava, magma, lit furnaces and smokers. The same
     * as what keeps a root cellar warm.
     */
    public static final TagKey<Block> WARMING_BLOCKS = BlockTags.create(ReikosFarming.id("warming_blocks"));

    /** The Spinning Wheel, in the creative tab right after the Weaving Loom. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(SPINNING_WHEEL_ITEM);
    /** The yarn, the needles and the clothes, in the creative tab right after the Llama Cloth. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(WOOL_YARN, LLAMA_YARN, SILK_YARN, YAK_YARN, BISON_YARN,
            CAMEL_YARN, MOHAIR_YARN, ALPACA_YARN, QIVIUT_YARN, MOUNTAIN_GOAT_YARN, VICUNA_YARN, KNITTING_NEEDLES, KNIT_CAP, SCARF, SWEATER, SOCKS);
    /** The yarns, in order. */
    public static final List<DeferredItem<Item>> YARNS = List.of(WOOL_YARN, LLAMA_YARN, SILK_YARN, YAK_YARN, BISON_YARN, CAMEL_YARN,
            MOHAIR_YARN, ALPACA_YARN, QIVIUT_YARN, MOUNTAIN_GOAT_YARN, VICUNA_YARN);
    /** The knitted clothes, head to toe. */
    public static final List<DeferredItem<KnitwearItem>> CLOTHES = List.of(KNIT_CAP, SCARF, SWEATER, SOCKS);

    private Knitting() {
    }

    private static DeferredItem<KnitwearItem> knitwear(String name, ArmorItem.Type type, KnitwearItem.Look look) {
        return ModRegistries.ITEMS.register(name, () -> new KnitwearItem(KNIT, type, look, new Item.Properties()
                .durability(type.getDurability(DURABILITY_FACTOR))
                .component(KNIT_YARN.get(), YarnKind.WOOL)
                .component(DataComponents.DYED_COLOR, new DyedItemColor(YarnKind.WOOL.naturalColor(), false))));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        ARMOR_MATERIALS.register(modEventBus);
        modEventBus.addListener(Knitting::registerCapabilities);
        modEventBus.addListener((RegisterDataMapTypesEvent event) -> event.register(ColdWeather.WARMTH_MAP));
        NeoForge.EVENT_BUS.addListener(ColdWeather::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(ColdWeather::onFinishUsing);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, SPINNING_WHEEL_BLOCK_ENTITY.get(), (wheel, side) -> wheel.getItemHandler());
    }
}
