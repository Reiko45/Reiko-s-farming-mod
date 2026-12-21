package io.github.reiko45.reikosfarming.beaver;

import java.util.ArrayList;
import java.util.HashMap;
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
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

/**
 * A Beaver Lodge's insides: the family that lives there (asleep inside by day, saved here the way a beehive keeps its bees, or
 * out working at night), the timber they've gathered for the dam, the level their pond is to rise to, and how much they've
 * done: dam sections built, trees felled, water let in and the wetland grown.
 */
public class BeaverLodgeBlockEntity extends BlockEntity {
    /** The most beavers in a family. */
    public static final int MAX_FAMILY = 6;
    /** The most timber a lodge keeps, in dam sections. */
    public static final int MAX_TIMBER = 64;
    /** How long a lodge waits for a beaver that's out before it gives up on it, in ticks: two days. */
    public static final int FORGET_TIME = 48000;
    /** How many spots of the pond fill each second once the dams are done. */
    public static final int FILL_PER_SECOND = 2;
    /** How long a beaver has to do a job it took on before another may, in ticks. */
    public static final int CLAIM_TIME = 900;
    /** The chance each second of the night that something comes up in a finished pond's wetland, and the most that do. */
    public static final double WETLAND_CHANCE = 0.02;
    public static final int MAX_WETLAND = 10;
    /** How long a worked-out plan is trusted before it's worked out again, in ticks. */
    private static final int PLAN_TIME = 20;

    /** A night's job for a beaver: build a dam section, or fell a tree for timber. */
    public enum JobType { DAM, FELL }

    public record Job(JobType type, BlockPos target) {
    }

    private final List<CompoundTag> sleepers = new ArrayList<>();
    /** The beavers that live here, and when each was last seen home. */
    private final Map<UUID, Long> residents = new LinkedHashMap<>();
    /** Jobs taken on, by where, and till when. Not saved. */
    private final Map<Long, Long> claims = new HashMap<>();
    private int timber;
    private int damsBuilt;
    private int treesFelled;
    private int filled;
    private int wetland;
    /** The level the pond is raised to: one above the water the lodge was set in. Unset till worked out. */
    private int pondLevel = Integer.MIN_VALUE;
    @Nullable
    private BeaverPonds.Plan plan;
    private long planTime = Long.MIN_VALUE;

    public BeaverLodgeBlockEntity(BlockPos pos, BlockState state) {
        super(Beavers.LODGE_BLOCK_ENTITY.get(), pos, state);
    }

    // --- Where it stands

    /** Whether it stands in water. A lodge out of the water is no home for beavers. */
    public boolean isWet() {
        BlockState state = getBlockState();
        return state.hasProperty(BeaverLodgeBlock.WATERLOGGED) && state.getValue(BeaverLodgeBlock.WATERLOGGED);
    }

    /** Whether the level its pond is raised to has been worked out (it can't be for a lodge sunk below the surface). */
    public boolean hasPondLevel() {
        return pondLevel != Integer.MIN_VALUE;
    }

    public int pondLevel() {
        return pondLevel;
    }

    // --- Who lives here

    public int residentCount() {
        return residents.size();
    }

    /** Whether no beavers live here yet and it stands in water, ready for a family to move in. */
    public boolean isVacant() {
        return residents.isEmpty() && isWet();
    }

    /** Whether anyone is asleep inside. */
    public boolean isOccupied() {
        return !sleepers.isEmpty();
    }

    public int asleepInside() {
        return sleepers.size();
    }

    public boolean isHomeOf(BeaverEntity beaver) {
        return residents.containsKey(beaver.getUUID());
    }

    public boolean hasRoom() {
        return residents.size() < MAX_FAMILY;
    }

    /** Makes {@code beaver} one of the family here, if there's room and the lodge stands in water. Returns whether it is now. */
    public boolean takeIn(BeaverEntity beaver) {
        if (!isHomeOf(beaver) && (!hasRoom() || !isWet())) {
            return false;
        }
        residents.put(beaver.getUUID(), level != null ? level.getGameTime() : 0L);
        beaver.setHome(getBlockPos());
        setChanged();
        return true;
    }

