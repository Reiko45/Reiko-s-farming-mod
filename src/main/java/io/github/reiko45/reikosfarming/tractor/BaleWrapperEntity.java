package io.github.reiko45.reikosfarming.tractor;

import com.reiko.cars.car.CarEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A Bale Wrapper on a Farm Tractor: a turntable on its own two wheels, running beside the tractor on its right, under a satellite
 * arm that swings a roll of {@link BaleWrapItem Bale Wrap} round and round the bale on the table. Lowered (switched on) with
 * someone at the wheel, it takes a hay bale from its bin (or else the {@link FarmTrailerEntity Farm Trailer} it tows, or the
 * tractor's toolbox), wraps it in {@value #WRAP_TICKS} ticks using a turn of film from a roll in its bin or the toolbox, and sets it
 * down on the ground, tipped off the back of the table, {@code -DROP_ASIDE} blocks to the right of the tractor's line. There it ferments into
 * a Haylage Bale ({@link FermentingBaleBlock}). The next bale waits on the table until there's room to set it down, so driving
 * along leaves a neat line of bales for the {@link BaleStackerEntity Bale Stacker} to pick up.
 *
 * <p>Right-click it to open its bin. It takes no wings.
 */
public class BaleWrapperEntity extends StorageAttachmentEntity {
    public static final int ROWS = 1;
    /** How long it takes to wrap one bale, in ticks. */
    public static final int WRAP_TICKS = 40;
    /** How far to the driver's left of its middle it sets bales down (to the right, being negative): beside its table. */
    public static final double DROP_ASIDE = -2.0;
    /** How far behind its middle it sets bales down: tipped off the back of its table, clear of its tower. */
    public static final double DROP_BEHIND = 2.0;
    /** How fast the satellite arm swings round, in radians a tick: four turns to a bale. */
    public static final float ARM_SPEED = 4.0F * (float) (Math.PI * 2.0) / WRAP_TICKS;

    /** What's on the table: nothing, a hay bale being wrapped, or a wrapped bale waiting to be set down. */
    public enum Table {
        EMPTY, HAY, WRAPPED
    }

    private static final EntityDataAccessor<Integer> DATA_TABLE = SynchedEntityData.defineId(BaleWrapperEntity.class, EntityDataSerializers.INT);
    /** The colour of the film on the bale on the table, once it's wrapped. */
    private static final EntityDataAccessor<Integer> DATA_TABLE_WRAP = SynchedEntityData.defineId(BaleWrapperEntity.class,
            EntityDataSerializers.INT);
    /** The colour of the roll on the arm, or -1 when it has none. */
    private static final EntityDataAccessor<Integer> DATA_FILM = SynchedEntityData.defineId(BaleWrapperEntity.class, EntityDataSerializers.INT);

    /** How long the bale on the table has been wrapped for, in ticks, on the server. */
    private int wrapTicks;
    /** Set once the driver's been told what it's short of (or that there's no room), so it isn't said every tick. */
    @Nullable
    private String said;
    /** On the client: how long the arm has been swinging round the bale on the table, for drawing it. */
    private int clientWrap;
    private float armAngle;
    private float armAngleO;

    public BaleWrapperEntity(EntityType<? extends BaleWrapperEntity> type, Level level) {
        super(type, level, ROWS);
        storage().addListener(container -> {
            if (!level().isClientSide()) {
                ItemStack roll = firstRoll(container);
                if (roll != null) {
                    entityData.set(DATA_FILM, BaleWrapping.colorOf(roll).ordinal());
                }
            }
        });
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TABLE, Table.EMPTY.ordinal());
        builder.define(DATA_TABLE_WRAP, WrapColor.WHITE.ordinal());
        builder.define(DATA_FILM, -1);
    }

    @Override
    public Item item() {
        return BaleWrapping.BALE_WRAPPER.get();
    }

    @Override
    protected MenuType<ChestMenu> menuType() {
        return BaleWrapping.BALE_WRAPPER_MENU.get();
    }

    /** Whether {@code stack} goes in its bin: hay bales to wrap, and rolls of Bale Wrap. */
    public static boolean mayLoad(ItemStack stack) {
        return stack.is(BaleWrapping.WRAPPABLE_BALES) || stack.getItem() instanceof BaleWrapItem;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return mayLoad(stack);
    }

    @Override
    protected SoundEvent workSound() {
        return SoundEvents.WOOL_PLACE;
    }

    @Override
    protected Component loweredMessage() {
        return Component.translatable("attachment.reikosfarming.bale_wrapper.lowered");
    }

    /** On the back of its frame, on the tractor's line. */
    @Override
    public double rearHitch() {
        return 14.0 / 16.0;
    }

    /** Its wheels, five pixels across, turn as it goes. */
    @Override
    public float spinPerBlock() {
        return 16.0F / 5.0F;
    }

    /** It has nothing for wings to widen. */
    @Override
    public boolean fitWings(Player player, ItemStack kit) {
        player.displayClientMessage(Component.translatable("attachment.reikosfarming.wings.unfit", getName()), true);
        return false;
    }

    /** It works by itself while it's switched on, not on the ground it passes over. */
    @Override
    protected boolean work(ServerLevel level, BlockPos ground, Player driver) {
        return false;
    }

    // ---- what's on the table

    public Table table() {
        int ordinal = entityData.get(DATA_TABLE);
        return ordinal >= 0 && ordinal < Table.values().length ? Table.values()[ordinal] : Table.EMPTY;
    }

    private void setTable(Table table) {
        entityData.set(DATA_TABLE, table.ordinal());
    }

    /** The colour of the film on the bale on the table. */
    public WrapColor tableWrap() {
        return wrapColor(entityData.get(DATA_TABLE_WRAP));
    }

    /** The colour of the roll of film on its arm, or null if it has none to hand. */
    @Nullable
    public WrapColor film() {
        int ordinal = entityData.get(DATA_FILM);
        return ordinal < 0 ? null : wrapColor(ordinal);
    }

    private static WrapColor wrapColor(int ordinal) {
        return ordinal >= 0 && ordinal < WrapColor.values().length ? WrapColor.values()[ordinal] : WrapColor.WHITE;
    }

    /** How long the bale on the table has been wrapped for, in ticks, on the server. */
    public int wrapTicks() {
        return wrapTicks;
    }

    // ---- wrapping

    @Override
    protected void serverTick(CarEntity tractor) {
        super.serverTick(tractor);
        if (isLowered() && tractor.getControllingPassenger() instanceof Player driver) {
            wrap((ServerLevel) level(), tractor, driver);
        }
    }

    /** One tick of its work: takes a bale onto the table, wraps it, or sets a wrapped one down. */
    private void wrap(ServerLevel level, CarEntity tractor, Player driver) {
        switch (table()) {
            case EMPTY -> {
                ToolboxEntity toolbox = find(tractor, ToolboxEntity.class);
                FarmTrailerEntity trailer = FarmTrailerEntity.of(tractor);
                ItemStack roll = findRoll(toolbox, trailer);
                if (roll == null) {
                    tell(driver, "no_wrap");
                    return;
                }
                entityData.set(DATA_FILM, BaleWrapping.colorOf(roll).ordinal());
                if (!takeBale(toolbox, trailer)) {
                    tell(driver, "no_bales");
                    return;
                }
                said = null;
                wrapTicks = 0;
                setTable(Table.HAY);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 1.0F, 0.8F);
            }
            case HAY -> {
                if (++wrapTicks % 10 == 0 && wrapTicks < WRAP_TICKS) {
                    level.playSound(null, getX(), getY(), getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.7F, 0.6F);
                }
                if (wrapTicks < WRAP_TICKS) {
                    return;
                }
                ToolboxEntity toolbox = find(tractor, ToolboxEntity.class);
                FarmTrailerEntity trailer = FarmTrailerEntity.of(tractor);
                ItemStack roll = findRoll(toolbox, trailer);
                if (roll == null) {
                    wrapTicks = WRAP_TICKS; // it waits, wound up, for a roll
                    tell(driver, "no_wrap");
                    return;
                }
                said = null;
                entityData.set(DATA_TABLE_WRAP, BaleWrapping.colorOf(roll).ordinal());
                roll.hurtAndBreak(1, level, null, item -> level.playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_BREAK,
                        SoundSource.BLOCKS, 0.6F, 1.2F));
                storage().setChanged();
                if (toolbox != null) {
                    toolbox.storage().setChanged();
                }
                if (trailer != null) {
                    trailer.bed().setChanged();
                }
                setTable(Table.WRAPPED);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 1.0F, 1.3F);
            }
            case WRAPPED -> {
                BlockPos spot = BaleWrapping.landing(level, dropPoint(), getY());
                if (spot == null || !BaleWrapping.maySetDown(level, spot, driver)) {
                    tell(driver, "no_room");
                    return;
                }
                said = null;
                BlockState bale = BaleWrapping.wrapped(tableWrap());
                level.setBlock(spot, bale, Block.UPDATE_ALL);
                level.gameEvent(GameEvent.BLOCK_PLACE, spot, GameEvent.Context.of(driver, bale));
                level.playSound(null, spot, SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 1.0F, 0.9F);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.4F, 1.2F);
                wrapTicks = 0;
                setTable(Table.EMPTY);
            }
        }
    }

    /** Where the wrapped bale on the table is set down: off the back of the table, beside the tractor on its right. */
    public Vec3 dropPoint() {
        Vec3 forward = Vec3.directionFromRotation(0.0F, getYRot());
        Vec3 side = new Vec3(forward.z, 0.0, -forward.x);
        return position().add(forward.scale(-DROP_BEHIND)).add(side.scale(DROP_ASIDE));
    }

    /** Tells the driver what's the matter ({@code what}), once until it's put right. */
    private void tell(Player driver, String what) {
        if (!what.equals(said)) {
            driver.displayClientMessage(Component.translatable("attachment.reikosfarming.bale_wrapper." + what), true);
            said = what;
        }
    }

    /** The first roll of Bale Wrap in {@code container}, or null. */
    @Nullable
    private static ItemStack firstRoll(Container container) {
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);
            if (stack.getItem() instanceof BaleWrapItem) {
                return stack;
            }
        }
        return null;
    }

    /** The roll it wraps with: the first in its bin, else in the toolbox, else in the trailer. */
    @Nullable
    private ItemStack findRoll(@Nullable ToolboxEntity toolbox, @Nullable FarmTrailerEntity trailer) {
        ItemStack roll = firstRoll(storage());
        if (roll == null && toolbox != null) {
            roll = firstRoll(toolbox.storage());
        }
        if (roll == null && trailer != null) {
            roll = firstRoll(trailer.bed());
        }
        return roll;
    }

    /** Takes a hay bale from its bin, else the trailer, else the toolbox. Returns false if there's none. */
    private boolean takeBale(@Nullable ToolboxEntity toolbox, @Nullable FarmTrailerEntity trailer) {
        return takeBale(storage()) || trailer != null && takeBale(trailer.bed()) || toolbox != null && takeBale(toolbox.storage());
    }

    private static boolean takeBale(Container container) {
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            if (container.getItem(slot).is(BaleWrapping.WRAPPABLE_BALES)) {
                container.removeItem(slot, 1);
                return true;
            }
        }
        return false;
    }

    /** Switching it off or on again lets it say once more what it's short of. */
    @Override
    public void toggle(Player player) {
        said = null;
        super.toggle(player);
    }

    // ---- the client side

    @Override
    protected void clientTick(@Nullable CarEntity tractor, Vec3 before) {
        super.clientTick(tractor, before);
        armAngleO = armAngle;
        Table table = table();
        if (table == Table.HAY && isLowered()) {
            clientWrap++;
            armAngle += ARM_SPEED;
            if (armAngle > Math.PI * 2.0) {
                armAngle -= (float) (Math.PI * 2.0);
                armAngleO -= (float) (Math.PI * 2.0);
            }
        } else if (table == Table.EMPTY) {
            clientWrap = 0;
        }
    }

    /** How far round the satellite arm has swung, in radians, for drawing it. */
    public float armAngle(float partialTick) {
        return armAngleO + (armAngle - armAngleO) * partialTick;
    }

    /** Whether the bale on the table looks wrapped yet: once the arm's been round it for half the time, as this side sees it. */
    public boolean looksWrapped() {
        Table table = table();
        return table == Table.WRAPPED || table == Table.HAY && clientWrap > WRAP_TICKS / 2;
    }

    // ---- keeping what's on the table

    /** A bale on the table goes back in its bin when it comes off (or drops, if the bin's full). */
    @Override
    public ItemStack toItem() {
        Table table = table();
        if (table != Table.EMPTY && !level().isClientSide()) {
            ItemStack bale = table == Table.HAY ? new ItemStack(Items.HAY_BLOCK) : BaleWrapping.asItem(BaleWrapping.wrapped(tableWrap()));
            ItemStack left = storage().addItem(bale);
            if (!left.isEmpty()) {
                spawnAtLocation(left);
            }
            setTable(Table.EMPTY);
            wrapTicks = 0;
        }
        return super.toItem();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        Table table = Table.EMPTY;
        for (Table each : Table.values()) {
            if (each.name().equalsIgnoreCase(tag.getString("Table"))) {
                table = each;
            }
        }
        setTable(table);
        entityData.set(DATA_TABLE_WRAP, WrapColor.byName(tag.getString("TableWrap")).ordinal());
        wrapTicks = Math.max(0, Math.min(WRAP_TICKS, tag.getInt("WrapTicks")));
        ItemStack roll = firstRoll(storage());
        if (roll != null) {
            entityData.set(DATA_FILM, BaleWrapping.colorOf(roll).ordinal());
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        Table table = table();
        if (table != Table.EMPTY) {
            tag.putString("Table", table.name().toLowerCase(java.util.Locale.ROOT));
            tag.putString("TableWrap", tableWrap().getSerializedName());
            tag.putInt("WrapTicks", wrapTicks);
        }
    }
}
