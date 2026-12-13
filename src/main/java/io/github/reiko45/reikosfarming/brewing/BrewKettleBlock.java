package io.github.reiko45.reikosfarming.brewing;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Locale;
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
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A copper kettle that sits over a fire and boils water, Malt and Hops into wort for an Ale Cask. Plain Malt boils pale
 * wort, Wheat Malt wheat wort, Roasted Malt dark wort and Black Malt black wort, each fermenting into its own beer.
 *
 * <ul>
 *   <li>Set it right on top of a lit campfire (or fire, magma or lava).</li>
 *   <li>Fill it with a water bucket (or four water bottles; pipes and tanks beside it pour water in too), and put in
 *       {@value BrewKettleBlockEntity#MALT_PER_BATCH} Malt and {@value BrewKettleBlockEntity#HOPS_PER_BATCH} Hops: right-click
 *       with them, or let hoppers drop them in.</li>
 *   <li>In {@code brewKettleTime} ticks it boils into a bucket of wort, leaving a Spent Grain. Scoop the wort out with an
 *       empty bucket, or stand an Ale Cask beside the kettle and the wort runs into it by itself.</li>
 *   <li>Right-click with an empty hand to take out the Spent Grain; sneak to take the Malt and Hops back too.</li>
 * </ul>
 */
public class BrewKettleBlock extends BaseEntityBlock {
    public static final MapCodec<BrewKettleBlock> CODEC = simpleCodec(BrewKettleBlock::new);
    /** Which way the spout faces. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Look> LOOK = EnumProperty.create("look", Look.class);
    /** Whether it's boiling, for the steam. */
    public static final BooleanProperty BOILING = BooleanProperty.create("boiling");

    private static final VoxelShape SHAPE = Shapes.or(box(2, 0, 2, 14, 11, 14), box(1, 9, 1, 15, 11, 15));

    /** What shows in the kettle. */
    public enum Look implements StringRepresentable {
        EMPTY,
        /** Clear water. */
        WATER,
        /** Water with the malt and hops boiling in it. */
        MASH,
        /** A batch of pale wort, waiting to be scooped out. */
        WORT,
        /** A batch of cloudy wheat wort. */
        WHEAT_WORT,
        /** A batch of dark wort, from Roasted Malt. */
        DARK_WORT,
        /** A batch of black wort, from Black Malt. */
        BLACK_WORT;

        /** How a batch of {@code wort} looks in the kettle. */
        public static Look of(Wort wort) {
            return switch (wort) {
                case PALE -> WORT;
                case WHEAT -> WHEAT_WORT;
                case DARK -> DARK_WORT;
                case BLACK -> BLACK_WORT;
            };
        }

        /** Whether a batch of wort is waiting. */
        public boolean isWort() {
            return this == WORT || this == WHEAT_WORT || this == DARK_WORT || this == BLACK_WORT;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public BrewKettleBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LOOK, Look.EMPTY).setValue(BOILING, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LOOK, BOILING);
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
        return new BrewKettleBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Brewing.BREW_KETTLE_BLOCK_ENTITY.get(), BrewKettleBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof BrewKettleBlockEntity kettle)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (stack.is(Items.BUCKET) && kettle.hasWort()) {
            Wort wort = kettle.getWortKind();
            if (!level.isClientSide() && kettle.takeWort()) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(wort.bucket())));
                level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        boolean bucket = stack.is(Items.WATER_BUCKET);
        if (bucket || isWaterBottle(stack)) {
            if (!level.isClientSide()) {
                if (kettle.addWater(bucket ? BrewKettleBlockEntity.WATER_PER_BATCH : BrewKettleBlockEntity.BOTTLE)) {
                    player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player,
                            new ItemStack(bucket ? Items.BUCKET : Items.GLASS_BOTTLE)));
                    level.playSound(null, pos, bucket ? SoundEvents.BUCKET_EMPTY : SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                } else {
                    player.displayClientMessage(Component.translatable(kettle.hasWort()
                            ? "block.reikosfarming.brew_kettle.wort_waiting" : "block.reikosfarming.brew_kettle.water_full"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (BrewKettleBlockEntity.isMalt(stack) || BrewKettleBlockEntity.isHops(stack)) {
            if (!level.isClientSide()) {
                int taken = kettle.addIngredient(stack, false);
                if (taken > 0) {
                    stack.consume(taken, player);
                    level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.4F, 1.2F);
                } else if (BrewKettleBlockEntity.isMalt(stack) && !kettle.getMalt().isEmpty() && !kettle.getMalt().is(stack.getItem())) {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.brew_kettle.other_malt", kettle.getMalt().getHoverName()),
                            true);
                } else {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.brew_kettle.ingredients_full",
                            BrewKettleBlockEntity.MAX_INPUT, BrewKettleBlockEntity.MAX_INPUT), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof BrewKettleBlockEntity kettle)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            List<ItemStack> taken = kettle.takeAll();
            taken.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
            if (!taken.isEmpty()) {
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.8F, 1.0F);
            }
            return InteractionResult.CONSUME;
        }
        if (!kettle.getSpentGrain().isEmpty()) {
            player.getInventory().placeItemBackInInventory(kettle.takeSpentGrain());
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.8F, 1.0F);
            return InteractionResult.CONSUME;
        }
        player.displayClientMessage(status(level, pos, kettle), true);
        return InteractionResult.CONSUME;
    }

    /** What a player is told when there's nothing to take out. */
    public static Component status(Level level, BlockPos pos, BrewKettleBlockEntity kettle) {
        String key = "block.reikosfarming.brew_kettle.";
        return switch (kettle.missing()) {
            case EMPTY -> Component.translatable(key + "empty", BrewKettleBlockEntity.MALT_PER_BATCH, BrewKettleBlockEntity.HOPS_PER_BATCH);
            case NEEDS_WATER -> Component.translatable(key + "needs_water", kettle.getWater());
            case NEEDS_MALT -> Component.translatable(key + "needs_malt", kettle.getMalt().getCount(), BrewKettleBlockEntity.MALT_PER_BATCH);
            case NEEDS_HOPS -> Component.translatable(key + "needs_hops", BrewKettleBlockEntity.HOPS_PER_BATCH);
            case WORT_WAITING -> Component.translatable(key + "wort_waiting");
            case FULL -> Component.translatable(key + "full");
            default -> BrewKettleBlockEntity.isHeated(level, pos)
                    ? Component.translatable(key + "boiling", Math.round(kettle.progressFraction() * 100))
                    : Component.translatable(key + "cold");
        };
    }

    private static boolean isWaterBottle(ItemStack stack) {
        PotionContents potion = stack.get(DataComponents.POTION_CONTENTS);
        return stack.is(Items.POTION) && potion != null && potion.is(Potions.WATER);
    }

    /** Steam rises while it boils, and it bubbles now and then. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(BOILING)) {
            return;
        }
        if (random.nextInt(2) == 0) {
            level.addParticle(ParticleTypes.WHITE_SMOKE, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 0.75,
                    pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0.0, 0.05, 0.0);
        }
        if (random.nextInt(25) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP,
                    SoundSource.BLOCKS, 0.4F, 0.7F + random.nextFloat() * 0.2F, false);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof BrewKettleBlockEntity kettle) {
            for (ItemStack stack : kettle.contents()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read whether wort is waiting

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return state.getValue(LOOK).isWort() ? 15 : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.brew_kettle.hint").withStyle(ChatFormatting.GRAY));
    }
}
