package io.github.reiko45.reikosfarming.jungle;

import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.squirrel.Squirrels;
import io.github.reiko45.reikosfarming.wildbird.WildBirds;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LandOnOwnersShoulderGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.animal.ShoulderRidingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/**
 * A macaw: a great, loud, long-tailed parrot in colours you can see across a valley. See {@link Jungles}.
 *
 * <ul>
 *   <li>Wild ones go about in pairs, crack nuts at a Fruit Table, and of a morning come down to nibble clay from a bank.</li>
 *   <li>One fed nuts by hand may be won over. A tame one sits, or follows its owner and rides on their shoulder; two of them fed
 *       nuts have a chick.</li>
 *   <li>It learns to talk: from your shoulder, or near you, it tells you what it's seen ({@link MacawTalk}): rain on the way, night
 *       coming on, thieves about.</li>
 *   <li>Every {@code macawFeatherTime} ticks it moults one of its long tail feathers, in its own colours; a morning at the clay
 *       brings the next one sooner.</li>
 * </ul>
 */
public class MacawEntity extends ShoulderRidingEntity implements FlyingAnimal {
    /** How long between its meals at a Fruit Table, in ticks (and up to half as long again). */
    public static final int MEAL_INTERVAL = 3600;
    /** How long it takes to crack a nut, and how long it nibbles clay for, in ticks. */
    public static final int EAT_TIME = 50;
    public static final int CLAY_TIME = 80;
    /** How far it looks for a Fruit Table, and for clay. */
    public static final int TABLE_SEARCH = 24;
    public static final int CLAY_SEARCH = 12;

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(MacawEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<ItemStack> DATA_CARRIED = SynchedEntityData.defineId(MacawEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Boolean> DATA_NIBBLING = SynchedEntityData.defineId(MacawEntity.class, EntityDataSerializers.BOOLEAN);

    /** A kind of macaw. */
    public enum Kind {
        /** Scarlet, with yellow and blue on its wings. */
        SCARLET("scarlet"),
        /** Blue above and gold below, with a black chin. */
        BLUE_AND_GOLD("blue_and_gold"),
        /** The biggest of all: deep blue, with a yellow ring round its eye. */
        HYACINTH("hyacinth"),
        /** Green, with a red brow. */
        MILITARY("military");

        private static final Kind[] VALUES = values();
        private final String name;

        Kind(String name) {
            this.name = name;
        }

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
            return SCARLET;
        }

        /** A wild one's kind: hyacinths are the rarest. */
        static Kind wild(RandomSource random) {
            int roll = random.nextInt(10);
            return roll < 4 ? SCARLET : roll < 7 ? BLUE_AND_GOLD : roll < 9 ? MILITARY : HYACINTH;
        }

        /** The feather it moults. */
        public Item feather() {
            return Jungles.MACAW_FEATHERS.get(this).get();
        }
    }

    /** What a pair that came together shares: its kind. */
    private static final class Pair extends AgeableMob.AgeableMobGroupData {
        private final Kind kind;

        Pair(Kind kind) {
            super(false);
            this.kind = kind;
        }
    }

    // Its wings, for the renderer.
    public float flap;
    public float oFlap;
    public float flapSpeed;
    public float oFlapSpeed;

    private long nextMeal = Long.MIN_VALUE;
    /** Ticks till it moults its next feather. */
    private int featherIn;
    /** The last morning it had clay. */
    private long clayDay = Long.MIN_VALUE;

    public MacawEntity(EntityType<? extends MacawEntity> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 10, false);
        setPathfindingMalus(PathType.DANGER_FIRE, -1.0F);
        setPathfindingMalus(PathType.DAMAGE_FIRE, -1.0F);
        featherIn = nextFeather();
    }

