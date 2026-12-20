package io.github.reiko45.reikosfarming.ferret;

import io.github.reiko45.reikosfarming.dog.Pens;
import io.github.reiko45.reikosfarming.hutch.RabbitHutches;
import io.github.reiko45.reikosfarming.mice.MouseEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A ferret: a long, low, lithe little hunter. A tame one is told by a right-click to stay (it curls up and sleeps), to
 * follow, or to work where it stands; sneaking and right-clicking it tells how its hunting has gone. See {@link Ferrets}.
 *
 * <p>A working ferret keeps to the field {@code ferretRadius} blocks to each side of its spot and {@value #FIELD_HEIGHT} up
 * and down. It hunts the mice there and the wild rabbits ({@link FerretHuntGoal}), and leaves be any rabbit kept at a
 * Rabbit Hutch, shut in a pen, on a lead, being carried or named. With nothing to hunt it potters about its spot. After
 * a catch, or a treat, it does a war dance: a few hops and twists with its back arched, chuckling.
 */
public class FerretEntity extends TamableAnimal {
    /** How far up and down from its spot its field reaches. */
    public static final int FIELD_HEIGHT = 3;
    /** How close to its spot it stays with nothing to hunt. */
    public static final int IDLE_RANGE = 6;
    /** How long a war dance lasts, in ticks. */
    public static final int DANCE_TIME = 40;
    private static final byte DANCE_EVENT = 121;

    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(FerretEntity.class, EntityDataSerializers.INT);

    /** A ferret's colouring. */
    public enum Coat {
        /** The usual polecat colouring: dark brown with a cream undercoat and a dark mask. */
        SABLE("sable"),
        /** A warm ginger-brown. */
        CINNAMON("cinnamon"),
        /** Grey and white, with only a faint mask. */
        SILVER("silver"),
        /** White with pink eyes. */
        ALBINO("albino");

        private final String name;

        Coat(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        public static Coat byId(int id) {
            Coat[] coats = values();
            return id >= 0 && id < coats.length ? coats[id] : SABLE;
        }

        static Coat byName(String name) {
            for (Coat coat : values()) {
                if (coat.name.equals(name)) {
                    return coat;
                }
            }
            return SABLE;
        }

        /** A wild ferret's coat: mostly sable, then cinnamon and silver; one in twelve or so is albino. */
        public static Coat wild(RandomSource random) {
            int roll = random.nextInt(100);
            return roll < 60 ? SABLE : roll < 80 ? CINNAMON : roll < 92 ? SILVER : ALBINO;
        }
    }

    /** What its owner last told it to do. */
    public enum Mode {
        SIT("sit"),
        FOLLOW("follow"),
        WORK("work");

        private final String name;

        Mode(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        static Mode byName(String name) {
            for (Mode mode : values()) {
                if (mode.name.equals(name)) {
                    return mode;
                }
            }
            return SIT;
        }

        /** What a right-click tells it next: stay, follow, work, and round again. */
        Mode next() {
            return switch (this) {
                case SIT -> FOLLOW;
                case FOLLOW -> WORK;
                case WORK -> SIT;
            };
        }
    }

    private Mode mode = Mode.SIT;
    @Nullable
    private BlockPos home;
    /** Where game tests keep its field to, so it leaves other tests' animals alone. Not saved. */
    @Nullable
    private AABB fieldLimit;
    /** Prey it gave up on (or that turned out to be kept), and until when it leaves them be. Not saved. */
    private final Map<UUID, Long> ignored = new HashMap<>();
    private int miceCaught;
    private int rabbitsCaught;
    private int danceTicks;

    public FerretEntity(EntityType<? extends FerretEntity> type, Level level) {
        super(type, level);
        setTame(false, false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new TamableAnimal.TamableAnimalPanicGoal(1.5, DamageTypeTags.PANIC_ENVIRONMENTAL_CAUSES));
        goalSelector.addGoal(2, new SitWhenOrderedToGoal(this) {
            @Override
            public boolean canUse() {
                return isTame() && mode == Mode.SIT && !isInWaterOrBubble() && onGround();
            }

            @Override
            public boolean canContinueToUse() {
                return mode == Mode.SIT;
            }
        });
        goalSelector.addGoal(3, new FerretHuntGoal(this));
        goalSelector.addGoal(4, new FollowOwnerGoal(this, 1.1, 8.0F, 2.0F) {
            @Override
            public boolean canUse() {
                return mode == Mode.FOLLOW && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return mode == Mode.FOLLOW && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(5, new BreedGoal(this, 1.0));
        goalSelector.addGoal(6, new TemptGoal(this, 1.1, stack -> !isTame() && stack.is(Ferrets.FOOD), false));
        goalSelector.addGoal(7, new MoveTowardsRestrictionGoal(this, 1.0));
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, Coat.SABLE.ordinal());
    }

    // ---- what it's told to do

    public Mode getMode() {
        return mode;
    }

    /** Tells it to stay, follow or work. Told to work, it works the field round where it stands. */
    public void setMode(Mode mode) {
        this.mode = mode;
        setOrderedToSit(mode == Mode.SIT);
        setInSittingPose(mode == Mode.SIT);
        jumping = false;
        getNavigation().stop();
        setTarget(null);
        if (mode == Mode.WORK) {
            setHome(blockPosition());
        } else {
            clearRestriction();
        }
    }

    /** True while it's hunting its field: tame, grown up, told to work, and not on a lead or being carried. */
    public boolean isWorking() {
        return isTame() && mode == Mode.WORK && home != null && !isBaby() && !isLeashed() && !isPassenger() && !isOrderedToSit();
    }

    /** Where it was told to work, the middle of its field, or null if it never was. */
    @Nullable
    public BlockPos getHome() {
        return home;
    }

    public void setHome(BlockPos pos) {
        home = pos.immutable();
        restrictTo(home, IDLE_RANGE);
    }

    /** Keeps its field inside {@code limit} (game tests use this to keep it to their own space). */
    public void setFieldLimit(@Nullable AABB limit) {
        fieldLimit = limit;
    }

    /** The space it hunts: {@code ferretRadius} blocks to each side of its spot, and {@value #FIELD_HEIGHT} up and down. */
    public AABB field() {
        if (home == null) {
            return new AABB(blockPosition());
        }
        int radius = Ferrets.fieldRadius();
        AABB field = new AABB(home).inflate(radius, FIELD_HEIGHT, radius);
        return fieldLimit == null ? field : field.intersect(fieldLimit);
    }

    public boolean isInField(Vec3 pos) {
        return home != null && field().contains(pos);
    }

    // ---- what it hunts

    /**
     * Whether {@code mob} is fair game: a mouse, or a wild rabbit (not the killer bunny, and not one kept at a Rabbit Hutch,
     * on a lead, carried or named). Pens are checked by {@link #prey()} since that takes longer.
     */
    public static boolean isPrey(Entity mob) {
        if (!(mob instanceof LivingEntity living) || !living.isAlive()) {
            return false;
        }
        if (mob instanceof MouseEntity) {
            return true;
        }
        return mob instanceof Rabbit rabbit && rabbit.getVariant() != Rabbit.Variant.EVIL && !rabbit.hasCustomName()
                && !rabbit.isLeashed() && !rabbit.isPassenger() && !RabbitHutches.isKept(rabbit);
    }

    /** The mice and wild rabbits in its field, nearest it first (penned rabbits not weeded out yet). */
    public List<LivingEntity> preyInField() {
        if (home == null) {
            return List.of();
        }
        List<LivingEntity> prey = new ArrayList<>(level().getEntitiesOfClass(LivingEntity.class, field(),
                mob -> isPrey(mob) && !isIgnored(mob)));
        prey.sort(Comparator.comparingDouble(this::distanceToSqr));
        return prey;
    }

    /**
     * The nearest mouse or wild rabbit in its field that isn't shut in a pen, or null. Penned rabbits it finds on the way
     * are left be for a while, so it needn't look them over again each time.
     */
    @Nullable
    public LivingEntity prey() {
        for (LivingEntity mob : preyInField()) {
            if (mob instanceof Rabbit && Pens.isShutIn(mob)) {
                ignore(mob, 1200);
                continue;
            }
            return mob;
        }
        return null;
    }

    /** Leaves {@code mob} be for {@code ticks}: it couldn't catch it, or it's kept. */
    public void ignore(Entity mob, int ticks) {
        ignored.put(mob.getUUID(), level().getGameTime() + ticks);
    }

    private boolean isIgnored(Entity mob) {
        return ignored.getOrDefault(mob.getUUID(), Long.MIN_VALUE) >= level().getGameTime();
    }

    /** It caught {@code prey}: counts it, and does a war dance. */
    public void caught(LivingEntity prey) {
        if (prey instanceof MouseEntity) {
            miceCaught++;
        } else {
            rabbitsCaught++;
        }
        ignored.remove(prey.getUUID());
        warDance();
    }

    public int miceCaught() {
        return miceCaught;
    }

    public int rabbitsCaught() {
        return rabbitsCaught;
    }

    // ---- the war dance

    /** Hops and twists about with its back arched, chuckling. */
    public void warDance() {
        danceTicks = DANCE_TIME;
        level().broadcastEntityEvent(this, DANCE_EVENT);
        playSound(Ferrets.FERRET_AMBIENT.get(), getSoundVolume(), getVoicePitch() * 1.1F);
    }

    public boolean isDancing() {
        return danceTicks > 0;
    }

    /** How far through its war dance it is, 0 to 1, or 0 when it isn't dancing. */
    public float getDance(float partialTick) {
        return danceTicks > 0 ? 1.0F - Math.max(0.0F, danceTicks - partialTick) / DANCE_TIME : 0.0F;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == DANCE_EVENT) {
            danceTicks = DANCE_TIME;
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (danceTicks > 0) {
            danceTicks--;
            if (!level().isClientSide && onGround() && danceTicks % 10 == 5) {
                // A little sideways hop.
                float yaw = getYRot() * ((float) Math.PI / 180F) + (danceTicks % 20 < 10 ? 1.4F : -1.4F);
                setDeltaMovement(getDeltaMovement().add(-Math.sin(yaw) * 0.12, 0.25, Math.cos(yaw) * 0.12));
            }
        }
        if (!level().isClientSide) {
            if (mode == Mode.WORK && home == null) {
                setHome(blockPosition()); // one summoned already working
            }
            if (tickCount % 200 == 0) {
                long now = level().getGameTime();
                ignored.values().removeIf(until -> until < now);
            }
        }
    }

    // ---- players

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof FerretBoxItem) {
            return InteractionResult.PASS; // the box picks it up
        }
        if (level().isClientSide && !(isBaby() && isFood(held))) {
            boolean handled = isOwnedBy(player) || isTame() || held.is(Ferrets.FOOD) && !isTame();
            return handled ? InteractionResult.CONSUME : InteractionResult.PASS;
        }
        if (!isTame()) {
            if (held.is(Ferrets.FOOD)) {
                held.consume(1, player);
                tryToTame(player);
                return InteractionResult.SUCCESS;
            }
            return super.mobInteract(player, hand);
        }
        if (isFood(held) && getHealth() < getMaxHealth()) {
            FoodProperties food = held.getFoodProperties(this);
            heal(food != null ? 2.0F * food.nutrition() : 2.0F);
            held.consume(1, player);
            gameEvent(GameEvent.EAT);
            warDance();
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (result.consumesAction() || !isOwnedBy(player)) {
            return result;
        }
        if (player.isSecondaryUseActive()) {
            player.displayClientMessage(status(), true);
        } else {
            setMode(mode.next());
            player.displayClientMessage(modeMessage(), true);
        }
        return InteractionResult.SUCCESS_NO_ITEM_USED;
    }

    private void tryToTame(Player player) {
        if (random.nextInt(3) == 0 && !EventHooks.onAnimalTame(this, player)) {
            tameBy(player);
            setMode(Mode.SIT);
            level().broadcastEntityEvent(this, (byte) 7);
            player.displayClientMessage(Component.translatable("ferret.reikosfarming.tamed", getDisplayName()), true);
        } else {
            level().broadcastEntityEvent(this, (byte) 6);
        }
    }

    /** Makes it {@code player}'s, as taming or buying it does. */
    public void tameBy(Player player) {
        tame(player);
        ignored.clear();
    }

    /** What it says when told to stay, follow or work. */
    public Component modeMessage() {
        return switch (mode) {
            case SIT -> Component.translatable("ferret.reikosfarming.mode.sit", getDisplayName());
            case FOLLOW -> Component.translatable("ferret.reikosfarming.mode.follow", getDisplayName());
            case WORK -> isBaby() ? Component.translatable("ferret.reikosfarming.mode.work_kit", getDisplayName())
                    : Component.translatable("ferret.reikosfarming.mode.work", getDisplayName(), Ferrets.fieldRadius());
        };
    }

    /** How its hunting has gone: what's left in its field, and what it has caught. */
    public Component status() {
        Component caught = Component.translatable("ferret.reikosfarming.status.caught", miceCaught, rabbitsCaught);
        if (!isWorking()) {
            if (mode == Mode.WORK && isLeashed()) {
                return Component.translatable("ferret.reikosfarming.status.leashed", getDisplayName(), caught);
            }
            return Component.translatable("ferret.reikosfarming.status.idle", modeMessage(), caught);
        }
        int mice = 0;
        int rabbits = 0;
        for (LivingEntity mob : preyInField()) {
            if (mob instanceof MouseEntity) {
                mice++;
            } else {
                rabbits++;
            }
        }
        Component field = mice + rabbits == 0 ? Component.translatable("ferret.reikosfarming.status.clear")
                : Component.translatable("ferret.reikosfarming.status.prey", mice, rabbits);
        return Component.translatable("ferret.reikosfarming.status", getDisplayName(), field, caught);
    }

    /** Its owner, known by name even while they're away. */
    @Override
    public boolean isOwnedBy(LivingEntity entity) {
        return getOwnerUUID() != null && getOwnerUUID().equals(entity.getUUID());
    }

    // ---- leads

    /** Where the lead comes off is its new spot, so a player can lead a working ferret to another field. */
    @Override
    public void dropLeash(boolean broadcastPacket, boolean dropLeash) {
        boolean wasLeashed = isLeashed();
        super.dropLeash(broadcastPacket, dropLeash);
        if (wasLeashed && !isLeashed() && !level().isClientSide && !isRemoved() && mode == Mode.WORK) {
            setHome(blockPosition());
        }
    }

    // ---- coats, breeding and spawning

    public Coat getCoat() {
        return Coat.byId(entityData.get(DATA_COAT));
    }

    public void setCoat(Coat coat) {
        entityData.set(DATA_COAT, coat.ordinal());
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Ferrets.FOOD);
    }

    @Override
    public boolean canMate(Animal other) {
        return other != this && isTame() && other instanceof FerretEntity ferret && ferret.isTame() && !ferret.isInSittingPose()
                && isInLove() && ferret.isInLove();
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        FerretEntity kit = Ferrets.ENTITY.get().create(level);
        if (kit != null && otherParent instanceof FerretEntity other) {
            // Kits take after one parent; two albinos only ever have albino kits.
            boolean albinos = getCoat() == Coat.ALBINO && other.getCoat() == Coat.ALBINO;
            kit.setCoat(albinos ? Coat.ALBINO : random.nextInt(10) == 0 ? Coat.wild(random) : random.nextBoolean() ? getCoat() : other.getCoat());
            if (isTame()) {
                kit.setOwnerUUID(getOwnerUUID());
                kit.setTame(true, true);
                kit.mode = Mode.FOLLOW;
            }
        }
        return kit;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setCoat(Coat.wild(level.getRandom()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    /** A working ferret stays at its post: it doesn't hop to its owner when they wander off. */
    @Override
    public boolean shouldTryTeleportToOwner() {
        return mode == Mode.FOLLOW && super.shouldTryTeleportToOwner();
    }

    // ---- the rest

    /** Light on its feet: it doesn't trample farmland. */
    @Override
    public boolean canTrample(BlockState state, BlockPos pos, float fallDistance) {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && isInSittingPose() && random.nextInt(200) == 0) {
            level().addParticle(ParticleTypes.WHITE_ASH, getX(), getY() + 0.4, getZ(), 0.0, 0.02, 0.0);
        }
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isInSittingPose() ? null : Ferrets.FERRET_AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return Ferrets.FERRET_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Ferrets.FERRET_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.WOLF_STEP, 0.08F, 1.6F);
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", getCoat().getSerializedName());
        tag.putString("Mode", mode.getSerializedName());
        if (home != null) {
            tag.put("Home", NbtUtils.writeBlockPos(home));
        }
        tag.putInt("MiceCaught", miceCaught);
        tag.putInt("RabbitsCaught", rabbitsCaught);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(Coat.byName(tag.getString("Coat")));
        mode = tag.contains("Mode") ? Mode.byName(tag.getString("Mode")) : isOrderedToSit() ? Mode.SIT : Mode.FOLLOW;
        NbtUtils.readBlockPos(tag, "Home").ifPresent(this::setHome);
        if (mode != Mode.WORK) {
            clearRestriction();
        }
        miceCaught = tag.getInt("MiceCaught");
        rabbitsCaught = tag.getInt("RabbitsCaught");
    }
}
