package io.github.reiko45.reikosfarming.raptor;

import io.github.reiko45.reikosfarming.mole.MoleEntity;
import io.github.reiko45.reikosfarming.otter.Otters;
import io.github.reiko45.reikosfarming.wildbird.WildBird;
import io.github.reiko45.reikosfarming.wildbird.WildBirds;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A bird of prey: a red-tailed hawk, a bald eagle or a golden eagle (see {@link Kind}). It's a wild bird, never tamed, that comes
 * to live on a {@link NestingPlatformBlock Nesting Platform} (see {@link Raptors}).
 *
 * <ul>
 *   <li>By day it soars in wide circles high over the fields round its nest on still, spread wings ({@link SoarGoal}), sitting on
 *       the nest for a rest between.</li>
 *   <li>Hungry, or with chicks to feed, it hunts within {@code raptorRadius} blocks of its nest ({@link HuntGoal}): it gets up
 *       over a mouse or a mole out in the open, folds its wings and stoops on it. A mole tunnelling just under the turf isn't
 *       safe: {@code raptorMoleChance} of the time the talons go through the topsoil and pull it out. A bald eagle snatches wild
 *       fish from the top of the water. With nothing to spot it pounces on voles in the grass.</li>
 *   <li>It carries sticks home to build the nest up ({@link BuildGoal}), and food for the chicks ({@link CarryHomeGoal}).</li>
 *   <li>With eggs or chicks in the nest it dives at anyone who climbs up to it ({@link DefendNestGoal}); a helmet takes the
 *       blow.</li>
 *   <li>At night, and in a thunderstorm, it sits tight on the nest.</li>
 * </ul>
 */
