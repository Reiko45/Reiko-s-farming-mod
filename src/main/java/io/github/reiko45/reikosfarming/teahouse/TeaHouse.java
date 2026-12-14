package io.github.reiko45.reikosfarming.teahouse;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import io.github.reiko45.reikosfarming.drinkware.DrinkwareItem;
import io.github.reiko45.reikosfarming.drinkware.DrinkwareKind;
import io.github.reiko45.reikosfarming.drinkware.FilledDrinkwareItem;
import io.github.reiko45.reikosfarming.herbs.ChamomileTeaItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The tea house: a Tea Kettle to boil water on the fire, a Teapot to steep loose tea in, Teacups to serve it, herbal blends, and
 * guests who come by for a cup in the afternoon.
 *
 * <ul>
 *   <li>A {@link TeaKettleBlock Tea Kettle} filled with water boils over a fire (a campfire, fire, magma, a stove or an oven) and
 *       whistles. Sneak and right-click it with an empty hand to lift it off; it stays hot for a while.</li>
 *   <li>A {@link TeapotBlock Teapot} takes one helping of loose tea, then the hot water from the kettle, and steeps it into four
 *       cups ({@link SteepingRecipe}). Black tea and Earl Grey left sitting too long turn to Stewed Tea. Right-click it with an
 *       empty hand for a cup of tea, or with a Teacup to pour into it.</li>
 *   <li>Teas: Tea from dried leaves, Green Tea from fresh ones, Chamomile, Mint and Herbal Tea, and four herbal blends crafted
 *       from the garden: Chai, Earl Grey, Garden Tea and Bedtime Tea. Each has its own good effect, and every hot tea warms you.</li>
 *   <li>Guests ({@link TeaGuests}): in the afternoon, a teapot of tea with an empty teacup set out beside it calls a villager
 *       over for a cup. They're the happier with whoever brewed it, the more for a blend, and now and then leave a tip.</li>
 * </ul>
 *
 * <p>With HarvestCraft 2, its Hot Tea, Green Tea, Earl Grey and Chai Tea come out of the teapot in place of this mod's, so its
 * tea recipes all take them.
 */
public final class TeaHouse {
    // --- The kettle

    public static final DeferredBlock<TeaKettleBlock> TEA_KETTLE = ModRegistries.BLOCKS.register("tea_kettle",
            () -> new TeaKettleBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(1.5F)
                    .sound(SoundType.COPPER)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<TeaKettleItem> TEA_KETTLE_ITEM = ModRegistries.ITEMS.register("tea_kettle",
            () -> new TeaKettleItem(TEA_KETTLE.get(), new Item.Properties().stacksTo(1)));

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TeaKettleBlockEntity>> TEA_KETTLE_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("tea_kettle",
                    () -> BlockEntityType.Builder.of(TeaKettleBlockEntity::new, TEA_KETTLE.get()).build(null));

    /** The water in a Tea Kettle carried off the fire, and when it last boiled (see {@link KettleWater}). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<KettleWater>> KETTLE_WATER =
            ModRegistries.DATA_COMPONENTS.registerComponentType("kettle_water",
                    builder -> builder.persistent(KettleWater.CODEC).networkSynchronized(KettleWater.STREAM_CODEC));

    // --- The teapot

    public static final DeferredBlock<TeapotBlock> TEAPOT = ModRegistries.BLOCKS.register("teapot",
            () -> new TeapotBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SNOW)
                    .strength(0.5F)
                    .sound(SoundType.DECORATED_POT)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<TeapotItem> TEAPOT_ITEM = ModRegistries.ITEMS.register("teapot",
            () -> new TeapotItem(TEAPOT.get(), new Item.Properties().stacksTo(1)));

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TeapotBlockEntity>> TEAPOT_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("teapot",
                    () -> BlockEntityType.Builder.of(TeapotBlockEntity::new, TEAPOT.get()).build(null));

    /** What's in a Teapot carried off the table (see {@link TeapotContents}). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<TeapotContents>> TEAPOT_CONTENTS =
            ModRegistries.DATA_COMPONENTS.registerComponentType("teapot_contents",
                    builder -> builder.persistent(TeapotContents.CODEC).networkSynchronized(TeapotContents.STREAM_CODEC));

    public static final DeferredHolder<RecipeType<?>, RecipeType<SteepingRecipe>> STEEPING_TYPE =
            ModRegistries.RECIPE_TYPES.register("steeping", () -> RecipeType.simple(ReikosFarming.id("steeping")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SteepingRecipe>> STEEPING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("steeping", SteepingRecipe.Serializer::new);

    // --- Teacups

    /** A porcelain teacup on its saucer, for tea, coffee and cocoa. */
    public static final DeferredItem<DrinkwareItem> TEACUP = ModRegistries.ITEMS.register("teacup",
            () -> new DrinkwareItem(DrinkwareKind.TEACUP, new Item.Properties()));
    /** A Teacup with a tea in it ("Cup of Chai"). */
    public static final DeferredItem<FilledDrinkwareItem> FILLED_TEACUP = ModRegistries.ITEMS.register("filled_teacup",
            () -> new FilledDrinkwareItem(DrinkwareKind.TEACUP, new Item.Properties().stacksTo(16)));

    // --- Herbal blends, loose, for the teapot

    /** Dried tea leaves with cinnamon and peppercorns. */
    public static final DeferredItem<Item> CHAI_BLEND = ModRegistries.ITEMS.registerSimpleItem("chai_blend");
    /** Dried tea leaves with citrus peel. */
    public static final DeferredItem<Item> EARL_GREY_BLEND = ModRegistries.ITEMS.registerSimpleItem("earl_grey_blend");
    /** Mint, thyme and rosemary from the kitchen garden. */
    public static final DeferredItem<Item> GARDEN_BLEND = ModRegistries.ITEMS.registerSimpleItem("garden_blend");
    /** Dried chamomile with a little mint, for the end of the day. */
    public static final DeferredItem<Item> BEDTIME_BLEND = ModRegistries.ITEMS.registerSimpleItem("bedtime_blend");

    // --- The teas

    /** Fresh leaves steeped light and grassy: Haste, and a few seconds of Regeneration. */
    public static final DeferredItem<TeaItem> GREEN_TEA = tea("green_tea", TeaItem.Perk.NONE, 2, 0.4F,
            () -> new MobEffectInstance(MobEffects.REGENERATION, 100, 0));
    /** Black tea and citrus peel: Haste, and a minute of Night Vision. */
    public static final DeferredItem<TeaItem> EARL_GREY = tea("earl_grey", TeaItem.Perk.NONE, 2, 0.4F,
            () -> new MobEffectInstance(MobEffects.NIGHT_VISION, 1200, 0));
    /** Spiced black tea: Haste, a minute of Absorption, and it warms you through. */
    public static final DeferredItem<TeaItem> CHAI = tea("chai", TeaItem.Perk.NONE, 3, 0.6F,
            () -> new MobEffectInstance(MobEffects.ABSORPTION, 1200, 0));
    /** Mint, thyme and rosemary: a minute of Resistance and a little Regeneration. */
    public static final DeferredItem<TeaItem> GARDEN_TEA = tea("garden_tea", TeaItem.Perk.NONE, 2, 0.4F,
            () -> new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 1200, 0));
    /** Chamomile and mint: soothes away harmful effects, and leaves you as rested as a night's sleep. */
    public static final DeferredItem<TeaItem> BEDTIME_TEA = tea("bedtime_tea", TeaItem.Perk.REST, 2, 0.4F,
            () -> new MobEffectInstance(MobEffects.REGENERATION, 100, 0));
    /** Tea left too long in the pot: dark and bitter, less filling, but it still perks you up. */
    public static final DeferredItem<TeaItem> STEWED_TEA = ModRegistries.ITEMS.register("stewed_tea",
            () -> new TeaItem(TeaItem.Perk.NONE, new Item.Properties().food(new FoodProperties.Builder().nutrition(1).saturationModifier(0.1F)
                    .alwaysEdible().build())));

