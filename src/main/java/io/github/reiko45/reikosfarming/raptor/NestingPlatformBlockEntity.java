package io.github.reiko45.reikosfarming.raptor;

import io.github.reiko45.reikosfarming.raptor.RaptorEntity.Kind;
import io.github.reiko45.reikosfarming.swallow.SwallowNestBlock.Brood;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A Nesting Platform's nest: the pair of hawks or eagles that lives there, how many sticks they've built it up with, their eggs or
 * chicks, and what's lying in it for whoever climbs up: moulted feathers, and the fish a fed bald eagle leaves. The birds live out
 * in the world; the nest remembers each by its id, and forgets one it hasn't seen for a day.
 */
public class NestingPlatformBlockEntity extends BlockEntity {
    /** How many birds live on a platform: a pair. */
    public static final int MAX_BIRDS = 2;
    /** How many sticks a finished nest takes: only then does the pair lay. */
    public static final int MAX_STICKS = 9;
    /** How long a nest waits to see a bird of its again before it gives up on it, in ticks: a day. */
    public static final int FORGET_TIME = 24000;
    /** How often the nest is looked at, in ticks. */
    public static final int TICK_INTERVAL = 20;
    /** The chance each morning that a pair with a finished, empty nest lays, once they've rested since the last brood. */
    public static final double LAY_CHANCE = 0.5;
    /** How many days a pair rests between one brood fledging and laying the next. */
    public static final int DAYS_BETWEEN_BROODS = 3;
    /** How many meals each chick needs to fledge (a fish is worth two). */
    public static final int FEEDS_PER_CHICK = 4;
    /** The chance each morning that each bird living here has moulted a feather into the nest. */
    public static final double MOULT_CHANCE = 0.35;
    /** How many feathers and how many fish lie in a nest at most. */
    public static final int MAX_FEATHERS = 4;
    public static final int MAX_FISH = 3;

    /** What the birds of a nest have caught. */
    public enum Catch {
        MOUSE, MOLE, FISH
    }

    /** The birds that live here, and when each was last seen. */
    private final Map<UUID, Long> members = new LinkedHashMap<>();
    /** What kind they are; the last kind that lived here, once they've gone. */
    private Kind kind = Kind.RED_TAILED_HAWK;
    private int sticks;
    private Brood brood = Brood.NONE;
    private int broodSize;
    /** Meals the chicks have had. */
    private int fed;
    /** The day the eggs were laid. */
    private long laidOn = -1L;
    private long lastBroodDay = -1L;
    /** The last day the morning's work was done. */
    private long lastMorning = -1L;
    /** The feathers and fish lying in the nest. */
    private final List<ItemStack> litter = new ArrayList<>();
    private final int[] caught = new int[Catch.values().length];

    public NestingPlatformBlockEntity(BlockPos pos, BlockState state) {
        super(Raptors.NESTING_PLATFORM_BLOCK_ENTITY.get(), pos, state);
    }

    // --- Who lives here

    /** How many birds live here: none, one, or a pair. */
    public int residentCount() {
        return members.size();
    }

    public boolean hasRoom() {
        return members.size() < MAX_BIRDS;
    }

    /** What kind of bird lives here (or did last). */
    public Kind kind() {
        return kind;
    }

    public boolean isHomeOf(RaptorEntity bird) {
        return members.containsKey(bird.getUUID());
    }

    /** Whether {@code bird} would move in: there's room, and the bird here (if there's one) is of its kind. */
    public boolean wouldTake(RaptorEntity bird) {
        return isHomeOf(bird) || hasRoom() && (members.isEmpty() || kind == bird.kind());
    }

    /** Makes {@code bird} live here, if there's room. Returns whether it lives here now. */
    public boolean takeIn(RaptorEntity bird) {
        if (!wouldTake(bird)) {
            return false;
        }
        if (!isHomeOf(bird) && members.isEmpty()) {
            // Newly settled: they'll want a day before they lay.
            lastBroodDay = day() - DAYS_BETWEEN_BROODS + 1;
        }
        kind = bird.kind();
        members.put(bird.getUUID(), now());
        bird.setHome(getBlockPos());
        setChanged();
        return true;
    }

