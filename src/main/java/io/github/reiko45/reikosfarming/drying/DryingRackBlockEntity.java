package io.github.reiko45.reikosfarming.drying;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * The four spots on a Drying Rack, what lies on each and how far along it is.
 *
 * <p>An item put on the rack dries for its recipe's time, then turns into what it dries into and
 * stays on the rack until it is taken off. How fast it dries depends on where the rack stands (see
 * {@link #speed}): rain or snow falling on it stops it, and a hot, dry biome or a fire underneath
 * speeds it up.
 */
public class DryingRackBlockEntity extends BlockEntity {
    /** How many things fit on a rack. */
    public static final int SLOTS = 4;
    /** Ticks between drying steps. Each step adds this many ticks of drying, times the speed. */
    public static final int STEP = 10;
    /** Biomes at least this warm, with no rain, count as hot and dry: deserts, badlands, savannas and the Nether. */
    public static final float HOT_BIOME_TEMPERATURE = 1.5F;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    /** How long each spot's item takes to dry, in ticks; 0 when the spot is empty or already dried. */
    private final int[] dryingTime = new int[SLOTS];
    private final int[] progress = new int[SLOTS];
    private final RecipeManager.CachedCheck<SingleRecipeInput, DryingRecipe> recipes;
    private final IItemHandler itemHandler = new RackItemHandler();
    private int clock;

    public DryingRackBlockEntity(BlockPos pos, BlockState state) {
        this(Drying.DRYING_RACK_BLOCK_ENTITY.get(), Drying.DRYING_TYPE.get(), pos, state);
    }

    /**
     * For another block that dries things on four spots by its own recipes, such as the Drying Hook. Its recipes must be
     * {@link DryingRecipe}s.
     */
    @SuppressWarnings("unchecked") // Every recipe of the type is a DryingRecipe, so a holder of one is a holder of the other.
    protected DryingRackBlockEntity(BlockEntityType<?> type, RecipeType<? extends DryingRecipe> recipeType, BlockPos pos, BlockState state) {
        super(type, pos, state);
        this.recipes = (RecipeManager.CachedCheck<SingleRecipeInput, DryingRecipe>) (Object) RecipeManager.createCheck(recipeType);
    }

    /** What lies on each spot, dried or not. Don't change the stacks. */
    public NonNullList<ItemStack> items() {
        return items;
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    /** Whether the item on {@code slot} has dried (or the spot is empty). */
    public boolean isDried(int slot) {
        return !items.get(slot).isEmpty() && dryingTime[slot] == 0;
    }

    /**
     * Whether hoppers and pipes may take the item on {@code slot} off: once it has dried. A block that keeps some dried things a
     * while longer (the Curing Rack, ageing meat in a root cellar) says no for those.
     */
    protected boolean canTakeOut(int slot) {
        return isDried(slot);
    }

    /** Whether the item on {@code slot} is still drying. */
    public boolean isDrying(int slot) {
        return !items.get(slot).isEmpty() && dryingTime[slot] > 0;
    }

    /** How many items are still drying. */
    public int dryingCount() {
        int count = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (isDrying(slot)) {
                count++;
            }
        }
        return count;
    }

    /** How many items have dried and are waiting to be taken off. */
    public int driedCount() {
        int count = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (isDried(slot)) {
                count++;
            }
        }
        return count;
    }

    /** Ticks of drying left on the item that will take longest, at normal speed. */
    public int longestTimeLeft() {
        int longest = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (isDrying(slot)) {
                longest = Math.max(longest, dryingTime[slot] - progress[slot]);
            }
        }
        return longest;
    }

    /** The recipe that dries {@code stack}, if there is one. */
    public Optional<RecipeHolder<DryingRecipe>> recipeFor(ItemStack stack) {
        if (level == null || stack.isEmpty()) {
            return Optional.empty();
        }
        return recipes.getRecipeFor(new SingleRecipeInput(stack), level);
    }

    /** Whether {@code stack} dries on a rack. */
    public boolean canDry(ItemStack stack) {
        return recipeFor(stack).isPresent();
    }

    /** The first empty spot, or -1 if the rack is full. */
    public int freeSlot() {
        for (int slot = 0; slot < SLOTS; slot++) {
            if (items.get(slot).isEmpty()) {
                return slot;
            }
        }
        return -1;
    }

    /**
     * Lays one of {@code stack} on the first empty spot, if it dries and there is room. Doesn't
     * change {@code stack}: returns whether one was taken from it.
     */
    public boolean place(ItemStack stack) {
        int slot = freeSlot();
        Optional<RecipeHolder<DryingRecipe>> recipe = recipeFor(stack);
        if (slot < 0 || recipe.isEmpty()) {
            return false;
        }
        items.set(slot, stack.copyWithCount(1));
        dryingTime[slot] = Math.max(1, recipe.get().value().getCookingTime());
        progress[slot] = 0;
        changed();
        return true;
    }

    /** Takes every dried item off the rack and returns them. */
    public List<ItemStack> takeDried() {
        return take(true);
    }

    /** Takes everything off the rack, dried or not, and returns it. */
    public List<ItemStack> takeAll() {
        return take(false);
    }

    private List<ItemStack> take(boolean onlyDried) {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!items.get(slot).isEmpty() && (!onlyDried || isDried(slot))) {
                taken.add(removeSlot(slot));
            }
        }
        if (!taken.isEmpty()) {
            changed();
        }
        return taken;
    }

    private ItemStack removeSlot(int slot) {
        ItemStack stack = items.get(slot);
        items.set(slot, ItemStack.EMPTY);
        dryingTime[slot] = 0;
        progress[slot] = 0;
        return stack;
    }

    /** Called every tick on the server. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, DryingRackBlockEntity rack) {
        if (++rack.clock >= STEP) {
            rack.clock = 0;
            rack.dry(STEP);
        }
    }

    /**
     * Dries everything on the rack for {@code ticks} ticks at the speed the rack's spot allows.
     * Items that finish turn into what they dry into.
     */
    public void dry(int ticks) {
        if (level == null || dryingCount() == 0) {
            return;
        }
        int speed = currentSpeed();
        if (speed == 0) {
            return;
        }
        boolean finished = false;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!isDrying(slot)) {
                continue;
            }
            progress[slot] += ticks * speed;
            if (progress[slot] >= dryingTime[slot]) {
                ItemStack stack = items.get(slot);
                SingleRecipeInput input = new SingleRecipeInput(stack);
                // If the recipe is gone (a data pack took it away), the item stays as it is but counts as dried.
                ItemStack dried = recipeFor(stack).map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(stack);
                items.set(slot, dried.isEmpty() ? stack : dried);
                dryingTime[slot] = 0;
                progress[slot] = 0;
                finished = true;
            }
        }
        if (finished) {
            changed();
        } else {
            setChanged();
        }
    }

    /** How fast this block dries what's on it right now: see {@link #speed}. */
    public int currentSpeed() {
        return level == null ? 0 : speed(level, worldPosition);
    }

    /**
     * How fast a rack at {@code pos} dries: 0 while rain or snow falls on it, otherwise 1, plus 1 in
     * a hot, dry biome and 1 more with a fire, lit campfire or magma block one or two blocks below.
     */
    public static int speed(Level level, BlockPos pos) {
        if (isRainedOn(level, pos)) {
            return 0;
        }
        int speed = 1;
        if (isHotAndDry(level, pos)) {
            speed++;
        }
        if (hasHeatBelow(level, pos)) {
            speed++;
        }
        return speed;
    }

    /** Whether rain or snow is falling on the rack: it's under open sky while the weather is wet. */
    public static boolean isRainedOn(Level level, BlockPos pos) {
        if (!level.isRaining()) {
            return false;
        }
        BlockPos above = pos.above();
        if (!level.canSeeSky(above) || level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, above).getY() > above.getY()) {
            return false;
        }
        return level.getBiome(above).value().getPrecipitationAt(above) != Biome.Precipitation.NONE;
    }

    /** Whether the rack stands in a hot biome where it never rains. */
    public static boolean isHotAndDry(Level level, BlockPos pos) {
        Biome biome = level.getBiome(pos).value();
        return !biome.hasPrecipitation() && biome.getBaseTemperature() >= HOT_BIOME_TEMPERATURE;
    }

    /** Whether a heat source (see {@link Drying#HEAT_SOURCES}) is one or two blocks below the rack. */
    public static boolean hasHeatBelow(Level level, BlockPos pos) {
        for (int down = 1; down <= 2; down++) {
            BlockState state = level.getBlockState(pos.below(down));
            if (state.is(Drying.HEAT_SOURCES)
                    && (!state.hasProperty(BlockStateProperties.LIT) || state.getValue(BlockStateProperties.LIT))) {
                return true;
            }
        }
        return false;
    }

    /** Saves (which also updates comparators), and tells players nearby so the rack shows what lies on it. */
    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, true, registries);
        tag.putIntArray("DryingTimes", dryingTime);
        tag.putIntArray("DryingProgress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        for (int slot = 0; slot < SLOTS; slot++) {
            items.set(slot, ItemStack.EMPTY);
        }
        ContainerHelper.loadAllItems(tag, items, registries);
        int[] times = tag.getIntArray("DryingTimes");
        int[] done = tag.getIntArray("DryingProgress");
        for (int slot = 0; slot < SLOTS; slot++) {
            dryingTime[slot] = slot < times.length ? Math.max(0, times[slot]) : 0;
            progress[slot] = slot < done.length ? Math.max(0, done[slot]) : 0;
        }
    }

    /** Players nearby only need to know what lies on the rack, to draw it. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        ContainerHelper.saveAllItems(tag, items, true, registries);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /**
     * The four spots, one item each. Hoppers and pipes can lay things that dry on empty spots, and
     * take dried goods off; things still drying stay put.
     */
    private final class RackItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.get(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty() || !items.get(slot).isEmpty() || !canDry(stack)) {
                return stack;
            }
            if (!simulate) {
                Optional<RecipeHolder<DryingRecipe>> recipe = recipeFor(stack);
                items.set(slot, stack.copyWithCount(1));
                dryingTime[slot] = Math.max(1, recipe.map(holder -> holder.value().getCookingTime()).orElse(DryingRecipe.DEFAULT_TIME));
                progress[slot] = 0;
                changed();
            }
            return stack.copyWithCount(stack.getCount() - 1);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (amount <= 0 || !canTakeOut(slot)) {
                return ItemStack.EMPTY;
            }
            ItemStack stack = items.get(slot);
            int count = Math.min(amount, stack.getCount());
            if (simulate) {
                return stack.copyWithCount(count);
            }
            ItemStack taken = count >= stack.getCount() ? removeSlot(slot) : stack.split(count);
            changed();
            return taken;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return canDry(stack);
        }
    }
}
