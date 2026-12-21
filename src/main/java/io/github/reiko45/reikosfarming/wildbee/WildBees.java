package io.github.reiko45.reikosfarming.wildbee;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Wild bees for the farm: bumblebees, which work under glass where honeybees won't, and mason bees, the solitary orchard bees
 * that nest in tubes.
 *
 * <ul>
 *   <li>Honeybees lose their way under glass: crops under Greenhouse Glass or in a shut Cold Frame aren't pollinated by them (nor by
 *       mason bees) unless {@code honeybeesUnderGlass} is on. Bumblebees (and butterflies) still pollinate there.</li>
 *   <li><b>Bumblebees</b> ({@link BumblebeeEntity}) come to flowers in cool and temperate country, even in the rain. A Bug Net catches
 *       a worker, or now and then a big queen. A queen put in a {@link BumblebeeBoxBlock Bumblebee Box} starts a colony that raises
 *       workers on the flowers and crops round it (or on Sugar fed to it) and pollinates everything within
 *       {@code bumblebeeRadius} blocks, glass or no glass. Bumblebees "buzz pollinate": tomatoes, peppers, eggplants, blueberries,
 *       cranberries, kiwis and strawberries ({@code reikosfarming:buzz_pollinated}) grown with them set more fruit. A colony lives
 *       {@code bumblebeeColonyLife} ticks, then raises young queens to start the next boxes.</li>
 *   <li><b>Mason bees</b> ({@link MasonBeeEntity}) are little blue-black bees of orchards and early flowers. Kept in a
 *       {@link MasonBeeHouseBlock Mason Bee House} of Nesting Tubes, with mud nearby to wall their tubes up, they pollinate the
 *       fruit trees and berry bushes round it ({@code reikosfarming:orchard_blossoms}) twice as well as honeybees, and help the
 *       flowers round them seed themselves. Their sealed tubes open into cocoons for next year's bees.</li>
 * </ul>
 */
public final class WildBees {
    /** The emeralds a wandering trader asks for a Bumblebee Queen, and for a handful of Mason Bee Cocoons. */
    public static final int QUEEN_PRICE = 4;
    public static final int COCOON_PRICE = 3;

    // --- The bees

    public static final DeferredHolder<EntityType<?>, EntityType<BumblebeeEntity>> BUMBLEBEE_ENTITY =
            ModRegistries.ENTITY_TYPES.register("bumblebee", () -> EntityType.Builder.of(BumblebeeEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.35F)
                    .eyeHeight(0.2F)
                    .clientTrackingRange(8)
                    .build("bumblebee"));
    public static final DeferredHolder<EntityType<?>, EntityType<MasonBeeEntity>> MASON_BEE_ENTITY =
            ModRegistries.ENTITY_TYPES.register("mason_bee", () -> EntityType.Builder.of(MasonBeeEntity::new, MobCategory.MISC)
                    .sized(0.3F, 0.25F)
                    .eyeHeight(0.15F)
                    .clientTrackingRange(8)
                    .build("mason_bee"));

    /** A bumblebee's black and gold. */
    public static final DeferredItem<DeferredSpawnEggItem> BUMBLEBEE_SPAWN_EGG = ModRegistries.ITEMS.register("bumblebee_spawn_egg",
            () -> new DeferredSpawnEggItem(BUMBLEBEE_ENTITY, 0x2A2420, 0xE8B83A, new Item.Properties()));
    /** A mason bee's dark metallic blue. */
    public static final DeferredItem<DeferredSpawnEggItem> MASON_BEE_SPAWN_EGG = ModRegistries.ITEMS.register("mason_bee_spawn_egg",
            () -> new DeferredSpawnEggItem(MASON_BEE_ENTITY, 0x1E2A4A, 0x5B79B8, new Item.Properties()));

