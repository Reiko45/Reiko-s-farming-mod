package io.github.reiko45.reikosfarming.den;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A den small animals live in: a chipmunk's burrow, a prairie dog's mound, a Rock Pile of lizards and snakes. It knows who lives
 * there (its residents, in the world or out of it), and holds the animals that have gone in: they leave the world while they're
 * inside, saved here the way a beehive keeps its bees, and come out again when it's their time.
 */
public abstract class DenBlockEntity extends BlockEntity {
    /** How long a den waits for residents that are all out before it gives up on them, in ticks: two days. */
    public static final int FORGET_TIME = 48000;

    /** An animal inside: all of it, saved, and the game time it won't come out before. */
    private record Sleeper(CompoundTag tag, long until) {
        @Nullable
        UUID id() {
            return tag.hasUUID("UUID") ? tag.getUUID("UUID") : null;
        }

        boolean isGrown() {
            return tag.getInt("Age") >= 0;
        }
    }

    private final List<Sleeper> sleepers = new ArrayList<>();
    /** Who lives here, and what each is (the path of its entity type's id). */
    private final Map<UUID, String> residents = new LinkedHashMap<>();
    /** When anyone was last inside, as a game time. */
    private long lastHome;

    protected DenBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** The name its residents are counted by: the path of {@code type}'s id. */
    public static String kindOf(EntityType<?> type) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
    }

    /** How many animals of the kind {@code type} may live here. */
    public abstract int roomFor(EntityType<?> type);

    /** How many animals can be inside at once: by default as many as live here. */
    protected int roomInside() {
        return Integer.MAX_VALUE;
    }

    /** Whether {@code animal} may come in without living here (a prairie dog bolting down the nearest hole). */
    protected boolean takesGuests(Animal animal) {
        return false;
    }

    /** Where animals come out of it, and stand to go in. */
    public Vec3 doorway() {
        return Vec3.atBottomCenterOf(getBlockPos()).add(0.0, doorHeight(), 0.0);
    }

    /** Where an animal walks to, to go in: onto the den itself, unless its doorway's in front of it. */
    public BlockPos approach() {
        return getBlockPos();
    }

    /** How high above the bottom of the block its doorway is: on top of it. */
    protected abstract double doorHeight();

    // --- Residents

    public int residentCount() {
        return residents.size();
    }

    /** How many animals of the kind {@code type} live here. */
    public int residentCount(EntityType<?> type) {
        String kind = kindOf(type);
        return (int) residents.values().stream().filter(kind::equals).count();
    }

    public boolean isResident(UUID id) {
        return residents.containsKey(id);
    }

    public boolean hasRoomFor(EntityType<?> type) {
        return residentCount(type) < roomFor(type);
    }

    /** Makes {@code animal} live here, if there's room for its kind; it leaves any den it had. Returns whether it lives here now. */
    public <T extends Animal & DenDweller> boolean settle(T animal) {
        if (!isResident(animal.getUUID())) {
            if (!hasRoomFor(animal.getType())) {
                return false;
            }
            DenBlockEntity before = animal.den();
            if (before != null && before != this) {
                before.leave(animal.getUUID());
            }
            residents.put(animal.getUUID(), kindOf(animal.getType()));
            if (level != null) {
                lastHome = level.getGameTime();
            }
        }
        animal.setDenPos(getBlockPos());
        setChanged();
        return true;
    }

    /** The animal with {@code id} no longer lives here (it died, or went to live elsewhere). */
    public void leave(UUID id) {
        if (residents.remove(id) != null) {
            setChanged();
        }
    }

    // --- Inside

    /** How many animals are inside now. */
    public int insideCount() {
        return sleepers.size();
    }

    /** How many grown animals are inside now. */
    public int grownInside() {
        return (int) sleepers.stream().filter(Sleeper::isGrown).count();
    }

    public boolean isInside(UUID id) {
        return sleepers.stream().anyMatch(sleeper -> id.equals(sleeper.id()));
    }

    /** What's saved of the grown animals inside (their coats, for a litter to take after). */
    protected List<CompoundTag> grownSleepers() {
        return sleepers.stream().filter(Sleeper::isGrown).map(Sleeper::tag).toList();
    }

    /** Whether {@code animal} may go in now. */
    public boolean canAdmit(Animal animal) {
        return animal.isAlive() && !animal.isPassenger() && !animal.isVehicle() && !isInside(animal.getUUID())
                && sleepers.size() < roomInside() && (isResident(animal.getUUID()) || takesGuests(animal));
    }

    /**
     * {@code animal} goes in: it's saved here and leaves the world. It won't come out before the game time {@code until}, nor till
     * {@link #tickDen} lets it. Returns whether it went in.
     */
    public boolean admit(Animal animal, long until) {
        if (level == null || !canAdmit(animal)) {
            return false;
        }
        CompoundTag saved = new CompoundTag();
        animal.setTarget(null);
        animal.setNoGravity(false);
        onEnter(animal);
        if (!animal.save(saved)) {
            return false;
        }
        saved.remove("Leash");
        saved.remove("Passengers");
        animal.discard();
        sleepers.add(new Sleeper(saved, until));
        lastHome = level.getGameTime();
        insideChanged();
        return true;
    }

    /** Puts a newborn {@code young} straight inside, living here, never having been in the world. Returns whether there was room. */
    protected <T extends Animal & DenDweller> boolean addYoung(T young) {
        if (!hasRoomFor(young.getType())) {
            return false;
        }
        young.setAge(AgeableMob.BABY_START_AGE);
        young.moveTo(doorway());
        residents.put(young.getUUID(), kindOf(young.getType()));
        young.setDenPos(getBlockPos());
        CompoundTag saved = new CompoundTag();
        if (!young.save(saved)) {
            residents.remove(young.getUUID());
            return false;
        }
        sleepers.add(new Sleeper(saved, 0L));
        insideChanged();
        return true;
    }

    /** Lets out everyone whose time has come, at {@code door}. */
    protected List<Animal> releaseReady(ServerLevel level, Vec3 door) {
        long now = level.getGameTime();
        return release(level, door, sleepers.stream().filter(sleeper -> sleeper.until() <= now).toList());
    }

    /** Lets out the first of those whose time has come, at {@code door}, or no one. */
    @Nullable
    protected Animal releaseNext(ServerLevel level, Vec3 door) {
        long now = level.getGameTime();
        List<Animal> out = release(level, door, sleepers.stream().filter(sleeper -> sleeper.until() <= now).limit(1).toList());
        return out.isEmpty() ? null : out.getFirst();
    }

    /** Lets out everyone inside, ready or not: the den's been opened up. */
    public List<Animal> releaseAll(ServerLevel level) {
        return release(level, doorway(), List.copyOf(sleepers));
    }

    private List<Animal> release(ServerLevel level, Vec3 door, List<Sleeper> leaving) {
        List<Animal> out = new ArrayList<>();
        int index = 0;
        for (Sleeper sleeper : leaving) {
            CompoundTag saved = sleeper.tag();
            UUID id = sleeper.id();
            boolean copied = id != null && level.getEntity(id) != null;
            if (copied) {
                // It's about already (a den copied in creative, say): this one is another animal, with a new name.
                saved = saved.copy();
                saved.remove("UUID");
            }
            Entity entity = EntityType.loadEntityRecursive(saved, level, loaded -> loaded);
            if (!(entity instanceof Animal animal)) {
                if (entity != null) {
                    entity.discard();
                }
                sleepers.remove(sleeper);
                continue;
            }
            // A little apart from one another, so they don't come out in a heap.
            double angle = index++ * 2.4;
            double spread = leaving.size() > 1 ? 0.2 : 0.0;
            animal.moveTo(door.x + Math.cos(angle) * spread, door.y, door.z + Math.sin(angle) * spread,
                    level.getRandom().nextFloat() * 360.0F, 0.0F);
            animal.setDeltaMovement(Vec3.ZERO);
            if (!level.addFreshEntity(animal)) {
                continue;
            }
            sleepers.remove(sleeper);
            if (copied && animal instanceof DenDweller dweller) {
                dweller.setDenPos(null);
            }
            out.add(animal);
        }
        if (!out.isEmpty()) {
            lastHome = level.getGameTime();
            insideChanged();
        }
        return out;
    }

    /** {@code animal} is about to go in (it hasn't been saved yet): what it's carrying can be taken off it. */
    protected void onEnter(Animal animal) {
    }

    /** Someone went in or came out: saves it. */
    protected void insideChanged() {
        setChanged();
    }

    /** Whether there's room over the den for an animal to come out. */
    public boolean doorIsClear(Level level) {
        Vec3 door = doorway();
        return level.noCollision(AABB.ofSize(door.add(0.0, 0.26, 0.0), 0.4, 0.5, 0.4));
    }

    /** Gives up on residents that have been gone two whole days. Called once a second by the dens' own ticks. */
    protected void forgetTheLost(ServerLevel level) {
        if (residents.isEmpty() || !sleepers.isEmpty() || level.getGameTime() - lastHome <= FORGET_TIME) {
            return;
        }
        lastHome = level.getGameTime();
        if (residents.keySet().removeIf(id -> level.getEntity(id) == null)) {
            setChanged();
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag inside = new ListTag();
        for (Sleeper sleeper : sleepers) {
            CompoundTag entry = new CompoundTag();
            entry.put("Animal", sleeper.tag());
            entry.putLong("Until", sleeper.until());
            inside.add(entry);
        }
        tag.put("Inside", inside);
        ListTag living = new ListTag();
        residents.forEach((id, kind) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Id", id);
            entry.putString("Kind", kind);
            living.add(entry);
        });
        tag.put("Residents", living);
        tag.putLong("LastHome", lastHome);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        sleepers.clear();
        for (Tag entry : tag.getList("Inside", Tag.TAG_COMPOUND)) {
            CompoundTag sleeper = (CompoundTag) entry;
            sleepers.add(new Sleeper(sleeper.getCompound("Animal"), sleeper.getLong("Until")));
        }
        residents.clear();
        for (Tag entry : tag.getList("Residents", Tag.TAG_COMPOUND)) {
            CompoundTag resident = (CompoundTag) entry;
            if (resident.hasUUID("Id")) {
                residents.put(resident.getUUID("Id"), resident.getString("Kind"));
            }
        }
        lastHome = tag.getLong("LastHome");
    }
}
