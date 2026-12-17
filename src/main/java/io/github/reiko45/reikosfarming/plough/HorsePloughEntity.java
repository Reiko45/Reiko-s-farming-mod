package io.github.reiko45.reikosfarming.plough;

import io.github.reiko45.reikosfarming.fieldstone.StonyGround;
import io.github.reiko45.reikosfarming.pack.MillSweeps;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.tractor.AttachmentControls;
import io.github.reiko45.reikosfarming.tractor.AttachmentEntity;
import io.github.reiko45.reikosfarming.tractor.PlowEntity;
import io.github.reiko45.reikosfarming.wagon.FarmWagonEntity;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A Horse Plough: a walking plough of the old kind, an ash beam with a coulter, an iron share and a polished mouldboard under
 * it, two long handles, a little gauge wheel at the front, and a whippletree the traces run from to a horse, donkey, mule or
 * camel (the {@code reikosfarming:plough_pullers} entity tag). It breaks ground into farmland before there's a Farm Tractor.
 *
 * <p>Like the Farm Wagon it isn't a passenger: it follows the animal itself, dragged along behind it on its traces, so round a
 * bend it swings in after the animal the way a plough does. Ride the animal, or lead it on a lead, up to the plough's nose and
 * right-click the plough to hitch it, or right-click the animal with the plough in hand. It's hitched tipped up on its side,
 * so it doesn't plough up the way to the field; right-click it, or press the tractor attachment key (J) in the saddle, to set
 * the share in the ground, and again to tip it back up.
 *
 * <p>With the share in the ground, going forward with someone riding or leading the animal, it ploughs a strip
 * {@code horsePloughWidth} rows wide where it cuts (the row it's in, then the row to its right, the side its mouldboard turns the
 * soil over to, then the row to its left): grass, dirt, coarse and rooted dirt, podzol, mycelium and paths into farmland, the
 * grass and flowers on them turned under. Crops, and anything else in the way, stop it. Like any new ground it turns up stones
 * now and then. The animal leans into its traces and walks {@code horsePloughDrag} slower (a Harness makes up some of that),
 * and gets hungry twice as fast. Every block wears the share, which is kept in the plough's item: worn blunt, it ploughs no
 * more until it's mended with iron at an anvil or a Blacksmith's Forge.
 *
 * <p>An animal hitched to it that no one is riding or leading stands and waits. Sneak and right-click it to unhitch it, and
 * again, once it's parked, to pick it up.
 */
public class HorsePloughEntity extends Entity {
    /** How far the traces reach back from the animal's hindquarters to the plough's nose, its clevis, in blocks. */
    public static final double TRACE_LENGTH = 1.0;
    /** How far the nose is ahead of where it cuts, its own position: the point of the share. */
    public static final double NOSE_FORWARD = 20.0 / 16.0;
    /** The furthest it swings round from the way the animal faces, in degrees. */
    public static final float MAX_SWING = 60.0F;
    /** The nose moving further than this in a tick is a jump (a teleport): it starts out straight behind. */
    public static final double MAX_STEP = 1.5;
    /** The animal moving further than this in a tick has gone somewhere the plough can't follow: it's left parked. */
    public static final double LOST_STEP = 8.0;
    /** How close the animal's hindquarters must be to the nose of a parked plough to hitch it, in blocks. */
    public static final double HITCH_REACH = 3.0;
    /** Ticks it waits for the animal it's hitched to (once the chunks around it are loaded) before it's left parked. */
    public static final int LOST_TICKS = 20;
    /** How far forward it must go in a tick to bite into the ground, and the furthest a tick's travel can be. */
    public static final double MIN_MOVE = 0.02;
    public static final double MAX_MOVE = 4.0;
    /** The gauge wheel's radius, in blocks. */
    public static final double WHEEL_RADIUS = 3.5 / 16.0;
    /** How fast it climbs and drops after the animal, in blocks a tick. */
    private static final double CLIMB = 0.35;
    private static final double DROP = 0.6;
    /** How far a player may be from an animal they're leading to hitch it. */
    private static final double LEAD_REACH = 10.0;
    /** How much of the way between tipped up and upright it goes each tick, on the client. */
    private static final float TIP_SPEED = 0.2F;

