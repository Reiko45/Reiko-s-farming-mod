package io.github.reiko45.reikosfarming.forest;

import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.savanna.Ease;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * A duiker: an antelope no bigger than a dog, on legs like pencils, with a tuft between its horns. They live in pairs. Its name means
 * "diver", and that's what it does.
 *
 * <ul>
 *   <li>Frightened, it dives head first into the nearest undergrowth ({@code duikersHide}, block tag {@code duiker_cover}) and lies flat
 *       there. Whatever was after it has lost it, unless it treads on it.</li>
 *   <li>It nibbles mushrooms, which don't mind, and carries the spores about: {@code duikerMushroomChance} of the time another of the
 *       same comes up in the shade near by.</li>
 * </ul>
 */
public class DuikerEntity extends ForestGrazer {
    public static final List<String> COATS = List.of("blue", "zebra", "red_flanked");
    /** How far off it looks for somewhere to dive into. */
    public static final int COVER_SEARCH = 14;
    /** How far off it goes for a mushroom, how long it nibbles, and how long before it wants another, in ticks. */
    public static final int MUSHROOM_SEARCH = 10;
    public static final int NIBBLE_TIME = 50;
    public static final int FULL_TIME = 2400;
    /** How far off a new mushroom comes up, and with how many about there's room for no more. */
    public static final int SPORE_RADIUS = 4;
    public static final int MUSHROOMS_FULL = 6;

    private static final EntityDataAccessor<Boolean> DATA_DIVING = SynchedEntityData.defineId(DuikerEntity.class, EntityDataSerializers.BOOLEAN);

    private long nextMeal;
    /** How many mushrooms have come up after it, how many it has nibbled, and how often it has dived. Not saved. */
    private int sown;
    private int nibbled;
    private int dives;
    /** Client side. */
    private final Ease diving = new Ease(0.2F);

