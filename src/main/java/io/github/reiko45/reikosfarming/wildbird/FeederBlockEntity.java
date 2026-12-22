package io.github.reiko45.reikosfarming.wildbird;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a feeder for one sort of {@link WildBird} holds: so many servings of its one food, and the birds that come to it. The birds
 * live out in the world; the feeder remembers each by its id and forgets one it hasn't seen for a day.
 */
public abstract class FeederBlockEntity extends BlockEntity {
    /** How long a feeder waits to see a bird of its again before it forgets it, in ticks: a day. */
    public static final int FORGET_TIME = 24000;
    /** How often the feeder looks over its birds, in ticks. */
    public static final int TICK_INTERVAL = 200;

    /** The birds that come here: what kind each is, and when it was last here. */
    private final Map<UUID, Visitor> visitors = new LinkedHashMap<>();
    private int servings;
    private int meals;

    /** One of the birds that come to a feeder. */
    private record Visitor(String kind, long seen) {
    }

    protected FeederBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** How many servings it holds, full. */
    public abstract int capacity();

    /** How many birds come to it. */
    public abstract int maxVisitors();

    /** {@code state}, showing how full it is now. */
    protected abstract BlockState shown(BlockState state);

    // --- The food

    public int servings() {
        return servings;
    }

    public boolean isEmpty() {
        return servings <= 0;
    }

    /** How full it is as a percentage. */
    public int percentFull() {
        return Mth.ceil(servings * 100.0F / capacity());
    }

    /** How full it is in {@code levels} steps, for its model: 0 only when it's empty. */
    protected int level(int levels) {
        return Mth.ceil((float) servings * levels / capacity());
    }

    /** Whether all of {@code amount} more servings would fit. */
    public boolean hasRoomFor(int amount) {
        return servings + amount <= capacity();
    }

    /** Puts {@code amount} servings in (what fits), or with a negative one takes some out. */
    public void add(int amount) {
        servings = Mth.clamp(servings + amount, 0, capacity());
        changed();
    }

    /** {@code bird} has a serving, if there's any. Returns whether it did. */
    public boolean feed(WildBird bird) {
        if (isEmpty()) {
            return false;
        }
        meals++;
        saw(bird);
        add(-1);
        return true;
    }

    /** How many meals its birds have had here, all told. */
    public int meals() {
        return meals;
    }

    // --- The birds

    public int visitorCount() {
        return visitors.size();
    }

    public boolean hasRoom() {
        return visitors.size() < maxVisitors();
    }

    /** Whether {@code bird} comes here. */
    public boolean isHomeOf(WildBird bird) {
        return visitors.containsKey(bird.getUUID());
    }

    /** Makes {@code bird} one of this feeder's birds, if there's room. Returns whether it is now. */
    public boolean takeIn(WildBird bird) {
        if (!isHomeOf(bird) && !hasRoom()) {
            return false;
        }
        visitors.put(bird.getUUID(), new Visitor(bird.kindName(), now()));
        bird.setHome(getBlockPos());
        setChanged();
        return true;
    }

    /** {@code bird} is about: it's still one of this feeder's. */
    public void saw(WildBird bird) {
        if (visitors.containsKey(bird.getUUID())) {
            visitors.put(bird.getUUID(), new Visitor(bird.kindName(), now()));
            setChanged();
        }
    }

    /** The bird {@code id} doesn't come here any more (it died, or flew off). */
    public void forget(UUID id) {
        if (visitors.remove(id) != null) {
            setChanged();
        }
    }

    /** Its birds by kind, "2 of these, 1 of that", from the lang keys {@code prefix + kind + .one/.many}. Empty if it has none. */
    public MutableComponent describeBirds(String prefix) {
        Map<String, Integer> counts = new TreeMap<>();
        visitors.values().forEach(visitor -> counts.merge(visitor.kind(), 1, Integer::sum));
        MutableComponent list = Component.empty();
        counts.forEach((kind, count) -> {
            if (!list.getSiblings().isEmpty()) {
                list.append(", ");
            }
            list.append(Component.translatable(prefix + kind + (count == 1 ? ".one" : ".many"), count));
        });
        return list;
    }

    // --- Ticking

    public static void serverTick(Level level, BlockPos pos, BlockState state, FeederBlockEntity feeder) {
        if ((level.getGameTime() + pos.asLong()) % TICK_INTERVAL == 0) {
            feeder.lookOverBirds();
        }
    }

    /** Forgets the birds it hasn't seen for a day. */
    public void lookOverBirds() {
        long now = now();
        if (visitors.values().removeIf(visitor -> now - visitor.seen() > FORGET_TIME)) {
            setChanged();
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
        if (!getType().isValid(state)) {
            return;
        }
        BlockState shown = shown(state);
        if (shown != state) {
            level.setBlock(getBlockPos(), shown, Block.UPDATE_ALL);
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Servings", servings);
        tag.putInt("Meals", meals);
        ListTag birds = new ListTag();
        visitors.forEach((id, visitor) -> {
            CompoundTag bird = new CompoundTag();
            bird.put("Id", NbtUtils.createUUID(id));
            bird.putString("Kind", visitor.kind());
            bird.putLong("Seen", visitor.seen());
            birds.add(bird);
        });
        tag.put("Visitors", birds);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        servings = Mth.clamp(tag.getInt("Servings"), 0, capacity());
        meals = tag.getInt("Meals");
        visitors.clear();
        for (Tag entry : tag.getList("Visitors", Tag.TAG_COMPOUND)) {
            CompoundTag bird = (CompoundTag) entry;
            if (bird.contains("Id")) {
                visitors.put(NbtUtils.loadUUID(bird.get("Id")), new Visitor(bird.getString("Kind"), bird.getLong("Seen")));
            }
        }
    }
}
