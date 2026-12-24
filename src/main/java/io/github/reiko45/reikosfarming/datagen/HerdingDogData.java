package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.alpaca.Alpacas;
import io.github.reiko45.reikosfarming.bison.Bison;
import io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes;
import io.github.reiko45.reikosfarming.dog.HerdingDogs;
import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.gamebird.GameBirds;
import io.github.reiko45.reikosfarming.goose.Geese;
import io.github.reiko45.reikosfarming.mini.MiniAnimals;
import io.github.reiko45.reikosfarming.muskox.MuskOxen;
import io.github.reiko45.reikosfarming.ox.Oxen;
import io.github.reiko45.reikosfarming.pony.Ponies;
import io.github.reiko45.reikosfarming.yak.Yaks;
import java.util.function.Function;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;

/**
 * Tags and models for the herding breeds, the Border Collie and the Corgi. Kept apart from the providers so they stay
 * readable; they call {@link #entities}, {@link #biomes} and {@link #models}.
 */
final class HerdingDogData {
    private HerdingDogData() {
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        // A Border Collie is best with flocks: sheep, goats, alpacas, and the ducks and geese of sheepdog trials.
        tag.apply(HerdingDogs.BORDER_COLLIE_HERDS).add(EntityType.SHEEP, MiniAnimals.MINI_GOAT.get(), Alpacas.ENTITY.get(),
                Ducks.ENTITY.get(), Geese.ENTITY.get());
        // A Corgi is best with cattle of every kind, as the Welsh drovers' heelers were, and with the ponies it grew up with.
        tag.apply(HerdingDogs.CORGI_HERDS).add(EntityType.COW, EntityType.MOOSHROOM, MiniAnimals.MINI_COW.get(), Oxen.ENTITY.get(),
                WaterBuffaloes.ENTITY.get(), Yaks.ENTITY.get(), Bison.ENTITY.get(), MuskOxen.ENTITY.get(), Ponies.PONY.get());
        // Game birds burst up from a working dog of any breed.
        tag.apply(GameBirds.FLUSHES).add(HerdingDogs.BORDER_COLLIE.get(), HerdingDogs.CORGI.get());
    }

    static void biomes(Function<TagKey<Biome>, TagsProvider.TagAppender<Biome>> tag) {
        // Border Collies live wild on the windswept sheep hills, Corgis in the woods (flower forests, the fairies' own, most of
        // all: the old Welsh story has corgis as the fairies' steeds).
        tag.apply(HerdingDogs.BORDER_COLLIES_SPAWN_IN).add(Biomes.WINDSWEPT_HILLS, Biomes.WINDSWEPT_GRAVELLY_HILLS,
                Biomes.WINDSWEPT_FOREST);
        tag.apply(HerdingDogs.CORGIS_SPAWN_IN).add(Biomes.FLOWER_FOREST, Biomes.FOREST, Biomes.BIRCH_FOREST);
    }

    static void models(BlockStateProvider provider) {
        for (var egg : HerdingDogs.SPAWN_EGGS) {
            provider.itemModels().withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
        }
    }
}
