package io.github.reiko45.reikosfarming.beef;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Finishing beef cattle: fattening grown cows (and water buffalo and yaks) up before they go to the butcher, which marbles their
 * beef ({@link BeefGrades}) and gives more of it.
 *
 * <ul>
 *   <li><b>Finish.</b> Every head of beef cattle ({@code reikosfarming:beef_cattle}) has a finish, from 0 (lean) to 100 (fully
 *       finished). A well finished animal is a little bigger, gives more beef ({@value #HALF_FINISH}% one more, fully finished
 *       two more), and its beef grades higher.</li>
 *   <li><b>On grass.</b> A grown animal grazing pasture that isn't hungry puts on a little finish, but only so far on grass alone
 *       ({@code grassFinishCap}; further for a Highland or a Hereford, which finish on grass). A hungry one loses finish.</li>
 *   <li><b>In the feedlot.</b> A Feed Bunk ({@link FeedBunkBlock}) set into a pen's fence and filled with Finishing Ration feeds
 *       the cattle in reach a ration each every {@code feedBunkMealTime} ticks, the leanest first: each ration puts on
 *       {@code feedlotFinishPerMeal} finish, more for a happy animal and less for an unhappy one (so a crowded pen finishes
 *       slowly), and half as much again for a Limousin. A sick animal is off its feed.</li>
 * </ul>
 */
public final class Feedlots {
    // ---- tuning

    /** A fully finished animal's finish. */
    public static final float MAX_FINISH = 100.0F;
    /** How often each animal's grazing and hunger is looked at for its finish, in ticks. */
    public static final int CHECK_INTERVAL = 100;
    /** Finish an animal puts on each look while it grazes pasture and isn't hungry. */
    public static final float GRASS_GAIN = 0.5F;
    /** Finish a hungry animal loses each look. */
    public static final float HUNGER_LOSS = 1.0F;
    /** How far a Highland or a Hereford finishes on grass alone. */
    public static final float GRASS_BREED_CAP = 70.0F;
    /** How much bigger a fully finished animal is, as a share of its size. It grows in steps of a tenth of its finish. */
    public static final double FINISH_SIZE = 0.08;
    /** The finish at which an animal gives one more beef; fully finished, it gives two. */
    public static final float HALF_FINISH = 50.0F;
    /** How many rations of Finishing Ration a crafting gives. */
    public static final int RATIONS_PER_CRAFT = 3;

    private static final ResourceLocation FINISH_SCALE = ReikosFarming.id("finish");

    // ---- registry entries

    public static final DeferredBlock<FeedBunkBlock> FEED_BUNK = ModRegistries.BLOCKS.register("feed_bunk",
            () -> new FeedBunkBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .requiresCorrectToolForDrops()
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.STONE)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> FEED_BUNK_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(FEED_BUNK);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FeedBunkBlockEntity>> FEED_BUNK_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("feed_bunk",
                    () -> BlockEntityType.Builder.of(FeedBunkBlockEntity::new, FEED_BUNK.get()).build(null));

    /** Rolled grain mixed with feed or a pressing's leftovers, to finish cattle on in a Feed Bunk. */
    public static final DeferredItem<Item> FINISHING_RATION = ModRegistries.ITEMS.register("finishing_ration",
            () -> new FinishingRationItem(new Item.Properties()));

    /** How well finished an animal is, 0 to {@value #MAX_FINISH}. Saved; the clients see it only in its size. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Float>> FINISH =
            ModRegistries.ATTACHMENT_TYPES.register("finish",
                    () -> AttachmentType.builder(() -> 0.0F).serialize(Codec.FLOAT, finish -> finish > 0.0F).build());
    /** When an animal last ate from a Feed Bunk, as a game time. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> BUNK_MEAL =
            ModRegistries.ATTACHMENT_TYPES.register("bunk_meal",
                    () -> AttachmentType.builder(() -> Long.MIN_VALUE).serialize(Codec.LONG, time -> time != Long.MIN_VALUE).build());

    /** The animals that are finished for beef, and whose beef is graded: cows, water buffalo and yaks. */
    public static final TagKey<EntityType<?>> BEEF_CATTLE = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("beef_cattle"));
    /** What a Feed Bunk takes, one ration each: Finishing Ration. */
    public static final TagKey<Item> RATIONS = ItemTags.create(ReikosFarming.id("finishing_rations"));
    /** The grain in a Finishing Ration: any grain, and corn. */
    public static final TagKey<Item> RATION_GRAINS = ItemTags.create(ReikosFarming.id("ration_grains"));
    /** What the grain is mixed with: Animal Feed, hay, or a pressing's leftovers (oil cake, okara, beet pulp, spent grain, molasses). */
    public static final TagKey<Item> RATION_MIXERS = ItemTags.create(ReikosFarming.id("ration_mixers"));

    /** The Feed Bunk and the Finishing Ration, in the order they go in the creative tab. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(FEED_BUNK_ITEM, FINISHING_RATION);

    private Feedlots() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Feedlots::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(Feedlots::onEntityTick);
        BeefGrades.register(modEventBus);
    }

    /** Lets hoppers, pipes and conveyors fill Feed Bunks. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, FEED_BUNK_BLOCK_ENTITY.get(), (bunk, side) -> bunk.getItemHandler());
    }

    // ---- config

    static int bunkRadius() {
        return Config.SPEC.isLoaded() ? Config.FEED_BUNK_RADIUS.get() : Config.FEED_BUNK_RADIUS.getDefault();
    }

    static int bunkMealTime() {
        return Config.SPEC.isLoaded() ? Config.FEED_BUNK_MEAL_TIME.get() : Config.FEED_BUNK_MEAL_TIME.getDefault();
    }

    static double finishPerMeal() {
        return Config.SPEC.isLoaded() ? Config.FEEDLOT_FINISH_PER_MEAL.get() : Config.FEEDLOT_FINISH_PER_MEAL.getDefault();
    }

    static double grassFinishCap() {
        return Config.SPEC.isLoaded() ? Config.GRASS_FINISH_CAP.get() : Config.GRASS_FINISH_CAP.getDefault();
    }

    // ---- an animal's finish

    /** Whether {@code entity} is beef cattle, finished for beef and its beef graded. */
    public static boolean isBeefCattle(Entity entity) {
        return entity instanceof Animal && entity.getType().is(BEEF_CATTLE);
    }

    /** How well finished {@code animal} is, 0 to {@value #MAX_FINISH}: 0 for anything but beef cattle. */
    public static float finish(Animal animal) {
        if (!isBeefCattle(animal)) {
            return 0.0F;
        }
        Float finish = animal.getExistingDataOrNull(FINISH);
        return finish == null ? 0.0F : finish;
    }

    /** Sets how well finished {@code animal} is, and its size to match. Does nothing to anything but beef cattle. */
    public static void setFinish(Animal animal, float finish) {
        if (!isBeefCattle(animal)) {
            return;
        }
        float clamped = Mth.clamp(finish, 0.0F, MAX_FINISH);
        if (clamped == finish(animal) && animal.hasData(FINISH)) {
            return;
        }
        animal.setData(FINISH, clamped);
        updateSize(animal);
    }

    /** Whether {@code animal} is fully finished. */
    public static boolean isFinished(Animal animal) {
        return finish(animal) >= MAX_FINISH;
    }

    /** How much beef {@code animal} gives besides the usual for its finish: one at half finished, two fully finished. */
    public static int extraBeef(Animal animal) {
        float finish = finish(animal);
        return finish >= MAX_FINISH ? 2 : finish >= HALF_FINISH ? 1 : 0;
    }

    /**
     * A well finished animal is a little bigger: up to {@value #FINISH_SIZE} of its size, in steps of a tenth of its finish (so
     * it isn't resized every time it eats).
     */
    public static void updateSize(Animal animal) {
        AttributeInstance scale = animal.getAttribute(Attributes.SCALE);
        if (scale == null) {
            return;
        }
        double steps = Math.floor(finish(animal) / (MAX_FINISH / 10.0F));
        double amount = FINISH_SIZE * steps / 10.0;
        AttributeModifier current = scale.getModifier(FINISH_SCALE);
        if (amount <= 0.0) {
            if (current != null) {
                scale.removeModifier(FINISH_SCALE);
            }
        } else if (current == null || Math.abs(current.amount() - amount) > 1.0E-6) {
            scale.addOrReplacePermanentModifier(new AttributeModifier(FINISH_SCALE, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    /** How far {@code animal} finishes on grass alone: further for a Highland or a Hereford. */
    public static float grassCap(Animal animal) {
        return Breeds.finishesOnGrass(animal) ? GRASS_BREED_CAP : (float) grassFinishCap();
    }

    /** Grazing puts a little finish on grown beef cattle, up to what grass alone can do; hunger takes it off. */
    private static void onEntityTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if ((entity.tickCount + entity.getId()) % CHECK_INTERVAL != CHECK_INTERVAL / 2 || entity.level().isClientSide()
                || !(entity instanceof Animal animal) || !animal.isAlive() || animal.isBaby() || !isBeefCattle(animal)) {
            return;
        }
        checkOn(animal);
    }

    /** One look at {@code animal}'s finish: it grazes some on, or goes hungry and loses some. */
    public static void checkOn(Animal animal) {
        float finish = finish(animal);
        boolean cared = AnimalCare.enabled() && AnimalCare.isCaredFor(animal);
        if (cared && AnimalCare.state(animal).fullness() < AnimalCare.HUNGRY) {
            if (finish > 0.0F) {
                setFinish(animal, finish - HUNGER_LOSS);
            }
            return;
        }
        if (cared && AnimalCare.isSick(animal)) {
            return;
        }
        float cap = grassCap(animal);
        if (finish < cap && AnimalCare.isGrazing(animal)) {
            setFinish(animal, Math.min(cap, finish + GRASS_GAIN));
        }
    }

    // ---- the feedlot

    /** Whether a Feed Bunk would give {@code animal} a ration now: grown beef cattle, not fully finished, not sick, and due one. */
    public static boolean wantsRation(Animal animal, long now) {
        if (!animal.isAlive() || animal.isBaby() || animal.isPassenger() || !isBeefCattle(animal) || isFinished(animal)
                || AnimalCare.isSick(animal)) {
            return false;
        }
        long last = animal.getData(BUNK_MEAL);
        return last == Long.MIN_VALUE || now - last >= bunkMealTime() || now < last;
    }

    /**
     * How many times the usual finish a ration puts on {@code animal}: more when it's happy, less when it's unhappy (crowded,
     * hungry or hurt), and half as much again for a Limousin.
     */
    public static double rationFactor(Animal animal) {
        double mood = 1.0;
        if (AnimalCare.enabled() && AnimalCare.isCaredFor(animal)) {
            mood = switch (AnimalCare.state(animal).moodLevel()) {
                case UNHAPPY -> 0.5;
                case CONTENT -> 1.0;
                case HAPPY -> 1.25;
                case VERY_HAPPY -> 1.5;
            };
        }
        return mood * Breeds.finishRate(animal);
    }

    /** {@code animal} eats a ration from the Feed Bunk at {@code bunk}: it finishes some, and it's a meal. */
    public static void eatRation(ServerLevel level, Animal animal, Vec3 bunk) {
        setFinish(animal, finish(animal) + (float) (finishPerMeal() * rationFactor(animal)));
        animal.setData(BUNK_MEAL, level.getGameTime());
        AnimalCare.eat(animal, AnimalCare.SNACK);
        animal.getLookControl().setLookAt(bunk.x, bunk.y, bunk.z);
        level.playSound(null, animal.getX(), animal.getY(), animal.getZ(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 0.7F,
                0.8F + level.getRandom().nextFloat() * 0.2F);
        Vec3 mouth = animal.getEyePosition().add(animal.getLookAngle().scale(0.6)).subtract(0.0, 0.3, 0.0);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(FINISHING_RATION.get())), mouth.x, mouth.y, mouth.z,
                4, 0.1, 0.05, 0.1, 0.05);
    }

    // ---- telling players

    /** "72% finished, Prime beef", for an animal's status (sneak and right-click it with an empty hand). */
    public static void addReasons(Animal animal, List<Component> reasons) {
        if (!isBeefCattle(animal) || animal.isBaby()) {
            return;
        }
        int finish = Math.round(finish(animal));
        BeefGrade grade = BeefGrades.gradeOf(animal);
        if (finish > 0) {
            reasons.add(Component.translatable("feedlot.reikosfarming.reason.finish", finish));
        }
        if (grade != null) {
            reasons.add(Component.translatable("feedlot.reikosfarming.reason.grade", Component.translatable(grade.translationKey())));
        }
    }
}
