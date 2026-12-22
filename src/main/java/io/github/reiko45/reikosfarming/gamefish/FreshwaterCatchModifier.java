package io.github.reiko45.reikosfarming.gamefish;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.traps.FishTraps;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Fresh water has freshwater fish in it: where a rod would have caught a cod or some other fish of the sea ({@link GameFish#SEA_CATCHES}) in a
 * river, a swamp or a pond, it's mostly ({@code freshwaterCatchChance}) one that lives there instead, from the loot tables
 * {@code reikosfarming:gameplay/freshwater_fishing/...}. Treasure and junk are left as they are.
 */
public class FreshwaterCatchModifier extends LootModifier {
    public static final MapCodec<FreshwaterCatchModifier> CODEC = RecordCodecBuilder.mapCodec(instance -> codecStart(instance).apply(instance, FreshwaterCatchModifier::new));
    public static final ResourceKey<LootTable> RIVER = table("river");
    public static final ResourceKey<LootTable> SWAMP = table("swamp");
    public static final ResourceKey<LootTable> POND = table("pond");

    public FreshwaterCatchModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    private static ResourceKey<LootTable> table(String water) {
        return ResourceKey.create(Registries.LOOT_TABLE, ReikosFarming.id("gameplay/freshwater_fishing/" + water));
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generated, LootContext context) {
        Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
        if (origin == null || generated.stream().noneMatch(stack -> stack.is(GameFish.SEA_CATCHES)) || context.getRandom().nextDouble() >= GameFish.freshwaterCatchChance()) {
            return generated;
        }
        ResourceKey<LootTable> table = switch (FishTraps.WaterKind.of(context.getLevel().getBiome(BlockPos.containing(origin)))) {
            case RIVER -> RIVER;
            case SWAMP -> SWAMP;
            case POND -> POND;
            default -> null;
        };
        if (table == null) {
            return generated;
        }
        LootParams.Builder params = new LootParams.Builder(context.getLevel()).withParameter(LootContextParams.ORIGIN, origin)
                .withParameter(LootContextParams.TOOL, context.hasParam(LootContextParams.TOOL) ? context.getParam(LootContextParams.TOOL) : ItemStack.EMPTY)
                .withOptionalParameter(LootContextParams.THIS_ENTITY, context.getParamOrNull(LootContextParams.THIS_ENTITY)).withLuck(context.getLuck());
        List<ItemStack> fresh = context.getLevel().getServer().reloadableRegistries().getLootTable(table).getRandomItems(params.create(LootContextParamSets.FISHING), context.getRandom());
        if (fresh.isEmpty()) {
            return generated;
        }
        generated.removeIf(stack -> stack.is(GameFish.SEA_CATCHES));
        generated.addAll(fresh);
        return generated;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
