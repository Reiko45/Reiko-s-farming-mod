package io.github.reiko45.reikosfarming.crossbreeding;

import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The hybrid crops: brand-new crops that only come from crossbreeding. Each has a crop block
 * ({@code <name>_crop}), seeds ({@code <name>_seeds}) and produce ({@code <name>}).
 *
 * <p>First generation, from vanilla crops: Sunroot (wheat × carrot), Butterspud (wheat × potato),
 * Rosy Spud (potato × beetroot) and Emberroot (carrot × beetroot). Second generation: Glowroot
 * (sunroot × emberroot) and Moonberry (glowroot × rosy spud, or HarvestCraft strawberry ×
 * blueberry). The crosses themselves are recipes, made in ModRecipeProvider.
 *
 * <p>Each hybrid also has a rare shiny form that only comes from a mutation on Crop Sticks:
 * {@code shiny_<name>_crop} grown from {@code shiny_<name>_seeds}. It gives the same produce. Being
 * its own block and item, rather than a block state or item data, is what keeps it shiny through
 * every machine that plants, grows, harvests, replants or stores crops.
 */
public final class HybridCrops {
    /** How a hybrid's produce is grouped in the shared tags. */
    public enum Kind {
        /** A root or tuber: {@code c:vegetables} and {@code c:foods/vegetable}. */
        VEGETABLE,
        /** A berry: {@code c:fruits}, {@code c:berries} and {@code c:foods/berry}. */
        BERRY
    }

    public record Hybrid(String name, Kind kind, DeferredBlock<HybridCropBlock> crop, DeferredItem<ItemNameBlockItem> seeds,
            DeferredItem<Item> produce, DeferredBlock<HybridCropBlock> shinyCrop, DeferredItem<ShinySeedsItem> shinySeeds) {
        /** Whether {@code state} is this hybrid, plain or shiny. */
        public boolean is(BlockState state) {
            return state.is(crop.get()) || state.is(shinyCrop.get());
        }
    }

    /** Light a ripe Glowroot gives off. */
    public static final int GLOWROOT_LIGHT = 10;
    /** Light a ripe shiny crop gives off, if it doesn't glow brighter anyway. */
    public static final int SHINY_LIGHT = 6;

    public static final Hybrid SUNROOT = register("sunroot", Kind.VEGETABLE, food(5, 0.6F).build(), 0);
    public static final Hybrid BUTTERSPUD = register("butterspud", Kind.VEGETABLE, food(4, 0.6F).build(), 0);
    public static final Hybrid ROSY_SPUD = register("rosy_spud", Kind.VEGETABLE, food(4, 0.6F).build(), 0);
    public static final Hybrid EMBERROOT = register("emberroot", Kind.VEGETABLE, food(4, 0.8F).build(), 0);
    public static final Hybrid GLOWROOT = register("glowroot", Kind.VEGETABLE, food(5, 0.8F)
            .effect(() -> new MobEffectInstance(MobEffects.NIGHT_VISION, 600), 1.0F).build(), GLOWROOT_LIGHT);
    public static final Hybrid MOONBERRY = register("moonberry", Kind.BERRY, food(3, 0.6F).fast().build(), 0);

    public static final List<Hybrid> ALL = List.of(SUNROOT, BUTTERSPUD, ROSY_SPUD, EMBERROOT, GLOWROOT, MOONBERRY);

    private HybridCrops() {
    }

    /** Called while the mod loads, so the hybrids are registered with everything else. */
    public static void bootstrap() {
    }

    /** The hybrid a crop block is, plain or shiny. */
    public static Optional<Hybrid> of(Block block) {
        if (block instanceof HybridCropBlock) {
            for (Hybrid hybrid : ALL) {
                if (block == hybrid.crop().get() || block == hybrid.shinyCrop().get()) {
                    return Optional.of(hybrid);
                }
            }
        }
        return Optional.empty();
    }

    private static FoodProperties.Builder food(int nutrition, float saturation) {
        return new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation);
    }

    private static Hybrid register(String name, Kind kind, FoodProperties food, int ripeLight) {
        // Filled in once the seeds are registered below; the blocks only ask for them later.
        @SuppressWarnings("unchecked")
        DeferredItem<ItemNameBlockItem>[] seeds = new DeferredItem[1];
        @SuppressWarnings("unchecked")
        DeferredItem<ShinySeedsItem>[] shinySeeds = new DeferredItem[1];
        DeferredBlock<HybridCropBlock> crop = ModRegistries.BLOCKS.register(name + "_crop",
                () -> new HybridCropBlock(cropProperties(ripeLight), () -> seeds[0].get(), false));
        DeferredBlock<HybridCropBlock> shinyCrop = ModRegistries.BLOCKS.register("shiny_" + name + "_crop",
                () -> new HybridCropBlock(cropProperties(Math.max(ripeLight, SHINY_LIGHT)), () -> shinySeeds[0].get(), true));
        seeds[0] = ModRegistries.ITEMS.register(name + "_seeds", () -> new ItemNameBlockItem(crop.get(), new Item.Properties()));
        DeferredItem<Item> produce = ModRegistries.ITEMS.register(name, () -> new Item(new Item.Properties().food(food)));
        shinySeeds[0] = ModRegistries.ITEMS.register("shiny_" + name + "_seeds", () -> new ShinySeedsItem(shinyCrop.get(),
                new Item.Properties().rarity(Rarity.RARE).component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)));
        return new Hybrid(name, kind, crop, seeds[0], produce, shinyCrop, shinySeeds[0]);
    }

    private static BlockBehaviour.Properties cropProperties(int ripeLight) {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.BEETROOTS)
                .lightLevel(state -> state.getValue(HybridCropBlock.AGE) == HybridCropBlock.MAX_AGE ? ripeLight : 0);
    }
}
