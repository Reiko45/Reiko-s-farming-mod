package io.github.reiko45.reikosfarming.coop;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.crawly.StickInsectEggItem;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * The four eggs warming in an Incubator. Each egg hatches after {@link Config#INCUBATOR_HATCH_TIME}
 * into what the {@link ChickenCoop#HATCHES_INTO} data map says (a chick, for a hen's egg), which
 * steps out in front of the Incubator. While {@link Config#INCUBATOR_CROWD_LIMIT} of that animal are
 * already within {@link #CROWD_RADIUS} blocks, eggs that are ready keep warm but wait to hatch.
 */
public class IncubatorBlockEntity extends BlockEntity {
    /** How many eggs fit. */
    public static final int SLOTS = 4;
    /** Ticks between warming steps. */
    public static final int STEP = 20;
    /** How far around the Incubator it counts animals to see if it's too crowded to hatch more. */
    public static final int CROWD_RADIUS = 8;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    /** Ticks each egg has been warming. */
    private final int[] progress = new int[SLOTS];
    private final IItemHandler itemHandler = new EggItemHandler();
    private int clock;

    public IncubatorBlockEntity(BlockPos pos, BlockState state) {
        super(ChickenCoop.INCUBATOR_BLOCK_ENTITY.get(), pos, state);
    }

    /** What is in each spot. Don't change the stacks. */
    public NonNullList<ItemStack> items() {
        return items;
    }

    /** For hoppers and pipes: they can put eggs in, one to a spot. Hatching eggs can't be taken out by them. */
    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    /** How many eggs are warming. */
    public int eggCount() {
        int count = 0;
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                count++;
            }
        }
        return count;
    }

    /** Ticks left until the egg closest to hatching hatches, or 0 with no eggs. */
    public int shortestTimeLeft() {
        int hatchTime = Config.INCUBATOR_HATCH_TIME.get();
        int shortest = Integer.MAX_VALUE;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!items.get(slot).isEmpty()) {
                shortest = Math.min(shortest, Math.max(0, hatchTime - progress[slot]));
            }
        }
        return shortest == Integer.MAX_VALUE ? 0 : shortest;
    }

    /** Whether {@code stack} hatches in an Incubator. */
    public static boolean canHatch(ItemStack stack) {
        return ChickenCoop.hatchesInto(stack) != null;
    }

    /** The first empty spot, or -1 if the Incubator is full. */
    public int freeSlot() {
        for (int slot = 0; slot < SLOTS; slot++) {
            if (items.get(slot).isEmpty()) {
                return slot;
            }
        }
        return -1;
    }

    /** Puts one of {@code stack} in the first empty spot, if it hatches. Doesn't change {@code stack}: returns whether one went in. */
    public boolean add(ItemStack stack) {
        int slot = freeSlot();
        if (slot < 0 || !canHatch(stack)) {
            return false;
        }
        items.set(slot, stack.copyWithCount(1));
        progress[slot] = 0;
        changed();
        return true;
    }

    /** Takes every egg out, unhatched, and returns them. */
    public List<ItemStack> takeAll() {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!items.get(slot).isEmpty()) {
                taken.add(items.get(slot));
                items.set(slot, ItemStack.EMPTY);
                progress[slot] = 0;
            }
        }
        if (!taken.isEmpty()) {
            changed();
        }
        return taken;
    }

    /** Called every tick on the server. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, IncubatorBlockEntity incubator) {
        if (++incubator.clock >= STEP) {
            incubator.clock = 0;
            incubator.warm(STEP);
        }
    }

    /**
     * Warms every egg for {@code ticks} ticks. Eggs that have warmed long enough hatch, unless the
     * Incubator is crowded by the animals they'd hatch into, or there's no room for a chick to step out.
     * Returns how many hatched.
     */
    public int warm(int ticks) {
        if (!(level instanceof ServerLevel serverLevel) || eggCount() == 0) {
            return 0;
        }
        int hatchTime = Config.INCUBATOR_HATCH_TIME.get();
        int hatched = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack egg = items.get(slot);
            EntityType<?> type = ChickenCoop.hatchesInto(egg);
            if (egg.isEmpty() || type == null) {
                continue;
            }
            // A ready egg keeps warm until there's room for one more, then hatches straight away.
            progress[slot] = Math.min(hatchTime, progress[slot] + ticks);
            if (progress[slot] >= hatchTime && !isCrowded(serverLevel, type) && hatch(serverLevel, egg, type)) {
                items.set(slot, ItemStack.EMPTY);
                progress[slot] = 0;
                hatched++;
            }
        }
        if (hatched > 0) {
            changed();
        } else {
            setChanged();
        }
        return hatched;
    }

    /** Whether there are already {@link Config#INCUBATOR_CROWD_LIMIT} of {@code type} within {@link #CROWD_RADIUS} blocks. */
    public boolean isCrowded(Level level, EntityType<?> type) {
        AABB around = new AABB(worldPosition).inflate(CROWD_RADIUS);
        return level.getEntities(type, around, Entity::isAlive).size() >= Config.INCUBATOR_CROWD_LIMIT.get();
    }

    /** Whether the Incubator is crowded by the animal any of its eggs would hatch into. */
    public boolean isCrowded() {
        if (level == null) {
            return false;
        }
        for (ItemStack egg : items) {
            EntityType<?> type = ChickenCoop.hatchesInto(egg);
            if (type != null && isCrowded(level, type)) {
                return true;
            }
        }
        return false;
    }

    /** Hatches a baby {@code type} from {@code egg} in front of the Incubator. Returns false if there was no room for it. */
    private boolean hatch(ServerLevel level, ItemStack egg, EntityType<?> type) {
        Entity baby = type.create(level);
        if (baby == null) {
            return false;
        }
        Vec3 spot = spawnSpot(level, type);
        if (spot == null) {
            baby.discard();
            return false;
        }
        baby.moveTo(spot.x, spot.y, spot.z, level.random.nextFloat() * 360.0F, 0.0F);
        if (baby instanceof Mob mob) {
            EventHooks.finalizeMobSpawn(mob, level, level.getCurrentDifficultyAt(BlockPos.containing(spot)), MobSpawnType.BREEDING, null);
        }
        // A Blue or Brown Egg hatches into a chick of the breed that lays them.
        Breeds.hatchedFrom(egg, baby);
        // And a stick insect's into one like the one that laid it.
        StickInsectEggItem.hatchedFrom(egg, baby);
        if (baby instanceof AgeableMob ageable) {
            ageable.setAge(AgeableMob.BABY_START_AGE);
        }
        level.addFreshEntity(baby);
        level.playSound(null, worldPosition, SoundEvents.TURTLE_EGG_HATCH, SoundSource.BLOCKS, 0.7F, 1.2F + level.random.nextFloat() * 0.2F);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, egg), spot.x, spot.y + 0.2, spot.z, 8, 0.1, 0.1, 0.1, 0.05);
        return true;
    }

    /**
     * Where a newly hatched {@code type} steps out: in front of the Incubator if there's room, else
     * beside or behind it, else on top. Null if there's no room anywhere.
     */
    @Nullable
    public Vec3 spawnSpot(Level level, EntityType<?> type) {
        Direction front = getBlockState().hasProperty(IncubatorBlock.FACING) ? getBlockState().getValue(IncubatorBlock.FACING) : Direction.NORTH;
        List<BlockPos> spots = List.of(worldPosition.relative(front), worldPosition.relative(front.getClockWise()),
                worldPosition.relative(front.getCounterClockWise()), worldPosition.relative(front.getOpposite()), worldPosition.above());
        for (BlockPos spot : spots) {
            Vec3 feet = Vec3.atBottomCenterOf(spot);
            if (level.noCollision(type.getSpawnAABB(feet.x, feet.y, feet.z))) {
                return feet;
            }
        }
        return null;
    }

    /** Saves, and updates the eggs shown and the lamp. */
    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState state = getBlockState();
            int count = eggCount();
            if (state.hasProperty(IncubatorBlock.EGGS) && state.getValue(IncubatorBlock.EGGS) != count) {
                level.setBlock(worldPosition, state.setValue(IncubatorBlock.EGGS, count), Block.UPDATE_ALL);
            }
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, true, registries);
        tag.putIntArray("Warmed", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        for (int slot = 0; slot < SLOTS; slot++) {
            items.set(slot, ItemStack.EMPTY);
        }
        ContainerHelper.loadAllItems(tag, items, registries);
        int[] warmed = tag.getIntArray("Warmed");
        for (int slot = 0; slot < SLOTS; slot++) {
            progress[slot] = slot < warmed.length ? Math.max(0, warmed[slot]) : 0;
        }
    }

    /** Four spots, one egg each. Hoppers and pipes can put eggs in; nothing comes out but chicks. */
    private final class EggItemHandler implements IItemHandler {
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
            if (stack.isEmpty() || !items.get(slot).isEmpty() || !canHatch(stack)) {
                return stack;
            }
            if (!simulate) {
                items.set(slot, stack.copyWithCount(1));
                progress[slot] = 0;
                changed();
            }
            return stack.copyWithCount(stack.getCount() - 1);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return canHatch(stack);
        }
    }
}
