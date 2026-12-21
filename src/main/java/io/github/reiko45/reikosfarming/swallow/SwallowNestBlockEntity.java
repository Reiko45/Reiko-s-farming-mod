package io.github.reiko45.reikosfarming.swallow;

import io.github.reiko45.reikosfarming.swallow.SwallowNestBlock.Brood;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * A Swallow Nest's insides: the pair of barn swallows that lives there (roosting inside at night and in the rain, saved here
 * the way a beehive keeps its bees, or out hunting by day), the eggs or chicks in the cup, and how many flies they've caught.
 */
public class SwallowNestBlockEntity extends BlockEntity {
    /** How many swallows a nest holds: a pair. */
    public static final int MAX_SWALLOWS = 2;
    /** How long a nest waits for a swallow that's out before it gives up on it, in ticks: a day. */
    public static final int FORGET_TIME = 24000;
    /** How often the nest is looked at, in ticks. */
    public static final int TICK_INTERVAL = 20;
    /** The chance each morning that a pair with an empty nest lays a clutch, once they've rested a day since the last brood. */
    public static final double LAY_CHANCE = 0.5;
    /** How many days a pair rests between one brood fledging and laying the next. */
    public static final int DAYS_BETWEEN_BROODS = 1;
    /** How many beakfuls of bugs each chick needs to fledge. */
    public static final int FEEDS_PER_CHICK = 8;
    /** The fewest and most eggs in a clutch. */
    public static final int MIN_CLUTCH = 3;
    public static final int MAX_CLUTCH = 5;

    /** The swallows that live here, and when each last went out (or came in). */
    private final Map<UUID, Long> members = new LinkedHashMap<>();
    /** The swallows roosting inside, saved. */
    private final List<CompoundTag> inside = new ArrayList<>();
    private Brood brood = Brood.NONE;
    private int broodSize;
    /** Beakfuls of bugs the chicks have had. */
    private int fed;
    /** The day the eggs were laid. */
    private long laidOn = -1L;
    /** The last day a brood fledged (or the nest was taken), so the pair rests before laying again. */
    private long lastBroodDay = -1L;
    /** The last day the morning's work was done. */
    private long lastMorning = -1L;
    private int fliesCaught;

    public SwallowNestBlockEntity(BlockPos pos, BlockState state) {
        super(BarnSwallows.SWALLOW_NEST_BLOCK_ENTITY.get(), pos, state);
    }

    // --- Who lives here

    /** How many swallows live here, inside or out: none, one, or a pair. */
    public int residentCount() {
        return members.size();
    }

    public int insideCount() {
        return inside.size();
    }

    public boolean hasRoom() {
        return members.size() < MAX_SWALLOWS;
    }

    public boolean isHomeOf(BarnSwallowEntity swallow) {
        return members.containsKey(swallow.getUUID());
    }

