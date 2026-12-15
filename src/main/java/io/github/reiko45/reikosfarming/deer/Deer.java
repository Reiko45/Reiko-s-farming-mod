package io.github.reiko45.reikosfarming.deer;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * A deer farm: fallow deer for venison, and the antlers the bucks shed each year.
 *
 * <ul>
 *   <li>Fallow deer ({@link FallowDeerEntity}) live wild in woods and meadows, in four coats: spotted common, pale menil, black
 *       and the odd white. A wild deer is skittish: it runs from anyone not holding an apple, a carrot or berries, and leaps an
 *       ordinary fence to get away. Fed by hand, now and then one comes to trust you for good ({@code deerTameChance}); only
 *       tame deer settle down to breed, and their fawns are born tame.</li>
 *   <li>Bucks grow antlers each year ({@code antlerYear} days long): in velvet first, then hard, broad and palmate, and at the
 *       end of the year they shed them, two Shed Antlers to pick up, and start again. A sick buck's velvet stops growing.</li>
 *   <li>A Shed Antler splits into two Antler Handles. An Antler Handle crafted with a worn tool re-hafts it, and it lasts a
 *       quarter longer ({@code antlerHandleBonus}), once per tool. Antlers also make an Antler Mount for the wall and an
 *       Antler Chandelier that hangs from the ceiling with candles, and grind into bone meal in the Grain Mill.</li>
 *   <li>Venison is lean and dark: seared into steaks, smoked in the Smokehouse, dried into jerky on the Drying Rack, or slow
 *       cooked into Venison Stew. A deer's hide is a Raw Hide for the Tanning Rack, like a cow's.</li>
 * </ul>
 */
public final class Deer {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> DEER_AMBIENT = sound("entity.fallow_deer.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEER_GROAN = sound("entity.fallow_deer.groan");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEER_HURT = sound("entity.fallow_deer.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEER_DEATH = sound("entity.fallow_deer.death");

    public static final DeferredHolder<EntityType<?>, EntityType<FallowDeerEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("fallow_deer", () -> EntityType.Builder.of(FallowDeerEntity::new, MobCategory.CREATURE)
                    .sized(0.8F, 1.5F)
                    .eyeHeight(1.4F)
                    .clientTrackingRange(10)
                    .build("fallow_deer"));

    /** A common fallow deer's chestnut coat and white spots. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("fallow_deer_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0xA4683A, 0xF2E8D6, new Item.Properties()));

    public static final DeferredItem<Item> RAW_VENISON = ModRegistries.ITEMS.registerSimpleItem("raw_venison",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build()));
    public static final DeferredItem<Item> VENISON_STEAK = ModRegistries.ITEMS.registerSimpleItem("venison_steak",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(8).saturationModifier(0.85F).build()));
    public static final DeferredItem<Item> SMOKED_VENISON = ModRegistries.ITEMS.registerSimpleItem("smoked_venison",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(9).saturationModifier(0.9F).build()));
    public static final DeferredItem<Item> VENISON_JERKY = ModRegistries.ITEMS.registerSimpleItem("venison_jerky",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(5).saturationModifier(0.8F).fast().build()));
    /** Venison slow cooked with potato, carrot and mushroom, in a bowl. */
    public static final DeferredItem<Item> VENISON_STEW = ModRegistries.ITEMS.registerSimpleItem("venison_stew",
            new Item.Properties().stacksTo(1)
                    .food(new FoodProperties.Builder().nutrition(12).saturationModifier(0.9F).usingConvertsTo(Items.BOWL).build()));

    /** One of a buck's antlers, dropped at the end of his year. */
    public static final DeferredItem<Item> SHED_ANTLER = ModRegistries.ITEMS.registerSimpleItem("shed_antler", new Item.Properties());
    /** A tine sawn and drilled for a tool's handle. */
    public static final DeferredItem<Item> ANTLER_HANDLE = ModRegistries.ITEMS.register("antler_handle",
            () -> new AntlerHandleItem(new Item.Properties()));

    public static final DeferredBlock<AntlerMountBlock> ANTLER_MOUNT = ModRegistries.BLOCKS.register("antler_mount",
            () -> new AntlerMountBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(1.0F)
                    .sound(SoundType.WOOD)
                    .noCollission()
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> ANTLER_MOUNT_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(ANTLER_MOUNT);
    public static final DeferredBlock<AntlerChandelierBlock> ANTLER_CHANDELIER = ModRegistries.BLOCKS.register("antler_chandelier",
            () -> new AntlerChandelierBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_WHITE)
                    .strength(1.0F)
                    .sound(SoundType.BONE_BLOCK)
                    .lightLevel(state -> 14)
                    .noCollission()
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> ANTLER_CHANDELIER_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(ANTLER_CHANDELIER);

    /** On a tool re-hafted with an Antler Handle: it lasts longer, and can't be re-hafted again. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> ANTLER_HAFTED =
            ModRegistries.DATA_COMPONENTS.registerComponentType("antler_hafted",
                    builder -> builder.persistent(Codec.unit(Unit.INSTANCE)).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));
    public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<AntlerHaftingRecipe>> ANTLER_HAFTING =
            ModRegistries.RECIPE_SERIALIZERS.register("antler_hafting", () -> new SimpleCraftingRecipeSerializer<>(AntlerHaftingRecipe::new));

    /** The spawn egg, after the emu's. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    /** The venison and the antlers, after the ostrich and emu goods. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(RAW_VENISON, VENISON_STEAK, SMOKED_VENISON, VENISON_JERKY,
            VENISON_STEW, SHED_ANTLER, ANTLER_HANDLE);
    /** The antler decorations, after the Game Fence. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(ANTLER_MOUNT_ITEM, ANTLER_CHANDELIER_ITEM);

    /** What fallow deer eat, breed on, follow, and are won over with: apples, carrots and berries. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("deer_food"));
    /** Tools an Antler Handle can re-haft: axes, pickaxes, shovels, hoes, swords, knives, sickles and the like. */
    public static final TagKey<Item> HAFTABLE = ItemTags.create(ReikosFarming.id("antler_haftable"));
    /** Biomes fallow deer live wild in. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_fallow_deer"));

    private Deer() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) ->
                event.put(ENTITY.get(), FallowDeerEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        NeoForge.EVENT_BUS.addListener(Deer::onTooltip);
    }

    /** A re-hafted tool says so. */
    private static void onTooltip(ItemTooltipEvent event) {
        if (event.getItemStack().has(ANTLER_HAFTED.get())) {
            event.getToolTip().add(1, Component.translatable("item.reikosfarming.antler_hafted").withStyle(ChatFormatting.GRAY));
        }
    }

    // --- Config

    /** How long a buck's year is, in ticks. */
    public static long antlerYear() {
        return 24000L * (Config.SPEC.isLoaded() ? Config.ANTLER_YEAR.get() : Config.ANTLER_YEAR.getDefault());
    }

    public static double tameChance() {
        return Config.SPEC.isLoaded() ? Config.DEER_TAME_CHANCE.get() : Config.DEER_TAME_CHANCE.getDefault();
    }

    public static double handleBonus() {
        return Config.SPEC.isLoaded() ? Config.ANTLER_HANDLE_BONUS.get() : Config.ANTLER_HANDLE_BONUS.getDefault();
    }
}