    /** {@code beaver} is no longer one of the family (it died, or never came home). */
    public void forget(UUID beaver) {
        if (residents.remove(beaver) != null) {
            setChanged();
        }
    }

    /** {@code beaver}, one of the family, is about: the lodge won't give up on it. */
    public void saw(BeaverEntity beaver) {
        if (level != null && residents.containsKey(beaver.getUUID())) {
            residents.put(beaver.getUUID(), level.getGameTime());
        }
    }

    private boolean isInside(UUID beaver) {
        return sleepers.stream().anyMatch(tag -> tag.hasUUID("UUID") && beaver.equals(tag.getUUID("UUID")));
    }

    /** Whether {@code beaver} may come in to sleep: one of the family, not inside already. */
    public boolean canAdmit(BeaverEntity beaver) {
        return beaver.isAlive() && isHomeOf(beaver) && !isInside(beaver.getUUID());
    }

    /** {@code beaver} comes home at dawn and goes in: it's saved in the lodge and leaves the world. Returns whether it went in. */
    public boolean admit(BeaverEntity beaver) {
        if (level == null || !canAdmit(beaver)) {
            return false;
        }
        CompoundTag saved = new CompoundTag();
        beaver.stopRiding();
        beaver.ejectPassengers();
        beaver.setAsleep(false);
        if (!beaver.save(saved)) {
            return false;
        }
        saved.remove("Leash");
        saved.remove("Passengers");
        beaver.discard();
        sleepers.add(saved);
        residents.put(beaver.getUUID(), level.getGameTime());
        level.playSound(null, getBlockPos(), net.minecraft.sounds.SoundEvents.GENERIC_SPLASH, SoundSource.NEUTRAL, 0.4F, 1.2F);
        changed();
        return true;
    }

    /** Lets everyone asleep inside out, into the water round the lodge. Returns them. */
    public List<BeaverEntity> release(ServerLevel level) {
        List<BeaverEntity> out = new ArrayList<>();
        if (sleepers.isEmpty()) {
            return out;
        }
        List<Vec3> doors = doors(level);
        int index = 0;
        for (CompoundTag tag : List.copyOf(sleepers)) {
            CompoundTag saved = tag;
            if (saved.hasUUID("UUID") && level.getEntity(saved.getUUID("UUID")) != null) {
                saved = saved.copy();
                saved.remove("UUID");
            }
            Entity entity = EntityType.loadEntityRecursive(saved, level, loaded -> loaded);
            if (!(entity instanceof BeaverEntity beaver)) {
                if (entity != null) {
                    entity.discard();
                }
                sleepers.remove(tag);
                continue;
            }
            Vec3 door = doors.get(index++ % doors.size());
            beaver.moveTo(door.x, door.y, door.z, level.getRandom().nextFloat() * 360.0F, 0.0F);
            beaver.setDeltaMovement(Vec3.ZERO);
            if (!level.addFreshEntity(beaver)) {
                continue;
            }
            sleepers.remove(tag);
            residents.put(beaver.getUUID(), level.getGameTime());
            beaver.setHome(getBlockPos());
            out.add(beaver);
        }
        changed();
        return out;
    }

