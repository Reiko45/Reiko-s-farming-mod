package io.github.reiko45.reikosfarming.meadow;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bees.Bees;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.core.dispenser.OptionalDispenseItemBehavior;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.food.Foods;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Beehive meadows: wildflowers sown from seed mixes, which feed bees and give their honey its flavour.
 *
 * <ul>
 *   <li>Five wildflowers (clover, lavender, heather, buckwheat and fireweed) grow wild in patches, and go in flower pots, dyes
 *       and suspicious stew like any small flower.</li>
 *   <li>A Wildflower Seed Mix scattered on grass sows sprouts all round that bloom a few minutes later: the Meadow Seed Mix
 *       sows every meadow flower, vanilla's too, and each wildflower's mix only that flower. Mixes are made from two flowers
 *       and wheat seeds, and wandering traders sell them.</li>
 *   <li>Honey taken from a beehive, bee nest or Apiary tastes of the flowers around it ({@link MeadowSurvey}): eight
 *       flavoured honeys, each with a small extra (see {@link FlavoredHoneyItem}). Honey Frames carry the flavour of the
 *       meadow they were filled in.</li>
 *   <li>An Apiary in a meadow (12 flowers or more near it) feeds its bees better: they sometimes bring home twice the honey
 *       ({@code meadowHoneyChance}), and a wild bee is twice as likely to move into it.</li>
 * </ul>
 */
public final class Meadows {
    // --- The wildflowers, their pots, and the sprouts a seed mix leaves

    public static final Map<WildflowerKind, DeferredBlock<FlowerBlock>> FLOWERS = new EnumMap<>(WildflowerKind.class);
    public static final Map<WildflowerKind, DeferredBlock<FlowerPotBlock>> POTTED_FLOWERS = new EnumMap<>(WildflowerKind.class);
    public static final Map<WildflowerKind, DeferredItem<BlockItem>> FLOWER_ITEMS = new EnumMap<>(WildflowerKind.class);
    public static final Map<WildflowerKind, DeferredItem<SeedMixItem>> SEED_MIXES = new EnumMap<>(WildflowerKind.class);
    public static final Map<HoneyFlavor, DeferredItem<FlavoredHoneyItem>> HONEYS = new EnumMap<>(HoneyFlavor.class);

    static {
        for (WildflowerKind kind : WildflowerKind.values()) {
            String name = kind.getSerializedName();
            DeferredBlock<FlowerBlock> flower = ModRegistries.BLOCKS.register(name, () -> new FlowerBlock(kind.stewEffect(), kind.stewSeconds(),
                    BlockBehaviour.Properties.of()
                            .mapColor(kind.mapColor())
                            .noCollission()
                            .instabreak()
                            .sound(SoundType.GRASS)
                            .offsetType(BlockBehaviour.OffsetType.XZ)
                            .pushReaction(PushReaction.DESTROY)));
            FLOWERS.put(kind, flower);
            POTTED_FLOWERS.put(kind, ModRegistries.BLOCKS.register("potted_" + name, () -> new FlowerPotBlock(
                    () -> (FlowerPotBlock) Blocks.FLOWER_POT, flower, BlockBehaviour.Properties.ofFullCopy(Blocks.POTTED_DANDELION))));
            FLOWER_ITEMS.put(kind, ModRegistries.ITEMS.registerSimpleBlockItem(flower));
        }
    }

    /** What a Wildflower Seed Mix leaves on the grass: a tuft of seedlings that opens into its flower. */
    public static final DeferredBlock<WildflowerSproutBlock> WILDFLOWER_SPROUT = ModRegistries.BLOCKS.register("wildflower_sprout",
            () -> new WildflowerSproutBlock(BlockBehaviour.Properties.of()
                    .mapColor(net.minecraft.world.level.material.MapColor.PLANT)
                    .noCollission()
                    .instabreak()
                    .randomTicks()
                    .sound(SoundType.GRASS)
                    .offsetType(BlockBehaviour.OffsetType.XZ)
                    .pushReaction(PushReaction.DESTROY)
                    .noLootTable()));

    // --- Seed mixes

