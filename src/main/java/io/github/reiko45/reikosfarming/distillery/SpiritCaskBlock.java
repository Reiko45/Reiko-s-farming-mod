package io.github.reiko45.reikosfarming.distillery;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.caskwood.CaskWood;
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
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A cask bound in iron, lying on a cradle with a copper tap, where young spirits age: charred oak, or one of the other
 * {@link CaskWood woods}, each giving what ages in it a finish of its own.
 *
 * <ul>
 *   <li>Pour in bottles of Brandy, Schnapps or Moonshine (it holds {@code spiritCaskCapacity} bottles of one kind), or
 *       stand it beside a Copper Still and the spirit runs in by itself.</li>
 *   <li>It ages into Aged Brandy, Aged Schnapps or Whiskey in {@code spiritAgingTime} ticks: twice as fast in the dark, and
 *       faster again in a root cellar. Topping it up with young spirit waters its age down. What it ages into takes on the
 *       cask's wood.</li>
 *   <li>Right-click with a glass bottle to draw off a bottle, young or aged.</li>
 *   <li>Break it and it keeps its spirit, so a full cask can be carried into the cellar.</li>
 * </ul>
 */
public class SpiritCaskBlock extends BaseEntityBlock {
    public static final MapCodec<SpiritCaskBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            CaskWood.CODEC.fieldOf("wood").forGetter(SpiritCaskBlock::wood),
            propertiesCodec()
    ).apply(instance, SpiritCaskBlock::new));
    /** Which way the tap faces. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Stage> STAGE = EnumProperty.create("stage", Stage.class);

    private static final VoxelShape SHAPE = box(1, 0, 1, 15, 15, 15);

    /** How far along the spirit is: the distiller's chalk stars on the cask head show it. */
    public enum Stage implements StringRepresentable {
        EMPTY,
        /** A young spirit, ageing. One star. */
        AGEING,
        /** Aged. Two stars. */
        AGED;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private final CaskWood wood;

    public SpiritCaskBlock(CaskWood wood, Properties properties) {
        super(properties);
        this.wood = wood;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(STAGE, Stage.EMPTY));
    }

    /** The wood the cask is coopered from, and so the finish it gives what ages in it. */
    public CaskWood wood() {
        return wood;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, STAGE);
    }

    /** Tap toward the placer; a cask carried with spirit in it shows its mark straight away. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        SpiritContents contents = context.getItemInHand().getOrDefault(Distilling.SPIRIT_CONTENTS.get(), SpiritContents.EMPTY);
        Stage stage = contents.isEmpty() ? Stage.EMPTY : Distilling.agesInto(contents.spirit()) != null ? Stage.AGEING : Stage.AGED;
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()).setValue(STAGE, stage);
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
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpiritCaskBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Distilling.SPIRIT_CASK_BLOCK_ENTITY.get(), SpiritCaskBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof SpiritCaskBlockEntity cask)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (stack.is(Items.GLASS_BOTTLE)) {
            if (!level.isClientSide()) {
                ItemStack drawn = cask.drawOff();
                if (!drawn.isEmpty()) {
                    player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, drawn));
                    level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 0.8F);
                } else {
                    player.displayClientMessage(status(cask), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (stack.is(Distilling.SPIRITS) || Distilling.ages(stack)) {
            if (!level.isClientSide()) {
                SpiritCaskBlockEntity.Refusal refusal = cask.refusal(stack);
                if (refusal == SpiritCaskBlockEntity.Refusal.NONE && cask.addSpirit(stack)) {
                    player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE)));
                    level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 0.8F);
                } else {
                    String key = "block.reikosfarming.spirit_cask.";
                    player.displayClientMessage(switch (refusal) {
                        case NOT_YOUNG -> Component.translatable(key + "not_young", stack.getHoverName());
                        case OTHER_SPIRIT -> Component.translatable(key + "other_spirit", new ItemStack(cask.getSpirit()).getHoverName());
                        default -> Component.translatable(key + "full", SpiritCaskBlockEntity.capacity());
                    }, true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SpiritCaskBlockEntity cask)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            player.displayClientMessage(status(cask), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * What the cask tells a player: what's in it, how many bottles, the finish it took on, how far it has aged and whether the
     * cellar helps (or, for Madeira, that it's too cool to age).
     */
    public static Component status(SpiritCaskBlockEntity cask) {
        String key = "block.reikosfarming.spirit_cask.";
        Component name = new ItemStack(cask.getSpirit()).getHoverName();
        if (cask.getStage() != Stage.EMPTY && cask.getFinish() != null) {
            name = Component.translatable(key + "finished", name, Component.translatable(finishKey(cask.getFinish())));
        }
        if (cask.getStage() == Stage.AGEING && cask.tooCool()) {
            return Component.translatable(key + "too_cool", name, cask.getBottles());
        }
        return switch (cask.getStage()) {
            case EMPTY -> Component.translatable(key + "empty");
            case AGED -> Component.translatable(key + "aged", name, cask.getBottles());
            case AGEING -> {
                Item next = Distilling.agesInto(cask.getSpirit());
                Component into = next == null ? name : new ItemStack(next).getHoverName();
                String where = cask.inRootCellar() && cask.inCellar() ? "root_cellar" : cask.inRootCellar() ? "root_cellar_bright"
                        : cask.inCellar() ? "dark" : "bright";
                yield Component.translatable(key + "ageing", name, cask.getBottles(), into, Math.round(cask.fraction() * 100))
                        .append(" ").append(Component.translatable("block.reikosfarming.ale_cask.where." + where));
            }
        };
    }

    // --- Comparators read how full it is

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof SpiritCaskBlockEntity cask) || cask.getBottles() <= 0) {
            return 0;
        }
        return Math.max(1, cask.getBottles() * 15 / SpiritCaskBlockEntity.capacity());
    }

    /** The name of {@code wood}'s finish, e.g. "cherry finish". */
    public static String finishKey(CaskWood wood) {
        return "block.reikosfarming.spirit_cask.finish." + wood.getSerializedName();
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        SpiritContents contents = stack.get(Distilling.SPIRIT_CONTENTS.get());
        if (contents != null && !contents.isEmpty()) {
            tooltip.add(Component.translatable("block.reikosfarming.spirit_cask.holds", new ItemStack(contents.spirit()).getHoverName(),
                    contents.bottles()).withStyle(ChatFormatting.GOLD));
        }
        tooltip.add(Component.translatable("block.reikosfarming.spirit_cask.wood." + wood.getSerializedName()).withStyle(wood.color()));
        tooltip.add(Component.translatable("block.reikosfarming.spirit_cask.hint").withStyle(ChatFormatting.GRAY));
    }
}
