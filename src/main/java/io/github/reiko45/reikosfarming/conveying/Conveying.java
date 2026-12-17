package io.github.reiko45.reikosfarming.conveying;

import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Moving the harvest about the farm without hoppers: the Grain Auger and the Conveyor Belt.
 *
 * <ul>
 *   <li>A {@link GrainAugerBlock Grain Auger} is a steel tube with a screw inside. A straight run of them scoops what's behind the
 *       intake (a silo, a mill, a chest, a Farm Trailer or Farm Wagon parked there, or loose items lying in its mouth) and carries it
 *       up the tube, straight up if need be, to whatever is in front of its spout. Turned by a Windmill, a Water Wheel or a Mill
 *       Sweep, it scoops twice as fast.</li>
 *   <li>A {@link ConveyorBeltBlock Conveyor Belt} carries items along the ground where you can see them, round corners, into
 *       whatever is at its end, or off the end onto the floor. It picks up what's dropped on it, and carries animals too.</li>
 * </ul>
 *
 * <p>Both hand items on through the ordinary item handler capability, so they feed and empty silos, mills, presses, troughs,
 * crates and chests, each other, and other mods' machines.
 */
public final class Conveying {
    public static final DeferredBlock<GrainAugerBlock> GRAIN_AUGER = ModRegistries.BLOCKS.register("grain_auger",
            () -> new GrainAugerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.COPPER)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> GRAIN_AUGER_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(GRAIN_AUGER);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GrainAugerBlockEntity>> GRAIN_AUGER_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("grain_auger",
                    () -> BlockEntityType.Builder.of(GrainAugerBlockEntity::new, GRAIN_AUGER.get()).build(null));

    public static final DeferredBlock<ConveyorBeltBlock> CONVEYOR_BELT = ModRegistries.BLOCKS.register("conveyor_belt",
            () -> new ConveyorBeltBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(1.5F, 6.0F)
                    .sound(SoundType.WOOL)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> CONVEYOR_BELT_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(CONVEYOR_BELT);

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ConveyorBeltBlockEntity>> CONVEYOR_BELT_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("conveyor_belt",
                    () -> BlockEntityType.Builder.of(ConveyorBeltBlockEntity::new, CONVEYOR_BELT.get()).build(null));

    /** The auger and the belt, in the creative tab right after the Silo they fill and empty. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(GRAIN_AUGER_ITEM, CONVEYOR_BELT_ITEM);

    private Conveying() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Conveying::registerCapabilities);
    }

    /** Hoppers, augers, belts and other mods' pipes hand items to augers and belts, and take what's waiting at a belt's end. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, GRAIN_AUGER_BLOCK_ENTITY.get(), GrainAugerBlockEntity::itemHandler);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CONVEYOR_BELT_BLOCK_ENTITY.get(), ConveyorBeltBlockEntity::itemHandler);
    }

    /**
     * The storage of a cart, wagon, trailer or pack animal standing at {@code pos} (a Farm Trailer, Farm Wagon, Wheelbarrow, Seed
     * Drill, Manure Spreader or saddlebags), as an auger or belt beside it on its side {@code side} sees it, or null. Players aren't
     * loaded or unloaded.
     */
    @Nullable
    public static IItemHandler parkedStorage(Level level, BlockPos pos, Direction side) {
        for (Entity entity : level.getEntities((Entity) null, new AABB(pos).inflate(0.25),
                entity -> entity.isAlive() && !(entity instanceof Player) && !(entity instanceof ItemEntity))) {
            IItemHandler storage = entity.getCapability(Capabilities.ItemHandler.ENTITY_AUTOMATION, side);
            if (storage != null) {
                return storage;
            }
        }
        return null;
    }
}