    /** Sows every kind of meadow flower. */
    public static final DeferredItem<SeedMixItem> MEADOW_SEED_MIX = ModRegistries.ITEMS.register("meadow_seed_mix",
            () -> new SeedMixItem(null, new Item.Properties()));

    static {
        for (WildflowerKind kind : WildflowerKind.values()) {
            SEED_MIXES.put(kind, ModRegistries.ITEMS.register(kind.getSerializedName() + "_seed_mix",
                    () -> new SeedMixItem(kind, new Item.Properties())));
        }
        // --- The honeys
        for (HoneyFlavor flavor : HoneyFlavor.values()) {
            // Clover Honey fills you up more; the rest are as filling as a plain bottle and do something else besides.
            FoodProperties food = flavor == HoneyFlavor.CLOVER
                    ? new FoodProperties.Builder().nutrition(6).saturationModifier(0.5F).build()
                    : Foods.HONEY_BOTTLE;
            HONEYS.put(flavor, ModRegistries.ITEMS.register(flavor.getSerializedName() + "_honey", () -> new FlavoredHoneyItem(flavor,
                    new Item.Properties().craftRemainder(Items.GLASS_BOTTLE).food(food).stacksTo(16))));
        }
    }

    /** The flavour of the honey in a Honey Frame, from the meadow it was filled in. A frame without one holds plain honey. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<HoneyFlavor>> HONEY_FLAVOR =
            ModRegistries.DATA_COMPONENTS.registerComponentType("honey_flavor",
                    builder -> builder.persistent(HoneyFlavor.CODEC).networkSynchronized(HoneyFlavor.STREAM_CODEC));

    // --- Tags

    /** What a seed mix sows on: grass, dirt, podzol, coarse and rooted dirt, and moss. */
    public static final TagKey<Block> WILDFLOWER_SOIL = BlockTags.create(ReikosFarming.id("wildflower_soil"));
    /** Every bottle of honey, plain or flavoured: what this mod's honey recipes take. */
    public static final TagKey<Item> HONEY_BOTTLES = ItemTags.create(ReikosFarming.id("honey_bottles"));
    /** The flavoured honeys. */
    public static final TagKey<Item> FLAVORED_HONEYS = ItemTags.create(ReikosFarming.id("flavored_honeys"));

    /** Biomes where {@code kind} grows wild: {@code reikosfarming:has_wild_<flower>}. */
    public static TagKey<Biome> wildBiomes(WildflowerKind kind) {
        return TagKey.create(Registries.BIOME, ReikosFarming.id("has_wild_" + kind.getSerializedName()));
    }

    /** Emeralds a wandering trader asks for two seed mixes. */
    public static final int SEED_MIX_PRICE = 2;

    /** The seed mixes and the wildflowers, in the order they go in the creative tab (after the Bee Queen). */
    public static final List<DeferredItem<? extends Item>> ITEMS = items();
    /** The honeys, Wildflower first, after them. */
    public static final List<DeferredItem<? extends Item>> HONEY_ITEMS = List.copyOf(HONEYS.values());

    private Meadows() {
    }

    private static List<DeferredItem<? extends Item>> items() {
        List<DeferredItem<? extends Item>> items = new ArrayList<>();
        items.add(MEADOW_SEED_MIX);
        items.addAll(SEED_MIXES.values());
        items.addAll(FLOWER_ITEMS.values());
        return List.copyOf(items);
    }

    /** The wildflower block of {@code kind}. */
    public static FlowerBlock flower(WildflowerKind kind) {
        return FLOWERS.get(kind).get();
    }

    /** The seed mix that sows only {@code kind}. */
    public static SeedMixItem seedMix(WildflowerKind kind) {
        return SEED_MIXES.get(kind).get();
    }

    /** The bottle of {@code flavor} honey, or a plain Honey Bottle for null. */
    public static ItemStack honey(@javax.annotation.Nullable HoneyFlavor flavor) {
        return new ItemStack(flavor == null ? Items.HONEY_BOTTLE : flavor.honey());
    }

