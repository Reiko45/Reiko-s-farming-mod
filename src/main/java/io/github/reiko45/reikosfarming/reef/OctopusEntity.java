package io.github.reiko45.reikosfarming.reef;

import io.github.reiko45.reikosfarming.arctic.ArcticLife;
import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import io.github.reiko45.reikosfarming.sealife.SeaBaitEntity;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;

/**
 * An octopus: eight arms full of suckers, and the cleverest thing in the sea (see {@link ReefLife}).
 *
 * <ul>
 *   <li>It takes on the colour of whatever it's sitting on ({@link #getTint}), so it's hard to see till it moves, and goes dark red
 *       when it's cross.</li>
 *   <li>Hurt, it lets out a cloud of ink that blinds whoever's in it ({@code octopusInkBlinds}) and shoots off backwards.</li>
 *   <li>It lives in an {@link OctopusPotBlock Octopus Pot}. Every so often it goes out, feels about under things round it, and comes
 *       home with something it has found ({@link ForageGoal}, {@code octopusFindChance}).</li>
 * </ul>
 */
public class OctopusEntity extends SeaAnimal {
    /** How far from its pot it forages, in blocks. */
    public static final int RANGE = 14;
    /** How long it stays in its pot between one trip and the next (and up to as long again), in ticks. */
    public static final int REST_TIME = 1800;
    /** How long it feels about in one place, in ticks, and in how many places each trip. */
    public static final int GROPE_TIME = 60;
    public static final int STOPS = 3;
    /** How far its ink spreads, in blocks, and how long it blinds you, in ticks. */
    public static final double INK_REACH = 3.5;
    public static final int INK_TIME = 80;
    /** How long it stays the colour it goes when it's cross, in ticks. */
    public static final int CROSS_TIME = 60;
    /** The colour of one that's cross, and one that isn't sitting on anything. */
    public static final int CROSS = 0x8E2A1E;
    public static final int PLAIN = 0xC0694A;

    private static final EntityDataAccessor<Integer> DATA_COLOUR = SynchedEntityData.defineId(OctopusEntity.class, EntityDataSerializers.INT);

    /** What it's doing: nothing in particular, shooting off, sitting in its pot, or feeling about under things. */
    public enum Action {
        NONE, JETTING, DENNED, GROPING
    }

    @Nullable
    private BlockPos home;
    /** Ticks till it goes out again. */
    private int restTicks = 400;
    private int crossTicks;
    /** Not saved. */
    private int trips;
    private int clouds;

    /** Client side: the colour it is just now, on its way to the one it means to be. */
    private float red = -1.0F;
    private float green;
    private float blue;

