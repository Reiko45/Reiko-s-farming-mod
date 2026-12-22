package io.github.reiko45.reikosfarming.island;

import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.shorebird.SeagullEntity;
import io.github.reiko45.reikosfarming.shorebird.ShoreBird;
import io.github.reiko45.reikosfarming.shorebird.Shorebirds;
import io.github.reiko45.reikosfarming.shorebird.TrustingBird;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A magnificent frigatebird: long bent wings, a forked tail, and the lightest bird there is for its size.
 *
 * <ul>
 *   <li>It stays up for ages without a wing beat ({@link CruiseGoal}), and never comes down on the water: its feathers aren't made for
 *       it.</li>
 *   <li>It gets its fish from others. It chases a bird that's flying home with one until it lets go, and catches it in the air
 *       ({@link RobGoal}). One you've fed also takes back what a gull has stolen from you, and drops it at your feet; and gulls don't
 *       dare steal anything near it.</li>
 *   <li>The male blows up the red bag under his bill like a balloon, and drums on it ({@link DisplayGoal}).</li>
 *   <li>Hold up a fish and it takes it from your hand as it flies by. Out at sea, it then shows you the way to the nearest island
 *       ({@link LeadGoal}). It's what sailors used to take them along for. Now and then one passes over you on a warm sea and shows you
 *       the way by itself.</li>
 * </ul>
 */
public class FrigatebirdEntity extends TrustingBird {
    public static final String MALE = "male";
    public static final String FEMALE = "female";
    public static final String YOUNG = "young";
    public static final List<String> KINDS = List.of(MALE, FEMALE, YOUNG);
    /** How far off it sees a bird with a fish, or somebody holding one up, in blocks. */
    public static final int SIGHT = 24;
    /** How far off it brings things back to someone, in blocks. */
    public static final double FRIEND_RANGE = 40.0;
    public static final int DISPLAY_TIME = 400;
    /** How near the island it leaves you to it, and how far behind you can get, in blocks. */
    public static final double THERE = 48.0;
    public static final double LOST = 96.0;
    /** How far ahead of you it keeps, and how high up, in blocks. */
    public static final double AHEAD = 14.0;
    public static final double LEAD_HEIGHT = 11.0;
    /** How long it leads for before it gives up, in ticks. */
    public static final int LEAD_TIME = 12000;

    /** What it's doing: nothing in particular, or showing off its balloon. */
    public enum Action {
        NONE, DISPLAYING
    }

    /** Whether it's only passing, and goes for good once nobody can see it. */
    private boolean visitor;
    /** Where it's leading somebody, and who. */
    @Nullable
    private BlockPos island;
    @Nullable
    private UUID follower;
    private int leadTicks;
    /** Not saved. */
    private int robberies;
    private int returned;
    private int led;

    public FrigatebirdEntity(EntityType<? extends FrigatebirdEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FlyGoal());
        goalSelector.addGoal(1, new BreedGoal(this, 1.0));
        goalSelector.addGoal(2, new SwoopGoal());
        goalSelector.addGoal(3, new LeadGoal());
        goalSelector.addGoal(4, new RobGoal());
        goalSelector.addGoal(5, new TemptGoal(this, 1.0, this::isFood, false));
        goalSelector.addGoal(6, new DisplayGoal());
        goalSelector.addGoal(7, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(8, new CruiseGoal());
        goalSelector.addGoal(9, new RoamGoal(1600) {
            @Override
            protected boolean suits(BlockPos pos) {
                return true;
            }
        });
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
    }

    // --- What it's like

    @Override
    public List<String> kinds() {
        return KINDS;
    }

    @Override
    protected TagKey<Item> foodTag() {
        return Shores.FISH;
    }

    public boolean isMale() {
        return getKind().equals(MALE);
    }

    public Action getAction() {
        return actionId() == Action.DISPLAYING.ordinal() ? Action.DISPLAYING : Action.NONE;
    }

    @Override
    protected int hungerTime() {
        return 6000;
    }

    @Override
    protected double flushRadius() {
        return 2.5;
    }

    @Override
    protected double cruise() {
        return 0.45;
    }

    @Override
    protected SoundEvent call() {
        return Islands.FRIGATEBIRD_RATTLE.get();
    }

    /** Its feathers would soak through. */
    @Override
    protected boolean floats() {
        return false;
    }

