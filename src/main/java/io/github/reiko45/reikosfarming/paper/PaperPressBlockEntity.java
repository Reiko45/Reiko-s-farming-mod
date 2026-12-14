package io.github.reiko45.reikosfarming.paper;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.mill.MillPower;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * The pulp, seeds and water in a Paper Press, and what it has pressed. The screw turns by hand, or by a Windmill on Mill
 * Shafts above or a Water Wheel beside (see {@link MillPower}): once it has turned {@code paperPressTime} ticks' worth at full
 * speed it presses one batch (as much pulp and water as its {@link PaperPressingRecipe} asks for) in the fitted
 * {@link PaperFrame}. In the packet frame each packet seals {@code seedPacketSeeds} of the seeds in the press inside it.
 *
 * <p>The vat takes water from a bucket, and draws it by itself from a pipe, a Water Tower or a Rain Collector beside it.
 */
public class PaperPressBlockEntity extends BlockEntity {
    public static final int PULP = 0;
    public static final int SEEDS = 1;
    public static final int OUTPUT = 2;
    /** Millibuckets of water the vat holds: four buckets. */
    public static final int CAPACITY = 4000;
    /** Millibuckets drawn each second from a pipe or tank beside it. */
    public static final int DRAW_PER_SECOND = 250;
    private static final int INTERVAL = 20;

