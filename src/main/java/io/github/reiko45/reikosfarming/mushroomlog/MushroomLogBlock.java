package io.github.reiko45.reikosfarming.mushroomlog;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import java.util.Map;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A Shiitake or Oyster Log: a log of any wood with mushroom spawn pushed into it, which fruits in flushes. Right-click a log
 * with a Shiitake or an Oyster Mushroom ({@link LogMushroomItem}) to make one; it keeps its wood and the way it lies.
 *
 * <p>It grows its mushrooms ({@link #FRUIT}: none, pins, young caps, ready) only in the shade outdoors: under leaves or a
 * roof, but with the open air not far off. That's sky light over it of at most 14 (full daylight is 15) and at least
 * {@link Config#MUSHROOM_LOG_MIN_SKY_LIGHT}; logs stacked on one another share the shade over the top one. Rain falling on
 * the woods, or water right beside the log, keeps it damp and doubles its growth. Picking the mushrooms (right-click, a
 * sickle, the Auto-Harvester, the Farm Golem) leaves the log to rest and fruit again.
 */
public class MushroomLogBlock extends RotatedPillarBlock {
    /** The wood the log was before it was inoculated. */
    public static final EnumProperty<LogWood> WOOD = EnumProperty.create("wood", LogWood.class);
    /** Its mushrooms: 0 none (resting), 1 pins, 2 young caps, 3 ready to pick. */
    public static final IntegerProperty FRUIT = IntegerProperty.create("fruit", 0, 3);
    public static final int RIPE = 3;
    /** How many logs a stack can be and still share the shade over its top. */
    public static final int STACK_REACH = 4;

    /** Whether a mushroom log can grow where it is, and if not, why. */
    public enum Shade {
        /** In the shade, outdoors: it grows. */
        SHADED,
        /** In full daylight: it dries out. */
        TOO_SUNNY,
        /** Shut away from the sky: no fresh air reaches it. */
        TOO_DARK
    }

    private final LogMushroom kind;

    public MushroomLogBlock(LogMushroom kind, Properties properties) {
        super(properties);
        this.kind = kind;
        registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.Y).setValue(WOOD, LogWood.OAK).setValue(FRUIT, 0));
    }

    /** Which mushroom grows on it. */
    public LogMushroom kind() {
        return kind;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(WOOD, FRUIT);
    }

    public static boolean isRipe(BlockState state) {
        return state.getBlock() instanceof MushroomLogBlock && state.getValue(FRUIT) >= RIPE;
    }

    // --- Growing

    /**
     * The sky light that reaches the log from above: over the top log of a stack, so a stack shares the shade of whatever
     * covers it. Leaves take one off the sky's 15 each, a roof shuts it off but lets light in from the open sides.
     */
    public static int skyLightOver(LevelReader level, BlockPos pos) {
        BlockPos.MutableBlockPos above = pos.mutable().move(Direction.UP);
        for (int i = 0; i < STACK_REACH && level.getBlockState(above).getBlock() instanceof MushroomLogBlock; i++) {
            above.move(Direction.UP);
        }
        return level.getBrightness(LightLayer.SKY, above);
    }

    public static Shade shadeAt(LevelReader level, BlockPos pos) {
        int sky = skyLightOver(level, pos);
        if (sky >= level.getMaxLightLevel()) {
            return Shade.TOO_SUNNY;
        }
        return sky >= Config.MUSHROOM_LOG_MIN_SKY_LIGHT.get() ? Shade.SHADED : Shade.TOO_DARK;
    }

    /** Damp: rain is falling on the woods round it (not snow), or there's water right beside it. */
    public static boolean isDamp(Level level, BlockPos pos) {
        if (level.isRaining() && level.getBiome(pos).value().getPrecipitationAt(pos) == Biome.Precipitation.RAIN) {
            return true;
        }
        for (Direction side : Direction.values()) {
            if (level.getFluidState(pos.relative(side)).is(FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }

    /** The chance each random tick that it grows a stage where it is: none out of the shade, double when damp. */
    public static double growthChance(Level level, BlockPos pos) {
        if (shadeAt(level, pos) != Shade.SHADED) {
            return 0.0;
        }
        double chance = Config.MUSHROOM_LOG_GROWTH_CHANCE.get();
        return Math.min(1.0, isDamp(level, pos) ? chance * 2.0 : chance);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(FRUIT) < RIPE;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(FRUIT) < RIPE && random.nextDouble() < growthChance(level, pos)) {
            level.setBlock(pos, state.setValue(FRUIT, state.getValue(FRUIT) + 1), Block.UPDATE_CLIENTS);
        }
    }

    // --- Picking

    /**
     * Picks the mushrooms off a ripe log: two to four of them go to {@code dropSink}, and the log rests to fruit again.
     * Right-click harvest, sickles, the Auto-Harvester and the Farm Golem all pick it this way.
     */
    public static boolean pick(ServerLevel level, BlockPos pos, BlockState state, @Nullable Player player, Consumer<ItemStack> dropSink) {
        if (!isRipe(state)) {
            return false;
        }
        MushroomLogBlock log = (MushroomLogBlock) state.getBlock();
        RandomSource random = level.getRandom();
        dropSink.accept(new ItemStack(log.kind.mushroom(), 2 + random.nextInt(3)));
        level.playSound(null, pos, SoundEvents.FUNGUS_BREAK, SoundSource.BLOCKS, 1.0F, 0.8F + random.nextFloat() * 0.4F);
        level.sendParticles(ParticleTypes.MYCELIUM, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 10, 0.4, 0.3, 0.4, 0.0);
        BlockState picked = state.setValue(FRUIT, 0);
        level.setBlock(pos, picked, Block.UPDATE_CLIENTS);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, picked));
        if (player != null) {
            player.awardStat(Stats.BLOCK_MINED.get(log));
        }
        return true;
    }

    /**
     * With an empty hand: picks a ripe log (when right-click harvest is off; when it's on, that picks it first), or says
     * whether the log is in the shade it needs.
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel serverLevel) {
            if (isRipe(state)) {
                pick(serverLevel, pos, state, player, stack -> {
                    FarmLedger.recordHarvest(serverLevel, pos, player, stack);
                    Block.popResourceFromFace(level, pos, hit.getDirection(), stack);
                });
            } else {
                player.displayClientMessage(status(level, pos), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What an empty-handed click on an unripe log says. */
    public static Component status(Level level, BlockPos pos) {
        int sky = skyLightOver(level, pos);
        return switch (shadeAt(level, pos)) {
            case SHADED -> Component.translatable(isDamp(level, pos)
                    ? "block.reikosfarming.mushroom_log.shaded_damp" : "block.reikosfarming.mushroom_log.shaded", sky);
            case TOO_SUNNY -> Component.translatable("block.reikosfarming.mushroom_log.too_sunny");
            case TOO_DARK -> Component.translatable("block.reikosfarming.mushroom_log.too_dark", sky,
                    Config.MUSHROOM_LOG_MIN_SKY_LIGHT.get());
        };
    }

    /** Ripe logs give off a few drifting spores. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (isRipe(state) && random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.MYCELIUM, pos.getX() + random.nextDouble(), pos.getY() + 1.05,
                    pos.getZ() + random.nextDouble(), 0.0, 0.0, 0.0);
        }
    }

    // --- As an item

    /** Pick-block keeps the wood. */
    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return asItem(state.getValue(WOOD));
    }

    /** This log as an item, of {@code wood}: an oak one is plain, the others carry their wood, so they're placed as it. */
    public ItemStack asItem(LogWood wood) {
        ItemStack stack = new ItemStack(this);
        if (wood != LogWood.OAK) {
            stack.set(DataComponents.BLOCK_STATE, new BlockItemStateProperties(Map.of(WOOD.getName(), wood.getSerializedName())));
        }
        return stack;
    }
}
