package io.github.reiko45.reikosfarming.drill;

import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tractor.AttachmentMenu;
import io.github.reiko45.reikosfarming.tractor.SeederEntity;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.wrapper.InvWrapper;

/**
 * A Seed Drill: a wooden frame on two wheels with a seed box across the top, three seed tubes down to three iron furrow
 * openers, a drag bar that covers the seed over, and two long handles. It's pushed by hand, so a big field can be sown in
 * rows long before there's a tractor to pull a {@link SeederEntity Seeder}.
 *
 * <p>Right-click it to take hold of the handles: it then stays in front of you, facing the way you look, and sows the
 * empty farmland it passes over as you walk forward, three rows at a time, from the seeds in its box (any mix: it uses the
 * first that will grow there). It takes the same seeds a Seed Bag does. Right-click it again to let go; it also lets go if
 * you're carried off (riding, gliding, a teleport) or leave. Sneak and right-click it to open the seed box, and hit it to
 * pick it up: it keeps its seeds in the item. A hopper pointing into it fills the box.
 *
 * <p>Like the Farm Wagon it isn't a passenger and doesn't collide with anything: it follows the player itself. Who's
 * pushing it isn't saved, so a drill in a world that's loaded again stands where it was left.
 */
public class SeedDrillEntity extends Entity {
    /** Rows of nine slots in its seed box. */
    public static final int ROWS = 1;
    /** How far ahead of the player pushing it its middle (the axle) is, in blocks: the handles reach back to their hands. */
    public static final double REACH = 1.75;
    /** Half the width of the strip it sows: three rows. */
    public static final double HALF_WIDTH = 1.0;
    /** How far forward (in blocks) it must move in a tick to sow anything. */
    public static final double MIN_MOVE = 0.02;
    /** A jump further than this in one tick is a teleport, not walking: nothing is sown along it. */
    public static final double MAX_MOVE = 4.0;
    /** The player moving further than this in a tick has gone somewhere it can't follow: it lets go. */
    public static final double LOST_STEP = 8.0;
    /** How far it turns in a tick to face the way the player pushing it looks, in degrees. */
    public static final float MAX_TURN = 20.0F;
    /** Its wheels' radius, in blocks. */
    public static final double WHEEL_RADIUS = 6.0 / 16.0;
    /** How close a player must stay to keep its seed box open. */
    private static final double BOX_REACH = 5.0;
    /** How fast it climbs and drops after the player, in blocks a tick: it doesn't leap when they jump. */
    private static final double CLIMB = 0.35;
    private static final double DROP = 0.6;
    /** How far around (in radians) {@link #spin} goes before it starts again, a whole number of turns. */
    private static final float SPIN_WRAP = Mth.TWO_PI * 64.0F;

