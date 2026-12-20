package io.github.reiko45.reikosfarming.wagon;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import io.github.reiko45.reikosfarming.plough.HorseImplementEntity;
import io.github.reiko45.reikosfarming.tractor.AttachmentMenu;

/**
 * A Farm Wagon: a wooden box wagon on four wheels, with a bed of {@value #ROWS} rows of nine slots, pulled by a horse,
 * donkey, mule or camel (the {@code reikosfarming:wagon_pullers} entity tag) to carry Produce Crates, sacks and crops
 * about the farm before there's a tractor to tow a Farm Trailer.
 *
 * <p>The animal stands between its shafts. The shafts and the front wheels turn on the front axle, so they always point
 * the way the animal faces, and the bed follows behind, its rear axle pulled towards the front one: round a bend it
 * follows the animal's path and cuts the corner a little, as a real wagon does. Like the trailer, it isn't a passenger:
 * it follows the animal itself, and it passes through blocks rather than catching on them.
 *
 * <p>Ride the animal, or lead it on a lead, and right-click the wagon to hitch it. Right-click the wagon to open its bed;
 * a hopper under it empties it, and one pointing into it fills it. Sneak and right-click it to unhitch it, and again,
 * once it's parked, to pick it up; it keeps its load in the item. An animal hitched to it that no one is riding or
 * leading stands and waits.
 */
public class FarmWagonEntity extends Entity {
    public static final int ROWS = 3;
    /** How far the front axle, which the shafts and front wheels turn on, is ahead of the bed's middle, in blocks. */
    public static final double KINGPIN_FORWARD = 11.0 / 16.0;
    /** How far the rear axle is behind the bed's middle: the bed swings round about it. */
    public static final double AXLE_BACK = 11.0 / 16.0;
    /** How far the hitch, where the shafts meet the animal's hindquarters, is ahead of the front axle. */
    public static final double SHAFT_LENGTH = 18.0 / 16.0;
    /** How far behind its middle an animal's hindquarters are, as a share of how wide it is. */
    public static final double HINDQUARTERS = 0.5;
    /** The wheels' radii, in blocks. */
    public static final double REAR_WHEEL_RADIUS = 9.0 / 16.0;
    public static final double FRONT_WHEEL_RADIUS = 7.0 / 16.0;
    /** The furthest the bed swings round from the way the animal faces, in degrees: the front axle turns no further. */
    public static final float MAX_SWING = 70.0F;
    /** The front axle moving further than this in a tick is a jump (a teleport): the bed starts out straight behind. */
    public static final double MAX_STEP = 1.5;
    /** The animal moving further than this in a tick has gone somewhere the wagon can't follow: it's left parked. */
    public static final double LOST_STEP = 8.0;
    /** How close the animal's hindquarters must be to the front of a parked wagon to hitch it, in blocks. */
    public static final double HITCH_REACH = 4.0;
    /** How far a player may be from an animal they're leading to hitch it. */
    public static final double LEAD_REACH = 10.0;
    /** Ticks it waits for the animal it's hitched to (once the chunks around it are loaded) before it's left parked. */
    public static final int LOST_TICKS = 20;
    /** How fast it climbs and drops after the animal, in blocks a tick: it doesn't leap when the animal jumps. */
    private static final double CLIMB = 0.35;
    private static final double DROP = 0.6;
    /** How close a player must stay to keep its bed open. */
    private static final double REACH = 5.0;
    /** How many kinds of what it carries show in its bed. */
    public static final int SHOWN_KINDS = 4;

