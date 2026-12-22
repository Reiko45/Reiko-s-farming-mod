package io.github.reiko45.reikosfarming.nocturnal;

import io.github.reiko45.reikosfarming.bat.BatHouses;
import io.github.reiko45.reikosfarming.jungle.FruitPicking;
import io.github.reiko45.reikosfarming.jungle.FruitTableBlock;
import io.github.reiko45.reikosfarming.jungle.FruitTableBlockEntity;
import io.github.reiko45.reikosfarming.jungle.Jungles;
import io.github.reiko45.reikosfarming.savanna.Ease;
import io.github.reiko45.reikosfarming.squirrel.Squirrels;
import io.github.reiko45.reikosfarming.wildbird.WildBird;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.InteractionHand;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A fruit bat, or flying fox: a little fox in a leather cloak, as wide as a person is tall when it spreads its wings. A wild creature,
 * never tamed, that shares the birds' way of getting about ({@link WildBird}) and none of their hours.
 *
 * <ul>
 *   <li>By day it hangs upside down under a tree, wrapped in its wings, in with any others about. Somebody running underneath sends the
 *       whole lot up.</li>
 *   <li>At night it comes for fruit: off a Fruit Table within {@value #TABLE_SEARCH} blocks, or out of the hand of anybody who holds one
 *       up and keeps still. It takes it away to eat hanging up.</li>
 *   <li>It carries the seeds a long way. For each fruit it drops up to {@value #SEEDS}, one after another, anywhere within
 *       {@code fruitBatSeedRadius} blocks, and {@code fruitBatSproutChance} of the time one comes up as a sapling of that fruit's own tree
 *       ({@code reikosfarming:sprouts_into}, as for the nuts squirrels bury).</li>
 *   <li>There's {@linkplain BatHouses#BAT_GUANO Bat Guano} under where it slept, {@code fruitBatGuanoChance} of the time.</li>
 * </ul>
 */
public class FruitBatEntity extends WildBird {
    public static final List<String> KINDS = List.of("golden_crowned", "grey_headed", "spectacled");
    /** How long between its meals, in ticks (and up to half as long again). */
    public static final int MEAL_INTERVAL = 1800;
    /** Looking for a place to hang, it goes this many columns on each time, so as not to look at one side only: a prime, and more than any side. */
    private static final int HOLD_STRIDE = 97;
    /** How far under the top of a tree, or a roof, it looks. */
    private static final int HOLD_DEPTH = 20;
    /** How long it hovers over a fruit before it has it, and how long it eats for, in ticks. */
    public static final int HOVER_TIME = 20;
    public static final int EAT_TIME = 80;
    /** How many seeds there are in a fruit for it, and how long after a meal it drops each, in ticks. */
    public static final int SEEDS = 2;
    public static final int SEED_TIME = 300;
    /** How far it looks for a Fruit Table with fruit on it, and how near somebody has to be to hold one up to it. */
    public static final int TABLE_SEARCH = 32;
    public static final double HAND_SEARCH = 12.0;
    /** How close together a camp of them hangs. */
    private static final double CAMP_RANGE = 24.0;

    private static final EntityDataAccessor<Boolean> DATA_HANGING = SynchedEntityData.defineId(FruitBatEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<ItemStack> DATA_FRUIT = SynchedEntityData.defineId(FruitBatEntity.class, EntityDataSerializers.ITEM_STACK);

    private long nextMeal = NEVER;
    /** How far through the fruit it's holding it is, in ticks. */
    private int eating;
    /** The fruit whose seeds it's carrying, how many of them, and when it drops the next. */
    private ItemStack swallowed = ItemStack.EMPTY;
    private int seeds;
    private int seedIn;
    /** Which way round it goes on its rounds. */
    private boolean left;
    private int planted;
    /** Whether it has slept where it's hanging. */
    private boolean slept;
    /** Client side: how far it has turned upside down and wrapped itself up. */
    private final Ease hang = new Ease(0.12F);

    public FruitBatEntity(EntityType<? extends FruitBatEntity> type, Level level) {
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
        goalSelector.addGoal(2, new HangGoal());
        goalSelector.addGoal(3, new HandGoal());
        goalSelector.addGoal(4, new TableGoal());
        goalSelector.addGoal(5, new WheelGoal());
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_HANGING, false);
        builder.define(DATA_FRUIT, ItemStack.EMPTY);
    }

    // --- Its kind

    @Override
    public String kindName() {
        return KINDS.get(Mth.clamp(kindId(), 0, KINDS.size() - 1));
    }

    public void setKind(String name) {
        setKindId(Math.max(0, KINDS.indexOf(name)));
    }

    /** A camp is all of one kind. */
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        SpawnGroupData camp = groupData instanceof Camp ? groupData : new Camp(random.nextInt(KINDS.size()));
        setKindId(((Camp) camp).kind());
        return super.finalizeSpawn(level, difficulty, spawnType, camp);
    }

    private record Camp(int kind) implements SpawnGroupData {
    }

    // --- Hanging up

    /** It has the birds' day the other way round. */
    @Override
    public boolean isOut() {
        return level().isNight();
    }

    /** Whether it's hanging upside down. Works on the client too. */
    public boolean isHanging() {
        return entityData.get(DATA_HANGING);
    }

    private void setHanging(boolean hanging) {
        entityData.set(DATA_HANGING, hanging);
    }

    /** It lets go of where it's hanging. */
    private void letGo() {
        setHanging(false);
        setResting(false);
    }

    @Override
    protected double getDefaultGravity() {
        return isHanging() ? 0.0 : super.getDefaultGravity();
    }

    @Override
    public boolean isFlying() {
        return super.isFlying() && !isHanging();
    }

    @Override
    public boolean isPushable() {
        return !isHanging() && super.isPushable();
    }

    /** Slow, heavy beats: they're big wings. */
    @Override
    protected float wingBeat() {
        return 0.55F;
    }

    /** Whether a bat could hang under the block over {@code pos}, with nothing below it to be reached from. */
    private boolean canHangAt(BlockPos pos) {
        BlockPos up = pos.above();
        BlockState roof = level().getBlockState(up);
        return (roof.is(BlockTags.LEAVES) || roof.isFaceSturdy(level(), up, Direction.DOWN))
                && isFree(pos) && isFree(pos.below()) && isFree(pos.below(2));
    }

    private boolean isFree(BlockPos pos) {
        BlockState state = level().getBlockState(pos);
        return state.getCollisionShape(level(), pos).isEmpty() && state.getFluidState().isEmpty();
    }

    /** Where it'd be, hanging in the block at {@code pos}: with its feet to the block above. */
    private Vec3 hangingIn(BlockPos pos) {
        return new Vec3(pos.getX() + 0.5, pos.getY() + 1.0 - getBbHeight(), pos.getZ() + 0.5);
    }

    /** Whether there's still something over it to hang from. */
    private boolean hasHold() {
        BlockPos up = BlockPos.containing(getX(), getBoundingBox().maxY + 0.2, getZ());
        BlockState roof = level().getBlockState(up);
        return roof.is(BlockTags.LEAVES) || roof.isFaceSturdy(level(), up, Direction.DOWN);
    }

    /** Somewhere to hang within {@code range} blocks, in with others by choice: under a tree, else under anything. Null if there's none. */
    @Nullable
    public BlockPos findHold(int range) {
        List<FruitBatEntity> camp = level().getEntitiesOfClass(FruitBatEntity.class, getBoundingBox().inflate(CAMP_RANGE), bat -> bat != this && bat.isHanging());
        BlockPos middle = !camp.isEmpty() ? camp.get(random.nextInt(camp.size())).blockPosition() : blockPosition();
        int reach = camp.isEmpty() ? range : 4;
        // Every column with leaves on top of it is a tree to look under, beginning anywhere; failing that, any roof will do.
        int side = reach * 2 + 1;
        int columns = side * side;
        int start = random.nextInt(columns);
        BlockPos best = null;
        int looked = 0;
        for (int i = 0; i < columns && looked < 40; i++) {
            int column = (start + i * HOLD_STRIDE) % columns;
            int x = middle.getX() + column % side - reach;
            int z = middle.getZ() + column / side - reach;
            if (level().hasChunkAt(x, z) && level().getBlockState(new BlockPos(x, level().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1, z)).is(BlockTags.LEAVES)) {
                best = nearer(middle, best, holdIn(middle, x, z));
                looked++;
            }
        }
        for (int tries = 0; tries < 40 && best == null; tries++) {
            int x = middle.getX() + random.nextInt(side) - reach;
            int z = middle.getZ() + random.nextInt(side) - reach;
            if (level().hasChunkAt(x, z)) {
                best = holdIn(middle, x, z);
            }
        }
        return best;
    }

    /** The best place to hang in the column at {@code x}, {@code z}: the nearest to {@code middle}, and under leaves by choice. Null if there's none. */
    @Nullable
    private BlockPos holdIn(BlockPos middle, int x, int z) {
        BlockPos best = null;
        int top = level().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 2;
        for (int y = top; y >= top - HOLD_DEPTH; y--) {
            BlockPos pos = new BlockPos(x, y, z);
            if (canHangAt(pos) && level().getEntitiesOfClass(FruitBatEntity.class, new AABB(pos), bat -> bat != this).isEmpty()) {
                best = nearer(middle, best, pos);
            }
        }
        return best;
    }

    @Nullable
    private BlockPos nearer(BlockPos middle, @Nullable BlockPos one, @Nullable BlockPos other) {
        if (one == null || other == null) {
            return one == null ? other : one;
        }
        return holdScore(middle, other) < holdScore(middle, one) ? other : one;
    }

    private double holdScore(BlockPos middle, BlockPos hold) {
        return hold.distSqr(middle) + (level().getBlockState(hold.above()).is(BlockTags.LEAVES) ? 0.0 : 200.0);
    }

    // --- Fruit

    @Override
    protected int homeRadius() {
        return 32;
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
        return getFruit().isEmpty() && (nextMeal == NEVER || level().getGameTime() >= nextMeal);
    }

    /** The fruit it's carrying off or eating, or nothing. Works on the client too. */
    public ItemStack getFruit() {
        return entityData.get(DATA_FRUIT);
    }

    /** It has {@code fruit} now, and is off to eat it. */
    public void take(ItemStack fruit) {
        entityData.set(DATA_FRUIT, fruit.copyWithCount(1));
        eating = 0;
        playSound(Nocturnals.FRUIT_BAT_CHATTER.get(), 0.7F, getVoicePitch());
    }

    /** It has eaten the fruit it was holding, and is carrying the seeds now. */
    public void finishFruit() {
        ItemStack fruit = getFruit();
        if (fruit.isEmpty()) {
            return;
        }
        entityData.set(DATA_FRUIT, ItemStack.EMPTY);
        eating = 0;
        heal(FruitPicking.heals(fruit));
        nextMeal = level().getGameTime() + MEAL_INTERVAL + random.nextInt(MEAL_INTERVAL / 2);
        swallowed = fruit;
        seeds = SEEDS;
        seedIn = SEED_TIME;
    }

    /** How many saplings have come up from the seeds it dropped. */
    public int planted() {
        return planted;
    }

    /**
     * It drops a seed of the fruit it had: with a tree that grows from it, soft open ground within {@code fruitBatSeedRadius} blocks,
     * nothing growing there yet, and {@code chance}, its sapling comes up. Returns where, or null.
     */
    @Nullable
    public BlockPos dropSeed(ServerLevel level, double chance) {
        Block sapling = Squirrels.sproutOf(swallowed);
        if (--seeds <= 0) {
            swallowed = ItemStack.EMPTY;
        }
        int radius = Nocturnals.fruitBatSeedRadius();
        if (sapling == null || radius <= 0 || random.nextDouble() >= chance) {
            return null;
        }
        BlockPos spot = Squirrels.plantNear(level, blockPosition(), sapling, radius, random);
        if (spot != null) {
            planted++;
        }
        return spot;
    }

    // --- Each tick

    /** How far it has turned upside down and wrapped itself up, 0 to 1. Client side. */
    public float getHang(float partialTick) {
        return hang.at(partialTick);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level)) {
            hang.tick(isHanging());
            return;
        }
        if (isHanging()) {
            if (isScared() || !hasHold()) {
                letGo();
            } else {
                setDeltaMovement(Vec3.ZERO);
                if (!getFruit().isEmpty()) {
                    eat(level);
                }
            }
        }
        if (seeds > 0 && --seedIn <= 0) {
            dropSeed(level, Nocturnals.fruitBatSproutChance());
            seedIn = SEED_TIME;
        }
        if (slept && isOut()) {
            wake(level); // its goal may have woken it already
        }
        if ((tickCount + getId()) % 10 == 0 && !isScared()) {
            level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5.0), other -> other.isAlive()
                            && (other.getType().is(Jungles.THREATS) || other instanceof Player player && !player.isSpectator() && player.isSprinting()))
                    .stream().findFirst().ifPresent(threat -> scareCamp(threat.position()));
        }
    }

    private void eat(ServerLevel level) {
        eating++;
        if (eating % 10 == 0) {
            playSound(SoundEvents.GENERIC_EAT, 0.35F, 1.5F);
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, getFruit()), getX(), getY() + 0.3, getZ(), 3, 0.08, 0.05, 0.08, 0.02);
        }
        if (eating >= EAT_TIME) {
            finishFruit();
        }
    }

    /** One goes up, and they all go up. */
    public void scareCamp(Vec3 from) {
        for (FruitBatEntity bat : level().getEntitiesOfClass(FruitBatEntity.class, getBoundingBox().inflate(8.0), LivingEntity::isAlive)) {
            if (!bat.isScared()) {
                bat.scare(from, 160);
                bat.letGo();
            }
        }
        playSound(Nocturnals.FRUIT_BAT_CHATTER.get(), 1.0F, getVoicePitch());
    }

    /** It's dark: time to be up. What's under it is good for the garden. */
    private void wake(ServerLevel level) {
        setResting(false);
        slept = false;
        if (random.nextDouble() < Nocturnals.fruitBatGuanoChance()) {
            spawnAtLocation(new ItemStack(BatHouses.BAT_GUANO.get()));
        }
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isResting() ? null : Nocturnals.FRUIT_BAT_CHATTER.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 220;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Nocturnals.FRUIT_BAT_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Nocturnals.FRUIT_BAT_DEATH.get();
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", kindName());
        tag.putBoolean("Hanging", isHanging());
        tag.putBoolean("Slept", slept);
        if (nextMeal != NEVER) {
            tag.putLong("NextMeal", nextMeal);
        }
        if (!getFruit().isEmpty()) {
            tag.put("Fruit", getFruit().save(registryAccess()));
        }
        if (seeds > 0 && !swallowed.isEmpty()) {
            tag.put("Swallowed", swallowed.save(registryAccess()));
            tag.putInt("Seeds", seeds);
            tag.putInt("SeedIn", seedIn);
        }
        tag.putInt("Planted", planted);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(tag.getString("Kind"));
        setHanging(tag.getBoolean("Hanging"));
        slept = tag.getBoolean("Slept");
        setResting(isHanging() && slept);
        nextMeal = tag.contains("NextMeal") ? tag.getLong("NextMeal") : NEVER;
        entityData.set(DATA_FRUIT, ItemStack.parseOptional(registryAccess(), tag.getCompound("Fruit")));
        swallowed = ItemStack.parseOptional(registryAccess(), tag.getCompound("Swallowed"));
        seeds = tag.getInt("Seeds");
        seedIn = tag.getInt("SeedIn");
        planted = tag.getInt("Planted");
    }

    // --- Goals

    /** By day to sleep, and at night with a fruit to eat, it flies up under a tree and hangs. */
    private final class HangGoal extends Goal {
        @Nullable
        private BlockPos hold;
        private int ticks;
        private int nextLook;

        HangGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean wantsTo() {
            return !isScared() && (!isOut() || !getFruit().isEmpty());
        }

        @Override
        public boolean canUse() {
            return wantsTo();
        }

        @Override
        public boolean canContinueToUse() {
            return wantsTo();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            nextLook = 0;
            hold = null;
        }

        @Override
        public void tick() {
            if (isHanging()) {
                if (!isOut() && getFruit().isEmpty() && !isResting() && ++ticks > 60) {
                    setResting(true);
                    slept = true;
                }
                return;
            }
            if (hold == null) {
                if (--nextLook <= 0) {
                    nextLook = 40;
                    ticks = 0;
                    hold = findHold(14);
                }
                if (hold == null) {
                    // Nowhere to hang: it has its fruit on the wing, and goes round and round.
                    if (!getFruit().isEmpty() && level() instanceof ServerLevel level) {
                        eat(level);
                    }
                    wheel();
                }
                return;
            }
            ticks++;
            if (!canHangAt(hold) || ticks > 200) {
                hold = null;
            } else if (hangUpIn(hold)) {
                hold = null;
                ticks = 0;
            }
        }

        @Override
        public void stop() {
            hold = null;
            letGo();
        }
    }

    /** One tick of the way to hanging at {@code hold}: up to it from underneath, round what's in the way. Returns whether it's hung up. */
    private boolean hangUpIn(BlockPos hold) {
        Vec3 there = hangingIn(hold);
        if (position().distanceToSqr(there) < 0.3 * 0.3) {
            settleAt(there);
            setHanging(true);
            return true;
        }
        Vec3 under = there.add(0.0, -1.2, 0.0);
        if (there.subtract(position()).horizontalDistance() < 1.0 && getY() < there.y + 0.1) {
            steer(there, 0.3, 0.3);
        } else if (hasClearFlight(under)) {
            steer(under, 0.3, 0.3);
        } else if (getNavigation().isDone() || tickCount % 20 == 0) {
            flyTo(under, 1.2);
        }
        return false;
    }

    /** Whether there's nothing between it and {@code to}, for its feet or its head. */
    private boolean hasClearFlight(Vec3 to) {
        for (double up : new double[] {0.05, getBbHeight() - 0.05}) {
            if (level().clip(new ClipContext(position().add(0.0, up, 0.0), to.add(0.0, up, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this))
                    .getType() != HitResult.Type.MISS) {
                return false;
            }
        }
        return true;
    }

    /** One tick of its rounds, over the trees about the middle of where it lives. */
    private void wheel() {
        BlockPos middle = centre();
        double angle = Mth.atan2(getZ() - middle.getZ() - 0.5, getX() - middle.getX() - 0.5) + (left ? 0.3 : -0.3);
        double x = middle.getX() + 0.5 + Math.cos(angle) * 8.0;
        double z = middle.getZ() + 0.5 + Math.sin(angle) * 8.0;
        int ground = level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
        double y = Math.min(ground, getY() + 12.0) + 3.5 + Mth.sin(tickCount * 0.05F) * 1.2;
        hover(new Vec3(x, y, z), 0.26);
    }

    /** It flies on toward {@code to} without coming down. */
    private void hover(Vec3 to, double speed) {
        steer(to, speed, 0.2);
    }

    /** Somebody's holding up a fruit, and keeping still. */
    private final class HandGoal extends Goal {
        @Nullable
        private Player person;
        private int ticks;
        private int hovered;
        private int nextLook;

        HandGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean isOffering(Player player) {
            return player.isAlive() && !player.isSpectator() && !player.isSprinting() && player.isHolding(FruitPicking::isFruit);
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !isOut() || isScared() || !isHungry()) {
                return false;
            }
            nextLook = reducedTickDelay(20);
            person = level().players().stream().filter(player -> distanceToSqr(player) < HAND_SEARCH * HAND_SEARCH && isOffering(player))
                    .min(Comparator.comparingDouble(FruitBatEntity.this::distanceToSqr)).orElse(null);
            return person != null;
        }

        @Override
        public boolean canContinueToUse() {
            return person != null && isOut() && !isScared() && isHungry() && isOffering(person) && ticks < 300 && distanceToSqr(person) < 24.0 * 24.0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            hovered = 0;
        }

        @Override
        public void tick() {
            if (person == null) {
                return;
            }
            ticks++;
            Vec3 hand = person.getEyePosition().add(Vec3.directionFromRotation(0.0F, person.getYRot()).scale(0.9)).add(0.0, 0.1, 0.0);
            hover(hand, 0.28);
            getLookControl().setLookAt(person, 30.0F, 30.0F);
            if (position().distanceToSqr(hand) > 0.8 * 0.8) {
                hovered = 0;
                return;
            }
            if (++hovered >= HOVER_TIME) {
                for (InteractionHand side : InteractionHand.values()) {
                    ItemStack stack = person.getItemInHand(side);
                    if (FruitPicking.isFruit(stack)) {
                        take(stack);
                        stack.consume(1, person);
                        break;
                    }
                }
                person = null;
            }
        }

        @Override
        public void stop() {
            person = null;
            if (getFruit().isEmpty()) {
                nextLook = reducedTickDelay(100);
            }
        }
    }

    /** Hungry, it hovers over its Fruit Table, has a fruit off it, and is gone. */
    private final class TableGoal extends Goal {
        private int ticks;
        private int hovered;

        TableGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            FruitTableBlockEntity table = table();
            return isOut() && !isScared() && isHungry() && table != null && table.has(FruitPicking::isFruit);
        }

        @Override
        public boolean canContinueToUse() {
            return isOut() && !isScared() && isHungry() && table() != null && ticks < 400;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            hovered = 0;
        }

        @Override
        public void tick() {
            ticks++;
            FruitTableBlockEntity table = table();
            if (table == null || !isHungry()) {
                return;
            }
            Vec3 over = Vec3.atBottomCenterOf(table.getBlockPos()).add((getId() & 1) == 0 ? 0.3 : -0.3, FruitTableBlock.TOP + 0.35, 0.0);
            Vec3 off = over.subtract(position());
            double across = off.horizontalDistance();
            hover(across > 2.0 ? over.add(0.0, Math.min(2.5, across * 0.3), 0.0) : over, 0.3);
            if (off.lengthSqr() > 0.6 * 0.6) {
                hovered = 0;
                return;
            }
            if (++hovered >= HOVER_TIME) {
                ItemStack fruit = table.take(FruitPicking::isFruit);
                if (!fruit.isEmpty()) {
                    take(fruit);
                } else {
                    ticks = 400;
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

    /** Otherwise it's on the wing, round and round over the trees, and now and then hangs up for a rest. Put to flight by day, too. */
    private final class WheelGoal extends Goal {
        private int ticks;
        private int length;
        @Nullable
        private BlockPos hold;

        WheelGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return isOut() || isScared();
        }

        @Override
        public boolean canContinueToUse() {
            return (isOut() || isScared()) && ticks < length;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            length = 300 + random.nextInt(300);
            left = random.nextBoolean();
            hold = null;
            if (!isScared() && (isHanging() || random.nextInt(3) == 0)) {
                hold = isHanging() ? blockPosition() : findHold(14);
            }
        }

        @Override
        public void tick() {
            ticks++;
            if (isScared()) {
                hold = null;
            }
            if (hold != null) {
                if (isHanging()) {
                    return;
                }
                if (!canHangAt(hold) || ticks > 200) {
                    hold = null;
                } else {
                    hangUpIn(hold);
                }
                return;
            }
            wheel();
        }

        @Override
        public void stop() {
            letGo();
        }
    }
}
