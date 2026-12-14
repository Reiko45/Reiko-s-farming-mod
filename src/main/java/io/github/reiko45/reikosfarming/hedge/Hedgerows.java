package io.github.reiko45.reikosfarming.hedge;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cooking.DrinkItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.BasicItemListing;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Hedgerows: hawthorn, blackthorn and elder hedges, planted as whips that grow into living fences.
 *
 * <ul>
 *   <li>Whips are planted on grass, dirt or farmland and grow into {@link HedgeBlock hedges} that join like a fence and pen animals
 *       in. Wild hedges grow in plains, meadows and forests; breaking one or cutting it with shears gives a whip, and wandering
 *       traders sell them.</li>
 *   <li>Every year they blossom and fruit: Haws, Sloes and Elderberries, and an elder's Elderflowers if you pick them in flower.
 *       Sloes steep in gin into Sloe Gin in an Infusion Jar; Elderflowers make Elderflower Cordial; all three berries go where
 *       berries go (jams, mash, berry liqueur, kombucha).</li>
 *   <li>Bees feed on hedges, and birds nesting in them keep the bugs off crops nearby ({@link HedgeBirds}).</li>
 * </ul>
 */
public final class Hedgerows {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredRegister<net.minecraft.world.level.levelgen.feature.Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, ReikosFarming.MOD_ID);

    /** A wild hedgerow: a run of grown hedges in fruit (see {@link HedgerowFeature}). */
    public static final DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>, HedgerowFeature> HEDGEROW_FEATURE =
            FEATURES.register("hedgerow", HedgerowFeature::new);

    private static final Map<HedgeKind, DeferredBlock<HedgeBlock>> HEDGES = new EnumMap<>(HedgeKind.class);
    private static final Map<HedgeKind, DeferredBlock<HedgeWhipBlock>> WHIPS = new EnumMap<>(HedgeKind.class);
    private static final Map<HedgeKind, DeferredItem<BlockItem>> HEDGE_ITEMS = new EnumMap<>(HedgeKind.class);
    private static final Map<HedgeKind, DeferredItem<BlockItem>> WHIP_ITEMS = new EnumMap<>(HedgeKind.class);

    static {
        for (HedgeKind kind : HedgeKind.values()) {
            DeferredBlock<HedgeBlock> hedge = ModRegistries.BLOCKS.register(kind.getSerializedName() + "_hedge",
                    () -> new HedgeBlock(kind, BlockBehaviour.Properties.of()
                            .mapColor(MapColor.PLANT)
                            .strength(1.0F)
                            .sound(SoundType.AZALEA_LEAVES)
                            .noOcclusion()
                            .isSuffocating((state, level, pos) -> false)
                            .isViewBlocking((state, level, pos) -> false)
                            .ignitedByLava()
                            .pushReaction(PushReaction.DESTROY)
                            .randomTicks()));
            DeferredBlock<HedgeWhipBlock> whip = ModRegistries.BLOCKS.register(kind.getSerializedName() + "_whip",
                    () -> new HedgeWhipBlock(kind, BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING)));
            HEDGES.put(kind, hedge);
            WHIPS.put(kind, whip);
            HEDGE_ITEMS.put(kind, ModRegistries.ITEMS.registerSimpleBlockItem(hedge));
            WHIP_ITEMS.put(kind, ModRegistries.ITEMS.registerSimpleBlockItem(whip));
        }
    }

    // --- What hedges give

    /** Hawthorn's dark red berries: mealy and sweetish, eaten raw or put up as jam. */
    public static final DeferredItem<Item> HAWS = ModRegistries.ITEMS.registerSimpleItem("haws",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.1F).build()));
    /** Blackthorn's dusky blue fruit: too sour to enjoy raw, made for steeping in gin. */
    public static final DeferredItem<Item> SLOES = ModRegistries.ITEMS.registerSimpleItem("sloes",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(1).saturationModifier(0.1F).build()));
    /** Elder's clusters of tiny black-purple berries. */
    public static final DeferredItem<Item> ELDERBERRIES = ModRegistries.ITEMS.registerSimpleItem("elderberries",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.2F).build()));
    /** An elder's creamy flowerheads, picked in blossom. */
    public static final DeferredItem<Item> ELDERFLOWERS = ModRegistries.ITEMS.registerSimpleItem("elderflowers");
    /** Elderflowers steeped with sugar and water: a cool, fragrant summer drink. A little Speed and Regeneration. */
    public static final DeferredItem<DrinkItem> ELDERFLOWER_CORDIAL = ModRegistries.ITEMS.register("elderflower_cordial",
            () -> new DrinkItem(new Item.Properties().stacksTo(16).food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F)
                    .alwaysEdible()
                    .usingConvertsTo(Items.GLASS_BOTTLE)
                    .effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1200, 0), 1.0F)
                    .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 100, 0), 1.0F)
                    .build())));
    /** Gin steeped with sloes and sugar into a deep ruby liqueur: a minute of Strength and half a minute of Resistance. */
    public static final DeferredItem<DrinkItem> SLOE_GIN = ModRegistries.ITEMS.register("sloe_gin",
            () -> new DrinkItem(new Item.Properties().stacksTo(16).food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F)
                    .alwaysEdible()
                    .usingConvertsTo(Items.GLASS_BOTTLE)
                    .effect(() -> new MobEffectInstance(MobEffects.DAMAGE_BOOST, 1200, 0), 1.0F)
                    .effect(() -> new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 0), 1.0F)
                    .build())));

    // --- Birds, bees and thorns

    /** Every grown hedge, so crops can find the hedgerows near them. */
    public static final DeferredHolder<PoiType, PoiType> HEDGE_POI = ModRegistries.POI_TYPES.register("hedgerow", () -> {
        ImmutableSet.Builder<BlockState> states = ImmutableSet.builder();
        HEDGES.values().forEach(hedge -> states.addAll(hedge.get().getStateDefinition().getPossibleStates()));
        return new PoiType(states.build(), 0, 1);
    });

    /** A bird singing in a hedgerow. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BIRDSONG = SOUND_EVENTS.register("block.hedge.birdsong",
            () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id("block.hedge.birdsong")));

    /** Scratched by a thorny hedge. In {@code reikosfarming:thorny}, which Farm Overalls keep out. */
    public static final ResourceKey<DamageType> HEDGE_THORNS = ResourceKey.create(Registries.DAMAGE_TYPE, ReikosFarming.id("hedge_thorns"));

    // --- Tags

    /** Every grown hedge. */
    public static final TagKey<Block> HEDGES_TAG = BlockTags.create(ReikosFarming.id("hedges"));
    /** Every hedge whip. */
    public static final TagKey<Item> HEDGE_WHIPS = ItemTags.create(ReikosFarming.id("hedge_whips"));
    /** What flavours Sloe Gin: sloes. */
    public static final TagKey<Item> SLOE_GIN_FLAVORS = ItemTags.create(ReikosFarming.id("liqueur_flavors/sloe"));
    /** Where wild hawthorn and blackthorn hedges grow: plains, meadows and forests. */
    public static final TagKey<Biome> HAS_WILD_THORN_HEDGES = TagKey.create(Registries.BIOME, ReikosFarming.id("has_wild_thorn_hedges"));
    /** Where wild elder grows: forests, birch and flower forests, and along rivers. */
    public static final TagKey<Biome> HAS_WILD_ELDER = TagKey.create(Registries.BIOME, ReikosFarming.id("has_wild_elder"));

    /** What a wandering trader asks for a whip, in emeralds. */
    public static final int WHIP_PRICE = 2;

    private Hedgerows() {
    }

    public static DeferredBlock<HedgeBlock> hedge(HedgeKind kind) {
        return HEDGES.get(kind);
    }

    public static DeferredBlock<HedgeWhipBlock> whip(HedgeKind kind) {
        return WHIPS.get(kind);
    }

    public static DeferredItem<BlockItem> hedgeItem(HedgeKind kind) {
        return HEDGE_ITEMS.get(kind);
    }

    public static DeferredItem<BlockItem> whipItem(HedgeKind kind) {
        return WHIP_ITEMS.get(kind);
    }

    /** The grown hedges, in order. */
    public static List<HedgeBlock> hedges() {
        return HEDGES.values().stream().map(DeferredBlock::get).toList();
    }

    /** The whips, in order. */
    public static List<HedgeWhipBlock> whips() {
        return WHIPS.values().stream().map(DeferredBlock::get).toList();
    }

    /** The whips and the grown hedges, in the creative tab after the Juniper Cutting. */
    public static List<DeferredItem<? extends Item>> blockItems() {
        List<DeferredItem<? extends Item>> items = new ArrayList<>();
        for (HedgeKind kind : HedgeKind.values()) {
            items.add(WHIP_ITEMS.get(kind));
            items.add(HEDGE_ITEMS.get(kind));
        }
        return items;
    }

    /** What hedges give, and what's made from it. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(HAWS, SLOES, ELDERBERRIES, ELDERFLOWERS, ELDERFLOWER_CORDIAL,
            SLOE_GIN);

    /** A thorny hedge's scratch. */
    public static DamageSource thorns(Level level) {
        return level.damageSources().source(HEDGE_THORNS);
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        FEATURES.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(Hedgerows::onWandererTrades);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.EntityTickEvent.Post event) -> {
            if (event.getEntity() instanceof net.minecraft.world.entity.Mob mob && !mob.level().isClientSide()) {
                HedgeBlock.scratch(mob);
            }
        });
    }

    /** Wandering traders sell whips of all three hedges. */
    private static void onWandererTrades(WandererTradesEvent event) {
        for (HedgeKind kind : HedgeKind.values()) {
            event.getGenericTrades().add(new BasicItemListing(WHIP_PRICE, new ItemStack(WHIP_ITEMS.get(kind).get(), 2), 8, 1));
        }
    }
}
