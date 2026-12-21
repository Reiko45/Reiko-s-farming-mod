package io.github.reiko45.reikosfarming.guineapig;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.capybara.Capybaras;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizerItem;
import io.github.reiko45.reikosfarming.mini.WickerCarrierItem;
import io.github.reiko45.reikosfarming.pigfarm.Litters;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.BasicItemListing;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Guinea pigs: small, chatty hutch animals, kept in little herds for the gentle manure they leave in their bedding.
 *
 * <ul>
 *   <li>A few guinea pigs ({@link GuineaPigEntity}) live wild in little herds in meadows and plains, in six coats: agouti,
 *       tortoiseshell and white, Dutch, Himalayan, cream and roan. A wandering trader sometimes has one for sale in a Wicker
 *       Carrier. They eat (and breed on) carrots, dandelions, wheat and leafy greens, and nibble the grass round them short.</li>
 *   <li>They're herd animals: a cared-for guinea pig on its own is lonely and unhappy (a capybara keeps it company too). Hold
 *       their food near them and they wheek for it, the others joining in; a happy one, and a pup most of all, now and then
 *       "popcorns", leaping straight up and twisting in the air.</li>
 *   <li>Guinea pigs within {@code guineaPigHutchRadius} blocks of a Guinea Pig Hutch live at it and stay close to it. Bedded with
 *       straw (wheat or a hay bale), it cheers them up, and every {@code guineaPigHutchTime} ticks the grown ones that live there
 *       leave their droppings in the bedding as Guinea Pig Manure ({@link GuineaPigHutchBlockEntity}), using up a straw. A hutch
 *       full of manure is too dirty to cheer anyone up until it's mucked out with a shovel or a hopper takes it out.</li>
 *   <li>Guinea Pig Manure is gentle, "cold" manure: unlike barn Manure it can go straight on the garden, working Growth
 *       fertilizer into the farmland round a crop, and in a compost bin or a Turning Bin it composts like Manure (a batch with it
 *       runs hot).</li>
 *   <li>Guinea pigs have litters of one or two pups (two or three at a bedded hutch), born furry and wide-eyed, and they grow up
 *       in half the time.</li>
 * </ul>
 */
