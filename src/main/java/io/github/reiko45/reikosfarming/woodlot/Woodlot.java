package io.github.reiko45.reikosfarming.woodlot;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The woodlot and the charcoal made from it.
 *
 * <ul>
 *   <li>Cut a sapling back with an axe and it becomes a {@link CoppiceStoolBlock coppice stool}, which sends up a crown of poles
 *       again and again; an axe cuts them for Firewood, a log and sticks, and leaves the stool to grow more.</li>
 *   <li>Firewood is fuel, and stacks into {@link FirewoodPileBlock woodpiles}.</li>
 *   <li>The {@link CharcoalKilnBlock Charcoal Kiln} chars logs and Firewood into charcoal with no fuel spent, leaving Wood Ash,
 *       which keeps bugs off crops and goes into Yield Fertilizer.</li>
 *   <li>The {@link BrazierBlock Charcoal Brazier} burns charcoal under a Smokehouse, Sap Boiler, Brew Kettle or Copper Still,
 *       hotter than a campfire, and charcoal in a Canning Stove's or Bakery Oven's firebox burns hotter than wood (see
 *       {@link HotFires}).</li>
 * </ul>
 */
public final class Woodlot {
    private static final Map<CoppiceWood, DeferredBlock<CoppiceStoolBlock>> STOOLS = new EnumMap<>(CoppiceWood.class);
    private static final Map<CoppiceWood, DeferredItem<BlockItem>> STOOL_ITEMS = new EnumMap<>(CoppiceWood.class);

    static {
        for (CoppiceWood wood : CoppiceWood.values()) {
            DeferredBlock<CoppiceStoolBlock> stool = ModRegistries.BLOCKS.register(wood.getSerializedName() + "_coppice_stool",
                    () -> new CoppiceStoolBlock(wood, BlockBehaviour.Properties.of()
                            .mapColor(wood.log().defaultMapColor())
                            .instrument(NoteBlockInstrument.BASS)
                            .strength(1.5F)
                            .sound(SoundType.WOOD)
                            .noOcclusion()
                            .isViewBlocking((state, level, pos) -> false)
                            .isSuffocating((state, level, pos) -> false)
                            .ignitedByLava()
                            .pushReaction(PushReaction.DESTROY)
                            .randomTicks()));
            STOOLS.put(wood, stool);
            STOOL_ITEMS.put(wood, ModRegistries.ITEMS.registerSimpleBlockItem(stool));
        }
    }

    // --- Firewood

    /** A stack of Firewood on the ground, put down a piece at a time. */
    public static final DeferredBlock<FirewoodPileBlock> FIREWOOD_PILE = ModRegistries.BLOCKS.register("firewood_pile",
            () -> new FirewoodPileBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    /** Split poles from a coppice stool: fuel, wood for the kiln, and a woodpile when put down. */
    public static final DeferredItem<BlockItem> FIREWOOD = ModRegistries.ITEMS.register("firewood",
            () -> new BlockItem(FIREWOOD_PILE.get(), new Item.Properties()));

    // --- Charcoal

    public static final DeferredBlock<CharcoalKilnBlock> CHARCOAL_KILN = ModRegistries.BLOCKS.register("charcoal_kiln",
            () -> new CharcoalKilnBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .requiresCorrectToolForDrops()
                    .strength(3.5F)
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .lightLevel(state -> state.getValue(CharcoalKilnBlock.LIT) ? 9 : 0)));
    public static final DeferredItem<BlockItem> CHARCOAL_KILN_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(CHARCOAL_KILN);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CharcoalKilnBlockEntity>> CHARCOAL_KILN_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("charcoal_kiln",
                    () -> BlockEntityType.Builder.of(CharcoalKilnBlockEntity::new, CHARCOAL_KILN.get()).build(null));

