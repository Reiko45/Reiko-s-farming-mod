package io.github.reiko45.reikosfarming.irrigation;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The Water Tower: Water Tower Tanks that join into one big tank of rainwater ({@link WaterTower}), and Water Tower Stands
 * to set them up on. It stores the rain for dry spells, feeding Irrigation Pipes, sprinklers and the tractor's Sprayer Boom
 * long after a Rain Collector would have run dry, and a tower set up high gives the sprinklers below it pressure.
 */
public final class WaterTowers {
    public static final DeferredBlock<WaterTowerTankBlock> TANK = ModRegistries.BLOCKS.register("water_tower_tank",
            () -> new WaterTowerTankBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BROWN)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .isViewBlocking((state, level, pos) -> false)
                    .ignitedByLava()));
    public static final DeferredBlock<WaterTowerStandBlock> STAND = ModRegistries.BLOCKS.register("water_tower_stand",
            () -> new WaterTowerStandBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PODZOL)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F, 3.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .isViewBlocking((state, level, pos) -> false)
                    .ignitedByLava()));

    public static final DeferredItem<BlockItem> TANK_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(TANK);
    public static final DeferredItem<BlockItem> STAND_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(STAND);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WaterTowerTankBlockEntity>> TANK_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("water_tower_tank",
                    () -> BlockEntityType.Builder.of(WaterTowerTankBlockEntity::new, TANK.get()).build(null));

    /** The water in a Water Tower Tank that was broken, kept on its item, in mB. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> TOWER_WATER =
            ModRegistries.DATA_COMPONENTS.registerComponentType("tower_water",
                    builder -> builder.persistent(Codec.intRange(0, WaterTowerTankBlockEntity.CAPACITY)).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** The tank and the stand, in the order they go in the creative tab. */
    public static final List<DeferredItem<BlockItem>> ITEMS = List.of(TANK_ITEM, STAND_ITEM);

    /** Where a sprinkler drinks from: below first, then the sides. */
    private static final Direction[] SPRINKLER_SIDES = {Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

    private WaterTowers() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(WaterTowers::registerCapabilities);
    }

    /** Pipes, sprinklers, buckets and other mods' machines see the whole tower as one tank of water. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, TANK_BLOCK_ENTITY.get(), (tank, side) -> tank.fluidHandler());
    }

    /**
     * How many blocks further than usual the sprinkler at {@code sprinkler} sprays: {@code waterTowerPressureRadius} if it
     * can drink from a Water Tower with water in it whose bottom stands at least {@code waterTowerPressureHeight} blocks
     * above it (beside or under it, or at the far end of the pipes it drinks from), otherwise 0. Water falling from high up
     * comes out of the nozzle harder.
     */
    public static int pressureBonus(Level level, BlockPos sprinkler) {
        int bonus = Config.WATER_TOWER_PRESSURE_RADIUS.get();
        if (bonus <= 0) {
            return 0;
        }
        int height = sprinkler.getY() + Config.WATER_TOWER_PRESSURE_HEIGHT.get();
        for (Direction side : SPRINKLER_SIDES) {
            BlockPos next = sprinkler.relative(side);
            BlockState state = level.getBlockState(next);
            if (state.getBlock() instanceof WaterTowerTankBlock) {
                if (givesPressure(WaterTower.at(level, next), height)) {
                    return bonus;
                }
            } else if (state.getBlock() instanceof IrrigationPipeBlock && IrrigationPipeBlock.isConnected(state, side.getOpposite())) {
                for (IrrigationNetwork.Found found : IrrigationNetwork.findTanksAt(level, next, Config.IRRIGATION_PIPE_LENGTH.get())) {
                    if (level.getBlockState(found.pos()).getBlock() instanceof WaterTowerTankBlock
                            && givesPressure(WaterTower.at(level, found.pos()), height)) {
                        return bonus;
                    }
                }
            }
        }
        return 0;
    }

    /** Whether {@code tower} has water and stands with its bottom at {@code height} or above. */
    private static boolean givesPressure(WaterTower tower, int height) {
        return tower.bottomY() >= height && tower.water() > 0;
    }
}
