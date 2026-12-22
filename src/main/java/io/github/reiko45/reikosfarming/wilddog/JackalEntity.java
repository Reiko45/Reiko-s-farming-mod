package io.github.reiko45.reikosfarming.wilddog;

import io.github.reiko45.reikosfarming.bigcat.BigCatEntity;
import io.github.reiko45.reikosfarming.critter.RaccoonEntity;
import io.github.reiko45.reikosfarming.predator.PackPredatorEntity;
import io.github.reiko45.reikosfarming.savanna.Ease;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * A jackal: a slight, sharp-faced little dog with big ears, black-backed or side-striped on the savanna and golden in the desert and on the
 * steppe. It hunts small livestock at night, as a coyote does ({@link PackPredatorEntity}), if it has to.
 *
 * <ul>
 *   <li>A pair is for life: once two have taken to each other they keep together, and when one howls the other comes in on top of it at
 *       once.</li>
 *   <li>It would sooner have scraps ({@link WildDogs#JACKAL_SCRAPS}, {@code jackalsScavenge}): any meat lying about within
 *       {@value #SCRAP_RANGE} blocks at night, rotten flesh too. That fills the pair of them, and they leave the hens alone till the next
 *       night.</li>
 *   <li>With a lion or some other big cat at its dinner within {@value #CAT_RANGE} blocks, it goes and hangs about at a safe distance, and
 *       has what's left when the cat's done.</li>
 * </ul>
 */
public class JackalEntity extends PackPredatorEntity {
    public static final List<String> COATS = List.of("black_backed", "golden", "side_striped");
    /** How far off it smells scraps, and how long it takes over them, in ticks. */
    public static final double SCRAP_RANGE = 16.0;
    public static final int SCRAP_TIME = 40;
    /** How far off it notices a big cat's kill, and how near it dares to wait, in blocks. */
    public static final double CAT_RANGE = 32.0;
    public static final double WAIT_RANGE = 7.0;
    /** How far apart two that are on their own can be and still find each other. */
    public static final double MATE_RANGE = 16.0;
    private static final EntityDataAccessor<Boolean> DATA_HEAD_DOWN = SynchedEntityData.defineId(JackalEntity.class, EntityDataSerializers.BOOLEAN);

    /** Its mate, or null if it hasn't one. */
    @Nullable
    private UUID mate;
    /** The last night it had its fill of scraps. */
    private long scrapNight = Long.MIN_VALUE;
    /** How many times it has. Not saved. */
    private int scraps;
    /** Client side: how far down its head is. */
    private final Ease headDown = new Ease(0.1F);

    public JackalEntity(EntityType<? extends JackalEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.31)
                .add(Attributes.ATTACK_DAMAGE, 2.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    /** They come out on sand as well as on grass. */
    public static boolean checkJackalSpawnRules(EntityType<? extends Animal> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos,
            RandomSource random) {
        return Animal.checkAnimalSpawnRules(type, level, spawnType, pos, random)
                || level.getBlockState(pos.below()).is(BlockTags.SAND) && level.getRawBrightness(pos, 0) > 8;
    }

    @Override
    protected void addOwnGoals(GoalSelector goals) {
        goals.addGoal(4, new ScrapsGoal());
        goals.addGoal(4, new WaitForLeftoversGoal());
        super.addOwnGoals(goals);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_HEAD_DOWN, false);
    }

    // --- Its coat

    @Override
    public List<String> variantNames() {
        return COATS;
    }

    @Override
    protected int wildVariant(RandomSource random) {
        return random.nextInt(3) == 0 ? 2 : 0;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        if (level.getBiome(blockPosition()).is(WildDogs.GOLDEN_JACKAL_COUNTRY)) {
            setVariant(1);
        }
        return data;
    }

    // --- Its mate

    /** Its mate, if it has one and it's about, or null. */
    @Nullable
    public JackalEntity mate() {
        return mate != null && level() instanceof ServerLevel level && level.getEntity(mate) instanceof JackalEntity other && other.isAlive() ? other : null;
    }

    public boolean hasMate() {
        return mate != null;
    }

    /** From now on these two are a pair. */
    public void pairWith(JackalEntity other) {
        mate = other.getUUID();
        other.mate = getUUID();
        level().broadcastEntityEvent(this, (byte) 18);
    }

    /** If it's on its own, it takes up with the nearest other one that is. Returns whether it did. */
    public boolean findMate() {
        if (mate != null || isBaby()) {
            return false;
        }
        JackalEntity other = level().getEntitiesOfClass(JackalEntity.class, getBoundingBox().inflate(MATE_RANGE),
                        jackal -> jackal != this && jackal.isAlive() && !jackal.isBaby() && !jackal.hasMate())
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        if (other == null) {
            return false;
        }
        pairWith(other);
        return true;
    }

    /** Its mate's all the pack it has. */
    @Override
    public List<? extends PackPredatorEntity> packmates() {
        JackalEntity other = mate();
        return other != null && distanceToSqr(other) <= PACK_RANGE * PACK_RANGE ? List.of(other) : List.of();
    }

    /** Its mate comes in at once; anyone else, when they get round to it. */
    @Override
    protected int answerTime() {
        JackalEntity other = mate();
        return other != null && distanceToSqr(other) <= PACK_RANGE * PACK_RANGE ? 6 : super.answerTime();
    }

    @Override
    public void die(DamageSource source) {
        JackalEntity other = mate();
        if (other != null) {
            other.mate = null; // free to find another
        }
        super.die(source);
    }

    // --- Scraps

    /** Whether it has had its fill of scraps tonight. */
    public boolean isFullOfScraps() {
        return scrapNight == RaccoonEntity.nightOf(level());
    }

    /** It has had some scraps, and so has its mate: no hunting tonight. */
    public void eatScraps() {
        scraps++;
        scrapNight = RaccoonEntity.nightOf(level());
        heal(4.0F);
        JackalEntity other = mate();
        if (other != null) {
            other.scrapNight = scrapNight;
        }
    }

    /** How many times it has had scraps. Not saved. */
    public int scraps() {
        return scraps;
    }

    @Override
    public boolean hunts() {
        return !isFullOfScraps() && super.hunts();
    }

    /** It lives off the big cats' leavings: they don't put it off till they're almost on top of it. */
    @Override
    public boolean isThreat(LivingEntity entity, double range) {
        return super.isThreat(entity, entity instanceof BigCatEntity ? Math.min(range, WAIT_RANGE - 2.0) : range);
    }

    private boolean wantsScraps() {
        return WildDogs.jackalsScavenge() && isOut() && !isAsleep() && !isFleeing() && !isFullOfScraps() && !isPassenger() && !isLeashed() && onGround();
    }

    /** The nearest scraps lying about, or null. */
    @Nullable
    public ItemEntity findScraps() {
        return level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(SCRAP_RANGE, 4.0, SCRAP_RANGE),
                        item -> item.isAlive() && item.onGround() && item.getItem().is(WildDogs.JACKAL_SCRAPS))
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /** The nearest big cat that's eating, or null. */
    @Nullable
    public BigCatEntity findCatAtDinner() {
        return level().getEntitiesOfClass(BigCatEntity.class, getBoundingBox().inflate(CAT_RANGE, 12.0, CAT_RANGE),
                        cat -> cat.isAlive() && cat.killSpot() != null)
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    // --- How it's drawn

    void setHeadDown(boolean down) {
        entityData.set(DATA_HEAD_DOWN, down);
    }

    /** How far down its head is, 0 to 1. Client side. */
    public float getHeadDown(float partialTick) {
        return headDown.at(partialTick);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            headDown.tick(entityData.get(DATA_HEAD_DOWN));
        } else if ((tickCount + getId()) % 100 == 0 && mate == null && !isAsleep()) {
            findMate();
        }
    }

    // --- The rest

    @Override
    protected SoundEvent getHowlSound() {
        return WildDogs.JACKAL_HOWL.get();
    }

    @Override
    protected SoundEvent getAlarmSound() {
        return WildDogs.JACKAL_YIP.get();
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() || isStalking() ? null : WildDogs.JACKAL_YIP.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return WildDogs.JACKAL_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return WildDogs.JACKAL_HURT.get();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (mate != null) {
            tag.putUUID("Mate", mate);
        }
        if (scrapNight != Long.MIN_VALUE) {
            tag.putLong("ScrapNight", scrapNight);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        mate = tag.hasUUID("Mate") ? tag.getUUID("Mate") : null;
        scrapNight = tag.contains("ScrapNight") ? tag.getLong("ScrapNight") : Long.MIN_VALUE;
    }

    // --- Goals

    /** Its head goes down over something, and it eats. */
    private void chew(ServerLevel level, Vec3 at, ItemStack what, int ticks) {
        getNavigation().stop();
        setHeadDown(true);
        if (ticks % 10 == 0) {
            playSound(SoundEvents.FOX_EAT, 0.7F, getVoicePitch());
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, what), at.x, at.y + 0.2, at.z, 4, 0.1, 0.1, 0.1, 0.03);
        }
    }

    /** Some meat somebody's left lying about. */
    private final class ScrapsGoal extends Goal {
        @Nullable
        private ItemEntity scrap;
        private int nextLook;
        private int ticks;
        private int eating;

        ScrapsGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !wantsScraps()) {
                return false;
            }
            nextLook = reducedTickDelay(40);
            scrap = findScraps();
            return scrap != null;
        }

        @Override
        public boolean canContinueToUse() {
            return scrap != null && scrap.isAlive() && wantsScraps() && ticks < 400;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            eating = 0;
        }

        @Override
        public void tick() {
            if (scrap == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            getLookControl().setLookAt(scrap);
            double distance = distanceToSqr(scrap);
            if (eating == 0 && distance > 1.1 * 1.1) {
                if (distance < 4.0) {
                    getMoveControl().setWantedPosition(scrap.getX(), scrap.getY(), scrap.getZ(), 0.9);
                } else if (ticks % 10 == 1) {
                    getNavigation().moveTo(scrap, 1.0);
                }
                return;
            }
            chew(level, scrap.position(), scrap.getItem().copyWithCount(1), ++eating);
            if (eating >= SCRAP_TIME) {
                ItemStack left = scrap.getItem().copy();
                left.shrink(1);
                if (left.isEmpty()) {
                    scrap.discard();
                } else {
                    scrap.setItem(left);
                }
                scrap = null;
                eatScraps();
            }
        }

        @Override
        public void stop() {
            setHeadDown(false);
            scrap = null;
            getNavigation().stop();
            nextLook = reducedTickDelay(40);
        }
    }

    /** A big cat's at its dinner: it hangs about, and has what's left. */
    private final class WaitForLeftoversGoal extends Goal {
        @Nullable
        private BigCatEntity cat;
        @Nullable
        private Vec3 spot;
        private int nextLook;
        private int ticks;
        private int eating;

        WaitForLeftoversGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !wantsScraps()) {
                return false;
            }
            nextLook = reducedTickDelay(60);
            cat = findCatAtDinner();
            spot = cat == null ? null : cat.killSpot();
            return spot != null;
        }

        @Override
        public boolean canContinueToUse() {
            return spot != null && wantsScraps() && ticks < 1200;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            eating = 0;
        }

        @Override
        public void tick() {
            if (spot == null || cat == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            double distance = position().distanceToSqr(spot);
            boolean busy = cat.isAlive() && cat.killSpot() != null;
            if (busy) {
                // Not too near.
                getLookControl().setLookAt(cat);
                if (distance > (WAIT_RANGE + 2.0) * (WAIT_RANGE + 2.0)) {
                    if (ticks % 20 == 1) {
                        getNavigation().moveTo(spot.x, spot.y, spot.z, 1.0);
                    }
                } else {
                    getNavigation().stop();
                }
                return;
            }
            getLookControl().setLookAt(spot);
            if (eating == 0 && distance > 1.2 * 1.2) {
                if (distance < 4.0) {
                    getMoveControl().setWantedPosition(spot.x, spot.y, spot.z, 0.9);
                } else if (ticks % 20 == 1 || getNavigation().isDone()) {
                    getNavigation().moveTo(spot.x, spot.y, spot.z, 1.2);
                }
                return;
            }
            chew(level, spot, new ItemStack(Items.BEEF), ++eating);
            if (eating >= SCRAP_TIME) {
                spot = null;
                eatScraps();
            }
        }

        @Override
        public void stop() {
            setHeadDown(false);
            cat = null;
            spot = null;
            getNavigation().stop();
        }
    }
}
