package io.github.reiko45.reikosfarming.vineyard;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.fruit.GreenhouseFruits;
import io.github.reiko45.reikosfarming.quality.CropQualityModifier;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.ItemAbilities;

/**
 * A wooden lattice (the Trellis) that grape vines and hop bines climb. Stack them to make a taller vine.
 *
 * <ul>
 *   <li>Stand it on soil (dirt, grass or farmland) and right-click it with grapes, or grape seeds,
 *       to plant a vine. Red grapes plant a red vine, green grapes a green one: this mod's grapes
 *       or HarvestCraft 2's. Hops plant a hop bine, which grows the same way and gives hops. Melon
 *       seeds and cantaloupe seeds plant melon and cantaloupe vines, which are greenhouse fruit:
 *       they grow best indoors (see {@link GreenhouseFruits}).</li>
 *   <li>The vine grows through {@value #MAX_AGE} stages, and from its third stage it climbs into an
 *       empty trellis above it. A vine needs a vine below it all the way down to the soil, or it
 *       withers.</li>
 *   <li>Right-click a ripe vine to pick its grapes; the vine stays and grows another bunch. Sickles,
 *       the Auto-Harvester and the tractor's harvester pick them too. Shears cut a vine off.</li>
 *   <li>It's a crop to the rest of the mod: sprinklers, bees, Fertilizer and greenhouses speed it up,
 *       and fertilizer in the farmland under the bottom vine works for the whole vine.</li>
 * </ul>
 */
public class GrapeTrellisBlock extends Block implements BonemealableBlock {
    public static final MapCodec<GrapeTrellisBlock> CODEC = simpleCodec(GrapeTrellisBlock::new);
    /** Which way the lattice runs. */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final EnumProperty<VineKind> VINE = EnumProperty.create("vine", VineKind.class);
    public static final int MAX_AGE = 3;
    public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
    /** The age a vine goes back to when its grapes are picked: leafy, ready to flower again. */
    public static final int PICKED_AGE = 1;
    /** One chance in this, each random tick in good light, that a vine grows a stage. */
    public static final int GROWTH_ODDS = 5;
    /** One chance in this, each random tick, that a grown vine climbs into an empty trellis above it. */
    public static final int CLIMB_ODDS = 3;
    /** Light a vine needs to grow, like crops. */
    public static final int MIN_LIGHT = 9;
    /** Tallest vine looked down when finding its roots. */
    public static final int MAX_HEIGHT = 16;

    private static final VoxelShape PANEL_X = box(0, 0, 7, 16, 16, 9);
    private static final VoxelShape PANEL_Z = box(7, 0, 0, 9, 16, 16);
    private static final VoxelShape LEAFY_X = box(0, 0, 4, 16, 16, 12);
    private static final VoxelShape LEAFY_Z = box(4, 0, 0, 12, 16, 16);