    /** {@code bird} is about: it still lives here. */
    public void saw(RaptorEntity bird) {
        if (members.replace(bird.getUUID(), now()) != null) {
            setChanged();
        }
    }

    /** The bird {@code id} no longer lives here (it died, or never came home). */
    public void forget(UUID id) {
        if (members.remove(id) != null) {
            setChanged();
        }
    }

    /** Where {@code bird} sits on the nest: side by side with its mate, or in the middle on its own. */
    public Vec3 seat(RaptorEntity bird) {
        BlockPos pos = getBlockPos();
        double top = pos.getY() + NestingPlatformBlock.top(getBlockState());
        double side = 0.0;
        if (members.size() > 1) {
            side = members.keySet().iterator().next().equals(bird.getUUID()) ? -0.28 : 0.28;
        }
        return new Vec3(pos.getX() + 0.5 + side, top, pos.getZ() + 0.5);
    }

    // --- The nest

    public int sticks() {
        return sticks;
    }

    /** Adds up to {@code count} sticks to the nest. Returns how many went on. */
    public int addSticks(int count) {
        int added = Math.min(count, MAX_STICKS - sticks);
        if (added <= 0) {
            return 0;
        }
        sticks += added;
        changed();
        return added;
    }

    /** What's lying in the nest: feathers and fish (don't change it). */
    public List<ItemStack> litter() {
        return litter;
    }

    /** Takes everything that's lying in the nest. */
    public List<ItemStack> takeLitter() {
        List<ItemStack> taken = List.copyOf(litter);
        litter.clear();
        setChanged();
        return taken;
    }

    /** An eagle leaves {@code fish} on the nest, if there's room for it. Returns whether it did. */
    public boolean leaveFish(ItemStack fish) {
        int there = litter.stream().filter(stack -> !stack.is(Raptors.FEATHERS)).mapToInt(ItemStack::getCount).sum();
        if (fish.isEmpty() || there >= MAX_FISH) {
            return false;
        }
        drop(fish.copyWithCount(1));
        return true;
    }

    /** One of the birds moults a feather into the nest, if there aren't {@value #MAX_FEATHERS} there already. */
    public boolean moult() {
        int there = litter.stream().filter(stack -> stack.is(Raptors.FEATHERS)).mapToInt(ItemStack::getCount).sum();
        if (there >= MAX_FEATHERS) {
            return false;
        }
        drop(new ItemStack(kind.isEagle() ? Raptors.EAGLE_FEATHER.get() : Raptors.HAWK_FEATHER.get()));
        return true;
    }

    private void drop(ItemStack stack) {
        for (ItemStack there : litter) {
            if (ItemStack.isSameItemSameComponents(there, stack)) {
                there.grow(stack.getCount());
                setChanged();
                return;
            }
        }
        litter.add(stack);
        setChanged();
    }

    public void recordCatch(Catch what) {
        caught[what.ordinal()]++;
        setChanged();
    }

    /** How many of {@code what} its birds have caught, all told. */
    public int caught(Catch what) {
        return caught[what.ordinal()];
    }

    // --- The brood

    public Brood brood() {
        return brood;
    }

    public boolean hasBrood() {
        return brood != Brood.NONE;
    }

    public boolean hasChicks() {
        return brood == Brood.CHICKS;
    }

    public int broodSize() {
        return hasBrood() ? broodSize : 0;
    }

    /** How far the chicks are towards fledging, as a percentage. */
    public int chickGrowth() {
        return hasChicks() ? Mth.clamp(fed * 100 / Math.max(1, broodSize * FEEDS_PER_CHICK), 0, 100) : 0;
    }

    /** The pair lays {@code eggs} in the finished, empty nest. Returns whether they did. */
    public boolean layEggs(int eggs) {
        if (hasBrood() || members.size() < MAX_BIRDS || sticks < MAX_STICKS) {
            return false;
        }
        brood = Brood.EGGS;
        broodSize = Math.max(1, eggs);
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
        changed();
        return true;
    }

