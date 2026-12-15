package io.github.reiko45.reikosfarming.hearth;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

/**
 * A Stone Hearth Oven: a wood-fired dome of mud brick on a cobblestone base, with a stone-arched mouth, a flue over it and a
 * stone hearth floor inside, where loaves and pizzas bake right on the hot stone (see {@link HearthOvenBlockEntity}).
 *
 * <ul>
 *   <li>Right-click with Firewood or charcoal to stack it in the fire at the back, and light it with flint and steel or a fire
 *       charge. The dome heats as the fire burns, and holds its heat a good while after the fire is out.</li>
 *   <li>Right-click with dough, a pizza or anything else it bakes to slide it onto the hearth: four fit.</li>
 *   <li>Right-click with a Bread Peel, or an empty hand, to take out what's baked. Reaching into a hot oven bare-handed burns.</li>
 *   <li>Sneak and right-click with an empty hand to see how hot it is; a shovel rakes the fire out.</li>
 * </ul>
 *
 * Hoppers put what's to bake in from above and fuel from the sides, and take out what's baked from below. A comparator reads
 * how hot it is.
 */
public class HearthOvenBlock extends BaseEntityBlock {
    public static final MapCodec<HearthOvenBlock> CODEC = simpleCodec(HearthOvenBlock::new);
    /** Which way the mouth faces, toward the player who placed it. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Whether the fire is burning: flames over the logs, and smoke from the flue. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** Whether there's wood or charcoal stacked at the back, waiting to burn. */
    public static final BooleanProperty FUELED = BooleanProperty.create("fueled");
    /** How hot the dome is, as a {@link HeatLevel}'s ordinal: from hot up, the coals glow. */
    public static final IntegerProperty HEAT = IntegerProperty.create("heat", 0, HeatLevel.values().length - 1);

