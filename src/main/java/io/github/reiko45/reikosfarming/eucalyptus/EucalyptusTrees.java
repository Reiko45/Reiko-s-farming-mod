package io.github.reiko45.reikosfarming.eucalyptus;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.BasicItemListing;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Eucalyptus trees: tall gum trees with smooth, pale bark that peels off in strips, and thin blue-green leaves high up. They grow
 * here and there in the savanna, and anywhere from a sapling.
 *
 * <ul>
 *   <li>Their {@link #LEAVES leaves} drop {@link #SPRIG Eucalyptus Sprigs}, which is all koalas eat; plant a few trees together
 *       and koalas may move in. See {@link io.github.reiko45.reikosfarming.koala.Koalas}.</li>
 *   <li>Sprigs press into {@link #OIL Eucalyptus Oil} in the Oil Press. It goes into Crop Spray, and rubbed into an animal's coat
 *       it keeps flies off it for a day.</li>
 *   <li>The wood is a pale, rosy brown.</li>
 * </ul>
 */
public final class EucalyptusTrees {
    /** How long Eucalyptus Oil keeps flies off an animal, in ticks: a day. */
    public static final int FLY_PROOF_TIME = 24000;
    /** What the wandering trader asks for a sapling, in emeralds. */
    private static final int SAPLING_PRICE = 5;

    // --- Growing them

    /** The tall, straight tree, and the one that forks into several crowns. */
    public static final ResourceKey<ConfiguredFeature<?, ?>> TALL_TREE = feature("eucalyptus");
    public static final ResourceKey<ConfiguredFeature<?, ?>> SPREADING_TREE = feature("spreading_eucalyptus");
    public static final TreeGrower GROWER = new TreeGrower(ReikosFarming.MOD_ID + ":eucalyptus", 0.35F, Optional.empty(), Optional.empty(),
            Optional.of(TALL_TREE), Optional.of(SPREADING_TREE), Optional.empty(), Optional.empty());

    // --- The wood

    public static final DeferredBlock<RotatedPillarBlock> LOG = log("eucalyptus_log", Blocks.BIRCH_LOG, MapColor.COLOR_PINK, MapColor.QUARTZ);
    public static final DeferredBlock<RotatedPillarBlock> WOOD = log("eucalyptus_wood", Blocks.BIRCH_WOOD, MapColor.QUARTZ, MapColor.QUARTZ);
    public static final DeferredBlock<RotatedPillarBlock> STRIPPED_LOG = log("stripped_eucalyptus_log", Blocks.STRIPPED_BIRCH_LOG,
            MapColor.COLOR_PINK, MapColor.COLOR_PINK);
    public static final DeferredBlock<RotatedPillarBlock> STRIPPED_WOOD = log("stripped_eucalyptus_wood", Blocks.STRIPPED_BIRCH_WOOD,
            MapColor.COLOR_PINK, MapColor.COLOR_PINK);
    public static final DeferredBlock<Block> PLANKS = ModRegistries.BLOCKS.register("eucalyptus_planks",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.BIRCH_PLANKS).mapColor(MapColor.COLOR_PINK)));
    public static final DeferredBlock<StairBlock> STAIRS = ModRegistries.BLOCKS.register("eucalyptus_stairs",
            () -> new StairBlock(PLANKS.get().defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(Blocks.BIRCH_STAIRS)
                    .mapColor(MapColor.COLOR_PINK)));
    public static final DeferredBlock<SlabBlock> SLAB = ModRegistries.BLOCKS.register("eucalyptus_slab",
            () -> new SlabBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BIRCH_SLAB).mapColor(MapColor.COLOR_PINK)));
    public static final DeferredBlock<FenceBlock> FENCE = ModRegistries.BLOCKS.register("eucalyptus_fence",
            () -> new FenceBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BIRCH_FENCE).mapColor(MapColor.COLOR_PINK)));
    public static final DeferredBlock<FenceGateBlock> FENCE_GATE = ModRegistries.BLOCKS.register("eucalyptus_fence_gate",
            () -> new FenceGateBlock(WoodType.BIRCH, BlockBehaviour.Properties.ofFullCopy(Blocks.BIRCH_FENCE_GATE).mapColor(MapColor.COLOR_PINK)));

    public static final DeferredBlock<LeavesBlock> LEAVES = ModRegistries.BLOCKS.register("eucalyptus_leaves",
            () -> new LeavesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.ACACIA_LEAVES)));
    public static final DeferredBlock<SaplingBlock> SAPLING = ModRegistries.BLOCKS.register("eucalyptus_sapling",
            () -> new SaplingBlock(GROWER, BlockBehaviour.Properties.ofFullCopy(Blocks.ACACIA_SAPLING)));
    public static final DeferredBlock<FlowerPotBlock> POTTED_SAPLING = ModRegistries.BLOCKS.register("potted_eucalyptus_sapling",
            () -> new FlowerPotBlock(() -> (FlowerPotBlock) Blocks.FLOWER_POT, SAPLING, BlockBehaviour.Properties.ofFullCopy(Blocks.POTTED_ACACIA_SAPLING)));

    public static final DeferredItem<BlockItem> LOG_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(LOG);
    public static final DeferredItem<BlockItem> WOOD_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(WOOD);
    public static final DeferredItem<BlockItem> STRIPPED_LOG_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(STRIPPED_LOG);
    public static final DeferredItem<BlockItem> STRIPPED_WOOD_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(STRIPPED_WOOD);
    public static final DeferredItem<BlockItem> PLANKS_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(PLANKS);
    public static final DeferredItem<BlockItem> STAIRS_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(STAIRS);
    public static final DeferredItem<BlockItem> SLAB_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(SLAB);
    public static final DeferredItem<BlockItem> FENCE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(FENCE);
    public static final DeferredItem<BlockItem> FENCE_GATE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(FENCE_GATE);
    public static final DeferredItem<BlockItem> LEAVES_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(LEAVES);
    public static final DeferredItem<BlockItem> SAPLING_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(SAPLING);

    /** A sprig of long blue-green leaves: koala food, and full of oil. */
    public static final DeferredItem<Item> SPRIG = ModRegistries.ITEMS.registerSimpleItem("eucalyptus_sprig", new Item.Properties());
    public static final DeferredItem<EucalyptusOilItem> OIL = ModRegistries.ITEMS.register("eucalyptus_oil",
            () -> new EucalyptusOilItem(new Item.Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE)));

    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(SAPLING_ITEM, SPRIG, OIL, LOG_ITEM, WOOD_ITEM, STRIPPED_LOG_ITEM,
            STRIPPED_WOOD_ITEM, PLANKS_ITEM, STAIRS_ITEM, SLAB_ITEM, FENCE_ITEM, FENCE_GATE_ITEM, LEAVES_ITEM);

    // --- Tags

    /** Eucalyptus logs and wood of every sort. */
    public static final TagKey<Block> LOGS = BlockTags.create(ReikosFarming.id("eucalyptus_logs"));
    public static final TagKey<Item> LOG_ITEMS = ItemTags.create(ReikosFarming.id("eucalyptus_logs"));
    /** Biomes eucalyptus trees grow wild in. */
    public static final TagKey<Biome> GROW_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("grows_eucalyptus"));

    /** Till when flies keep off an animal that's had Eucalyptus Oil rubbed in, as a game time; 0 (and not saved) if it hasn't. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> FLY_PROOF =
            ModRegistries.ATTACHMENT_TYPES.register("fly_proof",
                    () -> AttachmentType.builder(() -> 0L).serialize(Codec.LONG, time -> time != 0L).build());

    private EucalyptusTrees() {
    }

    private static ResourceKey<ConfiguredFeature<?, ?>> feature(String name) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, ReikosFarming.id(name));
    }

    private static DeferredBlock<RotatedPillarBlock> log(String name, Block like, MapColor end, MapColor side) {
        Supplier<BlockBehaviour.Properties> properties = () -> BlockBehaviour.Properties.ofFullCopy(like)
                .mapColor(state -> state.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y ? end : side);
        return ModRegistries.BLOCKS.register(name, () -> new RotatedPillarBlock(properties.get()));
    }

    /** Whether flies keep off {@code animal} for now: it smells of Eucalyptus Oil. */
    public static boolean isFlyProof(Animal animal) {
        return animal.hasData(FLY_PROOF) && animal.level().getGameTime() < animal.getData(FLY_PROOF);
    }

    /** It burns like any other wood; the leaves, full of oil, a little better. */
    private static void burns() {
        FireBlock fire = (FireBlock) Blocks.FIRE;
        for (var log : List.of(LOG, WOOD, STRIPPED_LOG, STRIPPED_WOOD)) {
            fire.setFlammable(log.get(), 5, 5);
        }
        for (var wood : List.of(PLANKS, STAIRS, SLAB, FENCE, FENCE_GATE)) {
            fire.setFlammable(wood.get(), 5, 20);
        }
        fire.setFlammable(LEAVES.get(), 40, 80);
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() ->
                ((FlowerPotBlock) Blocks.FLOWER_POT).addPlant(SAPLING.getId(), POTTED_SAPLING)));
        modEventBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(EucalyptusTrees::burns));
        NeoForge.EVENT_BUS.addListener((WandererTradesEvent event) ->
                event.getGenericTrades().add(new BasicItemListing(SAPLING_PRICE, new ItemStack(SAPLING.get()), 8, 1)));
    }
}
