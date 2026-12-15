package io.github.reiko45.reikosfarming.candy;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.quality.Quality;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Candy Pot: a heavy copper pot set right on top of a fire, with a candy thermometer clipped to the side that faces you.
 *
 * <ul>
 *   <li>Right-click with sugar, honey, maple syrup, butter, milk, chocolate, eggs, peanut butter or corn kernels to put one in; it
 *       holds six. Once what's in it makes a candy, it starts to heat, and the thermometer shows how hot it is and, in gold, the
 *       temperature the candy wants.</li>
 *   <li>Right-click with an empty hand to see how hot it is, or, once it's within four degrees of the candy's temperature, to pour
 *       it into an empty Candy Tray beside the pot. A redstone pulse pours it too, and a comparator reads how close it is (15
 *       while it would pour gold).</li>
 *   <li>Sneak and right-click with an empty hand to take back the last thing you put in while it's still cool, or to scrape out
 *       candy that's burnt.</li>
 * </ul>
 */
public class CandyPotBlock extends BaseEntityBlock {
    public static final MapCodec<CandyPotBlock> CODEC = simpleCodec(CandyPotBlock::new);
    /** The side the thermometer hangs on: towards whoever placed it. */
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** Whether a candy is boiling in it, past 100 degrees over a fire. */
    public static final BooleanProperty BUBBLING = BooleanProperty.create("bubbling");
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private static final VoxelShape SHAPE = Block.box(2.0, 0.0, 2.0, 14.0, 9.0, 14.0);

    public CandyPotBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(BUBBLING, false).setValue(POWERED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BUBBLING, POWERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CandyPotBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Candy.CANDY_POT_BLOCK_ENTITY.get(), CandyPotBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CandyPotBlockEntity pot) || !pot.isIngredient(stack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            if (pot.isBurnt()) {
                player.displayClientMessage(Component.translatable(getDescriptionId() + ".burnt"), true);
            } else if (pot.put(stack)) {
                ItemStack left = stack.getCraftingRemainingItem();
                stack.consume(1, player);
                if (!left.isEmpty() && !player.hasInfiniteMaterials()) {
                    player.getInventory().placeItemBackInInventory(left);
                }
                level.playSound(null, pos, SoundEvents.HONEY_BLOCK_PLACE, SoundSource.BLOCKS, 0.6F, 1.2F);
                player.displayClientMessage(status(pot), true);
            } else {
                player.displayClientMessage(Component.translatable(getDescriptionId() + ".full"), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CandyPotBlockEntity pot)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            if (pot.scrape()) {
                level.playSound(null, pos, SoundEvents.SHOVEL_FLATTEN, SoundSource.BLOCKS, 0.8F, 1.4F);
                player.displayClientMessage(Component.translatable(getDescriptionId() + ".scraped"), true);
                return InteractionResult.CONSUME;
            }
            ItemStack back = pot.takeBack();
            if (!back.isEmpty()) {
                player.getInventory().placeItemBackInInventory(back);
                player.displayClientMessage(status(pot), true);
            } else if (!pot.contents().isEmpty()) {
                player.displayClientMessage(Component.translatable(getDescriptionId() + ".mixed_in"), true);
            }
            return InteractionResult.CONSUME;
        }
        CandyPotBlockEntity.Pour pour = pot.pour();
        if (pour != CandyPotBlockEntity.Pour.POURED) {
            player.displayClientMessage(pour == CandyPotBlockEntity.Pour.NO_TRAY
                    ? Component.translatable(getDescriptionId() + ".no_tray") : status(pot), true);
        }
        return InteractionResult.CONSUME;
    }

    /** What it's doing: empty, burnt, not a candy yet, heating, or ready to pour (and how good it would be). */
    public Component status(CandyPotBlockEntity pot) {
        String key = getDescriptionId();
        if (pot.isBurnt()) {
            return Component.translatable(key + ".burnt");
        }
        if (pot.contents().isEmpty()) {
            return Component.translatable(key + ".empty");
        }
        Optional<RecipeHolder<CandyRecipe>> recipe = pot.recipe();
        if (recipe.isEmpty()) {
            return Component.translatable(key + ".not_candy", pot.contents().size());
        }
        CandyRecipe candy = recipe.get().value();
        Component name = candy.result().getHoverName();
        int degrees = (int) Math.floor(pot.temperature());
        if (!pot.isOverAFire() && !pot.isReady()) {
            return Component.translatable(key + ".no_fire", name, candy.temperature());
        }
        if (!pot.isReady()) {
            return Component.translatable(key + ".heating", degrees, name, candy.temperature());
        }
        Quality quality = CandyPotBlockEntity.qualityAt(pot.temperature(), candy.temperature());
        Component grade = quality == null ? Component.translatable(key + ".plain")
                : Component.translatable(quality.translationKey()).withColor(quality.rgb());
        return Component.translatable(key + ".ready", degrees, name, grade);
    }

    // --- Redstone

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean moving) {
        boolean powered = level.hasNeighborSignal(pos);
        if (powered != state.getValue(POWERED)) {
            level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
            if (powered && level.getBlockEntity(pos) instanceof CandyPotBlockEntity pot) {
                pot.pour();
            }
        }
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof CandyPotBlockEntity pot ? pot.signal() : 0;
    }

    // --- Breaking it

    /** What's in it spills out (unless it's burnt). */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel && level.getBlockEntity(pos) instanceof CandyPotBlockEntity pot
                && pot.heat() < CandyPotBlockEntity.TAKE_BACK_BELOW) {
            pot.contents().stream().filter(stack -> !stack.hasCraftingRemainingItem()).forEach(stack -> popResource(level, pos, stack));
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    // --- Bubbles and steam while it boils

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!(level.getBlockEntity(pos) instanceof CandyPotBlockEntity pot)) {
            return;
        }
        double top = pos.getY() + 6.0 / 16.0;
        if (pot.isBurnt()) {
            if (random.nextInt(2) == 0) {
                level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.3 + random.nextDouble() * 0.4, top,
                        pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0.0, 0.03, 0.0);
            }
            return;
        }
        if (!state.getValue(BUBBLING)) {
            return;
        }
        if (random.nextInt(2) == 0) {
            level.addParticle(ParticleTypes.BUBBLE_POP, pos.getX() + 0.3 + random.nextDouble() * 0.4, top,
                    pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0.0, 0.01, 0.0);
        }
        if (random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.WHITE_SMOKE, pos.getX() + 0.3 + random.nextDouble() * 0.4, top + 0.1,
                    pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0.0, 0.02, 0.0);
        }
        if (random.nextInt(20) == 0) {
            level.playLocalSound(pos.getX() + 0.5, top, pos.getZ() + 0.5, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.BLOCKS,
                    0.3F, 1.4F + random.nextFloat() * 0.2F, false);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