    /** The base, the dome and the flue, facing north. */
    private static final double[][] BOXES = {
            {0, 0, 0, 16, 5, 16},
            {1, 5, 3, 15, 12, 15},
            {2.5, 12, 4, 13.5, 15, 14},
            {6.5, 11, 2, 9.5, 16, 5}};
    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            VoxelShape shape = Shapes.empty();
            for (double[] box : BOXES) {
                shape = Shapes.or(shape, rotated(box, facing));
            }
            SHAPES.put(facing, shape);
        }
    }

    public HearthOvenBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false).setValue(FUELED, false)
                .setValue(HEAT, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT, FUELED, HEAT);
    }

    /** How bright an oven in {@code state} is: a fire lights the room, hot coals glow a little. */
    public static int lightLevel(BlockState state) {
        if (state.getValue(LIT)) {
            return 13;
        }
        return state.getValue(HEAT) >= HeatLevel.HOT.ordinal() ? 6 : 0;
    }

    /** A box given north-facing, in pixels, turned to face {@code facing}. */
    private static VoxelShape rotated(double[] box, Direction facing) {
        double x1 = box[0];
        double z1 = box[2];
        double x2 = box[3];
        double z2 = box[5];
        double[] corners = switch (facing) {
            case EAST -> new double[] {16 - z1, x1, 16 - z2, x2};
            case SOUTH -> new double[] {16 - x1, 16 - z1, 16 - x2, 16 - z2};
            case WEST -> new double[] {z1, 16 - x1, z2, 16 - x2};
            default -> new double[] {x1, z1, x2, z2};
        };
        return Block.box(Math.min(corners[0], corners[2]), box[1], Math.min(corners[1], corners[3]),
                Math.max(corners[0], corners[2]), box[4], Math.max(corners[1], corners[3]));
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
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HearthOvenBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Hearth.HEARTH_OVEN_BLOCK_ENTITY.get(), HearthOvenBlockEntity::serverTick);
    }

    // --- Lighting it with flint and steel, a fire charge or a dispenser, and raking the fire out with a shovel

    @Nullable
    @Override
    public BlockState getToolModifiedState(BlockState state, UseOnContext context, ItemAbility itemAbility, boolean simulate) {
        if (itemAbility == ItemAbilities.FIRESTARTER_LIGHT && context.getItemInHand().canPerformAction(itemAbility)) {
            return !state.getValue(LIT) && context.getLevel().getBlockEntity(context.getClickedPos()) instanceof HearthOvenBlockEntity oven
                    && oven.hasFuel() ? state.setValue(LIT, true) : null;
        }
        if (itemAbility == ItemAbilities.SHOVEL_DOUSE && context.getItemInHand().canPerformAction(itemAbility)) {
            return state.getValue(LIT) ? state.setValue(LIT, false) : null;
        }
        return super.getToolModifiedState(state, context, itemAbility, simulate);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof HearthOvenBlockEntity oven)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (stack.canPerformAction(ItemAbilities.FIRESTARTER_LIGHT)) {
            if (!state.getValue(LIT) && oven.hasFuel()) {
                return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION; // the flint and steel lights it
            }
            if (!level.isClientSide()) {
                player.displayClientMessage(state.getValue(LIT) ? oven.describe()
                        : Component.translatable("block.reikosfarming.stone_hearth_oven.no_fuel"), true);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (stack.is(Hearth.BREAD_PEEL.get())) {
            if (!level.isClientSide()) {
                takeOut(oven, level, pos, player, false);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (HearthOvenBlockEntity.isFuel(stack)) {
            if (!level.isClientSide()) {
                int added = oven.addFuel(stack, player.hasInfiniteMaterials());
                if (added > 0) {
                    level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.8F, 0.9F);
                } else {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.stone_hearth_oven.fuel_full"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (oven.bakes(stack)) {
            if (!level.isClientSide()) {
                if (oven.putOnHearth(stack, player.hasInfiniteMaterials())) {
                    level.playSound(null, pos, SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 0.6F, 1.2F);
                } else {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.stone_hearth_oven.hearth_full"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        // Anything else does what it normally does: a shovel rakes the fire out, a torch is placed beside it.
        return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof HearthOvenBlockEntity oven)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            player.displayClientMessage(oven.describe(), true);
        } else {
            takeOut(oven, level, pos, player, true);
        }
        return InteractionResult.CONSUME;
    }

    /** Takes what's baked off the hearth for {@code player}; a bare hand in a hot oven gets burned. Tells them how it is if nothing's done. */
    private static void takeOut(HearthOvenBlockEntity oven, Level level, BlockPos pos, Player player, boolean bareHanded) {
        List<ItemStack> taken = oven.takeBaked();
        if (taken.isEmpty()) {
            player.displayClientMessage(oven.describe(), true);
            return;
        }
        taken.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
        level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.0F);
        if (bareHanded && burnsHands(oven) && !player.isCreative() && !player.fireImmune()
                && !io.github.reiko45.reikosfarming.leather.LeatherApronItem.isWearing(player)) {
            player.hurt(level.damageSources().hotFloor(), 1.0F);
            level.playSound(null, pos, SoundEvents.GENERIC_BURN, SoundSource.PLAYERS, 0.5F, 1.4F);
            player.displayClientMessage(Component.translatable("block.reikosfarming.stone_hearth_oven.burned"), true);
        }
    }

    /** Whether reaching into {@code oven} with a bare hand burns: when it's hot or hotter, if the config says so. */
    public static boolean burnsHands(HearthOvenBlockEntity oven) {
        return Config.HEARTH_BURNS_HANDS.get() && oven.heatLevel().ordinal() >= HeatLevel.HOT.ordinal();
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof HearthOvenBlockEntity oven) {
            for (ItemStack stack : oven.contents()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Smoke from the flue, flames inside, and the crackle of the fire

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) {
            if (state.getValue(HEAT) >= HeatLevel.HOT.ordinal() && random.nextInt(4) == 0) {
                // A hot oven shimmers at the mouth even with the fire out.
                Direction facing = state.getValue(FACING);
                level.addParticle(ParticleTypes.WHITE_ASH, pos.getX() + 0.5 + facing.getStepX() * 0.45, pos.getY() + 0.5,
                        pos.getZ() + 0.5 + facing.getStepZ() * 0.45, 0.0, 0.02, 0.0);
            }
            return;
        }
        Direction facing = state.getValue(FACING);
        // The flue stands over the mouth, a little way back.
        double flueX = pos.getX() + 0.5 + facing.getStepX() * 0.28;
        double flueZ = pos.getZ() + 0.5 + facing.getStepZ() * 0.28;
        if (random.nextInt(3) == 0) {
            level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, flueX, pos.getY() + 1.1, flueZ, 0.0, 0.05, 0.0);
        }
        level.addParticle(ParticleTypes.SMOKE, flueX, pos.getY() + 1.05, flueZ, 0.0, 0.02, 0.0);
        if (random.nextInt(5) == 0) {
            double mouthX = pos.getX() + 0.5 + facing.getStepX() * 0.3;
            double mouthZ = pos.getZ() + 0.5 + facing.getStepZ() * 0.3;
            level.addParticle(ParticleTypes.SMALL_FLAME, mouthX, pos.getY() + 0.55, mouthZ, 0.0, 0.01, 0.0);
        }
        if (random.nextInt(20) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS,
                    0.7F, 0.8F + random.nextFloat() * 0.3F, false);
        }
    }

    // --- Comparators read how hot it is

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof HearthOvenBlockEntity oven ? oven.getHeat() * 15 / HeatLevel.MAX : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.stone_hearth_oven.hint").withStyle(ChatFormatting.GRAY));
    }
}
