package io.github.reiko45.reikosfarming.tractor;

import com.reiko.cars.car.CarEntity;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.compost.CompostTea;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizers;
import io.github.reiko45.reikosfarming.tags.ModTags;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidActionResult;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.joml.Vector3f;

/**
 * A Sprayer Boom on a Farm Tractor: a tank on a frame with a long boom of nozzles behind it. Lowered, it unfolds the boom
 * and sprays the field it passes over, nine rows at a time (thirteen with wings), with what's in its tank (see
 * {@link SprayMix}):
 *
 * <ul>
 *   <li><b>Water</b> wets the farmland, and gives the crops on it a chance to grow a tick, like a watering can.</li>
 *   <li><b>Compost Tea</b> works Growth Fertilizer into the farmland that hasn't any, like a sprinkler spraying tea.</li>
 *   <li><b>Crop Spray</b> cures blight and pests, and keeps the crops safe from them for a day, like the hand Sprayer.</li>
 *   <li><b>Growth, Quality or Yield Fertilizer</b>, mixed in, works that fertilizer into the farmland.</li>
 * </ul>
 *
 * <p>Its tank holds {@value #CAPACITY_BUCKETS} buckets of one of them at a time. Pour water or Compost Tea in by the bucket,
 * and Crop Spray or fertilizer by the bottle or bag (right-click it with them); or park it beside a Water Tower, a Rain
 * Collector, a Compost Tea Brewer, an Irrigation Pipe or a pond, and it fills itself with water or tea. When it runs dry it
 * refills with more of the same from the tractor's toolbox and the Farm Trailer behind it. An empty bucket takes water or
 * tea back out, or flushes another mix away.
 */
public class SprayerBoomEntity extends AttachmentEntity {
    /** What the tank holds, in mB. */
    public static final int CAPACITY = 8000;
    public static final int CAPACITY_BUCKETS = CAPACITY / 1000;
    /** Half the width of the strip it sprays: nine blocks wide. */
    public static final double BOOM_HALF_WIDTH = 4.0;
    /** With wings: thirteen blocks wide. */
    public static final double WINGED_BOOM_HALF_WIDTH = 6.0;
    /** How far behind its middle the nozzles are, and how high, in blocks. */
    public static final double BOOM_BACK = 13.0 / 16.0;
    public static final double BOOM_HEIGHT = 19.0 / 16.0;
    /** Ticks it must stand still before it fills itself from a tank beside it, and then between drinks. */
    public static final int FILL_EVERY = 20;
    /** What it draws from a tank beside it each time, in mB: a bucket a second. */
    public static final int FILL_RATE = 1000;
    /** How far round it looks for a tank to fill from, in blocks: anything touching the tank and frame. */
    private static final int FILL_REACH = 2;
    /**
     * Ticks before it sprays the same block again: a block stays under the boom for several ticks as it drives over, but
     * gets one spraying a pass.
     */
    private static final int RESPRAY_TICKS = 40;