    private static final EntityDataAccessor<Integer> DATA_PULLER = SynchedEntityData.defineId(FarmWagonEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_FILL = SynchedEntityData.defineId(FarmWagonEntity.class, EntityDataSerializers.FLOAT);
    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<ItemStack>[] DATA_SHOWN = new EntityDataAccessor[SHOWN_KINDS];

    static {
        for (int i = 0; i < SHOWN_KINDS; i++) {
            DATA_SHOWN[i] = SynchedEntityData.defineId(FarmWagonEntity.class, EntityDataSerializers.ITEM_STACK);
        }
    }

    private final Bed bed = new Bed(ROWS * 9);
    @Nullable
    private UUID pullerId;
    private int lostTicks;
    /** How far its rear wheels have turned, on the client, in radians: the front ones turn faster, being smaller. */
    private float spin;
    private float spinO;

    public FarmWagonEntity(EntityType<? extends FarmWagonEntity> type, Level level) {
        super(type, level);
        bed.addListener(container -> updateLoad());
    }

    /** The wagon {@code animal} is pulling, if it's pulling one. */
    @Nullable
    public static FarmWagonEntity of(Entity animal) {
        List<FarmWagonEntity> wagons = animal.level().getEntitiesOfClass(FarmWagonEntity.class, animal.getBoundingBox().inflate(8.0),
                wagon -> wagon.isAlive() && wagon.isHitchedTo(animal));
        return wagons.isEmpty() ? null : wagons.get(0);
    }

    /** Whether {@code entity} can pull a wagon: a horse, donkey, mule or camel, or whatever else the tag holds. */
    public static boolean canPull(@Nullable Entity entity) {
        return entity instanceof Mob mob && mob.isAlive() && mob.getType().is(FarmWagons.PULLERS)
                && io.github.reiko45.reikosfarming.ox.Oxen.mayWork(mob);
    }

    // ---- where it goes

    /** The way something heading {@code yaw} faces, flat. */
    public static Vec3 forward(float yaw) {
        return Vec3.directionFromRotation(0.0F, yaw);
    }

    /** The way {@code animal}'s body faces, drawn at {@code partialTick} (1 for where it is now). */
    public static float pullerYaw(Entity animal, float partialTick) {
        if (animal instanceof Mob mob) {
            return partialTick >= 1.0F ? mob.yBodyRot : Mth.rotLerp(partialTick, mob.yBodyRotO, mob.yBodyRot);
        }
        return partialTick >= 1.0F ? animal.getYRot() : Mth.rotLerp(partialTick, animal.yRotO, animal.getYRot());
    }

    /** Where the shafts meet {@code animal}: on the ground under its hindquarters, drawn at {@code partialTick}. */
    public static Vec3 hitchPoint(Entity animal, float partialTick) {
        Vec3 at = partialTick >= 1.0F ? animal.position() : animal.getPosition(partialTick);
        return at.subtract(forward(pullerYaw(animal, partialTick)).scale(animal.getBbWidth() * HINDQUARTERS));
    }

    /** Where the front axle is, the shafts reaching from it to {@code hitch} the way {@code pullerYaw} points. */
    public static Vec3 kingpinFor(Vec3 hitch, float pullerYaw) {
        return hitch.subtract(forward(pullerYaw).scale(SHAFT_LENGTH));
    }

    /** Where a wagon heading {@code yaw} with its front axle at {@code kingpin} has its middle. */
    public static Vec3 middleFor(Vec3 kingpin, float yaw) {
        return kingpin.subtract(forward(yaw).scale(KINGPIN_FORWARD));
    }

    /** Where its front axle is, on the ground under it. */
    public Vec3 kingpin() {
        return position().add(forward(getYRot()).scale(KINGPIN_FORWARD));
    }

    /** Where the ends of its shafts meet when they're straight ahead, as when it's parked: where an animal is hitched. */
    public Vec3 front() {
        return kingpin().add(forward(getYRot()).scale(SHAFT_LENGTH));
    }

    /**
     * Swings it round behind {@code kingpin} as that moves, from heading {@code yaw} with its middle at {@code middle}: its
     * rear axle is pulled straight towards the front one. It never swings further than {@link #MAX_SWING} from
     * {@code pullerYaw}, the way the animal faces. Returns the new heading.
     */
    public static float swing(Vec3 middle, float yaw, Vec3 kingpin, float pullerYaw) {
        Vec3 axle = middle.subtract(forward(yaw).scale(AXLE_BACK));
        double dx = kingpin.x - axle.x;
        double dz = kingpin.z - axle.z;
        float heading = dx * dx + dz * dz < 1.0E-8 ? yaw : (float) (Mth.atan2(-dx, dz) * Mth.RAD_TO_DEG);
        float off = Mth.wrapDegrees(heading - pullerYaw);
        return pullerYaw + Mth.clamp(off, -MAX_SWING, MAX_SWING);
    }

    /** How far the front axle is turned from the bed, in degrees, drawn at {@code partialTick}: 0 when it's parked. */
    public float frontTurn(float partialTick) {
        Entity puller = puller();
        if (puller == null) {
            return 0.0F;
        }
        float yaw = Mth.rotLerp(partialTick, yRotO, getYRot());
        return Mth.clamp(Mth.wrapDegrees(pullerYaw(puller, partialTick) - yaw), -MAX_SWING, MAX_SWING);
    }

    /** Hitches it to {@code animal}, straight behind it. Add it to the level after this, if it's new. */
    public void hitchTo(Mob animal) {
        pullerId = animal.getUUID();
        lostTicks = 0;
        entityData.set(DATA_PULLER, animal.getId());
        float yaw = pullerYaw(animal, 1.0F);
        Vec3 middle = middleFor(kingpinFor(hitchPoint(animal, 1.0F), yaw), yaw);
        moveTo(middle.x, animal.getY(), middle.z, yaw, 0.0F);
        setDeltaMovement(Vec3.ZERO);
    }

    /** Takes it off its animal and leaves it parked where it is. */
    public void unhitch() {
        pullerId = null;
        lostTicks = 0;
        entityData.set(DATA_PULLER, -1);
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
            turnWheels(before);
            return;
        }
        if (pullerId != null && puller == null) {
            if (pullerChunksLoaded() && ++lostTicks >= LOST_TICKS) {
                unhitch(); // its animal's gone: died, or off to another dimension
            }
        } else {
            lostTicks = 0;
        }
        if (puller != null) {
            if (entityData.get(DATA_PULLER) != puller.getId()) {
                entityData.set(DATA_PULLER, puller.getId());
            }
            if (!puller.isVehicle() && !puller.isLeashed()) {
                // Nobody's driving: it stands and waits in the shafts, rather than wandering off with the wagon.
                puller.getNavigation().stop();
                puller.getMoveControl().setWantedPosition(puller.getX(), puller.getY(), puller.getZ(), 0.0);
            }
        }
    }

