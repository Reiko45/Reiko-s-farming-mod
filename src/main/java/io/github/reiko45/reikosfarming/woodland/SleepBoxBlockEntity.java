package io.github.reiko45.reikosfarming.woodland;

import io.github.reiko45.reikosfarming.critter.KeptAnimal;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;

/** Who's asleep in a {@link SleepBoxBlock Dormouse Box or Marten Den Box}, and what it has laid up in there. */
public class SleepBoxBlockEntity extends BlockEntity {
    /** How many things there's room for. */
    public static final int LARDER = 7;
    /** How long after somebody last slept there it still counts as somebody's, in ticks. */
    public static final long LIVED_IN = 48000L;
    private static final int LOOK_INTERVAL = 40;
    private static final int ARRIVAL_INTERVAL = 1200;
    private static final double ARRIVAL_REACH = 48.0;

    /** Whoever's asleep in it, or null. */
    @Nullable
    private CompoundTag guest;
    private final List<ItemStack> larder = new ArrayList<>();
    /** When somebody last slept in it, as a game time, or -1; and the last day it brought anything. */
    private long lastSlept = -1;
    private long lastGift = -1;
    private final IItemHandler handler = new LarderHandler();

    public SleepBoxBlockEntity(BlockPos pos, BlockState state) {
        super(Woodlands.SLEEP_BOX_BLOCK_ENTITY.get(), pos, state);
    }

    public IItemHandler handler() {
        return handler;
    }

    private SleepBoxBlock.Kind kind() {
        return getBlockState().getBlock() instanceof SleepBoxBlock box ? box.kind() : SleepBoxBlock.Kind.DORMOUSE;
    }

    public boolean isOccupied() {
        return guest != null;
    }

    /** Whether somebody has slept here lately. */
    public boolean isLivedIn() {
        return isOccupied() || lastSlept >= 0 && level != null && level.getGameTime() - lastSlept < LIVED_IN;
    }

    public int larderCount() {
        return larder.size();
    }

    /** {@code sleeper} goes to bed in it, with something it found on its rounds if {@code gifts}. Returns whether there was room. */
    public boolean tuckIn(BoxSleeper sleeper, boolean gifts) {
        if (isOccupied() || sleeper.box() != kind() || !(level instanceof ServerLevel server)) {
            return false;
        }
        guest = KeptAnimal.pack(sleeper);
        lastSlept = server.getGameTime();
        long today = server.getDayTime() / 24000L;
        if (gifts && today != lastGift && server.random.nextDouble() < Woodlands.sleepBoxLarderChance()) {
            lastGift = today;
            bring(server, sleeper);
        }
        sleeper.discard();
        server.playSound(null, worldPosition, SoundEvents.WOOL_STEP, SoundSource.BLOCKS, 0.8F, 1.2F);
        changed();
        return true;
    }

    /** One thing out of its larder's loot table, if there's room. */
    public void bring(ServerLevel level, BoxSleeper sleeper) {
        for (ItemStack found : Woodlands.roll(level, kind().larder(), Vec3.atCenterOf(worldPosition), sleeper)) {
            if (larder.size() < LARDER) {
                larder.add(found);
            }
        }
        changed();
    }

    /** A sleeping dormouse is put in by hand. */
    public void putIn(ItemStack stack) {
        CompoundTag tag = KeptAnimal.on(stack);
        if (tag == null) {
            tag = new CompoundTag();
            tag.putString("id", EntityType.getKey(kind().guest()).toString());
        }
        if (stack.has(DataComponents.CUSTOM_NAME) && level != null) {
            tag.putString("CustomName", Component.Serializer.toJson(stack.getHoverName(), level.registryAccess()));
        }
        guest = tag;
        lastSlept = level != null ? level.getGameTime() : 0;
        changed();
    }

    /** And taken out again, still asleep. Nothing if there's none in it. */
    public ItemStack takeOut() {
        DormouseEntity dormouse = level == null ? null : KeptAnimal.unpack(level, guest, DormouseEntity.class);
        if (dormouse == null) {
            return ItemStack.EMPTY;
        }
        guest = null;
        lastSlept = -1;
        changed();
        return dormouse.asItem();
    }

    /** What's been laid up. */
    public List<ItemStack> takeLarder() {
        List<ItemStack> found = List.copyOf(larder);
        larder.clear();
        if (!found.isEmpty()) {
            changed();
        }
        return found;
    }