public class RaptorEntity extends WildBird {
    private static final EntityDataAccessor<Boolean> DATA_YOUNG = SynchedEntityData.defineId(RaptorEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_GLIDING = SynchedEntityData.defineId(RaptorEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_STOOPING = SynchedEntityData.defineId(RaptorEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<ItemStack> DATA_CARRIED = SynchedEntityData.defineId(RaptorEntity.class, EntityDataSerializers.ITEM_STACK);

    /** How long a hunt keeps it, in ticks (and up to half as long again). */
    public static final int HUNT_INTERVAL = 2400;
    /** How long between hunts with chicks to feed. */
    public static final int CHICKS_HUNT_INTERVAL = 800;
    /** How long after a miss it tries again. */
    public static final int MISS_GAP = 300;
    /** How long between sticks it brings to its nest. */
    public static final int STICK_INTERVAL = 600;
    /** How soon it looks again when it found no stick. */
    private static final int LOOK_AGAIN_TIME = 60;
    /** How long a fledgling keeps its brown young plumage, in ticks: two days. */
    public static final int YOUNG_TIME = 48000;
    /** How close it has to come to strike, in blocks. */
    public static final double STRIKE_REACH = 1.7;
    /** How close to its nest a player may come before it dives at them, in blocks. */
    public static final double NEST_GUARD = 5.0;
    /** How hard it hits a bare head. */
    public static final float NEST_BLOW = 2.0F;

    /** A kind of bird of prey. */
    public enum Kind implements StringRepresentable {
        /** A red-tailed hawk: brown above, pale below with a streaky belly band, and a brick-red tail. */
        RED_TAILED_HAWK("red_tailed_hawk"),
        /** A bald eagle: dark brown with a white head and tail and a big yellow bill. It lives by the water and fishes. */
        BALD_EAGLE("bald_eagle"),
        /** A golden eagle: dark brown all over with a golden nape. It lives in the mountains. */
        GOLDEN_EAGLE("golden_eagle");

        private final String name;

        Kind(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        public boolean isEagle() {
            return this != RED_TAILED_HAWK;
        }

        public static Kind byName(String name) {
            for (Kind kind : values()) {
                if (kind.name.equals(name)) {
                    return kind;
                }
            }
            return RED_TAILED_HAWK;
        }
    }

    /** Ticks until a fledgling is grown. */
    private int youngFor;
    private long nextHunt = NEVER;
    private long nextStick = NEVER;
    private long nextSoar = NEVER;
    /** Whether it has a catch in its talons to take home (a mouse, a mole or a vole: too small to see). */
    private boolean carryingCatch;

    // How far it's leaning into its turn, for the renderer.
    private float bank;
    private float oBank;

    public RaptorEntity(EntityType<? extends RaptorEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createHawkAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0)
                .add(Attributes.FLYING_SPEED, 0.8)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    public static AttributeSupplier.Builder createEagleAttributes() {
        return createHawkAttributes().add(Attributes.MAX_HEALTH, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new ScatterGoal());
        goalSelector.addGoal(2, new DefendNestGoal());
        goalSelector.addGoal(3, new PerchGoal(true));
        goalSelector.addGoal(4, new CarryHomeGoal());
        goalSelector.addGoal(5, new HuntGoal());
        goalSelector.addGoal(6, new BuildGoal());
        goalSelector.addGoal(7, new SoarGoal());
        goalSelector.addGoal(8, new PerchGoal(false));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_YOUNG, false);
        builder.define(DATA_GLIDING, false);
        builder.define(DATA_STOOPING, false);
        builder.define(DATA_CARRIED, ItemStack.EMPTY);
    }

    // --- What it is

    public Kind kind() {
        if (getType() == Raptors.HAWK.get()) {
            return Kind.RED_TAILED_HAWK;
        }
        return kindId() == Kind.GOLDEN_EAGLE.ordinal() ? Kind.GOLDEN_EAGLE : Kind.BALD_EAGLE;
    }

    /** Makes an eagle a bald or a golden one (a hawk stays a hawk). */
    public void setKind(Kind kind) {
        setKindId(kind.ordinal());
    }

    @Override
    public String kindName() {
        return kind().getSerializedName();
    }

    /** It goes by its kind: "Bald Eagle", not just "Eagle". */
    @Override
    protected Component getTypeName() {
        return Component.translatable("entity.reikosfarming." + kindName());
    }

    /** Whether it's still in its brown young plumage: a young bald eagle has no white head yet. */
    public boolean isYoung() {
        return entityData.get(DATA_YOUNG);
    }

    /** Makes it a fledgling for {@value #YOUNG_TIME} ticks, or a grown bird. */
    public void setYoung(boolean young) {
        youngFor = young ? YOUNG_TIME : 0;
        entityData.set(DATA_YOUNG, young);
    }

    /** What it has in its talons to see: a stick for the nest or a fish. */
    public ItemStack carried() {
        return entityData.get(DATA_CARRIED);
    }

    public void setCarried(ItemStack stack) {
        entityData.set(DATA_CARRIED, stack);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        if (getType() == Raptors.EAGLE.get()) {
            setKind(Raptors.isMountain(level, blockPosition()) ? Kind.GOLDEN_EAGLE : Kind.BALD_EAGLE);
        }
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Its nest

    @Override
    protected int homeRadius() {
        return Raptors.radius();
    }

    /** Its nest, if it's loaded and it still lives there. */
    @Nullable
    public NestingPlatformBlockEntity nest() {
        BlockPos home = getHome();
        if (home == null || !level().isLoaded(home) || !(level().getBlockEntity(home) instanceof NestingPlatformBlockEntity nest)) {
            return null;
        }
        return nest.isHomeOf(this) ? nest : null;
    }

    @Override
    protected boolean checkHome(ServerLevel level) {
        if (getHome() != null && level.isLoaded(getHome())) {
            NestingPlatformBlockEntity nest = nest();
            if (nest == null || !Raptors.isOpenAbove(level, getHome())) {
                leaveHome();
                setHome(null);
            }
        }
        NestingPlatformBlockEntity nest = nest();
        if (nest == null && getHome() == null && tickCount % 100 == 0) {
            Raptors.nestFor(level, this).ifPresent(found -> found.takeIn(this));
            nest = nest();
        }
        if (nest != null) {
            nest.saw(this);
        }
        return nest != null;
    }

    @Override
    public void leaveHome() {
        NestingPlatformBlockEntity nest = nest();
        if (nest != null) {
            nest.forget(getUUID());
        }
    }

    /** By day, unless there's a thunderstorm. */
    @Override
    public boolean isOut() {
        return super.isOut() && !level().isThundering();
    }

    // --- Hunting

    /** Whether it's ready to hunt. */
    public boolean isHungry() {
        return nextHunt == NEVER || level().getGameTime() >= nextHunt;
    }

    /** Makes it hungry now, or not for a while (less with chicks to feed). */
    public void setHungry(boolean hungry) {
        NestingPlatformBlockEntity nest = nest();
        int wait = nest != null && nest.hasChicks() ? CHICKS_HUNT_INTERVAL : HUNT_INTERVAL;
        nextHunt = hungry ? NEVER : level().getGameTime() + wait + random.nextInt(wait / 2);
    }

    /**
     * Whether it would stoop on {@code prey}: an animal it hunts ({@link Raptors#HAWK_PREY} or {@link Raptors#EAGLE_PREY}) out
     * under the open sky, no one's pet (no name, no lead). A mole tunnelling under the turf counts.
     */
    public boolean isPrey(LivingEntity prey) {
        if (!prey.isAlive() || prey == this || prey.hasCustomName() || prey.isPassenger() || prey instanceof Mob mob && mob.isLeashed()
                || !prey.getType().is(kind().isEagle() ? Raptors.EAGLE_PREY : Raptors.HAWK_PREY)) {
            return false;
        }
        return level().getHeight(Heightmap.Types.MOTION_BLOCKING, prey.getBlockX(), prey.getBlockZ()) <= prey.getBlockY() + 1;
    }

    /** Whether it (a bald eagle) could snatch {@code fish}: a wild one near the top of the water, with open sky over it. */
    public boolean isFish(Entity fish) {
        if (kind() != Kind.BALD_EAGLE || !fish.isAlive() || fish.hasCustomName() || !fish.getType().is(Otters.PREY) || !fish.isInWater()
                || !(level() instanceof ServerLevel level) || !Raptors.mayFishAt(level, fish.position())) {
            return false;
        }
        return waterTop(fish) - fish.getY() <= 2.5;
    }

    /** How high the top of the water over {@code fish} is (or whatever covers it). */
    private static double waterTop(Entity fish) {
        return fish.level().getHeight(Heightmap.Types.MOTION_BLOCKING, fish.getBlockX(), fish.getBlockZ());
    }

    /** The nearest thing it hunts within {@code raptorRadius} blocks of its nest (or of the middle of its range), or null. */
    @Nullable
    public LivingEntity spotPrey() {
        int radius = Raptors.radius();
        BlockPos middle = centre();
        AABB area = new AABB(middle).inflate(radius, 32.0, radius);
        List<LivingEntity> found = level().getEntitiesOfClass(LivingEntity.class, area,
                prey -> prey.distanceToSqr(middle.getX() + 0.5, prey.getY(), middle.getZ() + 0.5) <= (double) radius * radius
                        && (isPrey(prey) || isFish(prey)));
        LivingEntity nearest = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity prey : found) {
            double distance = distanceToSqr(prey);
            if (distance < best) {
                best = distance;
                nearest = prey;
            }
        }
        return nearest;
    }

    /**
     * It strikes at {@code prey} with its talons. A mole under the turf it pulls out only {@code raptorMoleChance} of the time
     * (else it gets a clawful of earth, and the mole gets a fright). A catch goes home to the chicks, or it eats it there; a fish
     * it carries off whole. Returns whether it caught it.
     */
    public boolean strike(LivingEntity prey) {
        if (!(level() instanceof ServerLevel level) || !prey.isAlive()) {
            return false;
        }
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.5F, 1.6F);
        if (isFish(prey)) {
            ItemStack fish = Otters.catchOf(prey);
            level.sendParticles(ParticleTypes.SPLASH, prey.getX(), waterTop(prey), prey.getZ(), 24, 0.4, 0.1, 0.4, 0.1);
            playSound(SoundEvents.GENERIC_SPLASH, 0.6F, 1.4F);
            prey.discard();
            setCarried(fish);
            recordCatch(NestingPlatformBlockEntity.Catch.FISH);
            return true;
        }
        boolean mole = prey instanceof MoleEntity;
        if (prey instanceof MoleEntity burrower && burrower.isBurrowed()) {
            BlockPos soil = burrower.blockPosition();
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(soil)), soil.getX() + 0.5,
                    soil.getY() + 1.05, soil.getZ() + 0.5, 16, 0.25, 0.05, 0.25, 0.05);
            if (random.nextDouble() >= Raptors.moleChance() || !burrower.surface(MoleEntity.SURFACE_TIME)) {
                nextHunt = level.getGameTime() + MISS_GAP;
                return false;
            }
        }
        prey.hurt(damageSources().mobAttack(this), Math.max(prey.getHealth(), 1.0F) * 4.0F);
        if (prey.isAlive()) {
            nextHunt = level.getGameTime() + MISS_GAP;
            return false;
        }
        recordCatch(mole ? NestingPlatformBlockEntity.Catch.MOLE : NestingPlatformBlockEntity.Catch.MOUSE);
        takeCatch();
        return true;
    }

