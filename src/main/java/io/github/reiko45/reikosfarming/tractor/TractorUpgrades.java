package io.github.reiko45.reikosfarming.tractor;

import com.mojang.serialization.Codec;
import com.reiko.cars.car.CarEntity;
import com.reiko.cars.car.CarFuel;
import com.reiko.cars.car.CarType;
import com.reiko.cars.config.CarsConfig;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Upgrades for the Farm Tractor from Reiko's Car Mod: the {@link FrontTankEntity Front Tank}, which carries more diesel,
 * the {@link ToolboxEntity Tractor Toolbox}, which carries anything, the {@link WingKitItem Wing Kit}, which makes the
 * plow, seeder or harvester work five rows wide, the {@link WorkLightsEntity Work Lights}, which light the field around
 * it at night, and the {@link CabEntity Tractor Cab}, which keeps its driver dry. A tractor takes one of each upgrade,
 * whatever's on its tow ball. The {@link FrontLoaderEntity Front Loader} (see {@link FrontLoaders}) and the
 * {@link SnowPlowEntity Snow Plow} (see {@link SnowPlows}) are fitted the same way, one or the other on the tractor's nose.
 */
public final class TractorUpgrades {
    public static final DeferredItem<TractorUpgradeItem> FRONT_TANK = ModRegistries.ITEMS.register("front_tank",
            () -> new TractorUpgradeItem(new Item.Properties().stacksTo(1), TractorUpgrades.FRONT_TANK_ENTITY));
    public static final DeferredItem<TractorUpgradeItem> TOOLBOX = ModRegistries.ITEMS.register("tractor_toolbox",
            () -> new TractorUpgradeItem(new Item.Properties().stacksTo(1), TractorUpgrades.TOOLBOX_ENTITY));
    public static final DeferredItem<WingKitItem> WING_KIT = ModRegistries.ITEMS.register("wing_kit",
            () -> new WingKitItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<TractorUpgradeItem> WORK_LIGHTS = ModRegistries.ITEMS.register("work_lights",
            () -> new TractorUpgradeItem(new Item.Properties().stacksTo(1), TractorUpgrades.WORK_LIGHTS_ENTITY));
    public static final DeferredItem<TractorUpgradeItem> CAB = ModRegistries.ITEMS.register("tractor_cab",
            () -> new TractorUpgradeItem(new Item.Properties().stacksTo(1), TractorUpgrades.CAB_ENTITY));

    /** The upgrades' items, in creative tab order. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(FRONT_TANK, TOOLBOX, WING_KIT, WORK_LIGHTS, CAB);

    // Fitted upgrades. Their hitboxes sit outside the tractor's own, so either can still be clicked.
    public static final DeferredHolder<EntityType<?>, EntityType<FrontTankEntity>> FRONT_TANK_ENTITY =
            ModRegistries.ENTITY_TYPES.register("front_tank", () -> EntityType.Builder.<FrontTankEntity>of(FrontTankEntity::new, MobCategory.MISC)
                    .sized(0.9F, 1.05F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .setShouldReceiveVelocityUpdates(false)
                    .build("front_tank"));
    public static final DeferredHolder<EntityType<?>, EntityType<ToolboxEntity>> TOOLBOX_ENTITY =
            ModRegistries.ENTITY_TYPES.register("tractor_toolbox", () -> EntityType.Builder.<ToolboxEntity>of(ToolboxEntity::new, MobCategory.MISC)
                    .sized(0.8F, 0.6F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .setShouldReceiveVelocityUpdates(false)
                    .build("tractor_toolbox"));

    // On the roof: their hitboxes sit on top of it, so the tractor below can still be clicked to get in.
    public static final DeferredHolder<EntityType<?>, EntityType<WorkLightsEntity>> WORK_LIGHTS_ENTITY =
            ModRegistries.ENTITY_TYPES.register("work_lights", () -> EntityType.Builder.<WorkLightsEntity>of(WorkLightsEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.3F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .setShouldReceiveVelocityUpdates(false)
                    .build("work_lights"));
    public static final DeferredHolder<EntityType<?>, EntityType<CabEntity>> CAB_ENTITY =
            ModRegistries.ENTITY_TYPES.register("tractor_cab", () -> EntityType.Builder.<CabEntity>of(CabEntity::new, MobCategory.MISC)
                    .sized(0.8F, 0.25F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .setShouldReceiveVelocityUpdates(false)
                    .build("tractor_cab"));

    /** The light the Work Lights cast on the field: invisible, and moved along with the tractor. */
    public static final DeferredBlock<WorkLightBlock> WORK_LIGHT = ModRegistries.BLOCKS.register("work_light",
            () -> new WorkLightBlock(BlockBehaviour.Properties.of()
                    .replaceable()
                    .strength(-1.0F, 3600000.8F)
                    .noLootTable()
                    .noOcclusion()
                    .noCollission()
                    .pushReaction(PushReaction.DESTROY)
                    .lightLevel(state -> state.getValue(WorkLightBlock.LEVEL))));

    /** The fuel in a Front Tank that came off, in MJ. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Double>> TANK_FUEL =
            ModRegistries.DATA_COMPONENTS.registerComponentType("tank_fuel",
                    builder -> builder.persistent(Codec.doubleRange(0.0, Double.MAX_VALUE)).networkSynchronized(ByteBufCodecs.DOUBLE));
    /** On a plow, seeder or harvester: it has a Wing Kit bolted on. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> WINGS =
            ModRegistries.DATA_COMPONENTS.registerComponentType("wings",
                    builder -> builder.persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));

    private TractorUpgrades() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(TractorUpgrades::registerCapabilities);
    }

    /** Lets other mods' tanks, pipes and fluid tools fill a Front Tank, as with the car mod's own tanks. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerEntity(Capabilities.FluidHandler.ENTITY, FRONT_TANK_ENTITY.get(), (tank, context) -> tank.fluidHandler());
    }

    /**
     * Right-clicking a Farm Tractor: with an upgrade, fits it; with a Wing Kit, bolts it onto what's on the tow ball;
     * sneaking with an empty hand, opens its toolbox (as the car mod opens other vehicles' trunks); and with fuel when its
     * own tank is full, fills its front tank.
     */
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof CarEntity car)) {
            return;
        }
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        boolean server = !event.getLevel().isClientSide;
        boolean handled = false;
        if (stack.getItem() instanceof TractorUpgradeItem) {
            handled = true;
            if (server) {
                fit(car, player, stack);
            }
        } else if (!TractorPartEntity.isTractor(car)) {
            return;
        } else if (stack.getItem() instanceof WingKitItem) {
            handled = true;
            if (server) {
                fitWingsFromTractor(car, player, stack);
            }
        } else if (stack.isEmpty() && event.getHand() == InteractionHand.MAIN_HAND && player.isSecondaryUseActive()
                && TractorPartEntity.find(car, ToolboxEntity.class) instanceof ToolboxEntity toolbox) {
            handled = true;
            if (server) {
                if (car.canBeUsedBy(player)) {
                    toolbox.open(player);
                } else {
                    player.displayClientMessage(Component.translatable("attachment.reikosfarming.locked"), true);
                }
            }
        } else if (TractorPartEntity.find(car, FrontTankEntity.class) instanceof FrontTankEntity tank && overflowsTank(car, stack)) {
            handled = true;
            if (server) {
                tank.pourFrom(player, event.getHand());
            }
        }
        if (handled) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(!server));
        }
    }

    /**
     * Whether {@code stack} holds the tractor's fuel, more than its own tank has room for, so it goes into the front tank
     * instead. Only where the car mod lets players pour fuel into cars by the bucket.
     */
    private static boolean overflowsTank(CarEntity tractor, ItemStack stack) {
        Optional<FluidStack> fuel = FrontTankEntity.fuelIn(stack);
        return fuel.isPresent() && CarFuel.runs(CarType.FARM_TRACTOR, fuel.get()) && CarsConfig.get(CarsConfig.BUCKET_FUELING)
                && tractor.fuelRoom() < CarFuel.energyOf(fuel.get(), fuel.get().getAmount());
    }

    /** Fits the upgrade in {@code stack} to {@code car}, if it's a Farm Tractor without one of those yet. */
    public static boolean fit(CarEntity car, Player player, ItemStack stack) {
        if (!(stack.getItem() instanceof TractorUpgradeItem item)) {
            return false;
        }
        Component name = item.getName(stack);
        Level level = car.level();
        Component refusal = null;
        TractorPartEntity part = null;
        if (!TractorPartEntity.isTractor(car)) {
            refusal = Component.translatable("upgrade.reikosfarming.not_a_tractor", name);
        } else if (!car.canBeUsedBy(player)) {
            refusal = Component.translatable("attachment.reikosfarming.locked");
        } else {
            part = item.create(level);
            Class<? extends TractorPartEntity> rival = part.sharesPlaceWith();
            TractorPartEntity inTheWay = rival == null ? null : TractorPartEntity.find(car, rival);
            if (TractorPartEntity.find(car, part.getClass()) != null) {
                refusal = Component.translatable("upgrade.reikosfarming.already", name);
            } else if (inTheWay != null) {
                refusal = Component.translatable("upgrade.reikosfarming.in_the_way", inTheWay.getName(), name);
            }
        }
        if (refusal != null) {
            player.displayClientMessage(refusal, true);
            return false;
        }
        part.hitchTo(car);
        part.loadFromItem(stack);
        level.addFreshEntity(part);
        stack.consume(1, player);
        level.playSound(null, part.getX(), part.getY(), part.getZ(), SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.NEUTRAL, 1.0F, 0.8F);
        player.displayClientMessage(Component.translatable(item.getDescriptionId() + ".fitted", Component.keybind(FrontLoaders.KEY_NAME)), true);
        return true;
    }

    /** A Wing Kit used on the tractor goes on whatever's hitched to its tow ball. */
    private static void fitWingsFromTractor(CarEntity car, Player player, ItemStack kit) {
        AttachmentEntity attachment = AttachmentEntity.of(car);
        if (!car.canBeUsedBy(player)) {
            player.displayClientMessage(Component.translatable("attachment.reikosfarming.locked"), true);
        } else if (attachment == null) {
            player.displayClientMessage(Component.translatable("attachment.reikosfarming.wings.nothing"), true);
        } else {
            attachment.fitWings(player, kit);
        }
    }
}
