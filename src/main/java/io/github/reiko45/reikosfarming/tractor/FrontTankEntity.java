package io.github.reiko45.reikosfarming.tractor;

import com.reiko.cars.car.CarEntity;
import com.reiko.cars.car.CarFuel;
import com.reiko.cars.car.CarType;
import com.reiko.cars.car.FuelType;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidActionResult;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * A Front Tank on a Farm Tractor: a tank on a frame bolted to the front of the tractor that carries
 * {@value #CAPACITY_BUCKETS} more buckets of diesel. Whenever the tractor's own tank has room for a tenth of a tank or
 * more, it tops it up, so the tractor can work a field far bigger than one tank would.
 *
 * <p>Fill it by pouring buckets (or any tank item) of the tractor's fuel into it, or into the tractor once the
 * tractor's own tank is full. Like the car mod's tanks it holds energy, in MJ, rather than a fluid, and it can't be
 * drained. It keeps its fuel when it comes off.
 */
public class FrontTankEntity extends TractorPartEntity {
    /** How much it holds, in buckets of the tractor's fuel. */
    public static final int CAPACITY_BUCKETS = 8;
    /** The share of the tractor's own tank that must be empty before it tops it up. */
    public static final double TOP_UP_AT = 0.1;
    /** How often it checks the tractor's tank, in ticks. */
    public static final int TOP_UP_EVERY = 20;
    /** How far ahead of the tractor's middle it sits, in blocks: just in front of its nose. */
    private static final double AHEAD = 38.0 / 16.0;

    private static final EntityDataAccessor<Float> DATA_LEVEL = SynchedEntityData.defineId(FrontTankEntity.class, EntityDataSerializers.FLOAT);

    /** MJ in the tank. */
    private double fuel;
    private final Fluids fluids = new Fluids();

    public FrontTankEntity(EntityType<? extends FrontTankEntity> type, Level level) {
        super(type, level);
    }

    /** What a full tank holds, in MJ: {@value #CAPACITY_BUCKETS} buckets of a Farm Tractor's fuel. */
    public static double capacity() {
        return CAPACITY_BUCKETS * fuelType().bucketEnergy;
    }

    /** The fuel it takes: the Farm Tractor's. */
    public static FuelType fuelType() {
        return CarType.FARM_TRACTOR.fuel();
    }

    /** {@code mj} as buckets of the tractor's fuel, to one decimal place, for messages. */
    public static String buckets(double mj) {
        return String.format(Locale.ROOT, "%.1f", Math.floor(mj / fuelType().bucketEnergy * 10.0 + 1.0E-6) / 10.0);
    }

    @Override
    public Item item() {
        return TractorUpgrades.FRONT_TANK.get();
    }

    @Override
    public Vec3 placeOn(Vec3 tractorPos, float yaw, CarType type) {
        return offsetFrom(tractorPos, yaw, new Vec3(0.0, 0.0, AHEAD));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_LEVEL, 0.0F);
    }

    /** MJ in the tank (on the server). */
    public double fuel() {
        return fuel;
    }

    public void setFuel(double mj) {
        fuel = Mth.clamp(mj, 0.0, capacity());
        entityData.set(DATA_LEVEL, (float) (fuel / capacity()));
    }

    /** MJ of free space in the tank. */
    public double room() {
        return Math.max(0.0, capacity() - fuel);
    }

    /** How full it is, 0 to 1, on either side: for its gauge. */
    public float fillLevel() {
        return entityData.get(DATA_LEVEL);
    }

    /** The tank as a fluid handler, so buckets and other mods' tanks and pipes can fill it. */
    public IFluidHandler fluidHandler() {
        return fluids;
    }

    @Override
    public void loadFromItem(ItemStack stack) {
        setFuel(stack.getOrDefault(TractorUpgrades.TANK_FUEL.get(), 0.0));
    }

    @Override
    public ItemStack toItem() {
        ItemStack stack = super.toItem();
        if (fuel > 0.0) {
            stack.set(TractorUpgrades.TANK_FUEL.get(), fuel);
        }
        return stack;
    }

    /** Every second, tops the tractor's own tank up from this one once it has room for a tenth of a tank. */
    @Override
    protected void serverTick(CarEntity tractor) {
        if (tickCount % TOP_UP_EVERY == 0) {
            topUp(tractor);
        }
    }

    /** Fills {@code tractor}'s tank from this one, if it has room for a tenth of a tank or more (or is empty). */
    public void topUp(CarEntity tractor) {
        double room = tractor.fuelRoom();
        if (fuel <= 0.0 || room <= 0.0 || room < tractor.tankCapacity() * TOP_UP_AT && tractor.hasFuel()) {
            return;
        }
        setFuel(fuel - tractor.addFuel(Math.min(fuel, room)));
    }

    /** Pours the fuel in {@code player}'s hand into the tank, if it's the tractor's kind and there's room for it. */
    public boolean pourFrom(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        FluidActionResult result = FluidUtil.tryEmptyContainer(held, fluids, Integer.MAX_VALUE, player, true);
        if (result.isSuccess()) {
            player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, result.getResult()));
            player.displayClientMessage(levelMessage(), true);
            return true;
        }
        player.displayClientMessage(Component.translatable(room() <= 0.0 ? "upgrade.reikosfarming.front_tank.full"
                : "upgrade.reikosfarming.front_tank.no_room"), true);
        return false;
    }

    /** "Front Tank: 3.5 of 8 buckets of diesel". */
    public Component levelMessage() {
        return Component.translatable("upgrade.reikosfarming.front_tank.level", buckets(fuel), CAPACITY_BUCKETS, fuelType().displayName());
    }

    /** Whether {@code stack} holds a fuel, of any kind: those are poured in (or refused), anything else just shows the gauge. */
    static Optional<FluidStack> fuelIn(ItemStack stack) {
        return FluidUtil.getFluidContained(stack).filter(CarFuel::isFuel);
    }

    /** Anyone may fill it or read its gauge, as with the tractor's own tank; taking it off needs the tractor's key. */
    @Override
    protected boolean openToAll(Player player, InteractionHand hand) {
        return !player.isSecondaryUseActive();
    }

    @Override
    protected Component takenOffMessage(Component name) {
        return Component.translatable("upgrade.reikosfarming.removed", name);
    }

    /** Right-click with fuel to pour it in; with anything else, to read the gauge. */
    @Override
    protected void use(Player player, InteractionHand hand) {
        Optional<FluidStack> poured = fuelIn(player.getItemInHand(hand));
        if (poured.isEmpty()) {
            player.displayClientMessage(levelMessage(), true);
        } else if (!CarFuel.runs(CarType.FARM_TRACTOR, poured.get())) {
            player.displayClientMessage(Component.translatable("upgrade.reikosfarming.front_tank.wrong_fuel", fuelType().displayName(),
                    FuelType.of(poured.get()).displayName()), true);
        } else {
            pourFrom(player, hand);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setFuel(tag.getDouble("Fuel"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putDouble("Fuel", fuel);
    }

    /**
     * The tank as a fluid handler. It takes only the tractor's fuel, turns it into energy on the way in, and can't be
     * drained, like the car mod's own tanks.
     */
    private final class Fluids implements IFluidHandler {
        @Override
        public int getTanks() {
            return 1;
        }

        /** The tank holds energy rather than a fluid, so it never reports one. */
        @Override
        public FluidStack getFluidInTank(int tank) {
            return FluidStack.EMPTY;
        }

        @Override
        public int getTankCapacity(int tank) {
            return CAPACITY_BUCKETS * 1000;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return CarFuel.runs(CarType.FARM_TRACTOR, stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (!CarFuel.runs(CarType.FARM_TRACTOR, resource) || level().isClientSide || isRemoved()) {
                return 0;
            }
            int amount = Math.min(resource.getAmount(), CarFuel.millibucketsThatFit(resource, room()));
            if (amount > 0 && action.execute()) {
                setFuel(fuel + CarFuel.energyOf(resource, amount));
            }
            return Math.max(0, amount);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
    }
}
