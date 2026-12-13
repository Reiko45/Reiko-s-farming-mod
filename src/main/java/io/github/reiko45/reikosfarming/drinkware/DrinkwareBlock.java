package io.github.reiko45.reikosfarming.drinkware;

import com.mojang.serialization.MapCodec;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Glasses set out on a table: up to four on top of a block, one in each corner. There's no item for it; glasses are set down
 * straight from the hand ({@link #place}).
 *
 * <ul>
 *   <li>Right-click with an empty glass (or sneak and right-click with a full one or a cocktail) to set another down.</li>
 *   <li>Right-click an empty glass with a bottle of a drink it takes to pour the drink in where it stands; the glass bottle comes
 *       back.</li>
 *   <li>Right-click with an empty hand to pick up the glass nearest where you point.</li>
 * </ul>
 */
public class DrinkwareBlock extends BaseEntityBlock {
    public static final MapCodec<DrinkwareBlock> CODEC = simpleCodec(DrinkwareBlock::new);
    /** Whether there's a glass in each corner: north-west, north-east, south-west, south-east. */
    public static final BooleanProperty[] SLOTS = {
            BooleanProperty.create("north_west"), BooleanProperty.create("north_east"),
            BooleanProperty.create("south_west"), BooleanProperty.create("south_east")};
    private static final VoxelShape[] SHAPES = new VoxelShape[1 << DrinkwareBlockEntity.SLOTS];

    static {
        for (int mask = 0; mask < SHAPES.length; mask++) {
            VoxelShape shape = Shapes.empty();
            for (int slot = 0; slot < DrinkwareBlockEntity.SLOTS; slot++) {
                if ((mask & (1 << slot)) != 0) {
                    double x = slot % 2 * 8;
                    double z = slot < 2 ? 0 : 8;
                    shape = Shapes.or(shape, Block.box(x + 1.5, 0, z + 1.5, x + 6.5, 8, z + 6.5));
                }
            }
            SHAPES[mask] = shape.isEmpty() ? Block.box(6, 0, 6, 10, 4, 10) : shape;
        }
    }

    public DrinkwareBlock(Properties properties) {
        super(properties);
        BlockState state = stateDefinition.any();
        for (BooleanProperty slot : SLOTS) {
            state = state.setValue(slot, false);
        }
        registerDefaultState(state);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SLOTS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int mask = 0;
        for (int slot = 0; slot < SLOTS.length; slot++) {
            if (state.getValue(SLOTS[slot])) {
                mask |= 1 << slot;
            }
        }
        return SHAPES[mask];
    }

    /** The glasses are drawn by {@code DrinkwareRenderer}; the block's own model is only there for its breaking particles. */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DrinkwareBlockEntity(pos, state);
    }

    // --- Standing on a table

    /** Whether glasses can stand on the block below {@code pos}: one with a flat top, or one in {@code reikosfarming:drinkware_tables}. */
    public static boolean isTable(LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return Block.canSupportCenter(level, below, Direction.UP) || level.getBlockState(below).is(Drinkware.TABLES);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return isTable(level, pos);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        if (direction == Direction.DOWN && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    /**
     * Sets {@code stack}'s glass down on the top of the block at {@code clicked} (or among the glasses already there), in the
     * corner nearest where the player pointed. Takes the glass from the stack. Passes if it isn't a glass, the face isn't a top,
     * there's nothing to stand on or every corner is taken.
     */
    public static InteractionResult place(Level level, Player player, InteractionHand hand, ItemStack stack, BlockPos clicked,
            Direction face, Vec3 location) {
        if (Drinkware.kindOf(stack) == null) {
            return InteractionResult.PASS;
        }
        BlockPos target;
        if (level.getBlockState(clicked).is(Drinkware.DRINKWARE.get())) {
            target = clicked;
        } else if (face == Direction.UP) {
            target = clicked.above();
        } else {
            return InteractionResult.PASS;
        }
        if (!player.mayUseItemAt(target, face, stack)) {
            return InteractionResult.PASS;
        }
        double x = location.x - target.getX();
        double z = location.z - target.getZ();
        BlockState there = level.getBlockState(target);
        int rotation = RotationSegment.convertToSegment(player.getYRot() + 180.0F);
        if (there.is(Drinkware.DRINKWARE.get())) {
            if (!(level.getBlockEntity(target) instanceof DrinkwareBlockEntity table)) {
                return InteractionResult.PASS;
            }
            int slot = table.freeSlotNear(x, z);
            if (slot < 0) {
                return InteractionResult.PASS;
            }
            if (!level.isClientSide()) {
                table.add(slot, stack, rotation);
                stack.consume(1, player);
            }
        } else {
            BlockState state = Drinkware.DRINKWARE.get().defaultBlockState();
            if (!there.canBeReplaced() || !there.getFluidState().isEmpty() || !isTable(level, target)) {
                return InteractionResult.PASS;
            }
            if (!level.isClientSide()) {
                int slot = DrinkwareBlockEntity.slotAt(x, z);
                level.setBlock(target, state.setValue(SLOTS[slot], true), Block.UPDATE_ALL);
                if (level.getBlockEntity(target) instanceof DrinkwareBlockEntity table) {
                    table.add(slot, stack, rotation);
                }
                stack.consume(1, player);
            }
        }
        level.playSound(player, target, SoundEvents.GLASS_PLACE, SoundSource.BLOCKS, 0.7F, 1.4F);
        level.gameEvent(player, GameEvent.BLOCK_PLACE, target);
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Sneaking and right-clicking the top of a block with a full glass or a cocktail sets it down instead of drinking it. */
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        if (!player.isSecondaryUseActive() || Drinkware.kindOf(stack) == null) {
            return;
        }
        BlockHitResult hit = event.getHitVec();
        InteractionResult result = place(event.getLevel(), player, event.getHand(), stack, event.getPos(), hit.getDirection(), hit.getLocation());
        if (result.consumesAction()) {
            event.setCanceled(true);
            event.setCancellationResult(result);
        }
    }

    // --- Right-clicking the glasses

    /** A bottle of a drink pours into an empty glass that takes it; anything else goes on to the item (a glass is set down). */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof DrinkwareBlockEntity table)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (Drinkware.kindOf(stack) != null || Drinkware.glassFor(stack) == null) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        int slot = glassToFill(table, stack, hit.getLocation().subtract(Vec3.atLowerCornerOf(pos)));
        if (slot < 0) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            DrinkwareKind kind = Drinkware.kindOf(table.get(slot));
            table.set(slot, Drinkware.fill(kind, stack));
            FoodProperties food = stack.get(DataComponents.FOOD);
            ItemStack container = food != null ? food.usingConvertsTo().map(ItemStack::copy).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
            stack.consume(1, player);
            if (!container.isEmpty() && !player.hasInfiniteMaterials()) {
                player.getInventory().placeItemBackInInventory(container);
            }
            level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 0.8F, 1.2F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /** The empty glass that {@code drink} would pour into: the one pointed at if it takes it, else the nearest that does. -1 for none. */
    private static int glassToFill(DrinkwareBlockEntity table, ItemStack drink, Vec3 local) {
        int best = -1;
        double bestDistance = Double.MAX_VALUE;
        for (int slot = 0; slot < DrinkwareBlockEntity.SLOTS; slot++) {
            ItemStack glass = table.get(slot);
            DrinkwareKind kind = Drinkware.kindOf(glass);
            if (!Drinkware.isEmptyGlass(glass) || kind == null || !Drinkware.fits(kind, drink)) {
                continue;
            }
            double dx = DrinkwareBlockEntity.slotX(slot) - local.x;
            double dz = DrinkwareBlockEntity.slotZ(slot) - local.z;
            double distance = dx * dx + dz * dz;
            if (distance < bestDistance) {
                bestDistance = distance;
                best = slot;
            }
        }
        return best;
    }

    /** An empty hand picks up the glass nearest where it points. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof DrinkwareBlockEntity table)) {
            return InteractionResult.PASS;
        }
        Vec3 local = hit.getLocation().subtract(Vec3.atLowerCornerOf(pos));
        int slot = table.glassNear(local.x, local.z);
        if (slot < 0) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            ItemStack glass = table.take(slot);
            player.getInventory().placeItemBackInInventory(glass);
            level.playSound(null, pos, SoundEvents.GLASS_HIT, SoundSource.BLOCKS, 0.6F, 1.5F);
            if (table.isEmpty()) {
                level.removeBlock(pos, false);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Picking the block gives the glass under the crosshair. */
    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        if (level.getBlockEntity(pos) instanceof DrinkwareBlockEntity table) {
            Vec3 local = target.getLocation().subtract(Vec3.atLowerCornerOf(pos));
            int slot = table.glassNear(local.x, local.z);
            if (slot >= 0) {
                return table.get(slot).copyWithCount(1);
            }
        }
        return new ItemStack(Drinkware.MUG.get());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof DrinkwareBlockEntity table) {
            for (ItemStack glass : table.contents()) {
                if (!glass.isEmpty()) {
                    Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, glass.copy());
                }
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
