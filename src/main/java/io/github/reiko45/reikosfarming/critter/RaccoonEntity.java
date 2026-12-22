package io.github.reiko45.reikosfarming.critter;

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
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A raccoon: a stocky, grizzled grey animal with a black bandit's mask, a pointed snout, little rounded ears, nimble black
 * hands and a bushy tail ringed in black. See {@link NightCritters}.
 *
 * <ul>
 *   <li>At night it raids the farm's open stores near it ({@link OpenStores}), up to {@code raccoonRaidsPerNight} times a night:
 *       it rummages a moment, then makes off with a piece of food in its hands.</li>
 *   <li>Before it eats, it takes what it has to the water's edge, if there's water near, and dabbles it about to wash it.</li>
 *   <li>Startled while it carries something (by a dog, a player sprinting at it, or one who comes close without crouching, or
 *       a blow), it drops it and runs. Crouch, and it only eyes you.</li>
 *   <li>It's tempted by, and breeds on, sweet berries, corn, eggs and fish, and goes into a trap baited with them.</li>
 * </ul>
 */
public class RaccoonEntity extends NightCritter {
    /** How long it rummages in a store before it comes out with something, in ticks. */
    public static final int RUMMAGE_TIME = 40;
    /** How long it washes its food before it eats it, in ticks. */
    public static final int WASH_TIME = 60;
    /** How far it goes to find water to wash in, in blocks. */
    public static final int WATER_SEARCH = 8;
    /** How long it looks over its food first where there's no water, in ticks. */
    public static final int NIBBLE_TIME = 30;
    /** How close it has to get to a store, across, to reach in. */
    public static final double STORE_REACH = 1.7;

    /** What its hands are busy with: nothing, rummaging in a store, or washing its food. */
    public static final int IDLE = 0;
    public static final int RUMMAGING = 1;
    public static final int WASHING = 2;

    private static final EntityDataAccessor<Integer> DATA_BUSY = SynchedEntityData.defineId(RaccoonEntity.class, EntityDataSerializers.INT);
    private static final List<String> COATS = List.of("grey", "dark", "cinnamon");

    /** How many stores it has raided tonight, and which night that was. */
    private int raidsTonight;
    private long raidNight = Long.MIN_VALUE;
    /** How many things it has stolen, washed and eaten. Not saved. */
    private int stolen;
    private int washed;
    private int eaten;

    public RaccoonEntity(EntityType<? extends RaccoonEntity> type, Level level) {
        super(type, level);
        setCanPickUpLoot(false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected void addOwnGoals(GoalSelector goals) {
        goals.addGoal(4, new WashGoal());
        goals.addGoal(5, new RaidGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BUSY, IDLE);
    }

    @Override
    public List<String> variantNames() {
        return COATS;
    }

    /** Grey mostly, a quarter darker, and one in twenty-five a reddish-brown cinnamon. */
    @Override
    protected int wildVariant(RandomSource random) {
        int roll = random.nextInt(100);
        return roll < 4 ? 2 : roll < 29 ? 1 : 0;
    }

    /** What its hands are busy with ({@link #IDLE}, {@link #RUMMAGING} or {@link #WASHING}). Works on the client too. */
    public int getBusy() {
        return entityData.get(DATA_BUSY);
    }

    public void setBusy(int busy) {
        entityData.set(DATA_BUSY, busy);
    }

    // --- What it carries

    /** What it's carrying off in its hands, or an empty stack. */
    public ItemStack loot() {
        return getItemBySlot(EquipmentSlot.MAINHAND);
    }

    public boolean hasLoot() {
        return !loot().isEmpty();
    }

    /** It takes {@code stack} in its hands, to wash and eat. It drops it if it dies first. */
    public void takeLoot(ItemStack stack) {
        setItemSlot(EquipmentSlot.MAINHAND, stack);
        setGuaranteedDrop(EquipmentSlot.MAINHAND);
        stolen++;
    }

    /** It drops what it's carrying where it stands. Returns whether it had anything. */
    public boolean dropLoot() {
        ItemStack held = loot();
        if (held.isEmpty() || level().isClientSide()) {
            return false;
        }
        setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        spawnAtLocation(held, 0.3F);
        setBusy(IDLE);
        return true;
    }

    /** It eats what it's carrying. */
    public void eatLoot() {
        ItemStack held = loot();
        if (held.isEmpty() || !(level() instanceof ServerLevel level)) {
            return;
        }
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, held), getX(), getY() + 0.4, getZ(), 8, 0.15, 0.1, 0.15, 0.05);
        playSound(SoundEvents.FOX_EAT, 0.8F, getVoicePitch());
        setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        heal(2.0F);
        eaten++;
        setBusy(IDLE);
    }

    /** How many things it has stolen, washed and eaten. Not saved. */
    public int stolen() {
        return stolen;
    }

    public int washed() {
        return washed;
    }

    public int eaten() {
        return eaten;
    }