public final class GuineaPigs {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);

    /** The emeralds a wandering trader asks for a guinea pig in a Wicker Carrier. */
    public static final int TRADER_PRICE = 3;
    /** How far round a guinea pig looks for others of its herd, for its mood. */
    public static final double HERD_RANGE = 8.0;
    /** How a cared-for guinea pig's mood is moved by being on its own, by a bedded hutch, and by a dirty one. */
    public static final float MOOD_ALONE = -20.0F;
    public static final float MOOD_HUTCH = 10.0F;
    public static final float MOOD_DIRTY_HUTCH = -10.0F;
    public static final float MOOD_PETTED = 10.0F;

    // --- The animal

    public static final DeferredHolder<EntityType<?>, EntityType<GuineaPigEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("guinea_pig", () -> EntityType.Builder.of(GuineaPigEntity::new, MobCategory.CREATURE)
                    .sized(0.5F, 0.4F)
                    .eyeHeight(0.3F)
                    .clientTrackingRange(8)
                    .build("guinea_pig"));

    /** A tortoiseshell's ginger and black on white. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("guinea_pig_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0xF1E7D6, 0xC9792F, new Item.Properties()));

    /** Its quiet chutting as it potters about. */
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT = sound("entity.guinea_pig.ambient");
    /** The loud, rising whistle a guinea pig gives when it thinks food is coming. */
    public static final DeferredHolder<SoundEvent, SoundEvent> WHEEK = sound("entity.guinea_pig.wheek");
    /** A low, contented rumble, when it's hand fed. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PURR = sound("entity.guinea_pig.purr");
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = sound("entity.guinea_pig.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = sound("entity.guinea_pig.death");

    // --- The hutch and its manure

    /** Gentle droppings in straw, from a Guinea Pig Hutch: a fertilizer straight from the hutch, and good compost. */
    public static final DeferredItem<GuineaPigManureItem> MANURE = ModRegistries.ITEMS.register("guinea_pig_manure",
            () -> new GuineaPigManureItem(new Item.Properties()));

    public static final DeferredBlock<GuineaPigHutchBlock> HUTCH = ModRegistries.BLOCKS.register("guinea_pig_hutch",
            () -> new GuineaPigHutchBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SAND)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> HUTCH_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(HUTCH);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GuineaPigHutchBlockEntity>> HUTCH_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("guinea_pig_hutch",
                    () -> BlockEntityType.Builder.of(GuineaPigHutchBlockEntity::new, HUTCH.get()).build(null));

    /** The spawn egg, after the ferret's. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    /** The hutch, after the Rabbit Hutch. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(HUTCH_ITEM);

    // --- Tags

    /** What guinea pigs eat, breed on and follow: carrots, dandelions, wheat and leafy greens (and HarvestCraft's). */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("guinea_pig_food"));
    /** Straw to bed a Guinea Pig Hutch with: whatever beds a Pigsty (wheat, and bales worth nine). */
    public static final TagKey<Item> BEDDING = ItemTags.create(ReikosFarming.id("guinea_pig_bedding"));
    /** The plants guinea pigs nibble down: grass, ferns and dandelions. */
    public static final TagKey<Block> NIBBLES = BlockTags.create(ReikosFarming.id("guinea_pig_nibbles"));
    /** Biomes guinea pigs live wild in. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_guinea_pigs"));

    /** True while this class adds a pup to a litter, so that pup doesn't bring a litter of its own. */
    private static boolean addingPup;

    private GuineaPigs() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), GuineaPigEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        modEventBus.addListener((RegisterCapabilitiesEvent event) -> event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,
                HUTCH_BLOCK_ENTITY.get(), (hutch, side) -> hutch.getItemHandler()));
        modEventBus.addListener((FMLCommonSetupEvent event) ->
                event.enqueueWork(() -> SoilFertilizerItem.registerDispenserBehavior(MANURE.get())));
        NeoForge.EVENT_BUS.addListener(GuineaPigs::onWandererTrades);
        // Last, once the first pup has had everything else's say: then the rest of the litter goes through the same.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, GuineaPigs::onBabySpawn);
    }

    // --- Trading

    /** Now and then a wandering trader has a guinea pig in a Wicker Carrier for sale (two, for a pair). */
    private static void onWandererTrades(WandererTradesEvent event) {
        event.getRareTrades().add(new BasicItemListing(TRADER_PRICE, WickerCarrierItem.holding(ENTITY.get()), 2, 1));
    }

    // --- Litters

    /**
     * How many more pups than the one come with it: none or one, and one more when a parent lives at a bedded hutch. So a litter
     * is one to three.
     */
    public static int extraPups(GuineaPigEntity mother, GuineaPigEntity father, RandomSource random) {
        int extra = random.nextInt(2);
        if (mother.isHoused() || father.isHoused()) {
            extra++;
        }
        return extra;
    }

    /** When two guinea pigs have a pup, the rest of the litter comes with it, each through its own event. */
    private static void onBabySpawn(BabyEntitySpawnEvent event) {
        if (addingPup || !(event.getChild() instanceof GuineaPigEntity) || !(event.getParentA() instanceof GuineaPigEntity mother)
                || !(event.getParentB() instanceof GuineaPigEntity father) || !(mother.level() instanceof ServerLevel level)) {
            return;
        }
        int extra = extraPups(mother, father, level.getRandom());
        addingPup = true;
        try {
            for (int i = 0; i < extra; i++) {
                Litters.addBaby(level, mother, father);
            }
        } finally {
            addingPup = false;
        }
    }

    // --- Mood

    /** How many other guinea pigs are within {@value #HERD_RANGE} blocks of {@code pig}. */
    public static int companions(GuineaPigEntity pig) {
        return pig.level().getEntitiesOfClass(GuineaPigEntity.class, pig.getBoundingBox().inflate(HERD_RANGE),
                other -> other != pig && other.isAlive()).size();
    }

    /** Whether {@code pig} is on its own: no other guinea pig about, and no capybara keeping it company. */
    public static boolean isLonely(GuineaPigEntity pig) {
        return companions(pig) == 0 && !Capybaras.keepsCompany(pig);
    }

    /**
     * How a guinea pig's life moves its mood, for {@link AnimalCare#moodTarget}: lonely on its own, cheered by a bedded hutch to
     * live at and by being petted today, and put out by a dirty hutch. 0 for any other animal.
     */
    public static float moodShift(Animal animal) {
        if (!(animal instanceof GuineaPigEntity pig)) {
            return 0.0F;
        }
        float shift = 0.0F;
        if (isLonely(pig)) {
            shift += MOOD_ALONE;
        }
        if (pig.isHoused()) {
            shift += MOOD_HUTCH;
        } else if (pig.hasDirtyHutch()) {
            shift += MOOD_DIRTY_HUTCH;
        }
        if (pig.pettedToday()) {
            shift += MOOD_PETTED;
        }
        return shift;
    }

    /** What's making a guinea pig feel the way it does, for {@link AnimalCare#reasons}. */
    public static void addReasons(Animal animal, List<Component> reasons) {
        if (!(animal instanceof GuineaPigEntity pig)) {
            return;
        }
        if (isLonely(pig)) {
            reasons.add(Component.translatable("care.reikosfarming.reason.guinea_pig_alone"));
        }
        if (pig.isHoused()) {
            reasons.add(Component.translatable("care.reikosfarming.reason.guinea_pig_hutch"));
        } else if (pig.hasDirtyHutch()) {
            reasons.add(Component.translatable("care.reikosfarming.reason.guinea_pig_dirty_hutch"));
        }
        if (pig.pettedToday()) {
            reasons.add(Component.translatable("care.reikosfarming.reason.petted"));
        }
        AnimalCare.Produce produce = AnimalCare.produce(pig);
        if (produce == AnimalCare.Produce.GOOD || produce == AnimalCare.Produce.BEST) {
            reasons.add(Component.translatable("care.reikosfarming.reason.guinea_pig_manure"
                    + (produce == AnimalCare.Produce.BEST ? ".best" : ".good")));
        }
    }

    /** How much manure {@code pig} leaves in its bedding this time: none when sick, one, sometimes two when happy, two when very happy. */
    public static int manureFrom(GuineaPigEntity pig, RandomSource random) {
        if (pig.isBaby()) {
            return 0;
        }
        return switch (AnimalCare.produce(pig)) {
            case NONE -> 0;
            case NORMAL -> 1;
            case GOOD -> random.nextBoolean() ? 2 : 1;
            case BEST -> 2;
        };
    }

    // --- Config

    public static int hutchRadius() {
        return Config.SPEC.isLoaded() ? Config.GUINEA_PIG_HUTCH_RADIUS.get() : Config.GUINEA_PIG_HUTCH_RADIUS.getDefault();
    }

    public static int hutchTime() {
        return Config.SPEC.isLoaded() ? Config.GUINEA_PIG_HUTCH_TIME.get() : Config.GUINEA_PIG_HUTCH_TIME.getDefault();
    }

    public static int pigsPerHutch() {
        return Config.SPEC.isLoaded() ? Config.GUINEA_PIGS_PER_HUTCH.get() : Config.GUINEA_PIGS_PER_HUTCH.getDefault();
    }

    public static boolean nibbling() {
        return Config.SPEC.isLoaded() ? Config.GUINEA_PIG_NIBBLING.get() : Config.GUINEA_PIG_NIBBLING.getDefault();
    }
}
