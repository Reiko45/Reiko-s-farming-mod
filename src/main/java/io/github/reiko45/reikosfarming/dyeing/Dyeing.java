package io.github.reiko45.reikosfarming.dyeing;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * Dye plants and the Dye Vat: indigo, madder and weld grow in the field and give blue, red and yellow dye, and a Dye Vat
 * full of dyed water colours the Linen and Cotton Cloth from the Weaving Loom, and Harvest Sacks, in any of the sixteen
 * colours.
 *
 * <p>A dyed piece keeps its colour in the {@code reikosfarming:dye_color} component and its name says so ("Blue Linen").
 * Six cloth of one colour and a stick make a banner of that colour, and three with three planks a bed. Soaking a dyed
 * piece in clear water washes the colour out again.
 */
public final class Dyeing {
    // --- The dye plants

    public static final DeferredBlock<DyeCropBlock> INDIGO_CROP = crop("indigo_crop", DyePlant.INDIGO, () -> Dyeing.INDIGO_SEEDS.get());
    public static final DeferredBlock<DyeCropBlock> MADDER_CROP = crop("madder_crop", DyePlant.MADDER, () -> Dyeing.MADDER_SEEDS.get());
    public static final DeferredBlock<DyeCropBlock> WELD_CROP = crop("weld_crop", DyePlant.WELD, () -> Dyeing.WELD_SEEDS.get());

    public static final DeferredItem<ItemNameBlockItem> INDIGO_SEEDS = ModRegistries.ITEMS.register("indigo_seeds",
            () -> new ItemNameBlockItem(INDIGO_CROP.get(), new Item.Properties()));
    public static final DeferredItem<ItemNameBlockItem> MADDER_SEEDS = ModRegistries.ITEMS.register("madder_seeds",
            () -> new ItemNameBlockItem(MADDER_CROP.get(), new Item.Properties()));
    public static final DeferredItem<ItemNameBlockItem> WELD_SEEDS = ModRegistries.ITEMS.register("weld_seeds",
            () -> new ItemNameBlockItem(WELD_CROP.get(), new Item.Properties()));
    /** Indigo's leaves, which give blue dye. */
    public static final DeferredItem<Item> INDIGO_LEAVES = ModRegistries.ITEMS.registerSimpleItem("indigo_leaves");
    /** Madder's roots, which give red dye. */
    public static final DeferredItem<Item> MADDER_ROOT = ModRegistries.ITEMS.registerSimpleItem("madder_root");
    /** Weld's flowering tops, which give yellow dye. */
    public static final DeferredItem<Item> WELD_FLOWERS = ModRegistries.ITEMS.registerSimpleItem("weld_flowers");

    // --- The Dye Vat

