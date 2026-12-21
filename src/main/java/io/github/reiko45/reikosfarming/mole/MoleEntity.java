package io.github.reiko45.reikosfarming.mole;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A mole: a small, plump, velvety body with no neck to speak of, a long pink snout, tiny eyes lost in its fur, and huge pink
 * forepaws turned out sideways for digging. See {@link Moles}.
 *
 * <p>It lives underground, tunnelling through the topsoil of its patch ({@code moleTerritory} blocks round): underground it's
 * out of sight and out of reach, and all you see is the earth stirring above it and the molehills it pushes up. Every
 * {@code moleTunnelTime} ticks it tunnels a block on toward somewhere in its patch, pushing up a molehill now and then, eating
 * the grubs it finds, and maybe uprooting a seedling it passes under. It steers clear of the rattle of a Mole Chaser (and moves
 * its patch away from one), and is caught by a Mole Trap set in its way. Once in a while, mostly at night, it comes up for a
 * look about before it digs back down; up top it can be carried off in a Wicker Carrier. One in forty is cream.
 */
public class MoleEntity extends Animal {
    /** How long it stays up top when it comes up, in ticks. */
    public static final int SURFACE_TIME = 300;
    /** How often, by night, it may come up for a look about, in ticks, and the chance it does. */
    public static final int SURFACE_CHECK = 600;
    public static final float SURFACE_CHANCE = 0.1F;
    /** The chance, at each block it tunnels, that it pushes up a molehill (with room for one). */
    public static final float MOLEHILL_CHANCE = 0.2F;
    /** How close together its molehills may be, in blocks. */
    public static final int MOLEHILL_SPACING = 2;
    /** The chance, when it picks somewhere to tunnel to, that it heads along its run to a trap set in its patch. */
    public static final float TRAP_PULL = 0.6F;
    /** How many tries it makes at tunnelling on before it gives up on where it was heading. */
    private static final int STUCK_LIMIT = 4;

