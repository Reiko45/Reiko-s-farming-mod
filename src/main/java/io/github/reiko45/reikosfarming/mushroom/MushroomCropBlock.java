package io.github.reiko45.reikosfarming.mushroom;

import io.github.reiko45.reikosfarming.Config;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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
 */
public class MushroomCropBlock extends CropBlock {
    public static final int MAX_AGE = 3;
    public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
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
        if (!level.isAreaLoaded(pos, 1) || isMaxAge(state) || !isDarkEnough(level, pos)) {
            return;
        }
        double chance = Config.MUSHROOM_GROWTH_CHANCE.get() * (truffle ? 0.5 : 1.0);
        if (CommonHooks.canCropGrow(level, pos, state, random.nextDouble() < chance)) {
            level.setBlock(pos, getStateForAge(getAge(state) + 1), Block.UPDATE_CLIENTS);
            CommonHooks.fireCropGrowPost(level, pos, state);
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
