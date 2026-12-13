package io.github.reiko45.reikosfarming.soy;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.mill.MillPower;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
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
 * A Tofu Press: a small millstone with a crank that grinds soybeans with water, over a wooden box where the soy milk runs
 * and sets, with a press board on a screw above it.
 *
 * <ul>
 *   <li>Right-click with soybeans to feed them in, with a coagulant (vinegar, salt or lemon) to put it in its cup, and with
 *       a water bucket or bottle to fill it. Hoppers feed it too, and Irrigation Pipes or a Rain Collector beside it keep
 *       it in water.</li>
 *   <li>Sneak and right-click with an empty hand to change the mold: none (it pours Soy Milk), silken (with a coagulant,
 *       Silken Tofu) or firm (with a coagulant, pressed under the board into Firm Tofu).</li>
 *   <li>A Windmill on Mill Shafts above, or a Water Wheel beside, turns it by itself; without one, right-click with an
 *       empty hand to turn the crank: {@code tofuPressHandTurns} turns grind a batch. Every batch leaves Okara.</li>
 *   <li>Right-click with an empty hand to take what it made, then the okara, or let a hopper underneath take them.</li>
 * </ul>
 */
public class TofuPressBlock extends BaseEntityBlock {
    public static final MapCodec<TofuPressBlock> CODEC = simpleCodec(TofuPressBlock::new);
    /** Which way the crank faces. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<TofuMold> MOLD = EnumProperty.create("mold", TofuMold.class);
    /** What's waiting in the box: nothing, soy milk or tofu. */
    public static final EnumProperty<Content> CONTENT = EnumProperty.create("content", Content.class);
    /** Whether a windmill or water wheel is turning it, for the drips of whey. */
    public static final BooleanProperty PRESSING = BooleanProperty.create("pressing");
    private static final VoxelShape SHAPE = box(1, 0, 1, 15, 9, 15);

    /** What's waiting in the box under the spout. */
    public enum Content implements StringRepresentable {
        NONE("none"),
        MILK("milk"),
        TOFU("tofu");

        private final String name;

        Content(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public TofuPressBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(MOLD, TofuMold.NONE)
                .setValue(CONTENT, Content.NONE).setValue(PRESSING, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, MOLD, CONTENT, PRESSING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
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
        return new TofuPressBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, SoyFoods.TOFU_PRESS_BLOCK_ENTITY.get(), TofuPressBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof TofuPressBlockEntity press)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (stack.is(Items.WATER_BUCKET) || isWaterBottle(stack)) {
            boolean bucket = stack.is(Items.WATER_BUCKET);
            if (!level.isClientSide()) {
                if (press.addWater(bucket ? TofuPressBlockEntity.CAPACITY : TofuPressBlockEntity.BOTTLE)) {
                    player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player,
                            new ItemStack(bucket ? Items.BUCKET : Items.GLASS_BOTTLE)));
                    level.playSound(null, pos, bucket ? SoundEvents.BUCKET_EMPTY : SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                } else {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.tofu_press.full_of_water"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        boolean beans = press.isBean(stack);
        if (beans || press.isCoagulant(stack)) {
            if (!level.isClientSide()) {
                int taken = press.add(stack);
                if (taken > 0) {
                    stack.consume(taken, player);
                    level.playSound(null, pos, beans ? SoundEvents.CROP_PLANTED : SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.7F, 1.1F);
                } else {
                    player.displayClientMessage(Component.translatable(beans
                            ? "block.reikosfarming.tofu_press.full_of_beans" : "block.reikosfarming.tofu_press.full_of_coagulant"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        // With something waiting, any click takes it. Otherwise the item does what it normally does.
        return press.getOutput().isEmpty() && press.getOkara().isEmpty() ? ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION
                : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    private static boolean isWaterBottle(ItemStack stack) {
        PotionContents potion = stack.get(DataComponents.POTION_CONTENTS);
        return stack.is(Items.POTION) && potion != null && potion.is(Potions.WATER);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof TofuPressBlockEntity press)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            TofuMold mold = press.swapMold();
            level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.7F, 1.3F);
            player.displayClientMessage(Component.translatable("block.reikosfarming.tofu_press.mold." + mold.getSerializedName()), true);
            return InteractionResult.CONSUME;
        }
        if (!press.getOutput().isEmpty() || !press.getOkara().isEmpty()) {
            player.getInventory().placeItemBackInInventory(press.takeOutput());
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.0F);
            return InteractionResult.CONSUME;
        }
        MillPower.Power drive = press.getDrive();
        if (press.getPower() > 0.0F && press.ready() == TofuPressBlockEntity.Press.TURNED) {
            player.displayClientMessage(Component.translatable("block.reikosfarming.tofu_press." + drive.messageKey(),
                    Math.round(press.getPower() * 100.0F)), true);
            return InteractionResult.CONSUME;
        }
        Component message = message(press, press.turnByHand());
        if (message != null) {
            player.displayClientMessage(message, true);
        }
        return InteractionResult.CONSUME;
    }

    /** What to tell a player who turned the crank, or null when the batch is done (it shows in the box). */
    @Nullable
    static Component message(TofuPressBlockEntity press, TofuPressBlockEntity.Press result) {
        String key = "block.reikosfarming.tofu_press.";
        Component makes = Component.translatable(key + "makes." + press.getMold().getSerializedName());
        return switch (result) {
            case NO_BEANS -> Component.translatable(key + "no_beans");
            case NO_RECIPE -> Component.translatable(key + "no_recipe", makes);
            case NOT_ENOUGH -> Component.translatable(key + "not_enough",
                    press.recipe().map(recipe -> recipe.value().count()).orElse(1));
            case NO_COAGULANT -> Component.translatable(key + "no_coagulant", makes);
            case NO_WATER -> Component.translatable(key + "no_water",
                    press.recipe().map(recipe -> recipe.value().water()).orElse(TofuPressingRecipe.DEFAULT_WATER), press.getWater());
            case FULL -> Component.translatable(key + "output_full");
            case TURNED -> Component.translatable(key + "turned", press.handTurnsDone(), TofuPressBlockEntity.handTurns(), makes);
            case PRESSED -> null;
        };
    }

    /** Whey drips from the box while a windmill or water wheel turns the millstone, with a grind now and then. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(PRESSING)) {
            return;
        }
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.DRIPPING_WATER, pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 0.05,
                    pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0.0, 0.0, 0.0);
        }
        if (random.nextInt(40) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS,
                    0.15F, 0.8F + random.nextFloat() * 0.2F, false);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof TofuPressBlockEntity press) {
            for (ItemStack stack : press.contents()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how much is waiting

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof TofuPressBlockEntity press) || press.getOutput().isEmpty()) {
            return 0;
        }
        ItemStack made = press.getOutput();
        return 1 + made.getCount() * 14 / made.getMaxStackSize();
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.tofu_press.hint").withStyle(ChatFormatting.GRAY));
    }
}