    /** The blends, in the creative tab. */
    public static final List<DeferredItem<Item>> BLENDS = List.of(CHAI_BLEND, EARL_GREY_BLEND, GARDEN_BLEND, BEDTIME_BLEND);
    /** The teas, in the creative tab. */
    public static final List<DeferredItem<TeaItem>> TEAS = List.of(GREEN_TEA, EARL_GREY, CHAI, GARDEN_TEA, BEDTIME_TEA, STEWED_TEA);

    // --- Tags

    /** What a Teacup takes: every tea ({@code reikosfarming:tea_drinks} and the herbal ones), coffee and hot cocoa. */
    public static final TagKey<Item> TEACUP_DRINKS = ItemTags.create(ReikosFarming.id("teacup_drinks"));
    /** Teas brewed from a herbal blend, which please a guest the more: Chai, Earl Grey, Garden and Bedtime Tea (HarvestCraft's too). */
    public static final TagKey<Item> BLENDED_TEAS = ItemTags.create(ReikosFarming.id("blended_teas"));
    /** What boils a Tea Kettle set on top of it, when it's lit: anything a Toaster Rack toasts over. */
    public static final TagKey<Block> KETTLE_HEAT_SOURCES = BlockTags.create(ReikosFarming.id("kettle_heat_sources"));

    /** The kettle and the teapot. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(TEA_KETTLE_ITEM, TEAPOT_ITEM);
    /** The teacups. */
    public static final List<DeferredItem<? extends Item>> CUPS = List.of(TEACUP, FILLED_TEACUP);

    private TeaHouse() {
    }

    private static DeferredItem<TeaItem> tea(String name, TeaItem.Perk perk, int nutrition, float saturation,
            java.util.function.Supplier<MobEffectInstance> effect) {
        return ModRegistries.ITEMS.register(name, () -> new TeaItem(perk, new Item.Properties()
                .food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).alwaysEdible()
                        .effect(effect, 1.0F).build())));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(TeaHouse::onFinishUsing);
    }

    /** Everything of the tea house, in the order it goes in the creative tab: the kettle and pot, the cups, the blends and the teas. */
    public static List<DeferredItem<? extends Item>> tabItems() {
        List<DeferredItem<? extends Item>> items = new java.util.ArrayList<>(BLOCK_ITEMS);
        items.addAll(CUPS);
        items.addAll(BLENDS);
        items.addAll(TEAS);
        return items;
    }

    /**
     * After a teacup is drunk: what's special about the tea in it works from the cup too, as it does from the tea itself (Bedtime
     * Tea's rest, Chamomile Tea's soothing). Effects of the tea's food come with the cup already.
     */
    private static void onFinishUsing(LivingEntityUseItemEvent.Finish event) {
        LivingEntity drinker = event.getEntity();
        Item poured = Drinkware.poured(event.getItem());
        if (poured == null || drinker.level().isClientSide()) {
            return;
        }
        if (poured instanceof TeaItem tea) {
            tea.perk().apply(drinker);
        } else if (poured instanceof ChamomileTeaItem) {
            ChamomileTeaItem.soothe(drinker);
        }
    }
}
