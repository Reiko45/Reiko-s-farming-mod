package io.github.reiko45.reikosfarming.woodland;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Dormouse Box or a Marten Den Box: a wooden box with a hole in the front, hung on the side of a trunk or a wall. Whoever it's for goes to
 * bed in it, and lays up what it found on its rounds, for whoever puts a hand in ({@link SleepBoxBlockEntity}). With nobody living in it a
 * wild one may move in ({@code sleepBoxArrivalChance}).
 */
public class SleepBoxBlock extends BaseEntityBlock {
    /** Whose box it is. */
    public enum Kind implements StringRepresentable {
        DORMOUSE("dormouse", () -> Woodlands.DORMOUSE.get(), DormouseEntity::sleepsNow),
        MARTEN("marten", () -> Woodlands.PINE_MARTEN.get(), PineMartenEntity::sleepsNow);

        private final String name;
        private final Supplier<EntityType<? extends BoxSleeper>> guest;
        private final BiPredicate<Level, BlockPos> bedtime;

        Kind(String name, Supplier<EntityType<? extends BoxSleeper>> guest, BiPredicate<Level, BlockPos> bedtime) {
            this.name = name;
            this.guest = guest;
            this.bedtime = bedtime;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        public EntityType<? extends BoxSleeper> guest() {
            return guest.get();
        }

        public boolean isBedtime(Level level, BlockPos pos) {
            return bedtime.test(level, pos);
        }

        public ResourceKey<PoiType> poi() {
            return (this == DORMOUSE ? Woodlands.DORMOUSE_BOX_POI : Woodlands.MARTEN_DEN_BOX_POI).getKey();
        }

        /** What it lays up. */
        public ResourceKey<LootTable> larder() {
            return this == DORMOUSE ? Woodlands.DORMOUSE_LARDER : Woodlands.MARTEN_LARDER;
        }

        /** Where a wild one might move in. */
        public TagKey<Biome> biomes() {
            return this == DORMOUSE ? Woodlands.DORMICE_SPAWN_IN : Woodlands.PINE_MARTENS_SPAWN_IN;
        }
    }

    public static final MapCodec<SleepBoxBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            StringRepresentable.fromEnum(Kind::values).fieldOf("kind").forGetter(SleepBoxBlock::kind), propertiesCodec()).apply(instance, SleepBoxBlock::new));
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** Whether there's somebody asleep in it. */
    public static final BooleanProperty OCCUPIED = BooleanProperty.create("occupied");

    private final Kind kind;
    private final VoxelShape[] shapes = new VoxelShape[4];

    public SleepBoxBlock(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
        // It hangs against what's behind it.
        double w = kind == Kind.DORMOUSE ? 4.0 : 2.0;
        double low = kind == Kind.DORMOUSE ? 2.0 : 0.0;
        double high = kind == Kind.DORMOUSE ? 14.0 : 16.0;
        double deep = kind == Kind.DORMOUSE ? 8.0 : 12.0;
        shapes[Direction.NORTH.get2DDataValue()] = box(w, low, 16.0 - deep, 16.0 - w, high, 16.0);
        shapes[Direction.SOUTH.get2DDataValue()] = box(w, low, 0.0, 16.0 - w, high, deep);
        shapes[Direction.WEST.get2DDataValue()] = box(16.0 - deep, low, w, 16.0, high, 16.0 - w);
        shapes[Direction.EAST.get2DDataValue()] = box(0.0, low, w, deep, high, 16.0 - w);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OCCUPIED, false));
    }

    public Kind kind() {
        return kind;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OCCUPIED);
    }

    /** Hung on the side that's clicked, or else with its back to you. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction side = context.getClickedFace();
        return defaultBlockState().setValue(FACING, side.getAxis().isHorizontal() ? side : context.getHorizontalDirection().getOpposite());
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
        return shapes[state.getValue(FACING).get2DDataValue()];
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /** Right in front of the hole of the box at {@code pos}. */
    public static Vec3 door(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        Direction front = state.hasProperty(FACING) ? state.getValue(FACING) : Direction.NORTH;
        return new Vec3(pos.getX() + 0.5 + front.getStepX() * 0.55, pos.getY() + 0.35, pos.getZ() + 0.5 + front.getStepZ() * 0.55);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SleepBoxBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Woodlands.SLEEP_BOX_BLOCK_ENTITY.get(), SleepBoxBlockEntity::serverTick);
    }

    // --- Right-clicking

    /** A sleeping dormouse goes in. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SleepBoxBlockEntity box) || kind != Kind.DORMOUSE || !stack.is(Woodlands.SLEEPING_DORMOUSE.get()) || box.isOccupied()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            box.putIn(stack);
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.6F, 1.3F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /** An empty hand feels about in it for what's been laid up; with none, it finds whoever's asleep there. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SleepBoxBlockEntity box)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            List<ItemStack> found = box.takeLarder();
            if (!found.isEmpty()) {
                found.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4F, 1.3F);
            } else if (kind == Kind.DORMOUSE && box.isOccupied() && player.isSecondaryUseActive()) {
                ItemStack dormouse = box.takeOut();
                if (!dormouse.isEmpty()) {
                    player.getInventory().placeItemBackInInventory(dormouse);
                    level.playSound(null, pos, Woodlands.DORMOUSE_SNORE.get(), SoundSource.BLOCKS, 0.7F, 1.0F);
                }
            } else {
                player.displayClientMessage(status(box), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Who's in it, shown above the hotbar. */
    public Component status(SleepBoxBlockEntity box) {
        String key = "block.reikosfarming." + (kind == Kind.DORMOUSE ? "dormouse_box" : "marten_den_box") + ".";
        return Component.translatable(key + (box.isOccupied() ? "asleep" : box.isLivedIn() ? "out" : "empty"));
    }

    /** Whoever's in it comes out, and so does what was laid up. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof SleepBoxBlockEntity box) {
                box.spill(state);
            }
            level.updateNeighbourForOutputSignal(pos, this);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** One for every thing laid up, and eight more with somebody asleep in it. */
    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof SleepBoxBlockEntity box ? (box.isOccupied() ? 8 : 0) + Math.min(7, box.larderCount()) : 0;
    }

    /** Snoring. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(OCCUPIED) && random.nextInt(12) == 0) {
            Vec3 door = door(level, pos);
            level.addParticle(ParticleTypes.NOTE, door.x, door.y + 0.35, door.z, 0.6, 0.0, 0.0);
            if (random.nextInt(3) == 0) {
                level.playLocalSound(pos, Woodlands.DORMOUSE_SNORE.get(), SoundSource.BLOCKS, 0.3F, kind == Kind.DORMOUSE ? 1.0F : 0.6F, false);
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming." + (kind == Kind.DORMOUSE ? "dormouse_box" : "marten_den_box") + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
