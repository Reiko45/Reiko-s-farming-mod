package io.github.reiko45.reikosfarming.reindeer;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.parlor.MilkBottleItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.sled.TeamSledItem;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MilkBucketItem;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Reindeer: hardy deer of the snowy north, kept in herds for their rich milk and the antlers they grow and shed each year, and
 * for pulling a sled over the snow.
 *
 * <ul>
 *   <li>Reindeer ({@link ReindeerEntity}) live wild in herds in snowy taiga, snowy plains, groves and ice spikes, in brown, grey
 *       and (now and then) white coats. They keep together: one that strays wanders back to the herd, and when one is hurt the
 *       whole herd bolts. They eat wheat, barley and moss, and a carrot by hand is a treat. Broad hooves carry them over powder
 *       snow, and the cold never troubles them; they're happiest where it's cold enough to snow, and sulk in hot places.</li>
 *   <li>Unlike other deer, cows and bulls alike grow antlers each year ({@code antlerYear} days long): in velvet first, then
 *       hard, and at the end of the year they shed them, two Reindeer Antlers to pick up. Reindeer Antlers go wherever Shed
 *       Antlers do (Antler Handles, the Antler Mount and Chandelier, bone meal in the Grain Mill).</li>
 *   <li>A bucket milks a reindeer for Reindeer Milk, the richest milk there is: it goes wherever milk does, a bucket churns
 *       into three butter, and a bucket set with salt makes Reindeer Curds that bake into squeaky Bread Cheese.</li>
 *   <li>The {@link ReindeerSledEntity Reindeer Sled}: lead one or two reindeer up to it to hitch them, sit in it and drive. It
 *       flies over snow and ice, and drags slowly over anything else. Two can ride, and a box at the back carries 18 stacks.
 *       Hang Sleigh Bells on it and it jingles as it goes.</li>
 * </ul>
 */
