package io.github.reiko45.reikosfarming.crossbreeding;

import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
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
            DeferredItem<Item> produce) {
    }

    /** Light a ripe Glowroot gives off. */
    public static final int GLOWROOT_LIGHT = 10;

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

    private static FoodProperties.Builder food(int nutrition, float saturation) {
        return new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation);
    }

    private static Hybrid register(String name, Kind kind, FoodProperties food, int ripeLight) {
        // Filled in once the seeds are registered below; the block only asks for them later.
        @SuppressWarnings("unchecked")
        DeferredItem<ItemNameBlockItem>[] seeds = new DeferredItem[1];
        DeferredBlock<HybridCropBlock> crop = ModRegistries.BLOCKS.register(name + "_crop", () -> new HybridCropBlock(
                BlockBehaviour.Properties.ofFullCopy(Blocks.BEETROOTS)
                        .lightLevel(state -> state.getValue(HybridCropBlock.AGE) == HybridCropBlock.MAX_AGE ? ripeLight : 0),
                () -> seeds[0].get()));
        seeds[0] = ModRegistries.ITEMS.register(name + "_seeds", () -> new ItemNameBlockItem(crop.get(), new Item.Properties()));
        DeferredItem<Item> produce = ModRegistries.ITEMS.register(name, () -> new Item(new Item.Properties().food(food)));
        return new Hybrid(name, kind, crop, seeds[0], produce);
    }
}
