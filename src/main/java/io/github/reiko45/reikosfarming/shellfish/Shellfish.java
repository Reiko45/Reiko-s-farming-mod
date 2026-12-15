package io.github.reiko45.reikosfarming.shellfish;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Shellfish farming: oysters and mussels grown on rafts out at sea.
 *
 * <ul>
 *   <li>A {@link ShellfishRaftBlock Shellfish Raft} floats where it's set on the water. Seed it with an oyster or a mussel and
 *       its lines, hanging down into the water, grow a crop of them. It needs salt water ({@code reikosfarming:salt_water}:
 *       seas, beaches, mangroves and stony shores) and some depth under it (two blocks, {@code shellfishRaftDepth}).
 *       Oysters grow faster in warm seas and slowly in cold ones; mussels the other way round. Too many rafts close together
 *       share out the food in the water and grow slower. A ripe raft gives a few shellfish to an empty hand, and keeps the
 *       rest on its lines to grow again.</li>
 *   <li>The first oysters and mussels come from the sea floor (sand, gravel and clay dug from under salt water now and then
 *       turn some up: oysters in warm seas and mangroves, mussels elsewhere) and from Fish Traps set in the sea (mussels in
 *       ordinary seas, oysters in warm ones).</li>
 *   <li>A {@link ShuckingKnifeItem Shucking Knife} opens oysters: a Shucked Oyster to eat raw, an Oyster Shell, and now and
 *       then a Pearl. Shucked oysters smoke in the Smokehouse, fry in the Fryer and make an Oyster Stew; shells grind into
 *       Garden Lime. Mussels cook in their shells, and go with fries as Moules Frites.</li>
 * </ul>
 */
public final class Shellfish {
    // --- The raft

    public static final DeferredBlock<ShellfishRaftBlock> SHELLFISH_RAFT = ModRegistries.BLOCKS.register("shellfish_raft",
            () -> new ShellfishRaftBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(1.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()
                    .pushReaction(PushReaction.DESTROY)
                    .randomTicks()));
    public static final DeferredItem<ShellfishRaftItem> SHELLFISH_RAFT_ITEM = ModRegistries.ITEMS.register("shellfish_raft",
            () -> new ShellfishRaftItem(SHELLFISH_RAFT.get(), new Item.Properties()));

    // --- Shellfish

