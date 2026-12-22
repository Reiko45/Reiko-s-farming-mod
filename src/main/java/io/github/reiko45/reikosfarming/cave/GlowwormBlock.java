package io.github.reiko45.reikosfarming.cave;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.insect.GardenInsects;
import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.swallow.Flies;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.ItemAbilities;

/**
 * Glowworms: a ceiling of small blue lights, each one a worm in its hammock with a curtain of sticky beaded threads hung under it.
 *
 * <ul>
 *   <li>They live on the ceilings of caves with water in them, and on any ceiling you put them on that's dark enough
 *       ({@value #MAX_LIGHT} or less). Somewhere damp they let down more threads and spread.</li>
 *   <li>They hate noise. Break or place a block, let something off or play a tune within {@code glowwormHearing} blocks and they all go
 *       dark, and light up again one by one when it's quiet. A light too near puts them out for good.</li>
 *   <li>Shears gather their threads: Glow Silk. A Bug Net (or a pickaxe with Silk Touch, or shears on the block) takes them whole.</li>
 *   <li>Over a pen, their threads catch the flies off your animals.</li>
 * </ul>
 */
public class GlowwormBlock extends Block {
    public static final MapCodec<GlowwormBlock> CODEC = simpleCodec(GlowwormBlock::new);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** How long their threads are, from a few short ones to a full curtain. */
    public static final int LONGEST = 3;
    public static final IntegerProperty THREADS = IntegerProperty.create("threads", 1, LONGEST);
    /** The brightest it can be round them, by day, from the sky or a lamp. They make up to 5 themselves. */
    public static final int MAX_LIGHT = 7;
    /** How long they stay dark once they've been startled, in ticks. */
    public static final int DARK_TIME = 160;
    /** How many of them there may be within {@value #CROWD_RANGE} blocks before they stop spreading. */
    public static final int CROWD = 16;
    public static final int CROWD_RANGE = 3;
    /** How far under them flies are caught, in blocks. */
    public static final double SNARE_RANGE = 6.0;
    /** What startles them. */
    private static final Set<Holder<GameEvent>> NOISES = Set.of(GameEvent.BLOCK_DESTROY, GameEvent.BLOCK_PLACE, GameEvent.EXPLODE, GameEvent.NOTE_BLOCK_PLAY,
            GameEvent.INSTRUMENT_PLAY, GameEvent.PROJECTILE_LAND, GameEvent.LIGHTNING_STRIKE, GameEvent.SHRIEK);
    private static final VoxelShape[] SHAPES = {Block.box(1, 10, 1, 15, 16, 15), Block.box(1, 6, 1, 15, 16, 15), Block.box(1, 2, 1, 15, 16, 15)};

