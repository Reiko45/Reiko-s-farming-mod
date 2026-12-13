package io.github.reiko45.reikosfarming.drinks;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * What every alcoholic drink shares, whichever part of the farm made it: its quality, how strong it is, and what too much of it
 * does.
 *
 * <ul>
 *   <li>Quality ({@link DrinkQuality}): silver and gold drinks from silver and gold ingredients, or from bottles laid down in a
 *       {@link BottleRackBlock Bottle Rack} to age. Their effects last longer, and gold ones are stronger.</li>
 *   <li>Strength ({@link #ALCOHOL}): how many units of alcohol a drink is. They add up as you drink and wear off over time;
 *       past six you're {@link Tipsiness tipsy}, and your view and your steps start to wobble.</li>
 *   <li>The morning after ({@link Hangovers}): ten units or more at once and you're Hungover once it wears off, or when you
 *       wake up after sleeping it off, until coffee or a hearty meal puts you right.</li>
 * </ul>
 *
 * <p>It goes by tags, so new drinks join in by being in them: wine, ale, mead, spirits, liqueurs and cocktails, and the
 * cider, beer and sake tags of the other drinks.
 */
public final class Drinks {
    public static final DeferredRegister<MobEffect> MOB_EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, ReikosFarming.MOD_ID);

    /** Too much to drink: the view sways and your steps wander, more at each level, with Nausea at the third. */
    public static final DeferredHolder<MobEffect, TipsyEffect> TIPSY = MOB_EFFECTS.register("tipsy", TipsyEffect::new);
    /** The morning after too much: slower to walk, work and swing until coffee or a hearty meal cures it. */
    public static final DeferredHolder<MobEffect, HangoverEffect> HANGOVER = MOB_EFFECTS.register("hangover", HangoverEffect::new);

    /** How many units of alcohol a player has had that haven't worn off yet. Saved on the player; gone when they die. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Float>> TIPSINESS =
            ModRegistries.ATTACHMENT_TYPES.register("tipsiness",
                    () -> AttachmentType.builder(() -> 0.0F).serialize(Codec.FLOAT, units -> units > 0.0F).build());
    /** The most units of alcohol a player has had at once since they were last sober, for {@link Hangovers}. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Float>> HANGOVER_PEAK =
            ModRegistries.ATTACHMENT_TYPES.register("hangover_peak",
                    () -> AttachmentType.builder(() -> 0.0F).serialize(Codec.FLOAT, units -> units > 0.0F).build());

    /** How strong a drink is: {@code {"units": 3}}. A negative number sobers you up (coffee, milk). */
    public record Alcohol(int units) {
        public static final Codec<Alcohol> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.intRange(-64, 64).fieldOf("units").forGetter(Alcohol::units)
        ).apply(instance, Alcohol::new));
    }

    /**
     * How many units of alcohol each drink is: data map {@code reikosfarming:alcohol}, in
     * {@code data/<namespace>/data_maps/item/alcohol.json}. Ale is 1, wine and mead 2, liqueurs 2, spirits and cocktails 3.
     * Coffee (-4), tea (-2) and milk (-24) sober you up. An alcoholic drink without an entry
     * ({@code reikosfarming:alcoholic_drinks}) counts as 2.
     */
    public static final DataMapType<Item, Alcohol> ALCOHOL = DataMapType.builder(ReikosFarming.id("alcohol"),
            Registries.ITEM, Alcohol.CODEC).synced(Alcohol.CODEC, false).build();

    // --- The Bottle Rack

    public static final DeferredBlock<BottleRackBlock> BOTTLE_RACK = ModRegistries.BLOCKS.register("bottle_rack",
            () -> new BottleRackBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PODZOL)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> BOTTLE_RACK_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(BOTTLE_RACK);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BottleRackBlockEntity>> BOTTLE_RACK_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("bottle_rack",
                    () -> BlockEntityType.Builder.of(BottleRackBlockEntity::new, BOTTLE_RACK.get()).build(null));

    /** The rack, in the creative tab after the Spirit Cask. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(BOTTLE_RACK_ITEM);

    // --- Tags

    /**
     * Every alcoholic drink: wine, ale, mead, spirits, liqueurs and cocktails, and the {@code reikosfarming:ciders},
     * {@code reikosfarming:beers} and {@code reikosfarming:sakes} tags if there are any.
     */
    public static final TagKey<Item> ALCOHOLIC_DRINKS = ItemTags.create(ReikosFarming.id("alcoholic_drinks"));
    /**
     * What a Bottle Rack ages: every alcoholic drink but cocktails, which are mixed to drink straight away. Wine, ale, mead,
     * spirits, liqueurs, and cider, beer and sake.
     */
    public static final TagKey<Item> RACK_DRINKS = ItemTags.create(ReikosFarming.id("rack_drinks"));
    /** Cider and perry (the wine thread's tag); in {@link #ALCOHOLIC_DRINKS} and {@link #RACK_DRINKS} when it exists. */
    public static final TagKey<Item> CIDERS = ItemTags.create(ReikosFarming.id("ciders"));
    /** Every beer style; in {@link #ALCOHOLIC_DRINKS} and {@link #RACK_DRINKS} when it exists. */
    public static final TagKey<Item> BEERS = ItemTags.create(ReikosFarming.id("beers"));
    /** Rice wine and sake; in {@link #ALCOHOLIC_DRINKS} and {@link #RACK_DRINKS} when it exists. */
    public static final TagKey<Item> SAKES = ItemTags.create(ReikosFarming.id("sakes"));
    /** What cures a hangover whatever it fills: coffee. Hearty meals cure it too ({@code heartyMealNutrition}). */
    public static final TagKey<Item> HANGOVER_CURES = ItemTags.create(ReikosFarming.id("hangover_cures"));

    private Drinks() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        MOB_EFFECTS.register(modEventBus);
        modEventBus.addListener(Drinks::registerCapabilities);
        modEventBus.addListener((RegisterDataMapTypesEvent event) -> event.register(ALCOHOL));
        NeoForge.EVENT_BUS.addListener(DrinkQuality::onFinishUsing);
        NeoForge.EVENT_BUS.addListener(Tipsiness::onFinishUsing);
        NeoForge.EVENT_BUS.addListener(Tipsiness::onPlayerTick);
        // After Tipsiness has counted what was drunk.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, Hangovers::onFinishUsing);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, Hangovers::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(Hangovers::onWakeUp);
    }

    /** Hoppers lay bottles down in a Bottle Rack and take out the gold ones. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BOTTLE_RACK_BLOCK_ENTITY.get(), (rack, side) -> rack.getItemHandler());
    }
}