    /** It has caught something small: it takes it home if there are chicks to feed, else it eats it where it is. */
    private void takeCatch() {
        NestingPlatformBlockEntity nest = nest();
        if (nest != null && nest.hasChicks()) {
            carryingCatch = true;
        } else {
            eat();
        }
    }

    private void recordCatch(NestingPlatformBlockEntity.Catch what) {
        NestingPlatformBlockEntity nest = nest();
        if (nest != null) {
            nest.recordCatch(what);
        }
    }

    private void eat() {
        peck();
        heal(4.0F);
        playSound(SoundEvents.GENERIC_EAT, 0.4F, 1.3F);
        setHungry(false);
    }

    /** Whether it has something in its talons to take home. */
    public boolean isCarrying() {
        return carryingCatch || !carried().isEmpty();
    }

    /** For game tests: whether it has a small catch for the chicks. */
    public void setCarryingCatch(boolean carrying) {
        carryingCatch = carrying;
    }

    /**
     * It's home with what it carries: a stick goes on the nest, food to the chicks. With no chicks, a fed eagle leaves a fish on
     * the nest {@code eagleShareChance} of the time, if there's room for it, and otherwise eats it.
     */
    public void deliver(NestingPlatformBlockEntity nest) {
        ItemStack carried = carried();
        setCarried(ItemStack.EMPTY);
        boolean small = carryingCatch;
        carryingCatch = false;
        if (carried.is(Items.STICK)) {
            nest.addSticks(1);
            playSound(SoundEvents.AZALEA_LEAVES_PLACE, 0.6F, 0.8F);
            return;
        }
        if (carried.isEmpty() && !small) {
            return;
        }
        if (nest.hasChicks()) {
            // A fish goes twice as far as a mouse.
            nest.feed(small ? 1 : 2);
            peck();
            setHungry(false);
        } else if (small || random.nextDouble() >= Raptors.shareChance() || !nest.leaveFish(carried)) {
            eat();
        } else {
            setHungry(false);
        }
    }

