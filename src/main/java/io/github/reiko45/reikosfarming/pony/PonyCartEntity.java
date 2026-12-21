package io.github.reiko45.reikosfarming.pony;

import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.tractor.AttachmentMenu;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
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
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.wrapper.InvWrapper;

/**
 * A Pony Cart: a little two-wheeled cart with a bench for two, a box behind it that holds a row of nine, and a pair of shafts
 * reaching forward for a pony to stand between.
 *
 * <ul>
 *   <li>Lead a tame, grown pony up to it on a lead and right-click it to put the pony in the shafts; right-click a pony with a
 *       cart in hand to set a new cart behind it. A lead on the cart (or on the pony) takes the pony out again.</li>
 *   <li>Right-click to sit in it: the first to sit drives, steering like a boat. It goes as fast as its pony trots:
 *       {@code ponyCartSpeed} behind a pony of average speed, faster behind a quick (or happy) one, and a quarter faster again
 *       behind a Shetland, the strongest pony for its size. A sick pony won't pull. The pony climbs a block at a time, and stops
 *       short of a wall.</li>
 *   <li>Sneak and right-click it to open its box; hoppers and pipes fill and empty it too.</li>
 *   <li>Hit it to pick it up: its pony steps out of the shafts, and it keeps its load in the item.</li>
 * </ul>
 *
 * <p>The pony rides along as its passenger: it places it in front of it each tick, on the ground there, and its legs keep pace
 * with it ({@link PonyEntity#rideTick}). Like a boat, a cart with a driver moves on the driver's computer.
 */
public class PonyCartEntity extends Entity {
    /** How many people it seats. */
    public static final int SEATS = 2;
    /** Rows of nine in its box. */
    public static final int ROWS = 1;
    /** How far ahead of its middle its pony stands, in blocks. */
    public static final double PONY_AHEAD = 1.45;
    /** How high its bench is, where a rider sits, and how far ahead of its middle. */
    public static final double SEAT_HEIGHT = 0.8;
    public static final double SEAT_FORWARD = 0.0;
    /** How far to either side of the middle each of two riders sits. */
    public static final double SEAT_SIDE = 0.28;
    /** How high a step its pony (and it) climbs, and how far down its pony looks for the ground ahead. */
    public static final double CLIMB = 1.0;
    public static final double DROP = 1.5;
    /** A pony's speed (its movement speed) that pulls the cart at exactly {@code ponyCartSpeed}: about the middle of a pony's. */
    public static final double AVERAGE_PONY_SPEED = 0.19;
    /** The slowest and the fastest share of {@code ponyCartSpeed} a pony's own speed makes it go. */
    public static final double SLOWEST_SHARE = 0.75;
    public static final double FASTEST_SHARE = 1.3;
    /** How much faster it gets each tick its driver urges the pony on, in blocks a tick. */
    public static final double ACCELERATION = 0.012;
    /** How much slower it gets each tick its driver reins in. */
    public static final double BRAKING = 0.04;
    /** The fastest it backs up. */
    public static final double REVERSE = 0.05;
    /** How far it turns each tick its driver steers, in degrees. */
    public static final float TURN = 5.0F;
    /** How much of its speed it keeps each tick it rolls on with nobody urging the pony. */
    public static final double ROLL = 0.85;
    /** How far a player may be from a pony they're leading to hitch it. */
    public static final double LEAD_REACH = 10.0;
    /** The wheels' radius, in blocks: how far it goes for each turn of them. */
    public static final double WHEEL_RADIUS = 0.44;
    /** How close a player must stay to keep its box open. */
    private static final double REACH = 5.0;
    /** How far it goes between each rattle of the wheels, in blocks. */
    private static final double RATTLE_EVERY = 1.6;

    private final Box box = new Box(ROWS * 9);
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
    /** On the client: how far its wheels have turned, in radians, last tick and now, and how far since the wheels rattled. */
    public float wheelTurnO;
    public float wheelTurn;
    private double rattle;

