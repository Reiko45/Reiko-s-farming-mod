package io.github.reiko45.reikosfarming.tractor;

import com.reiko.cars.car.CarEntity;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.clippings.Clippings;
import io.github.reiko45.reikosfarming.hedge.HedgeBlock;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A Hedge Cutter on a Farm Tractor: a flail head on a jointed arm that reaches out to one side of the tractor. Lowered, and driven
 * along a hedgerow or a field's edge, it trims what grows beside the tractor, two to three blocks out (two to four with a Wing Kit's
 * second head) and from the ground up to three blocks high:
 *
 * <ul>
 *   <li>a hedge that has grown out since it was last cut (in blossom or berry) goes back to leaf, as shears would leave it, and
 *       its ripe berries or elderflowers are knocked off and kept;</li>
 *   <li>grass, ferns and vines on the verge ({@code #reikosfarming:hedge_cutter_greens}) and dead bushes
 *       ({@code #reikosfarming:hedge_cutter_brush}) are cut down;</li>
 *   <li>the leaves of trees overhanging the edge are cut back (not leaves a player placed; config {@code hedgeCutterTrimsTrees}).</li>
 * </ul>
 *
 * <p>The clippings come out as {@link Clippings#MULCH Mulch} and {@link Clippings#KINDLING Kindling} (from the loot tables
 * {@code reikosfarming:gameplay/hedge_cutter/<hedge|leaves|greens|brush>}) and go into the Farm Trailer behind it, then the tractor's
 * toolbox; when neither has room they drop at the foot of the hedge.
 *
 * <p>The arm works on the right of the tractor; right-click the cutter to swing it round to the left.
 */
public class HedgeCutterEntity extends AttachmentEntity {
    /** How far out to the side the middle of the flail head is, in blocks: it trims the two blocks two and three out. */
    public static final double REACH = 2.5;
    /** Half the width of the strip the head trims: two blocks. */
    public static final double HEAD_HALF_WIDTH = 0.5;
    /** How far out the middle of the two heads is with a Wing Kit's second head bolted on: they trim two to four blocks out. */
    public static final double WINGED_REACH = 3.0;
    /** Half the width of the strip the two heads trim: three blocks. */
    public static final double WINGED_HEAD_HALF_WIDTH = 1.0;
    /** How high it trims, in blocks above the ground the tractor stands on. */
    public static final int HEIGHT = 3;
    /** How fast the flails turn once they're up to speed, in radians a tick. */
    public static final float ROTOR_SPEED = 1.3F;
    private static final float ROTOR_SPIN_UP = 0.1F;

    private static final EntityDataAccessor<Boolean> DATA_ARM_LEFT = SynchedEntityData.defineId(HedgeCutterEntity.class, EntityDataSerializers.BOOLEAN);

    /** How far the flails have turned, on the client, in radians, and how fast they're turning. */
    private float rotor;
    private float rotorO;
    private float rotorSpeed;
    /** Which way the arm points, on the client: -1 right to 1 left, swinging between, for drawing it. */
    private float side = -1.0F;
    private float sideO = -1.0F;

    public HedgeCutterEntity(EntityType<? extends HedgeCutterEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ARM_LEFT, false);
    }

    @Override
    public Item item() {
        return HedgeCutters.HEDGE_CUTTER.get();
    }

    /** Whether the arm reaches out to the left of the tractor; otherwise it reaches out to the right. */
    public boolean armLeft() {
        return entityData.get(DATA_ARM_LEFT);
    }

    public void setArmLeft(boolean left) {
        entityData.set(DATA_ARM_LEFT, left);
    }

    private Component sideName() {
        return Component.translatable(armLeft() ? "snow_plow.reikosfarming.left" : "snow_plow.reikosfarming.right");
    }

    /** Two blocks deep, or three with the Wing Kit's second head. */
    @Override
    public double halfWidth() {
        return hasWings() ? WINGED_HEAD_HALF_WIDTH : HEAD_HALF_WIDTH;
    }

    /** Out to the side its arm reaches. */
    @Override
    protected double workAside() {
        return (armLeft() ? 1.0 : -1.0) * (hasWings() ? WINGED_REACH : REACH);
    }

    @Override
    protected SoundEvent workSound() {
        return SoundEvents.GROWING_PLANT_CROP;
    }

    @Override
    protected Component loweredMessage() {
        return Component.translatable("attachment.reikosfarming.hedge_cutter.lowered", sideName(), rows());
    }

    /** On the back of the headstock. */
    @Override
    public double rearHitch() {
        return 10.0 / 16.0;
    }

    /** Right-click it to swing the arm round to the other side of the tractor. */
    @Override
    protected void use(Player player) {
        setArmLeft(!armLeft());
        playSound(SoundEvents.PISTON_EXTEND, 0.6F, 0.8F);
        player.displayClientMessage(Component.translatable("attachment.reikosfarming.hedge_cutter.swung", sideName()), true);
    }

    /** A Wing Kit bolts a second flail head on the end of the first: it trims a block deeper. */
    @Override
    public boolean fitWings(Player player, ItemStack kit) {
        if (hasWings()) {
            player.displayClientMessage(Component.translatable("attachment.reikosfarming.wings.already", getName()), true);
            return false;
        }
        setWings(true);
        kit.consume(1, player);
        playSound(SoundEvents.SMITHING_TABLE_USE, 0.8F, 1.1F);
        player.displayClientMessage(Component.translatable("attachment.reikosfarming.hedge_cutter.wings", rows()), true);
        return true;
    }

    // ---- trimming

    /** Trims what grows on and over {@code ground}, beside the tractor, up to three blocks high. */
    @Override
    protected boolean work(ServerLevel level, BlockPos ground, Player driver) {
        boolean any = false;
        for (int up = 1; up <= HEIGHT; up++) {
            if (trim(level, ground.above(up), driver)) {
                any = true;
            }
        }
        return any;
    }

    /** What the cutter makes of a block: the loot table of its clippings, or null if it leaves it be. */
    @Nullable
    public static ResourceKey<LootTable> clippingsOf(BlockState state) {
        if (state.getBlock() instanceof HedgeBlock) {
            return state.getValue(HedgeBlock.AGE) > HedgeBlock.LEAF ? Clippings.HEDGE_CLIPPINGS : null;
        }
        if (state.is(BlockTags.LEAVES)) {
            // Only leaves that grew on a tree: ones a player placed stay.
            boolean natural = state.hasProperty(LeavesBlock.PERSISTENT) && !state.getValue(LeavesBlock.PERSISTENT);
            return natural && Config.HEDGE_CUTTER_TRIMS_TREES.get() ? Clippings.LEAF_CLIPPINGS : null;
        }
        if (state.is(Clippings.HEDGE_CUTTER_GREENS)) {
            return Clippings.GREEN_CLIPPINGS;
        }
        return state.is(Clippings.HEDGE_CUTTER_BRUSH) ? Clippings.BRUSH_CLIPPINGS : null;
    }

    /**
     * Trims the block at {@code pos} as {@code driver}, if it's something the cutter cuts and they may change it, and stows the
     * clippings. Returns whether it cut anything.
     */
    private boolean trim(ServerLevel level, BlockPos pos, Player driver) {
        BlockState state = level.getBlockState(pos);
        ResourceKey<LootTable> clippings = clippingsOf(state);
        if (clippings == null) {
            return false;
        }
        boolean tall = state.getBlock() instanceof DoublePlantBlock;
        BlockPos at = tall && state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
        if (!mayChange(level, at, driver)) {
            return false;
        }
        List<ItemStack> cut = new ArrayList<>();
        if (state.getBlock() instanceof HedgeBlock) {
            trimHedge(level, pos, state, driver, cut);
        } else {
            BlockState plant = level.getBlockState(at);
            level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, at, Block.getId(plant));
            // Taking away a tall plant's lower half takes its upper half with it, without dropping anything.
            level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            level.gameEvent(GameEvent.BLOCK_DESTROY, at, GameEvent.Context.of(driver, plant));
        }
        for (int roll = 0; roll < (tall ? 2 : 1); roll++) {
            cut.addAll(roll(level, clippings, at, state, driver));
        }
        stow(level, at, cut);
        return true;
    }

    /** Cuts a grown-out hedge back to leaf; any ripe berries (or an elder's flowers) on it go into {@code cut}. */
    private static void trimHedge(ServerLevel level, BlockPos pos, BlockState state, Player driver, List<ItemStack> cut) {
        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(state));
        if (!HedgeBlock.pick(level, pos, state, null, cut::add)) {
            BlockState trimmed = state.setValue(HedgeBlock.AGE, HedgeBlock.LEAF);
            level.setBlock(pos, trimmed, Block.UPDATE_CLIENTS);
            level.gameEvent(GameEvent.SHEAR, pos, GameEvent.Context.of(driver, trimmed));
        }
    }

    private List<ItemStack> roll(ServerLevel level, ResourceKey<LootTable> table, BlockPos pos, BlockState state, Player driver) {
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                .withParameter(LootContextParams.BLOCK_STATE, state)
                .withParameter(LootContextParams.TOOL, new ItemStack(item()))
                .withOptionalParameter(LootContextParams.THIS_ENTITY, driver)
                .create(LootContextParamSets.BLOCK);
        return level.getServer().reloadableRegistries().getLootTable(table).getRandomItems(params);
    }

    /**
     * Puts the clippings into the Farm Trailer behind, or else the tractor's toolbox; what fits in neither drops at the foot of
     * what was cut.
     */
    private void stow(ServerLevel level, BlockPos pos, List<ItemStack> cut) {
        FarmTrailerEntity trailer = trailer();
        ToolboxEntity toolbox = toolbox();
        for (ItemStack stack : cut) {
            ItemStack left = stack;
            if (!left.isEmpty() && trailer != null) {
                left = trailer.load(left);
            }
            if (!left.isEmpty() && toolbox != null) {
                left = toolbox.storage().addItem(left);
            }
            if (!left.isEmpty()) {
                Block.popResource(level, pos, left);
            }
        }
    }

    // ---- the arm and flails, on the client

    /** How far the flails have turned, in radians, for drawing them. */
    public float rotor(float partialTick) {
        return Mth.lerp(partialTick, rotorO, rotor);
    }

    /** Which way the arm points, from -1 (right) to 1 (left), swinging between, for drawing it. */
    public float side(float partialTick) {
        return Mth.lerp(partialTick, sideO, side);
    }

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
        sideO = side;
        side = Mth.approach(side, armLeft() ? 1.0F : -1.0F, 0.12F);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_ARM_LEFT.equals(key) && firstTick) {
            // An arm that comes into sight is drawn where it points straight away, not swinging round to it.
            side = sideO = armLeft() ? 1.0F : -1.0F;
        }
    }

    /** The arm reaches well out past its body. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(3.5, 2.5, 3.5);
    }

    // ---- saving

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setArmLeft(tag.getBoolean("ArmLeft"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (armLeft()) {
            tag.putBoolean("ArmLeft", true);
        }
    }
}
