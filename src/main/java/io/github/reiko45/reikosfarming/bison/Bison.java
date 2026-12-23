package io.github.reiko45.reikosfarming.bison;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * A bison ranch: big, tough grazers for meat, hides and thick winter wool.
 *
 * <ul>
 *   <li>Bison ({@link BisonEntity}) roam the plains and the snowy plains in herds, dark brown with a shaggy cape over the
 *       hump, a beard and short black horns; now and then a white one. They eat wheat and oats, and are farm stock like
 *       cattle: fed at troughs, herded by the Farm Dog, cared for and grazing paddocks, though too big for a livestock
 *       trailer.</li>
 *   <li>They're tough: twice a cow's size and many times its strength. Hurt a grown bison and it doesn't run: it charges
 *       you, and the herd round it comes too ({@code bisonCharge}), until they've seen you off or calmed down.</li>
 *   <li>Raw Bison is a rich red meat: seared into Bison Steaks, dried into Bison Jerky on the Drying Rack, cut on the Butchery
 *       Block like beef, or made into Bison Burgers and Bison Chili.</li>
 *   <li>A grown bison's hide is so big it gives two Raw Hides for the Tanning Rack. Two Tanned Pelts (tanned hair and all)
 *       lined with three Bison Wool make a {@link BisonRobeItem Bison Robe}, the warmest thing to wear in the snow.</li>
 *   <li>Its winter coat: shears (or a Shearing Station) comb out two to four Bison Wool from a bison in full coat. The coat
 *       grows back in a day ({@code bisonWoolRegrowTime}), twice as fast where it's cold enough to snow, and not at all where
 *       it's hot, where a bison in full coat moults it in tufts on the ground instead. Bison Wool spins into Bison Yarn: warm
 *       and hard-wearing knitwear.</li>
 * </ul>
 */
public final class Bison {
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, ReikosFarming.MOD_ID);

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A bison's rumbling grunts. */
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT = sound("entity.bison.ambient");
    /** The long bellow of a bison that is about to charge. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BELLOW = sound("entity.bison.bellow");
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = sound("entity.bison.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = sound("entity.bison.death");

    // --- The animal

    public static final DeferredHolder<EntityType<?>, EntityType<BisonEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("bison", () -> EntityType.Builder.of(BisonEntity::new, MobCategory.CREATURE)
                    .sized(1.45F, 1.75F)
                    .eyeHeight(1.35F)
                    .clientTrackingRange(10)
                    .build("bison"));

    /** A dark brown cape and a paler brown back. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("bison_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x3B2A1E, 0x8C6845, new Item.Properties()));

    // --- Meat

    public static final DeferredItem<Item> RAW_BISON = ModRegistries.ITEMS.registerSimpleItem("raw_bison",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build()));
    public static final DeferredItem<Item> BISON_STEAK = ModRegistries.ITEMS.registerSimpleItem("bison_steak",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(9).saturationModifier(0.8F).build()));
    public static final DeferredItem<Item> BISON_JERKY = ModRegistries.ITEMS.registerSimpleItem("bison_jerky",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(5).saturationModifier(0.8F).fast().build()));
    /** A bison steak in a bread roll. */
    public static final DeferredItem<Item> BISON_BURGER = ModRegistries.ITEMS.registerSimpleItem("bison_burger",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(11).saturationModifier(0.9F).build()));
    /** Bison, hot peppers and vegetables, slow cooked, in a bowl. */
    public static final DeferredItem<Item> BISON_CHILI = ModRegistries.ITEMS.registerSimpleItem("bison_chili",
            new Item.Properties().stacksTo(1)
                    .food(new FoodProperties.Builder().nutrition(13).saturationModifier(0.9F).usingConvertsTo(Items.BOWL).build()));

    // --- Wool and the robe

    /** The soft underwool combed out of a bison's winter coat. Natural brown, or white from a white bison. */
    public static final DeferredItem<Item> BISON_WOOL = ModRegistries.ITEMS.registerSimpleItem("bison_wool");

    /** Tanned bison pelts, hair and all, lined with bison wool: a robe worn on the chest. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> ROBE = ARMOR_MATERIALS.register("bison_robe",
            () -> new ArmorMaterial(
                    Util.make(new EnumMap<>(ArmorItem.Type.class), defense -> {
                        defense.put(ArmorItem.Type.BOOTS, 1);
                        defense.put(ArmorItem.Type.LEGGINGS, 2);
                        defense.put(ArmorItem.Type.CHESTPLATE, 3);
                        defense.put(ArmorItem.Type.HELMET, 1);
                        defense.put(ArmorItem.Type.BODY, 3);
                    }),
                    12,
                    SoundEvents.ARMOR_EQUIP_LEATHER,
                    () -> Ingredient.of(BISON_WOOL.get()),
                    List.of(new ArmorMaterial.Layer(ReikosFarming.id("bison_robe"))),
                    1.0F,
                    0.0F));
    public static final DeferredItem<BisonRobeItem> BISON_ROBE = ModRegistries.ITEMS.register("bison_robe",
            () -> new BisonRobeItem(ROBE, new Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(12))));

    /** The spawn egg, after the yak's. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    /** The meat, the wool and the robe, after the fallow deer's goods. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(RAW_BISON, BISON_STEAK, BISON_JERKY, BISON_BURGER, BISON_CHILI,
            BISON_WOOL, BISON_ROBE);

    // --- Tags

    /** What bison eat, breed on and follow: wheat and oats. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("bison_food"));
    /** What wild bison spawn on: grass, and snow (on the snowy plains). */
    public static final TagKey<Block> SPAWNS_ON = BlockTags.create(ReikosFarming.id("bison_spawnable_on"));
    /** Biomes bison roam wild in: plains, sunflower plains and snowy plains. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_bison"));

    /** The colour natural Bison Wool, and the yarn and knitwear from it, come out: a warm dark brown. */
    public static final int NATURAL_WOOL_COLOR = 0x6E4A30;
    /** How many Raw Hides a grown bison gives (when hides are on). */
    public static final int HIDES = 2;

    private Bison() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        ARMOR_MATERIALS.register(modEventBus);
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), BisonEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        BisonEntity::checkBisonSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
    }

    // --- Wool

    /** {@code count} Bison Wool from a {@code variant} bison: natural brown, or white from a white one. */
    public static ItemStack woolFrom(BisonEntity.Variant variant, int count) {
        ItemStack wool = new ItemStack(BISON_WOOL.get(), count);
        return variant == BisonEntity.Variant.WHITE ? Dyeing.dyed(wool, DyeColor.WHITE) : wool;
    }

    // --- Config

    public static boolean charges() {
        return Config.SPEC.isLoaded() ? Config.BISON_CHARGE.get() : Config.BISON_CHARGE.getDefault();
    }

    public static int woolRegrowTime() {
        return Config.SPEC.isLoaded() ? Config.BISON_WOOL_REGROW_TIME.get() : Config.BISON_WOOL_REGROW_TIME.getDefault();
    }
}