    // --- Looking after its nest

    /** Someone too near its nest while there are eggs or chicks in it, or null. */
    @Nullable
    public Player intruder() {
        NestingPlatformBlockEntity nest = nest();
        if (nest == null || !nest.hasBrood() || !Raptors.defendNest()) {
            return null;
        }
        Vec3 at = Vec3.atCenterOf(nest.getBlockPos());
        return level().getNearestPlayer(at.x, at.y, at.z, NEST_GUARD, EntitySelector.NO_CREATIVE_OR_SPECTATOR);
    }

    /** It hits {@code player} on the head as it dives past: a helmet takes the blow (and a scratch), a bare head smarts. */
    public void swoopAt(Player player) {
        if (!(level() instanceof ServerLevel)) {
            return;
        }
        playSound(cry(), 1.4F, getVoicePitch());
        call();
        ItemStack hat = player.getItemBySlot(EquipmentSlot.HEAD);
        if (hat.isEmpty()) {
            player.hurt(damageSources().mobAttack(this), NEST_BLOW);
        } else {
            hat.hurtAndBreak(1, player, EquipmentSlot.HEAD);
            playSound(SoundEvents.SHIELD_BLOCK, 0.4F, 1.6F);
        }
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            oBank = bank;
            float turn = Mth.wrapDegrees(yBodyRot - yBodyRotO);
            bank = Mth.lerp(0.15F, bank, isFlying() ? Mth.clamp(turn * 8.0F, -40.0F, 40.0F) : 0.0F);
            return;
        }
        if (youngFor > 0 && --youngFor == 0) {
            setYoung(false);
        }
        if (isResting() && isOut()) {
            setResting(false);
        }
        if (!isSteered()) {
            setFlight(false, false);
        }
    }

    /** How far it leans into its turn as it circles, in degrees. */
    public float bank(float partialTick) {
        return Mth.lerp(partialTick, oBank, bank);
    }

    /** Soaring, with its wings held out still. */
    @Override
    public boolean isGliding() {
        return entityData.get(DATA_GLIDING);
    }

    /** Diving, with its wings folded. */
    public boolean isStooping() {
        return entityData.get(DATA_STOOPING);
    }

    private void setFlight(boolean gliding, boolean stooping) {
        entityData.set(DATA_GLIDING, gliding);
        entityData.set(DATA_STOOPING, stooping);
    }

    @Override
    protected float wingBeat() {
        return kind().isEagle() ? 0.45F : 0.7F;
    }

    /** Its mate settles beside it on the nest without shoving it off. */
    @Override
    public boolean isPushable() {
        return isFlying() && super.isPushable();
    }

    @Override
    protected void doPush(Entity entity) {
        if (!(entity instanceof RaptorEntity)) {
            super.doPush(entity);
        }
    }

    // --- Sounds

    /** A hawk's scream, or an eagle's piping chitter. */
    public SoundEvent cry() {
        return kind().isEagle() ? Raptors.EAGLE_CALL.get() : Raptors.HAWK_SCREAM.get();
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isOut() && isFlying() ? cry() : null;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 500;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Raptors.RAPTOR_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Raptors.RAPTOR_DEATH.get();
    }

    /** It carries a long way down from up there. */
    @Override
    protected float getSoundVolume() {
        return 2.0F;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", kindName());
        tag.putInt("YoungFor", youngFor);
        tag.putBoolean("CarryingCatch", carryingCatch);
        if (!carried().isEmpty()) {
            tag.put("Carried", carried().save(registryAccess()));
        }
        if (nextHunt != NEVER) {
            tag.putLong("NextHunt", nextHunt);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(Kind.byName(tag.getString("Kind")));
        youngFor = tag.getInt("YoungFor");
        entityData.set(DATA_YOUNG, youngFor > 0);
        carryingCatch = tag.getBoolean("CarryingCatch");
        setCarried(tag.contains("Carried") ? ItemStack.parseOptional(registryAccess(), tag.getCompound("Carried")) : ItemStack.EMPTY);
        nextHunt = tag.contains("NextHunt") ? tag.getLong("NextHunt") : NEVER;
    }

    // --- Flying

    /** How fast it soars, in blocks a tick. */
    private double soarSpeed() {
        return kind().isEagle() ? 0.42 : 0.36;
    }

    /**
     * Flies one tick of the way over the open ground to {@code to}, coming down on it from above and clearing what's in between.
     * Returns whether it's there.
     */
    private boolean glideTo(Vec3 to, double speed) {
        double across = Math.sqrt(to.subtract(position()).horizontalDistanceSqr());
        double height = to.y;
        if (across > 2.5) {
            double nextX = getX() + (to.x - getX()) / across * 3.0;
            double nextZ = getZ() + (to.z - getZ()) / across * 3.0;
            int below = level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(nextX), Mth.floor(nextZ));
            height = Math.max(to.y + Math.min(across * 0.4, 8.0), below + 2.0);
        }
        steer(new Vec3(to.x, height, to.z), speed, 0.3);
        return position().distanceToSqr(to) < 0.6 * 0.6;
    }

    // --- Goals

    /** It circles high over the fields round its nest, riding the warm air on still wings, now and then flapping to climb. */
    private final class SoarGoal extends Goal {
        private int ticks;
        private int length;
        private double circle;
        private double height;
        private int way;

        SoarGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return isOut() && !isScared() && (nextSoar == NEVER || level().getGameTime() >= nextSoar);
        }

        @Override
        public void start() {
            ticks = 0;
            length = 600 + random.nextInt(800);
            circle = Math.min(8.0 + random.nextDouble() * 7.0, Math.max(5.0, homeRadius() * 0.6));
            height = 13.0 + random.nextDouble() * 6.0;
            way = random.nextBoolean() ? 1 : -1;
        }

        @Override
        public boolean canContinueToUse() {
            return isOut() && !isScared() && ticks < length;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            BlockPos middle = centre();
            double angle = Mth.atan2(getZ() - middle.getZ() - 0.5, getX() - middle.getX() - 0.5) + way * 0.45;
            double x = middle.getX() + 0.5 + Math.cos(angle) * circle;
            double z = middle.getZ() + 0.5 + Math.sin(angle) * circle;
            int ground = WildBirds.groundHeight(level(), Mth.floor(x), Mth.floor(z));
            double y = Math.max(ground + height, middle.getY() + 6.0) + Math.sin(ticks * 0.02) * 1.5;
            setFlight(getY() > y - 1.5, false);
            steer(new Vec3(x, y, z), soarSpeed(), 0.12);
        }

        @Override
        public void stop() {
            nextSoar = level().getGameTime() + 300 + random.nextInt(500);
        }
    }

    /**
     * It sits on its nest (or, with none, on a treetop or a post, else the ground). By day it sits a while between flights; at night
     * and in a thunderstorm it goes to roost there until morning.
     */
    private final class PerchGoal extends Goal {
        private final boolean roost;
        @Nullable
        private Vec3 perch;
        private int ticks;

        PerchGoal(boolean roost) {
            this.roost = roost;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return roost != isOut() && !isScared();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void start() {
            ticks = 0;
            perch = perch();
        }

        @Nullable
        private Vec3 perch() {
            NestingPlatformBlockEntity nest = nest();
            if (nest != null) {
                return nest.seat(RaptorEntity.this);
            }
            if (!isFlying()) {
                return null;
            }
            Vec3 tree = perchSpot(2, 24);
            return tree != null ? tree : groundSpot(2, 16);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (ticks % 100 == 0 && nest() != null) {
                perch = perch(); // the nest may have grown under it, or its mate moved in
            }
            if (perch != null && position().distanceToSqr(perch) > 0.3 * 0.3) {
                if (glideTo(perch, 0.45) || ticks > 1200) {
                    settleAt(perch);
                }
                return;
            }
            if (isFlying() && perch == null) {
                if (ticks % 40 == 0) {
                    perch = perch();
                }
                return;
            }
            if (roost && !isResting() && !isFlying()) {
                setResting(true);
            }
        }

        @Override
        public void stop() {
            setResting(false);
            perch = null;
        }
    }

    /** Hungry, it spots its prey, gets up over it and stoops. */
    private final class HuntGoal extends Goal {
        @Nullable
        private LivingEntity prey;
        /** With no prey about, a spot in the grass where a vole rustled. */
        @Nullable
        private Vec3 rustle;
        private boolean stooping;
        private int ticks;
        private int nextLook;

        HuntGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isOut() || isScared() || !isHungry() || isCarrying() || --nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(40);
            prey = spotPrey();
            rustle = null;
            if (prey == null) {
                Vec3 spot = groundSpot(4, 20);
                if (spot != null && level().getBlockState(BlockPos.containing(spot).below()).is(BlockTags.DIRT)) {
                    rustle = spot;
                }
            }
            return prey != null || rustle != null;
        }

        @Override
        public void start() {
            ticks = 0;
            stooping = false;
        }

        @Override
        public boolean canContinueToUse() {
            return isOut() && !isScared() && ticks < 600 && (rustle != null || prey != null && (isPrey(prey) || isFish(prey)));
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            Vec3 at = rustle != null ? rustle : prey == null ? position()
                    : prey.isInWater() ? new Vec3(prey.getX(), waterTop(prey), prey.getZ()) : prey.position();
            getLookControl().setLookAt(at);
            if (!stooping) {
                // Up over it first.
                Vec3 over = at.add(0.0, 9.0, 0.0);
                setFlight(getY() > over.y, false);
                steer(over, 0.5, 0.25);
                stooping = position().subtract(over).horizontalDistanceSqr() < 9.0 && getY() > at.y + 5.0 || ticks > 300;
                return;
            }
            setFlight(false, true);
            steer(at, 0.95, 0.5);
            if (position().distanceToSqr(at) > STRIKE_REACH * STRIKE_REACH) {
                return;
            }
            if (prey != null) {
                if (!strike(prey) && isHungry()) {
                    nextHunt = level().getGameTime() + MISS_GAP;
                }
            } else if (random.nextInt(5) < 3) {
                takeCatch();
            } else {
                nextHunt = level().getGameTime() + MISS_GAP;
            }
            prey = null;
            rustle = null;
        }

        @Override
        public void stop() {
            prey = null;
            rustle = null;
            setFlight(false, false);
        }
    }

    /** With a stick or a catch in its talons, it flies home and sets it down on the nest. */
    private final class CarryHomeGoal extends Goal {
        private int ticks;

        CarryHomeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return isCarrying() && !isScared();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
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
            NestingPlatformBlockEntity nest = nest();
            if (nest == null) {
                // Nowhere to take it: it eats it, or lets the stick fall.
                boolean food = !carried().is(Items.STICK);
                setCarried(ItemStack.EMPTY);
                carryingCatch = false;
                if (food) {
                    eat();
                }
                return;
            }
            Vec3 seat = nest.seat(RaptorEntity.this);
            if (glideTo(seat, 0.5) || ++ticks > 1200) {
                settleAt(seat);
                deliver(nest);
            }
        }
    }

    /** Its nest wants building up: it breaks a dead twig off a tree (or picks one up) and takes it home. */
    private final class BuildGoal extends Goal {
        @Nullable
        private Vec3 twig;
        private int ticks;

        BuildGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isOut() || isScared() || isCarrying() || nextStick != NEVER && level().getGameTime() < nextStick) {
                return false;
            }
            NestingPlatformBlockEntity nest = nest();
            if (nest == null || nest.sticks() >= NestingPlatformBlockEntity.MAX_STICKS) {
                return false;
            }
            twig = perchSpot(4, 24);
            if (twig == null) {
                twig = groundSpot(4, 20);
            }
            // With none to be found it looks again before long.
            nextStick = level().getGameTime() + (twig != null ? STICK_INTERVAL + random.nextInt(STICK_INTERVAL) : LOOK_AGAIN_TIME);
            return twig != null;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public boolean canContinueToUse() {
            return twig != null && isOut() && !isScared() && ticks < 600;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (twig != null && glideTo(twig, 0.45)) {
                setCarried(new ItemStack(Items.STICK));
                playSound(SoundEvents.AZALEA_LEAVES_BREAK, 0.6F, 0.9F);
                twig = null;
            }
        }

        @Override
        public void stop() {
            twig = null;
        }
    }

    /** With eggs or chicks in the nest, it dives at anyone who comes up to it, over and over until they go. */
    private final class DefendNestGoal extends Goal {
        @Nullable
        private Player player;
        /** Ticks left climbing away after a blow. */
        private int away;

        DefendNestGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            player = intruder();
            return player != null;
        }

        @Override
        public boolean canContinueToUse() {
            return player != null && player.isAlive() && intruder() == player;
        }

        @Override
        public void start() {
            away = 0;
            setResting(false);
            playSound(cry(), getSoundVolume(), getVoicePitch());
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (player == null) {
                return;
            }
            Vec3 head = player.getEyePosition().add(0.0, 0.4, 0.0);
            if (away > 0) {
                away--;
                Vec3 out = position().subtract(head).multiply(1.0, 0.0, 1.0);
                out = out.lengthSqr() < 0.01 ? new Vec3(1.0, 0.0, 0.0) : out.normalize();
                setFlight(false, false);
                steer(head.add(out.scale(9.0)).add(0.0, 6.0, 0.0), 0.5, 0.25);
                return;
            }
            setFlight(false, true);
            steer(head, 0.8, 0.4);
            if (position().distanceToSqr(head) < 1.3 * 1.3) {
                swoopAt(player);
                away = 50;
            }
        }

        @Override
        public void stop() {
            player = null;
            setFlight(false, false);
        }
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }
}