    /** A bumblebee worker caught in a Bug Net: let it go, or add it to a Bumblebee Box's colony. */
    public static final DeferredItem<CaughtWildBeeItem> BUMBLEBEE = ModRegistries.ITEMS.register("bumblebee",
            () -> new CaughtWildBeeItem(BUMBLEBEE_ENTITY, false, new Item.Properties().stacksTo(16)));
    /** A bumblebee queen caught in a Bug Net, or raised in a Bumblebee Box: she starts a colony in one. */
    public static final DeferredItem<CaughtWildBeeItem> BUMBLEBEE_QUEEN = ModRegistries.ITEMS.register("bumblebee_queen",
            () -> new CaughtWildBeeItem(BUMBLEBEE_ENTITY, true, new Item.Properties().stacksTo(16)));
    /** A mason bee caught in a Bug Net: let it go, or let it into a Mason Bee House. */
    public static final DeferredItem<CaughtWildBeeItem> MASON_BEE = ModRegistries.ITEMS.register("mason_bee",
            () -> new CaughtWildBeeItem(MASON_BEE_ENTITY, false, new Item.Properties().stacksTo(16)));

    // --- The Bumblebee Box

    public static final DeferredBlock<BumblebeeBoxBlock> BUMBLEBEE_BOX = ModRegistries.BLOCKS.register("bumblebee_box",
            () -> new BumblebeeBoxBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    /** It keeps its colony when it's broken, so a colony can be moved into a greenhouse. */
    public static final DeferredItem<BumblebeeBoxItem> BUMBLEBEE_BOX_ITEM = ModRegistries.ITEMS.register("bumblebee_box",
            () -> new BumblebeeBoxItem(BUMBLEBEE_BOX.get(), new Item.Properties()));
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BumblebeeBoxBlockEntity>> BUMBLEBEE_BOX_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("bumblebee_box",
                    () -> BlockEntityType.Builder.of(BumblebeeBoxBlockEntity::new, BUMBLEBEE_BOX.get()).build(null));
    /** Lets pollination find the boxes round a crop quickly. Not a bee home: honeybees never move in. */
    public static final DeferredHolder<PoiType, PoiType> BUMBLEBEE_BOX_POI = ModRegistries.POI_TYPES.register("bumblebee_box",
            () -> new PoiType(ImmutableSet.copyOf(BUMBLEBEE_BOX.get().getStateDefinition().getPossibleStates()), 0, 1));
    /** A Bumblebee Box's colony, kept on its item when it's broken. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BumblebeeColony>> BUMBLEBEE_COLONY =
            ModRegistries.DATA_COMPONENTS.registerComponentType("bumblebee_colony",
                    builder -> builder.persistent(BumblebeeColony.CODEC).networkSynchronized(BumblebeeColony.STREAM_CODEC));

    // --- The Mason Bee House

    public static final DeferredBlock<MasonBeeHouseBlock> MASON_BEE_HOUSE = ModRegistries.BLOCKS.register("mason_bee_house",
            () -> new MasonBeeHouseBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> MASON_BEE_HOUSE_ITEM =
            ModRegistries.ITEMS.registerSimpleBlockItem(MASON_BEE_HOUSE);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MasonBeeHouseBlockEntity>> MASON_BEE_HOUSE_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("mason_bee_house",
                    () -> BlockEntityType.Builder.of(MasonBeeHouseBlockEntity::new, MASON_BEE_HOUSE.get()).build(null));
    public static final DeferredHolder<PoiType, PoiType> MASON_BEE_HOUSE_POI = ModRegistries.POI_TYPES.register("mason_bee_house",
            () -> new PoiType(ImmutableSet.copyOf(MASON_BEE_HOUSE.get().getStateDefinition().getPossibleStates()), 0, 1));

    /** A paper or reed tube for a Mason Bee House: a mason bee lays a row of eggs in it and walls it up with mud. */
    public static final DeferredItem<Item> NESTING_TUBE = ModRegistries.ITEMS.register("nesting_tube",
            () -> new Item(new Item.Properties()));
    /** A tube a mason bee filled and walled up with mud, its cocoons spun: open it to take them out. */
    public static final DeferredItem<SealedNestingTubeItem> SEALED_NESTING_TUBE = ModRegistries.ITEMS.register("sealed_nesting_tube",
            () -> new SealedNestingTubeItem(new Item.Properties().stacksTo(16)));
    /** Mason bee cocoons, cleaned out of their tubes: put them in a Mason Bee House and they hatch. */
    public static final DeferredItem<Item> MASON_BEE_COCOONS = ModRegistries.ITEMS.register("mason_bee_cocoons",
            () -> new Item(new Item.Properties()));

    // --- Tags

    /** Crops bumblebees "buzz pollinate", shaking the pollen loose, so they set more fruit with bumblebees about. */
    public static final TagKey<Block> BUZZ_POLLINATED = BlockTags.create(ReikosFarming.id("buzz_pollinated"));
    /** Fruit trees and berry bushes mason bees pollinate best. */
    public static final TagKey<Block> ORCHARD_BLOSSOMS = BlockTags.create(ReikosFarming.id("orchard_blossoms"));
    /** Small flowers that seed themselves round a Mason Bee House. */
    public static final TagKey<Block> SPREADING_FLOWERS = BlockTags.create(ReikosFarming.id("spreading_flowers"));
    /** Mud mason bees wall their tubes up with. */
    public static final TagKey<Block> MASON_BEE_MUD = BlockTags.create(ReikosFarming.id("mason_bee_mud"));
    /** What Nesting Tubes are rolled or cut from: paper, sugar cane and bamboo. */
    public static final TagKey<Item> NESTING_TUBE_MATERIALS = ItemTags.create(ReikosFarming.id("nesting_tube_materials"));
    /** What a Bumblebee Box's colony is fed: Sugar (and the mod's other sugars). */
    public static final TagKey<Item> BUMBLEBEE_FOOD = ItemTags.create(ReikosFarming.id("bumblebee_food"));

    /** The two houses, the bees, the tubes and the cocoons, in the creative tab after the beekeeper's things. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(BUMBLEBEE_BOX_ITEM, BUMBLEBEE, BUMBLEBEE_QUEEN,
            MASON_BEE_HOUSE_ITEM, NESTING_TUBE, SEALED_NESTING_TUBE, MASON_BEE_COCOONS, MASON_BEE);
    /** The spawn eggs, after the firefly's. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(BUMBLEBEE_SPAWN_EGG, MASON_BEE_SPAWN_EGG);

    private WildBees() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(BUMBLEBEE_ENTITY.get(), WildBee.createAttributes().build());
            event.put(MASON_BEE_ENTITY.get(), WildBee.createAttributes().build());
        });
        modEventBus.addListener((RegisterCapabilitiesEvent event) -> {
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BUMBLEBEE_BOX_BLOCK_ENTITY.get(), (box, side) -> box.getItemHandler());
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, MASON_BEE_HOUSE_BLOCK_ENTITY.get(),
                    (house, side) -> house.getItemHandler());
        });
        NeoForge.EVENT_BUS.addListener(WildBeeSpawning::onLevelTick);
        NeoForge.EVENT_BUS.addListener(WildBees::onWandererTrades);
    }

    /** Now and then a wandering trader has a Bumblebee Queen, or a handful of Mason Bee Cocoons, for sale. */
    private static void onWandererTrades(WandererTradesEvent event) {
        event.getRareTrades().add((trader, random) -> new MerchantOffer(new ItemCost(Items.EMERALD, QUEEN_PRICE),
                new ItemStack(BUMBLEBEE_QUEEN.get()), 2, 1, 0.05F));
        event.getGenericTrades().add((trader, random) -> new MerchantOffer(new ItemCost(Items.EMERALD, COCOON_PRICE),
                new ItemStack(MASON_BEE_COCOONS.get(), 4), 4, 1, 0.05F));
    }
}
