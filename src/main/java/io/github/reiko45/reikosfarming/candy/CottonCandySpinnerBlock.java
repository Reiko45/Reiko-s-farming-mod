package io.github.reiko45.reikosfarming.candy;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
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
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.Tags;
import org.joml.Vector3f;

/**
 * A Cotton Candy Spinner: a wide steel bowl round a spinning head, with a crank on its side, set right on top of a fire.
 *
 * <ul>
 *   <li>Right-click with sugar (or Maple Sugar) to pour some into the head; it holds four. Right-click with a dye to colour
 *       what it spins next (while the bowl is empty).</li>
 *   <li>Right-click with an empty hand to turn the crank: every few turns, a sugar spins into a cloud of floss in the bowl.</li>
 *   <li>Right-click with a stick to twirl the floss up into Cotton Candy.</li>
 * </ul>
 */
public class CottonCandySpinnerBlock extends BaseEntityBlock {
    public static final MapCodec<CottonCandySpinnerBlock> CODEC = simpleCodec(CottonCandySpinnerBlock::new);
    public static final int MAX_FLOSS = 4;
    /** The side the crank is on. */
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** How much floss is in the bowl, 0 to 4. */
    public static final IntegerProperty FLOSS = IntegerProperty.create("floss", 0, MAX_FLOSS);
    private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 9.0, 15.0);

    public CottonCandySpinnerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(FLOSS, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, FLOSS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getClockWise());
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
        return new CottonCandySpinnerBlockEntity(pos, state);
    }

    /** The colour of the floss in the spinner at {@code pos}, for tinting it. */
    public static int flossColor(@Nullable BlockGetter level, @Nullable BlockPos pos) {
        if (level != null && pos != null && level.getBlockEntity(pos) instanceof CottonCandySpinnerBlockEntity spinner) {
            return spinner.color();
        }
        return CottonCandyItem.DEFAULT_COLOR;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CottonCandySpinnerBlockEntity spinner)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        String key = getDescriptionId();
        if (stack.is(Tags.Items.RODS_WOODEN)) {
            if (!level.isClientSide()) {
                ItemStack candy = spinner.twirl();
                if (candy.isEmpty()) {
                    player.displayClientMessage(Component.translatable(key + ".no_floss"), true);
                } else {
                    stack.consume(1, player);
                    player.getInventory().placeItemBackInInventory(candy);
                    level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.8F, 1.4F);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (CottonCandySpinnerBlockEntity.isSugar(stack)) {
            if (!level.isClientSide()) {
                if (spinner.addSugar(stack)) {
                    stack.consume(1, player);
                    level.playSound(null, pos, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 0.5F, 1.6F);
                } else {
                    player.displayClientMessage(Component.translatable(key + ".sugar_full"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (stack.getItem() instanceof DyeItem dye) {
            if (!level.isClientSide()) {
                if (spinner.dye(dye.getDyeColor().getTextureDiffuseColor() & 0xFFFFFF)) {
                    stack.consume(1, player);
                    level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
                } else if (spinner.floss() > 0) {
                    player.displayClientMessage(Component.translatable(key + ".dye_later"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** An empty hand turns the crank. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CottonCandySpinnerBlockEntity spinner)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        String key = getDescriptionId();
        switch (spinner.turn()) {
            case TURNED -> {
                level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.3F, 1.8F);
                spin((ServerLevel) level, pos, spinner.color());
            }
            case SPUN -> {
                level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.8F, 1.2F);
                spin((ServerLevel) level, pos, spinner.color());
            }
            case NO_SUGAR -> player.displayClientMessage(Component.translatable(key + ".no_sugar"), true);
            case NO_FIRE -> player.displayClientMessage(Component.translatable(key + ".no_fire"), true);
            case FULL -> player.displayClientMessage(Component.translatable(key + ".full"), true);
        }
        return InteractionResult.CONSUME;
    }

    /** Wisps of floss flying off the spinning head. */
    private static void spin(ServerLevel level, BlockPos pos, int color) {
        Vector3f rgb = new Vector3f(((color >> 16) & 0xFF) / 255.0F, ((color >> 8) & 0xFF) / 255.0F, (color & 0xFF) / 255.0F);
        level.sendParticles(new DustParticleOptions(rgb, 0.8F), pos.getX() + 0.5, pos.getY() + 0.55, pos.getZ() + 0.5, 6,
                0.25, 0.05, 0.25, 0.02);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(FLOSS) > 0 && random.nextInt(8) == 0) {
            level.addParticle(ParticleTypes.WHITE_ASH, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 0.6,
                    pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0.0, 0.0, 0.0);
        }
    }

    /** Sugar not yet spun comes back out when it's broken; loose floss with no stick to go on is lost. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel
                && level.getBlockEntity(pos) instanceof CottonCandySpinnerBlockEntity spinner && spinner.sugar() > 0) {
            popResource(level, pos, new ItemStack(net.minecraft.world.item.Items.SUGAR, spinner.sugar()));
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
