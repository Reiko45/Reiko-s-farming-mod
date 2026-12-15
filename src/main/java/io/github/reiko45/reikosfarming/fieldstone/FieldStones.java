package io.github.reiko45.reikosfarming.fieldstone;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Field stones: the rocks that turn up when new ground is broken (see {@link StonyGround}), which slow the crops round them until
 * they're picked off, by hand or with the tractor's Stone Picker, and the dry-stone walls they build.
 */
public final class FieldStones {
    /** One to three stones lying on the ground. Its item is a Field Stone, which lays one down (and more on top, up to three). */
    public static final DeferredBlock<FieldStonesBlock> FIELD_STONES = ModRegistries.BLOCKS.register("field_stones",
            () -> new FieldStonesBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .strength(0.4F)
                    .sound(SoundType.STONE)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> FIELD_STONE = ModRegistries.ITEMS.register("field_stone",
            () -> new BlockItem(FIELD_STONES.get(), new Item.Properties()));

    /** Rounded field stones laid dry, without mortar. */
    public static final DeferredBlock<Block> FIELDSTONE = ModRegistries.BLOCKS.register("fieldstone",
            () -> new Block(stoneProperties()));
    public static final DeferredItem<BlockItem> FIELDSTONE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(FIELDSTONE);
    public static final DeferredBlock<StairBlock> FIELDSTONE_STAIRS = ModRegistries.BLOCKS.register("fieldstone_stairs",
            () -> new StairBlock(FIELDSTONE.get().defaultBlockState(), stoneProperties()));
    public static final DeferredItem<BlockItem> FIELDSTONE_STAIRS_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(FIELDSTONE_STAIRS);
    public static final DeferredBlock<SlabBlock> FIELDSTONE_SLAB = ModRegistries.BLOCKS.register("fieldstone_slab",
            () -> new SlabBlock(stoneProperties()));
    public static final DeferredItem<BlockItem> FIELDSTONE_SLAB_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(FIELDSTONE_SLAB);
    /** A dry-stone wall: what the stones off a field have always built round it. */
    public static final DeferredBlock<WallBlock> FIELDSTONE_WALL = ModRegistries.BLOCKS.register("fieldstone_wall",
            () -> new WallBlock(stoneProperties().forceSolidOn()));
    public static final DeferredItem<BlockItem> FIELDSTONE_WALL_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(FIELDSTONE_WALL);

    /** Biomes whose ground is stonier: hills and mountains, and stony shores. Tilling there turns up more stones. */
    public static final TagKey<Biome> STONY_GROUND = TagKey.create(Registries.BIOME, ReikosFarming.id("stony_ground"));

    /** The Field Stone, then the blocks it builds, in the creative tab right after the tractor's Stone Picker. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(FIELD_STONE, FIELDSTONE_ITEM, FIELDSTONE_STAIRS_ITEM,
            FIELDSTONE_SLAB_ITEM, FIELDSTONE_WALL_ITEM);

    private FieldStones() {
    }

    private static BlockBehaviour.Properties stoneProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.STONE)
                .instrument(NoteBlockInstrument.BASEDRUM)
                .requiresCorrectToolForDrops()
                .strength(2.0F, 6.0F)
                .sound(SoundType.STONE);
    }

    /** Called from {@link ModRegistries#register}, so the entries above (and the Stone Picker's) are added in time. */
    public static void register(IEventBus modEventBus) {
        io.github.reiko45.reikosfarming.tractor.StonePickers.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, StonyGround::onToolModification);
        NeoForge.EVENT_BUS.addListener(StonyGround::onCropGrow);
        NeoForge.EVENT_BUS.addListener(StonyGround::onServerStarted);
        NeoForge.EVENT_BUS.addListener(StonyGround::onServerStopping);
    }
}
