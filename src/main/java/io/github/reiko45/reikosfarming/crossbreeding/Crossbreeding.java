package io.github.reiko45.reikosfarming.crossbreeding;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.feature.Almanac;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * Crossbreeding. Crop Sticks on farmland between two different ripe crops can sprout a hybrid,
 * when the two crops are the parents of a cross ({@link CrossbreedingRecipe}).
 *
 * <p>Each time the sticks get a growth tick there is a {@code crossbreedingChance} chance. More
 * growth ticks mean more tries: a Watering Can or Sprinkler gives the sticks extra ticks like it
 * does crops, Greenhouse Glass above them doubles each tick's tries, and Fertilizer on them gives
 * {@link #FERTILIZER_TRIES} tries at once. Sick parents don't count until they are sprayed.
 *
 * <p>Now and then a hybrid sprouts as its rare shiny form instead (see {@link Mutations}).
 */
public final class Crossbreeding {
    /** Players this close see a hybrid sprout and get the cross written in their almanac. */
    public static final int DISCOVERY_RADIUS = 32;
    /** Tries that one Fertilizer gives Crop Sticks. */
    public static final int FERTILIZER_TRIES = 3;

    private Crossbreeding() {
    }

    /** The ripe, healthy crops on the four sides of {@code sticks}. */
    public static List<BlockState> ripeNeighbours(Level level, BlockPos sticks) {
        List<BlockState> ripe = new ArrayList<>();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos pos = sticks.relative(side);
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state) && !CropDiseases.isSick(level, pos)) {
                ripe.add(state);
            }
        }
        return ripe;
    }

    /**
     * One way the crops next to some sticks can cross: the cross, and the two ripe crops that make
     * it (shiny ones as they are, so their mutation bonus can be counted).
     */
    public record Pairing(RecipeHolder<CrossbreedingRecipe> cross, BlockState first, BlockState second) {
        /** How many of the two parents are shiny. */
        public int shinyParents() {
            return (Mutations.isShiny(first) ? 1 : 0) + (Mutations.isShiny(second) ? 1 : 0);
        }
    }

    /** Every cross whose parents are ripe next to {@code sticks}. A cross is listed once per pair that makes it. */
    public static List<RecipeHolder<CrossbreedingRecipe>> possibleCrosses(Level level, BlockPos sticks) {
        return pairings(level, sticks).stream().map(Pairing::cross).toList();
    }

    /** Like {@link #possibleCrosses}, with the pair of crops that makes each cross. */
    public static List<Pairing> pairings(Level level, BlockPos sticks) {
        List<BlockState> ripe = ripeNeighbours(level, sticks);
        List<Pairing> pairings = new ArrayList<>();
        if (ripe.size() < 2) {
            return pairings;
        }
        List<RecipeHolder<CrossbreedingRecipe>> all = level.getRecipeManager().getAllRecipesFor(ModRegistries.CROSSBREEDING_TYPE.get());
        for (int i = 0; i < ripe.size(); i++) {
            for (int j = i + 1; j < ripe.size(); j++) {
                // A shiny crop crosses like its plain form.
                BlockState first = Mutations.plainForm(ripe.get(i));
                BlockState second = Mutations.plainForm(ripe.get(j));
                for (RecipeHolder<CrossbreedingRecipe> cross : all) {
                    if (cross.value().matches(first, second)) {
                        pairings.add(new Pairing(cross, ripe.get(i), ripe.get(j)));
                    }
                }
            }
        }
        return pairings;
    }

    /**
     * Rolls {@code tries} times at {@code crossbreedingChance} for a hybrid to sprout on the sticks
     * at {@code sticks}, and at {@code mutationChance} for it to be shiny. Returns whether one sprouted.
     */
    public static boolean tryCrossbreed(ServerLevel level, BlockPos sticks, RandomSource random, int tries) {
        return tryCrossbreed(level, sticks, random, tries, Config.CROSSBREEDING_CHANCE.get(), Config.MUTATION_CHANCE.get());
    }

    /** Like {@link #tryCrossbreed(ServerLevel, BlockPos, RandomSource, int)}, at a given chance per try. */
    public static boolean tryCrossbreed(ServerLevel level, BlockPos sticks, RandomSource random, int tries, double chance) {
        return tryCrossbreed(level, sticks, random, tries, chance, Config.MUTATION_CHANCE.get());
    }

    /**
     * Like {@link #tryCrossbreed(ServerLevel, BlockPos, RandomSource, int)}, at a given chance per
     * try and a given base mutation chance (doubled for each shiny parent).
     */
    public static boolean tryCrossbreed(ServerLevel level, BlockPos sticks, RandomSource random, int tries, double chance,
            double mutationChance) {
        List<Pairing> pairings = pairings(level, sticks);
        if (pairings.isEmpty()) {
            return false;
        }
        for (int i = 0; i < tries; i++) {
            if (random.nextDouble() < chance) {
                Pairing pairing = pairings.get(random.nextInt(pairings.size()));
                boolean shiny = random.nextDouble() < Mutations.chance(mutationChance, pairing.shinyParents());
                sprout(level, sticks, pairing.cross(), shiny);
                return true;
            }
        }
        return false;
    }

    /** Replaces the Crop Sticks with a newly sprouted hybrid, and tells the players nearby. */
    public static void sprout(ServerLevel level, BlockPos sticks, RecipeHolder<CrossbreedingRecipe> cross) {
        sprout(level, sticks, cross, false);
    }

    /**
     * Replaces the Crop Sticks with a newly sprouted hybrid, its shiny form if {@code shiny} (and it
     * has one), and tells the players nearby.
     */
    public static void sprout(ServerLevel level, BlockPos sticks, RecipeHolder<CrossbreedingRecipe> cross, boolean shiny) {
        CropBlock result = (CropBlock) cross.value().result();
        CropBlock shinyResult = shiny ? Mutations.shinyForm(result).orElse(null) : null;
        BlockState hybrid = (shinyResult != null ? shinyResult : result).getStateForAge(0);
        level.setBlock(sticks, hybrid, Block.UPDATE_ALL);
        level.gameEvent(GameEvent.BLOCK_PLACE, sticks, GameEvent.Context.of(hybrid));
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, sticks.getX() + 0.5, sticks.getY() + 0.3, sticks.getZ() + 0.5,
                15, 0.35, 0.25, 0.35, 0.0);
        level.playSound(null, sticks, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.2F);
        if (shinyResult != null) {
            level.sendParticles(ParticleTypes.WAX_ON, sticks.getX() + 0.5, sticks.getY() + 0.4, sticks.getZ() + 0.5,
                    30, 0.4, 0.4, 0.4, 0.5);
            level.sendParticles(ParticleTypes.END_ROD, sticks.getX() + 0.5, sticks.getY() + 0.3, sticks.getZ() + 0.5,
                    10, 0.2, 0.1, 0.2, 0.05);
            level.playSound(null, sticks, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.playSound(null, sticks, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.6F, 1.5F);
        }
        for (ServerPlayer player : level.players()) {
            if (player.blockPosition().closerThan(sticks, DISCOVERY_RADIUS) && !player.isSpectator()) {
                Discoveries.discover(player, cross);
                if (shinyResult != null) {
                    Discoveries.discoverShiny(player, shinyResult);
                }
            }
        }
    }

    /** What to call a parent crop or a hybrid: its produce (Wheat, not Wheat Seeds), or the block's own name. */
    public static Component cropName(Block crop) {
        Item planted = crop.asItem();
        if (planted == Items.AIR) {
            return crop.getName();
        }
        Item produce = Almanac.produceFor(planted);
        return new ItemStack(produce != null ? produce : planted).getHoverName();
    }

    /** "Wheat × Carrot", from a cross's parents. */
    public static Component parentNames(CrossbreedingRecipe cross) {
        return Component.translatable("crossbreeding.reikosfarming.parents",
                cross.first().example().map(Crossbreeding::cropName).orElse(Component.literal(cross.first().toString())),
                cross.second().example().map(Crossbreeding::cropName).orElse(Component.literal(cross.second().toString())));
    }
}
