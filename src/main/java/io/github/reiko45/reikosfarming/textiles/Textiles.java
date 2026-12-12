package io.github.reiko45.reikosfarming.textiles;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Unit;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Fiber crops and what's made of them: flax and cotton in the field, the Weaving Loom that weaves them into Linen and
 * Cotton Cloth, Rope twisted from fiber, and the Harvest Sack sewn from cloth.
 *
 * <p>Flax and cotton seeds turn up in the grass (see {@link WildFiberSeedsModifier}). HarvestCraft 2 Crops has its own
 * flax and cotton, which take the place of this mod's when it's installed (see {@link FiberKind}); the loom, the rope
 * and the string recipes take either, through the {@code c:fiber} tags HarvestCraft uses.
 */
public final class Textiles {
    // --- The crops

    public static final DeferredBlock<FiberCropBlock> FLAX_CROP = ModRegistries.BLOCKS.register("flax_crop",
            () -> new FiberCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT), FiberKind.FLAX, () -> Textiles.FLAX_SEEDS.get()));
    public static final DeferredBlock<FiberCropBlock> COTTON_CROP = ModRegistries.BLOCKS.register("cotton_crop",
            () -> new FiberCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT), FiberKind.COTTON, () -> Textiles.COTTON_SEEDS.get()));

    public static final DeferredItem<ItemNameBlockItem> FLAX_SEEDS = ModRegistries.ITEMS.register("flax_seeds",
            () -> new ItemNameBlockItem(FLAX_CROP.get(), new Item.Properties()));
    public static final DeferredItem<ItemNameBlockItem> COTTON_SEEDS = ModRegistries.ITEMS.register("cotton_seeds",
            () -> new ItemNameBlockItem(COTTON_CROP.get(), new Item.Properties()));
    /** Flax stalks: the fiber for linen and rope. */
    public static final DeferredItem<Item> FLAX = ModRegistries.ITEMS.registerSimpleItem("flax");
    /** A cotton boll: the fiber for cotton cloth. */
    public static final DeferredItem<Item> COTTON = ModRegistries.ITEMS.registerSimpleItem("cotton");

    // --- The loom and what it weaves

    public static final DeferredBlock<WeavingLoomBlock> WEAVING_LOOM = ModRegistries.BLOCKS.register("weaving_loom",
            () -> new WeavingLoomBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> WEAVING_LOOM_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(WEAVING_LOOM);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WeavingLoomBlockEntity>> WEAVING_LOOM_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("weaving_loom",
                    () -> BlockEntityType.Builder.of(WeavingLoomBlockEntity::new, WEAVING_LOOM.get()).build(null));

    public static final DeferredItem<Item> LINEN = ModRegistries.ITEMS.registerSimpleItem("linen");
    public static final DeferredItem<Item> COTTON_CLOTH = ModRegistries.ITEMS.registerSimpleItem("cotton_cloth");
    /** Woven from wool: one wool makes two, in the sheep's colour. */
    public static final DeferredItem<Item> WOOLEN_CLOTH = ModRegistries.ITEMS.registerSimpleItem("woolen_cloth");

    public static final DeferredHolder<RecipeType<?>, RecipeType<WeavingRecipe>> WEAVING_TYPE =
            ModRegistries.RECIPE_TYPES.register("weaving", () -> RecipeType.simple(ReikosFarming.id("weaving")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<WeavingRecipe>> WEAVING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("weaving", WeavingRecipe.Serializer::new);

    // --- Rope

    public static final DeferredBlock<RopeBlock> ROPE = ModRegistries.BLOCKS.register("rope",
            () -> new RopeBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SAND)
                    .strength(0.4F)
                    .sound(SoundType.WOOL)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> ROPE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(ROPE);

    // --- The Harvest Sack

    public static final DeferredItem<HarvestSackItem> HARVEST_SACK = ModRegistries.ITEMS.register("harvest_sack",
            () -> new HarvestSackItem(new Item.Properties().stacksTo(1)));

    /** On a Harvest Sack that's tied shut, so it doesn't pick up produce. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> SACK_TIED =
            ModRegistries.DATA_COMPONENTS.registerComponentType("sack_tied",
                    builder -> builder.persistent(Codec.unit(Unit.INSTANCE)).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<WildFiberSeedsModifier>> WILD_FIBER_SEEDS_MODIFIER =
            ModRegistries.LOOT_MODIFIERS.register("wild_fiber_seeds", () -> WildFiberSeedsModifier.CODEC);

    // --- Tags

    /** Cloth woven on the loom: Linen, Cotton Cloth and Woolen Cloth. A Harvest Sack and a painting's canvas take any. */
    public static final TagKey<Item> CLOTH_TAG = ItemTags.create(ReikosFarming.id("cloth"));
    /** What a Harvest Sack holds and picks up: produce, not seeds. */
    public static final TagKey<Item> HARVEST_SACK_PRODUCE = ItemTags.create(ReikosFarming.id("harvest_sack_produce"));
    /** All fiber, HarvestCraft's tag: cotton, flax, jute, kenaf, sisal and yucca. Twists into rope, two make a string. */
    public static final TagKey<Item> FIBER = common("fiber");

    /** The crops, in the order they go in the creative tab: seeds, then fiber. */
    public static final List<DeferredItem<? extends Item>> CROPS = List.of(FLAX_SEEDS, FLAX, COTTON_SEEDS, COTTON);
    /** What's woven and made, after the crops in the creative tab. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(LINEN, COTTON_CLOTH, WOOLEN_CLOTH, ROPE_ITEM);

    private Textiles() {
    }

    /** {@code c:fiber/<name>}, HarvestCraft's tag for one kind of fiber, e.g. {@code c:fiber/flax}. */
    public static TagKey<Item> fiber(String name) {
        return common("fiber/" + name);
    }

    /** Both fiber crop blocks. */
    public static List<FiberCropBlock> cropBlocks() {
        return List.of(FLAX_CROP.get(), COTTON_CROP.get());
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Textiles::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(HarvestSacks::onItemPickup);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, WEAVING_LOOM_BLOCK_ENTITY.get(), (loom, side) -> loom.getItemHandler());
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("c", path));
    }
}
