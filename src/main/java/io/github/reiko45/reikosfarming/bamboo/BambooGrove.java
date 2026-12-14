package io.github.reiko45.reikosfarming.bamboo;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.vineyard.GrapeTrellisBlock;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The bamboo grove, built on vanilla's bamboo.
 *
 * <ul>
 *   <li>A grove (four or more grown canes close together) sends up Bamboo Shoots on the ground round it now and then
 *       ({@link BambooGroves}). Pick them young to eat, or leave them and they grow into new canes, so the grove spreads.
 *       A Bamboo Shoot can be planted on any ground bamboo grows on, to start a grove.</li>
 *   <li>Shoots roast in any fire, and pickle in the Fermentation Crock. They're vegetables to HarvestCraft's recipes.</li>
 *   <li>Three bamboo make two Bamboo Poles. Poles make a Bamboo Trellis (it works just like the wooden Trellis, for grapes,
 *       hops and melons), a lashed Bamboo Pole Fence and its gate, and {@link GardenStakeBlock Garden Stakes}, which hold up
 *       the tomatoes, peppers, beans and other crops beside them for a bigger harvest.</li>
 * </ul>
 */
public final class BambooGrove {
    // --- Shoots

    public static final DeferredBlock<BambooShootBlock> BAMBOO_SHOOT_BLOCK = ModRegistries.BLOCKS.register("bamboo_shoot",
            () -> new BambooShootBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PLANT)
                    .randomTicks()
                    .instabreak()
                    .noCollission()
                    .sound(SoundType.BAMBOO_SAPLING)
                    .offsetType(BlockBehaviour.OffsetType.XZ)
                    .pushReaction(PushReaction.DESTROY)));
    /** A young bamboo shoot, dug from a grove: a little bitter raw, but good roasted or pickled. Plants a shoot. */
    public static final DeferredItem<ItemNameBlockItem> BAMBOO_SHOOT = ModRegistries.ITEMS.register("bamboo_shoot",
            () -> new ItemNameBlockItem(BAMBOO_SHOOT_BLOCK.get(), new Item.Properties()
                    .food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.1F).build())));
    public static final DeferredItem<Item> ROASTED_BAMBOO_SHOOT = food("roasted_bamboo_shoot", 5, 0.6F);
    public static final DeferredItem<Item> PICKLED_BAMBOO_SHOOTS = food("pickled_bamboo_shoots", 6, 0.7F);

    // --- Poles, and what's made of them

    /** A dried, straight length of bamboo cane. */
    public static final DeferredItem<Item> BAMBOO_POLE = ModRegistries.ITEMS.registerSimpleItem("bamboo_pole");

    public static final DeferredBlock<GrapeTrellisBlock> BAMBOO_TRELLIS = ModRegistries.BLOCKS.register("bamboo_trellis",
            () -> new GrapeTrellisBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PLANT)
                    .strength(0.5F)
                    .sound(SoundType.BAMBOO)
                    .noOcclusion()
                    .forceSolidOff() // so farmland under it stays farmland, like under a crop
                    .randomTicks()
                    .pushReaction(PushReaction.DESTROY)
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> BAMBOO_TRELLIS_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(BAMBOO_TRELLIS);

    public static final DeferredBlock<FenceBlock> BAMBOO_POLE_FENCE = ModRegistries.BLOCKS.register("bamboo_pole_fence",
            () -> new FenceBlock(poleProperties()));
    public static final DeferredItem<BlockItem> BAMBOO_POLE_FENCE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(BAMBOO_POLE_FENCE);
    public static final DeferredBlock<FenceGateBlock> BAMBOO_POLE_FENCE_GATE = ModRegistries.BLOCKS.register("bamboo_pole_fence_gate",
            () -> new FenceGateBlock(WoodType.BAMBOO, poleProperties()));
    public static final DeferredItem<BlockItem> BAMBOO_POLE_FENCE_GATE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(BAMBOO_POLE_FENCE_GATE);

    public static final DeferredBlock<GardenStakeBlock> GARDEN_STAKE = ModRegistries.BLOCKS.register("garden_stake",
            () -> new GardenStakeBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PLANT)
                    .strength(0.3F)
                    .sound(SoundType.BAMBOO)
                    .noOcclusion()
                    .forceSolidOff() // so farmland under it stays farmland
                    .pushReaction(PushReaction.DESTROY)
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> GARDEN_STAKE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(GARDEN_STAKE);

    // --- Tags

    /** Crops gardeners stake: a Garden Stake beside one gives a bigger harvest. Tomatoes, peppers, beans and the like. */
    public static final TagKey<Block> STAKEABLE_CROPS = BlockTags.create(ReikosFarming.id("stakeable_crops"));
    /** {@code c:vegetables/bambooshoot}: a bamboo shoot is a vegetable to HarvestCraft's recipes. */
    public static final TagKey<Item> VEGETABLES_BAMBOO_SHOOT = common("vegetables/bambooshoot");

    // --- The creative tab

    /** The Bamboo Shoot, at the end with the other crops. */
    public static final List<DeferredItem<? extends Item>> CROPS = List.of(BAMBOO_SHOOT);
    /** Roasted and pickled shoots, at the end with the other food. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(ROASTED_BAMBOO_SHOOT, PICKLED_BAMBOO_SHOOTS);
    /** The pole and what it makes, right after the wooden Trellis. */
    public static final List<DeferredItem<? extends Item>> POLE_ITEMS = List.of(BAMBOO_POLE, BAMBOO_TRELLIS_ITEM, GARDEN_STAKE_ITEM,
            BAMBOO_POLE_FENCE_ITEM, BAMBOO_POLE_FENCE_GATE_ITEM);

    private BambooGrove() {
    }

    private static BlockBehaviour.Properties poleProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.PLANT)
                .instrument(NoteBlockInstrument.BASS)
                .strength(2.0F, 3.0F)
                .sound(SoundType.BAMBOO_WOOD)
                .ignitedByLava();
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.register(name,
                () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build())));
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
    }
}
