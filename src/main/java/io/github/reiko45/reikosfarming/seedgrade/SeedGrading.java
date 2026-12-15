package io.github.reiko45.reikosfarming.seedgrade;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizers;
import io.github.reiko45.reikosfarming.heirloom.Heirlooms;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Seed cleaning and grading: better seed plants stronger crops.
 *
 * <ul>
 *   <li>A {@link SeedCleanerBlock Seed Cleaner} (a fanning mill) blows the chaff out of seed and shakes it through its screens by
 *       size: about a quarter comes out big and plump as Select seed ({@code selectSeedShare}), about a fifth is too small or broken
 *       to sow and comes out as Seed Screenings ({@code seedScreeningsShare}), and the rest is plain seed again.</li>
 *   <li>A crop sown from Select seed, by hand or by the Seed Drill and the tractor's Seeder, remembers it. It grows faster (a
 *       {@code selectSeedGrowth} chance to grow anyway whenever it otherwise wouldn't) and gives more produce when it's harvested
 *       ripe ({@code selectSeedYield} more). The seed it gives back is plain seed again, to grade once more.</li>
 *   <li>Seed Screenings are chicken feed, compost, and crafted four at a time into Animal Feed.</li>
 * </ul>
 *
 * <p>Select seed carries the {@code reikosfarming:select_seed} component, so it keeps apart from plain seed in the inventory. Seed
 * bags, the Seed Vault and Seed Packets take only plain seed; the Seed Drill and the Seeder take Select seed too.
 */
public final class SeedGrading {
    // --- The Seed Cleaner

