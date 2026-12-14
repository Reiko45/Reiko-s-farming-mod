package io.github.reiko45.reikosfarming.tractor;

import com.reiko.cars.car.CarEntity;
import io.github.reiko45.reikosfarming.soil.Soils;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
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
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A Manure Spreader on a Farm Tractor: a wooden box on two wheels with a chain floor that creeps the load back to a pair of
 * upright beaters, which shred it and fling it out behind in a wide fan. Lowered (the beaters running), it spreads a swath
 * nine rows wide (thirteen with a Wing Kit's spread vanes) a couple of blocks behind it, as the tractor's driven forward.
 *
 * <p>Where the {@link RotaryTillerEntity Rotary Tiller} works compost into bare ground, the spreader throws it over the top,
 * so it's the one for fields that are already planted, and for pasture:
 *
 * <ul>
 *   <li>on farmland, planted or not, Vermicompost makes the soil rich, and Manure and Fertilizer feed hungry soil Growth
 *       Fertilizer, as Compost Tea does (see {@link TillerCompost}); the crops on it are never touched;</li>
 *   <li>on grass (anything in {@link ManureSpreaders#PASTURE}), Manure and Fertilizer thicken the sward a step each pass:
 *       bare grass grows short grass, short grass grows tall, ready for the Hay Baler; and bare dirt greens over.</li>
 * </ul>
 *
 * Its beaters shred Manure fine, so one goes nine blocks, as far as Fertilizer, where the tiller gets three out of it. When the
 * box runs dry it takes more from the tractor's toolbox, then the Farm Trailer. Right-click it to open the box, or with
 * Manure or compost to tip it straight in; a Wheelbarrow or the Front Loader can tip a load in too.
 */
public class ManureSpreaderEntity extends StorageAttachmentEntity {
    public static final int ROWS = 3;
    /** Half the width of the swath it spreads: nine rows. */
    public static final double SPREAD_HALF_WIDTH = 4.0;
    /** Half the width of the swath with the Wing Kit's spread vanes: thirteen rows. */
    public static final double WINGED_SPREAD_HALF_WIDTH = 6.0;
    /** How far behind its middle the middle of the swath lands, in blocks: the beaters are at its back, and throw it out further. */
    public static final double SPREAD_BEHIND = 2.5;
    /** How fast the beaters turn once they're up to speed, in radians a tick. */
    public static final float BEATER_SPEED = 0.7F;
    private static final float BEATER_SPIN_UP = 0.05F;
    /** How far behind its middle the beaters are, in blocks, and how high their middle is. */
    private static final double BEATERS_BACK = 23.0 / 16.0;
    private static final double BEATERS_UP = 11.0 / 16.0;
    /** How many items fill its box to the brim, as it's drawn. */
    public static final int BOX_SHOWS_FULL = 192;
    /**
     * Ticks before it spreads on the same patch of pasture again: a block stays in the swath for several ticks as it drives
     * over, but the grass on it grows one step a pass.
     */
    private static final int RESPREAD_TICKS = 40;

    /** How much is in its box, as players nearby see it heaped there. */
    private static final EntityDataAccessor<Integer> DATA_LOAD = SynchedEntityData.defineId(ManureSpreaderEntity.class, EntityDataSerializers.INT);
    /** What it last spread, as players nearby see it flying off the beaters: a {@link TillerCompost} ordinal + 1, or 0. */
    private static final EntityDataAccessor<Integer> DATA_SPREADING = SynchedEntityData.defineId(ManureSpreaderEntity.class, EntityDataSerializers.INT);

    /** How many more blocks of farmland the Vermicompost on its beaters will make rich. */
    private int richLeft;
    /** The Manure or Fertilizer on its beaters, if any, and for how many more blocks. */
    @Nullable
    private TillerCompost feed;
    private int feedLeft;
    /** Set once it's told the driver it has nothing to spread, so it says so once (and not every tick after). */
    private boolean saidEmpty;
    /** When it last spread on each patch of pasture lately (game time), on the server. */
    private final Long2LongOpenHashMap spreadAt = new Long2LongOpenHashMap();

    /** How far the beaters have turned, on the client, in radians, and how fast they're turning. */
    private float beaters;
    private float beatersO;
    private float beaterSpeed;

    public ManureSpreaderEntity(EntityType<? extends ManureSpreaderEntity> type, Level level) {
        super(type, level, ROWS);
        storage().addListener(container -> {
            if (!level().isClientSide()) {
                entityData.set(DATA_LOAD, loadIn(storage()));
                saidEmpty = false;
            }
        });
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_LOAD, 0);
        builder.define(DATA_SPREADING, 0);
    }

    @Override
    public Item item() {
        return ManureSpreaders.ITEM.get();
    }

    @Override
    protected MenuType<ChestMenu> menuType() {
        return ManureSpreaders.MENU.get();
    }

    /** Its box only takes what it spreads: Manure, the Compost Bin's Fertilizer and Vermicompost. */
    @Override
    public boolean mayPlace(ItemStack stack) {
        return TillerCompost.isSpreadable(stack);
    }

    /** Nine rows, or thirteen with the spread vanes. */
    @Override
    public double halfWidth() {
        return hasWings() ? WINGED_SPREAD_HALF_WIDTH : SPREAD_HALF_WIDTH;
    }

    /** It throws its load out behind it, not under it. */
    @Override
    protected double workBehind() {
        return SPREAD_BEHIND;
    }

    @Override
    protected SoundEvent workSound() {
        return SoundEvents.MUD_PLACE;
    }

    @Override
    protected Component loweredMessage() {
        String key = hasLoad() ? "attachment.reikosfarming.manure_spreader.lowered" : "attachment.reikosfarming.manure_spreader.lowered_empty";
        return Component.translatable(key, rows());
    }

    /** Its wheels are six pixels in radius. */
    @Override
    public float spinPerBlock() {
        return 16.0F / 6.0F;
    }

    /** Behind the beaters, low down on the frame. */
    @Override
    public double rearHitch() {
        return 28.0 / 16.0;
    }

    /** How much is in its box, as this side sees it: the server knows, and tells players nearby. */
    public int load() {
        return entityData.get(DATA_LOAD);
    }

    /** What it last spread, as this side sees it, or null if it's spread nothing since it ran out. */
    @Nullable
    public TillerCompost spreading() {
        int id = entityData.get(DATA_SPREADING) - 1;
        return id >= 0 && id < TillerCompost.values().length ? TillerCompost.values()[id] : null;
    }

    /** How far the beaters have turned, in radians, for drawing them. */
    public float beaters(float partialTick) {
        return Mth.lerp(partialTick, beatersO, beaters);
    }

    /** What's on its beaters and not yet spread. */
    public TillerLoad beaterLoad() {
        return new TillerLoad(richLeft, Optional.ofNullable(feedLeft > 0 ? feed : null), feed != null ? feedLeft : 0);
    }

    /** Sets what's on its beaters and not yet spread. */
    public void setBeaterLoad(TillerLoad load) {
        richLeft = Math.max(0, load.richLeft());
        feed = load.feed().filter(TillerCompost::feeds).orElse(null);
        feedLeft = feed != null ? Math.max(0, load.feedLeft()) : 0;
    }

    /** The spread it throws is drawn well outside its hitbox: keep drawing it while any of it is in sight. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(1.0, 0.0, 1.0).expandTowards(0.0, 0.5, 0.0);
    }

    // --- Spreading

    /** It needs something to spread. With nothing on its beaters or in the box, toolbox or trailer, it says so, once. */
    @Override
    protected boolean canWork(Player driver) {
        if (hasLoad()) {
            return true;
        }
        if (!saidEmpty) {
            saidEmpty = true;
            entityData.set(DATA_SPREADING, 0);
            driver.displayClientMessage(Component.translatable("attachment.reikosfarming.manure_spreader.empty"), true);
        }
        return false;
    }

    /**
     * Spreads on the ground at {@code ground} (or a block up or down from it, where the field rises or dips): farmland gets
     * Vermicompost and food if it wants them, grass and bare dirt get Manure or Fertilizer to grow on.
     */
    @Override
    protected boolean work(ServerLevel level, BlockPos ground, Player driver) {
        BlockPos soil = findGround(level, ground);
        if (soil == null) {
            return false;
        }
        BlockState state = level.getBlockState(soil);
        boolean spread = Soils.isFarmland(state) ? spreadOnFarmland(level, soil, driver) : spreadOnPasture(level, soil, state, driver);
        if (spread) {
            level.sendParticles(ParticleTypes.COMPOSTER, soil.getX() + 0.5, soil.getY() + 1.0, soil.getZ() + 0.5, 2, 0.3, 0.05, 0.3, 0.0);
        }
        return spread;
    }

    /** The farmland or pasture at {@code ground}, or the block above or below it if that's where it is. */
    @Nullable
    private static BlockPos findGround(ServerLevel level, BlockPos ground) {
        for (int dy : new int[] {0, 1, -1}) {
            BlockPos pos = ground.above(dy);
            if (dy != 0 && !level.isLoaded(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (Soils.isFarmland(state) || state.is(ManureSpreaders.PASTURE)) {
                return pos;
            }
        }
        return null;
    }

    /**
     * Spreads on the farmland at {@code soil}, whatever's growing on it: Vermicompost if it would make it richer, and the Manure
     * or Fertilizer on the beaters if it's hungry, or else the first in the box (then the toolbox, then the trailer) that is.
     */
    private boolean spreadOnFarmland(ServerLevel level, BlockPos soil, Player driver) {
        if (!mayChange(level, soil, driver)) {
            return false;
        }
        boolean spread = false;
        if (TillerCompost.VERMICOMPOST.wanted(level, soil)
                && (richLeft > 0 || take(compost -> compost == TillerCompost.VERMICOMPOST, driver) != null)) {
            if (richLeft <= 0) {
                richLeft = TillerCompost.VERMICOMPOST.spreadBlocks();
            }
            TillerCompost.VERMICOMPOST.mixInto(level, soil);
            richLeft--;
            showSpreading(TillerCompost.VERMICOMPOST);
            spread = true;
        }
        if (TillerCompost.COMPOST.wanted(level, soil) && hasFeed(driver)) {
            feed.mixInto(level, soil);
            useFeed();
            spread = true;
        }
        return spread;
    }

    /**
     * Spreads Manure or Fertilizer on the grass or dirt at {@code soil}, if there's room above it for it to grow: bare dirt
     * greens over, bare grass grows short grass, and short grass grows tall.
     */
    private boolean spreadOnPasture(ServerLevel level, BlockPos soil, BlockState state, Player driver) {
        long now = level.getGameTime();
        if (spreadAt.containsKey(soil.asLong()) && now - spreadAt.get(soil.asLong()) < RESPREAD_TICKS) {
            return false; // spread on this pass already
        }
        BlockPos above = soil.above();
        BlockState cover = level.getBlockState(above);
        BlockState grown;
        BlockPos at;
        if (!state.is(Blocks.GRASS_BLOCK)) {
            grown = cover.isAir() ? Blocks.GRASS_BLOCK.defaultBlockState() : null; // bare dirt greens over
            at = soil;
        } else if (cover.isAir()) {
            grown = Blocks.SHORT_GRASS.defaultBlockState();
            at = above;
        } else if (cover.is(Blocks.SHORT_GRASS) && level.getBlockState(above.above()).isAir()) {
            grown = Blocks.TALL_GRASS.defaultBlockState();
            at = above;
        } else {
            grown = null;
            at = above;
        }
        if (grown == null || !mayChange(level, at, driver) || grown.is(Blocks.TALL_GRASS) && !mayChange(level, above.above(), driver)
                || !hasFeed(driver)) {
            return false;
        }
        if (grown.is(Blocks.TALL_GRASS)) {
            DoublePlantBlock.placeAt(level, grown, at, Block.UPDATE_ALL);
        } else {
            level.setBlock(at, grown, Block.UPDATE_ALL);
        }
        level.gameEvent(GameEvent.BLOCK_CHANGE, at, GameEvent.Context.of(driver, grown));
        spreadAt.put(soil.asLong(), now);
        useFeed();
        return true;
    }

    /**
     * Whether there's Manure or Fertilizer on the beaters, taking an item of it out of the box (then the toolbox, then the
     * trailer) if they've run dry. Only call it where it'll be spread.
     */
    private boolean hasFeed(Player driver) {
        if (feed == null || feedLeft <= 0) {
            feed = take(TillerCompost::feeds, driver);
            feedLeft = feed != null ? feed.spreadBlocks() : 0;
        }
        return feed != null;
    }

    /** Spreads one block's worth of the Manure or Fertilizer on the beaters. */
    private void useFeed() {
        showSpreading(feed);
        if (--feedLeft <= 0) {
            feed = null;
        }
    }

    private void showSpreading(@Nullable TillerCompost compost) {
        if (compost != null) {
            entityData.set(DATA_SPREADING, compost.ordinal() + 1);
        }
        saidEmpty = false;
    }

    /**
     * Takes one item that {@code wanted} accepts out of its box, or else the tractor's toolbox, or else the Farm Trailer, and
     * returns what it was; null if there's none. A driver in creative mode doesn't use it up.
     */
    @Nullable
    private TillerCompost take(Predicate<TillerCompost> wanted, Player driver) {
        for (Container store : stores(false)) {
            for (int slot = 0; slot < store.getContainerSize(); slot++) {
                ItemStack stack = store.getItem(slot);
                TillerCompost compost = TillerCompost.spreadOf(stack);
                if (compost != null && wanted.test(compost)) {
                    if (!driver.hasInfiniteMaterials()) {
                        stack.shrink(1);
                        store.setChanged();
                    }
                    return compost;
                }
            }
        }
        return null;
    }

    /**
     * Where it looks for something to spread: its box, then the tractor's toolbox, then the Farm Trailer. While it isn't
     * working ({@code lookUp}), the toolbox and trailer are looked up afresh.
     */
    private List<Container> stores(boolean lookUp) {
        List<Container> stores = new ArrayList<>(3);
        stores.add(storage());
        ToolboxEntity box = toolbox();
        FarmTrailerEntity cart = trailer();
        CarEntity tractor = lookUp && box == null && cart == null ? tractor() : null;
        if (tractor != null) {
            box = find(tractor, ToolboxEntity.class);
            cart = FarmTrailerEntity.of(tractor);
        }
        if (box != null) {
            stores.add(box.storage());
        }
        if (cart != null) {
            stores.add(cart.bed());
        }
        return stores;
    }

    /** Whether it has anything to spread: some on its beaters already, or some in its box, the toolbox or the trailer. */
    public boolean hasLoad() {
        if (!beaterLoad().isEmpty()) {
            return true;
        }
        for (Container store : stores(true)) {
            if (loadIn(store) > 0) {
                return true;
            }
        }
        return false;
    }

    /** How many items it would spread {@code container} holds. */
    private static int loadIn(Container container) {
        int count = 0;
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);
            if (TillerCompost.isSpreadable(stack)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    @Override
    protected void serverTick(CarEntity tractor) {
        super.serverTick(tractor);
        if (!spreadAt.isEmpty() && tickCount % RESPREAD_TICKS == 0) {
            long time = level().getGameTime();
            spreadAt.long2LongEntrySet().removeIf(entry -> time - entry.getLongValue() >= RESPREAD_TICKS);
        }
    }

    // --- Filling by hand

    /** Right-clicked with Manure or compost: tips as much of it as fits into the box. Anything else opens the box. */
    @Override
    protected boolean useWith(Player player, InteractionHand hand, ItemStack held) {
        if (!TillerCompost.isSpreadable(held)) {
            return false;
        }
        Component name = held.getHoverName();
        int before = held.getCount();
        ItemStack left = storage().addItem(held.copy());
        int added = before - left.getCount();
        if (added <= 0) {
            player.displayClientMessage(Component.translatable("attachment.reikosfarming.manure_spreader.full"), true);
            return true;
        }
        if (!player.hasInfiniteMaterials()) {
            held.shrink(added);
        }
        playSound(SoundEvents.COMPOSTER_FILL, 1.0F, 0.8F);
        player.displayClientMessage(Component.translatable("attachment.reikosfarming.manure_spreader.filled", added, name,
                loadIn(storage())), true);
        return true;
    }

    // --- The beaters and the flying spread, on the client

    @Override
    protected void clientTick(@Nullable CarEntity tractor, Vec3 before) {
        super.clientTick(tractor, before);
        beatersO = beaters;
        boolean running = tractor != null && isLowered() && tractor.getControllingPassenger() != null;
        beaterSpeed = Mth.approach(beaterSpeed, running ? BEATER_SPEED : 0.0F, BEATER_SPIN_UP);
        beaters += beaterSpeed;
        if (beaters > Mth.TWO_PI * 64.0F) {
            beaters -= Mth.TWO_PI * 64.0F;
            beatersO -= Mth.TWO_PI * 64.0F;
        }
        TillerCompost spreading = spreading();
        if (!running || spreading == null || beaterSpeed < BEATER_SPEED * 0.5F) {
            return;
        }
        Vec3 forward = Vec3.directionFromRotation(0.0F, getYRot());
        double moved = (getX() - before.x) * forward.x + (getZ() - before.z) * forward.z;
        if (moved < MIN_MOVE * 0.5 || moved > MAX_MOVE) {
            return;
        }
        // Shreds of the load flung back off the two beaters in a fan as wide as the swath, falling onto the ground behind.
        Vec3 side = new Vec3(forward.z, 0.0, -forward.x);
        Vec3 beatersAt = position().subtract(forward.scale(BEATERS_BACK));
        ItemParticleOption shred = new ItemParticleOption(ParticleTypes.ITEM, spreading.item());
        double reach = halfWidth() / SPREAD_BEHIND;
        for (int i = 0; i < 6; i++) {
            double beater = (i % 2 == 0 ? 1 : -1) * 0.3;
            double fan = (random.nextDouble() * 2.0 - 1.0) * reach;
            double speed = 0.25 + random.nextDouble() * 0.2;
            double x = beatersAt.x + side.x * beater;
            double z = beatersAt.z + side.z * beater;
            level().addParticle(shred, x, getY() + BEATERS_UP + random.nextDouble() * 0.4, z,
                    (-forward.x + side.x * fan) * speed, 0.15 + random.nextDouble() * 0.15, (-forward.z + side.z * fan) * speed);
        }
    }

    // --- Saving

    @Override
    public void loadFromItem(ItemStack stack) {
        super.loadFromItem(stack);
        entityData.set(DATA_LOAD, loadIn(storage()));
        TillerLoad kept = stack.get(ManureSpreaders.LOAD.get());
        if (kept != null) {
            setBeaterLoad(kept);
        }
    }

    @Override
    public ItemStack toItem() {
        ItemStack stack = super.toItem();
        TillerLoad load = beaterLoad();
        if (!load.isEmpty()) {
            stack.set(ManureSpreaders.LOAD.get(), load);
        }
        return stack;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        richLeft = Math.max(0, tag.getInt("RichLeft"));
        TillerCompost kept = tag.contains("Feed") ? TillerCompost.CODEC.byName(tag.getString("Feed")) : null;
        feed = kept != null && kept.feeds() ? kept : null;
        feedLeft = feed != null ? Math.max(0, tag.getInt("FeedLeft")) : 0;
        entityData.set(DATA_LOAD, loadIn(storage()));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (richLeft > 0) {
            tag.putInt("RichLeft", richLeft);
        }
        if (feed != null && feedLeft > 0) {
            tag.putString("Feed", feed.getSerializedName());
            tag.putInt("FeedLeft", feedLeft);
        }
    }
}