    public static final DeferredBlock<DyeVatBlock> DYE_VAT = ModRegistries.BLOCKS.register("dye_vat",
            () -> new DyeVatBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> DYE_VAT_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(DYE_VAT);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DyeVatBlockEntity>> DYE_VAT_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("dye_vat",
                    () -> BlockEntityType.Builder.of(DyeVatBlockEntity::new, DYE_VAT.get()).build(null));

    /** The colour of a dyed piece of cloth or Harvest Sack. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<DyeColor>> DYE_COLOR =
            ModRegistries.DATA_COMPONENTS.registerComponentType("dye_color",
                    builder -> builder.persistent(DyeColor.CODEC).networkSynchronized(DyeColor.STREAM_CODEC));

    /**
     * What colours a Dye Vat's bath besides ordinary dyes (which work by their {@code c:dyes} tags), and how many dyes
     * each counts for: data map {@code reikosfarming:vat_dyes}, in {@code data/<namespace>/data_maps/item/vat_dyes.json}.
     * The mod puts the three dye plants in it, each worth two dyes.
     */
    public static final DataMapType<Item, VatDye> VAT_DYES = DataMapType.builder(ReikosFarming.id("vat_dyes"),
            Registries.ITEM, VatDye.CODEC).build();

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<WildDyeSeedsModifier>> WILD_DYE_SEEDS_MODIFIER =
            ModRegistries.LOOT_MODIFIERS.register("wild_dye_seeds", () -> WildDyeSeedsModifier.CODEC);

    /** What a Dye Vat colours: cloth from the loom, Harvest Sacks, wool and carpets. Packs can add more. */
    public static final TagKey<Item> VAT_DYEABLE = ItemTags.create(ReikosFarming.id("vat_dyeable"));

    /** The seeds and produce, in the order they go in the creative tab. */
    public static final List<DeferredItem<? extends Item>> CROPS = List.of(INDIGO_SEEDS, INDIGO_LEAVES, MADDER_SEEDS, MADDER_ROOT,
            WELD_SEEDS, WELD_FLOWERS);

    private Dyeing() {
    }

    private static DeferredBlock<DyeCropBlock> crop(String name, DyePlant plant, java.util.function.Supplier<Item> seeds) {
        return ModRegistries.BLOCKS.register(name, () -> new DyeCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT), plant, seeds));
    }

    /** The three dye crop blocks. */
    public static List<DyeCropBlock> cropBlocks() {
        return List.of(INDIGO_CROP.get(), MADDER_CROP.get(), WELD_CROP.get());
    }

    // --- Dyed things

    /**
     * The colour {@code stack} was dyed in a Dye Vat, or null if it wasn't. Wool and carpets other than white count as
     * dyed in their colour.
     */
    @Nullable
    public static DyeColor colorOf(ItemStack stack) {
        DyeColor dyed = stack.get(DYE_COLOR.get());
        if (dyed != null) {
            return dyed;
        }
        DyeColor wool = WoolColors.colorOf(stack.getItem());
        return wool == DyeColor.WHITE ? null : wool;
    }

    /** Whether a Dye Vat can colour {@code stack}. */
    public static boolean isDyeable(ItemStack stack) {
        return !stack.isEmpty() && stack.is(VAT_DYEABLE);
    }

    /**
     * A copy of {@code stack} dyed {@code color}, its name saying so ("Blue Linen"). Wool and carpets turn into the block of that
     * colour. Alpaca fiber and yarn lose their natural shade to the dye.
     */
    public static ItemStack dyed(ItemStack stack, DyeColor color) {
        Item recolored = WoolColors.recolored(stack.getItem(), color);
        if (recolored != null) {
            return stack.transmuteCopy(recolored, stack.getCount());
        }
        ItemStack copy = stack.copy();
        // The dye takes the place of an alpaca fiber's natural shade.
        copy.remove(io.github.reiko45.reikosfarming.alpaca.Alpacas.SHADE.get());
        copy.set(DYE_COLOR.get(), color);
        copy.set(DataComponents.ITEM_NAME, Component.translatable("item.reikosfarming.dyed",
                Component.translatable("color.minecraft." + color.getName()), copy.getItem().getName(copy)));
        return copy;
    }

    /** A copy of {@code stack} with its dye washed out. Wool and carpets wash white. */
    public static ItemStack washed(ItemStack stack) {
        Item white = WoolColors.recolored(stack.getItem(), DyeColor.WHITE);
        if (white != null) {
            return stack.transmuteCopy(white, stack.getCount());
        }
        ItemStack copy = stack.copy();
        if (copy.has(DYE_COLOR.get())) {
            copy.remove(DYE_COLOR.get());
            copy.remove(DataComponents.ITEM_NAME);
        }
        return copy;
    }

    /**
     * What {@code stack} gives a Dye Vat's bath, or null if it isn't a dye: its {@code reikosfarming:vat_dyes} entry,
     * else, for any dye in a {@code c:dyes/<colour>} tag (all of vanilla's), one dye of that colour.
     */
    @Nullable
    public static VatDye vatDye(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        VatDye mapped = stack.getItemHolder().getData(VAT_DYES);
        if (mapped != null) {
            return mapped;
        }
        DyeColor color = DyeColor.getColor(stack);
        if (color == null && stack.is(DyeColor.BLACK.getTag())) {
            color = DyeColor.BLACK; // NeoForge's lookup stops just short of black
        }
        return color == null ? null : new VatDye(color, 1);
    }

    /** How many pieces one dye colours. */
    public static int clothPerDye() {
        return Config.DYE_VAT_CLOTH_PER_DYE.get();
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Dyeing::registerCapabilities);
        modEventBus.addListener((RegisterDataMapTypesEvent event) -> event.register(VAT_DYES));
    }

    /** Hoppers put cloth and dye in and take dyed cloth out; pipes and pumps pour water in. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, DYE_VAT_BLOCK_ENTITY.get(), (vat, side) -> vat.getItemHandler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, DYE_VAT_BLOCK_ENTITY.get(), (vat, side) -> vat.getFluidHandler());
    }
}
