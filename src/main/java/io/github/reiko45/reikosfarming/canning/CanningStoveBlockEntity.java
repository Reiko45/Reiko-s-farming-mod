package io.github.reiko45.reikosfarming.canning;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.woodlot.HotFires;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * A Canning Stove's slots (fruit, sugar, empty jars, the firebox, four slots of filled jars and one for empty bottles), the
 * water in its canner, and the batch of jars in the water bath.
 *
 * <p>When the fruit slot holds something that's put up ({@link CanningRecipe}), with the sugar it needs, empty jars and water
 * in the canner, and there's a fire, a batch goes in: as many jars as there's everything for, up to {@code canningBatchSize}
 * and as many as there's room for. The batch boils for the recipe's time, boiling away some of the water, and the sealed
 * jars come out. Wood, coal and the other furnace fuels burn in the firebox only while there's a batch in.
 */
public class CanningStoveBlockEntity extends BlockEntity implements MenuProvider {
    public static final int FRUIT = 0;
    public static final int SUGAR = 1;
    public static final int JARS = 2;
    public static final int FUEL = 3;
    public static final int FIRST_OUTPUT = 4;
    public static final int OUTPUT_SLOTS = 4;
    public static final int LEFTOVERS = FIRST_OUTPUT + OUTPUT_SLOTS;
    public static final int SLOTS = LEFTOVERS + 1;

    /** A bucket of water: what the canner holds. */
    public static final int CAPACITY = 1000;
    /** A bottle of water. */
    public static final int BOTTLE = 250;
    /** How much water it draws from a pipe or tank beside it each second. */
    private static final int PULL_PER_SECOND = 250;

    /** What the stove's screen shows: see {@link #data}. */
    public static final int DATA_BURN = 0;
    public static final int DATA_BURN_DURATION = 1;
    public static final int DATA_PROGRESS = 2;
    public static final int DATA_TIME = 3;
    public static final int DATA_WATER = 4;
    public static final int DATA_ITEM = 5;
    public static final int DATA_COUNT = 6;
    public static final int DATA_STATUS = 7;
    public static final int DATA_SIZE = 8;

    /** What the stove is doing, for its screen and when it's sneak-clicked. */
    public enum Status {
        /** Nothing in the fruit slot. */
        EMPTY,
        /** What's in the fruit slot isn't put up in jars. */
        NO_RECIPE,
        /** Not enough of it for one jar. */
        NOT_ENOUGH,
        /** It needs sugar or honey. */
        NO_SWEETENER,
        /** No empty jars. */
        NO_JARS,
        /** Not enough water in the canner. */
        NO_WATER,
        /** No room for the filled jars. */
        FULL,
        /** There's a batch to put up, but no fire. */
        NO_FUEL,
        /** A batch is boiling. */
        CANNING,
        /** A batch is in, waiting for the fire. */
        WAITING;

        private static final Status[] VALUES = values();

        public static Status byId(int id) {
            return id >= 0 && id < VALUES.length ? VALUES[id] : EMPTY;
        }