    private static final EntityDataAccessor<Boolean> DATA_BURROWED = SynchedEntityData.defineId(MoleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(MoleEntity.class, EntityDataSerializers.INT);

    /** A mole's coat. */
    public enum Coat {
        /** The usual: velvety black-grey, the sheen of it silvery in the light. */
        VELVET("velvet"),
        /** Rare: a pale cream mole, its snout and paws pinker still. */
        CREAM("cream");

        private final String name;

        Coat(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        public static Coat byId(int id) {
            Coat[] coats = values();
            return id >= 0 && id < coats.length ? coats[id] : VELVET;
        }

        public static Coat byName(String name) {
            for (Coat coat : values()) {
                if (coat.name.equals(name)) {
                    return coat;
                }
            }
            return VELVET;
        }

        /** A wild mole's coat: velvet black, one in forty cream. */
        public static Coat wild(RandomSource random) {
            return random.nextInt(40) == 0 ? CREAM : VELVET;
        }
    }

    /** The middle of its patch, in the topsoil. */
    @Nullable
    private BlockPos territory;
    /** Where it's tunnelling to, in the topsoil. */
    @Nullable
    private BlockPos heading;
    /** The molehills it has pushed up that are still there, as packed positions. */
    private final LongList molehills = new LongArrayList();
    /** Ticks until it tunnels on a block. */
    private int tunnelIn;
    /** Ticks it has left up top (when it's above ground). */
    private int surfaceTime;
    /** How many times in a row it couldn't tunnel on toward where it was heading. */
    private int stuck;
    /** How many blocks it has tunnelled, seedlings it has uprooted. Not saved. */
    private int tunnelled;
    private int uprooted;

    public MoleEntity(EntityType<? extends MoleEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.15)
                .add(Attributes.FOLLOW_RANGE, 8.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.6));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 4.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BURROWED, false);
        builder.define(DATA_COAT, Coat.VELVET.ordinal());
    }

    public Coat getCoat() {
        return Coat.byId(entityData.get(DATA_COAT));
    }

    public void setCoat(Coat coat) {
        entityData.set(DATA_COAT, coat.ordinal());
    }

    // --- Underground

    /** Whether it's underground, tunnelling: out of sight, and out of reach. Works on the client too. */
    public boolean isBurrowed() {
        return entityData.get(DATA_BURROWED);
    }

    private void setBurrowed(boolean burrowed) {
        entityData.set(DATA_BURROWED, burrowed);
        noPhysics = burrowed;
        setNoGravity(burrowed);
        if (burrowed) {
            getNavigation().stop();
            setDeltaMovement(Vec3.ZERO);
        }
    }

    /** The middle of its patch, or null if it hasn't one yet. */
    @Nullable
    public BlockPos getTerritory() {
        return territory;
    }

    /** Makes its patch centre on {@code topsoil}, and forgets the molehills of its old one. */
    public void setTerritory(@Nullable BlockPos topsoil) {
        territory = topsoil == null ? null : topsoil.immutable();
        heading = null;
        molehills.clear();
    }

    /** Whether its patch takes in {@code pos}: within {@code moleTerritory} blocks of its middle, across, and near its depth. */
    public boolean patchTakesIn(BlockPos pos) {
        BlockPos middle = territory != null ? territory : blockPosition();
        int reach = Moles.territory();
        return Moles.horizontalDistanceSqr(middle, pos) <= (double) reach * reach && Math.abs(middle.getY() - pos.getY()) <= 6;
    }

    /** Where it's tunnelling to, or null. */
    @Nullable
    public BlockPos getHeading() {
        return heading;
    }

    /** The molehills it has pushed up that are still there. */
    public List<BlockPos> molehills() {
        return molehills.longStream().mapToObj(BlockPos::of).toList();
    }

    public int tunnelled() {
        return tunnelled;
    }

    public int uprooted() {
        return uprooted;
    }

    /**
     * It digs down into the ground it's standing on, if it's diggable, and goes on tunnelling there. A mole a long way from its
     * patch (carried off, or let out of a trap) makes a new patch where it digs in. Returns whether it went down.
     */
    public boolean burrow() {
        if (isBurrowed()) {
            return true;
        }
        BlockPos soil = blockPosition().below();
        if (!Moles.isDiggable(level(), soil) || isInWater() || isPassenger() || isLeashed()) {
            return false;
        }
        int reach = Moles.territory();
        if (territory == null || Moles.horizontalDistanceSqr(territory, soil) > 4.0 * reach * reach
                || Math.abs(territory.getY() - soil.getY()) > 8) {
            setTerritory(soil);
        }
        setBurrowed(true);
        setPos(soil.getX() + 0.5, soil.getY(), soil.getZ() + 0.5);
        tunnelIn = Moles.tunnelTime();
        stuck = 0;
        if (level() instanceof ServerLevel level) {
            stir(level, soil, 12);
            playSound(Moles.DIG.get(), 0.8F, getVoicePitch());
        }
        return true;
    }

    /** It comes up out of the ground, for a look about, for {@code ticks}. Returns whether it came up. */
    public boolean surface(int ticks) {
        if (!isBurrowed()) {
            surfaceTime = Math.max(surfaceTime, ticks);
            return true;
        }
        BlockPos soil = blockPosition();
        BlockPos up = soil.above();
        BlockState above = level().getBlockState(up);
        if (!above.getCollisionShape(level(), up).isEmpty() && !above.is(Moles.MOLEHILL.get())) {
            return false;
        }
        setBurrowed(false);
        setPos(soil.getX() + 0.5, soil.getY() + 1.0, soil.getZ() + 0.5);
        fallDistance = 0.0F;
        surfaceTime = ticks;
        if (level() instanceof ServerLevel level) {
            stir(level, soil, 10);
            playSound(Moles.SQUEAK.get(), 0.8F, getVoicePitch());
        }
        return true;
    }

    /** Let out somewhere new (from a trap, say): it has a look about, then digs in and makes its patch there. */
    public void settleAt(BlockPos ground) {
        setTerritory(null);
        if (isBurrowed()) {
            setBurrowed(false);
        }
        surfaceTime = 60;
    }

    /** Earth stirs over its head: a little burst of the topsoil's crumbs, just above it. */
    private void stir(ServerLevel level, BlockPos soil, int count) {
        BlockState state = level.getBlockState(soil);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), soil.getX() + 0.5, soil.getY() + 1.02,
                soil.getZ() + 0.5, count, 0.2, 0.02, 0.2, 0.0);
    }

    // --- Each tick

    @Override
    public void tick() {
        // Underground, it moves through the earth as it tunnels, not by walking or falling.
        noPhysics = isBurrowed();
        super.tick();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level) || !isAlive()) {
            return;
        }
        if (isBurrowed()) {
            setDeltaMovement(Vec3.ZERO);
            if (!Moles.isDiggable(level, blockPosition())) {
                // The ground's gone from round it (dug out, or flooded): it has to come up.
                setBurrowed(false);
                surfaceTime = SURFACE_TIME;
                return;
            }
            if (--tunnelIn <= 0) {
                tunnelIn = Moles.tunnelTime();
                tunnel(level);
            }
            if (isAlive() && isBurrowed() && (tickCount + getId()) % SURFACE_CHECK == 0 && level.isNight()
                    && random.nextFloat() < SURFACE_CHANCE) {
                surface(SURFACE_TIME);
            }
        } else if (surfaceTime > 0) {
            surfaceTime--;
        } else if (onGround() && (tickCount + getId()) % 10 == 0) {
            burrow();
        }
    }

    /**
     * It tunnels a block on toward where it's heading in its patch (picking somewhere new when it gets there, or can't get on),
     * then sees to what's above it: a trap it's tunnelled into, a seedling it may uproot, room for a molehill.
     */
    public void tunnel(ServerLevel level) {
        BlockPos at = blockPosition();
        if (territory == null) {
            setTerritory(at);
        }
        BlockPos chaser = Moles.chaserNear(level, at);
        if (chaser != null) {
            fleeFrom(chaser, at);
        }
        if (heading == null || heading.getX() == at.getX() && heading.getZ() == at.getZ() || stuck >= STUCK_LIMIT) {
            heading = pickHeading(level, at);
            stuck = 0;
        }
        if (heading == null) {
            return;
        }
        int dx = Integer.signum(heading.getX() - at.getX());
        int dz = Integer.signum(heading.getZ() - at.getZ());
        if (dx != 0 && dz != 0) {
            // Mole runs wander: one way or the other, not straight across.
            if (random.nextBoolean()) {
                dx = 0;
            } else {
                dz = 0;
            }
        }
        BlockPos next = Moles.topsoil(level, at.getX() + dx, at.getZ() + dz, at.getY());
        if (next == null || chaser == null && Moles.chaserNear(level, next) != null) {
            stuck++;
            return;
        }
        stuck = 0;
        setYRot((float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F);
        setYBodyRot(getYRot());
        setPos(next.getX() + 0.5, next.getY(), next.getZ() + 0.5);
        tunnelled++;
        stir(level, next, 4);
        if (random.nextInt(3) == 0) {
            playSound(Moles.DIG.get(), 0.5F, getVoicePitch());
        }
        if (level.getBlockEntity(next.above()) instanceof MoleTrapBlockEntity trap && !trap.hasMole()) {
            trap.trap(this);
            return;
        }
        uproot(level, next);
        if (random.nextFloat() < MOLEHILL_CHANCE) {
            pushUpMolehill(level, next);
        }
    }

    /** Somewhere in its patch to tunnel to: along its run to a trap set there now and then, else anywhere in the patch. */
    @Nullable
    private BlockPos pickHeading(ServerLevel level, BlockPos at) {
        BlockPos middle = territory != null ? territory : at;
        int reach = Moles.territory();
        if (random.nextFloat() < TRAP_PULL) {
            List<BlockPos> traps = Moles.setTrapsNear(level, middle, reach);
            if (!traps.isEmpty()) {
                BlockPos trap = traps.get(random.nextInt(traps.size()));
                return new BlockPos(trap.getX(), trap.getY() - 1, trap.getZ());
            }
        }
        for (int tries = 0; tries < 8; tries++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            float distance = Mth.sqrt(random.nextFloat()) * reach;
            int x = middle.getX() + Mth.floor(Mth.cos(angle) * distance);
            int z = middle.getZ() + Mth.floor(Mth.sin(angle) * distance);
            BlockPos spot = Moles.topsoil(level, x, z, middle.getY());
            if (spot != null && Moles.chaserNear(level, spot) == null) {
                return spot;
            }
        }
        return null;
    }

    /** The rattle of a Mole Chaser at {@code chaser} drives it off: it moves its patch away out of earshot. */
    private void fleeFrom(BlockPos chaser, BlockPos at) {
        double dx = at.getX() - chaser.getX();
        double dz = at.getZ() - chaser.getZ();
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 0.5) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            dx = Mth.cos(angle);
            dz = Mth.sin(angle);
            length = 1.0;
        }
        double away = Moles.chaserRadius() + Moles.territory() * 0.5 + 2.0;
        BlockPos middle = BlockPos.containing(chaser.getX() + dx / length * away, at.getY(), chaser.getZ() + dz / length * away);
        setTerritory(middle);
        heading = middle;
        stuck = 0;
    }

    /**
     * Tunnelling under a young crop ({@code moleUprootChance}, where mobs may change blocks), it may push it out of the
     * ground: the seedling pops out and is lost to the field. Returns whether it did.
     */
    public boolean uproot(ServerLevel level, BlockPos soil) {
        BlockPos above = soil.above();
        BlockState state = level.getBlockState(above);
        if (!(state.getBlock() instanceof CropBlock crop) || crop.getAge(state) * 2 >= crop.getMaxAge()) {
            return false;
        }
        double chance = Moles.uprootChance();
        if (chance <= 0.0 || random.nextDouble() >= chance || !EventHooks.canEntityGrief(level, this)) {
            return false;
        }
        level.destroyBlock(above, true, this);
        uprooted++;
        return true;
    }

    /**
     * It pushes up a molehill over {@code soil}, if there's open air (or grass) there, no crop, none of its molehills close by,
     * and it hasn't its fill of them ({@code moleMolehills}). Returns whether it did.
     */
    public boolean pushUpMolehill(ServerLevel level, BlockPos soil) {
        int most = Moles.molehills();
        molehills.removeIf(packed -> !level.isLoaded(BlockPos.of(packed)) || !level.getBlockState(BlockPos.of(packed)).is(Moles.MOLEHILL.get()));
        if (molehills.size() >= most) {
            return false;
        }
        BlockPos spot = soil.above();
        BlockState there = level.getBlockState(spot);
        if (!there.isAir() && !(there.canBeReplaced() && !(there.getBlock() instanceof CropBlock)) || !level.getFluidState(spot).isEmpty()) {
            return false;
        }
        for (long packed : molehills) {
            if (Moles.horizontalDistanceSqr(BlockPos.of(packed), spot) < MOLEHILL_SPACING * MOLEHILL_SPACING) {
                return false;
            }
        }
        BlockState molehill = Moles.MOLEHILL.get().defaultBlockState();
        if (!molehill.canSurvive(level, spot)) {
            return false;
        }
        level.setBlockAndUpdate(spot, molehill);
        level.gameEvent(GameEvent.BLOCK_PLACE, spot, GameEvent.Context.of(this, molehill));
        level.levelEvent(2001, spot, Block.getId(level.getBlockState(soil)));
        molehills.add(spot.asLong());
        return true;
    }

    // --- Out of reach underground

    /** Underground, nothing can touch it but the void. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return isBurrowed() ? !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) : super.isInvulnerableTo(source);
    }

    /** It's meant to be in the earth: it doesn't choke there. */
    @Override
    public boolean isInWall() {
        return !isBurrowed() && super.isInWall();
    }

    @Override
    public boolean isPushable() {
        return !isBurrowed() && super.isPushable();
    }

    @Override
    public boolean isPickable() {
        return !isBurrowed() && super.isPickable();
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isBurrowed();
    }

    @Override
    public boolean canBeLeashed() {
        return !isBurrowed() && super.canBeLeashed();
    }

    @Override
    public boolean canTrample(BlockState state, BlockPos pos, float fallDistance) {
        return false;
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return isBurrowed() || super.isIgnoringBlockTriggers();
    }

    // --- Breeding and spawning: moles keep to themselves

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return null;
    }

    /** A wild mole is underground from the start; one from a spawn egg has a look about first. */
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setCoat(Coat.wild(level.getRandom()));
        surfaceTime = spawnType == MobSpawnType.NATURAL || spawnType == MobSpawnType.CHUNK_GENERATION ? 0 : 40;
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- The rest

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isBurrowed() ? null : Moles.SQUEAK.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return Moles.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Moles.DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.5F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.05F, 1.5F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", getCoat().getSerializedName());
        tag.putBoolean("Burrowed", isBurrowed());
        if (territory != null) {
            tag.put("Territory", NbtUtils.writeBlockPos(territory));
        }
        if (heading != null) {
            tag.put("Heading", NbtUtils.writeBlockPos(heading));
        }
        tag.putLongArray("Molehills", molehills.toLongArray());
        tag.putInt("SurfaceTime", surfaceTime);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(Coat.byName(tag.getString("Coat")));
        territory = NbtUtils.readBlockPos(tag, "Territory").orElse(null);
        heading = NbtUtils.readBlockPos(tag, "Heading").orElse(null);
        molehills.clear();
        for (long packed : tag.getLongArray("Molehills")) {
            molehills.add(packed);
        }
        surfaceTime = tag.getInt("SurfaceTime");
        setBurrowed(tag.getBoolean("Burrowed"));
    }
}
