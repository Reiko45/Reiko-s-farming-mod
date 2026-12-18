package io.github.reiko45.reikosfarming.pigfarm;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.feature.AnimalFeeding;
import io.github.reiko45.reikosfarming.livestock.FeedingTroughBlockEntity;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * A Swill Trough's swill and its timer. It takes kitchen scraps ({@link PigFarming#SWILL}), one serving each, and every
 * {@value #INTERVAL} ticks gives one serving to one pig in its reach, picked the way a Feeding Trough picks
 * ({@link FeedingTroughBlockEntity#choose}): a grown pig that will have a partner to breed with, else a piglet to grow up,
 * else a hungry pig to fill up. A pig that eats here is fattened for a day.
 */
public class SwillTroughBlockEntity extends BlockEntity {
    /** How much swill fits. */
    public static final int CAPACITY = 64;
    /** Ticks between feedings (two seconds), well inside the 30 seconds a pig stays in love. */
    public static final int INTERVAL = 40;
    /** How far up and down it reaches, so a pen on a slope still counts. */
    public static final int HEIGHT = 2;

    private int swill;
    private int cooldown = INTERVAL;
    private final IItemHandler itemHandler = new SwillItemHandler();

    public SwillTroughBlockEntity(BlockPos pos, BlockState state) {
        super(PigFarming.SWILL_TROUGH_BLOCK_ENTITY.get(), pos, state);
    }

    public int swill() {
        return swill;
    }

    public void setSwill(int amount) {
        swill = Math.max(0, Math.min(CAPACITY, amount));
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState state = getBlockState();
            int fill = SwillTroughBlock.fillLevel(swill);
            if (state.hasProperty(SwillTroughBlock.FILL) && state.getValue(SwillTroughBlock.FILL) != fill) {
                level.setBlock(worldPosition, state.setValue(SwillTroughBlock.FILL, fill), Block.UPDATE_CLIENTS);
            }
        }
    }

    /** Whether the trough takes {@code stack}: kitchen scraps. */
    public static boolean accepts(ItemStack stack) {
        return stack.is(PigFarming.SWILL);
    }

    /** Puts as much of {@code stack} in as fits, one serving each, and returns how many went in. */
    public int insertItems(ItemStack stack, boolean simulate) {
        if (!accepts(stack)) {
            return 0;
        }
        int moved = Math.max(0, Math.min(stack.getCount(), CAPACITY - swill));
        if (moved > 0 && !simulate) {
            setSwill(swill + moved);
        }
        return moved;
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    /** The space it feeds pigs in. */
    public AABB reach() {
        int radius = Config.SPEC.isLoaded() ? Config.SWILL_TROUGH_RADIUS.get() : Config.SWILL_TROUGH_RADIUS.getDefault();
        return new AABB(worldPosition).inflate(radius, HEIGHT, radius);
    }

    /** Called every tick on the server. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, SwillTroughBlockEntity trough) {
        if (--trough.cooldown > 0) {
            return;
        }
        trough.cooldown = INTERVAL;
        if (trough.swill > 0) {
            trough.feedOne((ServerLevel) level, trough.reach());
        }
    }

    /**
     * Gives one serving of swill to the pig in {@code area} that needs it most (see the class notes). Returns that pig, or
     * null if no pig there needed feeding or the trough is empty.
     */
    @Nullable
    public Animal feedOne(ServerLevel level, AABB area) {
        if (swill <= 0) {
            return null;
        }
        // Pigs riding in a livestock trailer parked by the pen aren't fed: they'd breed in the trailer.
        List<Animal> pigs = level.getEntitiesOfClass(Animal.class, area,
                animal -> animal.isAlive() && !animal.isPassenger() && PigFarming.isPig(animal));
        Vec3 here = Vec3.atCenterOf(worldPosition);
        Animal choice = FeedingTroughBlockEntity.choose(pigs, here, Config.TROUGH_ANIMAL_LIMIT.get());
        boolean fed = choice != null && AnimalFeeding.feed(choice, null);
        if (!fed) {
            // Nobody to breed or grow up: fill up a hungry pig.
            choice = FeedingTroughBlockEntity.chooseGrazer(pigs, here);
            fed = choice != null && AnimalFeeding.graze(choice);
        }
        if (!fed) {
            return null;
        }
        PigFarming.ateSwill(choice);
        level.playSound(null, choice.getX(), choice.getY(), choice.getZ(), SoundEvents.PIG_AMBIENT, SoundSource.NEUTRAL, 0.6F,
                0.9F + level.getRandom().nextFloat() * 0.2F);
        setSwill(swill - 1);
        return choice;
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Swill", swill);
        tag.putInt("Cooldown", cooldown);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        swill = Math.max(0, Math.min(CAPACITY, tag.getInt("Swill")));
        cooldown = tag.contains("Cooldown") ? tag.getInt("Cooldown") : INTERVAL;
    }

    /**
     * One slot that takes scraps in and always looks empty, so a hopper can keep filling it with any scraps whatever is
     * already in it. Swill can't be taken back out.
     */
    private final class SwillItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            int moved = insertItems(stack, simulate);
            return moved == 0 ? stack : stack.copyWithCount(stack.getCount() - moved);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return accepts(stack);
        }
    }
}
