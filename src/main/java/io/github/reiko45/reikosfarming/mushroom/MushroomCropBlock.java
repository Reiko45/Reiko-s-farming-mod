package io.github.reiko45.reikosfarming.mushroom;

import io.github.reiko45.reikosfarming.Config;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.CommonHooks;

/**
 * A brown or red mushroom or a Black Truffle growing on a Mushroom Bed. It grows like vanilla
 * beetroot, in four stages, but only on a Mushroom Bed and only in the dark: at light
 * {@link Config#MUSHROOM_MAX_LIGHT} or less (truffles {@link Config#TRUFFLE_MAX_LIGHT}). Daylight
 * counts as full light at any time of day, so a bed under the open sky never grows.
 *
 * <p>Being a {@link CropBlock} in {@code #reikosfarming:right_click_harvestable} is what lets
 * right-click harvest, sickles and the Auto-Harvester pick and replant it with no special code.
 * It is kept out of {@code #minecraft:crops}, so it doesn't catch blight, isn't watered and bees
 * don't tend it.
 *
 * <p>A ripe one left on its bed spreads: now and then its spores settle on an empty Mushroom Bed
 * close by ({@link #spread}), and a young one of the same kind sprouts there. A
 * {@link SporeJarItem Spore Jar} carries spores to beds further away.
 */
public class MushroomCropBlock extends CropBlock {
    public static final int MAX_AGE = 3;
    public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
    /** How far, in blocks, a ripe crop's spores reach to sprout on another Mushroom Bed. */
    public static final int SPREAD_RADIUS = 2;
    private static final VoxelShape[] SHAPE_BY_AGE = {
            Block.box(5.0, 0.0, 5.0, 11.0, 3.0, 11.0),
            Block.box(4.0, 0.0, 4.0, 12.0, 5.0, 12.0),
            Block.box(3.0, 0.0, 3.0, 13.0, 7.0, 13.0),
            Block.box(2.0, 0.0, 2.0, 14.0, 9.0, 14.0)
    };

    private final Supplier<? extends ItemLike> spawn;
    private final boolean truffle;

    public MushroomCropBlock(Properties properties, Supplier<? extends ItemLike> spawn, boolean truffle) {
        super(properties);
        this.spawn = spawn;
        this.truffle = truffle;
    }

    /** What is planted to grow this, and what it gives back when picked unripe: the mushroom or truffle itself. */
    public ItemLike spawn() {
        return spawn.get();
    }

    public boolean isTruffle() {
        return truffle;
    }

    /** The brightest light this grows in. */
    public int maxLight() {
        return truffle ? Config.TRUFFLE_MAX_LIGHT.get() : Config.MUSHROOM_MAX_LIGHT.get();
    }

    /** The light that counts for growing: the brighter of block light and sky light, with the sky always at full daylight. */
    public static int lightAt(LevelReader level, BlockPos pos) {
        return level.getRawBrightness(pos, 0);
    }

    public boolean isDarkEnough(LevelReader level, BlockPos pos) {
        return lightAt(level, pos) <= maxLight();
    }

    @Override
    protected IntegerProperty getAgeProperty() {
        return AGE;
    }

    @Override
    public int getMaxAge() {
        return MAX_AGE;
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return spawn.get();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE_BY_AGE[getAge(state)];
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getBlock() instanceof MushroomBedBlock;
    }

    /** Needs a Mushroom Bed under it, and nothing else: unlike a crop, it doesn't pop off in the dark. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return mayPlaceOn(level.getBlockState(below), level, below);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.isAreaLoaded(pos, SPREAD_RADIUS) || !isDarkEnough(level, pos)) {
            return;
        }
        if (isMaxAge(state)) {
            double spread = Config.MUSHROOM_SPREAD_CHANCE.get() * (truffle ? 0.5 : 1.0);
            if (random.nextDouble() < spread) {
                spread(level, pos, random);
            }
            return;
        }
        double chance = Config.MUSHROOM_GROWTH_CHANCE.get() * (truffle ? 0.5 : 1.0);
        if (CommonHooks.canCropGrow(level, pos, state, random.nextDouble() < chance)) {
            level.setBlock(pos, getStateForAge(getAge(state) + 1), Block.UPDATE_CLIENTS);
            CommonHooks.fireCropGrowPost(level, pos, state);
        }
    }

    /**
     * Lets spores drift from this ripe crop onto an empty Mushroom Bed within {@value #SPREAD_RADIUS}
     * blocks (and a block up or down), where a young crop of the same kind sprouts. Only beds dark
     * enough for this crop count. Returns where it sprouted, or null if no bed nearby was free.
     */
    @Nullable
    public BlockPos spread(ServerLevel level, BlockPos pos, RandomSource random) {
        List<BlockPos> free = new ArrayList<>();
        BlockPos bed = pos.below();
        for (BlockPos other : BlockPos.betweenClosed(bed.offset(-SPREAD_RADIUS, -1, -SPREAD_RADIUS), bed.offset(SPREAD_RADIUS, 1, SPREAD_RADIUS))) {
            BlockPos spot = other.above();
            if (!other.equals(bed) && level.getBlockState(other).getBlock() instanceof MushroomBedBlock
                    && level.isEmptyBlock(spot) && isDarkEnough(level, spot)) {
                free.add(spot.immutable());
            }
        }
        if (free.isEmpty()) {
            return null;
        }
        BlockPos target = free.get(random.nextInt(free.size()));
        BlockState sprout = getStateForAge(0);
        level.setBlock(target, sprout, Block.UPDATE_ALL);
        level.gameEvent(GameEvent.BLOCK_PLACE, target, GameEvent.Context.of(sprout));
        level.playSound(null, target, SoundEvents.FUNGUS_PLACE, SoundSource.BLOCKS, 0.6F, 1.2F);
        level.sendParticles(ParticleTypes.MYCELIUM, target.getX() + 0.5, target.getY() + 0.3, target.getZ() + 0.5, 12, 0.3, 0.2, 0.3, 0.0);
        return target;
    }

    /** Ripe mushrooms and truffles give off a few drifting spores. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (isMaxAge(state) && random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.MYCELIUM, pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 0.4 + random.nextDouble() * 0.3,
                    pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0.0, 0.0, 0.0);
        }
    }

    /** Bone meal works too, but only where it could grow anyway: in the dark. */
    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return super.isValidBonemealTarget(level, pos, state) && isDarkEnough(level, pos);
    }

    /** One stage per bone meal, since there are only four. */
    @Override
    protected int getBonemealAgeIncrease(Level level) {
        return 1;
    }

    /** With an item in hand, the item gets used (bone meal, say). With an empty hand, see {@link #useWithoutItem}. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        return stack.isEmpty() ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    /** Right-clicked with an empty hand while still growing: says whether it is dark enough. Ripe ones are harvested instead. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (isMaxAge(state)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            int light = lightAt(level, pos);
            player.displayClientMessage(light <= maxLight()
                    ? Component.translatable("block.reikosfarming.mushroom_crop.growing", light)
                    : Component.translatable("block.reikosfarming.mushroom_crop.too_bright", light, maxLight()), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
