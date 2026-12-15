package io.github.reiko45.reikosfarming.heirloom;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bees.Pollination;
import io.github.reiko45.reikosfarming.coldframe.Frost;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizers;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.soil.Soils;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Heirloom seeds: seed saved from your own crops, year after year, that slowly gets better at what you grow it for.
 *
 * <ul>
 *   <li>Save seed by crafting seeds (or a crop that plants itself, like a carrot or a potato) with a sheet of Paper: up to
 *       eight at once come out as Heirloom seeds. A gold-quality crop crafted with Paper gives two Heirloom seeds that are
 *       already a little Flavorful. (See {@link SeedSavingRecipe}.)</li>
 *   <li>Planted, an heirloom seed grows like any other, but the crop remembers its line. Harvest it ripe and it saves
 *       {@code heirloomSavedSeeds} of its seeds as heirloom seed again (even HarvestCraft's crops, which drop no seeds); broken
 *       before it's ripe, it gives its one seed back.</li>
 *   <li>Each ripe harvest, with {@code heirloomTraitChance}, the saved seed gains a level in a trait, up to
 *       {@value HeirloomTraits#MAX_LEVEL}: Hardiness, Size or Flavor. Which one depends on how it was grown: somewhere cold,
 *       on dry farmland or among sick crops favours Hardiness; fertilized or rich soil favours Size; bees or butterflies about,
 *       or a harvest that came out silver or gold, favours Flavor.</li>
 *   <li>Hardiness keeps blight, pests and frost off the crop ({@code heirloomHardiness} of the time a level); Size gives
 *       more produce ({@code heirloomSize} more a level); Flavor makes silver and gold produce more likely
 *       ({@code heirloomFlavor} more a level).</li>
 * </ul>
 *
 * <p>Heirloom seeds carry the {@code reikosfarming:heirloom} component, so they keep apart from plain seed (and from other
 * lines with other traits) in the inventory, and seed bags, the Seed Vault and the seeders, which only take plain seed, pass
 * them by: they're planted by hand.
 */
public final class Heirlooms {
    /** The traits of a line of heirloom seed, on the seed. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<HeirloomTraits>> HEIRLOOM =
            ModRegistries.DATA_COMPONENTS.registerComponentType("heirloom",
                    builder -> builder.persistent(HeirloomTraits.CODEC).networkSynchronized(HeirloomTraits.STREAM_CODEC));

    /** The crops in a chunk grown from heirloom seed. Saved with the chunk when not empty. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<HeirloomPlantings>> PLANTINGS =
            ModRegistries.ATTACHMENT_TYPES.register("heirloom_plantings",
                    () -> AttachmentType.builder(HeirloomPlantings::new).serialize(HeirloomPlantings.CODEC, plantings -> !plantings.isEmpty())
                            .build());

    /** Saves heirloom seed from heirloom crops, and gives it its next generation's traits. */
    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<HeirloomModifier>> MODIFIER =
            ModRegistries.LOOT_MODIFIERS.register("heirloom_seeds", () -> HeirloomModifier.CODEC);

    /** Seeds (or a gold crop) and Paper into heirloom seed. */
    public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<SeedSavingRecipe>> SEED_SAVING =
            ModRegistries.RECIPE_SERIALIZERS.register("seed_saving", () -> new SimpleCraftingRecipeSerializer<>(SeedSavingRecipe::new));

    /** Crops whose seed can be saved as heirloom seed: crop blocks, planted from a seed item. */
    public static final TagKey<Block> HEIRLOOM_CROPS = BlockTags.create(ReikosFarming.id("heirloom_crops"));

    /** How much likelier a trait the growing conditions favour is to be the one gained. */
    public static final int FAVOURED_WEIGHT = 3;

    /** Spots in each level where an heirloom crop's block changed, checked at the end of the tick. */
    private static final Map<ServerLevel, LongSet> CHANGED = new WeakHashMap<>();

    private Heirlooms() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(Heirlooms::onBlockPlaced);
        NeoForge.EVENT_BUS.addListener(Heirlooms::onNeighborNotify);
        NeoForge.EVENT_BUS.addListener(Heirlooms::onLevelTick);
        NeoForge.EVENT_BUS.addListener(Heirlooms::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(Heirlooms::onTooltip);
    }

    // --- The seed

    /** The traits of an heirloom seed, or null if it's plain seed. */
    @Nullable
    public static HeirloomTraits get(ItemStack stack) {
        return stack.get(HEIRLOOM.get());
    }

    public static boolean isHeirloom(ItemStack stack) {
        return stack.has(HEIRLOOM.get());
    }

    /** Whether {@code item} plants a crop whose seed can be saved: a crop block in {@code reikosfarming:heirloom_crops}. */
    public static boolean canSave(Item item) {
        return item instanceof BlockItem blockItem && blockItem.getBlock() instanceof CropBlock crop
                && crop.defaultBlockState().is(HEIRLOOM_CROPS);
    }

    /** {@code count} of {@code item} saved as heirloom seed with {@code traits}: "Heirloom Wheat Seeds". */
    public static ItemStack seed(Item item, int count, HeirloomTraits traits) {
        ItemStack stack = new ItemStack(item, count);
        stack.set(HEIRLOOM.get(), traits);
        stack.set(DataComponents.ITEM_NAME, Component.translatable("item.reikosfarming.heirloom_seed", item.getName(new ItemStack(item))));
        stack.set(DataComponents.RARITY, Rarity.UNCOMMON);
        return stack;
    }

    // --- The crops grown from it

    /**
     * The traits of the heirloom crop {@code state} at {@code pos}, or null if it wasn't grown from heirloom seed. The crop is
     * passed in because a crop being harvested has often already been taken off its spot.
     */
    @Nullable
    public static HeirloomTraits traitsOf(Level level, BlockPos pos, BlockState state) {
        HeirloomPlantings.Planting planting = plantingOf(level, pos, state);
        return planting == null ? null : planting.traits();
    }

    /** The traits of the heirloom crop growing at {@code pos}, or null if what's there wasn't grown from heirloom seed. */
    @Nullable
    public static HeirloomTraits traitsAt(Level level, BlockPos pos) {
        return level.isLoaded(pos) ? traitsOf(level, pos, level.getBlockState(pos)) : null;
    }

    @Nullable
    static HeirloomPlantings.Planting plantingOf(Level level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof CropBlock) || !level.isLoaded(pos)) {
            return null;
        }
        HeirloomPlantings plantings = level.getChunkAt(pos).getExistingDataOrNull(PLANTINGS);
        HeirloomPlantings.Planting planting = plantings == null ? null : plantings.get(pos);
        return planting != null && planting.crop().equals(BuiltInRegistries.BLOCK.getKey(state.getBlock())) ? planting : null;
    }

    /** Remembers that the crop at {@code pos} grows from heirloom seed with {@code traits}. */
    public static void plant(Level level, BlockPos pos, Block crop, HeirloomTraits traits) {
        LevelChunk chunk = level.getChunkAt(pos);
        chunk.getData(PLANTINGS).set(pos, new HeirloomPlantings.Planting(BuiltInRegistries.BLOCK.getKey(crop), traits));
        chunk.setUnsaved(true);
    }

    /** Forgets the heirloom crop at {@code pos}. */
    public static void forget(Level level, BlockPos pos) {
        LevelChunk chunk = level.getChunkAt(pos);
        HeirloomPlantings plantings = chunk.getExistingDataOrNull(PLANTINGS);
        if (plantings != null && plantings.remove(pos)) {
            chunk.setUnsaved(true);
        }
    }

    // --- What the traits do

    /**
     * Whether the heirloom crop at {@code pos} is hardy enough to shrug off blight, pests or frost this time:
     * {@code heirloomHardiness} of the time for each level of Hardiness. Plain crops never do.
     */
    public static boolean shrugsOff(Level level, BlockPos pos, RandomSource random) {
        HeirloomTraits traits = traitsAt(level, pos);
        return traits != null && traits.hardiness() > 0 && random.nextDouble() < traits.hardiness() * Config.HEIRLOOM_HARDINESS.get();
    }

    /** How much likelier silver and gold produce are from a crop with {@code traits}: 1 for no Flavor. */
    public static double flavorMultiplier(@Nullable HeirloomTraits traits) {
        return traits == null ? 1.0 : 1.0 + traits.flavor() * Config.HEIRLOOM_FLAVOR.get();
    }

    /**
     * Adds the extra produce of a crop with Size: {@code heirloomSize} more of each stack of produce for each level, the
     * part of an item left over given with that chance. Seeds and other drops stay as they are.
     */
    public static ObjectArrayList<ItemStack> addSize(ObjectArrayList<ItemStack> loot, @Nullable HeirloomTraits traits, RandomSource random) {
        double share = traits == null ? 0.0 : traits.size() * Config.HEIRLOOM_SIZE.get();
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

    // --- Saving the seed

    /**
     * The traits of the next generation of a ripe heirloom crop's seed: with {@code heirloomTraitChance}, one trait goes up a
     * level. Every trait not yet at its best can be the one, but those the crop was grown for are
     * {@value #FAVOURED_WEIGHT} times as likely again: Hardiness somewhere cold, on dry farmland or among sick crops, Size on
     * fertilized or rich soil, Flavor with bees or butterflies about or when the harvest came out silver or gold.
     */
    public static HeirloomTraits nextGeneration(ServerLevel level, BlockPos pos, HeirloomTraits traits, List<ItemStack> harvest,
            RandomSource random) {
        if (traits.isComplete() || random.nextDouble() >= Config.HEIRLOOM_TRAIT_CHANCE.get()) {
            return traits;
        }
        Map<HeirloomTrait, Integer> weights = new EnumMap<>(HeirloomTrait.class);
        int total = 0;
        for (HeirloomTrait trait : HeirloomTrait.values()) {
            if (!traits.isMaxed(trait)) {
                int weight = 1 + (favours(level, pos, trait, harvest) ? FAVOURED_WEIGHT : 0);
                weights.put(trait, weight);
                total += weight;
            }
        }
        int pick = random.nextInt(total);
        for (Map.Entry<HeirloomTrait, Integer> entry : weights.entrySet()) {
            pick -= entry.getValue();
            if (pick < 0) {
                return traits.raise(entry.getKey());
            }
        }
        return traits;
    }

    /** Whether the way the crop at {@code pos} was grown favours {@code trait} in the seed saved from it. */
    public static boolean favours(ServerLevel level, BlockPos pos, HeirloomTrait trait, List<ItemStack> harvest) {
        BlockPos soil = pos.below();
        return switch (trait) {
            case HARDINESS -> Frost.isCold(level, pos) || isDry(level.getBlockState(soil)) || sickNearby(level, pos);
            case SIZE -> SoilFertilizers.get(level, soil) != null || Soils.get(level, soil).rich() > 0;
            case FLAVOR -> harvest.stream().anyMatch(stack -> {
                Quality quality = CropQuality.get(stack);
                return quality == Quality.SILVER || quality == Quality.GOLD;
            }) || Pollination.isPollinated(level, pos);
        };
    }

    private static boolean isDry(BlockState soil) {
        return soil.getBlock() instanceof FarmBlock && soil.hasProperty(FarmBlock.MOISTURE) && soil.getValue(FarmBlock.MOISTURE) == 0;
    }

    private static boolean sickNearby(ServerLevel level, BlockPos pos) {
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) {
            if (CropDiseases.getAffliction(level, near) != null) {
                return true;
            }
        }
        return false;
    }

    /**
     * Saves heirloom seed from a heirloom crop's drops: up to {@code count} plain {@code seed} among them become heirloom seed
     * with {@code traits}, and if there was none (HarvestCraft's crops drop no seeds) one is saved all the same.
     */
    public static ObjectArrayList<ItemStack> saveSeeds(ObjectArrayList<ItemStack> loot, Item seed, HeirloomTraits traits, int count) {
        ObjectArrayList<ItemStack> result = new ObjectArrayList<>(loot.size() + 1);
        int saved = 0;
        for (ItemStack stack : loot) {
            if (saved < count && stack.is(seed) && stack.isComponentsPatchEmpty()) {
                int take = Math.min(stack.getCount(), count - saved);
                saved += take;
                if (stack.getCount() > take) {
                    result.add(stack.copyWithCount(stack.getCount() - take));
                }
            } else {
                result.add(stack);
            }
        }
        result.add(seed(seed, Math.max(1, saved), traits));
        return result;
    }

    /** The seed that plants {@code state}, or null if it can't be saved as heirloom seed. */
    @Nullable
    public static Item seedOf(Level level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof CropBlock crop)) {
            return null;
        }
        Item seed = crop.getCloneItemStack(level, pos, state).getItem();
        return canSave(seed) ? seed : null;
    }

    /** A puff of happy sparkles over a crop whose saved seed just gained a trait. */
    static void celebrate(ServerLevel level, BlockPos pos) {
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.0);
    }

    // --- Events

    /** A crop planted by hand from heirloom seed remembers its line. */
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
            HeirloomTraits traits = get(stack);
            if (traits != null && stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() == placed.getBlock()) {
                plant(level, event.getPos(), placed.getBlock(), traits);
                return;
            }
        }
    }

    /**
     * A heirloom crop that's broken or replaced is forgotten, at the end of the tick: harvesting takes a crop off its spot
     * before its drops are worked out, and they still need to know what it was.
     */
    private static void onNeighborNotify(BlockEvent.NeighborNotifyEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !level.isLoaded(event.getPos())) {
            return;
        }
        HeirloomPlantings plantings = level.getChunkAt(event.getPos()).getExistingDataOrNull(PLANTINGS);
        HeirloomPlantings.Planting planting = plantings == null ? null : plantings.get(event.getPos());
        if (planting != null && !planting.crop().equals(BuiltInRegistries.BLOCK.getKey(event.getState().getBlock()))) {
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
            if (level.isLoaded(pos) && traitsAt(level, pos) == null) {
                forget(level, pos);
            }
        }
    }

    /** Right-clicking a heirloom crop that isn't ripe yet with an empty hand tells you its line's traits. */
    private static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !event.getItemStack().isEmpty()
                || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        BlockState state = event.getLevel().getBlockState(event.getPos());
        HeirloomTraits traits = traitsOf(event.getLevel(), event.getPos(), state);
        if (traits == null || !(state.getBlock() instanceof CropBlock crop) || crop.isMaxAge(state)
                || CropDiseases.isSick(event.getLevel(), event.getPos())) {
            return;
        }
        MutableComponent message = Component.translatable("heirloom.reikosfarming.crop", state.getBlock().getName()).withStyle(ChatFormatting.GOLD);
        for (HeirloomTrait trait : HeirloomTrait.values()) {
            message.append(Component.literal("  ")).append(traitLine(trait, traits.level(trait)));
        }
        player.displayClientMessage(message, true);
    }

    private static void onTooltip(ItemTooltipEvent event) {
        HeirloomTraits traits = get(event.getItemStack());
        if (traits == null) {
            return;
        }
        List<Component> lines = new ArrayList<>(4);
        for (HeirloomTrait trait : HeirloomTrait.values()) {
            lines.add(traitLine(trait, traits.level(trait)));
        }
        if (traits.total() == 0) {
            lines.add(Component.translatable("heirloom.reikosfarming.new").withStyle(ChatFormatting.DARK_GRAY));
        }
        // Straight under the name.
        event.getToolTip().addAll(Math.min(1, event.getToolTip().size()), lines);
    }

    /** "Hardiness ★★☆": a trait's name and its level as stars. */
    public static Component traitLine(HeirloomTrait trait, int level) {
        String stars = "★".repeat(level) + "☆".repeat(HeirloomTraits.MAX_LEVEL - level);
        return Component.translatable(trait.translationKey()).withStyle(ChatFormatting.GRAY)
                .append(Component.literal(" " + stars).withStyle(level > 0 ? ChatFormatting.GOLD : ChatFormatting.DARK_GRAY));
    }

    /** The block ID of a crop, for messages and tests. */
    public static ResourceLocation key(Block crop) {
        return BuiltInRegistries.BLOCK.getKey(crop);
    }
}
