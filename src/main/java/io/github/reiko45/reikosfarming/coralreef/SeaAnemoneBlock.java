package io.github.reiko45.reikosfarming.coralreef;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.reef.ReefLife;
import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A sea anemone: an animal that looks like a flower, and stings like a jellyfish. Out of water it's shut up tight, a lump of jelly with
 * nothing to be afraid of.
 *
 * <ul>
 *   <li>Whatever swims or wades into it is stung, but not fish, and not sea animals: they know better.</li>
 *   <li>Clownfish live in it, {@value #ROOM} at most. It can't sting them.</li>
 *   <li>Under water it splits in two by and by, and there's another one beside it ({@code anemoneSplitChance}): ten times sooner if
 *       clownfish live in it, and sooner still if it's given a fish. A bed of {@value #CROWD} is as big as it gets by itself.</li>
 * </ul>
 */
public class SeaAnemoneBlock extends Block implements SimpleWaterloggedBlock {
    public static final MapCodec<SeaAnemoneBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Colour.CODEC.fieldOf("colour").forGetter(SeaAnemoneBlock::colour), propertiesCodec()).apply(instance, SeaAnemoneBlock::new));
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    /** How many clownfish one has room for. */
    public static final int ROOM = 4;
    /** How many there can be close together before none of them split any more, and how close that is, in blocks. */
    public static final int CROWD = 6;
    private static final int CROWD_REACH = 4;
    public static final float STING = 1.0F;
    /** How often a fish fed to one makes it split: once in this many. */
    public static final int FED_SPLITS = 3;
    private static final VoxelShape OPEN = box(1.0, 0.0, 1.0, 15.0, 11.0, 15.0);
    private static final VoxelShape SHUT = box(4.0, 0.0, 4.0, 12.0, 6.0, 12.0);

    /** The colours they come in, and the dye that's made of them. */
    public enum Colour implements StringRepresentable {
        GREEN(DyeColor.GREEN), PURPLE(DyeColor.PURPLE), PINK(DyeColor.PINK), GOLDEN(DyeColor.YELLOW), WHITE(DyeColor.WHITE);

        public static final Codec<Colour> CODEC = StringRepresentable.fromEnum(Colour::values);

        private final DyeColor dye;

        Colour(DyeColor dye) {
            this.dye = dye;
        }

        public DyeColor dye() {
            return dye;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private final Colour colour;

    public SeaAnemoneBlock(Colour colour, Properties properties) {
        super(properties);
        this.colour = colour;
        registerDefaultState(stateDefinition.any().setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<? extends SeaAnemoneBlock> codec() {
        return CODEC;
    }

    public Colour colour() {
        return colour;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATERLOGGED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(WATERLOGGED) ? OPEN : SHUT;
    }

    // --- Where it stands

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).is(Fluids.WATER));
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return side == Direction.DOWN && !state.canSurvive(level, pos) ? state.getFluidState().createLegacyBlock()
                : super.updateShape(state, side, neighbour, level, pos, neighbourPos);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    // --- Its sting

    /** Whether {@code entity} is one it stings: not fish, not sea animals, and nobody in creative mode. */
    private static boolean stings(Entity entity) {
        return entity instanceof LivingEntity one && one.isAlive() && !(one instanceof WaterAnimal) && !(one instanceof SeaAnimal) && !one.getType().is(ReefLife.STING_PROOF)
                && !(one instanceof Player player && (player.isCreative() || player.isSpectator()));
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!state.getValue(WATERLOGGED) || !stings(entity)) {
            return;
        }
        entity.makeStuckInBlock(state, new net.minecraft.world.phys.Vec3(0.7, 0.8, 0.7));
        if (!level.isClientSide() && CoralReef.anemonesSting() && entity.hurt(CoralReef.anemoneSting(level), STING)) {
            level.playSound(null, pos, ReefLife.JELLYFISH_STING.get(), SoundSource.BLOCKS, 0.7F, 1.3F);
        }
    }

    // --- Who lives there

    public static boolean isOpen(BlockState state) {
        return state.getBlock() instanceof SeaAnemoneBlock && state.getValue(WATERLOGGED);
    }

    /** The clownfish that live in the one at {@code pos}, whoever has been there longest first. */
    public static List<ClownfishEntity> residents(ServerLevel level, BlockPos pos) {
        List<ClownfishEntity> all = level.getEntitiesOfClass(ClownfishEntity.class, new AABB(pos).inflate(ClownfishEntity.RANGE + 12.0),
                fish -> fish.isAlive() && pos.equals(fish.getHome()));
        all.sort(ClownfishEntity.SENIORITY);
        return all;
    }

    /** Whether wild clownfish might come to it: it's under water, in a warm sea. */
    public static boolean isGoodSpot(ServerLevel level, BlockPos pos) {
        return isOpen(level.getBlockState(pos)) && level.getBiome(pos).is(ReefLife.WARM_WATERS);
    }

    // --- Fish for it, and more of it

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(Shores.FISH) || !state.getValue(WATERLOGGED)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel server) {
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.GENERIC_EAT, SoundSource.BLOCKS, 0.4F, 0.6F);
            server.sendParticles(ParticleTypes.BUBBLE, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 6, 0.2, 0.1, 0.2, 0.02);
            if (level.getRandom().nextInt(FED_SPLITS) == 0) {
                split(server, pos, level.getRandom());
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(WATERLOGGED);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        double chance = CoralReef.anemoneSplitChance();
        if (chance > 0.0 && random.nextDouble() < chance && (random.nextInt(10) == 0 || !residents(level, pos).isEmpty())) {
            split(level, pos, random);
        }
    }

    /** It splits in two: there's another one beside it, if there's room for one, and not a whole bed of them already. Returns where it went, or null. */
    @Nullable
    public static BlockPos split(ServerLevel level, BlockPos pos, RandomSource random) {
        BlockState state = level.getBlockState(pos);
        if (!isOpen(state)) {
            return null;
        }
        int there = 0;
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-CROWD_REACH, -2, -CROWD_REACH), pos.offset(CROWD_REACH, 2, CROWD_REACH))) {
            if (level.getBlockState(at).getBlock() instanceof SeaAnemoneBlock && ++there >= CROWD) {
                return null;
            }
        }
        List<BlockPos> free = new ArrayList<>();
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
            if (level.getBlockState(at).is(Blocks.WATER) && level.getFluidState(at).isSource() && state.canSurvive(level, at)) {
                free.add(at.immutable());
            }
        }
        if (free.isEmpty()) {
            return null;
        }
        BlockPos at = free.get(random.nextInt(free.size()));
        level.setBlockAndUpdate(at, state);
        level.playSound(null, at, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 0.5F, 1.3F);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 5, 0.3, 0.2, 0.3, 0.0);
        return at;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(WATERLOGGED) && random.nextInt(60) == 0) {
            level.addParticle(ParticleTypes.BUBBLE, pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 0.7, pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0.0, 0.04, 0.0);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.sea_anemone.hint").withStyle(ChatFormatting.GRAY));
    }
}
