package io.github.reiko45.reikosfarming.corn;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.Config;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Wild corn: breaking grass and ferns (its data file limits it to their loot tables, and leaves out shears) now and then drops
 * an ear of Corn, with chance {@code wildCornChance}, the way it drops wheat seeds. That's how a corn field starts. With
 * HarvestCraft 2 Crops it's HarvestCraft's corn seed (see {@link CornDrying#wildCorn}).
 */
public class WildCornModifier extends LootModifier {
    public static final MapCodec<WildCornModifier> CODEC = RecordCodecBuilder.mapCodec(
            instance -> codecStart(instance).apply(instance, WildCornModifier::new));

    public WildCornModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        if (context.getRandom().nextDouble() < Config.WILD_CORN_CHANCE.get()) {
            loot.add(new ItemStack(CornDrying.wildCorn()));
        }
        return loot;
    }

    @Override
    public MapCodec<? extends LootModifier> codec() {
        return CODEC;
    }
}
