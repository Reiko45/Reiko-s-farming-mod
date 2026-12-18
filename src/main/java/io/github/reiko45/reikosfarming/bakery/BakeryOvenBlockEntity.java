package io.github.reiko45.reikosfarming.bakery;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.holiday.HolidayBreads;
import io.github.reiko45.reikosfarming.proofing.BreadQuality;
import io.github.reiko45.reikosfarming.woodlot.HotFires;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * A Bakery Oven's nine ingredient slots, its firebox and its nine shelves of baked goods, and the batch in the oven.
 *
 * <p>When what's in the ingredient slots makes something (see {@link OvenRecipes}) and there's a fire, the oven takes a whole
 * batch at once (as many sets of ingredients as it holds, up to {@code ovenBatchSize}, and as many as its shelves have room
 * for) and bakes it for the recipe's time. The batch goes on the shelves when it's done, and the next one goes in. Wood,
 * charcoal and the other furnace fuels burn in the firebox, only while there's something to bake (or, lit by hand, until it's
 * hot right through); with no fire the batch waits, and nothing is lost. The oven heats as its fire burns and cools slowly
 * when it's out, and bread that goes into a hot oven bakes better (see {@link BreadQuality}).
 */
public class BakeryOvenBlockEntity extends BlockEntity implements MenuProvider {
    public static final int INGREDIENT_SLOTS = 9;
    public static final int FUEL = INGREDIENT_SLOTS;
    public static final int FIRST_OUTPUT = FUEL + 1;
    public static final int OUTPUT_SLOTS = 9;
    public static final int SLOTS = FIRST_OUTPUT + OUTPUT_SLOTS;

    /** What the oven's screen shows: see {@link #data}. */
    public static final int DATA_BURN = 0;
    public static final int DATA_BURN_DURATION = 1;
    public static final int DATA_PROGRESS = 2;
    public static final int DATA_BAKE_TIME = 3;
    public static final int DATA_ITEM = 4;
    public static final int DATA_COUNT = 5;
    public static final int DATA_STATUS = 6;
    /** How hot the oven is, in thousandths of its full heat. */
    public static final int DATA_HEAT = 7;
    public static final int DATA_SIZE = 8;

    /** What the oven is doing, for its screen. */
    public enum Status {
        /** Nothing in it. */
        EMPTY,
        /** What's in it doesn't make anything. */
        NO_RECIPE,
        /** There's a batch to bake, but no fire. */
        NO_FUEL,
        /** The shelves have no room for the next batch. */
        FULL,
        /** A batch is baking. */
        BAKING,
        /** A batch is in, waiting for the fire. */
        WAITING,
        /** What's in it is a holiday bread, and it's neither its season nor festive here (see {@link HolidayBreads}). */
        OUT_OF_SEASON;

        private static final Status[] VALUES = values();

        public static Status byId(int id) {
            return id >= 0 && id < VALUES.length ? VALUES[id] : EMPTY;
        }

