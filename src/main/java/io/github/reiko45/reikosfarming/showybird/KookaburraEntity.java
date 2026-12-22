package io.github.reiko45.reikosfarming.showybird;

import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A kookaburra: a kingfisher as big as a crow, all head and bill, that laughs. The laughing one lives in the woods and the blue-winged one
 * where it's hot. See {@link ShowyBirds}.
 *
 * <ul>
 *   <li>It laughs at dawn and at dusk, and the others join in ({@link #laugh}). A laugh at any other time of day means rain is on its way
 *       ({@code kookaburraRainWarning}).</li>
 *   <li>It drops off its perch onto mice and vermin, and beats whatever it has caught (or been given) against the branch before it
 *       swallows it. It has the grubs off the crops round it ({@code kookaburraPestChance}).</li>
 *   <li>It steals meat off campfires ({@code kookaburrasStealMeat}), unless you've made friends with it.</li>
 *   <li>A pair lives in a {@link NestHollowBlock Nest Hollow}.</li>
 * </ul>
 */
public class KookaburraEntity extends HollowBird {
    public static final String LAUGHING = "laughing";
    public static final String BLUE_WINGED = "blue_winged";
    public static final List<String> KINDS = List.of(LAUGHING, BLUE_WINGED);
    public static final int LAUGH_TIME = 90;
    /** How far off the others hear it laugh, in blocks. */
    public static final double CHORUS = 24.0;
    /** How long it beats its dinner, in ticks, and how often it hits. */
    public static final int WHACK_TIME = 64;
    public static final int WHACK_EVERY = 12;
    public static final double SIGHT = 12.0;
    public static final int FIRE_RANGE = 10;
    /** How long it keeps off a campfire after it has robbed one, in ticks. */
    private static final int THEFT_REST = 6000;

    /** Ticks until it joins in someone else's laugh, or -1. */
    private int joinIn = -1;
    private int laughs;
    private int kills;
    private long nextTheft;

    public KookaburraEntity(EntityType<? extends KookaburraEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new FlyGoal());
        goalSelector.addGoal(1, new LaughGoal());
        goalSelector.addGoal(2, new WhackGoal());
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new PounceGoal());
        goalSelector.addGoal(5, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(6, new StealGoal());
        goalSelector.addGoal(7, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(8, new NapGoal());
        goalSelector.addGoal(9, new HollowFlitGoal(700));
        goalSelector.addGoal(10, new StrollGoal(0.8));
        goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(12, new RandomLookAroundGoal(this));
    }

    @Override
    public List<String> kinds() {
        return KINDS;
    }

    @Override
    protected String wildKind(ServerLevelAccessor level, BlockPos pos, RandomSource random) {
        var biome = level.getBiome(pos);
        return biome.is(BiomeTags.IS_SAVANNA) || biome.is(BiomeTags.IS_JUNGLE) ? BLUE_WINGED : LAUGHING;
    }

    @Override
    public String coat() {
        return isBaby() ? "young" : getKind();
    }

    @Override
    protected TagKey<Item> foodTag() {
        return ShowyBirds.KOOKABURRA_FOOD;
    }

    @Override
    protected int hungerTime() {
        return 4000;
    }

    @Override
    protected double flushRadius() {
        return 3.0;
    }

    @Override
    protected double cruise() {
        return 0.36;
    }

    /** It would always rather sit than stand. */
    @Override
    protected float perchShare() {
        return 0.9F;
    }

    @Override
    protected SoundEvent call() {
        return ShowyBirds.KOOKABURRA_CHUCKLE.get();
    }

    // --- Laughing

    /** Whether it's the time of day they all laugh: just after dawn, or at dusk. */
    public static boolean isLaughingTime(Level level) {
        long time = Math.floorMod(level.getDayTime(), 24000L);
        return time < 1200L || time > 11600L && time < 12800L;
    }

    /** It throws back its head and laughs, and in a moment so does every kookaburra that hears it. */
    public void laugh() {
        if (isBaby() || isFlying() || getAction() != Action.NONE) {
            return;
        }
        setAction(Action.CALLING);
        laughs++;
        playSound(ShowyBirds.KOOKABURRA_LAUGH.get(), 2.2F, getVoicePitch());
        for (KookaburraEntity other : level().getEntitiesOfClass(KookaburraEntity.class, getBoundingBox().inflate(CHORUS), bird -> bird != this && bird.joinIn < 0)) {
            if (other.getAction() == Action.NONE) {
                other.joinIn = 12 + random.nextInt(36);
            }
        }
    }

    public int laughs() {
        return laughs;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (joinIn >= 0 && --joinIn < 0 && !level().isClientSide()) {
            laugh();
        }
    }

    private final class LaughGoal extends Goal {
        private int time;

        LaughGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (getAction() == Action.NONE && !isBaby() && !isFlying() && isLaughingTime(level()) && random.nextInt(reducedTickDelay(400)) == 0) {
                laugh();
            }
            return getAction() == Action.CALLING;
        }

        @Override
        public boolean canContinueToUse() {
            return --time > 0 && !isFlying() && getAction() == Action.CALLING;
        }

        @Override
        public void start() {
            time = reducedTickDelay(LAUGH_TIME);
            getNavigation().stop();
        }

        @Override
        public void stop() {
            KookaburraEntity.this.stop(Action.CALLING);
        }
    }

    // --- Its dinner

    /** What it's given goes crosswise in its bill first. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack given = player.getItemInHand(hand).copyWithCount(1);
        if (!getCarried().isEmpty() && isFood(given)) {
            return InteractionResult.PASS;
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (result.consumesAction() && isFood(given) && !isBaby() && !level().isClientSide()) {
            carry(given);
        }
        return result;
    }

    /** Whack, whack, whack against the branch, first on one side, then on the other, and down it goes. */
    private final class WhackGoal extends Goal {
        private int ticks;
        private boolean done;

        WhackGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !getCarried().isEmpty() && !isFlying() && getAction() == Action.NONE && onGround();
        }

        @Override
        public boolean canContinueToUse() {
            return !done && !isFlying() && !getCarried().isEmpty();
        }

        @Override
        public void start() {
            ticks = 0;
            done = false;
            getNavigation().stop();
            setAction(Action.WHACKING);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (done) {
                return;
            }
            ticks++;
            if (ticks % WHACK_EVERY == 0 && level() instanceof ServerLevel level) {
                playSound(ShowyBirds.KOOKABURRA_THWACK.get(), 0.9F, 0.9F + random.nextFloat() * 0.2F);
                level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, getCarried()), getX(), getY() + 0.1, getZ(), 3, 0.15, 0.05, 0.15, 0.03);
            }
            if (ticks >= WHACK_TIME) {
                done = true;
                eatCarried();
            }
        }

        @Override
        public void stop() {
            KookaburraEntity.this.stop(Action.WHACKING);
        }
    }

    // --- Hunting

    /** The nearest mouse or other vermin it would drop onto, or null. */
    @Nullable
    public LivingEntity findPrey() {
        LivingEntity best = null;
        for (LivingEntity prey : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SIGHT, 10.0, SIGHT),
                prey -> prey.isAlive() && prey.getType().is(ShowyBirds.KOOKABURRA_PREY) && !prey.hasCustomName() && hasLineOfSight(prey))) {
            if (best == null || prey.distanceToSqr(this) < best.distanceToSqr(this)) {
                best = prey;
            }
        }
        return best;
    }

    public int kills() {
        return kills;
    }

    /** Down off its perch like a stone onto a mouse, and up again. */
    private final class PounceGoal extends Goal {
        @Nullable
        private LivingEntity prey;
        private int ticks;

        PounceGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (isBaby() || !isIdle() || !isOut() || !canFly() || !isHungry() || (tickCount + getId()) % 20 > 1) {
                return false;
            }
            prey = findPrey();
            return prey != null;
        }

        @Override
        public boolean canContinueToUse() {
            return prey != null && prey.isAlive() && ticks < 160 && isFlying();
        }

        @Override
        public void start() {
            ticks = 0;
            takeOff();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (prey == null || !prey.isAlive()) {
                return;
            }
            ticks++;
            steer(prey.position().add(0.0, prey.getBbHeight() * 0.5, 0.0), 0.5);
            if (distanceToSqr(prey) < 1.6) {
                prey.hurt(damageSources().mobAttack(KookaburraEntity.this), 8.0F);
                if (!prey.isAlive()) {
                    kills++;
                    fed();
                    heal(2.0F);
                    if (level() instanceof ServerLevel level) {
                        level.sendParticles(ParticleTypes.POOF, prey.getX(), prey.getY() + 0.2, prey.getZ(), 4, 0.1, 0.1, 0.1, 0.02);
                    }
                    playSound(ShowyBirds.KOOKABURRA_THWACK.get(), 0.9F, 1.0F);
                }
            }
        }

        @Override
        public void stop() {
            prey = null;
            release();
        }
    }

    // --- Stealing

    /** The nearest campfire near it with meat on that nobody's standing by, or null. */
    @Nullable
    public BlockPos findBarbecue() {
        BlockPos.MutableBlockPos nearest = null;
        for (BlockPos pos : BlockPos.betweenClosed(blockPosition().offset(-FIRE_RANGE, -8, -FIRE_RANGE), blockPosition().offset(FIRE_RANGE, 3, FIRE_RANGE))) {
            if (level().isLoaded(pos) && level().getBlockEntity(pos) instanceof CampfireBlockEntity fire && fire.getItems().stream().anyMatch(this::isFood)
                    && level().getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2.5, false) == null
                    && (nearest == null || pos.distSqr(blockPosition()) < nearest.distSqr(blockPosition()))) {
                nearest = pos.mutable();
            }
        }
        return nearest == null ? null : nearest.immutable();
    }

    /** It snatches a piece of meat off the campfire at {@code pos}. Returns whether there was one. */
    public boolean snatch(ServerLevel level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof CampfireBlockEntity fire)) {
            return false;
        }
        for (int slot = 0; slot < fire.getItems().size(); slot++) {
            ItemStack there = fire.getItems().get(slot);
            if (isFood(there)) {
                carry(there);
                fire.getItems().set(slot, ItemStack.EMPTY);
                fire.setChanged();
                BlockState state = level.getBlockState(pos);
                level.sendBlockUpdated(pos, state, state, 3);
                playSound(SoundEvents.ITEM_PICKUP, 0.6F, 0.8F);
                nextTheft = level.getGameTime() + THEFT_REST;
                return true;
            }
        }
        return false;
    }

    /** Over the campfire and away with a sausage. */
    private final class StealGoal extends Goal {
        @Nullable
        private BlockPos fire;
        private int ticks;

        StealGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!ShowyBirds.kookaburrasStealMeat() || isTrusting() || isBaby() || !isIdle() || !isOut() || !canFly() || !getCarried().isEmpty()
                    || level().getGameTime() < nextTheft || (tickCount + getId()) % 60 > 1) {
                return false;
            }
            fire = findBarbecue();
            return fire != null;
        }

        @Override
        public boolean canContinueToUse() {
            return fire != null && ticks < 200 && isFlying();
        }

        @Override
        public void start() {
            ticks = 0;
            takeOff();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (fire == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            Vec3 over = Vec3.atCenterOf(fire).add(0.0, 0.6, 0.0);
            steer(over, 0.4);
            if (position().distanceToSqr(over) < 1.2) {
                BlockPos robbed = fire;
                fire = null;
                if (snatch(level, robbed)) {
                    flush(Vec3.atCenterOf(robbed));
                }
            }
        }

        @Override
        public void stop() {
            fire = null;
            if (getLanding() == null) {
                release();
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("NextTheft", nextTheft);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        nextTheft = tag.getLong("NextTheft");
    }
}
