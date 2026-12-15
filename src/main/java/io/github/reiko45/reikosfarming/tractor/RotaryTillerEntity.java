package io.github.reiko45.reikosfarming.tractor;

import com.reiko.cars.car.CarEntity;
import io.github.reiko45.reikosfarming.soil.Earthworms;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A Rotary Tiller on a Farm Tractor: a rotor of L-shaped tines under a wide hood, spun by the tractor's power take-off, with
 * a compost hopper on top. Lowered, it works a strip five rows wide (seven with wings) as the tractor's driven forward:
 *
 * <ul>
 *   <li>it tills grass and dirt (anything in {@code reikosfarming:plowable}, as the plow does) into farmland, chewing the
 *       grass, ferns and small flowers on it under, and now and then turning up an Earthworm, which goes into the Farm
 *       Trailer or the tractor's toolbox;</li>
 *   <li>it works farmland with nothing growing on it over again;</li>
 *   <li>into all of it, new and old, it mixes the compost in its hopper (see {@link TillerCompost}): Vermicompost makes the
 *       soil rich, and a fertilizer (the first in the hopper that the soil wants) feeds it. When the hopper runs dry it
 *       takes compost from the tractor's toolbox, then the Farm Trailer.</li>
 * </ul>
 *
 * It never touches crops, saplings or the farmland under them. Right-click it to open its hopper, or right-click it with
 * compost to tip that straight in.
 */
public class RotaryTillerEntity extends StorageAttachmentEntity {
    public static final int ROWS = 1;
    /** Half the width of the strip it works: five rows. */
    public static final double TILLER_HALF_WIDTH = 2.0;
    /** Half the width of the strip it works with wings: seven rows. */
    public static final double WINGED_TILLER_HALF_WIDTH = 3.0;
    /** How fast the rotor turns once it's up to speed, in radians a tick. The tractor's power take-off turns it, not the ground. */
    public static final float ROTOR_SPEED = 0.9F;
    /** How quickly the rotor gets up to speed, or runs down, in radians a tick each tick. */
    private static final float ROTOR_SPIN_UP = 0.06F;
    /** How far behind its middle the back of its hood is, in blocks, where the soil flies out. */
    private static final double HOOD_BACK = 7.0 / 16.0;
    /** How many compost items fill the hopper to its brim, as it's drawn. */
    public static final int HOPPER_SHOWS_FULL = 96;

    /** How much compost is in its hopper, as players nearby see it heaped there. */
    private static final EntityDataAccessor<Integer> DATA_COMPOST = SynchedEntityData.defineId(RotaryTillerEntity.class, EntityDataSerializers.INT);

    /** How many more blocks of farmland the Vermicompost it's taken out of the hopper will make rich. */
    private int richLeft;
    /** The fertilizer it's taken out of the hopper and is working in, if any, and for how many more blocks. */
    @Nullable
    private TillerCompost feed;
    private int feedLeft;
    /** Set while it's been mixing compost in, so it says once when that runs out (and not on every block after). */
    private boolean mixing;

    /** How far the rotor has turned, on the client, in radians, and how fast it's turning. */
    private float rotor;
    private float rotorO;
    private float rotorSpeed;