    /** A parent brings the chicks {@code meals}. Returns whether there were chicks to feed. */
    public boolean feed(int meals) {
        if (!hasChicks() || meals <= 0) {
            return false;
        }
        fed += meals;
        setChanged();
        return true;
    }

    /** Whether the chicks have been fed enough to fledge. */
    public boolean readyToFledge() {
        return hasChicks() && fed >= broodSize * FEEDS_PER_CHICK;
    }

    /** The chicks fledge: each flies as a young bird, and goes off to find a platform of its own. Returns them. */
    public List<RaptorEntity> fledge(ServerLevel level) {
        List<RaptorEntity> young = new ArrayList<>();
        if (!hasChicks()) {
            return young;
        }
        Vec3 top = Vec3.atBottomCenterOf(getBlockPos()).add(0.0, NestingPlatformBlock.top(getBlockState()) + 0.1, 0.0);
        for (int i = 0; i < broodSize; i++) {
            RaptorEntity fledgling = Raptors.typeOf(kind).create(level);
            if (fledgling == null) {
                break;
            }
            fledgling.moveTo(top.x, top.y + i * 0.4, top.z, level.random.nextFloat() * 360.0F, 0.0F);
            fledgling.finalizeSpawn(level, level.getCurrentDifficultyAt(getBlockPos()), MobSpawnType.BREEDING, null);
            fledgling.setKind(kind);
            fledgling.setYoung(true);
            if (level.addFreshEntity(fledgling)) {
                young.add(fledgling);
            }
        }
        brood = Brood.NONE;
        broodSize = 0;
        fed = 0;
        lastBroodDay = day();
        level.playSound(null, getBlockPos(), Raptors.RAPTOR_CHICK.get(), SoundSource.NEUTRAL, 1.0F, 0.8F);
        changed();
        return young;
    }

    /**
     * Once each day: eggs laid on an earlier day hatch; a grown pair with a finished, empty nest that has rested
     * {@value #DAYS_BETWEEN_BROODS} days since its last brood lays {@value #LAY_CHANCE} of the time (hawks two or three eggs,
     * eagles one or two); and each bird may have moulted a feather into the nest.
     */
    public void morning(ServerLevel level, RandomSource random) {
        long today = day();
        if (today == lastMorning) {
            return;
        }
        lastMorning = today;
        for (int i = 0; i < members.size(); i++) {
            if (random.nextDouble() < MOULT_CHANCE) {
                moult();
            }
        }
        if (brood == Brood.EGGS && laidOn < today) {
            hatch();
        } else if (brood == Brood.NONE && isGrownPair(level) && today - lastBroodDay >= DAYS_BETWEEN_BROODS && random.nextDouble() < LAY_CHANCE) {
            layEggs((kind.isEagle() ? 1 : 2) + random.nextInt(2));
        }
        setChanged();
    }

    /** Whether two grown birds live here, both of them about. */
    private boolean isGrownPair(ServerLevel level) {
        return members.size() == MAX_BIRDS
                && members.keySet().stream().allMatch(id -> level.getEntity(id) instanceof RaptorEntity bird && !bird.isYoung());
    }

    // --- Each second

    public static void serverTick(Level level, BlockPos pos, BlockState state, NestingPlatformBlockEntity nest) {
        if ((level.getGameTime() + pos.asLong()) % TICK_INTERVAL == 0 && level instanceof ServerLevel server) {
            nest.tick(server, Raptors.isOutTime(server));
        }
    }

    /** One second of the nest's life: by day the morning's work and well-fed chicks fledging. Birds gone a whole day are given up on. */
    public void tick(ServerLevel level, boolean outTime) {
        long now = level.getGameTime();
        if (members.values().removeIf(seen -> now - seen > FORGET_TIME)) {
            setChanged();
        }
        if (!outTime) {
            return;
        }
        morning(level, level.random);
        if (readyToFledge()) {
            fledge(level);
        } else if (hasChicks() && level.random.nextInt(20) == 0) {
            level.playSound(null, getBlockPos(), Raptors.RAPTOR_CHICK.get(), SoundSource.NEUTRAL, 0.6F, 1.0F + level.random.nextFloat() * 0.2F);
        }
    }