    public DuikerEntity(EntityType<? extends DuikerEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.26)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected void addOwnGoals() {
        super.addOwnGoals();
        goalSelector.addGoal(0, new DiveGoal()); // before plain running away, at 1
        goalSelector.addGoal(8, new MushroomGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_DIVING, false);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    protected TagKey<Item> food() {
        return ForestGrazers.DUIKER_FOOD;
    }

    @Override
    protected float shyDistance() {
        return 6.0F;
    }

    /** A pair and their fawn. */
    @Override
    protected int herdFull() {
        return 3;
    }

    @Override
    protected int cowsPerBull() {
        return 2;
    }

    @Override
    protected double runSpeed() {
        return 1.9;
    }

    // --- Cover

    /** Whether it's on its way into the undergrowth, head first. Works on the client too. */
    public boolean isDiving() {
        return entityData.get(DATA_DIVING);
    }

    /** How often it has dived into cover. Not saved. */
    public int dives() {
        return dives;
    }

    /** The nearest undergrowth it can get to, and not past what's after it, or null. */
    @Nullable
    public BlockPos findCover() {
        List<BlockPos> cover = new ArrayList<>();
        BlockPos at = blockPosition();
        Vec3 from = fleeingFrom();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-COVER_SEARCH, -3, -COVER_SEARCH), at.offset(COVER_SEARCH, 3, COVER_SEARCH))) {
            if (isCover(pos) && (from == null || from.distanceToSqr(Vec3.atBottomCenterOf(pos)) > pos.distSqr(at))) {
                cover.add(pos.immutable());
            }
        }
        cover.sort(Comparator.comparingDouble(pos -> pos.distSqr(at) - 6.0 * thickness(pos)));
        for (BlockPos pos : cover.subList(0, Math.min(4, cover.size()))) {
            Path way = WayThere.plan(this, pos, 0);
            if (way != null && way.canReach()) {
                return pos;
            }
        }
        return null;
    }

    private boolean isCover(BlockPos pos) {
        return level().getBlockState(pos).is(ForestGrazers.DUIKER_COVER) && !level().getBlockState(pos.below()).is(ForestGrazers.DUIKER_COVER);
    }

    /** How much undergrowth there is round {@code pos}: the more, the better. */
    private int thickness(BlockPos pos) {
        int count = 0;
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 1, 1))) {
            if (level().getBlockState(near).is(ForestGrazers.DUIKER_COVER)) {
                count++;
            }
        }
        return count;
    }

    // --- Mushrooms

    public int sown() {
        return sown;
    }

    public int nibbled() {
        return nibbled;
    }

    /** It has had a nibble at the mushroom at {@code pos}, and may have carried its spores off. Returns where a new one came up, or null. */
    @Nullable
    public BlockPos nibble(ServerLevel level, BlockPos pos, double chance) {
        BlockState mushroom = level.getBlockState(pos);
        if (!mushroom.is(ForestGrazers.DUIKER_MUSHROOMS)) {
            return null;
        }
        nibbled++;
        nextMeal = level.getGameTime() + FULL_TIME + random.nextInt(FULL_TIME / 2);
        heal(2.0F);
        playSound(SoundEvents.GENERIC_EAT, 0.5F, 1.4F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, mushroom), pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 6, 0.1, 0.1, 0.1, 0.0);
        if (random.nextDouble() >= chance) {
            return null;
        }
        int about = 0;
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-SPORE_RADIUS, -1, -SPORE_RADIUS), pos.offset(SPORE_RADIUS, 1, SPORE_RADIUS))) {
            if (level.getBlockState(near).is(ForestGrazers.DUIKER_MUSHROOMS) && ++about >= MUSHROOMS_FULL) {
                return null;
            }
        }
        for (int tries = 0; tries < 24; tries++) {
            BlockPos spot = pos.offset(random.nextInt(SPORE_RADIUS * 2 + 1) - SPORE_RADIUS, random.nextInt(3) - 1, random.nextInt(SPORE_RADIUS * 2 + 1) - SPORE_RADIUS);
            if (level.getBlockState(spot).isAir() && mushroom.canSurvive(level, spot)) {
                level.setBlock(spot, mushroom, Block.UPDATE_ALL);
                level.sendParticles(ParticleTypes.MYCELIUM, spot.getX() + 0.5, spot.getY() + 0.3, spot.getZ() + 0.5, 8, 0.2, 0.1, 0.2, 0.0);
                sown++;
                return spot;
            }
        }
        return null;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            diving.tick(isDiving());
        }
    }

    /** How far head down and rump up it is, 0 to 1. Client side. */
    public float getDiving(float partialTick) {
        return diving.at(partialTick);
    }

    // --- The rest

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() || isHidden() ? null : ForestGrazers.DUIKER_SNIFF.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    @Override
    protected SoundEvent getWarningSound() {
        return ForestGrazers.DUIKER_SNIFF.get();
    }

    @Override
    protected SoundEvent getAlarmSound() {
        return ForestGrazers.DUIKER_WHISTLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ForestGrazers.DUIKER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ForestGrazers.DUIKER_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.GOAT_STEP, 0.05F, 1.5F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("NextMeal", nextMeal);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        nextMeal = tag.getLong("NextMeal");
    }

    // --- Goals

    /** Frightened, head first into the bushes, and not another sound out of it. */
    private final class DiveGoal extends Goal {
        @Nullable
        private BlockPos cover;
        private int ticks;
        private int nextLook;

        DiveGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isFleeing() || isLeashed() || isInWater() || !ForestGrazers.duikersHide() || --nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(20);
            cover = findCover();
            return cover != null;
        }

        @Override
        public boolean canContinueToUse() {
            return cover != null && ticks < 160 && !isHidden() && !isInWater() && isCover(cover);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            entityData.set(DATA_DIVING, true);
            run();
        }

        private void run() {
            if (cover != null) {
                getNavigation().moveTo(cover.getX() + 0.5, cover.getY(), cover.getZ() + 0.5, runSpeed());
            }
        }

        @Override
        public void tick() {
            if (cover == null) {
                return;
            }
            ticks++;
            Vec3 middle = Vec3.atBottomCenterOf(cover);
            if (position().distanceToSqr(middle) < 0.7 * 0.7) {
                cover = null;
                dives++;
                playSound(SoundEvents.GRASS_BREAK, 0.8F, 0.8F);
                hide();
            } else if (getNavigation().isDone() && !closeIn(middle) && ticks % 10 == 0) {
                run();
            }
        }

        @Override
        public void stop() {
            cover = null;
            entityData.set(DATA_DIVING, false);
            getNavigation().stop();
        }
    }

    /** It follows its nose to a mushroom, and has a nibble. */
    private final class MushroomGoal extends Goal {
        private static final int GIVE_UP_TIME = 260;

        @Nullable
        private BlockPos mushroom;
        @Nullable
        private Path path;
        private int ticks;
        private int nibbling;
        private int nextLook;

        MushroomGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || isBaby() || isLying() || !isAtEase() || level().getGameTime() < nextMeal) {
                return false;
            }
            nextLook = reducedTickDelay(60 + random.nextInt(40));
            int tries = 0;
            for (BlockPos pos : BlockPos.withinManhattan(blockPosition(), MUSHROOM_SEARCH, 2, MUSHROOM_SEARCH)) {
                if (level().getBlockState(pos).is(ForestGrazers.DUIKER_MUSHROOMS)) {
                    Path way = WayThere.plan(DuikerEntity.this, pos.immutable(), 1);
                    if (way != null && way.canReach()) {
                        mushroom = pos.immutable();
                        path = way;
                        return true;
                    }
                    if (++tries >= 3) {
                        break;
                    }
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return mushroom != null && ticks < GIVE_UP_TIME && !isFleeing() && level().getBlockState(mushroom).is(ForestGrazers.DUIKER_MUSHROOMS);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            nibbling = 0;
            getNavigation().moveTo(path, 1.0);
        }

        @Override
        public void tick() {
            if (mushroom == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            Vec3 at = Vec3.atBottomCenterOf(mushroom);
            getLookControl().setLookAt(at.x, at.y, at.z);
            if (nibbling == 0 && position().distanceToSqr(at) > 1.3 * 1.3) {
                if (getNavigation().isDone() && !closeIn(at) && ticks % 10 == 0) {
                    getNavigation().moveTo(at.x, at.y, at.z, 1.0);
                }
                return;
            }
            if (nibbling++ == 0) {
                getNavigation().stop();
                setHeadDown(true);
            }
            if (nibbling >= NIBBLE_TIME) {
                BlockPos eaten = mushroom;
                mushroom = null;
                nibble(level, eaten, ForestGrazers.duikerMushroomChance());
            }
        }

        @Override
        public void stop() {
            mushroom = null;
            path = null;
            setHeadDown(false);
            getNavigation().stop();
        }
    }
}
