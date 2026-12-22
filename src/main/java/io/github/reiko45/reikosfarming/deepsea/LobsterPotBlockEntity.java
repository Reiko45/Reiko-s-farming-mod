package io.github.reiko45.reikosfarming.deepsea;

import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import io.github.reiko45.reikosfarming.sealife.SeaLife;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * What's in a Lobster Pot: its bait, what has walked in after it, and how long until the next one does.
 *
 * <p>It fishes while it's under water in the sea, has bait, and isn't full. It waits {@code lobsterPotTime} ticks on average: longer in the
 * shallows ({@link #depthPace}) and with other pots close by, and less with lobsters living round it ({@link #lobsterPace}) or a moray next
 * door ({@link DeepSea#denPace}). Then a lobster walks in, or now and then something else, and a bait is gone.
 */
public class LobsterPotBlockEntity extends BlockEntity {
    /** How many different catches it keeps apart. */
    public static final int SLOTS = 16;
    /** Ticks between steps. */
    public static final int STEP = 20;
    /** How far another pot slows this one down, in blocks, and by how much for each. */
    public static final int CROWD_RADIUS = 4;
    public static final double CROWD_SLOWDOWN = 0.5;
    /** How deep down it does as well as it can, in blocks, and how much longer it takes just under the surface. */
    public static final int GOOD_DEPTH = 10;
    public static final double SHALLOWS_SLOWDOWN = 0.6;
    /** How far off lobsters living there help, in blocks, what each takes off the wait, and how many count. */
    public static final double LOBSTER_RANGE = 16.0;
    public static final double LOBSTER_BONUS = 0.06;
    public static final int LOBSTERS_COUNTED = 5;
    /** How often something else than a lobster walks in, and how often a lobster is carrying eggs: one time in. */
    public static final double BY_CATCH = 0.15;
    public static final int BERRIED = 8;

    private final NonNullList<ItemStack> catches = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private final IItemHandler handler = new Handler();
    private ItemStack bait = ItemStack.EMPTY;
    /** Ticks left until the next catch; -1 until it's first set. */
    private int wait = -1;
    private int clock;

    public LobsterPotBlockEntity(BlockPos pos, BlockState state) {
        super(DeepSea.LOBSTER_POT_BLOCK_ENTITY.get(), pos, state);
    }

    public IItemHandler handler() {
        return handler;
    }

    /** What has walked in. Don't change the stacks. */
    public NonNullList<ItemStack> catches() {
        return catches;
    }

    public ItemStack bait() {
        return bait;
    }

    public int catchCount() {
        int count = 0;
        for (ItemStack stack : catches) {
            count += stack.getCount();
        }
        return count;
    }

    public boolean isFull() {
        return catchCount() >= DeepSea.potCapacity();
    }

    public boolean isUnderWater() {
        return getBlockState().getBlock() instanceof LobsterPotBlock && getBlockState().getValue(LobsterPotBlock.WATERLOGGED);
    }

    /** Whether it's where lobsters live. */
    public boolean isInSea() {
        return isUnderWater() && level != null && level.getBiome(worldPosition).is(DeepSea.LOBSTER_WATERS);
    }

    /** Whether something might walk in as things are. */
    public boolean isFishing() {
        return !bait.isEmpty() && !isFull() && isInSea();
    }

    // --- How long it takes

    /** How deep down it is, in blocks. */
    public int depth() {
        return level == null || !isUnderWater() ? 0 : (int) Math.round(SeaAnimal.surfaceOver(level, worldPosition) - worldPosition.getY());
    }

    /** How long it waits this deep, against how long it would at a good depth. */
    public double depthPace() {
        return 1.0 + SHALLOWS_SLOWDOWN * (1.0 - Math.min(depth(), GOOD_DEPTH) / (double) GOOD_DEPTH);
    }

    /** Other pots close by, which share the lobsters. */
    public int potsNearby() {
        if (level == null) {
            return 0;
        }
        int pots = 0;
        for (BlockPos at : BlockPos.betweenClosed(worldPosition.offset(-CROWD_RADIUS, -1, -CROWD_RADIUS), worldPosition.offset(CROWD_RADIUS, 1, CROWD_RADIUS))) {
            if (!at.equals(worldPosition) && level.getBlockState(at).getBlock() instanceof LobsterPotBlock) {
                pots++;
            }
        }
        return pots;
    }

    /** How long it waits with the lobsters that live round it, against how long it would without. */
    public double lobsterPace() {
        if (level == null) {
            return 1.0;
        }
        int lobsters = level.getEntitiesOfClass(LobsterEntity.class, new AABB(worldPosition).inflate(LOBSTER_RANGE), LobsterEntity::isAlive).size();
        return 1.0 - LOBSTER_BONUS * Math.min(lobsters, LOBSTERS_COUNTED);
    }

    /** Ticks it waits for a catch here, on average. */
    public int averageWait() {
        return (int) Math.round(DeepSea.potTime() * (1.0 + CROWD_SLOWDOWN * potsNearby()) * depthPace() * lobsterPace() * DeepSea.denPace(level, worldPosition)
                * SeaLife.trapPace(level, worldPosition));
    }

    /** Ticks left until the next catch. */
    public int ticksToNextCatch() {
        return Math.max(0, wait < 0 ? averageWait() : wait);
    }

    private int nextWait() {
        double spread = level == null ? 1.0 : 0.75 + level.getRandom().nextDouble() * 0.5;
        return Math.max(STEP, (int) Math.round(averageWait() * spread));
    }

    // --- Bait

    /** Puts as much of {@code stack} in as bait as fits. Doesn't change {@code stack}: returns how many went in. */
    public int addBait(ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || !stack.is(DeepSea.LOBSTER_FOOD) || !bait.isEmpty() && !ItemStack.isSameItemSameComponents(bait, stack)) {
            return 0;
        }
        int taken = Math.min(stack.getCount(), stack.getMaxStackSize() - bait.getCount());
        if (taken > 0 && !simulate) {
            bait = stack.copyWithCount(bait.getCount() + taken);
            changed();
        }
        return Math.max(0, taken);
    }

    /** Takes all the bait back out. */
    public ItemStack takeBait() {
        ItemStack taken = bait;
        bait = ItemStack.EMPTY;
        if (!taken.isEmpty()) {
            changed();
        }
        return taken;
    }

    /** Takes out everything that has walked in. */
    public List<ItemStack> takeCatch() {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!catches.get(slot).isEmpty()) {
                taken.add(catches.get(slot));
                catches.set(slot, ItemStack.EMPTY);
            }
        }
        if (!taken.isEmpty()) {
            changed();
        }
        return taken;
    }

    /** Takes out everything there is in it, bait and all. */
    public List<ItemStack> empty() {
        List<ItemStack> all = takeCatch();
        ItemStack left = takeBait();
        if (!left.isEmpty()) {
            all.add(left);
        }
        return all;
    }

    // --- Catching

    public static void serverTick(Level level, BlockPos pos, BlockState state, LobsterPotBlockEntity pot) {
        if (++pot.clock >= STEP) {
            pot.clock = 0;
            pot.step(STEP);
        }
    }

    /** Lets {@code ticks} pass: with bait in it, the pot waits, and something walks in when the wait is over. */
    public void step(int ticks) {
        if (!isFishing()) {
            return;
        }
        if (wait < 0) {
            wait = nextWait();
        }
        wait -= ticks;
        if (wait <= 0) {
            wait = nextWait();
            catchSomething();
        }
        setChanged();
    }

    /** Something walks in, if the pot's fishing: a lobster from the sea it's in, or something else that likes bait. Returns what. */
    public ItemStack catchSomething() {
        if (!(level instanceof ServerLevel server) || !isFishing()) {
            return ItemStack.EMPTY;
        }
        RandomSource random = server.getRandom();
        ItemStack caught = ItemStack.EMPTY;
        if (random.nextDouble() < BY_CATCH) {
            LootParams params = new LootParams.Builder(server).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(worldPosition)).create(LootContextParamSets.CHEST);
            List<ItemStack> rolled = server.getServer().reloadableRegistries().getLootTable(DeepSea.BY_CATCH_LOOT).getRandomItems(params);
            caught = rolled.isEmpty() ? ItemStack.EMPTY : rolled.getFirst().copyWithCount(1);
        }
        if (caught.isEmpty()) {
            LobsterEntity.Variant variant = LobsterEntity.wildVariant(server.getBiome(worldPosition), random);
            caught = LobsterItem.of(variant, random.nextInt(BERRIED) == 0 ? variant : null);
        }
        return keep(caught) ? caught : ItemStack.EMPTY;
    }

    /** {@code lobster} walks in after the bait. Returns whether it did. */
    public boolean takeIn(LobsterEntity lobster) {
        if (!isFishing() || !lobster.isAlive() || lobster.isBaby() || !keep(LobsterItem.of(lobster))) {
            return false;
        }
        lobster.discard();
        return true;
    }

    /** Keeps one of {@code caught}, and it has eaten a bait. */
    private boolean keep(ItemStack caught) {
        for (boolean same : new boolean[] {true, false}) {
            for (int slot = 0; slot < SLOTS; slot++) {
                ItemStack there = catches.get(slot);
                if (same ? !there.isEmpty() && there.getCount() < there.getMaxStackSize() && ItemStack.isSameItemSameComponents(there, caught) : there.isEmpty()) {
                    catches.set(slot, caught.copyWithCount(there.getCount() + 1));
                    bait = bait.getCount() > 1 ? bait.copyWithCount(bait.getCount() - 1) : ItemStack.EMPTY;
                    if (level != null) {
                        level.playSound(null, worldPosition, SoundEvents.FISH_SWIM, SoundSource.BLOCKS, 0.6F, 0.8F);
                    }
                    changed();
                    return true;
                }
            }
        }
        return false;
    }

    /** Saves, and lets players nearby see what's in it. */
    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide() && !isRemoved()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, catches, true, registries);
        if (!bait.isEmpty()) {
            tag.put("Bait", bait.save(registries));
        }
        tag.putInt("Wait", wait);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        for (int slot = 0; slot < SLOTS; slot++) {
            catches.set(slot, ItemStack.EMPTY);
        }
        ContainerHelper.loadAllItems(tag, catches, registries);
        bait = tag.contains("Bait") ? ItemStack.parseOptional(registries, tag.getCompound("Bait")) : ItemStack.EMPTY;
        wait = tag.contains("Wait") ? tag.getInt("Wait") : -1;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        ContainerHelper.saveAllItems(tag, catches, true, registries);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Slot 0 takes bait in; the others give the catch out. */
    private final class Handler implements IItemHandler {
        @Override
        public int getSlots() {
            return SLOTS + 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == 0 ? bait : catches.get(slot - 1);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot != 0) {
                return stack;
            }
            int taken = addBait(stack, simulate);
            return taken == 0 ? stack : stack.copyWithCount(stack.getCount() - taken);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot == 0 || amount <= 0 || catches.get(slot - 1).isEmpty()) {
                return ItemStack.EMPTY;
            }
            ItemStack there = catches.get(slot - 1);
            ItemStack taken = there.copyWithCount(Math.min(amount, there.getCount()));
            if (!simulate) {
                catches.set(slot - 1, there.getCount() > taken.getCount() ? there.copyWithCount(there.getCount() - taken.getCount()) : ItemStack.EMPTY);
                changed();
            }
            return taken;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && stack.is(DeepSea.LOBSTER_FOOD);
        }
    }
}