    public GrapeTrellisBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(VINE, VineKind.NONE).setValue(AGE, 0));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, VINE, AGE);
    }

    // --- Shape and placement

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean x = state.getValue(AXIS) == Direction.Axis.X;
        if (state.getValue(VINE) == VineKind.NONE) {
            return x ? PANEL_X : PANEL_Z;
        }
        return x ? LEAFY_X : LEAFY_Z;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? PANEL_X : PANEL_Z;
    }

    /** Runs across the placer's view, so they see the lattice face on; on top of another trellis, lines up with it. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState below = context.getLevel().getBlockState(context.getClickedPos().below());
        Direction.Axis axis = below.getBlock() instanceof GrapeTrellisBlock
                ? below.getValue(AXIS)
                : context.getHorizontalDirection().getClockWise().getAxis();
        return defaultBlockState().setValue(AXIS, axis);
    }

    /** Stands on soil, on anything with a solid top, or on another trellis. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.getBlock() instanceof GrapeTrellisBlock || below.is(Vineyard.VINE_SOIL)
                || below.isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        if (direction == Direction.DOWN) {
            if (!state.canSurvive(level, pos)) {
                return Blocks.AIR.defaultBlockState();
            }
            if (state.getValue(VINE) != VineKind.NONE && rootSoil(level, pos) == null) {
                return wither(state); // the vine below it was cut off
            }
        }
        return state;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        if (rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90) {
            return state.setValue(AXIS, state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
        }
        return state;
    }

    // --- The vine

    /** Whether {@code state} is a vine with ripe grapes (or hops). */
    public static boolean isRipe(BlockState state) {
        return state.getBlock() instanceof GrapeTrellisBlock && state.getValue(VINE) != VineKind.NONE && state.getValue(AGE) == MAX_AGE;
    }

    /** The same trellis with no vine. */
    public static BlockState wither(BlockState state) {
        return state.setValue(VINE, VineKind.NONE).setValue(AGE, 0);
    }

    /**
     * The soil the vine on the trellis at {@code pos} grows from: the block under the bottom
     * trellis, if every trellis between has a vine and that block is soil
     * ({@code reikosfarming:vine_soil}). Null if the vine has no roots.
     */
    @Nullable
    public static BlockPos rootSoil(BlockGetter level, BlockPos pos) {
        BlockPos below = pos.below();
        for (int i = 0; i < MAX_HEIGHT; i++) {
            BlockState state = level.getBlockState(below);
            if (!(state.getBlock() instanceof GrapeTrellisBlock)) {
                return state.is(Vineyard.VINE_SOIL) ? below : null;
            }
            if (state.getValue(VINE) == VineKind.NONE) {
                return null;
            }
            below = below.below();
        }
        return null;
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(VINE) != VineKind.NONE;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(VINE) == VineKind.NONE) {
            return;
        }
        if (rootSoil(level, pos) == null) {
            level.setBlock(pos, wither(state), Block.UPDATE_ALL);
            return;
        }
        int age = state.getValue(AGE);
        if (age < MAX_AGE && level.getRawBrightness(pos, 0) >= MIN_LIGHT
                && CommonHooks.canCropGrow(level, pos, state, random.nextInt(GROWTH_ODDS) == 0)) {
            level.setBlock(pos, state.setValue(AGE, age + 1), Block.UPDATE_CLIENTS);
            CommonHooks.fireCropGrowPost(level, pos, state);
        }
        if (age >= 2 && random.nextInt(CLIMB_ODDS) == 0) {
            climb(level, pos, state);
        }
    }

    /** Grows the vine into the trellis above, if that one's empty. Returns whether it did. */
    public static boolean climb(Level level, BlockPos pos, BlockState state) {
        BlockPos above = pos.above();
        BlockState aboveState = level.getBlockState(above);
        if (!(aboveState.getBlock() instanceof GrapeTrellisBlock) || aboveState.getValue(VINE) != VineKind.NONE) {
            return false;
        }
        level.setBlock(above, aboveState.setValue(VINE, state.getValue(VINE)).setValue(AGE, 0), Block.UPDATE_CLIENTS);
        return true;
    }

    // --- Bone meal (and the Compost Bin's Fertilizer) grow it a stage

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return state.getValue(VINE) != VineKind.NONE && state.getValue(AGE) < MAX_AGE && rootSoil(level, pos) != null;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        level.setBlock(pos, state.setValue(AGE, Math.min(MAX_AGE, state.getValue(AGE) + 1)), Block.UPDATE_CLIENTS);
    }

    // --- Right-clicking: planting, picking, cutting

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        VineKind planting = VineKind.planting(stack);
        if (planting != VineKind.NONE && state.getValue(VINE) == VineKind.NONE) {
            if (!level.getBlockState(pos.below()).is(Vineyard.VINE_SOIL)) {
                if (!level.isClientSide()) {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.grape_trellis.needs_soil"), true);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide());
            }
            if (!level.isClientSide()) {
                BlockState planted = state.setValue(VINE, planting).setValue(AGE, 0);
                level.setBlock(pos, planted, Block.UPDATE_ALL);
                level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, planted));
                level.playSound(null, pos, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0F, 1.0F);
                stack.consume(1, player);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (stack.canPerformAction(ItemAbilities.SHEARS_HARVEST) && state.getValue(VINE) != VineKind.NONE) {
            if (level instanceof ServerLevel serverLevel) {
                if (isRipe(state)) {
                    harvestDrops(serverLevel, pos, state).forEach(grapes -> popResource(level, pos, grapes));
                }
                BlockState cut = wither(state);
                level.setBlock(pos, cut, Block.UPDATE_ALL);
                level.gameEvent(GameEvent.SHEAR, pos, GameEvent.Context.of(player, cut));
                level.playSound(null, pos, SoundEvents.GROWING_PLANT_CROP, SoundSource.BLOCKS, 1.0F, 1.0F);
                stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        // Ripe grapes come off with anything in hand. Otherwise the item does what it does: bone meal
        // grows the vine, another trellis stacks on top.
        return isRipe(state) || stack.isEmpty()
                ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (isRipe(state)) {
            if (level instanceof ServerLevel serverLevel) {
                harvest(serverLevel, pos, state, player, grapes -> popResource(level, pos, grapes));
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (!level.isClientSide()) {
            player.displayClientMessage(status(level, pos, state), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    private static Component status(Level level, BlockPos pos, BlockState state) {
        if (state.getValue(VINE) == VineKind.NONE) {
            return Component.translatable(level.getBlockState(pos.below()).is(Vineyard.VINE_SOIL)
                    ? "block.reikosfarming.grape_trellis.empty" : "block.reikosfarming.grape_trellis.empty_above");
        }
        if (level.getRawBrightness(pos, 0) < MIN_LIGHT) {
            return Component.translatable("block.reikosfarming.grape_trellis.too_dark");
        }
        if (state.getValue(VINE).isGreenhouseFruit() && level instanceof ServerLevel serverLevel) {
            // Melons and cantaloupes say how they're getting on where they are: indoors, outdoors, or too cold.
            return GreenhouseFruits.status(serverLevel, pos, state.getValue(AGE) + 1, MAX_AGE + 1, true);
        }
        return Component.translatable("block.reikosfarming.grape_trellis.growing", state.getValue(AGE) + 1, MAX_AGE + 1);
    }

    /**
     * Picks a ripe vine's grapes and hands them to {@code drops}. The vine stays and grows another
     * bunch. Returns false (and changes nothing) if it isn't ripe.
     */
    public static boolean harvest(ServerLevel level, BlockPos pos, BlockState state, @Nullable Player player, Consumer<ItemStack> drops) {
        if (!isRipe(state)) {
            return false;
        }
        List<ItemStack> grapes = harvestDrops(level, pos, state);
        BlockState picked = state.setValue(AGE, PICKED_AGE);
        level.setBlock(pos, picked, Block.UPDATE_ALL);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, picked));
        level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F,
                0.8F + level.getRandom().nextFloat() * 0.4F);
        grapes.forEach(drops);
        return true;
    }

    /**
     * The grapes (or hops) a ripe vine gives: two or three, with the fertilizer in the soil under the
     * vine used up a harvest (and adding its extra grapes or better quality), and quality rolled.
     */
    public static List<ItemStack> harvestDrops(ServerLevel level, BlockPos pos, BlockState state) {
        VineKind kind = state.getValue(VINE);
        ObjectArrayList<ItemStack> grapes = new ObjectArrayList<>();
        if (kind == VineKind.GOURD) {
            // Gourds come mixed: each one picked is any kind.
            for (int i = kind.pickCount(level.getRandom()); i > 0; i--) {
                grapes.add(new ItemStack(io.github.reiko45.reikosfarming.harvestdecor.GourdKind.random(level.getRandom()).item()));
            }
        } else {
            grapes.add(new ItemStack(kind.produce(), kind.pickCount(level.getRandom())));
        }
        return CropQualityModifier.improveHarvest(grapes, level, rootSoil(level, pos), state, level.getRandom());
    }

    /** Breaking a trellis with ripe grapes drops the grapes too. */
    @Override
    protected void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropExperience) {
        super.spawnAfterBreak(state, level, pos, tool, dropExperience);
        if (isRipe(state)) {
            harvestDrops(level, pos, state).forEach(grapes -> popResource(level, pos, grapes));
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.grape_trellis.hint").withStyle(ChatFormatting.GRAY));
    }
}
