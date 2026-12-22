package io.github.reiko45.reikosfarming.ape;

import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import io.github.reiko45.reikosfarming.wildbird.WildBirds;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * An orangutan: shaggy, thoughtful, and by itself most of its life but for a mother and her baby. A grown male has broad cheek pads and
 * a call that carries for miles.
 *
 * <ul>
 *   <li>When it rains it breaks off a big leaf and sits it out with that over its head.</li>
 *   <li>It learns by watching. One that trusts you and sees you harvest a crop goes and picks another ripe one nearby, and tosses you
 *       what it got: {@code orangutanCopies} for every one of yours.</li>
 *   <li>It sleeps in a leaf nest it makes each night ({@link NestGoal}).</li>
 * </ul>
 */
public class OrangutanEntity extends PrimateEntity {
    public static final List<String> COATS = List.of("bornean", "sumatran");
    /** From how far off it watches what you're doing, and how far from there it picks, in blocks. */
    public static final double WATCH_RANGE = 14.0;
    public static final int PICK_RANGE = 7;
    /** How many pickings it remembers it has still to do. */
    public static final int MOST_COPIES = 8;

    /** Whom it's copying, where it saw it done last, and how many more times it means to do it. */
    @Nullable
    private UUID teacher;
    @Nullable
    private BlockPos seenAt;
    private int copies;
    private int picked;