    public RotaryTillerEntity(EntityType<? extends RotaryTillerEntity> type, Level level) {
        super(type, level, ROWS);
        storage().addListener(container -> {
            if (!level().isClientSide()) {
                entityData.set(DATA_COMPOST, compostIn(storage()));
            }
        });
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COMPOST, 0);
    }

    @Override
    public Item item() {
        return RotaryTillers.ITEM.get();
    }

    @Override
    protected MenuType<ChestMenu> menuType() {
        return RotaryTillers.MENU.get();
    }

    /** Its hopper only takes compost: Vermicompost, Fertilizer, Manure and the Growth, Quality and Yield Fertilizers. */
    @Override
    public boolean mayPlace(ItemStack stack) {
        return TillerCompost.isCompost(stack);
    }

    /** Five rows, or seven with wings. */
    @Override
    public double halfWidth() {
        return hasWings() ? WINGED_TILLER_HALF_WIDTH : TILLER_HALF_WIDTH;
    }

    @Override
    protected SoundEvent workSound() {
        return SoundEvents.ROOTED_DIRT_BREAK;
    }

    @Override
    protected Component loweredMessage() {
        String key = hasCompost() ? "attachment.reikosfarming.rotary_tiller.lowered" : "attachment.reikosfarming.rotary_tiller.lowered_empty";
        return Component.translatable(key, rows());
    }

    /** Behind the leveling board that trails off the back of the hood. */
    @Override
    public double rearHitch() {
        return 14.0 / 16.0;
    }

    /** How much compost is in its hopper, as this side sees it: the server knows, and tells players nearby. */
    public int compost() {
        return entityData.get(DATA_COMPOST);
    }

    /** How far the rotor has turned, in radians, for drawing it. */
    public float rotor(float partialTick) {
        return Mth.lerp(partialTick, rotorO, rotor);
    }

    /** The compost it's taken out of the hopper and not yet mixed in all of. */
    public TillerLoad load() {
        return new TillerLoad(richLeft, Optional.ofNullable(feedLeft > 0 ? feed : null), feed != null ? feedLeft : 0);
    }

    /** Sets the compost it's taken out of the hopper and not yet mixed in. */
    public void setLoad(TillerLoad load) {
        richLeft = Math.max(0, load.richLeft());
        feed = load.feed().orElse(null);
        feedLeft = feed != null ? Math.max(0, load.feedLeft()) : 0;
    }

    /** The wide hood is drawn well outside its hitbox: keep drawing it while any of it is in sight. */
    @Override
    public AABB getBoundingBoxForCulling() {
        double reach = halfWidth() + 1.0;
        return getBoundingBox().inflate(reach, 0.0, reach).expandTowards(0.0, 0.5, 0.0);
    }

    // --- Tilling

    /**
     * Tills the ground at {@code ground} into farmland (or works the farmland there over again, if nothing's growing on it),
     * chewing the grass on it under, and mixes compost in.
     */
    @Override
    protected boolean work(ServerLevel level, BlockPos ground, Player driver) {
        BlockState soil = level.getBlockState(ground);
        boolean tills = soil.is(ModTags.Blocks.PLOWABLE);
        if (!tills && !Soils.isFarmland(soil)) {
            return false;
        }
        BlockPos above = ground.above();
        BlockState cover = level.getBlockState(above);
        boolean chewsUnder = !cover.isAir();
        if (chewsUnder && !PlowEntity.isPlowedUnder(cover)) {
            return false; // crops, saplings, anything solid: left alone, and the ground under them too
        }
        if (!mayChange(level, ground, driver) || chewsUnder && !mayChange(level, above, driver)) {
            return false;
        }
        boolean worked = false;
        if (chewsUnder) {
            // Taking away the lower half of tall grass takes the upper half with it, without dropping anything.
            level.setBlock(above, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            level.gameEvent(GameEvent.BLOCK_DESTROY, above, GameEvent.Context.of(driver, cover));
            worked = true;
        }
        if (tills) {
            BlockState farmland = Blocks.FARMLAND.defaultBlockState();
            level.setBlock(ground, farmland, Block.UPDATE_ALL_IMMEDIATE);
            level.gameEvent(GameEvent.BLOCK_CHANGE, ground, GameEvent.Context.of(driver, farmland));
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, soil), ground.getX() + 0.5, ground.getY() + 1.0,
                    ground.getZ() + 0.5, 4, 0.35, 0.1, 0.35, 0.0);
            if (soil.is(Soils.WORM_SOIL) && Earthworms.rollWorm(level, ground, random)) {
                stow(level, new ItemStack(Soils.EARTHWORM.get()));
            }
            // Breaking new ground turns up stones now and then.
            io.github.reiko45.reikosfarming.fieldstone.StonyGround.turnUp(level, ground, random);
            worked = true;
        }
        if (mixIn(level, ground, driver)) {
            worked = true;
        }
        return worked;
    }

    /**
     * Mixes compost into the farmland at {@code soil}: Vermicompost if it would make it richer, and the fertilizer it's
     * working in if the soil wants it, or else the first in the hopper (then the toolbox, then the trailer) that it does.
     * Returns whether it mixed anything in.
     */
    private boolean mixIn(ServerLevel level, BlockPos soil, Player driver) {
        boolean mixed = false;
        if (TillerCompost.VERMICOMPOST.wanted(level, soil)
                && (richLeft > 0 || take(compost -> compost == TillerCompost.VERMICOMPOST, driver) != null)) {
            if (richLeft <= 0) {
                richLeft = TillerCompost.VERMICOMPOST.blocks();
            }
            TillerCompost.VERMICOMPOST.mixInto(level, soil);
            richLeft--;
            mixed = true;
        }
        if (feed == null || feedLeft <= 0) {
            feed = take(compost -> !compost.enriches() && compost.wanted(level, soil), driver);
            feedLeft = feed != null ? feed.blocks() : 0;
        }
        if (feed != null && feed.wanted(level, soil)) {
            feed.mixInto(level, soil);
            if (--feedLeft <= 0) {
                feed = null;
            }
            mixed = true;
        }
        if (mixed) {
            mixing = true;
            level.sendParticles(ParticleTypes.COMPOSTER, soil.getX() + 0.5, soil.getY() + 1.0, soil.getZ() + 0.5, 3, 0.3, 0.05, 0.3, 0.0);
        } else if (mixing && !hasCompost()) {
            mixing = false;
            driver.displayClientMessage(Component.translatable("attachment.reikosfarming.rotary_tiller.out_of_compost"), true);
        }
        return mixed;
    }

    /**
     * Takes one item of compost that {@code wanted} accepts out of its hopper, or else the tractor's toolbox, or else the Farm
     * Trailer, and returns what it was; null if there's none. A driver in creative mode doesn't use it up.
     */
    @Nullable
    private TillerCompost take(Predicate<TillerCompost> wanted, Player driver) {
        for (Container store : stores()) {
            for (int slot = 0; slot < store.getContainerSize(); slot++) {
                ItemStack stack = store.getItem(slot);
                TillerCompost compost = TillerCompost.of(stack);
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

    /** Where it looks for compost: its hopper, then the tractor's toolbox, then the Farm Trailer (while it's working). */
    private List<Container> stores() {
        List<Container> stores = new ArrayList<>(3);
        stores.add(storage());
        if (toolbox() != null) {
            stores.add(toolbox().storage());
        }
        if (trailer() != null) {
            stores.add(trailer().bed());
        }
        return stores;
    }

    /** Whether it has any compost to mix in: some taken out of the hopper already, or some in the hopper, toolbox or trailer. */
    private boolean hasCompost() {
        if (!load().isEmpty()) {
            return true;
        }
        List<Container> stores = new ArrayList<>(stores());
        CarEntity tractor = tractor();
        if (tractor != null && toolbox() == null) { // not working just now: look the toolbox and trailer up
            ToolboxEntity box = find(tractor, ToolboxEntity.class);
            FarmTrailerEntity trailer = FarmTrailerEntity.of(tractor);
            if (box != null) {
                stores.add(box.storage());
            }
            if (trailer != null) {
                stores.add(trailer.bed());
            }
        }
        for (Container store : stores) {
            if (compostIn(store) > 0) {
                return true;
            }
        }
        return false;
    }

    /** How many items of compost {@code container} holds. */
    private static int compostIn(Container container) {
        int count = 0;
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);
            if (TillerCompost.isCompost(stack)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    /** Puts an Earthworm it turned up in the Farm Trailer behind it, or else the tractor's toolbox, or else drops it behind. */
    private void stow(ServerLevel level, ItemStack stack) {
        ItemStack left = stack;
        FarmTrailerEntity trailer = trailer();
        ToolboxEntity toolbox = toolbox();
        if (trailer != null) {
            left = trailer.load(left);
        }
        if (!left.isEmpty() && toolbox != null) {
            left = toolbox.storage().addItem(left);
        }
        if (!left.isEmpty()) {
            Vec3 back = position().subtract(Vec3.directionFromRotation(0.0F, getYRot()).scale(rearHitch() + 0.25));
            Block.popResource(level, BlockPos.containing(back.x, getY() + 0.5, back.z), left);
        }
    }

    // --- Filling by hand

    /** Right-clicked with compost: tips as much of it as fits into the hopper. Anything else opens the hopper. */
    @Override
    protected boolean useWith(Player player, InteractionHand hand, ItemStack held) {
        if (!TillerCompost.isCompost(held)) {
            return false;
        }
        Component name = held.getHoverName();
        int before = held.getCount();
        ItemStack left = storage().addItem(held.copy());
        int added = before - left.getCount();
        if (added <= 0) {
            player.displayClientMessage(Component.translatable("attachment.reikosfarming.rotary_tiller.full"), true);
            return true;
        }
        if (!player.hasInfiniteMaterials()) {
            held.shrink(added);
        }
        playSound(SoundEvents.COMPOSTER_FILL, 1.0F, 0.9F);
        player.displayClientMessage(Component.translatable("attachment.reikosfarming.rotary_tiller.filled", added, name,
                compostIn(storage())), true);
        return true;
    }

    // --- The rotor and flying soil, on the client

    @Override
    protected void clientTick(@Nullable CarEntity tractor, Vec3 before) {
        super.clientTick(tractor, before);
        rotorO = rotor;
        boolean running = tractor != null && isLowered() && tractor.getControllingPassenger() != null;
        rotorSpeed = Mth.approach(rotorSpeed, running ? ROTOR_SPEED : 0.0F, ROTOR_SPIN_UP);
        rotor += rotorSpeed;
        if (rotor > Mth.TWO_PI * 64.0F) {
            rotor -= Mth.TWO_PI * 64.0F;
            rotorO -= Mth.TWO_PI * 64.0F;
        }
        if (!running || lift(1.0F) > 0.05F) {
            return;
        }
        Vec3 forward = Vec3.directionFromRotation(0.0F, getYRot());
        double moved = (getX() - before.x) * forward.x + (getZ() - before.z) * forward.z;
        if (moved < MIN_MOVE * 0.5 || moved > MAX_MOVE) {
            return;
        }
        // Soil thrown up off the back of the rotor, against the hood and out over the leveling board.
        Vec3 side = new Vec3(forward.z, 0.0, -forward.x);
        Vec3 back = position().subtract(forward.scale(HOOD_BACK));
        double half = halfWidth();
        for (double s = -half; s <= half + 1.0E-6; s += 0.5) {
            if (random.nextFloat() > 0.35F) {
                continue;
            }
            double x = back.x + side.x * s + (random.nextDouble() - 0.5) * 0.4;
            double z = back.z + side.z * s + (random.nextDouble() - 0.5) * 0.4;
            BlockState ground = level().getBlockState(BlockPos.containing(x, getY() - 0.5, z));
            if (ground.isAir() || !ground.getFluidState().isEmpty()) {
                continue;
            }
            level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground), x, getY() + 0.25 + random.nextDouble() * 0.3, z,
                    -forward.x * 0.6, 0.5, -forward.z * 0.6);
        }
    }

    // --- Saving

    @Override
    public void loadFromItem(ItemStack stack) {
        super.loadFromItem(stack);
        entityData.set(DATA_COMPOST, compostIn(storage()));
        TillerLoad kept = stack.get(RotaryTillers.LOAD.get());
        if (kept != null) {
            setLoad(kept);
        }
    }

    @Override
    public ItemStack toItem() {
        ItemStack stack = super.toItem();
        TillerLoad load = load();
        if (!load.isEmpty()) {
            stack.set(RotaryTillers.LOAD.get(), load);
        }
        return stack;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        richLeft = Math.max(0, tag.getInt("RichLeft"));
        feed = tag.contains("Feed") ? TillerCompost.CODEC.byName(tag.getString("Feed")) : null;
        feedLeft = feed != null ? Math.max(0, tag.getInt("FeedLeft")) : 0;
        mixing = tag.getBoolean("Mixing");
        entityData.set(DATA_COMPOST, compostIn(storage()));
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
        if (mixing) {
            tag.putBoolean("Mixing", true);
        }
    }
}