    private static final EntityDataAccessor<Byte> DATA_MIX = SynchedEntityData.defineId(SprayerBoomEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> DATA_AMOUNT = SynchedEntityData.defineId(SprayerBoomEntity.class, EntityDataSerializers.INT);

    /** What's in the tank: kept after it runs dry, so it knows what to refill with; null after a flush. */
    @Nullable
    private SprayMix mix;
    private int amount;
    private final Tank tank = new Tank();

    /** Set once the driver's been told the tank's empty, so it isn't said every tick. */
    private boolean saidEmpty;
    /** Where it stood last tick and for how long, on the server: once it's parked, it fills from tanks beside it. */
    @Nullable
    private Vec3 parkedAt;
    private int parkedTicks;
    /** True while it's been filling itself, so the driver hears when it's full. */
    private boolean filling;
    /** When it last sprayed each block lately (game time), on the server. */
    private final Long2LongOpenHashMap sprayedAt = new Long2LongOpenHashMap();

    public SprayerBoomEntity(EntityType<? extends SprayerBoomEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public Item item() {
        return SprayerBooms.ITEM.get();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_MIX, (byte) -1);
        builder.define(DATA_AMOUNT, 0);
    }

    // --- The tank

    /** What's in the tank, on either side, or null if nothing ever was (or it was flushed). */
    @Nullable
    public SprayMix mix() {
        if (level().isClientSide) {
            byte id = entityData.get(DATA_MIX);
            return id < 0 || id >= SprayMix.values().length ? null : SprayMix.values()[id];
        }
        return mix;
    }

    /** How much is in the tank, in mB, on either side. */
    public int amount() {
        return level().isClientSide ? entityData.get(DATA_AMOUNT) : amount;
    }

    /** How full the tank is, 0 to 1, for its gauge. */
    public float fillLevel() {
        return Math.min(1.0F, amount() / (float) CAPACITY);
    }

    /** Puts {@code amount} mB of {@code mix} in the tank, in place of what was there. */
    public void setTank(@Nullable SprayMix mix, int amount) {
        this.mix = mix;
        this.amount = mix == null ? 0 : Math.max(0, Math.min(CAPACITY, amount));
        entityData.set(DATA_MIX, (byte) (mix == null ? -1 : mix.ordinal()));
        entityData.set(DATA_AMOUNT, this.amount);
    }

    /** Whether {@code poured} can go in: the tank's empty, or has the same in it. */
    public boolean accepts(SprayMix poured) {
        return amount <= 0 || mix == poured;
    }

    /** The tank as a fluid handler: buckets, pumps and other mods' pipes can pour water or Compost Tea in and take it out. */
    public IFluidHandler fluidHandler() {
        return tank;
    }

    /** "Tank: 3.5 of 8 buckets of Compost Tea". */
    public static MutableComponent tankLine(@Nullable SprayMix mix, int amount) {
        if (mix == null || amount <= 0) {
            return Component.translatable("attachment.reikosfarming.sprayer_boom.tank_empty");
        }
        return Component.translatable("attachment.reikosfarming.sprayer_boom.tank", buckets(amount), CAPACITY_BUCKETS, mix.displayName());
    }

    public MutableComponent tankLine() {
        return tankLine(mix(), amount());
    }

    /** {@code mb} as buckets, to one decimal place, rounded down so a full tank is never shown before it is. */
    public static String buckets(int mb) {
        return String.format(Locale.ROOT, "%.1f", Math.floor(mb / 100.0) / 10.0);
    }

    // --- As an attachment

    /** Nine rows, or thirteen with wings. */
    @Override
    public double halfWidth() {
        return hasWings() ? WINGED_BOOM_HALF_WIDTH : BOOM_HALF_WIDTH;
    }

    @Override
    protected SoundEvent workSound() {
        return SoundEvents.POINTED_DRIPSTONE_DRIP_WATER;
    }

    @Override
    protected Component loweredMessage() {
        if (amount <= 0 || mix == null) {
            return Component.translatable("attachment.reikosfarming.sprayer_boom.lowered_empty");
        }
        return Component.translatable("attachment.reikosfarming.sprayer_boom.lowered", mix.displayName(), tankLine());
    }

    /** Raising it says what's left in the tank too. */
    @Override
    public void toggle(Player player) {
        super.toggle(player);
        if (!isLowered()) {
            player.displayClientMessage(Component.translatable("attachment.reikosfarming.sprayer_boom.raised", tankLine()), true);
        }
    }

    /** Just behind the boom. */
    @Override
    public double rearHitch() {
        return 16.0 / 16.0;
    }

    @Override
    public void loadFromItem(ItemStack stack) {
        super.loadFromItem(stack);
        SprayTank kept = stack.get(SprayerBooms.SPRAY_TANK.get());
        if (kept != null) {
            setTank(kept.mix(), kept.amount());
        }
    }

    @Override
    public ItemStack toItem() {
        ItemStack stack = super.toItem();
        if (mix != null && amount > 0) {
            stack.set(SprayerBooms.SPRAY_TANK.get(), new SprayTank(mix, amount));
        }
        return stack;
    }

    /** The long boom is drawn well outside its hitbox: keep drawing it while any of it is in sight. */
    @Override
    public AABB getBoundingBoxForCulling() {
        double reach = halfWidth() + 1.0;
        return getBoundingBox().inflate(reach, 0.0, reach).expandTowards(0.0, 3.5, 0.0);
    }

    // --- Spraying

    @Override
    protected boolean canWork(Player driver) {
        if (mix != null && (amount >= mix.perBlock() || refill())) {
            saidEmpty = false;
            return true;
        }
        if (!saidEmpty) {
            driver.displayClientMessage(Component.translatable("attachment.reikosfarming.sprayer_boom.empty"), true);
            saidEmpty = true;
        }
        return false;
    }

    /** Sprays the block of field at {@code ground} (and the crop on it) with what's in the tank, if it needs it. */
    @Override
    protected boolean work(ServerLevel level, BlockPos ground, Player driver) {
        if (mix == null) {
            return false;
        }
        long now = level.getGameTime();
        if (sprayedAt.containsKey(ground.asLong()) && now - sprayedAt.get(ground.asLong()) < RESPRAY_TICKS) {
            return false; // sprayed on this pass already
        }
        int cost = mix.perBlock();
        if (amount < cost && !refill()) {
            return false;
        }
        boolean sprayed = switch (mix) {
            case WATER -> water(level, ground, driver);
            case COMPOST_TEA -> feed(level, ground, driver);
            case CROP_SPRAY -> protect(level, ground.above(), driver);
            default -> fertilize(level, ground, mix.fertilizer(), driver);
        };
        if (sprayed) {
            sprayedAt.put(ground.asLong(), now);
            if (!driver.hasInfiniteMaterials()) {
                setTank(mix, amount - cost);
            }
        }
        return sprayed;
    }

    /** Water: wets farmland, and gives the plant on it a chance of a growth tick. */
    private boolean water(ServerLevel level, BlockPos ground, Player driver) {
        BlockState soil = level.getBlockState(ground);
        BlockPos plantPos = ground.above();
        BlockState plant = level.getBlockState(plantPos);
        boolean farmland = soil.getBlock() instanceof FarmBlock;
        boolean waterable = plant.is(ModTags.Blocks.WATERABLE);
        if (!farmland && !waterable || !level.mayInteract(driver, ground)) {
            return false;
        }
        if (farmland && soil.getValue(FarmBlock.MOISTURE) < FarmBlock.MAX_MOISTURE) {
            level.setBlock(ground, soil.setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE), Block.UPDATE_CLIENTS);
        }
        if (waterable && plant.isRandomlyTicking() && random.nextDouble() < Config.WATERING_CAN_GROWTH_CHANCE.get()) {
            plant.randomTick(level, plantPos, random);
        }
        return true;
    }