    /** How many more stores it raids tonight. */
    public int raidsLeft() {
        int most = NightCritters.raccoonRaidsPerNight();
        long night = nightOf(level());
        return night == raidNight ? Math.max(0, most - raidsTonight) : most;
    }

    private void countRaid() {
        long night = nightOf(level());
        if (night != raidNight) {
            raidNight = night;
            raidsTonight = 0;
        }
        raidsTonight++;
    }

    /** Which night it is: the count moves on at each dusk, so the day after a night counts as that night. */
    public static long nightOf(Level level) {
        return Math.floorDiv(level.getDayTime() + 12000L, 24000L);
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide() || (tickCount + getId()) % 5 != 0) {
            return;
        }
        LivingEntity threat = nearestThreat(SPRINT_RANGE);
        if (threat != null && !isFleeing()) {
            if (dropLoot() || random.nextInt(3) == 0) {
                playSound(NightCritters.RACCOON_HISS.get(), 1.0F, getVoicePitch());
            }
            setBusy(IDLE);
            startle(threat, FLEE_TIME);
        }
    }

    /** A blow makes it drop what it's carrying. */
    @Override
    protected void onHurt(DamageSource source) {
        dropLoot();
        super.onHurt(source);
    }

    /** Bear Spray sends it off empty-handed, and it's had enough of raiding for the night. */
    @Override
    public void repel(Vec3 from, int ticks) {
        dropLoot();
        raidNight = nightOf(level());
        raidsTonight = NightCritters.raccoonRaidsPerNight();
        super.repel(from, ticks);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand == InteractionHand.MAIN_HAND && stack.isEmpty()) {
            if (!level().isClientSide()) {
                if (player.isSecondaryUseActive()) {
                    getLookControl().setLookAt(player);
                    playSound(NightCritters.RACCOON_CHITTER.get(), 0.8F, getVoicePitch());
                    player.displayClientMessage(Component.translatable(isAsleep() ? "entity.reikosfarming.raccoon.asleep"
                            : "entity.reikosfarming.raccoon.eyes_you"), true);
                } else {
                    dropLoot();
                    playSound(NightCritters.RACCOON_HISS.get(), 1.0F, getVoicePitch());
                    player.displayClientMessage(Component.translatable("entity.reikosfarming.raccoon.hisses"), true);
                    startle(player, FLEE_TIME);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (isFood(stack) && isAsleep()) {
            setAsleep(false);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(NightCritters.RACCOON_TREATS);
    }

    @Override
    public boolean isBait(ItemStack stack) {
        return stack.is(NightCritters.RACCOON_TREATS);
    }

    /** Its hands full, it won't go after a trap's bait. */
    @Override
    public boolean wantsBait() {
        return super.wantsBait() && !hasLoot();
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() ? null : NightCritters.RACCOON_CHITTER.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return NightCritters.RACCOON_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return NightCritters.RACCOON_DEATH.get();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (raidNight != Long.MIN_VALUE) {
            tag.putLong("RaidNight", raidNight);
            tag.putInt("RaidsTonight", raidsTonight);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        raidNight = tag.contains("RaidNight") ? tag.getLong("RaidNight") : Long.MIN_VALUE;
        raidsTonight = tag.getInt("RaidsTonight");
    }

    // --- Goals

    /** At night, its hands empty, it finds an open store with food in it near it, rummages in it, and takes something. */
    private final class RaidGoal extends Goal {
        private static final int LOOK_INTERVAL = 60;
        private static final int GIVE_UP_TIME = 300;
        private static final int IGNORE_TIME = 1200;

        private final Map<Long, Long> ignored = new HashMap<>();
        @Nullable
        private BlockPos store;
        private int ticks;
        private int rummaging;
        private int nextLook;
        private boolean done;

        RaidGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isOut() || isBaby() || hasLoot() || isInLove() || isFleeing() || isPassenger() || !NightCritters.raccoonRaids()
                    || raidsLeft() <= 0 || !(level() instanceof ServerLevel level)) {
                return false;
            }
            if (--nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(LOOK_INTERVAL) + random.nextInt(20);
            long now = level.getGameTime();
            ignored.values().removeIf(until -> until < now);
            List<BlockPos> stores = OpenStores.raidableNear(level, position(), NightCritters.raccoonRaidRadius(),
                    pos -> ignored.containsKey(pos.asLong()));
            store = stores.isEmpty() ? null : stores.get(0);
            return store != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !done && store != null && isOut() && !hasLoot() && !isFleeing();
        }

        @Override
        public void start() {
            ticks = 0;
            rummaging = 0;
            done = false;
            walk();
        }

        private void walk() {
            if (store != null) {
                getNavigation().moveTo(getNavigation().createPath(store, 1), 1.1);
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (store == null || !(level() instanceof ServerLevel level)) {
                done = true;
                return;
            }
            ticks++;
            if (ticks % 20 == 0 && (!OpenStores.isOpen(level, store) || !OpenStores.hasFood(level, store))) {
                done = true; // shut, weighed down or emptied while it was on its way
                return;
            }
            Vec3 at = Vec3.atBottomCenterOf(store);
            double dx = at.x - getX();
            double dz = at.z - getZ();
            boolean there = dx * dx + dz * dz <= STORE_REACH * STORE_REACH && Math.abs(at.y - getY()) <= 2.0;
            if (!there) {
                setBusy(IDLE);
                if (ticks > GIVE_UP_TIME) {
                    ignored.put(store.asLong(), level.getGameTime() + IGNORE_TIME);
                    done = true;
                } else if (ticks % 20 == 0 || getNavigation().isDone()) {
                    walk();
                }
                return;
            }
            getNavigation().stop();
            getLookControl().setLookAt(at.x, at.y + 0.5, at.z);
            setBusy(RUMMAGING);
            if (rummaging % 10 == 0) {
                level.playSound(null, store, SoundEvents.CHISELED_BOOKSHELF_PICKUP, SoundSource.NEUTRAL, 0.5F,
                        0.8F + random.nextFloat() * 0.3F);
            }
            if (++rummaging >= RUMMAGE_TIME) {
                ItemStack food = OpenStores.steal(level, store, random);
                if (!food.isEmpty()) {
                    takeLoot(food);
                    countRaid();
                    playSound(NightCritters.RACCOON_CHITTER.get(), 0.8F, getVoicePitch());
                }
                done = true;
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
            setBusy(IDLE);
            store = null;
        }
    }

    /**
     * With food in its hands, it takes it to the water's edge if there's water near, dabbles it about to wash it and then eats
     * it; with no water, it looks it over a moment and eats it where it is.
     */
    private final class WashGoal extends Goal {
        @Nullable
        private BlockPos water;
        @Nullable
        private BlockPos bank;
        private int ticks;
        private int washing;

        WashGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return hasLoot() && !isFleeing() && !isPassenger();
        }

        @Override
        public boolean canContinueToUse() {
            return hasLoot() && !isFleeing();
        }

        @Override
        public void start() {
            ticks = 0;
            washing = 0;
            water = null;
            bank = null;
            findWater();
            if (bank != null) {
                getNavigation().moveTo(getNavigation().createPath(bank, 0), 1.0);
            }
        }

        /**
         * The nearest water within {@value #WATER_SEARCH} blocks with dry ground beside it, and where it stands on that ground:
         * on the rim of a pond sunk in the ground, or beside water lying level with it.
         */
        private void findWater() {
            Level level = level();
            BlockPos at = blockPosition();
            double best = Double.MAX_VALUE;
            for (BlockPos pos : BlockPos.betweenClosed(at.offset(-WATER_SEARCH, -3, -WATER_SEARCH), at.offset(WATER_SEARCH, 2, WATER_SEARCH))) {
                double distance = pos.distSqr(at);
                if (distance >= best || !level.getFluidState(pos).is(FluidTags.WATER)) {
                    continue;
                }
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    BlockPos beside = pos.relative(side);
                    BlockPos stand = standsBeside(level, beside) ? beside : standsBeside(level, beside.above()) ? beside.above() : null;
                    if (stand != null) {
                        water = pos.immutable();
                        bank = stand;
                        best = distance;
                        break;
                    }
                }
            }
        }

        /** Whether it can stand at {@code pos}: dry, open, on solid ground. */
        private boolean standsBeside(Level level, BlockPos pos) {
            return level.getFluidState(pos).isEmpty() && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                    && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (water == null || bank == null || ticks > 400) {
                // Nowhere to wash it (or it can't get there): it looks it over, turning it in its hands, and eats it.
                getNavigation().stop();
                setBusy(WASHING);
                if (++washing >= NIBBLE_TIME) {
                    eatLoot();
                }
                return;
            }
            Vec3 edge = Vec3.atBottomCenterOf(bank);
            if (position().distanceToSqr(edge) > 1.0 && !(isInWater() && position().distanceToSqr(Vec3.atCenterOf(water)) < 2.0)) {
                if (ticks % 20 == 0 || getNavigation().isDone()) {
                    getNavigation().moveTo(getNavigation().createPath(bank, 0), 1.0);
                }
                return;
            }
            getNavigation().stop();
            getLookControl().setLookAt(water.getX() + 0.5, water.getY() + 0.5, water.getZ() + 0.5);
            setBusy(WASHING);
            if (washing % 15 == 0 && level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.SPLASH, water.getX() + 0.5, water.getY() + 0.9, water.getZ() + 0.5, 6, 0.2, 0.05, 0.2, 0.1);
                level.playSound(null, water, SoundEvents.GENERIC_SPLASH, SoundSource.NEUTRAL, 0.2F, 1.4F + random.nextFloat() * 0.3F);
            }
            if (++washing >= WASH_TIME) {
                washed++;
                eatLoot();
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
            if (getBusy() == WASHING) {
                setBusy(IDLE);
            }
        }
    }
}