    private long now() {
        return level != null ? level.getGameTime() : 0L;
    }

    private long day() {
        return level != null ? level.getDayTime() / 24000L : 0L;
    }

    /** Saves, and shows the sticks and the brood. Not while the nest is being broken. */
    private void changed() {
        setChanged();
        if (level == null || level.isClientSide() || isRemoved()) {
            return;
        }
        BlockState state = level.getBlockState(getBlockPos());
        if (!state.is(Raptors.NESTING_PLATFORM.get())) {
            return;
        }
        BlockState shown = state.setValue(NestingPlatformBlock.NEST, nestLevel(sticks)).setValue(NestingPlatformBlock.BROOD, brood);
        if (shown != state) {
            level.setBlock(getBlockPos(), shown, Block.UPDATE_ALL);
        }
    }

    /** How built up a nest of {@code sticks} looks, 0 (bare boards) to 3 (finished). */
    public static int nestLevel(int sticks) {
        return Mth.ceil(sticks * 3.0F / MAX_STICKS);
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag birds = new ListTag();
        members.forEach((id, seen) -> {
            CompoundTag member = new CompoundTag();
            member.put("Id", NbtUtils.createUUID(id));
            member.putLong("Seen", seen);
            birds.add(member);
        });
        tag.put("Members", birds);
        tag.putString("Kind", kind.getSerializedName());
        tag.putInt("Sticks", sticks);
        tag.putString("Brood", brood.getSerializedName());
        tag.putInt("BroodSize", broodSize);
        tag.putInt("Fed", fed);
        tag.putLong("LaidOn", laidOn);
        tag.putLong("LastBroodDay", lastBroodDay);
        tag.putLong("LastMorning", lastMorning);
        ListTag lying = new ListTag();
        litter.forEach(stack -> lying.add(stack.save(registries)));
        tag.put("Litter", lying);
        tag.putIntArray("Caught", caught);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        members.clear();
        for (Tag entry : tag.getList("Members", Tag.TAG_COMPOUND)) {
            CompoundTag member = (CompoundTag) entry;
            if (member.contains("Id")) {
                members.put(NbtUtils.loadUUID(member.get("Id")), member.getLong("Seen"));
            }
        }
        kind = Kind.byName(tag.getString("Kind"));
        sticks = Mth.clamp(tag.getInt("Sticks"), 0, MAX_STICKS);
        brood = Brood.byName(tag.getString("Brood"));
        broodSize = tag.getInt("BroodSize");
        fed = tag.getInt("Fed");
        laidOn = tag.contains("LaidOn") ? tag.getLong("LaidOn") : -1L;
        lastBroodDay = tag.contains("LastBroodDay") ? tag.getLong("LastBroodDay") : -1L;
        lastMorning = tag.contains("LastMorning") ? tag.getLong("LastMorning") : -1L;
        litter.clear();
        for (Tag entry : tag.getList("Litter", Tag.TAG_COMPOUND)) {
            ItemStack stack = ItemStack.parseOptional(registries, (CompoundTag) entry);
            if (!stack.isEmpty()) {
                litter.add(stack);
            }
        }
        int[] counts = tag.getIntArray("Caught");
        Arrays.fill(caught, 0);
        System.arraycopy(counts, 0, caught, 0, Math.min(counts.length, caught.length));
    }

    /** For game tests: the last day a brood fledged (or the birds moved in). */
    public void setLastBroodDay(long day) {
        lastBroodDay = day;
    }

    /** For game tests: the day the eggs were laid. */
    public void setLaidOn(long day) {
        laidOn = day;
    }

    /** For game tests: the last day the morning's work was done. */
    public void setLastMorning(long day) {
        lastMorning = day;
    }
}
