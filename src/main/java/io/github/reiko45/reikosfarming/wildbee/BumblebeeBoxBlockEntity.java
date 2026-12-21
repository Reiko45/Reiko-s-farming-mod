package io.github.reiko45.reikosfarming.wildbee;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.meadow.Meadows;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * A Bumblebee Box's colony (see {@link WildBees}).
 *
 * <ul>
 *   <li>A Bumblebee Queen put in an empty box starts a colony. Every {@code bumblebeeBroodTime} ticks she raises another worker,
 *       up to {@code bumblebeeMaxWorkers}, as long as there's something in flower within {@code bumblebeeRadius} blocks (flowers,
 *       or crops and fruit plants bees help grow) or sugar water in the box; a feed of it is used up whenever nothing's in flower.
 *       With neither, a worker dies off; with no workers left to lose, the colony starves.</li>
 *   <li>While the colony has workers, everything bees help grow within {@code bumblebeeRadius} blocks counts as pollinated, under
 *       glass or not, and buzz-pollinated crops set more fruit ({@link WildBeePollination}).</li>
 *   <li>By day a few of its workers ({@value #MAX_FORAGERS} at most) are out bumbling round the flowers, coming home after a few.</li>
 *   <li>After {@code bumblebeeColonyLife} ticks the colony is done: the old queen and workers die off, leaving a young queen for
 *       every three workers (one at least if it had two, three at most) to be taken out and start new boxes.</li>
 * </ul>
 *
 * <p>Hoppers take the young queens out of slot 0 and feed it Sugar through slot 1.
 */
public class BumblebeeBoxBlockEntity extends BlockEntity {
    /** How often it does its work, in ticks. */
    public static final int TICK = 20;
    /** How often it sends a worker out, in ticks. */
    public static final int FORAGER_INTERVAL = 100;
    /** How many of its workers are out at once. */
    public static final int MAX_FORAGERS = 3;
    /** Feeds of sugar water it holds. */
    public static final int MAX_FOOD = 16;
    /** Feeds a Sugar makes, and a honey bottle. */
    public static final int FOOD_PER_SUGAR = 2;
    public static final int FOOD_PER_HONEY = 4;
    /** Workers it takes to raise each young queen, and the most young queens a colony raises. */
    public static final int WORKERS_PER_QUEEN = 3;
    public static final int MAX_YOUNG_QUEENS = 3;
    /** How far round the box its foragers are counted. */
    public static final double FORAGER_RANGE = 48.0;

    private boolean queen;
    private int workers;
    private int age;
    private int food;
    private int youngQueens;
    private int broodTimer;
    /** Brood times in a row with nothing to eat and no workers left. */
    private int hungry;
    /** Whether anything was in flower round it last it looked. */
    private boolean forage = true;
    private final IItemHandler itemHandler = new BoxItemHandler();

    public BumblebeeBoxBlockEntity(BlockPos pos, BlockState state) {
        super(WildBees.BUMBLEBEE_BOX_BLOCK_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BumblebeeBoxBlockEntity box) {
        if (!(level instanceof ServerLevel serverLevel) || Math.floorMod(level.getGameTime() + Mth.getSeed(pos), TICK) != 0) {
            return;
        }
        box.tick(serverLevel, TICK);
        if (Math.floorMod(level.getGameTime() + Mth.getSeed(pos), FORAGER_INTERVAL) < TICK) {
            box.sendForager(serverLevel);
        }
    }

    // --- The colony

    public boolean hasQueen() {
        return queen;
    }

    public int workers() {
        return workers;
    }

    public int age() {
        return age;
    }

    public int food() {
        return food;
    }

    public int youngQueens() {
        return youngQueens;
    }

    /** Whether anything was in flower round it the last time it looked. */
    public boolean hasForage() {
        return forage;
    }

    /** Whether it pollinates: a queen with workers. */
    public boolean isActive() {
        return queen && workers > 0;
    }

    public BumblebeeColony colony() {
        return new BumblebeeColony(queen, workers, age, food, youngQueens);
    }

    /** Lets {@code ticks} of the colony's life go by. */
    public void tick(ServerLevel level, int ticks) {
        if (!queen) {
            return;
        }
        age += ticks;
        broodTimer += ticks;
        int broodTime = Config.BUMBLEBEE_BROOD_TIME.get();
        while (broodTimer >= broodTime && queen) {
            broodTimer -= broodTime;
            brood(level);
        }
        if (queen && age >= Config.BUMBLEBEE_COLONY_LIFE.get()) {
            raiseQueens(level);
        }
        setChanged();
    }

    /** A brood time's work: a new worker if there's food, one dying off if there isn't. */
    public void brood(ServerLevel level) {
        forage = WildBeePollination.hasForage(level, worldPosition, Config.BUMBLEBEE_RADIUS.get());
        if (forage || food > 0) {
            if (!forage) {
                food--;
            }
            workers = Math.min(Config.BUMBLEBEE_MAX_WORKERS.get(), workers + 1);
            hungry = 0;
        } else if (workers > 0) {
            workers--;
        } else if (++hungry >= 2) {
            // Starved.
            queen = false;
            age = 0;
            broodTimer = 0;
            hungry = 0;
            updateBlock();
        }
        setChanged();
    }

    /** The colony's life is over: it leaves young queens behind. */
    public void raiseQueens(ServerLevel level) {
        youngQueens = workers >= 2 ? Math.min(MAX_YOUNG_QUEENS, Math.max(1, workers / WORKERS_PER_QUEEN)) : 0;
        queen = false;
        workers = 0;
        age = 0;
        broodTimer = 0;
        hungry = 0;
        level.playSound(null, worldPosition, SoundEvents.BEEHIVE_WORK, SoundSource.BLOCKS, 0.8F, 0.6F);
        updateBlock();
        setChanged();
    }

    /** Starts a colony with a queen, if the box is empty. Returns whether she went in. */
    public boolean addQueen() {
        if (queen || youngQueens > 0) {
            return false;
        }
        queen = true;
        workers = 0;
        age = 0;
        broodTimer = 0;
        hungry = 0;
        forage = true;
        updateBlock();
        setChanged();
        return true;
    }

    /** Adds a caught worker to the colony, if it has a queen and room. Returns whether it went in. */
    public boolean addWorker() {
        if (!queen || workers >= Config.BUMBLEBEE_MAX_WORKERS.get()) {
            return false;
        }
        workers++;
        setChanged();
        return true;
    }

    /** One of its foragers was caught. */
    public void workerLost() {
        if (workers > 0) {
            workers--;
            setChanged();
        }
    }

    /** One of its foragers came home. */
    public void foragerHome() {
        if (level != null) {
            level.playSound(null, worldPosition, SoundEvents.BEEHIVE_ENTER, SoundSource.BLOCKS, 0.5F, 0.7F);
        }
    }

    /** Whether {@code stack} feeds the colony: Sugar, or a honey bottle. */
    public static boolean isFood(ItemStack stack) {
        return stack.is(WildBees.BUMBLEBEE_FOOD) || stack.is(Meadows.HONEY_BOTTLES);
    }

    /** How many feeds one of {@code stack} makes. */
    public static int feedsIn(ItemStack stack) {
        return stack.is(Meadows.HONEY_BOTTLES) ? FOOD_PER_HONEY : FOOD_PER_SUGAR;
    }

    /** Fills the sugar water from {@code stack}, as much as fits. Returns how many items it took. */
    public int feed(ItemStack stack, boolean simulate) {
        if (!isFood(stack)) {
            return 0;
        }
        int feeds = feedsIn(stack);
        int taken = Math.min(stack.getCount(), (MAX_FOOD - food) / feeds);
        if (!simulate && taken > 0) {
            food += taken * feeds;
            setChanged();
        }
        return taken;
    }

    /** Takes the young queens out. */
    public ItemStack takeQueens() {
        if (youngQueens <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack queens = new ItemStack(WildBees.BUMBLEBEE_QUEEN.get(), youngQueens);
        youngQueens = 0;
        updateBlock();
        setChanged();
        return queens;
    }

    /** How many of its workers are out flying now. */
    public int foragersOut(ServerLevel level) {
        return level.getEntitiesOfClass(BumblebeeEntity.class, new AABB(worldPosition).inflate(FORAGER_RANGE),
                bee -> bee.isAlive() && worldPosition.equals(bee.getNest())).size();
    }

    /** Sends a worker out to forage, if it's flying weather and fewer are out than it can spare. Returns it, or null. */
    public BumblebeeEntity sendForager(ServerLevel level) {
        if (!isActive() || !level.isDay() || level.isThundering() || foragersOut(level) >= Math.min(workers, MAX_FORAGERS)) {
            return null;
        }
        return WildBee.sendOut(level, WildBees.BUMBLEBEE_ENTITY.get(), worldPosition);
    }

    /** Shows the colony in the block: whether anyone's at home. */
    private void updateBlock() {
        if (level == null) {
            return;
        }
        BlockState state = getBlockState();
        boolean occupied = queen || youngQueens > 0;
        if (state.hasProperty(BumblebeeBoxBlock.OCCUPIED) && state.getValue(BumblebeeBoxBlock.OCCUPIED) != occupied) {
            level.setBlock(worldPosition, state.setValue(BumblebeeBoxBlock.OCCUPIED, occupied), Block.UPDATE_ALL);
        }
    }

    /** For a comparator: 1 to 15 by how many workers there are, 15 with young queens to take out. */
    public int signal() {
        if (youngQueens > 0) {
            return 15;
        }
        if (!queen) {
            return 0;
        }
        return Math.max(1, Mth.ceil(workers * 15.0 / Config.BUMBLEBEE_MAX_WORKERS.get()));
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    // --- Saving, and keeping the colony on the item

    private void load(BumblebeeColony colony) {
        queen = colony.queen();
        workers = colony.workers();
        age = colony.age();
        food = colony.food();
        youngQueens = colony.youngQueens();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("Queen", queen);
        tag.putInt("Workers", workers);
        tag.putInt("Age", age);
        tag.putInt("Food", food);
        tag.putInt("YoungQueens", youngQueens);
        tag.putInt("BroodTimer", broodTimer);
        tag.putInt("Hungry", hungry);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        queen = tag.getBoolean("Queen");
        workers = tag.getInt("Workers");
        age = tag.getInt("Age");
        food = tag.getInt("Food");
        youngQueens = tag.getInt("YoungQueens");
        broodTimer = tag.getInt("BroodTimer");
        hungry = tag.getInt("Hungry");
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        load(input.getOrDefault(WildBees.BUMBLEBEE_COLONY.get(), BumblebeeColony.EMPTY));
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        BumblebeeColony colony = colony();
        if (!colony.isEmpty()) {
            components.set(WildBees.BUMBLEBEE_COLONY.get(), colony);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("Queen");
        tag.remove("Workers");
        tag.remove("Age");
        tag.remove("Food");
        tag.remove("YoungQueens");
    }

    /** Slot 0: the young queens, to take out. Slot 1: Sugar or honey bottles, to feed the colony. */
    private final class BoxItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 2;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == 0 && youngQueens > 0 ? new ItemStack(WildBees.BUMBLEBEE_QUEEN.get(), youngQueens) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            // Only Sugar from a hopper: a honey bottle's glass would have nowhere to go.
            if (slot != 1 || !stack.is(WildBees.BUMBLEBEE_FOOD)) {
                return stack;
            }
            int taken = feed(stack, simulate);
            return taken == 0 ? stack : stack.copyWithCount(stack.getCount() - taken);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != 0 || youngQueens <= 0 || amount <= 0) {
                return ItemStack.EMPTY;
            }
            int taken = Math.min(amount, youngQueens);
            if (!simulate) {
                youngQueens -= taken;
                updateBlock();
                setChanged();
            }
            return new ItemStack(WildBees.BUMBLEBEE_QUEEN.get(), taken);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == 0 ? MAX_YOUNG_QUEENS : 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 1 && stack.is(WildBees.BUMBLEBEE_FOOD);
        }
    }
}