    private final RecipeManager.CachedCheck<PaperPressingRecipe.Input, PaperPressingRecipe> recipes =
            RecipeManager.createCheck(Papermaking.PAPER_PRESSING_TYPE.get());
    private final ItemStackHandler items = new ItemStackHandler(3) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case PULP -> isPulp(stack);
                case SEEDS -> isSeed(stack);
                default -> true;
            };
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            updateLook();
        }
    };
    private final IItemHandler automation = new AutomationHandler();
    private final IFluidHandler fluids = new VatHandler();
    /** Millibuckets of water in the vat. */
    private int water;
    /** How far the current batch is pressed, in ticks of turning at full speed. */
    private float progress;
    /** How fast the windmill above or a water wheel beside turns the screw, measured once a second. */
    private float power;
    /** What turns the screw, as last looked at. */
    private MillPower.Power drive = MillPower.Power.NONE;
    private int clock;

    public PaperPressBlockEntity(BlockPos pos, BlockState state) {
        super(Papermaking.PAPER_PRESS_BLOCK_ENTITY.get(), pos, state);
    }

    /** Hoppers put pulp and seeds in from any side and take what's pressed out. */
    public IItemHandler getItemHandler() {
        return automation;
    }

    /** Pipes, tanks and buckets fill the vat with water. Nothing can be drawn out of it. */
    public IFluidHandler getFluidHandler() {
        return fluids;
    }

    public ItemStack getPulp() {
        return items.getStackInSlot(PULP);
    }

    public ItemStack getSeeds() {
        return items.getStackInSlot(SEEDS);
    }

    public ItemStack getOutput() {
        return items.getStackInSlot(OUTPUT);
    }

    public int getWater() {
        return water;
    }

    public float getProgress() {
        return progress;
    }

    public float getPower() {
        return power;
    }

    public MillPower.Power getDrive() {
        return drive;
    }

    /** The frame fitted under the plate. */
    public PaperFrame getFrame() {
        BlockState state = getBlockState();
        return state.hasProperty(PaperPressBlock.FRAME) ? state.getValue(PaperPressBlock.FRAME) : PaperFrame.SHEET;
    }

    public static int pressTime() {
        return Math.max(1, Config.PAPER_PRESS_TIME.get());
    }

    public static int handTurns() {
        return Math.max(1, Config.PAPER_PRESS_HAND_TURNS.get());
    }

    /** How much pressing a right-click on the screw adds. */
    public static float handTurn() {
        return (float) pressTime() / handTurns();
    }

    /** Seeds sealed in each Seed Packet. */
    public static int seedsPerPacket() {
        return Math.max(1, Config.SEED_PACKET_SEEDS.get());
    }

    private PaperPressingRecipe.Input input() {
        return new PaperPressingRecipe.Input(getPulp(), getFrame());
    }

    /** The recipe for the pulp in the press with the frame fitted now, if there is one. */
    public Optional<RecipeHolder<PaperPressingRecipe>> recipe() {
        if (level == null || getPulp().isEmpty()) {
            return Optional.empty();
        }
        return recipes.getRecipeFor(input(), level);
    }

    /** Whether {@code stack} beats into pulp for some frame. */
    public boolean isPulp(ItemStack stack) {
        if (level == null || stack.isEmpty()) {
            return false;
        }
        for (RecipeHolder<PaperPressingRecipe> holder : level.getRecipeManager().getAllRecipesFor(Papermaking.PAPER_PRESSING_TYPE.get())) {
            if (holder.value().pulp().test(stack)) {
                return true;
            }
        }
        return false;
    }

    /** Whether {@code stack} is seeds a Seed Packet can hold. */
    public boolean isSeed(ItemStack stack) {
        return !isPulp(stack) && SeedPacketItem.canHold(stack);
    }

    /**
     * Puts as much of {@code stack} in as fits: pulp in the vat, seeds in the seed tray. Doesn't change {@code stack}: returns
     * how many were taken.
     */
    public int add(ItemStack stack) {
        int slot = isPulp(stack) ? PULP : isSeed(stack) ? SEEDS : -1;
        if (slot < 0) {
            return 0;
        }
        ItemStack left = items.insertItem(slot, stack.copy(), false);
        return stack.getCount() - left.getCount();
    }

    /** Pours up to {@code amount} millibuckets of water into the vat. Returns how much went in. */
    public int addWater(int amount) {
        int added = Math.max(0, Math.min(amount, CAPACITY - water));
        if (added > 0) {
            water += added;
            setChanged();
            updateLook();
        }
        return added;
    }

    /** Takes what's been pressed out. */
    public ItemStack takeOutput() {
        return items.extractItem(OUTPUT, getOutput().getCount(), false);
    }

    /** Takes the seeds back out of the seed tray. */
    public ItemStack takeSeeds() {
        return items.extractItem(SEEDS, getSeeds().getCount(), false);
    }

    /** Fits the next frame, and starts the batch over. Returns the frame now fitted. */
    public PaperFrame swapFrame() {
        PaperFrame frame = getFrame().next();
        BlockState state = getBlockState();
        progress = 0;
        if (level != null && state.hasProperty(PaperPressBlock.FRAME)) {
            level.setBlock(worldPosition, state.setValue(PaperPressBlock.FRAME, frame).setValue(PaperPressBlock.PRESS, 0), Block.UPDATE_ALL);
        }
        setChanged();
        return frame;
    }

    /** What turning the screw did. */
    public enum Press {
        /** Nothing in the vat to make pulp from. */
        NO_PULP,
        /** Nothing this frame makes from what's in the vat. */
        NO_RECIPE,
        /** Not enough in the vat for a batch. */
        NOT_ENOUGH,
        /** Not enough water to beat it into pulp. */
        NO_WATER,
        /** Not enough seeds in the tray to fill a packet. */
        NO_SEEDS,
        /** No room for another batch, or it holds something else. */
        FULL,
        /** The screw turned, and the batch is further along. */
        TURNED,
        /** The batch is pressed. */
        MADE
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PaperPressBlockEntity press) {
        if (++press.clock >= INTERVAL) {
            press.clock = 0;
            press.drive = MillPower.at(level, pos);
            press.power = press.drive.speed();
            press.drawWater();
        }
        if (press.power > 0.0F) {
            press.press(press.power);
        }
    }

    /** Draws water from a pipe, tank or collector beside it (or under it) while the vat has room. */
    private void drawWater() {
        if (level == null || water >= CAPACITY) {
            return;
        }
        for (Direction side : Direction.values()) {
            if (side == Direction.UP) {
                continue;
            }
            int room = Math.min(DRAW_PER_SECOND, CAPACITY - water);
            if (room <= 0) {
                return;
            }
            IFluidHandler source = level.getCapability(Capabilities.FluidHandler.BLOCK, worldPosition.relative(side), side.getOpposite());
            if (source == null || source == fluids) {
                continue;
            }
            FluidStack drawn = source.drain(new FluidStack(Fluids.WATER, room), IFluidHandler.FluidAction.EXECUTE);
            if (!drawn.isEmpty() && drawn.getFluid().isSame(Fluids.WATER)) {
                addWater(drawn.getAmount());
            }
        }
    }

    /** Turns the screw by hand: a right-click's worth. */
    public Press turnByHand() {
        Press result = press(handTurn());
        if (result == Press.TURNED && level != null) {
            level.playSound(null, worldPosition, SoundEvents.WOODEN_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.5F, 0.7F);
        }
        return result;
    }

    /** How many hand turns the current batch has had, for telling the player. */
    public int handTurnsDone() {
        return Mth.clamp(Math.round(progress / handTurn()), 0, handTurns());
    }

    /** Whether there's a batch to press and room for it: {@link Press#TURNED} if so. */
    public Press ready() {
        if (getPulp().isEmpty()) {
            return Press.NO_PULP;
        }
        Optional<RecipeHolder<PaperPressingRecipe>> found = recipe();
        if (found.isEmpty()) {
            return Press.NO_RECIPE;
        }
        PaperPressingRecipe recipe = found.get().value();
        if (!recipe.enoughFor(input())) {
            return Press.NOT_ENOUGH;
        }
        if (water < recipe.water()) {
            return Press.NO_WATER;
        }
        if (getFrame() == PaperFrame.PACKET && getSeeds().getCount() < seedsNeeded(recipe)) {
            return Press.NO_SEEDS;
        }
        return fits(result(recipe)) ? Press.TURNED : Press.FULL;
    }

    /** Seeds a batch of {@code recipe} seals into its packets: none outside the packet frame. */
    private int seedsNeeded(PaperPressingRecipe recipe) {
        return getFrame() == PaperFrame.PACKET ? recipe.result().getCount() * seedsPerPacket() : 0;
    }

    /** What a batch of {@code recipe} makes. In the packet frame, the packets come out filled with the seeds in the tray. */
    private ItemStack result(PaperPressingRecipe recipe) {
        ItemStack made = recipe.assemble(input(), level.registryAccess());
        if (getFrame() == PaperFrame.PACKET && made.getItem() instanceof SeedPacketItem) {
            return SeedPacketItem.packet(getSeeds(), seedsPerPacket(), made.getCount());
        }
        return made;
    }

    /** Turns the screw {@code amount} ticks' worth at full speed, and presses a batch once it has turned enough. */
    public Press press(float amount) {
        Press ready = ready();
        if (ready != Press.TURNED) {
            if (progress != 0) {
                progress = 0;
                setChanged();
                updateLook();
            }
            return ready;
        }
        progress += amount;
        setChanged();
        if (progress < pressTime()) {
            updateLook();
            return Press.TURNED;
        }
        PaperPressingRecipe recipe = recipe().orElseThrow().value();
        ItemStack made = result(recipe);
        int seeds = seedsNeeded(recipe);
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.SPLASH, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5,
                    8, 0.25, 0.05, 0.25, 0.05);
        }
        progress = 0;
        water -= recipe.water();
        items.extractItem(PULP, recipe.count(), false);
        if (seeds > 0) {
            items.extractItem(SEEDS, seeds, false);
        }
        items.insertItem(OUTPUT, made, false);
        updateLook();
        if (level != null) {
            level.playSound(null, worldPosition, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1.0F, 0.8F);
        }
        return Press.MADE;
    }

    /** Whether {@code result} fits with what's already been pressed. */
    private boolean fits(ItemStack result) {
        if (result.isEmpty()) {
            return true;
        }
        ItemStack there = getOutput();
        return there.isEmpty()
                || ItemStack.isSameItemSameComponents(there, result) && there.getCount() + result.getCount() <= there.getMaxStackSize();
    }

    /** What the vat shows: pulp while there's something in it to beat, otherwise water while there's water. */
    public PressContents contentsLook() {
        if (!getPulp().isEmpty()) {
            return PressContents.PULP;
        }
        return water > 0 ? PressContents.WATER : PressContents.EMPTY;
    }

    /** How far down the plate is drawn, 0 to 3, as the batch is pressed. */
    public int plateLook() {
        return Mth.clamp((int) (progress / pressTime() * 4.0F), 0, 3);
    }

    /** Shows the plate coming down, what's in the vat, and the pressed stack waiting on the ledge. */
    private void updateLook() {
        BlockState state = getBlockState();
        if (level == null || level.isClientSide() || !state.hasProperty(PaperPressBlock.FILLED)) {
            return;
        }
        BlockState look = state.setValue(PaperPressBlock.FILLED, !getOutput().isEmpty())
                .setValue(PaperPressBlock.CONTENTS, contentsLook())
                .setValue(PaperPressBlock.PRESS, plateLook());
        if (look != state) {
            level.setBlock(worldPosition, look, Block.UPDATE_CLIENTS);
        }
    }

    /** Everything in it, for dropping when it's broken. */
    public List<ItemStack> contents() {
        return List.of(getPulp(), getSeeds(), getOutput());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putInt("Water", water);
        tag.putFloat("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("Items"));
        water = Mth.clamp(tag.getInt("Water"), 0, CAPACITY);
        progress = tag.getFloat("Progress");
    }

    /** Pulp and seeds go in, what's pressed comes out; never the other way round. */
    private final class AutomationHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 3;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot == OUTPUT ? stack : items.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == OUTPUT ? items.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot != OUTPUT && items.isItemValid(slot, stack);
        }
    }

    /** The vat as a tank: water goes in, nothing comes out. */
    private final class VatHandler implements IFluidHandler {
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
            if (resource.isEmpty() || !resource.getFluid().isSame(Fluids.WATER)) {
                return 0;
            }
            int room = Math.min(resource.getAmount(), CAPACITY - water);
            if (action.execute() && room > 0) {
                addWater(room);
            }
            return Math.max(0, room);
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