    public OctopusEntity(EntityType<? extends OctopusEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.09)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FleeGoal() {
            @Override
            public void start() {
                super.start();
                setAction(Action.JETTING);
            }

            @Override
            public void stop() {
                if (getAction() == Action.JETTING) {
                    setAction(Action.NONE);
                }
            }
        });
        goalSelector.addGoal(1, new BreedGoal(this, 1.2));
        goalSelector.addGoal(2, new ForageGoal());
        goalSelector.addGoal(3, new DenGoal());
        goalSelector.addGoal(4, new CruiseGoal(120) {
            /** Along the bottom, mostly. */
            @Nullable
            @Override
            protected Vec3 pick() {
                Vec3 spot = pickSpot(getYRot(), 120.0F, 2.0, 8.0);
                return spot == null || random.nextInt(5) == 0 ? spot : onFloor(spot);
            }
        });
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COLOUR, PLAIN);
    }

    /** The bottom under {@code spot}. */
    private Vec3 onFloor(Vec3 spot) {
        BlockPos at = BlockPos.containing(spot);
        int deep = waterUnder(level(), at, 48);
        return deep == 0 ? spot : new Vec3(spot.x, at.getY() - deep + 1.05, spot.z);
    }

    // --- What it is and what it's doing

    public Action getAction() {
        int action = actionId();
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    public void setAction(Action action) {
        setActionId(action.ordinal());
    }

    @Nullable
    public BlockPos getHome() {
        return home;
    }

    public void setHome(@Nullable BlockPos home) {
        this.home = home == null ? null : home.immutable();
    }

    /** It goes out as soon as it can. */
    public void setRestless() {
        restTicks = 0;
    }

    public int trips() {
        return trips;
    }

    public int clouds() {
        return clouds;
    }

    @Override
    protected float turnRate() {
        return 10.0F;
    }

    @Override
    protected int hungerTime() {
        return 3600;
    }

    @Override
    protected int shallowest() {
        return 1;
    }

    @Override
    protected int deepest() {
        return 40;
    }

    @Override
    public boolean eats(SeaBaitEntity.Kind kind) {
        return false;
    }

    // --- Its colour

    /** The colour it means to be. */
    public int getColour() {
        return entityData.get(DATA_COLOUR);
    }

    /** What it's sitting on, or close over: the colour of it, or {@link #PLAIN} in open water. */
    public int colourOfPlace() {
        if (getAction() == Action.DENNED && home != null) {
            return 0xB5633F; // baked clay
        }
        BlockPos at = blockPosition();
        for (int down = 0; down < 4; down++) {
            BlockPos below = at.below(down);
            BlockState state = level().getBlockState(below);
            if (state.getFluidState().isEmpty() || !state.getCollisionShape(level(), below).isEmpty()) {
                MapColor colour = state.getMapColor(level(), below);
                return colour == MapColor.NONE || colour == MapColor.WATER ? PLAIN : colour.col;
            }
        }
        return PLAIN;
    }

    /** The colour to draw it in, as it fades from one to the next. Client side. */
    public int getTint() {
        return red < 0.0F ? 0xFF000000 | getColour() : FastColor.ARGB32.color(255, (int) red, (int) green, (int) blue);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            int to = getColour();
            float pace = red < 0.0F ? 1.0F : 0.12F;
            red = Mth.lerp(pace, Math.max(0.0F, red), FastColor.ARGB32.red(to));
            green = Mth.lerp(pace, green, FastColor.ARGB32.green(to));
            blue = Mth.lerp(pace, blue, FastColor.ARGB32.blue(to));
            return;
        }
        if (crossTicks > 0) {
            crossTicks--;
        }
        if (restTicks > 0) {
            restTicks--;
        }
        if (tickCount % 10 == 0) {
            entityData.set(DATA_COLOUR, crossTicks > 0 ? CROSS : colourOfPlace());
        }
        if (tickCount % 100 == 0 && level() instanceof ServerLevel level) {
            if (home != null && level.isLoaded(home) && !level.getBlockState(home).is(ReefLife.OCTOPUS_POT.get())) {
                setHome(null);
            }
            if (home == null && !isBaby()) {
                for (BlockPos pot : Shores.blocksNear(level, ReefLife.OCTOPUS_POT_POI.getKey(), blockPosition(), RANGE)) {
                    if (OctopusPotBlock.takeIn(level, pot, this)) {
                        break;
                    }
                }
            }
        }
    }

    // --- Ink

    /** A cloud of ink: whoever's in it can't see a thing for a while, and whatever was after it forgets where it went. */
    public void ink() {
        clouds++;
        crossTicks = CROSS_TIME;
        playSound(SoundEvents.SQUID_SQUIRT, 1.0F, 0.8F);
        Vec3 middle = position().add(0.0, getBbHeight() * 0.5, 0.0);
        spray(ParticleTypes.SQUID_INK, middle, 60, 0.7, 0.5, 0.06);
        for (LivingEntity one : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(INK_REACH), found -> found != this && found.isAlive()
                && !(found instanceof OctopusEntity))) {
            if (ReefLife.inkBlinds() && one instanceof Player player && !player.isCreative() && !player.isSpectator()) {
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, INK_TIME), this);
            }
            if (one instanceof Mob mob && mob.getTarget() == this) {
                mob.setTarget(null);
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && isAlive() && isInWater() && !level().isClientSide() && source.getEntity() != null) {
            leavePot();
            if (source.getEntity() instanceof Player) {
                setTrusting(false);
            }
            ink();
            Vec3 away = position().subtract(source.getEntity().position()).normalize();
            setDeltaMovement(away.x * 0.6, 0.15, away.z * 0.6);
            hasImpulse = true;
        }
        return hurt;
    }

    // --- From the hand

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(ReefLife.OCTOPUS_FOOD);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isFood(stack)) {
            return super.mobInteract(player, hand);
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (!result.consumesAction()) {
            if (isTrusting() && !isHungry() && getHealth() >= getMaxHealth()) {
                return InteractionResult.PASS;
            }
            usePlayerItem(player, hand, stack);
            result = InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!level().isClientSide()) {
            fed();
            heal(3.0F);
            setTrusting(true);
            playSound(SoundEvents.SQUID_AMBIENT, 0.7F, 1.4F);
        }
        return result;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        OctopusEntity little = ReefLife.OCTOPUS.get().create(level);
        if (little != null) {
            little.setTrusting(true);
        }
        return little;
    }

    // --- Its pot

    /** Whether it's down in its pot. */
    public boolean isIn() {
        return home != null && position().distanceToSqr(OctopusPotBlock.inside(home)) < 0.12;
    }

    /** It's home from a trip, and leaves what it has found in the pot. Now and then it hasn't found a thing. */
    public List<ItemStack> bringHome(ServerLevel level) {
        trips++;
        fed();
        heal(2.0F);
        if (home == null || !(level.getBlockEntity(home) instanceof FindsBlockEntity pot) || random.nextDouble() >= ReefLife.octopusFindChance()) {
            return List.of();
        }
        List<ItemStack> found = ArcticLife.forage(level, this, ReefLife.OCTOPUS_FIND_LOOT);
        found.forEach(pot::leave);
        return found;
    }

    /** It hangs in its pot, or anywhere it's put; the walls of the pot are no matter to something without a bone in its body. */
    @Override
    protected void swim(Vec3 input) {
        if (getAction() == Action.DENNED && home != null) {
            Vec3 in = OctopusPotBlock.inside(home).subtract(position());
            noPhysics = true;
            move(net.minecraft.world.entity.MoverType.SELF, in.scale(0.2));
            noPhysics = false;
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        super.swim(input);
    }

    @Override
    public boolean isInWall() {
        return getAction() != Action.DENNED && super.isInWall();
    }

    @Override
    public boolean isPushable() {
        return getAction() != Action.DENNED && super.isPushable();
    }

    @Override
    public boolean requiresCustomPersistence() {
        return super.requiresCustomPersistence() || home != null;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return super.removeWhenFarAway(distanceToClosestPlayer) && home == null;
    }

    // --- Sounds

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SQUID_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SQUID_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SQUID_DEATH;
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) {
            tag.put("Home", NbtUtils.writeBlockPos(home));
        }
        tag.putInt("Rest", restTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setHome(NbtUtils.readBlockPos(tag, "Home").orElse(null));
        restTicks = tag.getInt("Rest");
    }

    // --- Goals

    /** With nothing to do, it goes home and sits in its pot, looking out over the rim. */
    private final class DenGoal extends Goal {
        private int ticks;

        DenGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return home != null && isInWater() && !isInLove() && (tickCount + getId()) % 10 < 2;
        }

        @Override
        public boolean canContinueToUse() {
            return home != null && isInWater() && !isInLove() && (getAction() == Action.DENNED || ticks < 600);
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
            if (home != null && goHome(ticks++)) {
                setAction(Action.DENNED);
            }
        }

        @Override
        public void stop() {
            leavePot();
        }
    }

    /** Up and out over the rim. */
    private void leavePot() {
        if (getAction() == Action.DENNED && home != null) {
            setAction(Action.NONE);
            Vec3 over = Vec3.atBottomCenterOf(home).add(0.0, 0.95, 0.0);
            setPos(over.x, over.y, over.z);
        }
    }

    /** Swims to over its pot, and down into it. Returns whether it's there. */
    private boolean goHome(int ticks) {
        if (home == null) {
            return false;
        }
        Vec3 over = Vec3.atBottomCenterOf(home).add(0.0, 1.05, 0.0);
        if (getAction() == Action.DENNED || position().distanceToSqr(over) < 0.45) {
            return true;
        }
        // Straight there if the way's clear, else up and over whatever's between.
        swimTo(isClearTo(over) ? over : over.add(0.0, 2.0 + ticks % 80 / 40, 0.0), 1.3);
        return false;
    }

    /** Rested, it goes out, feels about in a few places round its pot, and brings home what it finds. */
    private final class ForageGoal extends Goal {
        @Nullable
        private Vec3 stop;
        private int left;
        private int groped;
        private int ticks;

        ForageGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return home != null && restTicks <= 0 && !isBaby() && isInWater() && !isInLove() && (tickCount + getId()) % 20 < 2;
        }

        @Override
        public boolean canContinueToUse() {
            return home != null && isInWater() && ticks < 1600 && restTicks <= 0;
        }

        @Override
        public void start() {
            left = STOPS;
            groped = 0;
            ticks = 0;
            leavePot();
            stop = pickStop();
        }

        @Nullable
        private Vec3 pickStop() {
            if (home == null) {
                return null;
            }
            for (int tries = 0; tries < 8; tries++) {
                Vec3 spot = pickSpot(random.nextFloat() * 360.0F, 180.0F, 2.0, 8.0);
                if (spot != null) {
                    Vec3 floor = onFloor(spot);
                    if (home.distToCenterSqr(floor) < RANGE * RANGE && isClearTo(floor)) {
                        return floor;
                    }
                }
            }
            return null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (left > 0) {
                if (stop == null) {
                    left--;
                    stop = left > 0 ? pickStop() : null;
                    return;
                }
                if (groped == 0 && position().distanceToSqr(stop) > 0.6) {
                    swimTo(stop, 1.1);
                    if (ticks % 200 == 199) {
                        stop = pickStop();
                    }
                    return;
                }
                setAction(Action.GROPING);
                if (groped++ % 12 == 0 && level() instanceof ServerLevel level) {
                    level.sendParticles(ParticleTypes.BUBBLE, getX(), getY() + 0.1, getZ(), 4, 0.4, 0.05, 0.4, 0.02);
                }
                if (groped >= GROPE_TIME) {
                    groped = 0;
                    left--;
                    setAction(Action.NONE);
                    stop = left > 0 ? pickStop() : null;
                }
                return;
            }
            if (goHome(ticks) && level() instanceof ServerLevel level) {
                bringHome(level);
                restTicks = REST_TIME + random.nextInt(REST_TIME);
                setAction(Action.DENNED);
            }
        }

        @Override
        public void stop() {
            if (getAction() == Action.GROPING) {
                setAction(Action.NONE);
            }
            if (restTicks <= 0) {
                restTicks = REST_TIME / 2;
            }
        }
    }
}