    public PonyCartEntity(EntityType<? extends PonyCartEntity> type, Level level) {
        super(type, level);
        blocksBuilding = true;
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

    /** Where its pony stands, for a cart heading {@code yaw} with its middle at {@code middle}: straight ahead, in the shafts. */
    public static Vec3 ponySpot(Vec3 middle, float yaw) {
        return middle.add(forward(yaw).scale(PONY_AHEAD));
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

    // ---- its pony and riders

    /** The pony in its shafts, or null. */
    @Nullable
    public PonyEntity pony() {
        for (Entity passenger : getPassengers()) {
            if (passenger instanceof PonyEntity pony) {
                return pony;
            }
        }
        return null;
    }

    /** Who's sitting in it, the driver first. */
    public List<Entity> riders() {
        List<Entity> riders = new ArrayList<>(SEATS);
        for (Entity passenger : getPassengers()) {
            if (!(passenger instanceof PonyEntity)) {
                riders.add(passenger);
            }
        }
        return riders;
    }

    /** Whether its pony will pull: there is one, and it isn't sick. */
    public boolean pulling() {
        PonyEntity pony = pony();
        return pony != null && !AnimalCare.isSick(pony);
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
        if (passenger instanceof PonyEntity) {
            return pony() == null;
        }
        return riders().size() < SEATS;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float partialTick) {
        List<Entity> riders = riders();
        int seat = Math.max(0, riders.indexOf(passenger));
        double side = riders.size() < 2 ? 0.0 : seat == 0 ? SEAT_SIDE : -SEAT_SIDE;
        return new Vec3(side, SEAT_HEIGHT, SEAT_FORWARD).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    /**
     * Its pony stands in the shafts in front, on the ground there (easing up and down steps), facing the way it goes, though it
     * may turn its head a little. Its riders sit on the bench and turn with it.
     */
    @Override
    protected void positionRider(Entity passenger, MoveFunction callback) {
        if (passenger instanceof PonyEntity pony) {
            Vec3 at = ponySpot(position(), getYRot());
            double y = standY(level(), pony, at, getY());
            if (Double.isNaN(y)) {
                y = getY();
            }
            double was = pony.getY();
            if (Math.abs(y - was) < 3.0) {
                y = was + Mth.clamp(y - was, -0.6, 0.4);
            }
            callback.accept(pony, at.x, y, at.z);
            float head = Mth.clamp(Mth.wrapDegrees(pony.getYHeadRot() - pony.yBodyRot), -25.0F, 25.0F);
            pony.setYRot(getYRot());
            pony.setYBodyRot(getYRot());
            pony.setYHeadRot(getYRot() + head);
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
        if (!(rider instanceof PonyEntity)) {
            clampRotation(rider);
        }
    }

    /** A pony taken out of the shafts steps out where it stands; a rider gets out beside the cart. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        if (passenger instanceof PonyEntity && level().noCollision(passenger, passenger.getBoundingBox())) {
            return passenger.position();
        }
        return super.getDismountLocationForPassenger(passenger);
    }

    // ---- hitching

    /** The ponies {@code player} is leading on leads that could go in a cart's shafts, nearest first. */
    public static List<PonyEntity> ledBy(Player player) {
        List<PonyEntity> led = player.level().getEntitiesOfClass(PonyEntity.class, player.getBoundingBox().inflate(LEAD_REACH),
                pony -> pony.isLeashed() && pony.getLeashHolder() == player && !pony.isHitched());
        led.sort(Comparator.comparingDouble(pony -> pony.distanceToSqr(player)));
        return led;
    }

    /** Why {@code pony} can't go in this cart's shafts, or null if it can. */
    @Nullable
    public Component whyNot(PonyEntity pony) {
        if (pony.isBaby()) {
            return Component.translatable("pony_cart.reikosfarming.too_young", pony.getName());
        }
        if (!pony.isTamed()) {
            return Component.translatable("pony_cart.reikosfarming.wild", pony.getName());
        }
        if (pony.isHitched()) {
            return Component.translatable("pony_cart.reikosfarming.already", pony.getName());
        }
        if (pony() != null) {
            return Component.translatable("pony_cart.reikosfarming.full", getName());
        }
        if (AnimalCare.isSick(pony)) {
            return Component.translatable("pony_cart.reikosfarming.too_poorly", pony.getName());
        }
        if (pony.isVehicle()) {
            return Component.translatable("pony_cart.reikosfarming.ridden", pony.getName());
        }
        return null;
    }

    /**
     * Puts {@code pony} in its shafts, for {@code player} (who gets back the lead it was on). Tells the player either way; returns
     * whether it's hitched.
     */
    public boolean hitch(PonyEntity pony, @Nullable Player player) {
        Component refusal = whyNot(pony);
        if (refusal != null) {
            if (player != null) {
                player.displayClientMessage(refusal, true);
            }
            return false;
        }
        boolean led = pony.isLeashed();
        if (led) {
            pony.dropLeash(true, false);
        }
        pony.getNavigation().stop();
        if (!pony.startRiding(this, true)) {
            if (led && player != null) {
                pony.setLeashedTo(player, true);
            }
            return false;
        }
        if (led && player != null && !player.getAbilities().instabuild && !player.getInventory().add(new ItemStack(Items.LEAD))) {
            player.drop(new ItemStack(Items.LEAD), false);
        }
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.LEASH_KNOT_PLACE, SoundSource.NEUTRAL, 1.0F, 0.9F);
        if (player != null) {
            player.displayClientMessage(Component.translatable("pony_cart.reikosfarming.hitched", pony.getName(), getName()), true);
        }
        return true;
    }

    /** Takes {@code pony} out of the shafts onto a lead from {@code lead} (in {@code player}'s hand). */
    public void unhitchOnto(PonyEntity pony, Player player, ItemStack lead) {
        if (pony.getVehicle() != this) {
            return;
        }
        pony.stopRiding();
        if (pony.canHaveALeashAttachedToIt()) {
            pony.setLeashedTo(player, true);
            lead.consume(1, player);
        }
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.LEASH_KNOT_BREAK, SoundSource.NEUTRAL, 0.8F, 1.0F);
        player.displayClientMessage(Component.translatable("pony_cart.reikosfarming.unhitched", pony.getName(), getName()), true);
    }

    // ---- going

    /**
     * The fastest {@code pony} pulls a cart, in blocks a tick: {@code ponyCartSpeed} for a pony of average speed, more or less as
     * it's quicker or slower ({@value #SLOWEST_SHARE} to {@value #FASTEST_SHARE} of it), and a quarter more for a Shetland. 0 for
     * no pony, or a sick one.
     */
    public static double topSpeed(@Nullable PonyEntity pony) {
        if (pony == null || AnimalCare.isSick(pony)) {
            return 0.0;
        }
        double share = Mth.clamp(pony.getAttributeValue(Attributes.MOVEMENT_SPEED) / AVERAGE_PONY_SPEED, SLOWEST_SHARE, FASTEST_SHARE);
        double top = Ponies.cartSpeed() * share;
        return pony.breed() == AnimalBreed.SHETLAND ? top * (1.0 + Ponies.SHETLAND_CART_BOOST) : top;
    }

    /** How fast it's going along the way it faces, in blocks a tick, where it's driven. */
    public double speed() {
        return speed;
    }

    /**
     * One tick of driving, where it's driven: {@code forward} urges the pony on (1), reins it in (-1) or lets it roll on (0), and
     * {@code turn} steers it left (1) or right (-1). Sets how it will move this tick; it moves when it ticks.
     */
    public void drive(float forward, float turn) {
        PonyEntity pony = pony();
        double top = topSpeed(pony);
        boolean pulls = top > 0.0;
        float yawBefore = getYRot();
        deltaRotation = 0.0F;
        if (pulls && turn != 0.0F) {
            deltaRotation = -Mth.clamp(turn, -1.0F, 1.0F) * TURN;
            setYRot(getYRot() + deltaRotation);
        }
        if (pulls && forward > 0.0F) {
            speed = speed < top ? Math.min(top, speed + ACCELERATION * forward) : Math.max(top, speed * 0.9);
        } else if (pulls && forward < 0.0F) {
            speed = speed > 0.0 ? Math.max(0.0, speed - BRAKING) : Math.max(-REVERSE, speed - ACCELERATION);
        } else {
            speed *= ROLL;
        }
        if (Math.abs(speed) < 0.002) {
            speed = 0.0;
        }
        Vec3 step = forward(getYRot()).scale(speed);
        if (ponyBlocked(pony, step, yawBefore)) {
            // The pony won't walk into a wall: it stops (and doesn't swing round into one either).
            setYRot(yawBefore);
            deltaRotation = 0.0F;
            speed = 0.0;
            step = Vec3.ZERO;
        }
        double dy = getDeltaMovement().y;
        if (isInWater()) {
            // The wheels drag in the water, and the pony wades.
            speed *= 0.5;
            dy = Math.max(-0.05, dy - 0.02);
        } else {
            dy = (onGround() ? 0.0 : dy * 0.98) - 0.04;
        }
        setDeltaMovement(step.x, dy, step.z);
    }

    /**
     * Whether moving by {@code step} (now heading as it does, having headed {@code yawBefore}) would walk its pony into somewhere
     * it can't stand: a wall, or under something too low. A pony that's stuck already may move out of it.
     */
    private boolean ponyBlocked(@Nullable PonyEntity pony, Vec3 step, float yawBefore) {
        if (pony == null) {
            return false;
        }
        Vec3 here = position();
        boolean free = !Double.isNaN(standY(level(), pony, ponySpot(here, yawBefore), getY()));
        return free && Double.isNaN(standY(level(), pony, ponySpot(here.add(step), getYRot()), getY()));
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
            turnWheels();
        }
    }

    /** On the client: the wheels turn as far as it went (backwards when it backs up), and rattle now and then. */
    private void turnWheels() {
        double dx = getX() - xo;
        double dz = getZ() - zo;
        double moved = Math.sqrt(dx * dx + dz * dz);
        wheelTurnO = wheelTurn;
        if (moved < 0.005 || moved > 4.0) {
            return;
        }
        double along = dx * forward(getYRot()).x + dz * forward(getYRot()).z;
        wheelTurn += (float) (Math.signum(along) * moved / WHEEL_RADIUS);
        if (wheelTurn > Mth.TWO_PI * 100.0F || wheelTurn < -Mth.TWO_PI * 100.0F) {
            wheelTurn = Mth.wrapDegrees(wheelTurn * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
            wheelTurnO = wheelTurn;
        }
        rattle += moved;
        if (rattle >= RATTLE_EVERY && !isSilent()) {
            rattle = 0.0;
            level().playLocalSound(getX(), getY(), getZ(), SoundEvents.WOOD_STEP, SoundSource.NEUTRAL, 0.25F,
                    0.7F + random.nextFloat() * 0.2F, false);
        }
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

    /** Anything goes in, except what can't go inside other containers: a shulker box, a cart, a wagon. */
    public static boolean mayPlace(ItemStack stack) {
        return stack.getItem().canFitInsideContainerItems();
    }

    /** Opens its box for {@code player}, in the vanilla chest screen. */
    public void open(Player player) {
        player.openMenu(new SimpleMenuProvider((id, inventory, opener) ->
                new AttachmentMenu(MenuType.GENERIC_9x1, id, inventory, box, ROWS, PonyCartEntity::mayPlace), getName()));
    }

    // ---- players

    /**
     * Right-click, leading a pony on a lead, to put it in the shafts; with a lead, to take the pony out; otherwise to sit in it.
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
        List<PonyEntity> led = ledBy(player);
        if (!led.isEmpty() && pony() == null) {
            hitch(led.get(0), player);
            return InteractionResult.CONSUME;
        }
        PonyEntity pony = pony();
        if (held.is(Items.LEAD) && pony != null) {
            unhitchOnto(pony, player, held);
            return InteractionResult.CONSUME;
        }
        if (player.isPassenger()) {
            return InteractionResult.PASS;
        }
        return player.startRiding(this) ? InteractionResult.CONSUME : InteractionResult.PASS;
    }

    /**
     * Picks it up as an item, with its load: into {@code player}'s inventory if there's one and there's room, otherwise it drops
     * where it is (except for a player in creative, whose inventory's full: it's just gone). Its pony steps out of the shafts and
     * its riders get out.
     */
    public void pickUp(@Nullable Player player) {
        if (isRemoved()) {
            return;
        }
        ejectPassengers();
        ItemStack stack = toItem();
        if (player == null || !player.getInventory().add(stack) && !player.getAbilities().instabuild) {
            spawnAtLocation(stack);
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

    /** Fills a new cart with the load kept in its item. */
    public void loadFromItem(ItemStack stack) {
        stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(box.getItems());
        if (stack.has(DataComponents.CUSTOM_NAME)) {
            setCustomName(stack.getHoverName());
        }
    }

    /** Its item, with its load kept inside. */
    public ItemStack toItem() {
        ItemStack stack = new ItemStack(Ponies.CART_ITEM.get());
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
        return new ItemStack(Ponies.CART_ITEM.get());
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

    /** Its shafts reach out to its pony, so it's drawn while the pony is in view. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(PONY_AHEAD + 0.5, 1.0, PONY_AHEAD + 0.5);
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
            return !isRemoved() && player.canInteractWithEntity(PonyCartEntity.this, REACH);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return mayPlace(stack);
        }
    }
}