        public String key() {
            return "container.reikosfarming.bakery_oven." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot < INGREDIENT_SLOTS) {
                return level == null || OvenRecipes.isIngredient(level, stack);
            }
            if (slot == FUEL) {
                return isFuel(stack);
            }
            return false;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            contentsChanged = true;
            if (slot >= FIRST_OUTPUT) {
                sync();
            }
        }
    };
    private final IItemHandler fromAbove = new SideHandler(0, INGREDIENT_SLOTS, true, false);
    private final IItemHandler fromSide = new SideHandler(FUEL, FUEL + 1, true, false);
    private final IItemHandler fromBelow = new SideHandler(FUEL, SLOTS, false, true);
    private final IItemHandler everything = new SideHandler(0, SLOTS, true, true);

    /** The raw ingredients of the batch in the oven, given back if the oven is broken before it's baked. */
    private final NonNullList<ItemStack> batch = NonNullList.create();
    /** What the batch in the oven bakes into, and the buckets and bottles it leaves; empty when there's no batch. */
    private final List<ItemStack> baked = new ArrayList<>();
    private int bakeTime;
    private int progress;
    private int burnTime;
    private int burnDuration;
    /** Whether the fuel burning now is charcoal, which bakes faster (see {@link HotFires}). */
    private boolean hotFire;
    /** How hot the oven is, from 0 (cold) to {@link #maxHeat}: it heats while the fire burns and cools slowly when it's out. */
    private int heat;
    /** Whether it was lit by hand to heat up: it feeds its own fire until it's hot right through. */
    private boolean preheating;
    private int coolClock;
    /** What the next batch would be, worked out when the ingredients change. */
    private ItemStack next = ItemStack.EMPTY;
    private Status status = Status.EMPTY;
    private boolean contentsChanged = true;
    /** Ticks since it last looked whether a holiday bread can bake now; see {@link Status#OUT_OF_SEASON}. */
    private int seasonCheck;
    /** How often an oven of holiday dough looks again whether it can bake: once a second. */
    public static final int SEASON_CHECK_TICKS = 20;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_BURN -> burnTime;
                case DATA_BURN_DURATION -> burnDuration;
                case DATA_PROGRESS -> progress;
                case DATA_BAKE_TIME -> bakeTime;
                case DATA_ITEM -> {
                    ItemStack shown = shownItem();
                    yield shown.isEmpty() ? -1 : BuiltInRegistries.ITEM.getId(shown.getItem());
                }
                case DATA_COUNT -> shownItem().getCount();
                case DATA_STATUS -> status.ordinal();
                case DATA_HEAT -> Math.round(heatFraction() * 1000.0F);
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

    public BakeryOvenBlockEntity(BlockPos pos, BlockState state) {
        super(Bakery.BAKERY_OVEN_BLOCK_ENTITY.get(), pos, state);
    }

    public ItemStackHandler getItems() {
        return items;
    }

    /** Hoppers put ingredients in from above and fuel in from the sides, and take the baked goods out from below. */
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

    public static boolean isFuel(ItemStack stack) {
        return stack.getBurnTime(RecipeType.SMELTING) > 0;
    }

    public static int batchSize() {
        return Math.max(1, Config.OVEN_BATCH_SIZE.get());
    }

    public boolean isBaking() {
        return !baked.isEmpty();
    }

    public boolean isLit() {
        return burnTime > 0;
    }

    public int getProgress() {
        return progress;
    }

    public int getBakeTime() {
        return bakeTime;
    }

    public Status getStatus() {
        return status;
    }

    /** Ticks of fire it takes to heat right through, from cold ({@code ovenHeatUpTime}). */
    public static int maxHeat() {
        return Math.max(1, Config.OVEN_HEAT_UP_TIME.get());
    }

    public int getHeat() {
        return heat;
    }

    /** How hot it is, from 0 (cold) to 1 (hot right through). */
    public float heatFraction() {
        return Math.min(1.0F, (float) heat / maxHeat());
    }

    /** Sets how hot it is, as a test might. */
    public void setHeat(int heat) {
        this.heat = Math.clamp(heat, 0, maxHeat());
        setChanged();
    }

    public boolean isPreheating() {
        return preheating;
    }

    /** How hot it is in words, for players: cold, warm, hot or roaring. */
    public Component heatName() {
        BreadQuality.Heat heatNow = BreadQuality.Heat.of(heatFraction());
        return Component.translatable(heatNow.translationKey());
    }

    /** What's baking, with how many; or else what the next batch would be. */
    public ItemStack shownItem() {
        return isBaking() ? bakingResult() : next;
    }

    /** The baked goods of the batch in the oven, all together (not split into stacks), or empty. */
    public ItemStack bakingResult() {
        if (baked.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack first = baked.getFirst();
        int count = 0;
        for (ItemStack stack : baked) {
            if (ItemStack.isSameItemSameComponents(stack, first)) {
                count += stack.getCount();
            }
        }
        return first.copyWithCount(count);
    }

    /** The ingredient slots, as they are now. */
    public List<ItemStack> ingredients() {
        List<ItemStack> list = new ArrayList<>(INGREDIENT_SLOTS);
        for (int slot = 0; slot < INGREDIENT_SLOTS; slot++) {
            list.add(items.getStackInSlot(slot));
        }
        return list;
    }

    /** The first shelf with something on it, for showing on the oven floor. */
    public ItemStack firstOutput() {
        for (int slot = FIRST_OUTPUT; slot < SLOTS; slot++) {
            if (!items.getStackInSlot(slot).isEmpty()) {
                return items.getStackInSlot(slot);
            }
        }
        return ItemStack.EMPTY;
    }

    // --- Baking

    public static void serverTick(Level level, BlockPos pos, BlockState state, BakeryOvenBlockEntity oven) {
        oven.tick();
    }

    /** One tick of the oven: the fire burns, a batch goes in if there's none, and the batch bakes. */
    public void tick() {
        if (level == null) {
            return;
        }
        boolean wasLit = isLit();
        if (burnTime > 0) {
            burnTime--;
        }
        if (!isBaking() && preheating && burnTime <= 0 && heat < maxHeat()) {
            lightFire(); // lit by hand: it keeps its fire going until it's hot right through
        }
        updateHeat();
        if (!isBaking() && status == Status.OUT_OF_SEASON && ++seasonCheck >= SEASON_CHECK_TICKS) {
            seasonCheck = 0;
            contentsChanged = true; // the season may have come, or decorations gone up
        }
        if (!isBaking() && contentsChanged) {
            startBatch();
        }
        if (isBaking()) {
            if (burnTime <= 0) {
                lightFire();
            }
            if (burnTime > 0 && progress < bakeTime) {
                progress = Math.min(bakeTime, progress + 1 + (hotFire ? HotFires.extra(burnDuration - burnTime, 1, HotFires.stoveBonus()) : 0));
            }
            if (progress >= bakeTime) {
                finishBatch();
            }
            status = isBaking() ? (isLit() ? Status.BAKING : Status.WAITING) : status;
        }
        if (wasLit != isLit()) {
            BlockState state = getBlockState();
            if (state.hasProperty(BakeryOvenBlock.LIT)) {
                level.setBlock(worldPosition, state.setValue(BakeryOvenBlock.LIT, isLit()), Block.UPDATE_ALL);
            }
            setChanged();
        }
        if (isBaking() || isLit()) {
            setChanged();
        }
    }

    /** The oven heats while its fire burns (twice as fast on a hot fuel like charcoal), and cools at a quarter of that when it's out. */
    private void updateHeat() {
        int max = maxHeat();
        if (isLit()) {
            heat = Math.min(max, heat + (hotFire ? 2 : 1));
            coolClock = 0;
        } else if (heat > 0 && ++coolClock >= 4) {
            coolClock = 0;
            heat--;
        }
        if (preheating && (heat >= max || !isLit() && !isFuel(items.getStackInSlot(FUEL)))) {
            preheating = false;
        }
    }

    /** Whether it can be lit by hand now: it's lit already, or there's fuel in the firebox. */
    public boolean canLightByHand() {
        return isLit() || isFuel(items.getStackInSlot(FUEL));
    }

    /**
     * Lit by hand, with flint and steel or a fire charge, to heat it up before the first batch goes in: it burns its fuel until
     * it's hot right through. Returns whether it's lit.
     */
    public boolean lightByHand() {
        if (!isLit() && !lightFire()) {
            return false;
        }
        preheating = heat < maxHeat();
        BlockState state = getBlockState();
        if (level != null && state.hasProperty(BakeryOvenBlock.LIT) && !state.getValue(BakeryOvenBlock.LIT)) {
            level.setBlock(worldPosition, state.setValue(BakeryOvenBlock.LIT, true), Block.UPDATE_ALL);
        }
        setChanged();
        return true;
    }

    /**
     * Puts the next batch in, if what's in the ingredient slots makes something, there's room on the shelves and there's a fire
     * or fuel for one. Works out what the next batch would be either way, for the screen. Bread comes out bronze, silver or gold
     * from its proofing, its ingredients and the oven's heat as it goes in (see {@link BreadQuality}).
     */
    void startBatch() {
        contentsChanged = false;
        List<ItemStack> slots = ingredients();
        if (slots.stream().allMatch(ItemStack::isEmpty)) {
            next = ItemStack.EMPTY;
            status = Status.EMPTY;
            return;
        }
        Optional<OvenRecipes.Match> found = OvenRecipes.find(level, slots, batchSize());
        if (found.isEmpty()) {
            next = ItemStack.EMPTY;
            status = Status.NO_RECIPE;
            return;
        }
        OvenRecipes.Match match = found.get();
        // A holiday bread bakes only in its season, or by festive decorations.
        if (!HolidayBreads.canBake(level, worldPosition, match.bake().result())) {
            next = match.bake().result().copyWithCount(match.bake().result().getCount() * match.batches());
            status = Status.OUT_OF_SEASON;
            return;
        }
        // A raw pie bakes into a pie of its filling (or the pie that's already of that filling), and cut cookies keep their shape.
        // A potato dish of only the potato best for it comes out silver.
        ItemStack result = io.github.reiko45.reikosfarming.potato.PotatoDishes.cooked(BreadQuality.bake(
                io.github.reiko45.reikosfarming.cookie.Cookies.baked(io.github.reiko45.reikosfarming.pie.PieFillings.baked(match.bake().result(),
                        slots), slots), judge(match, slots)), slots);
        // The most batches whose baked goods (and the buckets they leave) fit on the shelves.
        int batches = match.batches();
        List<ItemStack> goods = goods(match, result, slots, batches);
        while (batches > 0 && !fitsOnShelves(goods)) {
            batches--;
            goods = goods(match, result, slots, batches);
        }
        if (batches <= 0) {
            next = result.copyWithCount(result.getCount() * match.batches());
            status = Status.FULL;
            return;
        }
        next = result.copyWithCount(result.getCount() * batches);
        if (burnTime <= 0 && !isFuel(items.getStackInSlot(FUEL))) {
            status = Status.NO_FUEL;
            return;
        }
        // In it goes.
        batch.clear();
        for (int slot = 0; slot < INGREDIENT_SLOTS; slot++) {
            int take = match.uses()[slot] * batches;
            if (take > 0) {
                batch.add(items.getStackInSlot(slot).copyWithCount(take));
            }
        }
        baked.clear();
        baked.addAll(goods);
        for (int slot = 0; slot < INGREDIENT_SLOTS; slot++) {
            int take = match.uses()[slot] * batches;
            if (take > 0) {
                items.extractItem(slot, take, false);
            }
        }
        contentsChanged = true;
        bakeTime = OvenRecipes.time(match.bake());
        progress = 0;
        status = Status.BAKING;
        level.playSound(null, worldPosition, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.5F, 0.8F);
        sync();
    }

    /** How the batch {@code match} would make from {@code slots} would come out, from what goes in and how hot the oven is now. */
    public BreadQuality.Judgement judge(OvenRecipes.Match match, List<ItemStack> slots) {
        if (!BreadQuality.enabled()) {
            return BreadQuality.Judgement.PLAIN;
        }
        List<ItemStack> used = new ArrayList<>();
        for (int slot = 0; slot < match.uses().length && slot < slots.size(); slot++) {
            if (match.uses()[slot] > 0) {
                used.add(slots.get(slot).copyWithCount(match.uses()[slot]));
            }
        }
        return BreadQuality.judge(used, heatFraction());
    }

    /**
     * The baked goods of {@code batches} batches of {@code match}, each {@code result} (its recipe's result, with the batch's
     * quality), split into stacks, then the buckets and bottles they leave.
     */
    private static List<ItemStack> goods(OvenRecipes.Match match, ItemStack result, List<ItemStack> slots, int batches) {
        List<ItemStack> goods = new ArrayList<>();
        if (batches <= 0) {
            return goods;
        }
        addSplit(goods, result, result.getCount() * batches);
        for (ItemStack left : OvenRecipes.leftovers(match, slots)) {
            addSplit(goods, left, left.getCount() * batches);
        }
        return goods;
    }

    private static void addSplit(List<ItemStack> goods, ItemStack stack, int count) {
        int max = Math.max(1, stack.getMaxStackSize());
        while (count > 0) {
            int part = Math.min(count, max);
            goods.add(stack.copyWithCount(part));
            count -= part;
        }
    }

    /** Whether all of {@code goods} fit on the shelves with what's already there. */
    private boolean fitsOnShelves(List<ItemStack> goods) {
        ItemStack[] shelves = new ItemStack[OUTPUT_SLOTS];
        for (int i = 0; i < OUTPUT_SLOTS; i++) {
            shelves[i] = items.getStackInSlot(FIRST_OUTPUT + i).copy();
        }
        for (ItemStack stack : goods) {
            if (!placeOn(shelves, stack.copy())) {
                return false;
            }
        }
        return true;
    }

    /** Puts {@code stack} on {@code shelves}, topping up stacks of the same thing first. Returns whether it all fit. */
    private static boolean placeOn(ItemStack[] shelves, ItemStack stack) {
        for (int i = 0; i < shelves.length && !stack.isEmpty(); i++) {
            ItemStack there = shelves[i];
            if (!there.isEmpty() && ItemStack.isSameItemSameComponents(there, stack)) {
                int room = Math.min(there.getMaxStackSize(), 64) - there.getCount();
                int moved = Math.min(room, stack.getCount());
                if (moved > 0) {
                    there.grow(moved);
                    stack.shrink(moved);
                }
            }
        }
        for (int i = 0; i < shelves.length && !stack.isEmpty(); i++) {
            if (shelves[i].isEmpty()) {
                int moved = Math.min(stack.getCount(), stack.getMaxStackSize());
                shelves[i] = stack.split(moved);
            }
        }
        return stack.isEmpty();
    }

    /** Burns the next piece of fuel, if there is one. Returns whether the fire is lit. */
    private boolean lightFire() {
        ItemStack fuel = items.getStackInSlot(FUEL);
        int time = fuel.getBurnTime(RecipeType.SMELTING);
        if (time <= 0) {
            return false;
        }
        burnTime = time;
        burnDuration = time;
        hotFire = HotFires.isHotFuel(fuel);
        ItemStack remainder = fuel.hasCraftingRemainingItem() ? fuel.getCraftingRemainingItem() : ItemStack.EMPTY;
        if (fuel.getCount() == 1 && !remainder.isEmpty()) {
            items.setStackInSlot(FUEL, remainder);
        } else {
            ItemStack left = fuel.copy();
            left.shrink(1);
            items.setStackInSlot(FUEL, left);
        }
        return true;
    }

    /** Puts the baked batch on the shelves, if it fits (it was checked when it went in), and starts on the next. */
    private void finishBatch() {
        if (!fitsOnShelves(baked)) {
            return; // Wait for room; only a data pack reload could make this happen.
        }
        ItemStack[] shelves = new ItemStack[OUTPUT_SLOTS];
        for (int i = 0; i < OUTPUT_SLOTS; i++) {
            shelves[i] = items.getStackInSlot(FIRST_OUTPUT + i).copy();
        }
        for (ItemStack stack : baked) {
            placeOn(shelves, stack.copy());
        }
        for (int i = 0; i < OUTPUT_SLOTS; i++) {
            items.setStackInSlot(FIRST_OUTPUT + i, shelves[i]);
        }
        baked.clear();
        batch.clear();
        progress = 0;
        bakeTime = 0;
        contentsChanged = true;
        level.playSound(null, worldPosition, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.5F, 1.0F);
        startBatch();
        sync();
    }

    /** Takes everything off the shelves. */
    public List<ItemStack> takeBaked() {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot = FIRST_OUTPUT; slot < SLOTS; slot++) {
            ItemStack stack = items.extractItem(slot, 64, false);
            if (!stack.isEmpty()) {
                taken.add(stack);
            }
        }
        return taken;
    }

    /** Everything in it, for dropping when it's broken: the slots, and the unbaked batch in the oven. */
    public List<ItemStack> contents() {
        List<ItemStack> all = new ArrayList<>();
        for (int slot = 0; slot < SLOTS; slot++) {
            all.add(items.getStackInSlot(slot));
        }
        all.addAll(batch);
        return all;
    }

    /** What the oven is doing, shown above the hotbar when it's sneak-clicked with nothing on its shelves. */
    public Component describe() {
        return describe(status, shownItem());
    }

    /** What an oven doing {@code status} with {@code shown} baking (or next to bake) is doing, in a line. */
    public static Component describe(Status status, ItemStack shown) {
        if (shown.isEmpty()) {
            return Component.translatable(status.key());
        }
        return Component.translatable("container.reikosfarming.bakery_oven.status", Component.translatable(status.key()), shown.getCount(),
                shown.getHoverName());
    }

    /** Saves, and tells players nearby so the oven shows what's in it. */
    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // --- The screen

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.reikosfarming.bakery_oven");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new BakeryOvenMenu(containerId, inventory, this, data);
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
        tag.put("Baked", saveList(baked, registries));
        tag.putInt("BakeTime", bakeTime);
        tag.putInt("Progress", progress);
        tag.putInt("BurnTime", burnTime);
        tag.putInt("BurnDuration", burnDuration);
        tag.putBoolean("HotFire", hotFire);
        tag.putInt("Heat", heat);
        tag.putBoolean("Preheating", preheating);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("Items"));
        loadList(tag.getList("Batch", Tag.TAG_COMPOUND), batch, registries);
        loadList(tag.getList("Baked", Tag.TAG_COMPOUND), baked, registries);
        bakeTime = tag.getInt("BakeTime");
        progress = tag.getInt("Progress");
        burnTime = tag.getInt("BurnTime");
        burnDuration = tag.getInt("BurnDuration");
        hotFire = tag.getBoolean("HotFire");
        heat = tag.getInt("Heat");
        preheating = tag.getBoolean("Preheating");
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

    /** Players nearby only need to know what's baking and what's on the shelves, to draw it on the oven floor. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        ItemStack shown = isBaking() ? bakingResult() : firstOutput();
        if (!shown.isEmpty()) {
            tag.put("Shown", shown.copyWithCount(Math.min(shown.getCount(), shown.getMaxStackSize())).save(registries));
        }
        tag.putBoolean("Baking", isBaking());
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        shownOnFloor = tag.contains("Shown") ? ItemStack.parse(registries, tag.getCompound("Shown")).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
        bakingOnFloor = tag.getBoolean("Baking");
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection connection, ClientboundBlockEntityDataPacket packet, HolderLookup.Provider registries) {
        handleUpdateTag(packet.getTag(), registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** On the client: what to draw on the oven floor, and whether it's still baking. */
    private ItemStack shownOnFloor = ItemStack.EMPTY;
    private boolean bakingOnFloor;

    public ItemStack shownOnFloor() {
        return shownOnFloor;
    }

    public boolean bakingOnFloor() {
        return bakingOnFloor;
    }

    /** A view of some of the oven's slots for hoppers: which may go in, and which may come out. */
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
            // Below, hoppers take the baked goods, and the empty bucket a lava bucket leaves in the firebox.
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
            return insert && items.isItemValid(from + slot, stack);
        }
    }
}
