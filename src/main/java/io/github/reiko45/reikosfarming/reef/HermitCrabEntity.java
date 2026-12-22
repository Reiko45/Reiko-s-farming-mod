package io.github.reiko45.reikosfarming.reef;

import io.github.reiko45.reikosfarming.arctic.ArcticLife;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/**
 * A hermit crab: half of it is a crab, and the other half, which is soft, it keeps in a snail's old shell (see {@link ReefLife}).
 *
 * <ul>
 *   <li>It grows ({@link #getSize}), and its {@link Shell} doesn't. If there's a better fit lying about, it tries it on and leaves its old
 *       one behind ({@link ShellGoal}), and the next crab along has that. You can hand it one too. It'll wear a flower pot.</li>
 *   <li>It clears up: any food that's been dropped, it eats ({@link EatGoal}).</li>
 *   <li>It turns up shells in the sand ({@link DigGoal}).</li>
 *   <li>Walk up to it and it's gone, into its shell, where next to nothing can hurt it ({@link #isHiding}).</li>
 * </ul>
 */
public class HermitCrabEntity extends Animal {
    private static final EntityDataAccessor<Byte> DATA_SHELL = SynchedEntityData.defineId(HermitCrabEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_HIDING = SynchedEntityData.defineId(HermitCrabEntity.class, EntityDataSerializers.BOOLEAN);

    /** How big it is, from just out of the sea to as big as they get, and how many meals it takes to grow a size. */
    public static final int SMALLEST = 1;
    public static final int BIGGEST = 4;
    public static final int MEALS_TO_GROW = 4;
    /** How far it smells food and sees shells, in blocks, and how long it waits after a meal, in ticks. */
    public static final double NOSE = 7.0;
    public static final int MEAL_REST = 200;
    /** How near someone comes before it hides, in blocks, and how long it stays in after they've gone, in ticks. */
    public static final double SHY = 2.5;
    public static final int HIDE_TIME = 60;
    /** What gets through to it in its shell. */
    public static final float THROUGH = 0.15F;
    /** How long it digs, and how long till it digs again, in ticks. */
    public static final int DIG_TIME = 60;
    public static final int DIG_REST = 6000;

    /** What it lives in, and the size of crab it fits best. */
    public enum Shell implements StringRepresentable {
        /** A striped top shell. */
        TURBAN(1, () -> ReefLife.TURBAN_SHELL.get()),
        /** A tall spiral. */
        WHELK(2, () -> ReefLife.WHELK_SHELL.get()),
        /** Round and smooth, with an eye. */
        MOON(3, () -> ReefLife.MOON_SHELL.get()),
        /** The big pink one. */
        CONCH(4, () -> ReefLife.CONCH.get()),
        /** Striped, and far too good for a crab. */
        NAUTILUS(4, () -> Items.NAUTILUS_SHELL),
        /** It was lying about. */
        FLOWER_POT(3, () -> Items.FLOWER_POT);

        private final int fit;
        private final Supplier<Item> item;

        Shell(int fit, Supplier<Item> item) {
            this.fit = fit;
            this.item = item;
        }

        public int fit() {
            return fit;
        }

        public Item item() {
            return item.get();
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        @Nullable
        public static Shell of(ItemStack stack) {
            for (Shell shell : values()) {
                if (stack.is(shell.item())) {
                    return shell;
                }
            }
            return null;
        }

        public static Shell byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : TURBAN;
        }

        public static Shell byName(String name) {
            for (Shell shell : values()) {
                if (shell.getSerializedName().equals(name)) {
                    return shell;
                }
            }
            return TURBAN;
        }
    }

    private int size = SMALLEST;
    private int meals;
    private int hideTicks;
    private int mealRest;
    private int digRest = 1200;
    private boolean trusting;
    /** Not saved. */
    private int moves;

    /** Client side: how far it's in its shell. */
    private float hidden;
    private float oldHidden;

    public HermitCrabEntity(EntityType<? extends HermitCrabEntity> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.13)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0)
                .add(Attributes.FOLLOW_RANGE, 12.0);
    }

    /** On the beach, with the water close by. */
    public static boolean checkHermitCrabSpawnRules(EntityType<HermitCrabEntity> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return pos.getY() <= level.getSeaLevel() + 4 && Shores.isOpen(level, pos) && level.getBlockState(pos.below()).is(ReefLife.STINGRAY_DIGS)
                && Shores.waterNear(level, pos, 8, 1) != null;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new HideGoal());
        goalSelector.addGoal(1, new BreedGoal(this, 1.0));
        goalSelector.addGoal(2, new ShellGoal());
        goalSelector.addGoal(3, new EatGoal());
        goalSelector.addGoal(4, new TemptGoal(this, 1.0, this::isFood, false));
        goalSelector.addGoal(5, new DigGoal());
        goalSelector.addGoal(6, new RandomStrollGoal(this, 0.8, 90, false));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SHELL, (byte) 0);
        builder.define(DATA_HIDING, false);
    }

    // --- What it is

    public Shell getShell() {
        return Shell.byId(entityData.get(DATA_SHELL));
    }

    public void setShell(Shell shell) {
        entityData.set(DATA_SHELL, (byte) shell.ordinal());
    }

    /** How big it is, from {@value #SMALLEST} to {@value #BIGGEST}. */
    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = Math.max(SMALLEST, Math.min(BIGGEST, size));
        var scale = getAttribute(Attributes.SCALE);
        if (scale != null) {
            scale.setBaseValue(0.6 + 0.2 * (this.size - 1));
        }
    }

    public boolean isTrusting() {
        return trusting;
    }

    public void setTrusting(boolean trusting) {
        this.trusting = trusting;
    }

    /** Whether it's in its shell with the door shut. */
    public boolean isHiding() {
        return entityData.get(DATA_HIDING);
    }

    public void hide(int ticks) {
        hideTicks = Math.max(hideTicks, ticks);
        if (!isHiding()) {
            entityData.set(DATA_HIDING, true);
            getNavigation().stop();
            playSound(ReefLife.SHELL_CLACK.get(), 0.5F, 1.2F);
        }
    }

    /** How far it's in its shell, from 0 to 1. Client side. */
    public float getHidden(float partialTick) {
        return net.minecraft.util.Mth.lerp(partialTick, oldHidden, hidden);
    }

    /** How often it has changed shells. */
    public int moves() {
        return moves;
    }

    /** It digs as soon as it's on sand. */
    public void setCurious() {
        digRest = 0;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public void travel(Vec3 travelVector) {
        super.travel(travelVector);
        // It walks along the bottom.
        if (isInWater() && !onGround() && !jumping && getDeltaMovement().y < 0.1) {
            setDeltaMovement(getDeltaMovement().add(0.0, -0.014, 0.0));
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            oldHidden = hidden;
            hidden = net.minecraft.util.Mth.approach(hidden, isHiding() ? 1.0F : 0.0F, 0.2F);
            return;
        }
        if (mealRest > 0) {
            mealRest--;
        }
        if (digRest > 0) {
            digRest--;
        }
        if ((tickCount + getId()) % 5 == 0 && isAlarmed()) {
            hide(HIDE_TIME);
        } else if (hideTicks > 0 && --hideTicks == 0) {
            entityData.set(DATA_HIDING, false);
        }
    }

    /** Whether someone's too close who isn't creeping, or hasn't something for it. */
    private boolean isAlarmed() {
        if (trusting || isInLove()) {
            return false;
        }
        for (Player player : level().players()) {
            if (player.isAlive() && !player.isCreative() && !player.isSpectator() && !player.isShiftKeyDown() && player.distanceToSqr(this) < SHY * SHY
                    && !wants(player.getMainHandItem()) && !wants(player.getOffhandItem())) {
                return true;
            }
        }
        return false;
    }

    private boolean wants(ItemStack stack) {
        return isFood(stack) || isBetter(Shell.of(stack));
    }

    /** In its shell, next to nothing gets through. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean shelled = isHiding() && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_ARMOR);
        if (shelled && !level().isClientSide()) {
            playSound(ReefLife.SHELL_CLACK.get(), 0.7F, 0.8F);
        }
        boolean hurt = super.hurt(source, shelled ? amount * THROUGH : amount);
        if (hurt && isAlive() && !level().isClientSide()) {
            trusting = trusting && !(source.getEntity() instanceof Player);
            hide(HIDE_TIME * 3);
        }
        return hurt;
    }

    // --- Shells

    /** Whether {@code shell} would fit it better than the one it's in. */
    public boolean isBetter(@Nullable Shell shell) {
        return shell != null && shell != getShell() && Math.abs(size - shell.fit()) < Math.abs(size - getShell().fit());
    }

    /** Out of one, and into the other. Returns the old one. */
    public ItemStack moveInto(Shell shell) {
        ItemStack old = new ItemStack(getShell().item());
        setShell(shell);
        moves++;
        playSound(ReefLife.SHELL_CLACK.get(), 0.8F, 1.0F);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.4, getZ(), 5, 0.25, 0.2, 0.25, 0.0);
        }
        return old;
    }

    // --- Food

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(ReefLife.HERMIT_CRAB_FOOD);
    }

    /** It has had a bite. Every so often that makes it a size bigger. */
    public void feed(ItemStack food) {
        mealRest = MEAL_REST;
        heal(1.0F);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, food.copyWithCount(1)), getX(), getY() + 0.25, getZ(), 5, 0.1, 0.05, 0.1, 0.03);
            playSound(SoundEvents.GENERIC_EAT, 0.3F, 1.7F);
        }
        if (!isBaby() && size < BIGGEST && ++meals >= MEALS_TO_GROW) {
            meals = 0;
            setSize(size + 1);
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        Shell shell = Shell.of(stack);
        if (shell != null && !isBaby()) {
            if (!isBetter(shell)) {
                if (!level().isClientSide()) {
                    player.displayClientMessage(net.minecraft.network.chat.Component.translatable("entity.reikosfarming.hermit_crab."
                            + (shell.fit() > size ? "too_big" : "no_better")), true);
                }
                return InteractionResult.sidedSuccess(level().isClientSide());
            }
            if (!level().isClientSide()) {
                stack.consume(1, player);
                ItemStack old = moveInto(shell);
                if (!player.getInventory().add(old)) {
                    player.drop(old, false);
                }
                setTrusting(true);
                setPersistenceRequired();
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!isFood(stack)) {
            return super.mobInteract(player, hand);
        }
        InteractionResult result = super.mobInteract(player, hand);
        ItemStack bite = stack.copyWithCount(1);
        if (!result.consumesAction()) {
            if (isTrusting() && mealRest > 0) {
                return InteractionResult.PASS;
            }
            usePlayerItem(player, hand, stack);
            result = InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!level().isClientSide()) {
            setTrusting(true);
            setPersistenceRequired();
            if (!bite.isEmpty()) {
                feed(bite);
            }
        }
        return result;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        HermitCrabEntity little = ReefLife.HERMIT_CRAB.get().create(level);
        if (little != null) {
            little.setSize(SMALLEST);
            little.setTrusting(true);
        }
        return little;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        RandomSource random = level.getRandom();
        setSize(SMALLEST + random.nextInt(BIGGEST));
        // Most are in one that fits, or did once. Now and then one has found something else.
        int fit = Math.max(SMALLEST, size - (random.nextInt(3) == 0 ? 1 : 0));
        setShell(random.nextInt(20) == 0 ? Shell.FLOWER_POT : random.nextInt(30) == 0 ? Shell.NAUTILUS : Shell.byId(fit - 1));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    /** Its shell's left behind. */
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        spawnAtLocation(new ItemStack(getShell().item()));
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ReefLife.SHELL_CLACK.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ReefLife.SHELL_CLACK.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.SILVERFISH_STEP, 0.06F, 1.6F);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Shell", getShell().getSerializedName());
        tag.putInt("Size", size);
        tag.putInt("Meals", meals);
        tag.putInt("DigRest", digRest);
        tag.putBoolean("Trusting", trusting);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setShell(Shell.byName(tag.getString("Shell")));
        setSize(tag.contains("Size") ? tag.getInt("Size") : 2);
        meals = tag.getInt("Meals");
        digRest = tag.getInt("DigRest");
        trusting = tag.getBoolean("Trusting");
    }

    // --- Goals

    /** In its shell, it does nothing at all. */
    private final class HideGoal extends Goal {
        HideGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return isHiding();
        }

        @Override
        public void start() {
            getNavigation().stop();
        }
    }

    /** It goes over to something that's lying about. */
    private abstract class FetchGoal extends Goal {
        @Nullable
        private ItemEntity item;
        private int ticks;

        FetchGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        abstract boolean wanted();

        abstract Predicate<ItemStack> what();

        abstract void got(ItemEntity item);

        @Override
        public boolean canUse() {
            if (!wanted() || isInLove() || (tickCount + getId()) % 20 > 1) {
                return false;
            }
            item = null;
            for (ItemEntity one : level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(NOSE, 2.0, NOSE), found -> found.isAlive() && what().test(found.getItem()))) {
                if (item == null || one.distanceToSqr(HermitCrabEntity.this) < item.distanceToSqr(HermitCrabEntity.this)) {
                    item = one;
                }
            }
            return item != null;
        }

        @Override
        public boolean canContinueToUse() {
            return item != null && item.isAlive() && what().test(item.getItem()) && ticks < 300;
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
            if (item == null) {
                return;
            }
            getLookControl().setLookAt(item);
            if (position().subtract(item.position()).horizontalDistanceSqr() < 0.45 && Math.abs(getY() - item.getY()) < 1.0) {
                ItemEntity it = item;
                item = null;
                getNavigation().stop();
                got(it);
                return;
            }
            if (ticks++ % 20 == 0) {
                getNavigation().moveTo(item.getX(), item.getY(), item.getZ(), 1.1);
            }
            if (getNavigation().isDone()) { // it stops a step short
                getMoveControl().setWantedPosition(item.getX(), item.getY(), item.getZ(), 1.0);
            }
        }

        @Override
        public void stop() {
            item = null;
        }
    }

    /** There's a better shell. */
    private final class ShellGoal extends FetchGoal {
        @Override
        boolean wanted() {
            return !isBaby();
        }

        @Override
        Predicate<ItemStack> what() {
            return stack -> isBetter(Shell.of(stack));
        }

        @Override
        void got(ItemEntity item) {
            Shell shell = Shell.of(item.getItem());
            if (shell != null) {
                item.getItem().shrink(1);
                if (item.getItem().isEmpty()) {
                    item.discard();
                }
                ItemEntity old = spawnAtLocation(moveInto(shell));
                if (old != null) {
                    old.setExtendedLifetime(); // so that the next one can have it
                }
            }
        }
    }

    /** Someone's dropped something to eat. */
    private final class EatGoal extends FetchGoal {
        @Override
        boolean wanted() {
            return mealRest <= 0;
        }

        @Override
        Predicate<ItemStack> what() {
            return HermitCrabEntity.this::isFood;
        }

        @Override
        void got(ItemEntity item) {
            ItemStack bite = item.getItem().split(1);
            if (item.getItem().isEmpty()) {
                item.discard();
            }
            feed(bite);
        }
    }

    /** What it has turned up in the sand: shells, mostly. */
    public List<ItemStack> digUp(ServerLevel level) {
        digRest = DIG_REST + random.nextInt(DIG_REST);
        List<ItemStack> found = ArcticLife.forage(level, this, ReefLife.HERMIT_CRAB_DIG_LOOT);
        found.forEach(this::spawnAtLocation);
        return found;
    }

    /** Now and then it digs about in the sand. */
    private final class DigGoal extends Goal {
        private int ticks;

        DigGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private BlockState under() {
            return level().getBlockState(getOnPos());
        }

        @Override
        public boolean canUse() {
            return digRest <= 0 && onGround() && !isBaby() && (tickCount + getId()) % 20 < 2 && under().is(ReefLife.STINGRAY_DIGS);
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < DIG_TIME;
        }

        @Override
        public void start() {
            ticks = 0;
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (!(level() instanceof ServerLevel level)) {
                return;
            }
            if (++ticks % 6 == 0) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, under()), getX(), getY() + 0.05, getZ(), 5, 0.2, 0.05, 0.2, 0.03);
                playSound(SoundEvents.SAND_HIT, 0.3F, 1.3F);
            }
            if (ticks == DIG_TIME) {
                digUp(level);
            }
        }
    }

    /** Things step over it, not on it. */
    @Override
    public boolean isPushable() {
        return !isHiding() && super.isPushable();
    }

    @Override
    protected void doPush(Entity entity) {
        if (!(entity instanceof LivingEntity) || entity.getBbWidth() < 1.0F) {
            super.doPush(entity);
        }
    }
}
