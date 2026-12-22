package io.github.reiko45.reikosfarming.wetland;

import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.shorebird.ShoreBird;
import io.github.reiko45.reikosfarming.shorebird.Shorebirds;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A bird of the wetlands: a crane, a stork, a shoebill, a cormorant or a loon (see {@link WetlandBirds}). It flies, wades or floats like
 * the birds of the shore, comes in more than one kind, and takes its food from the hand, after which it trusts people.
 */
public abstract class MarshBird extends ShoreBird {
    /** What it's doing. Each bird does some of these. */
    public enum Action {
        NONE,
        /** Poking about for something to eat, head down. */
        PROBING,
        /** Standing on one leg, half asleep. */
        RESTING,
        /** A pair of cranes dancing. */
        DANCING,
        /** A stork throwing its head back and clattering its bill. */
        CLATTERING,
        /** A shoebill bowing to someone. */
        BOWING,
        /** A shoebill staring something down, or lunging at a fish. */
        STARING, STRIKING,
        /** A cormorant holding its wings out to dry. */
        DRYING,
        /** Swimming under water. */
        SWIMMING,
        /** A loon calling, its head up. */
        WAILING
    }

    protected MarshBird(EntityType<? extends MarshBird> type, Level level) {
        super(type, level);
    }

    /** The names of the kinds it comes in, the commonest first. */
    public abstract List<String> kinds();

    /** What it eats from the hand, follows and breeds on. */
    protected abstract TagKey<Item> foodTag();

    /** Which of {@link #kinds} it is. Works on the client too. */
    public String getKind() {
        List<String> kinds = kinds();
        int id = kindId();
        return kinds.get(id >= 0 && id < kinds.size() ? id : 0);
    }

    public void setKind(String kind) {
        setKindId(Math.max(0, kinds().indexOf(kind)));
    }

    public Action getAction() {
        int action = actionId();
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    protected void setAction(Action action) {
        setActionId(action.ordinal());
    }

    // --- Hand feeding and chicks

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(foodTag());
    }

    /** {@code player} has just fed it. Server side. */
    protected void onFed(ServerLevel level, Player player) {
    }

    /** Whether it takes food even though it has eaten. */
    protected boolean wantsMore() {
        return false;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isFood(stack)) {
            return super.mobInteract(player, hand);
        }
        ItemStack eaten = stack.copyWithCount(1);
        InteractionResult result = super.mobInteract(player, hand);
        if (!result.consumesAction()) {
            if (isBaby() || isTrusting() && !isHungry() && !wantsMore()) {
                return InteractionResult.PASS;
            }
            usePlayerItem(player, hand, stack);
            result = InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (level() instanceof ServerLevel level) {
            fed();
            setTrusting(true);
            heal(2.0F);
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, eaten), getX(), getEyeY(), getZ(), 5, 0.1, 0.05, 0.1, 0.03);
            playSound(SoundEvents.PARROT_EAT, 0.8F, 0.7F);
            onFed(level, player);
        }
        return result;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        if (!(getType().create(level) instanceof MarshBird chick)) {
            return null;
        }
        chick.setKind(otherParent instanceof MarshBird other && random.nextBoolean() ? other.getKind() : getKind());
        chick.setTrusting(true);
        chick.setHome(getHome());
        return chick;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isBaby() ? Shorebirds.CHICK.get() : super.getAmbientSound();
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", getKind());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(tag.getString("Kind"));
    }

    // --- Goals they share

    /** Whether it could stand at {@code pos}, dry or in water one block deep. */
    public static boolean isFooting(Level level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() && Shores.isOpen(level, pos.above())
                && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    /** It walks off a little way and pokes about there for something to eat; in the shallows, if there are any. */
    protected class ProbeGoal extends Goal {
        private final int interval;
        @Nullable
        private BlockPos spot;
        private int ticks;
        private int time;

        /** {@code interval}: how often, in ticks, on average. */
        public ProbeGoal(int interval) {
            this.interval = interval;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (isBaby() || isFlying() || isPassenger() || !isOut() || getAction() != Action.NONE
                    || random.nextInt(reducedTickDelay(isHungry() ? interval / 3 : interval)) != 0) {
                return false;
            }
            spot = Shores.nearest(level(), blockPosition(), 9, 3, pos -> Shores.isWater(level(), pos) && isFooting(level(), pos) && random.nextInt(6) == 0);
            if (spot == null) {
                spot = Shores.nearest(level(), blockPosition(), 7, 2, pos -> isFooting(level(), pos) && random.nextInt(12) == 0);
            }
            return spot != null;
        }

        @Override
        public boolean canContinueToUse() {
            return spot != null && ticks < 400 && time > 0 && !isFlying();
        }

        @Override
        public void start() {
            ticks = 0;
            time = 60 + random.nextInt(100);
            if (spot != null) {
                getNavigation().moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 0.8);
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (!getNavigation().isDone()) {
                return;
            }
            setAction(Action.PROBING);
            if (--time % 25 == 0 && isInWater()) {
                playSound(Shorebirds.DABBLE.get(), 0.3F, 0.9F);
            }
            if (time <= 0) {
                fed();
            }
        }

        @Override
        public void stop() {
            spot = null;
            if (getAction() == Action.PROBING) {
                setAction(Action.NONE);
            }
        }
    }

    /** It stands about on one leg for a good while; all night if it's dark. */
    protected class RestGoal extends Goal {
        private int time;

        public RestGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return !isBaby() && !isFlying() && !isPassenger() && getAction() == Action.NONE && getNavigation().isDone() && (onGround() || isInWater())
                    && random.nextInt(reducedTickDelay(isOut() ? 1000 : 60)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return !isFlying() && (--time > 0 || !isOut());
        }

        @Override
        public void start() {
            time = 100 + random.nextInt(240);
            getNavigation().stop();
            setAction(Action.RESTING);
        }

        @Override
        public void stop() {
            if (getAction() == Action.RESTING) {
                setAction(Action.NONE);
            }
        }
    }
}