    /** Compost Tea: works Growth Fertilizer into farmland that needs feeding. */
    private boolean feed(ServerLevel level, BlockPos ground, Player driver) {
        if (!CompostTea.isHungry(level.getBlockState(ground)) || !mayChange(level, ground, driver)) {
            return false;
        }
        CompostTea.feed(level, ground);
        return true;
    }

    /** Crop Spray: cures a sick crop, or protects one whose protection has worn off. */
    private boolean protect(ServerLevel level, BlockPos crop, Player driver) {
        if (!CropDiseases.enabled() || !CropDiseases.canGetSick(level.getBlockState(crop))) {
            return false;
        }
        boolean sick = CropDiseases.getAffliction(level, crop) != null;
        if (!sick && CropDiseases.isProtected(level, crop) || !level.mayInteract(driver, crop)) {
            return false;
        }
        CropDiseases.cureAndProtect(level, crop, Config.CROP_SPRAY_PROTECTION.get());
        if (sick) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, crop.getX() + 0.5, crop.getY() + 0.5, crop.getZ() + 0.5, 3, 0.25, 0.25, 0.25, 0.0);
        }
        return true;
    }

    /** A fertilizer mix: works the fertilizer into farmland that hasn't got it all already. */
    private boolean fertilize(ServerLevel level, BlockPos ground, @Nullable FertilizerType type, Player driver) {
        BlockState soil = level.getBlockState(ground);
        if (type == null || !SoilFertilizers.canFertilize(soil) || SoilFertilizers.isFullyFertilized(soil, type)
                || !mayChange(level, ground, driver)) {
            return false;
        }
        return SoilFertilizers.fertilizeSoil(level, ground, type, true, 2);
    }

    // --- Refilling while it works, from the tractor's toolbox and the trailer

    /**
     * Tops the tank up with more of what it had, from the tractor's toolbox, then the Farm Trailer behind it: a bottle of
     * Crop Spray or bags of fertilizer, or a bucket of water or tea (the empty bucket goes back). Returns whether it found
     * any.
     */
    private boolean refill() {
        if (mix == null) {
            return false;
        }
        List<SimpleContainer> stores = new ArrayList<>(2);
        if (toolbox() != null) {
            stores.add(toolbox().storage());
        }
        if (trailer() != null) {
            stores.add(trailer().bed());
        }
        for (SimpleContainer store : stores) {
            if (refillFrom(store)) {
                return true;
            }
        }
        return false;
    }

    private boolean refillFrom(SimpleContainer store) {
        for (int slot = 0; slot < store.getContainerSize(); slot++) {
            ItemStack stack = store.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (mix.fluid() == null) {
                if (SprayMix.ofItem(stack) != mix) {
                    continue;
                }
                int count = Math.min(stack.getCount(), (CAPACITY - amount) / SprayMix.PER_ITEM);
                if (count <= 0) {
                    return false;
                }
                setTank(mix, amount + count * SprayMix.PER_ITEM);
                ItemStack empties = emptiesOf(stack, count);
                stack.shrink(count);
                giveBack(store, slot, empties);
                store.setChanged();
                return true;
            }
            Optional<FluidStack> held = FluidUtil.getFluidContained(stack);
            if (held.isEmpty() || SprayMix.ofFluid(held.get()) != mix) {
                continue;
            }
            FluidActionResult poured = FluidUtil.tryEmptyContainer(stack.copyWithCount(1), tank, Integer.MAX_VALUE, null, true);
            if (!poured.isSuccess()) {
                return false; // not enough room for a whole bucket yet
            }
            stack.shrink(1);
            giveBack(store, slot, poured.getResult());
            store.setChanged();
            return true;
        }
        return false;
    }

    /** What's left of {@code count} of {@code stack} once poured in: glass bottles for Crop Spray, nothing for fertilizer. */
    private static ItemStack emptiesOf(ItemStack stack, int count) {
        ItemStack remainder = stack.getCraftingRemainingItem();
        if (!remainder.isEmpty()) {
            return remainder.copyWithCount(count);
        }
        return SprayMix.ofItem(stack) == SprayMix.CROP_SPRAY ? new ItemStack(Items.GLASS_BOTTLE, count) : ItemStack.EMPTY;
    }

    /** Puts {@code empties} back in {@code store}, in {@code slot} if that's emptied, or wherever they fit; drops the rest. */
    private void giveBack(SimpleContainer store, int slot, ItemStack empties) {
        if (empties.isEmpty()) {
            return;
        }
        if (store.getItem(slot).isEmpty()) {
            store.setItem(slot, empties);
            return;
        }
        ItemStack left = store.addItem(empties);
        if (!left.isEmpty()) {
            spawnAtLocation(left);
        }
    }

    // --- Filling by hand

    /**
     * Right-clicked with something for the tank: water or Compost Tea by the bucket, Crop Spray by the bottle, fertilizer by
     * the bag (as many as fit). An empty bucket takes water or tea back out, or flushes anything else away. Anything else
     * lowers or raises it.
     */
    @Override
    protected boolean useWith(Player player, InteractionHand hand, ItemStack held) {
        if (held.isEmpty()) {
            return false;
        }
        SprayMix loaded = SprayMix.ofItem(held);
        if (loaded != null) {
            loadItems(player, held, loaded);
            return true;
        }
        Optional<FluidStack> fluid = FluidUtil.getFluidContained(held);
        if (fluid.isPresent() && !fluid.get().isEmpty()) {
            pour(player, hand, held, fluid.get());
            return true;
        }
        if (FluidUtil.getFluidHandler(held).isPresent()) {
            drainInto(player, hand, held);
            return true;
        }
        return false;
    }

    /** Pours the water or tea in {@code held} into the tank. */
    private void pour(Player player, InteractionHand hand, ItemStack held, FluidStack fluid) {
        SprayMix poured = SprayMix.ofFluid(fluid);
        if (poured == null) {
            player.displayClientMessage(Component.translatable("attachment.reikosfarming.sprayer_boom.wrong", fluid.getHoverName()), true);
            return;
        }
        if (!accepts(poured)) {
            player.displayClientMessage(Component.translatable("attachment.reikosfarming.sprayer_boom.other_mix", mix.displayName()), true);
            return;
        }
        FluidActionResult result = FluidUtil.tryEmptyContainer(held, tank, Integer.MAX_VALUE, player, true);
        if (result.isSuccess()) {
            player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, result.getResult()));
            player.displayClientMessage(tankLine(), true);
        } else {
            player.displayClientMessage(Component.translatable("attachment.reikosfarming.sprayer_boom.full"), true);
        }
    }

    /** Mixes as many of {@code held} (Crop Spray or a fertilizer) into the tank as there's room for. */
    private void loadItems(Player player, ItemStack held, SprayMix loaded) {
        if (!accepts(loaded)) {
            player.displayClientMessage(Component.translatable("attachment.reikosfarming.sprayer_boom.other_mix", mix.displayName()), true);
            return;
        }
        int count = Math.min(held.getCount(), (CAPACITY - Math.max(0, amount)) / SprayMix.PER_ITEM);
        if (count <= 0) {
            player.displayClientMessage(Component.translatable("attachment.reikosfarming.sprayer_boom.full"), true);
            return;
        }
        setTank(loaded, (mix == loaded ? amount : 0) + count * SprayMix.PER_ITEM);
        if (!player.hasInfiniteMaterials()) {
            ItemStack empties = emptiesOf(held, count);
            held.shrink(count);
            if (!empties.isEmpty() && !player.getInventory().add(empties)) {
                player.drop(empties, false);
            }
        }
        playSound(loaded == SprayMix.CROP_SPRAY ? SoundEvents.BOTTLE_EMPTY : SoundEvents.COMPOSTER_FILL, 1.0F, 1.0F);
        player.displayClientMessage(tankLine(), true);
    }

    /** An empty bucket: takes water or tea back out, or flushes any other mix away. */
    private void drainInto(Player player, InteractionHand hand, ItemStack held) {
        if (mix == null || amount <= 0) {
            player.displayClientMessage(Component.translatable("attachment.reikosfarming.sprayer_boom.tank_empty"), true);
            return;
        }
        if (mix.fluid() == null) {
            Component flushed = mix.displayName();
            setTank(null, 0);
            playSound(SoundEvents.BUCKET_EMPTY, 1.0F, 0.8F);
            player.displayClientMessage(Component.translatable("attachment.reikosfarming.sprayer_boom.flushed", flushed), true);
            return;
        }
        FluidActionResult result = FluidUtil.tryFillContainer(held, tank, Integer.MAX_VALUE, player, true);
        if (result.isSuccess()) {
            player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, result.getResult()));
        }
        player.displayClientMessage(tankLine(), true);
    }

    // --- Filling itself once parked

    @Override
    protected void serverTick(CarEntity tractor) {
        super.serverTick(tractor);
        if (!sprayedAt.isEmpty() && tickCount % RESPRAY_TICKS == 0) {
            long time = level().getGameTime();
            sprayedAt.long2LongEntrySet().removeIf(entry -> time - entry.getLongValue() >= RESPRAY_TICKS);
        }
        Vec3 now = position();
        if (parkedAt == null || now.distanceToSqr(parkedAt) > 1.0E-4) {
            parkedAt = now;
            parkedTicks = 0;
            filling = false;
            return;
        }
        if (++parkedTicks % FILL_EVERY == 0) {
            fillFromTanks(tractor);
        }
    }

    /**
     * Draws a bucket of water or Compost Tea from a tank beside it (a Water Tower, a Rain Collector, a Compost Tea Brewer, an
     * Irrigation Pipe, any other mod's tank) or from water it stands beside, if it has room and holds the same or nothing.
     */
    private void fillFromTanks(CarEntity tractor) {
        Player driver = tractor.getControllingPassenger() instanceof Player player ? player : null;
        if (amount >= CAPACITY) {
            if (filling && driver != null) {
                driver.displayClientMessage(Component.translatable("attachment.reikosfarming.sprayer_boom.filled", tankLine()), true);
            }
            filling = false;
            return;
        }
        List<Fluid> wanted = new ArrayList<>(2);
        if (amount > 0 && mix != null) {
            if (mix.fluid() == null) {
                return; // a fertilizer or Crop Spray mix: water would only thin it
            }
            wanted.add(mix.fluid());
        } else {
            wanted.add(Fluids.WATER);
            wanted.add(CompostTea.SOURCE.get());
        }
        int room = CAPACITY - amount;
        Level level = level();
        BlockPos center = blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-FILL_REACH, -1, -FILL_REACH), center.offset(FILL_REACH, 1, FILL_REACH))) {
            if (!level.isLoaded(pos)) {
                continue;
            }
            int drawn = drawFrom(level, pos.immutable(), wanted, Math.min(FILL_RATE, room));
            if (drawn > 0) {
                filling = true;
                playSound(SoundEvents.BUCKET_FILL, 0.6F, 1.0F);
                if (driver != null) {
                    driver.displayClientMessage(Component.translatable("attachment.reikosfarming.sprayer_boom.filling", tankLine()), true);
                }
                return;
            }
        }
    }

    /** Draws up to {@code most} mB of the first of {@code wanted} that the block at {@code pos} has into the tank. */
    private int drawFrom(Level level, BlockPos pos, List<Fluid> wanted, int most) {
        FluidState water = level.getFluidState(pos);
        if (water.isSource() && water.is(Fluids.WATER) && wanted.contains(Fluids.WATER)) {
            // A pond or a stream: there's always more where that came from.
            return tank.fill(new FluidStack(Fluids.WATER, most), IFluidHandler.FluidAction.EXECUTE);
        }
        IFluidHandler source = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, null);
        if (source == null) {
            return 0;
        }
        for (Fluid fluid : wanted) {
            FluidStack offered = source.drain(new FluidStack(fluid, most), IFluidHandler.FluidAction.SIMULATE);
            if (offered.isEmpty()) {
                continue;
            }
            int fits = tank.fill(offered, IFluidHandler.FluidAction.SIMULATE);
            if (fits <= 0) {
                continue;
            }
            FluidStack taken = source.drain(new FluidStack(fluid, fits), IFluidHandler.FluidAction.EXECUTE);
            return tank.fill(taken, IFluidHandler.FluidAction.EXECUTE);
        }
        return 0;
    }

    // --- The spray, on the client

    @Override
    protected void clientTick(@Nullable CarEntity tractor, Vec3 before) {
        super.clientTick(tractor, before);
        SprayMix shown = mix();
        if (tractor == null || shown == null || amount() <= 0 || !isLowered() || lift(1.0F) > 0.05F) {
            return;
        }
        Vec3 forward = Vec3.directionFromRotation(0.0F, getYRot());
        double moved = (getX() - before.x) * forward.x + (getZ() - before.z) * forward.z;
        if (moved < MIN_MOVE * 0.5 || moved > MAX_MOVE) {
            return;
        }
        Vec3 side = new Vec3(forward.z, 0.0, -forward.x);
        Vec3 boom = position().add(forward.scale(-BOOM_BACK));
        int rgb = shown.color();
        ParticleOptions mist = new DustParticleOptions(new Vector3f((rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F,
                (rgb & 0xFF) / 255.0F), 0.7F);
        double half = halfWidth();
        for (double s = -half; s <= half + 1.0E-6; s += 0.5) {
            if (random.nextFloat() > 0.45F) {
                continue;
            }
            double x = boom.x + side.x * s + (random.nextDouble() - 0.5) * 0.3;
            double z = boom.z + side.z * s + (random.nextDouble() - 0.5) * 0.3;
            double y = getY() + BOOM_HEIGHT - 0.15 - random.nextDouble() * 0.9;
            ParticleOptions particle = shown == SprayMix.WATER ? (random.nextBoolean() ? ParticleTypes.FALLING_WATER : ParticleTypes.SPLASH) : mist;
            level().addParticle(particle, x, y, z, 0.0, -0.05, 0.0);
        }
    }

    // --- Saving

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        SprayMix saved = null;
        for (SprayMix each : SprayMix.values()) {
            if (each.getSerializedName().equals(tag.getString("Mix"))) {
                saved = each;
            }
        }
        setTank(saved, tag.getInt("Tank"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (mix != null) {
            tag.putString("Mix", mix.getSerializedName());
            tag.putInt("Tank", amount);
        }
    }

    /**
     * The tank as a fluid handler. It holds water or Compost Tea as a fluid; the mixes made from Crop Spray and fertilizer
     * aren't fluids anything else knows, so it never hands them out.
     */
    private final class Tank implements IFluidHandler {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int index) {
            SprayMix held = mix();
            int inside = amount();
            return index != 0 || held == null || held.fluid() == null || inside <= 0 ? FluidStack.EMPTY : new FluidStack(held.fluid(), inside);
        }

        @Override
        public int getTankCapacity(int index) {
            return index == 0 ? CAPACITY : 0;
        }

        @Override
        public boolean isFluidValid(int index, FluidStack stack) {
            return index == 0 && SprayMix.ofFluid(stack) != null;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            SprayMix poured = resource.isEmpty() ? null : SprayMix.ofFluid(resource);
            if (poured == null || !accepts(poured) || level().isClientSide || isRemoved()) {
                return 0;
            }
            int inside = mix == poured ? amount : 0;
            int filled = Math.min(resource.getAmount(), CAPACITY - inside);
            if (filled > 0 && action.execute()) {
                setTank(poured, inside + filled);
            }
            return Math.max(0, filled);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || mix == null || mix.fluid() == null || !resource.is(mix.fluid())) {
                return FluidStack.EMPTY;
            }
            return drain(resource.getAmount(), action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            if (maxDrain <= 0 || mix == null || mix.fluid() == null || amount <= 0 || level().isClientSide || isRemoved()) {
                return FluidStack.EMPTY;
            }
            int drained = Math.min(maxDrain, amount);
            Fluid fluid = mix.fluid();
            if (action.execute()) {
                setTank(mix, amount - drained);
            }
            return new FluidStack(fluid, drained);
        }
    }
}
