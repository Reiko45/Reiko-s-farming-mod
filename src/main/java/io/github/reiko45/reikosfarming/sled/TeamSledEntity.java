package io.github.reiko45.reikosfarming.sled;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.reindeer.Reindeer;
import io.github.reiko45.reikosfarming.tractor.AttachmentMenu;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.wrapper.InvWrapper;

/**
 * A sled that a team of {@code T} pulls from the traces in front of it: the {@code ReindeerSledEntity Reindeer Sled} and the
 * {@code DogSledEntity Dog Sled} are both one of these, and differ in how many animals pull them, where those stand, how fast
 * they go, and how people ride.
 *
 * <p>Over snow, powder snow and ice ({@code reikosfarming:sled_glides_on}) it glides; over anything else the runners drag, and it
 * goes at a third of the speed. A sick animal won't pull. The team climbs a block at a time, and stops short of a wall. The team
 * ride along as its passengers: it places them in front of it each tick, on the ground there. Like a boat, a sled with a driver
 * moves on the driver's computer.
 */
public abstract class TeamSledEntity<T extends Animal> extends Entity {
    /** How high a step its team (and it) climbs, and how far down its team looks for the ground ahead. */
    public static final double CLIMB = 1.0;
    public static final double DROP = 1.5;
    /** How fast it drags over ground that isn't snow or ice, as a share of its speed over snow. */
    public static final double DRAG_SHARE = 1.0 / 3.0;
    /** How much faster it gets each tick its driver urges the team on, in blocks a tick. */
    public static final double ACCELERATION = 0.015;
    /** How much slower it gets each tick its driver reins in. */
    public static final double BRAKING = 0.04;
    /** The fastest it backs up. */
    public static final double REVERSE = 0.05;
    /** How far it turns each tick its driver steers, in degrees. */
    public static final float TURN = 4.0F;
    /** How much of its speed it keeps each tick it coasts over snow, and over anything else. */
    public static final double GLIDE = 0.985;
    public static final double DRAG = 0.8;
    /** How far a player may be from an animal they're leading to hitch it. */
    public static final double LEAD_REACH = 10.0;
    /** How close a player must stay to keep its box open. */
    private static final double REACH = 5.0;
    /** How far it goes between each swish of the runners, in blocks. */
    private static final double SWISH_EVERY = 2.0;

    private final Class<T> pullers;
    private final Box box = new Box(rows() * 9);
    /** How fast it's going along the way it faces, in blocks a tick, where it's driven (backwards if negative). */
    private double speed;
    /** How far it turned this tick, in degrees: its riders turn with it. */
    private float deltaRotation;
    private int lerpSteps;
    private double lerpX;
    private double lerpY;
    private double lerpZ;
    private double lerpYRot;
    private double lerpXRot;
    /** On the client: how far it has gone since the runners last swished. */
    private double swish;

    /** A sled that takes {@code pullers} in its traces. */
    protected TeamSledEntity(EntityType<? extends TeamSledEntity<T>> type, Level level, Class<T> pullers) {
        super(type, level);
        this.pullers = pullers;
        blocksBuilding = true;
    }

    // ---- what each kind of sled decides

    /** How many animals pull it at most. */
    public abstract int teamSize();

    /** How many people it carries. */
    public abstract int seats();

    /** Rows of nine in what it carries its load in. (Asked as it's being made: its own fields aren't set yet.) */
    protected abstract int rows();

    /** The screen its load opens in. */
    protected abstract MenuType<ChestMenu> menu();

    /** Its item. */
    protected abstract Item item();

    /** Where the puller in place {@code slot} of a team of {@code count} stands, for a sled heading {@code yaw} with its middle at {@code middle}. */
    protected abstract Vec3 spotFor(int slot, int count, Vec3 middle, float yaw);

    /** Where the rider in {@code seat} of {@code count} sits (or stands), in its own frame: to its left, up, and forward. */
    protected abstract Vec3 seat(int seat, int count);

