package io.github.reiko45.reikosfarming.brewing;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A wooden cask on a cradle, its tap facing out, where wort ferments into ale and the ale ages, and where mead ages too.
 *
 * <ul>
 *   <li>Pour in Buckets of Wort from a Brew Kettle (it holds {@code aleCaskCapacity} buckets), or stand it beside the
 *       kettle and the wort runs in by itself. You can add more while it's fermenting.</li>
 *   <li>It ferments into Ale in {@code aleFermentTime} ticks, and the Ale then ages into Aged Ale. Both go twice as fast
 *       in the dark, and faster again in a root cellar.</li>
 *   <li>Right-click with a glass bottle to draw off a bottle of Ale (or Aged Ale, once it has aged). Each bucket fills
 *       {@value AleCaskBlockEntity#BOTTLES_PER_BUCKET} bottles.</li>
 *   <li>Or pour in bottles of Mead from a Fermentation Crock instead: it ages into Aged Mead the way ale ages, and a honey
 *       mark on the head shows it's mead. A cask holds ale or mead, not both.</li>
 *   <li>Break it and it keeps its ale, so a full cask can be carried into the cellar.</li>
 * </ul>
 */
public class AleCaskBlock extends BaseEntityBlock {
    public static final MapCodec<AleCaskBlock> CODEC = simpleCodec(AleCaskBlock::new);
    /** Which way the tap faces. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Stage> STAGE = EnumProperty.create("stage", Stage.class);
    /** Whether it holds mead rather than ale: the chalk mark on the head is a honeycomb. */
    public static final BooleanProperty MEAD = BooleanProperty.create("mead");

    private static final VoxelShape SHAPE_NORTH_SOUTH = box(1, 0, 1, 15, 15, 15);

    /** How far along the ale is: the brewer's chalk mark on the cask head shows it. */
    public enum Stage implements StringRepresentable {
        EMPTY,
        /** Wort, fermenting into ale. */
        FERMENTING,
        /** Ale (or Mead), ready to drink and ageing. */
        ALE,
        /** Aged Ale (or Aged Mead). */
        AGED;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public AleCaskBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(STAGE, Stage.EMPTY).setValue(MEAD, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, STAGE, MEAD);
    }

    /** Tap toward the placer; a cask carried with ale in it shows its mark straight away. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        CaskContents contents = context.getItemInHand().getOrDefault(Brewing.CASK_CONTENTS.get(), CaskContents.EMPTY);
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(STAGE, contents.isEmpty() ? Stage.EMPTY : contents.stage())
                .setValue(MEAD, !contents.isEmpty() && contents.mead());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE_NORTH_SOUTH;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AleCaskBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Brewing.ALE_CASK_BLOCK_ENTITY.get(), AleCaskBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof AleCaskBlockEntity cask)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (stack.is(Brewing.WORT_BUCKET.get())) {
            if (!level.isClientSide()) {
                if (cask.addWort()) {
                    player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
                    level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 0.9F);
                } else {
                    player.displayClientMessage(cask.isMead() ? Component.translatable("block.reikosfarming.ale_cask.not_while_mead")
                            : cask.getStage() == Stage.ALE || cask.getStage() == Stage.AGED
                            ? Component.translatable("block.reikosfarming.ale_cask.not_while_ale")
                            : Component.translatable("block.reikosfarming.ale_cask.full", AleCaskBlockEntity.capacity()), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (stack.is(Brewing.MEAD.get())) {
            if (!level.isClientSide()) {
                if (cask.addMead()) {
                    player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE)));
                    level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 0.9F);
                } else {
                    String refusal = cask.getStage() == Stage.EMPTY || cask.getStage() == Stage.ALE && cask.isMead() ? "full"
                            : cask.isMead() ? "mead_aged" : "not_while_ale_for_mead";
                    player.displayClientMessage(Component.translatable("block.reikosfarming.ale_cask." + refusal, AleCaskBlockEntity.capacity()),
                            true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (stack.is(Items.GLASS_BOTTLE)) {
            if (!level.isClientSide()) {
                ItemStack ale = cask.drawOff();
                if (!ale.isEmpty()) {
                    player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, ale));
                    level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 0.9F);
                } else {
                    player.displayClientMessage(status(cask), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof AleCaskBlockEntity cask)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            player.displayClientMessage(status(cask), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What the cask tells a player: how far along it is, how many bottles, and whether the cellar is speeding it up. */
    public static Component status(AleCaskBlockEntity cask) {
        String key = "block.reikosfarming.ale_cask.";
        int percent = Math.round(cask.fraction() * 100);
        String drink = cask.isMead() ? "mead." : "";
        Component status = switch (cask.getStage()) {
            case EMPTY -> Component.translatable(key + "empty");
            case FERMENTING -> Component.translatable(key + "fermenting", cask.getBottles(), percent);
            case ALE -> Component.translatable(key + drink + "ale", cask.getBottles(), percent);
            case AGED -> Component.translatable(key + drink + "aged", cask.getBottles());
        };
        if (cask.getStage() == Stage.FERMENTING || cask.getStage() == Stage.ALE) {
            String where = cask.inRootCellar() && cask.inCellar() ? "root_cellar" : cask.inRootCellar() ? "root_cellar_bright"
                    : cask.inCellar() ? "dark" : "bright";
            status = status.copy().append(" ").append(Component.translatable(key + "where." + where));
        }
        return status;
    }

    // --- Comparators read how full it is

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof AleCaskBlockEntity cask) || cask.getBottles() <= 0) {
            return 0;
        }
        return Math.max(1, cask.getBottles() * 15 / AleCaskBlockEntity.capacity());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CaskContents contents = stack.get(Brewing.CASK_CONTENTS.get());
        if (contents != null && !contents.isEmpty()) {
            tooltip.add(Component.translatable("block.reikosfarming.ale_cask.holds." + (contents.mead() ? "mead." : "")
                    + contents.stage().getSerializedName(), contents.bottles()).withStyle(ChatFormatting.GOLD));
        }
        tooltip.add(Component.translatable("block.reikosfarming.ale_cask.hint").withStyle(ChatFormatting.GRAY));
    }
}