    private static final EntityDataAccessor<Integer> DATA_PUSHER = SynchedEntityData.defineId(SeedDrillEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_FILL = SynchedEntityData.defineId(SeedDrillEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<ItemStack> DATA_SHOWN = SynchedEntityData.defineId(SeedDrillEntity.class, EntityDataSerializers.ITEM_STACK);

    private final SimpleContainer box = new Box(ROWS * 9);
    /** The player holding its handles, on the server. Not saved. */
    @Nullable
    private Player pusher;
    /** Where it was last tick, on the server, so it knows what it has passed over. */
    @Nullable
    private Vec3 lastPos;
    /** Where the player pushing it was last tick, so a teleport can be told from a step. */
    @Nullable
    private Vec3 lastPusherPos;
    private int soundCooldown;
    /** Set once the player's been told the box is empty, so it isn't said every tick. */
    private boolean saidEmpty;
    /** How far its wheels have turned, on the client, in radians. */
    private float spin;
    private float spinO;

    public SeedDrillEntity(EntityType<? extends SeedDrillEntity> type, Level level) {
        super(type, level);
        box.addListener(container -> updateFill());
    }

    /** Whether {@code stack} can go in its seed box: seeds that plant a crop, as in a Seed Bag or the tractor's Seeder. */
    public static boolean canSow(ItemStack stack) {
        return SeederEntity.canSow(stack);
    }

    /** The way something heading {@code yaw} faces, flat. */
    public static Vec3 forward(float yaw) {
        return Vec3.directionFromRotation(0.0F, yaw);
    }

    /** Where a drill heading {@code yaw}, pushed by a player standing at {@code pusherPos}, has its middle. */
    public static Vec3 poseFor(Vec3 pusherPos, float yaw) {
        return pusherPos.add(forward(yaw).scale(REACH));
    }

    /** The drill {@code player} is pushing, if they're pushing one. */
    @Nullable
    public static SeedDrillEntity pushedBy(Player player) {
        List<SeedDrillEntity> drills = player.level().getEntitiesOfClass(SeedDrillEntity.class, player.getBoundingBox().inflate(REACH + 3.0),
                drill -> drill.isAlive() && drill.isPushedBy(player));
        return drills.isEmpty() ? null : drills.get(0);
    }

    // ---- who's pushing it

    /** The player pushing it, if there is one (on the client: as far as this client knows). */
    @Nullable
    public Player pusher() {
        if (!level().isClientSide) {
            return pusher;
        }
        int id = entityData.get(DATA_PUSHER);
        return id >= 0 && level().getEntity(id) instanceof Player player ? player : null;
    }

    public boolean isPushed() {
        return level().isClientSide ? entityData.get(DATA_PUSHER) >= 0 : pusher != null;
    }

    public boolean isPushedBy(Player player) {
        return level().isClientSide ? entityData.get(DATA_PUSHER) == player.getId() : pusher == player;
    }

    /**
     * {@code player} takes hold of the handles (letting go of any other drill they were pushing): from now on it stays in
     * front of them. Server only.
     */
    public void takeHold(Player player) {
        SeedDrillEntity other = pushedBy(player);
        if (other != null && other != this) {
            other.letGo();
        }
        pusher = player;
        lastPos = null;
        lastPusherPos = player.position();
        saidEmpty = false;
        entityData.set(DATA_PUSHER, player.getId());
        setYRot(player.getYRot());
        yRotO = getYRot();
        follow(player);
        playSound(SoundEvents.WOODEN_TRAPDOOR_OPEN, 0.6F, 0.8F);
    }

    /** Lets go of the handles: it stands where it is. */
    public void letGo() {
        if (pusher == null && entityData.get(DATA_PUSHER) < 0) {
            return;
        }
        pusher = null;
        lastPos = null;
        lastPusherPos = null;
        entityData.set(DATA_PUSHER, -1);
        playSound(SoundEvents.WOODEN_TRAPDOOR_CLOSE, 0.6F, 0.8F);
    }

    /** Whether {@code player} can still push it: still about, on foot, and hasn't been carried off somewhere else. */
    private boolean canKeepPushing(Player player) {
        if (!player.isAlive() || player.isRemoved() || player.level() != level() || player.isSpectator() || player.isPassenger()
                || player.isFallFlying() || player.isSleeping()) {
            return false;
        }
        Vec3 was = lastPusherPos;
        return was == null || player.position().distanceTo(was) <= LOST_STEP;
    }

    // ---- ticking

    @Override
    public void tick() {
        super.tick();
        Vec3 before = position();
        Player player = pusher();
        if (player != null && !level().isClientSide && !canKeepPushing(player)) {
            letGo();
            player.displayClientMessage(Component.translatable("entity.reikosfarming.seed_drill.let_go", getName()), true);
            player = null;
        }
        if (player != null) {
            follow(player);
            lastPusherPos = player.position();
        } else if (!level().isClientSide || !isPushed()) {
            parkedTick();
        }
        if (level().isClientSide) {
            turnWheels(before);
        } else if (player != null) {
            sowPass(player);
        }
    }

    /** Moves it along in front of {@code player}, swinging round to face the way they look. */
    private void follow(Player player) {
        float yaw = Mth.approachDegrees(getYRot(), player.getYRot(), MAX_TURN);
        Vec3 at = poseFor(player.position(), yaw);
        // It climbs and drops after the player rather than leaping with them, and stays down while they jump.
        double y = getY();
        double target = player.getY();
        if (Math.abs(target - y) > 3.0) {
            y = target;
        } else if (target < y) {
            y = Math.max(target, y - DROP);
        } else if (player.onGround() || player.isInWater()) {
            y = Math.min(target, y + CLIMB);
        }
        setPos(at.x, y, at.z);
        setYRot(yaw);
        setDeltaMovement(Vec3.ZERO);
        setOnGround(true);
    }

    /** Standing on its own: it settles onto the ground, and stays there. */
    private void parkedTick() {
        Vec3 motion = getDeltaMovement();
        if (!onGround() || motion.lengthSqr() > 1.0E-7) {
            motion = motion.add(0.0, -0.04, 0.0);
            move(MoverType.SELF, motion);
            setDeltaMovement(onGround() ? Vec3.ZERO : motion.multiply(0.6, 0.98, 0.6));
        }
    }

    /** On the client: turns the wheels by how far it rolled since {@code before}. */
    private void turnWheels(Vec3 before) {
        spinO = spin;
        Vec3 forward = forward(getYRot());
        double moved = (getX() - before.x) * forward.x + (getZ() - before.z) * forward.z;
        if (Math.abs(moved) < MAX_MOVE) {
            spin += (float) (moved / WHEEL_RADIUS);
            if (Math.abs(spin) > SPIN_WRAP) {
                float wrap = Math.copySign(SPIN_WRAP, spin);
                spin -= wrap;
                spinO -= wrap;
            }
        }
    }

    /** How far its wheels have turned, in radians, for drawing it. */
    public float spin(float partialTick) {
        return Mth.lerp(partialTick, spinO, spin);
    }

    /** On the client, a drill someone's pushing places itself every tick in front of them; the server's updates would lag. */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        if (pusher() == null) {
            super.lerpTo(x, y, z, yRot, xRot, steps);
        }
    }

    // ---- sowing

    /** Sows the farmland it passed over since last tick, if it's being pushed forward. */
    private void sowPass(Player player) {
        Vec3 now = position();
        Vec3 before = lastPos;
        lastPos = now;
        if (soundCooldown > 0) {
            soundCooldown--;
        }
        if (before == null) {
            return;
        }
        Vec3 forward = forward(getYRot());
        double dx = now.x - before.x;
        double dz = now.z - before.z;
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (dx * forward.x + dz * forward.z < MIN_MOVE || distance > MAX_MOVE) {
            return; // standing still or pulling it back: it only sows going forward
        }
        if (box.isEmpty() || !hasSeeds()) {
            if (!saidEmpty) {
                player.displayClientMessage(Component.translatable("entity.reikosfarming.seed_drill.empty", getName()), true);
                saidEmpty = true;
            }
            return;
        }
        saidEmpty = false;
        ServerLevel level = (ServerLevel) level();
        Vec3 side = new Vec3(forward.z, 0.0, -forward.x);
        int steps = Math.max(1, Mth.ceil(distance / 0.5));
        LongSet seen = new LongOpenHashSet();
        int sown = 0;
        for (int step = 1; step <= steps; step++) {
            double t = (double) step / steps;
            double x = Mth.lerp(t, before.x, now.x);
            double z = Mth.lerp(t, before.z, now.z);
            for (double s = -HALF_WIDTH; s <= HALF_WIDTH + 1.0E-6; s += 0.5) {
                BlockPos ground = BlockPos.containing(x + side.x * s, getY() - 0.5, z + side.z * s);
                if (seen.add(ground.asLong()) && level.isLoaded(ground) && sow(level, ground, player)) {
                    sown++;
                }
            }
        }
        if (sown > 0 && soundCooldown == 0) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 0.8F, 0.85F + random.nextFloat() * 0.3F);
            soundCooldown = 4;
        }
    }

    /** Sows the farmland at {@code ground}, if nothing's growing there, with the first seeds in the box that grow on it. */
    private boolean sow(ServerLevel level, BlockPos ground, Player player) {
        BlockPos spot = ground.above();
        if (!level.isEmptyBlock(spot)) {
            return false;
        }
        Boolean sown = SeederEntity.sowFrom(box, level, spot, player);
        return sown != null && sown;
    }

    private boolean hasSeeds() {
        for (ItemStack stack : box.getItems()) {
            if (canSow(stack)) {
                return true;
            }
        }
        return false;
    }

    // ---- its seed box

    /** The seed box's slots. */
    public SimpleContainer box() {
        return box;
    }

    /** What hoppers and other mods' pipes see: the seed box, taking only seeds. */
    public InvWrapper itemHandler() {
        return new InvWrapper(box);
    }

    /** Opens its seed box for {@code player}, in the vanilla chest screen (the same box the tractor's Seeder has). */
    public void open(Player player) {
        player.openMenu(new SimpleMenuProvider((id, inventory, opener) ->
                new AttachmentMenu(ModRegistries.SEEDER_MENU.get(), id, inventory, box, ROWS, SeedDrillEntity::canSow), getName()));
    }

    /** How full the box is, 0 to 1, as players nearby see it. */
    public float fill() {
        return entityData.get(DATA_FILL);
    }

    /** The seeds that show in its box, or nothing when it's empty. */
    public ItemStack shown() {
        return entityData.get(DATA_SHOWN);
    }

    /** Tells players nearby how full the box is and which seeds show in it, once something's gone in or out. */
    private void updateFill() {
        if (level().isClientSide) {
            return;
        }
        int seeds = 0;
        int room = 0;
        ItemStack first = ItemStack.EMPTY;
        for (ItemStack stack : box.getItems()) {
            room += stack.isEmpty() ? 64 : stack.getMaxStackSize();
            if (!stack.isEmpty()) {
                seeds += stack.getCount();
                if (first.isEmpty()) {
                    first = stack.copyWithCount(1);
                }
            }
        }
        entityData.set(DATA_FILL, room == 0 ? 0.0F : Math.min(1.0F, (float) seeds / room));
        if (!ItemStack.isSameItemSameComponents(first, entityData.get(DATA_SHOWN))) {
            entityData.set(DATA_SHOWN, first);
        }
    }

    // ---- players

    /**
     * Right-click to take hold of the handles, or let go of them. Sneak and right-click to open the seed box.
     */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            open(player);
        } else if (isPushedBy(player)) {
            letGo();
            player.displayClientMessage(Component.translatable("entity.reikosfarming.seed_drill.let_go", getName()), true);
        } else if (isPushed()) {
            player.displayClientMessage(Component.translatable("entity.reikosfarming.seed_drill.taken", getName()), true);
        } else if (player.isPassenger()) {
            player.displayClientMessage(Component.translatable("entity.reikosfarming.seed_drill.on_foot", getName()), true);
        } else {
            takeHold(player);
            player.displayClientMessage(Component.translatable("entity.reikosfarming.seed_drill.taken_hold", getName()), true);
        }
        return InteractionResult.CONSUME;
    }

    /**
     * Picks it up as an item, with its seeds: into {@code player}'s inventory if there's one and there's room, otherwise
     * it drops where it is (except for a player in creative whose inventory's full: it's just gone).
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

    /** A player's hit knocks it over into an item, seeds and all (in creative it's just gone). */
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

    /** Fills a new drill with the seeds kept in its item. */
    public void loadFromItem(ItemStack stack) {
        stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(box.getItems());
        if (stack.has(DataComponents.CUSTOM_NAME)) {
            setCustomName(stack.getHoverName());
        }
        updateFill();
    }

    /** Its item, with its seeds kept inside. */
    public ItemStack toItem() {
        ItemStack stack = new ItemStack(SeedDrills.ITEM.get());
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
        return new ItemStack(SeedDrills.ITEM.get());
    }

    // ---- the rest

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_PUSHER, -1);
        builder.define(DATA_FILL, 0.0F);
        builder.define(DATA_SHOWN, ItemStack.EMPTY);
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
    public void remove(RemovalReason reason) {
        pusher = null;
        super.remove(reason);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        NonNullList<ItemStack> items = NonNullList.withSize(box.getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registryAccess());
        for (int slot = 0; slot < items.size(); slot++) {
            box.setItem(slot, items.get(slot));
        }
        updateFill();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        ContainerHelper.saveAllItems(tag, box.getItems(), registryAccess());
    }

    /** The seed box: open only while the player is close by, and only for seeds. */
    private final class Box extends SimpleContainer {
        Box(int size) {
            super(size);
        }

        @Override
        public boolean stillValid(Player player) {
            return !isRemoved() && player.canInteractWithEntity(SeedDrillEntity.this, BOX_REACH);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return canSow(stack);
        }
    }
}