    /** The fastest its team can pull it, in blocks a tick: over snow if {@code snow}, dragging if not. */
    protected abstract double teamSpeed(boolean snow);

    /** How far ahead of its middle its traces reach, in blocks. */
    protected abstract double reachAhead();

    /** Why {@code animal} can't pull it, whatever sled it is, or null if it can. */
    @Nullable
    protected Component whyNot(T animal) {
        if (animal.isBaby()) {
            return Component.translatable("sled.reikosfarming.too_young", animal.getName());
        }
        return AnimalCare.isSick(animal) ? Component.translatable("sled.reikosfarming.too_poorly", animal.getName()) : null;
    }

    /** On the client, as it goes: {@code moved} blocks this tick. */
    protected void goingAlong(double moved) {
    }

    /** A right-click with {@code held} in hand, once hitching and unhitching have had their say. Returns whether it did something. */
    protected boolean clickedWith(Player player, ItemStack held) {
        return false;
    }

    /** What else drops when it's picked up. */
    protected List<ItemStack> fittings() {
        return List.of();
    }

    // ---- where things are

    /** The way something heading {@code yaw} faces, flat. */
    public static Vec3 forward(float yaw) {
        return Vec3.directionFromRotation(0.0F, yaw);
    }

    /** Its left, for something heading {@code yaw}, flat. */
    public static Vec3 left(float yaw) {
        float radians = yaw * Mth.DEG_TO_RAD;
        return new Vec3(Mth.cos(radians), 0.0, Mth.sin(radians));
    }

    /**
     * How high {@code entity} would stand with its middle at {@code at}, near {@code fromY}: on the ground there, up to
     * {@value #CLIMB} block higher or {@value #DROP} lower. NaN if there's no room for it there (a wall, or a ceiling too low).
     */
    public static double standY(Level level, Entity entity, Vec3 at, double fromY) {
        EntityDimensions dimensions = entity.getDimensions(entity.getPose());
        for (double up : new double[] {0.0, 0.5, CLIMB}) {
            AABB box = dimensions.makeBoundingBox(at.x, fromY + up, at.z);
            if (level.noCollision(entity, box)) {
                Vec3 fall = Entity.collideBoundingBox(entity, new Vec3(0.0, -(up + DROP), 0.0), box, level, List.of());
                return fromY + up + fall.y;
            }
        }
        return Double.NaN;
    }

    // ---- its team and riders

    /** The animals hitched to it, in their places. */
    public List<T> team() {
        List<T> team = new ArrayList<>(teamSize());
        for (Entity passenger : getPassengers()) {
            if (pullers.isInstance(passenger)) {
                team.add(pullers.cast(passenger));
            }
        }
        return team;
    }

    /** Who's sitting in it, the driver first. */
    public List<Entity> riders() {
        List<Entity> riders = new ArrayList<>(seats());
        for (Entity passenger : getPassengers()) {
            if (!pullers.isInstance(passenger)) {
                riders.add(passenger);
            }
        }
        return riders;
    }

    /** How many of its team will pull: all of them but any that are sick. */
    public int pullers() {
        int pulling = 0;
        for (T puller : team()) {
            if (!AnimalCare.isSick(puller)) {
                pulling++;
            }
        }
        return pulling;
    }

