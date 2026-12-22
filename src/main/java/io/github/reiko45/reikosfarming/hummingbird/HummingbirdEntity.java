package io.github.reiko45.reikosfarming.hummingbird;

import io.github.reiko45.reikosfarming.wildbird.FeederBird;
import io.github.reiko45.reikosfarming.wildbird.FeederBlockEntity;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A hummingbird: a tiny jewel of a bird that hangs in the air on a blur of wings and darts from flower to flower (see
 * {@link Hummingbirds}). It's a wild bird, never tamed, that comes to a {@link NectarFeederBlock Nectar Feeder}.
 *
 * <ul>
 *   <li>By day it keeps within {@code hummingbirdRadius} blocks of its feeder: it comes to it for a sip every minute or so
 *       ({@link SipGoal}) and visits the flowers and blossoms round it ({@link FlowerGoal}); a trumpet-shaped blossom it puts its
 *       bill in often sets fruit there and then ({@link #pollinate}). Between flights it sits on a twig.</li>
 *   <li>A male thinks the feeder is his: he chases other hummingbirds off it ({@link ChaseGoal}), though never for long.</li>
 *   <li>It's not a bit shy: hold a bottle of Nectar or a flower and keep still, and it comes and hovers in front of you
 *       ({@link CuriousGoal}).</li>
 *   <li>At night it sits fluffed up in torpor, too cold to stir, until morning.</li>
 * </ul>
 */
public class HummingbirdEntity extends FeederBird {
    /** How long between sips at the feeder, in ticks (and up to half as long again). */
    public static final int MEAL_INTERVAL = 1200;
    /** How long a drink at the feeder takes, and a visit to a flower, in ticks. */
    public static final int SIP_TIME = 40;
    public static final int FLOWER_TIME = 30;
    /** How far a hummingbird sees someone holding something it likes, in blocks. */
    public static final double CURIOUS_REACH = 8.0;
    /** How near the feeder another hummingbird has to be for a male to chase it, in blocks. */
    public static final double CHASE_REACH = 3.0;
    /** How long a hummingbird that's been chased off keeps away, in ticks. */
    public static final int CHASED_OFF_TIME = 80;

    /** A kind of hummingbird. */
    public enum Kind implements StringRepresentable {
        /** Green above, pale below; his throat flashes ruby red. */
        RUBY_THROATED("ruby_throated"),
        /** He's all copper orange with a fiery throat; she's green with rusty flanks. */
        RUFOUS("rufous"),
        /** Green and grey; his whole head and throat flash rose pink. It stays the winter, where it snows. */
        ANNAS("annas"),
        /** A big, deep violet bird of the jungle with a curved bill; she's green with a violet throat. */
        VIOLET_SABREWING("violet_sabrewing");

        private static final Kind[] VALUES = values();
        private final String name;

        Kind(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        public static Kind byId(int id) {
            return VALUES[Mth.clamp(id, 0, VALUES.length - 1)];
        }

        public static Kind byName(String name) {
            for (Kind kind : VALUES) {
                if (kind.name.equals(name)) {
                    return kind;
                }
            }
            return RUBY_THROATED;
        }
    }

    public HummingbirdEntity(EntityType<? extends HummingbirdEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 2.0)
                .add(Attributes.FLYING_SPEED, 0.8)
                .add(Attributes.MOVEMENT_SPEED, 0.1)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new ScatterGoal());
        goalSelector.addGoal(2, new TorporGoal());
        goalSelector.addGoal(3, new ChaseGoal());
        goalSelector.addGoal(4, new SipGoal());
        goalSelector.addGoal(5, new CuriousGoal());
        goalSelector.addGoal(6, new FlowerGoal());
        goalSelector.addGoal(7, new TwigGoal());
    }

    // --- What it is

    public Kind kind() {
        return Kind.byId(kindId());
    }

    public void setKind(Kind kind) {
        setKindId(kind.ordinal());
    }

    @Override
    public String kindName() {
        return kind().getSerializedName();
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        List<Kind> kinds = Hummingbirds.kindsAt(level, blockPosition());
        setKind(kinds.get(level.getRandom().nextInt(kinds.size())));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Its feeder

    @Override
    protected int homeRadius() {
        return Hummingbirds.radius();
    }

    @Override
    protected List<? extends FeederBlockEntity> feedersNear(ServerLevel level, BlockPos pos, int radius) {
        return Hummingbirds.feedersNear(level, pos, radius);
    }

    @Override
    protected int mealInterval() {
        return MEAL_INTERVAL;
    }

    /** Another hummingbird at his feeder that a male would chase off, or null. Never a female of his own kind. */
    @Nullable
    public HummingbirdEntity rival() {
        FeederBlockEntity feeder = homeFeeder();
        if (isFemale() || feeder == null) {
            return null;
        }
        return level().getEntitiesOfClass(HummingbirdEntity.class, new AABB(feeder.getBlockPos()).inflate(CHASE_REACH),
                other -> other != this && other.isAlive() && !other.isScared() && !(other.isFemale() && other.kind() == kind()))
                .stream().findFirst().orElse(null);
    }

    // --- Flowers

    /**
     * It puts its bill in the flower at {@code pos}. If it's one of the trumpet-shaped blossoms on a crop
     * ({@link Hummingbirds#BLOSSOMS}), the pollen on its forehead sets it, {@link Hummingbirds#blossomChance} of the time: the
     * crop grows a stage. Returns whether it did.
     */
    public boolean pollinate(BlockPos pos) {
        if (!(level() instanceof ServerLevel level) || !Hummingbirds.pollinates()) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        level.sendParticles(ParticleTypes.FALLING_NECTAR, getX(), getY(), getZ(), 2, 0.05, 0.0, 0.05, 0.0);
        if (!state.is(Hummingbirds.BLOSSOMS) || random.nextDouble() >= Hummingbirds.blossomChance() || !Hummingbirds.setFruit(level, pos, state)) {
            return false;
        }
        if (homeFeeder() instanceof NectarFeederBlockEntity feeder) {
            feeder.recordBlossom();
        }
        return true;
    }

    /** A flower or a blossom within {@code hummingbirdRadius} blocks of its feeder, picked at random, or null if there's none. */
    @Nullable
    public BlockPos findFlower() {
        BlockPos middle = centre();
        int radius = homeRadius();
        List<BlockPos> flowers = new ArrayList<>();
        for (int x = middle.getX() - radius; x <= middle.getX() + radius; x++) {
            for (int z = middle.getZ() - radius; z <= middle.getZ() + radius; z++) {
                BlockPos column = new BlockPos(x, middle.getY(), z);
                if (!level().isLoaded(column)) {
                    continue;
                }
                // Flowers and crops stand on whatever's highest; a pot or a bush may be the highest thing itself.
                int top = level().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                for (int y = top + 1; y >= top - 1; y--) {
                    BlockPos pos = column.atY(y);
                    if (level().getBlockState(pos).is(Hummingbirds.FLOWERS) && Math.abs(y - middle.getY()) <= 12) {
                        flowers.add(pos);
                        break;
                    }
                }
            }
        }
        return flowers.isEmpty() ? null : flowers.get(random.nextInt(flowers.size()));
    }

    /** Someone near by day holding Nectar or a flower, or null. */
    @Nullable
    public Player hostHolding() {
        Player player = level().getNearestPlayer(getX(), getY(), getZ(), CURIOUS_REACH, EntitySelector.NO_SPECTATORS);
        return player != null && player.isHolding(stack -> stack.is(Hummingbirds.LURES)) ? player : null;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() && isResting() && isOut()) {
            setResting(false);
        }
    }

    /** So fast it's only a blur. */
    @Override
    protected float wingBeat() {
        return 2.7F;
    }

    /** It weighs less than a coin: it pushes no one about, and no one it. */
    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    // --- Sounds

    /** The hum of its wings when it's flying, a dry little chirp now and then. */
    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        if (!isOut() || isResting()) {
            return null;
        }
        return isFlying() && random.nextInt(4) != 0 ? Hummingbirds.HUM.get() : Hummingbirds.CHIRP.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 80;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Hummingbirds.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Hummingbirds.DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", kindName());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(Kind.byName(tag.getString("Kind")));
    }

    // --- Flying

    /** Hangs in the air at {@code at}, bobbing a little, facing {@code toward}. Returns whether it's there. */
    private boolean hoverAt(Vec3 at, Vec3 toward) {
        double distance = position().distanceTo(at);
        steer(at.add(0.0, Math.sin(tickCount * 0.35) * 0.04, 0.0), 0.5, distance > 1.0 ? 0.35 : 0.5);
        if (distance > 1.0) {
            return false;
        }
        Vec3 look = toward.subtract(position());
        float heading = (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90.0F;
        setYRot(Mth.approachDegrees(getYRot(), heading, 40.0F));
        yBodyRot = getYRot();
        getLookControl().setLookAt(toward);
        return distance < 0.2;
    }

    /** Where its body hangs to reach {@code flower} with its bill: a little back from it and above, on the side it comes from. */
    private Vec3 besideFlower(Vec3 flower) {
        Vec3 off = position().subtract(flower).multiply(1.0, 0.0, 1.0);
        off = off.lengthSqr() < 0.01 ? new Vec3(1.0, 0.0, 0.0) : off.normalize();
        return flower.add(off.scale(0.42)).add(0.0, 0.05, 0.0);
    }

    // --- Goals

    /** Flies somewhere and hangs there: what most of a hummingbird's day comes down to. */
    private abstract class HoverGoal extends Goal {
        protected int ticks;

        HoverGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }
    }

    /** At night it finds a twig near its feeder and sits there in torpor until morning. */
    private final class TorporGoal extends HoverGoal {
        @Nullable
        private Vec3 twig;

        @Override
        public boolean canUse() {
            return !isOut() && !isScared();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void start() {
            super.start();
            twig = isFlying() ? twig() : null;
        }

        @Override
        public void tick() {
            ticks++;
            if (twig != null) {
                steer(twig, 0.35, 0.3);
                if (position().distanceToSqr(twig) < 0.15 * 0.15 || ticks > 200) {
                    settleAt(twig);
                    twig = null;
                }
            } else if (!isFlying() && !isResting()) {
                setResting(true);
            }
        }

        @Override
        public void stop() {
            setResting(false);
        }
    }

    /** Somewhere to sit: a twig, else the ground. */
    @Nullable
    private Vec3 twig() {
        Vec3 perch = perchSpot(1, 10);
        return perch != null ? perch : groundSpot(1, 8);
    }

    /** Hungry, it darts to its feeder, hangs in front of a port and drinks. */
    private final class SipGoal extends HoverGoal {
        private int sipping;

        @Override
        public boolean canUse() {
            if (!isOut() || isScared() || !isHungry()) {
                return false;
            }
            FeederBlockEntity feeder = homeFeeder();
            return feeder != null && !feeder.isEmpty();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse() && ticks < 400;
        }

        @Override
        public void start() {
            super.start();
            sipping = 0;
        }

        @Override
        public void tick() {
            ticks++;
            if (!(homeFeeder() instanceof NectarFeederBlockEntity feeder)) {
                return;
            }
            Vec3 port = feeder.port(position());
            if (hoverAt(besideFlower(port), port) && ++sipping % 8 == 0) {
                peck();
            }
            if (sipping >= SIP_TIME) {
                eatAt(feeder);
            }
        }

        @Override
        public void stop() {
            if (ticks >= 400) {
                setHungry(false); // something's in the way: it'll try again later
            }
        }
    }

    /** He finds another hummingbird at his feeder and sees it off. */
    private final class ChaseGoal extends HoverGoal {
        @Nullable
        private HummingbirdEntity rival;
        private long next;

        @Override
        public boolean canUse() {
            if (!isOut() || isScared() || isFemale() || level().getGameTime() < next || tickCount % 10 != 0) {
                return false;
            }
            rival = rival();
            return rival != null;
        }

        @Override
        public void start() {
            super.start();
            next = level().getGameTime() + 600 + random.nextInt(600);
            playSound(Hummingbirds.CHIRP.get(), 0.8F, 1.2F);
            call();
        }

        @Override
        public boolean canContinueToUse() {
            return rival != null && rival.isAlive() && ticks < 50;
        }

        @Override
        public void tick() {
            if (rival == null) {
                return;
            }
            if (ticks++ % 10 == 0) {
                rival.scare(position(), CHASED_OFF_TIME);
            }
            steer(rival.position(), 0.55, 0.4);
        }

        @Override
        public void stop() {
            rival = null;
        }
    }

    /** Someone's holding Nectar or a flower: it comes and hangs in front of their face for a good look. */
    private final class CuriousGoal extends HoverGoal {
        @Nullable
        private Player player;
        private long next;

        @Override
        public boolean canUse() {
            if (!isOut() || isScared() || level().getGameTime() < next || tickCount % 10 != 0) {
                return false;
            }
            player = hostHolding();
            return player != null;
        }

        @Override
        public boolean canContinueToUse() {
            return player != null && isOut() && !isScared() && ticks < 200 && hostHolding() == player;
        }

        @Override
        public void tick() {
            ticks++;
            if (player == null) {
                return;
            }
            Vec3 eyes = player.getEyePosition();
            Vec3 front = eyes.add(Vec3.directionFromRotation(0.0F, player.getYHeadRot()).scale(1.1)).add(0.0, -0.1, 0.0);
            if (hoverAt(front, eyes) && ticks % 30 == 0) {
                peck();
            }
        }

        @Override
        public void stop() {
            player = null;
            next = level().getGameTime() + 200;
        }
    }

    /** It darts to a flower, hangs at it with its bill in, and goes on to the next: three to six of them on a round. */
    private final class FlowerGoal extends HoverGoal {
        @Nullable
        private BlockPos flower;
        private int left;
        private int sipping;
        private int nextLook;

        @Override
        public boolean canUse() {
            if (!isOut() || isScared() || --nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(100 + random.nextInt(100));
            flower = findFlower();
            return flower != null;
        }

        @Override
        public void start() {
            super.start();
            left = 3 + random.nextInt(4);
            sipping = 0;
        }

        @Override
        public boolean canContinueToUse() {
            return flower != null && isOut() && !isScared() && ticks < 200;
        }

        @Override
        public void tick() {
            ticks++;
            if (flower == null) {
                return;
            }
            Vec3 bloom = Vec3.atBottomCenterOf(flower).add(0.0, 0.55, 0.0);
            if (hoverAt(besideFlower(bloom), bloom) && ++sipping % 8 == 0) {
                peck();
            }
            if (sipping >= FLOWER_TIME) {
                pollinate(flower);
                flower = --left > 0 ? findFlower() : null;
                sipping = 0;
                ticks = 0;
            }
        }

        @Override
        public void stop() {
            flower = null;
        }
    }

    /** Between flights it sits on a twig near its feeder, looking about, or hangs in the air a moment. */
    private final class TwigGoal extends HoverGoal {
        @Nullable
        private Vec3 twig;
        private boolean sits;
        private int length;

        @Override
        public boolean canUse() {
            return isOut() && !isScared();
        }

        @Override
        public void start() {
            super.start();
            length = 100 + random.nextInt(200);
            twig = twig();
            sits = twig != null && random.nextInt(4) != 0;
            if (twig == null) {
                twig = position().add(0.0, isFlying() ? 0.0 : 1.5, 0.0);
            } else if (!sits) {
                twig = twig.add(0.0, 1.5, 0.0);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return canUse() && ticks < length;
        }

        @Override
        public void tick() {
            ticks++;
            if (twig == null) {
                if (!isFlying() && random.nextInt(60) == 0) {
                    peck(); // preening
                }
                return;
            }
            steer(twig, 0.45, 0.35);
            if (sits && position().distanceToSqr(twig) < 0.15 * 0.15) {
                settleAt(twig);
                twig = null;
            }
        }
    }
}
