package io.github.reiko45.reikosfarming.soil;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmBlock;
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
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Looking after the soil: Earthworms, the Worm Composter that turns scraps into Vermicompost, the
 * rich soil Vermicompost makes (see {@link RichSoil}), and crop rotation (see {@link CropRotation}).
 *
 * <p>Both rich soil and crop rotation live in what each farmland block remembers, a
 * {@link SoilMemory} kept on its chunk. That way they work on plain farmland and on farmland with
 * Growth, Quality or Yield Fertilizer alike, and add to what the fertilizer does.
 */
public final class Soils {
    // --- Worms and what they make

    /** Turned up now and then by digging or tilling dirt (see {@link Earthworms}). They start a Worm Composter. */
    public static final DeferredItem<Item> EARTHWORM = ModRegistries.ITEMS.register("earthworm", () -> new Item(new Item.Properties()));

    /** Worm castings: spread on farmland to make it rich for a few harvests. */
    public static final DeferredItem<VermicompostItem> VERMICOMPOST = ModRegistries.ITEMS.register("vermicompost",
            () -> new VermicompostItem(new Item.Properties()));

    public static final DeferredBlock<WormComposterBlock> WORM_COMPOSTER = ModRegistries.BLOCKS.register("worm_composter",
            () -> new WormComposterBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(0.6F)
                    .sound(SoundType.WOOD)
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> WORM_COMPOSTER_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(WORM_COMPOSTER);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WormComposterBlockEntity>> WORM_COMPOSTER_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("worm_composter",
                    () -> BlockEntityType.Builder.of(WormComposterBlockEntity::new, WORM_COMPOSTER.get()).build(null));

    /** Earthworms from digging up dirt, grass and mud. */
    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<EarthwormsModifier>> EARTHWORMS_MODIFIER =
            ModRegistries.LOOT_MODIFIERS.register("earthworms", () -> EarthwormsModifier.CODEC);

    /** The composter, then the worms and the Vermicompost, in the order they go in the creative tab. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(WORM_COMPOSTER_ITEM, EARTHWORM, VERMICOMPOST);

    // --- What the soil remembers

    /** What each farmland block in a chunk remembers. Saved with the chunk when not empty. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<SoilMemory>> SOIL_MEMORY =
            ModRegistries.ATTACHMENT_TYPES.register("soil_memory",
                    () -> AttachmentType.builder(SoilMemory::new).serialize(SoilMemory.CODEC, memory -> !memory.isEmpty()).build());

    // --- Tags

    /** Ground that Earthworms live in: digging it up, or tilling it with a hoe, sometimes turns one up. */
    public static final TagKey<Block> WORM_SOIL = BlockTags.create(ReikosFarming.id("worm_soil"));
    /**
     * Crops that feed the soil, like beans and peas do: the crop harvested after one on the same
     * farmland gets twice the crop rotation bonus.
     */
    public static final TagKey<Block> LEGUMES = BlockTags.create(ReikosFarming.id("legumes"));
    /** What a Compost Tea Brewer steeps into tea, a bucket each: Fertilizer and Vermicompost. */
    public static final TagKey<Item> COMPOST_TEA_INGREDIENTS = ItemTags.create(ReikosFarming.id("compost_tea_ingredients"));

    private Soils() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Soils::registerCapabilities);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, WORM_COMPOSTER_BLOCK_ENTITY.get(),
                (composter, side) -> composter.getItemHandler());
    }

    // --- Reading and changing what the soil remembers

    /** Whether a block is farmland that can remember things: vanilla farmland, fertilized farmland, or another mod's. */
    public static boolean isFarmland(BlockState state) {
        return state.getBlock() instanceof FarmBlock;
    }

    /** What the farmland at {@code soil} remembers. Empty if it isn't farmland, or remembers nothing. */
    public static SoilMemory.Entry get(Level level, BlockPos soil) {
        if (!level.isLoaded(soil) || !isFarmland(level.getBlockState(soil))) {
            return SoilMemory.Entry.EMPTY;
        }
        SoilMemory memory = level.getChunkAt(soil).getExistingDataOrNull(SOIL_MEMORY);
        return memory == null ? SoilMemory.Entry.EMPTY : memory.get(soil);
    }

    /** Sets what the farmland at {@code soil} remembers. */
    public static void set(Level level, BlockPos soil, SoilMemory.Entry entry) {
        LevelChunk chunk = level.getChunkAt(soil);
        SoilMemory memory = entry.isEmpty() ? chunk.getExistingDataOrNull(SOIL_MEMORY) : chunk.getData(SOIL_MEMORY);
        if (memory != null) {
            memory.set(soil, entry);
            chunk.setUnsaved(true);
        }
    }

    /** Forgets everything about the soil at {@code soil}. */
    public static void forget(Level level, BlockPos soil) {
        LevelChunk chunk = level.getChunkAt(soil);
        SoilMemory memory = chunk.getExistingDataOrNull(SOIL_MEMORY);
        if (memory != null && memory.remove(soil)) {
            chunk.setUnsaved(true);
        }
    }

    /**
     * What happens to the soil when the ripe crop on it is harvested: it remembers the crop (for
     * crop rotation) and uses up one harvest of its Vermicompost, its Mulch and its seedbed. Returns what it remembered
     * before, for the harvest to use. Not farmland: nothing happens, and it remembers nothing.
     */
    public static SoilMemory.Entry useHarvest(ServerLevel level, BlockPos soil, BlockState crop) {
        SoilMemory.Entry before = get(level, soil);
        if (!isFarmland(level.getBlockState(soil))) {
            return before;
        }
        ResourceLocation key = CropRotation.cropKey(crop);
        int streak = key == null ? before.streak() : key.equals(before.lastCrop()) ? before.streak() + 1 : 1;
        SoilMemory.Entry after = new SoilMemory.Entry(key != null ? key : before.lastCrop(), streak, Math.max(0, before.rich() - 1),
                Math.max(0, before.mulch() - 1), Math.max(0, before.seedbed() - 1));
        if (!after.equals(before)) {
            set(level, soil, after);
        }
        return before;
    }

    /** Farmland that is dug up, turned back to dirt or built over forgets everything. */
    public static void onNeighborNotify(BlockEvent.NeighborNotifyEvent event) {
        if (event.getLevel() instanceof ServerLevel level && !isFarmland(event.getState())) {
            forget(level, event.getPos());
        }
    }
}
