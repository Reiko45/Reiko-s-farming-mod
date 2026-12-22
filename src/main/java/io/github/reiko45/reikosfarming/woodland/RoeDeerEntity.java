package io.github.reiko45.reikosfarming.woodland;

import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.forest.ForestGrazer;
import io.github.reiko45.reikosfarming.gamefence.FenceLeapGoal;
import io.github.reiko45.reikosfarming.gamefence.FenceLeaper;
import io.github.reiko45.reikosfarming.savanna.Ease;
import io.github.reiko45.reikosfarming.savanna.HerdAnimal;
import io.github.reiko45.reikosfarming.savanna.SafariAnimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A roe deer: the small neat deer of the woods at home, foxy red in summer and grey-brown in winter, with no tail to speak of and a white
 * rump that it flashes as it goes.
 *
 * <ul>
 *   <li>It barks like a dog. A monster it can see within {@value #WATCH_RANGE} blocks gets barked at ({@code roeDeerBarkAtMonsters}): it
 *       shows through the trees for a while, and every wild grazer about takes the hint. One that trusts you stands its ground and goes on
 *       barking, as good as a watchdog.</li>
 *   <li>A fawn drops flat where it is and doesn't stir.</li>
 *   <li>A buck's little antlers grow, harden and come off as {@linkplain Woodlands#ROE_ANTLER Roe Antlers} over {@code roeAntlerTime}.
 *       With hard ones on he chases a doe round and round a tree, and where they've trodden a ring, flowers and mushrooms come up
 *       ({@code roeDeerMakeRings}, block tag {@code roe_ring_plants}).</li>
 *   <li>It clears a fence without thinking about it.</li>
 * </ul>
 */
public class RoeDeerEntity extends ForestGrazer {
    public static final String SUMMER = "summer";
    public static final String WINTER = "winter";
    public static final List<String> COATS = List.of(SUMMER, WINTER);
    /** How far off it sees a monster, how long the monster shows, and how long it is before it barks again, in ticks. */
    public static final double WATCH_RANGE = 16.0;
    public static final int GLOW_TIME = 120;
    public static final int BARK_REST = 80;
    /** How far a bark carries to the other grazers. */
    public static final double BARK_REACH = 20.0;
    /** How big a ring they tread, how long they're at it, and how many plants come up in it. */
    public static final double RING_RADIUS = 3.2;
    public static final int RING_TIME = 260;
    public static final int RING_PLANTS = 5;
    private static final double DOE_SEARCH = 16.0;

    /** What a buck has on his head. */
    public enum Antlers {
        NONE,
        VELVET,
        HARD;

        static Antlers byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : NONE;
        }
    }

    private static final EntityDataAccessor<Byte> DATA_ANTLERS = SynchedEntityData.defineId(RoeDeerEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_ALARMED = SynchedEntityData.defineId(RoeDeerEntity.class, EntityDataSerializers.BOOLEAN);

    private final FenceLeaper leaper = new FenceLeaper(this);
    /** Ticks until his antlers move on. */
    private int antlerTicks;
    private int barkRest;
    /** The day of the last ring he trod. */
    private long ringDay = -1;
    /** The ring they're treading now, shared by the two of them, or null. */
    @Nullable
    private Ring ring;
    /** Not saved. */
    private int barks;
    private int rings;
    /** Client side: how far its rump is flared. */
    private final Ease flare = new Ease(0.25F);

    public RoeDeerEntity(EntityType<? extends RoeDeerEntity> type, Level level) {
        super(type, level);
        antlerTicks = 600 + random.nextInt(2400);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.26)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.SAFE_FALL_DISTANCE, 6.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void addOwnGoals() {
        super.addOwnGoals();
        goalSelector.addGoal(0, new FenceLeapGoal(this, this::fenceLeaper, this::fleeingFrom));
        goalSelector.addGoal(7, new RingGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ANTLERS, (byte) 0);
        builder.define(DATA_ALARMED, false);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    /** What it's drawn as. */
    public String look() {
        return isBaby() ? "fawn" : getCoat();
    }

    @Override
    protected TagKey<Item> food() {
        return Woodlands.ROE_DEER_FOOD;
    }

    @Override
    protected float shyDistance() {
        return 9.0F;
    }

    /** A doe, her fawns and a buck not far off. */
    @Override
    protected int herdFull() {
        return 5;
    }

    @Override
    protected double runSpeed() {
        return 1.9;
    }

    /** It's up at dusk, at dawn and half the night, and lies up round noon. */
    @Override
    protected boolean isRestTime() {
        long time = Math.floorMod(level().getDayTime(), 24000L);
        return time > 5000L && time < 8000L;
    }

    public FenceLeaper fenceLeaper() {
        return leaper;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        leaper.tick();
    }

    // --- Its coat

    @Override
    protected String wildCoat() {
        return coatFor(level(), blockPosition());
    }

    /** Red where it's summer, grey where there's snow about. */
    public static String coatFor(Level level, BlockPos pos) {
        return level.getBiome(pos).value().coldEnoughToSnow(pos) ? WINTER : SUMMER;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        if (isMale()) {
            setAntlers(Antlers.values()[random.nextInt(Antlers.values().length)]);
            antlerTicks = 1 + random.nextInt(Math.max(1, partOf(getAntlers())));
        }
        return data;
    }

    // --- His antlers

    /** What he has on his head. Works on the client too. */
    public Antlers getAntlers() {
        return isMale() && !isBaby() ? Antlers.byId(entityData.get(DATA_ANTLERS)) : Antlers.NONE;
    }

    public void setAntlers(Antlers antlers) {
        entityData.set(DATA_ANTLERS, (byte) antlers.ordinal());
    }

    /** How long he spends like that out of each {@code roeAntlerTime}, in ticks. */
    private static int partOf(Antlers antlers) {
        double share = switch (antlers) {
            case NONE -> 0.1;
            case VELVET -> 0.3;
            case HARD -> 0.6;
        };
        return Math.max(1, (int) (Woodlands.roeAntlerTime() * share));
    }

    /** He goes on to the next part of his year. The hard ones come off: that leaves two Roe Antlers. Returns how many he dropped. */
    public int nextAntlers() {
        if (!isMale() || isBaby()) {
            return 0;
        }
        Antlers was = getAntlers();
        Antlers now = Antlers.values()[(was.ordinal() + 1) % Antlers.values().length];
        setAntlers(now);
        antlerTicks = partOf(now);
        if (was != Antlers.HARD) {
            return 0;
        }
        spawnAtLocation(new ItemStack(Woodlands.ROE_ANTLER.get(), 2));
        playSound(SoundEvents.WOOD_BREAK, 0.6F, 1.5F);
        return 2;
    }

    // --- Barking

    /** Whether it's got its rump flared: something's up. Works on the client too. */
    public boolean isAlarmed() {
        return entityData.get(DATA_ALARMED);
    }

    /** How often it has barked at a monster, and how many rings he has trodden. Not saved. */
    public int barks() {
        return barks;
    }

    public int rings() {
        return rings;
    }

    /** The nearest monster it can see, or null. */
    @Nullable
    public Mob seesMonster() {
        return level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(WATCH_RANGE, 8.0, WATCH_RANGE),
                        mob -> mob instanceof Enemy && mob.isAlive() && !mob.isInvisible() && distanceToSqr(mob) <= WATCH_RANGE * WATCH_RANGE && hasLineOfSight(mob))
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /** It barks at {@code monster}, that shows up for all to see, and whoever grazes near by had better look out. Returns how many it warned. */
    public int barkAt(Mob monster) {
        barks++;
        barkRest = BARK_REST;
        call(Woodlands.ROE_DEER_BARK.get(), 2.0F);
        monster.addEffect(new MobEffectInstance(MobEffects.GLOWING, GLOW_TIME, 0, false, false));
        getLookControl().setLookAt(monster);
        int warned = 0;
        for (HerdAnimal other : level().getEntitiesOfClass(HerdAnimal.class, getBoundingBox().inflate(BARK_REACH, 10.0, BARK_REACH),
                other -> other != this && other.isAlive() && !other.isTrusting() && !other.isGiant() && !other.isFleeing())) {
            if (other.distanceToSqr(monster) < BARK_REACH * BARK_REACH) {
                other.bolt(monster.position());
                warned++;
            }
        }
        if (!isTrusting()) {
            bolt(monster.position());
        }
        return warned;
    }

    @Override
    protected SoundEvent getAlarmSound() {
        return Woodlands.ROE_DEER_BARK.get();
    }

    @Override
    protected SoundEvent getWarningSound() {
        return Woodlands.ROE_DEER_BARK.get();
    }

    // --- Lying low

    /** A fawn doesn't run: it lies down flat in the grass and nobody can tell it from a patch of sun. */
    @Override
    public void startle(Vec3 from, int ticks) {
        if (isBaby() && !isHidden() && !isLeashed() && !isInWater() && !level().isClientSide()) {
            hide();
            return;
        }
        super.startle(from, ticks);
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            flare.tick(isAlarmed());
            return;
        }
        if ((tickCount + getId()) % 100 == 0) {
            setCoat(coatFor(level(), blockPosition()));
        }
        boolean alarmed = isFleeing() || barkRest > BARK_REST / 2;
        if (alarmed != isAlarmed()) {
            entityData.set(DATA_ALARMED, alarmed);
        }
        if (isMale() && !isBaby() && --antlerTicks <= 0) {
            nextAntlers();
        }
        if (barkRest > 0) {
            barkRest--;
        } else if ((tickCount + getId()) % 20 == 0 && !isBaby() && !isAsleep() && !isHidden() && !isFleeing() && Woodlands.roeDeerBarkAtMonsters()) {
            Mob monster = seesMonster();
            if (monster != null) {
                barkAt(monster);
            }
        }
    }

    /** How far its rump is flared, 0 to 1. Client side. */
    public float getFlare(float partialTick) {
        return flare.at(partialTick);
    }

    // --- Rings

    /** Two of them running round a tree: he keeps it, she runs ahead. */
    private static final class Ring {
        private final BlockPos middle;
        private final RoeDeerEntity buck;
        private final RoeDeerEntity doe;
        private int ticks;

        Ring(BlockPos middle, RoeDeerEntity buck, RoeDeerEntity doe) {
            this.middle = middle;
            this.buck = buck;
            this.doe = doe;
        }

        /** Where one of them ought to be by now. */
        Vec3 place(boolean leads) {
            double angle = ticks * 0.075 + (leads ? 1.1 : 0.0);
            return new Vec3(middle.getX() + 0.5 + Math.cos(angle) * RING_RADIUS, middle.getY(), middle.getZ() + 0.5 + Math.sin(angle) * RING_RADIUS);
        }

        boolean isGood() {
            return ticks < RING_TIME && isUp(buck) && isUp(doe);
        }

        private static boolean isUp(RoeDeerEntity deer) {
            return deer.isAlive() && !deer.isFleeing() && !deer.isLeashed() && !deer.isInWater() && !deer.isHidden() && !deer.isInLove();
        }
    }

    public boolean isRinging() {
        return ring != null;
    }

    /** Whether he's in the mood to chase a doe about today. */
    public boolean isRutting() {
        return getAntlers() == Antlers.HARD && isAtEase() && !isLying() && level().isDay() && ringDay != level().getDayTime() / 24000L;
    }

    /** Sets off round {@code middle} after {@code doe}. */
    public void chase(RoeDeerEntity doe, BlockPos middle) {
        ring = new Ring(middle.immutable(), this, doe);
        doe.ring = ring;
        doe.setLying(false);
        ringDay = level().getDayTime() / 24000L;
        playSound(Woodlands.ROE_DEER_SQUEAK.get(), 1.0F, 0.8F);
    }

    /** Something for them to go round: the foot of a tree with room about it, or null. */
    @Nullable
    public BlockPos findRingPlace() {
        for (BlockPos pos : BlockPos.withinManhattan(blockPosition(), 10, 2, 10)) {
            if (level().getBlockState(pos).is(BlockTags.LOGS) && level().getBlockState(pos.below()).is(BlockTags.DIRT) && roomRound(pos) >= 11) {
                Path way = WayThere.planBeside(this, pos.immutable(), 0);
                if (way != null && way.canReach()) {
                    return pos.immutable();
                }
            }
        }
        return null;
    }

    /** How many of twelve places on the ring round {@code middle} they can run over. */
    private int roomRound(BlockPos middle) {
        int room = 0;
        for (int i = 0; i < 12; i++) {
            BlockPos at = onRing(middle, i * Mth.TWO_PI / 12.0F);
            for (int up = 1; up >= -1; up--) {
                BlockPos spot = at.above(up);
                if (level().getBlockState(spot).getCollisionShape(level(), spot).isEmpty() && level().getBlockState(spot.above()).getCollisionShape(level(), spot.above()).isEmpty()
                        && !level().getBlockState(spot.below()).getCollisionShape(level(), spot.below()).isEmpty()) {
                    room++;
                    break;
                }
            }
        }
        return room;
    }

    private static BlockPos onRing(BlockPos middle, double angle) {
        return BlockPos.containing(middle.getX() + 0.5 + Math.cos(angle) * RING_RADIUS, middle.getY(), middle.getZ() + 0.5 + Math.sin(angle) * RING_RADIUS);
    }

    /** Where they've run, flowers and mushrooms come up, a few of them, if there aren't some already. Returns where. */
    public static List<BlockPos> sowRing(ServerLevel level, BlockPos middle, RandomSource random) {
        List<BlockPos> spots = new ArrayList<>();
        int already = 0;
        for (int i = 0; i < 24; i++) {
            BlockPos at = onRing(middle, i * Mth.TWO_PI / 24.0F);
            for (int up = 1; up >= -1; up--) {
                BlockPos spot = at.above(up);
                BlockState there = level.getBlockState(spot);
                if (there.is(Woodlands.RING_PLANTS)) {
                    already++;
                } else if ((there.isAir() || there.is(Blocks.SHORT_GRASS)) && level.getBlockState(spot.below()).is(BlockTags.DIRT) && !spots.contains(spot)) {
                    spots.add(spot);
                }
            }
        }
        List<BlockPos> sown = new ArrayList<>();
        List<Holder<Block>> plants = new ArrayList<>();
        BuiltInRegistries.BLOCK.getTagOrEmpty(Woodlands.RING_PLANTS).forEach(plants::add);
        while (!plants.isEmpty() && !spots.isEmpty() && sown.size() + already / 2 < RING_PLANTS) {
            BlockPos spot = spots.remove(random.nextInt(spots.size()));
            BlockState plant = plants.get(random.nextInt(plants.size())).value().defaultBlockState();
            if (!plant.canSurvive(level, spot)) {
                // (Mushrooms want shade.)
                plant = Blocks.OXEYE_DAISY.defaultBlockState();
            }
            if (plant.canSurvive(level, spot)) {
                level.setBlock(spot, plant, Block.UPDATE_ALL);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, spot.getX() + 0.5, spot.getY() + 0.4, spot.getZ() + 0.5, 4, 0.2, 0.2, 0.2, 0.0);
                sown.add(spot);
            }
        }
        return sown;
    }

    // --- Young

    /** Twins, as often as not. */
    @Nullable
    @Override
    public SafariAnimal bearYoung(ServerLevel level, SafariAnimal father) {
        SafariAnimal fawn = super.bearYoung(level, father);
        if (fawn != null && random.nextBoolean()) {
            super.bearYoung(level, father);
        }
        return fawn;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        AgeableMob young = super.getBreedOffspring(level, partner);
        if (young instanceof RoeDeerEntity fawn) {
            fawn.setCoat(coatFor(level, blockPosition()));
        }
        return young;
    }

    // --- The rest

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() || isHidden() ? null : Woodlands.ROE_DEER_SQUEAK.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 500;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Woodlands.ROE_DEER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Woodlands.ROE_DEER_HURT.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.GOAT_STEP, 0.07F, 1.3F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Antlers", Antlers.byId(entityData.get(DATA_ANTLERS)).name().toLowerCase(Locale.ROOT));
        tag.putInt("AntlerTicks", antlerTicks);
        tag.putLong("RingDay", ringDay);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        for (Antlers antlers : Antlers.values()) {
            if (antlers.name().toLowerCase(Locale.ROOT).equals(tag.getString("Antlers"))) {
                setAntlers(antlers);
            }
        }
        if (tag.contains("AntlerTicks")) {
            antlerTicks = tag.getInt("AntlerTicks");
        }
        ringDay = tag.contains("RingDay") ? tag.getLong("RingDay") : -1;
    }

    /** Round and round the tree they go, she in front. */
    private final class RingGoal extends Goal {
        private int nextLook;

        RingGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (ring != null) {
                return ring.isGood();
            }
            if (!isMale() || --nextLook > 0 || !Woodlands.roeDeerMakeRings() || !isRutting()) {
                return false;
            }
            nextLook = reducedTickDelay(400 + random.nextInt(800));
            RoeDeerEntity doe = level().getEntitiesOfClass(RoeDeerEntity.class, getBoundingBox().inflate(DOE_SEARCH, 6.0, DOE_SEARCH),
                    other -> !other.isMale() && !other.isBaby() && other.isAtEase() && !other.isRinging() && !other.isAsleep()).stream().findFirst().orElse(null);
            BlockPos middle = doe == null ? null : findRingPlace();
            if (middle == null) {
                return false;
            }
            chase(doe, middle);
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return ring != null && ring.isGood();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (ring == null) {
                return;
            }
            boolean leads = ring.doe == RoeDeerEntity.this;
            if (!leads) {
                ring.ticks++;
            }
            Vec3 to = ring.place(leads);
            if (position().subtract(to).horizontalDistanceSqr() > 16.0) {
                if (tickCount % 10 == 0) {
                    getNavigation().moveTo(to.x, to.y, to.z, 1.7);
                }
            } else {
                getNavigation().stop();
                getMoveControl().setWantedPosition(to.x, getY(), to.z, 1.6);
            }
            if (!leads && ring.ticks == RING_TIME - 1 && level() instanceof ServerLevel level) {
                rings++;
                if (EventHooks.canEntityGrief(level, RoeDeerEntity.this)) {
                    sowRing(level, ring.middle, random);
                }
            }
        }

        @Override
        public void stop() {
            Ring done = ring;
            if (done != null) {
                done.ticks = RING_TIME;
                done.buck.ring = null;
                done.doe.ring = null;
            }
            getNavigation().stop();
        }
    }
}
