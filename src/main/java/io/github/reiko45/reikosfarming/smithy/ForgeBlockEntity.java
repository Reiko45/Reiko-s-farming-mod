package io.github.reiko45.reikosfarming.smithy;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.woodlot.HotFires;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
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
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * What goes on in a Blacksmith's Forge: the fire, its heat, and the work on the anvil.
 *
 * <p>Coal or charcoal in the firebox burns while there's work to do, and the forge heats up as it burns: a coal fire glows
 * orange (up to {@value #COAL_HEAT} of {@value #MAX_HEAT}), and charcoal, which burns hotter, climbs faster and all the way to
 * white heat. Pumping the bellows throws a burst of heat into it, past what the fuel alone gives, that dies back down. Work
 * only goes on at {@value #FORGING_HEAT} or more, and twice as fast at white heat ({@value #WHITE_HEAT} or more). Without a
 * fire it cools again.
 *
 * <p>The work is either a {@link ForgingRecipe forging recipe} for what's in the two metal slots (either way round), or a
 * repair: a damaged tool or piece of armour in one slot and the metal it's made of in the other. Each piece of metal mends a
 * quarter of it ({@code forgeRepairShare}), taking {@value #REPAIR_TIME} ticks, until it's whole; then it moves to the output.
 * Unlike an anvil, mending costs no experience and doesn't make the next repair dearer.
 */
public class ForgeBlockEntity extends BlockEntity implements MenuProvider {
    public static final int INPUT = 0;
    public static final int EXTRA = 1;
    public static final int FUEL = 2;
    public static final int OUTPUT = 3;
    public static final int SLOTS = 4;

    /** The hottest a forge gets: white heat, with charcoal or the bellows. */
    public static final int MAX_HEAT = 1000;
    /** As hot as a coal fire gets by itself: a bright orange. */
    public static final int COAL_HEAT = 750;
    /** Hot enough to work metal. */
    public static final int FORGING_HEAT = 500;
    /** White heat: work goes twice as fast. */
    public static final int WHITE_HEAT = 850;
    /** How fast it heats up each tick on coal, and on charcoal (or another hot fuel). */
    private static final int COAL_RISE = 5;
    private static final int HOT_RISE = 8;
    /** How fast it cools each tick, down from a bellows' burst or with the fire out. */
    private static final int COOLING = 3;
    /** The heat one pump of the bellows adds. */
    public static final int BELLOWS_HEAT = 150;
    /** Ticks between pumps of the bellows. */
    private static final int BELLOWS_COOLDOWN = 10;
    /** Ticks at forging heat each piece of metal takes to mend a tool. */
    public static final int REPAIR_TIME = 100;

    public static final int DATA_HEAT = 0;
    public static final int DATA_BURN = 1;
    public static final int DATA_BURN_DURATION = 2;
    public static final int DATA_PROGRESS = 3;
    public static final int DATA_TIME = 4;
    public static final int DATA_JOB = 5;
    public static final int DATA_SIZE = 6;

    /** What the forge is working on, for its screen. */
    public static final int JOB_NONE = 0;
    public static final int JOB_FORGING = 1;
    public static final int JOB_REPAIR = 2;

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case FUEL -> isFuel(stack);
                case OUTPUT -> false;
                default -> level == null || isWorkable(level, stack); // what a hopper may put in the metal slots
            };
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            jobChanged = true;
        }
    };
    private final IItemHandler fromAbove = new SideHandler(INPUT, true, false);
    private final IItemHandler fromSide = new SideHandler(FUEL, true, false);
    private final IItemHandler fromBelow = new SideHandler(OUTPUT, false, true);

    private int heat;
    private int burnTime;
    private int burnDuration;
    private boolean hotFire;
    private int progress;
    private long lastPump = Long.MIN_VALUE;
    @Nullable
    private Job job;
    private boolean jobChanged = true;

    /** What's being worked: a recipe ({@code swapped} if its ingredient is in the second slot), or a repair. */
    private record Job(@Nullable ForgingRecipe recipe, boolean swapped, int tool, int material) {
        static Job forging(ForgingRecipe recipe, boolean swapped) {
            return new Job(recipe, swapped, -1, -1);
        }

        static Job repair(int tool, int material) {
            return new Job(null, false, tool, material);
        }

        boolean isRepair() {
            return recipe == null;
        }

        int time() {
            return recipe == null ? REPAIR_TIME : recipe.time();
        }
    }

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_HEAT -> heat;
                case DATA_BURN -> burnTime;
                case DATA_BURN_DURATION -> burnDuration;
                case DATA_PROGRESS -> progress;
                case DATA_TIME -> job == null ? 0 : job.time();
                case DATA_JOB -> job == null ? JOB_NONE : job.isRepair() ? JOB_REPAIR : JOB_FORGING;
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

    public ForgeBlockEntity(BlockPos pos, BlockState state) {
        super(Smithy.FORGE_BLOCK_ENTITY.get(), pos, state);
    }

    public ItemStackHandler getItems() {
        return items;
    }

    /** Hoppers put metal in from above, fuel from the sides, and take what's forged out from below. */
    public IItemHandler getItemHandler(@Nullable Direction side) {
        if (side == null) {
            return items;
        }
        return switch (side) {
            case UP -> fromAbove;
            case DOWN -> fromBelow;
            default -> fromSide;
        };
    }

    // --- What goes in

    /** What the forge burns: coal, charcoal and the like (see {@link Smithy#FORGE_FUELS}). */
    public static boolean isFuel(ItemStack stack) {
        return stack.is(Smithy.FORGE_FUELS) && stack.getBurnTime(RecipeType.SMELTING) > 0;
    }

    /** Whether {@code tool} is worn and {@code material} is what the forge mends it with. */
    public static boolean canRepair(ItemStack tool, ItemStack material) {
        if (tool.getCount() != 1 || !tool.isDamageableItem() || !tool.isDamaged() || material.isEmpty() || !material.is(Smithy.REPAIR_MATERIALS)) {
            return false;
        }
        return tool.getItem().isValidRepairItem(tool, material) || tool.is(Smithy.MENDS_WITH_IRON) && material.is(Tags.Items.INGOTS_IRON);
    }

    /** How much one piece of metal mends {@code tool}: a quarter of it, by default. */
    public static int repairAmount(ItemStack tool) {
        return Math.max(1, Mth.floor(tool.getMaxDamage() * Config.FORGE_REPAIR_SHARE.get()));
    }

    /** The forging recipe for {@code first} and {@code second}, and which way round they are, if there is one. */
    @Nullable
    private static Job recipeFor(Level level, ItemStack first, ItemStack second) {
        for (RecipeHolder<ForgingRecipe> holder : level.getRecipeManager().getAllRecipesFor(Smithy.FORGING_TYPE.get())) {
            Optional<Boolean> order = holder.value().order(first, second);
            if (order.isPresent()) {
                return Job.forging(holder.value(), order.get());
            }
        }
        return null;
    }

    /** Whether {@code stack} goes into any forging recipe, or mends anything, or is something to mend: what the metal slots take. */
    public static boolean isWorkable(Level level, ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.isDamageableItem() || stack.is(Smithy.REPAIR_MATERIALS)) {
            return true;
        }
        for (RecipeHolder<ForgingRecipe> holder : level.getRecipeManager().getAllRecipesFor(Smithy.FORGING_TYPE.get())) {
            if (holder.value().uses(stack)) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    private Job findJob() {
        if (level == null) {
            return null;
        }
        ItemStack first = items.getStackInSlot(INPUT);
        ItemStack second = items.getStackInSlot(EXTRA);
        Job forging = recipeFor(level, first, second);
        if (forging != null) {
            return forging;
        }
        if (canRepair(first, second)) {
            return Job.repair(INPUT, EXTRA);
        }
        if (canRepair(second, first)) {
            return Job.repair(EXTRA, INPUT);
        }
        return null;
    }

    /** Whether what {@code job} makes has somewhere to go: a mended tool stays put until it's whole. */
    private boolean hasRoomFor(Job job) {
        if (job.isRepair()) {
            return true;
        }
        ItemStack output = items.getStackInSlot(OUTPUT);
        ItemStack result = job.recipe().result();
        return output.isEmpty() || ItemStack.isSameItemSameComponents(output, result)
                && output.getCount() + result.getCount() <= output.getMaxStackSize();
    }

    // --- The fire

    public int getHeat() {
        return heat;
    }

    /** For tests: sets the heat straight away. */
    public void setHeat(int heat) {
        this.heat = Mth.clamp(heat, 0, MAX_HEAT);
    }

    public boolean isLit() {
        return burnTime > 0;
    }

    public int getProgress() {
        return progress;
    }

    /** Whether it's working on something it can finish, as opposed to waiting for metal, room or fuel. */
    public boolean isWorking() {
        return job != null && hasRoomFor(job);
    }

    /** Pumps the bellows: a burst of heat, if the fire's lit. Tells {@code player} if it isn't. */
    public void pumpBellows(Player player) {
        if (level == null) {
            return;
        }
        if (!isLit()) {
            player.displayClientMessage(Component.translatable("block.reikosfarming.blacksmith_forge.cold"), true);
            return;
        }
        long now = level.getGameTime();
        if (now - lastPump < BELLOWS_COOLDOWN) {
            return;
        }
        lastPump = now;
        heat = Math.min(MAX_HEAT, heat + BELLOWS_HEAT);
        setChanged();
        level.playSound(null, worldPosition, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.4F, 0.6F + level.random.nextFloat() * 0.2F);
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.FLAME, worldPosition.getX() + 0.5, worldPosition.getY() + 0.75, worldPosition.getZ() + 0.5,
                    8, 0.2, 0.05, 0.2, 0.02);
        }
        player.displayClientMessage(Component.translatable("block.reikosfarming.blacksmith_forge.bellows", heat * 100 / MAX_HEAT), true);
    }

    // --- Ticking

    public static void serverTick(Level level, BlockPos pos, BlockState state, ForgeBlockEntity forge) {
        forge.tick();
    }

    /** One tick: the fire burns (lit only while there's work), the heat follows it, and the work goes on if it's hot enough. */
    public void tick() {
        if (level == null) {
            return;
        }
        if (jobChanged) {
            Job before = job;
            job = findJob();
            jobChanged = false;
            if (job == null || before == null || !job.equals(before)) {
                progress = 0;
            }
        }
        boolean wasLit = isLit();
        boolean working = isWorking();
        if (burnTime > 0) {
            burnTime--;
        }
        if (burnTime <= 0 && working) {
            lightFire();
        }
        int target = !isLit() ? 0 : hotFire ? MAX_HEAT : COAL_HEAT;
        if (heat < target) {
            heat = Math.min(target, heat + (hotFire ? HOT_RISE : COAL_RISE));
        } else if (heat > target) {
            heat = Math.max(target, heat - COOLING);
        }
        if (working && heat >= FORGING_HEAT) {
            progress += heat >= WHITE_HEAT ? 2 : 1;
            if (progress >= job.time()) {
                progress = 0;
                finish(job);
            }
        } else if (!working) {
            progress = 0;
        }
        if (wasLit != isLit()) {
            level.setBlock(worldPosition, getBlockState().setValue(ForgeBlock.LIT, isLit()), Block.UPDATE_ALL);
        }
        setChanged();
    }

    /** Burns the next piece of fuel, if there is one. Returns whether the fire is lit. */
    private boolean lightFire() {
        ItemStack fuel = items.getStackInSlot(FUEL);
        if (!isFuel(fuel)) {
            return false;
        }
        int burn = fuel.getBurnTime(RecipeType.SMELTING);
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

    /** Finishes {@code job}: the forged piece goes to the output, or a tool takes another quarter of mending. */
    private void finish(Job job) {
        if (job.isRepair()) {
            ItemStack tool = items.getStackInSlot(job.tool()).copy();
            tool.setDamageValue(Math.max(0, tool.getDamageValue() - repairAmount(tool)));
            items.extractItem(job.material(), 1, false);
            if (!tool.isDamaged() && items.getStackInSlot(OUTPUT).isEmpty()) {
                items.setStackInSlot(job.tool(), ItemStack.EMPTY);
                items.setStackInSlot(OUTPUT, tool);
            } else {
                items.setStackInSlot(job.tool(), tool);
            }
        } else {
            ForgingRecipe recipe = job.recipe();
            int main = job.swapped() ? EXTRA : INPUT;
            int other = job.swapped() ? INPUT : EXTRA;
            items.extractItem(main, recipe.count(), false);
            if (recipe.extra().isPresent()) {
                items.extractItem(other, recipe.extraCount(), false);
            }
            ItemStack output = items.getStackInSlot(OUTPUT);
            if (output.isEmpty()) {
                items.setStackInSlot(OUTPUT, recipe.result().copy());
            } else {
                items.setStackInSlot(OUTPUT, output.copyWithCount(output.getCount() + recipe.result().getCount()));
            }
        }
        if (level != null) {
            level.playSound(null, worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.5F, 0.9F + level.random.nextFloat() * 0.2F);
        }
        jobChanged = true;
    }

    // --- The screen

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.reikosfarming.blacksmith_forge");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ForgeMenu(containerId, inventory, this, data);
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
        tag.putInt("Heat", heat);
        tag.putInt("BurnTime", burnTime);
        tag.putInt("BurnDuration", burnDuration);
        tag.putBoolean("HotFire", hotFire);
        tag.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("Items"));
        heat = Mth.clamp(tag.getInt("Heat"), 0, MAX_HEAT);
        burnTime = tag.getInt("BurnTime");
        burnDuration = tag.getInt("BurnDuration");
        hotFire = tag.getBoolean("HotFire");
        progress = tag.getInt("Progress");
        jobChanged = true;
    }

    /** A view of one of the forge's slots for hoppers: metal goes in at the top, fuel at the sides, and work comes out below. */
    private final class SideHandler implements IItemHandler {
        private final int slot;
        private final boolean insert;
        private final boolean extract;

        SideHandler(int slot, boolean insert, boolean extract) {
            this.slot = slot;
            this.insert = insert;
            this.extract = extract;
        }

        /** From above, both metal slots; elsewhere, the one slot. */
        @Override
        public int getSlots() {
            return slot == INPUT ? 2 : 1;
        }

        @Override
        public ItemStack getStackInSlot(int index) {
            return items.getStackInSlot(slot + index);
        }

        @Override
        public ItemStack insertItem(int index, ItemStack stack, boolean simulate) {
            return insert ? items.insertItem(slot + index, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int index, int amount, boolean simulate) {
            return extract ? items.extractItem(slot + index, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int index) {
            return items.getSlotLimit(slot + index);
        }

        @Override
        public boolean isItemValid(int index, ItemStack stack) {
            return insert && items.isItemValid(slot + index, stack);
        }
    }
}
