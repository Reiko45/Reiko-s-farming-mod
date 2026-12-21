package io.github.reiko45.reikosfarming.hedgehog;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HayBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A Hedgehog House's insides: the hedgehog that lives there and any hoglets of hers (asleep inside by day, saved here the way
 * a beehive keeps its bees, or out foraging by night), the leaves or straw they sleep in, and how many crops' bugs its
 * hedgehog has eaten.
 */
public class HedgehogHouseBlockEntity extends BlockEntity {
    /** How much bedding fits, in handfuls (a bale is {@value #HANDFULS_PER_BALE}). */
    public static final int BEDDING_CAPACITY = 9;
    /** Handfuls of bedding a hay or straw bale is worth. */
    public static final int HANDFULS_PER_BALE = 9;
    /** The most hoglets that sleep in with their mother. */
    public static final int MAX_HOGLETS = 4;
    /** How long a house waits for a hedgehog that's out before it gives up on it, in ticks: a day. */
    public static final int FORGET_TIME = 24000;

    /** The hedgehogs asleep inside, saved; empty when they're out (or there are none). */
    private final List<CompoundTag> sleepers = new ArrayList<>();
    /** The grown hedgehog that lives here, inside or out; null for an empty house. */
    @Nullable
    private UUID resident;
    /** When its hedgehog last went out, as a game time. */
    private long wentOut;
    /** The last night its hedgehog came home from, so it uses up one handful of bedding a day. */
    private long lastNightSlept = Long.MIN_VALUE;
    private int bedding;
    private int bugsEaten;

    public HedgehogHouseBlockEntity(BlockPos pos, BlockState state) {
        super(Hedgehogs.HOUSE_BLOCK_ENTITY.get(), pos, state);
    }

    // --- Who lives here

    /** Whether a hedgehog lives here, asleep inside or out foraging. */
    public boolean hasResident() {
        return resident != null;
    }

    /** Whether no hedgehog lives here yet and it's bedded, ready for one to move in. */
    public boolean isVacant() {
        return resident == null && bedding > 0;
    }

    /** Whether anyone is asleep inside. */
    public boolean isOccupied() {
        return !sleepers.isEmpty();
    }

    /** Whether its own hedgehog is asleep inside. */
    public boolean isResidentInside() {
        return resident != null && sleepers.stream().anyMatch(tag -> tag.hasUUID("UUID") && resident.equals(tag.getUUID("UUID")));
    }

    /** How many hoglets are asleep inside. */
    public int hogletsInside() {
        return (int) sleepers.stream().filter(tag -> !(tag.hasUUID("UUID") && tag.getUUID("UUID").equals(resident))).count();
    }

    /** Whether {@code hedgehog} is the grown hedgehog that lives here. */
    public boolean isHomeOf(HedgehogEntity hedgehog) {
        return hedgehog.getUUID().equals(resident);
    }

    @Nullable
    public UUID resident() {
        return resident;
    }

    public int bedding() {
        return bedding;
    }

    public int bugsEaten() {
        return bugsEaten;
    }

    /** Makes grown {@code hedgehog} live here (out and about for now), if no other does. Returns whether it does now. */
    public boolean takeIn(HedgehogEntity hedgehog) {
        if (hedgehog.isBaby() || resident != null && !isHomeOf(hedgehog)) {
            return false;
        }
        resident = hedgehog.getUUID();
        wentOut = level != null ? level.getGameTime() : 0L;
        hedgehog.setHome(getBlockPos());
        setChanged();
        return true;
    }

    /** The house no longer has a hedgehog (it died, or never came back). Any hoglets asleep inside stay till dusk. */
    public void forgetResident() {
        resident = null;
        setChanged();
    }

