package io.github.reiko45.reikosfarming.bees;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.meadow.MeadowSurvey;
import io.github.reiko45.reikosfarming.meadow.Meadows;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Beehive frames and queen breeding: what a beekeeper puts in an Apiary to get more out of it.
 *
 * <ul>
 *   <li><b>Hive Frames.</b> Up to {@value #MAX_FRAMES} go in an Apiary. Every nectar trip a bee makes fills the frames
 *       too (one at a time, {@value #FRAME_TRIPS} trips each), besides the hive's own honey, so a framed Apiary makes
 *       far more honey. A full frame is a Honey Frame: craft it with glass bottles for honey or on its own for
 *       honeycomb, and the empty frame comes back.</li>
 *   <li><b>Royal Jelly</b> turns up now and then on a frame as it fills ({@code royalJellyChance}). Fed to a bee, it
 *       makes her a Bee Queen, who goes in an Apiary.</li>
 *   <li><b>Queens.</b> A queen has two traits, from 1 to 10. Her colony's bees pollinate crops further and more
 *       often for each point of <i>pollination</i> ({@link Pollination}), and each point of <i>honey</i> gives every
 *       nectar trip a one in ten chance to count twice. A queen also keeps her hive full: wild bees join her colony
 *       until it has {@value BeehiveBlockEntity#MAX_OCCUPANTS} bees.</li>
 *   <li><b>Breeding.</b> Royal Jelly given to an Apiary with a queen and worker bees starts a young queen, raised in
 *       {@code queenRearingTime} ticks. Her father is the colony of the nearest other Apiary with a queen within
 *       {@code queenDroneRadius} blocks (wild drones if there's none), and she takes after both: see
 *       {@link QueenGenes#breed}.</li>
 * </ul>
 *
 * <p>An Apiary's frames, queen and jelly are kept in {@link ApiaryColony}, a data attachment on its beehive block
 * entity. Hoppers take Honey Frames, Royal Jelly and young queens out of an Apiary and put empty frames in.
 */
public final class BeeQueens {
    /** How many Hive Frames fit in an Apiary. */
    public static final int MAX_FRAMES = 3;
    /** How many nectar trips fill a frame: as many as fill the hive itself. */
    public static final int FRAME_TRIPS = BeehiveBlock.MAX_HONEY_LEVELS;
    /** How much Royal Jelly an Apiary keeps before it stops putting more by. */
    public static final int MAX_JELLY = 16;
    /** How much more likely a pollinated crop is to grow, for each point of the queen's pollination. */
    public static final double POLLINATION_PER_POINT = 0.15;
    /** The most a queen can multiply the pollination chance by (a 10 in pollination). */
    public static final double MAX_POLLINATION_BOOST = 1.0 + POLLINATION_PER_POINT * QueenGenes.MAX;
    /** How often a young queen's raising moves on, in ticks. */
    static final int REARING_STEP = 20;

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<QueenGenes>> QUEEN =
            ModRegistries.DATA_COMPONENTS.registerComponentType("queen",
                    builder -> builder.persistent(QueenGenes.CODEC).networkSynchronized(QueenGenes.STREAM_CODEC));

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ApiaryColony>> COLONY =
            ModRegistries.ATTACHMENT_TYPES.register("apiary_colony",
                    () -> AttachmentType.builder(ApiaryColony::new).serialize(ApiaryColony.CODEC, colony -> !colony.isEmpty()).build());

    public static final DeferredItem<Item> HIVE_FRAME = ModRegistries.ITEMS.register("hive_frame",
            () -> new BeeItem(new Item.Properties().stacksTo(16), "hive_frame"));
    /** A frame full of honey. Crafting it gives the empty frame back. */
    public static final DeferredItem<Item> HONEY_FRAME = ModRegistries.ITEMS.register("honey_frame",
            () -> new BeeItem(new Item.Properties().stacksTo(16).craftRemainder(HIVE_FRAME.get()), "honey_frame"));
    public static final DeferredItem<RoyalJellyItem> ROYAL_JELLY = ModRegistries.ITEMS.register("royal_jelly",
            () -> new RoyalJellyItem(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(4).saturationModifier(0.8F).alwaysEdible()
                    .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 200), 1.0F)
                    .build())));
    public static final DeferredItem<BeeQueenItem> BEE_QUEEN = ModRegistries.ITEMS.register("bee_queen",
            () -> new BeeQueenItem(new Item.Properties().stacksTo(1).component(QUEEN.get(), QueenGenes.DEFAULT)));

    /** The frames, jelly and queen, in the order they go in the creative tab (after the Apiary). */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(HIVE_FRAME, HONEY_FRAME, ROYAL_JELLY, BEE_QUEEN);

    /** What happened when Royal Jelly was given to an Apiary. */
    public enum Rearing {
        STARTED, NO_QUEEN, NO_BEES, ALREADY_REARING, QUEEN_WAITING
    }

    private BeeQueens() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(BeeQueens::registerCapabilities);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlock(Capabilities.ItemHandler.BLOCK,
                (level, pos, state, blockEntity, side) -> blockEntity instanceof BeehiveBlockEntity hive ? new ApiaryItemHandler(hive) : null,
                Bees.APIARY.get());
    }

    // ---- config

    public static double royalJellyChance() {
        return Config.SPEC.isLoaded() ? Config.ROYAL_JELLY_CHANCE.get() : Config.ROYAL_JELLY_CHANCE.getDefault();
    }

    public static int rearingTime() {
        return Config.SPEC.isLoaded() ? Config.QUEEN_REARING_TIME.get() : Config.QUEEN_REARING_TIME.getDefault();
    }

    public static double mutationChance() {
        return Config.SPEC.isLoaded() ? Config.QUEEN_MUTATION_CHANCE.get() : Config.QUEEN_MUTATION_CHANCE.getDefault();
    }

    public static int droneRadius() {
        return Config.SPEC.isLoaded() ? Config.QUEEN_DRONE_RADIUS.get() : Config.QUEEN_DRONE_RADIUS.getDefault();
    }

    // ---- reading and changing a colony

    /** The Apiary's colony, made empty if it has none yet. */
    public static ApiaryColony colony(BeehiveBlockEntity hive) {
        return hive.getData(COLONY);
    }

    /** The Apiary's colony, or null if nothing was ever put in it. */
    @Nullable
    public static ApiaryColony existingColony(BeehiveBlockEntity hive) {
        return hive.getExistingDataOrNull(COLONY);
    }

    /** The queen of a Bee Queen item. */
    public static QueenGenes genes(ItemStack queen) {
        return queen.getOrDefault(QUEEN.get(), QueenGenes.DEFAULT);
    }

    /** A Bee Queen item of {@code genes}. */
    public static ItemStack queenItem(QueenGenes genes) {
        ItemStack stack = new ItemStack(BEE_QUEEN.get());
        stack.set(QUEEN.get(), genes);
        return stack;
    }

    /** Saves the colony and shows on the Apiary's front whether a queen lives there. */
    static void changed(BeehiveBlockEntity hive) {
        hive.setChanged();
        Level level = hive.getLevel();
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = level.getBlockState(hive.getBlockPos());
        ApiaryColony colony = existingColony(hive);
        boolean queen = colony != null && colony.queen != null;
        if (state.hasProperty(ApiaryBlock.QUEEN) && state.getValue(ApiaryBlock.QUEEN) != queen) {
            level.setBlock(hive.getBlockPos(), state.setValue(ApiaryBlock.QUEEN, queen), Block.UPDATE_ALL);
        }
    }

    /** Puts an empty Hive Frame in the Apiary. Returns false if it already has {@value #MAX_FRAMES}. */
    public static boolean addFrame(BeehiveBlockEntity hive) {
        ApiaryColony colony = colony(hive);
        if (colony.frames >= MAX_FRAMES) {
            return false;
        }
        colony.frames++;
        changed(hive);
        return true;
    }

    /** Makes {@code genes} the Apiary's queen. Returns the queen she replaces, or null if it had none. */
    @Nullable
    public static QueenGenes setQueen(BeehiveBlockEntity hive, @Nullable QueenGenes genes) {
        ApiaryColony colony = colony(hive);
        QueenGenes old = colony.queen;
        colony.queen = genes;
        if (genes == null && colony.young != null) {
            // Without a queen there's no one to raise a young queen for: the jelly is set by again.
            colony.young = null;
            colony.rearing = 0;
            colony.jelly = Math.min(MAX_JELLY, colony.jelly + 1);
        }
        changed(hive);
        return old;
    }

    // ---- nectar trips: honey and frames

    /** Called by the mixin each time a bee comes home with nectar to a beehive, bee nest or Apiary. */
    public static void onNectarDelivered(Level level, BlockPos pos, BlockState state) {
        if (state.is(Bees.APIARY.get()) && level.getBlockEntity(pos) instanceof BeehiveBlockEntity hive) {
            colony(hive).deliveries++;
        }
    }

    /**
     * Counts the nectar trips bees made this tick, once vanilla has added its honey: each fills the frames, and the
     * queen's honey trait may count it twice (one more level of honey in the hive, too).
     */
    static void useDeliveries(ServerLevel level, BlockPos pos, BeehiveBlockEntity hive) {
        ApiaryColony colony = existingColony(hive);
        if (colony == null || colony.deliveries <= 0) {
            return;
        }
        int trips = colony.deliveries;
        colony.deliveries = 0;
        for (int i = 0; i < trips; i++) {
            deliver(level, pos, hive, level.getRandom());
        }
    }

    /**
     * One nectar trip to the Apiary at {@code pos}, besides the honey vanilla adds for it. Returns how many trips it
     * counted for: 2 if the queen's honey trait doubled it.
     */
    public static int deliver(ServerLevel level, BlockPos pos, BeehiveBlockEntity hive, RandomSource random) {
        ApiaryColony colony = colony(hive);
        int trips = 1;
        if (colony.queen != null && random.nextInt(QueenGenes.MAX) < colony.queen.honey()) {
            trips += extraTrip(level, pos);
        }
        // Bees fed on a meadow sometimes bring home twice the nectar too (see Meadows).
        double meadowChance = Config.MEADOW_HONEY_CHANCE.get();
        if (meadowChance > 0 && random.nextDouble() < meadowChance && meadow(level, pos, colony).isMeadow()) {
            trips += extraTrip(level, pos);
        }
        int filled = 0;
        int jelly = colony.jelly;
        for (int i = 0; i < trips; i++) {
            if (fillFrame(colony, random, royalJellyChance())) {
                filled++;
            }
        }
        // The honey in the frames tastes of the meadow they were filled in. What the hive makes by itself goes in the
        // nearest farmer's Farm Ledger, like a hen's eggs.
        if (filled > 0) {
            colony.frameFlavor = meadow(level, pos, colony).flavor();
            FarmLedger.recordGoods(level, Vec3.atCenterOf(pos), null, honeyFrames(colony, filled));
        }
        if (colony.jelly > jelly) {
            FarmLedger.recordGoods(level, Vec3.atCenterOf(pos), null, new ItemStack(ROYAL_JELLY.get(), colony.jelly - jelly));
        }
        changed(hive);
        return trips;
    }

    /** A trip counted twice: one more level of honey in the hive (if it isn't full), with a drip of honey. Returns 1. */
    private static int extraTrip(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.hasProperty(BeehiveBlock.HONEY_LEVEL) && state.getValue(BeehiveBlock.HONEY_LEVEL) < BeehiveBlock.MAX_HONEY_LEVELS) {
            level.setBlockAndUpdate(pos, state.setValue(BeehiveBlock.HONEY_LEVEL, state.getValue(BeehiveBlock.HONEY_LEVEL) + 1));
        }
        level.sendParticles(ParticleTypes.DRIPPING_HONEY, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 3, 0.3, 0.1, 0.3, 0.0);
        return 1;
    }

    /** How often an Apiary counts the flowers round it again, in ticks. */
    public static final int SURVEY_INTERVAL = 200;

    /** The flowers round the Apiary at {@code pos}, counted at most once every {@value #SURVEY_INTERVAL} ticks. */
    public static MeadowSurvey meadow(ServerLevel level, BlockPos pos, ApiaryColony colony) {
        long now = level.getGameTime();
        if (colony.survey == null || now - colony.surveyTime >= SURVEY_INTERVAL || now < colony.surveyTime) {
            colony.survey = MeadowSurvey.around(level, pos);
            colony.surveyTime = now;
        }
        return colony.survey;
    }

    /** {@code count} Honey Frames, holding the honey of the colony's meadow. */
    public static ItemStack honeyFrames(ApiaryColony colony, int count) {
        ItemStack frames = new ItemStack(HONEY_FRAME.get(), count);
        if (colony.frameFlavor != null) {
            frames.set(Meadows.HONEY_FLAVOR.get(), colony.frameFlavor);
        }
        return frames;
    }

    /** One nectar trip's worth of comb in the frame being filled. Returns whether it filled the frame. */
    static boolean fillFrame(ApiaryColony colony, RandomSource random, double jellyChance) {
        if (colony.filled >= colony.frames) {
            return false;
        }
        if (++colony.comb < FRAME_TRIPS) {
            return false;
        }
        colony.comb = 0;
        colony.filled++;
        if (colony.jelly < MAX_JELLY && random.nextDouble() < jellyChance) {
            colony.jelly++;
        }
        return true;
    }

    // ---- raising young queens

    /** Gives the Apiary Royal Jelly to raise a young queen on. Uses the jelly only if it says {@link Rearing#STARTED}. */
    public static Rearing startRearing(ServerLevel level, BlockPos pos, BeehiveBlockEntity hive) {
        ApiaryColony colony = colony(hive);
        if (colony.queen == null) {
            return Rearing.NO_QUEEN;
        }
        if (colony.raised != null) {
            return Rearing.QUEEN_WAITING;
        }
        if (colony.young != null) {
            return Rearing.ALREADY_REARING;
        }
        if (!Pollination.hasBees(level, pos)) {
            return Rearing.NO_BEES;
        }
        QueenGenes father = droneFather(level, pos);
        if (father == null) {
            father = QueenGenes.wild(level.getRandom(), 0);
        }
        colony.young = QueenGenes.breed(colony.queen, father, level.getRandom(), mutationChance());
        colony.rearing = 0;
        changed(hive);
        level.sendParticles(ParticleTypes.WAX_ON, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 8, 0.3, 0.2, 0.3, 0.0);
        level.playSound(null, pos, SoundEvents.BEEHIVE_WORK, SoundSource.BLOCKS, 1.0F, 1.2F);
        return Rearing.STARTED;
    }

    /**
     * The queen whose drones father a young queen raised at {@code pos}: the queen of the nearest other Apiary within
     * {@code queenDroneRadius} blocks that has bees, or null if there's none (wild drones, then).
     */
    @Nullable
    public static QueenGenes droneFather(ServerLevel level, BlockPos pos) {
        int radius = droneRadius();
        return level.getPoiManager()
                .getInRange(type -> type.is(Bees.APIARY_POI.getKey()), pos, radius, PoiManager.Occupancy.ANY)
                .map(PoiRecord::getPos)
                .filter(other -> !other.equals(pos) && level.isLoaded(other))
                .sorted(Comparator.comparingDouble(other -> other.distSqr(pos)))
                .map(other -> {
                    if (level.getBlockEntity(other) instanceof BeehiveBlockEntity hive) {
                        ApiaryColony colony = existingColony(hive);
                        if (colony != null && colony.queen != null && Pollination.hasBees(level, other)) {
                            return colony.queen;
                        }
                    }
                    return null;
                })
                .filter(genes -> genes != null)
                .findFirst()
                .orElse(null);
    }

    /** Moves the young queen's raising on by {@code ticks}, if bees live in the hive to look after her. */
    public static void raise(ServerLevel level, BlockPos pos, BeehiveBlockEntity hive, int ticks) {
        ApiaryColony colony = existingColony(hive);
        if (colony == null || colony.young == null || !Pollination.hasBees(level, pos)) {
            return;
        }
        colony.rearing += ticks;
        if (colony.rearing >= rearingTime()) {
            colony.raised = colony.young;
            colony.young = null;
            colony.rearing = 0;
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 10, 0.4, 0.2, 0.4, 0.0);
            level.playSound(null, pos, SoundEvents.BEEHIVE_EXIT, SoundSource.BLOCKS, 1.0F, 1.4F);
        }
        changed(hive);
    }

    // ---- pollination

    /**
     * The best pollination chance a queen's colony gives the crop at {@code pos}, or 0 if none reaches it. A queen's
     * bees reach {@code pollinationRadius} plus half her pollination, and make a pollinated crop
     * {@value #POLLINATION_PER_POINT} times more likely to grow for each point of it.
     */
    public static double queenPollination(ServerLevel level, BlockPos pos, double baseChance, int baseRadius) {
        int farthest = baseRadius + QueenGenes.MAX / 2;
        return level.getPoiManager()
                .getInRange(type -> type.is(Bees.APIARY_POI.getKey()), pos, farthest, PoiManager.Occupancy.ANY)
                .mapToDouble(poi -> {
                    BlockPos home = poi.getPos();
                    if (!level.isLoaded(home) || !(level.getBlockEntity(home) instanceof BeehiveBlockEntity hive)) {
                        return 0.0;
                    }
                    ApiaryColony colony = existingColony(hive);
                    if (colony == null || colony.queen == null) {
                        return 0.0;
                    }
                    int reach = baseRadius + colony.queen.pollination() / 2;
                    if (home.distSqr(pos) > (double) reach * reach || !Pollination.hasBees(level, home)) {
                        return 0.0;
                    }
                    return baseChance * (1.0 + POLLINATION_PER_POINT * colony.queen.pollination());
                })
                .max()
                .orElse(0.0);
    }

    // ---- taking things out

    /**
     * Takes one thing out of the Apiary, as a beekeeper sneaking with an empty hand does: a young queen ready to go,
     * else the Royal Jelly, else a Honey Frame, else an empty frame, else the queen herself. Empty if there's nothing.
     */
    public static ItemStack takeOne(BeehiveBlockEntity hive) {
        ApiaryColony colony = existingColony(hive);
        if (colony == null) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = ItemStack.EMPTY;
        if (colony.raised != null) {
            taken = queenItem(colony.raised);
            colony.raised = null;
        } else if (colony.jelly > 0) {
            taken = new ItemStack(ROYAL_JELLY.get(), colony.jelly);
            colony.jelly = 0;
        } else if (colony.filled > 0) {
            taken = honeyFrames(colony, colony.filled);
            colony.frames -= colony.filled;
            colony.filled = 0;
        } else if (colony.frames > 0) {
            taken = new ItemStack(HIVE_FRAME.get(), colony.frames);
            colony.frames = 0;
            colony.comb = 0;
        } else if (colony.queen != null) {
            taken = queenItem(colony.queen);
            setQueen(hive, null);
        }
        if (!taken.isEmpty()) {
            changed(hive);
        }
        return taken;
    }

    /** Everything in the colony, as items: what an Apiary spills when it's broken. Royal Jelly being raised on comes back. */
    public static List<ItemStack> contents(ApiaryColony colony) {
        List<ItemStack> items = new ArrayList<>();
        if (colony.queen != null) {
            items.add(queenItem(colony.queen));
        }
        if (colony.raised != null) {
            items.add(queenItem(colony.raised));
        }
        int jelly = colony.jelly + (colony.young != null ? 1 : 0);
        if (jelly > 0) {
            items.add(new ItemStack(ROYAL_JELLY.get(), jelly));
        }
        if (colony.filled > 0) {
            items.add(honeyFrames(colony, colony.filled));
        }
        if (colony.emptyFrames() > 0) {
            items.add(new ItemStack(HIVE_FRAME.get(), colony.emptyFrames()));
        }
        return items;
    }

    /** The young queen being raised, how far along, as a percentage. */
    public static int rearingPercent(ApiaryColony colony) {
        return Math.min(99, colony.rearing * 100 / Math.max(1, rearingTime()));
    }

    /** For hoppers and pipes: Honey Frames, Royal Jelly and young queens come out, and empty Hive Frames go in. */
    static final class ApiaryItemHandler implements IItemHandler {
        static final int HONEY_FRAMES = 0;
        static final int JELLY = 1;
        static final int YOUNG_QUEEN = 2;
        static final int EMPTY_FRAMES = 3;

        private final BeehiveBlockEntity hive;

        ApiaryItemHandler(BeehiveBlockEntity hive) {
            this.hive = hive;
        }

        @Override
        public int getSlots() {
            return 4;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            ApiaryColony colony = existingColony(hive);
            if (colony == null) {
                return ItemStack.EMPTY;
            }
            return switch (slot) {
                case HONEY_FRAMES -> colony.filled > 0 ? honeyFrames(colony, colony.filled) : ItemStack.EMPTY;
                case JELLY -> colony.jelly > 0 ? new ItemStack(ROYAL_JELLY.get(), colony.jelly) : ItemStack.EMPTY;
                case YOUNG_QUEEN -> colony.raised != null ? queenItem(colony.raised) : ItemStack.EMPTY;
                case EMPTY_FRAMES -> colony.emptyFrames() > 0 ? new ItemStack(HIVE_FRAME.get(), colony.emptyFrames()) : ItemStack.EMPTY;
                default -> ItemStack.EMPTY;
            };
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot != EMPTY_FRAMES || !stack.is(HIVE_FRAME.get())) {
                return stack;
            }
            ApiaryColony colony = existingColony(hive);
            int room = MAX_FRAMES - (colony == null ? 0 : colony.frames);
            int moved = Math.min(room, stack.getCount());
            if (moved <= 0) {
                return stack;
            }
            if (!simulate) {
                colony(hive).frames += moved;
                changed(hive);
            }
            return stack.copyWithCount(stack.getCount() - moved);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            ApiaryColony colony = existingColony(hive);
            if (colony == null || amount <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack taken;
            switch (slot) {
                case HONEY_FRAMES -> {
                    int count = Math.min(amount, colony.filled);
                    taken = count > 0 ? honeyFrames(colony, count) : ItemStack.EMPTY;
                    if (!simulate && count > 0) {
                        colony.filled -= count;
                        colony.frames -= count;
                    }
                }
                case JELLY -> {
                    int count = Math.min(amount, colony.jelly);
                    taken = count > 0 ? new ItemStack(ROYAL_JELLY.get(), count) : ItemStack.EMPTY;
                    if (!simulate && count > 0) {
                        colony.jelly -= count;
                    }
                }
                case YOUNG_QUEEN -> {
                    taken = colony.raised != null ? queenItem(colony.raised) : ItemStack.EMPTY;
                    if (!simulate && colony.raised != null) {
                        colony.raised = null;
                    }
                }
                default -> taken = ItemStack.EMPTY;
            }
            if (!simulate && !taken.isEmpty()) {
                changed(hive);
            }
            return taken;
        }

        @Override
        public int getSlotLimit(int slot) {
            return switch (slot) {
                case JELLY -> MAX_JELLY;
                case YOUNG_QUEEN -> 1;
                default -> MAX_FRAMES;
            };
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == EMPTY_FRAMES && stack.is(HIVE_FRAME.get());
        }
    }
}