    private static final EntityDataAccessor<Integer> DATA_PULLER = SynchedEntityData.defineId(HorsePloughEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_LOWERED = SynchedEntityData.defineId(HorsePloughEntity.class, EntityDataSerializers.BOOLEAN);

    /** The plough's own item: its share's wear, its enchantments and its name go with it. */
    private ItemStack item = ItemStack.EMPTY;
    @Nullable
    private UUID pullerId;
    private int lostTicks;
    /** Where it was last tick, on the server, to tell how far it went forward. */
    @Nullable
    private Vec3 lastPos;
    private int soundCooldown;
    /** Whether the driver has been told the share's blunt, since it was last hitched or set in the ground. */
    private boolean toldBlunt;
    /** On the client: how far it's tipped up on its side, 0 upright to 1 lying on its landside, and the wheel's turn. */
    private float tip = -1.0F;
    private float tipO;
    private float spin;
    private float spinO;

    public HorsePloughEntity(EntityType<? extends HorsePloughEntity> type, Level level) {
        super(type, level);
    }

    /** The plough {@code animal} is pulling, if it's pulling one. */
    @Nullable
    public static HorsePloughEntity of(Entity animal) {
        List<HorsePloughEntity> ploughs = animal.level().getEntitiesOfClass(HorsePloughEntity.class, animal.getBoundingBox().inflate(8.0),
                plough -> plough.isAlive() && plough.isHitchedTo(animal));
        return ploughs.isEmpty() ? null : ploughs.get(0);
    }

    /** Whether {@code entity} can pull a plough: a grown horse, donkey, mule or camel, or whatever else the tag holds. */
    public static boolean canPull(@Nullable Entity entity) {
        return entity instanceof Mob mob && mob.isAlive() && mob.getType().is(HorsePloughs.PULLERS) && !mob.isBaby();
    }

    /**
     * Why {@code animal} can't be hitched to a plough ({@code plough}, if it's one that's already out), or null if it can: it
     * must be able to pull one, and not be pulling another plough or a Farm Wagon, or walking a Mill Sweep.
     */
    @Nullable
    public static Component whyNot(Mob animal, @Nullable HorsePloughEntity plough) {
        if (animal.getType().is(HorsePloughs.PULLERS) && animal.isBaby()) {
            return Component.translatable("plough.reikosfarming.too_young", animal.getName());
        } else if (!canPull(animal)) {
            return Component.translatable("plough.reikosfarming.not_a_puller", animal.getName());
        }
        HorsePloughEntity other = of(animal);
        if (other != null && other != plough) {
            return Component.translatable("plough.reikosfarming.already", animal.getName());
        } else if (FarmWagonEntity.of(animal) != null) {
            return Component.translatable("wagon.reikosfarming.already", animal.getName());
        } else if (MillSweeps.isHitched(animal)) {
            return Component.translatable("plough.reikosfarming.at_the_sweep", animal.getName());
        }
        return null;
    }

    /** What a player is told when {@code plough} is hitched to {@code animal}: how to set it to work. */
    static Component hitchedMessage(HorsePloughEntity plough, Entity animal) {
        return Component.translatable("plough.reikosfarming.hitched", plough.getName(), animal.getName(),
                Component.keybind(AttachmentControls.KEY_NAME));
    }

    // ---- where it goes

    /** The way something heading {@code yaw} faces, flat. */
    public static Vec3 forward(float yaw) {
        return FarmWagonEntity.forward(yaw);
    }

    /** The way to the right of something heading {@code yaw}, flat: the side the mouldboard turns the soil over to. */
    public static Vec3 right(float yaw) {
        Vec3 forward = forward(yaw);
        return new Vec3(-forward.z, 0.0, forward.x);
    }

    /** Where the plough's nose is, the traces reaching back to it from {@code hitch} the way {@code pullerYaw} points. */
    public static Vec3 noseFor(Vec3 hitch, float pullerYaw) {
        return hitch.subtract(forward(pullerYaw).scale(TRACE_LENGTH));
    }

    /** Where a plough heading {@code yaw} with its nose at {@code nose} cuts: its own position. */
    public static Vec3 middleFor(Vec3 nose, float yaw) {
        return nose.subtract(forward(yaw).scale(NOSE_FORWARD));
    }

    /** Where its nose is, on the ground under it. */
    public Vec3 nose() {
        return position().add(forward(getYRot()).scale(NOSE_FORWARD));
    }

    /**
     * Drags it round behind {@code nose} as that moves, from heading {@code yaw} with its share at {@code middle}: it turns to
     * point at where its nose has gone, never further than {@link #MAX_SWING} from {@code pullerYaw}, the way the animal faces.
     * Returns the new heading.
     */
    public static float swing(Vec3 middle, float yaw, Vec3 nose, float pullerYaw) {
        double dx = nose.x - middle.x;
        double dz = nose.z - middle.z;
        float heading = dx * dx + dz * dz < 1.0E-8 ? yaw : (float) (Mth.atan2(-dx, dz) * Mth.RAD_TO_DEG);
        float off = Mth.wrapDegrees(heading - pullerYaw);
        return pullerYaw + Mth.clamp(off, -MAX_SWING, MAX_SWING);
    }

    /** Hitches it to {@code animal}, straight behind it and tipped up on its side. Add it to the level after this, if it's new. */
    public void hitchTo(Mob animal) {
        pullerId = animal.getUUID();
        lostTicks = 0;
        lastPos = null;
        toldBlunt = false;
        entityData.set(DATA_PULLER, animal.getId());
        entityData.set(DATA_LOWERED, false);
        float yaw = FarmWagonEntity.pullerYaw(animal, 1.0F);
        Vec3 middle = middleFor(noseFor(FarmWagonEntity.hitchPoint(animal, 1.0F), yaw), yaw);
        moveTo(middle.x, animal.getY(), middle.z, yaw, 0.0F);
        setDeltaMovement(Vec3.ZERO);
    }

    /** Takes it off its animal and leaves it parked where it is, lying on its side. */
    public void unhitch() {
        HorsePloughs.clearDrag(puller());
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

    /** Whether its share is in the ground, ready to plough; otherwise it's tipped up on its side. */
    public boolean isLowered() {
        return entityData.get(DATA_LOWERED);
    }

    public void setLowered(boolean lowered) {
        entityData.set(DATA_LOWERED, lowered);
        if (lowered) {
            toldBlunt = false;
        }
    }

    /** Sets the share in the ground if it's tipped up, or tips it up, and tells {@code player} which. Only while it's hitched. */
    public void toggle(Player player) {
        if (!isHitched()) {
            return;
        }
        setLowered(!isLowered());
        if (isLowered()) {
            playSound(SoundEvents.HOE_TILL, 1.0F, 0.8F);
            player.displayClientMessage(Component.translatable(isBlunt() ? "plough.reikosfarming.blunt" : "plough.reikosfarming.lowered",
                    getName()), true);
        } else {
            playSound(SoundEvents.WOOD_PLACE, 0.8F, 0.9F);
            player.displayClientMessage(Component.translatable("plough.reikosfarming.raised", getName()), true);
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
            // Nobody's driving: it stands and waits in its traces, rather than wandering off with the plough.
            puller.getNavigation().stop();
            puller.getMoveControl().setWantedPosition(puller.getX(), puller.getY(), puller.getZ(), 0.0);
        }
        updateDrag(puller);
        ploughPass(puller);
    }

    /**
     * Moves it along behind {@code puller}, its nose on the traces and its body swinging in behind. Returns false, leaving it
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

    /** On the client: tips it up or sets it upright, a little at a time, and turns the gauge wheel by how far it rolled. */
    private void clientTick(Vec3 before) {
        float target = isLowered() ? 0.0F : 1.0F;
        if (tip < 0.0F) {
            tip = target;
        }
        tipO = tip;
        tip = Math.abs(target - tip) <= TIP_SPEED ? target : tip + Math.copySign(TIP_SPEED, target - tip);
        spinO = spin;
        Vec3 forward = forward(getYRot());
        double moved = (getX() - before.x) * forward.x + (getZ() - before.z) * forward.z;
        if (Math.abs(moved) < MAX_STEP) {
            spin += (float) (moved / WHEEL_RADIUS);
            if (Math.abs(spin) > Mth.TWO_PI * 64.0F) {
                float wrap = Math.copySign(Mth.TWO_PI * 64.0F, spin);
                spin -= wrap;
                spinO -= wrap;
            }
        }
    }

    /** How far it's tipped up on its side, 0 upright with the share in the ground to 1 lying on its landside, for drawing it. */
    public float tip(float partialTick) {
        return tip < 0.0F ? (isLowered() ? 0.0F : 1.0F) : Mth.lerp(partialTick, tipO, tip);
    }

    /** How far its gauge wheel has turned, in radians, for drawing it. */
    public float spin(float partialTick) {
        return Mth.lerp(partialTick, spinO, spin);
    }

    /** Whether every chunk its animal could be in has its entities loaded, so a missing animal really is gone. */
    private boolean pullerChunksLoaded() {
        ServerLevel level = (ServerLevel) level();
        double reach = NOSE_FORWARD + TRACE_LENGTH + 6.0;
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

    /** On the client, a hitched plough places itself every tick behind its animal; the server's updates would lag. */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        if (puller() == null) {
            super.lerpTo(x, y, z, yRot, xRot, steps);
        }
    }

    /** It's drawn well beyond its little box: the handles behind, the whippletree and traces in front. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(2.0, 1.0, 2.0);
    }

    // ---- the animal's pace

    /** The animal leans into its traces, slower, while the share's in the ground; with the share up it walks at its own pace. */
    private void updateDrag(Mob puller) {
        AttributeInstance speed = puller.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        double drag = HorsePloughs.drag();
        if (!isLowered() || drag <= 0.0) {
            if (speed.hasModifier(HorsePloughs.DRAG)) {
                speed.removeModifier(HorsePloughs.DRAG);
            }
        } else if (!speed.hasModifier(HorsePloughs.DRAG) || speed.getModifier(HorsePloughs.DRAG).amount() != -drag) {
            speed.addOrUpdateTransientModifier(new AttributeModifier(HorsePloughs.DRAG, -drag, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide) {
            HorsePloughs.clearDrag(puller());
        }
        super.remove(reason);
    }

    // ---- ploughing

    /** The player driving {@code puller}: the one riding it, or else the one leading it on a lead. Null if there's none. */
    @Nullable
    public static Player driverOf(Mob puller) {
        if (puller.getControllingPassenger() instanceof Player rider) {
            return rider;
        }
        return puller.isLeashed() && puller.getLeashHolder() instanceof Player leader ? leader : null;
    }

    /** Ploughs the ground it passed over since last tick, if its share's in the ground and the animal's driven forward. */
    private void ploughPass(Mob puller) {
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
            return; // standing still or backing up: it only bites going forward
        }
        if (isBlunt()) {
            if (!toldBlunt) {
                driver.displayClientMessage(Component.translatable("plough.reikosfarming.blunt", getName()), true);
                toldBlunt = true;
            }
            return;
        }
        ServerLevel level = (ServerLevel) level();
        Vec3 right = right(getYRot());
        int width = HorsePloughs.width();
        int steps = Math.max(1, Mth.ceil(distance / 0.5));
        LongSet seen = new LongOpenHashSet();
        int turned = 0;
        for (int step = 1; step <= steps && !isBlunt(); step++) {
            double t = (double) step / steps;
            double x = Mth.lerp(t, before.x, now.x);
            double z = Mth.lerp(t, before.z, now.z);
            // The row it's in, then the one to its right (where the mouldboard throws the soil), then the one to its left.
            for (int row = 0; row < width && !isBlunt(); row++) {
                int offset = row == 0 ? 0 : row == 1 ? 1 : -1;
                BlockPos ground = BlockPos.containing(x + right.x * offset, getY() - 0.5, z + right.z * offset);
                if (seen.add(ground.asLong()) && level.isLoaded(ground) && till(level, ground, driver, this)) {
                    turned++;
                    wearShare(level, driver);
                }
            }
        }
        if (turned > 0 && soundCooldown == 0) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.HOE_TILL, SoundSource.BLOCKS, 0.8F, 0.85F + random.nextFloat() * 0.3F);
            soundCooldown = 4;
        }
    }

    /**
     * Ploughs the ground at {@code ground} into farmland for {@code driver}, turning the grass and flowers on it under, if it's
     * ground a plough breaks ({@code reikosfarming:plowable}), nothing else is in the way and the driver may change it. Like any
     * new ground, it turns up a stone now and then. Returns whether it ploughed it.
     */
    public static boolean till(ServerLevel level, BlockPos ground, Player driver, @Nullable Entity actor) {
        BlockState soil = level.getBlockState(ground);
        if (!soil.is(ModTags.Blocks.PLOWABLE)) {
            return false;
        }
        BlockPos above = ground.above();
        BlockState cover = level.getBlockState(above);
        boolean turnUnder = !cover.isAir();
        if (turnUnder && !PlowEntity.isPlowedUnder(cover)) {
            return false; // crops, saplings, anything solid: left alone
        }
        if (!AttachmentEntity.mayChange(level, ground, driver) || turnUnder && !AttachmentEntity.mayChange(level, above, driver)) {
            return false;
        }
        if (turnUnder) {
            level.setBlock(above, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        BlockState farmland = Blocks.FARMLAND.defaultBlockState();
        level.setBlock(ground, farmland, Block.UPDATE_ALL_IMMEDIATE);
        level.gameEvent(GameEvent.BLOCK_CHANGE, ground, GameEvent.Context.of(actor != null ? actor : driver, farmland));
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, soil), ground.getX() + 0.5, ground.getY() + 1.0,
                ground.getZ() + 0.5, 4, 0.3, 0.05, 0.3, 0.0);
        StonyGround.turnUp(level, ground, level.random);
        return true;
    }

    /** Wears the share a little for a block ploughed ({@code horsePloughWear}; Unbreaking spares it), but not in creative. */
    private void wearShare(ServerLevel level, Player driver) {
        double chance = HorsePloughs.wear();
        if (driver.getAbilities().instabuild || chance <= 0.0 || chance < 1.0 && random.nextDouble() >= chance) {
            return;
        }
        ItemStack share = item();
        int wear = EnchantmentHelper.processDurabilityChange(level, share, 1);
        if (wear > 0) {
            share.setDamageValue(Math.min(share.getDamageValue() + wear, share.getMaxDamage()));
        }
    }

    /** Whether its share is worn blunt: it ploughs no more until it's mended. */
    public boolean isBlunt() {
        ItemStack share = item();
        return share.isDamageableItem() && share.getDamageValue() >= share.getMaxDamage();
    }

    /** How worn its share is, 0 new to 1 blunt. */
    public float wear() {
        ItemStack share = item();
        return share.isDamageableItem() ? (float) share.getDamageValue() / share.getMaxDamage() : 0.0F;
    }

    // ---- players

    /**
     * The animal {@code player} would hitch to it: the one they're riding, if it can pull a plough, or else the nearest one
     * they're leading on a lead. Null if there's none.
     */
    @Nullable
    public static Mob pullerOf(Player player) {
        return FarmWagonEntity.pullerOf(player, HorsePloughEntity::canPull, LEAD_REACH);
    }

    /**
     * Hitches it to {@code animal} for {@code player}, if the animal is close enough to its nose and isn't pulling anything else.
     * Tells the player either way; returns whether it's hitched.
     */
    public boolean tryHitch(Player player, Mob animal) {
        Component refusal = whyNot(animal, this);
        if (refusal == null) {
            Vec3 hitch = FarmWagonEntity.hitchPoint(animal, 1.0F);
            Vec3 nose = nose();
            double distance = Math.sqrt(Mth.square(hitch.x - nose.x) + Mth.square(hitch.z - nose.z));
            if (distance > HITCH_REACH || Math.abs(hitch.y - getY()) > 1.5) {
                refusal = Component.translatable("plough.reikosfarming.too_far", animal.getName());
            }
        }
        if (refusal != null) {
            player.displayClientMessage(refusal, true);
            return false;
        }
        hitchTo(animal);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.LEASH_KNOT_PLACE, SoundSource.NEUTRAL, 1.0F, 0.9F);
        player.displayClientMessage(hitchedMessage(this, animal), true);
        return true;
    }

