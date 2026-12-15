package io.github.reiko45.reikosfarming.pottery;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Pottery: throwing clay on a wheel, and firing it in a kiln.
 *
 * <ul>
 *   <li>The {@link PottersWheelBlock Potter's Wheel} takes clay balls (or a block of clay, four balls' worth). Sneak and
 *       right-click it with an empty hand to choose what to throw, then right-click it to kick the wheel round until the pot is
 *       thrown. What it can throw, and how much clay each takes, are {@link PotteryRecipe}s.</li>
 *   <li>What comes off the wheel is greenware: unfired clay. The {@link PotteryKilnBlock Pottery Kiln} fires it, on six shelves
 *       of up to four pieces each, burning any furnace fuel: a Flower Pot, a Clay Jug, a Flower Vase, a Fermentation Crock, a
 *       Terracotta Planter or a Citrus Pot, for far less clay than crafting them from bricks or terracotta. It fires clay balls
 *       into bricks, clay into terracotta, and dyed terracotta into glazed terracotta too. What it fires, and how long it takes,
 *       are {@link FiringRecipe}s.</li>
 *   <li>A {@link ClayJugItem Clay Jug} carries water like a bucket, without the iron: fill it at water or a full cauldron and
 *       pour it into anything that takes a water bucket. It can't pour water out on the ground.</li>
 * </ul>
 */
public final class Pottery {
    // --- The Potter's Wheel

    public static final DeferredBlock<PottersWheelBlock> POTTERS_WHEEL = ModRegistries.BLOCKS.register("potters_wheel",
            () -> new PottersWheelBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> POTTERS_WHEEL_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(POTTERS_WHEEL);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PottersWheelBlockEntity>> POTTERS_WHEEL_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("potters_wheel",
                    () -> BlockEntityType.Builder.of(PottersWheelBlockEntity::new, POTTERS_WHEEL.get()).build(null));

    public static final DeferredHolder<RecipeType<?>, RecipeType<PotteryRecipe>> POTTERY_TYPE =
            ModRegistries.RECIPE_TYPES.register("pottery", () -> RecipeType.simple(ReikosFarming.id("pottery")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<PotteryRecipe>> POTTERY_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("pottery", PotteryRecipe.Serializer::new);

    // --- The Pottery Kiln

    public static final DeferredBlock<PotteryKilnBlock> POTTERY_KILN = ModRegistries.BLOCKS.register("pottery_kiln",
            () -> new PotteryKilnBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .requiresCorrectToolForDrops()
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.STONE)
                    .noOcclusion()
                    .lightLevel(state -> state.getValue(PotteryKilnBlock.LIT) ? 13 : 0)));
    public static final DeferredItem<BlockItem> POTTERY_KILN_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(POTTERY_KILN);

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PotteryKilnBlockEntity>> POTTERY_KILN_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("pottery_kiln",
                    () -> BlockEntityType.Builder.of(PotteryKilnBlockEntity::new, POTTERY_KILN.get()).build(null));

    public static final DeferredHolder<RecipeType<?>, RecipeType<FiringRecipe>> FIRING_TYPE =
            ModRegistries.RECIPE_TYPES.register("firing", () -> RecipeType.simple(ReikosFarming.id("firing")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<FiringRecipe>> FIRING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("firing", FiringRecipe.Serializer::new);

    // --- The Clay Jug

    public static final DeferredItem<ClayJugItem> CLAY_JUG = ModRegistries.ITEMS.register("clay_jug",
            () -> new ClayJugItem(false, new Item.Properties().stacksTo(16)));
    public static final DeferredItem<ClayJugItem> WATER_JUG = ModRegistries.ITEMS.register("water_jug",
            () -> new ClayJugItem(true, new Item.Properties().stacksTo(1).craftRemainder(CLAY_JUG.get())));

    // --- Greenware: thrown on the wheel, not yet fired

    public static final DeferredItem<Item> UNFIRED_FLOWER_POT = greenware("unfired_flower_pot");
    public static final DeferredItem<Item> UNFIRED_JUG = greenware("unfired_jug");
    public static final DeferredItem<Item> UNFIRED_VASE = greenware("unfired_vase");
    public static final DeferredItem<Item> UNFIRED_CROCK = greenware("unfired_crock");
    public static final DeferredItem<Item> UNFIRED_PLANTER = greenware("unfired_planter");
    public static final DeferredItem<Item> UNFIRED_CITRUS_POT = greenware("unfired_citrus_pot");

    /** Every piece of greenware, smallest first. */
    public static final List<DeferredItem<Item>> GREENWARE = List.of(UNFIRED_FLOWER_POT, UNFIRED_JUG, UNFIRED_VASE, UNFIRED_CROCK,
            UNFIRED_PLANTER, UNFIRED_CITRUS_POT);

    /** The wheel and the kiln, the jugs, then the greenware, in the order they go in the creative tab. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(POTTERS_WHEEL_ITEM, POTTERY_KILN_ITEM, CLAY_JUG, WATER_JUG,
            UNFIRED_FLOWER_POT, UNFIRED_JUG, UNFIRED_VASE, UNFIRED_CROCK, UNFIRED_PLANTER, UNFIRED_CITRUS_POT);

    private Pottery() {
    }

    private static DeferredItem<Item> greenware(String name) {
        return ModRegistries.ITEMS.register(name, () -> new GreenwareItem(new Item.Properties().stacksTo(16)));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Pottery::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(ClayJugItem::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(Pottery::onSneakLoad);
    }

    /**
     * Sneaking with an item in hand normally skips the block, but sneak-clicking the wheel with clay puts all of it on, and the
     * kiln with greenware fills its shelves.
     */
    private static void onSneakLoad(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getEntity().isSecondaryUseActive() || event.getItemStack().isEmpty()) {
            return;
        }
        BlockEntity blockEntity = event.getLevel().getBlockEntity(event.getPos());
        if (blockEntity instanceof PottersWheelBlockEntity && PottersWheelBlockEntity.clayValue(event.getItemStack()) > 0
                || blockEntity instanceof PotteryKilnBlockEntity kiln && kiln.isFireable(event.getItemStack())) {
            event.setUseBlock(TriState.TRUE);
        }
    }

    /**
     * Hoppers and pipes load the kiln (greenware from above, fuel from the sides) and take what's fired out from below. Jugs hold
     * a bucket of water for other mods' tanks and pipes.
     */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, POTTERY_KILN_BLOCK_ENTITY.get(), PotteryKilnBlockEntity::getItemHandler);
        event.registerItem(Capabilities.FluidHandler.ITEM, (stack, context) -> new JugFluidHandler(stack), CLAY_JUG.get(), WATER_JUG.get());
    }
}
