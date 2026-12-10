package io.github.reiko45.reikosfarming.mushroom;

import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.core.component.DataComponentType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The mushroom farm: the Mushroom Bed, the mushrooms and Black Truffles that grow on it in the
 * dark, and the stew they make.
 *
 * <p>A Mushroom Bed is a box of compost. Right-click it with a brown or red mushroom or a Black
 * Truffle to plant it, and in a dark room it grows in four stages like a crop. The crops are
 * {@link MushroomCropBlock}s, so right-click harvest, sickles and the Auto-Harvester work on them
 * as on any crop. Ripe brown and red mushrooms now and then turn up a Black Truffle, which is how
 * the first one is found; Black Truffles join {@code c:mushrooms}, so HarvestCraft's mushroom
 * recipes take them.
 *
 * <p>Ripe mushrooms and truffles left on their bed spread by themselves to empty beds close by, and
 * a {@link SporeJarItem Spore Jar} takes their spores to beds anywhere else.
 */
public final class MushroomFarm {
    public static final DeferredBlock<MushroomBedBlock> MUSHROOM_BED = ModRegistries.BLOCKS.register("mushroom_bed",
            () -> new MushroomBedBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_BROWN)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.0F)
                    .sound(SoundType.WOOD)
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> MUSHROOM_BED_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(MUSHROOM_BED);

    /** Rich and earthy: more filling than a mushroom, and it can come out silver or gold. */
    public static final DeferredItem<Item> BLACK_TRUFFLE = ModRegistries.ITEMS.register("black_truffle",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.8F).build())));

    /** Like vanilla mushroom stew, with a truffle: it gives the bowl back. */
    public static final DeferredItem<Item> TRUFFLE_MUSHROOM_STEW = ModRegistries.ITEMS.register("truffle_mushroom_stew",
            () -> new Item(new Item.Properties().stacksTo(1)
                    .food(new FoodProperties.Builder().nutrition(10).saturationModifier(0.8F).usingConvertsTo(Items.BOWL).build())));

    public static final DeferredBlock<MushroomCropBlock> BROWN_MUSHROOM_CROP = crop("brown_mushroom_crop", () -> Items.BROWN_MUSHROOM, false);
    public static final DeferredBlock<MushroomCropBlock> RED_MUSHROOM_CROP = crop("red_mushroom_crop", () -> Items.RED_MUSHROOM, false);
    public static final DeferredBlock<MushroomCropBlock> BLACK_TRUFFLE_CROP = crop("black_truffle_crop", BLACK_TRUFFLE, true);

    /** Carries spores from a ripe mushroom or truffle to new Mushroom Beds. */
    public static final DeferredItem<SporeJarItem> SPORE_JAR = ModRegistries.ITEMS.register("spore_jar",
            () -> new SporeJarItem(new Item.Properties().stacksTo(1)));

    /** The spores in a Spore Jar: which crop they grow into and how many beds they sow. Saved and synced to clients. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Spores>> SPORES =
            ModRegistries.DATA_COMPONENTS.registerComponentType("spores",
                    builder -> builder.persistent(Spores.CODEC).networkSynchronized(Spores.STREAM_CODEC));

    /** Every crop that grows on a Mushroom Bed. */
    public static final List<DeferredBlock<MushroomCropBlock>> CROPS = List.of(BROWN_MUSHROOM_CROP, RED_MUSHROOM_CROP, BLACK_TRUFFLE_CROP);

    private MushroomFarm() {
    }

    /** Called while the mod loads, so the mushroom farm is registered with everything else. */
    public static void bootstrap() {
    }

    /** The crop that {@code stack} plants on a Mushroom Bed, or null if it isn't a mushroom or truffle. */
    @Nullable
    public static MushroomCropBlock cropFor(ItemStack stack) {
        for (DeferredBlock<MushroomCropBlock> crop : CROPS) {
            if (!stack.isEmpty() && stack.is(crop.get().spawn().asItem())) {
                return crop.get();
            }
        }
        return null;
    }

    private static DeferredBlock<MushroomCropBlock> crop(String name, Supplier<? extends ItemLike> spawn, boolean truffle) {
        return ModRegistries.BLOCKS.register(name, () -> new MushroomCropBlock(BlockBehaviour.Properties.of()
                .mapColor(truffle ? MapColor.COLOR_BLACK : MapColor.COLOR_BROWN)
                .noCollission()
                .randomTicks()
                .instabreak()
                .sound(SoundType.FUNGUS)
                .pushReaction(PushReaction.DESTROY), spawn, truffle));
    }
}
