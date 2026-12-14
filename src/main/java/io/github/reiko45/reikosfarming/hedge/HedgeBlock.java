package io.github.reiko45.reikosfarming.hedge;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.Config;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.Tags;

/**
 * A grown hedge: a living fence of leaves and branches.
 *
 * <ul>
 *   <li>It joins hedges, fences, fence gates and walls beside it like a fence, and is as tall as one to animals, so a hedgerow
 *       pens them in. Leads tie to it.</li>
 *   <li>Each year (a slow cycle of random ticks in the light) it comes into blossom, sets green berries and ripens them. Right-click
 *       a ripe hedge to pick Haws, Sloes or Elderberries; it goes back to leaf. An elder's flowers can be picked as Elderflowers
 *       while it's in blossom, but then it sets no berries that year. Sickles, the Auto-Harvester and the Farm Golem pick it too.</li>
 *   <li>Hawthorn and blackthorn are thorny: monsters pushing into them get scratched, and so do you picking them bare-handed
 *       unless you wear Farm Overalls.</li>
 *   <li>Bees feed on hedges like flowers, and wild bees move into an Apiary near one. Birds nest in hedgerows and eat the bugs off
 *       crops nearby (see {@link HedgeBirds}), singing in the daytime.</li>
 *   <li>Shears cut a whip off it to plant another hedge, cutting it back to leaf. Broken, it gives its whip back (shears or Silk
 *       Touch take the whole hedge).</li>
 * </ul>
 */
