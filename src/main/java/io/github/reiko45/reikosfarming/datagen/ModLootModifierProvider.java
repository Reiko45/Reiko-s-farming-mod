package io.github.reiko45.reikosfarming.datagen;

import net.neoforged.neoforge.common.loot.LootTableIdCondition;
import net.minecraft.world.level.block.Blocks;
import io.github.reiko45.reikosfarming.vineyard.WildGrapesModifier;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.soil.EarthwormsModifier;
import io.github.reiko45.reikosfarming.quality.CropQualityModifier;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.data.GlobalLootModifierProvider;

/** Global loot modifiers: crop quality on the drops of ripe crops. */
public final class ModLootModifierProvider extends GlobalLootModifierProvider {
    public ModLootModifierProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries, ReikosFarming.MOD_ID);
    }

    @Override
    protected void start() {
        // No loot conditions: the modifier itself checks for a ripe crop in reikosfarming:quality_crops.
        add("crop_quality", new CropQualityModifier(new LootItemCondition[0]));
        // Wild grapes now and then from vines, however they're broken.
        // Earthworms now and then from digging up dirt, grass and mud (the modifier checks the block).
        add("earthworms", new EarthwormsModifier(new LootItemCondition[0]));
        add("wild_grapes", new WildGrapesModifier(new LootItemCondition[] {
                LootTableIdCondition.builder(Blocks.VINE.getLootTable().location()).build()}));
    }
}
