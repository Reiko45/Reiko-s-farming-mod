package io.github.reiko45.reikosfarming.sourdough;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.quality.Quality;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Sourdough Starter: a glass jar of flour and water with a cloth tied over it, where wild yeast lives as long as it's fed.
 *
 * <ul>
 *   <li>Right-click with flour to feed it. A new starter needs {@code sourdoughWakeFeedings} feeds, each once it has risen from
 *       the last, before it wakes; after that each feed makes it rise and dome up, bubbly.</li>
 *   <li>Risen, right-click with an empty hand to take a scoop of Levain, for sourdough loaves, bagels and pretzels in the Bakery
 *       Oven. An established starter (fed {@code sourdoughEstablishedFeedings} times) gives two scoops a rise.</li>
 *   <li>Every feed on time makes it stronger, and a strong starter's levain comes out bronze, then silver, then gold (see
 *       {@link StarterState#levainQuality}). Feeding one that went hungry costs it half its strength.</li>
 *   <li>Left a day it goes hungry, with grey hooch on top: a feed brings it back. Left {@code sourdoughNeglectDays} it goes
 *       moldy and dies; break the jar to get the glass jar back. Kept in a root cellar or a snowy biome, it gets hungry four
 *       times as slowly.</li>
 *   <li>Name it in an anvil and it keeps its name, and broken, it keeps how it's doing.</li>
 * </ul>
 */
public class SourdoughStarterBlock extends BaseEntityBlock {
    public static final MapCodec<SourdoughStarterBlock> CODEC = simpleCodec(SourdoughStarterBlock::new);
    public static final EnumProperty<StarterState.Look> LOOK = EnumProperty.create("look", StarterState.Look.class);

    private static final VoxelShape SHAPE = box(4, 0, 4, 12, 15, 12);
    private static final String KEY = "block.reikosfarming.sourdough_starter.";

    public SourdoughStarterBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LOOK, StarterState.Look.NEW));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LOOK);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        StarterState state = context.getItemInHand().getOrDefault(Sourdough.STARTER_STATE.get(), StarterState.NEW);
        return defaultBlockState().setValue(LOOK, state.look());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
            LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.DOWN && !canSurvive(state, level, pos)
                ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SourdoughStarterBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, Sourdough.STARTER_BLOCK_ENTITY.get(), SourdoughStarterBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        // Holding levain counts as an empty hand, so scoop after scoop lands in the same hand.
        if (stack.isEmpty() || stack.is(Sourdough.LEVAIN.get()) || !(level.getBlockEntity(pos) instanceof SourdoughStarterBlockEntity starter)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!stack.is(Sourdough.STARTER_FOOD)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            StarterState before = starter.state();
            if (before.dead()) {
                player.displayClientMessage(Component.translatable(KEY + "dead", starter.displayName()), true);
            } else if (!starter.feed()) {
                player.displayClientMessage(Component.translatable(KEY + "still_rising", starter.displayName(),
                        Math.round(before.risen() * 100.0F)), true);
            } else {
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 0.6F, 1.2F);
                level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
                StarterState after = starter.state();
                player.displayClientMessage(after.awake()
                        ? Component.translatable(KEY + "fed", starter.displayName(), after.feedings())
                        : Component.translatable(KEY + "fed_waking", starter.displayName(), after.feedsToWake()), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SourdoughStarterBlockEntity starter)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            ItemStack levain = starter.scoop();
            if (levain.isEmpty()) {
                player.displayClientMessage(status(starter), true);
            } else {
                player.getInventory().placeItemBackInInventory(levain);
                level.playSound(null, pos, SoundEvents.HONEY_BLOCK_BREAK, SoundSource.BLOCKS, 0.6F, 1.1F);
                player.displayClientMessage(Component.translatable(KEY + "scooped", starter.displayName(), starter.state().scoopsLeft()), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** How the starter is doing, for a player who clicks it with nothing to feed it. */
    public static Component status(SourdoughStarterBlockEntity starter) {
        StarterState state = starter.state();
        Component name = starter.displayName();
        MutableComponent status = switch (state.look()) {
            case NEW -> Component.translatable(KEY + "status.new", name, state.feedsToWake(), Math.round(state.risen() * 100.0F));
            case RISING -> Component.translatable(KEY + "status.rising", name, Math.round(state.risen() * 100.0F));
            case RISEN -> Component.translatable(KEY + "status.risen", name);
            case SPENT -> Component.translatable(KEY + "status.spent", name);
            case HUNGRY -> Component.translatable(KEY + "status.hungry", name);
            case DEAD -> Component.translatable(KEY + "dead", name);
        };
        if (!state.dead()) {
            status.append(Component.translatable(state.established() ? KEY + "status.established" : KEY + "status.fed_times", state.feedings()));
            Quality levain = state.levainQuality();
            if (levain != null && state.awake()) {
                status.append(Component.translatable(KEY + "status.levain_quality", Component.translatable(levain.translationKey())
                        .withColor(levain.rgb())));
            }
            if (starter.isCold()) {
                status.append(Component.translatable(KEY + "status.cold"));
            }
        }
        return status;
    }

    /** Bubbles pop at the top of a risen starter now and then. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        StarterState.Look look = state.getValue(LOOK);
        if ((look == StarterState.Look.RISEN || look == StarterState.Look.RISING) && random.nextInt(6) == 0) {
            double top = look == StarterState.Look.RISEN ? 0.66 : 0.47;
            level.addParticle(ParticleTypes.BUBBLE_POP, pos.getX() + 0.35 + random.nextDouble() * 0.3, pos.getY() + top,
                    pos.getZ() + 0.35 + random.nextDouble() * 0.3, 0.0, 0.01, 0.0);
        }
    }

    // --- Comparators read how it's doing: 0 dead, 1 hungry, 2 new, 3 rising, 4 spent, 15 risen with levain to take

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return switch (state.getValue(LOOK)) {
            case DEAD -> 0;
            case HUNGRY -> 1;
            case NEW -> 2;
            case RISING -> 3;
            case SPENT -> 4;
            case RISEN -> 15;
        };
    }
}
