package io.github.reiko45.reikosfarming.plough;

import io.github.reiko45.reikosfarming.pack.MillSweeps;
import io.github.reiko45.reikosfarming.tractor.AttachmentControls;
import io.github.reiko45.reikosfarming.wagon.FarmWagonEntity;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A tool a horse, donkey, mule or camel pulls about the fields on its traces (the {@code reikosfarming:plough_pullers} entity
 * tag), before there's a Farm Tractor: the {@link HorsePloughEntity Horse Plough}, the {@link HorseHarrowEntity Horse Harrow}
 * and the {@link HorseSeederEntity Horse Seeder}. This is what they have in common: hitching, following, the driver, and
 * working the ground they pass over.
 *
 * <p>Like the Farm Wagon it isn't a passenger: it follows the animal itself, dragged along behind it on its traces, so round a
 * bend it swings in after the animal. Ride the animal, or lead it on a lead, up to the tool's front and right-click the tool to
 * hitch it, or right-click the animal with the tool in hand. It's hitched raised, so it leaves the way to the field alone;
 * right-click it, or press the tractor attachment key (J) in the saddle, to set it to work, and again to raise it.
 *
 * <p>Set to work, going forward with someone riding or leading the animal, it works a strip {@link #width()} rows wide where it
 * passes (the row it's in, then the row to its right, then the row to its left, then the next ones out). The animal walks
 * {@link #drag()} slower while it works. An animal hitched to one that no one is riding or leading stands and waits; an animal
 * pulls one tool at a time, and not a Farm Wagon or a Mill Sweep as well.
 *
 * <p>Sneak and right-click it to unhitch it, and again, once it's parked, to pick it up; or hit it.
 */
public abstract class HorseImplementEntity extends Entity {
    /** How far the traces reach back from the animal's hindquarters to the tool's front, its clevis, in blocks. */
    public static final double TRACE_LENGTH = 1.0;
    /** The furthest it swings round from the way the animal faces, in degrees. */
    public static final float MAX_SWING = 60.0F;
    /** The front moving further than this in a tick is a jump (a teleport): it starts out straight behind. */
    public static final double MAX_STEP = 1.5;
    /** The animal moving further than this in a tick has gone somewhere the tool can't follow: it's left parked. */
    public static final double LOST_STEP = 8.0;
    /** How close the animal's hindquarters must be to the front of a parked tool to hitch it, in blocks. */
    public static final double HITCH_REACH = 3.0;
    /** Ticks it waits for the animal it's hitched to (once the chunks around it are loaded) before it's left parked. */
    public static final int LOST_TICKS = 20;
    /** How far forward it must go in a tick to work the ground, and the furthest a tick's travel can be. */
    public static final double MIN_MOVE = 0.02;
    public static final double MAX_MOVE = 4.0;
    /** How fast it climbs and drops after the animal, in blocks a tick. */
    private static final double CLIMB = 0.35;
    private static final double DROP = 0.6;
    /** How far a player may be from an animal they're leading to hitch it. */
    private static final double LEAD_REACH = 10.0;
    /** How much of the way between raised and at work it goes each tick, on the client. */
    private static final float RAISE_SPEED = 0.2F;
    /** How far from an animal its tool may be and still be found as its tool, in blocks. */
    private static final double FIND_REACH = 8.0;

    private static final EntityDataAccessor<Integer> DATA_PULLER = SynchedEntityData.defineId(HorseImplementEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_LOWERED = SynchedEntityData.defineId(HorseImplementEntity.class, EntityDataSerializers.BOOLEAN);

    /** The tool's own item: its wear, its enchantments and its name go with it. */
    private ItemStack item = ItemStack.EMPTY;
    @Nullable
    private UUID pullerId;
    private int lostTicks;
    /** Where it was last tick, on the server, to tell how far it went forward. */
    @Nullable
    private Vec3 lastPos;
    private int soundCooldown;
    /** Whether the driver has been told it can't work (a blunt share, an empty box), since it last could. */
    private boolean toldNotReady;
    /** On the client: how far it's raised, 0 at work to 1 raised, and how far its wheels have turned. */
    private float raise = -1.0F;
    private float raiseO;
    private float spin;
    private float spinO;

    protected HorseImplementEntity(EntityType<? extends HorseImplementEntity> type, Level level) {
        super(type, level);
    }

    // ---- what kind of tool it is

    /** The word its messages are kept under: {@code <kind>.reikosfarming.hitched}, {@code .lowered} and {@code .raised}. */
    protected abstract String kind();

    /** The item it's made from and picked up as. */
    protected abstract Item implementItem();

    /** How far its front, where the traces' whippletree hangs, is ahead of the middle of the strip it works, in blocks. */
    public abstract double noseForward();

    /** How many rows wide the strip it works is. */
    public abstract int width();

    /** How much slower the animal walks while it's at work: 0.3 is three tenths slower. */
    public abstract double drag();

    /** Whether pulling it at work is hard going, that makes the animal hungry twice as fast. */
    public boolean isHardWork() {
        return true;
    }

    /** Its wheels' radius in blocks, for turning them as it rolls, or 0 if it has none. */
    protected double wheelRadius() {
        return 0.0;
    }

    /** The sound it makes at work, and as it's set to work. */
    protected abstract SoundEvent workSound();

    /** Whether it can work now: a plough with a sharp share, a seeder with seeds in its box. */
    protected boolean ready() {
        return true;
    }

    /** What the driver is told, once, when it's set to work but can't: why not. */
    @Nullable
    protected Component notReadyMessage() {
        return null;
    }

    /** Works the ground at {@code ground} (the block under where it passes) for {@code driver}. Returns whether it did anything. */
    protected abstract boolean workAt(ServerLevel level, BlockPos ground, Player driver);

    /** After it's worked a block: a plough's share wears a little. */
    protected void worked(ServerLevel level, Player driver) {
    }

    /** Right-clicked while it's parked, by a player with no animal to hitch to it. */
    protected void parkedUse(Player player) {
        player.displayClientMessage(Component.translatable("implement.reikosfarming.parked", getName()), true);
    }

    // ---- animals and their tools

    /** The tool {@code animal} is pulling, if it's pulling one, of whatever kind. */
    @Nullable
    public static HorseImplementEntity pulledBy(Entity animal) {
        return pulledBy(animal, HorseImplementEntity.class);
    }

    /** The tool of {@code kind} that {@code animal} is pulling, if it's pulling one. */
    @Nullable
    protected static <T extends HorseImplementEntity> T pulledBy(Entity animal, Class<T> kind) {
        List<T> tools = animal.level().getEntitiesOfClass(kind, animal.getBoundingBox().inflate(FIND_REACH),
                tool -> tool.isAlive() && tool.isHitchedTo(animal));
        return tools.isEmpty() ? null : tools.get(0);
    }

    /** Whether {@code entity} can pull one: a grown horse, donkey, mule or camel, or whatever else the tag holds. */
    public static boolean canPull(@Nullable Entity entity) {
        return entity instanceof Mob mob && mob.isAlive() && mob.getType().is(HorseImplements.PULLERS) && !mob.isBaby()
                && io.github.reiko45.reikosfarming.ox.Oxen.mayWork(mob);
    }

    /**
     * Why {@code animal} can't be hitched to the tool called {@code name} ({@code tool}, if it's one that's already out), or null
     * if it can: it must be able to pull one, and not be pulling another, or a Farm Wagon, or walking a Mill Sweep.
     */
    @Nullable
    public static Component whyNot(Mob animal, @Nullable HorseImplementEntity tool, Component name) {
        Component untrained = io.github.reiko45.reikosfarming.ox.Oxen.whyNot(animal); // an ox that isn't trained to pull yet
        if (animal.getType().is(HorseImplements.PULLERS) && animal.isBaby()) {
            return Component.translatable("implement.reikosfarming.too_young", animal.getName(), name);
        } else if (untrained != null) {
            return untrained;
        } else if (!canPull(animal)) {
            return Component.translatable("implement.reikosfarming.not_a_puller", animal.getName(), name);
        }
        HorseImplementEntity other = pulledBy(animal);
        if (other != null && other != tool) {
            return Component.translatable("implement.reikosfarming.already", animal.getName(), other.getName());
        } else if (FarmWagonEntity.of(animal) != null) {
            return Component.translatable("wagon.reikosfarming.already", animal.getName());
        } else if (MillSweeps.isHitched(animal)) {
            return Component.translatable("implement.reikosfarming.at_the_sweep", animal.getName());
        }
        return null;
    }

    /** What a player is told when it's hitched to {@code animal}: how to set it to work. */
    Component hitchedMessage(Entity animal) {
        return Component.translatable(kind() + ".reikosfarming.hitched", getName(), animal.getName(),
                Component.keybind(AttachmentControls.KEY_NAME));
    }

    // ---- where it goes

    /** The way something heading {@code yaw} faces, flat. */
    public static Vec3 forward(float yaw) {
        return FarmWagonEntity.forward(yaw);
    }

    /** The way to the right of something heading {@code yaw}, flat. */
    public static Vec3 right(float yaw) {
        Vec3 forward = forward(yaw);
        return new Vec3(-forward.z, 0.0, forward.x);
    }

    /** Where its front is, the traces reaching back to it from {@code hitch} the way {@code pullerYaw} points. */
    public static Vec3 noseFor(Vec3 hitch, float pullerYaw) {
        return hitch.subtract(forward(pullerYaw).scale(TRACE_LENGTH));
    }

    /** Where it has its middle, heading {@code yaw} with its front at {@code nose}: its own position. */
    public Vec3 middleFor(Vec3 nose, float yaw) {
        return nose.subtract(forward(yaw).scale(noseForward()));
    }

    /** Where its front is, on the ground under it. */
    public Vec3 nose() {
        return position().add(forward(getYRot()).scale(noseForward()));
    }

    /**
     * Drags it round behind {@code nose} as that moves, from heading {@code yaw} with its middle at {@code middle}: it turns to
     * point at where its front has gone, never further than {@link #MAX_SWING} from {@code pullerYaw}, the way the animal faces.
     * Returns the new heading.
     */
    public static float swing(Vec3 middle, float yaw, Vec3 nose, float pullerYaw) {
        double dx = nose.x - middle.x;
        double dz = nose.z - middle.z;
        float heading = dx * dx + dz * dz < 1.0E-8 ? yaw : (float) (Mth.atan2(-dx, dz) * Mth.RAD_TO_DEG);
        float off = Mth.wrapDegrees(heading - pullerYaw);
        return pullerYaw + Mth.clamp(off, -MAX_SWING, MAX_SWING);
    }

    /**
     * Which row out from the middle the {@code row}th of the strip it works is: the middle, then one to the right, one to the
     * left, two to the right, two to the left.
     */
    public static int rowOffset(int row) {
        return row % 2 == 1 ? (row + 1) / 2 : -(row / 2);
    }

    /** Hitches it to {@code animal}, straight behind it and raised. Add it to the level after this, if it's new. */
    public void hitchTo(Mob animal) {
        pullerId = animal.getUUID();
        lostTicks = 0;
        lastPos = null;
        toldNotReady = false;
        entityData.set(DATA_PULLER, animal.getId());
        entityData.set(DATA_LOWERED, false);
        float yaw = FarmWagonEntity.pullerYaw(animal, 1.0F);
        Vec3 middle = middleFor(noseFor(FarmWagonEntity.hitchPoint(animal, 1.0F), yaw), yaw);
        moveTo(middle.x, animal.getY(), middle.z, yaw, 0.0F);
        setDeltaMovement(Vec3.ZERO);
    }

    /** Takes it off its animal and leaves it parked where it is, raised. */
    public void unhitch() {
        HorseImplements.clearDrag(puller());
        pullerId = null;
        lostTicks = 0;
        lastPos = null;
        entityData.set(DATA_PULLER, -1);
        entityData.set(DATA_LOWERED, false);
        playSound(SoundEvents.LEASH_KNOT_BREAK, 0.8F, 1.0F);
    }

    public boolean isHitched() {
        return level().isClientSide ? entityData.get(DATA_PULLER) >= 0 : pullerId != null;
    }

    public boolean isHitchedTo(Entity animal) {
        return animal.getUUID().equals(pullerId) || level().isClientSide && entityData.get(DATA_PULLER) == animal.getId();
    }

    /** The animal pulling it, if that's loaded. */
    @Nullable
    public Mob puller() {
        Entity entity;
        if (level() instanceof ServerLevel serverLevel) {
            entity = pullerId == null ? null : serverLevel.getEntity(pullerId);
        } else {
            int id = entityData.get(DATA_PULLER);
            entity = id < 0 ? null : level().getEntity(id);
        }
        return entity instanceof Mob mob && mob.isAlive() ? mob : null;
    }

    /** Whether it's set to work; otherwise it's raised. */
    public boolean isLowered() {
        return entityData.get(DATA_LOWERED);
    }

    public void setLowered(boolean lowered) {
        entityData.set(DATA_LOWERED, lowered);
        if (lowered) {
            toldNotReady = false;
        }
    }

    /** Sets it to work if it's raised, or raises it, and tells {@code player} which. Only while it's hitched. */
    public void toggle(Player player) {
        if (!isHitched()) {
            return;
        }
        setLowered(!isLowered());
        if (isLowered()) {
            playSound(workSound(), 1.0F, 0.8F);
            Component notReady = ready() ? null : notReadyMessage();
            player.displayClientMessage(notReady != null ? notReady : Component.translatable(kind() + ".reikosfarming.lowered", getName()), true);
        } else {
            playSound(SoundEvents.WOOD_PLACE, 0.8F, 0.9F);
            player.displayClientMessage(Component.translatable(kind() + ".reikosfarming.raised", getName()), true);
        }
    }

    @Override
    public void tick() {
        super.tick();
        Mob puller = puller();
        Vec3 before = position();
        if (puller != null) {
            if (!follow(puller)) {
                puller = null;
            }
        } else if (!level().isClientSide || !isHitched()) {
            parkedTick();
        }
        if (level().isClientSide) {
            clientTick(before);
            return;
        }
        if (pullerId != null && puller == null) {
            lastPos = null;
            if (pullerChunksLoaded() && ++lostTicks >= LOST_TICKS) {
                unhitch(); // its animal's gone: died, or off to another dimension
            }
            return;
        }
        lostTicks = 0;
        if (puller == null) {
            lastPos = null;
            return;
        }
        if (entityData.get(DATA_PULLER) != puller.getId()) {
            entityData.set(DATA_PULLER, puller.getId());
        }
        if (!puller.isVehicle() && !puller.isLeashed()) {
            // Nobody's driving: it stands and waits in its traces, rather than wandering off with the tool.
            puller.getNavigation().stop();
            puller.getMoveControl().setWantedPosition(puller.getX(), puller.getY(), puller.getZ(), 0.0);
        }
        updateDrag(puller);
        workPass(puller);
    }

    /**
     * Moves it along behind {@code puller}, its front on the traces and its body swinging in behind. Returns false, leaving it
     * parked, if the animal has jumped further than it can follow (a teleport).
     */
    private boolean follow(Mob puller) {
        float pullerYaw = FarmWagonEntity.pullerYaw(puller, 1.0F);
        Vec3 nose = noseFor(FarmWagonEntity.hitchPoint(puller, 1.0F), pullerYaw);
        Vec3 was = nose();
        double step = Math.sqrt(Mth.square(nose.x - was.x) + Mth.square(nose.z - was.z));
        if (step > LOST_STEP && !level().isClientSide) {
            unhitch();
            return false;
        }
        float yaw = step > MAX_STEP ? pullerYaw : swing(position(), getYRot(), nose, pullerYaw);
        Vec3 middle = middleFor(nose, yaw);
        // It climbs and drops after the animal rather than leaping with it, and stays down while the animal's in the air.
        double y = getY();
        double target = puller.getY();
        if (Math.abs(target - y) > LOST_STEP / 2 || step > MAX_STEP) {
            y = target;
        } else if (target < y) {
            y = Math.max(target, y - DROP);
        } else if (puller.onGround() || puller.isInWater()) {
            y = Math.min(target, y + CLIMB);
        }
        setPos(middle.x, y, middle.z);
        setYRot(yaw);
        setDeltaMovement(Vec3.ZERO);
        setOnGround(true);
        return true;
    }

    /** Parked: it settles onto the ground, and stays there. */
    private void parkedTick() {
        Vec3 motion = getDeltaMovement();
        if (!onGround() || motion.lengthSqr() > 1.0E-7) {
            motion = motion.add(0.0, -0.04, 0.0);
            move(MoverType.SELF, motion);
            setDeltaMovement(onGround() ? Vec3.ZERO : motion.multiply(0.6, 0.98, 0.6));
        }
    }

    /** On the client: raises it or sets it to work, a little at a time, and turns its wheels by how far it rolled. */
    private void clientTick(Vec3 before) {
        float target = isLowered() ? 0.0F : 1.0F;
        if (raise < 0.0F) {
            raise = target;
        }
        raiseO = raise;
        raise = Math.abs(target - raise) <= RAISE_SPEED ? target : raise + Math.copySign(RAISE_SPEED, target - raise);
        spinO = spin;
        Vec3 forward = forward(getYRot());
        double moved = (getX() - before.x) * forward.x + (getZ() - before.z) * forward.z;
        double radius = wheelRadius();
        if (radius > 0.0 && Math.abs(moved) < MAX_STEP) {
            spin += (float) (moved / radius);
            if (Math.abs(spin) > Mth.TWO_PI * 64.0F) {
                float wrap = Math.copySign(Mth.TWO_PI * 64.0F, spin);
                spin -= wrap;
                spinO -= wrap;
            }
        }
    }

    /** How far it's raised, 0 at work to 1 raised, for drawing it. */
    public float raised(float partialTick) {
        return raise < 0.0F ? (isLowered() ? 0.0F : 1.0F) : Mth.lerp(partialTick, raiseO, raise);
    }

    /** How far its wheels have turned, in radians, for drawing it. */
    public float spin(float partialTick) {
        return Mth.lerp(partialTick, spinO, spin);
    }

    /** Whether every chunk its animal could be in has its entities loaded, so a missing animal really is gone. */
    private boolean pullerChunksLoaded() {
        ServerLevel level = (ServerLevel) level();
        double reach = noseForward() + TRACE_LENGTH + 6.0;
        for (int dx = -1; dx <= 1; dx += 2) {
            for (int dz = -1; dz <= 1; dz += 2) {
                BlockPos corner = BlockPos.containing(getX() + dx * reach, getY(), getZ() + dz * reach);
                if (!level.areEntitiesLoaded(ChunkPos.asLong(corner))) {
                    return false;
                }
            }
        }
        return true;
    }

    /** On the client, a hitched tool places itself every tick behind its animal; the server's updates would lag. */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        if (puller() == null) {
            super.lerpTo(x, y, z, yRot, xRot, steps);
        }
    }

    /** It's drawn well beyond its box: its whippletree and traces in front, and whatever sticks out behind. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(2.0, 1.0, 2.0);
    }

    // ---- the animal's pace

    /** The animal leans into its traces, slower, while the tool's at work; with it raised the animal walks at its own pace. */
    private void updateDrag(Mob puller) {
        AttributeInstance speed = puller.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        double drag = drag() * io.github.reiko45.reikosfarming.ox.Oxen.dragShare(puller); // an ox hardly feels it
        if (!isLowered() || drag <= 0.0) {
            if (speed.hasModifier(HorseImplements.DRAG)) {
                speed.removeModifier(HorseImplements.DRAG);
            }
        } else if (!speed.hasModifier(HorseImplements.DRAG) || speed.getModifier(HorseImplements.DRAG).amount() != -drag) {
            speed.addOrUpdateTransientModifier(new AttributeModifier(HorseImplements.DRAG, -drag, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide) {
            HorseImplements.clearDrag(puller());
        }
        super.remove(reason);
    }

    // ---- working the ground

    /** The player driving {@code puller}: the one riding it, or else the one leading it on a lead. Null if there's none. */
    @Nullable
    public static Player driverOf(Mob puller) {
        if (puller.getControllingPassenger() instanceof Player rider) {
            return rider;
        }
        return puller.isLeashed() && puller.getLeashHolder() instanceof Player leader ? leader : null;
    }

    /** Works the ground it passed over since last tick, if it's set to work and the animal's driven forward. */
    private void workPass(Mob puller) {
        Vec3 now = position();
        Vec3 before = lastPos;
        lastPos = now;
        if (soundCooldown > 0) {
            soundCooldown--;
        }
        Player driver = driverOf(puller);
        if (!isLowered() || before == null || driver == null) {
            return;
        }
        Vec3 forward = forward(getYRot());
        double dx = now.x - before.x;
        double dz = now.z - before.z;
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (dx * forward.x + dz * forward.z < MIN_MOVE || distance > MAX_MOVE) {
            return; // standing still or backing up: it only works going forward
        }
        if (!ready()) {
            Component message = notReadyMessage();
            if (!toldNotReady && message != null) {
                driver.displayClientMessage(message, true);
            }
            toldNotReady = true;
            return;
        }
        toldNotReady = false;
        ServerLevel level = (ServerLevel) level();
        Vec3 right = right(getYRot());
        int width = width() + io.github.reiko45.reikosfarming.ox.Oxen.extraRows(puller); // an ox pulls a wider rig
        int steps = Math.max(1, Mth.ceil(distance / 0.5));
        LongSet seen = new LongOpenHashSet();
        int done = 0;
        for (int step = 1; step <= steps && ready(); step++) {
            double t = (double) step / steps;
            double x = Mth.lerp(t, before.x, now.x);
            double z = Mth.lerp(t, before.z, now.z);
            for (int row = 0; row < width && ready(); row++) {
                int offset = rowOffset(row);
                BlockPos ground = BlockPos.containing(x + right.x * offset, getY() - 0.5, z + right.z * offset);
                if (seen.add(ground.asLong()) && level.isLoaded(ground) && workAt(level, ground, driver)) {
                    done++;
                    worked(level, driver);
                }
            }
        }
        if (done > 0 && soundCooldown == 0) {
            level.playSound(null, getX(), getY(), getZ(), workSound(), SoundSource.BLOCKS, 0.8F, 0.85F + random.nextFloat() * 0.3F);
            soundCooldown = 4;
        }
    }

    // ---- players

    /**
     * The animal {@code player} would hitch to it: the one they're riding, if it can pull one, or else the nearest one they're
     * leading on a lead. Null if there's none.
     */
    @Nullable
    public static Mob pullerOf(Player player) {
        return FarmWagonEntity.pullerOf(player, HorseImplementEntity::canPull, LEAD_REACH);
    }

    /**
     * Hitches it to {@code animal} for {@code player}, if the animal is close enough to its front and isn't pulling anything
     * else. Tells the player either way; returns whether it's hitched.
     */
    public boolean tryHitch(Player player, Mob animal) {
        Component refusal = whyNot(animal, this, getName());
        if (refusal == null) {
            Vec3 hitch = FarmWagonEntity.hitchPoint(animal, 1.0F);
            Vec3 nose = nose();
            double distance = Math.sqrt(Mth.square(hitch.x - nose.x) + Mth.square(hitch.z - nose.z));
            if (distance > HITCH_REACH || Math.abs(hitch.y - getY()) > 1.5) {
                refusal = Component.translatable("implement.reikosfarming.too_far", animal.getName(), getName());
            }
        }
        if (refusal != null) {
            player.displayClientMessage(refusal, true);
            return false;
        }
        hitchTo(animal);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.LEASH_KNOT_PLACE, SoundSource.NEUTRAL, 1.0F, 0.9F);
        player.displayClientMessage(hitchedMessage(animal), true);
        return true;
    }

    /**
     * Right-click it, riding or leading an animal that can pull it, to hitch it; once it's hitched, right-click it to set it to
     * work or raise it. Sneak and right-click to unhitch it, or, once it's parked, to pick it up.
     */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!player.isSecondaryUseActive()) {
            if (isHitched()) {
                toggle(player);
            } else {
                Mob animal = pullerOf(player);
                if (animal != null) {
                    tryHitch(player, animal);
                } else {
                    parkedUse(player);
                }
            }
        } else if (isHitched()) {
            unhitch();
            player.displayClientMessage(Component.translatable("implement.reikosfarming.unhitched", getName()), true);
        } else {
            pickUp(player);
        }
        return InteractionResult.CONSUME;
    }

    /**
     * Picks it up as an item, its wear and all: into {@code player}'s inventory if there's one and there's room, otherwise it
     * drops where it is (except for a player in creative, whose inventory's full: it's just gone).
     */
    public void pickUp(@Nullable Player player) {
        if (isRemoved()) {
            return;
        }
        ItemStack stack = toItem();
        if (player == null || !player.getInventory().add(stack) && !player.getAbilities().instabuild) {
            spawnAtLocation(stack);
        }
        playSound(SoundEvents.WOOD_BREAK, 1.0F, 0.9F);
        discard();
    }

    /** A player's hit knocks it over into an item (in creative it's just gone). */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source)) {
            return false;
        }
        if (level().isClientSide || isRemoved()) {
            return true;
        }
        if (!(source.getEntity() instanceof Player player)) {
            return false; // explosions, mobs and the like leave it be
        }
        if (player.getAbilities().instabuild) {
            playSound(SoundEvents.WOOD_BREAK, 1.0F, 0.9F);
            discard();
        } else {
            pickUp(null);
        }
        return true;
    }

    // ---- as an item

    /** Its own item, kept inside it. */
    protected ItemStack item() {
        if (item.isEmpty()) {
            item = new ItemStack(implementItem());
        }
        return item;
    }

    /** Takes on the item it was made from: its wear, its enchantments and its name. */
    public void loadFromItem(ItemStack stack) {
        item = stack.copyWithCount(1);
        if (stack.has(DataComponents.CUSTOM_NAME)) {
            setCustomName(stack.getHoverName());
        }
    }

    /** Its item, as worn as it is now. */
    public ItemStack toItem() {
        return item().copy();
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(implementItem());
    }

    // ---- the rest

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_PULLER, -1);
        builder.define(DATA_LOWERED, false);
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

    /** The key its item is saved under: "Plough" for the plough, as it always was. */
    protected String itemTag() {
        return "Item";
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        pullerId = tag.hasUUID("Puller") ? tag.getUUID("Puller") : null;
        entityData.set(DATA_LOWERED, pullerId != null && tag.getBoolean("Lowered"));
        item = tag.contains(itemTag()) ? ItemStack.parseOptional(registryAccess(), tag.getCompound(itemTag())) : ItemStack.EMPTY;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (pullerId != null) {
            tag.putUUID("Puller", pullerId);
        }
        tag.putBoolean("Lowered", isLowered());
        tag.put(itemTag(), item().save(registryAccess()));
    }
}