        public String key() {
            return "container.reikosfarming.canning_stove." + name().toLowerCase(Locale.ROOT);
        }
    }

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case FRUIT -> level == null || isIngredient(level, stack);
                case SUGAR -> level == null || isSweetener(level, stack);
                case JARS -> stack.is(Canning.GLASS_JAR.get());
                case FUEL -> isFuel(stack);
                default -> false;
            };
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            contentsChanged = true;
        }
    };
    private final IItemHandler fromAbove = new SideHandler(FRUIT, JARS, true, false);
    private final IItemHandler fromSide = new SideHandler(JARS, FIRST_OUTPUT, true, false);
    private final IItemHandler fromBelow = new SideHandler(FUEL, SLOTS, false, true);
    private final IItemHandler everything = new SideHandler(0, SLOTS, true, true);
    private final IFluidHandler fluidHandler = new WaterHandler();

    /** What went into the batch in the canner (fruit, sugar and jars), given back if the stove is broken before it's done. */
    private final List<ItemStack> batch = new ArrayList<>();
    /** The jars the batch fills; empty when there's no batch. */
    private ItemStack canning = ItemStack.EMPTY;
    /** The bottles and buckets the batch's juice and honey leave behind. */
    private final List<ItemStack> leftovers = new ArrayList<>();
    private int water;
    private int time;
    private int progress;
    private int burnTime;
    private int burnDuration;
    /** Whether the fuel burning now is charcoal, which boils the jars faster (see {@link HotFires}). */
    private boolean hotFire;
    private int clock;
    /** What the next batch would be, worked out when what's in the stove changes. */
    private ItemStack next = ItemStack.EMPTY;
    private Status status = Status.EMPTY;
    private boolean contentsChanged = true;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_BURN -> burnTime;
                case DATA_BURN_DURATION -> burnDuration;
                case DATA_PROGRESS -> progress;
                case DATA_TIME -> time;
                case DATA_WATER -> water;
                case DATA_ITEM -> {
                    ItemStack shown = shownItem();
                    yield shown.isEmpty() ? -1 : BuiltInRegistries.ITEM.getId(shown.getItem());
                }
                case DATA_COUNT -> shownItem().getCount();
                case DATA_STATUS -> status.ordinal();
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return DATA_SIZE;
        }
    };

    public CanningStoveBlockEntity(BlockPos pos, BlockState state) {
        super(Canning.CANNING_STOVE_BLOCK_ENTITY.get(), pos, state);
    }

    public ItemStackHandler getItems() {
        return items;
    }

    public IFluidHandler getFluidHandler() {
        return fluidHandler;
    }

    /** Hoppers put fruit and sugar in from above, jars and fuel from the sides, and take the filled jars out from below. */
    public IItemHandler getItemHandler(@Nullable Direction side) {
        if (side == null) {
            return everything;
        }
        return switch (side) {
            case UP -> fromAbove;
            case DOWN -> fromBelow;
            default -> fromSide;
        };
    }

    // --- What goes in

    public static boolean isFuel(ItemStack stack) {
        return stack.getBurnTime(RecipeType.SMELTING) > 0;
    }

    /** Whether {@code stack} is put up in jars (with sugar or without). */
    public static boolean isIngredient(Level level, ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        for (RecipeHolder<CanningRecipe> holder : recipes(level)) {
            if (holder.value().ingredient().test(stack)) {
                return true;
            }
        }
        return false;
    }

    /** Whether {@code stack} sweetens anything the stove puts up. */
    public static boolean isSweetener(Level level, ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        for (RecipeHolder<CanningRecipe> holder : recipes(level)) {
            if (holder.value().sweetenedBy(stack)) {
                return true;
            }
        }
        return false;
    }

    private static List<RecipeHolder<CanningRecipe>> recipes(Level level) {
        return level.getRecipeManager().getAllRecipesFor(Canning.CANNING_TYPE.get());
    }

    /**
     * The recipe for what's in the fruit slot: one it has the sugar for wins, then one that needs no sugar, then one that needs
     * sugar it hasn't got (so the stove can say so). Null if nothing is made from it.
     */
    @Nullable
    public static CanningRecipe recipeFor(Level level, ItemStack fruit, ItemStack sugar) {
        if (fruit.isEmpty()) {
            return null;
        }
        CanningRecipe plain = null;
        CanningRecipe needsSugar = null;
        for (RecipeHolder<CanningRecipe> holder : recipes(level)) {
            CanningRecipe recipe = holder.value();
            if (!recipe.ingredient().test(fruit)) {
                continue;
            }
            if (recipe.needsSweetener()) {
                if (recipe.sweetenedBy(sugar)) {
                    return recipe;
                }
                if (needsSugar == null) {
                    needsSugar = recipe;
                }
            } else if (plain == null) {
                plain = recipe;
            }
        }
        return plain != null ? plain : needsSugar;
    }

    public static int batchSize() {
        return Math.max(1, Config.CANNING_BATCH_SIZE.get());
    }

    public static int waterPerJar() {
        return Math.max(0, Config.CANNING_WATER_PER_JAR.get());
    }

    /** Ticks a batch of {@code recipe} takes, at the configured speed. */
    public static int timeFor(CanningRecipe recipe) {
        return Math.max(1, Mth.ceil(recipe.time() / Config.CANNING_SPEED.get()));
    }

    public int getWater() {
        return water;
    }

    /** Pours {@code amount} of water into the canner, if it isn't already full. Returns whether any went in. */
    public boolean addWater(int amount) {
        if (water >= CAPACITY || amount <= 0) {
            return false;
        }
        water = Math.min(CAPACITY, water + amount);
        contentsChanged = true;
        sync();
        return true;
    }

    public boolean isCanning() {
        return !canning.isEmpty();
    }

    public boolean isLit() {
        return burnTime > 0;
    }

    public int getProgress() {
        return progress;
    }

    public int getTime() {
        return time;
    }

    public Status getStatus() {
        return status;
    }

    /** The jars the batch in the canner fills, or empty. */
    public ItemStack canningResult() {
        return canning;
    }

    /** What's being put up, with how many jars; or else what the next batch would be. */
    public ItemStack shownItem() {
        return isCanning() ? canning : next;
    }

    // --- Canning

    public static void serverTick(Level level, BlockPos pos, BlockState state, CanningStoveBlockEntity stove) {
        stove.tick();
    }

    /** One tick of the stove: water comes in from pipes, the fire burns, a batch goes in if there's none, and it boils. */
    public void tick() {
        if (level == null) {
            return;
        }
        if (++clock >= 20) {
            clock = 0;
            drawWater();
        }
        boolean wasLit = isLit();
        if (burnTime > 0) {
            burnTime--;
        }
        if (!isCanning() && contentsChanged) {
            startBatch();
        }
        if (isCanning()) {
            if (burnTime <= 0) {
                lightFire();
            }
            if (burnTime > 0 && progress < time) {
                progress = Math.min(time, progress + 1 + (hotFire ? HotFires.extra(burnDuration - burnTime, 1, HotFires.stoveBonus()) : 0));
                if (level instanceof ServerLevel serverLevel && progress % 40 == 0) {
                    serverLevel.sendParticles(ParticleTypes.CLOUD, worldPosition.getX() + 0.5, worldPosition.getY() + 1.15,
                            worldPosition.getZ() + 0.5, 2, 0.15, 0.02, 0.15, 0.01);
                }
            }
            if (progress >= time) {
                finishBatch();
            }
            if (isCanning()) {
                status = isLit() ? Status.CANNING : Status.WAITING;
            }
        }
        if (wasLit != isLit()) {
            BlockState state = getBlockState();
            if (state.hasProperty(CanningStoveBlock.LIT)) {
                level.setBlock(worldPosition, state.setValue(CanningStoveBlock.LIT, isLit()), Block.UPDATE_ALL);
            }
            setChanged();
        }
        if (isCanning() || isLit()) {
            setChanged();
        }
    }

    /**
     * Puts the next batch in, if there's everything for at least one jar, room for it and a fire or fuel for one. Works out
     * what the next batch would be either way, for the screen.
     */
    void startBatch() {
        contentsChanged = false;
        ItemStack fruit = items.getStackInSlot(FRUIT);
        ItemStack sugar = items.getStackInSlot(SUGAR);
        if (fruit.isEmpty()) {
            next = ItemStack.EMPTY;
            status = Status.EMPTY;
            return;
        }
        CanningRecipe recipe = recipeFor(level, fruit, sugar);
        if (recipe == null) {
            next = ItemStack.EMPTY;
            status = Status.NO_RECIPE;
            return;
        }
        int jarsPerSet = recipe.jars();
        // How many sets the stove has everything for, one ingredient at a time, so it can say what's missing.
        int sets = Math.max(1, batchSize() / jarsPerSet);
        next = recipe.result().copyWithCount(jarsPerSet * sets);
        sets = Math.min(sets, fruit.getCount() / recipe.count());
        if (sets <= 0) {
            next = recipe.result().copyWithCount(jarsPerSet);
            status = Status.NOT_ENOUGH;
            return;
        }
        if (recipe.needsSweetener()) {
            sets = recipe.sweetenedBy(sugar) ? Math.min(sets, sugar.getCount() / recipe.sweetenerCount()) : 0;
            if (sets <= 0) {
                status = Status.NO_SWEETENER;
                return;
            }
        }
        sets = Math.min(sets, items.getStackInSlot(JARS).getCount() / jarsPerSet);
        if (sets <= 0) {
            status = Status.NO_JARS;
            return;
        }
        if (waterPerJar() > 0) {
            sets = Math.min(sets, water / (waterPerJar() * jarsPerSet));
            if (sets <= 0) {
                status = Status.NO_WATER;
                return;
            }
        }
        while (sets > 0 && !fits(recipe.result().copyWithCount(jarsPerSet * sets), leftoversOf(recipe, fruit, sugar, sets))) {
            sets--;
        }
        if (sets <= 0) {
            status = Status.FULL;
            return;
        }
        next = recipe.result().copyWithCount(jarsPerSet * sets);
        if (burnTime <= 0 && !isFuel(items.getStackInSlot(FUEL))) {
            status = Status.NO_FUEL;
            return;
        }
        // In it goes.
        batch.clear();
        leftovers.clear();
        leftovers.addAll(leftoversOf(recipe, fruit, sugar, sets));
        int jars = jarsPerSet * sets;
        batch.add(items.extractItem(FRUIT, recipe.count() * sets, false));
        if (recipe.needsSweetener()) {
            batch.add(items.extractItem(SUGAR, recipe.sweetenerCount() * sets, false));
        }
        batch.add(items.extractItem(JARS, jars, false));
        water -= waterPerJar() * jars;
        canning = next.copy();
        time = timeFor(recipe);
        progress = 0;
        status = Status.CANNING;
        contentsChanged = true;
        level.playSound(null, worldPosition, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.5F, 1.2F);
        sync();
    }

    /** The bottles and buckets that {@code sets} sets of {@code recipe}'s ingredients leave behind (juice and honey bottles). */
    private static List<ItemStack> leftoversOf(CanningRecipe recipe, ItemStack fruit, ItemStack sugar, int sets) {
        List<ItemStack> left = new ArrayList<>();
        ItemStack fromFruit = fruit.getCraftingRemainingItem();
        if (!fromFruit.isEmpty()) {
            left.add(fromFruit.copyWithCount(fromFruit.getCount() * recipe.count() * sets));
        }
        if (recipe.needsSweetener()) {
            ItemStack fromSugar = sugar.getCraftingRemainingItem();
            if (!fromSugar.isEmpty()) {
                left.add(fromSugar.copyWithCount(fromSugar.getCount() * recipe.sweetenerCount() * sets));
            }
        }
        return left;
    }

    /** Whether {@code jars} fit in the output slots and {@code left} in the bottle slot, with what's already there. */
    private boolean fits(ItemStack jars, List<ItemStack> left) {
        ItemStack[] outputs = new ItemStack[OUTPUT_SLOTS];
        for (int i = 0; i < OUTPUT_SLOTS; i++) {
            outputs[i] = items.getStackInSlot(FIRST_OUTPUT + i).copy();
        }
        if (!placeIn(outputs, jars.copy())) {
            return false;
        }
        ItemStack[] bottles = {items.getStackInSlot(LEFTOVERS).copy()};
        for (ItemStack stack : left) {
            if (!placeIn(bottles, stack.copy())) {
                return false;
            }
        }
        return true;
    }

    /** Puts {@code stack} in {@code slots}, topping up stacks of the same thing first. Returns whether it all fit. */
    private static boolean placeIn(ItemStack[] slots, ItemStack stack) {
        for (int i = 0; i < slots.length && !stack.isEmpty(); i++) {
            ItemStack there = slots[i];
            if (!there.isEmpty() && ItemStack.isSameItemSameComponents(there, stack)) {
                int moved = Math.min(there.getMaxStackSize() - there.getCount(), stack.getCount());
                if (moved > 0) {
                    there.grow(moved);
                    stack.shrink(moved);
                }
            }
        }
        for (int i = 0; i < slots.length && !stack.isEmpty(); i++) {
            if (slots[i].isEmpty()) {
                slots[i] = stack.split(Math.min(stack.getCount(), stack.getMaxStackSize()));
            }
        }
        return stack.isEmpty();
    }

    /** Burns the next piece of fuel, if there is one. Returns whether the fire is lit. */
    private boolean lightFire() {
        ItemStack fuel = items.getStackInSlot(FUEL);
        int burn = fuel.getBurnTime(RecipeType.SMELTING);
        if (burn <= 0) {
            return false;
        }
        burnTime = burn;
        burnDuration = burn;
        hotFire = HotFires.isHotFuel(fuel);
        ItemStack remainder = fuel.hasCraftingRemainingItem() ? fuel.getCraftingRemainingItem() : ItemStack.EMPTY;
        if (fuel.getCount() == 1 && !remainder.isEmpty()) {
            items.setStackInSlot(FUEL, remainder);
        } else {
            items.setStackInSlot(FUEL, fuel.copyWithCount(fuel.getCount() - 1));
        }
        return true;
    }

    /** Puts the sealed jars in the output slots, if they fit (they were checked when they went in), and starts the next batch. */
    private void finishBatch() {
        if (!fits(canning, leftovers)) {
            return; // wait for room; only a data pack reload could make this happen
        }
        ItemStack[] outputs = new ItemStack[OUTPUT_SLOTS];
        for (int i = 0; i < OUTPUT_SLOTS; i++) {
            outputs[i] = items.getStackInSlot(FIRST_OUTPUT + i).copy();
        }
        placeIn(outputs, canning.copy());
        for (int i = 0; i < OUTPUT_SLOTS; i++) {
            items.setStackInSlot(FIRST_OUTPUT + i, outputs[i]);
        }
        ItemStack[] bottles = {items.getStackInSlot(LEFTOVERS).copy()};
        for (ItemStack stack : leftovers) {
            placeIn(bottles, stack.copy());
        }
        items.setStackInSlot(LEFTOVERS, bottles[0]);
        if (level instanceof ServerLevel serverLevel) {
            FarmLedger.recordPreserves(serverLevel, Vec3.atCenterOf(worldPosition), null, canning);
            serverLevel.playSound(null, worldPosition, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.4F, 1.6F);
        }
        canning = ItemStack.EMPTY;
        batch.clear();
        leftovers.clear();
        progress = 0;
        time = 0;
        contentsChanged = true;
        startBatch();
        sync();
    }

    /** Tops the canner up from pipes and tanks beside and under the stove. */
    private void drawWater() {
        if (level == null || water >= CAPACITY) {
            return;
        }
        for (Direction side : Direction.values()) {
            if (side == Direction.UP) {
                continue;
            }
            BlockPos neighbour = worldPosition.relative(side);
            if (!level.isLoaded(neighbour)) {
                continue;
            }
            IFluidHandler source = level.getCapability(Capabilities.FluidHandler.BLOCK, neighbour, side.getOpposite());
            if (source == null || source instanceof WaterHandler) {
                continue;
            }
            int room = Math.min(PULL_PER_SECOND, CAPACITY - water);
            FluidStack drawn = source.drain(new FluidStack(Fluids.WATER, room), IFluidHandler.FluidAction.EXECUTE);
            if (!drawn.isEmpty() && drawn.getFluid().isSame(Fluids.WATER)) {
                addWater(drawn.getAmount());
                return; // one source a second is plenty
            }
        }
    }

    /** Takes all the filled jars out, and the empty bottles. */
    public List<ItemStack> takeJars() {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot = FIRST_OUTPUT; slot < SLOTS; slot++) {
            ItemStack stack = items.extractItem(slot, 64, false);
            if (!stack.isEmpty()) {
                taken.add(stack);
            }
        }
        return taken;
    }

    /** Everything in it, for dropping when it's broken: the slots, and what went into the batch in the canner. */
    public List<ItemStack> contents() {
        List<ItemStack> all = new ArrayList<>();
        for (int slot = 0; slot < SLOTS; slot++) {
            all.add(items.getStackInSlot(slot));
        }
        all.addAll(batch);
        return all;
    }

    /** What the stove is doing, in a line: shown above the hotbar when it's sneak-clicked with nothing to take out. */
    public Component describe() {
        Component line = describe(status, shownItem(), items.getStackInSlot(FRUIT));
        return Component.translatable("container.reikosfarming.canning_stove.describe", line, water, CAPACITY);
    }

    /** What a stove doing {@code status} with {@code shown} in the canner (or next to go in) is doing. */
    public static Component describe(Status status, ItemStack shown, ItemStack fruit) {
        if (status == Status.NOT_ENOUGH && !fruit.isEmpty()) {
            return Component.translatable(status.key(), fruit.getHoverName());
        }
        if (shown.isEmpty() || status == Status.EMPTY || status == Status.NO_RECIPE) {
            return Component.translatable(status.key(), fruit.getHoverName());
        }
        return Component.translatable("container.reikosfarming.canning_stove.status", Component.translatable(status.key(), fruit.getHoverName()),
                shown.getCount(), shown.getHoverName());
    }

    /** Saves, and tells players nearby. */
    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // --- The screen

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.reikosfarming.canning_stove");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new CanningStoveMenu(containerId, inventory, this, data);
    }

    /** Whether {@code player} is close enough to keep the screen open. */
    public boolean stillValid(Player player) {
        return level != null && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 64.0;
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.put("Batch", saveList(batch, registries));
        tag.put("Leftovers", saveList(leftovers, registries));
        if (!canning.isEmpty()) {
            tag.put("Canning", canning.save(registries));
        }
        tag.putInt("Water", water);
        tag.putInt("Time", time);
        tag.putInt("Progress", progress);
        tag.putInt("BurnTime", burnTime);
        tag.putInt("BurnDuration", burnDuration);
        tag.putBoolean("HotFire", hotFire);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("Items"));
        loadList(tag.getList("Batch", Tag.TAG_COMPOUND), batch, registries);
        loadList(tag.getList("Leftovers", Tag.TAG_COMPOUND), leftovers, registries);
        canning = tag.contains("Canning") ? ItemStack.parse(registries, tag.getCompound("Canning")).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
        water = Mth.clamp(tag.getInt("Water"), 0, CAPACITY);
        time = tag.getInt("Time");
        progress = tag.getInt("Progress");
        burnTime = tag.getInt("BurnTime");
        burnDuration = tag.getInt("BurnDuration");
        hotFire = tag.getBoolean("HotFire");
        contentsChanged = true;
    }

    private static ListTag saveList(List<ItemStack> stacks, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (ItemStack stack : stacks) {
            if (!stack.isEmpty()) {
                list.add(stack.save(registries));
            }
        }
        return list;
    }

    private static void loadList(ListTag list, List<ItemStack> into, HolderLookup.Provider registries) {
        into.clear();
        for (int i = 0; i < list.size(); i++) {
            ItemStack.parse(registries, list.getCompound(i)).ifPresent(into::add);
        }
    }

    /** Players nearby only need to know whether a batch is boiling, for the steam. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("Canning", isCanning());
        tag.putInt("Water", water);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        boilingOnClient = tag.getBoolean("Canning");
        water = tag.getInt("Water");
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection connection,
            net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket packet, HolderLookup.Provider registries) {
        handleUpdateTag(packet.getTag(), registries);
    }

    /** On the client: whether a batch is boiling in the canner. */
    private boolean boilingOnClient;

    public boolean boilingOnClient() {
        return boilingOnClient;
    }

    /** A view of some of the stove's slots for hoppers: which may go in, and which may come out. */
    private final class SideHandler implements IItemHandler {
        private final int from;
        private final int to;
        private final boolean insert;
        private final boolean extract;

        SideHandler(int from, int to, boolean insert, boolean extract) {
            this.from = from;
            this.to = to;
            this.insert = insert;
            this.extract = extract;
        }

        @Override
        public int getSlots() {
            return to - from;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(from + slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return insert && from + slot < FIRST_OUTPUT ? items.insertItem(from + slot, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            int real = from + slot;
            if (!extract) {
                return ItemStack.EMPTY;
            }
            // Below, hoppers take the filled jars, the empty bottles, and the bucket a lava bucket leaves in the firebox.
            if (real >= FIRST_OUTPUT || real == FUEL && !isFuel(items.getStackInSlot(FUEL))) {
                return items.extractItem(real, amount, simulate);
            }
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(from + slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return insert && from + slot < FIRST_OUTPUT && items.isItemValid(from + slot, stack);
        }
    }

    /** Water pours in, up to a bucket; nothing comes out. */
    private final class WaterHandler implements IFluidHandler {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return water > 0 ? new FluidStack(Fluids.WATER, water) : FluidStack.EMPTY;
        }

        @Override
        public int getTankCapacity(int tank) {
            return CAPACITY;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return stack.getFluid().isSame(Fluids.WATER);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || !isFluidValid(0, resource)) {
                return 0;
            }
            int filled = Math.min(resource.getAmount(), CAPACITY - water);
            if (filled > 0 && action.execute()) {
                addWater(filled);
            }
            return Math.max(0, filled);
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
