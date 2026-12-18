package io.github.reiko45.reikosfarming.grazing;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Rotational grazing: paddocks behind Pasture Gates whose grass the animals eat down and that grow back while they rest, so
 * a herd moved on from paddock to paddock stays on good grass and stays healthy.
 *
 * <ul>
 *   <li>A <b>Pasture Gate</b> is a fence gate that looks after the fenced paddocks on either side of it (as far as
 *       {@code pastureReach} blocks from it). Every {@value #TEND_INTERVAL} ticks the grazing animals in a paddock
 *       ({@code reikosfarming:grazers}) each take a mouthful of grass now and then ({@code pastureBiteChance}): tall grass
 *       is cropped short, short grass down to the turf and the turf at last to bare dirt. Meanwhile the grass grows back
 *       ({@code pastureRegrowth}), a quarter as fast while it's being grazed. A few animals on a big paddock can stay; a
 *       big herd eats it bare in a day or two and should be moved on.</li>
 *   <li><b>Fresh pasture</b> (60% grass or more) cheers its animals and halves their chance of falling sick; a paddock
 *       <b>grazed bare</b> (under 30%) makes them unhappy. A paddock grazed for longer than {@code pastureWormTime} without
 *       a proper rest ({@code pastureRestTime}) gives its animals worms: they may fall sick even when they're content.</li>
 *   <li>Sneak and right-click a Pasture Gate with an empty hand to see how both its paddocks are doing.</li>
 *   <li>A <b>Grazing Plan</b> keeps a list of Pasture Gates (right-click one with it to add it or take it off) and shows
 *       every paddock behind them, with where to move the herd next ({@link GrazingPlanItem}).</li>
 * </ul>
 */
public final class RotationalGrazing {
    /** How often a Pasture Gate tends its paddocks, in ticks. */
    public static final int TEND_INTERVAL = 200;
    /** How a paddock's grass moves its animals' mood: up on fresh pasture, down on bare. */
    public static final float MOOD_FRESH_PASTURE = 10.0F;
    public static final float MOOD_BARE_PASTURE = -15.0F;
    /** What fresh pasture and worms do to an animal's chance of falling sick. */
    public static final double FRESH_SICKNESS = 0.5;
    public static final double WORMS_SICKNESS = 2.0;
    /** A day, in ticks. */
    public static final double DAY = 24000.0;

    /** The animals that graze a paddock's grass: cows, mooshrooms, sheep, goats, horses, donkeys, mules, llamas and camels. */
    public static final TagKey<EntityType<?>> GRAZERS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("grazers"));

    public static final DeferredBlock<PastureGateBlock> PASTURE_GATE = ModRegistries.BLOCKS.register("pasture_gate",
            () -> new PastureGateBlock(WoodType.OAK, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_WHITE)
                    .forceSolidOn()
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F, 3.0F)
                    .sound(SoundType.WOOD)
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> PASTURE_GATE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(PASTURE_GATE);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PastureGateBlockEntity>> PASTURE_GATE_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("pasture_gate",
                    () -> BlockEntityType.Builder.of(PastureGateBlockEntity::new, PASTURE_GATE.get()).build(null));

    /** The Pasture Gates a Grazing Plan keeps. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<GlobalPos>>> PLAN_GATES =
            ModRegistries.DATA_COMPONENTS.registerComponentType("grazing_plan_gates",
                    builder -> builder.persistent(GlobalPos.CODEC.listOf())
                            .networkSynchronized(GlobalPos.STREAM_CODEC.apply(ByteBufCodecs.list(GrazingPlanItem.MAX_GATES))));

    public static final DeferredItem<GrazingPlanItem> GRAZING_PLAN = ModRegistries.ITEMS.register("grazing_plan",
            () -> new GrazingPlanItem(new Item.Properties().stacksTo(1)));

    /** Where a grazing animal was last seen grazing, and how that paddock was. Not saved: its gate marks it again. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<PaddockMark>> PADDOCK =
            ModRegistries.ATTACHMENT_TYPES.register("paddock", () -> AttachmentType.builder(() -> PaddockMark.NONE).build());

    /** The gate and the plan, for the creative tab. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(PASTURE_GATE_ITEM, GRAZING_PLAN);

    /** What a Pasture Gate last found about a grazing animal's paddock: until when it holds, how its grass is, and whether it has worms. */
    public record PaddockMark(long until, Paddock.Condition condition, boolean worms) {
        public static final PaddockMark NONE = new PaddockMark(Long.MIN_VALUE, Paddock.Condition.FAIR, false);
    }

    private RotationalGrazing() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
    }

    // ---- config

    public static boolean enabled() {
        return Config.SPEC.isLoaded() ? Config.ROTATIONAL_GRAZING.get() : Config.ROTATIONAL_GRAZING.getDefault();
    }

    public static int reach() {
        return Config.SPEC.isLoaded() ? Config.PASTURE_REACH.get() : Config.PASTURE_REACH.getDefault();
    }

    private static double biteChance() {
        return Config.SPEC.isLoaded() ? Config.PASTURE_BITE_CHANCE.get() : Config.PASTURE_BITE_CHANCE.getDefault();
    }

    private static double regrowth() {
        return Config.SPEC.isLoaded() ? Config.PASTURE_REGROWTH.get() : Config.PASTURE_REGROWTH.getDefault();
    }

    public static long wormTime() {
        return Config.SPEC.isLoaded() ? Config.PASTURE_WORM_TIME.get() : Config.PASTURE_WORM_TIME.getDefault();
    }

    public static long restTime() {
        return Config.SPEC.isLoaded() ? Config.PASTURE_REST_TIME.get() : Config.PASTURE_REST_TIME.getDefault();
    }

    // ---- tending a paddock

    /**
     * Tends the paddock on the {@code side} of the gate at {@code gate}: its animals graze, its grass grows back, its timers
     * run on and its animals are marked with how it is. Skipped if another gate into the same paddock tended it within the
     * last {@value #TEND_INTERVAL} ticks, unless {@code force}. Returns the look over it, or null if it isn't a paddock.
     */
    @Nullable
    public static Paddock.Survey tend(ServerLevel level, BlockPos gate, Direction side, boolean force) {
        if (!enabled()) {
            return null;
        }
        Paddock.Survey survey = Paddock.survey(level, gate, side, reach());
        if (!survey.isPaddock()) {
            return null;
        }
        PastureData data = PastureData.get(level);
        PastureData.Record record = data.record(survey.key());
        long now = level.getGameTime();
        if (!force && now - record.lastTended < TEND_INTERVAL) {
            return survey;
        }
        record.lastTended = now;
        int grazing = 0;
        double chance = biteChance();
        for (Animal animal : survey.grazers()) {
            if (animal.isBaby()) {
                continue;
            }
            grazing++;
            if (animal.getRandom().nextDouble() < chance) {
                Paddock.Grass ate = Paddock.bite(level, survey, animal);
                if (ate != null) {
                    AnimalCare.eat(animal, Paddock.mouthful(ate));
                }
            }
        }
        double grows = survey.size() * regrowth() * (grazing > 0 ? 0.25 : 1.0);
        int times = (int) Math.floor(grows) + (level.getRandom().nextDouble() < grows - Math.floor(grows) ? 1 : 0);
        for (int i = 0; i < times; i++) {
            Paddock.regrowSomewhere(level, survey, level.getRandom());
        }
        if (grazing > 0) {
            record.grazing += TEND_INTERVAL;
            record.resting = 0;
        } else {
            record.resting += TEND_INTERVAL;
            if (record.resting >= restTime()) {
                record.grazing = 0;
            }
        }
        data.setDirty();
        if ((now / TEND_INTERVAL) % 100 == 0) {
            data.forgetOld(now);
        }
        // Mark its animals with how it is now, after this round's grazing and growing.
        Paddock.Survey after = Paddock.survey(level, gate, side, reach());
        PaddockMark mark = new PaddockMark(now + 2L * TEND_INTERVAL + 20L, after.condition(), record.grazing > wormTime());
        for (Animal animal : after.grazers()) {
            animal.setData(PADDOCK, mark);
        }
        return after;
    }

    // ---- what it does for an animal (see AnimalCare)

    /** How {@code animal}'s paddock is, if a Pasture Gate marked it lately; null if it isn't grazing a paddock. */
    @Nullable
    public static PaddockMark markOf(Animal animal) {
        if (!enabled() || !animal.hasData(PADDOCK)) {
            return null;
        }
        PaddockMark mark = animal.getData(PADDOCK);
        return animal.level().getGameTime() <= mark.until() ? mark : null;
    }

    /** How much {@code animal}'s paddock moves the mood it drifts towards: up on fresh pasture, down when it's grazed bare. */
    public static float moodShift(Animal animal) {
        PaddockMark mark = markOf(animal);
        if (mark == null) {
            return 0.0F;
        }
        return switch (mark.condition()) {
            case FRESH -> MOOD_FRESH_PASTURE;
            case BARE -> MOOD_BARE_PASTURE;
            case FAIR -> 0.0F;
        };
    }

    /** Whether {@code animal} has picked up worms from grazing one paddock too long: it may fall sick even when it's content. */
    public static boolean hasWorms(Animal animal) {
        PaddockMark mark = markOf(animal);
        // A Dewormer keeps them off it a while.
        return mark != null && mark.worms() && !io.github.reiko45.reikosfarming.vet.Injuries.isDewormed(animal);
    }

    /** What {@code animal}'s paddock does to its chance of falling sick: half on fresh pasture, twice with worms. */
    public static double sicknessFactor(Animal animal) {
        PaddockMark mark = markOf(animal);
        if (mark == null) {
            return 1.0;
        }
        return (hasWorms(animal) ? WORMS_SICKNESS : 1.0) * (mark.condition() == Paddock.Condition.FRESH ? FRESH_SICKNESS : 1.0);
    }

    /** Why {@code animal}'s paddock makes it feel the way it does, for its status, or null. */
    @Nullable
    public static Component reason(Animal animal) {
        PaddockMark mark = markOf(animal);
        if (mark == null) {
            return null;
        }
        if (hasWorms(animal)) {
            return Component.translatable("care.reikosfarming.reason.worms");
        }
        return switch (mark.condition()) {
            case FRESH -> Component.translatable("care.reikosfarming.reason.fresh_pasture");
            case BARE -> Component.translatable("care.reikosfarming.reason.bare_pasture");
            case FAIR -> null;
        };
    }

    // ---- telling players how a paddock is doing

    /** Days, to one decimal place, for {@code ticks}. */
    public static String days(long ticks) {
        return String.format(Locale.ROOT, "%.1f", ticks / DAY);
    }

    /**
     * One paddock, e.g. "82% grass (fresh pasture), 4 grazing animals, grazed for 1.5 days". {@code record} is null for one
     * that hasn't been tended yet.
     */
    public static Component describe(Paddock.Survey survey, @Nullable PastureData.Record record) {
        String key = "grazing.reikosfarming.";
        Component grass = Component.translatable(key + "grass", survey.percent(), Component.translatable(survey.condition().key()));
        int animals = (int) survey.grazers().stream().filter(animal -> !animal.isBaby()).count();
        Component time;
        if (animals > 0) {
            long grazed = record == null ? 0L : record.grazing;
            time = Component.translatable(record != null && record.grazing > wormTime() ? key + "grazed_worms" : key + "grazed",
                    animals, days(grazed));
        } else {
            long rested = record == null ? 0L : record.resting;
            time = Component.translatable(key + "resting", days(rested));
        }
        return Component.translatable(key + "paddock", grass, time);
    }

    /** The name of a compass direction, as in "North". */
    public static Component sideName(Direction side) {
        return Component.translatable("grazing.reikosfarming.side." + side.getSerializedName());
    }
}
