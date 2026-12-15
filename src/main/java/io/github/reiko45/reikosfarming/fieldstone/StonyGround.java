package io.github.reiko45.reikosfarming.fieldstone;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.soil.Soils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

/**
 * Stony ground. Breaking new ground (tilling grass or dirt into farmland, with a hoe, the tractor's plow or its rotary tiller)
 * turns up {@link FieldStonesBlock field stones} now and then: {@code fieldStoneChance} of the blocks, three times as many in
 * hills, mountains and on stony shores ({@link FieldStones#STONY_GROUND}). Nothing is sown where they lie, and any crop right
 * beside them (the eight blocks round it) grows at {@code stonyGroundGrowth} of its pace until they're picked off.
 */
public final class StonyGround {
    /** How many more stones stony biomes turn up. */
    public static final double STONY_BIOME_FACTOR = 3.0;

    private StonyGround() {
    }

    /** The chance that tilling the ground at {@code ground} turns up stones. */
    public static double chance(Level level, BlockPos ground) {
        double chance = Config.SPEC.isLoaded() ? Config.FIELD_STONE_CHANCE.get() : Config.FIELD_STONE_CHANCE.getDefault();
        if (level.getBiome(ground).is(FieldStones.STONY_GROUND)) {
            chance *= STONY_BIOME_FACTOR;
        }
        return Math.min(1.0, chance);
    }

    /**
     * Freshly tilled ground at {@code ground} may turn up stones: rolls the chance, and lays one to three of them on top if
     * there's room. Returns whether it did.
     */
    public static boolean turnUp(ServerLevel level, BlockPos ground, RandomSource random) {
        double chance = chance(level, ground);
        if (chance <= 0.0 || random.nextDouble() >= chance) {
            return false;
        }
        BlockPos above = ground.above();
        if (!level.getBlockState(above).isAir()) {
            return false;
        }
        float roll = random.nextFloat();
        int stones = roll < 0.7F ? 1 : roll < 0.95F ? 2 : 3;
        BlockState state = FieldStones.FIELD_STONES.get().defaultBlockState().setValue(FieldStonesBlock.STONES, stones);
        if (!state.canSurvive(level, above)) {
            return false;
        }
        level.setBlock(above, state, Block.UPDATE_ALL);
        level.gameEvent(GameEvent.BLOCK_PLACE, above, GameEvent.Context.of(state));
        level.playSound(null, above, SoundEvents.STONE_HIT, SoundSource.BLOCKS, 0.5F, 0.8F + random.nextFloat() * 0.3F);
        return true;
    }

    /**
     * Tilling with a hoe may turn up stones too. The event comes before the hoe tills (and the hoe only tills with nothing on
     * top), so the stones are laid once it has, at the end of the tick.
     */
    static void onToolModification(BlockEvent.BlockToolModificationEvent event) {
        if (event.isSimulated() || event.isCanceled() || event.getItemAbility() != ItemAbilities.HOE_TILL
                || !(event.getLevel() instanceof ServerLevel level) || Soils.isFarmland(event.getState())) {
            return;
        }
        BlockState state = event.getState();
        BlockPos pos = event.getPos().immutable();
        BlockState tilled = event.getFinalState() != state ? event.getFinalState()
                : state.getBlock().getToolModifiedState(state, event.getContext(), ItemAbilities.HOE_TILL, true);
        if (tilled == null || !Soils.isFarmland(tilled)) {
            return;
        }
        MinecraftServer server = level.getServer();
        server.tell(new TickTask(server.getTickCount(), () -> {
            if (level.isLoaded(pos) && Soils.isFarmland(level.getBlockState(pos))) {
                turnUp(level, pos, level.getRandom());
            }
        }));
    }

    /** Whether there are field stones in the eight blocks round {@code pos}, at its height. */
    public static boolean hasStonesBeside(Level level, BlockPos pos) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if ((dx != 0 || dz != 0) && level.getBlockState(pos.offset(dx, 0, dz)).is(FieldStones.FIELD_STONES.get())) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The pace a crop beside field stones grows at: 0.5 is half its pace. */
    public static double growth() {
        return Config.SPEC.isLoaded() ? Config.STONY_GROUND_GROWTH.get() : Config.STONY_GROUND_GROWTH.getDefault();
    }

    /** The {@code fieldStoneChance} a game test server started with, to put back when it stops; negative while none is running. */
    private static double chanceBeforeTests = -1.0;

    /**
     * A game test server runs with field stones off: they turn up at random, and would get in the way of other features' tests
     * that till ground. The field stone tests turn them on for their own batch.
     */
    static void onServerStarted(ServerStartedEvent event) {
        if (event.getServer() instanceof GameTestServer && Config.SPEC.isLoaded()) {
            chanceBeforeTests = Config.FIELD_STONE_CHANCE.get();
            Config.FIELD_STONE_CHANCE.set(0.0);
        }
    }

    static void onServerStopping(ServerStoppingEvent event) {
        if (chanceBeforeTests >= 0.0 && event.getServer() instanceof GameTestServer) {
            Config.FIELD_STONE_CHANCE.set(chanceBeforeTests);
            chanceBeforeTests = -1.0;
        }
    }

    /** A crop beside field stones misses some of its growth. */
    static void onCropGrow(CropGrowEvent.Pre event) {
        if (event.getResult() != CropGrowEvent.Pre.Result.DEFAULT || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (hasStonesBeside(level, event.getPos()) && level.getRandom().nextDouble() >= growth()) {
            event.setResult(CropGrowEvent.Pre.Result.DO_NOT_GROW);
        }
    }
}
