package io.github.reiko45.reikosfarming.bigreptile;

import io.github.reiko45.reikosfarming.ReikosFarming;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * What a python, an iguana, a chameleon and a Komodo dragon have in common: a coat, cold blood, eggs, and getting used to people, a meal
 * at a time. See {@link BigReptiles}.
 */
public abstract class BigReptileEntity extends Animal {
    /** How long it lies in the warm before it's warmed through, and how long that lasts it, in ticks. */
    public static final int WARM_UP_TIME = 200;
    public static final int WARM_TIME = 8000;
    /** How far it looks for somewhere warm, and for somewhere to lay, in blocks. */
    public static final int WARM_SEARCH = 12;
    public static final int NEST_SEARCH = 6;
    /** The chance feeding a wild one by hand wins it over. */
    public static final float TRUST_CHANCE = 0.34F;

    private static final ResourceLocation COLD = ReikosFarming.id("cold_blooded");
    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(BigReptileEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_TRUSTING = SynchedEntityData.defineId(BigReptileEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_RESTING = SynchedEntityData.defineId(BigReptileEntity.class, EntityDataSerializers.BOOLEAN);

    /** The game time it's warm till, and how long it has been lying in the warm. */
    private long warmUntil;
    private int warming;
    private boolean inWarmth;
    /** The coats of the young in the eggs she has yet to lay. */
    private List<Integer> carrying = List.of();
    /** Client side: how settled down it is, 0 to 1. */
    private float rest;
    private float restO;

    protected BigReptileEntity(EntityType<? extends BigReptileEntity> type, Level level) {
        super(type, level);
    }

    // --- What each kind says for itself

    /** The names of its coats, as saved and in its textures' names. */
    public abstract List<String> coatNames();

    /** A wild one's coat. */
    protected abstract int wildCoat(ServerLevelAccessor level, RandomSource random);

    public abstract TagKey<Item> food();

    /** How many eggs she lays at once, at the most. */
    protected abstract int clutchSize();

    /** Whether it can be picked up and carried about, once it's used to people. */
    protected boolean canBeCarried() {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, 0);
        builder.define(DATA_TRUSTING, false);
        builder.define(DATA_RESTING, false);
    }

    /** Which of its coats it has. Works on the client too. */
    public int getCoat() {
        int coat = entityData.get(DATA_COAT);
        return coat >= 0 && coat < coatNames().size() ? coat : 0;
    }

    public void setCoat(int coat) {
        entityData.set(DATA_COAT, coat >= 0 && coat < coatNames().size() ? coat : 0);
    }

    public String coatName() {
        return coatNames().get(getCoat());
    }

    // --- Trust

    /** Whether it's used to people. Works on the client too. */
    public boolean isTrusting() {
        return entityData.get(DATA_TRUSTING);
    }

    public void setTrusting(boolean trusting) {
        entityData.set(DATA_TRUSTING, trusting);
    }

    /** It has been fed by hand: whether that wins it over. */
    protected boolean isWonOver() {
        return random.nextFloat() < TRUST_CHANCE;
    }

    /** Whether it'll take a meal from someone's hand just now. */
    protected boolean isHungry() {
        return true;
    }

    /** It has eaten. */
    protected void fed() {
    }

    /** It comes to trust {@code player}, and people. */
    public void winTrust(@Nullable Player player) {
        setTrusting(true);
        setPersistenceRequired();
        setTarget(null);
        if (player instanceof ServerPlayer server) {
            CriteriaTriggers.TAME_ANIMAL.trigger(server, this);
        }
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.HEART, getX(), getY() + getBbHeight() + 0.2, getZ(), 5, 0.3, 0.2, 0.3, 0.0);
        }
    }

    // --- Warmth

    /** Whether it's warmed through. */
    public boolean isWarm() {
        return level().getGameTime() < warmUntil;
    }

    /** Whether it's lying somewhere warm just now. */
    public boolean isInWarmth() {
        return inWarmth;
    }

    /** It's warm through and through, for {@code ticks}. */
    public void warmFor(long ticks) {
        warmUntil = level().getGameTime() + ticks;
    }

    /** Whether it's lying down. Works on the client too. */
    public boolean isResting() {
        return entityData.get(DATA_RESTING);
    }

    protected void setResting(boolean resting) {
        entityData.set(DATA_RESTING, resting);
    }

    /** Client side: how settled down it is, 0 to 1. */
    public float getRest(float partialTick) {
        return Mth.lerp(partialTick, restO, rest);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            restO = rest;
            rest = Mth.approach(rest, isResting() ? 1.0F : 0.0F, 0.07F);
        } else if (level() instanceof ServerLevel level && (tickCount + getId()) % 20 == 0) {
            inWarmth = BigReptiles.isWarmAt(level, blockPosition());
            warming = inWarmth ? warming + 20 : 0;
            if (warming >= WARM_UP_TIME) {
                warmFor(WARM_TIME);
            }
            warmthTold(level);
        }
    }

    /** Once a second it feels how warm it is. Cold, it's slow. */
    protected void warmthTold(ServerLevel level) {
        AttributeInstance speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && speed.hasModifier(COLD) == isWarm()) {
            if (isWarm()) {
                speed.removeModifier(COLD);
            } else {
                speed.addTransientModifier(new AttributeModifier(COLD, -0.4, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }
    }

    // --- Eggs

    /** Whether she has eggs to lay. */
    public boolean isCarryingEggs() {
        return !carrying.isEmpty();
    }

    /** She has eggs to lay: up to {@link #clutchSize()} of them, with young that take after her or {@code mate}. */
    public void conceive(@Nullable BigReptileEntity mate) {
        List<Integer> clutch = new ArrayList<>();
        int count = 1 + random.nextInt(clutchSize());
        for (int i = 0; i < count; i++) {
            clutch.add(mate != null && random.nextBoolean() ? mate.getCoat() : getCoat());
        }
        carrying = clutch;
    }

    /** Reptiles don't bear young: she goes off to lay. */
    @Override
    public void spawnChildFromBreeding(ServerLevel level, Animal mate) {
        ServerPlayer breeder = getLoveCause() != null ? getLoveCause() : mate.getLoveCause();
        if (breeder != null) {
            CriteriaTriggers.BRED_ANIMALS.trigger(breeder, this, mate, null);
        }
        conceive(mate instanceof BigReptileEntity other ? other : null);
        setAge(6000);
        mate.setAge(6000);
        resetLove();
        mate.resetLove();
        level.broadcastEntityEvent(this, (byte) 18);
        if (level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
            level.addFreshEntity(new ExperienceOrb(level, getX(), getY(), getZ(), random.nextInt(7) + 1));
        }
    }

    @Override
    public boolean canFallInLove() {
        return super.canFallInLove() && !isCarryingEggs();
    }

    /** Lays them at {@code pos}. Returns whether they could be laid there. */
    public boolean layAt(ServerLevel level, BlockPos pos) {
        ReptileEggsBlock eggs = BigReptiles.eggsOf(getType());
        if (eggs == null || !isCarryingEggs() || !canLayAt(level, pos, false)) {
            return false;
        }
        level.setBlockAndUpdate(pos, eggs.defaultBlockState());
        if (level.getBlockEntity(pos) instanceof ReptileEggsBlockEntity clutch) {
            clutch.setClutch(carrying);
        }
        carrying = List.of();
        playSound(SoundEvents.TURTLE_LAY_EGG, 0.8F, 0.9F);
        level.gameEvent(this, GameEvent.BLOCK_PLACE, pos);
        laid(pos);
        return true;
    }

    /** She has laid at {@code pos}. */
    protected void laid(BlockPos pos) {
    }

    /** Whether there's room for a clutch at {@code pos}, on ground she can dig in if she's {@code choosy}. */
    protected boolean canLayAt(Level level, BlockPos pos, boolean choosy) {
        BlockState state = level.getBlockState(pos);
        BlockState below = level.getBlockState(pos.below());
        return state.canBeReplaced() && state.getFluidState().isEmpty() && below.isFaceSturdy(level, pos.below(), Direction.UP)
                && (!choosy || below.is(BigReptiles.NESTING_GROUND));
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        if (!(getType().create(level) instanceof BigReptileEntity young)) {
            return null;
        }
        young.setCoat(random.nextBoolean() && otherParent instanceof BigReptileEntity other ? other.getCoat() : getCoat());
        return young;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnGroupData) {
        setCoat(wildCoat(level, level.getRandom()));
        warmUntil = level.getLevel().getGameTime() + WARM_TIME;
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    // --- From the hand

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(food());
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean client = level().isClientSide();
        if (hand == InteractionHand.MAIN_HAND && stack.isEmpty() && player.isSecondaryUseActive() && isTrusting() && canBeCarried() && !isPassenger()) {
            if (!client && climbOnto(player)) {
                player.displayClientMessage(Component.translatable("entity.reikosfarming.big_reptile.carried", getName()), true);
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (isFood(stack)) {
            boolean hurt = getHealth() < getMaxHealth();
            if (!isTrusting() || hurt) {
                if (!client) {
                    if (!isHungry() && !hurt) {
                        player.displayClientMessage(Component.translatable("entity.reikosfarming.big_reptile.not_hungry", getName()), true);
                        return InteractionResult.CONSUME;
                    }
                    usePlayerItem(player, hand, stack);
                    eatFromHand(player);
                }
                return InteractionResult.sidedSuccess(client);
            }
        }
        return super.mobInteract(player, hand);
    }

    /** It takes what {@code player} holds out to it. */
    private void eatFromHand(Player player) {
        playSound(SoundEvents.GENERIC_EAT, 0.6F, getVoicePitch() * 0.8F);
        heal(4.0F);
        gameEvent(GameEvent.EAT);
        fed();
        if (!isTrusting()) {
            if (isWonOver()) {
                winTrust(player);
            } else if (level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + getBbHeight() + 0.1, getZ(), 3, 0.3, 0.1, 0.3, 0.0);
            }
        }
    }

    // --- Being carried

    /** {@code player} takes it up. Returns whether they've room for it. */
    public boolean climbOnto(Player player) {
        if (!player.getPassengers().isEmpty() || player.isPassenger() || !startRiding(player, true)) {
            return false;
        }
        getNavigation().stop();
        setResting(false);
        tellCarrier(player);
        return true;
    }

    /** A player isn't told of their own passengers, as nothing in the game ever rides one: tell them. */
    private static void tellCarrier(Entity carrier) {
        if (carrier instanceof ServerPlayer player) {
            player.connection.send(new ClientboundSetPassengersPacket(player));
        }
    }

    @Override
    public void stopRiding() {
        Entity carrier = getVehicle();
        super.stopRiding();
        if (!level().isClientSide() && carrier != null && getVehicle() == null) {
            tellCarrier(carrier);
        }
    }

    /** The big reptile {@code player} is carrying, or null. */
    @Nullable
    public static BigReptileEntity carriedBy(Player player) {
        return player.getFirstPassenger() instanceof BigReptileEntity reptile ? reptile : null;
    }

    /** How high up {@code player} it's carried, in blocks. */
    protected double carriedHeight(Player player) {
        return player.isCrouching() ? 1.1 : 1.35;
    }

    /** Which way it faces, carried. */
    protected float carriedYaw(Player player) {
        return player.yBodyRot;
    }

    @Override
    public Vec3 getVehicleAttachmentPoint(Entity vehicle) {
        return vehicle instanceof Player player
                ? player.getPassengerRidingPosition(this).subtract(player.position().add(0.0, carriedHeight(player), 0.0))
                : super.getVehicleAttachmentPoint(vehicle);
    }

    @Override
    public void rideTick() {
        super.rideTick();
        if (getVehicle() instanceof Player player) {
            float yaw = carriedYaw(player);
            setYRot(yaw);
            yBodyRot = yaw;
            yHeadRot = Mth.approachDegrees(yHeadRot, yaw, 10.0F);
        }
    }

    /** Crouching, somebody carrying one sets it down on the block they click on. */
    static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (event.getHand() != InteractionHand.MAIN_HAND || !player.isSecondaryUseActive() || !player.getMainHandItem().isEmpty()) {
            return;
        }
        BigReptileEntity reptile = carriedBy(player);
        if (reptile == null) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide()));
        if (!event.getLevel().isClientSide() && !reptile.setDown(event.getHitVec())) {
            player.displayClientMessage(Component.translatable("entity.reikosfarming.big_reptile.no_room"), true);
        }
    }

    /** It's set down on the block at {@code hit}. Returns whether there was room for it there. */
    public boolean setDown(BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        BlockPos spot = level().getBlockState(pos).canBeReplaced() ? pos : pos.relative(hit.getDirection());
        Vec3 at = Vec3.atBottomCenterOf(spot);
        if (!level().noCollision(this, getDimensions(getPose()).makeBoundingBox(at))) {
            return false;
        }
        stopRiding();
        setPos(at);
        return true;
    }

    // --- The rest

    /** Whether {@code entity} frightens a small one: what hunts it, or a person who isn't treading softly, till it's used to them. */
    public boolean isScary(LivingEntity entity) {
        if (entity == this || !entity.isAlive()) {
            return false;
        }
        if (entity instanceof Player player) {
            return !isTrusting() && !player.isCreative() && !player.isSpectator() && !player.isCrouching() && !isFood(player.getMainHandItem())
                    && !isFood(player.getOffhandItem()) && player.distanceToSqr(this) < (player.isSprinting() ? 49.0 : 12.0);
        }
        return entity.getType().is(BigReptiles.THREATS) && !entity.isBaby();
    }

    @Override
    public boolean canTrample(BlockState state, BlockPos pos, float fallDistance) {
        return false;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 320;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", coatName());
        tag.putBoolean("Trusting", isTrusting());
        tag.putLong("WarmUntil", warmUntil);
        tag.putIntArray("Eggs", carrying);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(Math.max(0, coatNames().indexOf(tag.getString("Coat"))));
        setTrusting(tag.getBoolean("Trusting"));
        warmUntil = tag.getLong("WarmUntil");
        carrying = java.util.Arrays.stream(tag.getIntArray("Eggs")).boxed().toList();
    }

    // --- Goals

    /** Cold, it finds somewhere warm (under a Heat Lamp if there's one, or else in the sun) and lies there till it's warmed through. */
    protected class BaskGoal extends Goal {
        @Nullable
        private Vec3 spot;
        private int ticks;
        private int lain;
        private int length;
        private int cooldown;

        public BaskGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (--cooldown > 0 || !(level() instanceof ServerLevel level)) {
                return false;
            }
            cooldown = 20 + random.nextInt(20);
            // Warm, it still likes a lie in the sun.
            if (isInLove() || isPassenger() || isLeashed() || !onGround() && !isInWater() || isWarm() && random.nextInt(20) != 0) {
                return false;
            }
            spot = BigReptiles.warmSpot(level, blockPosition(), WARM_SEARCH, random);
            return spot != null;
        }

        @Override
        public boolean canContinueToUse() {
            return spot != null && ticks < 400 && lain < length && !isInLove() && !isPassenger() && getTarget() == null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            lain = 0;
            length = WARM_UP_TIME + 60 + random.nextInt(600);
            if (spot != null) {
                // Each has its own place in the warm, so two don't lie in one another.
                double angle = (getId() % 7) * Mth.TWO_PI / 7.0;
                spot = spot.add(Math.cos(angle) * 0.3, 0.0, Math.sin(angle) * 0.3);
            }
        }

        @Override
        public void tick() {
            if (spot == null) {
                return;
            }
            double away = Mth.square(getX() - spot.x) + Mth.square(getZ() - spot.z);
            if (lain == 0 && away > 0.5 && !(getNavigation().isDone() && ticks > 5 && away < 2.6 && isInWarmth())) {
                if (ticks++ % 10 == 0) {
                    getNavigation().moveTo(getNavigation().createPath(BlockPos.containing(spot), 0), 1.0);
                }
                return;
            }
            if (lain++ == 0) {
                getNavigation().stop();
                setResting(true);
            }
            if (lain % 40 == 0 && !isInWarmth()) {
                spot = null; // the sun's gone in
            }
        }

        @Override
        public void stop() {
            spot = null;
            cooldown = 100 + random.nextInt(200);
            setResting(false);
            getNavigation().stop();
        }
    }

    /** With eggs to lay, she looks for soft ground near by, somewhere warm for choice, and lays them there. */
    protected class LayEggsGoal extends Goal {
        @Nullable
        private BlockPos spot;
        private int ticks;
        private int nextLook;
        private int looks;

        public LayEggsGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!isCarryingEggs() || !onGround() || isPassenger() || isLeashed() || --nextLook > 0 || !(level() instanceof ServerLevel level)) {
                return false;
            }
            nextLook = reducedTickDelay(40);
            spot = findSpot(level);
            return spot != null;
        }

        @Nullable
        private BlockPos findSpot(ServerLevel level) {
            // After a while with nowhere better, she lays where she is.
            if (++looks > 8 && canLayAt(level, blockPosition(), false)) {
                return blockPosition();
            }
            BlockPos fair = null;
            for (int tries = 0; tries < 24; tries++) {
                BlockPos at = blockPosition().offset(random.nextInt(2 * NEST_SEARCH + 1) - NEST_SEARCH, random.nextInt(3) - 1, random.nextInt(2 * NEST_SEARCH + 1) - NEST_SEARCH);
                if (canLayAt(level, at, true)) {
                    if (BigReptiles.isWarmAt(level, at)) {
                        return at;
                    }
                    fair = at;
                }
            }
            return fair;
        }

        @Override
        public boolean canContinueToUse() {
            return spot != null && isCarryingEggs() && ticks < 300;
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
            if (spot == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            double away = distanceToSqr(Vec3.atBottomCenterOf(spot));
            if (away < 1.2 || getNavigation().isDone() && ticks > 10 && away < 4.0) {
                if (!layAt(level, spot)) {
                    nextLook = 0;
                }
                spot = null;
            } else if (ticks % 10 == 0) {
                getNavigation().moveTo(getNavigation().createPath(spot, 0), 1.0);
            }
            ticks++;
        }

        @Override
        public void stop() {
            spot = null;
            getNavigation().stop();
        }
    }

    /** Most of the time it lies about, doing nothing. */
    protected class LieAboutGoal extends Goal {
        private int ticks;

        public LieAboutGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return onGround() && !isPassenger() && !isInWater() && random.nextInt(reducedTickDelay(300)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks > 0 && !isInLove() && !isPassenger();
        }

        @Override
        public void start() {
            ticks = reducedTickDelay(400 + random.nextInt(1200));
            getNavigation().stop();
            setResting(true);
        }

        @Override
        public void tick() {
            ticks--;
        }

        @Override
        public void stop() {
            setResting(false);
        }
    }

    /** It keeps away from what it's afraid of. */
    protected class KeepAwayGoal extends AvoidEntityGoal<LivingEntity> {
        public KeepAwayGoal(double speed, double sprint) {
            super(BigReptileEntity.this, LivingEntity.class, BigReptileEntity.this::isScary, 8.0F, speed, sprint, entity -> true);
        }

        @Override
        public boolean canUse() {
            return !isPassenger() && super.canUse();
        }
    }
}