    /** Never on the water, nor in it. */
    @Nullable
    @Override
    protected Vec3 landingAt(int x, int z) {
        Vec3 spot = super.landingAt(x, z);
        return spot == null || Shores.isWater(level(), BlockPos.containing(spot)) ? null : spot;
    }

    public int robberies() {
        return robberies;
    }

    /** How often it has brought something back that a gull had stolen, and how often it has led someone all the way. Not saved. */
    public int returned() {
        return returned;
    }

    public int led() {
        return led;
    }

    public boolean isVisitor() {
        return visitor;
    }

    /** It's only passing through. */
    public void setVisitor(boolean visitor) {
        this.visitor = visitor;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return visitor && !isTrusting();
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        setKind(KINDS.get(Math.min(2, random.nextInt(5) / 2)));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    @Override
    protected void checkHome(ServerLevel level) {
        if (getHome() == null && onGround() && !visitor) {
            setHome(blockPosition().below());
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() && tickCount % 20 == 0 && !getCarried().isEmpty() && !isFlying()) {
            eatCarried();
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Visitor", visitor);
        if (island != null) {
            tag.put("Island", NbtUtils.writeBlockPos(island));
            tag.putInt("LeadTicks", leadTicks);
        }
        if (follower != null) {
            tag.putUUID("Follower", follower);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        visitor = tag.getBoolean("Visitor");
        island = NbtUtils.readBlockPos(tag, "Island").orElse(null);
        leadTicks = tag.getInt("LeadTicks");
        follower = tag.hasUUID("Follower") ? tag.getUUID("Follower") : null;
    }

    // --- Showing the way

    /** Where it's leading somebody, or null. */
    @Nullable
    public BlockPos leadsTo() {
        return island;
    }

    /** It sets off for {@code island}, with {@code player} after it. */
    public void lead(Player player, BlockPos island) {
        this.island = island;
        follower = player.getUUID();
        leadTicks = 0;
    }

    /** Fed out at sea, it looks where the nearest island is, and leads {@code player} there. */
    @Override
    protected void onFed(ServerLevel level, Player player) {
        if (!Islands.frigatebirdsLeadToIslands() || !level.getBiome(player.blockPosition()).is(Islands.FRIGATEBIRDS_VISIT) || isBaby()) {
            return;
        }
        BlockPos nearest = Islands.nearestIsland(level, player.blockPosition());
        if (nearest == null) {
            player.displayClientMessage(Component.translatable("entity.reikosfarming.frigatebird.nothing"), true);
        } else if (flat(nearest.getCenter().subtract(player.position())) > THERE) {
            lead(player, nearest);
            player.displayClientMessage(Component.translatable("entity.reikosfarming.frigatebird.leads"), true);
        }
    }

    private static double flat(Vec3 way) {
        return way.horizontalDistance();
    }

    /** It keeps a little way ahead of whoever is following, towards the island, going round and round while it waits for them. */
    private final class LeadGoal extends Goal {
        LeadGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Nullable
        private Player follower() {
            return follower == null ? null : level().getPlayerByUUID(follower);
        }

        @Override
        public boolean canUse() {
            return island != null && canFly() && follower() != null;
        }

        @Override
        public boolean canContinueToUse() {
            return canUse() && isFlying();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            takeOff();
        }

        @Override
        public void tick() {
            Player player = follower();
            if (island == null || player == null) {
                return;
            }
            Vec3 way = island.getCenter().subtract(player.position()).multiply(1.0, 0.0, 1.0);
            if (way.length() < THERE) {
                led++;
                playSound(call(), 2.0F, getVoicePitch());
                BlockPos there = island;
                island = null;
                visitor = false;
                Vec3 spot = landingNear(there.getCenter(), 0.0, 10.0, pos -> true);
                if (spot != null) {
                    flyTo(spot, 8.0);
                }
                return;
            }
            if (++leadTicks > LEAD_TIME || distanceToSqr(player) > LOST * LOST) {
                island = null;
                return;
            }
            double turn = leadTicks * cruise() / 5.0;
            Vec3 at = player.position().add(way.normalize().scale(AHEAD)).add(Math.cos(turn) * 5.0, LEAD_HEIGHT + Math.sin(leadTicks * 0.03), Math.sin(turn) * 5.0);
            steer(at, distanceToSqr(at) > 12.0 * 12.0 ? 0.8 : cruise());
            if (leadTicks % 160 == 0) {
                playSound(call(), 2.0F, getVoicePitch());
            }
        }

        @Override
        public void stop() {
            if (isFlying() && getLanding() == null) {
                release();
            }
        }
    }

    // --- In the air

    /** Up it goes, and round in wide circles for minutes at a time. It only comes down where there's something to come down on. */
    private final class CruiseGoal extends Goal {
        private Vec3 middle = Vec3.ZERO;
        private double angle;
        private double radius;
        private int ticks;
        private int time;

        CruiseGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!canFly() || isInLove()) {
                return false;
            }
            return isInWater() || isFlying() && getLanding() == null
                    || isOut() && !isFlying() && random.nextInt(reducedTickDelay(900)) == 0 && level().canSeeSky(blockPosition().above());
        }

        @Override
        public void start() {
            middle = position().add(0.0, isFlying() ? 0.0 : 12.0 + random.nextInt(8), 0.0);
            radius = 8.0 + random.nextInt(8);
            angle = random.nextDouble() * Mth.TWO_PI;
            time = isInWater() ? 60 : 800 + random.nextInt(1600);
            ticks = 0;
            takeOff();
        }

        @Override
        public boolean canContinueToUse() {
            return isFlying() && getLanding() == null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (++ticks > time && ticks % 40 == 0) {
                Vec3 spot = landingNear(getHome() != null && getHome().closerToCenterThan(position(), RANGE * 2.0) ? getHome().getCenter() : position(), 0.0, 22.0, pos -> true);
                if (spot != null) {
                    flyTo(spot, 2.0);
                    return;
                }
            }
            angle += cruise() * 0.8 / radius;
            steer(middle.add(Math.cos(angle) * radius, Math.sin(ticks * 0.015) * 2.0, Math.sin(angle) * radius), cruise());
        }

        @Override
        public void stop() {
            if (isFlying() && getLanding() == null) {
                release();
            }
        }
    }

    /** The hand {@code player} is holding up a fish in, or null. */
    @Nullable
    private InteractionHand offered(Player player) {
        return isFood(player.getMainHandItem()) ? InteractionHand.MAIN_HAND : isFood(player.getOffhandItem()) ? InteractionHand.OFF_HAND : null;
    }

    /** Somebody's holding up a fish: down it comes, takes it out of their hand in passing, and is off again. */
    private final class SwoopGoal extends Goal {
        @Nullable
        private Player giver;
        private int ticks;
        private boolean done;

        SwoopGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!canFly() || isInLove() || isTrusting() && !isHungry() || (tickCount + getId()) % 20 > 1 || island != null) {
                return false;
            }
            giver = level().getNearestPlayer(getX(), getY(), getZ(), SIGHT, player -> player instanceof Player somebody && !somebody.isSpectator() && offered(somebody) != null
                    && level().canSeeSky(somebody.blockPosition().above()));
            return giver != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !done && giver != null && giver.isAlive() && ticks < 200 && offered(giver) != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            done = false;
            takeOff();
        }

