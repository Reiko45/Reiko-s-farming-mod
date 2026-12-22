package io.github.reiko45.reikosfarming.coralreef;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.AbstractFish;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A parrotfish: all the colours of a parrot, and a beak like one, that it bites coral with. White beaches are made of what comes out at
 * the other end (see {@link CoralReef}).
 *
 * <ul>
 *   <li>It goes from coral block to coral block, scraping off the green stuff with a crunch you can hear across the reef
 *       ({@link BiteGoal}). A while later it leaves a puff of sand behind, and with it, now and then, a block's worth to pick up
 *       ({@code parrotfishSandChance}).</li>
 *   <li>Living coral takes no harm from it: it's better off clean. Dead coral it grinds away to sand in the end
 *       ({@code parrotfishWearChance}), or else cleans so well that living coral next to it grows back over it
 *       ({@code parrotfishRestoreChance}).</li>
 *   <li>Young ones are brown and dull. After {@value #BITES_TO_COLOUR} good bites, or being fed twice, they turn as bright as they'll
 *       ever be.</li>
 *   <li>At night it finds a corner and blows a bubble of slime round itself to sleep in ({@link SleepGoal}); in the morning there may be
 *       a Slimeball left of it ({@code parrotfishSlimeChance}).</li>
 * </ul>
 */
public class ParrotfishEntity extends ReefFish {
    /** How many bites it takes a young one to come into its colours, and what a meal from the hand counts for. */
    public static final int BITES_TO_COLOUR = 8;
    private static final int MEAL = 4;
    /** How long a bite takes, and how long after it there's sand, in ticks. */
    public static final int BITE_TIME = 26;
    public static final int SAND_TIME = 160;
    /** How far off it looks for coral, in blocks. */
    public static final int REACH = 9;
    /** How much sand it leaves lying in one place, and how close somebody has to be for it to leave any, in blocks. */
    private static final int MOST_SAND = 6;
    private static final double NEAR = 40.0;

    private static final EntityDataAccessor<Boolean> DATA_BRIGHT = SynchedEntityData.defineId(ParrotfishEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> DATA_ACTION = SynchedEntityData.defineId(ParrotfishEntity.class, EntityDataSerializers.BYTE);

    /** Dead coral blocks, and what they were. */
    private static final Map<Block, Block> LIVING = Map.of(Blocks.DEAD_TUBE_CORAL_BLOCK, Blocks.TUBE_CORAL_BLOCK, Blocks.DEAD_BRAIN_CORAL_BLOCK, Blocks.BRAIN_CORAL_BLOCK,
            Blocks.DEAD_BUBBLE_CORAL_BLOCK, Blocks.BUBBLE_CORAL_BLOCK, Blocks.DEAD_FIRE_CORAL_BLOCK, Blocks.FIRE_CORAL_BLOCK, Blocks.DEAD_HORN_CORAL_BLOCK, Blocks.HORN_CORAL_BLOCK);

    /** The kinds there are, and how big they are against a stoplight. */
    public enum Kind implements StringRepresentable {
        /** Green, with pink scales and yellow at the tail. */
        STOPLIGHT(1.0F),
        /** Orange in front, green behind. */
        RAINBOW(1.15F),
        /** Blue all through. */
        MIDNIGHT(1.1F),
        /** Dull green, with a great bump on its forehead, and twice the size of the rest. */
        BUMPHEAD(1.5F);

        private final float size;

        Kind(float size) {
            this.size = size;
        }

        public float size() {
            return size;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        static Kind byName(String name) {
            for (Kind kind : values()) {
                if (kind.getSerializedName().equals(name)) {
                    return kind;
                }
            }
            return STOPLIGHT;
        }

        static Kind wild(RandomSource random) {
            int pick = random.nextInt(10);
            return pick < 4 ? STOPLIGHT : pick < 6 ? RAINBOW : pick < 8 ? MIDNIGHT : BUMPHEAD;
        }
    }

    /** What it's doing: nothing in particular, biting coral, or asleep in its bubble. */
    public enum Action {
        NONE, BITING, SLEEPING
    }

    /** How many bites it has had. */
    private int bites;
    /** Ticks till there's sand, if it's had something. */
    private int sandIn;
    private boolean bubbled;

    /** Client side: how big its bubble is. */
    private float bubble;
    private float oldBubble;
    private int sinceAction;

    public ParrotfishEntity(EntityType<? extends ParrotfishEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return AbstractFish.createAttributes().add(Attributes.MAX_HEALTH, 8.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new DartOffGoal());
        goalSelector.addGoal(1, new SleepGoal());
        goalSelector.addGoal(2, new BiteGoal());
        goalSelector.addGoal(3, new PokeAboutGoal(30, 0.12));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BRIGHT, false);
        builder.define(DATA_ACTION, (byte) 0);
    }

    // --- What it is and what it's doing

    public Kind getKind() {
        return Kind.values()[Math.floorMod(kindId(), Kind.values().length)];
    }

    public void setKind(Kind kind) {
        setKindId(kind.ordinal());
        AttributeInstance scale = getAttribute(Attributes.SCALE);
        if (scale != null) {
            scale.setBaseValue(kind.size());
        }
    }

    @Override
    protected String kindName() {
        return getKind().getSerializedName();
    }

    @Override
    protected void setKindName(String name) {
        setKind(Kind.byName(name));
    }

    /** Whether it has come into its colours. */
    public boolean isBright() {
        return entityData.get(DATA_BRIGHT);
    }

    public void setBright(boolean bright) {
        entityData.set(DATA_BRIGHT, bright);
    }

    /** The name of the texture it wears: its kind's, or what they all wear when they're young. */
    public String coat() {
        return "parrotfish/" + (isBright() ? getKind().getSerializedName() : getKind() == Kind.BUMPHEAD ? "bumphead_drab" : "drab");
    }

    public Action getAction() {
        return Action.values()[Math.floorMod(entityData.get(DATA_ACTION), Action.values().length)];
    }

    private void setAction(Action action) {
        entityData.set(DATA_ACTION, (byte) action.ordinal());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_ACTION.equals(key)) {
            sinceAction = 0;
        }
    }

    /** Ticks since it started what it's doing. Client side. */
    public float actionTicks(float partialTick) {
        return sinceAction + partialTick;
    }

    /** How big its bubble is, from 0 to 1. Client side. */
    public float getBubble(float partialTick) {
        return Mth.lerp(partialTick, oldBubble, bubble);
    }

    public int bites() {
        return bites;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        setKind(Kind.wild(level.getRandom()));
        if (level.getRandom().nextInt(3) > 0) {
            bites = BITES_TO_COLOUR;
            setBright(true);
        }
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    @Override
    protected void eat() {
        super.eat();
        grow(MEAL);
        sandIn = sandIn > 0 ? sandIn : SAND_TIME;
    }

    /** It's had {@code more} bites. */
    private void grow(int more) {
        bites += more;
        if (!isBright() && bites >= BITES_TO_COLOUR) {
            setBright(true);
            if (level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + getBbHeight() / 2.0, getZ(), 10, 0.4, 0.3, 0.4, 0.0);
            }
        }
    }

    // --- Coral in, sand out

    /** It has bitten the block of coral at {@code pos}. */
    public void bite(ServerLevel level, BlockPos pos) {
        BlockState coral = level.getBlockState(pos);
        if (!coral.is(CoralReef.PARROTFISH_BITES)) {
            return;
        }
        playSound(CoralReef.PARROTFISH_CRUNCH.get(), 1.0F, 1.2F - getKind().size() * 0.2F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, coral), getX() + getLookAngle().x * 0.5, getY() + 0.2, getZ() + getLookAngle().z * 0.5, 8, 0.1, 0.1, 0.1, 0.02);
        heal(1.0F);
        grow(1);
        sandIn = sandIn > 0 ? sandIn : SAND_TIME;
        Block living = LIVING.get(coral.getBlock());
        if (living == null) {
            return;
        }
        if (random.nextDouble() < CoralReef.restoreChance() && isBesideLivingCoral(level, pos)) {
            level.setBlockAndUpdate(pos, living.defaultBlockState());
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 8, 0.4, 0.3, 0.4, 0.0);
        } else if (random.nextDouble() < CoralReef.wearChance() && EventHooks.canEntityGrief(level, this)) {
            level.destroyBlock(pos, false, this);
            level.setBlockAndUpdate(pos, Blocks.SAND.defaultBlockState());
        }
    }

    private static boolean isBesideLivingCoral(ServerLevel level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            BlockState beside = level.getBlockState(pos.relative(side));
            if (beside.is(BlockTags.CORAL_BLOCKS) || beside.is(BlockTags.CORALS)) {
                return true;
            }
        }
        return false;
    }

    /** Out it comes. Returns whether there was enough of it to pick up. */
    public boolean leaveSand(ServerLevel level) {
        Vec3 back = position().subtract(Vec3.directionFromRotation(0.0F, yBodyRot).scale(getBbWidth() * 0.6));
        level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState()), back.x, back.y + getBbHeight() * 0.4, back.z, 14, 0.12, 0.08, 0.12, 0.01);
        if (random.nextDouble() >= CoralReef.sandChance() || level.getNearestPlayer(getX(), getY(), getZ(), NEAR, false) == null) {
            return false;
        }
        int lying = 0;
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(8.0), one -> one.getItem().is(Items.SAND))) {
            lying += item.getItem().getCount();
        }
        if (lying >= MOST_SAND) {
            return false;
        }
        ItemEntity sand = new ItemEntity(level, back.x, back.y + 0.1, back.z, new ItemStack(Items.SAND), 0.0, -0.02, 0.0);
        sand.setDefaultPickUpDelay();
        level.addFreshEntity(sand);
        return true;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        sinceAction++;
        if (!(level() instanceof ServerLevel level)) {
            oldBubble = bubble;
            bubble = Mth.approach(bubble, getAction() == Action.SLEEPING ? 1.0F : 0.0F, getAction() == Action.SLEEPING ? 0.012F : 0.2F);
            return;
        }
        if (sandIn > 0 && --sandIn == 0 && isInWater()) {
            leaveSand(level);
        }
    }

    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(CoralReef.PARROTFISH_BUCKET.get());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && source.getEntity() instanceof Player) {
            setTrusting(false);
        }
        return hurt;
    }

    // --- Saving

    @Override
    protected void saveSelf(CompoundTag tag) {
        super.saveSelf(tag);
        tag.putInt("Bites", bites);
        tag.putBoolean("Bright", isBright());
    }

    @Override
    protected void loadSelf(CompoundTag tag) {
        super.loadSelf(tag);
        bites = tag.getInt("Bites");
        setBright(tag.getBoolean("Bright"));
    }

    // --- Goals

    /** It finds a block of coral, swims up to it, and takes a bite. */
    private final class BiteGoal extends Goal {
        @Nullable
        private BlockPos coral;
        @Nullable
        private Vec3 spot;
        private int ticks;
        private int biting;

        BiteGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!isInWater() || random.nextInt(reducedTickDelay(60)) != 0) {
                return false;
            }
            List<BlockPos> about = new ArrayList<>();
            for (BlockPos at : BlockPos.betweenClosed(blockPosition().offset(-REACH, -4, -REACH), blockPosition().offset(REACH, 2, REACH))) {
                if (level().isLoaded(at) && level().getBlockState(at).is(CoralReef.PARROTFISH_BITES)) {
                    about.add(at.immutable());
                }
            }
            for (int tries = 0; tries < 6 && !about.isEmpty(); tries++) {
                if (isIn(about.get(random.nextInt(about.size())))) {
                    return true;
                }
            }
            return false;
        }

        /** Whether it can get at the coral at {@code at}: it finds the side to come at it from. */
        private boolean isIn(BlockPos at) {
            Direction side = random.nextInt(3) == 0 ? Direction.UP : Direction.Plane.HORIZONTAL.getRandomDirection(random);
            BlockPos beside = at.relative(side);
            if (!CoralReef.isOpenWater(level(), beside)) {
                return false;
            }
            double off = 0.5 + getBbWidth() * 0.5 + 0.08;
            Vec3 to = Vec3.atCenterOf(at).add(side.getStepX() * off, side == Direction.UP ? 0.52 : -0.15, side.getStepZ() * off);
            if (!isClearTo(to)) {
                return false;
            }
            coral = at;
            spot = to;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return coral != null && isInWater() && ticks < 240 && biting < BITE_TIME && level().getBlockState(coral).is(CoralReef.PARROTFISH_BITES);
        }

        @Override
        public void start() {
            ticks = 0;
            biting = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (coral == null || spot == null) {
                return;
            }
            if (biting == 0 && position().distanceToSqr(spot) > 0.12) {
                dart(spot, 0.14);
                return;
            }
            face(Vec3.atCenterOf(coral).subtract(position()), 20.0F);
            setDeltaMovement(getDeltaMovement().scale(0.5));
            if (biting++ == 0) {
                setAction(Action.BITING);
            }
            if (biting == BITE_TIME / 2 && level() instanceof ServerLevel level) {
                bite(level, coral);
            }
        }

        @Override
        public void stop() {
            setAction(Action.NONE);
            coral = null;
            spot = null;
        }
    }

    /** Night: down to the bottom, into its bubble, and it doesn't stir till morning. */
    private final class SleepGoal extends Goal {
        SleepGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return isInWater() && level().isNight() && getLastHurtByMob() == null;
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (getAction() == Action.SLEEPING) {
                setDeltaMovement(getDeltaMovement().scale(0.5).add(0.0, onGround() ? 0.0 : -0.01, 0.0));
                bubbled |= sinceAction > 100;
                return;
            }
            Vec3 down = getDeltaMovement();
            setDeltaMovement(down.x * 0.8, Math.max(down.y - 0.012, -0.12), down.z * 0.8);
            if (onGround() || verticalCollisionBelow) {
                setAction(Action.SLEEPING);
            }
        }

        @Override
        public void stop() {
            setAction(Action.NONE);
            if (bubbled) {
                bubbled = false;
                wake();
            }
        }
    }

    /** It's slept the night through: the bubble bursts, and there may be something left of it. */
    public void wake() {
        playSound(SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 1.0F, 0.8F);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.BUBBLE_POP, getX(), getY() + getBbHeight() / 2.0, getZ(), 16, 0.4, 0.3, 0.4, 0.0);
            if (random.nextDouble() < CoralReef.slimeChance()) {
                spawnAtLocation(new ItemStack(Items.SLIME_BALL));
            }
        }
    }
}
