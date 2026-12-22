package io.github.reiko45.reikosfarming.wetland;

import io.github.reiko45.reikosfarming.otter.Otters;
import io.github.reiko45.reikosfarming.pond.PondFishing;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/**
 * A wetland bird that fishes under water: a cormorant or a loon. It goes after a wild fish it can see from above, or, in water deep
 * enough, looks for one down there. It never touches the fish in a Fish Feeder's pond.
 */
public abstract class DivingBird extends MarshBird {
    /** How far off it sees a fish, in blocks. */
    public static final int SIGHT = 14;
    /** How long it stays under at most, and how long it takes to turn a fish up where it sees none, in ticks. */
    public static final int BREATH = 260;
    public static final int SEARCH_TIME = 130;

    /** Not saved. */
    private int dives;
    private int caught;

    protected DivingBird(EntityType<? extends DivingBird> type, Level level) {
        super(type, level);
    }

    @Override
    protected TagKey<Item> foodTag() {
        return Shores.FISH;
    }

    public int dives() {
        return dives;
    }

    public int caught() {
        return caught;
    }

    /** Whether it wants to go fishing now. */
    protected abstract boolean wantsToFish();

    /** It has come up with {@code fish}. */
    protected abstract void cameUpWith(ServerLevel level, ItemStack fish);

    /** It has come up, with a fish or without one. */
    protected void cameUp() {
    }

    /** Whether there's a wild fish it might find in the water at {@code pos}: two blocks deep or more, and no one's pond. */
    public static boolean isFishable(ServerLevel level, BlockPos pos) {
        return Shores.isWater(level, pos) && Shores.isWater(level, pos.below()) && PondFishing.feederCovering(level, Vec3.atCenterOf(pos)).isEmpty();
    }

    /** What's to be had out of the water here without a rod: a fish, whatever fish there are. */
    private ItemStack turnUp(ServerLevel level) {
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, position())
                .withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD))
                .create(LootContextParamSets.FISHING);
        List<ItemStack> found = level.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.FISHING_FISH).getRandomItems(params);
        ItemStack fish = found.isEmpty() ? ItemStack.EMPTY : found.getFirst();
        return isFood(fish) ? fish.copyWithCount(1) : new ItemStack(Items.COD); // not a pufferfish: it knows better
    }

    /** Down it goes after a fish. */
    protected final class DiveGoal extends Goal {
        private Vec3 over = Vec3.ZERO;
        private Vec3 to = Vec3.ZERO;
        @Nullable
        private Entity prey;
        private int ticks;
        private int under;
        private boolean done;

        public DiveGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (isBaby() || isLeashed() || isFlying() || isDiving() || !isOut() || isInLove() || !getCarried().isEmpty() || !getPassengers().isEmpty()
                    || (tickCount + getId()) % 20 > 1 || !wantsToFish() || !(level() instanceof ServerLevel level)) {
                return false;
            }
            prey = null;
            for (Entity fish : level.getEntities(DivingBird.this, getBoundingBox().inflate(SIGHT, 8.0, SIGHT), Shores::isWildFish)) {
                if (prey == null || fish.distanceToSqr(DivingBird.this) < prey.distanceToSqr(DivingBird.this)) {
                    prey = fish;
                }
            }
            if (prey != null) {
                over = prey.position();
                return true;
            }
            Vec3 water = landingNear(position(), 0.0, 14.0, pos -> isFishable(level, pos));
            if (water == null) {
                return false;
            }
            over = water;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return !done && ticks < 700 && under < BREATH && (isFlying() || isDiving() || ticks < 5);
        }

        @Override
        public void start() {
            ticks = 0;
            under = 0;
            done = false;
            if (isPassenger()) {
                stopRiding(); // out of the boat
            }
            if (!isInWater() && !takeOff()) {
                done = true;
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (done) {
                return; // it has what it came for
            }
            if (prey != null && !Shores.isWildFish(prey)) {
                prey = null;
            }
            if (!isDiving()) {
                if (isInWater()) {
                    goUnder();
                    return;
                }
                if (prey != null) {
                    over = prey.position();
                }
                double flat = over.subtract(position()).horizontalDistance();
                steer(flat > 2.5 ? over.add(0.0, 3.0, 0.0) : over.add(0.0, -1.5, 0.0), flat > 2.5 ? cruise() : 0.5);
                return;
            }
            under++;
            setAirSupply(getMaxAirSupply());
            if (level() instanceof ServerLevel level) {
                if (under % 3 == 0) {
                    level.sendParticles(ParticleTypes.BUBBLE, getX(), getY() + 0.3, getZ(), 1, 0.1, 0.1, 0.1, 0.01);
                }
                if (prey != null) {
                    steer(prey.position().add(0.0, -0.1, 0.0), 0.32);
                    if (prey.distanceToSqr(DivingBird.this) < 1.7) {
                        ItemStack fish = Otters.catchOf(prey);
                        prey.discard();
                        prey = null;
                        come(level, fish);
                    }
                    return;
                }
                if (under >= SEARCH_TIME && (isFishable(level, blockPosition()) || isFishable(level, blockPosition().above()))) {
                    come(level, turnUp(level));
                    return;
                }
            }
            if (position().distanceToSqr(to) < 0.7 || horizontalCollision || verticalCollision || under % 40 == 0) {
                to = pickUnder();
            }
            steer(to, 0.24);
        }

        private void goUnder() {
            setDiving(true);
            setAction(Action.SWIMMING);
            dives++;
            to = pickUnder();
            if (level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.4, getZ(), 20, 0.25, 0.1, 0.25, 0.1);
            }
            playSound(SoundEvents.GENERIC_SPLASH, 0.3F, 1.4F);
        }

        private void come(ServerLevel level, ItemStack fish) {
            caught++;
            done = true;
            cameUpWith(level, fish);
        }

        private Vec3 pickUnder() {
            for (int tries = 0; tries < 12; tries++) {
                Vec3 spot = position().add((random.nextDouble() - 0.5) * 7.0, (random.nextDouble() - 0.65) * 4.0, (random.nextDouble() - 0.5) * 7.0);
                BlockPos at = BlockPos.containing(spot);
                if (Shores.isWater(level(), at) && Shores.isWater(level(), at.above()) && level().getBlockState(at).getCollisionShape(level(), at).isEmpty()) {
                    return spot;
                }
            }
            return new Vec3(over.x, getY(), over.z);
        }

        @Override
        public void stop() {
            if (isDiving()) {
                setDiving(false);
                cameUp();
            }
            if (getAction() == Action.SWIMMING) {
                setAction(Action.NONE);
            }
            if (isFlying() && getLanding() == null) {
                release();
            }
            prey = null;
        }
    }
}
