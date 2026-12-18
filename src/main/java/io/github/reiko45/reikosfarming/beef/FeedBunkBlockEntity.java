package io.github.reiko45.reikosfarming.beef;

import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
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
 * A Feed Bunk's rations and its timer. It takes Finishing Ration ({@link Feedlots#RATIONS}), one ration each, and every
 * {@value #INTERVAL} ticks gives a ration to one head of beef cattle in its reach that's due one ({@link Feedlots#wantsRation}):
 * the leanest, and of those the nearest.
 */
public class FeedBunkBlockEntity extends BlockEntity {
    /** How many rations fit. */
    public static final int CAPACITY = 64;
    /** Ticks between rations, so a pen of cattle all get theirs in good time. */
    public static final int INTERVAL = 40;
    /** How far up and down it reaches, so a pen on a slope still counts. */
    public static final int HEIGHT = 2;

    private int rations;
    private int cooldown = INTERVAL;
    private final IItemHandler itemHandler = new RationItemHandler();

    public FeedBunkBlockEntity(BlockPos pos, BlockState state) {
        super(Feedlots.FEED_BUNK_BLOCK_ENTITY.get(), pos, state);
    }

    public int rations() {
        return rations;
    }

    public void setRations(int amount) {
        rations = Math.max(0, Math.min(CAPACITY, amount));
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState state = getBlockState();
            int fill = FeedBunkBlock.fillLevel(rations);
            if (state.hasProperty(FeedBunkBlock.FILL) && state.getValue(FeedBunkBlock.FILL) != fill) {
                level.setBlock(worldPosition, state.setValue(FeedBunkBlock.FILL, fill), Block.UPDATE_CLIENTS);
            }
        }
    }

    /** Whether the bunk takes {@code stack}: Finishing Ration. */
    public static boolean accepts(ItemStack stack) {
        return stack.is(Feedlots.RATIONS);
    }

    /** Puts as much of {@code stack} in as fits, one ration each, and returns how many went in. */
    public int insertItems(ItemStack stack, boolean simulate) {
        if (!accepts(stack)) {
            return 0;
        }
        int moved = Math.max(0, Math.min(stack.getCount(), CAPACITY - rations));
        if (moved > 0 && !simulate) {
            setRations(rations + moved);
        }
        return moved;
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    /** The space it feeds cattle in. */
    public AABB reach() {
        int radius = Feedlots.bunkRadius();
        return new AABB(worldPosition).inflate(radius, HEIGHT, radius);
    }

    /** How many head of beef cattle are in its reach, for its status. */
    public int cattleInReach(Level level) {
        return level.getEntitiesOfClass(Animal.class, reach(), animal -> animal.isAlive() && !animal.isBaby() && Feedlots.isBeefCattle(animal))
                .size();
    }

    /** Called every tick on the server. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, FeedBunkBlockEntity bunk) {
        if (--bunk.cooldown > 0) {
            return;
        }
        bunk.cooldown = INTERVAL;
        if (bunk.rations > 0) {
            bunk.feedOne((ServerLevel) level, bunk.reach());
        }
    }

    /**
     * Gives one ration to the head of cattle in {@code area} that's due one and is leanest (the nearest, if several are as lean).
     * Returns it, or null if none was due one or the bunk is empty.
     */
    @Nullable
    public Animal feedOne(ServerLevel level, AABB area) {
        if (rations <= 0) {
            return null;
        }
        long now = level.getGameTime();
        Vec3 here = Vec3.atCenterOf(worldPosition);
        List<Animal> due = level.getEntitiesOfClass(Animal.class, area, animal -> Feedlots.wantsRation(animal, now));
        Animal choice = due.stream()
                .min(Comparator.comparingDouble((Animal animal) -> Feedlots.finish(animal)).thenComparingDouble(animal -> animal.distanceToSqr(here)))
                .orElse(null);
        if (choice == null) {
            return null;
        }
        Feedlots.eatRation(level, choice, here);
        setRations(rations - 1);
        return choice;
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Rations", rations);
        tag.putInt("Cooldown", cooldown);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        rations = Math.max(0, Math.min(CAPACITY, tag.getInt("Rations")));
        cooldown = tag.contains("Cooldown") ? tag.getInt("Cooldown") : INTERVAL;
    }

    /**
     * One slot that takes rations in and always looks empty, so a hopper or conveyor can keep filling it. Rations can't be taken
     * back out.
     */
    private final class RationItemHandler implements IItemHandler {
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