    public OrangutanEntity(EntityType<? extends OrangutanEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void addOwnGoals() {
        goalSelector.addGoal(4, new CopyGoal());
        goalSelector.addGoal(7, new ShelterGoal());
        goalSelector.addGoal(10, new NestGoal(this));
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    public TagKey<Item> food() {
        return Apes.ORANGUTAN_FOOD;
    }

    @Override
    protected ItemStack snack() {
        return new ItemStack(random.nextBoolean() ? Items.MELON_SLICE : Items.SWEET_BERRIES);
    }

    /** It keeps itself to itself. */
    @Override
    protected boolean isSociable() {
        return false;
    }

    @Override
    protected boolean isMaleInTroop(int index) {
        return index == 0 && random.nextBoolean();
    }

    /** Whether it has a grown male's broad cheek pads. Works on the client too. */
    public boolean hasCheekPads() {
        return isMale() && !isBaby();
    }

    // --- Learning by watching

    /** {@code player} has harvested something at {@code pos}: every trusting orangutan watching means to have a go itself. */
    public static void watch(ServerLevel level, BlockPos pos, Player player) {
        int each = Apes.orangutanCopies();
        if (each <= 0) {
            return;
        }
        for (OrangutanEntity ape : level.getEntitiesOfClass(OrangutanEntity.class, new AABB(pos).inflate(WATCH_RANGE),
                other -> other.isAlive() && other.isTrusting() && !other.isBaby() && !other.isAsleep())) {
            ape.learn(player, pos, each);
        }
    }

    /** It has seen {@code player} harvest at {@code pos}, and means to do the same {@code times} times. */
    public void learn(Player player, BlockPos pos, int times) {
        teacher = player.getUUID();
        seenAt = pos.immutable();
        copies = Math.min(MOST_COPIES, copies + times);
    }

    /** How many more times it means to copy what it saw. */
    public int copies() {
        return copies;
    }

    /** How many crops it has picked for somebody. Not saved. */
    public int picked() {
        return picked;
    }

    /** It picks the ripe crop at {@code pos}, replants it, and tosses what it got to {@code player}. Returns whether it was ripe. */
    public boolean pickFor(ServerLevel level, BlockPos pos, Player player) {
        boolean done = RightClickHarvest.harvest(level, pos, level.getBlockState(pos), player, ItemStack.EMPTY, stack -> {
            ItemEntity toss = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, stack.copy());
            Vec3 to = player.position().subtract(toss.position());
            toss.setDeltaMovement(to.x * 0.09, 0.26 + Math.max(0.0, to.y) * 0.05, to.z * 0.09);
            toss.setPickUpDelay(10);
            level.addFreshEntity(toss);
        });
        if (done) {
            picked++;
            swing(InteractionHand.MAIN_HAND);
            playSound(Apes.ORANGUTAN_SQUEAK.get(), 0.7F, getVoicePitch());
        }
        return done;
    }

    // --- Its voice

    @Override
    public void aiStep() {
        super.aiStep();
        if (level() instanceof ServerLevel level && hasCheekPads() && !isAsleep() && WildBirds.isDawn(level) && random.nextInt(700) == 0) {
            playSound(Apes.ORANGUTAN_LONG_CALL.get(), 3.5F, 0.95F + random.nextFloat() * 0.1F);
        }
    }

    @Override
    protected SoundEvent getCall() {
        return Apes.ORANGUTAN_SQUEAK.get();
    }

    @Override
    protected SoundEvent getAlarmCall() {
        return Apes.ORANGUTAN_SQUEAK.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Apes.ORANGUTAN_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Apes.ORANGUTAN_DEATH.get();
    }

    // --- Goals

    /** It has seen you harvest: it does one too. */
    private final class CopyGoal extends Goal {
        private static final double REACH = 2.1;
        private static final int GIVE_UP_TIME = 200;

        @Nullable
        private BlockPos crop;
        @Nullable
        private Path path;
        private int ticks;
        private int nextLook;
        private boolean done;

        CopyGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Nullable
        private Player teacher() {
            Player player = teacher == null ? null : level().getPlayerByUUID(teacher);
            return player != null && player.isAlive() && !player.isSpectator() && distanceToSqr(player) <= 32.0 * 32.0 ? player : null;
        }

        @Override
        public boolean canUse() {
            if (copies <= 0 || seenAt == null || --nextLook > 0 || !isTrusting() || !isAtEase() || isLeashed()) {
                return false;
            }
            nextLook = reducedTickDelay(10);
            if (teacher() == null || !findCrop()) {
                copies = 0; // nothing left to pick, or nobody to pick it for
                return false;
            }
            return true;
        }

        private boolean findCrop() {
            List<BlockPos> ripe = new ArrayList<>();
            for (BlockPos pos : BlockPos.betweenClosed(seenAt.offset(-PICK_RANGE, -2, -PICK_RANGE), seenAt.offset(PICK_RANGE, 2, PICK_RANGE))) {
                if (RightClickHarvest.isRipeHarvestableCrop(level().getBlockState(pos))) {
                    ripe.add(pos.immutable());
                }
            }
            ripe.sort(Comparator.comparingDouble(pos -> pos.distSqr(blockPosition())));
            for (BlockPos pos : ripe.subList(0, Math.min(4, ripe.size()))) {
                Path way = WayThere.planBeside(OrangutanEntity.this, pos, 1);
                if (way != null && way.canReach()) {
                    crop = pos;
                    path = way;
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return !done && crop != null && ticks < GIVE_UP_TIME && isAtEase() && RightClickHarvest.isRipeHarvestableCrop(level().getBlockState(crop));
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            done = false;
            getNavigation().moveTo(path, 1.25);
        }

        @Override
        public void tick() {
            if (done || crop == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            Vec3 middle = Vec3.atCenterOf(crop);
            getLookControl().setLookAt(middle);
            if (Mth.square(middle.x - getX()) + Mth.square(middle.z - getZ()) <= REACH * REACH && Math.abs(middle.y - getY()) < 2.5) {
                getNavigation().stop();
                Player player = teacher();
                if (player != null) {
                    pickFor(level, crop, player);
                }
                copies--;
                done = true;
            } else if (getNavigation().isDone()) {
                getMoveControl().setWantedPosition(middle.x, crop.getY(), middle.z, 1.0);
            }
        }

        @Override
        public void stop() {
            if (!done) {
                copies = Math.max(0, copies - 1);
            }
            crop = null;
            path = null;
            getNavigation().stop();
        }
    }

    /** Whether it's getting rained on. */
    public boolean isGettingWet() {
        return level().isRainingAt(BlockPos.containing(getX(), getEyeY(), getZ()));
    }

    /** It's raining: it sits down with a big leaf over its head till that's over, or for a good while at least. */
    private final class ShelterGoal extends Goal {
        private static final int SHELTER_TIME = 900;

        private int ticks;
        private int nextLook;

        ShelterGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(20);
            return isAtEase() && !level().isNight() && !isBaby() && isGettingWet();
        }

        @Override
        public boolean canContinueToUse() {
            return isAtEase() && ticks < SHELTER_TIME && !level().isNight() && isGettingWet() && copies == 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            getNavigation().stop();
            carry(new ItemStack(Items.BIG_DRIPLEAF));
            setAction(Action.SHELTER);
        }

        @Override
        public void tick() {
            ticks++;
        }

        @Override
        public void stop() {
            carry(ItemStack.EMPTY);
            setAction(Action.NONE);
            nextLook = reducedTickDelay(120);
        }
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.12F, 0.9F);
    }
}