    /**
     * Whether the nest has a roof over it (something solid somewhere above, not open sky), as swallows want: the eaves, a porch,
     * a barn's rafters.
     */
    public boolean hasRoof(Level level) {
        BlockPos pos = getBlockPos();
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) > pos.getY() + 1;
    }

    public Direction facing() {
        return getBlockState().getValue(SwallowNestBlock.FACING);
    }

    /** Makes {@code swallow} live here (out and about for now), if there's room. Returns whether it lives here now. */
    public boolean takeIn(BarnSwallowEntity swallow) {
        if (!isHomeOf(swallow) && !hasRoom()) {
            return false;
        }
        if (!isHomeOf(swallow) && members.isEmpty()) {
            // A new pair: they'll want a day to settle in before they lay.
            lastBroodDay = day();
        }
        members.put(swallow.getUUID(), now());
        swallow.setHome(getBlockPos());
        swallow.setYoung(false);
        setChanged();
        return true;
    }

    /** The swallow {@code id} no longer lives here (it died, or never came home). */
    public void forget(UUID id) {
        if (members.remove(id) != null) {
            inside.removeIf(saved -> saved.hasUUID("UUID") && saved.getUUID("UUID").equals(id));
            changed();
        }
    }

    /** {@code swallow} comes home and goes in to roost: it's saved here and leaves the world. Returns whether it went in. */
    public boolean admit(BarnSwallowEntity swallow) {
        if (level == null || !swallow.isAlive() || !isHomeOf(swallow) && !takeIn(swallow)) {
            return false;
        }
        // Whatever it was carrying goes to the chicks.
        feed(swallow.dropBeakful());
        swallow.stopRiding();
        swallow.ejectPassengers();
        CompoundTag saved = new CompoundTag();
        if (!swallow.save(saved)) {
            return false;
        }
        saved.remove("Leash");
        saved.remove("Passengers");
        swallow.discard();
        inside.add(saved);
        members.put(swallow.getUUID(), now());
        level.playSound(null, getBlockPos(), BarnSwallows.SWALLOW_TWITTER.get(), SoundSource.NEUTRAL, 0.3F, 1.2F);
        changed();
        return true;
    }

    /** Lets the first swallow inside out in front of the nest. Returns it, or null if none could come out. */
    @Nullable
    public BarnSwallowEntity release(ServerLevel level) {
        if (inside.isEmpty() || !doorIsClear(level)) {
            return null;
        }
        BarnSwallowEntity swallow = letOut(level, inside.remove(0));
        changed();
        return swallow;
    }

    @Nullable
    private BarnSwallowEntity letOut(ServerLevel level, CompoundTag data) {
        CompoundTag saved = data;
        if (saved.hasUUID("UUID") && level.getEntity(saved.getUUID("UUID")) != null) {
            // A copy of it is about already (a nest copied in creative, say): this one gets a new name.
            saved = saved.copy();
            saved.remove("UUID");
        }
        Entity entity = EntityType.loadEntityRecursive(saved, level, loaded -> loaded);
        if (!(entity instanceof BarnSwallowEntity swallow)) {
            if (entity != null) {
                entity.discard();
            }
            return null;
        }
        Direction facing = facing();
        Vec3 door = BarnSwallows.doorOf(getBlockPos(), facing);
        swallow.moveTo(door.x, door.y - swallow.getBbHeight() * 0.5, door.z, facing.toYRot(), 0.0F);
        swallow.setDeltaMovement(facing.getStepX() * 0.2, 0.05, facing.getStepZ() * 0.2);
        if (!level.addFreshEntity(swallow)) {
            return null;
        }
        UUID was = data.hasUUID("UUID") ? data.getUUID("UUID") : null;
        if (was != null && !was.equals(swallow.getUUID())) {
            members.remove(was);
        }
        if (members.containsKey(swallow.getUUID()) || hasRoom()) {
            members.put(swallow.getUUID(), level.getGameTime());
            swallow.setHome(getBlockPos());
        } else {
            swallow.setHome(null);
        }
        return swallow;
    }

    /** Whether there's room in front of the nest for a swallow to come out. */
    public boolean doorIsClear(Level level) {
        BlockPos front = getBlockPos().relative(facing());
        return level.getBlockState(front).getCollisionShape(level, front).isEmpty();
    }

    // --- The brood

    public Brood brood() {
        return brood;
    }

    public int broodSize() {
        return brood == Brood.NONE ? 0 : broodSize;
    }

    public int fed() {
        return fed;
    }

    /** How far the chicks are towards fledging, as a percentage. */
    public int chickGrowth() {
        return brood == Brood.CHICKS ? Mth.clamp(fed * 100 / Math.max(1, broodSize * FEEDS_PER_CHICK), 0, 100) : 0;
    }

    /** The pair lays a clutch of {@code eggs} in the empty nest. Returns whether they did. */
    public boolean layEggs(int eggs) {
        if (brood != Brood.NONE || members.size() < MAX_SWALLOWS) {
            return false;
        }
        brood = Brood.EGGS;
        broodSize = Mth.clamp(eggs, 1, MAX_CLUTCH);
        fed = 0;
        laidOn = day();
        changed();
        return true;
    }

    /** The eggs hatch into chicks. Returns whether there were eggs to hatch. */
    public boolean hatch() {
        if (brood != Brood.EGGS) {
            return false;
        }
        brood = Brood.CHICKS;
        fed = 0;
        if (level != null) {
            level.playSound(null, getBlockPos(), BarnSwallows.SWALLOW_TWITTER.get(), SoundSource.NEUTRAL, 0.4F, 1.8F);
        }
        changed();
        return true;
    }

    /** A parent brings the chicks {@code beakfuls} of bugs. Returns whether there were chicks to feed. */
    public boolean feed(int beakfuls) {
        if (brood != Brood.CHICKS || beakfuls <= 0) {
            return false;
        }
        fed += beakfuls;
        setChanged();
        return true;
    }

    /** Whether the chicks have been fed enough to fledge. */
    public boolean readyToFledge() {
        return brood == Brood.CHICKS && fed >= broodSize * FEEDS_PER_CHICK;
    }

    /**
     * The chicks fledge: each comes out as a young swallow, which goes off to find an empty nest of its own. Returns them (fewer
     * if there's no room in front of the nest for some).
     */
    public List<BarnSwallowEntity> fledge(ServerLevel level) {
        List<BarnSwallowEntity> young = new ArrayList<>();
        if (brood != Brood.CHICKS) {
            return young;
        }
        Direction facing = facing();
        Vec3 door = BarnSwallows.doorOf(getBlockPos(), facing);
        for (int i = 0; i < broodSize; i++) {
            BarnSwallowEntity fledgling = BarnSwallows.ENTITY.get().create(level);
            if (fledgling == null) {
                break;
            }
            fledgling.moveTo(door.x + (level.random.nextDouble() - 0.5) * 0.4, door.y - fledgling.getBbHeight() * 0.5,
                    door.z + (level.random.nextDouble() - 0.5) * 0.4, facing.toYRot(), 0.0F);
            fledgling.finalizeSpawn(level, level.getCurrentDifficultyAt(getBlockPos()), MobSpawnType.BREEDING, null);
            fledgling.setYoung(true);
            fledgling.setDeltaMovement(facing.getStepX() * 0.25, 0.1, facing.getStepZ() * 0.25);
            if (level.addFreshEntity(fledgling)) {
                young.add(fledgling);
            }
        }
        brood = Brood.NONE;
        broodSize = 0;
        fed = 0;
        lastBroodDay = day();
        level.playSound(null, getBlockPos(), BarnSwallows.SWALLOW_TWITTER.get(), SoundSource.NEUTRAL, 0.6F, 1.5F);
        changed();
        return young;
    }

    /**
     * Once each day, as the swallows come out: eggs laid on an earlier day hatch; a pair with an empty nest that has rested
     * {@value #DAYS_BETWEEN_BROODS} day since its last brood lays a clutch {@value #LAY_CHANCE} of the time.
     */
    public void morning(ServerLevel level, RandomSource random) {
        long today = day();
        if (today == lastMorning) {
            return;
        }
        lastMorning = today;
        if (brood == Brood.EGGS && laidOn < today) {
            hatch();
        } else if (brood == Brood.NONE && members.size() >= MAX_SWALLOWS && today - lastBroodDay >= DAYS_BETWEEN_BROODS
                && random.nextDouble() < LAY_CHANCE) {
            layEggs(MIN_CLUTCH + random.nextInt(MAX_CLUTCH - MIN_CLUTCH + 1));
        }
        setChanged();
    }

    /** One of its swallows caught the flies off an animal. */
    public void recordCatch() {
        fliesCaught++;
        setChanged();
    }

    public int fliesCaught() {
        return fliesCaught;
    }

    /** The nest is being broken: its swallows are let out to find another, and its chicks fledge early. */
    public void abandon(ServerLevel level) {
        for (CompoundTag data : inside) {
            BarnSwallowEntity swallow = letOut(level, data);
            if (swallow != null) {
                swallow.setHome(null);
            }
        }
        inside.clear();
        if (brood == Brood.CHICKS) {
            fledge(level);
        }
        brood = Brood.NONE;
    }

    // --- Each second

    public static void serverTick(Level level, BlockPos pos, BlockState state, SwallowNestBlockEntity nest) {
        if ((level.getGameTime() + pos.asLong()) % TICK_INTERVAL == 0 && level instanceof ServerLevel server) {
            nest.tick(server, BarnSwallows.isOutTime(server));
        }
    }

    /**
     * One second of the nest's life: in fine weather by day its swallows come out (the morning's laying and hatching done
     * first), and well-fed chicks fledge. Swallows gone a whole day are given up on.
     */
    public void tick(ServerLevel level, boolean outTime) {
        if (outTime) {
            morning(level, level.random);
            if (readyToFledge()) {
                fledge(level);
            }
            BarnSwallowEntity out = release(level);
            if (out != null) {
                out.playSound(BarnSwallows.SWALLOW_TWITTER.get(), 0.6F, out.getVoicePitch());
            }
        }
        long now = level.getGameTime();
        List<UUID> lost = new ArrayList<>();
        members.forEach((id, since) -> {
            boolean in = inside.stream().anyMatch(saved -> saved.hasUUID("UUID") && saved.getUUID("UUID").equals(id));
            if (!in && now - since > FORGET_TIME && level.getEntity(id) == null) {
                lost.add(id);
            }
        });
        lost.forEach(this::forget);
    }

    private long now() {
        return level != null ? level.getGameTime() : 0L;
    }

    private long day() {
        return level != null ? level.getDayTime() / 24000L : 0L;
    }

    /** Saves, and shows the swallows and the brood in the cup. Not while the nest is being broken. */
    private void changed() {
        setChanged();
        if (level == null || level.isClientSide() || isRemoved()) {
            return;
        }
        BlockState state = level.getBlockState(getBlockPos());
        if (!state.is(BarnSwallows.SWALLOW_NEST.get())) {
            return;
        }
        BlockState shown = state.setValue(SwallowNestBlock.BIRDS, !inside.isEmpty()).setValue(SwallowNestBlock.BROOD, brood);
        if (shown != state) {
            level.setBlock(getBlockPos(), shown, Block.UPDATE_ALL);
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag swallows = new ListTag();
        members.forEach((id, since) -> {
            CompoundTag member = new CompoundTag();
            member.put("Id", NbtUtils.createUUID(id));
            member.putLong("Since", since);
            swallows.add(member);
        });
        tag.put("Members", swallows);
        ListTag roosting = new ListTag();
        roosting.addAll(inside);
        tag.put("Inside", roosting);
        tag.putString("Brood", brood.getSerializedName());
        tag.putInt("BroodSize", broodSize);
        tag.putInt("Fed", fed);
        tag.putLong("LaidOn", laidOn);
        tag.putLong("LastBroodDay", lastBroodDay);
        tag.putLong("LastMorning", lastMorning);
        tag.putInt("FliesCaught", fliesCaught);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        members.clear();
        for (Tag entry : tag.getList("Members", Tag.TAG_COMPOUND)) {
            CompoundTag member = (CompoundTag) entry;
            if (member.contains("Id")) {
                members.put(NbtUtils.loadUUID(member.get("Id")), member.getLong("Since"));
            }
        }
        inside.clear();
        for (Tag entry : tag.getList("Inside", Tag.TAG_COMPOUND)) {
            inside.add((CompoundTag) entry);
        }
        brood = Brood.byName(tag.getString("Brood"));
        broodSize = tag.getInt("BroodSize");
        fed = tag.getInt("Fed");
        laidOn = tag.contains("LaidOn") ? tag.getLong("LaidOn") : -1L;
        lastBroodDay = tag.contains("LastBroodDay") ? tag.getLong("LastBroodDay") : -1L;
        lastMorning = tag.contains("LastMorning") ? tag.getLong("LastMorning") : -1L;
        fliesCaught = tag.getInt("FliesCaught");
    }
}
