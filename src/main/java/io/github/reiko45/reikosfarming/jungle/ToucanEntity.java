package io.github.reiko45.reikosfarming.jungle;

import io.github.reiko45.reikosfarming.squirrel.Squirrels;
import io.github.reiko45.reikosfarming.wildbird.WildBird;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * A toucan: a black bird with a bib and an enormous, bright bill. See {@link Jungles}. A wild bird, never tamed, that keeps to the
 * trees round a Fruit Table with fruit on it.
 *
 * <ul>
 *   <li>It picks a fruit up in the tip of its bill, tosses it back over its shoulder and swallows it whole.</li>
 *   <li>What goes in comes out again: a while later it drops the seed somewhere within {@value #SEED_RADIUS} blocks of the table, and
 *       {@code toucanSproutChance} of the time a sapling of that fruit's own tree comes up there ({@code reikosfarming:sprouts_into},
 *       as for the nuts squirrels bury).</li>
 * </ul>
 */
public class ToucanEntity extends WildBird {
    /** How long between its meals, in ticks (and up to half as long again). */
    public static final int MEAL_INTERVAL = 2400;
    /** How long a toss of its bill takes, in ticks. */
    public static final int TOSS_TIME = 24;
    /** How long after a meal it drops the seed, in ticks. */
    public static final int SEED_TIME = 400;
    /** How far from where it sits it drops one. */
    public static final int SEED_RADIUS = 8;
    /** How far it looks for a Fruit Table with fruit on it. */
    public static final int TABLE_SEARCH = 32;
    private static final byte TOSS_EVENT = 123;

    private static final EntityDataAccessor<ItemStack> DATA_BILL = SynchedEntityData.defineId(ToucanEntity.class, EntityDataSerializers.ITEM_STACK);

    /** A kind of toucan. */
    public enum Kind {
        /** The toco toucan: a white bib and an orange bill with a black tip. */
        TOCO("toco"),
        /** The keel-billed toucan: a yellow bib and a bill in every colour of the rainbow. */
        KEEL_BILLED("keel_billed");

        private static final Kind[] VALUES = values();
        private final String name;

        Kind(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        static Kind byId(int id) {
            return VALUES[Mth.clamp(id, 0, VALUES.length - 1)];
        }

        static Kind byName(String name) {
            return KEEL_BILLED.name.equals(name) ? KEEL_BILLED : TOCO;
        }
    }

    private long nextMeal = NEVER;
    /** The fruit it swallowed last, whose seed it's still carrying, and when it drops it. */
    private ItemStack swallowed = ItemStack.EMPTY;
    private int seedIn;
    /** How many saplings it has planted. */
    private int planted;
    /** Ticks left of tossing a fruit back, for drawing and for timing. */
    private int tossTicks;