    /** A bottle of the honey from the hive at {@code hive}: flavoured by the flowers around it. */
    public static ItemStack honeyFrom(Level level, BlockPos hive) {
        return honey(MeadowSurvey.around(level, hive).flavor());
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Meadows::commonSetup);
        NeoForge.EVENT_BUS.addListener(Meadows::onWandererTrades);
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            FlowerPotBlock pot = (FlowerPotBlock) Blocks.FLOWER_POT;
            for (WildflowerKind kind : WildflowerKind.values()) {
                pot.addPlant(BuiltInRegistries.BLOCK.getKey(flower(kind)), POTTED_FLOWERS.get(kind));
            }
            DispenseItemBehavior scatter = new OptionalDispenseItemBehavior() {
                @Override
                protected ItemStack execute(BlockSource source, ItemStack stack) {
                    BlockPos front = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
                    BlockPos soil = SeedMixItem.soilAt(source.level(), front);
                    if (soil == null && source.level().getBlockState(front).isAir()) {
                        soil = SeedMixItem.soilAt(source.level(), front.below());
                    }
                    WildflowerKind kind = stack.getItem() instanceof SeedMixItem mix ? mix.kind() : null;
                    setSuccess(soil != null && SeedMixItem.scatter(source.level(), soil, kind, source.level().getRandom()) > 0);
                    if (isSuccess()) {
                        stack.shrink(1);
                    }
                    return stack;
                }
            };
            DispenserBlock.registerBehavior(MEADOW_SEED_MIX.get(), scatter);
            SEED_MIXES.values().forEach(mix -> DispenserBlock.registerBehavior(mix.get(), scatter));
            DispenserBlock.registerBehavior(Items.GLASS_BOTTLE, new HoneyBottling(DispenserBlock.DISPENSER_REGISTRY.get(Items.GLASS_BOTTLE)));
        });
    }

    /** Wandering traders sell seed mixes, two at a time: one of the six, picked when the trade is. */
    private static void onWandererTrades(WandererTradesEvent event) {
        event.getGenericTrades().add((trader, random) -> {
            int pick = random.nextInt(WildflowerKind.values().length + 1);
            Item mix = pick == 0 ? MEADOW_SEED_MIX.get() : seedMix(WildflowerKind.values()[pick - 1]);
            return new MerchantOffer(new ItemCost(Items.EMERALD, SEED_MIX_PRICE), new ItemStack(mix, 2), 8, 1, 0.05F);
        });
    }

    /**
     * A dispenser's glass bottle at a full beehive fills with the hive's flavoured honey. A wild hive's bees come out, as they
     * do for vanilla; an Apiary's stay in, as they do when a player takes its honey. Anything else is left to whatever glass
     * bottles did before (filling with water, by default).
     */
    private static final class HoneyBottling implements DispenseItemBehavior {
        private final DispenseItemBehavior before;
        private final OptionalDispenseItemBehavior fill = new OptionalDispenseItemBehavior() {
            @Override
            protected ItemStack execute(BlockSource source, ItemStack stack) {
                ServerLevel level = source.level();
                BlockPos hive = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
                BlockState state = level.getBlockState(hive);
                ItemStack honey = honeyFrom(level, hive);
                BeehiveBlock block = (BeehiveBlock) state.getBlock();
                if (state.is(Bees.APIARY.get())) {
                    block.resetHoneyLevel(level, state, hive);
                } else {
                    block.releaseBeesAndResetHoneyLevel(level, state, hive, null, BeehiveBlockEntity.BeeReleaseStatus.BEE_RELEASED);
                }
                setSuccess(true);
                level.gameEvent(null, GameEvent.FLUID_PICKUP, source.pos());
                return consumeWithRemainder(source, stack, honey);
            }
        };

        HoneyBottling(DispenseItemBehavior before) {
            this.before = before;
        }

        @Override
        public ItemStack dispense(BlockSource source, ItemStack stack) {
            Direction facing = source.state().getValue(DispenserBlock.FACING);
            BlockState state = source.level().getBlockState(source.pos().relative(facing));
            if (state.is(BlockTags.BEEHIVES) && state.getBlock() instanceof BeehiveBlock && state.hasProperty(BeehiveBlock.HONEY_LEVEL)
                    && state.getValue(BeehiveBlock.HONEY_LEVEL) >= BeehiveBlock.MAX_HONEY_LEVELS) {
                return fill.dispense(source, stack);
            }
            return before.dispense(source, stack);
        }
    }
}