    /** Whether {@code hedgehog} may come in to sleep: the one that lives here, or a hoglet whose home this is, with room. */
    public boolean canAdmit(HedgehogEntity hedgehog) {
        if (!hedgehog.isAlive()) {
            return false;
        }
        if (isHomeOf(hedgehog)) {
            return !isResidentInside();
        }
        return hedgehog.isBaby() && getBlockPos().equals(hedgehog.getHome()) && hogletsInside() < MAX_HOGLETS;
    }

    /**
     * {@code hedgehog} comes home at dawn and goes in: it's saved in the house and leaves the world. The first time its own
     * hedgehog comes home after a night out, it beds down in a handful of the bedding. Returns whether it went in.
     */
    public boolean admit(HedgehogEntity hedgehog) {
        if (level == null || !canAdmit(hedgehog)) {
            return false;
        }
        boolean own = isHomeOf(hedgehog);
        CompoundTag saved = new CompoundTag();
        hedgehog.stopRiding();
        hedgehog.ejectPassengers();
        hedgehog.uncurl();
        if (!hedgehog.save(saved)) {
            return false;
        }
        saved.remove("Leash");
        saved.remove("Passengers");
        hedgehog.discard();
        sleepers.add(saved);
        if (own) {
            long night = Hedgehogs.nightOf(level); // the night it's coming home from (the count moves on at dusk)
            if (night != lastNightSlept && bedding > 0) {
                bedding--;
            }
            lastNightSlept = night;
        }
        level.playSound(null, getBlockPos(), SoundEvents.AZALEA_LEAVES_PLACE, SoundSource.NEUTRAL, 0.6F, 1.2F);
        changed();
        return true;
    }

    /**
     * Lets everyone asleep inside out, in front of the tunnel: the hedgehog that lives here and her hoglets. Returns them (none
     * if there were none, or they couldn't come out).
     */
    public List<HedgehogEntity> release(ServerLevel level) {
        List<HedgehogEntity> out = new ArrayList<>();
        if (sleepers.isEmpty()) {
            return out;
        }
        Direction facing = getBlockState().hasProperty(HedgehogHouseBlock.FACING) ? getBlockState().getValue(HedgehogHouseBlock.FACING)
                : Direction.NORTH;
        Vec3 door = Hedgehogs.doorOf(getBlockPos(), facing);
        int count = sleepers.size();
        int index = 0;
        for (CompoundTag tag : List.copyOf(sleepers)) {
            // Side by side across the tunnel's mouth.
            double spread = (index++ - (count - 1) * 0.5) * 0.3;
            CompoundTag saved = tag;
            if (saved.hasUUID("UUID") && level.getEntity(saved.getUUID("UUID")) != null) {
                // A copy of it is about already (a house copied in creative, say): this one gets a new name.
                saved = saved.copy();
                saved.remove("UUID");
            }
            Entity entity = EntityType.loadEntityRecursive(saved, level, loaded -> loaded);
            if (!(entity instanceof HedgehogEntity hedgehog)) {
                if (entity != null) {
                    entity.discard();
                }
                sleepers.remove(tag);
                continue;
            }
            hedgehog.moveTo(door.x + facing.getStepZ() * spread, door.y, door.z + facing.getStepX() * spread, facing.toYRot(), 0.0F);
            hedgehog.setDeltaMovement(Vec3.ZERO);
            if (!level.addFreshEntity(hedgehog)) {
                continue;
            }
            sleepers.remove(tag);
            hedgehog.setHome(getBlockPos());
            out.add(hedgehog);
        }
        wentOut = level.getGameTime();
        changed();
        return out;
    }

    /** Its hedgehog, out at night, ate the bugs off a crop. */
    public void recordMeal() {
        bugsEaten++;
        setChanged();
    }

    // --- Bedding

    /** Whether {@code stack} beds a house: leaves or straw. */
    public static boolean isBedding(ItemStack stack) {
        return stack.is(Hedgehogs.BEDDING);
    }