    public ToucanEntity(EntityType<? extends ToucanEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8.0)
                .add(Attributes.FLYING_SPEED, 0.5)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new ScatterGoal());
        goalSelector.addGoal(2, new RoostGoal());
        goalSelector.addGoal(3, new MealGoal());
        goalSelector.addGoal(4, new PerchGoal());
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8.0F));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BILL, ItemStack.EMPTY);
    }

    public Kind getKind() {
        return Kind.byId(kindId());
    }

    public void setKind(Kind kind) {
        setKindId(kind.ordinal());
    }

    @Override
    public String kindName() {
        return getKind().getSerializedName();
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setKind(Kind.VALUES[level.getRandom().nextInt(Kind.VALUES.length)]);
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Its Fruit Table

    @Override
    protected int homeRadius() {
        return 20;
    }

    /** Its Fruit Table, if it's still there. */
    @Nullable
    public FruitTableBlockEntity table() {
        BlockPos home = getHome();
        return home != null && level().isLoaded(home) && level().getBlockEntity(home) instanceof FruitTableBlockEntity table ? table : null;
    }

    @Override
    protected boolean checkHome(ServerLevel level) {
        FruitTableBlockEntity table = table();
        if (getHome() != null && level.isLoaded(getHome()) && table == null) {
            setHome(null);
        }
        if ((table == null || !table.has(FruitPicking::isFruit)) && tickCount % 100 == 0) {
            Jungles.tablesNear(level, blockPosition(), TABLE_SEARCH).stream().filter(found -> found.has(FruitPicking::isFruit)).findFirst()
                    .ifPresent(found -> setHome(found.getBlockPos()));
            table = table();
        }
        return table != null && table.has(FruitPicking::isFruit);
    }

    @Override
    public void leaveHome() {
    }

    public boolean isHungry() {
        return nextMeal == NEVER || level().getGameTime() >= nextMeal;
    }

    // --- Tossing back a fruit

    /** The fruit in the tip of its bill, or nothing. Works on the client too. */
    public ItemStack getInBill() {
        return entityData.get(DATA_BILL);
    }

    /** It picks {@code fruit} up, and tosses it back. */
    public void toss(ItemStack fruit) {
        entityData.set(DATA_BILL, fruit.copyWithCount(1));
        tossTicks = TOSS_TIME;
        level().broadcastEntityEvent(this, TOSS_EVENT);
    }

    /** How far through the toss it is, from 0 to 1; 0 when it isn't tossing anything. */
    public float tossAmount(float partialTick) {
        return tossTicks <= 0 ? 0.0F : Mth.clamp(1.0F - (tossTicks - partialTick) / TOSS_TIME, 0.0F, 1.0F);
    }

    /** Down it goes: it won't be hungry for a while, and it's carrying the seed now. */
    private void swallow() {
        ItemStack fruit = getInBill();
        entityData.set(DATA_BILL, ItemStack.EMPTY);
        if (fruit.isEmpty()) {
            return;
        }
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, fruit), getX(), getEyeY(), getZ(), 4, 0.08, 0.05, 0.08, 0.02);
        }
        playSound(SoundEvents.GENERIC_EAT, 0.4F, 1.5F);
        heal(FruitPicking.heals(fruit));
        nextMeal = level().getGameTime() + MEAL_INTERVAL + random.nextInt(MEAL_INTERVAL / 2);
        swallowed = fruit;
        seedIn = SEED_TIME;
    }

    /** How many saplings have come up from the seeds it dropped. */
    public int planted() {
        return planted;
    }

    /**
     * It drops the seed of the fruit it had: with a tree that grows from it, soft open ground within {@value #SEED_RADIUS} blocks,
     * nothing growing there yet, and {@code toucanSproutChance}, its sapling comes up. Returns where, or null.
     */
    @Nullable
    public BlockPos plantSeed(ServerLevel level, double chance) {
        Block sapling = Squirrels.sproutOf(swallowed);
        swallowed = ItemStack.EMPTY;
        if (sapling == null || random.nextDouble() >= chance) {
            return null;
        }
        BlockState plant = sapling.defaultBlockState();
        for (int tries = 0; tries < 16; tries++) {
            int x = blockPosition().getX() + random.nextInt(SEED_RADIUS * 2 + 1) - SEED_RADIUS;
            int z = blockPosition().getZ() + random.nextInt(SEED_RADIUS * 2 + 1) - SEED_RADIUS;
            BlockPos spot = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (Math.abs(spot.getY() - getY()) > 16 || !level.getBlockState(spot.below()).is(Squirrels.CACHE_GROUND)
                    || !level.getBlockState(spot).canBeReplaced() || !level.getFluidState(spot).isEmpty() || !plant.canSurvive(level, spot)
                    || isCrowded(level, spot)) {
                continue;
            }
            level.setBlock(spot, plant, Block.UPDATE_ALL);
            planted++;
            return spot;
        }
        return null;
    }

    /** Whether there's a sapling, a trunk or the like within two blocks of {@code spot}: no room for another tree. */
    private static boolean isCrowded(ServerLevel level, BlockPos spot) {
        for (BlockPos pos : BlockPos.betweenClosed(spot.offset(-2, 0, -2), spot.offset(2, 1, 2))) {
            BlockState state = level.getBlockState(pos);
            if (state.is(BlockTags.SAPLINGS) || state.is(BlockTags.LOGS) || state.hasBlockEntity()) {
                return true;
            }
        }
        return false;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (tossTicks > 0 && --tossTicks == 0 && !level().isClientSide()) {
            swallow();
        }
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (seedIn > 0 && --seedIn == 0) {
            plantSeed(level, Jungles.toucanSproutChance());
        }
        if (isResting() && isOut()) {
            setResting(false);
        }
        if ((tickCount + getId()) % 10 == 0 && !isScared()) {
            LivingEntity threat = level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5.0),
                    entity -> entity.isAlive() && (entity.getType().is(Jungles.THREATS) || entity instanceof Player player
                            && !player.isSpectator() && player.isSprinting())).stream().findFirst().orElse(null);
            if (threat != null) {
                scare(threat.position(), 100);
            }
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == TOSS_EVENT) {
            tossTicks = TOSS_TIME;
        } else {
            super.handleEntityEvent(id);
        }
    }

    // --- Sounds

    /** A croak like a big frog's. */
    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isOut() && !isResting() && getInBill().isEmpty() ? Jungles.TOUCAN_CROAK.get() : null;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Jungles.TOUCAN_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Jungles.TOUCAN_DEATH.get();
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", kindName());
        if (nextMeal != NEVER) {
            tag.putLong("NextMeal", nextMeal);
        }
        if (!swallowed.isEmpty()) {
            tag.put("Swallowed", swallowed.save(registryAccess()));
            tag.putInt("SeedIn", seedIn);
        }
        tag.putInt("Planted", planted);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(Kind.byName(tag.getString("Kind")));
        nextMeal = tag.contains("NextMeal") ? tag.getLong("NextMeal") : NEVER;
        swallowed = ItemStack.parseOptional(registryAccess(), tag.getCompound("Swallowed"));
        seedIn = tag.getInt("SeedIn");
        planted = tag.getInt("Planted");
    }

    // --- Goals

    /** Hungry, it flies down to its Fruit Table, picks out a fruit and tosses it back. */
    private final class MealGoal extends Goal {
        private int ticks;

        MealGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            FruitTableBlockEntity table = table();
            return isOut() && !isScared() && isHungry() && getInBill().isEmpty() && table != null && table.has(FruitPicking::isFruit);
        }

        @Override
        public boolean canContinueToUse() {
            return !isScared() && table() != null && ticks < 400 && (isHungry() || !getInBill().isEmpty());
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public void tick() {
            ticks++;
            FruitTableBlockEntity table = table();
            if (table == null) {
                return;
            }
            BlockPos pos = table.getBlockPos();
            // One end of the table or the other, so two toucans can feed.
            Vec3 seat = Vec3.atBottomCenterOf(pos).add((getId() & 1) == 0 ? 0.3 : -0.3, FruitTableBlock.TOP, 0.0);
            double off = position().distanceToSqr(seat);
            if (off > 0.25 * 0.25 && getInBill().isEmpty()) {
                // Down on it from above, never up through its legs.
                boolean above = getY() >= seat.y - 0.05 || Mth.square(seat.x - getX()) + Mth.square(seat.z - getZ()) > 4.0;
                steer(above ? seat : seat.add(position().subtract(seat).multiply(0.5, 0.0, 0.5)).add(0.0, 1.0, 0.0), 0.32, 0.3);
                return;
            }
            settleAt(seat);
            getLookControl().setLookAt(Vec3.atCenterOf(pos).add(0.0, 0.3, 0.0));
            if (getInBill().isEmpty() && isHungry()) {
                peck();
                ItemStack fruit = table.take(FruitPicking::isFruit);
                if (!fruit.isEmpty()) {
                    toss(fruit);
                }
            }
        }

        @Override
        public void stop() {
            if (ticks >= 400) {
                nextMeal = level().getGameTime() + 600; // something's in the way: it'll try again later
            }
        }
    }

    /** Between meals it flits from branch to branch round the table, and sits. */
    private final class PerchGoal extends Goal {
        @Nullable
        private Vec3 perch;
        private int ticks;
        private int nextMove;

        PerchGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!isOut() || isScared() || !getInBill().isEmpty() || --nextMove > 0) {
                return false;
            }
            perch = perchSpot(2, 14);
            if (perch == null) {
                perch = groundSpot(2, 10);
            }
            nextMove = reducedTickDelay(perch == null ? 40 : 200 + random.nextInt(300));
            return perch != null;
        }

        @Override
        public boolean canContinueToUse() {
            return perch != null && isOut() && !isScared() && ticks < 200;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public void tick() {
            ticks++;
            if (perch != null && flyOnto(perch)) {
                perch = null;
            }
        }
    }

    /** Swoops over to {@code perch} and settles on it, over the top of what's between. Returns whether it's there. */
    private boolean flyOnto(Vec3 perch) {
        if (position().distanceToSqr(perch) < 0.2 * 0.2) {
            settleAt(perch);
            return true;
        }
        double across = Math.sqrt(Mth.square(perch.x - getX()) + Mth.square(perch.z - getZ()));
        steer(across > 2.0 ? perch.add(0.0, Math.min(1.5, across * 0.25), 0.0) : perch.add(0.0, across * 0.5, 0.0), 0.34, 0.25);
        return false;
    }

    /** At night it tucks its bill along its back on a branch, and sleeps. */
    private final class RoostGoal extends Goal {
        @Nullable
        private Vec3 perch;
        private int ticks;

        RoostGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !isOut() && !isScared();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            perch = perchSpot(0, 12);
        }

        @Override
        public void tick() {
            ticks++;
            if (perch != null && ticks < 300) {
                if (flyOnto(perch)) {
                    perch = null;
                }
            } else if (onGround() && !isResting()) {
                setResting(true);
            }
        }

        @Override
        public void stop() {
            setResting(false);
        }
    }
}
