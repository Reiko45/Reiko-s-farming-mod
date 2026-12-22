package io.github.reiko45.reikosfarming.forest;

import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.savanna.Ease;
import io.github.reiko45.reikosfarming.savanna.HerdAnimal;
import io.github.reiko45.reikosfarming.savanna.SafariAnimal;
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
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * An okapi: a giraffe's shy cousin in chocolate velvet, with a zebra's stripes on its legs and rump, and a tongue long enough to wash
 * its own ears with. Only the bulls have horns, little ones covered in fur.
 *
 * <ul>
 *   <li>Its ears miss nothing. It hears a hunter within {@code okapiHearing} blocks, creeping or not, and in sight or not. When it
 *       runs, every other herd near runs too.</li>
 *   <li>It pulls leaves off trees with its tongue. They grow back, and {@code okapiBrowseDropChance} of the time it shakes something
 *       down: a sapling, a stick or a fruit.</li>
 *   <li>It eats charcoal from burnt trees for its stomach. Give a friendly one some, and after {@code okapiEarthTime} ticks it leaves
 *       {@linkplain ForestGrazers#DARK_EARTH Dark Earth}, which makes a field grow better crops.</li>
 *   <li>A calf left alone drops flat where it is when there's danger, and isn't found.</li>
 * </ul>
 */
public class OkapiEntity extends ForestGrazer {
    public static final List<String> COATS = List.of("chocolate", "auburn");
    /** How far round it other herds take its word for it that there's danger. */
    public static final double WARNS = 16.0;
    /** How high up it can reach a leaf, in blocks above its feet, and how far off it goes for one. */
    public static final int LOWEST_LEAF = 1;
    public static final int HIGHEST_LEAF = 3;
    public static final int LEAF_SEARCH = 10;
    public static final int BROWSE_TIME = 60;
    /** How much Dark Earth there is in a piece of charcoal. */
    public static final int EARTH = 2;
    /** How hard it shakes: how many times over the leaves get to drop something before it gives up on them. */
    private static final int SHAKES = 60;

    private static final EntityDataAccessor<Boolean> DATA_BROWSING = SynchedEntityData.defineId(OkapiEntity.class, EntityDataSerializers.BOOLEAN);

    /** How long till what the charcoal turned into comes out, in ticks; 0 if it hasn't had any. */
    private int earthIn;
    /** How often it has browsed. Not saved. */
    private int browsed;
    /** Client side. */
    private final Ease browsing = new Ease(0.1F);

    public OkapiEntity(EntityType<? extends OkapiEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.MOVEMENT_SPEED, 0.23)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void addOwnGoals() {
        super.addOwnGoals();
        goalSelector.addGoal(9, new BrowseGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BROWSING, false);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    protected TagKey<Item> food() {
        return ForestGrazers.OKAPI_FOOD;
    }

    @Override
    protected float shyDistance() {
        return 9.0F;
    }

    /** They keep themselves to themselves. */
    @Override
    protected int herdFull() {
        return 3;
    }

    @Override
    protected int cowsPerBull() {
        return 2;
    }

    // --- Its ears

    /** It hears what's creeping up on it, through leaves and in the dark. */
    @Nullable
    @Override
    public SafariAnimal seesHunter() {
        int range = ForestGrazers.okapiHearing();
        if (range <= 0) {
            return super.seesHunter();
        }
        return isHidden() ? null : level().getEntitiesOfClass(SafariAnimal.class, getBoundingBox().inflate(range, 8.0, range),
                        other -> other.isHunter() && other.isAlive() && !other.isBaby() && !other.isAsleep() && distanceToSqr(other) <= (double) range * range)
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /** Everybody else takes its word for it. */
    @Override
    public int alarmHerd(Vec3 from) {
        int ran = super.alarmHerd(from);
        List<HerdAnimal> others = level().getEntitiesOfClass(HerdAnimal.class, getBoundingBox().inflate(WARNS, 8.0, WARNS),
                other -> other.isAlive() && other.getType() != getType() && !other.isFleeing());
        others.forEach(other -> other.bolt(from));
        return ran + others.size();
    }

    /** A calf doesn't run: it drops. */
    @Override
    public void startle(Vec3 from, int ticks) {
        if (isBaby() && !isTrusting() && onGround() && !isInWater() && getHealth() >= getMaxHealth()) {
            hide();
        } else {
            super.startle(from, ticks);
        }
    }

    // --- Leaves

    /** Whether it's reaching up for leaves. Works on the client too. */
    public boolean isBrowsing() {
        return entityData.get(DATA_BROWSING);
    }

    /** How often it has browsed. Not saved. */
    public int browsed() {
        return browsed;
    }

    /** It strips a mouthful of leaves off {@code pos}, which grow back; {@code chance} says how often something comes down with them. */
    public void browse(ServerLevel level, BlockPos pos, double chance) {
        BlockState leaves = level.getBlockState(pos);
        if (!leaves.is(BlockTags.LEAVES)) {
            return;
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, leaves), pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, 14,
                0.3, 0.2, 0.3, 0.0);
        playSound(SoundEvents.AZALEA_LEAVES_BREAK, 0.8F, 0.9F);
        browsed++;
        heal(1.0F);
        if (random.nextDouble() >= chance) {
            return;
        }
        for (int i = 0; i < SHAKES; i++) {
            List<ItemStack> drops = Block.getDrops(leaves, level, pos, null, this, ItemStack.EMPTY);
            if (!drops.isEmpty()) {
                drops.forEach(drop -> Block.popResource(level, pos.below(), drop));
                return;
            }
        }
    }

    // --- Charcoal

    /** Whether it has charcoal in it that's still to come out. */
    public boolean isFull() {
        return earthIn > 0;
    }

    /** It has a piece of charcoal. */
    public void eatCharcoal() {
        earthIn = Math.max(1, ForestGrazers.okapiEarthTime());
        heal(4.0F);
        playSound(SoundEvents.DEEPSLATE_BREAK, 0.4F, 1.6F);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(ForestGrazers.OKAPI_CHARCOAL) && isTrusting() && !isBaby()) {
            if (isFull()) {
                return InteractionResult.PASS;
            }
            if (!level().isClientSide()) {
                stack.consume(1, player);
                eatCharcoal();
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            browsing.tick(isBrowsing());
            return;
        }
        if (earthIn > 0 && --earthIn == 0) {
            if (isAsleep() || isInWater()) {
                earthIn = 100; // not here
            } else {
                spawnAtLocation(new ItemStack(ForestGrazers.DARK_EARTH.get(), EARTH));
                playSound(SoundEvents.ROOTED_DIRT_PLACE, 0.7F, 0.8F);
            }
        }
    }

    /** How far up it's reaching for leaves, 0 to 1. Client side. */
    public float getBrowsing(float partialTick) {
        return browsing.at(partialTick);
    }

    // --- The rest

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() || isHidden() ? null : ForestGrazers.OKAPI_CHUFF.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 500;
    }

    @Override
    protected SoundEvent getWarningSound() {
        return ForestGrazers.OKAPI_CHUFF.get();
    }

    @Override
    protected SoundEvent getAlarmSound() {
        return ForestGrazers.OKAPI_ALARM.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ForestGrazers.OKAPI_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ForestGrazers.OKAPI_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.HORSE_STEP, 0.1F, 1.0F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("EarthIn", earthIn);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        earthIn = tag.getInt("EarthIn");
    }

    /** The nearest leaves it can reach that it can get to, or null. */
    @Nullable
    private BlockPos findLeaves() {
        List<BlockPos> leaves = new ArrayList<>();
        BlockPos at = blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-LEAF_SEARCH, LOWEST_LEAF, -LEAF_SEARCH), at.offset(LEAF_SEARCH, HIGHEST_LEAF, LEAF_SEARCH))) {
            if (level().getBlockState(pos).is(BlockTags.LEAVES) && !level().getBlockState(pos.below()).is(BlockTags.LEAVES)) {
                leaves.add(pos.immutable());
            }
        }
        leaves.sort(Comparator.comparingDouble(pos -> pos.distSqr(at)));
        for (BlockPos pos : leaves.subList(0, Math.min(4, leaves.size()))) {
            if (wayTo(pos) != null) {
                return pos;
            }
        }
        return null;
    }

    @Nullable
    private Path wayTo(BlockPos leaves) {
        Path way = WayThere.plan(this, new BlockPos(leaves.getX(), blockPosition().getY(), leaves.getZ()), 2);
        return way != null && way.canReach() ? way : null;
    }

    /** It strolls over to some leaves, stretches up and has them down with its tongue. */
    private final class BrowseGoal extends Goal {
        @Nullable
        private BlockPos leaves;
        @Nullable
        private Path way;
        private int ticks;
        private int pulling;

        BrowseGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (isBaby() || !isAtEase() || isLying() || random.nextInt(reducedTickDelay(260)) != 0) {
                return false;
            }
            leaves = findLeaves();
            way = leaves == null ? null : wayTo(leaves);
            return way != null;
        }

        @Override
        public boolean canContinueToUse() {
            return leaves != null && ticks < 400 && !isFleeing() && level().getBlockState(leaves).is(BlockTags.LEAVES);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            pulling = 0;
            getNavigation().moveTo(way, 0.9);
        }

        @Override
        public void tick() {
            if (leaves == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            Vec3 at = Vec3.atCenterOf(leaves);
            getLookControl().setLookAt(at.x, at.y, at.z, 20.0F, 40.0F);
            if (pulling == 0 && !getNavigation().isDone()) {
                return;
            }
            if (pulling++ == 0) {
                entityData.set(DATA_BROWSING, true);
            }
            if (pulling % 18 == 0) {
                playSound(SoundEvents.GRASS_HIT, 0.6F, 1.0F);
            }
            if (pulling >= BROWSE_TIME) {
                BlockPos eaten = leaves;
                leaves = null;
                browse(level, eaten, ForestGrazers.okapiBrowseDropChance());
            }
        }

        @Override
        public void stop() {
            leaves = null;
            way = null;
            entityData.set(DATA_BROWSING, false);
            getNavigation().stop();
        }
    }
}