    /** Whoever's in it gets up, and comes out at the hole. Returns it, or null if there's nobody. */
    @Nullable
    public BoxSleeper letOut(BlockState state) {
        if (!(level instanceof ServerLevel server) || guest == null) {
            return null;
        }
        BoxSleeper sleeper = KeptAnimal.unpack(server, guest, BoxSleeper.class);
        guest = null;
        if (sleeper != null) {
            Direction front = state.getValue(SleepBoxBlock.FACING);
            sleeper.moveTo(worldPosition.getX() + 0.5 + front.getStepX() * 0.75, worldPosition.getY() + 0.2, worldPosition.getZ() + 0.5 + front.getStepZ() * 0.75, front.toYRot(), 0.0F);
            sleeper.setPersistenceRequired();
            server.addFreshEntity(sleeper);
            server.playSound(null, worldPosition, SoundEvents.WOOL_STEP, SoundSource.BLOCKS, 0.8F, 1.4F);
        }
        lastSlept = server.getGameTime();
        return sleeper;
    }

    void spill(BlockState state) {
        letOut(state);
        if (level != null) {
            larder.forEach(stack -> Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack));
        }
        larder.clear();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SleepBoxBlockEntity box) {
        long time = level.getGameTime() + Math.floorMod(pos.asLong(), 977);
        if (time % LOOK_INTERVAL == 0 && box.isOccupied() && !box.kind().isBedtime(level, pos)) {
            box.letOut(state);
            box.changed();
        }
        if (time % ARRIVAL_INTERVAL == 0 && level instanceof ServerLevel server && !box.isLivedIn() && level.random.nextDouble() < Woodlands.sleepBoxArrivalChance()
                && level.hasNearbyAlivePlayer(pos.getX(), pos.getY(), pos.getZ(), ARRIVAL_REACH)) {
            box.moveIn(server);
        }
    }

    /** A wild one finds the empty box, and is asleep in it the next time anybody looks. Returns whether one would live here. */
    public boolean moveIn(ServerLevel level) {
        if (isOccupied() || !level.getBiome(worldPosition).is(kind().biomes()) || !kind().isBedtime(level, worldPosition)) {
            return false;
        }
        BoxSleeper wild = kind().guest().create(level);
        if (wild == null) {
            return false;
        }
        wild.moveTo(Vec3.atBottomCenterOf(worldPosition));
        wild.finalizeSpawn(level, level.getCurrentDifficultyAt(worldPosition), MobSpawnType.EVENT, null);
        wild.setAge(0);
        guest = KeptAnimal.pack(wild);
        wild.discard();
        lastSlept = level.getGameTime();
        changed();
        return true;
    }

    /** Shows in the block whether there's somebody in it, and tells its neighbours. */
    private void changed() {
        setChanged();
        if (level == null || level.isClientSide() || isRemoved()) {
            return;
        }
        BlockState state = level.getBlockState(worldPosition);
        if (!(state.getBlock() instanceof SleepBoxBlock)) {
            return;
        }
        if (state.getValue(SleepBoxBlock.OCCUPIED) != isOccupied()) {
            level.setBlock(worldPosition, state.setValue(SleepBoxBlock.OCCUPIED, isOccupied()), Block.UPDATE_ALL);
        }
        level.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (guest != null) {
            tag.put("Guest", guest);
        }
        ListTag stacks = new ListTag();
        larder.forEach(stack -> stacks.add(stack.save(registries)));
        tag.put("Larder", stacks);
        tag.putLong("LastSlept", lastSlept);
        tag.putLong("LastGift", lastGift);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        guest = tag.contains("Guest") ? tag.getCompound("Guest") : null;
        larder.clear();
        for (Tag stack : tag.getList("Larder", Tag.TAG_COMPOUND)) {
            ItemStack.parse(registries, stack).ifPresent(larder::add);
        }
        lastSlept = tag.contains("LastSlept") ? tag.getLong("LastSlept") : -1;
        lastGift = tag.contains("LastGift") ? tag.getLong("LastGift") : -1;
    }

    /** Hoppers take out what's been laid up. Nothing goes in but by whoever lives there. */
    private final class LarderHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return LARDER;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot < larder.size() ? larder.get(slot) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            ItemStack there = getStackInSlot(slot);
            if (there.isEmpty() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            int taken = Math.min(amount, there.getCount());
            ItemStack out = there.copyWithCount(taken);
            if (!simulate) {
                if (taken == there.getCount()) {
                    larder.remove(slot);
                } else {
                    larder.set(slot, there.copyWithCount(there.getCount() - taken));
                }
                changed();
            }
            return out;
        }

        @Override
        public int getSlotLimit(int slot) {
            return Item.DEFAULT_MAX_STACK_SIZE;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    }
}