    /** How many handfuls of bedding one of {@code stack} is: {@value #HANDFULS_PER_BALE} for a bale, else one. */
    public static int handfulsIn(ItemStack stack) {
        return stack.getItem() instanceof BlockItem block && block.getBlock() instanceof HayBlock ? HANDFULS_PER_BALE : 1;
    }

    /** Beds the house with as much of {@code stack} as fits, and only whole bales. Returns how many items went in. */
    public int insertBedding(ItemStack stack, boolean simulate) {
        if (!isBedding(stack)) {
            return 0;
        }
        int each = handfulsIn(stack);
        int count = Math.max(0, Math.min(stack.getCount(), (BEDDING_CAPACITY - bedding) / each));
        if (count > 0 && !simulate) {
            setBedding(bedding + count * each);
        }
        return count;
    }

    public void setBedding(int amount) {
        bedding = Mth.clamp(amount, 0, BEDDING_CAPACITY);
        changed();
    }

    // --- Each tick

    /**
     * Once a second: at night whoever's asleep inside comes out to forage (with room at the door); a house whose hedgehog has
     * been out a whole day without coming home gives up on it.
     */
    public static void serverTick(Level level, BlockPos pos, BlockState state, HedgehogHouseBlockEntity house) {
        if (level.getGameTime() % 20 != 0 || !(level instanceof ServerLevel server)) {
            return;
        }
        house.tick(server, Hedgehogs.isNight(level));
    }

    /** One second of the house's life, at night or by day. */
    public void tick(ServerLevel level, boolean night) {
        if (isOccupied()) {
            if (night && doorIsClear(level)) {
                for (HedgehogEntity out : release(level)) {
                    if (isHomeOf(out)) {
                        out.playSound(Hedgehogs.SNUFFLE.get(), 0.8F, out.getVoicePitch());
                    }
                }
            }
        } else if (resident != null && level.getGameTime() - wentOut > FORGET_TIME) {
            forgetResident();
        }
    }

    /** Whether there's room in front of the tunnel for a hedgehog to come out. */
    public boolean doorIsClear(Level level) {
        Direction facing = getBlockState().getValue(HedgehogHouseBlock.FACING);
        BlockPos front = getBlockPos().relative(facing);
        return level.getBlockState(front).getCollisionShape(level, front).isEmpty();
    }

    /** Saves, and shows the bedding and whether anyone's asleep in the tunnel. Not while the house is being broken. */
    private void changed() {
        setChanged();
        if (level == null || level.isClientSide() || isRemoved()) {
            return;
        }
        BlockState state = level.getBlockState(getBlockPos());
        if (state.is(Hedgehogs.HOUSE.get())) {
            BlockState shown = state.setValue(HedgehogHouseBlock.BEDDED, bedding > 0).setValue(HedgehogHouseBlock.OCCUPIED, isOccupied());
            if (shown != state) {
                level.setBlock(getBlockPos(), shown, 3);
            }
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!sleepers.isEmpty()) {
            ListTag list = new ListTag();
            list.addAll(sleepers);
            tag.put("Sleepers", list);
        }
        if (resident != null) {
            tag.putUUID("Resident", resident);
        }
        tag.putLong("WentOut", wentOut);
        if (lastNightSlept != Long.MIN_VALUE) {
            tag.putLong("LastNight", lastNightSlept);
        }
        tag.putInt("Bedding", bedding);
        tag.putInt("BugsEaten", bugsEaten);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        sleepers.clear();
        for (Tag entry : tag.getList("Sleepers", Tag.TAG_COMPOUND)) {
            sleepers.add((CompoundTag) entry);
        }
        resident = tag.hasUUID("Resident") ? tag.getUUID("Resident") : null;
        wentOut = tag.getLong("WentOut");
        lastNightSlept = tag.contains("LastNight") ? tag.getLong("LastNight") : Long.MIN_VALUE;
        bedding = Mth.clamp(tag.getInt("Bedding"), 0, BEDDING_CAPACITY);
        bugsEaten = tag.getInt("BugsEaten");
    }
}
