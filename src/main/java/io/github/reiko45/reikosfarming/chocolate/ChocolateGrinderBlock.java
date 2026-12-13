package io.github.reiko45.reikosfarming.chocolate;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.mill.MillPower;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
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
import org.joml.Vector3f;

/**
 * A Chocolate Grinder: two granite wheels rolling round a stone basin, with a crank and a shaft on top, a sugar bin at the
 * back and a spout at the front over the tray, where what it grinds ends up.
 *
 * <ul>
 *   <li>Right-click with Roasted Cocoa Beans (or Cocoa Butter) to put them between the wheels, with sugar (or another
 *       sweetener) to fill the bin, and with a milk bucket or bottle to pour in milk. Hoppers feed it too.</li>
 *   <li>Sneak and right-click with an empty hand to swap the tray: the cocoa sieve makes Cocoa Powder, with Cocoa Butter
 *       running off; the bar mold makes chocolate bars: Dark Chocolate from beans and sugar, Milk Chocolate with milk too,
 *       and White Chocolate from cocoa butter, sugar and milk.</li>
 *   <li>A Windmill on Mill Shafts above, or a Water Wheel beside, turns it by itself; without one, right-click with an empty
 *       hand to turn the crank: {@code chocolateGrinderHandTurns} turns grind a batch.</li>
 *   <li>Right-click with an empty hand to take what it made, then the cocoa butter, or let a hopper underneath take them.</li>
 * </ul>
 */
public class ChocolateGrinderBlock extends BaseEntityBlock {
    public static final MapCodec<ChocolateGrinderBlock> CODEC = simpleCodec(ChocolateGrinderBlock::new);
    /** Which way the spout faces. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<GrinderTray> TRAY = EnumProperty.create("tray", GrinderTray.class);
    /** What's between the wheels: nothing, ground cocoa or melted cocoa butter. */
    public static final EnumProperty<Mass> MASS = EnumProperty.create("mass", Mass.class);
    /** What's waiting in the tray: nothing, cocoa or dark chocolate, milk chocolate or white chocolate. */
    public static final EnumProperty<Fill> FILL = EnumProperty.create("fill", Fill.class);
    /** Whether a windmill or water wheel is turning it, for the cocoa dust. */
    public static final BooleanProperty GRINDING = BooleanProperty.create("grinding");
    private static final VoxelShape SHAPE = box(1, 0, 1, 15, 12, 15);
    private static final DustParticleOptions COCOA_DUST = new DustParticleOptions(new Vector3f(0.36F, 0.22F, 0.13F), 0.8F);

    /** What's waiting in the tray, for the colour of the bars in the mold (the sieve shows any of them as a pile of cocoa). */
    public enum Fill implements StringRepresentable {
        NONE("none"),
        DARK("dark"),
        MILK("milk"),
        WHITE("white");

        private final String name;

        Fill(String name) {
            this.name = name;
        }