    public GlowwormBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, true).setValue(THREADS, 1));
    }

    public static int lightOf(BlockState state) {
        return state.getValue(LIT) ? 2 + state.getValue(THREADS) : 0;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT, THREADS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(THREADS) - 1];
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return true;
    }

    // --- Hanging on

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos above = pos.above();
        return level.getBlockState(above).isFaceSturdy(level, above, Direction.DOWN);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        return side == Direction.UP && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, side, neighbour, level, pos, neighbourPos);
    }

    // --- Glowing

    /** Whether it's dark enough for them at {@code pos}: no lamp near, and hardly any daylight, whatever the hour. */
    public static boolean isDark(LevelReader level, BlockPos pos) {
        return level.getBrightness(LightLayer.SKY, pos) <= MAX_LIGHT && level.getBrightness(LightLayer.BLOCK, pos) <= MAX_LIGHT;
    }

    /** They go out, and stay out for a while. Returns whether they were lit. */
    public static boolean startle(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(CaveAnimals.GLOWWORMS.get()) || !state.getValue(LIT)) {
            return false;
        }
        level.setBlock(pos, state.setValue(LIT, false), UPDATE_CLIENTS);
        level.scheduleTick(pos, state.getBlock(), DARK_TIME + level.getRandom().nextInt(DARK_TIME));
        return true;
    }

    /** Something went on at {@code pos}: if it was loud, every glowworm that hears it goes dark. Returns how many did. */
    public static int hear(ServerLevel level, Holder<GameEvent> event, BlockPos pos) {
        int hearing = CaveAnimals.glowwormHearing();
        if (hearing <= 0 || !NOISES.contains(event)) {
            return 0;
        }
        int startled = 0;
        for (BlockPos worms : Shores.blocksNear(level, CaveAnimals.GLOWWORMS_POI.getKey(), pos, hearing)) {
            if (startle(level, worms)) {
                startled++;
            }
        }
        if (startled > 0) {
            level.playSound(null, pos, CaveAnimals.GLOWWORM_DIM.get(), SoundSource.BLOCKS, 0.5F, 1.0F);
        }
        return startled;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT) && isDark(level, pos)) {
            level.setBlock(pos, state.setValue(LIT, true), UPDATE_CLIENTS);
        }
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean dark = isDark(level, pos);
        if (state.getValue(LIT) != dark) {
            level.setBlock(pos, state.setValue(LIT, dark), UPDATE_CLIENTS);
            return;
        }
        if (!dark) {
            return;
        }
        snare(level, pos);
        if (random.nextDouble() < CaveAnimals.glowwormSpreadChance() && isDamp(level, pos)) {
            grow(state, level, pos, random);
        }
    }

    /** Whether there's water somewhere under them or by them. */
    public static boolean isDamp(LevelReader level, BlockPos pos) {
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-4, -10, -4), pos.offset(4, 1, 4))) {
            if (level.hasChunkAt(at) && Shores.isWater(level, at)) {
                return true;
            }
        }
        return false;
    }

    /** They let their threads down farther, or, once those are full length, spread to the ceiling beside them. Returns whether they did. */
    public static boolean grow(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int threads = state.getValue(THREADS);
        if (threads < LONGEST) {
            level.setBlock(pos, state.setValue(THREADS, threads + 1), UPDATE_CLIENTS);
            return true;
        }
        int crowd = 0;
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-CROWD_RANGE, -2, -CROWD_RANGE), pos.offset(CROWD_RANGE, 2, CROWD_RANGE))) {
            if (level.getBlockState(at).is(state.getBlock()) && ++crowd >= CROWD) {
                return false;
            }
        }
        BlockPos to = pos.offset(random.nextInt(3) - 1, random.nextInt(3) - 1, random.nextInt(3) - 1);
        BlockState young = state.getBlock().defaultBlockState();
        if (!level.isEmptyBlock(to) || !young.canSurvive(level, to) || !isDark(level, to)) {
            return false;
        }
        level.setBlock(to, young, UPDATE_ALL);
        return true;
    }

    /** They catch the flies off one farm animal under them. Returns whether there was one. */
    public static boolean snare(ServerLevel level, BlockPos pos) {
        AABB under = new AABB(pos).inflate(2.5, 0.0, 2.5).expandTowards(0.0, -SNARE_RANGE, 0.0);
        for (Animal animal : level.getEntitiesOfClass(Animal.class, under, animal -> Flies.hasFlies(animal))) {
            if (Flies.remove(animal)) {
                level.sendParticles(ParticleTypes.GLOW, animal.getX(), animal.getY() + animal.getBbHeight(), animal.getZ(), 5, 0.3, 0.2, 0.3, 0.0);
                return true;
            }
        }
        return false;
    }

    // --- Taking them, and their silk

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.is(GardenInsects.BUG_NET.get())) {
            if (level instanceof ServerLevel) {
                popResource(level, pos, new ItemStack(this));
                level.removeBlock(pos, false);
                level.playSound(null, pos, SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 0.8F, 1.3F);
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (stack.canPerformAction(ItemAbilities.SHEARS_HARVEST) && state.getValue(THREADS) > 1) {
            if (level instanceof ServerLevel) {
                popResource(level, pos, new ItemStack(CaveAnimals.GLOW_SILK.get(), state.getValue(THREADS) - 1 + level.getRandom().nextInt(2)));
                level.setBlockAndUpdate(pos, state.setValue(THREADS, 1));
                level.playSound(null, pos, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 0.7F, 1.5F);
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    /** A bead glints now and then. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT) && random.nextInt(24) == 0) {
            level.addParticle(ParticleTypes.GLOW, pos.getX() + 0.15 + random.nextDouble() * 0.7, pos.getY() + 1.0 - random.nextDouble() * 0.25 * state.getValue(THREADS),
                    pos.getZ() + 0.15 + random.nextDouble() * 0.7, 0.0, 0.0, 0.0);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.glowworms.hint").withStyle(ChatFormatting.GRAY));
    }
}