    /** A live oyster in its rough shell: shuck it to eat, or hang it on a raft to grow more. */
    public static final DeferredItem<Item> OYSTER = ModRegistries.ITEMS.register("oyster", () -> new Item(new Item.Properties()));
    /** A live blue mussel: cook it in its shell, or hang it on a raft to grow more. */
    public static final DeferredItem<Item> MUSSEL = ModRegistries.ITEMS.register("mussel", () -> new Item(new Item.Properties()));
    /** An oyster opened on the half shell, eaten raw, quick and briny. */
    public static final DeferredItem<Item> SHUCKED_OYSTER = ModRegistries.ITEMS.register("shucked_oyster",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.4F).fast().build())));
    /** The rough, chalky shell an oyster is shucked from: it grinds into Garden Lime. */
    public static final DeferredItem<Item> OYSTER_SHELL = ModRegistries.ITEMS.register("oyster_shell", () -> new Item(new Item.Properties()));
    /** Now and then an oyster has a pearl in it. Worth a good deal at the market. */
    public static final DeferredItem<Item> PEARL = ModRegistries.ITEMS.register("pearl", () -> new Item(new Item.Properties()));
    /** The knife that opens oysters. */
    public static final DeferredItem<ShuckingKnifeItem> SHUCKING_KNIFE = ModRegistries.ITEMS.register("shucking_knife",
            () -> new ShuckingKnifeItem(new Item.Properties().durability(200)));

    // --- Made from them

    /** Shucked oysters smoked over a fire in the Smokehouse: rich, and they keep you going. */
    public static final DeferredItem<Item> SMOKED_OYSTER = food("smoked_oyster", 4, 0.9F);
    /** Oysters fried golden in the Fryer. */
    public static final DeferredItem<Item> FRIED_OYSTERS = food("fried_oysters", 6, 0.7F);
    /** Mussels cooked in their shells till they open. */
    public static final DeferredItem<Item> COOKED_MUSSELS = food("cooked_mussels", 5, 0.6F);
    /** Oysters poached in milk and butter: a bowl of stew. */
    public static final DeferredItem<Item> OYSTER_STEW = ModRegistries.ITEMS.register("oyster_stew",
            () -> new Item(new Item.Properties().stacksTo(1).food(new FoodProperties.Builder().nutrition(9).saturationModifier(0.8F)
                    .usingConvertsTo(Items.BOWL).build())));
    /** A bowl of mussels with fries on the side. */
    public static final DeferredItem<Item> MOULES_FRITES = ModRegistries.ITEMS.register("moules_frites",
            () -> new Item(new Item.Properties().stacksTo(1).food(new FoodProperties.Builder().nutrition(11).saturationModifier(0.8F)
                    .usingConvertsTo(Items.BOWL).build())));

    /** The raft and the knife, in the creative tab right after the Fish Traps. */
    public static final List<DeferredItem<? extends Item>> TOOLS = List.of(SHELLFISH_RAFT_ITEM, SHUCKING_KNIFE);
    /** The shellfish and what's made of them, right after the crayfish. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(OYSTER, MUSSEL, SHUCKED_OYSTER, OYSTER_SHELL, PEARL,
            SMOKED_OYSTER, FRIED_OYSTERS, OYSTER_STEW, COOKED_MUSSELS, MOULES_FRITES);

    // --- Where they grow

    /** Water salt enough for shellfish: seas, beaches, mangroves and stony shores. Rafts only grow here. */
    public static final TagKey<Biome> SALT_WATER = TagKey.create(Registries.BIOME, ReikosFarming.id("salt_water"));
    /** Warm seas, which oysters like and mussels don't. */
    public static final TagKey<Biome> WARM_SEAS = TagKey.create(Registries.BIOME, ReikosFarming.id("warm_seas"));
    /** Cold seas, which mussels like and oysters don't. */
    public static final TagKey<Biome> COLD_SEAS = TagKey.create(Registries.BIOME, ReikosFarming.id("cold_seas"));

    // --- Item tags

    /** Live shellfish: oysters and mussels. */
    public static final TagKey<Item> SHELLFISH = ItemTags.create(ReikosFarming.id("shellfish"));
    /** What a Shucking Knife opens: oysters. */
    public static final TagKey<Item> SHUCKABLE = ItemTags.create(ReikosFarming.id("shuckable"));
    /** Fries to go with mussels: the Fryer's, or HarvestCraft's. */
    public static final TagKey<Item> FRIES = ItemTags.create(ReikosFarming.id("fries"));

    // --- The sea floor

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<WildShellfishModifier>> WILD_SHELLFISH_MODIFIER =
            ModRegistries.LOOT_MODIFIERS.register("wild_shellfish", () -> WildShellfishModifier.CODEC);

    /** Oysters and mussels from a raft that's ripe: at least this many... */
    public static final int MIN_HARVEST = 3;
    /** ...and at most this many. Mussels give one more. */
    public static final int MAX_HARVEST = 5;

    private Shellfish() {
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.register(name,
                () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build())));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
    }

    // --- Growing

    /** Whether shellfish grow in the water of {@code biome}. */
    public static boolean isSaltWater(Holder<Biome> biome) {
        return biome.is(SALT_WATER);
    }

    /**
     * How fast {@code kind} grows in {@code biome}'s water, against an ordinary sea: 1.5 in a sea it likes (warm for oysters,
     * cold for mussels), 0.5 in one it doesn't, 0 out of salt water.
     */
    public static double climate(Holder<Biome> biome, RaftKind kind) {
        if (!isSaltWater(biome) || kind == RaftKind.EMPTY) {
            return 0.0;
        }
        boolean warm = biome.is(WARM_SEAS);
        boolean cold = biome.is(COLD_SEAS);
        if (kind == RaftKind.OYSTER) {
            return warm ? 1.5 : cold ? 0.5 : 1.0;
        }
        return cold ? 1.5 : warm ? 0.5 : 1.0;
    }

    /** The shellfish the sea floor of {@code biome} turns up: oysters in warm seas and mangroves, mussels elsewhere. */
    public static Item wildShellfish(Holder<Biome> biome) {
        return biome.is(WARM_SEAS) ? OYSTER.get() : MUSSEL.get();
    }

    public static double growthChance() {
        return Config.SPEC.isLoaded() ? Config.SHELLFISH_GROWTH_CHANCE.get() : Config.SHELLFISH_GROWTH_CHANCE.getDefault();
    }

    public static int raftDepth() {
        return Config.SPEC.isLoaded() ? Config.SHELLFISH_RAFT_DEPTH.get() : Config.SHELLFISH_RAFT_DEPTH.getDefault();
    }

    public static int crowdLimit() {
        return Config.SPEC.isLoaded() ? Config.SHELLFISH_RAFT_CROWD_LIMIT.get() : Config.SHELLFISH_RAFT_CROWD_LIMIT.getDefault();
    }

    public static double wildChance() {
        return Config.SPEC.isLoaded() ? Config.WILD_SHELLFISH_CHANCE.get() : Config.WILD_SHELLFISH_CHANCE.getDefault();
    }

    public static double pearlChance() {
        return Config.SPEC.isLoaded() ? Config.PEARL_CHANCE.get() : Config.PEARL_CHANCE.getDefault();
    }
}
