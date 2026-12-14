package io.github.reiko45.reikosfarming.pepper;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * Hot peppers and hot sauce.
 *
 * <ul>
 *   <li>Four {@link PepperKind peppers}, from Mild to Extra Hot: jalapeños, chili peppers, habaneros and ghost peppers. Each
 *       grows from its own seeds on farmland. The first three turn up now and then in the grass of warm biomes
 *       ({@link WildPepperModifier}) and wandering traders sell their seeds; ghost peppers are only ever crossbred, from a
 *       habanero and a chili pepper on Crop Sticks. HarvestCraft 2 Crops' chili pepper takes the place of this mod's, through
 *       {@code c:crops/chilipepper}.</li>
 *   <li>Eight peppers ferment in brine in the Fermentation Crock into a pepper mash, and two mash and a vinegar bottle into two
 *       hot sauces, one for each pepper (with Food Extended its own Hot Sauce is the chili pepper's), and a Sweet Chili Sauce
 *       with honey.</li>
 *   <li>A hot sauce crafted with up to a stack of one food {@link SpicingRecipe spices it up}: more saturation, and Warmth,
 *       Speed, Haste and even Fire Resistance by how hot the sauce is ({@link Heat}).</li>
 * </ul>
 */
public final class HotPeppers {
    /** Emeralds a wandering trader asks for four pepper seeds. */
    public static final int TRADER_PRICE = 2;

    /** One pepper: its plant, seeds, pepper, the mash it ferments into and the sauce that's bottled from that. */
    public record Pepper(PepperKind kind, DeferredBlock<PepperCropBlock> crop, DeferredItem<ItemNameBlockItem> seeds, DeferredItem<Item> pepper,
            DeferredItem<Item> mash, DeferredItem<HotSauceItem> sauce) {
        public Heat heat() {
            return kind.heat();
        }
    }

    public static final Pepper JALAPENO = pepper(PepperKind.JALAPENO);
    public static final Pepper CHILI_PEPPER = pepper(PepperKind.CHILI_PEPPER);
    public static final Pepper HABANERO = pepper(PepperKind.HABANERO);
    public static final Pepper GHOST_PEPPER = pepper(PepperKind.GHOST_PEPPER);
    /** The peppers, mildest first. */
    public static final List<Pepper> PEPPERS = List.of(JALAPENO, CHILI_PEPPER, HABANERO, GHOST_PEPPER);

    /** Chili mash bottled with honey and vinegar: sticky and sweet, and Mild. */
    public static final DeferredItem<HotSauceItem> SWEET_CHILI_SAUCE = sauce("sweet_chili_sauce");

    /** How hot a food was spiced: put on a food by {@link SpicingRecipe}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Heat>> SPICED =
            ModRegistries.DATA_COMPONENTS.registerComponentType("spiced",
                    builder -> builder.persistent(Heat.CODEC).networkSynchronized(Heat.STREAM_CODEC));

    /**
     * How hot a pepper or a sauce is: data map {@code reikosfarming:heat}, in {@code data/<namespace>/data_maps/item/heat.json},
     * for example {@code {"heat": "hot"}}. The mod gives its peppers, mashes and sauces their heat, and HarvestCraft's chili
     * pepper and hot sauce Medium. A hot sauce with no heat here counts as Medium.
     */
    public static final DataMapType<Item, Heat> HEAT = DataMapType.builder(ReikosFarming.id("heat"), Registries.ITEM, Heat.MAP_CODEC)
            .synced(Heat.MAP_CODEC, false).build();

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SpicingRecipe>> SPICING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("spicing", () -> new SimpleCraftingRecipeSerializer<>(SpicingRecipe::new));

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<WildPepperModifier>> WILD_PEPPER_MODIFIER =
            ModRegistries.LOOT_MODIFIERS.register("wild_peppers", () -> WildPepperModifier.CODEC);

    // --- Tags

    /** Every hot pepper: each kind's {@code c:crops} tag. They season kimchi. */
    public static final TagKey<Item> HOT_PEPPERS = ItemTags.create(ReikosFarming.id("hot_peppers"));
    /** What spices food up in a crafting grid: this mod's sauces and every {@code c:condiments/hotsauce}. */
    public static final TagKey<Item> HOT_SAUCES = ItemTags.create(ReikosFarming.id("hot_sauces"));
    /** HarvestCraft's tag for hot sauce, which its Hot Wings ask for. This mod's sauces join it. */
    public static final TagKey<Item> CONDIMENTS_HOTSAUCE = common("condiments/hotsauce");
    /** HarvestCraft's tag for every condiment. */
    public static final TagKey<Item> CONDIMENTS = common("condiments");
    /** HarvestCraft's tag for every pepper, hot or sweet. */
    public static final TagKey<Item> PEPPERS_TAG = common("peppers");
    /** Chili pepper plants, this mod's and HarvestCraft's: one parent of the ghost pepper. */
    public static final TagKey<Block> CHILI_PEPPER_CROPS = BlockTags.create(ReikosFarming.id("chili_pepper_crops"));

    /** The seeds and peppers, at the end of the creative tab with the other crops. */
    public static final List<DeferredItem<? extends Item>> CROPS;
    /** The mashes and sauces, at the end with the other food. */
    public static final List<DeferredItem<? extends Item>> GOODS;

    static {
        List<DeferredItem<? extends Item>> crops = new ArrayList<>();
        List<DeferredItem<? extends Item>> goods = new ArrayList<>();
        for (Pepper pepper : PEPPERS) {
            crops.add(pepper.seeds());
            crops.add(pepper.pepper());
            goods.add(pepper.mash());
        }
        for (Pepper pepper : PEPPERS) {
            goods.add(pepper.sauce());
        }
        goods.add(SWEET_CHILI_SAUCE);
        CROPS = List.copyOf(crops);
        GOODS = List.copyOf(goods);
    }

    private HotPeppers() {
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    private static Pepper pepper(PepperKind kind) {
        String name = kind.getSerializedName();
        DeferredItem<ItemNameBlockItem>[] seeds = new DeferredItem[1];
        DeferredBlock<PepperCropBlock> crop = ModRegistries.BLOCKS.register(name + "_crop",
                () -> new PepperCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT), kind, () -> seeds[0].get()));
        seeds[0] = ModRegistries.ITEMS.register(name + "_seeds", () -> new ItemNameBlockItem(crop.get(), new Item.Properties()));
        DeferredItem<Item> pepper = ModRegistries.ITEMS.register(name,
                () -> new Item(new Item.Properties().food(rawFood(kind.heat()))));
        DeferredItem<Item> mash = ModRegistries.ITEMS.register(name + "_mash", () -> new Item(new Item.Properties()));
        DeferredItem<HotSauceItem> sauce = sauce(name + "_sauce");
        return new Pepper(kind, crop, seeds[0], pepper, mash, sauce);
    }

    private static DeferredItem<HotSauceItem> sauce(String name) {
        return ModRegistries.ITEMS.register(name, () -> new HotSauceItem(new Item.Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE)));
    }

    /** A raw pepper: a crunchy bite, and its heat ({@link Heat#rawEffects}). A ghost pepper can be eaten on a dare even when full. */
    private static FoodProperties rawFood(Heat heat) {
        FoodProperties.Builder food = new FoodProperties.Builder().nutrition(heat == Heat.MILD ? 2 : 1).saturationModifier(0.3F).fast();
        if (heat == Heat.EXTRA_HOT) {
            food.alwaysEdible();
        }
        for (int i = 0; i < heat.rawEffects().size(); i++) {
            int index = i;
            Supplier<MobEffectInstance> effect = () -> heat.rawEffects().get(index);
            food.effect(effect, 1.0F);
        }
        return food.build();
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((RegisterDataMapTypesEvent event) -> event.register(HEAT));
        NeoForge.EVENT_BUS.addListener(HotPeppers::onWandererTrades);
        NeoForge.EVENT_BUS.addListener(HotPeppers::onFinishEating);
    }

    /** The crop blocks, mildest first. */
    public static List<PepperCropBlock> cropBlocks() {
        return PEPPERS.stream().map(pepper -> (PepperCropBlock) pepper.crop().get()).toList();
    }

    /** The pepper of {@code kind}. */
    public static Pepper of(PepperKind kind) {
        return PEPPERS.get(kind.ordinal());
    }

    // --- HarvestCraft

    /** Whether HarvestCraft 2 Crops' own chili pepper takes the place of this mod's. */
    public static boolean harvestCraftReplacesChili() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS) && Config.HARVESTCRAFT_INTEGRATION.get();
    }

    /** The seeds wild grass and wandering traders give for {@code kind}: HarvestCraft's chili seeds when its chili replaces this mod's. */
    public static Item wildSeeds(PepperKind kind) {
        if (kind == PepperKind.CHILI_PEPPER && harvestCraftReplacesChili()) {
            Item seed = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "chilipepperseeditem"));
            if (seed != Items.AIR) {
                return seed;
            }
        }
        return of(kind).seeds().get();
    }

    /** The peppers that grow wild in {@code biome}'s grass. */
    public static List<PepperKind> wildIn(net.minecraft.core.Holder<Biome> biome) {
        List<PepperKind> kinds = new ArrayList<>();
        for (PepperKind kind : PepperKind.values()) {
            TagKey<Biome> tag = kind.wildBiomes();
            if (tag != null && biome.is(tag)) {
                kinds.add(kind);
            }
        }
        return kinds;
    }

    // --- Heat

    /** How hot {@code stack} is: a spiced food's spice, otherwise its {@code reikosfarming:heat}, or null if it isn't hot at all. */
    @Nullable
    public static Heat heatOf(ItemStack stack) {
        Heat spiced = stack.get(SPICED.get());
        if (spiced != null) {
            return spiced;
        }
        return stack.isEmpty() ? null : stack.getItemHolder().getData(HEAT);
    }

    /** How hot a sauce spices food: its {@code reikosfarming:heat}, or Medium for another mod's hot sauce with none. */
    public static Heat sauceHeat(ItemStack sauce) {
        Heat heat = sauce.getItemHolder().getData(HEAT);
        return heat != null ? heat : Heat.MEDIUM;
    }

    // --- Events

    /** Wandering traders sell four seeds of a pepper found wild: jalapeños, chili peppers or habaneros. */
    private static void onWandererTrades(WandererTradesEvent event) {
        event.getGenericTrades().add((trader, random) -> {
            List<PepperKind> wild = List.of(PepperKind.JALAPENO, PepperKind.CHILI_PEPPER, PepperKind.HABANERO);
            PepperKind kind = wild.get(random.nextInt(wild.size()));
            return new MerchantOffer(new ItemCost(Items.EMERALD, TRADER_PRICE), new ItemStack(wildSeeds(kind), 4), 8, 1, 0.05F);
        });
    }

    /** Eating something Hot puffs smoke out of your mouth; Extra Hot, a little burst of flame. Only for show: it burns nothing. */
    private static void onFinishEating(LivingEntityUseItemEvent.Finish event) {
        LivingEntity entity = event.getEntity();
        ItemStack eaten = event.getItem();
        if (!(entity.level() instanceof ServerLevel level) || !eaten.has(net.minecraft.core.component.DataComponents.FOOD)) {
            return;
        }
        Heat heat = heatOf(eaten);
        if (heat != null && heat.smokes()) {
            breathe(level, entity, heat);
        }
    }

    /** Smoke, or flame for Extra Hot, from {@code entity}'s mouth, the way it's facing. */
    public static void breathe(ServerLevel level, LivingEntity entity, Heat heat) {
        Vec3 look = entity.getLookAngle();
        Vec3 mouth = entity.getEyePosition().add(look.scale(0.4)).subtract(0, 0.15, 0);
        RandomSource random = level.getRandom();
        boolean fire = heat == Heat.EXTRA_HOT;
        for (int i = 0; i < (fire ? 12 : 6); i++) {
            double speed = 0.08 + random.nextDouble() * 0.12;
            level.sendParticles(fire ? ParticleTypes.FLAME : ParticleTypes.SMOKE, mouth.x, mouth.y, mouth.z, 0,
                    look.x + random.nextGaussian() * 0.15, look.y + random.nextGaussian() * 0.1, look.z + random.nextGaussian() * 0.15,
                    speed);
        }
        level.playSound(null, BlockPos.containing(mouth), fire ? SoundEvents.FIRECHARGE_USE : SoundEvents.FIRE_EXTINGUISH,
                SoundSource.PLAYERS, fire ? 0.4F : 0.3F, 1.4F + random.nextFloat() * 0.2F);
    }
}