    /** The driver: whoever sat in it first, if that's a player. */
    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        List<Entity> riders = riders();
        return !riders.isEmpty() && riders.get(0) instanceof Player player ? player : null;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        if (pullers.isInstance(passenger)) {
            return team().size() < teamSize();
        }
        return riders().size() < seats();
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float partialTick) {
        List<Entity> riders = riders();
        int seat = Math.max(0, riders.indexOf(passenger));
        return seat(seat, riders.size()).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    /**
     * Its team stands in the traces in front, on the ground there (easing up and down steps), facing the way it goes, though
     * they may turn their heads a little. Its riders turn with it.
     */
    @Override
    protected void positionRider(Entity passenger, MoveFunction callback) {
        if (pullers.isInstance(passenger)) {
            T puller = pullers.cast(passenger);
            List<T> team = team();
            Vec3 at = spotFor(Math.max(0, team.indexOf(puller)), team.size(), position(), getYRot());
            double y = standY(level(), puller, at, getY());
            if (Double.isNaN(y)) {
                y = getY();
            }
            double was = puller.getY();
            if (Math.abs(y - was) < 3.0) {
                y = was + Mth.clamp(y - was, -0.6, 0.4);
            }
            callback.accept(puller, at.x, y, at.z);
            float head = Mth.clamp(Mth.wrapDegrees(puller.getYHeadRot() - puller.yBodyRot), -25.0F, 25.0F);
            puller.setYRot(getYRot());
            puller.setYBodyRot(getYRot());
            puller.setYHeadRot(getYRot() + head);
            return;
        }
        super.positionRider(passenger, callback);
        passenger.setYRot(passenger.getYRot() + deltaRotation);
        passenger.setYHeadRot(passenger.getYHeadRot() + deltaRotation);
        clampRotation(passenger);
    }

    /** A rider faces forward, more or less: they can look round to either side, but not right behind. */
    protected void clampRotation(Entity rider) {
        rider.setYBodyRot(getYRot());
        float off = Mth.wrapDegrees(rider.getYRot() - getYRot());
        float clamped = Mth.clamp(off, -105.0F, 105.0F);
        rider.yRotO += clamped - off;
        rider.setYRot(rider.getYRot() + clamped - off);
        rider.setYHeadRot(rider.getYRot());
    }

    @Override
    public void onPassengerTurned(Entity rider) {
        if (!pullers.isInstance(rider)) {
            clampRotation(rider);
        }
    }

    /** An animal taken out of the traces steps out where it stands; a rider gets out beside the sled. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        if (pullers.isInstance(passenger) && level().noCollision(passenger, passenger.getBoundingBox())) {
            return passenger.position();
        }
        return super.getDismountLocationForPassenger(passenger);
    }

    // ---- hitching

    /** Whether {@code animal} is in the traces of a sled already. */
    public static boolean isHitched(Entity animal) {
        return animal.getVehicle() instanceof TeamSledEntity<?> sled && sled.pullers.isInstance(animal);
    }

    /** The animals {@code player} is leading on leads that {@code sort} takes, nearest first. */
    protected static <M extends Animal> List<M> ledBy(Player player, Class<M> kind, Predicate<M> sort) {
        List<M> led = player.level().getEntitiesOfClass(kind, player.getBoundingBox().inflate(LEAD_REACH),
                animal -> sort.test(animal) && animal.isAlive() && !animal.isPassenger() && animal.isLeashed() && animal.getLeashHolder() == player);
        led.sort(Comparator.comparingDouble(animal -> animal.distanceToSqr(player)));
        return led;
    }

    /** The animals {@code player} is leading (or has following them) that would go in its traces, nearest first. */
    protected abstract List<T> broughtBy(Player player);

    /**
     * Hitches {@code animal} into the next place in its traces, for {@code player} (who gets back the lead it was on). Tells
     * the player either way; returns whether it's hitched.
     */
    public boolean hitch(T animal, @Nullable Player player) {
        Component refusal = isHitched(animal) ? Component.translatable("sled.reikosfarming.already", animal.getName())
                : team().size() >= teamSize() ? Component.translatable("sled.reikosfarming.full", getName()) : whyNot(animal);
        if (refusal != null) {
            if (player != null) {
                player.displayClientMessage(refusal, true);
            }
            return false;
        }
        boolean led = animal.isLeashed();
        if (led) {
            animal.dropLeash(true, false);
        }
        animal.getNavigation().stop();
        if (!animal.startRiding(this, true)) {
            if (led && player != null) {
                animal.setLeashedTo(player, true);
            }
            return false;
        }
        if (led && player != null && !player.getAbilities().instabuild && !player.getInventory().add(new ItemStack(Items.LEAD))) {
            player.drop(new ItemStack(Items.LEAD), false);
        }
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.LEASH_KNOT_PLACE, SoundSource.NEUTRAL, 1.0F, 0.9F);
        if (player != null) {
            player.displayClientMessage(Component.translatable("sled.reikosfarming.hitched", animal.getName(), getName()), true);
        }
        return true;
    }

    /** Takes {@code animal} out of the traces onto a lead from {@code lead} (in {@code player}'s hand). */
    public void unhitchOnto(T animal, Player player, ItemStack lead) {
        if (animal.getVehicle() != this) {
            return;
        }
        animal.stopRiding();
        if (animal.canHaveALeashAttachedToIt()) {
            animal.setLeashedTo(player, true);
            lead.consume(1, player);
        }
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.LEASH_KNOT_BREAK, SoundSource.NEUTRAL, 0.8F, 1.0F);
        player.displayClientMessage(Component.translatable("sled.reikosfarming.unhitched", animal.getName(), getName()), true);
    }

    // ---- going

    /** Whether its runners are on snow, powder snow or ice, where it glides. */
    public boolean onSnow() {
        if (level().getBlockState(blockPosition()).is(Reindeer.GLIDES_ON)) {
            return true; // in a layer of snow
        }
        return level().getBlockState(BlockPos.containing(getX(), getY() - 0.2, getZ())).is(Reindeer.GLIDES_ON);
    }

    /** How fast it's going along the way it faces, in blocks a tick, where it's driven. */
    public double speed() {
        return speed;
    }

    /**
     * One tick of driving, where it's driven: {@code forward} urges the team on (1), reins them in (-1) or lets it coast (0), and
     * {@code turn} steers it left (1) or right (-1). Sets how it will move this tick; it moves when it ticks.
     */
    public void drive(float forward, float turn) {
        int pullers = pullers();
        boolean snow = onSnow();
        double top = teamSpeed(snow);
        float yawBefore = getYRot();
        deltaRotation = 0.0F;
        if (pullers > 0 && turn != 0.0F) {
            deltaRotation = -Mth.clamp(turn, -1.0F, 1.0F) * TURN;
            setYRot(getYRot() + deltaRotation);
        }
        if (pullers > 0 && forward > 0.0F) {
            speed = speed < top ? Math.min(top, speed + ACCELERATION * forward) : Math.max(top, speed * 0.9);
        } else if (pullers > 0 && forward < 0.0F) {
            speed = speed > 0.0 ? Math.max(0.0, speed - BRAKING) : Math.max(-REVERSE, speed - ACCELERATION);
        } else {
            speed *= snow ? GLIDE : DRAG;
        }
        if (Math.abs(speed) < 0.002) {
            speed = 0.0;
        }
        Vec3 step = forward(getYRot()).scale(speed);
        if (teamBlocked(step, yawBefore)) {
            // The team won't walk into a wall: it stops (and doesn't swing round into one either).
            setYRot(yawBefore);
            deltaRotation = 0.0F;
            speed = 0.0;
            step = Vec3.ZERO;
        }
        double dy = getDeltaMovement().y;
        if (isInWater()) {
            // Wood floats: it bobs up, and the team flounders.
            dy = Math.min(0.06, dy + 0.08);
            speed *= 0.6;
        } else {
            dy = (onGround() ? 0.0 : dy * 0.98) - 0.04;
        }
        setDeltaMovement(step.x, dy, step.z);
    }

    /**
     * Whether moving by {@code step} (now heading as it does, having headed {@code yawBefore}) would walk its team into
     * somewhere they can't stand: a wall, or under something too low. A team that's stuck already may move out of it.
     */
    private boolean teamBlocked(Vec3 step, float yawBefore) {
        List<T> team = team();
        Vec3 here = position();
        Vec3 next = here.add(step);
        for (int slot = 0; slot < team.size(); slot++) {
            T puller = team.get(slot);
            boolean free = !Double.isNaN(standY(level(), puller, spotFor(slot, team.size(), here, yawBefore), getY()));
            if (free && Double.isNaN(standY(level(), puller, spotFor(slot, team.size(), next, getYRot()), getY()))) {
                return true;
            }
        }
        return false;
    }

    @Override
    public float maxUpStep() {
        return (float) CLIMB;
    }

    @Override
    public void tick() {
        super.tick();
        tickLerp();
        if (isControlledByLocalInstance()) {
            LivingEntity driver = getControllingPassenger();
            if (driver != null) {
                drive(driver.zza, driver.xxa);
            } else {
                drive(0.0F, 0.0F);
            }
            move(MoverType.SELF, getDeltaMovement());
            if (horizontalCollision) {
                speed *= 0.3; // a bump
            }
            if (onGround() && getDeltaMovement().y < 0.0) {
                setDeltaMovement(getDeltaMovement().multiply(1.0, 0.0, 1.0));
            }
        } else {
            setDeltaMovement(Vec3.ZERO);
            deltaRotation = 0.0F;
        }
        checkInsideBlocks();
        if (level().isClientSide()) {
            makeNoise();
        }
    }

    /** On the client: the runners swish over the snow, more often the faster it goes. */
    private void makeNoise() {
        double moved = Math.sqrt(Mth.square(getX() - xo) + Mth.square(getZ() - zo));
        if (moved < 0.02 || moved > 4.0 || isSilent()) {
            return;
        }
        boolean snow = onSnow();
        swish += moved;
        if (swish >= SWISH_EVERY) {
            swish = 0.0;
            level().playLocalSound(getX(), getY(), getZ(), snow ? SoundEvents.POWDER_SNOW_STEP : SoundEvents.GRAVEL_STEP,
                    SoundSource.NEUTRAL, snow ? 0.5F : 0.3F, 0.7F + random.nextFloat() * 0.2F, false);
        }
        goingAlong(moved);
    }

    // ---- smoothing it out on the clients that don't drive it

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYRot = yRot;
        lerpXRot = xRot;
        lerpSteps = 10;
    }

    @Override
    public double lerpTargetX() {
        return lerpSteps > 0 ? lerpX : getX();
    }

    @Override
    public double lerpTargetY() {
        return lerpSteps > 0 ? lerpY : getY();
    }

    @Override
    public double lerpTargetZ() {
        return lerpSteps > 0 ? lerpZ : getZ();
    }

    @Override
    public float lerpTargetXRot() {
        return lerpSteps > 0 ? (float) lerpXRot : getXRot();
    }

    @Override
    public float lerpTargetYRot() {
        return lerpSteps > 0 ? (float) lerpYRot : getYRot();
    }

    private void tickLerp() {
        if (isControlledByLocalInstance()) {
            lerpSteps = 0;
            syncPacketPositionCodec(getX(), getY(), getZ());
        }
        if (lerpSteps > 0) {
            lerpPositionAndRotationStep(lerpSteps, lerpX, lerpY, lerpZ, lerpYRot, lerpXRot);
            lerpSteps--;
        }
    }

    // ---- its box

    /** The box's slots. */
    public SimpleContainer box() {
        return box;
    }

    /** What hoppers and other mods' pipes see: the box, taking only what may go in it. */
    public InvWrapper itemHandler() {
        return new InvWrapper(box);
    }

    /** Anything goes in, except what can't go inside other containers: a shulker box, a sled, a wagon. */
    public static boolean mayPlace(ItemStack stack) {
        return stack.getItem().canFitInsideContainerItems();
    }

    /** Opens its box for {@code player}, in the vanilla chest screen. */
    public void open(Player player) {
        player.openMenu(new SimpleMenuProvider((id, inventory, opener) ->
                new AttachmentMenu(menu(), id, inventory, box, rows(), TeamSledEntity::mayPlace), getName()));
    }

    // ---- players

    /**
     * Right-click, bringing animals to pull it, to hitch them; with a lead, to take one out of the traces; otherwise to get on.
     * Sneak and right-click to open its box.
     */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player.isSecondaryUseActive()) {
            if (!level().isClientSide()) {
                open(player);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        ItemStack held = player.getItemInHand(hand);
        List<T> brought = broughtBy(player);
        if (!brought.isEmpty()) {
            for (T animal : brought) {
                if (team().size() >= teamSize() || !hitch(animal, player)) {
                    break;
                }
            }
            return InteractionResult.CONSUME;
        }
        List<T> team = team();
        if (held.is(Items.LEAD) && !team.isEmpty()) {
            unhitchOnto(team.get(team.size() - 1), player, held);
            return InteractionResult.CONSUME;
        }
        if (clickedWith(player, held)) {
            return InteractionResult.CONSUME;
        }
        if (player.isPassenger()) {
            return InteractionResult.PASS;
        }
        return player.startRiding(this) ? InteractionResult.CONSUME : InteractionResult.PASS;
    }

    /**
     * Picks it up as an item, with its load: into {@code player}'s inventory if there's one and there's
     * room, otherwise it drops where it is (except for a player in creative, whose inventory's full: it's just gone). Its
     * team steps out of the traces and its riders get out.
     */
    public void pickUp(@Nullable Player player) {
        if (isRemoved()) {
            return;
        }
        ejectPassengers();
        List<ItemStack> items = new ArrayList<>();
        items.add(toItem());
        items.addAll(fittings());
        for (ItemStack stack : items) {
            if (player == null || !player.getInventory().add(stack) && !player.getAbilities().instabuild) {
                spawnAtLocation(stack);
            }
        }
        playSound(SoundEvents.WOOD_BREAK, 1.0F, 0.9F);
        discard();
    }

    /** A player's hit knocks it over into an item, load and all (in creative it's just gone). */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source)) {
            return false;
        }
        if (level().isClientSide() || isRemoved()) {
            return true;
        }
        if (!(source.getEntity() instanceof Player player)) {
            return false; // explosions, mobs and the like leave it be
        }
        if (player.getAbilities().instabuild && box.isEmpty()) {
            ejectPassengers();
            playSound(SoundEvents.WOOD_BREAK, 1.0F, 0.9F);
            discard();
        } else {
            pickUp(player);
        }
        return true;
    }

    // ---- as an item

    /** Fills a new sled with the load kept in its item. */
    public void loadFromItem(ItemStack stack) {
        stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(box.getItems());
        if (stack.has(DataComponents.CUSTOM_NAME)) {
            setCustomName(stack.getHoverName());
        }
    }

    /** Its item, with its load kept inside. */
    public ItemStack toItem() {
        ItemStack stack = new ItemStack(item());
        if (!box.isEmpty()) {
            stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(box.getItems()));
        }
        if (hasCustomName()) {
            stack.set(DataComponents.CUSTOM_NAME, getCustomName());
        }
        return stack;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(item());
    }

    // ---- the rest

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected double getDefaultGravity() {
        return 0.04;
    }

    /** Its traces reach out to its team, so it's drawn while they are in view. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(reachAhead() + 0.5, 1.0, reachAhead() + 0.5);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        NonNullList<ItemStack> items = NonNullList.withSize(box.getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registryAccess());
        for (int slot = 0; slot < items.size(); slot++) {
            box.setItem(slot, items.get(slot));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        ContainerHelper.saveAllItems(tag, box.getItems(), registryAccess());
    }

    /** The box's slots: open only while the player is close by, and only for what may go in. */
    private final class Box extends SimpleContainer {
        Box(int size) {
            super(size);
        }

        @Override
        public boolean stillValid(Player player) {
            return !isRemoved() && player.canInteractWithEntity(TeamSledEntity.this, REACH);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return mayPlace(stack);
        }
    }
}