        @Override
        public void tick() {
            if (giver == null) {
                return;
            }
            ticks++;
            // Up first, then down in a long curve over their head.
            Vec3 hand = giver.getEyePosition().add(0.0, 0.5, 0.0);
            double off = flat(hand.subtract(position()));
            steer(ticks < 30 ? position().add(0.0, 4.0, 0.0).add(hand.subtract(position()).multiply(0.2, 0.0, 0.2)) : hand.add(0.0, off * 0.25, 0.0), 0.5);
            if (ticks >= 30 && distanceToSqr(hand) < 1.5 * 1.5 && level() instanceof ServerLevel level) {
                take(level, giver);
                done = true;
            }
        }

        @Override
        public void stop() {
            giver = null;
            if (isFlying() && getLanding() == null) {
                release();
            }
        }
    }

    /** It takes the fish {@code player} is holding up. */
    public void take(ServerLevel level, Player player) {
        InteractionHand hand = offered(player);
        if (hand == null) {
            return;
        }
        usePlayerItem(player, hand, player.getItemInHand(hand));
        fed();
        heal(2.0F);
        setTrusting(true);
        playSound(SoundEvents.PARROT_EAT, 0.8F, 0.7F);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.5, getZ(), 4, 0.3, 0.2, 0.3, 0.0);
        onFed(level, player);
    }

    /** Whether it would go after {@code bird} now: one that's flying along with something in its bill. */
    public boolean isVictim(ShoreBird bird) {
        return bird != this && bird.isAlive() && bird.isFlying() && !bird.getCarried().isEmpty() && bird.getType().is(Islands.FRIGATEBIRD_VICTIMS)
                && (isHungry() || isTrusting() && bird instanceof SeagullEntity && SeagullEntity.isTempting(bird.getCarried()));
    }

    /** It chases a bird that's carrying something till it lets go, catches that in the air, and eats it. Or brings it back to whose it was. */
    private final class RobGoal extends Goal {
        @Nullable
        private ShoreBird victim;
        @Nullable
        private Player owner;
        private int ticks;

        RobGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!canFly() || isInLove() || !getCarried().isEmpty() || (tickCount + getId()) % 10 > 1 || !Islands.frigatebirdsRob()) {
                return false;
            }
            victim = level().getEntitiesOfClass(ShoreBird.class, getBoundingBox().inflate(SIGHT, 16.0, SIGHT), FrigatebirdEntity.this::isVictim).stream()
                    .min(Comparator.comparingDouble(FrigatebirdEntity.this::distanceToSqr)).orElse(null);
            return victim != null;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < 300 && isFlying() && (victim != null ? isVictim(victim) : owner != null && !getCarried().isEmpty());
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            owner = null;
            takeOff();
            playSound(call(), 1.5F, getVoicePitch());
        }

        @Override
        public void tick() {
            ticks++;
            if (victim != null) {
                steer(victim.position().add(0.0, 0.3, 0.0), 0.75);
                if (distanceToSqr(victim) < 1.8 * 1.8) {
                    boolean stolen = victim instanceof SeagullEntity && SeagullEntity.isTempting(victim.getCarried());
                    carry(victim.getCarried());
                    victim.carry(ItemStack.EMPTY);
                    victim.playSound(Shorebirds.HURT.get(), 1.0F, 1.2F);
                    if (level() instanceof ServerLevel level) {
                        level.sendParticles(ParticleTypes.POOF, getX(), getY(), getZ(), 5, 0.3, 0.2, 0.3, 0.02);
                    }
                    robberies++;
                    victim = null;
                    ticks = 0;
                    owner = stolen && isTrusting() ? level().getNearestPlayer(getX(), getY(), getZ(), FRIEND_RANGE, player -> !player.isSpectator()) : null;
                    if (owner == null) {
                        eatCarried();
                    }
                }
            } else if (owner != null) {
                Vec3 over = owner.position().add(0.0, 4.0, 0.0);
                steer(over, 0.6);
                if (flat(over.subtract(position())) < 1.5) {
                    ItemEntity item = spawnAtLocation(getCarried());
                    if (item != null) {
                        item.setNoPickUpDelay();
                    }
                    carry(ItemStack.EMPTY);
                    returned++;
                    playSound(call(), 1.5F, getVoicePitch());
                }
            }
        }

        @Override
        public void stop() {
            victim = null;
            owner = null;
            if (!getCarried().isEmpty()) {
                eatCarried();
            }
            if (isFlying() && getLanding() == null) {
                release();
            }
        }
    }

    /** He sits there with his wings half open and his bag blown up as big as his head, and drums on it, most of all when there's a female about. */
    private final class DisplayGoal extends Goal {
        private int ticks;

        DisplayGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return isMale() && !isBaby() && !isFlying() && onGround() && isOut() && !isInLove() && random.nextInt(reducedTickDelay(isAdmired() ? 200 : 2400)) == 0;
        }

        private boolean isAdmired() {
            return !level().getEntitiesOfClass(FrigatebirdEntity.class, new AABB(blockPosition()).inflate(12.0),
                    bird -> bird.getKind().equals(FEMALE) && !bird.isBaby()).isEmpty();
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < DISPLAY_TIME && !isFlying() && !isInLove();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            show();
            ticks = 0;
        }

        @Override
        public void tick() {
            if (++ticks % 60 == 40) {
                playSound(Islands.FRIGATEBIRD_DRUM.get(), 1.2F, getVoicePitch());
            }
        }

        @Override
        public void stop() {
            if (getAction() == Action.DISPLAYING) {
                setActionId(0);
            }
        }
    }

    /** He blows up his balloon. */
    public void show() {
        getNavigation().stop();
        setActionId(Action.DISPLAYING.ordinal());
    }

    @Nullable
    @Override
    protected Vec3 lookOut() {
        return getAction() == Action.DISPLAYING && isTrusting() ? null : super.lookOut();
    }
}