public final class Reindeer {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A sled's bells jingling as it goes. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SLEIGH_BELLS_SOUND = SOUND_EVENTS.register("entity.reindeer_sled.bells",
            () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id("entity.reindeer_sled.bells")));
    /** The grunts of a herd of reindeer. */
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT = sound("entity.reindeer.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = sound("entity.reindeer.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = sound("entity.reindeer.death");

    // --- The animal

    public static final DeferredHolder<EntityType<?>, EntityType<ReindeerEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("reindeer", () -> EntityType.Builder.of(ReindeerEntity::new, MobCategory.CREATURE)
                    .sized(0.9F, 1.45F)
                    .eyeHeight(1.35F)
                    .clientTrackingRange(10)
                    .build("reindeer"));

    /** A brown coat and a pale mane. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("reindeer_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x6E5038, 0xE4DACA, new Item.Properties()));

    // --- Milk and cheese

    /** What a reindeer gives when milked: drinks like milk, and counts as milk in every recipe that takes {@code c:buckets/milk}. */
    public static final DeferredItem<MilkBucketItem> REINDEER_MILK_BUCKET = ModRegistries.ITEMS.register("reindeer_milk_bucket",
            () -> new MilkBucketItem(new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    /** A quarter of a bucket of reindeer milk, in a glass bottle. */
    public static final DeferredItem<MilkBottleItem> REINDEER_MILK_BOTTLE = ModRegistries.ITEMS.register("reindeer_milk_bottle",
            () -> new MilkBottleItem(new Item.Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE)));
    /** Reindeer milk set with salt and pressed: soft, fresh curds, eaten as they are or baked into Bread Cheese. */
    public static final DeferredItem<Item> REINDEER_CURDS = ModRegistries.ITEMS.registerSimpleItem("reindeer_curds",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.4F).build()));
    /** Reindeer curds baked flat until they're golden-spotted: a mild, squeaky cheese, best warm. */
    public static final DeferredItem<Item> BREAD_CHEESE = ModRegistries.ITEMS.registerSimpleItem("bread_cheese",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(6).saturationModifier(0.7F).build()));

    // --- Antlers

    /** One of a reindeer's antlers, dropped at the end of its year: long, sweeping and branched. */
    public static final DeferredItem<Item> REINDEER_ANTLER = ModRegistries.ITEMS.registerSimpleItem("reindeer_antler", new Item.Properties());

    // --- The sled

    public static final DeferredItem<TeamSledItem<ReindeerEntity>> SLED_ITEM = ModRegistries.ITEMS.register("reindeer_sled",
            () -> new TeamSledItem<>(Reindeer.SLED, new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<EntityType<?>, EntityType<ReindeerSledEntity>> SLED =
            ModRegistries.ENTITY_TYPES.register("reindeer_sled", () -> EntityType.Builder.<ReindeerSledEntity>of(ReindeerSledEntity::new, MobCategory.MISC)
                    .sized(1.375F, 0.75F)
                    .eyeHeight(0.5F)
                    .clientTrackingRange(10)
                    .build("reindeer_sled"));
    /** A string of little brass bells to hang on a sled's harness: it jingles as it goes. */
    public static final DeferredItem<Item> SLEIGH_BELLS = ModRegistries.ITEMS.registerSimpleItem("sleigh_bells", new Item.Properties().stacksTo(16));

    /** The spawn egg, after the other animals'. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    /** The milk and the cheese, after the camel's. */
    public static final List<DeferredItem<? extends Item>> DAIRY = List.of(REINDEER_MILK_BUCKET, REINDEER_MILK_BOTTLE, REINDEER_CURDS, BREAD_CHEESE);
    /** The sled and its bells, after the Farm Wagon. */
    public static final List<DeferredItem<? extends Item>> SLEDDING = List.of(SLED_ITEM, SLEIGH_BELLS);

    // --- Tags

    /** What reindeer eat, breed on and follow: wheat, barley and moss. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("reindeer_food"));
    /** What a reindeer takes from your hand as a treat, once a day, and follows you for: carrots. */
    public static final TagKey<Item> TREATS = ItemTags.create(ReikosFarming.id("reindeer_treats"));
    /** Reindeer milk, in buckets and bottles. */
    public static final TagKey<Item> REINDEER_MILK = ItemTags.create(ReikosFarming.id("reindeer_milk"));
    /** Antlers of every kind, for Antler Handles, the Antler Mount and Chandelier and the Grain Mill: Shed and Reindeer Antlers. */
    public static final TagKey<Item> ANTLERS = ItemTags.create(ReikosFarming.id("antlers"));
    /** What wild reindeer spawn on: grass, snow, podzol and moss. */
    public static final TagKey<Block> SPAWNS_ON = BlockTags.create(ReikosFarming.id("reindeer_spawnable_on"));
    /** What a sled's runners glide over at full speed: snow, powder snow and ice. Over anything else it drags. */
    public static final TagKey<Block> GLIDES_ON = BlockTags.create(ReikosFarming.id("sled_glides_on"));
    /** Biomes reindeer live wild in: snowy taiga, snowy plains, groves and ice spikes. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_reindeer"));

    /** How much butter a bucket of reindeer milk churns into: it's the richest milk there is. */
    public static final int BUTTER_PER_BUCKET = 3;
    /** How many Reindeer Curds a bucket of reindeer milk sets into. */
    public static final int CURDS_PER_BUCKET = 2;

    private Reindeer() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), ReindeerEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        ReindeerEntity::checkReindeerSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        modEventBus.addListener(Reindeer::registerCapabilities);
    }

    /** Lets hoppers under a sled empty its box, hoppers into it fill it, and other mods' pipes do either. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerEntity(Capabilities.ItemHandler.ENTITY, SLED.get(), (sled, context) -> sled.itemHandler());
        event.registerEntity(Capabilities.ItemHandler.ENTITY_AUTOMATION, SLED.get(), (sled, side) -> sled.itemHandler());
    }

    /** Whether {@code stack} is something a reindeer takes as a treat from your hand. */
    public static boolean isTreat(@Nullable ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.is(TREATS);
    }

    // --- Config

    /** A sled's top speed over snow and ice with one reindeer, in blocks a tick. */
    public static double sledSpeed() {
        return (Config.SPEC.isLoaded() ? Config.REINDEER_SLED_SPEED.get() : Config.REINDEER_SLED_SPEED.getDefault()) / 20.0;
    }
}
