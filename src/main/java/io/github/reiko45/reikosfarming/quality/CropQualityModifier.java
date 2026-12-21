package io.github.reiko45.reikosfarming.quality;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.bamboo.GardenStakes;
import io.github.reiko45.reikosfarming.crossbreeding.Mutations;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizers;
import io.github.reiko45.reikosfarming.grain.GrainQuality;
import io.github.reiko45.reikosfarming.heirloom.HeirloomTraits;
import io.github.reiko45.reikosfarming.heirloom.Heirlooms;
import io.github.reiko45.reikosfarming.seedgrade.SeedGrading;
import io.github.reiko45.reikosfarming.soil.CropRotation;
import io.github.reiko45.reikosfarming.soil.RichSoil;
import io.github.reiko45.reikosfarming.soil.SoilAcidity;
import io.github.reiko45.reikosfarming.soil.SoilMemory;
import io.github.reiko45.reikosfarming.soil.Soils;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * A global loot modifier that runs on every block's drops and changes the harvest of ripe crops.
 * Works without touching their loot tables, so it covers HarvestCraft's crops too.
 *
 * <ul>
 *   <li>If the farmland under the crop has Growth, Quality or Yield Fertilizer, one harvest of it
 *       is used up. Yield Fertilizer adds extra produce, and Quality Fertilizer raises the quality
 *       chances below.</li>
 *   <li>The farmland remembers the crop, and uses up one harvest of its Vermicompost. Rich soil
 *       raises the quality chances too. If a different crop grew there last, the crop rotation
 *       bonus adds extra produce (see {@link CropRotation}).</li>
 *   <li>A crop grown from heirloom seed gives more produce for its Size, and its Flavor raises the
 *       quality chances below (see {@link Heirlooms}).</li>
 *   <li>A crop sown from Select seed gives more produce (see {@link SeedGrading}).</li>
 *   <li>A buzz-pollinated crop grown with bumblebees about sometimes gives one more (see
 *       {@link io.github.reiko45.reikosfarming.wildbee.WildBeePollination#addFruitSet}).</li>
 *   <li>If the soil is at the pH the crop likes, it gives extra produce too, and each harvest wears off a little of the lime or
 *       sulfur in it (see {@link SoilAcidity}).</li>
 *   <li>For crops in {@code reikosfarming:quality_crops}, each edible item can come out silver or
 *       gold quality. A shiny hybrid raises the chances too. Grain (wheat, rye, barley, oats and spelt)
 *       can come out bronze as well (see {@link GrainQuality}).</li>
 * </ul>
 */
public class CropQualityModifier extends LootModifier {
    public static final MapCodec<CropQualityModifier> CODEC = RecordCodecBuilder.mapCodec(
            instance -> codecStart(instance).apply(instance, CropQualityModifier::new));

    public CropQualityModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        BlockState state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
        if (state == null || !CropQuality.isRipeCrop(state)) {
            return loot;
        }
        Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
        return improveHarvest(loot, context.getLevel(), origin == null ? null : BlockPos.containing(origin).below(), state,
                context.getRandom());
    }

    /**
     * What happens to every ripe harvest: uses up a harvest of the fertilizer and Vermicompost in
     * the farmland at {@code soil} (if any), adds Yield Fertilizer's extra produce and the crop
     * rotation bonus, remembers the crop in the soil, and rolls silver and gold quality (and bronze
     * for grain) for crops in {@code reikosfarming:quality_crops}. Grape vines, which aren't harvested through
     * their loot table, call this themselves.
     */
    public static ObjectArrayList<ItemStack> improveHarvest(ObjectArrayList<ItemStack> loot, ServerLevel level, @Nullable BlockPos soil,
            BlockState state, RandomSource random) {
        FertilizerType fertilizer = soil == null ? null : SoilFertilizers.useHarvest(level, soil);
        SoilMemory.Entry memory = soil == null ? SoilMemory.Entry.EMPTY : Soils.useHarvest(level, soil, state);
        if (fertilizer == FertilizerType.YIELD) {
            loot = SoilFertilizers.addYield(loot);
        }
        // A crop grown from heirloom seed: Size adds produce, and Flavor raises the quality chances below.
        HeirloomTraits heirloom = soil == null ? null : Heirlooms.traitsOf(level, soil.above(), state);
        if (soil != null) {
            loot = CropRotation.addBonus(loot, level, soil.above(), state, memory);
            loot = SoilAcidity.addBonus(loot, level, soil, state);
            SoilAcidity.useHarvest(level, soil);
            loot = GardenStakes.addBonus(loot, level, soil.above(), state);
            // Buzz-pollinated crops grown with bumblebees about set more fruit.
            loot = io.github.reiko45.reikosfarming.wildbee.WildBeePollination.addFruitSet(loot, level, soil.above(), state, random);
            loot = Heirlooms.addSize(loot, heirloom, random);
            // A crop sown from Select seed gives more, and the spot forgets it.
            loot = SeedGrading.harvest(loot, level, soil.above(), state, random);
        }
        if (!state.is(ModTags.Blocks.QUALITY_CROPS)) {
            return loot;
        }
        double silver = CropQuality.silverChance();
        double gold = CropQuality.goldChance();
        double bronze = GrainQuality.bronzeChance();
        if (fertilizer == FertilizerType.QUALITY) {
            double multiplier = Config.QUALITY_FERTILIZER_MULTIPLIER.get();
            gold = Math.min(1.0, gold * multiplier);
            silver = Math.min(1.0 - gold, silver * multiplier);
            bronze = Math.min(1.0 - gold - silver, bronze * multiplier);
        }
        if (memory.rich() > 0) {
            double multiplier = RichSoil.qualityMultiplier();
            gold = Math.min(1.0, gold * multiplier);
            silver = Math.min(1.0 - gold, silver * multiplier);
            bronze = Math.min(1.0 - gold - silver, bronze * multiplier);
        }
        if (heirloom != null && heirloom.flavor() > 0) {
            double multiplier = Heirlooms.flavorMultiplier(heirloom);
            gold = Math.min(1.0, gold * multiplier);
            silver = Math.min(1.0 - gold, silver * multiplier);
            bronze = Math.min(1.0 - gold - silver, bronze * multiplier);
        }
        if (Mutations.isShiny(state)) {
            double multiplier = Mutations.qualityMultiplier();
            gold = Math.min(1.0, gold * multiplier);
            silver = Math.min(1.0 - gold, silver * multiplier);
            bronze = Math.min(1.0 - gold - silver, bronze * multiplier);
        }
        if (silver <= 0 && gold <= 0 && bronze <= 0) {
            return loot;
        }
        ObjectArrayList<ItemStack> result = new ObjectArrayList<>(loot.size() + 3);
        for (ItemStack stack : loot) {
            if (GrainQuality.isQualityGrain(stack)) {
                // Grain isn't food, but it's bronze, silver or gold all the same, and its flour and bread are too.
                result.addAll(GrainQuality.roll(stack, random, bronze, silver, gold));
            } else if (CropQuality.canHaveQuality(stack)) {
                result.addAll(CropQuality.roll(stack, random, silver, gold));
            } else {
                result.add(stack);
            }
        }
        return result;
    }

    @Override
    public MapCodec<? extends CropQualityModifier> codec() {
        return CODEC;
    }
}