    private int nextFeather() {
        int time = Jungles.macawFeatherTime();
        return time / 2 + random.nextInt(Math.max(1, time));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0)
                .add(Attributes.FLYING_SPEED, 0.5)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        navigation.setCanPassDoors(true);
        return navigation;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new TamableAnimalPanicGoal(1.4));
        goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, LivingEntity.class, 6.0F, 1.2, 1.4,
                entity -> !isTame() && entity.getType().is(Jungles.THREATS)));
        goalSelector.addGoal(4, new CrackNutGoal());
        goalSelector.addGoal(5, new BreedGoal(this, 1.0));
        goalSelector.addGoal(6, new TemptGoal(this, 1.0, Squirrels::isNut, false));
        goalSelector.addGoal(7, new TableGoal());
        goalSelector.addGoal(8, new ClayGoal());
        goalSelector.addGoal(9, new FollowOwnerGoal(this, 1.1, 6.0F, 1.0F));
        goalSelector.addGoal(10, new LandOnOwnersShoulderGoal(this));
        goalSelector.addGoal(11, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(12, new WaterAvoidingRandomFlyingGoal(this, 1.0) {
            @Override
            public boolean canUse() {
                return !level().isNight() && super.canUse();
            }
        });
        goalSelector.addGoal(13, new LookAtPlayerGoal(this, Player.class, 8.0F));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, 0);
        builder.define(DATA_CARRIED, ItemStack.EMPTY);
        builder.define(DATA_NIBBLING, false);
    }

    public Kind getKind() {
        return Kind.byId(entityData.get(DATA_KIND));
    }

    public void setKind(Kind kind) {
        entityData.set(DATA_KIND, kind.ordinal());
    }

    /** What it's holding up in its foot to eat, or nothing. Works on the client too. */
    public ItemStack getCarried() {
        return entityData.get(DATA_CARRIED);
    }

    public void carry(ItemStack piece) {
        entityData.set(DATA_CARRIED, piece.copy());
    }

    /** Whether it's nibbling away at a clay bank. Works on the client too. */
    public boolean isNibbling() {
        return entityData.get(DATA_NIBBLING);
    }

    /** Whether it eats {@code stack}: nuts first of all, and fruit. */
    public static boolean eats(ItemStack stack) {
        return Squirrels.isNut(stack) || FruitPicking.isFruit(stack);
    }

    public boolean isHungry() {
        return nextMeal == Long.MIN_VALUE || level().getGameTime() >= nextMeal;
    }

    private void fed() {
        nextMeal = level().getGameTime() + MEAL_INTERVAL + random.nextInt(MEAL_INTERVAL / 2);
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        beatWings();
        if (level().isClientSide() || isBaby() || Jungles.macawFeatherTime() <= 0) {
            return;
        }
        if (--featherIn <= 0) {
            moult();
        }
    }

    /** It drops one of its long tail feathers. */
    public void moult() {
        spawnAtLocation(getKind().feather());
        playSound(SoundEvents.CHICKEN_EGG, 0.4F, 1.6F);
        featherIn = nextFeather();
    }

    /** Ticks till it moults its next feather. */
    public int featherIn() {
        return featherIn;
    }

    public void setFeatherIn(int ticks) {
        featherIn = ticks;
    }

    private void beatWings() {
        oFlap = flap;
        oFlapSpeed = flapSpeed;
        flapSpeed = Mth.clamp(flapSpeed + (isFlying() ? 0.3F : -0.2F), 0.0F, 1.0F);
        Vec3 motion = getDeltaMovement();
        if (!onGround() && motion.y < 0.0) {
            setDeltaMovement(motion.multiply(1.0, 0.6, 1.0));
        }
        flap += 1.1F * flapSpeed;
    }

    @Override
    public boolean isFlying() {
        return !onGround() && !isPassenger();
    }

    @Override
    protected boolean canFlyToOwner() {
        return true;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean canSitOnShoulder() {
        return super.canSitOnShoulder() && !isBaby() && getCarried().isEmpty() && !isInLove();
    }

    // --- People

    /** Nuts win it over, one time in three, and set two tame ones to raising a chick; an empty hand has it sit, or follow. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean client = level().isClientSide();
        if (!isTame() && !isBaby() && Squirrels.isNut(stack)) {
            if (!client) {
                stack.consume(1, player);
                playSound(SoundEvents.PARROT_EAT, 1.0F, 0.8F);
                fed();
                if (random.nextInt(3) == 0 && !net.neoforged.neoforge.event.EventHooks.onAnimalTame(this, player)) {
                    befriend(player);
                } else {
                    level().broadcastEntityEvent(this, (byte) 6);
                }
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (isTame() && eats(stack) && getHealth() < getMaxHealth()) {
            if (!client) {
                heal(FruitPicking.heals(stack));
                stack.consume(1, player);
                playSound(SoundEvents.PARROT_EAT, 1.0F, 0.8F);
            }
            return InteractionResult.sidedSuccess(client);
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (!result.consumesAction() && isTame() && isOwnedBy(player) && !isFlying()) {
            if (!client) {
                setOrderedToSit(!isOrderedToSit());
                getNavigation().stop();
            }
            return InteractionResult.sidedSuccess(client);
        }
        return result;
    }

    /** It's {@code player}'s macaw now. */
    public void befriend(Player player) {
        tame(player);
        setPersistenceRequired();
        getNavigation().stop();
        level().broadcastEntityEvent(this, (byte) 7);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return Squirrels.isNut(stack);
    }

    /** A chick takes after one of its parents. */
    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        MacawEntity chick = Jungles.MACAW.get().create(level);
        if (chick != null) {
            chick.setKind(random.nextBoolean() && otherParent instanceof MacawEntity other ? other.getKind() : getKind());
            if (isTame()) {
                chick.setOwnerUUID(getOwnerUUID());
                chick.setTame(true, true);
            }
        }
        return chick;
    }

    @Override
    public boolean canMate(net.minecraft.world.entity.animal.Animal other) {
        return super.canMate(other) && other instanceof MacawEntity;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        Pair pair = groupData instanceof Pair found ? found : new Pair(Kind.wild(level.getRandom()));
        setKind(pair.kind);
        return super.finalizeSpawn(level, difficulty, spawnType, pair);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide()) {
            setOrderedToSit(false);
        }
        return hurt;
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return level().isNight() ? null : Jungles.MACAW_SQUAWK.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 260;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return Jungles.MACAW_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Jungles.MACAW_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.PARROT_STEP, 0.15F, 0.9F);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", getKind().getSerializedName());
        tag.putInt("FeatherIn", featherIn);
        if (nextMeal != Long.MIN_VALUE) {
            tag.putLong("NextMeal", nextMeal);
        }
        if (clayDay != Long.MIN_VALUE) {
            tag.putLong("ClayDay", clayDay);
        }
        if (!getCarried().isEmpty()) {
            tag.put("Carried", getCarried().save(registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(Kind.byName(tag.getString("Kind")));
        if (tag.contains("FeatherIn")) {
            featherIn = tag.getInt("FeatherIn");
        }
        nextMeal = tag.contains("NextMeal") ? tag.getLong("NextMeal") : Long.MIN_VALUE;
        clayDay = tag.contains("ClayDay") ? tag.getLong("ClayDay") : Long.MIN_VALUE;
        carry(ItemStack.parseOptional(registryAccess(), tag.getCompound("Carried")));
    }

    // --- Goals

    /** It holds what it's got up in one foot and cracks it. */
    private final class CrackNutGoal extends Goal {
        private int ticks;

        CrackNutGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !getCarried().isEmpty() && onGround();
        }

        @Override
        public boolean canContinueToUse() {
            return !getCarried().isEmpty();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (getCarried().isEmpty()) {
                return;
            }
            if (++ticks % 12 == 0) {
                playSound(SoundEvents.PARROT_EAT, 0.6F, 0.7F + random.nextFloat() * 0.2F);
            }
            if (ticks >= EAT_TIME) {
                heal(FruitPicking.heals(getCarried()));
                carry(ItemStack.EMPTY);
                fed();
            }
        }
    }

    /** Hungry, it flies down to a Fruit Table with nuts or fruit on it, and takes a piece. */
    private final class TableGoal extends Goal {
        @Nullable
        private BlockPos table;
        private int ticks;
        private int nextLook;

        TableGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (level().isNight() || isBaby() || !isHungry() || isOrderedToSit() || !getCarried().isEmpty() || --nextLook > 0
                    || !(level() instanceof ServerLevel level)) {
                return false;
            }
            nextLook = reducedTickDelay(100);
            table = Jungles.tablesNear(level, blockPosition(), TABLE_SEARCH).stream().filter(found -> found.has(MacawEntity::eats))
                    .map(FruitTableBlockEntity::getBlockPos).findFirst().orElse(null);
            return table != null;
        }

        @Override
        public boolean canContinueToUse() {
            return table != null && ticks < 300 && getCarried().isEmpty() && !isOrderedToSit();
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
            if (!getCarried().isEmpty() || table == null || !(level().getBlockEntity(table) instanceof FruitTableBlockEntity found)
                    || !found.has(MacawEntity::eats)) {
                table = null;
                return;
            }
            Vec3 top = Vec3.atBottomCenterOf(table).add(0.0, FruitTableBlock.TOP, 0.0);
            getLookControl().setLookAt(top);
            if (position().distanceToSqr(top) < 1.3 * 1.3) {
                // Nuts before fruit.
                carry(found.take(found.has(Squirrels::isNut) ? Squirrels::isNut : MacawEntity::eats));
                return;
            }
            if (ticks++ % 20 == 0 || getNavigation().isDone()) {
                getNavigation().moveTo(top.x, top.y + 0.1, top.z, 1.1);
            }
        }

        @Override
        public void stop() {
            table = null;
            getNavigation().stop();
        }
    }

    /** Of a morning it comes down to a clay bank and nibbles at it: it's good for what ails a macaw, and brings on new feathers. */
    private final class ClayGoal extends Goal {
        @Nullable
        private BlockPos clay;
        private int ticks;
        private int nibbled;
        private int nextLook;

        ClayGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private long today() {
            return level().getDayTime() / 24000L;
        }

        @Override
        public boolean canUse() {
            if (!WildBirds.isDawn(level()) || clayDay == today() || isBaby() || isOrderedToSit() || --nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(80) + random.nextInt(20);
            clay = findClay();
            return clay != null;
        }

        @Nullable
        private BlockPos findClay() {
            BlockPos at = blockPosition();
            BlockPos best = null;
            for (BlockPos pos : BlockPos.betweenClosed(at.offset(-CLAY_SEARCH, -8, -CLAY_SEARCH), at.offset(CLAY_SEARCH, 4, CLAY_SEARCH))) {
                if (level().getBlockState(pos).is(Jungles.CLAY_LICKS) && level().getBlockState(pos.above()).isAir()
                        && (best == null || pos.distSqr(at) < best.distSqr(at))) {
                    best = pos.immutable();
                }
            }
            if (best == null) {
                return null;
            }
            Path way = WayThere.plan(MacawEntity.this, best.above(), 1);
            return way != null && way.canReach() ? best : null;
        }

        @Override
        public boolean canContinueToUse() {
            return clay != null && ticks < 500 && nibbled < CLAY_TIME && !isOrderedToSit() && level().getBlockState(clay).is(Jungles.CLAY_LICKS);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            nibbled = 0;
        }

        @Override
        public void tick() {
            if (clay == null || nibbled >= CLAY_TIME) {
                return;
            }
            ticks++;
            Vec3 top = Vec3.atBottomCenterOf(clay.above());
            getLookControl().setLookAt(top);
            if (position().distanceToSqr(top) > 1.4 * 1.4 || !onGround()) {
                if (nibbled == 0 && (ticks % 20 == 1 || getNavigation().isDone())) {
                    getNavigation().moveTo(top.x, top.y, top.z, 1.0);
                }
                return;
            }
            getNavigation().stop();
            entityData.set(DATA_NIBBLING, true);
            if (++nibbled % 14 == 0 && level() instanceof ServerLevel level) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(clay)), top.x, top.y + 0.05, top.z, 4,
                        0.12, 0.02, 0.12, 0.02);
                level.playSound(null, clay, SoundEvents.GRAVEL_HIT, getSoundSource(), 0.4F, 1.5F);
            }
            if (nibbled >= CLAY_TIME) {
                clayDay = today();
                featherIn = Math.max(1, featherIn / 2);
                heal(2.0F);
            }
        }

        @Override
        public void stop() {
            entityData.set(DATA_NIBBLING, false);
            clay = null;
        }
    }
}