    /**
     * Right-click it, riding or leading an animal that can pull it, to hitch it; once it's hitched, right-click it to set the
     * share in the ground or tip it up. Sneak and right-click to unhitch it, or, once it's parked, to pick it up.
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
                    player.displayClientMessage(Component.translatable("plough.reikosfarming.parked", getName()), true);
                }
            }
        } else if (isHitched()) {
            unhitch();
            player.displayClientMessage(Component.translatable("plough.reikosfarming.unhitched", getName()), true);
        } else {
            pickUp(player);
        }
        return InteractionResult.CONSUME;
    }

    /**
     * Picks it up as an item, its share's wear and all: into {@code player}'s inventory if there's one and there's room,
     * otherwise it drops where it is (except for a player in creative, whose inventory's full: it's just gone).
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

    /** The plough's own item, kept inside it. */
    private ItemStack item() {
        if (item.isEmpty()) {
            item = new ItemStack(HorsePloughs.ITEM.get());
        }
        return item;
    }

    /** Takes on the item it was made from: its share's wear, its enchantments and its name. */
    public void loadFromItem(ItemStack stack) {
        item = stack.copyWithCount(1);
        if (stack.has(DataComponents.CUSTOM_NAME)) {
            setCustomName(stack.getHoverName());
        }
    }

    /** Its item, the share as worn as it is now. */
    public ItemStack toItem() {
        return item().copy();
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(HorsePloughs.ITEM.get());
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

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        pullerId = tag.hasUUID("Puller") ? tag.getUUID("Puller") : null;
        entityData.set(DATA_LOWERED, pullerId != null && tag.getBoolean("Lowered"));
        item = tag.contains("Plough") ? ItemStack.parseOptional(registryAccess(), tag.getCompound("Plough")) : ItemStack.EMPTY;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (pullerId != null) {
            tag.putUUID("Puller", pullerId);
        }
        tag.putBoolean("Lowered", isLowered());
        tag.put("Plough", item().save(registryAccess()));
    }
}
