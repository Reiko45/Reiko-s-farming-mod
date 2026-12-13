package io.github.reiko45.reikosfarming.soy;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.Config;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Wild soybeans: breaking grass and ferns (its data file limits it to their loot tables, and leaves out shears) now and
 * then drops a Soybean, with chance {@code wildSoybeanChance}, the way it drops wheat seeds. That's how a soybean field
 * starts. With HarvestCraft 2 Crops it's HarvestCraft's soybean seed (see {@link SoyFoods#wildSoybeans}).
 */
public class WildSoybeansModifier extends LootModifier {
    public static final MapCodec<WildSoybeansModifier> CODEC = RecordCodecBuilder.mapCodec(
            instance -> codecStart(instance).apply(instance, WildSoybeansModifier::new));

    public WildSoybeansModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        if (context.getRandom().nextDouble() < Config.WILD_SOYBEAN_CHANCE.get()) {
            loot.add(new ItemStack(SoyFoods.wildSoybeans()));
        }
        return loot;
    }

    @Override
    public MapCodec<? extends LootModifier> codec() {
        return CODEC;
    }
}
