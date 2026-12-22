package io.github.reiko45.reikosfarming.gardenbug;

import io.github.reiko45.reikosfarming.badger.Badgers;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.insect.GardenInsect;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One of the garden's bugs: a ladybug, a dragonfly, a praying mantis or a cricket. See {@link GardenBugs}.
 *
 * <ul>
 *   <li>It's out at its own time of day ({@link #isOut}); a wild one's gone after that, and one that lives here settles down at home
 *       till it's time again.</li>
 *   <li>It flies from plant to plant and sits on them a while ({@link #perches}).</li>
 *   <li>One that {@linkplain #eatsPests eats pests} makes for any crop within {@code gardenBugRadius} that has them, sits on it and
 *       eats till it's clean, up to {@code gardenBugAppetite} crops a day. It may move into a {@link BugHotelBlock Bug Hotel}, and
 *       then it stays.</li>
 * </ul>
 */
public abstract class GardenBug extends GardenInsect {
    /** How long it takes to clear a crop of pests, in ticks. */
    public static final int EAT_TIME = 60;
    /** How far from where it is it looks for a plant to sit on. */
    private static final int PERCH_RANGE = 5;

    private static final EntityDataAccessor<Byte> DATA_KIND = SynchedEntityData.defineId(GardenBug.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_SETTLED = SynchedEntityData.defineId(GardenBug.class, EntityDataSerializers.BOOLEAN);

    /** The plant it's on, or on its way to; how long it'll sit there yet; and the one it left last. */
    @Nullable
    protected BlockPos perch;
    protected int perchTicks;
    protected int retarget;
    @Nullable
    private BlockPos lastPerch;

    /** The crop it's clearing of pests, or on its way to. */
    @Nullable
    private BlockPos crop;
    private int eatTicks;
    private int cropsToday;
    private long appetiteDay = -1L;

    protected GardenBug(EntityType<? extends GardenBug> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, (byte) 0);
        builder.define(DATA_SETTLED, false);
    }

    // --- What it is

    /** What sort of bug it is, with its kinds. */
    public abstract GardenBugs.Family family();

    /** A wild one's kind. */
    protected abstract int wildKind(ServerLevelAccessor level, RandomSource random);

    /** Which of its family's kinds it is. Works on the client too. */
    public int getKind() {
        int kind = entityData.get(DATA_KIND);
        return kind >= 0 && kind < family().kinds().size() ? kind : 0;
    }

    public void setKind(int kind) {
        entityData.set(DATA_KIND, (byte) (kind >= 0 && kind < family().kinds().size() ? kind : 0));
    }

    public String kindName() {
        return family().kinds().get(getKind());
    }

    @Override
    public ItemStack caughtItem() {
        return new ItemStack(family().item(getKind()));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setKind(wildKind(level, level.getRandom()));
        setHome(blockPosition());
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    /** Whether it's sitting on something, not flying. Works on the client too. */
    public boolean isSettled() {
        return entityData.get(DATA_SETTLED);
    }

    protected void setSettled(boolean settled) {
        entityData.set(DATA_SETTLED, settled);
        if (settled && isNoGravity()) {
            setDeltaMovement(Vec3.ZERO);
        }
    }

    // --- How it lives

    /** Whether this is its time of day, and its weather. */
    public abstract boolean isOut();

    /** The plants it sits on. */
    protected abstract TagKey<Block> perches();

    /** How long it sits on a plant, in ticks. */
    protected abstract int perchTime();

    /** How fast it flies, in blocks a tick. */
    protected abstract double flySpeed();

    /** Whether it eats the pests off crops, and lives in Bug Hotels. */
    public boolean eatsPests() {
        return false;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        boolean out = isOut();
        if (leaveIfOutOfSeason(out) || !(level() instanceof ServerLevel level)) {
            return;
        }
        if (eatsPests() && !isReleased() && (tickCount + getId()) % 100 == 0) {
            moveIntoHotel(level);
        }
        if (out) {
            live(level);
        } else {
            leaveCrop();
            goHome();
        }
    }

    /** What it does when it's out: after pests, if it eats them; else from plant to plant. */
    protected void live(ServerLevel level) {
        if (eatsPests() && huntPests(level)) {
            return;
        }
        if (isSettled()) {
            sit();
            return;
        }
        if (perch != null && !isPerch(perch)) {
            perch = null;
            target = null;
        }
        if (target == null || --retarget <= 0 || perch == null && position().distanceToSqr(target) < 0.1) {
            pickTarget();
        }
        if (target == null) {
            return;
        }
        Vec3 bob = perch != null ? Vec3.ZERO : new Vec3(0.0, Math.sin(tickCount * 0.3 + getId()) * 0.15, 0.0);
        flyTowards(target.add(bob), flySpeed());
        if (perch != null && position().distanceToSqr(target) < 0.04) {
            settleOn(perch);
        }
    }

    /** On a plant: it keeps its place there till it's had enough, or the plant's gone. */
    private void sit() {
        if (perch == null || !isPerch(perch) || --perchTicks <= 0) {
            takeOff();
            return;
        }
        Vec3 spot = perchPoint(perch);
        setPos(spot.x, spot.y, spot.z);
    }

    private void pickTarget() {
        perch = random.nextFloat() < 0.7F ? findPerch() : null;
        target = perch != null ? perchPoint(perch) : wanderTarget(0.6, 2.2);
        retarget = perch != null ? 160 : 40 + random.nextInt(60);
    }

    /** Lands on the plant at {@code pos}. */
    public void settleOn(BlockPos pos) {
        perch = top(pos);
        Vec3 spot = perchPoint(perch);
        setPos(spot.x, spot.y, spot.z);
        perchTicks = perchTime();
        setSettled(true);
    }

    protected void takeOff() {
        lastPerch = perch;
        perch = null;
        target = null;
        setSettled(false);
        setDeltaMovement(new Vec3((random.nextDouble() - 0.5) * 0.15, 0.12, (random.nextDouble() - 0.5) * 0.15));
    }

    /** A plant near it to sit on that it hasn't just left, looked for at a few random spots; or null. */
    @Nullable
    protected BlockPos findPerch() {
        BlockPos centre = blockPosition();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int reach = HOME_RANGE + 2;
        for (int i = 0; i < 24; i++) {
            pos.set(centre.getX() + random.nextInt(PERCH_RANGE * 2 + 1) - PERCH_RANGE, centre.getY() + random.nextInt(6) - 4,
                    centre.getZ() + random.nextInt(PERCH_RANGE * 2 + 1) - PERCH_RANGE);
            if (!pos.equals(lastPerch) && isPerch(pos) && getHome().distSqr(pos) <= reach * reach) {
                return top(pos.immutable());
            }
        }
        return null;
    }

    protected boolean isPerch(BlockPos pos) {
        return level().isLoaded(pos) && level().getBlockState(pos).is(perches());
    }

    /** The top block of a plant: the upper half of a tall one. */
    private BlockPos top(BlockPos pos) {
        BlockState state = level().getBlockState(pos);
        if (state.getBlock() instanceof DoublePlantBlock && state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
                && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER) {
            return pos.above();
        }
        return pos;
    }

    /** Where it sits on the plant at {@code pos}: on top of it, each in its own place. */
    protected Vec3 perchPoint(BlockPos pos) {
        VoxelShape shape = level().getBlockState(pos).getShape(level(), pos);
        double top = shape.isEmpty() ? 0.6 : Math.min(1.0, shape.max(Direction.Axis.Y));
        double angle = getId() * 2.4;
        return new Vec3(pos.getX() + 0.5 + Math.cos(angle) * 0.14, pos.getY() + top - 0.03, pos.getZ() + 0.5 + Math.sin(angle) * 0.14);
    }

    // --- Pests

    /** The crop it's after just now, or null. */
    @Nullable
    public BlockPos crop() {
        return crop;
    }

    private boolean isHungry(ServerLevel level) {
        long day = Badgers.dayOf(level);
        if (day != appetiteDay) {
            appetiteDay = day;
            cropsToday = 0;
        }
        return cropsToday < GardenBugs.appetite();
    }

    private void leaveCrop() {
        if (crop != null) {
            crop = null;
            eatTicks = 0;
            setSettled(false);
        }
    }

    /** Goes after the pests on the nearest crop that has them. Returns whether it's busy with that. */
    private boolean huntPests(ServerLevel level) {
        if (crop == null) {
            if ((tickCount + getId()) % 40 != 0 || !isHungry(level)) {
                return false;
            }
            int reach = GardenBugs.radius();
            crop = CropDiseases.afflictedIn(level, new AABB(blockPosition()).inflate(reach, 4.0, reach), Affliction.PESTS).stream()
                    .filter(pos -> getHome().distSqr(pos) <= (reach + HOME_RANGE) * (reach + HOME_RANGE))
                    .min((a, b) -> Double.compare(a.distSqr(blockPosition()), b.distSqr(blockPosition()))).orElse(null);
            if (crop == null) {
                return false;
            }
            eatTicks = 0;
            perch = null;
            retarget = 400;
            setSettled(false);
        }
        if (CropDiseases.getAffliction(level, crop) != Affliction.PESTS || --retarget <= 0) {
            leaveCrop();
            target = null;
            return false;
        }
        Vec3 spot = perchPoint(crop);
        if (!isSettled()) {
            flyTowards(spot, flySpeed());
            if (position().distanceToSqr(spot) < 0.06) {
                setPos(spot.x, spot.y, spot.z);
                setSettled(true);
            }
            return true;
        }
        eatTicks++;
        if (eatTicks % 15 == 0) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(crop)), getX(), getY() + 0.1, getZ(), 2, 0.1, 0.05,
                    0.1, 0.01);
        }
        if (eatTicks >= EAT_TIME) {
            CropDiseases.cureAndProtect(level, crop, 0L);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, crop.getX() + 0.5, crop.getY() + 0.6, crop.getZ() + 0.5, 6, 0.3, 0.2, 0.3, 0.0);
            playSound(SoundEvents.GENERIC_EAT, 0.15F, 2.0F);
            cropsToday++;
            leaveCrop();
            target = null;
        }
        return true;
    }

    // --- Home

    /** Whether it lives in a Bug Hotel. */
    public boolean livesInHotel() {
        return isReleased() && level().getBlockState(getHome()).is(GardenBugs.BUG_HOTEL);
    }

    /** A wild one moves into a Bug Hotel near it that has room, and stays. Returns whether it did. */
    public boolean moveIntoHotel(ServerLevel level) {
        for (BlockPos hotel : GardenBugs.hotelsNear(level, blockPosition(), GardenBugs.HOTEL_REACH)) {
            if (GardenBugs.guestsOf(level, hotel).size() < BugHotelBlock.ROOM) {
                setHome(hotel);
                setPersistenceRequired();
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.2, getZ(), 4, 0.15, 0.1, 0.15, 0.0);
                return true;
            }
        }
        return false;
    }

    /** Where it waits out the wrong time of day: on the roof of its hotel, or in the grass where it lives. */
    private Vec3 restingPlace() {
        BlockPos home = getHome();
        double angle = getId() * 2.4;
        if (livesInHotel()) {
            return new Vec3(home.getX() + 0.5 + Math.cos(angle) * 0.25, home.getY() + BugHotelBlock.TOP / 16.0, home.getZ() + 0.5 + Math.sin(angle) * 0.25);
        }
        double x = home.getX() + 0.5 + Math.cos(angle) * 0.3;
        double z = home.getZ() + 0.5 + Math.sin(angle) * 0.3;
        int ground = groundAt(x, z);
        return new Vec3(x, ground > home.getY() + 4 || ground < home.getY() - 4 ? home.getY() : ground, z);
    }

    /** Out of its time, it goes home and settles down there. */
    protected void goHome() {
        Vec3 spot = restingPlace();
        if (position().distanceToSqr(spot) > 0.04) {
            if (isSettled()) {
                setSettled(false);
            }
            flyTowards(spot, flySpeed());
        } else if (!isSettled()) {
            perch = null;
            target = null;
            setSettled(true);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (isSettled() && isNoGravity()) {
            setDeltaMovement(Vec3.ZERO);
        }
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", kindName());
        tag.putInt("CropsToday", cropsToday);
        tag.putLong("AppetiteDay", appetiteDay);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        List<String> kinds = family().kinds();
        setKind(Math.max(0, kinds.indexOf(tag.getString("Kind"))));
        cropsToday = tag.getInt("CropsToday");
        appetiteDay = tag.contains("AppetiteDay") ? tag.getLong("AppetiteDay") : -1L;
    }
}
