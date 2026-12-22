package io.github.reiko45.reikosfarming.wetland;

import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * A cormorant (see {@link WetlandBirds}): black, snake-necked, and the best fisher on the river.
 *
 * <ul>
 *   <li>Feed it a fish and it works for you: every so often ({@code cormorantCatchTime}) it dives and brings you what it catches.</li>
 *   <li>It can count. It brings {@value #FAIR_SHARE} fish, and then it wants one of its own before it brings any more.</li>
 *   <li>Its feathers get soaked, so after each dive it stands on its {@link CormorantPerchBlock perch}, or anywhere dry, with its wings
 *       held out ({@link DryGoal}).</li>
 *   <li>It rides in a boat like anyone, and hops out to fish.</li>
 * </ul>
 */
public class CormorantEntity extends DivingBird {
    public static final String GREAT = "great";
    public static final String DOUBLE_CRESTED = "double_crested";
    public static final String PIED = "pied";
    public static final List<String> KINDS = List.of(GREAT, DOUBLE_CRESTED, PIED);
    /** How many fish it brings before it wants one. */
    public static final int FAIR_SHARE = 7;
    /** How far off its owner can be, in blocks. */
    public static final double OWNER_RANGE = 32.0;
    /** How long it dries its wings, in ticks. */
    public static final int DRY_TIME = 260;

    @Nullable
    private UUID owner;
    /** How many fish it's brought since it was last given one. */
    private int brought;
    private int wetTicks;
    private long nextTrip = NEVER;

    public CormorantEntity(EntityType<? extends CormorantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FlyGoal());
        goalSelector.addGoal(1, new BringGoal());
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(4, new DryGoal());
        goalSelector.addGoal(5, new DiveGoal());
        goalSelector.addGoal(6, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(7, new RoamGoal(2000) {
            @Override
            protected Vec3 homeSpot() {
                return getHome() == null ? null : CormorantPerchBlock.top(getHome());
            }
        });
        goalSelector.addGoal(8, new PaddleGoal());
        goalSelector.addGoal(9, new RandomStrollGoal(this, 0.8, 200) {
            @Override
            public boolean canUse() {
                return !isOnPerch() && super.canUse();
            }
        });
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
    }

    @Override
    public List<String> kinds() {
        return KINDS;
    }

    @Override
    protected int hungerTime() {
        return 6000;
    }

    @Override
    protected double flushRadius() {
        return 4.5;
    }

    @Override
    protected double cruise() {
        return 0.42;
    }

    @Override
    protected SoundEvent call() {
        return WetlandBirds.CORMORANT_GRUNT.get();
    }

    // --- Its owner

    @Nullable
    public UUID getOwner() {
        return owner;
    }

    public void setOwner(@Nullable UUID owner) {
        this.owner = owner;
    }

    public int brought() {
        return brought;
    }

    public void setBrought(int brought) {
        this.brought = brought;
    }

    /** Whether it's brought its share, and waits for a fish of its own. */
    public boolean wantsItsShare() {
        return brought >= FAIR_SHARE;
    }

    public boolean isWet() {
        return wetTicks > 0;
    }

    /** Whoever it fishes for, if they're close enough, or null. */
    @Nullable
    private Player ownerNear() {
        if (owner == null) {
            return null;
        }
        for (Player player : level().players()) {
            if (owner.equals(player.getUUID()) && player.isAlive() && !player.isSpectator() && player.distanceToSqr(this) < OWNER_RANGE * OWNER_RANGE) {
                return player;
            }
        }
        return null;
    }

    @Override
    protected boolean wantsMore() {
        return brought > 0;
    }

    @Override
    protected void onFed(ServerLevel level, Player player) {
        owner = player.getUUID();
        brought = 0;
        // It's off again before long.
        nextTrip = Math.min(nextTrip == NEVER ? Long.MAX_VALUE : nextTrip, level.getGameTime() + 100);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && player.getItemInHand(hand).isEmpty() && !isBaby()) {
            if (!level().isClientSide()) {
                String how = owner == null ? "wild" : !player.getUUID().equals(owner) ? "others" : wantsItsShare() ? "share" : "working";
                player.displayClientMessage(Component.translatable("entity.reikosfarming.cormorant." + how, brought, FAIR_SHARE), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    // --- Fishing

    @Override
    protected boolean wantsToFish() {
        if (isWet()) {
            return false;
        }
        if (isHungry()) {
            return true;
        }
        if (nextTrip == NEVER) {
            nextTrip = level().getGameTime() + random.nextInt(Math.max(1, WetlandBirds.cormorantCatchTime()));
        }
        return owner != null && !wantsItsShare() && level().getGameTime() >= nextTrip && ownerNear() != null;
    }

    @Override
    protected void cameUpWith(ServerLevel level, ItemStack fish) {
        carry(fish);
        int time = WetlandBirds.cormorantCatchTime();
        nextTrip = level.getGameTime() + time * 3L / 4L + random.nextInt(Math.max(1, time / 2));
    }

    @Override
    protected void cameUp() {
        wetTicks = DRY_TIME;
    }

    /** It lays its fish at {@code player}'s feet. */
    public void give(Player player) {
        ItemStack fish = getCarried();
        carry(ItemStack.EMPTY);
        ItemEntity item = spawnAtLocation(fish, 0.4F);
        if (item != null) {
            item.setNoPickUpDelay();
            item.setDeltaMovement(player.position().subtract(position()).scale(0.14).add(0.0, 0.16, 0.0));
        }
        brought++;
        playSound(call(), 0.9F, getVoicePitch());
        if (wantsItsShare()) {
            player.displayClientMessage(Component.translatable("entity.reikosfarming.cormorant.counts", brought), true);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() && wetTicks > 0 && isPassenger()) {
            wetTicks--; // it drip-dries in the boat
        }
    }

    @Override
    protected void checkHome(ServerLevel level) {
        BlockPos home = getHome();
        if (home != null && level.isLoaded(home) && !level.getBlockState(home).is(WetlandBirds.CORMORANT_PERCH.get())) {
            setHome(null);
        }
        if (getHome() == null && !isBaby()) {
            for (BlockPos perch : Shores.blocksNear(level, WetlandBirds.CORMORANT_PERCH_POI.getKey(), blockPosition(), RANGE)) {
                if (CormorantPerchBlock.residents(level, perch).isEmpty()) {
                    setHome(perch);
                    break;
                }
            }
        }
    }

    private boolean isOnPerch() {
        return getHome() != null && CormorantPerchBlock.top(getHome()).distanceToSqr(position()) < 0.8;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return super.requiresCustomPersistence() || owner != null;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        FlockData flock = groupData instanceof FlockData data ? data : new FlockData(KINDS.get(level.getRandom().nextInt(KINDS.size())));
        setKind(flock.kind);
        return super.finalizeSpawn(level, difficulty, spawnType, flock);
    }

    private static final class FlockData extends AgeableMob.AgeableMobGroupData {
        private final String kind;

        FlockData(String kind) {
            super(0.1F);
            this.kind = kind;
        }
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
        tag.putInt("Brought", brought);
        tag.putInt("Wet", wetTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        brought = tag.getInt("Brought");
        wetTicks = tag.getInt("Wet");
    }

    // --- Goals

    /** With a fish in its bill, it comes to whoever it works for; with no one about, it eats it. */
    private final class BringGoal extends Goal {
        private int ticks;

        BringGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !getCarried().isEmpty() && !isFlying() && !isDiving();
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            Player player = wantsItsShare() ? null : ownerNear();
            if (player == null) {
                if (ticks > 30) {
                    eatCarried();
                }
                return;
            }
            getLookControl().setLookAt(player);
            double far = distanceToSqr(player);
            if (far < 9.0 || ticks > 400) {
                give(player);
            } else if (far > 36.0 && ticks % 40 == 5) {
                Vec3 beside = landingNear(player.position(), 0.5, 2.5, pos -> Math.abs(pos.getY() - player.getY()) < 3.0);
                if (beside != null) {
                    flyTo(beside, 2.5);
                }
            } else if (isInWater()) {
                getMoveControl().setWantedPosition(player.getX(), getY(), player.getZ(), 1.2);
            } else if (ticks % 10 == 0) {
                getNavigation().moveTo(player, 1.2);
            }
        }
    }

    /** Soaked, it finds somewhere to stand and holds its wings out till they're dry. */
    private final class DryGoal extends Goal {
        @Nullable
        private Vec3 spot;
        private int ticks;

        DryGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return isWet() && !isFlying() && !isDiving() && !isPassenger();
        }

        @Override
        public void start() {
            ticks = 0;
            spot = isOnPerch() ? null : getHome() != null ? CormorantPerchBlock.top(getHome())
                    : landingNear(position(), 0.0, 16.0, pos -> !Shores.isWater(level(), pos) && Shores.waterNear(level(), pos, 5, 1) != null);
            if (spot != null && (isInWater() || spot.distanceToSqr(position()) > 4.0)) {
                flyTo(spot, 2.0);
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (isInWater() && ticks < 200) {
                return; // nowhere to stand: it dries as well as it can
            }
            getNavigation().stop();
            setAction(Action.DRYING);
            if (--wetTicks <= 0) {
                playSound(net.minecraft.sounds.SoundEvents.PARROT_FLY, 0.6F, 0.6F);
            }
        }

        @Override
        public void stop() {
            if (getAction() == Action.DRYING) {
                setAction(Action.NONE);
            }
        }
    }
}