    public static final DeferredHolder<RecipeType<?>, RecipeType<CharringRecipe>> CHARRING_TYPE =
            ModRegistries.RECIPE_TYPES.register("charring", () -> RecipeType.simple(ReikosFarming.id("charring")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<CharringRecipe>> CHARRING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("charring", CharringRecipe.Serializer::new);

    public static final DeferredBlock<BrazierBlock> CHARCOAL_BRAZIER = ModRegistries.BLOCKS.register("charcoal_brazier",
            () -> new BrazierBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .requiresCorrectToolForDrops()
                    .strength(2.5F)
                    .sound(SoundType.LANTERN)
                    .noOcclusion()
                    .lightLevel(state -> state.getValue(BrazierBlock.LIT) ? 15 : 0)));
    public static final DeferredItem<BlockItem> CHARCOAL_BRAZIER_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(CHARCOAL_BRAZIER);

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BrazierBlockEntity>> BRAZIER_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("charcoal_brazier",
                    () -> BlockEntityType.Builder.of(BrazierBlockEntity::new, CHARCOAL_BRAZIER.get()).build(null));

    /** What a kiln leaves with the charcoal. */
    public static final DeferredItem<WoodAshItem> WOOD_ASH = ModRegistries.ITEMS.register("wood_ash",
            () -> new WoodAshItem(new Item.Properties()));

    // --- Tags

    /** Every coppice stool. */
    public static final TagKey<Block> COPPICE_STOOLS = BlockTags.create(ReikosFarming.id("coppice_stools"));
    /** Every coppice stool, as items. */
    public static final TagKey<Item> COPPICE_STOOL_ITEMS = ItemTags.create(ReikosFarming.id("coppice_stools"));
    /** What a Charcoal Brazier burns: charcoal (and other mods' blocks of charcoal). */
    public static final TagKey<Item> BRAZIER_FUELS = ItemTags.create(ReikosFarming.id("brazier_fuels"));
    /** Fuel that makes a Canning Stove or Bakery Oven work faster (see {@link HotFires}): charcoal. */
    public static final TagKey<Item> HOT_FUELS = ItemTags.create(ReikosFarming.id("hot_fuels"));

    private Woodlot() {
    }

    public static DeferredBlock<CoppiceStoolBlock> stool(CoppiceWood wood) {
        return STOOLS.get(wood);
    }

    public static DeferredItem<BlockItem> stoolItem(CoppiceWood wood) {
        return STOOL_ITEMS.get(wood);
    }

    /** Every coppice stool, in order. */
    public static List<CoppiceStoolBlock> stools() {
        return STOOLS.values().stream().map(DeferredBlock::get).toList();
    }

    /** The Charcoal Kiln and Charcoal Brazier, in the creative tab right after the Smokehouse they feed. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(CHARCOAL_KILN_ITEM, CHARCOAL_BRAZIER_ITEM);

    /** The stools, then Firewood and Wood Ash: at the end of the creative tab with the hedges and the other things that grow. */
    public static List<DeferredItem<? extends Item>> woodlotItems() {
        List<DeferredItem<? extends Item>> items = new ArrayList<>(STOOL_ITEMS.values());
        items.add(FIREWOOD);
        items.add(WOOD_ASH);
        return items;
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Woodlot::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(Woodlot::onToolModification);
    }

    /** An axe cuts a sapling back to a coppice stool of its wood, as it strips a log. */
    private static void onToolModification(BlockEvent.BlockToolModificationEvent event) {
        if (event.getItemAbility() != ItemAbilities.AXE_STRIP || !Config.COPPICING.get()) {
            return;
        }
        BlockState state = event.getState();
        CoppiceWood wood = CoppiceWood.ofSapling(state.getBlock());
        if (wood == null || state.hasProperty(net.minecraft.world.level.block.MangrovePropaguleBlock.HANGING)
                && state.getValue(net.minecraft.world.level.block.MangrovePropaguleBlock.HANGING)) {
            return;
        }
        BlockState stool = wood.stool().defaultBlockState();
        if (stool.canSurvive(event.getLevel(), event.getPos())) {
            event.setFinalState(stool);
        }
    }

    /** Lets hoppers and pipes load the kiln and empty it, and keep a brazier in charcoal. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CHARCOAL_KILN_BLOCK_ENTITY.get(), (kiln, side) -> kiln.getItemHandler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BRAZIER_BLOCK_ENTITY.get(), (brazier, side) -> brazier.getItemHandler());
    }
}
