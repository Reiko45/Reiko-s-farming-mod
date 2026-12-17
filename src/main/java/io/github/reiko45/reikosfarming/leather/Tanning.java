package io.github.reiko45.reikosfarming.leather;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Tanning hides into leather, the old way.
 *
 * <ol>
 *   <li>A cow, mooshroom, horse, donkey, mule, llama or goat (the {@code reikosfarming:hide_animals} entity tag) gives a
 *       {@link #RAW_HIDE Raw Hide} instead of its leather (config {@code rawHides}); a bison gives two.</li>
 *   <li>Lace it into a {@link TanningRackBlock Tanning Rack} and scrape it clean with a {@link #FLESHING_KNIFE Fleshing Knife}:
 *       a {@link #SCRAPED_HIDE Scraped Hide}.</li>
 *   <li>Soak it in a {@link TanningVatBlock Tanning Vat} of lime water (water and Garden Lime or Wood Ash) and the hair comes
 *       off: a {@link #DEHAIRED_HIDE Dehaired Hide}.</li>
 *   <li>Soak that in a vat of tan liquor (water and {@link #TANBARK Tanbark}, stripped off oak, spruce, birch and the like
 *       with an axe): a wet {@link #TANNED_HIDE Tanned Hide}.</li>
 *   <li>Stretch it on the rack again to dry, out of the rain: {@code leatherPerHide} Leather.</li>
 * </ol>
 *
 * <p>A Scraped Hide tanned with its hair on (straight into the tan liquor, no lime) is a {@link #TANNED_PELT Tanned Pelt},
 * which dries on the rack into a {@link HideRugBlock Hide Rug}.
 */
public final class Tanning {
    // --- Hides, bark and the knife

    public static final DeferredItem<Item> RAW_HIDE = ModRegistries.ITEMS.register("raw_hide", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> SCRAPED_HIDE = ModRegistries.ITEMS.register("scraped_hide", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> DEHAIRED_HIDE = ModRegistries.ITEMS.register("dehaired_hide", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> TANNED_HIDE = ModRegistries.ITEMS.register("tanned_hide", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> TANNED_PELT = ModRegistries.ITEMS.register("tanned_pelt", () -> new Item(new Item.Properties()));
    /** Bark stripped off a log with an axe: steeped in water, it makes the tan liquor. */
    public static final DeferredItem<Item> TANBARK = ModRegistries.ITEMS.register("tanbark", () -> new Item(new Item.Properties()));
    public static final DeferredItem<FleshingKnifeItem> FLESHING_KNIFE = ModRegistries.ITEMS.register("fleshing_knife",
            () -> new FleshingKnifeItem(new Item.Properties().durability(FleshingKnifeItem.DURABILITY)));

    // --- The rack, the vat and the rug

    public static final DeferredBlock<TanningRackBlock> TANNING_RACK = ModRegistries.BLOCKS.register("tanning_rack",
            () -> new TanningRackBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> TANNING_RACK_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(TANNING_RACK);

    public static final DeferredBlock<TanningVatBlock> TANNING_VAT = ModRegistries.BLOCKS.register("tanning_vat",
            () -> new TanningVatBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> TANNING_VAT_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(TANNING_VAT);

    /** A tanned hide with its hair on, laid on the floor. */
    public static final DeferredBlock<HideRugBlock> HIDE_RUG = ModRegistries.BLOCKS.register("hide_rug",
            () -> new HideRugBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_WHITE)
                    .strength(0.1F)
                    .sound(SoundType.WOOL)
                    .noOcclusion()
                    .ignitedByLava()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> HIDE_RUG_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(HIDE_RUG);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TanningRackBlockEntity>> TANNING_RACK_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("tanning_rack",
                    () -> BlockEntityType.Builder.of(TanningRackBlockEntity::new, TANNING_RACK.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TanningVatBlockEntity>> TANNING_VAT_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("tanning_vat",
                    () -> BlockEntityType.Builder.of(TanningVatBlockEntity::new, TANNING_VAT.get()).build(null));

    // --- Tags

    /** Animals that give a Raw Hide instead of their leather. */
    public static final TagKey<EntityType<?>> HIDE_ANIMALS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("hide_animals"));
    /** Animals among those so big their hide makes two Raw Hides: bison. */
    public static final TagKey<EntityType<?>> BIG_HIDE_ANIMALS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("big_hide_animals"));
    /** Logs whose bark comes off as Tanbark when an axe strips them: oak, dark oak, spruce, birch, acacia and mangrove. */
    public static final TagKey<Block> TANBARK_LOGS = BlockTags.create(ReikosFarming.id("tanbark_logs"));
    /** What turns a Tanning Vat's water into lime water, to take the hair off a hide: Garden Lime and Wood Ash. */
    public static final TagKey<Item> TANNING_LIMES = ItemTags.create(ReikosFarming.id("tanning_limes"));
    /** What turns a Tanning Vat's water into tan liquor: Tanbark. */
    public static final TagKey<Item> TANBARKS = ItemTags.create(ReikosFarming.id("tanbarks"));

    /** The rack, the vat and the knife, then what goes through them in order, then the rug they make. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(TANNING_RACK_ITEM, TANNING_VAT_ITEM, HIDE_RUG_ITEM);
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(FLESHING_KNIFE, TANBARK, RAW_HIDE, SCRAPED_HIDE,
            DEHAIRED_HIDE, TANNED_HIDE, TANNED_PELT);

    private Tanning() {
    }

    /** Called from {@link Leatherwork#register}, so the entries above are added in time. */
    static void register(IEventBus modEventBus) {
        modEventBus.addListener(Tanning::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, Tanning::onLivingDrops);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Tanning::onToolModification);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, TANNING_VAT_BLOCK_ENTITY.get(), TanningVatBlockEntity::itemHandler);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, TANNING_RACK_BLOCK_ENTITY.get(), TanningRackBlockEntity::itemHandler);
    }

    private static boolean rawHides() {
        return Config.SPEC.isLoaded() ? Config.RAW_HIDES.get() : Config.RAW_HIDES.getDefault();
    }

    /** How much Leather one tanned hide dries into. */
    public static int leatherPerHide() {
        return Config.SPEC.isLoaded() ? Config.LEATHER_PER_HIDE.get() : Config.LEATHER_PER_HIDE.getDefault();
    }

    // --- Raw hides

    /**
     * A grown animal with a hide ({@link #HIDE_ANIMALS}) gives one Raw Hide when it dies (two from a big one, in
     * {@link #BIG_HIDE_ANIMALS}), and none of the leather it would have given. A young one gives neither.
     */
    public static void onLivingDrops(LivingDropsEvent event) {
        LivingEntity animal = event.getEntity();
        if (!rawHides() || !animal.getType().is(HIDE_ANIMALS) || !(animal.level() instanceof ServerLevel level)) {
            return;
        }
        event.getDrops().removeIf(drop -> drop.getItem().is(Items.LEATHER));
        if (animal.isBaby() || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
            return;
        }
        int hides = animal.getType().is(BIG_HIDE_ANIMALS) ? 2 : 1;
        ItemEntity hide = new ItemEntity(level, animal.getX(), animal.getY(), animal.getZ(), new ItemStack(RAW_HIDE.get(), hides));
        hide.setDefaultPickUpDelay();
        event.getDrops().add(hide);
    }

    // --- Tanbark

    /** Stripping the bark off a log in {@link #TANBARK_LOGS} with an axe gives a piece of Tanbark. */
    public static void onToolModification(BlockEvent.BlockToolModificationEvent event) {
        if (event.isSimulated() || event.isCanceled() || event.getItemAbility() != ItemAbilities.AXE_STRIP
                || !(event.getLevel() instanceof ServerLevel level) || !event.getState().is(TANBARK_LOGS)) {
            return;
        }
        BlockState state = event.getState();
        BlockState stripped = event.getFinalState() != state ? event.getFinalState()
                : state.getBlock().getToolModifiedState(state, event.getContext(), ItemAbilities.AXE_STRIP, true);
        if (stripped != null && stripped != state && level.getRandom().nextDouble() < Config.TANBARK_CHANCE.get()) {
            Direction face = event.getContext().getClickedFace();
            Block.popResourceFromFace(level, event.getPos(), face, new ItemStack(TANBARK.get()));
        }
    }
}
