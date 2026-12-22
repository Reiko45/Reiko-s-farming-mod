package io.github.reiko45.reikosfarming.savanna;

import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.predator.PredatorEntity;
import io.github.reiko45.reikosfarming.predator.Predators;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * A giraffe: the savanna's lookout, with its head up where the leaves are.
 *
 * <ul>
 *   <li>It browses on leaves {@value #LOWEST_LEAF} to {@value #HIGHEST_LEAF} blocks off the ground, which grow back as fast as it
 *       eats them, and shakes down what else is up there: saplings, sticks, the odd apple.</li>
 *   <li>From up there it sees a big cat coming {@value #LOOKOUT_RANGE} blocks off, even one creeping through the grass. Its snort
 *       tells every herd within {@value #WARNING_REACH} blocks to run, and tells the cat it's been seen, so it gives up.</li>
 *   <li>One that trusts people looks out for the farm as well: coyotes, bobcats and foxes it spots are lit up for a while, and slip
 *       away.</li>
 * </ul>
 */
public class GiraffeEntity extends HerdAnimal {
    public static final List<String> COATS = List.of("reticulated", "masai", "nubian");
    public static final float SHY_DISTANCE = 9.0F;
    /** How high up it browses, in blocks above its feet. */
    public static final int LOWEST_LEAF = 3;
    public static final int HIGHEST_LEAF = 5;
    /** How far off it goes for leaves. */
    public static final int BROWSE_RANGE = 8;
    /** How long it pulls at a branch, in ticks. */
    public static final int BROWSE_TIME = 70;
    /** How far it sees a hunter, and how far off the herds heed its snort. */
    public static final int LOOKOUT_RANGE = 32;
    public static final int WARNING_REACH = 24;
    /** How long it's quiet between warnings, in ticks. */
    public static final int LOOKOUT_REST = 400;

    /** When it'll next sound a warning, as a game time. Not saved. */
    private long nextWarning;
    /** How often it has browsed. Not saved. */
    private int browsed;

    public GiraffeEntity(EntityType<? extends GiraffeEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
                .add(Attributes.STEP_HEIGHT, 1.25)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void addOwnGoals() {
        super.addOwnGoals();
        goalSelector.addGoal(9, new BrowseGoal());
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    protected TagKey<Item> food() {
        return Savanna.GIRAFFE_FOOD;
    }

    @Override
    protected float shyDistance() {
        return SHY_DISTANCE;
    }

    @Override
    public double warnDistance() {
        return 0.0;
    }

    @Override
    public double guardDistance() {
        return 0.0;
    }

    @Override
    protected boolean charges() {
        return false;
    }

    /** It's a long way down to the grass: it browses instead. */
    @Override
    protected boolean canGraze() {
        return false;
    }

    // --- The lookout

    /** The nearest hunter it can see from up there: a big cat up and about or, for one that trusts people, a farm's raider too. */
    @Nullable
    public LivingEntity spotHunter() {
        if (isBaby()) {
            return null;
        }
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(LOOKOUT_RANGE, 12.0, LOOKOUT_RANGE),
                        other -> other.isAlive() && isHunter(other) && distanceToSqr(other) <= LOOKOUT_RANGE * LOOKOUT_RANGE
                                && hasLineOfSight(other))
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    private boolean isHunter(LivingEntity other) {
        if (other instanceof SafariAnimal cat) {
            return cat.isHunter() && !cat.isAsleep() && !cat.isBaby() && !cat.isFleeing();
        }
        return isTrusting() && other.getType().is(Predators.LIVESTOCK_PREDATORS)
                && !(other instanceof PredatorEntity predator && (predator.isAsleep() || predator.isFleeing()));
    }

    /** It snorts at {@code hunter}: the herds within {@value #WARNING_REACH} blocks run, and the hunter knows it's been seen. Returns
     * how many ran. */
    public int sendWarning(LivingEntity hunter) {
        nextWarning = level().getGameTime() + LOOKOUT_REST;
        getLookControl().setLookAt(hunter);
        call(Savanna.GIRAFFE_SNORT.get(), 1.8F);
        if (isTrusting()) {
            hunter.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0, false, false));
        }
        if (hunter instanceof SafariAnimal cat) {
            cat.spotted(position());
            List<HerdAnimal> herds = level().getEntitiesOfClass(HerdAnimal.class,
                    getBoundingBox().inflate(WARNING_REACH, 12.0, WARNING_REACH),
                    other -> other.isAlive() && other.fearsCats() && other.distanceToSqr(hunter) <= WARNING_REACH * WARNING_REACH);
            herds.forEach(other -> other.bolt(hunter.position()));
            return herds.size();
        }
        if (hunter instanceof PredatorEntity predator) {
            predator.seeOff(position());
        }
        return 0;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() && (tickCount + getId()) % 20 == 0 && !isHeadDown() && level().getGameTime() >= nextWarning) {
            LivingEntity hunter = spotHunter();
            if (hunter != null) {
                sendWarning(hunter);
            }
        }
    }

    // --- Browsing

    /** The nearest leaves it can reach from somewhere it can walk to, or null. */
    @Nullable
    public BlockPos findLeaves(ServerLevel level) {
        BlockPos at = blockPosition();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-BROWSE_RANGE, LOWEST_LEAF, -BROWSE_RANGE),
                at.offset(BROWSE_RANGE, HIGHEST_LEAF, BROWSE_RANGE))) {
            double dx = pos.getX() - at.getX();
            double dz = pos.getZ() - at.getZ();
            double distance = dx * dx + dz * dz;
            if (distance < bestDistance && level.getBlockState(pos).is(BlockTags.LEAVES)) {
                best = pos.immutable();
                bestDistance = distance;
            }
        }
        return best;
    }

    /** The way to where it can reach {@code leaves} from: it doesn't have to stand right under them. */
    @Nullable
    private Path wayTo(BlockPos leaves) {
        Path way = WayThere.plan(this, new BlockPos(leaves.getX(), blockPosition().getY(), leaves.getZ()), 3);
        return way != null && way.canReach() ? way : null;
    }

    /** It pulls a mouthful of leaves off {@code pos}, and down comes whatever breaking them would have dropped. They grow back. */
    public void browse(ServerLevel level, BlockPos pos) {
        BlockState leaves = level.getBlockState(pos);
        if (!leaves.is(BlockTags.LEAVES)) {
            return;
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, leaves), pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, 14,
                0.3, 0.2, 0.3, 0.0);
        playSound(SoundEvents.AZALEA_LEAVES_BREAK, 1.0F, 0.8F);
        for (ItemStack drop : Block.getDrops(leaves, level, pos, null, this, ItemStack.EMPTY)) {
            Block.popResource(level, pos.below(), drop);
        }
        browsed++;
        heal(1.0F);
    }

    /** How often it has browsed. Not saved. */
    public int browsed() {
        return browsed;
    }

    // --- The rest

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return Savanna.GIRAFFE_HUM.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 500; // quiet animals
    }

    @Override
    protected SoundEvent getWarningSound() {
        return Savanna.GIRAFFE_SNORT.get();
    }

    @Override
    protected SoundEvent getAlarmSound() {
        return Savanna.GIRAFFE_SNORT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Savanna.GIRAFFE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Savanna.GIRAFFE_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.HORSE_STEP, 0.15F, 0.8F);
    }

    /** It strolls over to a tree, stretches up its neck and browses. */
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
            if (isBaby() || !onGround() || random.nextInt(reducedTickDelay(300)) != 0 || !(level() instanceof ServerLevel level)) {
                return false;
            }
            leaves = findLeaves(level);
            way = leaves == null ? null : wayTo(leaves);
            return way != null;
        }

        @Override
        public boolean canContinueToUse() {
            return leaves != null && ticks < 400 && level().getBlockState(leaves).is(BlockTags.LEAVES);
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
            pulling++;
            if (pulling % 18 == 0) {
                playSound(SoundEvents.GRASS_HIT, 0.7F, 0.9F);
            }
            if (pulling >= BROWSE_TIME) {
                browse(level, leaves);
                leaves = null;
            }
        }

        @Override
        public void stop() {
            leaves = null;
            way = null;
            getNavigation().stop();
        }
    }
}