        /** How {@code output} looks in the tray. */
        public static Fill of(ItemStack output) {
            if (output.isEmpty()) {
                return NONE;
            }
            if (output.is(ChocolateMaking.WHITE_CHOCOLATE.get())) {
                return WHITE;
            }
            if (output.is(ChocolateMaking.DARK_CHOCOLATE.get())) {
                return DARK;
            }
            return output.is(ChocolateMaking.MILK_CHOCOLATE.get()) || output.is(ChocolateMaking.C_CHOCOLATE_BAR) ? MILK : DARK;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    /** What's between the wheels. */
    public enum Mass implements StringRepresentable {
        NONE("none"),
        DARK("dark"),
        WHITE("white");

        private final String name;

        Mass(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public ChocolateGrinderBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(TRAY, GrinderTray.COCOA)
                .setValue(MASS, Mass.NONE).setValue(FILL, Fill.NONE).setValue(GRINDING, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, TRAY, MASS, FILL, GRINDING);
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
        return new ChocolateGrinderBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, ChocolateMaking.CHOCOLATE_GRINDER_BLOCK_ENTITY.get(), ChocolateGrinderBlockEntity::serverTick);
    }

    // --- Right-clicking

    /** How much milk {@code stack} pours into a grinder: a bucket's worth from a milk bucket, a bottle's from other milk. */
    public static int milkIn(ItemStack stack) {
        if (stack.is(Dairy.DAIRY_MILK)) {
            return ChocolateGrinderBlockEntity.MILK_CAPACITY;
        }
        return stack.is(ModTags.Items.MILK) ? ChocolateGrinderBlockEntity.MILK_BOTTLE : 0;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof ChocolateGrinderBlockEntity grinder)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        int milk = milkIn(stack);
        if (milk > 0) {
            if (!level.isClientSide()) {
                if (grinder.addMilk(milk)) {
                    ItemStack container = stack.getCraftingRemainingItem();
                    if (container.isEmpty() && stack.is(Items.MILK_BUCKET)) {
                        container = new ItemStack(Items.BUCKET);
                    }
                    if (container.isEmpty()) {
                        stack.consume(1, player);
                    } else {
                        player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, container));
                    }
                    level.playSound(null, pos, milk >= ChocolateGrinderBlockEntity.MILK_CAPACITY ? SoundEvents.BUCKET_EMPTY : SoundEvents.BOTTLE_EMPTY,
                            SoundSource.BLOCKS, 1.0F, 1.0F);
                } else {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.chocolate_grinder.full_of_milk"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        boolean beans = grinder.isBean(stack);
        if (beans || grinder.isSweetener(stack)) {
            if (!level.isClientSide()) {
                int taken = grinder.add(stack);
                if (taken > 0) {
                    stack.consume(taken, player);
                    level.playSound(null, pos, beans ? SoundEvents.CROP_PLANTED : SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 0.7F, 1.1F);
                } else {
                    player.displayClientMessage(Component.translatable(beans
                            ? "block.reikosfarming.chocolate_grinder.full_of_beans" : "block.reikosfarming.chocolate_grinder.full_of_sweetener"),
                            true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        // With something waiting, any click takes it. Otherwise the item does what it normally does.
        return grinder.getOutput().isEmpty() && grinder.getButter().isEmpty() ? ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION
                : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ChocolateGrinderBlockEntity grinder)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            GrinderTray tray = grinder.swapTray();
            level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.7F, 1.3F);
            player.displayClientMessage(Component.translatable("block.reikosfarming.chocolate_grinder.tray." + tray.getSerializedName()), true);
            return InteractionResult.CONSUME;
        }
        if (!grinder.getOutput().isEmpty() || !grinder.getButter().isEmpty()) {
            player.getInventory().placeItemBackInInventory(grinder.takeOutput());
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.0F);
            return InteractionResult.CONSUME;
        }
        MillPower.Power drive = grinder.getDrive();
        if (grinder.getPower() > 0.0F && grinder.ready() == ChocolateGrinderBlockEntity.Grind.TURNED) {
            player.displayClientMessage(Component.translatable("block.reikosfarming.chocolate_grinder." + drive.messageKey(),
                    Math.round(grinder.getPower() * 100.0F)), true);
            return InteractionResult.CONSUME;
        }
        Component message = message(grinder, grinder.turnByHand());
        if (message != null) {
            player.displayClientMessage(message, true);
        }
        return InteractionResult.CONSUME;
    }

    /** What to tell a player who turned the crank, or null when the batch is done (it shows in the tray). */
    @Nullable
    static Component message(ChocolateGrinderBlockEntity grinder, ChocolateGrinderBlockEntity.Grind result) {
        String key = "block.reikosfarming.chocolate_grinder.";
        Component makes = grinder.recipe().map(recipe -> (Component) recipe.value().result().getHoverName())
                .orElseGet(() -> Component.translatable(key + "makes." + grinder.getTray().getSerializedName()));
        return switch (result) {
            case NO_BEANS -> Component.translatable(key + "no_beans");
            case NO_RECIPE -> Component.translatable(key + "no_recipe." + grinder.getTray().getSerializedName());
            case NOT_ENOUGH -> Component.translatable(key + "not_enough", grinder.recipe().map(recipe -> recipe.value().count()).orElse(1));
            case NO_SWEETENER -> Component.translatable(key + "no_sweetener", makes);
            case NO_MILK -> Component.translatable(key + "no_milk", makes,
                    grinder.recipe().map(recipe -> recipe.value().milk()).orElse(ChocolateGrinderBlockEntity.MILK_BOTTLE), grinder.getMilk());
            case FULL -> Component.translatable(key + "output_full");
            case TURNED -> Component.translatable(key + "turned", grinder.handTurnsDone(), ChocolateGrinderBlockEntity.handTurns(), makes);
            case GROUND -> null;
        };
    }

    /** Cocoa dust puffs from the basin while a windmill or water wheel turns the wheels, with a grind now and then. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(GRINDING)) {
            return;
        }
        if (random.nextInt(3) == 0) {
            level.addParticle(COCOA_DUST, pos.getX() + 0.25 + random.nextDouble() * 0.5, pos.getY() + 0.7,
                    pos.getZ() + 0.25 + random.nextDouble() * 0.5, 0.0, 0.02, 0.0);
        }
        if (random.nextInt(40) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS,
                    0.15F, 0.7F + random.nextFloat() * 0.2F, false);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ChocolateGrinderBlockEntity grinder) {
            for (ItemStack stack : grinder.contents()) {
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
        if (!(level.getBlockEntity(pos) instanceof ChocolateGrinderBlockEntity grinder) || grinder.getOutput().isEmpty()) {
            return 0;
        }
        ItemStack made = grinder.getOutput();
        return 1 + made.getCount() * 14 / made.getMaxStackSize();
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.chocolate_grinder.hint").withStyle(ChatFormatting.GRAY));
    }
}
