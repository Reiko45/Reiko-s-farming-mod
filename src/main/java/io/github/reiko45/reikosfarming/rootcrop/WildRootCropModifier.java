package io.github.reiko45.reikosfarming.rootcrop;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.Config;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Grass broken where a root crop grows wild now and then drops one to plant, {@code wildRootCropChance} of the time: ginger in
 * jungles, turmeric on savannas, wasabi in cherry groves and old taigas, sugar beet seeds in taigas and windswept hills, and saffron
 * corms on meadows (the biome tags {@code reikosfarming:wild_<crop>_biomes}). The data file says which blocks, and that shears
 * don't count.
 */
public class WildRootCropModifier extends LootModifier {
    public static final MapCodec<WildRootCropModifier> CODEC = RecordCodecBuilder.mapCodec(
            instance -> codecStart(instance).apply(instance, WildRootCropModifier::new));

    public WildRootCropModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
        if (origin == null) {
            return loot;
        }
        List<Item> wild = RootCrops.wildIn(context.getLevel().getBiome(BlockPos.containing(origin)));
        if (!wild.isEmpty() && context.getRandom().nextDouble() < Config.WILD_ROOT_CROP_CHANCE.get()) {
            loot.add(new ItemStack(wild.get(context.getRandom().nextInt(wild.size()))));
        }
        return loot;
    }

    @Override
    public MapCodec<? extends LootModifier> codec() {
        return CODEC;
    }
}
