package io.github.reiko45.reikosfarming.smallhunter;

import io.github.reiko45.reikosfarming.coop.NestingBoxBlockEntity;
import io.github.reiko45.reikosfarming.critter.NightCritter;
import io.github.reiko45.reikosfarming.critter.RaccoonEntity;
import io.github.reiko45.reikosfarming.critter.WayThere;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * A weasel: long, low, quick, and the end of any mouse. See {@link SmallHunters}.
 *
 * <ul>
 *   <li>It makes its home by a pile of Firewood ({@link SmallHunters#WEASEL_HOMES}), sleeps there through the middle of the day, and is
 *       about from late afternoon till the morning's getting on. No mouse moves into a store within {@code weaselRadius} blocks of
 *       it.</li>
 *   <li>It hunts the mice and rabbits that are about already: it does its war dance in front of one, leaping and twisting till its prey
 *       can only stare, and pounces.</li>
 *   <li>It does love an egg, and carries one home from a Nesting Box it can get at, one a night. Feed it and it leaves them be that
 *       night; a box behind a shut gate is safe.</li>
 *   <li>In the snow it's an ermine: white all over, but for the black tip of its tail.</li>
 * </ul>
 */
public class WeaselEntity extends NightCritter {
    /** How far it looks for a woodpile to live by. */
    public static final int HOME_SEARCH = 14;
    /** How close it comes before it dances, how long for, and from how close it pounces. */
    public static final double DANCE_DISTANCE = 4.0;
    public static final int DANCE_TIME = 60;
    /** How long it rests between hunts, in ticks. */
    public static final int HUNT_REST = 1200;
    /** How close it has to be to a Nesting Box to get an egg out, and how long that takes. */
    public static final double BOX_REACH = 1.5;
    public static final int EGG_TIME = 40;
    /** How long it takes over an egg, in ticks. */
    public static final int EAT_TIME = 60;

    private static final EntityDataAccessor<Boolean> DATA_DANCING = SynchedEntityData.defineId(WeaselEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<ItemStack> DATA_CARRIED = SynchedEntityData.defineId(WeaselEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final List<String> COATS = List.of("brown", "ermine");
    public static final int BROWN = 0;
    public static final int ERMINE = 1;

    @Nullable
    private BlockPos home;
    private long nextHunt;
    /** The last night it had an egg, or was fed. */
    private long eggNight = Long.MIN_VALUE;
    /** How many mice and rabbits it has caught. */
    private int caught;

    public WeaselEntity(EntityType<? extends WeaselEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected void addOwnGoals(GoalSelector goals) {
        goals.addGoal(4, new CarryHomeGoal());
        goals.addGoal(4, new HuntGoal());
        goals.addGoal(5, new EggGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_DANCING, false);
        builder.define(DATA_CARRIED, ItemStack.EMPTY);
    }

    // --- Its coat

    @Override
    public List<String> variantNames() {
        return COATS;
    }

    @Override
    protected int wildVariant(RandomSource random) {
        return BROWN;
    }

    /** Born where it snows, it's white. */
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        SpawnGroupData group = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        if (level.getBiome(blockPosition()).value().coldEnoughToSnow(blockPosition())) {
            setVariant(ERMINE);
        }
        return group;
    }

    // --- Its day

    /** About from late afternoon till the morning's getting on. */
    @Override
    public boolean isOut() {
        if (level().dimensionType().hasFixedTime()) {
            return false;
        }
        long time = Math.floorMod(level().getDayTime(), 24000L);
        return time >= 10000L || time < 2500L;
    }

    /** Whether it's doing its war dance. Works on the client too. */
    public boolean isDancing() {
        return entityData.get(DATA_DANCING);
    }

    /** The egg in its mouth, or nothing. Works on the client too. */
    public ItemStack getCarried() {
        return entityData.get(DATA_CARRIED);
    }

    public void carry(ItemStack stack) {
        entityData.set(DATA_CARRIED, stack.copy());
    }

    // --- Its home

    /** The woodpile it lives by, or null. */
    @Nullable
    public BlockPos home() {
        return home;
    }

    public void setHome(@Nullable BlockPos pos) {
        home = pos == null ? null : pos.immutable();
        if (home != null) {
            setPersistenceRequired();
            restrictTo(home, Math.max(8, SmallHunters.weaselRadius()));
        } else {
            clearRestriction();
        }
    }

    @Override
    public boolean isCover(BlockPos pos) {
        return home == null ? super.isCover(pos) : isBeside(pos, home);
    }

    private static boolean isBeside(BlockPos pos, BlockPos home) {
        return pos.getY() == home.getY() && pos.distManhattan(home) == 1;
    }

    /** It beds down against its woodpile, if it can get there. */
    @Nullable
    @Override
    public BlockPos findCover() {
        if (home == null) {
            return super.findCover();
        }
        return Direction.Plane.HORIZONTAL.stream().map(home::relative)
                .filter(pos -> level().getBlockState(pos).getCollisionShape(level(), pos).isEmpty() && level().getFluidState(pos).isEmpty())
                .min(Comparator.comparingDouble(pos -> pos.distSqr(blockPosition()))).orElse(null);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level) || (tickCount + getId()) % 60 != 0) {
            return;
        }
        if (home != null && level.isLoaded(home) && !level.getBlockState(home).is(SmallHunters.WEASEL_HOMES)) {
            setHome(null); // burned, every stick
        }
        if (home == null && !isBaby()) {
            SmallHunters.weaselHomesNear(level, blockPosition(), HOME_SEARCH).stream()
                    .min(Comparator.comparingDouble(pos -> pos.distSqr(blockPosition()))).ifPresent(this::setHome);
        }
    }

    // --- Hunting

    /** How many mice and rabbits it has caught. */
    public int caught() {
        return caught;
    }

    public boolean isHunting() {
        return isOut() && !isAsleep() && !isBaby() && !isFleeing() && !isInLove() && !isPassenger() && !isLeashed() && getCarried().isEmpty()
                && SmallHunters.weaselRadius() > 0 && level().getGameTime() >= nextHunt;
    }

    /** The nearest mouse or rabbit within {@code weaselRadius} it can get to, or null. */
    @Nullable
    public LivingEntity findPrey() {
        int radius = SmallHunters.weaselRadius();
        List<LivingEntity> near = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius, 4.0, radius),
                entity -> entity != this && SmallHunters.isWeaselPrey(entity));
        near.sort(Comparator.comparingDouble(this::distanceToSqr));
        for (LivingEntity prey : near.subList(0, Math.min(4, near.size()))) {
            Path way = WayThere.plan(this, prey.blockPosition(), 0);
            if (way != null && way.canReach()) {
                return prey;
            }
        }
        return null;
    }

    /** It has {@code prey} by the neck, and that's that. */
    public void pounceOn(LivingEntity prey) {
        swing(InteractionHand.MAIN_HAND);
        playSound(SoundEvents.FOX_BITE, 0.6F, 1.5F);
        prey.hurt(damageSources().mobAttack(this), prey.getMaxHealth() * 2.0F);
        if (!prey.isAlive()) {
            caught++;
            heal(4.0F);
            nextHunt = level().getGameTime() + HUNT_REST;
        }
    }

    // --- Eggs

    /** Whether it's after an egg: a grown one, at night, that hasn't had one yet, or been fed. */
    public boolean wantsEgg() {
        return SmallHunters.weaselsTakeEggs() && level().isNight() && isOut() && !isAsleep() && !isBaby() && !isFleeing() && !isInLove()
                && !isPassenger() && !isLeashed() && getCarried().isEmpty() && eggNight != RaccoonEntity.nightOf(level());
    }

    /** It gets one egg out of {@code box}. Returns whether there was one. */
    public boolean takeEgg(NestingBoxBlockEntity box) {
        IItemHandler eggs = box.getItemHandler();
        for (int slot = 0; slot < eggs.getSlots(); slot++) {
            ItemStack egg = eggs.extractItem(slot, 1, false);
            if (!egg.isEmpty()) {
                carry(egg);
                eggNight = RaccoonEntity.nightOf(level());
                return true;
            }
        }
        return false;
    }

    /** Fed by hand, it leaves the eggs alone tonight. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        boolean food = isFood(player.getItemInHand(hand));
        InteractionResult result = super.mobInteract(player, hand);
        if (food && result.consumesAction() && !level().isClientSide()) {
            eggNight = RaccoonEntity.nightOf(level());
        }
        return result;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(SmallHunters.WEASEL_FOOD);
    }

    @Override
    public boolean isBait(ItemStack stack) {
        return stack.is(SmallHunters.WEASEL_FOOD);
    }

    /** Light as it is, it never hurts itself leaping about. */
    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void onHurt(DamageSource source) {
        super.onHurt(source);
        dropEgg();
    }

    private void dropEgg() {
        if (!getCarried().isEmpty()) {
            spawnAtLocation(getCarried());
            carry(ItemStack.EMPTY);
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);
        dropEgg();
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() ? null : SmallHunters.WEASEL_CHITTER.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SmallHunters.WEASEL_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SmallHunters.WEASEL_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.5F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.03F, 1.8F);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) {
            tag.put("Home", NbtUtils.writeBlockPos(home));
        }
        if (eggNight != Long.MIN_VALUE) {
            tag.putLong("EggNight", eggNight);
        }
        tag.putLong("NextHunt", nextHunt);
        tag.putInt("Caught", caught);
        if (!getCarried().isEmpty()) {
            tag.put("Carried", getCarried().save(registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        NbtUtils.readBlockPos(tag, "Home").ifPresentOrElse(this::setHome, () -> setHome(null));
        eggNight = tag.contains("EggNight") ? tag.getLong("EggNight") : Long.MIN_VALUE;
        nextHunt = tag.getLong("NextHunt");
        caught = tag.getInt("Caught");
        carry(ItemStack.parseOptional(registryAccess(), tag.getCompound("Carried")));
    }

    // --- Goals

    /** It runs down a mouse or a rabbit, dances in front of it, and pounces. */
    private final class HuntGoal extends Goal {
        private static final int GIVE_UP_TIME = 600;

        @Nullable
        private LivingEntity prey;
        private int ticks;
        private int danced;
        private int nextLook;

        HuntGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!isHunting() || !onGround() || --nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(30) + random.nextInt(10);
            prey = findPrey();
            return prey != null;
        }

        @Override
        public boolean canContinueToUse() {
            return prey != null && isHunting() && SmallHunters.isWeaselPrey(prey) && ticks < GIVE_UP_TIME;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            danced = 0;
        }

        @Override
        public void tick() {
            if (prey == null) {
                return;
            }
            ticks++;
            double distance = distanceTo(prey);
            if (danced < DANCE_TIME) {
                if (danced == 0 && distance > DANCE_DISTANCE || distance > DANCE_DISTANCE * 1.7 || !hasLineOfSight(prey)) {
                    entityData.set(DATA_DANCING, false);
                    getLookControl().setLookAt(prey, 30.0F, 30.0F);
                    if (ticks % 10 == 1) {
                        getNavigation().moveTo(prey, 1.35);
                    }
                    return;
                }
                dance(prey);
                return;
            }
            entityData.set(DATA_DANCING, false);
            stare(prey);
            getLookControl().setLookAt(prey, 60.0F, 60.0F);
            if (distance <= getBbWidth() * 0.5 + prey.getBbWidth() * 0.5 + 0.7) {
                pounceOn(prey);
                prey = null;
                return;
            }
            if (onGround() && distance < 3.0) {
                Vec3 to = prey.position().subtract(position()).multiply(1.0, 0.0, 1.0).normalize();
                setDeltaMovement(to.x * 0.45, 0.3, to.z * 0.45);
            } else if (ticks % 5 == 0) {
                getNavigation().moveTo(prey, 1.6);
            }
        }

        /** It leaps, twists and somersaults about in front of {@code prey}, which can't take its eyes off it. */
        private void dance(LivingEntity prey) {
            danced++;
            getNavigation().stop();
            entityData.set(DATA_DANCING, true);
            stare(prey);
            if (onGround() && danced % 3 == 1) {
                // Round about, but never further off than it started.
                Vec3 to = prey.position().subtract(position());
                double nearer = distanceTo(prey) > DANCE_DISTANCE * 0.8 ? 0.12 : distanceTo(prey) < 1.8 ? -0.12 : 0.0;
                Vec3 way = to.multiply(1.0, 0.0, 1.0).normalize();
                double side = random.nextBoolean() ? 0.16 : -0.16;
                setDeltaMovement(way.x * nearer - way.z * side, 0.34, way.z * nearer + way.x * side);
                hasImpulse = true;
                playSound(SmallHunters.WEASEL_CHITTER.get(), 0.6F, 1.1F + random.nextFloat() * 0.4F);
            }
            setYRot(getYRot() + 28.0F);
            yBodyRot = getYRot();
            yHeadRot = getYRot();
        }

        private void stare(LivingEntity prey) {
            if (prey instanceof Mob mob) {
                mob.getNavigation().stop();
                mob.getLookControl().setLookAt(WeaselEntity.this, 60.0F, 60.0F);
                Vec3 moving = mob.getDeltaMovement();
                mob.setDeltaMovement(0.0, Math.min(moving.y, 0.0), 0.0);
            }
        }

        @Override
        public void stop() {
            entityData.set(DATA_DANCING, false);
            getNavigation().stop();
            prey = null;
            nextLook = reducedTickDelay(60);
        }
    }

    /** At night it gets an egg out of a Nesting Box it can get to. */
    private final class EggGoal extends Goal {
        private final Map<Long, Long> ignored = new HashMap<>();
        @Nullable
        private BlockPos box;
        private int ticks;
        private int busy;
        private int nextLook;

        EggGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!wantsEgg() || --nextLook > 0 || !(level() instanceof ServerLevel level)) {
                return false;
            }
            nextLook = reducedTickDelay(80) + random.nextInt(20);
            ignored.values().removeIf(until -> until < level.getGameTime());
            box = SmallHunters.storesNear(level, home != null ? home : blockPosition(), Math.max(8, SmallHunters.weaselRadius()),
                            store -> store instanceof NestingBoxBlockEntity found && found.eggCount() > 0
                                    && !ignored.containsKey(store.getBlockPos().asLong()))
                    .stream().findFirst().orElse(null);
            return box != null;
        }

        @Override
        public boolean canContinueToUse() {
            return box != null && wantsEgg() && level().getBlockEntity(box) instanceof NestingBoxBlockEntity found && found.eggCount() > 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            busy = 0;
            walk();
        }

        private void walk() {
            if (box != null) {
                getNavigation().moveTo(getNavigation().createPath(box, 1), 1.2);
            }
        }

        @Override
        public void tick() {
            if (box == null) {
                return;
            }
            ticks++;
            Vec3 at = Vec3.atBottomCenterOf(box);
            boolean there = Mth.square(at.x - getX()) + Mth.square(at.z - getZ()) <= BOX_REACH * BOX_REACH && Math.abs(at.y - getY()) <= 1.6;
            if (!there) {
                busy = 0;
                if (ticks > 300) {
                    ignored.put(box.asLong(), level().getGameTime() + 2400);
                    box = null;
                } else if (ticks % 20 == 0 || getNavigation().isDone()) {
                    walk();
                }
                return;
            }
            getNavigation().stop();
            getLookControl().setLookAt(at.x, at.y + 0.4, at.z);
            if (++busy >= EGG_TIME && level().getBlockEntity(box) instanceof NestingBoxBlockEntity found && takeEgg(found)) {
                level().playSound(null, box, SoundEvents.CHICKEN_EGG, SoundSource.NEUTRAL, 0.6F, 1.3F);
                box = null; // one's enough
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
            box = null;
        }
    }

    /** An egg in its mouth, it's off home with it, and eats it there. */
    private final class CarryHomeGoal extends Goal {
        private int ticks;
        private int eating;

        CarryHomeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !getCarried().isEmpty() && !isFleeing();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            eating = 0;
            BlockPos spot = findCover();
            if (spot != null) {
                getNavigation().moveTo(getNavigation().createPath(spot, 0), 1.3);
            }
        }

        @Override
        public void tick() {
            ticks++;
            if (getCarried().isEmpty() || !getNavigation().isDone() && ticks < 400) {
                return;
            }
            getNavigation().stop();
            if (++eating % 10 == 0 && level() instanceof ServerLevel level) {
                Vec3 mouth = getEyePosition().add(getLookAngle().scale(0.4));
                level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, getCarried()), mouth.x, mouth.y, mouth.z, 4, 0.05, 0.05, 0.05, 0.03);
                playSound(SoundEvents.GENERIC_EAT, 0.3F, 1.6F);
            }
            if (eating >= EAT_TIME) {
                carry(ItemStack.EMPTY);
                heal(4.0F);
            }
        }
    }
}