    /**
     * Moves it along behind {@code puller}, the front axle turning to follow it and the bed swinging round behind. Returns
     * false, leaving it parked, if the animal has jumped further than it can follow (a teleport).
     */
    private boolean follow(Mob puller) {
        float pullerYaw = pullerYaw(puller, 1.0F);
        Vec3 kingpin = kingpinFor(hitchPoint(puller, 1.0F), pullerYaw);
        Vec3 was = kingpin();
        double step = Math.sqrt(Mth.square(kingpin.x - was.x) + Mth.square(kingpin.z - was.z));
        if (step > LOST_STEP && !level().isClientSide) {
            unhitch();
            return false;
        }
        float yaw = step > MAX_STEP ? pullerYaw : swing(position(), getYRot(), kingpin, pullerYaw);
        Vec3 middle = middleFor(kingpin, yaw);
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

    /** On the client: turns the wheels by how far it rolled since {@code before}. */
    private void turnWheels(Vec3 before) {
        spinO = spin;
        Vec3 forward = forward(getYRot());
        double moved = (getX() - before.x) * forward.x + (getZ() - before.z) * forward.z;
        if (Math.abs(moved) < MAX_STEP) {
            spin += (float) (moved / REAR_WHEEL_RADIUS);
            if (Math.abs(spin) > Mth.TWO_PI * 64.0F) {
                float wrap = Math.copySign(Mth.TWO_PI * 64.0F, spin);
                spin -= wrap;
                spinO -= wrap;
            }
        }
    }

    /** How far its rear wheels have turned, in radians, for drawing it. */
    public float spin(float partialTick) {
        return Mth.lerp(partialTick, spinO, spin);
    }

    /** Whether every chunk its animal could be in has its entities loaded, so a missing animal really is gone. */
    private boolean pullerChunksLoaded() {
        ServerLevel level = (ServerLevel) level();
        double reach = KINGPIN_FORWARD + SHAFT_LENGTH + 6.0;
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

    /** On the client, a hitched wagon places itself every tick behind its animal; the server's updates would lag. */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        if (puller() == null) {
            super.lerpTo(x, y, z, yRot, xRot, steps);
        }
    }

    // ---- hitching

    /**
     * The animal {@code player} would hitch to it: the one they're riding, if it can pull a wagon, or else the nearest
     * one they're leading on a lead. Null if there's none.
     */
    @Nullable
    public static Mob pullerOf(Player player) {
        return pullerOf(player, FarmWagonEntity::canPull, LEAD_REACH);
    }

    /**
     * The animal {@code player} is riding, if {@code canPull} takes it, or else the nearest one {@code canPull} takes that
     * they're leading on a lead within {@code reach}. Null if there's none. (The Horse Plough finds its animal this way too.)
     */
    @Nullable
    public static Mob pullerOf(Player player, Predicate<Entity> canPull, double reach) {
        if (canPull.test(player.getVehicle())) {
            return (Mob) player.getVehicle();
        }
        List<Mob> led = player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(reach),
                mob -> canPull.test(mob) && mob.isLeashed() && mob.getLeashHolder() == player);
        led.sort(Comparator.comparingDouble(mob -> mob.distanceToSqr(player)));
        return led.isEmpty() ? null : led.get(0);
    }