    public static final DeferredBlock<SeedCleanerBlock> SEED_CLEANER = ModRegistries.BLOCKS.register("seed_cleaner",
            () -> new SeedCleanerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> SEED_CLEANER_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(SEED_CLEANER);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SeedCleanerBlockEntity>> SEED_CLEANER_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("seed_cleaner",
                    () -> BlockEntityType.Builder.of(SeedCleanerBlockEntity::new, SEED_CLEANER.get()).build(null));

    /** Small, broken and weed seed, and chaff, screened out of the good seed. */
    public static final DeferredItem<Item> SEED_SCREENINGS = ModRegistries.ITEMS.registerSimpleItem("seed_screenings");

    // --- Select seed and the crops sown from it

    /** On seed: Select, the biggest, plumpest seed, sorted out by a Seed Cleaner. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> SELECT_SEED =
            ModRegistries.DATA_COMPONENTS.registerComponentType("select_seed",
                    builder -> builder.persistent(Codec.unit(Unit.INSTANCE)).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));

    /** The crops in a chunk sown from Select seed. Saved with the chunk when not empty. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<GradedPlantings>> PLANTINGS =
            ModRegistries.ATTACHMENT_TYPES.register("graded_plantings",
                    () -> AttachmentType.builder(GradedPlantings::new).serialize(GradedPlantings.CODEC, plantings -> !plantings.isEmpty())
                            .build());

    /** Seed a Seed Cleaner sorts: seeds (and HarvestCraft's seed items) that plant a crop. */
    public static final TagKey<Item> GRADABLE_SEEDS = ItemTags.create(ReikosFarming.id("gradable_seeds"));

    /** The Seed Cleaner and its screenings, in the creative tab right after the Seed Maker. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(SEED_CLEANER_ITEM, SEED_SCREENINGS);

    /** Spots in each level where a Select crop's block changed, checked at the end of the tick. */
    private static final Map<ServerLevel, LongSet> CHANGED = new WeakHashMap<>();

    private SeedGrading() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(SeedGrading::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(SeedGrading::onBlockPlaced);
        NeoForge.EVENT_BUS.addListener(SeedGrading::onNeighborNotify);
        NeoForge.EVENT_BUS.addListener(SeedGrading::onLevelTick);
        NeoForge.EVENT_BUS.addListener(SeedGrading::onCropGrow);
        NeoForge.EVENT_BUS.addListener(SeedGrading::onTooltip);
    }

    /** Hoppers put seed in and take the sorted seed and screenings out. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, SEED_CLEANER_BLOCK_ENTITY.get(), (cleaner, side) -> cleaner.getItemHandler());
    }

    // --- The seed

    /** Whether {@code stack} is Select seed. */
    public static boolean isSelect(ItemStack stack) {
        return stack.has(SELECT_SEED.get());
    }

    /**
     * Whether a Seed Cleaner sorts {@code stack}: seed in {@code reikosfarming:gradable_seeds} that plants a crop, plain or
     * heirloom, and not already Select.
     */
    public static boolean canGrade(ItemStack stack) {
        return !stack.isEmpty() && stack.is(GRADABLE_SEEDS) && Heirlooms.canSave(stack.getItem()) && !isSelect(stack);
    }

    /** A copy of {@code seeds} as Select seed: "Select Wheat Seeds" (or "Select Heirloom Wheat Seeds"). */
    public static ItemStack select(ItemStack seeds) {
        ItemStack stack = seeds.copy();
        Component name = seeds.has(DataComponents.ITEM_NAME) ? seeds.get(DataComponents.ITEM_NAME) : seeds.getItem().getName(seeds);
        stack.set(SELECT_SEED.get(), Unit.INSTANCE);
        stack.set(DataComponents.ITEM_NAME, Component.translatable("item.reikosfarming.select_seed", name));
        return stack;
    }

    /** Whether {@code stack} is Select seed and otherwise plain: what the Seed Drill and the Seeder sow, as well as plain seed. */
    public static boolean isPlainSelect(ItemStack stack) {
        return isSelect(stack) && ItemStack.isSameItemSameComponents(stack, select(new ItemStack(stack.getItem())));
    }

    // --- The crops sown from it

    /** Whether the crop {@code state} at {@code pos} was sown from Select seed. */
    public static boolean isSelectCrop(Level level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof CropBlock) || !level.isLoaded(pos)) {
            return false;
        }
        GradedPlantings plantings = level.getChunkAt(pos).getExistingDataOrNull(PLANTINGS);
        ResourceLocation crop = plantings == null ? null : plantings.get(pos);
        return crop != null && crop.equals(BuiltInRegistries.BLOCK.getKey(state.getBlock()));
    }

    /** Whether the crop growing at {@code pos} was sown from Select seed. */
    public static boolean isSelectCropAt(Level level, BlockPos pos) {
        return level.isLoaded(pos) && isSelectCrop(level, pos, level.getBlockState(pos));
    }

    /** Remembers that the crop at {@code pos} was sown from Select seed. */
    public static void plant(Level level, BlockPos pos, Block crop) {
        LevelChunk chunk = level.getChunkAt(pos);
        chunk.getData(PLANTINGS).set(pos, BuiltInRegistries.BLOCK.getKey(crop));
        chunk.setUnsaved(true);
    }

    /** Forgets the Select crop at {@code pos}. */
    public static void forget(Level level, BlockPos pos) {
        LevelChunk chunk = level.getChunkAt(pos);
        GradedPlantings plantings = chunk.getExistingDataOrNull(PLANTINGS);
        if (plantings != null && plantings.remove(pos)) {
            chunk.setUnsaved(true);
        }
    }

    /**
     * Called by the Seed Drill and the Seeder as they sow {@code seeds} at {@code spot}: if it's Select seed, the crop remembers it.
     */
    public static void sown(Level level, BlockPos spot, Block crop, ItemStack seeds) {
        if (isSelect(seeds) && crop instanceof CropBlock) {
            plant(level, spot, crop);
        }
    }

    /**
     * Adds the extra produce of a ripe crop at {@code pos} sown from Select seed ({@code selectSeedYield} more of each stack of
     * produce, the part of an item left over given with that chance), and forgets it: what grows on the spot next is sown from
     * plain seed, unless it's Select seed again. Called for every ripe harvest from the quality modifier.
     */
    public static ObjectArrayList<ItemStack> harvest(ObjectArrayList<ItemStack> loot, ServerLevel level, BlockPos pos, BlockState state,
            RandomSource random) {
        if (!isSelectCrop(level, pos, state)) {
            return loot;
        }
        forget(level, pos);
        double share = Config.SELECT_SEED_YIELD.get();
        if (share <= 0) {
            return loot;
        }
        ObjectArrayList<ItemStack> result = new ObjectArrayList<>(loot.size() + 1);
        for (ItemStack stack : loot) {
            result.add(stack);
            if (!SoilFertilizers.isProduce(stack)) {
                continue;
            }
            double more = stack.getCount() * share;
            int extra = Mth.floor(more) + (random.nextDouble() < more - Mth.floor(more) ? 1 : 0);
            int fits = Math.min(extra, stack.getMaxStackSize() - stack.getCount());
            stack.grow(fits);
            if (extra > fits) {
                result.add(stack.copyWithCount(extra - fits));
            }
        }
        return result;
    }

    // --- Events

    /** A crop planted by hand from Select seed remembers it. */
    private static void onBlockPlaced(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Player player)) {
            return;
        }
        BlockState placed = event.getPlacedBlock();
        if (!(placed.getBlock() instanceof CropBlock)) {
            return;
        }
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (isSelect(stack) && stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() == placed.getBlock()) {
                plant(level, event.getPos(), placed.getBlock());
                return;
            }
        }
    }

    /**
     * A Select crop that's broken or replaced is forgotten, at the end of the tick: harvesting takes a crop off its spot before its
     * drops are worked out, and they still need to know what it was.
     */
    private static void onNeighborNotify(BlockEvent.NeighborNotifyEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !level.isLoaded(event.getPos())) {
            return;
        }
        GradedPlantings plantings = level.getChunkAt(event.getPos()).getExistingDataOrNull(PLANTINGS);
        ResourceLocation crop = plantings == null ? null : plantings.get(event.getPos());
        if (crop != null && !crop.equals(BuiltInRegistries.BLOCK.getKey(event.getState().getBlock()))) {
            CHANGED.computeIfAbsent(level, key -> new LongOpenHashSet()).add(event.getPos().asLong());
        }
    }

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        LongSet changed = CHANGED.remove(level);
        if (changed == null) {
            return;
        }
        for (long packed : changed) {
            BlockPos pos = BlockPos.of(packed);
            if (level.isLoaded(pos) && !isSelectCropAt(level, pos)) {
                forget(level, pos);
            }
        }
    }

    /** A crop sown from Select seed gets another chance to grow whenever it otherwise wouldn't. */
    public static void onCropGrow(CropGrowEvent.Pre event) {
        if (event.getResult() != CropGrowEvent.Pre.Result.DEFAULT || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (isSelectCrop(level, event.getPos(), event.getState()) && level.getRandom().nextDouble() < Config.SELECT_SEED_GROWTH.get()) {
            event.setResult(CropGrowEvent.Pre.Result.GROW);
        }
    }

    private static void onTooltip(ItemTooltipEvent event) {
        if (isSelect(event.getItemStack())) {
            event.getToolTip().add(Math.min(1, event.getToolTip().size()),
                    Component.translatable("item.reikosfarming.select_seed.tooltip").withStyle(ChatFormatting.GRAY));
        }
    }
}
