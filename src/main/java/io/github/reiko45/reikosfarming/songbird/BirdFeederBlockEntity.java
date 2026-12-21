package io.github.reiko45.reikosfarming.songbird;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.songbird.SongbirdEntity.Species;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * What a Bird Feeder holds: up to a stack of one bird food, the songbirds that come to it (up to {@value #MAX_VISITORS}), when they
 * last ate there, and how many crops' bugs they've eaten round it. The birds themselves live out in the world; the feeder
 * remembers each by its id and forgets one it hasn't seen for a day.
 */
public class BirdFeederBlockEntity extends BlockEntity {
    /** How many songbirds come to one feeder. */
    public static final int MAX_VISITORS = 6;
    /** How much food a feeder holds. */
    public static final int CAPACITY = 64;
    /** How long a feeder waits to see a bird of its again before it forgets it, in ticks: a day. */
    public static final int FORGET_TIME = 24000;
    /** How often the feeder looks over its birds, in ticks. */
    public static final int TICK_INTERVAL = 200;
    private static final long NEVER = Long.MIN_VALUE;

    /** The birds that come here: what kind each is, and when it was last here. */
    private final Map<UUID, Visitor> visitors = new LinkedHashMap<>();
    private final IItemHandler itemHandler = new FoodHandler();
    private ItemStack food = ItemStack.EMPTY;
    private long lastMeal = NEVER;
    private int pestsEaten;
    private int meals;

    /** One of the birds that come to a feeder. */
    private record Visitor(Species species, long seen) {
    }

    public BirdFeederBlockEntity(BlockPos pos, BlockState state) {
        super(Songbirds.BIRD_FEEDER_BLOCK_ENTITY.get(), pos, state);
    }

    /** For hoppers and pipes: bird food goes in. Nothing comes out. */
    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    // --- The food

    /** What's in the feeder (don't change it). */
    public ItemStack food() {
        return food;
    }

    /** Whether {@code stack} would go in: bird food, the same as what's in it already (if anything). */
    public boolean accepts(ItemStack stack) {
        return !stack.isEmpty() && stack.is(Songbirds.FEEDER_FOOD) && (food.isEmpty() || ItemStack.isSameItemSameComponents(food, stack));
    }

    /** Puts as much of {@code stack} in as there's room for; returns what's left over (all of it if it isn't bird food). */
    public ItemStack fill(ItemStack stack) {
        if (!accepts(stack)) {
            return stack;
        }
        int room = CAPACITY - food.getCount();
        int added = Math.min(room, stack.getCount());
        if (added <= 0) {
            return stack;
        }
        if (food.isEmpty()) {
            food = stack.copyWithCount(added);
        } else {
            food.grow(added);
        }
        changed();
        ItemStack left = stack.copy();
        left.shrink(added);
        return left;
    }

    /** Takes all the food out. */
    public ItemStack empty() {
        ItemStack taken = food;
        food = ItemStack.EMPTY;
        changed();
        return taken;
    }

    /** Whether there's food in it that {@code species} eats. */
    public boolean suits(Species species) {
        return !food.isEmpty() && food.is(species.food());
    }

    /** How full it is, 0 (empty) to 3 (full), for its model. */
    public static int fillLevel(int count) {
        if (count <= 0) {
            return 0;
        }
        return count <= CAPACITY / 4 ? 1 : count <= CAPACITY * 5 / 8 ? 2 : 3;
    }

    /**
     * {@code bird} eats a bite here: one of the food, if it's food for its kind. Returns whether it did. The feeder notes the meal
     * (the birds have eaten here today, so they sing round it).
     */
    public boolean feed(SongbirdEntity bird) {
        if (!suits(bird.species())) {
            return false;
        }
        food.shrink(1);
        if (food.isEmpty()) {
            food = ItemStack.EMPTY;
        }
        meals++;
        lastMeal = now();
        saw(bird);
        changed();
        return true;
    }

    /** Whether a bird has eaten here in the last day. */
    public boolean visitedToday(Level level) {
        return lastMeal != NEVER && level.getGameTime() - lastMeal < AnimalCare.DAY;
    }

    /** How many meals its birds have eaten here, all told. */
    public int meals() {
        return meals;
    }

    /** For game tests: when a bird last ate here. */
    public void setLastMeal(long time) {
        lastMeal = time;
    }

    // --- The birds

    public int visitorCount() {
        return visitors.size();
    }

    /** How many more birds could come here. */
    public int room() {
        return MAX_VISITORS - visitors.size();
    }

    public boolean hasRoom() {
        return room() > 0;
    }

    /** How many of its birds are of {@code species}. */
    public int count(Species species) {
        return (int) visitors.values().stream().filter(visitor -> visitor.species() == species).count();
    }

    /** How many of its birds are of each kind. */
    public Map<Species, Integer> counts() {
        Map<Species, Integer> counts = new EnumMap<>(Species.class);
        for (Visitor visitor : visitors.values()) {
            counts.merge(visitor.species(), 1, Integer::sum);
        }
        return counts;
    }

    /** Whether {@code bird} comes here. */
    public boolean isHomeOf(SongbirdEntity bird) {
        return visitors.containsKey(bird.getUUID());
    }

    /** Makes {@code bird} one of this feeder's birds, if there's room. Returns whether it is now. */
    public boolean takeIn(SongbirdEntity bird) {
        if (!isHomeOf(bird) && !hasRoom()) {
            return false;
        }
        visitors.put(bird.getUUID(), new Visitor(bird.species(), now()));
        bird.setHome(getBlockPos());
        setChanged();
        return true;
    }

    /** {@code bird} is about: it's still one of this feeder's. */
    public void saw(SongbirdEntity bird) {
        if (visitors.containsKey(bird.getUUID())) {
            visitors.put(bird.getUUID(), new Visitor(bird.species(), now()));
            setChanged();
        }
    }

    /** The bird {@code id} doesn't come here any more (it died, or flew off). */
    public void forget(UUID id) {
        if (visitors.remove(id) != null) {
            setChanged();
        }
    }

    public int pestsEaten() {
        return pestsEaten;
    }

    /** One of its birds picked the bugs off a crop. */
    public void recordPests() {
        pestsEaten++;
        setChanged();
    }

    /**
     * Where a bird stands to eat: on the rim of the tray, on the side nearest {@code from}. The tray is open on all four sides
     * between the corner posts.
     */
    public Vec3 perch(Vec3 from) {
        BlockPos pos = getBlockPos();
        double trayTop = BirdFeederBlock.trayTop(getBlockState());
        Vec3 centre = new Vec3(pos.getX() + 0.5, pos.getY() + trayTop, pos.getZ() + 0.5);
        double dx = from.x - centre.x;
        double dz = from.z - centre.z;
        if (Math.abs(dx) > Math.abs(dz)) {
            return centre.add(Math.signum(dx) * 0.3, 0.0, 0.0);
        }
        return centre.add(0.0, 0.0, dz == 0.0 ? 0.3 : Math.signum(dz) * 0.3);
    }

    // --- Ticking

    public static void serverTick(Level level, BlockPos pos, BlockState state, BirdFeederBlockEntity feeder) {
        if ((level.getGameTime() + pos.asLong()) % TICK_INTERVAL != 0) {
            return;
        }
        long now = level.getGameTime();
        if (feeder.visitors.values().removeIf(visitor -> now - visitor.seen() > FORGET_TIME)) {
            feeder.setChanged();
        }
    }

    private long now() {
        return level == null ? 0L : level.getGameTime();
    }

    /** Saves, and shows how full it is. Not while it's being broken. */
    private void changed() {
        setChanged();
        if (level == null || level.isClientSide() || isRemoved()) {
            return;
        }
        BlockState state = level.getBlockState(getBlockPos());
        int fill = fillLevel(food.getCount());
        if (state.is(Songbirds.BIRD_FEEDER.get()) && state.getValue(BirdFeederBlock.FOOD) != fill) {
            level.setBlock(getBlockPos(), state.setValue(BirdFeederBlock.FOOD, fill), Block.UPDATE_ALL);
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!food.isEmpty()) {
            tag.put("Food", food.save(registries));
        }
        ListTag birds = new ListTag();
        visitors.forEach((id, visitor) -> {
            CompoundTag bird = new CompoundTag();
            bird.put("Id", NbtUtils.createUUID(id));
            bird.putString("Species", visitor.species().getSerializedName());
            bird.putLong("Seen", visitor.seen());
            birds.add(bird);
        });
        tag.put("Visitors", birds);
        if (lastMeal != NEVER) {
            tag.putLong("LastMeal", lastMeal);
        }
        tag.putInt("Meals", meals);
        tag.putInt("PestsEaten", pestsEaten);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        food = tag.contains("Food") ? ItemStack.parseOptional(registries, tag.getCompound("Food")) : ItemStack.EMPTY;
        visitors.clear();
        for (Tag entry : tag.getList("Visitors", Tag.TAG_COMPOUND)) {
            CompoundTag bird = (CompoundTag) entry;
            if (bird.contains("Id")) {
                visitors.put(NbtUtils.loadUUID(bird.get("Id")), new Visitor(Species.byName(bird.getString("Species")), bird.getLong("Seen")));
            }
        }
        lastMeal = tag.contains("LastMeal") ? tag.getLong("LastMeal") : NEVER;
        meals = tag.getInt("Meals");
        pestsEaten = tag.getInt("PestsEaten");
    }

    /** Bird food goes into slot 0; nothing comes out (empty it by hand). */
    private final class FoodHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == 0 ? food : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot != 0 || !accepts(stack)) {
                return stack;
            }
            if (simulate) {
                int added = Math.min(CAPACITY - food.getCount(), stack.getCount());
                ItemStack left = stack.copy();
                left.shrink(Math.max(0, added));
                return left;
            }
            return fill(stack);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return CAPACITY;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && stack.is(Songbirds.FEEDER_FOOD);
        }
    }
}
