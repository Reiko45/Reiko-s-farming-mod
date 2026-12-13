package io.github.reiko45.reikosfarming.distillery;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.caskwood.CaskWood;
import io.github.reiko45.reikosfarming.caskwood.CaskWoods;
import io.github.reiko45.reikosfarming.cooking.DrinkItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * The distillery: a Copper Still that boils wine, Fruit Mash and Grain Mash down into young spirits over a fire, and a
 * Spirit Cask where they slowly age, faster in the dark and faster again in a root cellar.
 *
 * <ul>
 *   <li>Mash: fruit (with a little sugar) or grain (with a little Malt) sits in brine in a Fermentation Crock and
 *       ferments into Fruit Mash or Grain Mash. Wine comes from the crock already.</li>
 *   <li>Distilling: a {@link CopperStillBlock} on a fire boils {@link DistillingRecipe}s: three wine into a bottle of
 *       Brandy, four Fruit Mash into Schnapps, four Grain Mash into Moonshine.</li>
 *   <li>Ageing: a {@link SpiritCaskBlock} takes young spirit (by the bottle, or straight from a still beside it) and ages
 *       it into what data map {@link #AGES_INTO} says: Aged Brandy, Aged Schnapps and Whiskey.</li>
 * </ul>
 *
 * <p>HarvestCraft 2 has no spirits; its fruit goes into Fruit Mash, and its barley, oats, rye and corn into Grain Mash.
 */
public final class Distilling {
    // --- The mash

    /** Fruit fermented in brine with a little sugar, ready to distil into Schnapps. */
    public static final DeferredItem<Item> FRUIT_MASH = ModRegistries.ITEMS.register("fruit_mash", () -> new Item(new Item.Properties()));
    /** Grain fermented in brine with a little Malt, ready to distil into Moonshine. */
    public static final DeferredItem<Item> GRAIN_MASH = ModRegistries.ITEMS.register("grain_mash", () -> new Item(new Item.Properties()));

    // --- The still and the cask

    public static final DeferredBlock<CopperStillBlock> COPPER_STILL = ModRegistries.BLOCKS.register("copper_still",
            () -> new CopperStillBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .instrument(NoteBlockInstrument.IRON_XYLOPHONE)
                    .requiresCorrectToolForDrops()
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.COPPER)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> COPPER_STILL_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(COPPER_STILL);

    public static final DeferredBlock<SpiritCaskBlock> SPIRIT_CASK = ModRegistries.BLOCKS.register("spirit_cask",
            () -> new SpiritCaskBlock(CaskWood.OAK, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BROWN)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> SPIRIT_CASK_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(SPIRIT_CASK);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CopperStillBlockEntity>> COPPER_STILL_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("copper_still",
                    () -> BlockEntityType.Builder.of(CopperStillBlockEntity::new, COPPER_STILL.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SpiritCaskBlockEntity>> SPIRIT_CASK_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("spirit_cask",
                    () -> BlockEntityType.Builder.of(SpiritCaskBlockEntity::new, CaskWoods.allCaskBlocks()).build(null));

    public static final DeferredHolder<RecipeType<?>, RecipeType<DistillingRecipe>> DISTILLING_TYPE =
            ModRegistries.RECIPE_TYPES.register("distilling", () -> RecipeType.simple(ReikosFarming.id("distilling")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<DistillingRecipe>> DISTILLING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("distilling", DistillingRecipe.Serializer::new);

    // --- The spirits: young from the still, and aged in the cask

    /** Distilled from wine: a little warmth and a few seconds of Regeneration. */
    public static final DeferredItem<DrinkItem> BRANDY = spirit("brandy", MobEffects.REGENERATION, 200, null, 0);
    /** Brandy aged in a cask: longer Regeneration, and a minute of Resistance. */
    public static final DeferredItem<DrinkItem> AGED_BRANDY = spirit("aged_brandy", MobEffects.REGENERATION, 400, MobEffects.DAMAGE_RESISTANCE, 1200);
    /** Distilled from Fruit Mash: a minute of Speed. */
    public static final DeferredItem<DrinkItem> SCHNAPPS = spirit("schnapps", MobEffects.MOVEMENT_SPEED, 1200, null, 0);
    /** Schnapps aged in a cask: two minutes of Speed and one of Jump Boost. */
    public static final DeferredItem<DrinkItem> AGED_SCHNAPPS = spirit("aged_schnapps", MobEffects.MOVEMENT_SPEED, 2400, MobEffects.JUMP, 1200);
    /** Distilled from Grain Mash: rough, with half a minute of Strength. */
    public static final DeferredItem<DrinkItem> MOONSHINE = spirit("moonshine", MobEffects.DAMAGE_BOOST, 600, null, 0);
    /** Moonshine aged in a cask: a minute and a half of Strength, and a minute of Fire Resistance to warm you. */
    public static final DeferredItem<DrinkItem> WHISKEY = spirit("whiskey", MobEffects.DAMAGE_BOOST, 1800, MobEffects.FIRE_RESISTANCE, 1200);

    /** What's in a Spirit Cask, kept on its item when it's broken. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SpiritContents>> SPIRIT_CONTENTS =
            ModRegistries.DATA_COMPONENTS.registerComponentType("spirit_contents",
                    builder -> builder.persistent(SpiritContents.CODEC).networkSynchronized(SpiritContents.STREAM_CODEC));

    /** What a young spirit ages into in a Spirit Cask: {@code {"item": "reikosfarming:whiskey"}}. */
    public record AgesInto(Item item) {
        public static final Codec<AgesInto> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(AgesInto::item)
        ).apply(instance, AgesInto::new));
    }

    /**
     * Spirits that age in a Spirit Cask, and what each ages into: data map {@code reikosfarming:ages_into}, in
     * {@code data/<namespace>/data_maps/item/ages_into.json}. The mod ages Brandy, Schnapps and Moonshine; data packs can
     * add other spirits. Only spirits in it go into a cask.
     */
    public static final DataMapType<Item, AgesInto> AGES_INTO = DataMapType.builder(ReikosFarming.id("ages_into"),
            Registries.ITEM, AgesInto.CODEC).synced(AgesInto.CODEC, false).build();

    /** The still and the cask, in the order they go in the creative tab (after the Ale Cask). */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(COPPER_STILL_ITEM, SPIRIT_CASK_ITEM);
    /** The mash and the spirits, after the ale with the other drinks. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(FRUIT_MASH, GRAIN_MASH, BRANDY, AGED_BRANDY, SCHNAPPS,
            AGED_SCHNAPPS, MOONSHINE, WHISKEY);

    // --- Tags

    /** Fruit that ferments into Fruit Mash: apples, berries, melon, grapes and HarvestCraft's {@code c:fruits} and {@code c:berries}. */
    public static final TagKey<Item> MASH_FRUITS = ItemTags.create(ReikosFarming.id("mash_fruits"));
    /** What sweetens fruit for mash in the crock: sugar, and anything in {@code c:sugar} (Maple Sugar, Molasses). */
    public static final TagKey<Item> MASH_SWEETENERS = ItemTags.create(ReikosFarming.id("mash_sweeteners"));
    /** Grain that ferments into Grain Mash: whatever sprouts for malt, and HarvestCraft's corn. */
    public static final TagKey<Item> MASH_GRAINS = ItemTags.create(ReikosFarming.id("mash_grains"));
    /** All six spirits, young and aged. */
    public static final TagKey<Item> SPIRITS = ItemTags.create(ReikosFarming.id("spirits"));
    /** What heats a Copper Still from right below it: whatever heats a Brew Kettle (a lit campfire, fire, magma or lava). */
    public static final TagKey<Block> STILL_HEAT_SOURCES = BlockTags.create(ReikosFarming.id("still_heat_sources"));

    private Distilling() {
    }

    /** What {@code spirit} ages into in a Spirit Cask, or null if it doesn't age (it isn't a young spirit). */
    @Nullable
    public static Item agesInto(Item spirit) {
        if (spirit == Items.AIR) {
            return null;
        }
        @SuppressWarnings("deprecation")
        Holder<Item> holder = spirit.builtInRegistryHolder();
        AgesInto ages = holder.getData(AGES_INTO);
        return ages == null || ages.item() == spirit ? null : ages.item();
    }

    /** Whether {@code stack} is a young spirit that goes into a Spirit Cask to age. */
    public static boolean ages(ItemStack stack) {
        return !stack.isEmpty() && agesInto(stack.getItem()) != null;
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Distilling::registerCapabilities);
        modEventBus.addListener((RegisterDataMapTypesEvent event) -> event.register(AGES_INTO));
    }

    /** Hoppers fill the still with wine or mash. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, COPPER_STILL_BLOCK_ENTITY.get(), (still, side) -> still.getItemHandler());
    }

    /**
     * A bottle of spirit: barely filling, always drinkable, leaving the glass bottle behind, with {@code effect} for
     * {@code ticks} and, if given, {@code extra} for {@code extraTicks}.
     */
    public static DeferredItem<DrinkItem> spirit(String name, Holder<MobEffect> effect, int ticks, @Nullable Holder<MobEffect> extra,
            int extraTicks) {
        return ModRegistries.ITEMS.register(name, () -> {
            FoodProperties.Builder food = new FoodProperties.Builder().nutrition(1).saturationModifier(0.2F).alwaysEdible()
                    .usingConvertsTo(Items.GLASS_BOTTLE)
                    .effect(() -> new MobEffectInstance(effect, ticks, 0), 1.0F);
            if (extra != null) {
                food.effect(() -> new MobEffectInstance(extra, extraTicks, 0), 1.0F);
            }
            return new DrinkItem(new Item.Properties().stacksTo(16).food(food.build()));
        });
    }
}
