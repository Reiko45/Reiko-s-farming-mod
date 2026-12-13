package io.github.reiko45.reikosfarming.hutch;

import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * A Rabbit Hutch: home to the rabbits around it, and where they leave their shed fur. See {@link RabbitHutches}.
 *
 * <p>Every {@value RabbitHutches#SCAN_INTERVAL} ticks it looks in on the rabbits within {@code hutchRadius} blocks:
 * wild ones move in, and those that live here are kept from wandering off. Every {@code hutchFurTime} ticks the
 * nearest {@code hutchRabbits} grown rabbits that live here shed fur into it. Two stacks of fur fit; players and
 * hoppers take it out.
 */
public class RabbitHutchBlockEntity extends BlockEntity {
    /** How many stacks of fur a hutch holds. */
    public static final int SLOTS = 2;
    /** How far up and down a hutch looks for rabbits. */
    public static final int HEIGHT = 3;

    private final ItemStackHandler fur = new ItemStackHandler(SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            changed();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.is(RabbitHutches.RABBIT_FUR.get());
        }
    };
    private final IItemHandler itemHandler = new TakeOnlyHandler();
    /** Ticks since the rabbits last shed their fur here. */
    private int furTimer;

    public RabbitHutchBlockEntity(BlockPos pos, BlockState state) {
        super(RabbitHutches.RABBIT_HUTCH_BLOCK_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RabbitHutchBlockEntity hutch) {
        if (!(level instanceof ServerLevel serverLevel)
                || Math.floorMod(level.getGameTime() + Mth.getSeed(pos), RabbitHutches.SCAN_INTERVAL) != 0) {
            return;
        }
        List<Rabbit> residents = hutch.keepRabbits(serverLevel);
        hutch.furTimer += RabbitHutches.SCAN_INTERVAL;
        if (hutch.furTimer >= RabbitHutches.furTime()) {
            hutch.furTimer = 0;
            hutch.shed(serverLevel, residents);
        }
        hutch.setChanged();
    }

    /** For hoppers and pipes: they can take the fur out, but only rabbits put it in. */
    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    /** The area the hutch looks after. */
    public AABB reach() {
        int radius = RabbitHutches.radius();
        return new AABB(worldPosition).inflate(radius, HEIGHT, radius);
    }

    /**
     * Wild rabbits in reach move in, and those that live here are kept from wandering off. Returns the rabbits that live
     * here, nearest first.
     */
    public List<Rabbit> keepRabbits(ServerLevel level) {
        List<Rabbit> residents = new ArrayList<>();
        for (Rabbit rabbit : level.getEntitiesOfClass(Rabbit.class, reach(), rabbit -> rabbit.isAlive() && rabbit.getVariant() != Rabbit.Variant.EVIL)) {
            BlockPos home = RabbitHutches.home(rabbit);
            if (home == null) {
                RabbitHutches.moveIn(rabbit, worldPosition);
                residents.add(rabbit);
            } else if (home.equals(worldPosition)) {
                RabbitHutches.stayNear(rabbit, worldPosition);
                residents.add(rabbit);
            }
        }
        residents.sort(Comparator.comparingDouble(rabbit -> worldPosition.distToCenterSqr(rabbit.position())));
        return residents;
    }

    /** The rabbits that live here, nearest first. */
    public List<Rabbit> residents(ServerLevel level) {
        List<Rabbit> residents = new ArrayList<>(level.getEntitiesOfClass(Rabbit.class,
                reach().inflate(RabbitHutches.STRAY_SLACK), rabbit -> rabbit.isAlive() && worldPosition.equals(RabbitHutches.home(rabbit))));
        residents.sort(Comparator.comparingDouble(rabbit -> worldPosition.distToCenterSqr(rabbit.position())));
        return residents;
    }

    /**
     * The nearest {@code hutchRabbits} grown rabbits among {@code residents} shed their fur into the hutch (what doesn't
     * fit is lost). Returns how much fur went in.
     */
    public int shed(ServerLevel level, List<Rabbit> residents) {
        int limit = RabbitHutches.rabbitsPerHutch();
        int added = 0;
        int counted = 0;
        for (Rabbit rabbit : residents) {
            if (rabbit.isBaby()) {
                continue;
            }
            if (counted++ >= limit) {
                break;
            }
            int count = RabbitHutches.furFrom(rabbit, level.getRandom());
            if (count <= 0) {
                continue;
            }
            ItemStack left = ItemHandlerHelper.insertItemStacked(fur, new ItemStack(RabbitHutches.RABBIT_FUR.get(), count), false);
            added += count - left.getCount();
            level.sendParticles(ParticleTypes.WHITE_ASH, rabbit.getX(), rabbit.getY() + 0.3, rabbit.getZ(), 6, 0.2, 0.15, 0.2, 0.0);
        }
        if (added > 0) {
            // Shed by itself, so it goes in the nearest farmer's Farm Ledger, like a sheared sheep's wool.
            FarmLedger.recordGoods(level, Vec3.atCenterOf(worldPosition), null, new ItemStack(RabbitHutches.RABBIT_FUR.get(), added));
        }
        return added;
    }

    /** How much fur is in the hutch. */
    public int furCount() {
        int count = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            count += fur.getStackInSlot(slot).getCount();
        }
        return count;
    }

    /** Takes all the fur out and returns it. */
    public List<ItemStack> takeAll() {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack stack = fur.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                taken.add(stack.copy());
                fur.setStackInSlot(slot, ItemStack.EMPTY);
            }
        }
        return taken;
    }

    /** The fur in each slot. Don't change the stacks. */
    public List<ItemStack> contents() {
        List<ItemStack> contents = new ArrayList<>();
        for (int slot = 0; slot < SLOTS; slot++) {
            contents.add(fur.getStackInSlot(slot));
        }
        return contents;
    }

    /** Saves, updates comparators, and shows the fur in the straw. */
    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState state = getBlockState();
            boolean shown = furCount() > 0;
            if (state.hasProperty(RabbitHutchBlock.FUR) && state.getValue(RabbitHutchBlock.FUR) != shown) {
                level.setBlock(worldPosition, state.setValue(RabbitHutchBlock.FUR, shown), Block.UPDATE_ALL);
            }
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Fur", fur.serializeNBT(registries));
        tag.putInt("FurTimer", furTimer);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        CompoundTag saved = tag.getCompound("Fur");
        saved.putInt("Size", SLOTS);
        fur.deserializeNBT(registries, saved);
        furTimer = tag.getInt("FurTimer");
    }

    /** Hands fur out to hoppers and pipes, and takes nothing in. */
    private final class TakeOnlyHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return fur.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return fur.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return fur.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    }
}