    /** Where beavers come up out of the lodge: in the water (or failing that, on open ground) beside it. */
    private List<Vec3> doors(Level level) {
        List<Vec3> doors = new ArrayList<>();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos at = getBlockPos().relative(side);
            if (level.getFluidState(at).is(FluidTags.WATER) || level.getBlockState(at).getCollisionShape(level, at).isEmpty()) {
                doors.add(Vec3.atBottomCenterOf(at));
            }
        }
        if (doors.isEmpty()) {
            doors.add(Vec3.atBottomCenterOf(getBlockPos().above(2)));
        }
        return doors;
    }

    // --- Timber

    public int timber() {
        return timber;
    }

    public void setTimber(int amount) {
        timber = Mth.clamp(amount, 0, MAX_TIMBER);
        setChanged();
    }

    public int damsBuilt() {
        return damsBuilt;
    }

    public int treesFelled() {
        return treesFelled;
    }

    /** How many spots of water the family has let into its pond. */
    public int filled() {
        return filled;
    }

    public int wetland() {
        return wetland;
    }

    /** Takes as many of {@code stack} as there's room for as timber. Returns how many went in. */
    public int insertTimber(ItemStack stack, boolean simulate) {
        int each = Beavers.timberIn(stack);
        if (each <= 0) {
            return 0;
        }
        int count = Math.max(0, Math.min(stack.getCount(), (MAX_TIMBER - timber + each - 1) / each));
        if (count > 0 && !simulate) {
            setTimber(timber + count * each);
        }
        return count;
    }

    // --- The pond

    /** The plan for the family's pond as things stand (worked out again every second at most). */
    public BeaverPonds.Plan plan(Level level) {
        if (!isWet()) {
            return BeaverPonds.Plan.NONE;
        }
        if (!hasPondLevel()) {
            // The pond rises one block above the water the lodge stands in: there must be open air round its crown.
            BlockPos crown = getBlockPos().above();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                FluidState fluid = level.getFluidState(crown.relative(side));
                if (fluid.is(FluidTags.WATER) && fluid.isSource()) {
                    return BeaverPonds.Plan.NONE; // sunk below the surface
                }
            }
            pondLevel = crown.getY();
            setChanged();
        }
        long now = level.getGameTime();
        if (plan == null || now - planTime >= PLAN_TIME || now < planTime) {
            plan = BeaverPonds.plan(level, getBlockPos(), pondLevel, Beavers.radius(), Beavers.pondSize());
            planTime = now;
        }
        return plan;
    }

    private void replan() {
        plan = null;
    }

    /**
     * The next job for {@code beaver}: the nearest dam section no one else is on, if there's timber; or, with none, the nearest
     * tree to fell for it. Null if the dams are done, or there's nothing to build them with.
     */
    @Nullable
    public Job nextJob(ServerLevel level, BeaverEntity beaver) {
        BeaverPonds.Plan plan = plan(level);
        if (!plan.needsDams()) {
            return null;
        }
        long now = level.getGameTime();
        claims.values().removeIf(until -> until < now);
        if (timber > 0) {
            BlockPos best = null;
            for (BlockPos dam : plan.dams()) {
                if (!claims.containsKey(dam.asLong()) && (best == null || dam.distSqr(beaver.blockPosition()) < best.distSqr(beaver.blockPosition()))) {
                    best = dam;
                }
            }
            if (best != null) {
                claims.put(best.asLong(), now + CLAIM_TIME);
                return new Job(JobType.DAM, best);
            }
            return null;
        }
        if (!Beavers.fellTrees()) {
            return null;
        }
        BlockPos tree = Beavers.findTree(level, getBlockPos(), Beavers.radius() + 2);
        if (tree == null || claims.containsKey(tree.asLong())) {
            return null;
        }
        claims.put(tree.asLong(), now + CLAIM_TIME);
        return new Job(JobType.FELL, tree);
    }

    /** {@code beaver} gives up on {@code job}: someone else may take it on. */
    public void release(Job job) {
        claims.remove(job.target().asLong());
    }

    /** {@code job} is done: the dam section is built (using a section's timber) or the tree is felled (giving its logs as timber). */
    public boolean complete(ServerLevel level, Job job) {
        claims.remove(job.target().asLong());
        boolean done = false;
        if (job.type() == JobType.DAM) {
            if (timber > 0 && BeaverPonds.buildDam(level, job.target()) > 0) {
                timber--;
                damsBuilt++;
                done = true;
            }
        } else {
            int logs = Beavers.fell(level, job.target());
            if (logs > 0) {
                timber = Math.min(MAX_TIMBER, timber + logs);
                treesFelled++;
                done = true;
            }
        }
        replan();
        setChanged();
        return done;
    }

    // --- Each tick

    public static void serverTick(Level level, BlockPos pos, BlockState state, BeaverLodgeBlockEntity lodge) {
        if (level.getGameTime() % 20 != 0 || !(level instanceof ServerLevel server)) {
            return;
        }
        lodge.tick(server, Beavers.isNight(level));
    }

    /**
     * One second of the lodge's life: at night the family comes out (with water or room beside it); a beaver away two days is
     * given up on; and while a family lives here, once every dam stands, the pond fills a little, then the wetland grows.
     */
    public void tick(ServerLevel level, boolean night) {
        if (isOccupied() && night) {
            release(level);
        }
        long now = level.getGameTime();
        boolean forgot = residents.entrySet().removeIf(entry -> now - entry.getValue() > FORGET_TIME && !isInside(entry.getKey()));
        if (forgot) {
            setChanged();
        }
        if (residents.isEmpty() || !isWet()) {
            return;
        }
        BeaverPonds.Plan plan = plan(level);
        if (plan.needsDams()) {
            return;
        }
        if (!plan.toFill().isEmpty()) {
            for (int i = 0; i < Math.min(FILL_PER_SECOND, plan.toFill().size()); i++) {
                BeaverPonds.fill(level, plan.toFill().get(i));
                filled++;
            }
            replan();
            setChanged();
        } else if (night && !plan.pond().isEmpty() && wetland < MAX_WETLAND && level.getRandom().nextDouble() < WETLAND_CHANCE
                && BeaverPonds.growWetland(level, plan)) {
            wetland++;
            setChanged();
        }
    }

    /** Fills the whole pond at once, if its dams are done. For tests and the impatient. Returns how many spots it filled. */
    public int fillPond(ServerLevel level) {
        replan();
        BeaverPonds.Plan plan = plan(level);
        if (plan.needsDams()) {
            return 0;
        }
        for (BlockPos at : plan.toFill()) {
            BeaverPonds.fill(level, at);
        }
        filled += plan.toFill().size();
        replan();
        setChanged();
        return plan.toFill().size();
    }

    /** Saves, and shows whether anyone's asleep inside. Not while the lodge is being broken. */
    private void changed() {
        setChanged();
        if (level == null || level.isClientSide() || isRemoved()) {
            return;
        }
        BlockState state = level.getBlockState(getBlockPos());
        if (state.is(Beavers.LODGE.get()) && state.getValue(BeaverLodgeBlock.OCCUPIED) != isOccupied()) {
            level.setBlock(getBlockPos(), state.setValue(BeaverLodgeBlock.OCCUPIED, isOccupied()), 3);
            BlockPos above = getBlockPos().above();
            BlockState crown = level.getBlockState(above);
            if (crown.is(Beavers.LODGE.get())) {
                level.setBlock(above, crown.setValue(BeaverLodgeBlock.OCCUPIED, isOccupied()), 3);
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
        ListTag family = new ListTag();
        for (Map.Entry<UUID, Long> entry : residents.entrySet()) {
            CompoundTag resident = new CompoundTag();
            resident.putUUID("Id", entry.getKey());
            resident.putLong("Seen", entry.getValue());
            family.add(resident);
        }
        tag.put("Family", family);
        tag.putInt("Timber", timber);
        tag.putInt("Dams", damsBuilt);
        tag.putInt("Trees", treesFelled);
        tag.putInt("Filled", filled);
        tag.putInt("Wetland", wetland);
        if (hasPondLevel()) {
            tag.putInt("PondLevel", pondLevel);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        sleepers.clear();
        for (Tag entry : tag.getList("Sleepers", Tag.TAG_COMPOUND)) {
            sleepers.add((CompoundTag) entry);
        }
        residents.clear();
        for (Tag entry : tag.getList("Family", Tag.TAG_COMPOUND)) {
            CompoundTag resident = (CompoundTag) entry;
            if (resident.hasUUID("Id")) {
                residents.put(resident.getUUID("Id"), resident.getLong("Seen"));
            }
        }
        timber = Mth.clamp(tag.getInt("Timber"), 0, MAX_TIMBER);
        damsBuilt = tag.getInt("Dams");
        treesFelled = tag.getInt("Trees");
        filled = tag.getInt("Filled");
        wetland = tag.getInt("Wetland");
        pondLevel = tag.contains("PondLevel") ? tag.getInt("PondLevel") : Integer.MIN_VALUE;
        plan = null;
    }
}
