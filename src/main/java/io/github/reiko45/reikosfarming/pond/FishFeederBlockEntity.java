package io.github.reiko45.reikosfarming.pond;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.crayfish.CrayfishEntity;
import io.github.reiko45.reikosfarming.fishfarm.FarmFishEntity;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import io.github.reiko45.reikosfarming.swan.PondAlgae;
import io.github.reiko45.reikosfarming.warmfish.WarmWater;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * A Fish Feeder's food (up to four stacks of crops or seeds) and its timer. Every {@code fishBreedTime} ticks, while it has food, it
 * feeds the pond around it: if two fish of a kind live there and the pond has room, one crop is
 * used and a new fish of that kind hatches beside them. Kinds with the fewest fish go first, so a
 * pond with cod and salmon keeps both.
 *
 * <p>A pond holds one fish for every {@link #WATER_PER_FISH} water blocks in reach, up to
 * {@code fishPondMaxFish}, fry included. Carp and trout hatch as fry, which grow up on Fish Food: each time the feeder
 * feeds the pond, all the fry in it share one Fish Food (see {@link #feedFry}).
 *
 * <p>Catfish and tilapia only grow and breed in a warm pond (see {@link WarmWater}): in a cold one their fry don't eat and grown
 * ones don't breed, while the other fish go on as before. Tilapia hatch two fry at a time.
 *
 * <p>Feeding a pond feeds the algae in it too: each feeding may start a patch of Pond Algae on the water, and while algae covers
 * half the pond no more fish hatch, until swans or call ducks graze it off (see {@link PondAlgae}).
 */
public class FishFeederBlockEntity extends BlockEntity {
    /** How many stacks of food fit: four, of any crops or seeds. */
    public static final int SLOTS = 4;
    /** How much food fits in all, if it all stacks to 64. */
    public static final int CAPACITY = SLOTS * 64;
    /** Water blocks each fish needs. */
    public static final int WATER_PER_FISH = 4;
    /** How far below the feeder its pond reaches, so it can stand on the bank of a deep pond. */
    public static final int DEPTH = 4;

    private final ItemStackHandler stock = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isFishFood(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            foodChanged();
        }
    };
    /** Ticks until the next feeding; -1 until the first tick, when it is set from the config. */
    private int cooldown = -1;
    private final IItemHandler itemHandler = new FeederItemHandler();

    public FishFeederBlockEntity(BlockPos pos, BlockState state) {
        super(FishPonds.FISH_FEEDER_BLOCK_ENTITY.get(), pos, state);
    }

    /** Whether a feeder takes this item: crops, seeds and Animal Feed ({@link FishPonds#FISH_FOOD}). */
    public static boolean isFishFood(ItemStack stack) {
        return !stack.isEmpty() && stack.is(FishPonds.FISH_FOOD);
    }

    /** How much food is in the feeder, of every kind. */
    public int food() {
        int food = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            food += stock.getStackInSlot(slot).getCount();
        }
        return food;
    }

    /** The food in the feeder, slot by slot. Don't change the stacks. */
    public List<ItemStack> contents() {
        List<ItemStack> contents = new ArrayList<>();
        for (int slot = 0; slot < SLOTS; slot++) {
            contents.add(stock.getStackInSlot(slot));
        }
        return contents;
    }

    /** Puts as much of {@code stack} in as fits and returns what didn't. Doesn't change {@code stack}. */
    public ItemStack insert(ItemStack stack, boolean simulate) {
        return isFishFood(stack) ? ItemHandlerHelper.insertItemStacked(stock, stack.copy(), simulate) : stack;
    }

    /**
     * Takes one piece of food out for a breeding and returns it; empty if there is none. Crops and seeds go first, from the
     * last stack put in, so Fish Food is kept for the fry while there's anything else.
     */
    public ItemStack useFood() {
        for (int slot = SLOTS - 1; slot >= 0; slot--) {
            ItemStack stack = stock.getStackInSlot(slot);
            if (!stack.isEmpty() && !stack.is(FishFarming.FRY_FOOD)) {
                return stock.extractItem(slot, 1, false);
            }
        }
        return useFryFood();
    }

    /** How much of the food is Fish Food, which fry grow on. */
    public int fryFood() {
        int food = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack stack = stock.getStackInSlot(slot);
            if (stack.is(FishFarming.FRY_FOOD)) {
                food += stack.getCount();
            }
        }
        return food;
    }

    /** Takes one Fish Food out and returns it; empty if there is none. */
    private ItemStack useFryFood() {
        for (int slot = SLOTS - 1; slot >= 0; slot--) {
            if (stock.getStackInSlot(slot).is(FishFarming.FRY_FOOD)) {
                return stock.extractItem(slot, 1, false);
            }
        }
        return ItemStack.EMPTY;
    }

    private void foodChanged() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState state = getBlockState();
            boolean filled = food() > 0;
            if (state.hasProperty(FishFeederBlock.FILLED) && state.getValue(FishFeederBlock.FILLED) != filled) {
                level.setBlock(worldPosition, state.setValue(FishFeederBlock.FILLED, filled), Block.UPDATE_CLIENTS);
            }
        }
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    /** The space that is this feeder's pond: {@code fishFeederRadius} to each side, from {@link #DEPTH} below to 1 above. */
    public AABB reach() {
        int radius = Config.FISH_FEEDER_RADIUS.get();
        BlockPos pos = worldPosition;
        return new AABB(pos.getX() - radius, pos.getY() - DEPTH, pos.getZ() - radius,
                pos.getX() + radius + 1, pos.getY() + 2, pos.getZ() + radius + 1);
    }

    /** How many fish the water in {@code area} holds: one per {@link #WATER_PER_FISH} water blocks, up to the config's limit. */
    public static int capacity(Level level, AABB area) {
        return Math.min(Config.FISH_POND_MAX_FISH.get(), waterBlocks(level, area) / WATER_PER_FISH);
    }

    /** How many blocks of still water (water sources, and waterlogged blocks) are in {@code area}. */
    public static int waterBlocks(Level level, AABB area) {
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(Mth.floor(area.minX), Mth.floor(area.minY), Mth.floor(area.minZ),
                Mth.ceil(area.maxX) - 1, Mth.ceil(area.maxY) - 1, Mth.ceil(area.maxZ) - 1)) {
            FluidState fluid = level.getFluidState(pos);
            if (fluid.is(FluidTags.WATER) && fluid.isSource()) {
                count++;
            }
        }
        return count;
    }

    /** Called every tick on the server. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, FishFeederBlockEntity feeder) {
        if (feeder.cooldown < 0) {
            feeder.cooldown = Config.FISH_BREED_TIME.get();
        }
        if (--feeder.cooldown > 0) {
            return;
        }
        feeder.cooldown = Config.FISH_BREED_TIME.get();
        int food = feeder.food();
        if (food > 0) {
            AABB pond = feeder.reach();
            feeder.feedFry((ServerLevel) level, pond);
            feeder.feedPond((ServerLevel) level, pond);
            if (feeder.food() < food) {
                PondAlgae.afterFeeding((ServerLevel) level, pond, level.getRandom()); // what the fish leave feeds the algae
            }
        }
    }

    /**
     * Feeds the farmed fish fry in the pond in {@code area} a meal: one Fish Food scattered for all of them, and each grows a
     * meal's worth (see {@link FarmFishEntity#feed}). Catfish and tilapia fry don't eat in a cold pond, nor blind cave fish fry in a bright one.
     * Grown fish of the kinds that want it get their share too (see {@link FarmFishEntity#wantsFishFood}). Returns how many ate; none do without
     * Fish Food.
     */
    public int feedFry(ServerLevel level, AABB area) {
        List<FarmFishEntity> fry = new ArrayList<>();
        Boolean warm = null;
        for (Mob fish : PondFishing.fishIn(level, area)) {
            if (fish instanceof FarmFishEntity farmed && farmed.wantsFishFood()) {
                if (farmed.needsWarmWater()) {
                    if (warm == null) {
                        warm = WarmWater.isWarm(level, area, worldPosition);
                    }
                    if (!warm) {
                        continue; // too cold for it to eat
                    }
                }
                if (farmed.isTooBright()) {
                    continue; // a cave fish only eats in the dark
                }
                fry.add(farmed);
            }
        }
        if (fry.isEmpty()) {
            return 0;
        }
        ItemStack eaten = useFryFood();
        if (eaten.isEmpty()) {
            return 0;
        }
        for (FarmFishEntity fish : fry) {
            fish.feed(1);
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, eaten), fish.getX(), fish.getY() + 0.3, fish.getZ(),
                    3, 0.15, 0.1, 0.15, 0.02);
        }
        level.playSound(null, worldPosition, SoundEvents.FISH_SWIM, SoundSource.NEUTRAL, 0.5F, 1.4F);
        return fry.size();
    }

    /**
     * Feeds the pond in {@code area} once: if a kind of fish there can breed and the pond has room,
     * a new fish hatches (two, for tilapia, if there's room) and one food is used. Crayfish breed only with room under a Crayfish Hide, catfish and
     * tilapia only in warm water, blind cave fish only in the dark, and nothing breeds in a pond choked with algae. Returns the new fish (the first, if more
     * hatched), or null if none hatched.
     */
    @Nullable
    public Mob feedPond(ServerLevel level, AABB area) {
        if (food() <= 0 || PondAlgae.isChoked(level, area)) {
            return null;
        }
        Vec3 center = Vec3.atCenterOf(worldPosition);
        List<Mob> fish = PondFishing.fishIn(level, area);
        if (fish.size() >= capacity(level, area)) {
            return null;
        }
        // Crayfish only breed where there's room under a Crayfish Hide for their young, and catfish and tilapia only in warm water.
        boolean warm = fish.stream().noneMatch(mob -> mob instanceof FarmFishEntity farmed && farmed.needsWarmWater())
                || WarmWater.isWarm(level, area, worldPosition);
        List<Mob> breeders = fish.stream()
                .filter(mob -> !(mob instanceof CrayfishEntity crayfish) || crayfish.hasShelterRoom())
                .filter(mob -> warm || !(mob instanceof FarmFishEntity farmed && farmed.needsWarmWater()))
                .filter(mob -> !(mob instanceof FarmFishEntity farmed && farmed.isTooBright()))
                .toList();
        List<Mob> parents = PondFishing.choosePair(breeders, center);
        if (parents.isEmpty()) {
            return null;
        }
        Mob child = PondFishing.breed(level, parents.get(0), parents.get(1));
        if (child == null) {
            return null;
        }
        // Some fish (tilapia) hatch more than one fry at a time, as long as there's room.
        int clutch = parents.get(0) instanceof FarmFishEntity farmed ? farmed.clutch() : 1;
        int capacity = capacity(level, area);
        for (int extra = 1; extra < clutch && fish.size() + extra + 1 <= capacity; extra++) {
            Mob sibling = PondFishing.breed(level, parents.get(0), parents.get(1));
            if (sibling != null) {
                level.sendParticles(ParticleTypes.HEART, sibling.getX(), sibling.getY() + 0.3, sibling.getZ(), 2, 0.3, 0.2, 0.3, 0.0);
            }
        }
        ItemStack eaten = useFood();
        // Crumbs of what was eaten scattered from the feeder, and hearts where the new fish hatched.
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, eaten.isEmpty() ? new ItemStack(Items.WHEAT_SEEDS) : eaten),
                center.x, center.y + 0.3, center.z, 8, 0.3, 0.1, 0.3, 0.05);
        level.sendParticles(ParticleTypes.HEART, child.getX(), child.getY() + 0.3, child.getZ(), 3, 0.3, 0.2, 0.3, 0.0);
        level.playSound(null, child.blockPosition(), SoundEvents.FISH_SWIM, SoundSource.NEUTRAL, 0.6F, 1.2F);
        return child;
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Food", stock.serializeNBT(registries));
        tag.putInt("Cooldown", cooldown);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Food")) {
            stock.deserializeNBT(registries, tag.getCompound("Food"));
        }
        cooldown = tag.contains("Cooldown") ? tag.getInt("Cooldown") : -1;
    }

    /** The food slots, which only take fish food. Hoppers can fill them but not empty them, so a hopper under it doesn't steal the food. */
    private final class FeederItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return stock.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stock.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return stock.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isFishFood(stack);
        }
    }
}