    /**
     * Hitches it to {@code animal} for {@code player}, if the animal is close enough to its front and isn't pulling
     * another wagon. Tells the player either way; returns whether it's hitched.
     */
    public boolean tryHitch(Player player, Mob animal) {
        Component refusal = null;
        FarmWagonEntity other = of(animal);
        HorseImplementEntity tool = HorseImplementEntity.pulledBy(animal);
        Vec3 hitch = hitchPoint(animal, 1.0F);
        Vec3 front = front();
        double distance = Math.sqrt(Mth.square(hitch.x - front.x) + Mth.square(hitch.z - front.z));
        if (!canPull(animal)) {
            refusal = Component.translatable("wagon.reikosfarming.not_a_puller", animal.getName());
        } else if (other != null && other != this) {
            refusal = Component.translatable("wagon.reikosfarming.already", animal.getName());
        } else if (tool != null) {
            refusal = Component.translatable("implement.reikosfarming.already", animal.getName(), tool.getName());
        } else if (distance > HITCH_REACH || Math.abs(hitch.y - getY()) > 1.5) {
            refusal = Component.translatable("wagon.reikosfarming.too_far", animal.getName());
        }
        if (refusal != null) {
            player.displayClientMessage(refusal, true);
            return false;
        }
        hitchTo(animal);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.LEASH_KNOT_PLACE, SoundSource.NEUTRAL, 1.0F, 0.9F);
        player.displayClientMessage(Component.translatable("wagon.reikosfarming.hitched", getName(), animal.getName()), true);
        return true;
    }

    // ---- its bed

    /** The bed's slots. */
    public SimpleContainer bed() {
        return bed;
    }

    /** What hoppers and other mods' pipes see: the bed, taking only what may go in it. */
    public InvWrapper itemHandler() {
        return new InvWrapper(bed);
    }

    /** Anything goes in, except what can't go inside other containers: a shulker box, another wagon or trailer. */
    public static boolean mayPlace(ItemStack stack) {
        return stack.getItem().canFitInsideContainerItems();
    }

    /** Puts as much of {@code stack} in the bed as fits, and returns the rest. */
    public ItemStack load(ItemStack stack) {
        return bed.addItem(stack);
    }

    /** Opens its bed for {@code player}, in the vanilla chest screen. */
    public void open(Player player) {
        player.openMenu(new SimpleMenuProvider((id, inventory, opener) ->
                new AttachmentMenu(MenuType.GENERIC_9x3, id, inventory, bed, ROWS, FarmWagonEntity::mayPlace), getName()));
    }

    /** How full the bed is, 0 to 1: the share of its slots with something in, as players nearby see it. */
    public float fill() {
        return entityData.get(DATA_FILL);
    }

    /** The kinds of thing that show in its bed, most first. */
    public List<ItemStack> shown() {
        List<ItemStack> shown = new ArrayList<>();
        for (EntityDataAccessor<ItemStack> accessor : DATA_SHOWN) {
            ItemStack stack = entityData.get(accessor);
            if (!stack.isEmpty()) {
                shown.add(stack);
            }
        }
        return shown;
    }

    /** Tells players nearby how full it is and what's showing in its bed, once something's gone in or out. */
    private void updateLoad() {
        if (level().isClientSide) {
            return;
        }
        int used = 0;
        Map<Item, Integer> counts = new LinkedHashMap<>();
        Map<Item, ItemStack> samples = new LinkedHashMap<>();
        for (ItemStack stack : bed.getItems()) {
            if (!stack.isEmpty()) {
                used++;
                counts.merge(stack.getItem(), stack.getCount(), Integer::sum);
                samples.putIfAbsent(stack.getItem(), stack);
            }
        }
        entityData.set(DATA_FILL, (float) used / bed.getContainerSize());
        List<Item> kinds = new ArrayList<>(counts.keySet());
        kinds.sort(Comparator.comparingInt((Item item) -> counts.get(item)).reversed());
        for (int i = 0; i < SHOWN_KINDS; i++) {
            ItemStack shown = i < kinds.size() ? samples.get(kinds.get(i)).copyWithCount(1) : ItemStack.EMPTY;
            if (!ItemStack.isSameItemSameComponents(shown, entityData.get(DATA_SHOWN[i]))) {
                entityData.set(DATA_SHOWN[i], shown);
            }
        }
    }

    // ---- players

    /**
     * Right-click, riding or leading an animal that can pull it, to hitch it; otherwise right-click to open its bed. Sneak
     * and right-click to unhitch it, or, once it's parked, to pick it up.
     */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!player.isSecondaryUseActive()) {
            Mob animal = isHitched() ? null : pullerOf(player);
            if (animal != null) {
                tryHitch(player, animal);
            } else {
                open(player);
            }
        } else if (isHitched()) {
            unhitch();
            player.displayClientMessage(Component.translatable("wagon.reikosfarming.unhitched", getName()), true);
        } else {
            Component name = getName();
            pickUp(player);
            player.displayClientMessage(Component.translatable("attachment.reikosfarming.unhitched", name), true);
        }
        return InteractionResult.CONSUME;
    }

    /**
     * Picks it up as an item, with its load: into {@code player}'s inventory if there's one and there's room, otherwise
     * it drops where it is (except for a player in creative, whose inventory's full: it's just gone).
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

    /** A player's hit knocks it over into an item, load and all (in creative it's just gone). */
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

    /** Fills a new wagon with the load kept in its item. */
    public void loadFromItem(ItemStack stack) {
        stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(bed.getItems());
        if (stack.has(DataComponents.CUSTOM_NAME)) {
            setCustomName(stack.getHoverName());
        }
        updateLoad();
    }

    /** Its item, with its load kept inside. */
    public ItemStack toItem() {
        ItemStack stack = new ItemStack(FarmWagons.ITEM.get());
        if (!bed.isEmpty()) {
            stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(bed.getItems()));
        }
        if (hasCustomName()) {
            stack.set(DataComponents.CUSTOM_NAME, getCustomName());
        }
        return stack;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(FarmWagons.ITEM.get());
    }

    // ---- the rest

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_PULLER, -1);
        builder.define(DATA_FILL, 0.0F);
        for (EntityDataAccessor<ItemStack> accessor : DATA_SHOWN) {
            builder.define(accessor, ItemStack.EMPTY);
        }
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
        NonNullList<ItemStack> items = NonNullList.withSize(bed.getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registryAccess());
        for (int slot = 0; slot < items.size(); slot++) {
            bed.setItem(slot, items.get(slot));
        }
        updateLoad();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (pullerId != null) {
            tag.putUUID("Puller", pullerId);
        }
        ContainerHelper.saveAllItems(tag, bed.getItems(), registryAccess());
    }

    /** The bed's slots: open only while the player is close by, and only for what may go in. */
    private final class Bed extends SimpleContainer {
        Bed(int size) {
            super(size);
        }

        @Override
        public boolean stillValid(Player player) {
            return !isRemoved() && player.canInteractWithEntity(FarmWagonEntity.this, REACH);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return mayPlace(stack);
        }
    }
}