public class HedgeBlock extends FenceBlock implements BonemealableBlock {
    public static final MapCodec<HedgeBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            HedgeKind.CODEC.fieldOf("kind").forGetter(HedgeBlock::kind),
            propertiesCodec()
    ).apply(instance, HedgeBlock::new));
    /** 0 in leaf, 1 in blossom, 2 green berries, 3 ripe berries. */
    public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
    public static final int LEAF = 0;
    public static final int BLOSSOM = 1;
    public static final int GREEN = 2;
    public static final int RIPE = 3;
    /** Damage thorns do. */
    public static final float THORN_DAMAGE = 1.0F;

    private final HedgeKind kind;
    private final VoxelShape[] hedgeShapes;
    private final VoxelShape[] hedgeCollisionShapes;

    public HedgeBlock(HedgeKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
        registerDefaultState(defaultBlockState().setValue(AGE, LEAF));
        // Thick and leafy: twelve pixels wide all along, as tall as a block, and a fence's height to jump.
        this.hedgeShapes = makeShapes(6.0F, 6.0F, 16.0F, 0.0F, 16.0F);
        this.hedgeCollisionShapes = makeShapes(6.0F, 6.0F, 24.0F, 0.0F, 24.0F);
    }

    public HedgeKind kind() {
        return kind;
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"}) // FenceBlock's codec() is typed to FenceBlock itself.
    public MapCodec<FenceBlock> codec() {
        return (MapCodec) CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(AGE);
    }

    /** Whether {@code state} is a hedge with ripe berries. */
    public static boolean isRipe(BlockState state) {
        return state.getBlock() instanceof HedgeBlock && state.getValue(AGE) == RIPE;
    }

    /** Whether {@code state} is an elder hedge in flower, its elderflowers ready to pick. */
    public static boolean hasPickableFlowers(BlockState state) {
        return state.getBlock() instanceof HedgeBlock hedge && hedge.kind.flowersPickable() && state.getValue(AGE) == BLOSSOM;
    }

    /** A grown hedge at {@code pos}, joined to whatever is beside it, as a whip growing up there becomes. */
    public BlockState grownAt(LevelAccessor level, BlockPos pos) {
        BlockState state = defaultBlockState().setValue(WATERLOGGED, level.getFluidState(pos).getType() == Fluids.WATER);
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos near = pos.relative(direction);
            BlockState other = level.getBlockState(near);
            state = state.setValue(PROPERTY_BY_DIRECTION.get(direction),
                    connectsTo(other, other.isFaceSturdy(level, near, direction.getOpposite()), direction.getOpposite()));
        }
        return state;
    }

    @Override
    public boolean connectsTo(BlockState state, boolean isSideSolid, Direction direction) {
        return state.getBlock() instanceof HedgeBlock || super.connectsTo(state, isSideSolid, direction);
    }

    // --- Shape

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return hedgeShapes[getAABBIndex(state)];
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return hedgeCollisionShapes[getAABBIndex(state)];
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }

    // --- The year: blossom, berries

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(AGE) < RIPE;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int age = state.getValue(AGE);
        if (age < RIPE && level.getRawBrightness(pos.above(), 0) >= 9
                && CommonHooks.canCropGrow(level, pos, state, random.nextDouble() < Config.HEDGE_BERRY_CHANCE.get())) {
            BlockState grown = state.setValue(AGE, age + 1);
            level.setBlock(pos, grown, Block.UPDATE_CLIENTS);
            CommonHooks.fireCropGrowPost(level, pos, state);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(grown));
        }
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return state.getValue(AGE) < RIPE;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        level.setBlock(pos, state.setValue(AGE, Math.min(RIPE, state.getValue(AGE) + 1)), Block.UPDATE_CLIENTS);
    }

    // --- Picking and cutting

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        // Shears trim a hedge that has grown out since it was last trimmed or picked, and the trimmings root into a whip.
        if (stack.is(Tags.Items.TOOLS_SHEAR) && state.getValue(AGE) > LEAF) {
            if (level instanceof ServerLevel serverLevel) {
                cut(serverLevel, pos, state, player);
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        // Bone meal brings a hedge on a stage; on a ripe one the click picks it instead, like a sweet berry bush.
        if (stack.is(Items.BONE_MEAL) && state.getValue(AGE) < RIPE) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!stack.is(Items.LEAD) && (isRipe(state) || hasPickableFlowers(state))) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (isRipe(state) || hasPickableFlowers(state)) {
            if (level instanceof ServerLevel serverLevel) {
                pick(serverLevel, pos, state, player, stack -> popResource(level, pos, stack));
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        return super.useWithoutItem(state, level, pos, player, hit);
    }

    /**
     * Picks a hedge: a ripe one's berries (two to four), or an elder's flowers in blossom (two or three Elderflowers), go to
     * {@code dropSink}, and it goes back to leaf. Picking a thorny hedge bare-handed scratches you unless you wear Farm Overalls.
     * Returns false, changing nothing, if there's nothing to pick.
     */
    public static boolean pick(ServerLevel level, BlockPos pos, BlockState state, @Nullable Player player, Consumer<ItemStack> dropSink) {
        if (!(state.getBlock() instanceof HedgeBlock hedge)) {
            return false;
        }
        RandomSource random = level.getRandom();
        if (isRipe(state)) {
            dropSink.accept(new ItemStack(hedge.kind.berries(), 2 + random.nextInt(3)));
        } else if (hasPickableFlowers(state)) {
            dropSink.accept(new ItemStack(Hedgerows.ELDERFLOWERS.get(), 2 + random.nextInt(2)));
        } else {
            return false;
        }
        level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.8F + random.nextFloat() * 0.4F);
        BlockState picked = state.setValue(AGE, LEAF);
        level.setBlock(pos, picked, Block.UPDATE_CLIENTS);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, picked));
        if (player != null) {
            player.awardStat(Stats.BLOCK_MINED.get(state.getBlock()));
            if (hedge.kind.thorny() && player.getMainHandItem().isEmpty()) {
                player.hurt(Hedgerows.thorns(level), THORN_DAMAGE);
            }
        }
        return true;
    }

    /** Cuts a whip off the hedge with shears, to plant another; the hedge is cut back to leaf. */
    public static void cut(ServerLevel level, BlockPos pos, BlockState state, @Nullable Player player) {
        HedgeBlock hedge = (HedgeBlock) state.getBlock();
        popResource(level, pos, new ItemStack(hedge.kind.whip()));
        level.playSound(null, pos, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 1.0F, 1.2F);
        BlockState cut = state.setValue(AGE, LEAF);
        level.setBlock(pos, cut, Block.UPDATE_CLIENTS);
        level.gameEvent(GameEvent.SHEAR, pos, GameEvent.Context.of(player, cut));
    }

    // --- Thorns, birds and fire

    /**
     * A monster pushing against a thorny hedge gets scratched (twice a second at most): hawthorn and blackthorn hedges keep zombies
     * and the like off a farm. Called every tick for monsters, from {@link Hedgerows}.
     */
    public static void scratch(Mob mob) {
        if (!mob.horizontalCollision || mob.tickCount % 10 != 0 || !Config.HEDGE_THORNS.get() || !(mob instanceof Enemy)) {
            return;
        }
        Level level = mob.level();
        var box = mob.getBoundingBox().inflate(0.1, 0, 0.1);
        for (BlockPos pos : BlockPos.betweenClosed(Mth.floor(box.minX), Mth.floor(box.minY), Mth.floor(box.minZ),
                Mth.floor(box.maxX), Mth.floor(box.maxY), Mth.floor(box.maxZ))) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof HedgeBlock hedge && hedge.kind.thorny()) {
                mob.hurt(Hedgerows.thorns(level), THORN_DAMAGE);
                return;
            }
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        // A bird singing in the hedgerow now and then, in the daytime, from a hedge open to the sky.
        if (random.nextInt(600) == 0 && level.isDay() && level.canSeeSky(pos.above())) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, Hedgerows.BIRDSONG.get(), SoundSource.AMBIENT,
                    0.6F, 0.9F + random.nextFloat() * 0.2F, false);
        }
    }

    @Override
    public boolean isFlammable(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return true;
    }

    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return 30;
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return 60;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(kind.flowersPickable() ? "block.reikosfarming.elder_hedge.hint" : "block.reikosfarming.thorn_hedge.hint").withStyle(ChatFormatting.GRAY));
    }
}
